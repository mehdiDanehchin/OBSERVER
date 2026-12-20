package com.observer.experiments.registry

import com.observer.core.model.TrialBlock
import com.observer.core.protocol.ProtocolValidator
import com.observer.experiments.baserate.BaseRateProtocol
import com.observer.experiments.baserate.BaseRateTrialGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** R01 registration, validation and generator wiring. */
class R01RegistryTest {

    private val registry = ObserverExperiments.default()

    @Test
    fun `r01 is registered with its analysis id and no presentation geometry`() {
        val entry = registry.require("R01")
        assertEquals("R01", entry.protocol.experimentId.value)
        assertEquals("1.0.0", entry.protocol.protocolVersion.value)
        assertEquals("R01.baserate.v1", entry.analysisId)
        assertEquals(ObserverExperiments.BASE_RATE_ANALYSIS, entry.analysisId)
        assertEquals(BaseRateProtocol.protocol, entry.protocol)
        assertNull("R01 renders text, not geometry", entry.itemGeometry)
    }

    @Test
    fun `the r01 protocol passes the shared validator`() {
        val issues = ProtocolValidator.validate(BaseRateProtocol.protocol)
        assertTrue("validator issues: $issues", issues.isEmpty())
        assertTrue(ProtocolValidator.isValid(BaseRateProtocol.protocol))
    }

    @Test
    fun `the registered generator reproduces the declared block counts`() {
        val entry = registry.require("R01")
        val trials = entry.generator.generate(entry.protocol, seed = 2026)
        assertEquals(entry.protocol.totalTrials, trials.size)
        assertEquals(3, trials.count { it.block == TrialBlock.PRACTICE })
        assertEquals(2, trials.count { it.block == TrialBlock.READINESS })
        assertEquals(12, trials.count { it.block == TrialBlock.MAIN })
        assertEquals(
            entry.protocol.design.conditionCounts,
            trials.filter { it.block == TrialBlock.MAIN }.groupingBy { it.condition }.eachCount(),
        )
        for (trial in trials) {
            assertNotNull("trial ${trial.index} has no reasoning content", trial.stimulus.reasoning)
            assertTrue(trial.correctAnswer.isNotEmpty())
        }
    }

    @Test
    fun `the registered generator is the r01 generator and rejects other protocols`() {
        val entry = registry.require("R01")
        assertTrue(entry.generator is BaseRateTrialGenerator)
        val p01 = registry.require("P01")
        assertThrows(IllegalArgumentException::class.java) {
            entry.generator.generate(p01.protocol, seed = 1)
        }
    }

    @Test
    fun `a duplicate r01 version is rejected`() {
        val entry = registry.require("R01")
        val issues = ExperimentRegistry.inspect(listOf(entry, entry))
        val duplicate = issues.filterIsInstance<RegistryIssue.DuplicateVersion>().single()
        assertEquals("R01", duplicate.experimentId)
        assertEquals("1.0.0", duplicate.version)
        assertThrows(ExperimentRegistryException::class.java) {
            ExperimentRegistry.of(entry, entry)
        }
    }

    @Test
    fun `r01 does not disturb the p01 to p05 identities`() {
        for (id in listOf("P01", "P02", "P03", "P04", "P05")) {
            val entry = registry.require(id)
            assertEquals(
                "$id analysis id changed",
                when (id) {
                    "P01" -> "P01.stroop.v1"
                    "P02" -> "P02.visualsearch.v1"
                    "P03" -> "P03.signaldetection.v1"
                    "P04" -> "P04.changedetection.v1"
                    else -> "P05.capture.v1"
                },
                entry.analysisId,
            )
            assertTrue("$id protocol hash must stay 64 hex", entry.protocol.protocolHash.value.matches(Regex("^[0-9a-f]{64}$")))
        }
    }
}
