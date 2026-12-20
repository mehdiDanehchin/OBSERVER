package com.observer.experiments.bayes

import com.observer.core.experiment.ExperimentEngine
import com.observer.core.experiment.SubmitResult
import com.observer.core.model.BayesPayload
import com.observer.core.model.MonoClock
import com.observer.core.model.SessionId
import com.observer.core.model.TrialBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Determinism, block shape and engine persistence for R02. */
class BayesGeneratorTest {

    private val generator = BayesTrialGenerator()
    private val protocol = BayesProtocol.protocol

    @Test
    fun `eighteen trials with the declared block counts`() {
        val trials = generator.generate(protocol, seed = 2026)
        assertEquals(18, trials.size)
        assertEquals(4, trials.count { it.block == TrialBlock.PRACTICE })
        assertEquals(2, trials.count { it.block == TrialBlock.READINESS })
        assertEquals(12, trials.count { it.block == TrialBlock.MAIN })
        assertEquals((0 until 18).toList(), trials.map { it.index })
    }

    @Test
    fun `main block has four steps in each family`() {
        val main = generator.generate(protocol, seed = 7).filter { it.block == TrialBlock.MAIN }
        assertEquals(4, main.count { it.condition == BayesProtocol.INCREASING })
        assertEquals(4, main.count { it.condition == BayesProtocol.DECREASING })
        assertEquals(4, main.count { it.condition == BayesProtocol.MIXED })
    }

    @Test
    fun `practice and readiness are fixed for every seed`() {
        val first = generator.generate(protocol, seed = 1)
        val second = generator.generate(protocol, seed = 999)
        assertEquals(
            listOf("practice-flu", "practice-flu", "practice-laptop", "practice-laptop"),
            first.filter { it.block == TrialBlock.PRACTICE }.map { it.stimulus.word },
        )
        assertEquals(
            first.filter { it.block != TrialBlock.MAIN }.map { it.stimulus.word },
            second.filter { it.block != TrialBlock.MAIN }.map { it.stimulus.word },
        )
        assertEquals(
            listOf(1, 2),
            first.filter { it.block == TrialBlock.READINESS }.map { it.stimulus.bayes!!.stepIndex },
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
    fun `different seeds select a different main scenario set`() {
        val first = generator.generate(protocol, seed = 2026).filter { it.block == TrialBlock.MAIN }
        val second = generator.generate(protocol, seed = 2027).filter { it.block == TrialBlock.MAIN }
        assertNotEquals(
            first.map { it.stimulus.word },
            second.map { it.stimulus.word },
        )
        assertNotEquals(
            first.map { it.stimulus.word }.toSet(),
            second.map { it.stimulus.word }.toSet(),
        )
    }

    @Test
    fun `each main scenario appears as two consecutive ordered steps`() {
        val main = generator.generate(protocol, seed = 2026).filter { it.block == TrialBlock.MAIN }
        val groups = main.groupBy { it.stimulus.word }
        assertEquals(6, groups.size)
        for ((id, trials) in groups) {
            assertEquals("$id must have two steps", 2, trials.size)
            assertEquals(listOf(1, 2), trials.map { it.stimulus.bayes!!.stepIndex })
            assertEquals(trials.first().index + 1, trials.last().index)
            assertEquals(trials.first().stimulus.bayes!!.prior, trials.last().stimulus.bayes!!.prior, 0.0)
        }
    }

    @Test
    fun `scenario steps are never interleaved with another scenario`() {
        val main = generator.generate(protocol, seed = 88).filter { it.block == TrialBlock.MAIN }
        var index = 0
        while (index < main.size) {
            val id = main[index].stimulus.word
            assertEquals(id, main[index + 1].stimulus.word)
            index += 2
        }
    }

    @Test
    fun `the first step never contains the second item`() {
        val trials = generator.generate(protocol, seed = 314)
        for (trial in trials) {
            val bayes = trial.stimulus.bayes!!
            assertEquals(bayes.stepIndex, bayes.evidence.size)
            val scenario = BayesScenarios.byId(bayes.scenarioId)!!
            assertEquals(scenario.evidence.take(bayes.stepIndex), bayes.evidence)
        }
    }

    @Test
    fun `answer key and payload agree with the computed posterior`() {
        for (trial in generator.generate(protocol, seed = 2026)) {
            val bayes = trial.stimulus.bayes!!
            val payload = BayesPayload.decode(bayes.payload().encode())
            assertNotNull("trial ${trial.index} payload did not decode", payload)
            assertEquals(bayes.family, trial.condition)
            assertEquals(BayesMath.percent(bayes.normativeProbability).toString(), trial.correctAnswer)
            assertEquals(trial.correctAnswer, BayesMath.percent(payload!!.normativeProbability).toString())
        }
    }

    @Test
    fun `the generated order stays inside the protocol run limit`() {
        val main = generator.generate(protocol, seed = 2026).filter { it.block == TrialBlock.MAIN }
        var run = 0
        var last: String? = null
        for (trial in main) {
            run = if (trial.condition == last) run + 1 else 1
            last = trial.condition
            assertTrue(run <= protocol.design.maxConsecutiveSameCondition)
        }
    }

    @Test
    fun `generator rejects a protocol from another experiment`() {
        val other = protocol.copy(experimentId = com.observer.core.model.ExperimentId("P01"))
        assertThrows(IllegalArgumentException::class.java) { generator.generate(other, 1) }
    }

    @Test
    fun `the engine persists the bayes payload through submit and advance`() {
        val trials = generator.generate(protocol, seed = 2026)
        val engine = ExperimentEngine(
            protocol = protocol,
            trials = trials,
            clock = object : MonoClock {
                override fun nowNanos(): Long = 0L
            },
            sessionId = SessionId("session-r02"),
        )
        assertTrue(engine.start())
        assertTrue(engine.beginPractice())
        val trial = engine.currentTrial!!
        engine.present(1_000_000_000L)
        val result = engine.submit(trial.correctAnswer, 4_500_000_000L)
        assertTrue(result is SubmitResult.Accepted)
        assertTrue(engine.confirmAdvance())

        val stored = engine.responses.single()
        assertEquals(3_500.0, stored.reactionTimeMs!!, 1e-9)
        assertTrue(stored.stimulusPayload.startsWith("v1|scenario="))
        val payload = BayesPayload.decode(stored.stimulusPayload)
        assertNotNull(payload)
        assertEquals(trial.stimulus.word, payload!!.scenarioId)
        assertEquals(1, payload.stepIndex)
        assertEquals(1, payload.evidence.size)
        assertTrue(stored.isCorrect)
    }
}
