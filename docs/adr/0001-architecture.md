# ADR 0001 — Modular MVVM with a pure-Kotlin experiment and measurement core

## Context

OBSERVER must keep measurement logic testable, deterministic and independent of Android.
The specification mandates separate domains, versioned protocols and a generic engine.

## Decision

- Split the app into `:core:model`, `:core:experiment`, `:core:measurement`
  (pure JVM) and Android modules for persistence, timing, design and features.
- `ExperimentEngine` is a synchronous state machine with no coroutines, UI or storage.
- Persistence is behind `SessionRepository`; scoring is a pure function over
  `List<TrialResponse>`.
- Manual constructor injection through `AppGraph` in `:app` for M1.

## Consequences

- Engine and scoring are unit-testable without Robolectric or a device.
- Adding an experiment means adding a protocol + generator + scoring, not changing the
  runner feature (once the generic registry exists in M2).
- Manual DI must be replaced or extended before the module graph grows further.

## Alternatives

- Single-module app: faster now, harder to enforce dependency rules.
- Hilt from day one: more infrastructure and codegen than M1 needs; can be added later
  without changing the pure modules.
