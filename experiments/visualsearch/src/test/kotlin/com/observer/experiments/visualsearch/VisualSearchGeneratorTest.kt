package com.observer.experiments.visualsearch

import com.observer.core.model.SearchLayout
import com.observer.core.model.TrialBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VisualSearchGeneratorTest {

    private val generator = VisualSearchTrialGenerator()
    private val protocol = VisualSearchProtocol.protocol

    @Test
    fun blockCountsMatchTheProtocol() {
        val trials = generator.generate(protocol, seed = 7)
        assertEquals(132, trials.size)
        assertEquals(8, trials.count { it.block == TrialBlock.PRACTICE })
        assertEquals(4, trials.count { it.block == TrialBlock.READINESS })
        assertEquals(120, trials.count { it.block == TrialBlock.MAIN })
        assertEquals((0 until 132).toList(), trials.map { it.index })
    }

    @Test
    fun mainCellsAreBalanced() {
        val main = generator.generate(protocol, seed = 7).filter { it.block == TrialBlock.MAIN }
        for (condition in listOf(VisualSearchProtocol.PRESENT, VisualSearchProtocol.ABSENT)) {
            for (size in VisualSearchProtocol.SET_SIZES) {
                assertEquals(
                    "$condition/$size",
                    20,
                    main.count { it.condition == condition && it.stimulus.search?.setSize == size },
                )
            }
        }
        assertEquals(60, main.count { it.condition == VisualSearchProtocol.PRESENT })
        assertEquals(60, main.count { it.condition == VisualSearchProtocol.ABSENT })
    }

    @Test
    fun generationIsReproducible() {
        assertEquals(
            generator.generate(protocol, seed = 99),
            generator.generate(protocol, seed = 99),
        )
        assertNotEquals(
            generator.generate(protocol, seed = 99),
            generator.generate(protocol, seed = 100),
        )
    }

    @Test
    fun layoutMatchesTheCondition() {
        for (trial in generator.generate(protocol, seed = 5)) {
            val layout = requireNotNull(trial.stimulus.search)
            assertEquals(trial.condition == VisualSearchProtocol.PRESENT, layout.targetPresent)
            assertEquals(layout.setSize, layout.items.size)
            assertEquals(layout.setSize, layout.items.distinctBy { it.x to it.y }.size)
            assertEquals(if (layout.targetPresent) 1 else 0, layout.items.count { it.isTarget })
            assertTrue(layout.items.all { it.x > 0f && it.x < 1f && it.y > 0f && it.y < 1f })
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
        val layout = requireNotNull(
            generator.generate(protocol, seed = 11).first { it.block == TrialBlock.MAIN }.stimulus.search,
        )
        val encoded = layout.encode()
        val decoded = requireNotNull(SearchLayout.decode(encoded))
        assertEquals(layout.setSize, decoded.setSize)
        assertEquals(layout.targetPresent, decoded.targetPresent)
        assertEquals(layout.items.size, decoded.items.size)
        for (position in layout.items.indices) {
            assertEquals(layout.items[position].x, decoded.items[position].x, 0.0001f)
            assertEquals(layout.items[position].y, decoded.items[position].y, 0.0001f)
            assertEquals(layout.items[position].isTarget, decoded.items[position].isTarget)
        }
        assertFalse(encoded.isBlank())
    }
}
