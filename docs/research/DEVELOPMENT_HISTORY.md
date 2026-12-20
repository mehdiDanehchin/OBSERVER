# OBSERVER — Development History

Status date: 2026-12-20

> [!NOTE]
> This history is reconstructed from Git history, protocols, implementation reports and verified
> source files in this repository. Historical test counts are historical; current test results are
> reported in [`docs/development/BUILD_AND_TEST.md`](../development/BUILD_AND_TEST.md).

## 8.1 Initial architecture

OBSERVER began as a Persian-first Android research application with a multi-module architecture:

- Pure Kotlin/JVM `:core:model`, `:core:protocol`, `:core:experiment` and `:core:measurement`.
- Android `:core:database` (Room), `:core:datastore`, `:core:timing` and `:core:designsystem`.
- Experiment modules under `:experiments:*`, registered through `:experiments:registry`.
- Feature modules for onboarding, home, runner, results, history and settings.
- A manually wired application graph in `:app` instead of a DI framework, chosen for the small M1
  graph and testability.

The M1 vertical slice delivered P01 Stroop with a generic experiment state machine, two-phase
persist-before-advance submission, Room schema v1, recovery/resume, CSV/JSON export and the initial
onboarding/home/runner/results/history/settings UI. Later milestones added protocol validation and
canonical hashing, the experiment registry, schema v2 (`stimulusPayload`), additional experiment
modules, and a UI redesign.

## 8.2 Experiment development

- **P01 Stroop (1.0.0):** four ink colours, congruent/incongruent trials, 12 practice/8 readiness/
  120 main, condition-run limit, seeded generation, median RT/delta/MAD, Wilson and bootstrap
  intervals. Several M1 stabilization fixes followed (frame-drop sampling, language selector,
  RTL/bidi units, recovery, theme icons).
- **P02 visual search (1.0.0):** feature search with a red-circle target and green distractors;
  set sizes 6/12/18; 120 main; accuracy, median RT, cell medians and set-size slopes. The protocol
  is explicitly feature-only; the governing roadmap's feature+conjunction design was not
  implemented (`AUD-C01`).
- **P03 signal detection (1.0.0):** fixed 12-circle array, red target on present trials, d′/c with
  log-linear correction and bootstrap intervals. The governing Gabor/noise, two-difficulty, masked
  design was not implemented (`AUD-C01`).
- **P04 change detection (1.1.0):** set sizes 4/6/8; 12 practice/8 readiness/120 main; colour-only
  change; accuracy, median RT, d′/c and Cowan's K. Stage 4D corrected timing execution, payload v2
  and inconsistent-payload handling. Critical contrast (`AUD-C02`) and readiness (`AUD-C03`)
  findings remain open.
- **P05 attentional capture (1.0.0):** 2×2 target × distractor design with 30 trials per cell,
  120 main; shape-defined diamond target; capture costs in RT, accuracy and variability. Stage 5A
  recorded the protocol and 22-item decision register; Stage 5B implemented the module and UI.
- **R01 base rate (1.0.0):** conflicting/aligned families, numeric percentage options, base-rate
  neglect and integration-gap metrics.
- **R02 Bayesian updating (1.0.0):** sequential posterior estimates, MAE/final/directional metrics
  and family summaries.
- **R03 confirmation bias (1.0.0):** evidence selection/evaluation/confidence revision with
  four-option/budget-two scenarios.

## 8.3 Experimental engineering

Verified engineering work common to the experiments:

- **Trial generation:** seeded deterministic generation from a stored seed; balanced condition
  counts; run limits; exact cell counts; reproducible layouts.
- **Stimulus presentation:** experiment-specific Compose runner screens; P04 uses protocol-supplied
  fixation/encoding/retention timings; P05 uses fixed background/geometry parameters.
- **Response capture:** pointer-down timestamps in the `uptimeMillis` monotonic clock domain; first
  valid response per trial; response buttons gated on engine presentation state (AUD-M02 partial
  remediation).
- **Reaction-time handling:** negative elapsed estimates become invalid with null RT; RT windows
  per protocol; exclusions counted.
- **Scoring:** per-experiment pure-Kotlin analysis modules with JVM tests, golden hashes and
  conservative limitation copy.
- **Persistence:** Room append-only responses, unique `(sessionId, trialIndex)`, transactional
  response+heartbeat, persist-before-advance, retry dialog on write failure.
- **History and export:** session history, per-session delete, CSV with UTF-8 BOM and JSON export
  through `FileProvider`.
- **Recovery:** stale `RUNNING` sessions become `INTERRUPTED`; resume replays stored responses and
  continues at the next unsaved trial.

## 8.4 P03 signal detection

P03 was added after the protocol/registry infrastructure. The implementation report recorded 98 JVM
tests (including 18 new P03 tests), 6 instrumentation tests, 0 lint errors and a successful release
build at that time. It documented an emulator session with 60 signal-present/60 signal-absent main
trials; reaction times in that synthetic-input harness were marked invalid (a harness artifact), not
an app defect. The task is implemented as a red-circle detection experiment and differs from the
governing Gabor/noise specification; that scientific conflict is unresolved (`AUD-C01`).

## 8.5 P04 change detection

- Stage 4A recorded the design (set sizes 4/6/8, 12/8/120, timings, colour-only change, payload).
- Stage 4B implemented the module and runner path.
- Stage 4D (`a712192`) corrected the timing execution (fixation 500 ms → sample 250 ms → retention
  1000 ms → test), introduced payload v2 with palette, added `kMinimumValidPerCell=10` to the
  protocol hash, and introduced inconsistent-payload exclusions (ADR 0010).
- P04 has 32 module JVM tests in 4 test classes; the P04 module test run passed 32/32 in the
  2026-12-20 verification.
- The scientific-integrity audit later identified critical contrast/background (`AUD-C02`) and
  readiness/feedback (`AUD-C03`) findings. These are scientific/protocol issues, not evidence that
  the engineering test suite is green for validation.

## 8.6 P05 attentional capture

- Stage 5A produced the P05 protocol and a consolidated decision register: 22 items, 21 approved,
  D14 (upper RT cutoff) rejected, 0 proposed.
- The approved register includes a 2×2 design, shape-defined diamond target, fixed dark background,
  no readiness accuracy gate, no feedback in any block, no practice/readiness repeat, and
  bootstrap seeds in hashed parameters (D19 Option C).
- Stage 5B implemented `:experiments:capture`, registry wiring, geometry, runner UI, results and
  tests, and recorded an emulator implementation/verification report.
- The roadmap's 4000 ms display window conflicts with D14's approved no-upper-cutoff; the protocol
  follows D14, but the governing-roadmap reconciliation remains open (`AUD-C01`).

## 8.7 R01, R02 and R03

- **R01:** 12 main items (6 conflicting, 6 aligned), 16-scenario pool, numeric whole-percentage
  options, option-order hashing, accuracy/neglect/integration-gap metrics. The natural-frequency
  format and format-effect metric required by the governing spec are absent.
- **R02:** 6 scenarios × 2 evidence steps, displayed prior, posterior slider in 5-point steps,
  MAE/final error/directional accuracy/prior deviation; stronger payload consistency checks and
  Bayesian math recomputation. The governing 5-round/prior-slider/Brier/log-score/update-ratio
  design is not implemented.
- **R03:** 4 scenarios × 6 phase trials, four options with two selections, selection/evaluation/
  confidence indices; payload consistency checks and scenario-level exclusion. There is no Wason
  selection task; option order is fixed across participants (position/order confound). The v1.1.0
  redesign exists only as an earlier proposal, not an approved protocol.

## 8.8 UI redesign

The UI was reworked toward the Instrument Graphite / Signal Mint direction (verified by redesign
audit screenshots and tokens):

- Layered graphite surfaces with a restrained mint signal accent; dark and light themes.
- Vazirmatn typography and a consistent spacing/radius/component system.
- Persian RTL and English LTR resources with layout-direction switching; persistent language
  selector; bidi-isolated units.
- Hierarchical domain navigation (home → domain → experiment) with empty/future domains handled
  explicitly.
- Reworked results and history screens with limitation cards, data-quality sections and trial
  tables; instrument-style visualizations using dot plots/confidence intervals rather than gauges.
- Font-scale (up to 200%) and small-viewport layouts; accessibility content descriptions.
- Active experimental presentation was kept stable: the redesign did not intentionally change
  stimulus geometry or timing parameters. P04/P05-specific stimulus rendering remains a separate
  scientific-parameter concern.

Screenshots are in [`docs/assets/screenshots/`](../assets/screenshots/).

## 8.9 Testing and quality assurance

- JVM unit tests exist across core, experiment, registry and feature modules; Room migration and
  instrumented UI flow tests exist and require an emulator.
- Historical counts: M1 22 JVM tests; protocol infrastructure added 31 tests; P03 report recorded 98
  JVM tests and 6 instrumentation tests at that milestone.
- Public-release verification on 2026-12-20: `./gradlew test` reported 367 tests in 40 suites,
  0 failures/errors/skips; `:app:assembleDebug` succeeded; `:app:lintDebug` reported 0 errors and
  15 warnings (dependency/version hygiene).
- The app was built, installed and launched on `Test_emu` during the release work; P04 module tests
  passed 32/32. The full instrumented suite was not re-run as part of the final public-release
  verification (emulator/device availability must be confirmed and results reported honestly).
- Passing engineering tests does not establish scientific validity.

## 8.10 Scientific integrity audits

A scientific-integrity audit was conducted on 2026-12-20 because implementation completeness and
test success do not demonstrate that the implemented tasks faithfully measure the intended
constructs. The audit inspected the Super Prompt, roadmap source parts, all protocols, ADRs,
implementation, scoring, UI copy, persistence and tests.

The audit recorded 37 findings (3 critical, 12 major, 13 moderate, 5 minor, 4 informational). It
distinguished software correctness from scientific validity and found:

- Unreconciled protocol/specification conflicts (`AUD-C01`).
- P04 contrast/background invalidity (`AUD-C02`).
- P04 readiness gate/feedback declared but not executed (`AUD-C03`).
- Major issues in timing origin, response-enable race, pause/background semantics, protocol-hash
  coverage, results copy, statistical gates, consent/ethics and documentation status.

A remediation pass corrected safe documentation/copy/UI issues and partially addressed some
engineering findings, while leaving scientific design changes awaiting approval. The three critical
findings remain unresolved. Data-integrity work preserved existing sessions and protocol identities;
no historical experimental data was changed.

## 8.11 Development principles

- **Reproducibility:** deterministic seeded trials; versioned/hashed protocols; stored session seed
  and metadata.
- **Versioned protocols:** protocol, scoring, app and database versions remain separate identities.
- **Data integrity:** append-only responses, unique trial constraints, persist-before-advance, no
  silent reinterpretation of historical sessions.
- **Transparent limitations:** every results screen and protocol states what is not claimed.
- **Scientific accountability:** engineering success does not imply validation; unresolved findings
  are disclosed publicly.
- **Non-destructive development:** preserve user work, historical data and prior commits; no force
  push or history rewrite.
- **Separation of engineering and scientific approval:** safe engineering work can proceed; changes
  to stimuli, protocols, scoring, timing, randomization, schema or historical meaning require an
  approved scientific decision.
