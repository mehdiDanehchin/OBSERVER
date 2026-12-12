# M1 stabilization report

Date: 2026-12-13 · App version 0.1.1 · Protocol P01 v1.0.0

All results below come from commands and device sessions executed on this machine.
Nothing here is estimated.

## Environment

- Windows, Git Bash, JDK 17.0.12, Gradle 9.4.1, AGP 9.2.1, Kotlin 2.3.0.
- Emulator `Test_emu`, Android 16 (API 36), 1080×2400, 420 dpi, 60 Hz.

## Changes in this milestone

| Area | Change |
|---|---|
| Frame timing | `FrameSampler` counts display frames per trial; `droppedFrames` is now measured |
| Language | Persistent selector (Persian default, English optional) in Settings |
| Locale metadata | Sessions record the app language (`fa-IR`/`en`), not the system locale |
| Results text | RT and percentage values use bidi isolation; units keep their order in RTL |
| History | Session status labels moved to string resources (English works) |
| Results | Limitation-card title moved to string resources |
| Theme | Status and navigation bar icons follow light/dark theme |
| Tests | Four Compose UI tests covering seven flows |
| CI | GitHub Actions workflow for unit tests, debug build and lint |

## Results screen verification

A full 140-trial session was run through the UI on the emulator. The app answered by
detecting the ink colour from screenshots. Then the database was read with the device
`sqlite3` binary and the metrics were recomputed in Python, independently of the app code.

| Indicator | Screen | Independent calculation |
|---|---|---|
| Main-block trials | 120 | 120 main rows |
| Saved responses | 140 | 140 rows |
| Incorrect (excluded) | 0 | 0 |
| Too fast (<150 ms) | 0 | 0 |
| Too slow (>3000 ms) | 0 | 0 |
| Practice trials | 12 | 12 |
| Accuracy | 100.0% | 120 / 120 |
| Accuracy 95% CI | 96.9% to 100.0% | Wilson 0.96898 to 1.0 |
| Median RT congruent | 448 ms | 448.4105 ms |
| Median RT incongruent | 450 ms | 450.0063 ms |
| Stroop delta | 2 ms | 1.5958 ms |
| Delta 95% CI | -2 ms to 6 ms | bootstrap (seed 12345) |
| MAD congruent | 6 ms | 6.1921 ms |
| MAD incongruent | 5 ms | 5.2903 ms |
| n per condition | 60 / 60 | 60 / 60 |

A second session in Persian showed 451 ms and 448 ms. It also confirmed that the unit stays
after the number in RTL (`451 ms`, not `ms 451`).

## Export verification

CSV, from the emulator file after the share sheet opened:

- UTF-8 BOM present (`EF BB BF`), 18,529 bytes, 141 lines (header + 140 trials).
- 15 columns in the documented order; values matched the database rows.
- `dropped_frames` was `1` on the first practice trial and `0` elsewhere in that session.

JSON, from the emulator file:

- Parses as valid JSON with 13 top-level keys, including protocol hash, scoring version,
  random seed, device block and 140 response objects.
- Response objects contain all 14 documented fields.

Both exports opened the Android Sharesheet. No external app was used to receive the file.

## Dropped frames investigation

Cause: the engine always wrote `droppedFrames = 0`, and `ExperimentEngine.setDroppedFrames`
was never called. The field had no source.

Fix: after the presentation frame is recorded, the runner starts a `FrameSampler` for the
session refresh rate. The sampler reposts a `Choreographer.FrameCallback` each frame. At the
answer it stops and returns `expected - observed` frames, clamped at zero. The value is
passed to the engine before the response is persisted.

Evidence: the first emulator session recorded `droppedFrames = 1` on one trial (a 29.7 s
practice trial while the driver script was not yet running). A second full session recorded
0 on all 140 trials. So the instrument works and reports real jank; a smooth emulator run
can legitimately be zero. It is a diagnostic, not a validity rule.

## Automated tests

- Unit tests: 26, 0 failures (`./gradlew test`). Includes 4 frame-drop arithmetic tests.
- Compose UI tests: 4, 0 failures on the emulator (`:app:connectedDebugAndroidTest`):
  1. consent → home → experiment instructions,
  2. practice → readiness (20 trials) → running → pause → resume,
  3. session recovery after the activity is closed,
  4. completion of 140 trials → results screen.
- Room instrumentation tests: 5, passed earlier on the same emulator.
- Debug and release builds succeed. Android Lint reports 0 errors, 7 warnings.

## Visual checks (screenshots taken on the emulator)

- Dark theme: home, runner, results, settings, history. Light theme: home, settings,
  history, results. Status bar icons are readable in both.
- Persian RTL: home, runner (pause at left, badge at right), results, settings.
- English LTR: same screens; layout direction and alignment change correctly.
- Language switch: Settings → English recreated the activity in English; force-stop and
  relaunch kept English. Persian switch was exercised the same way.
- 200% font scale: home screen text reflows and scrolls; bottom buttons stay usable.
  Runner and results were not re-checked at 200%.

## CI

`.github/workflows/ci.yml` runs unit tests, `:app:assembleDebug` and `:app:lintDebug` on
JDK 17. The YAML parses. The same three Gradle commands pass locally. The workflow has not
run on GitHub, so a green GitHub run is not claimed.

## Remaining limitations

- No photodiode or high-speed-camera timing validation. Timing accuracy is unverified.
- UI tests cover seven flows but not themes, language, font scale or export.
- No screenshot tests; no coverage measurement.
- Error messages raised by `RunnerViewModel` and `ResultsViewModel` are still Persian
  strings, so an English user sees Persian text on failure.
- The Stroop stimuli stay Persian in the English interface by design; the protocol
  language does not follow the UI language.
- `droppedFrames` can be zero on smooth devices; it cannot prove measurement quality.
- Sessions recorded before 0.1.1 have `locale = en-US` from the system, not the app
  language.
