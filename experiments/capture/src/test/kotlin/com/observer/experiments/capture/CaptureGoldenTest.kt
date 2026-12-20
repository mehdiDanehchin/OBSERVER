package com.observer.experiments.capture

import com.observer.core.model.CaptureItem
import com.observer.core.model.CaptureLayout
import com.observer.core.model.CaptureRole
import com.observer.core.model.CaptureShape
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * P-21 and P-36 — hand-computed golden values and the nearest-rank index table.
 *
 * P-21's numbers come from the protocol's formulas (§8.2–§8.4), never from a participant and
 * never from the implementation. P-36 pins the quantile convention with exact integer tails
 * (§17.5), including the guard that an implementation deriving `p` by `1 - c` would fail.
 */
class CaptureGoldenTest {

    private val protocol = CaptureProtocol.protocol

    private fun layoutFor(condition: String): CaptureLayout {
        val hasTarget = CaptureProtocol.targetPresent(condition)
        val hasDistractor = CaptureProtocol.distractorPresent(condition)
        val slots = listOf(
            0 to 0, 1 to 0, 2 to 0, 3 to 0, 4 to 0, 5 to 0, 0 to 1, 1 to 1, 2 to 1,
        )
        val items = slots.map { (column, row) ->
            val role = when {
                hasTarget && column == 0 && row == 0 -> CaptureRole.TARGET
                hasDistractor && column == 2 && row == 1 -> CaptureRole.DISTRACTOR
                else -> CaptureRole.BASE
            }
            val shape = if (role == CaptureRole.TARGET) CaptureShape.DIAMOND else CaptureShape.CIRCLE
            CaptureItem(
                (column + 0.5f) / 6f,
                (row + 0.5f) / 4f,
                shape,
                role,
            )
        }
        return CaptureLayout(
            setSize = 9,
            targetPresent = hasTarget,
            distractorPresent = hasDistractor,
            backgroundColor = 0xFF0B0F14.toInt(),
            baseColor = 0xFF3B82F6.toInt(),
            distractorColor = 0xFFE5484D.toInt(),
            items = items,
        )
    }

    private fun responses(
        condition: String,
        rts: List<Double>,
        incorrect: Set<Int> = emptySet(),
    ): List<TrialResponse> = rts.mapIndexed { index, rt ->
        val correct = index !in incorrect
        val correctAnswer = if (CaptureProtocol.targetPresent(condition)) {
            CaptureProtocol.RESPONSE_PRESENT
        } else {
            CaptureProtocol.RESPONSE_ABSENT
        }
        TrialResponse(
            sessionId = com.observer.core.model.SessionId("golden"),
            trialIndex = index,
            block = TrialBlock.MAIN,
            condition = condition,
            stimulusWord = "",
            stimulusInk = "RED",
            correctAnswer = correctAnswer,
            userAnswer = if (correct) {
                correctAnswer
            } else if (correctAnswer == CaptureProtocol.RESPONSE_PRESENT) {
                CaptureProtocol.RESPONSE_ABSENT
            } else {
                CaptureProtocol.RESPONSE_PRESENT
            },
            isCorrect = correct,
            reactionTimeMs = rt,
            presentedAtNanos = 0L,
            respondedAtNanos = 0L,
            droppedFrames = 0,
            validity = com.observer.core.model.ResponseValidity.VALID,
            stimulusPayload = layoutFor(condition).encode(),
        )
    }

    private fun analyze(all: List<TrialResponse>) =
        CaptureAnalysis.analyze(all, protocol, protocol.protocolHash.value)

    // ------------------------------------------------------------------ P-21

    @Test
    fun rtAndVariabilityCostsMatchHandComputedValues() {
        // TP_DP: 400,420,...,780 (20 values) -> median 590, deviations 10..190 step 20 -> MAD 100.
        // TP_DA: 300,320,...,680 (20 values) -> median 490, deviations 10..190 step 20 -> MAD 100.
        val dp = (0 until 20).map { 400.0 + it * 20 }
        val da = (0 until 20).map { 300.0 + it * 20 }
        val metrics = analyze(responses(CaptureProtocol.TP_DP, dp) + responses(CaptureProtocol.TP_DA, da))

        assertEquals(590.0, metrics.cells.getValue(CaptureProtocol.TP_DP).medianRtMs!!, 1e-9)
        assertEquals(490.0, metrics.cells.getValue(CaptureProtocol.TP_DA).medianRtMs!!, 1e-9)
        assertEquals(100.0, metrics.cells.getValue(CaptureProtocol.TP_DP).madMs!!, 1e-9)
        assertEquals(100.0, metrics.cells.getValue(CaptureProtocol.TP_DA).madMs!!, 1e-9)

        assertEquals(100.0, metrics.primaryRtCost.point!!, 1e-9)     // 590 - 490
        assertEquals(0.0, metrics.primaryVariabilityCost.point!!, 1e-9)
        assertEquals(20, metrics.primaryRtCost.firstCount)
        assertEquals(20, metrics.primaryRtCost.secondCount)
        assertNotNull(metrics.primaryRtCost.interval)
    }

    @Test
    fun accuracyCostMatchesHandComputedValues() {
        // DP: 18 of 20 correct -> 0.90. DA: 20 of 20 -> 1.00. Cost = 0.90 - ... = +0.10.
        val dp = (0 until 20).map { 400.0 + it * 20 }
        val da = (0 until 20).map { 300.0 + it * 20 }
        val metrics = analyze(
            responses(CaptureProtocol.TP_DP, dp, incorrect = setOf(0, 1)) +
                responses(CaptureProtocol.TP_DA, da),
        )
        assertEquals(0.9, metrics.cells.getValue(CaptureProtocol.TP_DP).accuracy!!, 1e-12)
        assertEquals(1.0, metrics.cells.getValue(CaptureProtocol.TP_DA).accuracy!!, 1e-12)
        assertEquals(0.1, metrics.primaryAccuracyCost.point!!, 1e-12)
    }

    // ------------------------------------------------------------------ P-36

    @Test
    fun nearestRankIndicesMatchTheApprovedTable() {
        data class Row(val confidence: Double, val resamples: Int, val lower: Int, val upper: Int)
        val table = listOf(
            Row(0.90, 40, 1, 37),
            Row(0.90, 997, 49, 947),
            Row(0.90, 1000, 49, 949),
            Row(0.95, 40, 0, 38),
            Row(0.95, 997, 24, 972),
            Row(0.95, 1000, 24, 974),
            Row(0.99, 40, 0, 39),
            Row(0.99, 997, 4, 992),
            Row(0.99, 1000, 4, 994),
        )
        for (row in table) {
            assertEquals(
                "lower ${row.confidence}/${row.resamples}",
                row.lower,
                BootstrapQuantile.lowerIndex(row.resamples, row.confidence),
            )
            assertEquals(
                "upper ${row.confidence}/${row.resamples}",
                row.upper,
                BootstrapQuantile.upperIndex(row.resamples, row.confidence),
            )
        }
    }

    @Test
    fun endpointsAreOrderStatisticsWithNoInterpolation() {
        val sorted = DoubleArray(1000) { it + 1.0 }
        val interval = BootstrapQuantile.interval(sorted, 0.95)!!
        assertEquals(25.0, interval.lower, 0.0)   // index 24
        assertEquals(975.0, interval.upper, 0.0)  // index 974
        // Both endpoints are members of the input, so nothing was interpolated.
        assertTrue(sorted.any { it == interval.lower })
        assertTrue(sorted.any { it == interval.upper })
    }

    @Test
    fun exactProbabilityGuardRejectsTheSubtractionPath() {
        assertEquals(24, BootstrapQuantile.lowerIndex(1000, 0.95))
        // The trap: 1.0 - 0.95 is not 0.05, and its ceiling is 26, giving index 25.
        val naive = kotlin.math.ceil((1.0 - 0.95) / 2.0 * 1000.0).toInt() - 1
        assertEquals(25, naive)
        assertTrue("the exact path must not reproduce the naive index", 24 != naive)
    }

    @Test
    fun unsupportedConfidenceLevelsAreRejected() {
        assertThrows(IllegalArgumentException::class.java) { BootstrapQuantile.lowerIndex(1000, 0.80) }
        assertThrows(IllegalArgumentException::class.java) { BootstrapQuantile.upperIndex(1000, 0.975) }
    }

    @Test
    fun tiesAreRetainedAndTinySamplesReturnNull() {
        val ties = doubleArrayOf(5.0, 5.0, 5.0, 5.0)
        val interval = BootstrapQuantile.interval(ties, 0.95)!!
        assertEquals(5.0, interval.lower, 0.0)
        assertEquals(5.0, interval.upper, 0.0)
        assertNull(BootstrapQuantile.interval(doubleArrayOf(1.0), 0.95))
    }
}
