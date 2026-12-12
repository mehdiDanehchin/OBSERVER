package com.observer.core.timing

import org.junit.Assert.assertEquals
import org.junit.Test

class FrameDropCalculatorTest {

    private val period60 = 1_000_000_000L / 60

    @Test
    fun noDropWhenEveryFrameArrives() {
        val times = (0..10).map { it * period60 }
        val sample = FrameDropCalculator.evaluate(times, 60f)
        assertEquals(11, sample.renderedFrames)
        assertEquals(0, sample.droppedFrames)
    }

    @Test
    fun countsMissingFrames() {
        // 10 frames over one second at 60 Hz should be about 60 frames.
        val times = (0..10).map { it * period60 * 6 }
        val sample = FrameDropCalculator.evaluate(times, 60f)
        assertEquals(11, sample.renderedFrames)
        assertEquals(sample.expectedFrames - 11, sample.droppedFrames)
        assertEquals(50, sample.droppedFrames)
    }

    @Test
    fun oneFrameIsNotEnoughToJudge() {
        val sample = FrameDropCalculator.evaluate(listOf(0L), 60f)
        assertEquals(0, sample.droppedFrames)
    }

    @Test
    fun unknownRefreshRateIsNeutral() {
        val sample = FrameDropCalculator.evaluate(listOf(0L, period60), 0f)
        assertEquals(0, sample.droppedFrames)
    }
}
