package com.observer.experiments.changedetection

import com.observer.core.measurement.Interval
import com.observer.core.measurement.Statistics
import com.observer.core.model.ChangeDetectionLayout
import com.observer.core.model.ExperimentProtocol
import com.observer.core.model.ResponseValidity
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialResponse
import kotlin.math.ln
import kotlin.math.sqrt
import kotlin.random.Random

data class ChangeDetectionRtSummary(
    val count: Int,
    val medianMs: Double?,
    val madMs: Double?,
)

data class ChangeDetectionSetSizeMetrics(
    val setSize: Int,
    val presented: Int,
    val correct: Int,
    val accuracy: Double?,
    val accuracyCi: Interval?,
)

data class ChangeDetectionExclusions(
    val invalid: Int = 0,
    val incorrect: Int = 0,
    val missingPayload: Int = 0,
    val inconsistentPayload: Int = 0,
    val tooFast: Int = 0,
    val tooSlow: Int = 0,
)

data class ChangeDetectionMetrics(
    val mainTrialsPresented: Int,
    val practiceCount: Int,
    val accuracy: Double?,
    val accuracyCi: Interval?,
    val accuracyBySetSize: Map<Int, ChangeDetectionSetSizeMetrics>,
    val rtOverall: ChangeDetectionRtSummary,
    val rtByCondition: Map<String, ChangeDetectionRtSummary>,
    val rtBySetSize: Map<Int, ChangeDetectionRtSummary>,
    val validChangeCount: Int,
    val validNoChangeCount: Int,
    val hits: Int,
    val misses: Int,
    val falseAlarms: Int,
    val correctRejections: Int,
    val hitRate: Double?,
    val falseAlarmRate: Double?,
    val hitRateCi: Interval?,
    val falseAlarmRateCi: Interval?,
    val dPrime: Double?,
    val criterion: Double?,
    val dPrimeCi: Interval?,
    val criterionCi: Interval?,
    val kBySetSize: Map<Int, Double?>,
    val kOverall: Double?,
    val exclusions: ChangeDetectionExclusions,
    val insufficientData: Boolean,
    val scoringVersion: String,
)

object ChangeDetectionAnalysis {

    fun analyze(
        responses: List<TrialResponse>,
        protocol: ExperimentProtocol = ChangeDetectionProtocol.protocol,
    ): ChangeDetectionMetrics {
        val policy = protocol.scoring
        val main = responses.filter { it.block == TrialBlock.MAIN }
        val practiceCount = responses.count { it.block == TrialBlock.PRACTICE }

        var invalid = 0
        var incorrect = 0
        var missingPayload = 0
        var inconsistentPayload = 0
        var tooFast = 0
        var tooSlow = 0
        var accuracyDenominator = 0
        var accuracyCorrect = 0

        val rtOverallValues = mutableListOf<Double>()
        val rtByConditionValues = mutableMapOf<String, MutableList<Double>>()
        val rtBySetSizeValues = mutableMapOf<Int, MutableList<Double>>()

        val presentAnswers = mutableListOf<String>() // change trials, SDT valid
        val absentAnswers = mutableListOf<String>() // no-change trials, SDT valid
        val presentBySetSize = mutableMapOf<Int, MutableList<String>>()
        val absentBySetSize = mutableMapOf<Int, MutableList<String>>()

        val accuracyBySizePresented = mutableMapOf<Int, Int>()
        val accuracyBySizeCorrect = mutableMapOf<Int, Int>()

        for (response in main) {
            val rt = response.reactionTimeMs
            val layout = ChangeDetectionLayout.decode(response.stimulusPayload)
            // A payload only contributes when it is internally consistent AND agrees with
            // the condition recorded for the trial.
            val consistent = layout != null &&
                layout.validate(ChangeDetectionProtocol.SET_SIZES.toSet()) == null &&
                ((response.condition == ChangeDetectionProtocol.CONDITION_CHANGE) == layout.changed)

            // Documented classification precedence: invalid first, then missing payload,
            // then the integrity exclusion, then incorrect / too fast / too slow.
            if (response.validity == ResponseValidity.INVALID || rt == null) {
                invalid++
                accuracyDenominator++
                if (response.isCorrect) accuracyCorrect++
                if (consistent) {
                    val sz = layout!!.setSize
                    accuracyBySizePresented[sz] = (accuracyBySizePresented[sz] ?: 0) + 1
                    if (response.isCorrect) {
                        accuracyBySizeCorrect[sz] = (accuracyBySizeCorrect[sz] ?: 0) + 1
                    }
                }
                continue
            }
            if (layout == null) {
                // The response exists but its stimulus cannot be interpreted. It stays in the
                // accuracy denominator, matching the documented P02/P03 behaviour.
                missingPayload++
                accuracyDenominator++
                if (response.isCorrect) accuracyCorrect++
                continue
            }
            if (!consistent) {
                // A payload that contradicts its own trial cannot be scored. It is excluded
                // from accuracy, SDT and reaction times, and only counted as inconsistent.
                inconsistentPayload++
                continue
            }
            val sz = layout.setSize
            accuracyBySizePresented[sz] = (accuracyBySizePresented[sz] ?: 0) + 1
            if (response.isCorrect) {
                accuracyBySizeCorrect[sz] = (accuracyBySizeCorrect[sz] ?: 0) + 1
            }
            accuracyDenominator++
            if (response.isCorrect) accuracyCorrect++

            // SDT validity: RT in window, regardless correctness.
            val sdtValid = rt >= policy.reactionTimeMinMs && rt <= policy.reactionTimeMaxMs
            if (sdtValid) {
                if (response.condition == ChangeDetectionProtocol.CONDITION_CHANGE) {
                    presentAnswers += response.userAnswer
                    presentBySetSize.getOrPut(sz) { mutableListOf() } += response.userAnswer
                } else {
                    absentAnswers += response.userAnswer
                    absentBySetSize.getOrPut(sz) { mutableListOf() } += response.userAnswer
                }
            }

            // RT analysis excludes incorrect responses.
            if (!response.isCorrect) {
                incorrect++
                continue
            }
            when {
                rt < policy.reactionTimeMinMs -> tooFast++
                rt > policy.reactionTimeMaxMs -> tooSlow++
                else -> {
                    rtOverallValues += rt
                    rtByConditionValues.getOrPut(response.condition) { mutableListOf() } += rt
                    rtBySetSizeValues.getOrPut(sz) { mutableListOf() } += rt
                }
            }
        }

        val mainCount = main.size
        val accuracy = if (accuracyDenominator == 0) null else accuracyCorrect.toDouble() / accuracyDenominator

        // Accuracy by set size.
        val accuracyBySetSize = accuracyBySizePresented.map { (size, presented) ->
            val correct = accuracyBySizeCorrect[size] ?: 0
            val acc = if (presented == 0) null else correct.toDouble() / presented
            size to ChangeDetectionSetSizeMetrics(
                setSize = size,
                presented = presented,
                correct = correct,
                accuracy = acc,
                accuracyCi = Statistics.wilson(correct, presented, policy.confidenceLevel),
            )
        }.toMap()

        // RT summaries.
        fun rtSummary(values: List<Double>): ChangeDetectionRtSummary =
            ChangeDetectionRtSummary(
                count = values.size,
                medianMs = Statistics.median(values),
                madMs = Statistics.medianAbsoluteDeviation(values),
            )

        val rtOverall = rtSummary(rtOverallValues)
        val rtByCondition = (listOf(
            ChangeDetectionProtocol.CONDITION_CHANGE,
            ChangeDetectionProtocol.CONDITION_NO_CHANGE,
        )).associateWith { cond -> rtSummary(rtByConditionValues[cond] ?: emptyList()) }
        val allSizes = ChangeDetectionProtocol.SET_SIZES
        val rtBySetSize = allSizes.associateWith { size -> rtSummary(rtBySetSizeValues[size] ?: emptyList()) }

        // SDT counts.
        val validPresent = presentAnswers.size
        val validAbsent = absentAnswers.size
        val hits = presentAnswers.count { it == ChangeDetectionProtocol.RESPONSE_CHANGED }
        val misses = presentAnswers.count { it == ChangeDetectionProtocol.RESPONSE_UNCHANGED }
        val falseAlarms = absentAnswers.count { it == ChangeDetectionProtocol.RESPONSE_CHANGED }
        val correctRejections = absentAnswers.count { it == ChangeDetectionProtocol.RESPONSE_UNCHANGED }

        val hitRate = if (validPresent == 0) null else hits.toDouble() / validPresent
        val falseAlarmRate = if (validAbsent == 0) null else falseAlarms.toDouble() / validAbsent

        val minValid = policy.minimumValidPerCell
        val insufficient = validPresent < minValid || validAbsent < minValid

        val (dPrime, criterion) = if (validPresent > 0 && validAbsent > 0) {
            val hr = (hits + 0.5) / (validPresent + 1.0)
            val far = (falseAlarms + 0.5) / (validAbsent + 1.0)
            val zHr = normalQuantile(hr)
            val zFar = normalQuantile(far)
            (zHr - zFar) to (-(zHr + zFar) / 2.0)
        } else {
            null to null
        }

        val (dPrimeCi, criterionCi) = if (!insufficient && dPrime != null) {
            bootstrapCi(presentAnswers, absentAnswers, policy.bootstrapResamples)
        } else {
            null to null
        }

        // K by set size. The minimum number of valid trials per cell is part of the protocol.
        val kMinValid = ChangeDetectionProtocol.kMinimumValidPerCell(protocol)
        val kBySetSize = allSizes.associateWith { size ->
            val pAnswers = presentBySetSize[size] ?: emptyList()
            val aAnswers = absentBySetSize[size] ?: emptyList()
            if (pAnswers.size < kMinValid || aAnswers.size < kMinValid) {
                null
            } else {
                val h = pAnswers.count { it == ChangeDetectionProtocol.RESPONSE_CHANGED }
                val f = aAnswers.count { it == ChangeDetectionProtocol.RESPONSE_CHANGED }
                val hr = h.toDouble() / pAnswers.size
                val far = f.toDouble() / aAnswers.size
                size * (hr - far)
            }
        }

        val maxSetSize = ChangeDetectionProtocol.SET_SIZES.maxOrNull() ?: 8
        val kOverall = kBySetSize[maxSetSize]

        return ChangeDetectionMetrics(
            mainTrialsPresented = mainCount,
            practiceCount = practiceCount,
            accuracy = accuracy,
            accuracyCi = Statistics.wilson(accuracyCorrect, accuracyDenominator, policy.confidenceLevel),
            accuracyBySetSize = accuracyBySetSize,
            rtOverall = rtOverall,
            rtByCondition = rtByCondition,
            rtBySetSize = rtBySetSize,
            validChangeCount = validPresent,
            validNoChangeCount = validAbsent,
            hits = hits,
            misses = misses,
            falseAlarms = falseAlarms,
            correctRejections = correctRejections,
            hitRate = hitRate,
            falseAlarmRate = falseAlarmRate,
            hitRateCi = Statistics.wilson(hits, validPresent, policy.confidenceLevel),
            falseAlarmRateCi = Statistics.wilson(falseAlarms, validAbsent, policy.confidenceLevel),
            dPrime = dPrime,
            criterion = criterion,
            dPrimeCi = dPrimeCi,
            criterionCi = criterionCi,
            kBySetSize = kBySetSize,
            kOverall = kOverall,
            exclusions = ChangeDetectionExclusions(
                invalid = invalid,
                incorrect = incorrect,
                missingPayload = missingPayload,
                inconsistentPayload = inconsistentPayload,
                tooFast = tooFast,
                tooSlow = tooSlow,
            ),
            insufficientData = insufficient,
            scoringVersion = policy.version.value,
        )
    }

    private fun bootstrapCi(
        presentAnswers: List<String>,
        absentAnswers: List<String>,
        resamples: Int,
    ): Pair<Interval?, Interval?> {
        if (resamples <= 0 || presentAnswers.isEmpty() || absentAnswers.isEmpty()) return null to null
        val random = Random(BOOTSTRAP_SEED)
        val nPresent = presentAnswers.size
        val nAbsent = absentAnswers.size
        val dValues = ArrayList<Double>(resamples)
        val cValues = ArrayList<Double>(resamples)
        repeat(resamples) {
            var h = 0
            repeat(nPresent) {
                if (presentAnswers[random.nextInt(nPresent)] == ChangeDetectionProtocol.RESPONSE_CHANGED) h++
            }
            var f = 0
            repeat(nAbsent) {
                if (absentAnswers[random.nextInt(nAbsent)] == ChangeDetectionProtocol.RESPONSE_CHANGED) f++
            }
            val hr = (h + 0.5) / (nPresent + 1.0)
            val far = (f + 0.5) / (nAbsent + 1.0)
            val zHr = normalQuantile(hr)
            val zFar = normalQuantile(far)
            dValues += zHr - zFar
            cValues += -(zHr + zFar) / 2.0
        }
        dValues.sort()
        cValues.sort()
        return percentileInterval(dValues) to percentileInterval(cValues)
    }

    private fun percentileInterval(sorted: List<Double>): Interval? {
        if (sorted.isEmpty()) return null
        if (sorted.size == 1) return Interval(sorted.first(), sorted.first())
        val lowerIndex = ((0.025) * (sorted.size - 1)).toInt().coerceIn(0, sorted.size - 1)
        val upperIndex = ((0.975) * (sorted.size - 1)).toInt().coerceIn(0, sorted.size - 1)
        return Interval(sorted[lowerIndex], sorted[upperIndex])
    }

    /**
     * Inverse standard normal CDF, rational approximation in the Abramowitz & Stegun 26.2.23
     * family (the same coefficients as the classic Hastings approximation).
     *
     * Accuracy: absolute error in the returned z is below 4.5e-4 over the open interval
     * (0, 1), which moves d′ and c by less than 1e-3 — below the reported precision. This is
     * adequate for descriptive reporting and bootstrap intervals, and is deliberately not a
     * claim of exactness. A unit test pins the error against high-precision reference values.
     */
    fun normalQuantile(p: Double): Double {
        require(p > 0.0 && p < 1.0) { "p must be in (0,1)" }
        val q = if (p < 0.5) p else 1.0 - p
        val t = sqrt(-2.0 * ln(q))
        val c0 = 2.515517
        val c1 = 0.802853
        val c2 = 0.010328
        val d1 = 1.432788
        val d2 = 0.189269
        val d3 = 0.001308
        val x = t - (c0 + c1 * t + c2 * t * t) /
            (1.0 + d1 * t + d2 * t * t + d3 * t * t * t)
        return if (p < 0.5) -x else x
    }

    private const val BOOTSTRAP_SEED = 424_242L
}