package com.observer.core.model

import java.util.Locale

/**
 * One piece of evidence in a sequential belief-updating scenario.
 *
 * The two probabilities are the likelihoods of observing this evidence under the hypothesis
 * `P(E|H)` and under its alternative `P(E|¬H)`. Their ratio is the likelihood ratio that drives
 * the Bayesian update. Conditional independence across evidence items is a property of the
 * scenario and is stated explicitly to the participant; this type only carries the numbers.
 */
data class BayesEvidence(
    val labelFa: String,
    val labelEn: String,
    val givenHypothesis: Double,
    val givenAlternative: Double,
) {
    init {
        require(labelFa.isNotBlank() && labelEn.isNotBlank()) { "evidence text must not be blank" }
        require(givenHypothesis.isFinite() && givenHypothesis in 0.0..1.0) {
            "P(E|H) must be in [0, 1]"
        }
        require(givenAlternative.isFinite() && givenAlternative in 0.0..1.0) {
            "P(E|¬H) must be in [0, 1]"
        }
        require(givenHypothesis > 0.0 || givenAlternative > 0.0) {
            "evidence impossible under both hypotheses cannot be observed"
        }
    }

    fun label(language: String): String = if (language == "en") labelEn else labelFa

    /** +1 when the evidence favours H, -1 when it favours ¬H, 0 when uninformative. */
    val direction: Int
        get() = when {
            givenHypothesis > givenAlternative -> 1
            givenHypothesis < givenAlternative -> -1
            else -> 0
        }
}

/**
 * One step of an R02 scenario, as it is shown and persisted.
 *
 * [evidence] contains only the items revealed up to and including [stepIndex]; future items are
 * deliberately absent, so the runner cannot leak evidence that has not been shown yet.
 * [normativeProbability] is the full-precision posterior after the visible evidence. The
 * generator derives it from the single calculation path in the experiment module; the model
 * only validates its range.
 */
data class BayesTrial(
    val scenarioId: String,
    val scenarioVersion: Int,
    val family: String,
    val hypothesisFa: String,
    val hypothesisEn: String,
    val alternativeFa: String,
    val alternativeEn: String,
    val contextFa: String,
    val contextEn: String,
    val prior: Double,
    val stepIndex: Int,
    val totalSteps: Int,
    val evidence: List<BayesEvidence>,
    val normativeProbability: Double,
) {
    init {
        require(scenarioId.matches(Regex("^[a-z0-9]+(-[a-z0-9]+)*$"))) { "scenario id must be a slug" }
        require(scenarioVersion >= 1) { "scenario version must be >= 1" }
        require(family == FAMILY_INCREASING || family == FAMILY_DECREASING || family == FAMILY_MIXED) {
            "unknown family $family"
        }
        require(hypothesisFa.isNotBlank() && hypothesisEn.isNotBlank()) { "hypothesis must not be blank" }
        require(alternativeFa.isNotBlank() && alternativeEn.isNotBlank()) { "alternative must not be blank" }
        require(contextFa.isNotBlank() && contextEn.isNotBlank()) { "context must not be blank" }
        require(prior.isFinite() && prior > 0.0 && prior < 1.0) { "prior must be in (0, 1)" }
        require(totalSteps in 1..20) { "total steps must be 1..20" }
        require(stepIndex in 1..totalSteps) { "step index must be within the sequence" }
        require(evidence.size == stepIndex) { "only the evidence revealed so far may be present" }
        require(evidence.all { it.direction != 0 }) { "every evidence item must be informative" }
        require(normativeProbability.isFinite() && normativeProbability in 0.0..1.0) {
            "normative posterior must be in [0, 1]"
        }
    }

    fun hypothesis(language: String): String = if (language == "en") hypothesisEn else hypothesisFa

    fun alternative(language: String): String = if (language == "en") alternativeEn else alternativeFa

    fun context(language: String): String = if (language == "en") contextEn else contextFa

    /** The compact, ASCII-only persisted form. Contains no display text. */
    fun payload(): BayesPayload = BayesPayload(
        scenarioId = scenarioId,
        scenarioVersion = scenarioVersion,
        family = family,
        stepIndex = stepIndex,
        totalSteps = totalSteps,
        prior = prior,
        evidence = evidence,
        normativeProbability = normativeProbability,
    )

    companion object {
        const val FAMILY_INCREASING = "INCREASING"
        const val FAMILY_DECREASING = "DECREASING"
        const val FAMILY_MIXED = "MIXED"
    }
}

/**
 * The persisted form of one R02 step (`v1`).
 *
 * Format:
 * `v1|scenario=<slug>|ver=<n>|family=<F>|step=<i>|steps=<n>|prior=<p>|ev=<ph:pn,…>|post=<p>`
 *
 * The record is self-contained: the analysis recomputes the posterior from the prior and the
 * visible likelihoods, then checks the stored posterior and the session's answer key. Future
 * evidence is not stored on an early step, so an exported row can never describe a step with
 * evidence the participant had not seen.
 */
data class BayesPayload(
    val scenarioId: String,
    val scenarioVersion: Int,
    val family: String,
    val stepIndex: Int,
    val totalSteps: Int,
    val prior: Double,
    val evidence: List<BayesEvidence>,
    val normativeProbability: Double,
) {
    fun encode(): String = "v1" +
        "|scenario=$scenarioId" +
        "|ver=$scenarioVersion" +
        "|family=$family" +
        "|step=$stepIndex" +
        "|steps=$totalSteps" +
        "|prior=${format(prior)}" +
        "|ev=${evidence.joinToString(",") { "${format(it.givenHypothesis)}:${format(it.givenAlternative)}" }}" +
        "|post=$normativeProbability"

    companion object {
        private fun format(value: Double): String = String.format(Locale.US, "%.6f", value)

        fun decode(text: String): BayesPayload? {
            if (!text.startsWith("v1|")) return null
            val parts = text.split('|')
            if (parts.size != 9) return null
            if (!parts[1].startsWith("scenario=")) return null
            if (!parts[2].startsWith("ver=")) return null
            if (!parts[3].startsWith("family=")) return null
            if (!parts[4].startsWith("step=")) return null
            if (!parts[5].startsWith("steps=")) return null
            if (!parts[6].startsWith("prior=")) return null
            if (!parts[7].startsWith("ev=")) return null
            if (!parts[8].startsWith("post=")) return null

            val scenarioId = parts[1].removePrefix("scenario=")
            if (!scenarioId.matches(Regex("^[a-z0-9]+(-[a-z0-9]+)*$"))) return null
            val version = parts[2].removePrefix("ver=").toIntOrNull() ?: return null
            if (version < 1) return null
            val family = parts[3].removePrefix("family=")
            if (family != BayesTrial.FAMILY_INCREASING &&
                family != BayesTrial.FAMILY_DECREASING &&
                family != BayesTrial.FAMILY_MIXED
            ) {
                return null
            }
            val step = parts[4].removePrefix("step=").toIntOrNull() ?: return null
            val total = parts[5].removePrefix("steps=").toIntOrNull() ?: return null
            if (total !in 1..20 || step !in 1..total) return null
            val prior = parts[6].removePrefix("prior=").toDoubleOrNull() ?: return null
            if (!prior.isFinite() || prior <= 0.0 || prior >= 1.0) return null

            val rawEvidence = parts[7].removePrefix("ev=")
            if (rawEvidence.isBlank()) return null
            val evidence = mutableListOf<BayesEvidence>()
            for (item in rawEvidence.split(',')) {
                val fields = item.split(':')
                if (fields.size != 2) return null
                val ph = fields[0].toDoubleOrNull() ?: return null
                val pn = fields[1].toDoubleOrNull() ?: return null
                if (!ph.isFinite() || ph !in 0.0..1.0) return null
                if (!pn.isFinite() || pn !in 0.0..1.0) return null
                if (ph == 0.0 && pn == 0.0) return null
                evidence += BayesEvidence(
                    labelFa = EVIDENCE_LABEL,
                    labelEn = EVIDENCE_LABEL,
                    givenHypothesis = ph,
                    givenAlternative = pn,
                )
            }
            if (evidence.size != step) return null
            if (evidence.any { it.direction == 0 }) return null

            val posterior = parts[8].removePrefix("post=").toDoubleOrNull() ?: return null
            if (!posterior.isFinite() || posterior !in 0.0..1.0) return null

            return BayesPayload(
                scenarioId = scenarioId,
                scenarioVersion = version,
                family = family,
                stepIndex = step,
                totalSteps = total,
                prior = prior,
                evidence = evidence,
                normativeProbability = posterior,
            )
        }

        /** Decoded evidence carries numbers only; the catalogue supplies the wording. */
        private const val EVIDENCE_LABEL = "evidence"
    }
}
