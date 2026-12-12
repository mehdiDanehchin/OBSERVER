# Changelog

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
- Dropped frames are not measured (field is 0).
- No instrumentation, Compose UI, screenshot or timing-validation tests have been run.
- No release signing or CI pipeline yet.
