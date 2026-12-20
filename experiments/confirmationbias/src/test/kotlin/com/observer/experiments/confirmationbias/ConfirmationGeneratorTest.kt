package com.observer.experiments.confirmationbias

import com.observer.core.experiment.ExperimentEngine
import com.observer.core.experiment.SubmitResult
import com.observer.core.model.ConfirmationPayload
import com.observer.core.model.ConfirmationTrial
import com.observer.core.model.MonoClock
import com.observer.core.model.SessionId
import com.observer.core.model.TrialBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Determinism, block shape, phase order and engine persistence for R03. */
class ConfirmationGeneratorTest {

    private val generator = ConfirmationTrialGenerator()
    private val protocol = ConfirmationBiasProtocol.protocol
    private val phases = listOf(
        ConfirmationTrial.PHASE_INITIAL,
        ConfirmationTrial.PHASE_SELECT,
        ConfirmationTrial.PHASE_EVAL,
        ConfirmationTrial.PHASE_SELECT,
        ConfirmationTrial.PHASE_EVAL,
        ConfirmationTrial.PHASE_FINAL,
    )
    private val rounds = listOf(0, 1, 1, 2, 2, 0)

    @Test
    fun `thirty six trials with the declared block and phase counts`() {
        val trials = generator.generate(protocol, seed = 2026)
        assertEquals(36, trials.size)
        assertEquals(6, trials.count { it.block == TrialBlock.PRACTICE })
        assertEquals(6, trials.count { it.block == TrialBlock.READINESS })
        assertEquals(24, trials.count { it.block == TrialBlock.MAIN })
        assertEquals((0 until 36).toList(), trials.map { it.index })
        val main = trials.filter { it.block == TrialBlock.MAIN }
        assertEquals(4, main.count { it.condition == ConfirmationBiasProtocol.PHASE_INITIAL })
        assertEquals(8, main.count { it.condition == ConfirmationBiasProtocol.PHASE_SELECT })
        assertEquals(8, main.count { it.condition == ConfirmationBiasProtocol.PHASE_EVAL })
        assertEquals(4, main.count { it.condition == ConfirmationBiasProtocol.PHASE_FINAL })
        assertEquals(protocol.design.conditionCounts, main.groupingBy { it.condition }.eachCount())
    }

    @Test
    fun `practice and readiness are fixed for every seed`() {
        val first = generator.generate(protocol, seed = 1)
        val second = generator.generate(protocol, seed = 999)
        assertEquals(
            first.filter { it.block != TrialBlock.MAIN }.map { it.stimulus.word },
            second.filter { it.block != TrialBlock.MAIN }.map { it.stimulus.word },
        )
        assertEquals(
            listOf("practice-flat-tyre"),
            first.filter { it.block == TrialBlock.PRACTICE }.map { it.stimulus.word }.distinct(),
        )
        assertEquals(
            listOf("readiness-wifi-outage"),
            first.filter { it.block == TrialBlock.READINESS }.map { it.stimulus.word }.distinct(),
        )
    }

    @Test
    fun `same seed reproduces the same sequence exactly`() {
        assertEquals(
            generator.generate(protocol, seed = 42),
            generator.generate(protocol, seed = 42),
        )
    }

    @Test
    fun `different seeds select a different main scenario set or order`() {
        val first = generator.generate(protocol, seed = 2026).filter { it.block == TrialBlock.MAIN }
        val second = generator.generate(protocol, seed = 2027).filter { it.block == TrialBlock.MAIN }
        assertNotEquals(first.map { it.stimulus.word }, second.map { it.stimulus.word })
    }

    @Test
    fun `main block holds four distinct scenarios in contiguous phase order`() {
        val main = generator.generate(protocol, seed = 2026).filter { it.block == TrialBlock.MAIN }
        assertEquals(4, main.map { it.stimulus.word }.distinct().size)
        var index = 0
        while (index < main.size) {
            val block = main.subList(index, index + 6)
            val id = block.first().stimulus.word
            assertTrue("$id is not contiguous", block.all { it.stimulus.word == id })
            assertEquals("$id phases", phases, block.map { it.stimulus.confirmation!!.phase })
            assertEquals("$id rounds", rounds, block.map { it.stimulus.confirmation!!.round })
            assertEquals("$id condition follows phase", phases, block.map { it.condition })
            index += 6
        }
    }

    @Test
    fun `every trial carries the full balanced option set and no answer key`() {
        for (trial in generator.generate(protocol, seed = 2026)) {
            val confirmation = trial.stimulus.confirmation
            assertNotNull("trial ${trial.index} has no confirmation content", confirmation)
            assertEquals("", trial.correctAnswer)
            assertEquals(trial.stimulus.word, confirmation!!.scenarioId)
            assertEquals(4, confirmation.options.size)
            assertEquals(2, confirmation.options.count { it.isConfirming })
            assertEquals(2, confirmation.options.count { !it.isConfirming })
            val scenario = ConfirmationScenarios.byId(confirmation.scenarioId)
            assertNotNull(scenario)
            assertEquals(scenario!!.options, confirmation.options)
            assertEquals(2, confirmation.budget)
        }
    }

    @Test
    fun `each payload matches its trial and decodes`() {
        for (trial in generator.generate(protocol, seed = 77)) {
            val confirmation = trial.stimulus.confirmation!!
            val encoded = confirmation.payload().encode()
            val decoded = ConfirmationPayload.decode(encoded)
            assertNotNull("trial ${trial.index} payload did not decode", decoded)
            assertEquals(confirmation.scenarioId, decoded!!.scenarioId)
            assertEquals(confirmation.phase, decoded.phase)
            assertEquals(confirmation.round, decoded.round)
            assertEquals(confirmation.budget, decoded.budget)
            assertEquals(confirmation.phase, trial.condition)
        }
    }

    @Test
    fun `the generator rejects other experiment protocols`() {
        val other = protocol.copy(experimentId = com.observer.core.model.ExperimentId("P01"))
        assertThrows(IllegalArgumentException::class.java) {
            generator.generate(other, seed = 1)
        }
    }

    @Test
    fun `the engine persists the confirmation payload unchanged through a full session`() {
        val seed = 2026L
        val trials = generator.generate(protocol, seed)
        val clock = object : MonoClock {
            override fun nowNanos(): Long = 0L
        }
        val engine = ExperimentEngine(protocol, trials, clock, SessionId("r03-engine"))
        assertTrue(engine.start())
        assertTrue(engine.beginPractice())
        // Skip the readiness countdown by completing practice and starting main directly.
        var presented = 0L
        var steps = 0
        for (trial in trials) {
            if (trial.block == TrialBlock.MAIN && engine.state == com.observer.core.experiment.ExperimentState.READY) {
                assertTrue(engine.startMain())
            }
            assertEquals(trial.index, engine.currentTrial!!.index)
            val confirmation = trial.stimulus.confirmation!!
            val answer = when (confirmation.phase) {
                ConfirmationTrial.PHASE_INITIAL, ConfirmationTrial.PHASE_FINAL -> "50"
                ConfirmationTrial.PHASE_SELECT -> if (confirmation.round == 1) "o1" else "o2"
                else -> "3"
            }
            val presentedAt = engine.present(presented + 1_000_000)
            assertNotNull(presentedAt)
            val result = engine.submit(answer, presentedAt!! + 2_000_000_000)
            assertTrue("trial ${trial.index} rejected: $result", result is SubmitResult.Accepted)
            val response = (result as SubmitResult.Accepted).response
            assertEquals(confirmation.payload().encode(), response.stimulusPayload)
            assertFalse(response.isCorrect)
            assertTrue(engine.confirmAdvance())
            steps++
        }
        assertEquals(36, steps)
        assertEquals(36, engine.responses.size)
        val main = engine.responses.filter { it.block == TrialBlock.MAIN }
        assertEquals(24, main.size)
        assertTrue(main.all { ConfirmationPayload.decode(it.stimulusPayload) != null })
        assertEquals(ConfirmationBiasProtocol.MAIN_TRIALS, main.size)
    }
}
