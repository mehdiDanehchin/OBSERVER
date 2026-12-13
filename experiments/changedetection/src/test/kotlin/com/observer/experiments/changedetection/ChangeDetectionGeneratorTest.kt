package com.observer.experiments.changedetection

import com.observer.core.model.ChangeDetectionLayout
import com.observer.core.model.TrialBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChangeDetectionGeneratorTest {
    private val generator = ChangeDetectionTrialGenerator()
    private val protocol = ChangeDetectionProtocol.protocol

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
        assertEquals(60, main.count { it.condition == ChangeDetectionProtocol.CONDITION_CHANGE })
        assertEquals(60, main.count { it.condition == ChangeDetectionProtocol.CONDITION_NO_CHANGE })
        for (size in ChangeDetectionProtocol.SET_SIZES) {
            assertEquals(20, main.count { it.condition == ChangeDetectionProtocol.CONDITION_CHANGE && it.stimulus.changeDetection?.setSize == size })
            assertEquals(20, main.count { it.condition == ChangeDetectionProtocol.CONDITION_NO_CHANGE && it.stimulus.changeDetection?.setSize == size })
        }
    }

    @Test
    fun generationIsReproducible() {
        assertEquals(generator.generate(protocol, seed = 99), generator.generate(protocol, seed = 99))
        assertNotEquals(generator.generate(protocol, seed = 99), generator.generate(protocol, seed = 100))
    }

    @Test
    fun layoutMatchesTheCondition() {
        for (trial in generator.generate(protocol, seed = 5)) {
            val layout = trial.stimulus.changeDetection!!
            assertEquals(layout.setSize, layout.sample.size)
            assertEquals(layout.setSize, layout.test.size)
            assertEquals(layout.sample.map { it.x to it.y }, layout.test.map { it.x to it.y })
            val sampleColors = layout.sample.map { it.color }
            assertEquals(sampleColors.size, sampleColors.toSet().size)
            if (trial.condition == ChangeDetectionProtocol.CONDITION_CHANGE) {
                assertTrue(layout.changed)
                val changedCount = layout.sample.zip(layout.test).count { (a, b) -> a.color != b.color }
                assertEquals(1, changedCount)
                val changedIndex = layout.sample.zip(layout.test).indexOfFirst { (a, b) -> a.color != b.color }
                val newColor = layout.test[changedIndex].color
                assertTrue(newColor !in sampleColors)
            } else {
                assertFalse(layout.changed)
                assertEquals(layout.sample, layout.test)
            }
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
        val layout = generator.generate(protocol, seed = 11).first { it.block == TrialBlock.MAIN }.stimulus.changeDetection!!
        val encoded = layout.encode()
        val decoded = ChangeDetectionLayout.decode(encoded)!!
        assertEquals(layout.setSize, decoded.setSize)
        assertEquals(layout.changed, decoded.changed)
        assertEquals(layout.changeIndex, decoded.changeIndex)
        assertEquals(layout.sample.size, decoded.sample.size)
        assertEquals(layout.test.size, decoded.test.size)
    }
}