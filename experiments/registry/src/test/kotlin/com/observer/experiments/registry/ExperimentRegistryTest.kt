package com.observer.experiments.registry

import com.observer.core.model.ProtocolHash
import com.observer.core.protocol.ProtocolHasher
import com.observer.experiments.stroop.StroopProtocol
import com.observer.experiments.stroop.StroopTrialGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ExperimentRegistryTest {

    @Test
    fun defaultRegistryContainsStroop() {
        val registry = ObserverExperiments.default()
        val entry = registry.require("P01")
        assertEquals("P01", entry.protocol.experimentId.value)
        assertEquals(StroopProtocol.protocol.protocolHash, entry.protocol.protocolHash)
        assertEquals(ObserverExperiments.STROOP_ANALYSIS, entry.analysisId)
        assertNull(registry.find("P99"))
    }

    @Test
    fun registeredGeneratorStillMatchesTheProtocol() {
        val entry = ObserverExperiments.default().require("P01")
        val first = entry.generator.generate(entry.protocol, seed = 42)
        val second = entry.generator.generate(entry.protocol, seed = 42)
        assertEquals(first, second)
        assertEquals(entry.protocol.totalTrials, first.size)
    }

    @Test
    fun duplicateIdAndVersionIsRejected() {
        val entry = RegisteredExperiment(
            protocol = StroopProtocol.protocol,
            generator = StroopTrialGenerator(),
            analysisId = "P01.stroop.v1",
        )
        val issues = ExperimentRegistry.inspect(listOf(entry, entry))
        assertEquals(1, issues.count { it is RegistryIssue.DuplicateVersion })
        assertThrows(ExperimentRegistryException::class.java) {
            ExperimentRegistry.of(entry, entry)
        }
    }

    @Test
    fun protocolWithBrokenHashIsRejected() {
        val broken = RegisteredExperiment(
            protocol = StroopProtocol.protocol.copy(protocolHash = ProtocolHash("b".repeat(64))),
            generator = StroopTrialGenerator(),
            analysisId = "P01.stroop.v1",
        )
        val issues = ExperimentRegistry.inspect(listOf(broken))
        val invalid = issues.filterIsInstance<RegistryIssue.InvalidProtocol>().single()
        assertTrue(invalid.issues.any { it.code.name == "HASH_MISMATCH" })
    }

    @Test
    fun emptyAnalysisIdIsRejected() {
        val entry = RegisteredExperiment(
            protocol = StroopProtocol.protocol,
            generator = StroopTrialGenerator(),
            analysisId = " ",
        )
        assertTrue(
            ExperimentRegistry.inspect(listOf(entry)).any { it is RegistryIssue.EmptyAnalysisId },
        )
    }

    @Test
    fun highestVersionWinsWhenVersionIsNotGiven() {
        val v1 = RegisteredExperiment(StroopProtocol.protocol, StroopTrialGenerator(), "P01.stroop.v1")
        val draft = StroopProtocol.protocol.copy(
            protocolVersion = com.observer.core.model.ProtocolVersion("1.1.0"),
        )
        val v2Protocol = draft.copy(protocolHash = ProtocolHash(ProtocolHasher.hash(draft)))
        val v2 = RegisteredExperiment(v2Protocol, StroopTrialGenerator(), "P01.stroop.v1")
        val registry = ExperimentRegistry.of(v1, v2)
        assertEquals("1.1.0", registry.require("P01").protocol.protocolVersion.value)
        assertEquals("1.0.0", registry.require("P01", "1.0.0").protocol.protocolVersion.value)
    }

    @Test
    fun analysisForAnExperimentIsIdentifiable() {
        val entry = ObserverExperiments.default().require("P01", "1.0.0")
        assertNotNull(entry)
        assertTrue(entry.analysisId.startsWith("P01."))
        assertTrue(entry.protocol.protocolHash.value == ProtocolHasher.legacyHashFor(entry.protocol))
    }
}
