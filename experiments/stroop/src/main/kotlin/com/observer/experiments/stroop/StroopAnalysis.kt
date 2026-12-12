package com.observer.experiments.stroop

import com.observer.core.measurement.Interval
import com.observer.core.measurement.Statistics
import com.observer.core.model.ExperimentProtocol
import com.observer.core.model.ResponseValidity
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialResponse

data class ExclusionCounts(
    val incorrect: Int = 0,
    val tooFast: Int = 0,
    val tooSlow: Int = 0,
    val invalid: Int = 0,
    val practice: Int = 0,
    val missing: Int = 0,
)

data class StroopMetrics(
    val mainTrialsPresented: Int,
    val correctCount: Int,
    val accuracy: Double?,
    val accuracyCi: Interval?,
    val medianCongruentMs: Double?,
    val medianIncongruentMs: Double?,
    val congruentN: Int,
    val incongruentN: Int,
    val madCongruentMs: Double?,
    val madIncongruentMs: Double?,
    val stroopDeltaMs: Double?,
    val stroopDeltaCi: Interval?,
    val exclusions: ExclusionCounts,
    val insufficientData: Boolean,
    val scoringVersion: String,
)

object StroopAnalysis {

    fun analyze(
        responses: List<TrialResponse>,
        protocol: ExperimentProtocol = StroopProtocol.protocol,
    ): StroopMetrics {
        val policy = protocol.scoring
        val main = responses.filter { it.block == TrialBlock.MAIN }
        val practice = responses.count { it.block == TrialBlock.PRACTICE }

        var incorrect = 0
        var tooFast = 0
        var tooSlow = 0
        var invalid = 0
        val congruent = mutableListOf<Double>()
        val incongruent = mutableListOf<Double>()

        for (response in main) {
            val rt = response.reactionTimeMs
            if (response.validity == ResponseValidity.INVALID || rt == null) {
                invalid++
                continue
            }
            if (!response.isCorrect) {
                incorrect++
                continue
            }
            when {
                rt < policy.reactionTimeMinMs -> tooFast++
                rt > policy.reactionTimeMaxMs -> tooSlow++
                response.condition == StroopProtocol.CONGRUENT -> congruent += rt
                response.condition == StroopProtocol.INCONGRUENT -> incongruent += rt
            }
        }

        val correct = main.count { it.isCorrect }
        val accuracy = if (main.isEmpty()) null else correct.toDouble() / main.size
        val minN = policy.minimumCorrectTrialsPerCondition
        val enough = congruent.size >= minN && incongruent.size >= minN

        val medianCongruent = Statistics.median(congruent)
        val medianIncongruent = Statistics.median(incongruent)
        val delta = if (enough && medianCongruent != null && medianIncongruent != null) {
            medianIncongruent - medianCongruent
        } else {
            null
        }
        val deltaCi = if (enough) {
            Statistics.bootstrapMedianDifferenceCi(
                first = congruent,
                second = incongruent,
                resamples = policy.bootstrapResamples,
            )
        } else {
            null
        }

        return StroopMetrics(
            mainTrialsPresented = main.size,
            correctCount = correct,
            accuracy = accuracy,
            accuracyCi = Statistics.wilson(correct, main.size, policy.confidenceLevel),
            medianCongruentMs = medianCongruent,
            medianIncongruentMs = medianIncongruent,
            congruentN = congruent.size,
            incongruentN = incongruent.size,
            madCongruentMs = Statistics.medianAbsoluteDeviation(congruent),
            madIncongruentMs = Statistics.medianAbsoluteDeviation(incongruent),
            stroopDeltaMs = delta,
            stroopDeltaCi = deltaCi,
            exclusions = ExclusionCounts(
                incorrect = incorrect,
                tooFast = tooFast,
                tooSlow = tooSlow,
                invalid = invalid,
                practice = practice,
            ),
            insufficientData = !enough,
            scoringVersion = policy.version.value,
        )
    }
}
