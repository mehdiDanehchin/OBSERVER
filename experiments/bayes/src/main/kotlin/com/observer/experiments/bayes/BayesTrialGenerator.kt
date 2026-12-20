package com.observer.experiments.bayes

import com.observer.core.experiment.TrialGenerator
import com.observer.core.model.BayesTrial
import com.observer.core.model.ExperimentProtocol
import com.observer.core.model.InkColor
import com.observer.core.model.Stimulus
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialSpec
import com.observer.core.protocol.ProtocolHasher

/**
 * Deterministic R02 generator.
 *
 * Practice and readiness are fixed for every participant. For the main block, two scenarios per
 * family are ranked by `SHA-256(seed|select|scenarioId)` and the first two are taken; the six
 * selected scenarios are then ordered by hash with the constraint that adjacent scenarios never
 * share a family, so the two steps of a scenario are the only same-family run.
 *
 * Each scenario contributes one trial per evidence item. A step carries only the evidence
 * revealed up to that step, so future evidence cannot leak through the trial model.
 */
class BayesTrialGenerator : TrialGenerator {

    override fun generate(protocol: ExperimentProtocol, seed: Long): List<TrialSpec> {
        require(protocol.experimentId.value == BayesProtocol.EXPERIMENT_ID) {
            "generator does not support ${protocol.experimentId.value}"
        }

        val trials = mutableListOf<TrialSpec>()
        var index = 0

        fun add(scenario: BayesScenario, block: TrialBlock, step: Int) {
            val trial = scenario.trial(step)
            trials += TrialSpec(
                index = index++,
                block = block,
                condition = scenario.family,
                stimulus = Stimulus(
                    word = scenario.id,
                    ink = InkColor.BLUE,
                    bayes = trial,
                ),
                correctAnswer = BayesMath.percent(trial.normativeProbability).toString(),
            )
        }

        BayesScenarios.practice.forEach { scenario ->
            for (step in 1..scenario.evidence.size) add(scenario, TrialBlock.PRACTICE, step)
        }
        BayesScenarios.readiness.forEach { scenario ->
            for (step in 1..scenario.evidence.size) add(scenario, TrialBlock.READINESS, step)
        }

        for (scenario in orderForSession(selectForSession(seed), seed)) {
            for (step in 1..scenario.evidence.size) add(scenario, TrialBlock.MAIN, step)
        }

        require(trials.size == protocol.totalTrials) {
            "generated ${trials.size} trials, protocol declares ${protocol.totalTrials}"
        }
        val main = trials.filter { it.block == TrialBlock.MAIN }
        require(main.groupingBy { it.condition }.eachCount() == protocol.design.conditionCounts) {
            "main condition counts do not match the protocol"
        }
        require(maxRun(main.map { it.condition }) <= protocol.design.maxConsecutiveSameCondition) {
            "generated order exceeds the protocol's maximum same-condition run"
        }
        return trials
    }

    /** Two scenarios per family, chosen by hash rank. */
    internal fun selectForSession(seed: Long): List<BayesScenario> =
        listOf(BayesProtocol.INCREASING, BayesProtocol.DECREASING, BayesProtocol.MIXED)
            .flatMap { family ->
                BayesScenarios.mainPool
                    .filter { it.family == family }
                    .sortedBy { rank("$seed|select|${it.id}") }
                    .take(BayesProtocol.MAIN_SCENARIOS_PER_FAMILY)
            }

    /**
     * Deterministic ordering that never places two scenarios of the same family next to each
     * other. The search is exhaustive but tiny (six scenarios); candidates are tried in hash
     * order, so the first complete order is reproducible.
     */
    internal fun orderForSession(scenarios: List<BayesScenario>, seed: Long): List<BayesScenario> {
        fun solve(
            remaining: List<BayesScenario>,
            lastFamily: String?,
            acc: List<BayesScenario>,
        ): List<BayesScenario>? {
            if (remaining.isEmpty()) return acc
            for (candidate in remaining.sortedBy { rank("$seed|pick|${acc.size}|${it.id}") }) {
                if (candidate.family == lastFamily) continue
                val solved = solve(
                    remaining = remaining.filterNot { it.id == candidate.id },
                    lastFamily = candidate.family,
                    acc = acc + candidate,
                )
                if (solved != null) return solved
            }
            return null
        }
        return solve(scenarios, null, emptyList())
            ?: error("cannot order R02 scenarios without repeating a family")
    }

    private fun maxRun(conditions: List<String>): Int {
        var best = 0
        var current = 0
        var previous: String? = null
        for (condition in conditions) {
            current = if (condition == previous) current + 1 else 1
            previous = condition
            best = maxOf(best, current)
        }
        return best
    }

    private fun rank(text: String): String = ProtocolHasher.sha256(text)
}
