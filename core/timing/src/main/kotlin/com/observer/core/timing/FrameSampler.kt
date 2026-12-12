package com.observer.core.timing

import android.view.Choreographer

/**
 * Counts the frames the display actually produced while a stimulus was on screen.
 *
 * The sampler posts a self-repeating [Choreographer.FrameCallback]. The callback runs on
 * the main thread at every display frame, whether or not the app redraws. The number of
 * missing frames is the difference between the frames the refresh rate predicted and the
 * frames that arrived. This value is a diagnostic: one dropped frame does not invalidate a
 * trial, but a large count means the reaction time has poor resolution.
 */
class FrameSampler(private val refreshRateHz: Float) {

    private val frameTimes = ArrayList<Long>()
    private var running = false
    private val choreographer: Choreographer by lazy { Choreographer.getInstance() }

    private val callback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running) return
            frameTimes += frameTimeNanos
            choreographer.postFrameCallback(this)
        }
    }

    fun start() {
        if (running) return
        frameTimes.clear()
        running = true
        choreographer.postFrameCallback(callback)
    }

    /** Stops counting and returns the diagnostics for the interval. Safe to call twice. */
    fun stop(): FrameSample {
        running = false
        choreographer.removeFrameCallback(callback)
        return FrameDropCalculator.evaluate(frameTimes, refreshRateHz)
    }
}

data class FrameSample(
    val renderedFrames: Int,
    val expectedFrames: Int,
    val droppedFrames: Int,
)

/** Pure frame-drop arithmetic, separated so it can be unit tested without a display. */
object FrameDropCalculator {

    fun evaluate(frameTimesNanos: List<Long>, refreshRateHz: Float): FrameSample {
        if (frameTimesNanos.size < 2 || refreshRateHz <= 0f) {
            return FrameSample(renderedFrames = frameTimesNanos.size, expectedFrames = frameTimesNanos.size, droppedFrames = 0)
        }
        val first = frameTimesNanos.first()
        val last = frameTimesNanos.last()
        val period = 1_000_000_000.0 / refreshRateHz
        val expected = (Math.round((last - first) / period) + 1).toInt()
        val observed = frameTimesNanos.size
        val dropped = (expected - observed).coerceAtLeast(0)
        return FrameSample(renderedFrames = observed, expectedFrames = expected, droppedFrames = dropped)
    }
}
