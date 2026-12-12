# M2 stage 2 — Registry integration and P02

Date: 2026-12-13 · App version 0.3.0 · Status: implemented and tested

## Architecture and dependency changes

- `feature:runner` no longer imports `StroopProtocol`. `RunnerViewModel` receives an
  `ExperimentProtocol` and a `TrialGenerator`; `MainActivity` resolves both from
  `ObserverExperiments.default()` by experiment id.
- `RunnerUiState` carries the experiment id; the screen picks the colour grid or the search
  array from it.
- P02 lives in `:experiments:visualsearch` (pure Kotlin) and is registered with its
  generator and `P02.visualsearch.v1` analysis id.
- `core:model`: `Stimulus.search`, `SearchLayout` (encode/decode), `TrialResponse.stimulusPayload`,
  `DesignSpec.parameters`, `ScoringPolicy.minimumValidPerCell`.
- `core:database` v2: `stimulusPayload` column, migration 1→2, export column and JSON field.
- `core:protocol`: canonical hash includes parameters and the per-cell minimum.
- Results screen chooses the analysis from the session's experiment id.

No Hilt, no new framework, no change to the engine's state machine or persistence order.

## Files

Created:

- `experiments/visualsearch/build.gradle.kts`
- `.../VisualSearchProtocol.kt`, `.../VisualSearchTrialGenerator.kt`, `.../VisualSearchAnalysis.kt`
- `.../VisualSearchGeneratorTest.kt`, `.../VisualSearchAnalysisTest.kt`, `.../VisualSearchProtocolTest.kt`
- `experiments/registry/src/test/.../P01RegistryParityTest.kt`
- `core/database/src/androidTest/.../ObserverMigrationTest.kt`
- `core/database/src/androidTest/assets/.../1.json`, `2.json`
- `docs/adr/0006-p02-visual-search.md`, `docs/protocols/P02_VISUAL_SEARCH.md`
- this report

Modified:

- `settings.gradle.kts`, `app/build.gradle.kts`, `gradle/libs.versions.toml`
- `app/.../MainActivity.kt`, `app/src/androidTest/.../UiFlowTest.kt`
- `core/model/Model.kt`, `Protocol.kt`; `core/experiment/ExperimentEngine.kt`
- `core/protocol/ProtocolHasher.kt`, `ProtocolValidator.kt`
- `core/database` entities, database, repository, export, build
- `experiments/registry/.../ObserverExperiments.kt`, registry build and tests
- `feature/runner` view model, screen, strings; `feature/home` screen and strings
- `feature/results` view model, screen, strings, build
- `README.md`, `CHANGELOG.md`, `docs/data-dictionary.md`

## Tests executed

Command:

```
./gradlew test :core:database:connectedDebugAndroidTest \
  :app:connectedDebugAndroidTest :app:assembleRelease :app:lintDebug
```

Results:

- Unit tests: 77, 0 failures (73 pure JVM, 4 Android frame tests).
  - New for P02: 15 (generator 6, analysis 6, protocol 3).
  - New for registry integration: 5 parity tests.
- Instrumentation: 11, 0 failures.
  - Room: 6 (5 DAO + 1 migration 1→2).
  - Compose UI: 5 (4 M1 flows + P02 practice, readiness, pause and resume).
- Release build: success. Lint: 0 errors.

## P01 regression comparison

- The registry returns a protocol equal to `StroopProtocol.protocol`; the stored legacy hash
  is unchanged, so saved sessions pass the hash check on resume.
- For seeds 0, 1, 42, −7, `Long.MAX_VALUE` and `Long.MIN_VALUE`, the registry generator
  produces lists equal to the direct Stroop generator.
- A full 140-trial engine run through the registry produced the same `StroopMetrics` as the
  direct analysis (data-class equality).
- The M1 completion UI test still passes through the new registry path.
- Migration test: a v1 session and response survive the 1→2 upgrade; the new payload reads
  as an empty string.

## P02 device session (emulator, API 36)

A full 132-trial session was run through the UI. The driver read the screen and answered
present/absent.

| Item | Screen | Independent calculation from the database |
|---|---|---|
| Main / saved | 120 / 132 | 120 / 132 |
| Accuracy | 100.0% | 120 / 120 |
| Median RT present | 497 ms | 496.95 ms |
| Median RT absent | 501 ms | 500.66 ms |
| Slope present | 0.7 ms/item | 0.7146 |
| Slope absent | 0.7 ms/item | 0.6500 |
| Cell medians (n) | 496(20), 494(19), 505(20), 493(20), 501(19), 501(20) | 496.07, 494.27, 504.64, 492.74, 501.49, 500.54 |
| Exclusions | 1 too fast, 1 too slow | same two rows |

The stimulus payload is stored for every main response and decodes to the shown array.
CSV export: BOM present, 133 lines, `stimulus_payload` is the last column and every row
carries a layout. Persian RTL and English LTR results screens were both checked on the
device.

## P02 scoring and scientific references

See `docs/protocols/P02_VISUAL_SEARCH.md`. References: Treisman & Gelade (1980); Treisman &
Souther (1985); Wolfe (1994). Accuracy uses Wilson 95%; slopes use OLS on per-set-size
medians with a fixed-seed bootstrap interval; cells need 10 valid responses.

Software tests show the code behaves as specified. They do not validate the task, the
Persian instructions or the slope as a measure of attention.

## Limitations

- Runner and results still contain per-experiment branches. A new stimulus type needs
  another branch or a small renderer registry.
- P02 is feature search only; no conjunction search, no target-distractor swaps.
- Slope stability needs many more trials than one session.
- No reaction-time hardware validation; no participant validation.
- GitHub Actions has still not run remotely.
- The results header can sit close to the status bar; not changed in this stage.

## Git

- `791c3a7` M1 stabilization
- `f79ba24` M2 stage 1 protocol infrastructure
- `940b5cf` M2 stage 2 registry integration and P02
- Working tree: clean before this report; this report is committed separately.
