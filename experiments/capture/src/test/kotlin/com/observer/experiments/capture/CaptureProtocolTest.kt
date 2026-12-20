package com.observer.experiments.capture

import com.observer.core.model.CaptureShape
import com.observer.core.model.ItemGeometry
import com.observer.core.model.ItemGeometrySpec
import com.observer.core.protocol.ProtocolHasher
import com.observer.core.protocol.ProtocolValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * P-01, P-02, P-30, P-34, P-35 and P-37 — protocol identity, hashed parameters, the PRNG
 * contract and the single radius calculation.
 */
class CaptureProtocolTest {

    private val protocol = CaptureProtocol.protocol

    @Test
    fun protocolPassesValidation() {
        assertEquals(emptyList<Any>(), ProtocolValidator.validate(protocol))
    }

    @Test
    fun hashIsLowercaseHexAndChangesWithDesign() {
        val hash = protocol.protocolHash.value
        assertTrue("hash must be 64 lowercase hex: $hash", Regex("^[0-9a-f]{64}$").matches(hash))
        assertEquals(hash, ProtocolHasher.hash(protocol))
        assertEquals(hash, protocol.protocolHash.value)
        assertTrue(ProtocolHasher.matchesDeclaredHash(protocol))

        val modified = protocol.copy(
            design = protocol.design.copy(
                parameters = protocol.design.parameters + ("fixationMs" to "600"),
            ),
        )
        assertNotEquals(hash, ProtocolHasher.hash(modified))
        // `copy` does not recompute the declared hash, so the modified protocol is now stale:
        // exactly the drift a validator would silently accept for a freshly hashed draft.
        assertEquals(hash, modified.protocolHash.value)
        assertFalse(ProtocolHasher.matchesDeclaredHash(modified))
    }

    @Test
    fun allThirteenThresholdsArePresentWithApprovedValues() {
        val parameters = protocol.design.parameters
        val expected = mapOf(
            "flagMissingPayloadWarnRate" to 0.05,
            "flagInconsistentPayloadWarnRate" to 0.05,
            "flagHighRtExclusionRate" to 0.20,
            "flagLowAccuracy" to 0.60,
            "flagChanceAccuracyLower" to 0.50,
            "flagCeilingAccuracy" to 0.95,
            "flagResponseBiasMin" to 0.35,
            "flagResponseBiasMax" to 0.65,
            "flagFastGuessingMedianMs" to 300.0,
            "flagFastGuessingRate" to 0.20,
            "flagDroppedFramesRate" to 0.10,
            "flagSpeedAccuracyDelta" to 0.05,
            "madRatioMinDenominatorMs" to 5.0,
        )
        assertEquals(13, expected.size)
        for ((key, value) in expected) {
            val raw = parameters[key] ?: error("missing threshold key $key")
            assertEquals("$key must parse as Double", value, raw.toDouble(), 1e-12)
        }

        val thresholds = CaptureProtocol.thresholds()
        assertEquals(0.05, thresholds.missingPayloadWarnRate, 1e-12)
        assertEquals(0.05, thresholds.inconsistentPayloadWarnRate, 1e-12)
        assertEquals(0.20, thresholds.highRtExclusionRate, 1e-12)
        assertEquals(0.60, thresholds.lowAccuracy, 1e-12)
        assertEquals(0.50, thresholds.chanceAccuracyLower, 1e-12)
        assertEquals(0.95, thresholds.ceilingAccuracy, 1e-12)
        assertEquals(0.35, thresholds.responseBiasMin, 1e-12)
        assertEquals(0.65, thresholds.responseBiasMax, 1e-12)
        assertEquals(300.0, thresholds.fastGuessingMedianMs, 1e-12)
        assertEquals(0.20, thresholds.fastGuessingRate, 1e-12)
        assertEquals(0.10, thresholds.droppedFramesRate, 1e-12)
        assertEquals(0.05, thresholds.speedAccuracyDelta, 1e-12)
        assertEquals(5.0, thresholds.madRatioMinDenominatorMs, 1e-12)
    }

    @Test
    fun geometryKeysParseAsDoubleAndTheSpecIsDerived() {
        for (key in listOf(
            CaptureProtocol.KEY_ITEM_RADIUS_PERCENT,
            CaptureProtocol.KEY_ITEM_RADIUS_MIN_DP,
            CaptureProtocol.KEY_ITEM_RADIUS_MAX_DP,
        )) {
            val raw = protocol.design.parameters[key] ?: error("missing $key")
            assertTrue("$key must parse as Double", raw.toDoubleOrNull() != null)
        }

        assertEquals(ItemGeometrySpec(3.2, 12.0, 24.0), CaptureProtocol.itemGeometry())
        assertEquals(CaptureProtocol.itemGeometry(protocol), CaptureProtocol.itemGeometry())

        // Derivation, not a literal: a modified percent must move the spec.
        val modified = protocol.copy(
            design = protocol.design.copy(
                parameters = protocol.design.parameters + (CaptureProtocol.KEY_ITEM_RADIUS_PERCENT to "4.0"),
            ),
        )
        assertEquals(ItemGeometrySpec(4.0, 12.0, 24.0), CaptureProtocol.itemGeometry(modified))
    }

    @Test
    fun prngMatchesTheKotlinReferenceStream() {
        val seeds = listOf(0L, 1L, 42L, -7L, Long.MAX_VALUE, Long.MIN_VALUE)
        for (seed in seeds) {
            val mine = CapturePrng(seed)
            val reference = Random(seed)
            for (index in 0 until 16) {
                assertEquals("seed $seed raw output $index", reference.nextInt(), mine.step())
            }

            val mineBounded = CapturePrng(seed)
            val referenceBounded = Random(seed)
            for (index in 0 until 32) {
                assertEquals(
                    "seed $seed nextIntBounded(24) #$index",
                    referenceBounded.nextInt(24),
                    mineBounded.nextIntBounded(24),
                )
            }
        }
    }

    @Test
    fun boundaryDrawsMatchTheKotlinReferenceStream() {
        // Bounds that exercise the power-of-two path, the rejection path and the smallest bound.
        for (bound in listOf(1, 2, 3, 4, 7, 24, 1000)) {
            val mine = CapturePrng(99L)
            val reference = Random(99L)
            for (index in 0 until 16) {
                assertEquals("bound $bound #$index", reference.nextInt(bound), mine.nextIntBounded(bound))
            }
        }
        // nextIntBounded(1) must consume exactly one step and return 0.
        val single = CapturePrng(7L)
        assertEquals(0, single.nextIntBounded(1))
        assertEquals(CapturePrng(7L).step(), CapturePrng(7L).step())
    }

    @Test
    fun radiusFormulaMatchesTheApprovedClamp() {
        val spec = ItemGeometrySpec(3.2, 12.0, 24.0)
        fun expected(side: Double): Double = (0.032 * side).coerceIn(12.0, 24.0)

        for (side in listOf(300.0, 374.0, 375.0, 376.0, 700.0, 749.0, 750.0, 751.0, 800.0)) {
            assertEquals("side $side", expected(side), ItemGeometry.radiusDp(spec, side), 1e-9)
        }
        assertEquals(12.0, ItemGeometry.radiusDp(spec, 375.0), 1e-9)
        assertEquals(12.032, ItemGeometry.radiusDp(spec, 376.0), 1e-9)
        assertEquals(24.0, ItemGeometry.radiusDp(spec, 750.0), 1e-9)
        assertEquals(24.0, ItemGeometry.radiusDp(spec, 751.0), 1e-9)
    }

    @Test
    fun geometrySpecRejectsInvalidPolicy() {
        assertThrows(IllegalArgumentException::class.java) { ItemGeometrySpec(3.2, 24.0, 12.0) }
        assertThrows(IllegalArgumentException::class.java) { ItemGeometrySpec(3.2, -1.0, 12.0) }
        assertThrows(IllegalArgumentException::class.java) { ItemGeometrySpec(0.0, 12.0, 24.0) }
        assertThrows(IllegalArgumentException::class.java) { ItemGeometrySpec(-3.2, 12.0, 24.0) }
        assertThrows(IllegalArgumentException::class.java) {
            ItemGeometry.radiusDp(ItemGeometrySpec(3.2, 12.0, 24.0), 0.0)
        }
    }

    @Test
    fun generatedTrialsArePinnedForOneSeed() {
        val trials = CaptureTrialGenerator().generate(protocol, PINNED_SEED)
        assertEquals(140, trials.size)
        assertEquals(PINNED_TRIAL_DIGEST, digest(trials))
    }

    @Test
    fun sameSeedProducesTheSameDigestAndAnotherSeedDoesNot() {
        val first = digest(CaptureTrialGenerator().generate(protocol, 2026L))
        val second = digest(CaptureTrialGenerator().generate(protocol, 2026L))
        val other = digest(CaptureTrialGenerator().generate(protocol, 2027L))
        assertEquals(first, second)
        assertNotEquals(first, other)
    }

    private fun digest(trials: List<com.observer.core.model.TrialSpec>): String {
        val text = trials.joinToString("\n") { trial ->
            val layout = trial.stimulus.capture ?: error("P05 trial without a capture layout")
            "${trial.index}|${trial.block}|${trial.condition}|${trial.correctAnswer}|${layout.encode()}"
        }
        return ProtocolHasher.sha256(text)
    }

    private companion object {
        const val PINNED_SEED = 2026L
        const val PINNED_TRIAL_DIGEST = "b43e99f1911b1c1f291dcfa683914432eb220db8e5be6492c6ebfe29e09bccce"
    }
}
