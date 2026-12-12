# ADR 0002 — Monotonic frame timing

## Context

Reaction time must not use wall-clock time. The presentation timestamp must reflect when
the stimulus is actually on screen, and the response timestamp must come from the input
event, not from a coroutine launch.

## Decision

- Origin: `SystemClock.elapsedRealtimeNanos()`; never `System.currentTimeMillis()`.
- Presentation: `FrameTimer.awaitFrameNanos()` posts a `Choreographer` frame callback and
  reads `elapsedRealtimeNanos()` inside it, after Compose has drawn the frame.
- Response: the first pointer-down `uptimeMillis` (same `elapsedRealtime` epoch), or
  `elapsedRealtimeNanos()` at the start of the handler when no event time is available.
- `reactionTimeMs = (respondedAtNanos - presentedAtNanos) / 1_000_000`.
- The database write time is excluded: timestamps are captured before persistence.

## Consequences

- Presentation and response timestamps are comparable.
- `droppedFrames` is stored but is currently always 0; frame-drop detection is not
  implemented yet and must not be interpreted as a clean timing guarantee.
- Display refresh rate is stored per session from `Display.refreshRate`.

## Limitations

No photodiode or high-speed-camera validation has been done. Do not claim frame-accurate
timing until `docs/timing-validation.md` contains measured bias and limits of agreement.
