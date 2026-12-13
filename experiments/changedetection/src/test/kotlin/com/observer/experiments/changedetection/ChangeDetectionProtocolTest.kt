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
}