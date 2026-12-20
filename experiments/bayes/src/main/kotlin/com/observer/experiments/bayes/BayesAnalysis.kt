package com.observer.experiments.bayes

import com.observer.core.measurement.Statistics
import com.observer.core.model.BayesPayload
import com.observer.core.model.BayesTrial
import com.observer.core.model.ExperimentProtocol
import com.observer.core.model.ResponseValidity
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialResponse
import kotlin.math.abs

/** One analysed step, and what the participant estimated at that step. */
data class BayesOutcome(
    val scenarioId: String,
    val family: String,
    val stepIndex: Int,
    val totalSteps: Int,
    val priorPercent: Int,
    val estimatePercent: Int?,
    val normativePercent: Int,
    val absoluteError: Int?,
    val previousEstimatePercent: Int?,
    val previousNormativePercent: Int?,
    /** True when the estimate moved in the same direction as the normative posterior. */
    val directionCorrect: Boolean?,
    val reactionTimeMs: Double?,
    val rtEligible: Boolean,
    /** Null for an analysed step, otherwise a stable reason code. */
    val exclusion: String?,
)

/** A scenario reconstructed from its steps, in step order. */
data class BayesScenarioSummary(
    val scenarioId: String,
    val family: String,
    val priorPercent: Int,
    val stepsPresented: Int,
    val totalSteps: Int,
    val firstEstimatePercent: Int?,
    val firstNormativePercent: Int?,
    val lastEstimatePercent: Int?,
    val lastNormativePercent: Int?,
    val meanAbsoluteError: Double?,
    val finalError: Int?,
    val directionCorrect: Int,
    val directionN: Int,
    val complete: Boolean,
)

data class BayesFamilySummary(
    val presented: Int = 0,
    val estimateN: Int = 0,
    val meanAbsoluteError: Double? = null,
    val finalError: Double? = null,
    val finalN: Int = 0,
)

data class BayesExclusions(
    val missingPayload: Int = 0,
    val inconsistentPayload: Int = 0,
    val invalidResponse: Int = 0,
    /** Counted separately; fast steps remain in the estimation-error metrics. */
    val tooFast: Int = 0,
) {
    val total: Int get() = missingPayload + inconsistentPayload + invalidResponse
}

/**
 * Data-quality markers. These describe the session's records, not the participant's ability.
 */
data class BayesFlags(
    val insufficientData: Boolean = false,
    val incompleteSession: Boolean = false,
    val missingPayload: Boolean = false,
    val inconsistentPayload: Boolean = false,
    val invalidResponse: Boolean = false,
    val fixedEstimate: Boolean = false,
    val fastGuessing: Boolean = false,
    val protocolHashMismatch: Boolean = false,
)

/**
 * R02 descriptive metrics.
 *
 * `meanAbsoluteError` and `finalPosteriorError` are percentage points. `initialPriorDeviation`
 * is the mean distance between the first estimate and the prior the participant was shown, so
 * it indexes movement away from the anchor, not accuracy. `directionalAccuracy` is the share of
 * successive steps where the estimate moved in the same direction as the normative posterior.
 *
 * No ability score, reliability coefficient or diagnostic label is produced.
 */
data class BayesMetrics(
    val presentedMain: Int = 0,
    val practicePresented: Int = 0,
    val scenariosPresented: Int = 0,
    val estimateN: Int = 0,
    val meanAbsoluteError: Double? = null,
    val finalPosteriorError: Double? = null,
    val finalN: Int = 0,
    val initialPriorDeviation: Double? = null,
    val initialN: Int = 0,
    val directionalAccuracy: Double? = null,
    val directionN: Int = 0,
    val byFamily: Map<String, BayesFamilySummary> = emptyMap(),
    val exclusions: BayesExclusions = BayesExclusions(),
    val flags: BayesFlags = BayesFlags(),
    val outcomes: List<BayesOutcome> = emptyList(),
    val scenarios: List<BayesScenarioSummary> = emptyList(),
)

object BayesAnalysis {

    private const val MISSING = "missingPayload"
    private const val INCONSISTENT = "inconsistentPayload"
    private const val INVALID = "invalidResponse"

    private data class Parsed(
        val response: TrialResponse,
        val payload: BayesPayload,
        val estimate: Int,
        /** The validated normative percent, recomputed from the payload's prior and likelihoods. */
        val normativePercent: Int,
        val tooFast: Boolean,
    )

    fun analyze(
        responses: List<TrialResponse>,
        protocol: ExperimentProtocol = BayesProtocol.protocol,
        sessionProtocolHash: String? = null,
    ): BayesMetrics {
        val main = responses.filter { it.block == TrialBlock.MAIN }.sortedBy { it.trialIndex }
        val practice = responses.count { it.block == TrialBlock.PRACTICE }

        var missing = 0
        var inconsistent = 0
        var invalid = 0
        var tooFast = 0
        val errorByIndex = mutableMapOf<Int, String>()
        val parsedByIndex = mutableMapOf<Int, Parsed>()

        for (response in main) {
            val payload = BayesPayload.decode(response.stimulusPayload)
            if (payload == null) {
                missing++
                errorByIndex[response.trialIndex] = MISSING
                continue
            }
            val computed = runCatching { BayesMath.posterior(payload.prior, payload.evidence) }.getOrNull()
            val expected = computed?.let(BayesMath::percent)
            val catalogue = BayesScenarios.byId(payload.scenarioId)
            val matchesCatalogue = catalogue != null &&
                catalogue.family == payload.family &&
                abs(catalogue.prior - payload.prior) <= 1e-9 &&
                catalogue.evidence.size == payload.totalSteps &&
                catalogue.evidence.take(payload.stepIndex).zip(payload.evidence).all { (authored, stored) ->
                    abs(authored.givenHypothesis - stored.givenHypothesis) <= 1e-9 &&
                        abs(authored.givenAlternative - stored.givenAlternative) <= 1e-9
                }
            val consistent = computed != null && expected != null &&
                payload.stepIndex == payload.evidence.size &&
                payload.family == response.condition &&
                matchesCatalogue &&
                // The payload stores six decimals; compare at a tolerance well below one
                // percentage point. The answer key itself is checked against the recomputed
                // full-precision percent, not against the rounded stored audit value.
                abs(payload.normativeProbability - computed) <= 1e-5 &&
                response.correctAnswer.toIntOrNull() == expected
            if (!consistent) {
                inconsistent++
                errorByIndex[response.trialIndex] = INCONSISTENT
                continue
            }
            if (response.validity != ResponseValidity.VALID) {
                invalid++
                errorByIndex[response.trialIndex] = INVALID
                continue
            }
            val estimate = response.userAnswer.toIntOrNull()
            if (estimate == null || estimate !in 0..100) {
                invalid++
                errorByIndex[response.trialIndex] = INVALID
                continue
            }
            val rt = response.reactionTimeMs
            val isFast = rt != null && rt < protocol.scoring.reactionTimeMinMs
            if (isFast) tooFast++
            parsedByIndex[response.trialIndex] = Parsed(response, payload, estimate, expected, isFast)
        }

        // Reconstruct each scenario and reject sequences with a gap, duplicate, reordered step
        // or a disagreement about the prior/total length. A missing tail is an incomplete
        // session, not a corrupt record.
        val grouped = linkedMapOf<String, MutableList<Parsed>>()
        for (parsed in parsedByIndex.values) {
            grouped.getOrPut(parsed.payload.scenarioId) { mutableListOf() }.add(parsed)
        }
        val invalidGroups = mutableListOf<String>()
        for ((scenarioId, group) in grouped) {
            val sorted = group.sortedBy { it.payload.stepIndex }
            val totalSteps = sorted.first().payload.totalSteps
            val prior = sorted.first().payload.prior
            val family = sorted.first().payload.family
            val steps = sorted.map { it.payload.stepIndex }
            // A group may start above step 1 when earlier steps were excluded on their own
            // merits; what must hold is that the surviving steps are unique, contiguous and
            // inside the declared sequence.
            val stepsAreContiguous = steps.zipWithNext().all { (a, b) -> b == a + 1 }
            val stepsInRange = steps.all { it in 1..totalSteps }
            val metadataAgrees = sorted.all {
                it.payload.totalSteps == totalSteps &&
                    it.payload.prior == prior &&
                    it.payload.family == family
            }
            val presentationOrderAgrees = sorted.zipWithNext().all { (a, b) ->
                a.response.trialIndex < b.response.trialIndex
            }
            if (!stepsAreContiguous || !stepsInRange || !metadataAgrees || !presentationOrderAgrees) {
                invalidGroups += scenarioId
                for (parsed in sorted) {
                    errorByIndex[parsed.response.trialIndex] = INCONSISTENT
                    parsedByIndex.remove(parsed.response.trialIndex)
                    inconsistent++
                }
            }
        }
        invalidGroups.forEach { grouped.remove(it) }

        val previousByIndex = mutableMapOf<Int, Parsed>()
        val orderedGroups = grouped.values.map { it.sortedBy { p -> p.payload.stepIndex } }
        for (group in orderedGroups) {
            group.zipWithNext().forEach { (a, b) -> previousByIndex[b.response.trialIndex] = a }
        }

        val outcomeByIndex = mutableMapOf<Int, BayesOutcome>()
        for (parsed in parsedByIndex.values) {
            val payload = parsed.payload
            val normative = parsed.normativePercent
            val priorPercent = BayesMath.percent(payload.prior)
            val previous = previousByIndex[parsed.response.trialIndex]
            val previousEstimate = previous?.estimate
            val previousNormative = previous?.normativePercent
            val directionCorrect = if (previousEstimate != null && previousNormative != null &&
                normative != previousNormative
            ) {
                val estimateDelta = parsed.estimate - previousEstimate
                val normativeDelta = normative - previousNormative
                (estimateDelta > 0 && normativeDelta > 0) ||
                    (estimateDelta < 0 && normativeDelta < 0)
            } else {
                null
            }
            outcomeByIndex[parsed.response.trialIndex] = BayesOutcome(
                scenarioId = payload.scenarioId,
                family = payload.family,
                stepIndex = payload.stepIndex,
                totalSteps = payload.totalSteps,
                priorPercent = priorPercent,
                estimatePercent = parsed.estimate,
                normativePercent = normative,
                absoluteError = abs(parsed.estimate - normative),
                previousEstimatePercent = previousEstimate,
                previousNormativePercent = previousNormative,
                directionCorrect = directionCorrect,
                reactionTimeMs = parsed.response.reactionTimeMs,
                rtEligible = !parsed.tooFast && parsed.response.reactionTimeMs != null,
                exclusion = null,
            )
        }

        for (response in main) {
            val code = errorByIndex[response.trialIndex] ?: continue
            if (outcomeByIndex.containsKey(response.trialIndex)) continue
            outcomeByIndex[response.trialIndex] = excluded(response, code)
        }

        val outcomes = main.mapNotNull { outcomeByIndex[it.trialIndex] }
        val eligible = outcomes.filter { it.exclusion == null }
        val meanAbsoluteError = if (eligible.isEmpty()) {
            null
        } else {
            eligible.mapNotNull { it.absoluteError }.average()
        }

        val firstSteps = orderedGroups.mapNotNull { group ->
            group.firstOrNull { it.payload.stepIndex == 1 }
        }
        val initialDeviations = firstSteps.map {
            abs(it.estimate - BayesMath.percent(it.payload.prior)).toDouble()
        }
        val initialPriorDeviation = if (initialDeviations.isEmpty()) null else initialDeviations.average()

        val directional = eligible.filter { it.directionCorrect != null }
        val directionalAccuracy = if (directional.isEmpty()) {
            null
        } else {
            directional.count { it.directionCorrect == true }.toDouble() / directional.size
        }

        val summaries = orderedGroups.map { group -> summarize(group, outcomeByIndex) }
        val complete = summaries.filter { it.complete }
        val finalErrors = complete.mapNotNull { it.finalError }.map { it.toDouble() }
        val finalPosteriorError = if (finalErrors.isEmpty()) null else finalErrors.average()

        val familySummaries = listOf(
            BayesTrial.FAMILY_INCREASING,
            BayesTrial.FAMILY_DECREASING,
            BayesTrial.FAMILY_MIXED,
        ).associateWith { family ->
            val familyOutcomes = eligible.filter { it.family == family }
            val familyComplete = complete.filter { it.family == family }
            val familyFinal = familyComplete.mapNotNull { it.finalError }.map { it.toDouble() }
            BayesFamilySummary(
                presented = main.count { it.condition == family },
                estimateN = familyOutcomes.size,
                meanAbsoluteError = if (familyOutcomes.isEmpty()) {
                    null
                } else {
                    familyOutcomes.mapNotNull { it.absoluteError }.average()
                },
                finalError = if (familyFinal.isEmpty()) null else familyFinal.average(),
                finalN = familyFinal.size,
            )
        }

        val rtEligible = eligible.filter { it.rtEligible }.mapNotNull { it.reactionTimeMs }
        val medianRt = Statistics.median(rtEligible)
        val transitions = eligible.filter { it.previousEstimatePercent != null }
        val flags = BayesFlags(
            insufficientData = eligible.isEmpty(),
            incompleteSession = main.size < protocol.design.mainTrialCount,
            missingPayload = missing > 0,
            inconsistentPayload = inconsistent > 0,
            invalidResponse = invalid > 0,
            fixedEstimate = transitions.size >= 2 &&
                transitions.all { it.estimatePercent == it.previousEstimatePercent },
            fastGuessing = medianRt != null && medianRt < protocol.scoring.reactionTimeMinMs,
            protocolHashMismatch = sessionProtocolHash != null &&
                sessionProtocolHash != protocol.protocolHash.value,
        )

        return BayesMetrics(
            presentedMain = main.size,
            practicePresented = practice,
            scenariosPresented = grouped.size,
            estimateN = eligible.size,
            meanAbsoluteError = meanAbsoluteError,
            finalPosteriorError = finalPosteriorError,
            finalN = finalErrors.size,
            initialPriorDeviation = initialPriorDeviation,
            initialN = initialDeviations.size,
            directionalAccuracy = directionalAccuracy,
            directionN = directional.size,
            byFamily = familySummaries,
            exclusions = BayesExclusions(
                missingPayload = missing,
                inconsistentPayload = inconsistent,
                invalidResponse = invalid,
                tooFast = tooFast,
            ),
            flags = flags,
            outcomes = outcomes,
            scenarios = summaries,
        )
    }

    private fun summarize(
        group: List<Parsed>,
        outcomeByIndex: Map<Int, BayesOutcome>,
    ): BayesScenarioSummary {
        val first = group.first()
        val outcomes = group.mapNotNull { outcomeByIndex[it.response.trialIndex] }
        val comparable = outcomes.filter { it.absoluteError != null }
        val complete = group.size == first.payload.totalSteps
        val directional = outcomes.filter { it.directionCorrect != null }
        return BayesScenarioSummary(
            scenarioId = first.payload.scenarioId,
            family = first.payload.family,
            priorPercent = BayesMath.percent(first.payload.prior),
            stepsPresented = group.size,
            totalSteps = first.payload.totalSteps,
            firstEstimatePercent = outcomes.firstOrNull()?.estimatePercent,
            firstNormativePercent = outcomes.firstOrNull()?.normativePercent,
            lastEstimatePercent = if (complete) outcomes.lastOrNull()?.estimatePercent else null,
            lastNormativePercent = if (complete) outcomes.lastOrNull()?.normativePercent else null,
            meanAbsoluteError = if (comparable.isEmpty()) {
                null
            } else {
                comparable.mapNotNull { it.absoluteError }.average()
            },
            finalError = if (complete) outcomes.lastOrNull()?.absoluteError else null,
            directionCorrect = directional.count { it.directionCorrect == true },
            directionN = directional.size,
            complete = complete,
        )
    }

    private fun excluded(response: TrialResponse, code: String): BayesOutcome {
        val payload = BayesPayload.decode(response.stimulusPayload)
        return BayesOutcome(
            scenarioId = payload?.scenarioId ?: "",
            family = payload?.family ?: response.condition,
            stepIndex = payload?.stepIndex ?: 0,
            totalSteps = payload?.totalSteps ?: 0,
            priorPercent = payload?.let { BayesMath.percent(it.prior) } ?: 0,
            estimatePercent = response.userAnswer.toIntOrNull()?.takeIf { it in 0..100 },
            normativePercent = payload?.let { BayesMath.percent(it.normativeProbability) } ?: 0,
            absoluteError = null,
            previousEstimatePercent = null,
            previousNormativePercent = null,
            directionCorrect = null,
            reactionTimeMs = response.reactionTimeMs,
            rtEligible = false,
            exclusion = code,
        )
    }
}
