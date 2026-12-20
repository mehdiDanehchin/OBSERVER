package com.observer.experiments.registry

import com.observer.core.model.BayesTrial
import com.observer.core.model.TrialBlock
import com.observer.core.protocol.ProtocolValidator
import com.observer.experiments.bayes.BayesProtocol
import com.observer.experiments.bayes.BayesTrialGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** R02 registration, validation and generator wiring. */
class R02RegistryTest {

    private val registry = ObserverExperiments.default()

    @Test
    fun `r02 is registered with its analysis id and no presentation geometry`() {
        val entry = registry.require("R02")
        assertEquals("R02", entry.protocol.experimentId.value)
        assertEquals("1.0.0", entry.protocol.protocolVersion.value)
        assertEquals("R02.bayes.v1", entry.analysisId)
        assertEquals(ObserverExperiments.BAYES_ANALYSIS, entry.analysisId)
        assertEquals(BayesProtocol.protocol, entry.protocol)
        assertNull("R02 renders text, not geometry", entry.itemGeometry)
    }

    @Test
    fun `the r02 protocol passes the shared validator`() {
        val issues = ProtocolValidator.validate(BayesProtocol.protocol)
        assertTrue("validator issues: $issues", issues.isEmpty())
        assertTrue(ProtocolValidator.isValid(BayesProtocol.protocol))
    }

    @Test
    fun `the registered generator reproduces the declared block counts`() {
        val entry = registry.require("R02")
        val trials = entry.generator.generate(entry.protocol, seed = 2026)
        assertEquals(entry.protocol.totalTrials, trials.size)
        assertEquals(4, trials.count { it.block == TrialBlock.PRACTICE })
        assertEquals(2, trials.count { it.block == TrialBlock.READINESS })
        assertEquals(12, trials.count { it.block == TrialBlock.MAIN })
        assertEquals(
            entry.protocol.design.conditionCounts,
            trials.filter { it.block == TrialBlock.MAIN }.groupingBy { it.condition }.eachCount(),
        )
        for (trial in trials) {
            val bayes = trial.stimulus.bayes
            assertNotNull("trial ${trial.index} has no bayes content", bayes)
            assertTrue(trial.correctAnswer.isNotEmpty())
            assertEquals(trial.condition, bayes!!.family)
        }
    }

    @Test
    fun `the main sequence contains two scenarios from each family`() {
        val trials = registry.require("R02").generator
            .generate(BayesProtocol.protocol, seed = 99)
            .filter { it.block == TrialBlock.MAIN }
        assertEquals(6, trials.map { it.stimulus.word }.distinct().size)
        assertEquals(2, trials.map { it.stimulus.word }.distinct()
            .count { id -> BayesProtocol.INCREASING in trials.filter { it.stimulus.word == id }.map { it.condition } })
        assertEquals(2, trials.map { it.stimulus.word }.distinct()
            .count { id -> BayesProtocol.DECREASING in trials.filter { it.stimulus.word == id }.map { it.condition } })
        assertEquals(2, trials.map { it.stimulus.word }.distinct()
            .count { id -> BayesProtocol.MIXED in trials.filter { it.stimulus.word == id }.map { it.condition } })
        assertTrue(trials.all { it.stimulus.bayes is BayesTrial })
    }

    @Test
    fun `the registered generator is the r02 generator and rejects other protocols`() {
        val entry = registry.require("R02")
        assertTrue(entry.generator is BayesTrialGenerator)
        val p01 = registry.require("P01")
        assertThrows(IllegalArgumentException::class.java) {
            entry.generator.generate(p01.protocol, seed = 1)
        }
    }

    @Test
    fun `a duplicate r02 version is rejected`() {
        val entry = registry.require("R02")
        val issues = ExperimentRegistry.inspect(listOf(entry, entry))
        val duplicate = issues.filterIsInstance<RegistryIssue.DuplicateVersion>().single()
        assertEquals("R02", duplicate.experimentId)
        assertEquals("1.0.0", duplicate.version)
        assertThrows(ExperimentRegistryException::class.java) {
            ExperimentRegistry.of(entry, entry)
        }
    }

    @Test
    fun `r02 does not disturb the p01 to p05 or r01 identities`() {
        for (id in listOf("P01", "P02", "P03", "P04", "P05", "R01")) {
            val entry = registry.require(id)
            assertEquals(
                "$id analysis id changed",
                when (id) {
                    "P01" -> "P01.stroop.v1"
                    "P02" -> "P02.visualsearch.v1"
                    "P03" -> "P03.signaldetection.v1"
                    "P04" -> "P04.changedetection.v1"
                    "P05" -> "P05.capture.v1"
                    else -> "R01.baserate.v1"
                },
                entry.analysisId,
            )
            assertTrue("$id protocol hash must stay 64 hex", entry.protocol.protocolHash.value.matches(Regex("^[0-9a-f]{64}$")))
        }
    }
}
