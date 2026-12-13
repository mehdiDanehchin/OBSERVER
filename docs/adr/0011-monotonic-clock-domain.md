# ADR 0011 — One monotonic clock domain for reaction times

## Context

Reaction time is `responseTimestamp - presentationTimestamp`. Before this decision the two
values came from different clocks:

| Point | Clock | Notes |
|---|---|---|
| Presentation (`FrameTimer.awaitFrameNanos`) | `SystemClock.elapsedRealtimeNanos()` | includes deep sleep |
| `AndroidMonoClock.nowNanos` (engine defaults, event log) | `SystemClock.elapsedRealtimeNanos()` | same |
| Response (`MotionEvent.uptimeMillis`) | `SystemClock.uptimeMillis()` | excludes deep sleep |
| Frame counting (`FrameSampler`) | Choreographer `frameTimeNanos` | `System.nanoTime()` base |

`elapsedRealtime` and `uptime` share their origin at boot but diverge for every millisecond
the device spends in deep sleep. Any sleep between presentation and response therefore made
`response - presentation` smaller, and a long enough sleep made it negative, which the
engine classified as `INVALID` ("negative reaction time"). The two boot-relative clocks are
not interchangeable.

The defect became visible in instrumentation: Compose's `performClick` injects events whose
`eventTime` is on the *test* clock (~2.9 s at test start) while presentation was on
`elapsedRealtime` (~494 s), so all 140 responses of the Stage 4D session were `INVALID`.

## Decision

- **One base: `SystemClock.uptimeMillis()`**, represented in nanoseconds.
  - `AndroidMonoClock.nowNanos()` returns `uptimeMillis * 1_000_000`.
  - `FrameTimer.awaitFrameNanos()` reads the same expression inside the Choreographer
    callback, i.e. after the frame that shows the stimulus has been drawn.
  - Response timestamps already came from `MotionEvent.uptimeMillis`, so they are unchanged.
- Choreographer's `frameTimeNanos` is deliberately not used: it is a third domain
  (`System.nanoTime()`).
- `elapsedRealtime` is not used for reaction times at all; it remains acceptable for
  presence/heartbeat concerns that are not part of the measurement.
- Precision: input events carry millisecond timestamps, so reaction times are millisecond
  resolved. Keeping nanoseconds in the interface avoids float arithmetic and changing the
  model; it does not claim sub-millisecond accuracy.

## Consequences

- Presentation and response are directly comparable; deep sleep no longer distorts or
  invalidates a trial. Both clocks stop during sleep, so a sleep inside a trial is excluded
  from the measured interval rather than silently subtracted.
- P01–P03 use the same `FrameTimer` and `ExperimentEngine`, so their reaction times are
  affected only in the deep-sleep case described above. Scoring, windows and analysis are
  unchanged; their unit and instrumentation tests pass unchanged.
- Instrumentation must inject pointer events stamped with `SystemClock.uptimeMillis()`;
  Compose test-clock timestamps cannot be used. `UiFlowTest.tapWithProductionClock` does
  this and `p04RealClockProbe` guards it.
- Known limitation: input dispatch latency (a few milliseconds) is included, as it always
  was for hardware events; no correction is applied.
