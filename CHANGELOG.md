# Changelog

> [!NOTE]
> Earlier entries below (`0.3.0`, `0.2.0`, `0.1.1`, `0.1.0`) are internal development-milestone
> labels recorded during the project's evolution. The initial public source release below uses the
> Android application version (`0.1.0`) and does not imply scientific validation.

## Public source release — 2026-12-20 (app version `0.1.0`)

Added:

- Public release documentation: `README.md`, `CONTRIBUTING.md`, `SECURITY.md`, `PRIVACY.md`,
  `SCIENTIFIC_STATUS.md`, `docs/architecture/OVERVIEW.md`, `docs/experiments/README.md`,
  `docs/scientific-methodology/` (status, experiment catalogue, decisions, validation roadmap),
  `docs/research/DEVELOPMENT_HISTORY.md`, `docs/development/BUILD_AND_TEST.md`,
  `docs/release/RELEASE_POLICY.md`, and real UI screenshots in `docs/assets/screenshots/`.
- Public disclosure of the L0 scientific evidence status and unresolved critical findings
  (`AUD-C01`, `AUD-C02`, `AUD-C03`); no validation claim is made.
- Release gitignore rules for APK/AAB, keystores, logs, env files and Python caches.
- GitHub Actions branch trigger aligned with `main`.

Changed:

- Sanitized machine-specific paths, host names and emulator session identifiers from public
  implementation reports; no protocol, scoring, timing, stimulus or schema change was made.
- README now documents architecture, the eight implemented experiments, screenshots, validation
  status, limitations and the no-license status.

## 0.3.0 — M2 stage 2: registry integration and P02

Added:

- `:experiments:visualsearch`: P02 protocol, deterministic generator, scoring and tests.
- P02 search screen (circle array, present/absent buttons) in the shared runner.
- P02 results: accuracy, median RT, per-cell medians and set-size slopes with bootstrap CI.
- Database schema v2 with `stimulusPayload`, a 1→2 migration and a migration test.
- Home entry for the visual search task.

Changed:
- The runner resolves its protocol and generator from `ExperimentRegistry`; P01 parity is
  covered by tests.
- `DesignSpec.parameters` and `ScoringPolicy.minimumValidPerCell` are part of the protocol
  hash.

## 0.2.0 — M2 stage 1: protocol infrastructure

Added:

- `:core:protocol`: `ProtocolValidator` with explicit issue codes, `ProtocolHasher` with a
  canonical SHA-256 format, and `SemanticVersion` parsing and comparison.
- `:experiments:registry`: `ExperimentRegistry` with duplicate/version checks and
  `ObserverExperiments.default()`, which registers P01 and its generator.
- 31 tests for validation, hashing, versioning, registry rules and practice pause.

Fixed:
- Pause did nothing during practice and readiness; the engine now pauses in both blocks.
- Status bars were not hidden when practice started; the effect now follows the phase.
- Result rows clipped their values at 200% font scale; the label now yields space.

## 0.1.1 — M1 stabilization

Added:

- `FrameSampler` and `FrameDropCalculator`: per-trial dropped-frame count, with unit tests.
- Persistent language selector in Settings (Persian default, English optional), applied
  through `attachBaseContext`; layout direction changes with the language.
- English strings for the result table, metadata labels and language selector.
- Compose UI tests: consent → home → experiment, practice → readiness, pause → resume,
  session recovery, completion → results.
- GitHub Actions workflow: unit tests, debug build and lint.

Changed:
- Device profile locale now records the app language, not the system language.
- Reaction times and percentages use bidi isolation so units keep their order in RTL.
- Status and navigation bar icons follow the light/dark theme.

Fixed:
- `droppedFrames` was always 0; the frame window now starts at presentation and stops at
  the answer.
- English user could not reach English resources at runtime.
- History status labels and the limitation-card title were hardcoded in Persian.
- Units in Persian results reordered to `ms 448`; bidi isolation keeps `448 ms`.
- Status bar icons were unreadable in the light theme.

## 0.1.0 — M1 Stroop vertical slice

Added:

- Multi-module project: pure-JVM model, experiment engine and measurement; Android
  database, datastore, timing and design system; Stroop experiment; six feature modules.
- P01 Stroop protocol, seeded generator and scoring with confidence intervals.
- Generic experiment state machine with two-phase, persistence-first submission.
- Room schema v1 with unique trial constraint, cascade delete and heartbeat transaction.
- Session recovery (`RUNNING` → `INTERRUPTED`) and resume from the next trial.
- Persian-first RTL UI: onboarding/consent, home, runner, results, history, settings.
- CSV (UTF-8 BOM) and JSON export via `FileProvider`; session deletion.
- 22 JVM tests for engine, generator, statistics and scoring.

Changed:

- Dependencies pinned to versions compatible with compileSdk 36.
- Package `com.example.observer` → `com.observer`; app name OBSERVER.

Known limitations:

- Only P01 is implemented.
- No screenshot or timing-validation tests have been run.
- No release signing yet.
