package com.observer.experiments.visualsearch

import com.observer.core.protocol.ProtocolHasher
import com.observer.core.protocol.ProtocolValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VisualSearchProtocolTest {

    @Test
    fun protocolPassesValidation() {
        assertTrue(ProtocolValidator.validate(VisualSearchProtocol.protocol).isEmpty())
    }

    @Test
    fun hashIsCanonicalAndStable() {
        val first = ProtocolHasher.hash(VisualSearchProtocol.protocol)
        val second = ProtocolHasher.hash(VisualSearchProtocol.protocol)
        assertEquals(first, second)
        assertTrue(first.matches(Regex("^[0-9a-f]{64}$")))
        assertEquals(first, VisualSearchProtocol.protocol.protocolHash.value)
    }

    @Test
    fun designDeclaresTheSearchParameters() {
        val parameters = VisualSearchProtocol.protocol.design.parameters
        assertEquals("6,12,18", parameters["setSizes"])
        assertEquals("20", parameters["trialsPerCell"])
        assertEquals(120, VisualSearchProtocol.protocol.design.mainTrialCount)
        assertEquals(60, VisualSearchProtocol.protocol.design.conditionCounts["PRESENT"])
        assertEquals(60, VisualSearchProtocol.protocol.design.conditionCounts["ABSENT"])
        assertEquals(10, VisualSearchProtocol.protocol.scoring.minimumValidPerCell)
    }
}
