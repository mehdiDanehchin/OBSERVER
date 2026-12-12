# Test plan (M1)

## Current automated tests (JVM)

| Area | File | Covers |
|---|---|---|
| Statistics | `core/measurement/.../StatisticsTest.kt` | median, MAD, Wilson, seeded bootstrap, SD |
| Engine | `core/experiment/.../ExperimentEngineTest.kt` | state machine, RT, duplicate rejection, two-phase advance, pause/resume, restore, invalid sequence |
| Generator | `experiments/stroop/.../StroopGeneratorTest.kt` | counts, balance, seed reproducibility, run limit, stimulus rules |
| Scoring | `experiments/stroop/.../StroopAnalysisTest.kt` | exclusions, delta, CI, insufficient data, empty input |

Run:

```bash
./gradlew test
```

## Instrumented tests (need a device or emulator)

`core/database/src/androidTest/.../ObserverDaoTest.kt`:

- duplicate `(sessionId, trialIndex)` rejected
- response insert and heartbeat in one transaction
- cascade delete
- stale `RUNNING` → `INTERRUPTED`
- session row round trip

Run:

```bash
./gradlew :core:database:connectedDebugAndroidTest
```

## Not yet covered

- `RunnerViewModel` unit test with a fake repository and fake frame timer.
- Compose UI test of the full lifecycle (instructions → completion).
- Screenshot tests (Roborazzi/Paparazzi) for dark/light, RTL/LTR, 100%/200% font scale.
- End-to-end export test on a device.
- Timing validation with a photodiode (planned: `docs/timing-validation.md`).

## Manual acceptance checklist (M1)

1. Complete a session; practice and readiness are enforced.
2. Main block shows no correctness feedback.
3. Kill the app mid-session, reopen: home offers resume; saved trials are intact.
4. Results show n, accuracy, medians, delta, CI, exclusions and limitations.
5. Export CSV opens in Excel with Persian text intact.
6. Rotate the device and change font scale: layout remains usable.
