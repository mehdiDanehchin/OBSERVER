# ADR 0002 — Monotonic frame timing

> Historical note: the clock-domain decision in this ADR is superseded by ADR 0011
> (`docs/adr/0011-monotonic-clock-domain.md`). The current implementation uses
> `SystemClock.uptimeMillis()` on one clock domain; this document is retained as the
> original timing rationale.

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
- `droppedFrames` is measured per trial. `FrameSampler` posts a self-repeating
  `Choreographer.FrameCallback` when the presentation frame is recorded and removes it at
  the answer. Expected frames come from the stored refresh rate and the frame interval;
  `droppedFrames = max(0, expected - observed)`. It is a diagnostic only: a dropped frame
  does not invalidate a trial, and the value is not a timing validation.
- Display refresh rate is stored per session from `Display.refreshRate`.
- The values are stored as `FrameSample(renderedFrames, expectedFrames, droppedFrames)`;
  only `droppedFrames` is persisted.

# FrameSampler review (2026-12-13)

What the number means:

- The sampler starts just after the presentation timestamp is read and stops when the
  pointer-down answer arrives. It counts `Choreographer` frame callbacks in that window.
- `expected = round((last - first) / framePeriod) + 1`, `dropped = max(0, expected - observed)`.
- The period comes from `Display.refreshRate`. `round` absorbs the fractional refresh rate
  (for example 60.000004 Hz).

What it does not measure:

- The presentation frame itself is not counted; the first callback is the following frame.
- A stall before the first callback or after the last callback is invisible. Only gaps
  between observed callbacks count.
- Very fast answers (before two callbacks) report 0, not a missing frame.
- Coalesced or delayed callbacks can under-report, and a slow main thread can delay the
  callback that records the answer.
- The counter says nothing about pixel arrival on the panel. It is not a photodiode or
  high-speed-camera measurement.

How to read it: 0 is normal on a smooth device. A high value means the reaction time for
that trial has coarse resolution. The value is stored as a diagnostic and is never used to
invalidate a trial or to change scoring.

## Limitations

No photodiode or high-speed-camera validation has been done. Do not claim frame-accurate
timing until `docs/timing-validation.md` contains measured bias and limits of agreement.
