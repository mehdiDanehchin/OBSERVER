package com.observer.experiments.stroop

import com.observer.core.model.TrialBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StroopGeneratorTest {

    private val generator = StroopTrialGenerator()
    private val protocol = StroopProtocol.protocol

    @Test
    fun `trial counts and condition balance match the protocol`() {
        val trials = generator.generate(protocol, seed = 42L)
        assertEquals(protocol.totalTrials, trials.size)
        assertEquals(12, trials.count { it.block == TrialBlock.PRACTICE })
        assertEquals(8, trials.count { it.block == TrialBlock.READINESS })
        assertEquals(120, trials.count { it.block == TrialBlock.MAIN })
        assertEquals(60, trials.count { it.block == TrialBlock.MAIN && it.condition == StroopProtocol.CONGRUENT })
        assertEquals(60, trials.count { it.block == TrialBlock.MAIN && it.condition == StroopProtocol.INCONGRUENT })
        assertEquals((0 until 140).toList(), trials.map { it.index })
    }

    @Test
    fun `same seed produces the same sequence`() {
        val first = generator.generate(protocol, seed = 7L)
        val second = generator.generate(protocol, seed = 7L)
        assertEquals(first, second)
    }

    @Test
    fun `different seeds produce different sequences`() {
        val first = generator.generate(protocol, seed = 1L)
        val second = generator.generate(protocol, seed = 2L)
        assertNotEquals(first, second)
    }

    @Test
    fun `no condition run is longer than three`() {
        val trials = generator.generate(protocol, seed = 99L)
        var runCondition: String? = null
        var runLength = 0
        for (trial in trials) {
            if (trial.condition == runCondition) {
                runLength++
            } else {
                runCondition = trial.condition
                runLength = 1
            }
            assertTrue("run of $runLength at ${trial.index}", runLength <= 3)
        }
    }

    @Test
    fun `congruent stimuli use the same word and ink`() {
        val trials = generator.generate(protocol, seed = 5L)
        for (trial in trials.filter { it.condition == StroopProtocol.CONGRUENT }) {
            assertEquals(
                PersianColors.of(trial.stimulus.ink),
                trial.stimulus.word,
            )
            assertEquals(trial.stimulus.ink.name, trial.correctAnswer)
        }
    }

    @Test
    fun `incongruent stimuli never use the ink colour as the word`() {
        val trials = generator.generate(protocol, seed = 11L)
        for (trial in trials.filter { it.condition == StroopProtocol.INCONGRUENT }) {
            assertNotEquals(
                PersianColors.of(trial.stimulus.ink),
                trial.stimulus.word,
            )
        }
    }

    @Test
    fun `identical stimulus tuples never repeat back to back`() {
        val trials = generator.generate(protocol, seed = 123L)
        for (i in 1 until trials.size) {
            assertNotEquals(trials[i].stimulus, trials[i - 1].stimulus)
        }
    }
}
