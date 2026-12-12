# OBSERVER — Phase 0: Audit and Plan

Status: DRAFT — waiting for approval before any implementation code (M1).
Date: 2026-12-12.

Source of truth: `OBSERVER_Super_Prompt_FA_EN.pdf` (v1.0). The specification is not weakened here.

---

## 1. Environment audit

| Item | Result |
|---|---|
| OS | Windows, Git Bash (MSYS) |
| JDK | 17.0.12 (Temurin-compatible, matches spec) |
| Gradle wrapper | 9.4.1 (cached locally) |
| Android SDK | `C:\sdk`, platforms up to 36, build-tools 30.0.3 / 34.0.0 / 36.0.0 |
| Emulator | SDK emulator + system images installed (not started) |
| Current project | Android Studio template, single `:app` module, XML Views, Kotlin |
| Package | `com.example.observer` (must become `com.observer`) |
| Kotlin plugin | Not applied; AGP 9 has built-in Kotlin |

### Build status of the untouched template

```
./gradlew :app:assembleDebug
> Could not find aapt2-9.2.1-15009934-windows.jar (com.android.tools.build:aapt2:9.2.1-15009934).
BUILD FAILED
```

Cause: the template pins AGP 9.2.1, whose `aapt2` artifact does not resolve here. Two independent reasons were found:

1. `dl.google.com` (Google Maven) does not serve artifacts from this network. Every path returns HTTP 404, including `master-index.xml`.
2. Network mirrors are reachable: Maven Central (HTTP 200), `plugins.gradle.org` (200), `jitpack.io` (200), and `repo.huaweicloud.com/repository/maven` (200, hosts both Maven Central and Google Maven artifacts).

Verification of the mirror:

```
repo.huaweicloud.com/.../aapt2/8.7.3-12006047/aapt2-...-windows.jar -> 200
repo.huaweicloud.com/.../androidx/compose/material3/1.3.1/...        -> 200
repo.huaweicloud.com/.../androidx/room/room-runtime/2.6.1/...        -> 200
```

Consequence: a mirror repository must be added to `settings.gradle.kts`. Without it, no AndroidX, Compose, Room, or Hilt dependency can be downloaded, so the app cannot be built at all.

### Versions available on the mirror (checked, not guessed)

- Android Gradle Plugin: stable up to 9.5.3 (template has 9.2.1)
- Kotlin: up to 2.5.0
- Compose BOM: 2026.12.00
- Room: 2.8.5
- Hilt: 2.61

---

## 2. Repository and module plan

Dependency rule (from spec §6.1): `app -> feature -> core`, `experiments -> core`, `features` see experiments only through the registry. `core:experiment` and `core:measurement` are pure JVM Kotlin, no Compose.

### M1 (first vertical slice) — modules created

```
:app
:core:common          result/error types, dispatchers, locale helpers
:core:model           identifiers, entities, value objects, protocol models
:core:experiment      engine contracts, state machine, seeded trial generation (pure JVM)
:core:measurement     statistics, metrics registry, bootstrap, Wilson CI (pure JVM)
:core:timing          Choreographer frame timing, refresh-rate probe (Android)
:core:database        Room, DAOs, migrations, repositories
:core:datastore       preferences and consent state
:core:designsystem    theme, tokens, typography, shared components
:core:testing         fakes, fixtures, test rules
:feature:onboarding   onboarding, consent
:feature:home         home and domain listing
:feature:runner       generic runner UI (protocol-agnostic)
:feature:results      results and session detail
:feature:history      history list
:feature:settings     settings, privacy, about
:experiments:stroop   P01 protocol, generator, scoring, golden data
```

### M2–M5 — modules added later

```
:core:protocol-registry   JSON protocol loading + schema validation
:experiments:visualsearch :experiments:signal :experiments:change :experiments:capture
:experiments:reasoning    :experiments:decision    :experiments:memory
:feature:profile
```

---

## 3. Milestone plan with acceptance tests

Each milestone is runnable, tested, and demonstrable. No milestone starts before the previous one is green.

### M1 — Production-grade P01 Stroop (v0.1)

Scope:
- Generic experiment contracts: `ExperimentDefinition`, `ExperimentEngine`, `TrialGenerator`, `MeasurementCalculator`, `ProtocolRegistry`.
- Stroop: 4 colors, congruent/incongruent, 12 practice + 8 readiness + 120 main (60/60), seeded, max 3 consecutive same-condition trials, no repeated tuple.
- Frame-accurate timing: `presentedAtNanos` from `Choreographer.postFrameCallback`, `respondedAtNanos` from `MotionEvent.eventTime`, dropped-frame counting, refresh-rate capture.
- Submission pipeline in the mandated order; no advance before persistence succeeds; blocking retry on failure.
- Crash recovery: heartbeat, INTERRUPTED marking, resume.
- Results: accuracy, median RT per condition, Stroop delta, 95% bootstrap CI, Wilson CI, exclusions table, data-quality flags, limitations.
- History + session detail (trial table with exclusion reasons).
- CSV (UTF-8 BOM) and JSON export through FileProvider.
- Persian-first RTL UI, English secondary; Vazirmatn bundled.
- Tests: engine contract, property (balance, seed reproducibility), golden metrics, Room, ViewModel, Compose flow, screenshot.

Acceptance tests:
1. New user completes a Stroop session in under 12 minutes (manual + Compose test of the full flow with a fake clock).
2. Practice and readiness enforced; practice excluded from analysis (assert on computed metrics).
3. Killing the app mid-session preserves all prior responses and offers resume (process-death test with persisted session, status INTERRUPTED).
4. Results show accuracy, median RT, Stroop delta, 95% CI, n, and limitations (Compose assertion on all six elements).
5. CSV export opens in Excel with correct Persian text (file content test: BOM + header + rows; manual Excel check).
6. Unit + Room + Compose tests pass.

### M2 — Generic engine + perception suite (v0.2)
P02 Visual Search, P03 Signal Detection, P04 Change Detection, P05 Attentional Capture on the same engine; protocol registry rejects invalid JSON at startup; dossiers + golden metric tests for each.

### M3 — Reasoning suite (v0.3)
R01–R05 with normative answers, sources, scoring tests, Bayesian/calibration checks against reference calculations.

### M4 — Decision suite (v0.4)
D01–D05 with choice-model tests on synthetic data; k-recovery test for delay discounting; expected-value equivalence test for framing pairs.

### M5 — Memory suite (v0.5)
M01–M05, stimulus lists, scoring tests, 24 h delayed recall scheduling with WorkManager, out-of-window flagging.

### M6 — Profile and longitudinal analysis (v0.8)
Independent indicators, n and CI always visible, trend only at n >= 5, reliable change index. No composite score anywhere.

### M7 — Validation program (v0.9)
20 protocol dossiers, pilot tooling, reliability analysis, claims ladder enforced in copy. No fabricated evidence.

### M8 — Release (v1.0)
Performance budgets, accessibility audit, privacy policy, CI/CD, signed AAB, staged rollout and rollback plan.

---

## 4. Risk register

| # | Risk | Impact | Mitigation |
|---|---|---|---|
| R1 | Google Maven blocked on this network | Build impossible | Mirror repository in `settings.gradle.kts` (proposed), documented in ADR |
| R2 | AGP 9.2.1 in template cannot resolve aapt2 | Baseline red | Upgrade to stable AGP 9.5.3 + Gradle 9.4.1 (or SDK `aapt2` override) |
| R3 | Timing accuracy lower than theory on real devices | Invalid RT claims | Frame-callback timing, dropped-frame flags, `docs/timing-validation.md`, no device-specific claims |
| R4 | Persian stimuli not validated | Construct validity | Persian word lists flagged L2-only; dossier states "requires validation" |
| R5 | Scope: 20 experiments is very large | Late delivery | Vertical slices per domain; each experiment only "done" after the 12-step checklist |
| R6 | No emulator/device in session | UI and instrumentation tests unverified by me | Report honestly; provide commands for the user to run |
| R7 | Stroke of over-claiming in copy | Ethics breach | Claims ladder in code review; limitations mandatory on results |
| R8 | Screenshot tests (Roborazzi/Paparazzi) need extra deps | CI slowdown | Adopt at M2; M1 uses Compose semantics + manual screenshots |
| R9 | Font licensing | Legal | Vazirmatn is SIL OFL; keep license file in `app/src/main/res/font/` docs |

---

## 5. Verification commands

```bash
# environment
java -version
./gradlew --version

# every milestone
./gradlew :app:assembleDebug
./gradlew testDebugUnitTest
./gradlew detekt ktlintCheck
./gradlew :app:assembleRelease

# M1 UI and data
./gradlew :core:database:connectedDebugAndroidTest
./gradlew :app:connectedDebugAndroidTest
```

Note: `connectedDebugAndroidTest` needs a running emulator or device. If none is available in the session, I will report it as not run and give the exact command.

---

## 6. Decisions needed before M1

1. Add `https://repo.huaweicloud.com/repository/maven/` as a repository mirror (required by the network constraint).
2. Upgrade AGP 9.2.1 -> 9.5.3, keep Gradle 9.4.1, add Kotlin 2.5.0.
3. Change package `com.example.observer` -> `com.observer`, `minSdk` 26, and use compileSdk/targetSdk 36 instead of 35 (SDK 36 is the only modern platform installed; Play requires 35+). This is a documented deviation from §5.1.
4. Start M1 immediately after approval.
