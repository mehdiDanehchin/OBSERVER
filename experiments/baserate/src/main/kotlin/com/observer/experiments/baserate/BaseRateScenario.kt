package com.observer.experiments.baserate

import com.observer.core.model.ReasoningTrial
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Normative Bayesian math for R01, in one place.
 *
 * The task asks for `P(H|E)`: the probability that the condition holds given a positive test.
 * With a prevalence `P(H)`, a sensitivity `P(E|H)` and a false-positive rate `P(E|¬H)`:
 *
 *     P(H|E) = P(E|H)·P(H) / ( P(E|H)·P(H) + P(E|¬H)·(1 − P(H)) )
 *
 * Nothing here is fitted or estimated: every number is a closed-form function of the three
 * values a scenario declares, so the normative answer is reproducible by hand.
 */
object BaseRateMath {

    /** The posterior probability, in [0, 1]. Throws on inputs that cannot describe a test. */
    fun posterior(prevalence: Double, sensitivity: Double, falsePositiveRate: Double): Double {
        require(prevalence.isFinite() && prevalence > 0.0 && prevalence < 1.0) {
            "prevalence must be in (0, 1)"
        }
        require(sensitivity.isFinite() && sensitivity > 0.0 && sensitivity <= 1.0) {
            "sensitivity must be in (0, 1]"
        }
        require(falsePositiveRate.isFinite() && falsePositiveRate > 0.0 && falsePositiveRate < 1.0) {
            "false-positive rate must be in (0, 1)"
        }
        require(falsePositiveRate < sensitivity) {
            "a test must be more sensitive than its false-positive rate"
        }
        val hit = sensitivity * prevalence
        return hit / (hit + falsePositiveRate * (1.0 - prevalence))
    }

    /** The posterior as a whole percentage — the value a participant selects. */
    fun normativePercent(prevalence: Double, sensitivity: Double, falsePositiveRate: Double): Int =
        (posterior(prevalence, sensitivity, falsePositiveRate) * 100.0).roundToInt()

    /**
     * The four answer options, ascending.
     *
     * Conflicting items carry the sensitivity as a trap: a participant who ignores the base rate
     * picks it and is wrong. Aligned items deliberately **omit** the sensitivity — their answer
     * is the highest option, so a participant who simply trusts a good test lands on the
     * normative answer. That asymmetry is what separates the two families behaviourally: a
     * neglectful responder scores high on aligned and low on conflicting items.
     *
     * The aligned fourth option is a neutral 50% anchor. Returns null when the four values are
     * not distinct — such a scenario is ambiguous and must not ship.
     */
    fun optionSet(
        prevalence: Double,
        sensitivity: Double,
        falsePositiveRate: Double,
        family: String,
    ): List<Int>? {
        val correct = normativePercent(prevalence, sensitivity, falsePositiveRate)
        val complement = 100 - correct
        val falsePositivePercent = (falsePositiveRate * 100.0).roundToInt()
        val fourth = if (family == FAMILY_CONFLICTING) {
            (sensitivity * 100.0).roundToInt()
        } else {
            NEUTRAL_ANCHOR_PERCENT
        }
        val values = listOf(correct, fourth, complement, falsePositivePercent)
        if (values.distinct().size != 4) return null
        return values.sorted()
    }

    /** The option a participant who ignores the base rate is expected to choose. */
    fun neglectPercent(sensitivity: Double): Int = (sensitivity * 100.0).roundToInt()

    const val FAMILY_CONFLICTING = "CONFLICTING"
    const val FAMILY_ALIGNED = "ALIGNED"

    /** Neutral filler used only in aligned items, where no sensitivity trap is shown. */
    const val NEUTRAL_ANCHOR_PERCENT = 50
}

/**
 * Builds one scenario from its scientific content.
 *
 * The rates are the primary data; the prompt, the population line, the evidence line, the
 * options and the explanation are all derived from them, so the wording can never contradict
 * the arithmetic. Natural frequencies (out of 10,000) are used in the explanation because they
 * make the Bayesian update transparent without requiring the formula.
 */
internal fun scenario(
    id: String,
    family: String,
    prevalence: Double,
    sensitivity: Double,
    falsePositiveRate: Double,
    difficulty: Int,
    vignetteFa: String,
    vignetteEn: String,
    conditionFa: String,
    conditionEn: String,
    sources: List<String>,
): ReasoningTrial {
    val correct = BaseRateMath.normativePercent(prevalence, sensitivity, falsePositiveRate)
    val options = requireNonNull(BaseRateMath.optionSet(prevalence, sensitivity, falsePositiveRate, family), id)
    val sensitivityPercent = (sensitivity * 100.0).roundToInt()
    val falsePositivePercent = (falsePositiveRate * 100.0).roundToInt()
    val prevalencePercent = formatPercentValue(prevalence)

    val populationSize = 10_000
    val affected = (prevalence * populationSize).roundToInt()
    val hitCount = (affected * sensitivity).roundToInt()
    val unaffected = populationSize - affected
    val falseAlarmCount = (unaffected * falsePositiveRate).roundToInt()
    val positiveCount = hitCount + falseAlarmCount
    val frequencyPercent = String.format(Locale.US, "%.1f", 100.0 * hitCount / positiveCount)

    val promptFa = "$vignetteFa با توجه به شیوع و ویژگی‌های آزمون، احتمال اینکه این فرد واقعاً " +
        "$conditionFa داشته باشد چقدر است؟"
    val promptEn = "$vignetteEn Given the prevalence and the test characteristics, what is the " +
        "probability that this person actually has $conditionEn?"

    val populationFa = "در این جمعیت، شیوع $conditionFa برابر $prevalencePercent٪ است: " +
        "از هر ۱۰٬۰۰۰ نفر، $affected نفر آن را دارند."
    val populationEn = "In this population the prevalence of $conditionEn is $prevalencePercent%: " +
        "$affected out of every 10,000 people have it."

    val evidenceFa = "آزمون برای فرد دارای $conditionFa در $sensitivityPercent٪ موارد مثبت می‌دهد. " +
        "برای فرد بدون آن، در $falsePositivePercent٪ موارد به‌اشتباه مثبت می‌دهد."
    val evidenceEn = "The test is positive in $sensitivityPercent% of people who have $conditionEn, " +
        "and falsely positive in $falsePositivePercent% of people who do not."

    val explanationFa = "از هر ۱۰٬۰۰۰ نفر، $affected نفر $conditionFa دارند و آزمون " +
        "$hitCount نفر از آن‌ها را مثبت نشان می‌دهد. از $unaffected نفر بدون آن، " +
        "$falseAlarmCount نفر مثبت کاذب دارند. پس $positiveCount نفر مثبت می‌شوند که فقط " +
        "$hitCount نفرشان واقعاً $conditionFa دارند: $hitCount ÷ $positiveCount ≈ $frequencyPercent٪."
    val explanationEn = "Out of 10,000 people, $affected have $conditionEn and the test detects " +
        "$hitCount of them. Of the $unaffected who do not, $falseAlarmCount test falsely positive. " +
        "So $positiveCount test positive, and only $hitCount of them actually have $conditionEn: " +
        "$hitCount ÷ $positiveCount ≈ $frequencyPercent%."

    require(options.contains(correct)) { "scenario $id: correct option missing" }
    return ReasoningTrial(
        scenarioId = id,
        scenarioVersion = SCENARIO_VERSION,
        family = family,
        promptFa = promptFa,
        promptEn = promptEn,
        populationFa = populationFa,
        populationEn = populationEn,
        evidenceFa = evidenceFa,
        evidenceEn = evidenceEn,
        prevalence = prevalence,
        sensitivity = sensitivity,
        falsePositiveRate = falsePositiveRate,
        options = options,
        correctOption = correct,
        explanationFa = explanationFa,
        explanationEn = explanationEn,
        sources = sources,
        difficulty = difficulty,
    )
}

private fun requireNonNull(value: List<Int>?, id: String): List<Int> =
    value ?: error("scenario $id has colliding answer options; change its rates")

private fun formatPercentValue(value: Double): String {
    val percent = value * 100.0
    return if (percent == percent.roundToInt().toDouble()) {
        percent.roundToInt().toString()
    } else {
        String.format(Locale.US, "%.1f", percent)
    }
}

internal const val SCENARIO_VERSION = 1
