package com.observer.core.measurement

import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

data class Interval(val lower: Double, val upper: Double)

object Statistics {

    fun median(values: List<Double>): Double? {
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 0) {
            (sorted[mid - 1] + sorted[mid]) / 2.0
        } else {
            sorted[mid]
        }
    }

    /** Median absolute deviation, a robust variability measure. */
    fun medianAbsoluteDeviation(values: List<Double>): Double? {
        val med = median(values) ?: return null
        return median(values.map { abs(it - med) })
    }

    fun mean(values: List<Double>): Double? =
        if (values.isEmpty()) null else values.sum() / values.size

    fun sampleStandardDeviation(values: List<Double>): Double? {
        if (values.size < 2) return null
        val m = mean(values) ?: return null
        val variance = values.sumOf { (it - m) * (it - m) } / (values.size - 1)
        return sqrt(variance)
    }

    private fun zFor(confidence: Double): Double = when {
        confidence >= 0.99 -> 2.575829
        confidence >= 0.95 -> 1.959964
        confidence >= 0.90 -> 1.644854
        else -> error("unsupported confidence level: $confidence")
    }

    /** Wilson score interval for a proportion. */
    fun wilson(successes: Int, n: Int, confidence: Double = 0.95): Interval? {
        if (n <= 0 || successes < 0 || successes > n) return null
        val z = zFor(confidence)
        val p = successes.toDouble() / n
        val z2 = z * z
        val denominator = 1 + z2 / n
        val centre = (p + z2 / (2.0 * n)) / denominator
        val margin = z * sqrt(p * (1 - p) / n + z2 / (4.0 * n * n)) / denominator
        return Interval(
            lower = (centre - margin).coerceIn(0.0, 1.0),
            upper = (centre + margin).coerceIn(0.0, 1.0),
        )
    }

    /** Percentile bootstrap interval for the median. Fixed seed keeps it reproducible. */
    fun bootstrapMedianCi(
        values: List<Double>,
        resamples: Int = 10_000,
        seed: Long = 20_260_101L,
        confidence: Double = 0.95,
    ): Interval? {
        if (values.size < 2) return null
        val random = Random(seed)
        val medians = DoubleArray(resamples)
        val n = values.size
        repeat(resamples) { i ->
            val sample = DoubleArray(n) { values[random.nextInt(n)] }
            medians[i] = median(sample.toList())!!
        }
        medians.sort()
        val alpha = 1.0 - confidence
        val lowerIndex = ((alpha / 2) * resamples).toInt().coerceIn(0, resamples - 1)
        val upperIndex = ((1 - alpha / 2) * resamples).toInt().coerceIn(0, resamples - 1)
        return Interval(medians[lowerIndex], medians[upperIndex])
    }

    /** Percentile bootstrap interval for the difference of two independent medians. */
    fun bootstrapMedianDifferenceCi(
        first: List<Double>,
        second: List<Double>,
        resamples: Int = 10_000,
        seed: Long = 20_260_101L,
        confidence: Double = 0.95,
    ): Interval? {
        if (first.isEmpty() || second.isEmpty()) return null
        val random = Random(seed)
        val differences = DoubleArray(resamples)
        repeat(resamples) { i ->
            val a = DoubleArray(first.size) { first[random.nextInt(first.size)] }.toList()
            val b = DoubleArray(second.size) { second[random.nextInt(second.size)] }.toList()
            differences[i] = median(b)!! - median(a)!!
        }
        differences.sort()
        val alpha = 1.0 - confidence
        val lowerIndex = ((alpha / 2) * resamples).toInt().coerceIn(0, resamples - 1)
        val upperIndex = ((1 - alpha / 2) * resamples).toInt().coerceIn(0, resamples - 1)
        return Interval(differences[lowerIndex], differences[upperIndex])
    }
}
