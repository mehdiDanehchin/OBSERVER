package com.observer.experiments.baserate

import com.observer.core.experiment.TrialGenerator
import com.observer.core.model.ExperimentProtocol
import com.observer.core.model.InkColor
import com.observer.core.model.ReasoningTrial
import com.observer.core.model.Stimulus
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialSpec
import com.observer.core.protocol.ProtocolHasher

/**
 * Deterministic R01 generator.
 *
 * Selection is a hash order, not a pseudo-random stream: each candidate scenario is ranked by
 * `SHA-256(seed|select|scenarioId)` and the first [BaseRateProtocol.MAIN_PER_FAMILY] of each
 * family are taken. Option order is ranked the same way per trial. The result is reproducible
 * on any JVM and any Kotlin version, and the stored payload records the exact option order that
 * was shown.
 *
 * Practice and readiness are fixed: every participant receives the same introduction in the
 * same order, so the instruction is standardised and not confounded with selection.
 */
class BaseRateTrialGenerator : TrialGenerator {

    override fun generate(protocol: ExperimentProtocol, seed: Long): List<TrialSpec> {
        require(protocol.experimentId.value == BaseRateProtocol.EXPERIMENT_ID) {
            "generator does not support ${protocol.experimentId.value}"
        }

        val trials = mutableListOf<TrialSpec>()
        var index = 0

        fun add(block: TrialBlock, scenario: ReasoningTrial) {
            trials += TrialSpec(
                index = index++,
                block = block,
                condition = scenario.family,
                stimulus = Stimulus(
                    word = scenario.scenarioId,
                    ink = InkColor.BLUE,
                    reasoning = withSessionOptionOrder(scenario, seed),
                ),
                correctAnswer = scenario.correctOption.toString(),
            )
        }

        BaseRateScenarios.practiceTrials.forEach { add(TrialBlock.PRACTICE, it) }
        BaseRateScenarios.readinessTrials.forEach { add(TrialBlock.READINESS, it) }

        val conflicting = select(BaseRateScenarios.conflictingPool, seed)
        val aligned = select(BaseRateScenarios.alignedPool, seed)
        for (scenario in interleave(conflicting, aligned, seed)) {
            add(TrialBlock.MAIN, scenario)
        }
        return trials
    }

    private fun select(pool: List<ReasoningTrial>, seed: Long): List<ReasoningTrial> =
        pool.sortedBy { rank("$seed|select|${it.scenarioId}") }
            .take(BaseRateProtocol.MAIN_PER_FAMILY)

    /**
     * Interleaves the two families with no run longer than the protocol allows. The next family
     * is chosen by hash, so the sequence is deterministic but not a fixed alternation.
     */
    private fun interleave(
        conflicting: List<ReasoningTrial>,
        aligned: List<ReasoningTrial>,
        seed: Long,
    ): List<ReasoningTrial> {
        val remaining = mutableMapOf(
            BaseRateProtocol.CONFLICTING to conflicting.toMutableList(),
            BaseRateProtocol.ALIGNED to aligned.toMutableList(),
        )
        val maxRun = BaseRateProtocol.protocol.design.maxConsecutiveSameCondition
        val out = mutableListOf<ReasoningTrial>()
        var lastFamily: String? = null
        var run = 0
        val total = conflicting.size + aligned.size

        fun feasible(remainingConflicting: Int, remainingAligned: Int): Boolean =
            maxOf(remainingConflicting, remainingAligned) <=
                maxRun * (minOf(remainingConflicting, remainingAligned) + 1)

        while (out.size < total) {
            val candidates = remaining.keys.filter { family ->
                val left = remaining.getValue(family).size
                if (left == 0) return@filter false
                if (family == lastFamily && run >= maxRun) return@filter false
                val others = remaining.getValue(
                    if (family == BaseRateProtocol.CONFLICTING) {
                        BaseRateProtocol.ALIGNED
                    } else {
                        BaseRateProtocol.CONFLICTING
                    },
                ).size
                val newConflicting = if (family == BaseRateProtocol.CONFLICTING) left - 1 else others
                val newAligned = if (family == BaseRateProtocol.CONFLICTING) others else left - 1
                feasible(newConflicting, newAligned)
            }
            if (candidates.isEmpty()) error("cannot interleave R01 families without exceeding max run")
            val pick = candidates.sortedBy { rank("$seed|pick|${out.size}|$it") }.first()
            val scenario = remaining.getValue(pick).removeAt(0)
            if (pick == lastFamily) run++ else {
                lastFamily = pick
                run = 1
            }
            out += scenario
        }
        return out
    }

    /** The scenario with its four options in this session's display order. */
    private fun withSessionOptionOrder(scenario: ReasoningTrial, seed: Long): ReasoningTrial {
        val ordered = scenario.options.sortedBy { rank("$seed|option|${scenario.scenarioId}|$it") }
        return scenario.copy(options = ordered)
    }

    private fun rank(text: String): String = ProtocolHasher.sha256(text)
}
