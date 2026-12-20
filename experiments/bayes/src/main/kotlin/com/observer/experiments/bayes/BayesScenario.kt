package com.observer.experiments.bayes

import com.observer.core.model.BayesEvidence
import com.observer.core.model.BayesTrial
import java.util.Locale

/**
 * One authored R02 scenario: a hypothesis, a prior, and an ordered evidence sequence.
 *
 * The normative path is derived once from [BayesMath], so the proof of the arithmetic is the
 * same code the participant's answer is scored against. Scenario text never contains a
 * posterior; the explanation is generated from the computed path and likelihood ratios.
 */
data class BayesScenario(
    val id: String,
    val version: Int,
    val family: String,
    val hypothesisFa: String,
    val hypothesisEn: String,
    val alternativeFa: String,
    val alternativeEn: String,
    val contextFa: String,
    val contextEn: String,
    val prior: Double,
    val evidence: List<BayesEvidence>,
    val difficulty: Int,
    val sources: List<String>,
) {
    val posteriorPath: List<Double> = BayesMath.posteriorPath(prior, evidence)
    val posteriorPercents: List<Int> = posteriorPath.map(BayesMath::percent)

    init {
        require(id.matches(Regex("^[a-z0-9]+(-[a-z0-9]+)*$"))) { "scenario id must be a slug" }
        require(version >= 1) { "scenario version must be >= 1" }
        require(
            family == BayesTrial.FAMILY_INCREASING ||
                family == BayesTrial.FAMILY_DECREASING ||
                family == BayesTrial.FAMILY_MIXED,
        ) { "unknown family $family" }
        require(hypothesisFa.isNotBlank() && hypothesisEn.isNotBlank()) { "hypothesis must not be blank" }
        require(alternativeFa.isNotBlank() && alternativeEn.isNotBlank()) { "alternative must not be blank" }
        require(contextFa.isNotBlank() && contextEn.isNotBlank()) { "context must not be blank" }
        require(prior.isFinite() && prior > 0.0 && prior < 1.0) { "prior must be in (0, 1)" }
        require(evidence.size in 2..5) { "R02 scenarios need 2..5 evidence items" }
        require(evidence.all { it.direction != 0 }) { "every evidence item must be informative" }
        require(difficulty in 1..3) { "difficulty must be 1..3" }
        require(sources.isNotEmpty()) { "a scenario must declare at least one source" }

        val directions = evidence.map { it.direction }
        when (family) {
            BayesTrial.FAMILY_INCREASING -> require(directions.all { it > 0 }) {
                "an increasing scenario may only contain evidence that favours the hypothesis"
            }
            BayesTrial.FAMILY_DECREASING -> require(directions.all { it < 0 }) {
                "a decreasing scenario may only contain evidence against the hypothesis"
            }
            BayesTrial.FAMILY_MIXED -> {
                require(directions.any { it > 0 } && directions.any { it < 0 }) {
                    "a mixed scenario must contain evidence in both directions"
                }
                require(directions.zipWithNext().any { (a, b) -> a != b }) {
                    "a mixed scenario must change direction across successive updates"
                }
            }
        }

        require(posteriorPercents.all { it in MIN_TASK_PERCENT..MAX_TASK_PERCENT }) {
            "R02 posteriors must stay clear of 0% and 100%"
        }
    }

    fun hypothesis(language: String): String = if (language == "en") hypothesisEn else hypothesisFa

    fun alternative(language: String): String = if (language == "en") alternativeEn else alternativeFa

    fun context(language: String): String = if (language == "en") contextEn else contextFa

    /** One step, with only the evidence revealed so far. */
    fun trial(stepIndex: Int): BayesTrial {
        require(stepIndex in 1..evidence.size) { "step $stepIndex is outside this scenario" }
        return BayesTrial(
            scenarioId = id,
            scenarioVersion = version,
            family = family,
            hypothesisFa = hypothesisFa,
            hypothesisEn = hypothesisEn,
            alternativeFa = alternativeFa,
            alternativeEn = alternativeEn,
            contextFa = contextFa,
            contextEn = contextEn,
            prior = prior,
            stepIndex = stepIndex,
            totalSteps = evidence.size,
            evidence = evidence.take(stepIndex),
            normativeProbability = posteriorPath[stepIndex - 1],
        )
    }

    /** A concise, auditable explanation generated from the same numbers used for scoring. */
    fun explanation(language: String): String {
        val priorPercent = BayesMath.percent(prior)
        val parts = mutableListOf<String>()
        if (language == "en") {
            parts += "The prior was $priorPercent%."
            evidence.indices.forEach { index ->
                val ratio = ratioText(BayesMath.likelihoodRatio(evidence[index]))
                parts += "Evidence ${index + 1} (likelihood ratio $ratio) moved the normative probability " +
                    "to ${posteriorPercents[index]}%."
            }
            parts += "These updates assume the evidence items are conditionally independent given the hypothesis."
        } else {
            parts += "پیش از شواهد، احتمال فرضیه $priorPercent٪ بود."
            evidence.indices.forEach { index ->
                val ratio = ratioText(BayesMath.likelihoodRatio(evidence[index]))
                parts += "شاهد ${index + 1} (نسبت درست‌نمایی $ratio) احتمال هنجاری را به " +
                    "${posteriorPercents[index]}٪ رساند."
            }
            parts += "این به‌روزرسانی‌ها فرض می‌کنند شواهد با توجه به فرضیه، شرطی مستقل‌اند."
        }
        return parts.joinToString(" ")
    }

    companion object {
        const val MIN_TASK_PERCENT = 5
        const val MAX_TASK_PERCENT = 95

        private fun ratioText(ratio: Double): String = when {
            ratio == Double.POSITIVE_INFINITY -> "∞"
            ratio == 0.0 -> "0"
            else -> String.format(Locale.US, "%.2f", ratio)
        }
    }
}
