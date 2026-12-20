package com.observer.experiments.confirmationbias

import com.observer.core.measurement.Statistics
import com.observer.core.model.ConfirmationEvidenceOption
import com.observer.core.model.ConfirmationPayload
import com.observer.core.model.ConfirmationPayloadOption
import com.observer.core.model.ConfirmationTrial
import com.observer.core.model.ExperimentProtocol
import com.observer.core.model.ResponseValidity
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialResponse

/** One evidence item the participant inspected, in selection order. */
data class ConfirmationSelection(
    val order: Int,
    val optionId: String,
    val direction: String,
    val strength: String,
    /** The rating given on the following EVAL trial, 1..5; null when the scenario was excluded. */
    val evaluation: Int?,
    val selectionRtMs: Double?,
    val evaluationRtMs: Double?,
)

/** Everything derived from one scenario's response group. */
data class ConfirmationScenarioOutcome(
    val scenarioId: String,
    val initialConfidence: Int?,
    val finalConfidence: Int?,
    val confidenceChange: Int?,
    /** Sum of signed authored strengths of the selected options: strong = 2, weak = 1. */
    val netEvidenceStrength: Int,
    /** `UP`, `DOWN` or `SAME` for a complete scenario; null otherwise. */
    val revisionDirection: String?,
    /**
     * True when the confidence change has the same sign as [netEvidenceStrength]. Null when
     * the net evidence is zero. This is a descriptive consistency check, not an accuracy score.
     */
    val directionConsistent: Boolean?,
    val confirmingSelected: Int,
    val disconfirmingSelected: Int,
    val confirmingAvailable: Int,
    val disconfirmingAvailable: Int,
    val confirmingSelectionRate: Double?,
    val disconfirmingSelectionRate: Double?,
    /** `confirmingSelectionRate − disconfirmingSelectionRate`, in [-1, 1]. */
    val selectionRateDifference: Double?,
    val firstSelectionDirection: String?,
    /** Selected directions in order, for example `CD`. */
    val orderPattern: String?,
    val selections: List<ConfirmationSelection>,
    val exclusion: String?,
    val complete: Boolean,
)

data class ConfirmationEvaluationSummary(
    val confirmingN: Int = 0,
    val confirmingMean: Double? = null,
    val disconfirmingN: Int = 0,
    val disconfirmingMean: Double? = null,
    /** `confirmingMean − disconfirmingMean`; null unless both sides have at least one rating. */
    val difference: Double? = null,
)

data class ConfirmationEvaluationMetrics(
    val overall: ConfirmationEvaluationSummary = ConfirmationEvaluationSummary(),
    val strong: ConfirmationEvaluationSummary = ConfirmationEvaluationSummary(),
    val weak: ConfirmationEvaluationSummary = ConfirmationEvaluationSummary(),
    /** Mean of the available within-strength differences (strong, weak), weighted equally. */
    val strengthAdjustedDifference: Double? = null,
    /** Number of ratings that contributed to [strengthAdjustedDifference]. */
    val strengthAdjustedN: Int = 0,
)

data class ConfirmationExclusions(
    val missingPayload: Int = 0,
    val inconsistentPayload: Int = 0,
    val invalidResponse: Int = 0,
    val invalidSelectionSequence: Int = 0,
    /** Counted separately; fast responses stay in the descriptive metrics. */
    val tooFast: Int = 0,
) {
    val total: Int get() = missingPayload + inconsistentPayload + invalidResponse + invalidSelectionSequence
}

data class ConfirmationFlags(
    val insufficientData: Boolean = false,
    val incompleteSession: Boolean = false,
    val missingPayload: Boolean = false,
    val inconsistentPayload: Boolean = false,
    val invalidResponse: Boolean = false,
    val invalidSelectionSequence: Boolean = false,
    val fixedConfidence: Boolean = false,
    val fastGuessing: Boolean = false,
    val protocolHashMismatch: Boolean = false,
)

/**
 * R03 descriptive metrics.
 *
 * Nothing here is a "confirmation bias score". Selection is reported as counts and as rates over
 * the available balanced opportunities, evaluation as a difference controlling for authored
 * strength, and belief revision as initial, final and change in confidence, split by what kind of
 * evidence was inspected. All of it describes one session; none of it labels a person.
 */
data class ConfirmationMetrics(
    val presentedMain: Int = 0,
    val practicePresented: Int = 0,
    val scenariosPresented: Int = 0,
    val analysedScenarios: Int = 0,
    val completeScenarios: Int = 0,
    val incompleteScenarios: Int = 0,
    val confirmingSelected: Int = 0,
    val disconfirmingSelected: Int = 0,
    val confirmingAvailable: Int = 0,
    val disconfirmingAvailable: Int = 0,
    val confirmingSelectionRate: Double? = null,
    val disconfirmingSelectionRate: Double? = null,
    val selectionRateDifference: Double? = null,
    val confirmationShare: Double? = null,
    val firstSelectionConfirming: Int = 0,
    val firstSelectionN: Int = 0,
    val orderPatterns: Map<String, Int> = emptyMap(),
    val initialConfidenceMean: Double? = null,
    val finalConfidenceMean: Double? = null,
    val meanConfidenceChange: Double? = null,
    val confidenceN: Int = 0,
    val revisionUp: Int = 0,
    val revisionDown: Int = 0,
    val revisionUnchanged: Int = 0,
    /** Mean confidence change in scenarios where only confirming evidence was inspected. */
    val meanChangeConfirmingOnly: Double? = null,
    val confirmingOnlyN: Int = 0,
    val meanChangeDisconfirmingOnly: Double? = null,
    val disconfirmingOnlyN: Int = 0,
    val meanChangeMixed: Double? = null,
    val mixedN: Int = 0,
    val revisionDirectionConsistent: Int = 0,
    val revisionDirectionN: Int = 0,
    val evaluation: ConfirmationEvaluationMetrics = ConfirmationEvaluationMetrics(),
    val exclusions: ConfirmationExclusions = ConfirmationExclusions(),
    val flags: ConfirmationFlags = ConfirmationFlags(),
    val scenarios: List<ConfirmationScenarioOutcome> = emptyList(),
)

/**
 * Analyses an R03 session from its persisted responses.
 *
 * A scenario is analysed only when all of its responses decode, agree with the shipped
 * catalogue, are valid, and form the declared sequence: INITIAL, SELECT/EVAL for every round,
 * FINAL, with distinct selected options in presentation order. Anything else is excluded with a
 * stable code rather than partially scored, because selection counts cannot be compared across
 * scenarios with different opportunities.
 */
object ConfirmationAnalysis {

    private const val MISSING = "missingPayload"
    private const val INCONSISTENT = "inconsistentPayload"
    private const val INVALID = "invalidResponse"
    private const val INVALID_SEQUENCE = "invalidSelectionSequence"
    private const val INCOMPLETE = "incompleteScenario"

    private data class Classified(
        val response: TrialResponse,
        val payload: ConfirmationPayload?,
        val code: String?,
        val tooFast: Boolean,
    )

    private data class ScenarioOutcomeResult(
        val outcome: ConfirmationScenarioOutcome,
        val selections: List<Pair<ConfirmationSelection, ConfirmationEvidenceOption>>,
    )

    fun analyze(
        responses: List<TrialResponse>,
        protocol: ExperimentProtocol = ConfirmationBiasProtocol.protocol,
        sessionProtocolHash: String? = null,
    ): ConfirmationMetrics {
        val main = responses.filter { it.block == TrialBlock.MAIN }.sortedBy { it.trialIndex }
        val practice = responses.count { it.block == TrialBlock.PRACTICE }
        val budget = ConfirmationBiasProtocol.SELECTION_BUDGET

        var missing = 0
        var inconsistent = 0
        var invalid = 0
        var invalidSequence = 0
        var tooFast = 0

        val classified = mutableListOf<Classified>()
        for (response in main) {
            val payload = ConfirmationPayload.decode(response.stimulusPayload)
            if (payload == null) {
                missing++
                classified += Classified(response, null, MISSING, false)
                continue
            }
            val consistent = isCatalogueConsistent(payload, response, budget)
            if (!consistent) {
                inconsistent++
                classified += Classified(response, payload, INCONSISTENT, false)
                continue
            }
            if (response.validity != ResponseValidity.VALID) {
                invalid++
                classified += Classified(response, payload, INVALID, false)
                continue
            }
            val answerOk = when (payload.phase) {
                ConfirmationTrial.PHASE_INITIAL, ConfirmationTrial.PHASE_FINAL ->
                    response.userAnswer.toIntOrNull()?.let {
                        it in ConfirmationBiasProtocol.CONFIDENCE_MIN..ConfirmationBiasProtocol.CONFIDENCE_MAX
                    } == true
                ConfirmationTrial.PHASE_EVAL ->
                    response.userAnswer.toIntOrNull()?.let {
                        it in ConfirmationBiasProtocol.EVAL_MIN..ConfirmationBiasProtocol.EVAL_MAX
                    } == true
                ConfirmationTrial.PHASE_SELECT ->
                    payload.options.any { it.id == response.userAnswer }
                else -> false
            }
            if (!answerOk) {
                if (payload.phase == ConfirmationTrial.PHASE_SELECT) {
                    invalidSequence++
                    classified += Classified(response, payload, INVALID_SEQUENCE, false)
                } else {
                    invalid++
                    classified += Classified(response, payload, INVALID, false)
                }
                continue
            }
            val rt = response.reactionTimeMs
            val fast = rt != null && rt < protocol.scoring.reactionTimeMinMs
            if (fast) tooFast++
            classified += Classified(response, payload, null, fast)
        }

        // Group by scenario, keeping the presentation order inside each group.
        val groups = linkedMapOf<String, MutableList<Classified>>()
        for (item in classified) {
            val scenarioId = item.payload?.scenarioId ?: item.response.stimulusWord
            groups.getOrPut(scenarioId) { mutableListOf() }.add(item)
        }

        val results = mutableListOf<ScenarioOutcomeResult>()
        for ((scenarioId, group) in groups) {
            val sorted = group.sortedBy { it.response.trialIndex }
            val hardCode = pickCode(sorted)
            if (hardCode != null) {
                results += excludedOutcome(scenarioId, sorted, hardCode)
                continue
            }
            val expectedSize = 1 + budget * 2 + 1
            val shapeValid = sorted.size == expectedSize &&
                sorted.count { it.payload?.phase == ConfirmationTrial.PHASE_INITIAL } == 1 &&
                sorted.count { it.payload?.phase == ConfirmationTrial.PHASE_FINAL } == 1 &&
                (1..budget).all { round ->
                    sorted.count {
                        it.payload?.phase == ConfirmationTrial.PHASE_SELECT && it.payload.round == round
                    } == 1 &&
                        sorted.count {
                            it.payload?.phase == ConfirmationTrial.PHASE_EVAL && it.payload.round == round
                        } == 1
                }
            if (!shapeValid) {
                // Before completion there may simply be fewer responses; that is incompleteness,
                // not a corrupt sequence.
                val incomplete = sorted.size < expectedSize
                if (incomplete) {
                    results += excludedOutcome(scenarioId, sorted, INCOMPLETE)
                } else {
                    invalidSequence++
                    results += excludedOutcome(scenarioId, sorted, INVALID_SEQUENCE)
                }
                continue
            }
            val initial = sorted.first { it.payload?.phase == ConfirmationTrial.PHASE_INITIAL }
            val final = sorted.first { it.payload?.phase == ConfirmationTrial.PHASE_FINAL }
            val sequenceOk = initial.response.trialIndex < final.response.trialIndex &&
                (1..budget).all { round ->
                    val select = sorted.first {
                        it.payload?.phase == ConfirmationTrial.PHASE_SELECT && it.payload.round == round
                    }
                    val eval = sorted.first {
                        it.payload?.phase == ConfirmationTrial.PHASE_EVAL && it.payload.round == round
                    }
                    select.response.trialIndex < eval.response.trialIndex
                } &&
                (1 until budget).all { round ->
                    val eval = sorted.first {
                        it.payload?.phase == ConfirmationTrial.PHASE_EVAL && it.payload.round == round
                    }
                    val nextSelect = sorted.first {
                        it.payload?.phase == ConfirmationTrial.PHASE_SELECT && it.payload.round == round + 1
                    }
                    eval.response.trialIndex < nextSelect.response.trialIndex
                }
            val selectionsInOrder = (1..budget).map { round ->
                sorted.first {
                    it.payload?.phase == ConfirmationTrial.PHASE_SELECT && it.payload.round == round
                }
            }
            val distinctSelections = selectionsInOrder.map { it.response.userAnswer }.distinct().size == budget
            if (!sequenceOk || !distinctSelections) {
                invalidSequence++
                results += excludedOutcome(scenarioId, sorted, INVALID_SEQUENCE)
                continue
            }

            results += scoredOutcome(scenarioId, sorted, initial, final, selectionsInOrder, budget)
        }

        val valid = results.map { it.outcome }.filter { it.exclusion == null }
        val incompleteCount = results.map { it.outcome }.count { it.exclusion == INCOMPLETE }

        val confirmingSelected = valid.sumOf { it.confirmingSelected }
        val disconfirmingSelected = valid.sumOf { it.disconfirmingSelected }
        val confirmingAvailable = valid.sumOf { it.confirmingAvailable }
        val disconfirmingAvailable = valid.sumOf { it.disconfirmingAvailable }
        val rateConfirming = valid.mapNotNull { it.confirmingSelectionRate }.takeIf { it.isNotEmpty() }?.average()
        val rateDisconfirming = valid.mapNotNull { it.disconfirmingSelectionRate }.takeIf { it.isNotEmpty() }?.average()
        val rateDifference = valid.mapNotNull { it.selectionRateDifference }.takeIf { it.isNotEmpty() }?.average()
        val totalSelected = confirmingSelected + disconfirmingSelected
        val confirmationShare = if (totalSelected == 0) null else confirmingSelected.toDouble() / totalSelected

        val firstSelections = valid.mapNotNull { it.firstSelectionDirection }
        val firstConfirming = firstSelections.count {
            it == ConfirmationEvidenceOption.DIRECTION_CONFIRMING
        }
        val orderPatterns = valid.mapNotNull { it.orderPattern }.groupingBy { it }.eachCount()

        val changes = valid.mapNotNull { it.confidenceChange }
        val initialConfidence = valid.mapNotNull { it.initialConfidence }
        val finalConfidence = valid.mapNotNull { it.finalConfidence }
        val confirmingOnly = valid.filter { it.confirmingSelected > 0 && it.disconfirmingSelected == 0 }
            .mapNotNull { it.confidenceChange }
        val disconfirmingOnly = valid.filter { it.disconfirmingSelected > 0 && it.confirmingSelected == 0 }
            .mapNotNull { it.confidenceChange }
        val mixed = valid.filter { it.confirmingSelected > 0 && it.disconfirmingSelected > 0 }
            .mapNotNull { it.confidenceChange }
        val consistency = valid.filter { it.directionConsistent != null }

        val ratedItems = results.flatMap { it.selections }.mapNotNull { (selection, _) ->
            selection.evaluation?.let { rating ->
                EvidenceRating(selection.direction, selection.strength, rating)
            }
        }
        val evaluation = ConfirmationEvaluationMetrics(
            overall = evaluationSummary(ratedItems),
            strong = evaluationSummary(ratedItems.filter { it.strength == ConfirmationEvidenceOption.STRENGTH_STRONG }),
            weak = evaluationSummary(ratedItems.filter { it.strength == ConfirmationEvidenceOption.STRENGTH_WEAK }),
        ).let { base ->
            val diffs = listOf(base.strong, base.weak).mapNotNull { it.difference }
            val n = listOf(base.strong, base.weak).filter { it.difference != null }
                .sumOf { it.confirmingN + it.disconfirmingN }
            base.copy(
                strengthAdjustedDifference = diffs.takeIf { it.isNotEmpty() }?.average(),
                strengthAdjustedN = n,
            )
        }

        val validResponseRts = classified
            .filter { it.code == null }
            .mapNotNull { it.response.reactionTimeMs }
        val medianRt = Statistics.median(validResponseRts)
        val flags = ConfirmationFlags(
            insufficientData = valid.isEmpty(),
            incompleteSession = main.size < protocol.design.mainTrialCount,
            missingPayload = missing > 0,
            inconsistentPayload = inconsistent > 0,
            invalidResponse = invalid > 0,
            invalidSelectionSequence = invalidSequence > 0,
            fixedConfidence = changes.isNotEmpty() && changes.all { it == 0 },
            fastGuessing = medianRt != null && medianRt < protocol.scoring.reactionTimeMinMs,
            protocolHashMismatch = sessionProtocolHash != null &&
                sessionProtocolHash != protocol.protocolHash.value,
        )

        return ConfirmationMetrics(
            presentedMain = main.size,
            practicePresented = practice,
            scenariosPresented = groups.size,
            analysedScenarios = valid.size,
            completeScenarios = valid.size,
            incompleteScenarios = incompleteCount,
            confirmingSelected = confirmingSelected,
            disconfirmingSelected = disconfirmingSelected,
            confirmingAvailable = confirmingAvailable,
            disconfirmingAvailable = disconfirmingAvailable,
            confirmingSelectionRate = rateConfirming,
            disconfirmingSelectionRate = rateDisconfirming,
            selectionRateDifference = rateDifference,
            confirmationShare = confirmationShare,
            firstSelectionConfirming = firstConfirming,
            firstSelectionN = firstSelections.size,
            orderPatterns = orderPatterns,
            initialConfidenceMean = initialConfidence.takeIf { it.isNotEmpty() }?.average(),
            finalConfidenceMean = finalConfidence.takeIf { it.isNotEmpty() }?.average(),
            meanConfidenceChange = changes.takeIf { it.isNotEmpty() }?.average(),
            confidenceN = changes.size,
            revisionUp = changes.count { it > 0 },
            revisionDown = changes.count { it < 0 },
            revisionUnchanged = changes.count { it == 0 },
            meanChangeConfirmingOnly = confirmingOnly.takeIf { it.isNotEmpty() }?.average(),
            confirmingOnlyN = confirmingOnly.size,
            meanChangeDisconfirmingOnly = disconfirmingOnly.takeIf { it.isNotEmpty() }?.average(),
            disconfirmingOnlyN = disconfirmingOnly.size,
            meanChangeMixed = mixed.takeIf { it.isNotEmpty() }?.average(),
            mixedN = mixed.size,
            revisionDirectionConsistent = consistency.count { it.directionConsistent == true },
            revisionDirectionN = consistency.size,
            evaluation = evaluation,
            exclusions = ConfirmationExclusions(
                missingPayload = missing,
                inconsistentPayload = inconsistent,
                invalidResponse = invalid,
                invalidSelectionSequence = invalidSequence,
                tooFast = tooFast,
            ),
            flags = flags,
            scenarios = results.map { it.outcome }.sortedBy { it.scenarioId },
        )
    }

    /** A stored payload is consistent when it matches the catalogue, condition, budget and wiring. */
    private fun isCatalogueConsistent(
        payload: ConfirmationPayload,
        response: TrialResponse,
        budget: Int,
    ): Boolean {
        val catalogue = ConfirmationScenarios.byId(payload.scenarioId) ?: return false
        if (payload.scenarioVersion != catalogue.version) return false
        if (response.stimulusWord != payload.scenarioId) return false
        if (response.condition != payload.phase) return false
        if (payload.budget != budget) return false
        if (payload.round !in 0..budget) return false
        val expected = catalogue.options.map {
            ConfirmationPayloadOption(it.id, it.direction, it.strength)
        }
        return payload.options == expected
    }

    private fun pickCode(group: List<Classified>): String? {
        val codes = group.mapNotNull { it.code }
        if (codes.isEmpty()) return null
        return when {
            MISSING in codes -> MISSING
            INCONSISTENT in codes -> INCONSISTENT
            INVALID in codes -> INVALID
            else -> INVALID_SEQUENCE
        }
    }

    private fun scoredOutcome(
        scenarioId: String,
        sorted: List<Classified>,
        initial: Classified,
        final: Classified,
        selectionsInOrder: List<Classified>,
        budget: Int,
    ): ScenarioOutcomeResult {
        val catalogue = ConfirmationScenarios.byId(scenarioId)!!
        val initialConfidence = initial.response.userAnswer.toInt()
        val finalConfidence = final.response.userAnswer.toInt()

        val selections = mutableListOf<ConfirmationSelection>()
        val detailed = mutableListOf<Pair<ConfirmationSelection, ConfirmationEvidenceOption>>()
        var confirmingSelected = 0
        var disconfirmingSelected = 0
        var netStrength = 0
        for ((offset, select) in selectionsInOrder.withIndex()) {
            val round = offset + 1
            val optionId = select.response.userAnswer
            val option = catalogue.options.first { it.id == optionId }
            val eval = sorted.first {
                it.payload?.phase == ConfirmationTrial.PHASE_EVAL && it.payload.round == round
            }
            val rating = eval.response.userAnswer.toInt()
            if (option.isConfirming) confirmingSelected++ else disconfirmingSelected++
            netStrength += option.signedStrength
            val selection = ConfirmationSelection(
                order = round,
                optionId = option.id,
                direction = option.direction,
                strength = option.strength,
                evaluation = rating,
                selectionRtMs = select.response.reactionTimeMs,
                evaluationRtMs = eval.response.reactionTimeMs,
            )
            selections += selection
            detailed += selection to option
        }
        val confirmingAvailable = catalogue.confirmingOptions.size
        val disconfirmingAvailable = catalogue.disconfirmingOptions.size
        val confirmingRate = confirmingSelected.toDouble() / confirmingAvailable
        val disconfirmingRate = disconfirmingSelected.toDouble() / disconfirmingAvailable
        val change = finalConfidence - initialConfidence
        val revisionDirection = when {
            change > 0 -> "UP"
            change < 0 -> "DOWN"
            else -> "SAME"
        }
        val consistent = if (netStrength == 0) {
            null
        } else {
            (change > 0 && netStrength > 0) || (change < 0 && netStrength < 0)
        }
        val outcome = ConfirmationScenarioOutcome(
            scenarioId = scenarioId,
            initialConfidence = initialConfidence,
            finalConfidence = finalConfidence,
            confidenceChange = change,
            netEvidenceStrength = netStrength,
            revisionDirection = revisionDirection,
            directionConsistent = consistent,
            confirmingSelected = confirmingSelected,
            disconfirmingSelected = disconfirmingSelected,
            confirmingAvailable = confirmingAvailable,
            disconfirmingAvailable = disconfirmingAvailable,
            confirmingSelectionRate = confirmingRate,
            disconfirmingSelectionRate = disconfirmingRate,
            selectionRateDifference = confirmingRate - disconfirmingRate,
            firstSelectionDirection = selections.firstOrNull()?.direction,
            orderPattern = selections.joinToString("") {
                if (it.direction == ConfirmationEvidenceOption.DIRECTION_CONFIRMING) "C" else "D"
            },
            selections = selections,
            exclusion = null,
            complete = true,
        )
        return ScenarioOutcomeResult(outcome, detailed)
    }

    private fun excludedOutcome(
        scenarioId: String,
        group: List<Classified>,
        code: String,
    ): ScenarioOutcomeResult {
        val initial = group.firstOrNull { it.payload?.phase == ConfirmationTrial.PHASE_INITIAL }
        val final = group.firstOrNull { it.payload?.phase == ConfirmationTrial.PHASE_FINAL }
        val outcome = ConfirmationScenarioOutcome(
            scenarioId = scenarioId,
            initialConfidence = initial?.response?.userAnswer?.toIntOrNull(),
            finalConfidence = final?.response?.userAnswer?.toIntOrNull(),
            confidenceChange = null,
            netEvidenceStrength = 0,
            revisionDirection = null,
            directionConsistent = null,
            confirmingSelected = 0,
            disconfirmingSelected = 0,
            confirmingAvailable = ConfirmationScenarios.byId(scenarioId)?.confirmingOptions?.size ?: 0,
            disconfirmingAvailable = ConfirmationScenarios.byId(scenarioId)?.disconfirmingOptions?.size ?: 0,
            confirmingSelectionRate = null,
            disconfirmingSelectionRate = null,
            selectionRateDifference = null,
            firstSelectionDirection = null,
            orderPattern = null,
            selections = emptyList(),
            exclusion = code,
            complete = false,
        )
        return ScenarioOutcomeResult(outcome, emptyList())
    }

    private data class EvidenceRating(
        val direction: String,
        val strength: String,
        val value: Int,
    )

    private fun evaluationSummary(items: List<EvidenceRating>): ConfirmationEvaluationSummary {
        val confirming = items.filter { it.direction == ConfirmationEvidenceOption.DIRECTION_CONFIRMING }
            .map { it.value }
        val disconfirming = items.filter { it.direction == ConfirmationEvidenceOption.DIRECTION_DISCONFIRMING }
            .map { it.value }
        val confirmingMean = confirming.takeIf { it.isNotEmpty() }?.average()
        val disconfirmingMean = disconfirming.takeIf { it.isNotEmpty() }?.average()
        return ConfirmationEvaluationSummary(
            confirmingN = confirming.size,
            confirmingMean = confirmingMean,
            disconfirmingN = disconfirming.size,
            disconfirmingMean = disconfirmingMean,
            difference = if (confirmingMean != null && disconfirmingMean != null) {
                confirmingMean - disconfirmingMean
            } else {
                null
            },
        )
    }
}
