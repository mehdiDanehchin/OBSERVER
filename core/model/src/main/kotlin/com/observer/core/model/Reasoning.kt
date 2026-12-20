package com.observer.core.model

/**
 * One authored base-rate scenario as it is shown on a trial.
 *
 * The type carries the localised content (Persian and English) and the three quantities the
 * normative answer depends on: the population prevalence `P(H)`, the test sensitivity
 * `P(E|H)` and the false-positive rate `P(E|¬H)`. It deliberately carries no scoring and no
 * presentation logic; the experiment module derives the options and the analysis.
 *
 * Only [payload] is persisted. The prompt text is content, not data: a stored record keeps the
 * scenario id and the numbers, so an export can be scored and audited without the app, while
 * the results screen resolves the wording from the shipped catalogue.
 */
data class ReasoningTrial(
    val scenarioId: String,
    val scenarioVersion: Int,
    val family: String,
    val promptFa: String,
    val promptEn: String,
    val populationFa: String,
    val populationEn: String,
    val evidenceFa: String,
    val evidenceEn: String,
    val prevalence: Double,
    val sensitivity: Double,
    val falsePositiveRate: Double,
    /** Answer options as whole percentages, in display order. Exactly four, distinct. */
    val options: List<Int>,
    /** The normative posterior as a whole percentage; always one of [options]. */
    val correctOption: Int,
    val explanationFa: String,
    val explanationEn: String,
    /** Citations supporting the scenario's paradigm and wording. Never empty. */
    val sources: List<String>,
    val difficulty: Int,
) {
    init {
        require(scenarioId.matches(Regex("^[a-z0-9]+(-[a-z0-9]+)*$"))) { "scenario id must be a slug" }
        require(scenarioVersion >= 1) { "scenario version must be >= 1" }
        require(family == FAMILY_CONFLICTING || family == FAMILY_ALIGNED) { "unknown family $family" }
        require(prevalence > 0.0 && prevalence < 1.0) { "prevalence must be in (0, 1)" }
        require(falsePositiveRate > 0.0 && falsePositiveRate < 1.0) {
            "false-positive rate must be in (0, 1)"
        }
        require(sensitivity > 0.0 && sensitivity <= 1.0) { "sensitivity must be in (0, 1]" }
        require(falsePositiveRate < sensitivity) { "a test must be more sensitive than false-positive" }
        require(options.size == 4) { "exactly four options are required" }
        require(options.distinct().size == 4) { "options must be distinct" }
        require(options.all { it in 0..100 }) { "options are percentages" }
        require(correctOption in options) { "the correct option must be one of the options" }
        require(sources.isNotEmpty()) { "a scenario must declare at least one source" }
        require(difficulty in 1..3) { "difficulty must be 1..3" }
    }

    /** The compact, ASCII-only persisted form. Never contains prompt text. */
    fun payload(): ReasoningPayload = ReasoningPayload(
        scenarioId = scenarioId,
        scenarioVersion = scenarioVersion,
        family = family,
        prevalence = prevalence,
        sensitivity = sensitivity,
        falsePositiveRate = falsePositiveRate,
        options = options,
        correctOption = correctOption,
    )

    fun prompt(language: String): String = if (language == "en") promptEn else promptFa

    fun population(language: String): String = if (language == "en") populationEn else populationFa

    fun evidence(language: String): String = if (language == "en") evidenceEn else evidenceFa

    fun explanation(language: String): String = if (language == "en") explanationEn else explanationFa

    companion object {
        const val FAMILY_CONFLICTING = "CONFLICTING"
        const val FAMILY_ALIGNED = "ALIGNED"
    }
}

/**
 * The persisted form of a [ReasoningTrial] (`v1`).
 *
 * Format: `v1|scenario=<slug>|ver=<n>|family=<F>|pr=<p>|se=<p>|fpr=<p>|opts=<a,b,c,d>|correct=<x>`
 *
 * It is self-contained for scoring: the analysis recomputes the normative posterior from the
 * three stored rates and checks the stored option set, so an exported record can be audited
 * without the app's catalogue.
 */
data class ReasoningPayload(
    val scenarioId: String,
    val scenarioVersion: Int,
    val family: String,
    val prevalence: Double,
    val sensitivity: Double,
    val falsePositiveRate: Double,
    val options: List<Int>,
    val correctOption: Int,
) {
    fun encode(): String = "v1" +
        "|scenario=$scenarioId" +
        "|ver=$scenarioVersion" +
        "|family=$family" +
        "|pr=${format(prevalence)}" +
        "|se=${format(sensitivity)}" +
        "|fpr=${format(falsePositiveRate)}" +
        "|opts=${options.joinToString(",")}" +
        "|correct=$correctOption"

    companion object {
        private fun format(value: Double): String =
            String.format(java.util.Locale.US, "%.6f", value)

        fun decode(text: String): ReasoningPayload? {
            if (!text.startsWith("v1|")) return null
            val parts = text.split('|')
            if (parts.size != 9) return null
            if (!parts[1].startsWith("scenario=")) return null
            if (!parts[2].startsWith("ver=")) return null
            if (!parts[3].startsWith("family=")) return null
            if (!parts[4].startsWith("pr=")) return null
            if (!parts[5].startsWith("se=")) return null
            if (!parts[6].startsWith("fpr=")) return null
            if (!parts[7].startsWith("opts=")) return null
            if (!parts[8].startsWith("correct=")) return null

            val scenarioId = parts[1].removePrefix("scenario=")
            if (!scenarioId.matches(Regex("^[a-z0-9]+(-[a-z0-9]+)*$"))) return null
            val version = parts[2].removePrefix("ver=").toIntOrNull() ?: return null
            if (version < 1) return null
            val family = parts[3].removePrefix("family=")
            if (family != ReasoningTrial.FAMILY_CONFLICTING && family != ReasoningTrial.FAMILY_ALIGNED) {
                return null
            }
            val prevalence = parts[4].removePrefix("pr=").toDoubleOrNull() ?: return null
            val sensitivity = parts[5].removePrefix("se=").toDoubleOrNull() ?: return null
            val fpr = parts[6].removePrefix("fpr=").toDoubleOrNull() ?: return null
            if (!prevalence.isFinite() || prevalence <= 0.0 || prevalence >= 1.0) return null
            if (!sensitivity.isFinite() || sensitivity <= 0.0 || sensitivity > 1.0) return null
            if (!fpr.isFinite() || fpr <= 0.0 || fpr >= 1.0 || fpr >= sensitivity) return null

            val options = parts[7].removePrefix("opts=").split(',').map { it.toIntOrNull() ?: return null }
            if (options.size != 4 || options.distinct().size != 4) return null
            if (options.any { it !in 0..100 }) return null
            val correct = parts[8].removePrefix("correct=").toIntOrNull() ?: return null
            if (correct !in options) return null

            return ReasoningPayload(
                scenarioId = scenarioId,
                scenarioVersion = version,
                family = family,
                prevalence = prevalence,
                sensitivity = sensitivity,
                falsePositiveRate = fpr,
                options = options,
                correctOption = correct,
            )
        }
    }
}
