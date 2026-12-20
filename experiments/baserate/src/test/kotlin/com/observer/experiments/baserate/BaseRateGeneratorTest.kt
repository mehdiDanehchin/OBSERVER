package com.observer.experiments.baserate

import com.observer.core.experiment.ExperimentEngine
import com.observer.core.experiment.SubmitResult
import com.observer.core.model.MonoClock
import com.observer.core.model.ReasoningPayload
import com.observer.core.model.SessionId
import com.observer.core.model.TrialBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Determinism and shape tests for the R01 generator.
 *
 * Selection is a hash order, so every assertion here is exact: the same seed must reproduce the
 * same item set, option order and condition sequence on any machine.
 */
class BaseRateGeneratorTest {

    private val generator = BaseRateTrialGenerator()
    private val protocol = BaseRateProtocol.protocol

    @Test
    fun `seventeen trials with the approved block counts`() {
        val trials = generator.generate(protocol, seed = 2026)
        assertEquals(17, trials.size)
        assertEquals(3, trials.count { it.block == TrialBlock.PRACTICE })
        assertEquals(2, trials.count { it.block == TrialBlock.READINESS })
        assertEquals(12, trials.count { it.block == TrialBlock.MAIN })
        assertEquals((0 until 17).toList(), trials.map { it.index })
    }

    @Test
    fun `main block is balanced across the two families`() {
        val main = generator.generate(protocol, seed = 7).filter { it.block == TrialBlock.MAIN }
        assertEquals(6, main.count { it.condition == BaseRateProtocol.CONFLICTING })
        assertEquals(6, main.count { it.condition == BaseRateProtocol.ALIGNED })
    }

    @Test
    fun `same seed reproduces the same sequence exactly`() {
        val first = generator.generate(protocol, seed = 42)
        val second = generator.generate(protocol, seed = 42)
        assertEquals(first, second)
        assertEquals(first.map { it.stimulus.word }, second.map { it.stimulus.word })
        assertEquals(
            first.map { it.stimulus.reasoning?.options },
            second.map { it.stimulus.reasoning?.options },
        )
    }

    @Test
    fun `different seeds select a different item set and order`() {
        val first = generator.generate(protocol, seed = 2026)
        val second = generator.generate(protocol, seed = 2027)
        assertNotEquals(
            first.map { it.stimulus.word },
            second.map { it.stimulus.word },
        )
        val firstSet = first.drop(5).map { it.stimulus.word }.toSet()
        val secondSet = second.drop(5).map { it.stimulus.word }.toSet()
        assertNotEquals("two seeds must not select identical main items", firstSet, secondSet)
    }

    @Test
    fun `main items are unique and drawn from the declared pools`() {
        val main = generator.generate(protocol, seed = 11).filter { it.block == TrialBlock.MAIN }
        assertEquals(12, main.map { it.stimulus.word }.distinct().size)
        val conflictingIds = BaseRateScenarios.conflictingPool.map { it.scenarioId }.toSet()
        val alignedIds = BaseRateScenarios.alignedPool.map { it.scenarioId }.toSet()
        for (trial in main) {
            val id = trial.stimulus.word
            if (trial.condition == BaseRateProtocol.CONFLICTING) {
                assertTrue("$id is not in the conflicting pool", id in conflictingIds)
            } else {
                assertTrue("$id is not in the aligned pool", id in alignedIds)
            }
        }
    }

    @Test
    fun `practice and readiness are fixed across seeds`() {
        val first = generator.generate(protocol, seed = 1).take(5).map { it.stimulus.word }
        val second = generator.generate(protocol, seed = 999_999).take(5).map { it.stimulus.word }
        assertEquals(first, second)
        assertEquals(
            BaseRateScenarios.practiceTrials.map { it.scenarioId } +
                BaseRateScenarios.readinessTrials.map { it.scenarioId },
            first,
        )
    }

    @Test
    fun `condition runs never exceed the protocol limit`() {
        for (seed in listOf(1L, 2L, 3L, 2026L, 2027L, -5L)) {
            val main = generator.generate(protocol, seed).filter { it.block == TrialBlock.MAIN }
            var last: String? = null
            var run = 0
            for (trial in main) {
                if (trial.condition == last) {
                    run++
                    assertTrue(
                        "seed $seed produced a run of $run ${trial.condition} trials",
                        run <= protocol.design.maxConsecutiveSameCondition,
                    )
                } else {
                    last = trial.condition
                    run = 1
                }
            }
        }
    }

    @Test
    fun `every trial carries a decodable payload that matches its answer`() {
        for (trial in generator.generate(protocol, seed = 2026)) {
            val reasoning = trial.stimulus.reasoning!!
            assertEquals(reasoning.scenarioId, trial.stimulus.word)
            val payload = ReasoningPayload.decode(reasoning.payload().encode())
            assertNotNull("trial ${trial.index} payload does not decode", payload)
            assertEquals(reasoning.correctOption.toString(), trial.correctAnswer)
            assertEquals(reasoning.correctOption, payload!!.correctOption)
            assertEquals(reasoning.options, payload.options)
            assertEquals(reasoning.family, trial.condition)
            assertEquals(reasoning.options.toSet(), payload.options.toSet())
        }
    }

    @Test
    fun `the displayed option order is a permutation that varies with the seed`() {
        val first = generator.generate(protocol, seed = 2026).filter { it.block == TrialBlock.MAIN }
        val second = generator.generate(protocol, seed = 777).filter { it.block == TrialBlock.MAIN }
        for (trial in first) {
            val reasoning = trial.stimulus.reasoning!!
            assertEquals(4, reasoning.options.distinct().size)
            assertTrue(reasoning.correctOption in reasoning.options)
            val catalog = BaseRateScenarios.byId(reasoning.scenarioId)!!
            assertEquals(catalog.options.toSet(), reasoning.options.toSet())
        }
        assertNotEquals(
            "option order must not be a fixed ascending list across seeds",
            first.associate { it.stimulus.word to it.stimulus.reasoning!!.options },
            second.associate { it.stimulus.word to it.stimulus.reasoning!!.options },
        )
    }

    @Test
    fun `generator rejects a protocol from another experiment`() {
        val other = protocol.copy(
            experimentId = com.observer.core.model.ExperimentId("P01"),
        )
        assertThrows(IllegalArgumentException::class.java) { generator.generate(other, 1) }
    }

    @Test
    fun `the engine persists the reasoning payload through submit and advance`() {
        val trials = generator.generate(protocol, seed = 2026)
        val engine = ExperimentEngine(
            protocol = protocol,
            trials = trials,
            clock = object : MonoClock {
                override fun nowNanos(): Long = 0L
            },
            sessionId = SessionId("session-r01"),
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
        assertTrue("P05-style payload must be non-empty", stored.stimulusPayload.startsWith("v1|scenario="))
        val payload = ReasoningPayload.decode(stored.stimulusPayload)
        assertNotNull(payload)
        assertEquals(trial.stimulus.word, payload!!.scenarioId)
        assertEquals(trial.correctAnswer, payload.correctOption.toString())
        assertTrue(stored.isCorrect)
    }
}
