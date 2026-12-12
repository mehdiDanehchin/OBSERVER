package com.observer.experiments.visualsearch

import com.observer.core.measurement.Interval
import com.observer.core.measurement.Statistics
import com.observer.core.model.ExperimentProtocol
import com.observer.core.model.ResponseValidity
import com.observer.core.model.SearchLayout
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialResponse
import kotlin.random.Random

data class SearchCellMetrics(
    val condition: String,
    val setSize: Int,
    val n: Int,
    val medianRtMs: Double?,
)

data class SearchExclusions(
    val incorrect: Int = 0,
    val tooFast: Int = 0,
    val tooSlow: Int = 0,
    val invalid: Int = 0,
    val practice: Int = 0,
    val missingPayload: Int = 0,
)

data class SearchMetrics(
    val mainTrialsPresented: Int,
    val correctCount: Int,
    val accuracy: Double?,
    /** Main trials that enter reaction-time analysis (after every exclusion). */
    val validRtCount: Int,
    val accuracyCi: Interval?,
    val cells: List<SearchCellMetrics>,
    val medianPresentMs: Double?,
    val medianAbsentMs: Double?,
    val presentN: Int,
    val absentN: Int,
    val slopePresentMsPerItem: Double?,
    val slopeAbsentMsPerItem: Double?,
    val slopePresentCi: Interval?,
    val slopeAbsentCi: Interval?,
    val exclusions: SearchExclusions,
    val insufficientData: Boolean,
    val scoringVersion: String,
)

/**
 * P02 scoring.
 *
 * Accuracy is correct / all main trials. Reaction time is summarised per condition and set
 * size after removing incorrect, invalid and out-of-range responses. The set-size slope is
 * an ordinary least-squares line through the per-set-size median reaction times; it is
 * reported only when every cell reaches the protocol's minimum.
 */
object VisualSearchAnalysis {

    fun analyze(
        responses: List<TrialResponse>,
        protocol: ExperimentProtocol = VisualSearchProtocol.protocol,
    ): SearchMetrics {
        val policy = protocol.scoring
        val main = responses.filter { it.block == TrialBlock.MAIN }
        val practice = responses.count { it.block == TrialBlock.PRACTICE }

        var incorrect = 0
        var tooFast = 0
        var tooSlow = 0
        var invalid = 0
        var missingPayload = 0
        val valid = mutableListOf<ValidResponse>()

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
            val layout = SearchLayout.decode(response.stimulusPayload)
            if (layout == null) {
                missingPayload++
                continue
            }
            when {
                rt < policy.reactionTimeMinMs -> tooFast++
                rt > policy.reactionTimeMaxMs -> tooSlow++
                else -> valid += ValidResponse(response.condition, layout.setSize, rt)
            }
        }

        val correct = main.count { it.isCorrect }
        val accuracy = if (main.isEmpty()) null else correct.toDouble() / main.size
        val sizes = VisualSearchProtocol.SET_SIZES
        val cells = buildList {
            for (condition in listOf(VisualSearchProtocol.PRESENT, VisualSearchProtocol.ABSENT)) {
                for (size in sizes) {
                    val values = valid.filter { it.condition == condition && it.setSize == size }.map { it.rt }
                    add(
                        SearchCellMetrics(
                            condition = condition,
                            setSize = size,
                            n = values.size,
                            medianRtMs = Statistics.median(values),
                        ),
                    )
                }
            }
        }

        val present = valid.filter { it.condition == VisualSearchProtocol.PRESENT }
        val absent = valid.filter { it.condition == VisualSearchProtocol.ABSENT }
        val sufficientCells = cells.all { it.n >= policy.minimumValidPerCell }

        val slopePresent = slope(cells.filter { it.condition == VisualSearchProtocol.PRESENT })
        val slopeAbsent = slope(cells.filter { it.condition == VisualSearchProtocol.ABSENT })

        return SearchMetrics(
            mainTrialsPresented = main.size,
            correctCount = correct,
            accuracy = accuracy,
            validRtCount = valid.size,
            accuracyCi = Statistics.wilson(correct, main.size, policy.confidenceLevel),
            cells = cells,
            medianPresentMs = Statistics.median(present.map { it.rt }),
            medianAbsentMs = Statistics.median(absent.map { it.rt }),
            presentN = present.size,
            absentN = absent.size,
            slopePresentMsPerItem = if (sufficientCells) slopePresent else null,
            slopeAbsentMsPerItem = if (sufficientCells) slopeAbsent else null,
            slopePresentCi = if (sufficientCells) {
                bootstrapSlopeCi(valid, VisualSearchProtocol.PRESENT, protocol)
            } else {
                null
            },
            slopeAbsentCi = if (sufficientCells) {
                bootstrapSlopeCi(valid, VisualSearchProtocol.ABSENT, protocol)
            } else {
                null
            },
            exclusions = SearchExclusions(
                incorrect = incorrect,
                tooFast = tooFast,
                tooSlow = tooSlow,
                invalid = invalid,
                practice = practice,
                missingPayload = missingPayload,
            ),
            insufficientData = main.isEmpty() || !sufficientCells,
            scoringVersion = policy.version.value,
        )
    }

    /** OLS slope of median RT on set size. Needs at least two distinct set sizes. */
    fun slope(cells: List<SearchCellMetrics>): Double? {
        val points = cells.mapNotNull { cell -> cell.medianRtMs?.let { cell.setSize.toDouble() to it } }
        if (points.size < 2) return null
        val meanX = points.map { it.first }.average()
        val meanY = points.map { it.second }.average()
        var numerator = 0.0
        var denominator = 0.0
        for ((x, y) in points) {
            numerator += (x - meanX) * (y - meanY)
            denominator += (x - meanX) * (x - meanX)
        }
        return if (denominator == 0.0) null else numerator / denominator
    }

    private fun bootstrapSlopeCi(
        valid: List<ValidResponse>,
        condition: String,
        protocol: ExperimentProtocol,
    ): Interval? {
        val policy = protocol.scoring
        if (policy.bootstrapResamples <= 0) return null
        val bySize = VisualSearchProtocol.SET_SIZES.associateWith { size ->
            valid.filter { it.condition == condition && it.setSize == size }.map { it.rt }
        }
        if (bySize.values.any { it.isEmpty() }) return null
        val random = Random(BOOTSTRAP_SEED)
        val slopes = ArrayList<Double>(policy.bootstrapResamples)
        repeat(policy.bootstrapResamples) {
            val cells = VisualSearchProtocol.SET_SIZES.map { size ->
                val source = bySize.getValue(size)
                val sample = List(source.size) { source[random.nextInt(source.size)] }
                SearchCellMetrics(condition, size, sample.size, Statistics.median(sample))
            }
            slope(cells)?.let { slopes += it }
        }
        if (slopes.isEmpty()) return null
        slopes.sort()
        return Interval(percentile(slopes, 0.025), percentile(slopes, 0.975))
    }

    private fun percentile(sorted: List<Double>, fraction: Double): Double {
        if (sorted.size == 1) return sorted.first()
        val position = (sorted.size - 1) * fraction
        val lower = position.toInt()
        val upper = (lower + 1).coerceAtMost(sorted.size - 1)
        val weight = position - lower
        return sorted[lower] * (1 - weight) + sorted[upper] * weight
    }

    private data class ValidResponse(val condition: String, val setSize: Int, val rt: Double)

    private const val BOOTSTRAP_SEED = 12_345L
}
