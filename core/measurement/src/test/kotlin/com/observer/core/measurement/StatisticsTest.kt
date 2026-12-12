package com.observer.core.measurement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StatisticsTest {

    @Test
    fun `median handles odd and even counts`() {
        assertEquals(3.0, Statistics.median(listOf(1.0, 3.0, 5.0))!!, 1e-9)
        assertEquals(3.0, Statistics.median(listOf(1.0, 5.0, 3.0, 3.0))!!, 1e-9)
        assertNull(Statistics.median(emptyList()))
    }

    @Test
    fun `median absolute deviation is robust`() {
        val values = listOf(1.0, 2.0, 3.0, 4.0, 100.0)
        assertEquals(1.0, Statistics.medianAbsoluteDeviation(values)!!, 1e-9)
    }

    @Test
    fun `wilson interval is inside the unit range and contains the proportion`() {
        val interval = Statistics.wilson(45, 50)!!
        assertEquals(0.9, 45.0 / 50.0, 1e-9)
        assertTrue(interval.lower < 0.9 && interval.upper > 0.9)
        assertTrue(interval.lower >= 0.0 && interval.upper <= 1.0)
        assertNull(Statistics.wilson(0, 0))
    }

    @Test
    fun `bootstrap interval is reproducible with a fixed seed and brackets the median`() {
        val values = (1..40).map { it.toDouble() }
        val first = Statistics.bootstrapMedianCi(values, resamples = 1_000, seed = 7L)!!
        val second = Statistics.bootstrapMedianCi(values, resamples = 1_000, seed = 7L)!!
        assertEquals(first.lower, second.lower, 1e-9)
        assertEquals(first.upper, second.upper, 1e-9)
        assertTrue(first.lower <= 20.5 && first.upper >= 20.5)
    }

    @Test
    fun `sample standard deviation uses n minus one`() {
        assertEquals(1.0, Statistics.sampleStandardDeviation(listOf(1.0, 2.0, 3.0))!!, 1e-9)
        assertNull(Statistics.sampleStandardDeviation(listOf(1.0)))
    }
}
