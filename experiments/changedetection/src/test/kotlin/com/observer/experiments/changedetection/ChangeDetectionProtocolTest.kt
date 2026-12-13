package com.observer.experiments.changedetection

import com.observer.core.protocol.ProtocolHasher
import com.observer.core.protocol.ProtocolValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChangeDetectionProtocolTest {
    @Test
    fun protocolPassesValidation() {
        assertTrue(ProtocolValidator.validate(ChangeDetectionProtocol.protocol).isEmpty())
    }

    @Test
    fun hashIsCanonicalAndStable() {
        val first = ProtocolHasher.hash(ChangeDetectionProtocol.protocol)
        val second = ProtocolHasher.hash(ChangeDetectionProtocol.protocol)
        assertEquals(first, second)
        assertTrue(first.matches(Regex("^[0-9a-f]{64}$")))
        assertEquals(first, ChangeDetectionProtocol.protocol.protocolHash.value)
    }

    @Test
    fun designDeclaresParameters() {
        val p = ChangeDetectionProtocol.protocol
        assertEquals(120, p.design.mainTrialCount)
        assertEquals(60, p.design.conditionCounts[ChangeDetectionProtocol.CONDITION_CHANGE])
        assertEquals(60, p.design.conditionCounts[ChangeDetectionProtocol.CONDITION_NO_CHANGE])
        assertEquals(20, p.scoring.minimumValidPerCell)
    }

    @Test
    fun timingIsReadFromTheProtocol() {
        val timing = ChangeDetectionProtocol.timing()
        assertEquals(500L, timing.fixationMs)
        assertEquals(250L, timing.encodingMs)
        assertEquals(1000L, timing.retentionMs)
        assertEquals(1_750L, timing.testOnsetMs)
    }

    @Test
    fun changingATimingParameterChangesTheRuntimeSchedule() {
        val modified = ChangeDetectionProtocol.protocol.let { p ->
            p.copy(design = p.design.copy(parameters = p.design.parameters + ("fixationMs" to "800")))
        }
        val timing = ChangeDetectionProtocol.timing(modified)
        assertEquals(800L, timing.fixationMs)
        assertEquals(2_050L, timing.testOnsetMs)
        assertTrue(ProtocolHasher.hash(modified) != ProtocolHasher.hash(ChangeDetectionProtocol.protocol))
    }

    @Test
    fun kThresholdIsExplicitAndCoveredByTheHash() {
        assertEquals(10, ChangeDetectionProtocol.kMinimumValidPerCell())
        assertTrue(ChangeDetectionProtocol.protocol.design.parameters.containsKey("kMinimumValidPerCell"))
        val stricter = ChangeDetectionProtocol.protocol.let { p ->
            p.copy(design = p.design.copy(parameters = p.design.parameters + ("kMinimumValidPerCell" to "12")))
        }
        assertEquals(12, ChangeDetectionProtocol.kMinimumValidPerCell(stricter))
        assertTrue(ProtocolHasher.hash(stricter) != ProtocolHasher.hash(ChangeDetectionProtocol.protocol))
    }
}