package com.observer.experiments.signaldetection

import com.observer.core.experiment.TrialGenerator
import com.observer.core.model.ExperimentProtocol
import com.observer.core.model.SearchItem
import com.observer.core.model.SearchLayout
import com.observer.core.model.Stimulus
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialSpec
import kotlin.random.Random

/**
 * Deterministic generator for P03.
 *
 * Every trial uses a fixed set size of 12. Signal-present trials contain one target;
 * signal-absent trials contain none. Condition order is balanced with no run longer
 * than 3. Positions come from the same fixed 6x4 slot grid used by P02, shuffled
 * with the session seed, and the full layout is stored with the response.
 */
class SignalDetectionTrialGenerator : TrialGenerator {

    override fun generate(protocol: ExperimentProtocol, seed: Long): List<TrialSpec> {
        require(protocol.experimentId.value == SignalDetectionProtocol.EXPERIMENT_ID) {
            "generator does not support ${protocol.experimentId.value}"
        }
        val random = Random(seed)
        val trials = mutableListOf<TrialSpec>()
        var index = 0

        fun add(block: TrialBlock, condition: String) {
            val layout = layout(condition == SignalDetectionProtocol.SIGNAL_PRESENT, random)
            trials += TrialSpec(
                index = index++,
                block = block,
                condition = condition,
                stimulus = Stimulus(
                    word = "",
                    ink = if (condition == SignalDetectionProtocol.SIGNAL_PRESENT) com.observer.core.model.InkColor.RED
                    else com.observer.core.model.InkColor.GREEN,
                    search = layout,
                ),
                correctAnswer = if (condition == SignalDetectionProtocol.SIGNAL_PRESENT)
                    SignalDetectionProtocol.RESPONSE_PRESENT else SignalDetectionProtocol.RESPONSE_ABSENT,
            )
        }

        // Practice and readiness: balanced present/absent.
        repeat(SignalDetectionProtocol.PRACTICE_TRIALS / 2) {
            add(TrialBlock.PRACTICE, SignalDetectionProtocol.SIGNAL_PRESENT)
            add(TrialBlock.PRACTICE, SignalDetectionProtocol.SIGNAL_ABSENT)
        }
        repeat(SignalDetectionProtocol.READINESS_TRIALS / 2) {
            add(TrialBlock.READINESS, SignalDetectionProtocol.SIGNAL_PRESENT)
            add(TrialBlock.READINESS, SignalDetectionProtocol.SIGNAL_ABSENT)
        }

        val mainConditions = balancedOrder(
            present = SignalDetectionProtocol.TRIALS_PER_CONDITION,
            absent = SignalDetectionProtocol.TRIALS_PER_CONDITION,
            maxRun = 3,
            random = random,
        )
        for (condition in mainConditions) {
            add(TrialBlock.MAIN, condition)
        }
        return trials
    }

    private fun layout(present: Boolean, random: Random): SearchLayout {
        val slots = SLOTS.shuffled(random).take(SignalDetectionProtocol.SET_SIZE)
        val targetSlot = if (present) slots[random.nextInt(slots.size)] else null
        return SearchLayout(
            setSize = SignalDetectionProtocol.SET_SIZE,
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

    private fun balancedOrder(
        present: Int,
        absent: Int,
        maxRun: Int,
        random: Random,
    ): List<String> {
        repeat(200) {
            val remaining = mutableMapOf(
                SignalDetectionProtocol.SIGNAL_PRESENT to present,
                SignalDetectionProtocol.SIGNAL_ABSENT to absent,
            )
            val result = mutableListOf<String>()
            var runCondition: String? = null
            var runLength = 0
            var ok = true
            while (result.size < present + absent) {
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
