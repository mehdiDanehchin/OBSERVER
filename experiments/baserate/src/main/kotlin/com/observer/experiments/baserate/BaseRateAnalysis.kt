package com.observer.experiments.baserate

import com.observer.core.measurement.Interval
import com.observer.core.measurement.Statistics
import com.observer.core.model.ExperimentProtocol
import com.observer.core.model.ReasoningPayload
import com.observer.core.model.ResponseValidity
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialResponse

/** Per-trial record used by the results screen to show what was chosen and why. */
data class ReasoningOutcome(
    val scenarioId: String,
    val family: String,
    val chosenPercent: Int?,
    val correctPercent: Int,
    /** The sensitivity option: what a base-rate-neglecting answer looks like. */
    val neglectPercent: Int?,
    val isCorrect: Boolean?,
    val reactionTimeMs: Double?,
    val accuracyEligible: Boolean,
    val rtEligible: Boolean,
    /** Null for an analysed trial, otherwise a stable reason code. */
    val exclusion: String?,
)

data class ReasoningExclusions(
    val missingPayload: Int = 0,
    val inconsistentPayload: Int = 0,
    val invalid: Int = 0,
    val tooFast: Int = 0,
) {
    val accuracyExcluded: Int get() = missingPayload + inconsistentPayload + invalid
}

data class ReasoningFamilySummary(
    val presented: Int = 0,
    val accuracyEligible: Int = 0,
    val correct: Int = 0,
    val accuracy: Double? = null,
    val medianRtMs: Double? = null,
) {
    companion object {
        fun of(presented: Int, eligible: List<ReasoningOutcome>): ReasoningFamilySummary {
            val correct = eligible.count { it.isCorrect == true }
            val rts = eligible.filter { it.rtEligible }.mapNotNull { it.reactionTimeMs }
            return ReasoningFamilySummary(
                presented = presented,
                accuracyEligible = eligible.size,
                correct = correct,
                accuracy = if (eligible.isEmpty()) null else correct.toDouble() / eligible.size,
                medianRtMs = Statistics.median(rts),
            )
        }
    }
}

/**
 * Data-quality markers. A flag whose inputs are absent stays `false`; the one rule that cannot
 * be evaluated without data is represented by [insufficientData], which is explicit.
 */
data class ReasoningFlags(
    val insufficientData: Boolean = false,
    val incompleteSession: Boolean = false,
    val missingPayload: Boolean = false,
    val inconsistentPayload: Boolean = false,
    val lowAccuracy: Boolean = false,
    val ceilingAccuracy: Boolean = false,
    val responseBias: Boolean = false,
    val fastGuessing: Boolean = false,
    val protocolHashMismatch: Boolean = false,
)

/**
 * R01 descriptive metrics.
 *
 * No d′, no composite, no p-value and no general-ability score is produced. The two behavioural
 * indices are:
 *  - `neglectRate`: the share of conflicting trials where the participant chose the test
 *    sensitivity instead of the posterior — the operational signature of base-rate neglect;
 *  - `integrationGap`: accuracy on aligned minus accuracy on conflicting trials. A large gap
 *    means the participant's answers track the evidence and not the base rate.
 */
data class BaseRateMetrics(
    val presentedMain: Int = 0,
    val practicePresented: Int = 0,
    val accuracyOverall: Double? = null,
    val accuracyOverallN: Int = 0,
    val accuracyCi: Interval? = null,
    val conflicting: ReasoningFamilySummary = ReasoningFamilySummary(),
    val aligned: ReasoningFamilySummary = ReasoningFamilySummary(),
    val neglectRate: Double? = null,
    val neglectN: Int = 0,
    val integrationGap: Double? = null,
    val medianRtOverallMs: Double? = null,
    val exclusions: ReasoningExclusions = ReasoningExclusions(),
    val flags: ReasoningFlags = ReasoningFlags(),
    val outcomes: List<ReasoningOutcome> = emptyList(),
)

object BaseRateAnalysis {

    private const val EXCLUSION_MISSING = "missingPayload"
    private const val EXCLUSION_INCONSISTENT = "inconsistentPayload"
    private const val EXCLUSION_INVALID = "invalid"
    private const val EXCLUSION_TOO_FAST = "tooFast"

    fun analyze(
        responses: List<TrialResponse>,
        protocol: ExperimentProtocol = BaseRateProtocol.protocol,
        sessionProtocolHash: String? = null,
    ): BaseRateMetrics {
        val main = responses.filter { it.block == TrialBlock.MAIN }.sortedBy { it.trialIndex }
        val practice = responses.count { it.block == TrialBlock.PRACTICE }

        var missing = 0
        var inconsistent = 0
        var invalid = 0
        var tooFast = 0
        val outcomes = mutableListOf<ReasoningOutcome>()

        for (response in main) {
            val payload = ReasoningPayload.decode(response.stimulusPayload)
            if (payload == null) {
                missing++
                outcomes += excluded(response, EXCLUSION_MISSING, expected = null)
                continue
            }
            val expected = runCatching {
                BaseRateMath.normativePercent(
                    payload.prevalence,
                    payload.sensitivity,
                    payload.falsePositiveRate,
                )
            }.getOrNull()
            val expectedOptions = runCatching {
                BaseRateMath.optionSet(
                    payload.prevalence,
                    payload.sensitivity,
                    payload.falsePositiveRate,
                    payload.family,
                )
            }.getOrNull()

            // The stored record must agree with the published arithmetic and with its own
            // condition; anything else is inconsistent and is never scored.
            val consistent = expected != null &&
                expectedOptions != null &&
                payload.correctOption == expected &&
                payload.options.sorted() == expectedOptions &&
                payload.family == response.condition

            if (!consistent) {
                inconsistent++
                outcomes += excluded(response, EXCLUSION_INCONSISTENT, expected = null)
                continue
            }
            if (response.validity != ResponseValidity.VALID) {
                invalid++
                outcomes += excluded(response, EXCLUSION_INVALID, expected = expected)
                continue
            }
            val chosen = response.userAnswer.toIntOrNull()
            if (chosen == null) {
                invalid++
                outcomes += excluded(response, EXCLUSION_INVALID, expected = expected)
                continue
            }

            val rt = response.reactionTimeMs
            val isFast = rt != null && rt < protocol.scoring.reactionTimeMinMs
            if (isFast) tooFast++
            outcomes += ReasoningOutcome(
                scenarioId = payload.scenarioId,
                family = payload.family,
                chosenPercent = chosen,
                correctPercent = expected,
                neglectPercent = BaseRateMath.neglectPercent(payload.sensitivity),
                isCorrect = chosen == expected,
                reactionTimeMs = rt,
                accuracyEligible = true,
                rtEligible = !isFast && rt != null,
                exclusion = null,
            )
        }

        val eligible = outcomes.filter { it.accuracyEligible }
        val correct = eligible.count { it.isCorrect == true }
        val overallAccuracy = if (eligible.isEmpty()) null else correct.toDouble() / eligible.size
        val conflicting = eligible.filter { it.family == BaseRateProtocol.CONFLICTING }
        val aligned = eligible.filter { it.family == BaseRateProtocol.ALIGNED }

        val conflictingSummary = ReasoningFamilySummary.of(
            presented = main.count { it.condition == BaseRateProtocol.CONFLICTING },
            eligible = conflicting,
        )
        val alignedSummary = ReasoningFamilySummary.of(
            presented = main.count { it.condition == BaseRateProtocol.ALIGNED },
            eligible = aligned,
        )

        // The neglect answer is the sensitivity; in a conflicting scenario it is never the
        // normative answer, so choosing it is unambiguously base-rate neglect.
        val neglectHits = conflicting.count { outcome ->
            outcome.neglectPercent != null &&
                outcome.chosenPercent == outcome.neglectPercent &&
                outcome.correctPercent != outcome.neglectPercent
        }
        val neglectRate = if (conflicting.isEmpty()) null else neglectHits.toDouble() / conflicting.size

        val integrationGap = if (conflictingSummary.accuracy != null && alignedSummary.accuracy != null) {
            alignedSummary.accuracy - conflictingSummary.accuracy
        } else {
            null
        }

        val rtEligible = eligible.filter { it.rtEligible }
        val medianRt = Statistics.median(rtEligible.mapNotNull { it.reactionTimeMs })

        val chosenCounts = eligible.mapNotNull { it.chosenPercent }
            .groupingBy { it }
            .eachCount()
        val dominantShare = chosenCounts.values.maxOrNull()?.toDouble()
            ?.div(eligible.size.coerceAtLeast(1)) ?: 0.0

        val flags = ReasoningFlags(
            insufficientData = overallAccuracy == null,
            incompleteSession = main.size < protocol.design.mainTrialCount,
            missingPayload = missing > 0,
            inconsistentPayload = inconsistent > 0,
            lowAccuracy = overallAccuracy != null && overallAccuracy <= 0.25,
            ceilingAccuracy = overallAccuracy != null && overallAccuracy == 1.0 && eligible.size >= 6,
            responseBias = eligible.size >= 6 && dominantShare > 0.60,
            fastGuessing = medianRt != null && medianRt < 1_500.0,
            protocolHashMismatch = sessionProtocolHash != null &&
                sessionProtocolHash != protocol.protocolHash.value,
        )

        return BaseRateMetrics(
            presentedMain = main.size,
            practicePresented = practice,
            accuracyOverall = overallAccuracy,
            accuracyOverallN = eligible.size,
            accuracyCi = if (eligible.isEmpty()) null else Statistics.wilson(correct, eligible.size),
            conflicting = conflictingSummary,
            aligned = alignedSummary,
            neglectRate = neglectRate,
            neglectN = conflicting.size,
            integrationGap = integrationGap,
            medianRtOverallMs = medianRt,
            exclusions = ReasoningExclusions(
                missingPayload = missing,
                inconsistentPayload = inconsistent,
                invalid = invalid,
                tooFast = tooFast,
            ),
            flags = flags,
            outcomes = outcomes,
        )
    }

    private fun excluded(
        response: TrialResponse,
        reason: String,
        expected: Int?,
    ): ReasoningOutcome = ReasoningOutcome(
        scenarioId = ReasoningPayload.decode(response.stimulusPayload)?.scenarioId ?: "",
        family = response.condition,
        chosenPercent = response.userAnswer.toIntOrNull(),
        correctPercent = expected ?: 0,
        neglectPercent = null,
        isCorrect = null,
        reactionTimeMs = response.reactionTimeMs,
        accuracyEligible = false,
        rtEligible = false,
        exclusion = reason,
    )
}
