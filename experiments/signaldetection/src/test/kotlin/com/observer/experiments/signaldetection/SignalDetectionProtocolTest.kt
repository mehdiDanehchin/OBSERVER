package com.observer.experiments.signaldetection

import com.observer.core.protocol.ProtocolHasher
import com.observer.core.protocol.ProtocolValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SignalDetectionProtocolTest {

    @Test
    fun protocolPassesValidation() {
        assertTrue(ProtocolValidator.validate(SignalDetectionProtocol.protocol).isEmpty())
    }

    @Test
    fun hashIsCanonicalAndStable() {
        val first = ProtocolHasher.hash(SignalDetectionProtocol.protocol)
        val second = ProtocolHasher.hash(SignalDetectionProtocol.protocol)
        assertEquals(first, second)
        assertTrue(first.matches(Regex("^[0-9a-f]{64}$")))
        assertEquals(first, SignalDetectionProtocol.protocol.protocolHash.value)
    }

    @Test
    fun designDeclaresTheDetectionParameters() {
        val parameters = SignalDetectionProtocol.protocol.design.parameters
        assertEquals("12", parameters["setSize"])
        assertEquals(120, SignalDetectionProtocol.protocol.design.mainTrialCount)
        assertEquals(60, SignalDetectionProtocol.protocol.design.conditionCounts["SIGNAL_PRESENT"])
        assertEquals(60, SignalDetectionProtocol.protocol.design.conditionCounts["SIGNAL_ABSENT"])
        assertEquals(20, SignalDetectionProtocol.protocol.scoring.minimumValidPerCell)
    }
}
