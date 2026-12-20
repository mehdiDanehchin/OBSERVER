package com.observer.experiments.capture

import com.observer.core.measurement.Interval
import com.observer.core.measurement.Statistics
import com.observer.core.model.CaptureLayout
import com.observer.core.model.CaptureRole
import com.observer.core.model.ExperimentProtocol
import com.observer.core.model.ResponseValidity
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialResponse

/** Per-cell counts and estimates. A null estimate means the gate was not met, never zero. */
data class CellSummary(
    val condition: String,
    val presented: Int,
    val accuracyEligible: Int,
    val correct: Int,
    val accuracy: Double?,
    val accuracyInterval: Interval?,
    val validRtCount: Int,
    val medianRtMs: Double?,
    val madMs: Double?,
)

/** A difference of two cells. `point` is null when the sample gate was not met. */
data class DifferenceEstimate(
    val point: Double?,
    val interval: Interval?,
    val firstCount: Int,
    val secondCount: Int,
) {
    val reported: Boolean get() = point != null
}

data class ExclusionCounts(
    val inconsistentPayload: Int,
    val missingPayload: Int,
    val invalid: Int,
    val incorrect: Int,
    val tooFast: Int,
    val validRt: Int,
) {
    val total: Int
        get() = inconsistentPayload + missingPayload + invalid + incorrect + tooFast + validRt
}

/**
 * The 15 descriptive data-quality flags. Each is a label, never a score or a diagnosis, and
 * none of them changes a metric. The counts they summarise are always reported separately.
 *
 * A `null` flag means **not evaluated**, not false: its denominator was zero or one of its
 * inputs was undefined (§9.2, §14.1 "not evaluated"). Reporting `false` there would claim the
 * check passed when it never ran, so the tri-state is deliberate.
 */
data class DataQualityFlags(
    val missingPayloadWarning: Boolean?,
    val inconsistentPayloadWarning: Boolean?,
    val invalidRt: Boolean,
    val highRtExclusion: Boolean?,
    val lowAccuracy: Boolean?,
    val chanceAccuracy: Boolean?,
    val ceilingAccuracyTargetPresent: Boolean?,
    val ceilingAccuracyTargetAbsent: Boolean?,
    val responseBias: Boolean?,
    val underpoweredCell: Boolean,
    val fastGuessing: Boolean?,
    val droppedFrames: Boolean?,
    val speedAccuracyTradeoff: Boolean?,
    val incompleteSession: Boolean,
    val protocolHashMismatch: Boolean,
) {
    val raisedCount: Int
        get() = listOf(
            missingPayloadWarning, inconsistentPayloadWarning, invalidRt, highRtExclusion,
            lowAccuracy, chanceAccuracy, ceilingAccuracyTargetPresent, ceilingAccuracyTargetAbsent,
            responseBias, underpoweredCell, fastGuessing, droppedFrames, speedAccuracyTradeoff,
            incompleteSession, protocolHashMismatch,
        ).count { it == true }

    /** Flags whose inputs were absent, so they were never evaluated. */
    val notEvaluatedCount: Int
        get() = listOf(
            missingPayloadWarning, inconsistentPayloadWarning, highRtExclusion, lowAccuracy,
            chanceAccuracy, ceilingAccuracyTargetPresent, ceilingAccuracyTargetAbsent,
            responseBias, fastGuessing, droppedFrames, speedAccuracyTradeoff,
        ).count { it == null }
}

/**
 * Everything P05 reports for one session.
 *
 * Deliberately absent (§8.9, D07): d′, c, Cowan's K, any composite capture score, percentiles,
 * norms and p-values. The primary estimand is the target-present RT capture cost; target-absent
 * and marginal comparisons are secondary and descriptive.
 */
data class CaptureMetrics(
    val sessionHash: String,
    val protocolHash: String,
    val presentedMain: Int,
    val practiceTrials: Int,
    val readinessTrials: Int,
    val exclusions: ExclusionCounts,
    val cells: Map<String, CellSummary>,
    val overallAccuracy: Double?,
    val overallAccuracyInterval: Interval?,
    val overallMedianRtMs: Double?,
    val overallMadMs: Double?,
    val presentRate: Double?,
    val primaryRtCost: DifferenceEstimate,
    val primaryAccuracyCost: DifferenceEstimate,
    val primaryVariabilityCost: DifferenceEstimate,
    val relativeVariability: Double?,
    val secondaryRtCost: DifferenceEstimate,
    val secondaryAccuracyCost: DifferenceEstimate,
    val secondaryVariabilityCost: DifferenceEstimate,
    val marginalRtCost: Double?,
    val marginalAccuracyCost: Double?,
    val marginalVariabilityCost: Double?,
    val flags: DataQualityFlags,
    val insufficientData: Boolean,
    val diagnostics: List<String>,
)

/**
 * P05 scoring: exclusion cascade, per-cell descriptives, three capture costs and their 95%
 * percentile bootstrap intervals.
 *
 * Determinism: no clock, no I/O, no ambient randomness. Every interval constructs its own
 * [CapturePrng] from its own hashed seed, so adding or removing an interval cannot move another
 * interval's endpoints. Intervals are precision statements, never significance tests.
 *
 * The quantile convention is nearest-rank with exact integer tail probabilities (§17); the two
 * conventions already present in `Statistics` are deliberately not used.
 */
object CaptureAnalysis {

    fun analyze(
        responses: List<TrialResponse>,
        protocol: ExperimentProtocol,
        sessionHash: String,
    ): CaptureMetrics {
        val diagnostics = mutableListOf<String>()
        val main = responses.filter { it.block == TrialBlock.MAIN }
        // Every main response counts toward P_main, including one whose condition is not a
        // registered cell: §8.2 classifies that trial as inconsistentPayload instead of dropping it.
        val presentedMain = main.size
        val practice = responses.count { it.block == TrialBlock.PRACTICE }
        val readiness = responses.count { it.block == TrialBlock.READINESS }

        val thresholds = CaptureProtocol.thresholds(protocol)
        val rtGate = protocol.scoring.minimumValidPerCell
        val accuracyGate = protocol.scoring.minimumCorrectTrialsPerCondition
        val cellMedianGate = CaptureProtocol.cellMedianMinimum(protocol)
        val rtFloor = protocol.scoring.reactionTimeMinMs
        val resamples = protocol.scoring.bootstrapResamples
        val confidence = protocol.scoring.confidenceLevel

        val counters = IntArray(6)
        val rtByCell = CaptureProtocol.CONDITIONS.associateWith { mutableListOf<Double>() }
        val presentedByCell = CaptureProtocol.CONDITIONS.associateWith { 0 }
            .toMutableMap()
        val eligibleByCell = CaptureProtocol.CONDITIONS.associateWith { 0 }.toMutableMap()
        val correctByCell = CaptureProtocol.CONDITIONS.associateWith { 0 }.toMutableMap()
        var presentAnswers = 0
        var droppedFrameTrials = 0

        for (response in main) {
            // Dropped frames belong to the presented trial, not to a known condition, so the
            // numerator covers every main response that the P_main denominator counts.
            if (response.droppedFrames > 0) droppedFrameTrials++

            val condition = response.condition
            if (condition !in CaptureProtocol.CONDITIONS) {
                // §8.2 approved clarification: an unclassifiable condition is inconsistent for
                // every payload state. It has no cell, so it stays out of accuracy and RT.
                counters[INCONSISTENT]++
                continue
            }
            presentedByCell[condition] = presentedByCell.getValue(condition) + 1

            val layout = if (response.stimulusPayload.isEmpty()) {
                null
            } else {
                CaptureLayout.decode(response.stimulusPayload)
            }
            val validationReason = layout?.validate()
            val inconsistent = when {
                layout == null -> false
                validationReason != null -> true
                layout.targetPresent != CaptureProtocol.targetPresent(condition) -> true
                layout.distractorPresent != CaptureProtocol.distractorPresent(condition) -> true
                else -> false
            }
            val reactionTime = response.reactionTimeMs
            when {
                inconsistent -> {
                    counters[INCONSISTENT]++
                    if (validationReason != null) {
                        diagnostics += "payload-invalid:trial=${response.trialIndex}:$validationReason"
                    }
                }
                layout == null -> {
                    counters[MISSING]++
                    eligibleByCell[condition] = eligibleByCell.getValue(condition) + 1
                    if (response.userAnswer == CaptureProtocol.RESPONSE_PRESENT) presentAnswers++
                    // A missing payload stays in accuracy: the recorded answer and condition exist.
                    if (response.isCorrect) correctByCell[condition] = correctByCell.getValue(condition) + 1
                }
                response.validity == ResponseValidity.INVALID || reactionTime == null -> {
                    counters[INVALID]++
                    eligibleByCell[condition] = eligibleByCell.getValue(condition) + 1
                    if (response.userAnswer == CaptureProtocol.RESPONSE_PRESENT) presentAnswers++
                    if (response.isCorrect) correctByCell[condition] = correctByCell.getValue(condition) + 1
                }
                !response.isCorrect -> {
                    counters[INCORRECT]++
                    eligibleByCell[condition] = eligibleByCell.getValue(condition) + 1
                    if (response.userAnswer == CaptureProtocol.RESPONSE_PRESENT) presentAnswers++
                }
                else -> {
                    if (reactionTime < rtFloor) {
                        counters[TOO_FAST]++
                        eligibleByCell[condition] = eligibleByCell.getValue(condition) + 1
                        if (response.userAnswer == CaptureProtocol.RESPONSE_PRESENT) presentAnswers++
                        if (response.isCorrect) correctByCell[condition] = correctByCell.getValue(condition) + 1
                    } else {
                        counters[VALID_RT]++
                        eligibleByCell[condition] = eligibleByCell.getValue(condition) + 1
                        if (response.userAnswer == CaptureProtocol.RESPONSE_PRESENT) presentAnswers++
                        if (response.isCorrect) correctByCell[condition] = correctByCell.getValue(condition) + 1
                        rtByCell.getValue(condition).add(reactionTime)
                    }
                }
            }
        }

        val exclusionCounts = ExclusionCounts(
            inconsistentPayload = counters[INCONSISTENT],
            missingPayload = counters[MISSING],
            invalid = counters[INVALID],
            incorrect = counters[INCORRECT],
            tooFast = counters[TOO_FAST],
            validRt = counters[VALID_RT],
        )
        check(exclusionCounts.total == presentedMain) {
            "the six exclusion classes must sum to the presented main trials"
        }

        val cells = CaptureProtocol.CONDITIONS.associateWith { condition ->
            val rts = rtByCell.getValue(condition)
            val eligible = eligibleByCell.getValue(condition)
            val correct = correctByCell.getValue(condition)
            val accuracy = if (eligible >= 1) correct.toDouble() / eligible else null
            CellSummary(
                condition = condition,
                presented = presentedByCell.getValue(condition),
                accuracyEligible = eligible,
                correct = correct,
                accuracy = accuracy,
                accuracyInterval = if (eligible >= WILSON_MINIMUM) {
                    Statistics.wilson(correct, eligible, confidence)
                } else {
                    null
                },
                validRtCount = rts.size,
                medianRtMs = if (rts.size >= cellMedianGate) Statistics.median(rts) else null,
                madMs = if (rts.size >= cellMedianGate) Statistics.medianAbsoluteDeviation(rts) else null,
            )
        }

        val allEligible = eligibleByCell.values.sum()
        val allCorrect = correctByCell.values.sum()
        val allRts = rtByCell.values.flatten()
        val overallAccuracy = if (allEligible >= 1) allCorrect.toDouble() / allEligible else null
        val overallInterval = if (allEligible >= WILSON_MINIMUM) {
            Statistics.wilson(allCorrect, allEligible, confidence)
        } else {
            null
        }

        val primary = captureCost(
            first = CaptureProtocol.TP_DP,
            second = CaptureProtocol.TP_DA,
            cells = cells,
            rtByCell = rtByCell,
            eligibleByCell = eligibleByCell,
            correctByCell = correctByCell,
            rtGate = rtGate,
            accuracyGate = accuracyGate,
            resamples = resamples,
            confidence = confidence,
            rtSeed = CaptureProtocol.bootstrapSeedRt(protocol),
            accuracySeed = CaptureProtocol.bootstrapSeedAccuracy(protocol),
            variabilitySeed = CaptureProtocol.bootstrapSeedVariability(protocol),
            diagnostics = diagnostics,
        )
        val secondary = captureCost(
            first = CaptureProtocol.TA_DP,
            second = CaptureProtocol.TA_DA,
            cells = cells,
            rtByCell = rtByCell,
            eligibleByCell = eligibleByCell,
            correctByCell = correctByCell,
            rtGate = rtGate,
            accuracyGate = accuracyGate,
            resamples = resamples,
            confidence = confidence,
            rtSeed = CaptureProtocol.bootstrapSeedRt(protocol),
            accuracySeed = CaptureProtocol.bootstrapSeedAccuracy(protocol),
            variabilitySeed = CaptureProtocol.bootstrapSeedVariability(protocol),
            diagnostics = diagnostics,
        )

        val distractorPresentRts = rtByCell.getValue(CaptureProtocol.TP_DP) + rtByCell.getValue(CaptureProtocol.TA_DP)
        val distractorAbsentRts = rtByCell.getValue(CaptureProtocol.TP_DA) + rtByCell.getValue(CaptureProtocol.TA_DA)
        val marginalRtCost = differenceOf(Statistics.median(distractorPresentRts), Statistics.median(distractorAbsentRts))

        val presentEligible = eligibleByCell.getValue(CaptureProtocol.TP_DP) + eligibleByCell.getValue(CaptureProtocol.TA_DP)
        val presentCorrect = correctByCell.getValue(CaptureProtocol.TP_DP) + correctByCell.getValue(CaptureProtocol.TA_DP)
        val absentEligible = eligibleByCell.getValue(CaptureProtocol.TP_DA) + eligibleByCell.getValue(CaptureProtocol.TA_DA)
        val absentCorrect = correctByCell.getValue(CaptureProtocol.TP_DA) + correctByCell.getValue(CaptureProtocol.TA_DA)
        val marginalAccuracyCost = differenceOf(
            if (absentEligible >= 1) absentCorrect.toDouble() / absentEligible else null,
            if (presentEligible >= 1) presentCorrect.toDouble() / presentEligible else null,
        )
        val marginalVariabilityCost = differenceOf(
            Statistics.medianAbsoluteDeviation(distractorPresentRts),
            Statistics.medianAbsoluteDeviation(distractorAbsentRts),
        )

        val medianRt = Statistics.median(allRts)
        val mad = Statistics.medianAbsoluteDeviation(allRts)
        val presentRate = if (allEligible >= 1) presentAnswers.toDouble() / allEligible else null

        val relativeVariability = run {
            val numerator = cells.getValue(CaptureProtocol.TP_DP).madMs
            val denominator = cells.getValue(CaptureProtocol.TP_DA).madMs
            val gateMet = cells.getValue(CaptureProtocol.TP_DP).validRtCount >= rtGate &&
                cells.getValue(CaptureProtocol.TP_DA).validRtCount >= rtGate
            if (numerator == null || denominator == null || !gateMet) return@run null
            if (denominator <= thresholds.madRatioMinDenominatorMs) return@run null
            numerator / denominator
        }

        val flags = buildFlags(
            presentedMain = presentedMain,
            exclusions = exclusionCounts,
            cells = cells,
            overallAccuracy = overallAccuracy,
            overallInterval = overallInterval,
            overallMedianRtMs = medianRt,
            allRts = allRts,
            presentRate = presentRate,
            droppedFrameTrials = droppedFrameTrials,
            primaryRtCost = primary.rtCost,
            primaryAccuracyCost = primary.accuracyCost,
            protocol = protocol,
            sessionHash = sessionHash,
            thresholds = thresholds,
            rtGate = rtGate,
            accuracyGate = accuracyGate,
        )

        return CaptureMetrics(
            sessionHash = sessionHash,
            protocolHash = protocol.protocolHash.value,
            presentedMain = presentedMain,
            practiceTrials = practice,
            readinessTrials = readiness,
            exclusions = exclusionCounts,
            cells = cells,
            overallAccuracy = overallAccuracy,
            overallAccuracyInterval = overallInterval,
            overallMedianRtMs = medianRt,
            overallMadMs = mad,
            presentRate = presentRate,
            primaryRtCost = primary.rtCost,
            primaryAccuracyCost = primary.accuracyCost,
            primaryVariabilityCost = primary.variabilityCost,
            relativeVariability = relativeVariability,
            secondaryRtCost = secondary.rtCost,
            secondaryAccuracyCost = secondary.accuracyCost,
            secondaryVariabilityCost = secondary.variabilityCost,
            marginalRtCost = marginalRtCost,
            marginalAccuracyCost = marginalAccuracyCost,
            marginalVariabilityCost = marginalVariabilityCost,
            flags = flags,
            insufficientData = main.isEmpty(),
            diagnostics = diagnostics,
        )
    }

    private data class CostSet(
        val rtCost: DifferenceEstimate,
        val accuracyCost: DifferenceEstimate,
        val variabilityCost: DifferenceEstimate,
    )

    private fun captureCost(
        first: String,
        second: String,
        cells: Map<String, CellSummary>,
        rtByCell: Map<String, MutableList<Double>>,
        eligibleByCell: Map<String, Int>,
        correctByCell: Map<String, Int>,
        rtGate: Int,
        accuracyGate: Int,
        resamples: Int,
        confidence: Double,
        rtSeed: Long,
        accuracySeed: Long,
        variabilitySeed: Long,
        diagnostics: MutableList<String>,
    ): CostSet {
        val firstRts = rtByCell.getValue(first).toDoubleArray()
        val secondRts = rtByCell.getValue(second).toDoubleArray()
        val rtPoint = if (firstRts.size >= rtGate && secondRts.size >= rtGate) {
            differenceOf(Statistics.median(firstRts.toList()), Statistics.median(secondRts.toList()))
        } else {
            null
        }
        val rtInterval = if (rtPoint != null) {
            bootstrapDifferenceOfMedians(firstRts, secondRts, resamples, rtSeed, confidence, diagnostics)
        } else {
            null
        }

        val firstEligible = eligibleByCell.getValue(first)
        val secondEligible = eligibleByCell.getValue(second)
        val accuracyPoint = if (firstEligible >= accuracyGate && secondEligible >= accuracyGate) {
            // Accuracy cost is absent-cell accuracy minus present-cell accuracy, so the
            // "first" cell is the subtrahend. Never invert this direction.
            differenceOf(
                secondEligible.let { correctByCell.getValue(second).toDouble() / it },
                firstEligible.let { correctByCell.getValue(first).toDouble() / it },
            )
        } else {
            null
        }
        val accuracyInterval = if (accuracyPoint != null) {
            val firstValues = DoubleArray(firstEligible) { if (it < correctByCell.getValue(first)) 1.0 else 0.0 }
            val secondValues = DoubleArray(secondEligible) { if (it < correctByCell.getValue(second)) 1.0 else 0.0 }
            bootstrapDifferenceOfProportions(secondValues, firstValues, resamples, accuracySeed, confidence, diagnostics)
        } else {
            null
        }

        val firstMad = cells.getValue(first).madMs
        val secondMad = cells.getValue(second).madMs
        val variabilityPoint = if (
            firstRts.size >= rtGate && secondRts.size >= rtGate && firstMad != null && secondMad != null
        ) {
            firstMad - secondMad
        } else {
            null
        }
        val variabilityInterval = if (variabilityPoint != null) {
            bootstrapDifferenceOfMads(firstRts, secondRts, resamples, variabilitySeed, confidence, diagnostics)
        } else {
            null
        }

        return CostSet(
            rtCost = DifferenceEstimate(rtPoint, rtInterval, firstRts.size, secondRts.size),
            accuracyCost = DifferenceEstimate(accuracyPoint, accuracyInterval, firstEligible, secondEligible),
            variabilityCost = DifferenceEstimate(variabilityPoint, variabilityInterval, firstRts.size, secondRts.size),
        )
    }

    private fun buildFlags(
        presentedMain: Int,
        exclusions: ExclusionCounts,
        cells: Map<String, CellSummary>,
        overallAccuracy: Double?,
        overallInterval: Interval?,
        overallMedianRtMs: Double?,
        allRts: List<Double>,
        presentRate: Double?,
        droppedFrameTrials: Int,
        primaryRtCost: DifferenceEstimate,
        primaryAccuracyCost: DifferenceEstimate,
        protocol: ExperimentProtocol,
        sessionHash: String,
        thresholds: CaptureProtocol.Thresholds,
        rtGate: Int,
        accuracyGate: Int,
    ): DataQualityFlags {
        fun rate(count: Int): Double = if (presentedMain == 0) 0.0 else count.toDouble() / presentedMain

        val chance = overallInterval?.let { it.lower <= 0.5 && it.upper >= 0.5 }
        val fastRtShare = if (allRts.isEmpty()) {
            null
        } else {
            allRts.count { it < thresholds.fastGuessingMedianMs }.toDouble() / allRts.size
        }
        val ceilingPresent = bothAccuraciesAtLeast(
            cells.getValue(CaptureProtocol.TP_DP),
            cells.getValue(CaptureProtocol.TP_DA),
            thresholds.ceilingAccuracy,
        )
        val ceilingAbsent = bothAccuraciesAtLeast(
            cells.getValue(CaptureProtocol.TA_DP),
            cells.getValue(CaptureProtocol.TA_DA),
            thresholds.ceilingAccuracy,
        )
        val accCost = primaryAccuracyCost.point
        val rtCost = primaryRtCost.point
        val tradeoff = if (accCost == null || rtCost == null) {
            null
        } else {
            (accCost > thresholds.speedAccuracyDelta && rtCost < 0.0) ||
                (accCost < -thresholds.speedAccuracyDelta && rtCost > 0.0)
        }

        return DataQualityFlags(
            missingPayloadWarning = if (presentedMain == 0) {
                null
            } else {
                rate(exclusions.missingPayload) > thresholds.missingPayloadWarnRate
            },
            inconsistentPayloadWarning = if (presentedMain == 0) {
                null
            } else {
                rate(exclusions.inconsistentPayload) > thresholds.inconsistentPayloadWarnRate
            },
            invalidRt = exclusions.invalid > 0,
            highRtExclusion = if (presentedMain == 0) {
                null
            } else {
                rate(exclusions.invalid + exclusions.tooFast) > thresholds.highRtExclusionRate
            },
            lowAccuracy = overallAccuracy?.let { it < thresholds.lowAccuracy },
            chanceAccuracy = chance,
            ceilingAccuracyTargetPresent = ceilingPresent,
            ceilingAccuracyTargetAbsent = ceilingAbsent,
            responseBias = presentRate?.let {
                it < thresholds.responseBiasMin || it > thresholds.responseBiasMax
            },
            underpoweredCell = cells.values.any {
                it.accuracyEligible < accuracyGate || it.validRtCount < rtGate
            },
            fastGuessing = when {
                overallMedianRtMs != null && overallMedianRtMs < thresholds.fastGuessingMedianMs -> true
                fastRtShare != null && fastRtShare > thresholds.fastGuessingRate -> true
                overallMedianRtMs == null && fastRtShare == null -> null
                else -> false
            },
            droppedFrames = if (presentedMain == 0) {
                null
            } else {
                rate(droppedFrameTrials) > thresholds.droppedFramesRate
            },
            speedAccuracyTradeoff = tradeoff,
            incompleteSession = presentedMain < protocol.design.mainTrialCount,
            protocolHashMismatch = sessionHash != protocol.protocolHash.value,
        )
    }

    private fun bothAccuraciesAtLeast(first: CellSummary, second: CellSummary, threshold: Double): Boolean? {
        val a = first.accuracy
        val b = second.accuracy
        if (a == null || b == null) return null
        return a >= threshold && b >= threshold
    }

    private fun differenceOf(minuend: Double?, subtrahend: Double?): Double? =
        if (minuend == null || subtrahend == null) null else minuend - subtrahend

    // ------------------------------------------------------------------ bootstrap

    /**
     * Percentile bootstrap of `median(minuend) - median(subtrahend)`. The two cells are
     * resampled independently; the direction is fixed by the argument order and is never
     * inferred. Returns null when the interval cannot be computed.
     */
    private fun bootstrapDifferenceOfMedians(
        minuend: DoubleArray,
        subtrahend: DoubleArray,
        resamples: Int,
        seed: Long,
        confidence: Double,
        diagnostics: MutableList<String>,
    ): Interval? {
        if (minuend.isEmpty() || subtrahend.isEmpty() || resamples < 2) return null
        val prng = CapturePrng(seed)
        val statistics = DoubleArray(resamples)
        for (index in 0 until resamples) {
            val first = medianOf(resample(minuend, prng))
            val second = medianOf(resample(subtrahend, prng))
            if (first == null || second == null || !first.isFinite() || !second.isFinite()) {
                diagnostics += "non-finite-statistic"
                return null
            }
            statistics[index] = first - second
        }
        return intervalOf(statistics, confidence, diagnostics)
    }

    /** Percentile bootstrap of `p(minuend) - p(subtrahend)`; values are 0/1. */
    private fun bootstrapDifferenceOfProportions(
        minuend: DoubleArray,
        subtrahend: DoubleArray,
        resamples: Int,
        seed: Long,
        confidence: Double,
        diagnostics: MutableList<String>,
    ): Interval? {
        if (minuend.isEmpty() || subtrahend.isEmpty() || resamples < 2) return null
        val prng = CapturePrng(seed)
        val statistics = DoubleArray(resamples)
        for (index in 0 until resamples) {
            val first = meanOf(resample(minuend, prng))
            val second = meanOf(resample(subtrahend, prng))
            if (first == null || second == null) {
                diagnostics += "non-finite-statistic"
                return null
            }
            statistics[index] = first - second
        }
        return intervalOf(statistics, confidence, diagnostics)
    }

    /**
     * Percentile bootstrap of `MAD(minuend) - MAD(subtrahend)`.
     *
     * A resample with `MAD == 0.0` omits the interval: the relative measure is undefined there,
     * so the point estimate stays descriptive and no fabricated endpoint is produced. The test
     * is exact — reaction times are integral milliseconds, so a non-zero MAD is at least 0.5 ms.
     */
    private fun bootstrapDifferenceOfMads(
        minuend: DoubleArray,
        subtrahend: DoubleArray,
        resamples: Int,
        seed: Long,
        confidence: Double,
        diagnostics: MutableList<String>,
    ): Interval? {
        if (minuend.isEmpty() || subtrahend.isEmpty() || resamples < 2) return null
        val prng = CapturePrng(seed)
        val statistics = DoubleArray(resamples)
        for (index in 0 until resamples) {
            val firstSample = resample(minuend, prng)
            val secondSample = resample(subtrahend, prng)
            val firstMad = madOf(firstSample)
            val secondMad = madOf(secondSample)
            if (firstMad == null || secondMad == null) {
                diagnostics += "non-finite-statistic"
                return null
            }
            if (firstMad == 0.0 || secondMad == 0.0) {
                diagnostics += "zero-mad-resample"
                return null
            }
            statistics[index] = firstMad - secondMad
        }
        return intervalOf(statistics, confidence, diagnostics)
    }

    private fun resample(values: DoubleArray, prng: CapturePrng): DoubleArray {
        val out = DoubleArray(values.size)
        for (index in values.indices) {
            out[index] = values[prng.nextIntBounded(values.size)]
        }
        return out
    }

    private fun medianOf(values: DoubleArray): Double? {
        if (values.isEmpty()) return null
        val sorted = values.copyOf()
        sorted.sort()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 0) {
            (sorted[middle - 1] + sorted[middle]) / 2.0
        } else {
            sorted[middle]
        }
    }

    private fun meanOf(values: DoubleArray): Double? =
        if (values.isEmpty()) null else values.sum() / values.size

    private fun madOf(values: DoubleArray): Double? {
        val median = medianOf(values) ?: return null
        val deviations = DoubleArray(values.size) { kotlin.math.abs(values[it] - median) }
        return medianOf(deviations)
    }

    private fun intervalOf(statistics: DoubleArray, confidence: Double, diagnostics: MutableList<String>): Interval? {
        val sorted = statistics.copyOf()
        sorted.sort()
        return BootstrapQuantile.interval(sorted, confidence)
    }

    private const val INCONSISTENT = 0
    private const val MISSING = 1
    private const val INVALID = 2
    private const val INCORRECT = 3
    private const val TOO_FAST = 4
    private const val VALID_RT = 5

    /** The Wilson point interval is only meaningful from ten eligible trials (§8.8). */
    private const val WILSON_MINIMUM = 10
}

/**
 * Nearest-rank quantile with exact integer tail probabilities (§17).
 *
 * `rank = ceil(p * R)`, `index = rank - 1`, clamped to `[0, R-1]`, no interpolation. The tails
 * are exact rationals derived from `confidenceLevel`, never `1 - c` in binary64: for 0.95 that
 * subtraction yields `0.025000000000000022`, whose product with 1000 is `25.00000000000002` and
 * whose ceiling is 26 — index 25 instead of the correct 24.
 */
internal object BootstrapQuantile {

    /** `ceil(R * numerator / denominator) - 1`, clamped to `[0, R-1]`. */
    fun lowerIndex(resamples: Int, confidence: Double): Int {
        val (num, den) = lowerTail(confidence)
        return indexOf(resamples, num, den)
    }

    /** `ceil(R * numerator / denominator) - 1`, clamped to `[0, R-1]`. */
    fun upperIndex(resamples: Int, confidence: Double): Int {
        val (num, den) = upperTail(confidence)
        return indexOf(resamples, num, den)
    }

    fun interval(sorted: DoubleArray, confidence: Double): Interval? {
        if (sorted.size < 2) return null
        if (sorted.first().isNaN() || sorted.last().isNaN()) return null
        val lower = sorted[lowerIndex(sorted.size, confidence)]
        val upper = sorted[upperIndex(sorted.size, confidence)]
        return Interval(lower, upper)
    }

    private fun indexOf(resamples: Int, numerator: Int, denominator: Int): Int {
        require(resamples >= 1) { "resamples must be >= 1" }
        val rank = (resamples.toLong() * numerator + denominator - 1) / denominator
        val index = rank - 1
        return index.coerceIn(0L, (resamples - 1).toLong()).toInt()
    }

    private fun lowerTail(confidence: Double): Pair<Int, Int> = when (confidence) {
        0.90 -> 1 to 20
        0.95 -> 1 to 40
        0.99 -> 1 to 200
        else -> throw IllegalArgumentException(
            "unsupported confidenceLevel $confidence; supported levels are 0.90, 0.95 and 0.99",
        )
    }

    private fun upperTail(confidence: Double): Pair<Int, Int> = when (confidence) {
        0.90 -> 19 to 20
        0.95 -> 39 to 40
        0.99 -> 199 to 200
        else -> throw IllegalArgumentException(
            "unsupported confidenceLevel $confidence; supported levels are 0.90, 0.95 and 0.99",
        )
    }
}
