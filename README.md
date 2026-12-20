# OBSERVER

> You do not see reality. You interpret it.

OBSERVER is an offline-first Android application for controlled cognitive experiments. It presents
stimuli, records responses and reaction times, and reports documented session-level indicators with
sample sizes and uncertainty where available. It is a research and engineering project, not an IQ
test, personality test, clinical diagnostic tool or social competition platform.

> [!WARNING]
> **Scientific status: L0 — NOT VALIDATED.** OBSERVER implements paradigms based on published
> research, but this implementation has not been validated. Three critical scientific findings
> remain unresolved: governing-specification conflicts (`AUD-C01`), P04 stimulus contrast and
> theme-dependent background (`AUD-C02`), and the P04 readiness gate/feedback that the protocol
> declares but the app does not execute (`AUD-C03`). Do not use results for individual,
> diagnostic, clinical, educational or employment decisions.

> [!IMPORTANT]
> **Licensing status.** No project license has been selected. The repository is published for
> inspection and review only; no rights are granted beyond those in GitHub's terms. Third-party
> components keep their own licenses (for example the Vazirmatn font under SIL OFL). See
> [License and citation](#license-and-citation).

> [!NOTE]
> This is an early-stage public source release (`v0.1.0`, development version `0.1.0`). It is not a
> signed binary release, a stable product, or a validated psychometric instrument.

## Current development status

- **8 implemented experiments** across **3 cognitive domains**:
  - **Perception (4):** P01 Stroop, P02 visual search, P03 signal detection, P05 attentional
    capture.
  - **Reasoning (3):** R01 base rate, R02 Bayesian updating, R03 confirmation-biased evidence
    selection.
  - **Memory (1):** P04 visual working memory change detection.
- **Planned / not implemented:** R04 correlation vs causation, R05 deductive reasoning,
  D01–D05 decision-making experiments, M01–M05 memory experiments, profile/trends, signed release,
  device timing validation, expert review, and a usability pilot.
- **Domain note:** the Decision domain is present in navigation as a future domain; no Decision
  experiment is registered.

> [!IMPORTANT]
> “Implemented” means that a protocol object, deterministic generator, scoring code, tests,
> persistence path and UI entry exist. It does **not** mean that the task is scientifically
> validated or that it conforms to every governing design document.

## Scientific philosophy

OBSERVER separates **implementation correctness** from **scientific validity**:

- **Reproducibility:** protocols are versioned and hashed; trial generation is deterministic from a
  stored session seed.
- **Persistence-first execution:** a response is written before the session advances; duplicate
  trial indices are rejected.
- **Evidence-based interpretation:** results are reported as descriptive session indicators, not
  as diagnoses, traits or ability scores.
- **Transparent limitations:** every results view carries limitations, and this repository discloses
  unresolved scientific findings rather than hiding them.
- **No unsupported claims:** engineering tests, builds and device runs do not establish
  psychometric validity.
- **Separate version identities:** application, protocol, scoring and database versions are
  distinct and must not silently change the meaning of historical sessions.

## Scientific validation status

The latest independent scientific-integrity review reported **evidence level L0**. No stronger
claim is supported.

| Evidence category | Current status |
|---|---|
| Software engineering verification | Implemented; JVM tests, debug build, lint and some device/emulator checks exist. This is not scientific validation. |
| Protocol conformity | Partial: several implemented protocols differ from the governing Super Prompt/roadmap designs (`AUD-C01`). |
| Expert review | Not documented / not completed. |
| Usability or comprehension pilot | Not documented / not completed. |
| Reliability study (test–retest, internal consistency) | Not performed. |
| Preliminary validity study | Not performed. |
| Population validation / norms | Not performed; no norms or percentiles are produced. |
| Independent replication | Not performed. |
| Ethics/IRB approval | No approval evidence found; ethics review is required before research use. |

> [!WARNING]
> One session does not establish a stable trait, ability or diagnosis. Persian instructions,
> scenarios and stimuli have not been participant-validated. Colour-vision deficiency may affect
> performance. Device display, refresh rate and input latency affect reaction times.

## Technology stack

> [!NOTE]
> Verified from the Gradle configuration, source code and CI workflow. Badges describe the current
> build tooling only; they are not certifications, scientific-validation claims or production-
> readiness claims.

**Core application stack**

![Kotlin 2.3.0](https://img.shields.io/badge/Kotlin-2.3.0-7F52FF?logo=kotlin&logoColor=white)
![Android SDK 36](https://img.shields.io/badge/Android-SDK%2036-34A853?logo=android&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-2025.09.00-4285F4?logo=jetpackcompose&logoColor=white)
![Material 3](https://img.shields.io/badge/Material%203-UI-757575?logo=materialdesign&logoColor=white)
![Room 2.8.5](https://img.shields.io/badge/Room-2.8.5-4CAF50)
![SQLite](https://img.shields.io/badge/SQLite-Database-003B57?logo=sqlite&logoColor=white)
![Kotlin Coroutines 1.10.2](https://img.shields.io/badge/Kotlin%20Coroutines-1.10.2-7F52FF?logo=kotlin&logoColor=white)

**Build, testing and CI**

![Gradle 9.4.1](https://img.shields.io/badge/Gradle-9.4.1-02303A?logo=gradle&logoColor=white)
![Kotlin DSL](https://img.shields.io/badge/Kotlin%20DSL-Build-7F52FF)
![KSP 2.3.15](https://img.shields.io/badge/KSP-2.3.15-4285F4)
![JUnit 4.13.2](https://img.shields.io/badge/JUnit-4.13.2-25A162?logo=junit5&logoColor=white)
![AndroidX Test](https://img.shields.io/badge/AndroidX%20Test-1.3.0-3DDC84?logo=android&logoColor=white)
![GitHub Actions](https://img.shields.io/badge/GitHub%20Actions-CI-2088FF?logo=githubactions&logoColor=white)

## Technical architecture

OBSERVER is a multi-module Kotlin/Android project using Jetpack Compose and Room.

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

- **Engine:** a pure Kotlin state machine handles instructions → practice → readiness → main →
  completion, with pause/resume/abort and two-phase submit/persist/advance.

> [!IMPORTANT]
> The `READINESS` engine state is a **workflow stage** — the readiness block of trials — not a
> scientific **Readiness Gate**. The app does not evaluate participant accuracy, repeat practice or
> show readiness feedback. P04 protocol 1.1.0's 60% threshold, practice-repeat logic and feedback
> remain unresolved (`AUD-C03`) and are not implemented.

- **Presentation:** MVVM with immutable `UiState`, `StateFlow` and one-shot navigation/share
  effects. The runner UI never computes scores or writes Room directly.
- **Storage:** Room schema v2 for sessions, trial responses, session events and consent records;
  DataStore for language/theme preferences. `stimulusPayload` stores the trial layout.
- **Timing:** `FrameTimer` captures presentation timestamps from a `Choreographer` frame callback;
  response timestamps use pointer-down `uptimeMillis` in the same monotonic clock domain.
- **Design system:** Jetpack Compose with the Instrument Graphite / Signal Mint visual direction,
  dark/light themes, Persian RTL and English LTR, and font-scale-aware layouts.
- **Export:** user-initiated CSV (UTF-8 BOM) and JSON through Android's `FileProvider`/share flow.

See [`ARCHITECTURE.md`](ARCHITECTURE.md) and [`docs/architecture/OVERVIEW.md`](docs/architecture/OVERVIEW.md)
for details.

## Implemented experiments

| ID | Experiment | Domain | Intended construct | Implementation status | Scientific evidence status |
|---|---|---|---|---|---|
| P01 | Stroop Task | Perception | Interference between automatic word reading and colour naming | Implemented, registered, UI/tests present | L0; not validated; contrast/stimulus-control and statistical-gate limitations |
| P02 | Visual Search (feature search) | Perception | Search efficiency for feature vs conjunction targets (implemented as feature-only) | Implemented, registered, UI/tests present | L0; narrower than governing design (`AUD-C01`) |
| P03 | Signal Detection | Perception | Perceptual sensitivity independent of response bias | Implemented, registered, UI/tests present | L0; red-circle task differs from governing Gabor/noise design (`AUD-C01`) |
| P04 | Visual Working Memory Change Detection | Memory | Visual working-memory storage/fidelity via change detection | Implemented, registered, UI/tests present | L0; unresolved critical contrast (`AUD-C02`) and readiness/feedback (`AUD-C03`) findings |
| P05 | Attentional Capture | Perception | Cost of an irrelevant salient colour distractor | Implemented, registered, UI/tests present | L0; approved 2×2 design; roadmap/decision-register window conflict (`AUD-C01`) |
| R01 | Base Rate Task | Reasoning | Use of base rates in probabilistic judgment | Implemented, registered, UI/tests present | L0; natural-frequency format/format-effect metric absent (`AUD-C01`) |
| R02 | Bayesian Updating | Reasoning | Revision of beliefs in response to sequential evidence | Implemented, registered, UI/tests present | L0; different design and missing specified metrics (`AUD-C01`) |
| R03 | Confirmation Bias (Evidence Selection) | Reasoning | Evidence selection, diagnostic evaluation and confidence revision | Implemented, registered, UI/tests present | L0; no Wason component; fixed option order (`AUD-C01`, major design risk) |

Full protocols are in [`docs/protocols/`](docs/protocols/). A catalogue with evidence notes is in
[`docs/scientific-methodology/EXPERIMENT_CATALOG.md`](docs/scientific-methodology/EXPERIMENT_CATALOG.md).

## Screenshots

Selected screenshots of the implemented application (Persian RTL and English LTR, Instrument
Graphite / Signal Mint direction). They are real captures from the UI redesign verification; no
participant data or session contents are shown.

| Home (Persian) | Perception domain (English) |
|---|---|
| ![OBSERVER home screen in Persian](docs/assets/screenshots/home-fa.png) | ![Perception domain screen in English](docs/assets/screenshots/perception-en.png) |

| Instructions (English) | Settings (Persian) |
|---|---|
| ![Experiment instructions screen in English](docs/assets/screenshots/runner-instructions-en.png) | ![Settings screen in Persian](docs/assets/screenshots/settings-fa.png) |

## Installation and development

> [!NOTE]
> Prerequisites: JDK 17, Android SDK platform 36, and the Gradle wrapper in this repository
> (Gradle 9.4.1). Use Android Studio or the command line; do not commit `local.properties`.

1. Clone the repository and open the project in Android Studio (or use a terminal).
2. Create/point `local.properties` at your Android SDK (`sdk.dir=...`). This file is ignored by Git.
3. Build and test:

```bash
./gradlew test
./gradlew :app:assembleDebug
./gradlew :app:lintDebug
./gradlew :app:connectedDebugAndroidTest   # requires a configured emulator/device
```

- The build resolves a public Google Maven mirror first because `dl.google.com` was unreachable on
  the original development network; see `docs/adr/0004-build-workarounds.md`. On another network
  you may need to adjust repository ordering.
- Instrumented tests require an emulator; they are not part of the default local unit-test task.
- CI runs unit tests, debug assembly and lint on pushes/PRs to `main`.

## Project roadmap

**Implemented:** P01–P05, R01–R03, shared engine/protocol infrastructure, Room persistence,
recovery/resume, results/history/settings screens, export, Persian/English UI, dark/light themes,
UI redesign.

**In progress / next engineering work:** resolve the release/documentation findings; complete
remaining audit remediation; improve CI coverage; keep the app buildable while scientific decisions
are pending.

**Planned experiments:** R04–R05, D01–D05, M01–M05.

**Research-validation work (not started):** expert protocol review, Persian/English content review,
usability pilot, timing validation with hardware reference, reliability studies, preliminary
validity studies, population validation and independent replication. See
[`docs/scientific-methodology/VALIDATION_ROADMAP.md`](docs/scientific-methodology/VALIDATION_ROADMAP.md).

## Contributing

See [`CONTRIBUTING.md`](CONTRIBUTING.md). In short: preserve scientific parameters and historical
data, do not change protocols/scoring/stimuli without an approved decision, add tests for
engineering changes, keep Persian RTL and English LTR parity, and never commit participant data or
secrets.

## Limitations and disclaimers

- **No scientific validation claim:** the project is at L0. “L0” means an implementation based on
  published paradigms, not a validated measure.
- **Unresolved critical findings:** `AUD-C01`, `AUD-C02`, `AUD-C03` remain open. See
  [`SCIENTIFIC_STATUS.md`](SCIENTIFIC_STATUS.md) and
  [`docs/scientific-methodology/SCIENTIFIC_STATUS.md`](docs/scientific-methodology/SCIENTIFIC_STATUS.md).
- **Timing:** presentation timestamps come from frame callbacks, not photodiode/high-speed-camera
  validation; device and input latency are not quantified.
- **Protocol identity:** hashes do not bind all stimulus/scenario content; changing such content
  without a version bump can preserve the protocol hash.
- **Consent/ethics:** consent is local with version and timestamp; full consent text, withdrawal,
  optional research-data donation and age gate are not implemented; no ethics approval is claimed.
- **No diagnosis:** nothing here is a medical, psychological, IQ, personality or employment
  assessment.

## Security and privacy

- [`SECURITY.md`](SECURITY.md) — vulnerability reporting and data-handling rules.
- [`PRIVACY.md`](PRIVACY.md) — local storage, export behaviour and research-use requirements.
- The Android manifest declares no `INTERNET` permission; the app contains no analytics or
  advertising SDK and has `allowBackup=false`.

## License and citation

> [!WARNING]
> No license has been selected for this project. Do not assume MIT, Apache-2.0, GPL or any other
> license. The repository is provided for inspection and review only; no rights are granted beyond
> those in GitHub's terms. The bundled Vazirmatn font is under SIL OFL
> (`docs/licenses/vazirmatn-OFL.txt`) and remains under its own license.

No publication, DOI or formal citation has been established. If you reference this repository,
cite the repository URL and the exact commit; do not describe it as a validated instrument.
