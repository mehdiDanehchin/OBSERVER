package com.observer.experiments.registry

import com.observer.core.model.ConfirmationTrial
import com.observer.core.model.TrialBlock
import com.observer.core.protocol.ProtocolValidator
import com.observer.experiments.confirmationbias.ConfirmationBiasProtocol
import com.observer.experiments.confirmationbias.ConfirmationTrialGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** R03 registration, validation and generator wiring. */
class R03RegistryTest {

    private val registry = ObserverExperiments.default()

    @Test
    fun `r03 is registered with its analysis id and no presentation geometry`() {
        val entry = registry.require("R03")
        assertEquals("R03", entry.protocol.experimentId.value)
        assertEquals("1.0.0", entry.protocol.protocolVersion.value)
        assertEquals("R03.confirmationbias.v1", entry.analysisId)
        assertEquals(ObserverExperiments.CONFIRMATION_ANALYSIS, entry.analysisId)
        assertEquals(ConfirmationBiasProtocol.protocol, entry.protocol)
        assertNull("R03 renders text, not geometry", entry.itemGeometry)
    }

    @Test
    fun `the r03 protocol passes the shared validator`() {
        val issues = ProtocolValidator.validate(ConfirmationBiasProtocol.protocol)
        assertTrue("validator issues: $issues", issues.isEmpty())
        assertTrue(ProtocolValidator.isValid(ConfirmationBiasProtocol.protocol))
    }

    @Test
    fun `the registered generator reproduces the declared block counts`() {
        val entry = registry.require("R03")
        val trials = entry.generator.generate(entry.protocol, seed = 2026)
        assertEquals(entry.protocol.totalTrials, trials.size)
        assertEquals(36, trials.size)
        assertEquals(6, trials.count { it.block == TrialBlock.PRACTICE })
        assertEquals(6, trials.count { it.block == TrialBlock.READINESS })
        assertEquals(24, trials.count { it.block == TrialBlock.MAIN })
        assertEquals(
            entry.protocol.design.conditionCounts,
            trials.filter { it.block == TrialBlock.MAIN }.groupingBy { it.condition }.eachCount(),
        )
        for (trial in trials) {
            val confirmation = trial.stimulus.confirmation
            assertNotNull("trial ${trial.index} has no confirmation content", confirmation)
            assertEquals("", trial.correctAnswer)
            assertEquals(trial.condition, confirmation!!.phase)
            assertEquals(ConfirmationBiasProtocol.SELECTION_BUDGET, confirmation.budget)
        }
    }

    @Test
    fun `the main sequence holds four scenarios of six ordered phases`() {
        val trials = registry.require("R03").generator
            .generate(ConfirmationBiasProtocol.protocol, seed = 99)
            .filter { it.block == TrialBlock.MAIN }
        assertEquals(4, trials.map { it.stimulus.word }.distinct().size)
        val groups = trials.groupBy { it.stimulus.word }
        for ((id, group) in groups) {
            assertEquals("$id must have six phases", 6, group.size)
            assertEquals(
                listOf("INITIAL", "SELECT", "EVAL", "SELECT", "EVAL", "FINAL"),
                group.map { it.stimulus.confirmation!!.phase },
            )
            assertEquals(listOf(0, 1, 1, 2, 2, 0), group.map { it.stimulus.confirmation!!.round })
        }
    }

    @Test
    fun `every main scenario offers the balanced four options`() {
        val trials = registry.require("R03").generator
            .generate(ConfirmationBiasProtocol.protocol, seed = 5)
            .filter { it.block == TrialBlock.MAIN }
        for (trial in trials) {
            val confirmation = trial.stimulus.confirmation!!
            assertEquals(4, confirmation.options.size)
            assertEquals(2, confirmation.options.count { it.isConfirming })
            assertEquals(2, confirmation.options.count { !it.isConfirming })
            assertEquals(1, confirmation.options.count { it.isConfirming && it.isStrong })
            assertEquals(1, confirmation.options.count { it.isConfirming && !it.isStrong })
            assertEquals(1, confirmation.options.count { !it.isConfirming && it.isStrong })
            assertEquals(1, confirmation.options.count { !it.isConfirming && !it.isStrong })
            assertTrue(confirmation.options.all { it.labelFa.isNotBlank() && it.findingEn.isNotBlank() })
        }
    }

    @Test
    fun `the registered generator is the r03 generator and rejects other protocols`() {
        val entry = registry.require("R03")
        assertTrue(entry.generator is ConfirmationTrialGenerator)
        val p01 = registry.require("P01")
        assertThrows(IllegalArgumentException::class.java) {
            entry.generator.generate(p01.protocol, seed = 1)
        }
    }

    @Test
    fun `a duplicate r03 version is rejected`() {
        val entry = registry.require("R03")
        val issues = ExperimentRegistry.inspect(listOf(entry, entry))
        val duplicate = issues.filterIsInstance<RegistryIssue.DuplicateVersion>().single()
        assertEquals("R03", duplicate.experimentId)
        assertEquals("1.0.0", duplicate.version)
        assertThrows(ExperimentRegistryException::class.java) {
            ExperimentRegistry.of(entry, entry)
        }
    }

    @Test
    fun `r03 does not disturb the p01 to p05 or r01 r02 identities`() {
        for (id in listOf("P01", "P02", "P03", "P04", "P05", "R01", "R02")) {
            val entry = registry.require(id)
            assertEquals(
                "$id analysis id changed",
                when (id) {
                    "P01" -> "P01.stroop.v1"
                    "P02" -> "P02.visualsearch.v1"
                    "P03" -> "P03.signaldetection.v1"
                    "P04" -> "P04.changedetection.v1"
                    "P05" -> "P05.capture.v1"
                    "R01" -> "R01.baserate.v1"
                    else -> "R02.bayes.v1"
                },
                entry.analysisId,
            )
            assertTrue(
                "$id protocol hash must stay 64 hex",
                entry.protocol.protocolHash.value.matches(Regex("^[0-9a-f]{64}$")),
            )
        }
        val r03 = registry.require("R03")
        assertEquals(
            ConfirmationTrial.PHASE_SELECT,
            ConfirmationBiasProtocol.PHASE_SELECT,
        )
        assertTrue(r03.protocol.design.conditionCounts.values.sum() == r03.protocol.design.mainTrialCount)
    }
}
