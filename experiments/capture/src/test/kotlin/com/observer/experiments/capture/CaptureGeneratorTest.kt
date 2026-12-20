package com.observer.experiments.capture

import com.observer.core.model.CaptureLayout
import com.observer.core.model.CaptureRole
import com.observer.core.model.CaptureShape
import com.observer.core.model.ExperimentProtocol
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * P-03 … P-13 — the generator contract: counts, balance, run limits, shape/role rules,
 * separation, determinism and loud failure.
 */
class CaptureGeneratorTest {

    private val protocol = CaptureProtocol.protocol
    private val generator = CaptureTrialGenerator()
    private val trials: List<TrialSpec> = generator.generate(protocol, 2026L)

    private fun layoutOf(trial: TrialSpec): CaptureLayout =
        trial.stimulus.capture ?: error("trial ${trial.index} has no capture layout")

    @Test
    fun blockCountsAreTwelveEightOneTwenty() {
        assertEquals(140, trials.size)
        assertEquals(12, trials.count { it.block == TrialBlock.PRACTICE })
        assertEquals(8, trials.count { it.block == TrialBlock.READINESS })
        assertEquals(120, trials.count { it.block == TrialBlock.MAIN })
        assertEquals((0 until 140).toList(), trials.map { it.index })
    }

    @Test
    fun cellsAreBalancedWithinEveryBlock() {
        val perCell = mapOf(
            TrialBlock.PRACTICE to 3,
            TrialBlock.READINESS to 2,
            TrialBlock.MAIN to 30,
        )
        for ((block, expected) in perCell) {
            val inBlock = trials.filter { it.block == block }
            for (condition in CaptureProtocol.CONDITIONS) {
                assertEquals(
                    "$block/$condition",
                    expected,
                    inBlock.count { it.condition == condition },
                )
            }
        }
    }

    @Test
    fun marginalsAreSixtySixty() {
        val main = trials.filter { it.block == TrialBlock.MAIN }
        assertEquals(60, main.count { CaptureProtocol.targetPresent(it.condition) })
        assertEquals(60, main.count { !CaptureProtocol.targetPresent(it.condition) })
        assertEquals(60, main.count { CaptureProtocol.distractorPresent(it.condition) })
        assertEquals(60, main.count { !CaptureProtocol.distractorPresent(it.condition) })
    }

    @Test
    fun runLimitsHoldForCellsAndBothStates() {
        for (block in TrialBlock.entries) {
            val inBlock = trials.filter { it.block == block }
            assertTrue("$block cell run", maxRun(inBlock.map { it.condition }) <= 3)
            assertTrue(
                "$block target-state run",
                maxRun(inBlock.map { CaptureProtocol.targetPresent(it.condition) }) <= 3,
            )
            assertTrue(
                "$block distractor-state run",
                maxRun(inBlock.map { CaptureProtocol.distractorPresent(it.condition) }) <= 3,
            )
        }
    }

    @Test
    fun targetsAreDiamondsAndOnlyTargetsAre() {
        for (trial in trials) {
            val layout = layoutOf(trial)
            val diamonds = layout.items.filter { it.shape == CaptureShape.DIAMOND }
            if (CaptureProtocol.targetPresent(trial.condition)) {
                assertEquals("trial ${trial.index}", 1, diamonds.size)
                assertEquals(CaptureRole.TARGET, diamonds.single().role)
            } else {
                assertEquals("trial ${trial.index}", 0, diamonds.size)
            }
        }
    }

    @Test
    fun distractorsAreCirclesAndOnlyDistractorsAre() {
        for (trial in trials) {
            val layout = layoutOf(trial)
            val distractors = layout.items.filter { it.role == CaptureRole.DISTRACTOR }
            if (CaptureProtocol.distractorPresent(trial.condition)) {
                assertEquals(1, distractors.size)
                assertEquals(CaptureShape.CIRCLE, distractors.single().shape)
            } else {
                assertEquals(0, distractors.size)
            }
        }
    }

    @Test
    fun rolesAreExclusiveAndFlagsAgreeWithItems() {
        for (trial in trials) {
            val layout = layoutOf(trial)
            val roles = layout.items.map { it.role }
            assertEquals(
                CaptureProtocol.targetPresent(trial.condition),
                layout.targetPresent,
            )
            assertEquals(
                CaptureProtocol.distractorPresent(trial.condition),
                layout.distractorPresent,
            )
            assertEquals(1, roles.count { it == CaptureRole.TARGET } + (if (layout.targetPresent) 0 else 1))
            assertTrue(roles.none { it == CaptureRole.TARGET && it == CaptureRole.DISTRACTOR })
            // The target is never a circle and the distractor is never a diamond.
            assertTrue(layout.items.none { it.role == CaptureRole.TARGET && it.shape == CaptureShape.CIRCLE })
            assertTrue(layout.items.none { it.role == CaptureRole.DISTRACTOR && it.shape == CaptureShape.DIAMOND })
            assertEquals(null, layout.validate())
        }
    }

    @Test
    fun positionsAreUniqueOnGridAndNineItems() {
        for (trial in trials) {
            val layout = layoutOf(trial)
            assertEquals(CaptureLayout.SET_SIZE, layout.items.size)
            assertEquals(layout.items.size, layout.items.map { it.x to it.y }.toSet().size)
            for (item in layout.items) {
                assertTrue("x in range", item.x in 0f..1f)
                assertTrue("y in range", item.y in 0f..1f)
                val (column, row) = layout.slotOf(item)
                    ?: error("trial ${trial.index}: item not on the grid")
                assertEquals((column + 0.5f) / CaptureLayout.GRID_COLUMNS, item.x, 5e-4f)
                assertEquals((row + 0.5f) / CaptureLayout.GRID_ROWS, item.y, 5e-4f)
            }
        }
    }

    @Test
    fun targetAndDistractorAreSeparatedWhenBothPresent() {
        for (trial in trials) {
            val layout = layoutOf(trial)
            if (!(layout.targetPresent && layout.distractorPresent)) continue
            val target = layout.items.single { it.role == CaptureRole.TARGET }
            val distractor = layout.items.single { it.role == CaptureRole.DISTRACTOR }
            val targetSlot = layout.slotOf(target) ?: error("target off grid")
            val distractorSlot = layout.slotOf(distractor) ?: error("distractor off grid")
            val steps = maxOf(
                kotlin.math.abs(targetSlot.first - distractorSlot.first),
                kotlin.math.abs(targetSlot.second - distractorSlot.second),
            )
            assertTrue("trial ${trial.index}: separation $steps", steps >= 2)
        }
    }

    @Test
    fun seedsReproduceIdenticallyAndDifferAcrossSeeds() {
        val seeds = listOf(0L, 1L, 42L, -7L, Long.MAX_VALUE, Long.MIN_VALUE)
        val baseline = seeds.map { generator.generate(protocol, it) }
        assertEquals(baseline, seeds.map { generator.generate(protocol, it) })
        for (index in 1 until seeds.size) {
            assertNotEquals(
                "seed ${seeds[index]} must differ from ${seeds[0]}",
                baseline[0].map { it.condition to it.stimulus.capture?.encode() },
                baseline[index].map { it.condition to it.stimulus.capture?.encode() },
            )
        }
    }

    @Test
    fun generatorFailsLoudlyWhenTheDesignIsInfeasible() {
        val brokenCounts = protocol.copy(
            design = protocol.design.copy(
                conditionCounts = mapOf(
                    CaptureProtocol.TP_DP to 30,
                    CaptureProtocol.TP_DA to 30,
                    CaptureProtocol.TA_DP to 30,
                    CaptureProtocol.TA_DA to 29,
                ),
            ),
        )
        assertThrows(IllegalArgumentException::class.java) {
            CaptureTrialGenerator().generate(brokenCounts, 1L)
        }

        val noPractice = protocol.copy(design = protocol.design.copy(practiceTrialCount = 10))
        assertThrows(IllegalArgumentException::class.java) {
            CaptureTrialGenerator().generate(noPractice, 1L)
        }
    }

    @Test
    fun everyTrialStoresItsAnswerAndPayload() {
        for (trial in trials) {
            assertEquals(
                if (CaptureProtocol.targetPresent(trial.condition)) {
                    CaptureProtocol.RESPONSE_PRESENT
                } else {
                    CaptureProtocol.RESPONSE_ABSENT
                },
                trial.correctAnswer,
            )
            val encoded = layoutOf(trial).encode()
            assertTrue(encoded.startsWith("v1|size=9|"))
            assertFalse(trial.stimulus.capture == null)
        }
    }

    private fun maxRun(values: List<Any>): Int {
        var best = 0
        var current = 0
        var previous: Any? = null
        for (value in values) {
            current = if (value == previous) current + 1 else 1
            previous = value
            if (current > best) best = current
        }
        return best
    }
}
