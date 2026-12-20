package com.observer.experiments.confirmationbias

import com.observer.core.model.ConfirmationEvidenceOption
import com.observer.core.model.ConfirmationTrial

/**
 * One authored R03 scenario.
 *
 * A scenario always offers two confirming and two disconfirming options, with one strong and
 * one weak item in each direction. That balance is what makes the selection proportions
 * comparable across directions: each direction has the same number of opportunities.
 *
 * The option order is authored, not derived from the direction, and the labels are neutral
 * sources to inspect, so the interface does not signal which option supports the hypothesis.
 */
data class ConfirmationScenario(
    val id: String,
    val version: Int,
    val hypothesisFa: String,
    val hypothesisEn: String,
    val alternativeFa: String,
    val alternativeEn: String,
    val contextFa: String,
    val contextEn: String,
    val options: List<ConfirmationEvidenceOption>,
    val difficulty: Int,
    val sources: List<String>,
) {
    init {
        require(id.matches(Regex("^[a-z0-9]+(-[a-z0-9]+)*$"))) { "scenario id must be a slug" }
        require(version >= 1) { "scenario version must be >= 1" }
        require(hypothesisFa.isNotBlank() && hypothesisEn.isNotBlank()) { "hypothesis must not be blank" }
        require(alternativeFa.isNotBlank() && alternativeEn.isNotBlank()) { "alternative must not be blank" }
        require(contextFa.isNotBlank() && contextEn.isNotBlank()) { "context must not be blank" }
        require(options.size == ConfirmationBiasProtocol.OPTIONS_PER_SCENARIO) {
            "R03 scenarios must offer ${ConfirmationBiasProtocol.OPTIONS_PER_SCENARIO} options"
        }
        require(options.map { it.id }.distinct().size == options.size) { "option ids must be unique" }
        val confirming = options.filter { it.isConfirming }
        val disconfirming = options.filter { !it.isConfirming }
        require(confirming.size == 2 && disconfirming.size == 2) {
            "a scenario needs two confirming and two disconfirming options"
        }
        for (side in listOf(confirming, disconfirming)) {
            require(side.count { it.isStrong } == 1 && side.count { !it.isStrong } == 1) {
                "each direction needs one strong and one weak option"
            }
        }
        require(difficulty in 1..3) { "difficulty must be 1..3" }
        require(sources.isNotEmpty()) { "a scenario must declare at least one source" }
    }

    fun hypothesis(language: String): String = if (language == "en") hypothesisEn else hypothesisFa

    fun alternative(language: String): String = if (language == "en") alternativeEn else alternativeFa

    fun context(language: String): String = if (language == "en") contextEn else contextFa

    val confirmingOptions: List<ConfirmationEvidenceOption> get() = options.filter { it.isConfirming }

    val disconfirmingOptions: List<ConfirmationEvidenceOption> get() = options.filter { !it.isConfirming }

    /** One trial of the fixed phase order, carrying the full option set. */
    fun trial(phase: String, round: Int): ConfirmationTrial = ConfirmationTrial(
        scenarioId = id,
        scenarioVersion = version,
        phase = phase,
        round = round,
        budget = ConfirmationBiasProtocol.SELECTION_BUDGET,
        hypothesisFa = hypothesisFa,
        hypothesisEn = hypothesisEn,
        alternativeFa = alternativeFa,
        alternativeEn = alternativeEn,
        contextFa = contextFa,
        contextEn = contextEn,
        options = options,
    )
}
