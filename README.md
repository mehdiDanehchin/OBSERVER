# OBSERVER

> You do not see reality. You interpret it.

OBSERVER is an offline-first Android application for controlled cognitive experiments.
It shows stimuli, records responses and reaction times, and reports documented indicators
with their sample size and uncertainty. It is not an IQ test, a personality test, a
clinical diagnostic tool or a social competition platform.

Package: `com.observer` · Persian-first (`fa-IR`, RTL), English secondary (`en-US`).

## Current state (M1 — v0.1.0)

Implemented:

- P01 Stroop protocol (12 practice + 8 readiness + 120 main trials, 60/60 conditions).
- P02 visual search (8 practice + 4 readiness + 120 main trials; 60 present, 60 absent;
  set sizes 6/12/18; 20 per cell), with median RT, accuracy and set-size slopes.
- Experiment registry resolution in the runner; P01 keeps its stored-session hash and
  scoring.
- Generic, deterministic experiment engine with the mandated state machine.
- Seeded trial generation: balance, maximum run of 3, no repeated stimulus tuple.
- Two-phase response submission: persist first, then advance.
- Room persistence: sessions, trial responses (unique `sessionId + trialIndex`),
  session events, consent records; heartbeat written in the same transaction.
- Process-death recovery: stale `RUNNING` sessions become `INTERRUPTED` and can resume.
- Stroop scoring: accuracy + Wilson interval, median RT per condition, Stroop delta with
  a fixed-seed bootstrap interval, MAD, exclusion counts, insufficient-data handling.
- CSV (UTF-8 BOM) and JSON export through `FileProvider`; per-session delete.
- Screens: onboarding/consent, home, instructions, practice, readiness, runner, pause,
  results, history, settings/about.
- Dark and light themes, Vazirmatn font (SIL OFL), Persian and English string resources.
- Persistent language selector (Persian default, English optional); the choice survives
  restarts and changes layout direction. Protocols and stimuli stay Persian.
- Per-trial `droppedFrames` from a Choreographer frame sampler (diagnostic only).
- Protocol infrastructure: schema validation, semantic versioning, canonical SHA-256
  hashing and an experiment registry (P01 registered).
- Compose UI tests for seven flows and a GitHub Actions CI workflow.

Not implemented yet (see `docs/plan.md`): P02–P05, R01–R05, D01–D05, M01–M05, profile,
trends, signed release, screenshots in CI, device timing validation.

## Build

Requirements: JDK 17, Android SDK platform 36, Gradle wrapper 9.4.1.

```bash
./gradlew :app:assembleDebug
./gradlew test
./gradlew :app:connectedDebugAndroidTest   # needs a running emulator
```

The build uses a public Google Maven mirror because `dl.google.com` is not reachable on
this network. See `docs/adr/0004-build-workarounds.md`.

## Modules

```
:app
:core:model  :core:protocol  :core:experiment  :core:measurement  (pure Kotlin/JVM)
:core:database  :core:datastore  :core:timing  :core:designsystem
:experiments:stroop  :experiments:visualsearch  :experiments:registry
:feature:onboarding  :feature:home  :feature:runner
:feature:results  :feature:history  :feature:settings
```

`core:experiment` and `core:measurement` have no Android or Compose dependency.

## Scientific position

Evidence level: **L0** — the paradigms are published; this implementation is not yet
validated. One session does not establish a stable trait. The Persian stimuli and
instructions require pilot testing. Do not present results as diagnosis.
