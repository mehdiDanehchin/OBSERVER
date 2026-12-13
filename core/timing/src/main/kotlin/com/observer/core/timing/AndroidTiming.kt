package com.observer.core.timing

import android.os.SystemClock
import android.view.Choreographer
import com.observer.core.model.MonoClock
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Monotonic clock used for every reaction-time measurement.
 *
 * Base: [SystemClock.uptimeMillis], expressed in nanoseconds. This is the same time base
 * that `MotionEvent.eventTime` / `MotionEvent.uptimeMillis` use, so presentation and
 * response timestamps are directly comparable. `elapsedRealtime` must NOT be used for
 * reaction times: it only differs from uptime while the device is in deep sleep, and that
 * difference makes `response - presentation` negative after a sleep.
 *
 * Resolution is one millisecond because input events carry millisecond timestamps; the
 * nanosecond representation only keeps the existing interface and avoids float math.
 */
class AndroidMonoClock : MonoClock {
    override fun nowNanos(): Long = uptimeNanos()
}

/**
 * Captures the timestamp of the first frame in which the stimulus is on screen.
 *
 * The callback runs after the frame has been drawn and reads the uptime clock inside the
 * callback, so the value is on the same base as the pointer events that answer the trial
 * (see [AndroidMonoClock]). The Choreographer `frameTimeNanos` argument is deliberately
 * not used: it is on the `System.nanoTime()` base, which is a third clock domain.
 */
class FrameTimer {
    suspend fun awaitFrameNanos(): Long = suspendCancellableCoroutine { continuation ->
        Choreographer.getInstance().postFrameCallback {
            if (continuation.isActive) {
                continuation.resume(uptimeNanos())
            }
        }
    }
}

private fun uptimeNanos(): Long = SystemClock.uptimeMillis() * 1_000_000L

object TimingQuality {
    /** Rough quality label based on the display refresh rate. Documented, not a claim. */
    fun describe(refreshRateHz: Float): String = when {
        refreshRateHz <= 0f -> "unknown"
        refreshRateHz >= 100f -> "high_refresh"
        refreshRateHz >= 55f -> "standard"
        else -> "low_refresh"
    }
}
