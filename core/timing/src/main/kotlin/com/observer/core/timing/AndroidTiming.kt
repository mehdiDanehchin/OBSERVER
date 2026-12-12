package com.observer.core.timing

import android.os.SystemClock
import android.view.Choreographer
import com.observer.core.model.MonoClock
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** Monotonic clock based on elapsed realtime, the origin for every reaction time. */
class AndroidMonoClock : MonoClock {
    override fun nowNanos(): Long = SystemClock.elapsedRealtimeNanos()
}

/**
 * Returns the monotonic time read inside the next Choreographer frame callback, after the
 * stimulus has been drawn. The frame time itself is not used: elapsedRealtime shares its
 * epoch with input event timestamps.
 */
class FrameTimer {
    suspend fun awaitFrameNanos(): Long = suspendCancellableCoroutine { continuation ->
        Choreographer.getInstance().postFrameCallback {
            if (continuation.isActive) {
                continuation.resume(SystemClock.elapsedRealtimeNanos())
            }
        }
    }
}

object TimingQuality {
    /** Rough quality label based on the display refresh rate. Documented, not a claim. */
    fun describe(refreshRateHz: Float): String = when {
        refreshRateHz <= 0f -> "unknown"
        refreshRateHz >= 100f -> "high_refresh"
        refreshRateHz >= 55f -> "standard"
        else -> "low_refresh"
    }
}
