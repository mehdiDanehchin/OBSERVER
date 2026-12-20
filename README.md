# OBSERVER

> You do not see reality. You interpret it.

OBSERVER is an offline-first Android application for controlled cognitive experiments.
It shows stimuli, records responses and reaction times, and reports documented indicators
with their sample size and uncertainty where available. It is not an IQ test, a personality
test, a clinical diagnostic tool or a social competition platform.

> **Scientific status: L0 research prototype — not validated.** Three critical scientific
> findings remain unresolved (protocol/specification conflicts, P04 stimulus contrast, and P04
> readiness/feedback). No scientific validation is claimed. See
> [SCIENTIFIC_STATUS.md](SCIENTIFIC_STATUS.md) before using or citing this project.

Package: `com.observer` · Persian-first (`fa-IR`, RTL), English secondary (`en-US`).

## Current state

Implemented:

- Eight registered experiments: P01 Stroop, P02 visual search, P03 signal detection, P04
  change detection, P05 attentional capture, R01 base rate, R02 Bayesian updating and R03
  confirmation-biased evidence selection. Protocol and scoring versions are stored per
  session.
- Experiment registry resolution in the runner; each protocol carries its own canonical
  hash and validation.
- Generic, deterministic experiment engine with the mandated state machine.
- Seeded trial generation: balance, maximum run limits, no repeated Stroop tuple.
- Two-phase response submission: persist first, then advance.
- Room persistence: sessions, trial responses (unique `sessionId + trialIndex`),
  session events, consent records; heartbeat written in the same transaction.
- Process-death recovery: stale `RUNNING` sessions become `INTERRUPTED` and can resume.
- Per-experiment scoring and results sections, including P01/P02/P03/P04/P05/R01/R02/R03
  analyses and conservative limitation copy.
- CSV (UTF-8 BOM) and JSON export through `FileProvider`; per-session delete.
- Screens: onboarding/consent, home, domain pages, instructions, practice, readiness,
  runner, pause, results, history, settings/about.
- Dark and light themes, Vazirmatn font (SIL OFL), Persian and English string resources.
- Persistent language selector (Persian default, English optional); the choice survives
  restarts and changes layout direction. Protocols and stimuli stay Persian.
- Per-trial `droppedFrames` from a Choreographer frame sampler (diagnostic only).
- Protocol infrastructure: schema validation, semantic versioning, canonical SHA-256
  hashing and an experiment registry (all eight experiments registered).
- Compose UI tests for seven flows and a GitHub Actions CI workflow.

Not implemented yet: R04–R05, D01–D05, M01–M05, profile/trends, signed release,
screenshots in CI, device timing validation, expert review and a usability pilot.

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
:experiments:stroop  :experiments:visualsearch  :experiments:signaldetection
:experiments:changedetection  :experiments:capture  :experiments:baserate
:experiments:bayes  :experiments:confirmationbias  :experiments:registry
:feature:onboarding  :feature:home  :feature:runner
:feature:results  :feature:history  :feature:settings
```

`core:experiment` and `core:measurement` have no Android or Compose dependency.

## Scientific position

Evidence level: **L0** — the paradigms are published; this implementation is not yet
validated. One session does not establish a stable trait. The Persian stimuli and
instructions require pilot testing. Do not present results as diagnosis.

Three critical findings remain unresolved: governing-specification conflicts (AUD-C01), P04
stimulus contrast/background (AUD-C02), and the P04 readiness gate/feedback that the protocol
declares but the app does not execute (AUD-C03). See
[SCIENTIFIC_STATUS.md](SCIENTIFIC_STATUS.md) for the full public disclosure.

## Security and privacy

- See [SECURITY.md](SECURITY.md) for vulnerability reporting and data-handling rules.
- See [PRIVACY.md](PRIVACY.md) for what the app stores locally, export behaviour and research-use
  requirements.

## License

No license has been selected for this project. The repository is provided for inspection and
review only; no rights are granted beyond those in GitHub's terms. The bundled Vazirmatn font is
under SIL OFL (`docs/licenses/vazirmatn-OFL.txt`).
