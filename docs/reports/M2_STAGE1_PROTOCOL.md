# M2 stage 1 — Protocol infrastructure

Date: 2026-12-13 · Status: implemented, tested, not committed

## Pre-checks requested before M2

### 200% font scale

Checked on the emulator at `font_scale 2.0`, Persian RTL.

- Results: values were clipped (`120` showed as `20`, `12` broke over two lines). Cause:
  `LabelValueRow` let the label take all width. Fix: the label gets `weight(1f)` and the
  value keeps its space. Re-checked: 120, 140, 0 and 12 are fully visible.
- Runner: the status bar stayed visible when practice started, so the clock covered the
  pause button. Cause: the bars effect ran only on first composition. Fix: the effect now
  keys on the phase. Re-checked: bars hide, header is clear, buttons fit.
- Pause did nothing in practice: `ExperimentEngine.pause()` accepted only `RUNNING`.
  Fixed for `PRACTICE`, `READINESS` and `RUNNING`; added a regression test.
- Paused screen at 200%: title, body and both buttons fit.

### FrameSampler review

The logic is documented in `docs/adr/0002-timing.md`. Limits: the presentation frame is
not counted, a stall before the first or after the last callback is invisible, fewer than
two callbacks reports 0, coalesced callbacks under-report, and the count is not a panel
measurement. It is diagnostic only and never changes scoring. No hardware validation is
claimed.

## Stage 1 files

New:

- `core/protocol/build.gradle.kts`
- `core/protocol/src/main/kotlin/com/observer/core/protocol/SemanticVersion.kt`
- `core/protocol/src/main/kotlin/com/observer/core/protocol/ProtocolHasher.kt`
- `core/protocol/src/main/kotlin/com/observer/core/protocol/ProtocolValidator.kt`
- `core/protocol/src/test/kotlin/com/observer/core/protocol/*` (3 test files, 1 helper)
- `experiments/registry/build.gradle.kts`
- `experiments/registry/src/main/kotlin/com/observer/experiments/registry/ExperimentRegistry.kt`
- `experiments/registry/src/main/kotlin/com/observer/experiments/registry/ObserverExperiments.kt`
- `experiments/registry/src/test/kotlin/.../ExperimentRegistryTest.kt`
- `docs/adr/0005-protocol-infrastructure.md`

Changed:

- `settings.gradle.kts` (two modules)
- `core/experiment/.../ExperimentEngine.kt` and its test (pause in practice/readiness)
- `core/designsystem/.../Components.kt` (200% row layout)
- `feature/runner/.../RunnerScreen.kt` (bars follow phase)
- `README.md`, `CHANGELOG.md`, `docs/adr/0002-timing.md`

## What the infrastructure does

- `SemanticVersion`: strict `major.minor.patch` parse; comparison; compatibility requires
  the same major version.
- `ProtocolHasher.canonical`: explicit, sorted, line-based text; SHA-256. Titles, language
  and dossier text are excluded. P01 v1.0.0 keeps its original hash so existing sessions
  still resume; `LEGACY_P01_V1_HASH` documents it.
- `ProtocolValidator`: returns `ProtocolIssue(code, field, message)` for schema, id,
  versions, counts, conditions sum, run length, RT bounds, minimum sample, bootstrap,
  confidence, hash format/match and dossier completeness.
- `ExperimentRegistry`: rejects duplicate `id@version`, invalid protocols and empty
  analysis ids; keeps several versions; `find` returns the highest version by default.
- `ObserverExperiments.default()` registers P01 with its generator and
  `P01.stroop.v1` as the analysis id.

The app does not read the registry yet. The runner still uses `StroopProtocol` directly.
Stage 2 will switch it, so this stage adds no risk to the stable M1 path.

## Test evidence

Executed with `./gradlew test :app:assembleRelease :app:lintDebug :app:connectedDebugAndroidTest`.

- Unit tests: 57 total, 0 failures. 53 pure JVM (protocol 23, registry 7, engine 8,
  statistics 5, Stroop 10) and 4 Android-library frame tests.
- New tests: 31 (validator 14, hasher 5, version 4, registry 7, practice pause 1).
- Compose UI tests: 4, 0 failures, same coverage as M1.
- Release build: success. Lint: 0 errors.
- Manual checks: 200% results and runner, pause in practice, bars hidden.

## Decision and limitations

- Hash format is version 1. A change needs a new marker and migration note.
- Validation is code-based, not JSON Schema.
- P01's legacy hash is a compatibility exception, not the general rule.
- Registry is not wired into the app yet.
- No GitHub Actions run was made. Local parity only.

## Commit status

No commit was made. The working tree holds M1 stabilization changes, the 200% fixes and
stage 1 together. Say if you want separate commits for M1 stabilization and stage 1.
