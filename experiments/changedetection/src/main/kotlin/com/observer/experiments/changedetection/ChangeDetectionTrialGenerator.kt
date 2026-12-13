package com.observer.experiments.changedetection

import com.observer.core.experiment.TrialGenerator
import com.observer.core.model.ChangeDetectionLayout
import com.observer.core.model.ExperimentProtocol
import com.observer.core.model.InkColor
import com.observer.core.model.Stimulus
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialSpec
import kotlin.random.Random

class ChangeDetectionTrialGenerator : TrialGenerator {

    override fun generate(protocol: ExperimentProtocol, seed: Long): List<TrialSpec> {
        require(protocol.experimentId.value == ChangeDetectionProtocol.EXPERIMENT_ID) {
            "generator does not support ${protocol.experimentId.value}"
        }
        val random = Random(seed)
        val trials = mutableListOf<TrialSpec>()
        var index = 0

        fun add(block: TrialBlock, condition: String, setSize: Int) {
            val changed = condition == ChangeDetectionProtocol.CONDITION_CHANGE
            val layout = layout(setSize, changed, random)
            trials += TrialSpec(
                index = index++,
                block = block,
                condition = condition,
                stimulus = Stimulus(
                    word = "",
                    ink = InkColor.RED,
                    changeDetection = layout,
                ),
                correctAnswer = if (changed)
                    ChangeDetectionProtocol.RESPONSE_CHANGED else ChangeDetectionProtocol.RESPONSE_UNCHANGED,
            )
        }

        // Practice: 4 trials per set size (2 change, 2 no-change).
        for (size in ChangeDetectionProtocol.SET_SIZES) {
            repeat(2) {
                add(TrialBlock.PRACTICE, ChangeDetectionProtocol.CONDITION_CHANGE, size)
                add(TrialBlock.PRACTICE, ChangeDetectionProtocol.CONDITION_NO_CHANGE, size)
            }
        }

        // Readiness: 4/2/2 trials across set sizes.
        val readinessPlan = listOf(4 to 2, 6 to 1, 8 to 1)
        for ((size, count) in readinessPlan) {
            repeat(count) { add(TrialBlock.READINESS, ChangeDetectionProtocol.CONDITION_CHANGE, size) }
            repeat(count) { add(TrialBlock.READINESS, ChangeDetectionProtocol.CONDITION_NO_CHANGE, size) }
        }

        val mainConditions = balancedOrder(
            change = ChangeDetectionProtocol.TRIALS_PER_CONDITION,
            noChange = ChangeDetectionProtocol.TRIALS_PER_CONDITION,
            maxRun = 3,
            random = random,
        )
        val changeSizes = (ChangeDetectionProtocol.SET_SIZES.flatMap { size ->
            List(ChangeDetectionProtocol.TRIALS_PER_CELL) { size }
        }).shuffled(random)
        val noChangeSizes = (ChangeDetectionProtocol.SET_SIZES.flatMap { size ->
            List(ChangeDetectionProtocol.TRIALS_PER_CELL) { size }
        }).shuffled(random)
        var changeIndex = 0
        var noChangeIndex = 0
        for (condition in mainConditions) {
            val size = if (condition == ChangeDetectionProtocol.CONDITION_CHANGE) {
                changeSizes[changeIndex++]
            } else {
                noChangeSizes[noChangeIndex++]
            }
            add(TrialBlock.MAIN, condition, size)
        }

        return trials
    }

    private fun layout(setSize: Int, changed: Boolean, random: Random): ChangeDetectionLayout {
        val slots = SLOTS.shuffled(random).take(setSize)
        val colors = (0 until 9).shuffled(random).take(setSize)
        val changeIndex = if (changed) random.nextInt(setSize) else -1
        val testColors = colors.toMutableList()
        if (changed) {
            val used = colors.toSet()
            val available = (0 until 9).filter { it !in used }
            testColors[changeIndex] = available[random.nextInt(available.size)]
        }
        val sample = slots.mapIndexed { i, slot ->
            com.observer.core.model.ChangeDetectionItem(slot.first, slot.second, colors[i])
        }
        val test = slots.mapIndexed { i, slot ->
            com.observer.core.model.ChangeDetectionItem(slot.first, slot.second, testColors[i])
        }
        return ChangeDetectionLayout(setSize, changed, changeIndex, sample, test)
    }

    private fun balancedOrder(
        change: Int,
        noChange: Int,
        maxRun: Int,
        random: Random,
    ): List<String> {
        repeat(200) {
            val remaining = mutableMapOf(
                ChangeDetectionProtocol.CONDITION_CHANGE to change,
                ChangeDetectionProtocol.CONDITION_NO_CHANGE to noChange,
            )
            val result = mutableListOf<String>()
            var runCondition: String? = null
            var runLength = 0
            var ok = true
            while (result.size < change + noChange) {
                val candidates = remaining.filter { it.value > 0 }.keys.filter { condition ->
                    !(condition == runCondition && runLength >= maxRun)
                }
                if (candidates.isEmpty()) {
                    ok = false
                    break
                }
                val pick = candidates.toList()[random.nextInt(candidates.size)]
                remaining[pick] = remaining.getValue(pick) - 1
                if (pick == runCondition) runLength++ else {
                    runCondition = pick
                    runLength = 1
                }
                result += pick
            }
            if (ok) return result
        }
        error("could not build a balanced condition order")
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