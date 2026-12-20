# Architecture Overview

> [!NOTE]
> This is an English summary of the architecture for public readers. The source of truth remains
> the code and [`ARCHITECTURE.md`](../../ARCHITECTURE.md); ADRs are in [`docs/adr/`](../adr/).

## Module graph

```
:app
 ├─ :feature:onboarding, :feature:home, :feature:runner,
 │  :feature:results, :feature:history, :feature:settings
 ├─ :experiments:registry → :experiments:stroop, visualsearch, signaldetection,
 │                           changedetection, capture, baserate, bayes, confirmationbias
 ├─ :core:experiment, :core:measurement, :core:protocol, :core:model   (pure Kotlin/JVM)
 ├─ :core:database, :core:datastore, :core:timing, :core:designsystem  (Android)
 └─ :app wires the graph manually in `AppGraph`
```

- `:core:model` has no dependencies.
- `:core:experiment` and `:core:measurement` are pure Kotlin/JVM with no Android/Compose imports.
- Each `:experiments:*` module owns a protocol, deterministic trial generator, analysis/scoring and
  tests; `:experiments:registry` registers the shipped protocols and their generators.
- Features depend on the engine/repository interfaces, not on experiment internals.
- `:core:designsystem` owns the Instrument Graphite / Signal Mint tokens, components and theme.

## Runtime data flow

1. `RunnerViewModel` asks the registry for the protocol and generator, generates the full trial list
   from the stored session seed, and creates a session row with protocol/scoring/app versions,
   protocol hash, seed and device profile.
2. The runner draws the stimulus; `onStimulusDrawn` waits for the frame callback and passes the
   timestamp to `ExperimentEngine.present(nanos)`.
3. Pointer-down supplies `respondedAtNanos` (`MotionEvent.uptimeMillis × 1e6`).
4. `ExperimentEngine.submit` builds an immutable `TrialResponse` and classifies validity; it does
   not advance yet.
5. `SessionRepository.appendResponse` inserts the response and updates the heartbeat in one Room
   transaction; the unique `(sessionId, trialIndex)` constraint prevents duplicates.
6. Only after a successful write does `confirmAdvance()` move to the next trial. A failed write
   keeps the pending response and shows a retry dialog.
7. On the last main trial the session becomes `COMPLETED`; the results screen loads raw responses
   and recomputes metrics with the current scoring code.

## Engine state machine

```
IDLE → INSTRUCTIONS → PRACTICE → READINESS → READY → RUNNING → COMPLETED
                                                         RUNNING ⇄ PAUSED
ABORTED (from active states) / FAILED
```

> [!IMPORTANT]
> `READINESS` is a general workflow/session state — the block of readiness trials before the main
> block — **not** a scientific Readiness Gate. The engine does not evaluate accuracy, repeat
> practice or display readiness feedback. P04's 60% threshold, practice-repeat logic and readiness
> feedback remain unresolved (`AUD-C03`) and are not implemented.

Practice and readiness trials are excluded from analysis. The engine records lifecycle events with
monotonic timestamps.

## Persistence

Room schema version 2 (`core/database/schemas/`):

- `experiment_sessions` — protocol/scoring/app versions, protocol hash, seed, status, heartbeat,
  device profile and abort reason.
- `trial_responses` — append-only; foreign key with cascade; unique trial index per session;
  `stimulusPayload` holds the layout/payload for experiments that need it.
- `session_events` — resume/lifecycle events.
- `consent_records` — consent version and UTC timestamp.

DataStore holds language and dark/light theme preferences. Migration 1→2 only adds
`stimulusPayload`; no destructive migration is configured.

## Experimental-parameter ownership

- Protocol constants live in each experiment module's `*Protocol` object.
- `DesignSpec.parameters` and scoring policy are covered by the canonical protocol hash; some
  stimulus content is not yet content-hashed (documented limitation).
- Changing any experimental parameter requires a protocol/scoring version decision, tests and a
  migration/compatibility note. Application releases do not change protocol semantics.

## Timing and presentation

- `FrameTimer` posts a `Choreographer` frame callback and reads `SystemClock.uptimeMillis()`.
- `ExperimentEngine` uses the same monotonic clock domain for presentation and response.
- A frame callback is not proof that pixels have reached the display; no photodiode/high-speed
  camera validation exists. See the scientific status documents.
- P04 presentation uses protocol-supplied fixation/encoding/retention durations in
  `ChangeDetectionStimulusScreen`.

## UI

- Jetpack Compose, MVVM, immutable `UiState`, `StateFlow`, one-shot `SharedFlow` effects.
- Instrument Graphite / Signal Mint visual direction, dark/light themes, Persian RTL and English
  LTR, Vazirmatn typography, font-scale-aware layouts.
- Runner screens are experiment-specific but share the generic engine, submission and persistence
  path. Adding an experiment currently may require a runner branch/renderer addition; this is an
  architectural limitation documented in ADR 0006.
