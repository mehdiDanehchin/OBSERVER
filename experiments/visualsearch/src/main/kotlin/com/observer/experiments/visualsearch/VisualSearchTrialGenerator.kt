package com.observer.experiments.visualsearch

import com.observer.core.experiment.TrialGenerator
import com.observer.core.model.ExperimentProtocol
import com.observer.core.model.InkColor
import com.observer.core.model.SearchItem
import com.observer.core.model.SearchLayout
import com.observer.core.model.Stimulus
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialSpec
import kotlin.random.Random

/**
 * Deterministic generator for P02.
 *
 * Every cell (condition × set size) gets exactly 20 main trials. The condition order is
 * balanced and no condition runs longer than 3. Positions come from a fixed 6×4 slot grid;
 * the slot list is shuffled with the session seed, so the array is reproducible and the
 * full layout is stored with the response.
 */
class VisualSearchTrialGenerator : TrialGenerator {

    override fun generate(protocol: ExperimentProtocol, seed: Long): List<TrialSpec> {
        require(protocol.experimentId.value == VisualSearchProtocol.EXPERIMENT_ID) {
            "generator does not support ${protocol.experimentId.value}"
        }
        val random = Random(seed)
        val trials = mutableListOf<TrialSpec>()
        var index = 0

        fun add(block: TrialBlock, condition: String, setSize: Int) {
            val layout = layout(condition == VisualSearchProtocol.PRESENT, setSize, random)
            trials += TrialSpec(
                index = index++,
                block = block,
                condition = condition,
                stimulus = Stimulus(
                    word = "",
                    ink = if (condition == VisualSearchProtocol.PRESENT) InkColor.RED else InkColor.GREEN,
                    search = layout,
                ),
                correctAnswer = condition,
            )
        }

        // Practice and readiness use the same cells at a smaller count.
        for (condition in listOf(VisualSearchProtocol.PRESENT, VisualSearchProtocol.ABSENT)) {
            add(TrialBlock.PRACTICE, condition, 6)
            add(TrialBlock.PRACTICE, condition, 12)
            add(TrialBlock.PRACTICE, condition, 18)
            add(TrialBlock.PRACTICE, condition, 12)
        }
        add(TrialBlock.READINESS, VisualSearchProtocol.PRESENT, 6)
        add(TrialBlock.READINESS, VisualSearchProtocol.ABSENT, 6)
        add(TrialBlock.READINESS, VisualSearchProtocol.PRESENT, 12)
        add(TrialBlock.READINESS, VisualSearchProtocol.ABSENT, 12)

        val cellPool = buildList {
            for (condition in listOf(VisualSearchProtocol.PRESENT, VisualSearchProtocol.ABSENT)) {
                for (setSize in VisualSearchProtocol.SET_SIZES) {
                    add(condition to setSize)
                }
            }
        }
        val mainCells = mutableListOf<Pair<String, Int>>()
        var runCondition: String? = null
        var runLength = 0
        repeat(VisualSearchProtocol.TRIALS_PER_CELL) {
            val round = cellPool.shuffled(random).toMutableList()
            // Do not extend a run of 3 across the round boundary.
            var guard = 0
            while (round.first().first == runCondition && guard < round.size) {
                round.add(round.removeAt(0))
                guard++
            }
            for (cell in round) {
                mainCells += cell
                runLength = if (cell.first == runCondition) runLength + 1 else 1
                runCondition = cell.first
            }
        }
        for ((condition, setSize) in mainCells) {
            add(TrialBlock.MAIN, condition, setSize)
        }
        return trials
    }

    private fun layout(present: Boolean, setSize: Int, random: Random): SearchLayout {
        val slots = SLOTS.shuffled(random).take(setSize)
        val targetSlot = slots[random.nextInt(setSize)]
        return SearchLayout(
            setSize = setSize,
            targetPresent = present,
            items = slots.map { slot ->
                SearchItem(
                    x = slot.first,
                    y = slot.second,
                    isTarget = present && slot == targetSlot,
                )
            },
        )
    }

    private companion object {
        const val COLUMNS = 6
        const val ROWS = 4

        val SLOTS: List<Pair<Float, Float>> = buildList {
            for (row in 0 until ROWS) {
                for (column in 0 until COLUMNS) {
                    add((column + 0.5f) / COLUMNS to (row + 0.5f) / ROWS)
                }
            }
        }
    }
}
