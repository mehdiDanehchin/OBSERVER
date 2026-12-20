# Architecture

> [!NOTE]
> This document describes the current implemented architecture. Decision records are in
> [`docs/adr/`](docs/adr/); planned experiments are not part of this architecture yet.

## Dependency rule

```
:app  ->  :feature:*  ->  :experiments:stroop  ->  :core:experiment / :core:measurement
:app  ->  :core:database / :core:datastore / :core:timing / :core:designsystem
feature  ->  :core:model
```

- `:core:model` depends on nothing.
- `:core:experiment` and `:core:measurement` are pure Kotlin/JVM (no Android, no Compose).
- `:experiments:stroop` defines the protocol, generator and scoring.
- Features see the engine only through `ExperimentEngine` and the repository interfaces
  declared in `:core:model`.
- Only `:app` knows the complete graph (`AppGraph`).

## Data flow

1. `RunnerViewModel` generates the full trial list from the stored seed
   (`TrialGenerator.generate(protocol, seed)`).
2. The session row is written with protocol version, protocol hash, scoring version,
   application version, seed and device profile.
3. The UI draws the stimulus; inside the next frame callback (`FrameTimer`) the
   presentation timestamp is captured and passed to `ExperimentEngine.present(nanos)`.
4. A pointer-down event supplies `respondedAtNanos` (event `uptimeMillis` × 1e6).
   `ExperimentEngine.submit` builds an immutable `TrialResponse` but does **not** advance.
5. `SessionRepository.appendResponse` inserts the response and updates the heartbeat in
   one Room transaction (`OnConflictStrategy.ABORT`, unique `(sessionId, trialIndex)`).
6. Only after a successful write does `confirmAdvance()` move to the next trial.
   A failed write keeps the pending response and shows a blocking retry dialog.
7. On the last main trial the session is marked `COMPLETED` and the results screen loads
   raw responses and recomputes metrics with the current scoring version.

## Engine state machine

```
IDLE -> INSTRUCTIONS -> PRACTICE -> READINESS -> READY -> RUNNING -> COMPLETED
                                                            RUNNING <-> PAUSED
        ABORTED (from INSTRUCTIONS/PRACTICE/READINESS/READY/RUNNING/PAUSED), FAILED
```

> [!IMPORTANT]
> The `READINESS` state is a **general session/workflow stage** (the readiness block of trials
> before the main block). It is **not** a scientific Readiness Gate: the engine does not evaluate
> participant accuracy, does not repeat practice on failure, and does not show readiness feedback.
> For P04, the 60% threshold, practice-repeat logic and readiness feedback declared in protocol
> 1.1.0 are unresolved (`AUD-C03`) and are not implemented. The presence of a readiness state does
> not mean those requirements exist.

Submission is accepted only in `PRACTICE`, `READINESS` and `RUNNING`; pause works in
practice, readiness and running; resume only in `PAUSED`; abort in all active states.
Every transition is recorded in the in-memory event log with a monotonic timestamp.

## Persistence

Room v2, schema exported to `core/database/schemas/`.

- `experiment_sessions` — protocol/scoring/app versions, seed, status, heartbeat,
  device profile.
- `trial_responses` — append-only, foreign key with cascade, unique trial index per session.
- `session_events` — resume and lifecycle events.
- `consent_records` — consent version and UTC acceptance timestamp recorded on onboarding
  consent; the DataStore copy remains the onboarding gate. Withdrawal/erase-all remains
  pending ethics policy (see `docs/data-dictionary.md`).

No destructive migration is configured. Migration 1→2 only adds `stimulusPayload`.

## Presentation

MVVM with immutable `UiState`, `StateFlow`, and a one-shot `SharedFlow` for navigation
and share effects. The runner UI never computes metrics and never writes to Room
directly; it calls the ViewModel, which coordinates the engine and repository.

## Deliberate deviations from the specification

- **Manual dependency injection** instead of Hilt for M1: the graph is small and the
  constructor injection keeps the modules testable. Hilt can be introduced later.
- **AndroidX versions pinned to compileSdk 36** instead of the newest artifacts.
- **One monotonic clock domain:** `FrameTimer` reads `SystemClock.uptimeMillis()` inside
  the Choreographer callback; see ADR 0011. The older `elapsedRealtimeNanos` wording in
  ADR 0002 is historical and superseded.
