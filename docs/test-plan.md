# Test plan (M1)

## Current automated tests (JVM)

| Area | File | Covers |
|---|---|---|
| Statistics | `core/measurement/.../StatisticsTest.kt` | median, MAD, Wilson, seeded bootstrap, SD |
| Engine | `core/experiment/.../ExperimentEngineTest.kt` | state machine, RT, duplicate rejection, two-phase advance, pause/resume, restore, invalid sequence |
| Generator | `experiments/stroop/.../StroopGeneratorTest.kt` | counts, balance, seed reproducibility, run limit, stimulus rules |
| Scoring | `experiments/stroop/.../StroopAnalysisTest.kt` | exclusions, delta, CI, insufficient data, empty input |
| P02 protocol | `experiments/visualsearch/.../VisualSearchProtocolTest.kt` | protocol validation, counts, hash/parity |
| P02 generator | `experiments/visualsearch/.../VisualSearchGeneratorTest.kt` | counts, balance, seed reproducibility, run limits, layouts |
| P02 scoring | `experiments/visualsearch/.../VisualSearchAnalysisTest.kt` | denominators, exclusions, slopes, gates |
| P03 protocol | `experiments/signaldetection/.../SignalDetectionProtocolTest.kt` | protocol validation, counts, hash |
| P03 generator | `experiments/signaldetection/.../SignalDetectionGeneratorTest.kt` | counts, balance, layout, seed reproducibility |
| P03 scoring | `experiments/signaldetection/.../SignalDetectionAnalysisTest.kt` | SDT rates, log-linear correction, d′/c, gates |
| P04 protocol | `experiments/changedetection/.../ChangeDetectionProtocolTest.kt` | protocol validation, counts, timing parameters, K threshold, hash |
| P04 generator | `experiments/changedetection/.../ChangeDetectionGeneratorTest.kt` | counts, balance, run limits, seed reproducibility, layouts |
| P04 payload | `experiments/changedetection/.../ChangeDetectionPayloadTest.kt` | v1/v2 round trip, palette, validation reason codes |
| P04 scoring | `experiments/changedetection/.../ChangeDetectionAnalysisTest.kt` | exclusions, accuracy/RT, SDT, K, minimum gates |
| P05 protocol | `experiments/capture/.../CaptureProtocolTest.kt` | validator, hash shape/stability, 13 hashed thresholds, `NO_UPPER_RT_CUTOFF`, geometry derivation and radius formula, PRNG parity, 140-trial digest |
| P05 generator | `experiments/capture/.../CaptureGeneratorTest.kt` | 12/8/120 counts, per-cell balance, marginals, run limits, shape/role rules, Chebyshev separation, seed reproducibility |
| P05 payload | `experiments/capture/.../CapturePayloadTest.kt` | v1 round trip, malformed rejection, validation reason codes, encode stability |
| P05 analysis | `experiments/capture/.../CaptureAnalysisTest.kt` | exclusion cascade, gates, 15 flags, nearest-rank quantile, MAD rules, bootstrap determinism, forbidden-metric guard, engine round trip (S-07) |
| P05 golden | `experiments/capture/.../CaptureGoldenTest.kt` | hand-computed cell statistics, PRNG vectors, quantile index table |
| Registry | `experiments/registry/.../P05RegistryTest.kt`, `ProtocolGoldenHashTest.kt` | P05 registration and geometry parity, P01–P04 unchanged, duplicate rejection, P01–P04 golden hashes |
| Runner state | `feature/runner/.../RunnerViewModelGeometryTest.kt` | `ItemGeometrySpec` reaches `RunnerUiState` unchanged and survives `copy()`; `null` stays `null` |
| R01 schema and math | `experiments/baserate/.../BaseRateScenarioTest.kt` | closed-form posterior, boundary rejection, option distinctness, catalogue-wide arithmetic, payload round trip and rejection |
| R01 generator | `experiments/baserate/.../BaseRateGeneratorTest.kt` | 3/2/12 counts, 6/6 families, hash-order selection, max run 2, fixed practice, option-order permutation, engine persistence |
| R01 scoring | `experiments/baserate/.../BaseRateAnalysisTest.kt` | accuracy by family, neglect rate, integration gap, exclusions, too-fast handling, empty input, flags, no ability field |
| R01 registry | `experiments/registry/.../R01RegistryTest.kt` | registration, analysis id, validator, generator wiring, duplicate rejection |
| R02 mathematics | `experiments/bayes/.../BayesMathTest.kt` | single-step and sequential posteriors, log-odds vs product form, increasing/decreasing/mixed paths, extreme priors, zero likelihoods, impossible sequences, invalid inputs, percent rounding |
| R02 scenarios | `experiments/bayes/.../BayesScenarioTest.kt` | unique catalogue, family direction rules, derived posterior path, per-step evidence visibility, payload round trip and malformed rejection, generated explanations |
| R02 generator | `experiments/bayes/.../BayesGeneratorTest.kt` | 4/2/12 counts, 4/4/4 family steps, fixed practice and readiness, hash selection, two-step scenario blocks, no future evidence, run limit, engine persistence |
| R02 scoring | `experiments/bayes/.../BayesAnalysisTest.kt` | zero error for a perfect path, exact MAE, final error over complete scenarios, initial deviation, directional accuracy, fixed estimates, exclusions, catalogue mismatch, six-decimal 37.5% boundary, incomplete/empty input, flags |
| R02 registry | `experiments/registry/.../R02RegistryTest.kt` | registration, analysis id, validator, generator wiring, duplicate rejection, P01–P05/R01 identity preserved |
| R03 protocol | `experiments/confirmationbias/.../ConfirmationProtocolTest.kt` | identity, block counts, 11 hashed parameters, scoring policy, declared hash and validator, dossier completeness |
| R03 scenarios | `experiments/confirmationbias/.../ConfirmationScenarioTest.kt` | catalogue balance (2 confirming/2 disconfirming, 1 strong/1 weak each), neutral wording, trial phase rules, payload round trip and malformed rejection |
| R03 generator | `experiments/confirmationbias/.../ConfirmationGeneratorTest.kt` | 6/6/24 counts, fixed practice and readiness, hash selection, six-phase scenario blocks, engine persistence |
| R03 analysis | `experiments/confirmationbias/.../ConfirmationAnalysisTest.kt` | selection counts/rates/difference/share, first choice, order patterns, evaluation by strength and direction, confidence change and consistency, exclusions, nine flags, empty/practice-only input, excluded-scenario isolation |
| R03 registry | `experiments/registry/.../R03RegistryTest.kt` | registration, analysis id, validator, generator wiring, duplicate rejection, P01–P05/R01/R02 identity preserved |
| Localisation | `feature/runner/.../ResourceParityTest.kt` | FA/EN key parity, non-blank values, format-argument parity across runner, home and results |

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
