package com.observer.experiments.signaldetection

import com.observer.core.model.SearchLayout
import com.observer.core.model.TrialBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SignalDetectionGeneratorTest {

    private val generator = SignalDetectionTrialGenerator()
    private val protocol = SignalDetectionProtocol.protocol

    @Test
    fun blockCountsMatchTheProtocol() {
        val trials = generator.generate(protocol, seed = 7)
        assertEquals(140, trials.size)
        assertEquals(12, trials.count { it.block == TrialBlock.PRACTICE })
        assertEquals(8, trials.count { it.block == TrialBlock.READINESS })
        assertEquals(120, trials.count { it.block == TrialBlock.MAIN })
        assertEquals((0 until 140).toList(), trials.map { it.index })
    }

    @Test
    fun mainCellsAreBalanced() {
        val main = generator.generate(protocol, seed = 7).filter { it.block == TrialBlock.MAIN }
        assertEquals(60, main.count { it.condition == SignalDetectionProtocol.SIGNAL_PRESENT })
        assertEquals(60, main.count { it.condition == SignalDetectionProtocol.SIGNAL_ABSENT })
        assertTrue(main.all { it.stimulus.search?.setSize == SignalDetectionProtocol.SET_SIZE })
    }

    @Test
    fun generationIsReproducible() {
        assertEquals(generator.generate(protocol, seed = 99), generator.generate(protocol, seed = 99))
        assertNotEquals(generator.generate(protocol, seed = 99), generator.generate(protocol, seed = 100))
    }

    @Test
    fun layoutMatchesTheCondition() {
        for (trial in generator.generate(protocol, seed = 5)) {
            val layout = trial.stimulus.search!!
            assertEquals(trial.condition == SignalDetectionProtocol.SIGNAL_PRESENT, layout.targetPresent)
            assertEquals(layout.setSize, layout.items.size)
            assertEquals(layout.setSize, layout.items.distinctBy { it.x to it.y }.size)
            assertEquals(if (layout.targetPresent) 1 else 0, layout.items.count { it.isTarget })
        }
    }

    @Test
    fun conditionRunsStayWithinTheProtocolLimit() {
        val main = generator.generate(protocol, seed = 3).filter { it.block == TrialBlock.MAIN }
        var run = 1
        for (position in 1 until main.size) {
            run = if (main[position].condition == main[position - 1].condition) run + 1 else 1
            assertTrue("run at $position", run <= 3)
        }
    }

    @Test
    fun payloadRoundTrips() {
        val layout = generator.generate(protocol, seed = 11).first { it.block == TrialBlock.MAIN }.stimulus.search!!
        val encoded = layout.encode()
        val decoded = SearchLayout.decode(encoded)!!
        assertEquals(layout.setSize, decoded.setSize)
        assertEquals(layout.targetPresent, decoded.targetPresent)
        assertEquals(layout.items.size, decoded.items.size)
        assertFalse(encoded.isBlank())
    }
}
