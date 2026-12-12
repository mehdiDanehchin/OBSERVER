package com.observer.experiments.stroop

import com.observer.core.experiment.TrialGenerator
import com.observer.core.model.ExperimentProtocol
import com.observer.core.model.InkColor
import com.observer.core.model.Stimulus
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialSpec
import kotlin.random.Random

class StroopTrialGenerator : TrialGenerator {

    override fun generate(protocol: ExperimentProtocol, seed: Long): List<TrialSpec> {
        require(protocol.experimentId.value == StroopProtocol.EXPERIMENT_ID) {
            "generator does not support ${protocol.experimentId.value}"
        }
        val random = Random(seed)
        val trials = mutableListOf<TrialSpec>()
        var index = 0
        var previous: Stimulus? = null

        data class BlockSpec(val block: TrialBlock, val congruent: Int, val incongruent: Int)

        val specs = listOf(
            BlockSpec(TrialBlock.PRACTICE, 6, 6),
            BlockSpec(TrialBlock.READINESS, 4, 4),
            BlockSpec(TrialBlock.MAIN, 60, 60),
        )

        var runCondition: String? = null
        var runLength = 0

        for (spec in specs) {
            val conditions = conditionOrder(
                congruent = spec.congruent,
                incongruent = spec.incongruent,
                maxRun = 3,
                random = random,
                leadingCondition = runCondition,
                leadingRun = runLength,
            )
            for (condition in conditions) {
                val stimulus = nextStimulus(condition, previous, random)
                previous = stimulus
                if (condition == runCondition) runLength++ else {
                    runCondition = condition
                    runLength = 1
                }
                trials += TrialSpec(
                    index = index++,
                    block = spec.block,
                    condition = condition,
                    stimulus = stimulus,
                    correctAnswer = stimulus.ink.name,
                )
            }
        }
        return trials
    }

    private fun conditionOrder(
        congruent: Int,
        incongruent: Int,
        maxRun: Int,
        random: Random,
        leadingCondition: String? = null,
        leadingRun: Int = 0,
    ): List<String> {
        repeat(200) {
            val remaining = mutableMapOf(StroopProtocol.CONGRUENT to congruent, StroopProtocol.INCONGRUENT to incongruent)
            val result = mutableListOf<String>()
            var runCondition: String? = leadingCondition
            var runLength = leadingRun
            var ok = true
            while (result.size < congruent + incongruent) {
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

    private fun nextStimulus(condition: String, previous: Stimulus?, random: Random): Stimulus {
        repeat(50) {
            val ink = InkColor.entries[random.nextInt(InkColor.entries.size)]
            val word = if (condition == StroopProtocol.CONGRUENT) {
                ink
            } else {
                InkColor.entries.filter { it != ink }[random.nextInt(3)]
            }
            val candidate = Stimulus(word = PersianColors.of(word), ink = ink)
            if (previous == null || candidate != previous) return candidate
        }
        // Deterministic fallback: rotate the ink if the random draw kept repeating.
        val ink = InkColor.entries.random(random)
        val word = if (condition == StroopProtocol.CONGRUENT) ink else InkColor.entries.first { it != ink }
        return Stimulus(PersianColors.of(word), ink)
    }
}

object PersianColors {
    fun of(color: InkColor): String = when (color) {
        InkColor.RED -> "قرمز"
        InkColor.BLUE -> "آبی"
        InkColor.GREEN -> "سبز"
        InkColor.YELLOW -> "زرد"
    }
}
