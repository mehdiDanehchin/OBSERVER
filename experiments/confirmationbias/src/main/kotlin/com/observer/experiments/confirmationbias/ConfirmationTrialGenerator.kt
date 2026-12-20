package com.observer.experiments.confirmationbias

import com.observer.core.experiment.TrialGenerator
import com.observer.core.model.ConfirmationTrial
import com.observer.core.model.ExperimentProtocol
import com.observer.core.model.InkColor
import com.observer.core.model.Stimulus
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialSpec
import com.observer.core.protocol.ProtocolHasher

/**
 * Deterministic R03 generator.
 *
 * Practice and readiness are fixed for every participant. For the main block, four of the six
 * pool scenarios are chosen by `SHA-256(seed|select|scenarioId)` rank and then ordered by
 * `SHA-256(seed|order|scenarioId)`, so the session is reproducible from its seed.
 *
 * Each scenario expands to the fixed phase order: INITIAL, then SELECT/EVAL for every selection
 * round, then FINAL. Every trial of a scenario carries the same four options; nothing is
 * removed from the model, so the UI can show the remaining choices and the analysis can rebuild
 * every opportunity from any single payload.
 *
 * No trial has a "correct" answer: evidence selection, diagnostic rating and confidence are
 * self-report behaviour, so `correctAnswer` is empty.
 */
class ConfirmationTrialGenerator : TrialGenerator {

    override fun generate(protocol: ExperimentProtocol, seed: Long): List<TrialSpec> {
        require(protocol.experimentId.value == ConfirmationBiasProtocol.EXPERIMENT_ID) {
            "generator does not support ${protocol.experimentId.value}"
        }

        val trials = mutableListOf<TrialSpec>()
        var index = 0

        fun add(scenario: ConfirmationScenario, block: TrialBlock, phase: String, round: Int) {
            val trial = scenario.trial(phase, round)
            trials += TrialSpec(
                index = index++,
                block = block,
                condition = phase,
                stimulus = Stimulus(
                    word = scenario.id,
                    ink = InkColor.BLUE,
                    confirmation = trial,
                ),
                correctAnswer = "",
            )
        }

        fun addScenario(scenario: ConfirmationScenario, block: TrialBlock) {
            add(scenario, block, ConfirmationTrial.PHASE_INITIAL, 0)
            for (round in 1..ConfirmationBiasProtocol.SELECTION_BUDGET) {
                add(scenario, block, ConfirmationTrial.PHASE_SELECT, round)
                add(scenario, block, ConfirmationTrial.PHASE_EVAL, round)
            }
            add(scenario, block, ConfirmationTrial.PHASE_FINAL, 0)
        }

        ConfirmationScenarios.practice.forEach { addScenario(it, TrialBlock.PRACTICE) }
        ConfirmationScenarios.readiness.forEach { addScenario(it, TrialBlock.READINESS) }
        for (scenario in orderForSession(selectForSession(seed), seed)) {
            addScenario(scenario, TrialBlock.MAIN)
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

    /** Four pool scenarios, chosen by hash rank. */
    internal fun selectForSession(seed: Long): List<ConfirmationScenario> =
        ConfirmationScenarios.mainPool
            .sortedBy { rank("$seed|select|${it.id}") }
            .take(ConfirmationBiasProtocol.MAIN_SCENARIOS)

    /** Hash order of the chosen scenarios; the phase order inside a scenario is fixed. */
    internal fun orderForSession(scenarios: List<ConfirmationScenario>, seed: Long): List<ConfirmationScenario> =
        scenarios.sortedBy { rank("$seed|order|${it.id}") }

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
