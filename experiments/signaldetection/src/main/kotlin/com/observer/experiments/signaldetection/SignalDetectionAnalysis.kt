package com.observer.experiments.signaldetection

import com.observer.core.measurement.Interval
import com.observer.core.model.ExperimentProtocol
import com.observer.core.model.ResponseValidity
import com.observer.core.model.SearchLayout
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialResponse
import kotlin.math.ln
import kotlin.math.sqrt
import kotlin.random.Random

data class DetectionExclusions(
    val invalid: Int = 0,
    val tooFast: Int = 0,
    val tooSlow: Int = 0,
    val practice: Int = 0,
    val missingPayload: Int = 0,
)

data class DetectionMetrics(
    val mainTrialsPresented: Int,
    val presentCount: Int,
    val absentCount: Int,
    val validPresentCount: Int,
    val validAbsentCount: Int,
    val hits: Int,
    val misses: Int,
    val falseAlarms: Int,
    val correctRejections: Int,
    val hitRate: Double?,
    val falseAlarmRate: Double?,
    val missRate: Double?,
    val correctRejectionRate: Double?,
    val hitRateCi: Interval?,
    val falseAlarmRateCi: Interval?,
    val missRateCi: Interval?,
    val correctRejectionRateCi: Interval?,
    val dPrime: Double?,
    val criterion: Double?,
    val dPrimeCi: Interval?,
    val criterionCi: Interval?,
    val exclusions: DetectionExclusions,
    val insufficientData: Boolean,
    val scoringVersion: String,
)

/**
 * P03 scoring.
 *
 * Signal detection theory separates sensitivity from response bias. Rates are
 * computed over trials whose reaction time falls inside the configured window;
 * out-of-range, invalid and unreadable trials are counted as exclusions.
 *
 * Rates of exactly 0 or 1 are corrected with the log-linear rule (Hautus, 1995)
 * before the normal quantile is taken, so d' and c stay finite.
 */
object SignalDetectionAnalysis {

    fun analyze(
        responses: List<TrialResponse>,
        protocol: ExperimentProtocol = SignalDetectionProtocol.protocol,
    ): DetectionMetrics {
        val policy = protocol.scoring
        val main = responses.filter { it.block == TrialBlock.MAIN }
        val practice = responses.count { it.block == TrialBlock.PRACTICE }

        var invalid = 0
        var tooFast = 0
        var tooSlow = 0
        var missingPayload = 0

        val presentAnswers = mutableListOf<String>()
        val absentAnswers = mutableListOf<String>()

        for (response in main) {
            val rt = response.reactionTimeMs
            if (response.validity == com.observer.core.model.ResponseValidity.INVALID || rt == null) {
                invalid++
                continue
            }
            val layout = SearchLayout.decode(response.stimulusPayload)
            if (layout == null) {
                missingPayload++
                continue
            }
            when {
                rt < policy.reactionTimeMinMs -> tooFast++
                rt > policy.reactionTimeMaxMs -> tooSlow++
                else -> {
                    if (response.condition == SignalDetectionProtocol.SIGNAL_PRESENT) {
                        presentAnswers += response.userAnswer
                    } else {
                        absentAnswers += response.userAnswer
                    }
                }
            }
        }

        val validPresent = presentAnswers.size
        val validAbsent = absentAnswers.size
        val hits = presentAnswers.count { it == SignalDetectionProtocol.RESPONSE_PRESENT }
        val misses = presentAnswers.count { it == SignalDetectionProtocol.RESPONSE_ABSENT }
        val falseAlarms = absentAnswers.count { it == SignalDetectionProtocol.RESPONSE_PRESENT }
        val correctRejections = absentAnswers.count { it == SignalDetectionProtocol.RESPONSE_ABSENT }

        val hitRate = if (validPresent == 0) null else hits.toDouble() / validPresent
        val falseAlarmRate = if (validAbsent == 0) null else falseAlarms.toDouble() / validAbsent
        val missRate = if (validPresent == 0) null else misses.toDouble() / validPresent
        val correctRejectionRate = if (validAbsent == 0) null else correctRejections.toDouble() / validAbsent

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

        return DetectionMetrics(
            mainTrialsPresented = main.size,
            presentCount = main.count { it.condition == SignalDetectionProtocol.SIGNAL_PRESENT },
            absentCount = main.count { it.condition == SignalDetectionProtocol.SIGNAL_ABSENT },
            validPresentCount = validPresent,
            validAbsentCount = validAbsent,
            hits = hits,
            misses = misses,
            falseAlarms = falseAlarms,
            correctRejections = correctRejections,
            hitRate = hitRate,
            falseAlarmRate = falseAlarmRate,
            missRate = missRate,
            correctRejectionRate = correctRejectionRate,
            hitRateCi = com.observer.core.measurement.Statistics.wilson(hits, validPresent, policy.confidenceLevel),
            falseAlarmRateCi = com.observer.core.measurement.Statistics.wilson(falseAlarms, validAbsent, policy.confidenceLevel),
            missRateCi = com.observer.core.measurement.Statistics.wilson(misses, validPresent, policy.confidenceLevel),
            correctRejectionRateCi = com.observer.core.measurement.Statistics.wilson(correctRejections, validAbsent, policy.confidenceLevel),
            dPrime = dPrime,
            criterion = criterion,
            dPrimeCi = dPrimeCi,
            criterionCi = criterionCi,
            exclusions = DetectionExclusions(
                invalid = invalid,
                tooFast = tooFast,
                tooSlow = tooSlow,
                practice = practice,
                missingPayload = missingPayload,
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
                if (presentAnswers[random.nextInt(nPresent)] == SignalDetectionProtocol.RESPONSE_PRESENT) h++
            }
            var f = 0
            repeat(nAbsent) {
                if (absentAnswers[random.nextInt(nAbsent)] == SignalDetectionProtocol.RESPONSE_PRESENT) f++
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

    /** Acklam approximation of the inverse standard normal CDF. */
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
