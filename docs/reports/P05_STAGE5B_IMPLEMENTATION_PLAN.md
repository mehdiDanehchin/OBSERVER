# P05 Stage 5B — Implementation plan (revision 6)

> Implementation status (2026-12-17): **U1–U9 delivered and verified.** This document remains
> the approved plan and the gate definition (§11); the executed record, test counts and device
> evidence are in `docs/reports/P05_STAGE5B_IMPLEMENTATION_REPORT.md` §10.

Status: **plan only; no source code changed.** Revision 6 resolves audit blocker **B-1**: the
P01–P04 golden-hash guard **S-06** moves from `:core:protocol` to `:experiments:registry` as a
dedicated `ProtocolGoldenHashTest.kt` (Option B), raising the inventory to **35 paths — 13 new +
22 modified**. The geometry architecture is unchanged: **D-1 approved as B3, state-routed
`ItemGeometrySpec`** — the three geometry values stay in the hashed `DesignSpec.parameters`,
`CaptureProtocol` derives an immutable `:core:model` specification at registration,
`RegisteredExperiment` carries it, `RunnerUiState` delivers it, and `ItemGeometry.radiusDp`
performs the only calculation. D-2 and D-3 remain obviated, D-4 remains included conditionally,
and **U0 is restated as a measurement-only unit that captures five values and creates no file**.
**No approved decision, threshold, seed, protocol requirement or scoring rule changes.** Phase C
still requires explicit approval of this document.

Baseline: `be75b159b1e32f0fcd3a4f32e5d8a98f295a1ff6` (`master`,
`docs(p05): finalize stage 5a design decisions`). This revision touches three documentation
files: this plan, `docs/reports/P05_B1_GOLDEN_HASH_OWNERSHIP_DECISION.md` (approval record) and
`docs/reports/P05_STAGE5B_IMPLEMENTATION_REPORT.md` (new #11, created at U0).

### Revision 6 changes — B-1 approved (Option B)

| # | Change | Where |
|---|---|---|
| 1 | **B-1 approved: Option B.** S-06 moves to `:experiments:registry`; new `ProtocolGoldenHashTest.kt`, four JUnit methods, five literals | §2.1 #13, §3 U5, §10.2, §10.6, §13.12 |
| 2 | Inventory re-measured: 13 new + 22 modified = **35** paths | §2, §11 criterion 19 |
| 3 | U0 restated as **measurement-only**: five values, no file created; the test is written afterwards with the captured literals | §3 U0, §10.2 S-06, §10.6 |
| 4 | P01 legacy hash and canonical digest are **separate assertions**; P02–P04 pin their declared (= canonical) hash | §10.2 S-06, §10.6 |
| 5 | Golden literals may change only with a protocol version bump, a hash update, a migration note and approval (register rule 6), stated in the class KDoc | §10.6, §13.12 |
| 6 | **Supersession:** revision 6 supersedes revision 5's 34-path total, its `:core:protocol` S-06 row and the D-1 record's 34-path figure | banner, §2, §13.12 |
| 7 | P-30's `§14 table, §15.6` cell was in the wrong column; repaired | §10.1 |
| 8 | Consistency checker re-run against revision 6 | §18 |
| 9 | Test-suite baseline corrected from the stale 127 to the measured 131 (135 with S-06) | §11 criterion 10 |

### Revision 5 changes — D-1 approved

| # | Change | Where |
|---|---|---|
| 1 | **D-1 approved: B3, state-routed.** `CaptureProtocol.itemGeometry(protocol)` → `RegisteredExperiment.itemGeometry` → `RunnerUiState.itemGeometry` → `ItemGeometry.radiusDp` | §2, §4, §10, §15.4, §15.6 |
| 2 | **D-2 obviated:** no `DesignSpec.parameterDouble`; `core/model/Protocol.kt` stays untouched | §2.3, §15.6 |
| 3 | **D-3 obviated:** no `resolveItemRadiusDp` on the protocol; the one calculator lives in `:core:model` | §2.1, §15.4 |
| 4 | **D-4 included:** `RunnerViewModelGeometryTest` adds a `:feature:runner` JVM test source set | §2.1 #12, §10.5 |
| 5 | Inventory re-measured: 12 new + 22 modified = **34** paths | §2, §11 criterion 19 |
| 6 | Test matrix re-measured: **58** tests (39 P + 7 S + 4 I + 8 U); P-30/P-37 retargeted, S-03 extended, U-08 added | §10, §11 |
| 7 | Consistency checker re-run against revision 5 | §18 |

### Revision 4 corrections

| # | Correction | Where |
|---|---|---|
| 1 | Consistency-checker count reconciled: one measured figure, no conflicting history | §18 |
| 2 | P-33 scope narrowed: `CaptureProtocol` may assign the sentinel; only `CaptureAnalysis` is forbidden from reading it | §13.1, §10.1, §11 |
| 3 | P-36 completed: all three supported confidence levels, unsupported-level rejection, exact-probability guard, existing R fixtures | §17.3, §17.5, §10.1 |

### Revision 3 summary — decisions integrated

| Item | Final decision | Where specified |
|---|---|---|
| OPEN-1 | `NO_UPPER_RT_CUTOFF = Double.MAX_VALUE`, never applied as a threshold | §13.1 |
| OPEN-2 | 13 threshold parameters in `DesignSpec.parameters` (12 from §9.2 + 1 adopted) | §13.2, §14 |
| OPEN-2a | `madRatioMinDenominatorMs = 5` adopted, hashed, boundary-tested | §13.3, §14.1 row 13 |
| OPEN-3 | Shorter **screen** side: `clamp(0.032 · shorterSideDp, 12, 24)` | §13.4, §15 |
| OPEN-4 | Instability trigger is **exactly** `MAD == 0.0`; no epsilon | §13.5 |
| OPEN-5 | Marginal comparisons: point estimates + `n`, no CI, no fourth seed | §13.6 |
| OPEN-6 | Private colour codec inside `CaptureLayout`; no shared utility | §13.7 |
| OPEN-7 | Approved as a **separate** documentation-only change; still excluded here | §13.8 |
| OPEN-8 | **Option B — `capture-xorwow-v1`**, in-module, identifier hashed | §13.9, §16 |
| OPEN-9 | **Nearest-rank** `ceil(p·R) − 1`, with exact-probability arithmetic | §13.10, §17 |

Revision 5 superseded the test-matrix and file-inventory rows that the revision-3 summary
carried (57 tests / 31 paths). Revision 6 supersedes revision 5's 34-path total and its
`:core:protocol` S-06 row. The current measured values are **58** tests (§10) and **35** paths
(13 new + 22 modified, §2). The decision rows are unchanged.

**No P05 decision is pending.** D-1 is approved as B3; D-2 and D-3 are obviated; D-4 is
included. §13.11 records the status table. Audit blocker **B-1 is resolved** (Option B, §13.12):
S-06 lives in `:experiments:registry` and the inventory is 35 paths. The remaining gate is
Phase C authorisation of the plan as a whole.

## 0. Authority

Authoritative sources, in descending order:

1. `docs/P05_DECISION_REGISTER.md` — **21 Approved, 1 Rejected (D14), 0 Proposed**;
   D19 approved as Option C; Stage 5B unblocked.
2. `docs/protocols/P05_ATTENTIONAL_CAPTURE.md` — protocol 1.0.0 (proposed), the executed
   procedure, scoring, exclusions, trial flow, architecture requirements (§14), test
   strategy (§16).
3. `docs/adr/0012-p05-attentional-capture.md` — rationale and consequences.
4. `docs/reports/P05_GEOMETRY_RESOLVER_ARCHITECTURE_DECISION.md` — **D-1 approved (B3,
   state-routed)**; §13 is the geometry boundary analysis and §14 the approval record.
5. `docs/reports/M2_STAGE5A_P05_DESIGN.md` — revision record and the documented
   implementation order (§9.3).
6. `docs/reports/P05_D19_BOOTSTRAP_SEED_IMPACT_ASSESSMENT.md` — why the seeds stay in
   `DesignSpec.parameters`.
7. `docs/reports/P05_B1_GOLDEN_HASH_OWNERSHIP_DECISION.md` — **B-1 approved (Option B,
   `:experiments:registry`)**; §1.2 fixes the five-value scope, §2.3 and §5 the ownership, §10
   the post-approval delta that revision 6 applies, and §13 the approval record.

Where the protocol is silent, this plan records the operationalization explicitly and
attributes it (§13, §16, §17) rather than presenting an implementation choice as a protocol
requirement. Where the geometry boundary is concerned, D-1 governs: the experiment layer owns
the values, `:core:model` owns the calculation, and the runner owns neither the parameter names
nor the clamp.

## 1. Implementation architecture

P05 is a new pure-JVM experiment module plus additive model types, wired into the existing
engine / registry / runner / results path. No shared scoring semantics change.

```
                    ┌──────────────────────────────┐
                    │  :experiments:capture        │  pure JVM, no Android
                    │  CaptureProtocol             │  parameters, scoring, hash,
                    │    CapturePrng               │  itemGeometry() accessor (§15),
                    │    (capture-xorwow-v1)       │  PRNG (§16)
                    │  CaptureTrialGenerator       │  deterministic trial list
                    │  CaptureAnalysis             │  exclusions, metrics, bootstrap,
                    │                              │  nearest-rank quantile (§17)
                    └──────────────┬───────────────┘
                                   │
        ┌──────────────────────────┼───────────────────────────┐
        ▼                          ▼                           ▼
┌───────────────┐        ┌──────────────────┐        ┌──────────────────┐
│ :core:model   │        │ :core:experiment │        │ :experiments:    │
│ CaptureShape  │        │ ExperimentEngine │        │ registry         │
│ CaptureRole   │◄───────┤ submit() adds    │        │ P05 registered   │
│ CaptureItem   │        │ capture?.encode()│        │ P05.capture.v1   │
│ CaptureLayout │        └──────────────────┘        │ itemGeometry     │
│ Stimulus.     │                                    │  (§15.6)         │
│  capture      │                                    └──────────────────┘
│ ItemGeometry  │
│  Spec/radiusDp │
└───────┬───────┘
        │
        ├────────────────► :feature:runner  renderer + instructions (no feedback)
        ├────────────────► :feature:results CaptureMetrics branch, null-safe
        └────────────────► :app            nav route runner?experimentId=P05
```

`CapturePrng` lives inside `CaptureProtocol.kt` as an `internal` object. This is deliberate:
it keeps the inventory at 13 new files instead of 14. If the team prefers a separate
source file, the inventory becomes 14 new + 22 modified = 36 paths and nothing else changes.

Design choices, each traceable or explicitly attributed:

| Choice | Source |
|---|---|
| New module `:experiments:capture`, pure Kotlin/JVM, no Android/Compose | §14.1 |
| Payload types live in `:core:model` as additive changes | §14.2 |
| `ExperimentEngine.submit` gains `capture?.encode()` in the payload chain | §14.3, ADR §8 |
| Bootstrap intervals implemented privately in `CaptureAnalysis` | §14.6 |
| Seeds read from `DesignSpec.parameters`, hashed as `parameter.<key>` | D19, §14.1, §14.6 |
| No `ScoringPolicy`, `ProtocolHasher`, `ProtocolValidator`, database or export change | D19, §14.7, §14.8 |
| Renderer draws from the serialised layout, never hardcoded colours | §14.4 |
| Geometry values stay in `DesignSpec.parameters` (3.2 / 12 / 24), hashed | D21, §3.1, §14.1, §15.1 |
| Geometry boundary: experiment derives `ItemGeometrySpec` at registration; registry carries it; state delivers it; `:core:model` calculates | **D-1 approved (B3)**, §15.4, §15.6 |
| No P05 import in the runner; no P05 geometry key name in the runner or `:core:model` | §14.4, D-1 (decision record §13) |
| No `parameterDouble` helper and no protocol-side resolver | D-2 / D-3 obviated, §15.6 |
| All behaviour-affecting thresholds hashed as `parameter.<key>` | §9.2, §14.1 (§14.4) |
| PRNG pinned in-module as `capture-xorwow-v1`, identifier hashed | §6.1, §6.5, §16, OPEN-8 |
| Nearest-rank quantile with exact tail probabilities | §8.2–§8.4, §17, OPEN-9 |

## 2. Exact files and components

**Inventory: 35 paths — 13 new + 22 modified.** Revision 4's baseline was 31 (11 new + 20
modified); revision 5 added `ExperimentRegistry.kt` and `RunnerViewModel.kt` to the modified
list and `RunnerViewModelGeometryTest.kt` to the new list; revision 6 adds
`ProtocolGoldenHashTest.kt` (B-1). Every existing row keeps its earlier number so the
traceability references `#2`, `#6`, `#7`, `#13` in this plan and in the D-1 decision record stay
valid; the four additions are numbered after the existing rows (#10, #11, #12, #13) and the new
table is deliberately not ordered by module. Audit blocker **B-1 is resolved** by the +1 path in
revision 6, so no blocker remains outstanding and no further path is expected. The hyphen
distinguishes the audit blocker (**B-1**) from the geometry-design labels (**B1**, **B2**,
**B3**) used only in the D-1 record; of those three, only **B3** is active.

### 2.1 New files (13)

| # | Path | Contents |
|---|---|---|
| 1 | `experiments/capture/build.gradle.kts` | Kotlin JVM module; `api(:core:model)`, `implementation(:core:experiment, :core:measurement, :core:protocol)`, `testImplementation(libs.junit)` — same shape as `experiments/changedetection/build.gradle.kts` |
| 2 | `experiments/capture/src/main/kotlin/com/observer/experiments/capture/CaptureProtocol.kt` | `EXPERIMENT_ID="P05"`, `PROTOCOL_VERSION="1.0.0"`, `SCORING_VERSION="1.0.0"`, `NO_UPPER_RT_CUTOFF`, cell constants, `Timing`, parameter accessors for all 13 thresholds, **`itemGeometry(protocol)`** plus its three key constants and a private `requireParameterDouble` (§15.6), `CapturePrng` = `capture-xorwow-v1` (§16), `ExperimentProtocol` draft + lazy hash. **No radius resolver.** |
| 3 | `.../capture/CaptureTrialGenerator.kt` | `TrialGenerator`; 12 practice / 8 readiness / 120 main; per-cell balance; three run limits; position sampling with Chebyshev ≥ 2; slot centres from `CaptureProtocol`; one `CapturePrng` instance per session |
| 4 | `.../capture/CaptureAnalysis.kt` | `CaptureMetrics` + `analyze(...)`; exclusion cascade; per-cell summaries; three primary and three secondary costs; marginals (point estimates only); 15 data-quality flags; private bootstrap helpers; `nearestRankQuantile` (§17) |
| 5 | `experiments/capture/src/test/kotlin/.../CaptureProtocolTest.kt` | validation, hash shape/stability, parameter presence, scoring bounds, `NO_UPPER_RT_CUTOFF`, **geometry derivation (P-30) and the radius formula plus spec invariants (P-37)** |
| 6 | `.../CaptureGeneratorTest.kt` | counts, marginals, runs, shape/role rules, separation, seed reproducibility, loud failure |
| 7 | `.../CapturePayloadTest.kt` | encode/decode round trip, every rejection case |
| 8 | `.../CaptureAnalysisTest.kt` | cascade, denominators, gates, flags, threshold boundaries, MAD rules, contradiction handling, empty input, no forbidden metric |
| 9 | `.../CaptureGoldenTest.kt` | fixed seed + hand-computed values; PRNG vectors (§16.6); quantile indices and endpoints (§17.5) |
| 10 | `experiments/registry/src/test/kotlin/.../P05RegistryTest.kt` | P05 registered, analysis id, **`itemGeometry` equals the protocol derivation, `null` for P01–P04**, P01–P04 unchanged, duplicate rejection |
| 11 | `docs/reports/P05_STAGE5B_IMPLEMENTATION_REPORT.md` | per-unit implementation record (created with the first unit) |
| 12 | `feature/runner/src/test/kotlin/com/observer/feature/runner/RunnerViewModelGeometryTest.kt` | revision 5 / D-4: JVM test that the ViewModel carries `ItemGeometrySpec` into `RunnerUiState` and carries `null` for an experiment without geometry. Self-contained fakes for `SessionRepository`, `MonoClock` and `FrameTimer()`; no new production seam, no new dependency (JUnit and `kotlinx-coroutines-test` are already declared in `feature/runner/build.gradle.kts`) |
| 13 | `experiments/registry/src/test/kotlin/com/observer/experiments/registry/ProtocolGoldenHashTest.kt` | revision 6 / B-1: S-06 — four JUnit methods, one per protocol, pinning the **five** literals captured by U0: P01 declared legacy hash, P01 canonical digest `ProtocolHasher.hash(StroopProtocol.protocol)`, and the declared (= canonical) hashes of P02, P03 and P04. Test-only; no production dependency, no Gradle change; class KDoc forbids updating a literal without a protocol version bump, hash update, migration note and approval (§10.6, §13.12) |

### 2.2 Modified files (22)

| # | Path | Change |
|---|---|---|
| 1 | `settings.gradle.kts` | `include(":experiments:capture")` |
| 2 | `core/model/src/main/kotlin/com/observer/core/model/Model.kt` | add `CaptureShape`, `CaptureRole`, `CaptureItem`, `CaptureLayout` (+`encode`/`decode`/`validate`, private colour helpers); add `capture: CaptureLayout? = null` as the **last** field of `Stimulus`; **add `ItemGeometrySpec` and `ItemGeometry.radiusDp`** (§15.6) |
| 3 | `core/experiment/src/main/kotlin/com/observer/core/experiment/ExperimentEngine.kt` | payload chain becomes `search?.encode() ?: changeDetection?.encode() ?: capture?.encode() ?: ""` |
| 4 | `core/experiment/src/test/kotlin/.../ExperimentEngineTest.kt` | new test: a P05 trial submitted through the engine stores a non-empty, decodable, valid payload; a plain stimulus still stores `""` |
| 5 | `experiments/registry/build.gradle.kts` | `implementation(project(":experiments:capture"))` |
| 6 | `experiments/registry/src/main/kotlin/.../ObserverExperiments.kt` | `CAPTURE_ANALYSIS = "P05.capture.v1"` + registered entry |
| 7 | `feature/runner/src/main/kotlin/.../RunnerScreen.kt` | `isCapture` branch, `CaptureInstructionsScreen`, `CaptureStimulusScreen` |
| 8 | `feature/runner/src/main/res/values/strings.xml` | Persian strings for the two new screens |
| 9 | `feature/runner/src/main/res/values-en/strings.xml` | English counterparts |
| 10 | `feature/home/src/main/kotlin/.../HomeScreen.kt` | `onStartCapture` parameter + `QuietButton` |
| 11 | `feature/home/src/main/res/values/strings.xml` | `home_capture_start` |
| 12 | `feature/home/src/main/res/values-en/strings.xml` | `home_capture_start` |
| 13 | `app/src/main/kotlin/com/observer/MainActivity.kt` | wire `onStartCapture = { navigate("runner?experimentId=P05") }` |
| 14 | `feature/results/build.gradle.kts` | `implementation(project(":experiments:capture"))` |
| 15 | `feature/results/src/main/kotlin/.../ResultsViewModel.kt` | `captureMetrics` field + `"P05"` branch |
| 16 | `feature/results/src/main/kotlin/.../ResultsScreen.kt` | null-safe P05 section, primary/secondary labelled |
| 17 | `feature/results/src/main/res/values/strings.xml` | P05 metric/flag labels |
| 18 | `feature/results/src/main/res/values-en/strings.xml` | English counterparts |
| 19 | `docs/data-dictionary.md` | P05 payload v1, condition codes, `stimulus_ink` note, geometry note (§14.7) |
| 20 | `docs/test-plan.md` | P05 rows in the automated-test table |
| 21 | `experiments/registry/src/main/kotlin/.../ExperimentRegistry.kt` | revision 5 / D-1: `RegisteredExperiment` gains `itemGeometry: ItemGeometrySpec? = null` as its last field, plus the KDoc broadening described in §15.6. No other registry logic changes. |
| 22 | `feature/runner/src/main/kotlin/.../RunnerViewModel.kt` | revision 5 / D-1: `RunnerUiState.itemGeometry: ItemGeometrySpec? = null`; a trailing `itemGeometry` constructor parameter; the two `RunnerUiState(...)` constructions (`:134-141`, `:168-179`) pass it. `refresh()` still uses `copy()` and needs no change. |

This plan document, the D-1 and B-1 decision records and the separate OPEN-7 correction are
**not** counted in the 35. The implementation report (§2.1 #11) **is** counted; it is created at
U0 and carries the baseline measurement record.

### 2.3 Files that must remain untouched

| Path | Why |
|---|---|
| `core/protocol/ProtocolHasher.kt` | D19 Option C; thresholds and `prngAlgorithm` ride the existing `parameter.<key>` lines |
| `core/protocol/ProtocolValidator.kt` | existing checks cover P05 |
| `core/model/Protocol.kt` | `ScoringPolicy` unchanged — no seed, threshold, PRNG **or geometry** field. **D-2 is obviated:** no `parameterDouble` helper is added; `CaptureProtocol` parses its own values privately. |
| `core/measurement/Statistics.kt` | P05 bootstraps and quantiles are private (§14.6, §17); changing shared defaults would move P01–P04 intervals |
| `core/database/**` | no schema migration (§14.7) |
| `core/database/RoomExportService.kt` | `stimulus_payload` already exported; stable column order |
| `experiments/stroop/**`, `experiments/visualsearch/**`, `experiments/signaldetection/**`, `experiments/changedetection/**` | P01–P04 unchanged (including P02's Canvas-relative renderer) |
| `app/build.gradle.kts` | capture reaches the APK through `:experiments:registry` |
| `app/src/main/res/**`, manifest | no new permission, asset or permission change (§14.8) |

`feature/runner/RunnerViewModel.kt` **is no longer on this list**: D-1 approves the state
field, so the file moves to modified #22. Its existing `fixationMs`/`encodingMs`/`retentionMs`
reads are unchanged.

## 3. Dependency order

No decision gates remain; the order below is executable as approved.

| Unit | Scope | Depends on | Verification |
|---|---|---|---|
| **U0** | **Measurement only** — pre-Phase C. Print the four shipped P01–P04 protocol identities and the P01 canonical digest, and record the **five** values. Creates no file, changes no tracked file, applies no normalisation. Must happen **before** any edit; the literals are pasted into S-06 afterwards. | — | recorded values + `git status` unchanged + `git diff` empty |
| **U1** | `core:model`: `CaptureShape`, `CaptureRole`, `CaptureItem`, `CaptureLayout`, `Stimulus.capture`, private colour helpers | U0 | `:core:model:test`, payload tests |
| **U2** | `:experiments:capture`: `CaptureProtocol` (13 parameters, `itemGeometry(protocol)` accessor, `CapturePrng`) + `CaptureTrialGenerator` | U1 | protocol/generator/PRNG tests (P-01…P-16, P-30, P-34, P-35, P-37) |
| **U3** | `:experiments:capture`: `CaptureAnalysis` (cascade, flags, bootstrap, quantile) | U2 | analysis + golden tests (P-17…P-29, P-31…P-33, P-36, P-38, P-39) |
| **U4** | `core:experiment`: payload chain + regression test | U1 | `:core:experiment:test` (S-01, S-02, S-07) |
| **U5** | `:experiments:registry`: register P05, add `RegisteredExperiment.itemGeometry`, pass the derived spec, parity test (S-03, S-04, S-05). S-06 (`ProtocolGoldenHashTest`) already exists from the pre-Phase-C audit and must stay green. | U2, U3 | `:experiments:registry:test` (S-03…S-06) |
| **U6** | `:feature:runner`: `RunnerUiState.itemGeometry` + constructor param, instructions + stimulus screen (`state.itemGeometry`), geometry test, strings | U1, U2, U5 | `:feature:runner:assembleDebug`, `:feature:runner:testDebugUnitTest` |
| **U7** | `:feature:home` + `:app`: entry, route, `itemGeometry` pass-through + strings | U5, U6 | `:app:assembleDebug` |
| **U8** | `:feature:results`: metrics branch + rendering + strings | U3, U5 | `:feature:results:assembleDebug`, `:app:assembleDebug` |
| **U9** | Docs: data dictionary, test plan, implementation report; full gate (§11) | U1–U8 | full gate |

The order follows `M2_STAGE5A_P05_DESIGN.md` §9.3, with U0 added so P01–P04 hash drift is
detectable from the first unit.

**Phase C boundary.** U0 and S-06 are the only units that execute *before* Phase C. They are
measurement-and-test work on the shipped P01–P04 identities: U0 captures the five values, S-06
pins them so the very first production edit is already guarded. Everything from U1 onward is
Phase C and is not authorized by this plan. Delivering S-06 first also means the guard is in
place before any file it protects can move — the failure mode B1-R1 exists to prevent.

## 4. Data flow: experiment execution to analysis output

```
CaptureProtocol.protocol (hash computed once, lazy)
CaptureProtocol.itemGeometry(protocol)  → ItemGeometrySpec(3.2, 12.0, 24.0)   (§15.6)
        │                    (derived from the same hashed parameters, once)
        ▼
RegisteredExperiment(protocol, generator, analysisId, itemGeometry)          (§15.6)
        │
        ▼
CaptureTrialGenerator.generate(protocol, sessionSeed)      ← §6.1, CapturePrng §16
        │  140 TrialSpec: 12 practice, 8 readiness, 120 main
        │  slot centres = CaptureProtocol.slotCenterFractions()   (§15)
        │  each Stimulus.capture = CaptureLayout(items, flags, colours)
        ▼
ExperimentEngine(protocol, trials, clock, sessionId)
        │  start → INSTRUCTIONS → beginPractice → PRACTICE
        │  present(frameNanos)  ← Choreographer frame after the array is drawn
        ▼
RunnerScreen / CaptureStimulusScreen
        │  1. fixation cross, fixationMs from design.parameters   (§3.4)
        │  2. config = LocalConfiguration.current; shorterSideDp = min(w, h)   (§15.2)
        │     radius = ItemGeometry.radiusDp(state.itemGeometry, shorterSideDp)  (§15.6)
        │     .dp.toPx()                                           ← the only calculation
        │  3. array drawn from CaptureLayout on background #0B0F14
        │  4. onStimulusDrawn() → FrameTimer.awaitFrameNanos() → engine.present()
        │  5. Present / Absent pointer-down: down.uptimeMillis * 1_000_000
        ▼
ExperimentEngine.submit(answer, respondedAtNanos)
        │  reactionTimeMs = (respondedAt - presentedAt) / 1e6   (same clock base)
        │  stimulusPayload = capture.encode()                   (§14.3)
        ▼
TrialResponse  →  repository.appendResponse  →  trial_responses.stimulusPayload
        │                                        (free-form TEXT, no migration)
        ▼
CaptureAnalysis.analyze(responses, protocol, sessionHash)
        │  decode → validate → cross-check condition → classify (one class per trial)
        │  per-cell accuracy / median RT / MAD with gates
        │  three primary costs + three secondary costs + marginals (point estimates)
        │  15 data-quality flags                                (§14)
        │  each bootstrap interval: CapturePrng(seed) → R resamples →
        │                          nearestRankQuantile (§17)
        ▼
CaptureMetrics → ResultsViewModel.captureMetrics → ResultsScreen (null-safe)
```

The renderer and the analysis read the **same** `CaptureLayout`; the renderer and the generator
share **one** geometry definition — the generator uses the protocol's slot centres, the renderer
uses the protocol-derived `ItemGeometrySpec` and the single `ItemGeometry.radiusDp` calculator —
so a slot centre or radius cannot drift between the stored payload and the drawn stimulus.

## 5. Bootstrap implementation strategy

All three intervals are percentile bootstraps with independent resampling within a cell
(§8.2, §8.3, §8.4). They are private helpers in `CaptureAnalysis`; `Statistics.kt` is not
modified (§14.6).

| Interval | Resampling unit | Statistic | Resamples | Seed | Gate |
|---|---|---|---|---|---|
| RT capture cost | trials in `R_TP_DP`, `R_TP_DA` | `median(DP) - median(DA)` | `scoring.bootstrapResamples` (1000) | `bootstrapSeedRt` (50505) | `n ≥ 20` both cells |
| Accuracy capture cost | 0/1 correctness in `A_TP_DP`, `A_TP_DA` | `p(DA) - p(DP)` | 1000 | `bootstrapSeedAccuracy` (50506) | `A ≥ 20` both cells |
| Variability capture cost | trials in `R_TP_DP`, `R_TP_DA` | `MAD(DP) - MAD(DA)` | 1000 | `bootstrapSeedVariability` (50507) | `n ≥ 20`, both MADs defined |

Rules the implementation must hold:

1. **Direction is not negotiable.** Helpers are named
   `bootstrapDifferenceOfMedians(minuend, subtrahend, ...)` so the documented sign
   (`TP_DP − TP_DA`, positive = slower with the distractor) cannot be inverted.
   `Statistics.bootstrapMedianDifferenceCi(first, second)` returns
   `median(second) − median(first)`; it is **not** used, precisely to avoid that trap.
2. **Confidence and resample count come from `ScoringPolicy`**, not helper defaults. The
   shared helper's 10,000-resample default is irrelevant because it is not called.
3. **The quantile convention is nearest-rank** (§17, OPEN-9 adopted), not either of the two
   conventions already present in the codebase.
4. **A resample with `MAD == 0.0`** omits the variability interval and labels the point
   estimate descriptive (§8.4, OPEN-4 adopted). No epsilon is applied.
5. **Secondary target-absent intervals** use the same three seeds on the target-absent cells
   (§8.5).
6. **No p-values, no normal-theory tests** (§8.9).
7. **One fresh `CapturePrng` per interval**, seeded with that interval's parameter; streams
   are never shared, so adding an interval cannot shift another's endpoints (§16.5).

## 6. Seed retrieval, PRNG contract and reproducibility

### 6.1 Seeds

| Seed | Parameter key | Value | Consumed by |
|---|---|---|---|
| Trial generation | `experiment_sessions.randomSeed` (existing) | random per session | `CaptureTrialGenerator` → `CapturePrng(seed)` |
| RT bootstrap | `bootstrapSeedRt` | 50505 | primary + secondary RT cost |
| Accuracy bootstrap | `bootstrapSeedAccuracy` | 50506 | primary + secondary accuracy cost |
| Variability bootstrap | `bootstrapSeedVariability` | 50507 | primary + secondary variability cost |

Retrieval follows the `ChangeDetectionProtocol` pattern: a `requireParameter` helper that
**throws** when a key is missing or non-numeric, so a protocol without its seeds cannot
silently fall back to a default (§14.1, D19).

### 6.2 Reproducibility claims, stated precisely

Guaranteed and tested:

- same seed + same `capture-xorwow-v1` → identical trial list (positions, shapes, roles,
  order);
- different seed → different list (asserted on a fixed pair);
- same responses + same protocol → identical `CaptureMetrics`, bit-identical interval
  endpoints;
- changing a seed parameter changes the interval but not the point estimates;
- seeds and the PRNG identifier are part of the protocol hash, so a change to either changes
  protocol identity.

**Not claimed:** identity with `kotlin.random.Random` on any Kotlin version other than the
pinned reference. The in-module generator reproduces the Kotlin 2.3.0 xorwow stream — and
that is true only once P-34's vectors pass against the pinned reference. §16.6 defines how
that is established and what a failure means.

### 6.3 Session resume

Unchanged path: the seed is stored on the session, the trial list is regenerated exactly, and
`RunnerViewModel.restoreSession` still rejects a stored `protocolHash` mismatch.

## 7. Statistical validation strategy

1. **Formula golden test** (§16.4): fixed seed + synthetic responses, hand-computed `Acc_c`,
   `RT_c`, `MAD_c`, the six costs, denominators and exclusion counts. Golden values come
   from §8's formulas, never from a real participant.
2. **Invariant tests**: counts non-negative; the six exclusion counts sum to presented main
   trials; accuracy denominator = presented − `inconsistentPayload`; each reported metric has
   `n` at or above its gate; below-gate metrics are null, never zero.
3. **Direction tests**: deterministic fixtures where the distractor is slower, less accurate
   and more variable; each cost positive. A faster-distractor fixture yields a negative RT
   cost and raises the trade-off flag.
4. **Determinism tests**: two runs produce equal `CaptureMetrics`; endpoints are actual order
   statistics (never interpolated); the interval brackets the point estimate on
   well-behaved fixtures.
5. **Anti-claim tests**: no `dPrime`, `criterion`, `k`, composite, percentile or p-value
   field; a source-level assertion pins that none is computed (§8.9, D07).
6. **Boundary tests**: empty input returns an empty valid result; one response returns null
   metrics with `insufficientData`; the MAD-ratio floor and the MAD-zero rule are tested at
   their exact boundaries (P-38, P-39).
7. **Index-arithmetic tests**: the quantile rank is computed from exact tail probabilities,
   with a regression test that the naive `1 − confidenceLevel` path would fail (§17.4).

The bootstrap is validated as correct and reproducible, not significant: no interval is ever
described as a significance test (§8.2, §8.9).

## 8. Error and missing-data handling

### 8.1 Trial classification

Each main trial is classified **once**, in this exact order (§8.7). This differs from P04's
(`invalid` first), so P04's loop must not be copied.

| Order | Class | Condition | Accuracy denominator | RT analysis |
|---:|---|---|---|---|
| 1 | `inconsistentPayload` | payload decodes but fails `validate()`, **or** its `target`/`distractor` flags contradict the recorded `condition` | excluded | excluded |
| 2 | `missingPayload` | payload empty or undecodable | included | excluded |
| 3 | `invalid` | `validity == INVALID` or `reactionTimeMs == null` | included | excluded |
| 4 | `incorrect` | `isCorrect == false` | included | excluded |
| 5 | `tooFast` | `reactionTimeMs < 200` | included | excluded |
| 6 | `validRt` | correct, valid, `RT ≥ 200`, consistent payload | included | `R_c` |

No `tooSlow` class and no upper bound (D14, §8.7, §9.1). Incorrect + too fast counts
`incorrect`; invalid + incorrect counts `invalid`.

### 8.2 Payload handling

| Situation | Behaviour |
|---|---|
| `decode()` returns null | `missingPayload`; never repaired, never guessed (§14.2) |
| `validate()` returns a reason code | `inconsistentPayload`; the code is retained for diagnostics, does not change scoring |
| payload flags disagree with the recorded condition | `inconsistentPayload` (§14.2, §8.7) |
| payload valid but condition unknown | `inconsistentPayload` (defensive) |

### 8.3 Missing data and degenerate input

- No main responses → all metrics null, `insufficientData = true`, no exception.
- A cell below its gate → that metric null; UI shows "insufficient data" and the relevant
  `n`; never a zero.
- A flag whose denominator is zero, or whose inputs are null, is **absent**, not false (§14).
- `MAD_TP_DA` not strictly above `madRatioMinDenominatorMs` (5 ms) → relative variability not
  reported (§14.1 row 13).
- A resample with `MAD == 0.0` → variability interval omitted (§13.5).
- `P_main < 120` → `incompleteSession` flag; denominators use presented trials.

### 8.4 Runtime and persistence errors

Unchanged: a failed response write blocks the advance and offers a retry
(`RunnerViewModel.persist`); a killed app restores the session and lands on the next unsaved
trial (§15.3). No P05-specific error path is added.

## 9. Backward-compatibility safeguards

| Risk | Safeguard |
|---|---|
| P01–P04 protocol hashes drift | U0 pins **five** values before any edit; S-06 (`ProtocolGoldenHashTest`, `:experiments:registry`) asserts them on every run and names the protocol that moved |
| `Stimulus` gains a field | `capture` is the last field with a `null` default; all existing call sites use ≤ 4 arguments |
| `RegisteredExperiment` gains a field | `itemGeometry` is the last field with a `null` default; the registry tests' 3-argument constructions compile unchanged; P01–P04 entries are `null` |
| `RunnerViewModel` constructor changes | one trailing `itemGeometry` parameter with a `null` default; `MainActivity` is the only production caller; `refresh()` is `copy()`-based and unaffected |
| `ExperimentEngine` payload chain | one added Elvis branch; P04's "plain stimulus stays empty" assertion still runs |
| P01–P04 analysis changes | no file under the four existing experiment modules is touched |
| P02 renderer geometry | P02 keeps its Canvas-relative radius; P05's change is confined to the new renderer (§15.5) |
| P05 geometry boundary | D-1 approved: no `feature/runner` → `:experiments:capture` edge, no P05 geometry key name in the runner, no literal radius in UI code (§15.4, §15.6) |
| Registry validation | P05 must pass `ProtocolValidator`; `minimumCorrectTrialsPerCondition = 20 ≤ 30` |
| `ScoringPolicy` change | none — no seed, threshold or PRNG field |
| `ProtocolHasher` change | none — all new values are ordinary `DesignSpec.parameters` |
| Database schema | none — `stimulusPayload` is already free-form TEXT |
| Export stability | CSV column order untouched |
| P01–P04 bootstrap intervals | `Statistics.kt` untouched; P05 uses private helpers and its own quantile |
| Existing sessions resuming | stored `protocolHash` still compared; mismatch still fails loudly |
| PRNG drift on toolchain upgrade | P05 pins its own generator; a Kotlin upgrade cannot change P05's trial lists (§16) |
| Quantile convention drift | pinned by §17 and P-36's index table, not inherited from shared code |
| Lint gate | new strings in `values/` **and** `values-en/` in every module; baseline is 0 errors |

## 10. Test matrix

**58 planned tests: 39 P + 7 S + 4 I + 8 U.** IDs are unique within this section. Revision 5
added U-08 (D-4) and extended P-30, P-37 and S-03 in place. Revision 6 moves **S-06** from
`:core:protocol` to `:experiments:registry` (B-1, Option B) and records its implementation shape —
four JUnit methods in `ProtocolGoldenHashTest.kt`, one per protocol, five literals in total. No
test ID is added or removed, so the count stays **58**; the executed-method count is reported from
the module's test results, never inferred.

### 10.1 JVM — `:experiments:capture`

| ID | Test | Asserts | Source |
|---|---|---|---|
| P-01 | protocol passes `ProtocolValidator` | no issues | §16.1 |
| P-02 | hash is 64 lowercase hex, stable, changes with a design change | `^[0-9a-f]{64}$`, equality, inequality | §16.1, §14.1 |
| P-03 | 140 trials: 12 / 8 / 120 | block counts | §16.1, §4.2 |
| P-04 | practice 3/cell, readiness 2/cell, main 30/cell | exact counts | §16.1, §4.2 |
| P-05 | main marginals 60/60 and 60/60 | target and distractor marginals | §16.1, §4.1 |
| P-06 | no run > 3 for cell, target state, distractor state | all three limits | §16.1, §4.4 |
| P-07 | every TP trial has exactly one diamond, TA zero | shape/role consistency | §16.1, §5.1 |
| P-08 | every DP trial has exactly one red circle, DA zero | role/colour consistency | §16.1, §5.1 |
| P-09 | target never red, distractor never diamond, no item both | exclusivity | §16.1, §5.1 |
| P-10 | unique positions, all in `[0,1]`, 9 items, slot centres equal `(col+0.5)/6, (row+0.5)/4` | geometry | §16.1, §3.3, §15 |
| P-11 | Chebyshev separation ≥ 2 when both present | separation | §16.1, §3.3, D11 |
| P-12 | seeds `0, 1, 42, -7, Long.MAX_VALUE, Long.MIN_VALUE` reproduce identically | determinism | §16.1, §6.5 |
| P-13 | generator fails loudly when a constraint cannot be met | exception, never a relaxed constraint | §16.1, §6.5 |
| P-14 | payload round trip | size, flags, colours, positions, shapes, roles | §16.2 |
| P-15 | malformed payloads rejected | 12 rejection cases | §16.2 |
| P-16 | `targetPresent=false, distractorPresent=false` payload decodes and validates | all-base trial | §16.2 |
| P-17 | cascade counts sum to presented main trials | arithmetic identity | §16.3 |
| P-18 | accuracy denominator = presented − inconsistent | D17 | §16.3, §8.7 |
| P-19 | accuracy includes missing/invalid/incorrect/too-fast; excludes inconsistent | D17 | §16.3, §8.7 |
| P-20 | per-cell accuracy, median, MAD with gates | gate behaviour | §16.3, §8.8 |
| P-21 | three costs match hand-computed values | golden | §16.3, §16.4 |
| P-22 | bootstrap deterministic, fixed seeds, null when underpowered | determinism, no fabricated interval | §16.3 |
| P-23 | each flag fires at its threshold and not below | 15 flags | §16.3, §9.2 |
| P-24 | condition/payload contradiction → `inconsistentPayload` | cross-check | §16.3, §14.2 |
| P-25 | empty input returns an empty valid result | no crash | §16.3 |
| P-26 | no `d′`, `c`, `K`, composite or p-value is computed | API surface | §16.3, §8.9, D07 |
| P-27 | an RT of 3,600,000 ms stays in `R_c` | D14 behavioural | D14, §8.7, §13.1 |
| P-28 | classification precedence (incorrect+tooFast → incorrect; invalid+incorrect → invalid) | order | §8.7 |
| P-29 | `speedAccuracyTradeoff` raised when signs diverge | flag semantics | §9.2, §10 |
| P-30 | every threshold key is present with the approved value, unit and type; the three geometry keys parse as `Double`; `CaptureProtocol.itemGeometry()` equals `ItemGeometrySpec(3.2, 12.0, 24.0)`; `itemGeometry(modifiedProtocol)` reflects a modified percent, proving the spec is derived rather than a literal | all 13 keys with value, unit and type; `Double` parsing; derived spec equality; mutation reflected | §9.2, §8.4, §14 table, §14.1, §15.6, D-1 |
| P-31 | every threshold respects its exact boundary operator (`>`, `<`, `≥`, interval containment) | boundary semantics | §9.2, §14 |
| P-32 | a flag with a zero denominator or null input is absent, not false | missing-data rule | §9.2, §14 |
| P-33 | `CaptureProtocol` assigns `NO_UPPER_RT_CUTOFF` to the required `ScoringPolicy.reactionTimeMaxMs` field; `CaptureAnalysis` never reads `reactionTimeMaxMs` and contains no `tooSlow` classification or upper-RT exclusion path | D14 structural | D14, §13.1 |
| P-34 | `CapturePrng` matches the pinned Kotlin 2.3.0 reference vectors for all six protocol seeds, and matches `kotlin.random.Random(seed)` on the pinned toolchain | PRNG compatibility | §16.6 |
| P-35 | fixed seed → pinned digest of all 140 trials (conditions, positions, shapes, roles) | end-to-end determinism | §6.1, §16.6 |
| P-36 | quantile coverage: lower and upper nearest-rank indices for `confidenceLevel` 0.90, 0.95 and 0.99 across R = 40, 997, 1000 on a fixture with known sorted values; rejection of at least one unsupported confidence level; the exact-probability guard at 0.95 / R = 1000 (lower index 24, not 25); no interpolation and correct endpoint selection | §17.5 | §8.2–§8.4, §17 |
| P-37 | `ItemGeometry.radiusDp(ItemGeometrySpec(3.2, 12, 24), side)` matches `clamp(0.032·side, 12, 24)` at 300 / 375 / 700 / 800 dp and at both clamp edges (374 / 376, 749 / 750 / 751), with `assertEquals(expected, actual, 1e-9)`; `ItemGeometrySpec` rejects `min > max`, a negative `minDp` and `percent <= 0` | §15.1, §15.6 | D21, §3.1, §15, D-1 |
| P-38 | MAD-ratio floor: denominator below (`4.9`), equal (`5.0`) and above (`5.1`) → ratio absent, absent, present | boundary at 5 ms | §8.4, §14.1 row 13 |
| P-39 | variability interval: `MAD == 0.0` omits it; a small positive MAD (`0.5 ms`) reports it | exact-zero rule | §8.4, §13.5 |

### 10.2 JVM — shared modules

| ID | Module | Test | Source |
|---|---|---|---|
| S-01 | `core:experiment` | a P05 trial submitted through the engine stores a non-empty, decodable, valid payload | §14.3, §16.5 |
| S-02 | `core:experiment` | a stimulus without a layout still stores `""` | §16.5 |
| S-03 | `experiments:registry` | P05 registered, `analysisId == "P05.capture.v1"`, `entry.itemGeometry == CaptureProtocol.itemGeometry(entry.protocol)`, and every P01–P04 entry's `itemGeometry` is `null` | §16.5, §15.6 |
| S-04 | `experiments:registry` | P01–P04 protocols, hashes and analysis ids unchanged | §14.8, §16.5 |
| S-05 | `experiments:registry` | duplicate `P05@1.0.0` rejected | §16.5 |
| S-06 | `experiments:registry` | P01–P04 golden hashes unchanged (the five U0 values). Implemented as `ProtocolGoldenHashTest`: four methods, one per protocol — P01 asserts its **declared legacy** hash and its **canonical digest** as separate assertions (plus `matchesDeclaredHash`); P02–P04 assert their declared hash and `ProtocolHasher.hash(...)`. Scope and literal discipline in §10.6 | D19, §14.8, B-1 §1.2/§5 |
| S-07 | `core:experiment` + `:experiments:capture` | a 1-hour correct RT survives submit → stored → analysed and is counted in `R_c` | D14, §13.1 |

### 10.3 Instrumented / on-device

| ID | Test | Source |
|---|---|---|
| I-01 | Room round trip, unique constraint and cascade delete unchanged | §16.7 |
| I-02 | export contains the payload column and P05 condition codes; payload parses | §16.7 |
| I-03 | real-clock UI flow: pointer events stamped with `SystemClock.uptimeMillis()` | §16.7, ADR 0011 |
| I-04 | safe on-device route: build → manual `adb install -r -t` → `pm list instrumentation` → `am instrument` → full session → `adb exec-out run-as` pull DB + `-wal`/`-shm` + exports → verify 120 main rows, four cell counts, parseable payloads | §16.7 |

`connectedDebugAndroidTest` must not be run before pulling data: it can uninstall the app
(§16.7).

### 10.4 Compose / UI

| ID | Test | Source |
|---|---|---|
| U-01 | instructions → practice → readiness → ready → main → results with a fake clock | §16.6 |
| U-02 | no correctness feedback in any block (no label, checkmark, colour-coded border, toast) | §16.6, D15 |
| U-03 | Present/Absent usable at 100% and 200% font scale, RTL and LTR, ≥ 48 dp | §16.6, §13 |
| U-04 | pause and resume in all blocks | §16.6 |
| U-05 | results show every metric, `n`, CI and limitations; no crash when a metric is null | §16.6, §14.5 |
| U-06 | primary and secondary results visually distinguished | §16.6, D22 |
| U-07 | P05 entry visible on Home and navigates to the runner | §16.6 |

### 10.5 JVM — `:feature:runner`

| ID | Test | Asserts | Source |
|---|---|---|---|
| U-08 | `RunnerViewModel` carries the geometry specification into `RunnerUiState` | a VM constructed with `itemGeometry = spec` exposes that exact `spec` in state; a VM constructed with `null` exposes `null`. No key lookups, no protocol mutation. | §15.6, D-4 |

U-08 is a plain JVM test, not a Compose test. It is the first test source set in
`:feature:runner`; the module already declares `testImplementation(libs.junit)` and
`kotlinx-coroutines-test` (`feature/runner/build.gradle.kts:32-33`), so it needs no Gradle
change and no production seam. Construct it with a fake `SessionRepository` whose
`createSession` returns `Success`, a `MonoClock { 0L }`, a `FrameTimer()` that is never used,
and a synthetic `ExperimentProtocol` (1 practice + 1 readiness + 2 main trials) plus a matching
generator. Two JVM hazards are pinned in the test: `Dispatchers.setMain(StandardTestDispatcher(…))`
is required for `viewModelScope`, and the test must use `runCurrent()` rather than
`advanceUntilIdle()`, because `startHeartbeat()` schedules a 5 s delay loop that never idles.
If the concrete `FrameTimer` cannot be constructed under the JVM test runtime, the test is
dropped and the implementation report records the structural argument instead — no production
change is permitted to rescue it (D-4 is conditional on not expanding architectural scope).

### 10.6 Golden-hash guard — S-06 in `:experiments:registry`

S-06 is the only test that pins a shipped protocol identity to an **external literal**. It lives
in `experiments/registry/src/test/kotlin/com/observer/experiments/registry/ProtocolGoldenHashTest.kt`
(§2.1 #13) because `:experiments:registry` is the lowest module that already sees all four
protocols and `ProtocolHasher` without an inverted test-scope edge (B-1 §2.3, §5). No Gradle path
changes: `junit` and the four experiment modules are existing dependencies.

Five literals are captured by U0 and pasted verbatim; none is derived at test time:

| # | Assertion | Expression |
|---|---|---|
| 1 | P01 stored identity | `StroopProtocol.protocol.protocolHash.value` equals `GOLDEN_P01_LEGACY` |
| 2 | P01 field-drift tripwire | `ProtocolHasher.hash(StroopProtocol.protocol)` equals `GOLDEN_P01_CANONICAL` |
| 3 | P02 identity | `VisualSearchProtocol.protocol.protocolHash.value` and `ProtocolHasher.hash(VisualSearchProtocol.protocol)` both equal `GOLDEN_P02` |
| 4 | P03 identity | `SignalDetectionProtocol.protocol.protocolHash.value` and `ProtocolHasher.hash(SignalDetectionProtocol.protocol)` both equal `GOLDEN_P03` |
| 5 | P04 identity | `ChangeDetectionProtocol.protocol.protocolHash.value` and `ProtocolHasher.hash(ChangeDetectionProtocol.protocol)` both equal `GOLDEN_P04` |

P01 needs two values because its declared hash is a frozen legacy constant built from
`StroopProtocol`'s private `CANONICAL` string, not from its fields: pinning only the declared
value is nearly tautological, while pinning only the canonical digest would not protect the stored
identity (B-1 §1.2, B1-R2). `matchesDeclaredHash(StroopProtocol.protocol)` is asserted true as a
third, weaker check that the shipped pair is self-consistent.

Why an external literal is required at all: `ProtocolValidator` recomputes the declared hash from
the same `protocolDraft` for P02–P04, so a design edit moves both sides together and
`matchesDeclaredHash` still passes (B-1 §1.3). For P01 the validator catches an edit to the
canonical string but not to the fields; assertion 2 closes that gap.

The class KDoc must state, in the code: *do not update these constants to make the test pass; a
change here means a P01–P04 protocol identity changed, which requires a protocol version bump, a
hash update, a migration note and explicit approval* (register rule 6,
`docs/P05_DECISION_REGISTER.md:56-57`). One method per protocol, so a failure names the protocol.
Scope stops at the four shipped identities: the hasher algorithm (`ProtocolHasherTest` owns it),
P05's own hash (P-02), registry wiring (S-04), scoring, database and UI are out of scope.

## 11. Acceptance criteria for Stage 5B

From §16.8, with the evidence each requires:

1. `:experiments:capture:test` passes — report the actual count from
   `experiments/capture/build/test-results/test/*.xml`.
2. `:experiments:registry:test` passes; P01–P04 parity tests pass.
3. `:feature:runner:assembleDebug`, `:feature:runner:testDebugUnitTest` and
   `:feature:results:assembleDebug` pass.
4. `:app:assembleDebug` passes.
5. `:app:lintDebug` has **zero** errors attributable to P05; pre-existing issues reported
   separately with file and rule id.
6. `:app:testDebugUnitTest` passes (currently `NO-SOURCE` in `:app`).
7. A real-device or emulator P05 session completes; payloads parse and metrics are computed.
8. The exported CSV/JSON contains the P05 payload and the four condition codes.
9. No P01–P04 protocol or scoring change — evidenced by the U0 golden hashes and asserted on
   every run by S-06 (`ProtocolGoldenHashTest`, `:experiments:registry`).

Plan gates:

10. Full JVM suite re-run with `--rerun-tasks`, count reported not inferred. Baseline at
    plan time: **127 tests, 0 failures**. Re-measured during the pre-implementation audit at the
    same commit with `./gradlew test --rerun-tasks`: **131 tests, 0 failures** before S-06 and
    **135** after it. The 127 figure under-counted by four; the missing four are exactly
    `:core:timing:testDebugUnitTest` (`FrameDropCalculatorTest`), an Android unit-test variant that
    a JVM-only run omits. Revision 6 records the measured figures; the requirement is unchanged.
11. `git status` at each unit boundary shows only that unit's files.
12. No commit, nothing staged without an explicit request.
13. **D14 proof:** P-33 (structural, scoped to `CaptureAnalysis`) and P-27 + S-07
    (behavioural) pass. `CaptureProtocol` assigning `NO_UPPER_RT_CUTOFF` to
    `ScoringPolicy.reactionTimeMaxMs` is required and is **not** a violation.
14. **Threshold coverage:** all 13 keys present and hashed (P-30, P-31); the ratio floor
    tested at 4.9 / 5.0 / 5.1 ms (P-38).
15. **MAD rule:** P-39 passes — zero MAD omits the interval, 0.5 ms reports it, no epsilon in
    the code.
16. **PRNG pinning:** P-34 and P-35 pass, and `prngAlgorithm=capture-xorwow-v1` is present in
    the hashed parameters. §16.6's compatibility statement is recorded in the implementation
    report.
17. **Quantile pinning:** P-36 passes with the §17.5 index table; the exact-probability
    arithmetic (not `1 − c`) is in the code.
18. **Geometry boundary and pinning:** P-37, P-10 and U-08 pass; P-30 asserts the derived
    spec (including the mutated-protocol case); S-03 asserts the registry entry's spec equals
    `CaptureProtocol.itemGeometry(entry.protocol)`; the P02 deviation is recorded. No
    `resolveItemRadiusDp` exists and no P05 geometry key is read in `:feature:runner`.
19. **Inventory:** final changeset is exactly 13 new + 22 modified = **35** paths, checked
    against §2 with `git status`. Audit blocker **B-1** is resolved by §2.1 #13; no blocker
    remains and no further path is expected.

## 12. Traceability matrix

| Requirement | Source | Where it lands |
|---|---|---|
| 9 items, 6 × 4 grid, slot centres `(col+0.5)/6, (row+0.5)/4` | §3.3, §14.1 `setSize` | `CaptureProtocol.slotCenterFractions` (§15) |
| Item radius 3.2% of the shorter screen side, clamped 12–24 dp | §3.1, D21, §14.1 | `CaptureProtocol.itemGeometry` + `ItemGeometry.radiusDp` (§15.4, §15.6) |
| Geometry reaches the runner without P05 parameter names | §14.4, **D-1 (B3)** | `RegisteredExperiment.itemGeometry` → `RunnerUiState.itemGeometry` (§15.6) |
| P01–P04 shipped identities pinned to external literals | D19, §14.8, **B-1** | `ProtocolGoldenHashTest` (§2.1 #13, §10.6) |
| Base `#3B82F6`, distractor `#E5484D`, background `#0B0F14` | §3.2, D05, D09, §14.1 | parameters + payload + renderer |
| Diamond target, circles otherwise, colour task-irrelevant | §5.1, D01, D10 | generator + `CaptureLayout.validate()` |
| 2 × 2, 30/cell, 120 main, 60/60 marginals | §4.1, §4.2, D02, D03 | `DesignSpec.conditionCounts` |
| 12 practice, 8 readiness, 140 total | §4.2, D03 | `DesignSpec` counts |
| Run limits: 3 / 3 / 3 | §4.4 | `CaptureTrialGenerator`, `maxConsecutiveSameCondition` |
| Chebyshev ≥ 2 | §3.3, §6.3, D11 | generator + `validate()` |
| Present/Absent mapping, fixed order, Present-rate reported | §5.2, D06 | `CaptureStimulusScreen`, `CaptureAnalysis` |
| Fixation 500 ms, array until response, no mask/deadline | §3.4, §15.1 | renderer + `fixationMs` |
| RT from frame callback on `uptimeMillis` base | §3.4, §14.4, ADR 0011 | unchanged `FrameTimer` + `onStimulusDrawn` |
| RT lower bound 200 ms, **no upper cutoff** | §3.4, §8.7, D14 | `CaptureAnalysis` — no `tooSlow`; §13.1 |
| No correctness feedback in any block | §5.3, §7.1, §7.2, §14.4, D15 | both P05 screens |
| No readiness gate, no practice/readiness repeat | §7.2, D04, D16 | nothing implemented; documented |
| Exclusion cascade order and denominators | §8.7, §9.1, D17 | `CaptureAnalysis.classify` |
| `minimumCorrectTrialsPerCondition = 20` per cell | §8.8, D18 | analysis gates |
| `minimumValidPerCell = 20` per cell for RT | §8.8 | analysis gates |
| `cellMedianMinimum = 10` | §8.8 | analysis gates |
| Triple primary outcome, target-present | §8.2–§8.4, D22 | `CaptureMetrics.primary*` |
| Secondary target-absent comparisons | §8.5, D22 | `CaptureMetrics.secondary*` |
| Marginal comparisons: point estimates, no CI | §8.5, D22 | `CaptureMetrics.marginal*` (§13.6) |
| MAD primary, MAD/median secondary | §8.4, D08 | analysis |
| MAD ratio floor of 5 ms | §8.4 (example, adopted) | `parameter.madRatioMinDenominatorMs` (§13.3, §14.1) |
| Unstable-MAD rule = exact zero | §8.4 ("zero or near-zero") | §13.5; no epsilon |
| Response-specific ceiling flags | §9.2, D20 | analysis flags |
| 15 data-quality flags and their thresholds | §9.2 | analysis flags + §14 |
| No d′/c/K/composite/percentile/p-value | §8.9, D07 | absent from `CaptureMetrics` |
| Interpretation warnings on the results screen | §8.10, D13 | `ResultsScreen` |
| Seeds in `DesignSpec.parameters`, hashed | D19, §14.1 | `CaptureProtocol` |
| No `ScoringPolicy`/`ProtocolHasher`/migration change | D19, §14.7, §14.8 | untouched files (§2.3) |
| Deterministic generation, same seed → same list | §6.1, §6.5 | `CapturePrng` (§16) |
| Reproducible bootstrap intervals | §8.2–§8.4, §14.6 | seeds + nearest-rank (§17) |
| Payload v1 format, encode/decode/validate | §14.2 | `CaptureLayout` |
| `ExperimentEngine.submit` adds `capture?.encode()` | §14.3 | `ExperimentEngine` + S-01 |
| New module, ids `P05` / `P05.capture.v1`, domain PERCEPTION | §14.1 | `settings.gradle.kts`, `CaptureProtocol`, registry |
| Results branch null-safe (P04 `detection!!` precedent) | §14.5 | `ResultsViewModel`, `ResultsScreen` |
| Data dictionary updated | §14.7 | `docs/data-dictionary.md` |
| Strings in `values/` and `values-en/` | §12 | four string files |
| Touch targets ≥ 48 dp, RTL/LTR, 200% font scale | §12, §13 | `CaptureStimulusScreen` |

## 13. Decision log — all items resolved

### 13.1 OPEN-1 — `NO_UPPER_RT_CUTOFF` (approved)

`NO_UPPER_RT_CUTOFF: Double = Double.MAX_VALUE` is declared in `CaptureProtocol`, KDoc'd as
"exists solely because `ScoringPolicy` requires a maximum; not a P05 exclusion threshold".

Scope of the rule, stated precisely (revision 4):

- **`CaptureProtocol` may — and must — assign `NO_UPPER_RT_CUTOFF` to
  `ScoringPolicy.reactionTimeMaxMs`.** The shared type requires a maximum and
  `ProtocolValidator` rejects `max <= min` (§13.1 audit table below), so the field cannot be
  left unset. Assigning the sentinel is the only way to satisfy the type while asserting that
  no upper bound is applied.
- **`CaptureAnalysis` must never read `reactionTimeMaxMs`** (or `NO_UPPER_RT_CUTOFF`) and must
  never apply it as an exclusion threshold. The analysis window is `RT ≥ 200 ms` with no upper
  bound.
- **No `tooSlow` classification, upper-bound exclusion class, or upper-bound data-quality flag
  may exist anywhere in P05.** The cascade in §8.1 has six classes and none of them is an
  upper bound.

Behavioural proof: P-27 and S-07. Structural proof: P-33 (scoped as above), plus the
full-tree audit below.

| Site | Role | Applies a cutoff to P05? |
|---|---|---|
| `core/model/.../Protocol.kt:35` | field declaration | n/a |
| `core/protocol/.../ProtocolHasher.kt:46` | canonical `rtMax=` line | no — hashing only |
| `core/protocol/.../ProtocolValidator.kt:153` | requires `max > min` | no — validation only |
| `stroop:66`, `visualsearch:91`, `signaldetection:89`, `changedetection:163` analyses | `rt > max -> tooSlow` | no — P01–P04 only |

`ExperimentEngine` never reads the scoring bounds: `submit` computes
`elapsed = respondedAtNanos - presentedAtNanos`, `valid = elapsed >= 0`,
`reactionTimeMs = if (valid) elapsed / 1_000_000.0 else null`
(`core/experiment/.../ExperimentEngine.kt:155-157`). No shared execution path can apply it.

### 13.2 OPEN-2 — the 13 threshold parameters (approved)

Added to `DesignSpec.parameters`; hashed by the existing `parameter.<key>` mechanism. No
`ProtocolHasher`, `ProtocolValidator` or `ScoringPolicy` change. Full table in §14; coverage
proof in §14.4.

### 13.3 OPEN-2a — `madRatioMinDenominatorMs = 5` (adopted)

`madRatioMinDenominatorMs = 5` is adopted for P05 v1 and added as an explicit
`DesignSpec.parameters` value, hashed through `parameter.<key>`.

Provenance, stated because it matters: the protocol's §8.4 wording is "above a practical
floor (**for example**, 5 ms)". The floor concept is approved; the number 5 was illustrative
and had **not** been independently approved as a constant. This revision adopts that example
value explicitly, on the user's decision. It is recorded as adopted-by-decision, not as a
protocol-derived constant, and the implementation report must repeat that distinction.

Behaviour: the relative variability `MAD_TP_DP / MAD_TP_DA` is displayed only when
`MAD_TP_DA > 5.0` **and** both MADs are defined and `n ≥ 20` per cell. Equal to, or below,
the floor → not reported. Boundary test P-38 covers 4.9 / 5.0 / 5.1 ms.

### 13.4 OPEN-3 — geometry (approved; D-1 boundary integrated)

`radiusDp = clamp(0.032 · shorterScreenSideDp, 12, 24)`; the three values remain hashed
parameters. D-1 is approved as **B3, state-routed**: `CaptureProtocol.itemGeometry(protocol)`
derives an immutable `ItemGeometrySpec` from the same parameters, `RegisteredExperiment`
carries it, `RunnerUiState` delivers it, and `ItemGeometry.radiusDp` in `:core:model` performs
the only calculation. Source API, orientation and multi-window behaviour, the API boundary and
the P02 deviation note are in §15.4–§15.6.

### 13.5 OPEN-4 — instability trigger is exactly `MAD == 0.0` (adopted)

P05 v1 operationalizes the protocol's "zero or near-zero MAD" (§8.4) as **exact zero**:

- the trigger is `MAD == 0.0`, evaluated on the resample statistic with no epsilon, no
  tolerance and no relative threshold;
- a protocol phrase that says "near-zero" is therefore narrower in v1 than in its plain
  reading; this is stated in the implementation report and the data dictionary;
- a future tolerance is a **protocol decision** requiring explicit approval and a version
  bump — not a code tweak.

Why exact zero is numerically sound here: RTs are integral milliseconds (the engine divides
a whole-millisecond difference by `1e6`), so a median is an integer or half-integer, every
deviation is an integer or half-integer, and MAD is an exact multiple of 0.5 ms with no
floating-point residue. A non-zero MAD is therefore at least 0.5 ms, and `MAD == 0.0` is an
exact, unambiguous test. A tolerance in `(0, 0.5]` ms would be behaviourally identical; any
tolerance above 0.5 ms would suppress legitimate intervals. No tolerance is introduced
anyway: the decision is exact zero.

Tests: P-39 covers `MAD == 0.0` (interval omitted) and a small positive `MAD == 0.5 ms`
(interval reported) separately.

### 13.6 OPEN-5 — marginal comparisons (approved)

Point estimates only, with `n`, labelled "secondary / descriptive"; no confidence interval;
no fourth bootstrap seed. No marginal CI field exists in `CaptureMetrics`.

### 13.7 OPEN-6 — colour codec (approved)

Private `argbToHex` / `hexToArgb` inside `CaptureLayout`'s companion. No shared colour
utility, no reuse of `ChangeDetectionPalette`, no P04 refactor. The deliberate duplication is
noted in the implementation report.

### 13.8 OPEN-7 — protocol §2 wording (approved, separate change)

The stale sentence in `docs/protocols/P05_ATTENTIONAL_CAPTURE.md` §2 ("The corrections below
are **proposed**; none is approved", line 153) contradicts the register.

Constraints preserved by this revision:

- it is a **separate** documentation-only change with its **own** commit;
- it must not be bundled with Stage 5B source work;
- it changes only the stale proposed/approved wording and any immediately dependent sentence,
  never a status, count, threshold or decision;
- it is **not** performed here, and that file must never appear in the Stage 5B changeset.

### 13.9 OPEN-8 — `capture-xorwow-v1` (adopted, Option B)

The algorithm is implemented inside the P05 module, not delegated to Kotlin's unspecified
future `Random`. `prngAlgorithm = capture-xorwow-v1` is added to `DesignSpec.parameters` and
is therefore hashed. Full contract in §16. Compatibility is claimed only for the pinned
Kotlin 2.3.0 reference and only once P-34 passes (§16.6).

### 13.10 OPEN-9 — nearest-rank quantile (adopted)

For probability `p` and `R` resample statistics: sort ascending; rank = `ceil(p · R)`;
zero-based index = `ceil(p · R) − 1`; clamp to `[0, R−1]`; tails from `confidenceLevel`;
ties retained; `R < 2` → null; any non-finite statistic → null with a diagnostic, never
silently discarded. Explicitly distinguished from `floor(p · R)` and `floor(p · (R − 1))` in
§17.2, with an exact index table in §17.5.

### 13.11 Status table

| Item | Topic | Status | Blocks Phase C? |
|---|---|---|---|
| OPEN-1 | `reactionTimeMaxMs` sentinel | **Approved** | no |
| OPEN-2 | 13 threshold parameters | **Approved** | no |
| OPEN-2a | `madRatioMinDenominatorMs = 5` | **Approved** | no |
| OPEN-3 | geometry reference | **Approved** | no |
| OPEN-4 | exact `MAD == 0.0` | **Approved** | no |
| OPEN-5 | marginal comparisons | **Approved** | no |
| OPEN-6 | colour codec | **Approved** | no |
| OPEN-7 | protocol §2 wording | **Approved — separate change** | no |
| OPEN-8 | `capture-xorwow-v1` | **Approved** | no |
| OPEN-9 | nearest-rank quantile | **Approved** | no |
| **D-1** | Geometry API boundary (B3, state-routed) | **Approved** | no |
| D-2 | `parameterDouble` helper | **Obviated by D-1** — no action | no |
| D-3 | Protocol-side radius resolver | **Obviated by D-1** — no action | no |
| D-4 | `RunnerViewModel` geometry test | **Included** (conditional on no new production seam) | no |

No P05 technical decision remains open. D-1 is approved; D-2 and D-3 are obviated; D-4 is
included. Audit blocker **B-1 is resolved** — Option B, `:experiments:registry`, +1 path (§13.12)
— so no decision and no blocker is outstanding. One item is still tracked rather than decided: the
U-08 `FrameTimer` contingency recorded in §10.5. Only Phase C authorisation of this plan is
outstanding.

### 13.12 Audit blocker B-1 — resolved (Option B)

| Item | Decision |
|---|---|
| Owner | `:experiments:registry` (test source set) — the lowest module that sees all four protocols and `ProtocolHasher` without an inverted test-scope edge, and already the owner of P01 registry parity |
| File | `experiments/registry/src/test/kotlin/com/observer/experiments/registry/ProtocolGoldenHashTest.kt` (new #13) |
| Shape | four JUnit methods, one per protocol; five literals (P01 declared, P01 canonical, P02, P03, P04) |
| Inventory | +1 new path → **35 = 13 new + 22 modified**; no Gradle change |
| Test ID | S-06 keeps its ID and scope; §10 keeps **58** tests |

Rejected alternatives, recorded so they are not reopened: **A** (`:core:protocol` plus three
`testImplementation` edges) is +2 and inverts the dependency direction; **E** (`:app`) is +2, sits
at the wrong layer and cannot see two of the four protocols; **F** (new test-only module) adds an
architectural seam. **C** (fold the assertions into the planned `P05RegistryTest`) remains the
zero-cost alternative and **D** (a method on `ExperimentRegistryTest`) a valid variant; both were
declined in favour of a dedicated class so that a failure names its owner (B-1 §3–§5).

**Supersession.** Revision 5's 34-path total, its §10.2 `core:protocol` S-06 row and the D-1
record's 34-path figure (geometry decision §13.7, §14) are revision-5 statements about the plan
inventory. Revision 6 supersedes them. The geometry decision itself — B3 state-routed, D-2/D-3
obviated, D-4 included — is unchanged; no B1 or B2 geometry architecture is active anywhere in
this plan.

**Golden-literal discipline.** The five literals are U0 measurements of the shipped identities,
pasted verbatim and never normalised, rounded or regenerated. Changing one is a protocol change: it
requires a version bump, a hash update, a documented migration note and explicit approval (register
rule 6). The class KDoc states this in the code (§10.6), so a future reader meets the rule at the
point of temptation rather than in a report.

## 14. Threshold parameter table

All 13 keys live in `DesignSpec.parameters` and are hashed as `parameter.<key>`
(D19 Option C). `ScoringPolicy` and `ProtocolHasher` are not modified.

Definitions: `P_main` = presented main trials; `A_total` = accuracy denominator =
`P_main − inconsistentPayload`; `C_total` = correct among `A_total`; `R_all` = all correct,
valid, `RT ≥ 200` main RTs; `n(R_all)` = its size. "Not evaluated" means the flag is
**absent**, never false.

### 14.1 All 13 keys

| # | Parameter key | Value | Unit | Associated flag | Formula and denominator | Boundary operator | Missing-data behaviour | Traceability |
|---:|---|---:|---|---|---|---|---|---|
| 1 | `flagMissingPayloadWarnRate` | 0.05 | proportion (0–1) | `missingPayload` | `count(missingPayload) / P_main` | fires when `>` 0.05 | `P_main == 0` → not evaluated | §9.2 "if > 5% of main trials" |
| 2 | `flagInconsistentPayloadWarnRate` | 0.05 | proportion | `inconsistentPayload` | `count(inconsistentPayload) / P_main` | `>` 0.05 | `P_main == 0` → not evaluated | §9.2 "if > 5% of main trials" |
| 3 | `flagHighRtExclusionRate` | 0.20 | proportion | `highRtExclusion` | `(count(invalid) + count(tooFast)) / P_main` | `>` 0.20 | `P_main == 0` → not evaluated | §9.2 "(invalid + tooFast) / P_main > 0.20" |
| 4 | `flagLowAccuracy` | 0.60 | proportion | `lowAccuracy` | `C_total / A_total` | fires when `<` 0.60 | `A_total == 0` → accuracy null → not evaluated | §9.2 "overall accuracy < 0.60" |
| 5 | `flagChanceAccuracyLower` | 0.50 | proportion | `chanceAccuracy` | 95% Wilson interval of `C_total / A_total`; flag when the interval **contains** 0.50 | `lower ≤ 0.50 ≤ upper` | `A_total == 0` → no interval → not evaluated | §9.2 "Wilson interval … includes 0.50" |
| 6 | `flagCeilingAccuracy` | 0.95 | proportion | `ceilingAccuracyTargetPresent`, `ceilingAccuracyTargetAbsent` | per pair: `Acc_TP_DP ≥ 0.95 AND Acc_TP_DA ≥ 0.95`; same for `TA_*`; flags independent | `≥` 0.95 in both cells | either cell accuracy null → that flag not evaluated | §9.2 "accuracy ≥ 0.95 in both …" |
| 7 | `flagResponseBiasMin` | 0.35 | proportion | `responseBias` | `count(PRESENT answers) / A_total` | fires when `<` 0.35 | `A_total == 0` → not evaluated | §9.2 "outside 0.35–0.65" |
| 8 | `flagResponseBiasMax` | 0.65 | proportion | `responseBias` | as row 7 | fires when `>` 0.65 | as row 7 | §9.2 "outside 0.35–0.65" |
| 9 | `flagFastGuessingMedianMs` | 300 | milliseconds | `fastGuessing` (condition A) | `median(R_all) < 300` | `<` 300 | `n(R_all) == 0` → condition A not evaluated | §9.2 "median correct RT < 300 ms" |
| 10 | `flagFastGuessingRate` | 0.20 | proportion | `fastGuessing` (condition B) | `count(r < 300 ms for r in R_all) / n(R_all)` | `>` 0.20 | `n(R_all) == 0` → condition B not evaluated | §9.2 "more than 20% of correct RTs < 300 ms" |
| 11 | `flagDroppedFramesRate` | 0.10 | proportion | `droppedFrames` | `count(droppedFrames > 0) / P_main` | `>` 0.10 | `P_main == 0` → not evaluated | §9.2 "more than 10% of main trials" |
| 12 | `flagSpeedAccuracyDelta` | 0.05 | proportion (accuracy units) | `speedAccuracyTradeoff` | `(accCost > 0.05 AND rtCost < 0) OR (accCost < −0.05 AND rtCost > 0)` | `>` and `<` as written | `accCost` or `rtCost` null → not evaluated | §9.2 "accuracy cost > 0.05 and RT cost < 0, or …" |
| 13 | `madRatioMinDenominatorMs` | 5 | milliseconds | relative-variability display gate (not a data-quality flag) | `MAD_TP_DP / MAD_TP_DA` displayed only when `MAD_TP_DA > 5` and both MADs defined and `n ≥ 20` per cell | `>` 5 | `MAD_TP_DA` null, zero, or at/below floor → ratio not reported | §8.4 "practical floor (**for example**, 5 ms)" — **example value adopted by decision, see §13.3** |

Notes:

- `fastGuessing` fires when condition A **or** condition B holds.
- `highRtExclusion` is an inherited misnomer: it counts `invalid` and `tooFast`, never a slow
  response. The name is kept because §9.2 approves it; the results copy must describe it
  accurately.
- Row 13 is the only row whose number is not fixed verbatim by the protocol. It is flagged
  as adopted-by-decision in both directions: the concept is §8.4's, the value is the user's.

### 14.2 Why every behaviour-changing value is hashed

| Behaviour-changing value | Hashed as | Mechanism |
|---|---|---|
| 13 flag/ratio thresholds | `parameter.flag*`, `parameter.madRatioMinDenominatorMs` | `DesignSpec.parameters` |
| Trial counts (12 / 8 / 120, 30 per cell) | `design.practiceTrialCount`, `readinessTrialCount`, `mainTrialCount`, `condition.<cell>` | `DesignSpec` |
| Max cell run | `design.maxConsecutiveSameCondition` | `DesignSpec` |
| Target/distractor state run limits (3 / 3) | `parameter.targetStateMaxRun`, `distractorStateMaxRun` | `DesignSpec.parameters` |
| Set size, geometry, colours, shape | `parameter.setSize`, `itemRadiusPercent`, `itemRadiusMinDp`, `itemRadiusMaxDp`, `background`, `baseColor`, `distractorColor`, `targetShape` | `DesignSpec.parameters` |
| Separation, fixation | `parameter.positionMinSeparation`, `fixationMs` | `DesignSpec.parameters` |
| Bootstrap seeds and cell-median gate | `parameter.bootstrapSeedRt`, `bootstrapSeedAccuracy`, `bootstrapSeedVariability`, `cellMedianMinimum` | `DesignSpec.parameters` |
| **PRNG algorithm identifier** | `parameter.prngAlgorithm = capture-xorwow-v1` | `DesignSpec.parameters` (§16.5) |
| RT gate, accuracy gate, resamples, confidence | `scoring.minimumValidPerCell`, `minimumCorrectTrialsPerCondition`, `bootstrapResamples`, `confidenceLevel` | `ScoringPolicy` |
| RT lower bound | `scoring.reactionTimeMinMs` | `ScoringPolicy` |

No behaviour-changing value is unhashed. The two values that exist but are **not** rules —
`NO_UPPER_RT_CUTOFF` and `scoring.reactionTimeMaxMs` — are documented as inert in §13.1:
`CaptureProtocol` assigns the sentinel because the field is mandatory, and P-33 keeps
`reactionTimeMaxMs` out of `CaptureAnalysis`. Nothing in P05 depends on a value absent from
the canonical text.

### 14.3 Thresholds already hashed elsewhere (no new key)

| Behaviour | Value | Hashed as | Source |
|---|---|---|---|
| RT gate for capture costs | 20 | `scoring.minimumValidPerCell` | §8.8 |
| Accuracy gate | 20 | `scoring.minimumCorrectTrialsPerCondition` (per cell, D18) | §8.8, D18 |
| Cell median/MAD gate | 10 | `parameter.cellMedianMinimum` | §8.8 |
| `incompleteSession` threshold | 120 | `design.mainTrialCount` | §9.2 |
| RT lower bound | 200 ms | `scoring.reactionTimeMinMs` | §8.7, D14 |
| Wilson confidence | 0.95 | `scoring.confidenceLevel` | §8.3 |
| Bootstrap resamples | 1000 | `scoring.bootstrapResamples` | §8.2 |

## 15. Geometry resolution

### 15.1 Formula

```
radiusDp = clamp((itemRadiusPercent / 100.0) * shorterScreenSideDp,
                 itemRadiusMinDp,
                 itemRadiusMaxDp)
```

With the approved P05 values this is `clamp(0.032 · shorterSideDp, 12.0, 24.0)`. `0.032`, `12`,
`24` are the hashed parameters `itemRadiusPercent`, `itemRadiusMinDp`, `itemRadiusMaxDp`, read
from `DesignSpec.parameters` — not hardcoded (D21, §3.1, §14.1). The expression is evaluated
once, in `ItemGeometry.radiusDp`, in the order written above; the order is documented for
reproducibility but is not ulp-pinned, because the algebraically equivalent order differs by at
most `7.1e-15` dp and P-37 asserts a `1e-9` tolerance. No default values exist: a missing
parameter fails at registration rather than silently becoming `0 dp`.

### 15.2 Source of the dimensions

- `androidx.compose.ui.platform.LocalConfiguration.current` → `screenWidthDp`,
  `screenHeightDp`; `shorterScreenSideDp = min(screenWidthDp, screenHeightDp).toFloat()`.
- Available on every supported version (minSdk 26). From API 24 `Configuration.screenWidthDp`
  describes the **app window**, which is the region the participant sees and the region
  Compose lays out.
- One API, one value. The screen passes the `Double` side length and `state.itemGeometry` to
  `ItemGeometry.radiusDp`, which is pure JVM and has no Android type. No display metrics, no
  `WindowManager` query, no density heuristics.

### 15.3 Orientation, resize and multi-window

| Situation | Behaviour |
|---|---|
| Rotation mid-trial | Activity recreated (no `configChanges` override); runner restores the session, re-enters `READY`, re-presents the trial from a fresh fixation; the partial presentation is discarded and cannot enter `R_c`. Geometry re-resolves; the payload is unchanged because it stores fractions. |
| Rotation between trials | Subsequent trials use the new radius; stored fractions stay valid. |
| Split-screen / freeform | Configuration describes the app window, so the radius follows the visible region; the 12 dp clamp is the approved lower bound. |
| Fold / resize | Same as rotation. |
| Session audit | `DeviceProfile.screenWidthPx/screenHeightPx` is captured once at session start, so a mid-session resize is **not** recorded per trial. Documented limitation; fixing it would change the payload or the session schema, which §14.7 forbids. The implementation report and data dictionary must state it. |

### 15.4 One definition, three consumers

| Consumer | Uses | Never does |
|---|---|---|
| `CaptureProtocol` | owns the three hashed values; `itemGeometry(protocol)` → `ItemGeometrySpec` | compute dp, px or a radius |
| `CaptureTrialGenerator` | `CaptureProtocol.slotCenterFractions(columns, rows)` | compute a radius or read geometry values |
| `CaptureStimulusScreen` | `state.itemGeometry` + `LocalConfiguration` → `ItemGeometry.radiusDp(spec, shorterSideDp)` → `.dp.toPx()` | invent slot positions, read size/colour literals, or clamp independently |

The three consumers read one source. The protocol derives the spec from the same immutable
`parameters` map that the hash covers; the generator uses the protocol's slot centres; the
renderer receives the derived spec as a value and calls the single calculator. Hash, stored
fractions and drawn radius therefore cannot diverge. P-10 pins the slot formula; P-30 pins the
derivation; S-03 pins entry-to-protocol agreement; P-37 pins the arithmetic; U-08 pins the
state wiring.

### 15.5 Deviation from P02

P02 renders `radius = size.minDimension * 0.032f` on the Canvas with no dp clamp. P05 uses
the window's shorter side and the 12–24 dp clamp, as approved (D21, §3.1). P02 is not
modified. P05's rendered radius is therefore not byte-comparable to P02's at the same screen
size; the implementation report must say so.

### 15.6 Approved API boundary (D-1, B3 state-routed)

Signatures only; no implementation is authorized by this plan.

```kotlin
// :core:model — Model.kt (modified #2)
data class ItemGeometrySpec(
    val percentOfShorterSide: Double,
    val minDp: Double,
    val maxDp: Double,
)
// init requires: percentOfShorterSide > 0.0, 0.0 <= minDp <= maxDp

object ItemGeometry {
    fun radiusDp(geometry: ItemGeometrySpec, shorterSideDp: Double): Double
}
```

```kotlin
// :experiments:capture — CaptureProtocol.kt (new #2)
object CaptureProtocol {
    const val KEY_ITEM_RADIUS_PERCENT: String = "itemRadiusPercent"
    const val KEY_ITEM_RADIUS_MIN_DP: String = "itemRadiusMinDp"
    const val KEY_ITEM_RADIUS_MAX_DP: String = "itemRadiusMaxDp"

    fun itemGeometry(protocol: ExperimentProtocol? = null): ItemGeometrySpec

    private fun requireParameterDouble(protocol: ExperimentProtocol, key: String): Double
}
```

```kotlin
// :experiments:registry — ExperimentRegistry.kt (modified #21)
data class RegisteredExperiment(
    val protocol: ExperimentProtocol,
    val generator: TrialGenerator,
    val analysisId: String,
    /** Immutable presentation geometry derived by the experiment; null when it declares none. */
    val itemGeometry: ItemGeometrySpec? = null,
)
```

```kotlin
// :feature:runner — RunnerViewModel.kt (modified #22)
data class RunnerUiState(
    /* existing fields unchanged */
    val itemGeometry: ItemGeometrySpec? = null,
)

class RunnerViewModel(
    /* existing parameters unchanged */
    private val itemGeometry: ItemGeometrySpec? = null,
)
```

```kotlin
// :app — MainActivity.kt (modified #13)
val experiment = experiments.require(experimentId)          // hoisted out of the factory
RunnerViewModel(…, itemGeometry = experiment.itemGeometry)
```

`ObserverExperiments` (modified #6) builds the P05 entry from one hoisted protocol value:
`val protocol = CaptureProtocol.protocol`, then
`RegisteredExperiment(protocol = protocol, generator = …, analysisId = CAPTURE_ANALYSIS,
itemGeometry = CaptureProtocol.itemGeometry(protocol))`.

Rules this boundary must hold:

1. The three values exist only in `DesignSpec.parameters`; `ItemGeometrySpec` is derived, never
   authored in UI code. `ItemGeometry` holds no values.
2. `:core:model` contains no P05 geometry key constants. The key strings and the double parser
   live in `CaptureProtocol`, so the shared model module carries no P05 parameter vocabulary.
3. `RegisteredExperiment.itemGeometry` is `null` for P01–P04 and non-null for P05. The entry and
   the spec are built from the same protocol instance, so they cannot disagree by construction;
   S-03 asserts the agreement.
4. `RunnerUiState.itemGeometry` is session-constant and delivered by the ViewModel. The ViewModel
   does not read, parse or clamp it. The P05 screen fails loud on `null`
   (`requireNotNull`); there is no fabricated fallback.
5. The screen reads `LocalConfiguration.current` on every composition. The spec holds dp
   *policy*, not px, so rotation, split-screen, fold and resize re-resolve against the live
   window (§15.2, §15.3).
6. `ItemGeometry.radiusDp` is the only clamp. The renderer passes values through and converts to
   px with `.dp.toPx()`.
7. No `DesignSpec.parameterDouble`, no `resolveItemRadiusDp`, no new Gradle dependency and no
   change to `Protocol.kt`, `ScoringPolicy`, `ProtocolHasher`, `ProtocolValidator`, the payload
   schema or the database.
8. Proof obligations: P-30 (derivation, including the mutated-protocol case), S-03 (entry equals
   protocol derivation, null for P01–P04), P-37 (arithmetic and invariants), U-08 (state wiring),
   plus the source guard that `feature/runner/src` contains no `0.032`, `12`, `24` or
   `itemRadius` literal.

## 16. PRNG specification — `capture-xorwow-v1`

### 16.1 Why an in-module generator

The Kotlin 2.3.0 stdlib source for the seeded factories states:

> "Two generators with the same seed produce the same sequence of values **within the same
> version of Kotlin runtime**. *Note:* Future versions of Kotlin may change the algorithm of
> this seeded number generator so that it will return a sequence of values different from the
> current one for a given seed."

P05's protocol claims same-seed reproducibility (§6.1, §6.5). Delegating to an API with an
explicit cross-version disclaimer would make that claim toolchain-scoped. The adopted
solution is Option B: implement the algorithm in-module.

### 16.2 Reference implementation (Kotlin 2.3.0)

For the record, the stdlib behaviour being reproduced:

- `Random(seed: Long) = XorWowRandom(seed.toInt(), (seed shr 32).toInt())`
- class documented as "Marsaglia's 'xorwow' algorithm", cycle `2^192 − 2^32`,
  citing Marsaglia (2003), *Journal of Statistical Software* 8(14),
  doi:10.18637/jss.v008.i14
- the constructor discards the first 64 outputs
- `nextInt(from, until)` uses a power-of-two fast path and otherwise rejection sampling
- `MutableList.shuffle(random)` is Fisher–Yates descending

### 16.3 The contract

```
algorithm id : capture-xorwow-v1

state        : six 32-bit words (x, y, z, w, v, addend), all Int

init(seed: Long):
    s1 = seed.toInt()                 // low 32 bits
    s2 = (seed shr 32).toInt()        // high 32 bits (arithmetic shift; only the low
                                      // 32 bits of the result are used)
    x = s1 ; y = s2 ; z = 0 ; w = 0
    v = s1.inv()                      // bitwise complement, 32-bit
    addend = (s1 shl 10) xor (s2 ushr 4)
    discard the first 64 outputs       // part of the contract, not an optimisation

step() -> Int:
    t = x xor (x ushr 2)
    x = y ; y = z ; z = w
    v0 = v ; w = v0
    t = (t xor (t shl 1)) xor v0 xor (v0 shl 4)
    v = t
    addend = addend + 362437           // wraps
    return t + addend                  // wraps

nextBits(bitCount) -> Int:
    return step().ushr(32 - bitCount) and ((-bitCount).shr(31))
    // equivalent to keeping the top bitCount bits; returns 0 when bitCount == 0

nextIntBounded(bound) -> Int in [0, bound):
    n = bound
    if n is a power of two:  return nextBits(fastLog2(n))      // fastLog2(n) = 31 - nlz(n)
    else:
        do { bits = step().ushr(1) ; value = bits % n }
        while (bits - value + (n - 1) < 0)                     // rejection sampling
        return value

shuffle(list):                                            // Fisher-Yates, descending
    for (i = list.lastIndex downTo 1) { j = nextIntBounded(i + 1) ; swap(i, j) }
```

### 16.4 Signed/unsigned and overflow semantics — normative

These details are part of the contract; a port that changes any of them produces a different
stream.

| Aspect | Rule |
|---|---|
| Word size | 32-bit two's-complement `Int` (Kotlin/JVM `Int`) |
| `shl` | left shift, low bits zero-filled; shift distance masked to `0..31` (JVM semantics) |
| `shr` | **arithmetic** right shift, sign-extending |
| `ushr` | **logical** right shift, zero-filling; distance masked to `0..31` (so `ushr(32) == ushr(0)`) |
| `+`, `-`, `*` | wrap on overflow (no exceptions, no saturation, no `Long` promotion) |
| `inv()` | bitwise complement of all 32 bits |
| `%` | Java remainder semantics; operands here are non-negative, so it equals a mathematical modulus |
| Comparison in the rejection loop | signed `Int` comparison after wrapping, exactly as written |
| Randomness source | deterministic state only — no `System.nanoTime`, no `Random.Default`, no thread-local seeding |
| Thread safety | none; one instance per consumer, never shared |

The `and ((-bitCount).shr(31))` mask is load-bearing: for `bitCount > 0` it is all-ones and
inert, and for `bitCount == 0` it forces `0`, which makes `nextIntBounded(1)` return 0 while
still consuming exactly one `step()`.

### 16.5 Instances, seed consumption and hashing

1. **One instance per purpose.** Trial generation uses `CapturePrng(sessionSeed)`. Each
   bootstrap interval constructs a fresh `CapturePrng(<its seed>)`. No instance is shared,
   and no stream is continued across purposes, so adding or removing an interval cannot shift
   another interval's endpoints.
2. **Seed consumption.** `init` consumes 64 outputs. A bounded draw consumes one output on
   the power-of-two path, or two or more on the rejection path (data-dependent). `shuffle`
   over `n` elements consumes exactly `n − 1` bounded draws, each of which may consume more
   than one output. Consumption is therefore data-dependent but deterministic: the same seed
   and the same call sequence always consume the same outputs. Tests pin **values**, never
   draw counts.
3. **Seed domain.** The full 64-bit value is used; neither half is discarded. `seed = 0` is
   valid because `v = s1.inv() = -1` makes the state non-zero. The six protocol seeds
   (`0, 1, 42, -7, Long.MAX_VALUE, Long.MIN_VALUE`) are all valid.
4. **Hashing.** `prngAlgorithm = capture-xorwow-v1` is added to `DesignSpec.parameters`, so
   it participates in the canonical hash through the existing `parameter.<key>` line
   (traceable to §14.1: "every value that changes the trials … must be hashed"). No
   `ProtocolHasher` change. If the algorithm is ever revised, the identifier changes
   (`capture-xorwow-v2`), which changes protocol identity by construction.

### 16.6 Compatibility: what is claimed, and how it is established

- **Claimed:** `capture-xorwow-v1` reproduces the Kotlin 2.3.0 `kotlin.random.Random(seed)`
  stream for the tested seeds, **once P-34 passes against the pinned reference vectors**.
- **Not claimed:** identity with any other Kotlin version, now or later. There is nothing to
  be identical to — the algorithm is pinned here, so cross-version behaviour is whatever this
  contract says it is.
- **How it is verified:** P-34 asserts (a) the in-module generator against fixed vector
  tables recorded from the Kotlin 2.3.0 reference, and (b) equality with
  `kotlin.random.Random(seed)` on the current toolchain, as a compatibility cross-check.
- **What a failure means:** if (b) fails after a Kotlin upgrade, the reference changed — not
  P05. The correct response is to record the new reference and keep the in-module contract
  (P05's stream must not change), never to adopt the stdlib's new sequence. If (a) fails,
  the in-module implementation is wrong and must be fixed.
- **Golden vectors:** P-34 pins the first 16 raw outputs for the six protocol seeds plus
  `nextIntBounded(24)` sequences; P-35 pins a digest of all 140 generated trials. The
  implementation report must record the vector tables and the toolchain used.

## 17. Bootstrap quantile specification — nearest-rank

### 17.1 Definition (adopted)

For `R` resample statistics and probability `p`:

```
1. sort the R statistics ascending
2. rank  = ceil(p * R)                  // one-based rank
3. index = rank - 1                     // zero-based
4. index = clamp(index, 0, R - 1)
5. endpoint = sorted[index]             // no interpolation
```

Ties are retained; equal order statistics legitimately produce `[x, x]`. `R < 2` → null. Any
non-finite statistic → null with a diagnostic (never discarded, because dropping would
silently change the effective `R`).

### 17.2 Explicitly distinguished from the other two conventions

| Convention | Formula | For `p = 0.025`, `R = 1000` |
|---|---|---|
| **nearest-rank (adopted)** | `ceil(p·R) − 1` | `ceil(25) − 1 = ` **24** |
| flooring on `pR` (used by `Statistics.bootstrapMedianCi`) | `floor(p·R)` | `floor(25) = ` 25 |
| flooring on `p(R−1)` (used by `ChangeDetectionAnalysis.percentileInterval`) | `floor(p·(R−1))` | `floor(24.975) = ` 24 |

The three coincide only sometimes. Two consequences drive the tests:

- at `R = 1000` nearest-rank coincides with `floor(p·(R−1))` and differs from `floor(p·R)`
  (24 vs 25), so `R = 1000` **cannot** separate nearest-rank from P04's convention;
- at `R = 997` nearest-rank coincides with `floor(p·R)` and differs from `floor(p·(R−1))` at
  the upper tail (972 vs 971), so a non-multiple-of-40 `R` is required to separate them.

### 17.3 Tail probabilities — the arithmetic trap

`alpha = 1.0 − confidenceLevel` is **not exact** in binary64. For the default 0.95:

```
1.0 - 0.95 = 0.050000000000000044      (not 0.05)
alpha / 2  = 0.025000000000000022      (not 0.025)
p_lo * 1000 = 25.00000000000002        -> ceil = 26 -> index 25   (WRONG; correct is 24)
```

`p_hi = 1 − alpha/2` happens to round cleanly (`0.975`), so the corruption is **one-sided**:
the lower endpoint moves, the upper does not. A naive implementation would silently produce
a rank that also looks like the `floor(p·R)` convention, making the bug nearly invisible.

**Rule (revision 4): the tail probabilities are exact rationals, evaluated in integer
arithmetic — never derived by subtraction and never carried as a binary64 literal.**

The three supported levels map to exact fractions:

| `confidenceLevel` | lower tail | upper tail | lower as fraction | upper as fraction |
|---:|---:|---:|---|---|
| 0.90 | 0.05 | 0.95 | `1/20` | `19/20` |
| 0.95 | 0.025 | 0.975 | `1/40` | `39/40` |
| 0.99 | 0.005 | 0.995 | `1/200` | `199/200` |

The rank is then computed with integer ceil-division on positive integers:

```
rankLo = ceil(R * numLo / denLo)  =  (R * numLo + denLo - 1) / denLo
rankHi = ceil(R * numHi / denHi)  =  (R * numHi + denHi - 1) / denHi
index  = clamp(rank - 1, 0, R - 1)
```

This is the same `ceil(p · R) − 1` definition (§17.1) evaluated exactly. It removes two
independent floating-point hazards at once: the subtraction error that corrupts `p`, and any
multiplication error at the integer boundary. Any `confidenceLevel` outside
{0.90, 0.95, 0.99} is rejected loudly, matching `Statistics.zFor`, which already errors on
unsupported levels. This is index arithmetic hygiene, not a scientific tolerance.

Verification of the two formulations against each other: for all 18 combinations of
`confidenceLevel ∈ {0.90, 0.95, 0.99}` and `R ∈ {40, 997, 1000}`, the exact-integer rank and
the binary64 evaluation of the correct decimal literal produce identical indices. The guard
below exists because the *subtraction* path does not.

**Guard assertion:** at `confidenceLevel = 0.95`, `R = 1000`, the lower index is 24. An
implementation that derives `p_lo` by `1 − c` obtains `25` and fails.

### 17.4 Everything else the helper must do

- Sort with `DoubleArray.sort()` (ascending; NaN last). Sorting applies to a copy.
- Derive `p_lo` / `p_hi` from `confidenceLevel` via the exact table in §17.3.
- Clamp both indices into `[0, R−1]` (needed for `p → 0`, where `ceil(0) − 1 = −1`).
- Never interpolate, never average two order statistics.
- Return `null` for `R < 2` and for any non-finite statistic, with a diagnostic code.
- Be pure and deterministic: same inputs → bit-identical endpoints.

### 17.5 Expected indices and values (P-36 fixtures)

P-36 has four fixtures. All of them call the helper directly with an already-sorted array, so
the index arithmetic is pinned without depending on resampling.

**Fixture A — all three supported confidence levels.** Sorted array `a[i] = i + 1`
(`i = 0 … R−1`), so the expected value at index `k` is `k + 1`.

| `confidenceLevel` | tail | R = 40 index / value | R = 997 index / value | R = 1000 index / value |
|---:|---|---:|---:|---:|
| 0.90 | lower (0.05) | 1 / 2 | 49 / 50 | 49 / 50 |
| 0.90 | upper (0.95) | 37 / 38 | 947 / 948 | 949 / 950 |
| 0.95 | lower (0.025) | 0 / 1 | 24 / 25 | 24 / 25 |
| 0.95 | upper (0.975) | 38 / 39 | 972 / 973 | 974 / 975 |
| 0.99 | lower (0.005) | 0 / 1 | 4 / 5 | 4 / 5 |
| 0.99 | upper (0.995) | 39 / 40 | 992 / 993 | 994 / 995 |

Every figure in this table was computed with the exact integer rule of §17.3
(`ceil(R·num / den) − 1`) and independently cross-checked against the binary64 evaluation of
the corresponding decimal literal; the two agree for all 18 combinations.

**Fixture B — convention discrimination, `confidenceLevel = 0.95`.** The three candidate
conventions give different endpoints at particular `R`:

| `R` | tail | nearest-rank index | expected value | `floor(p·R)` index | `floor(p·(R−1))` index |
|---:|---|---:|---:|---:|---:|
| 40 | lower (0.025) | **0** | **1** | 1 (value 2) | 0 (value 1) |
| 40 | upper (0.975) | **38** | **39** | 39 (value 40) | 38 (value 39) |
| 997 | lower (0.025) | **24** | **25** | 24 (value 25) | 24 (value 25) |
| 997 | upper (0.975) | **972** | **973** | 972 (value 973) | 971 (value 972) |
| 1000 | lower (0.025) | **24** | **25** | 25 (value 26) | 24 (value 25) |
| 1000 | upper (0.975) | **974** | **975** | 975 (value 976) | 974 (value 975) |

Reading the table: `R = 1000` separates nearest-rank from `floor(p·R)` at both tails;
`R = 997` (not divisible by 40) separates it from `floor(p·(R−1))` at the upper tail;
`R = 40` separates them at both tails. All three `R` values are needed to pin the convention
uniquely.

**Fixture C — guard and rejection.**

- *Exact-probability guard:* `confidenceLevel = 0.95`, `R = 1000`, lower index **24**. An
  implementation that derives `p_lo` by `1 − c` obtains `25` and must fail this assertion.
- *Unsupported-level rejection:* at least one level outside {0.90, 0.95, 0.99} — for example
  `0.80` or `0.975` — must be rejected with an error/diagnostic. It must not silently compute
  a rank. (Two cases are asserted: one below 0.90, one between 0.95 and 0.99.)

**Fixture D — endpoint semantics.**

- *No interpolation:* with the strictly increasing fixture, every returned endpoint equals
  `sorted[index]` exactly. An interpolating implementation would return a non-integral value
  (for example `24.975 → 25.975`) and fail.
- *Ties retained:* a tie-heavy fixture such as `[5, 5, 5, 5]` returns `[5, 5]`; the interval is
  reported as zero-width, not omitted.
- *Determinism:* two bootstrap runs with the same seed and the same responses produce
  bit-identical endpoints.

## 18. Consistency checker — actual results

Reported as measured, not asserted. The checker is documentation-only: it reads this plan, the
protocol, ADR 0012, the Stage 5A design report, the D-1 decision record and the B-1 ownership
record; it executes no repository code, builds nothing and modifies no file. Revision 6's run adds
the B-1 integration group, reconciles the 35-path inventory and re-measures every count.

| Check group | Result |
|---|---|
| Plan header identifies revision 6 | pass |
| Revision-6, revision-5, revision-4 and revision-3 blocks all present | pass |
| Section headings 0–20 contiguous | pass |
| §14 threshold table: 13 data rows, 9 columns | pass |
| §10 test IDs unique within §10; 58 = 39 P + 7 S + 4 I + 8 U | pass |
| §10 header states the 58-test total and the S-06 retarget | pass |
| §2 inventory: 35 = 13 new + 22 modified; row counts match; headers say (13) and (22) | pass |
| §2.1 #12 is the runner geometry test; #13 is `ProtocolGoldenHashTest` | pass |
| §2.2 #21/#22 are the registry and ViewModel | pass |
| §13.11 has 14 status rows (10 OPEN + 4 D): D-1 Approved, D-2/D-3 obviated, D-4 Included | pass |
| §13.11 states no decision remains open and B-1 is resolved | pass |
| B3 (state-routed) is the named design; no B1/B2 geometry claim is active | pass |
| `CaptureProtocol.itemGeometry` present in §2.1 | pass |
| `ItemGeometrySpec` present in the `Model.kt` row | pass |
| `ItemGeometry.radiusDp` present in §15.6 | pass |
| `RegisteredExperiment.itemGeometry` present (modified #21) | pass |
| `RunnerUiState.itemGeometry` present (modified #22) | pass |
| §15.4 is "One definition, three consumers"; the old resolver heading is gone | pass |
| Every `resolveItemRadiusDp` mention is a prohibition or obviation | pass |
| §15.6 present, signatures-only, with the three key constants | pass |
| §15.6 forbids P05 key constants in `:core:model` | pass |
| `Protocol.kt` untouched with the D-2 note; `parameterDouble` absent from §2.2 | pass |
| `RunnerViewModel.kt` removed from §2.3 | pass |
| P-30 asserts `itemGeometry()` and the mutated-protocol derivation | pass |
| P-37 targets `ItemGeometry.radiusDp`, uses 1e-9, probes both clamp edges | pass |
| S-03 asserts entry/protocol equality and null for P01–P04 | pass |
| U-08 and §10.5 present; criterion 3 runs `:feature:runner:testDebugUnitTest` | pass |
| §10.2 S-06 row names `experiments:registry` and `ProtocolGoldenHashTest`; no `core:protocol` S-06 row remains | pass |
| §10.2 S-06 keeps its ID and the §10 count stays 58 | pass |
| §10.6 present with five assertions, P01 legacy and canonical separate, the registry owner and the version-bump rule | pass |
| §13.12 present; records +1 path, 35 total, the supersession and rejected options A/E/F | pass |
| `ProtocolGoldenHashTest` cited by §11 criterion 9, §12 traceability and §9 compatibility | pass |
| U0 row is measurement-only, creates no file, and the Phase C boundary note is present | pass |
| §0 authority lists both decision records (D-1 and B-1) | pass |
| Criterion 18 names U-08 and S-03; criterion 19 states 35 paths | pass |
| Register counts stated as 21 / 1 / 0 | pass |
| `NO_UPPER_RT_CUTOFF` present and explained; `Double.MAX_VALUE` stated | pass |
| D14 wording preserved; P-27 and S-07 intact and unweakened | pass |
| §13.1 mandates the sentinel assignment and forbids `CaptureAnalysis` from reading it | pass |
| §13.1 states no `tooSlow` classification exists in P05 | pass |
| P-33 scoped to `CaptureAnalysis`; the "entire module" claim is gone outside this section | pass |
| P-36 covers 0.90, 0.95 and 0.99, rejection and the exact-probability guard | pass |
| §17.5 covers all three levels and R = 40, 997, 1000; Fixtures C and D recorded | pass |
| OPEN-7 exclusion preserved | pass |
| Every threshold row cites its protocol source; row 13 is `madRatioMinDenominatorMs = 5` | pass |
| §13.3 records that 5 ms came from the §8.4 example | pass |
| `prngAlgorithm` is hashed; no cross-version PRNG claim is made | pass |
| P-38 and P-39 present | pass |
| §19 states no geometry resolver is implemented and no hash literal is changed | pass |
| §4 flow uses `state.itemGeometry` + `ItemGeometry.radiusDp` and the registry-carried spec | pass |
| §15.2 keeps `LocalConfiguration`; §13.4 records the D-1 boundary | pass |
| §12 traceability and §9 compatibility rows present | pass |
| §20 records the `FrameTimer` / heartbeat finding and the validator blind spot | pass |
| Every `§n.m` reference resolves across the six documents (88 distinct references outside this section) | pass |

**Measured result: 92 assertions, 92 passed, 0 failed.**

One figure, stated once. The checker's assertions read structural facts — headings, table rows,
test IDs, required and forbidden wording, and cross-document section resolution. None reads this
paragraph's own numbers, so the total is stable and independent of the text above it.

Measured supporting values: **58** test IDs (39 P + 7 S + 4 I + 8 U, unique within §10);
**13** new-file rows + **22** modified rows = **35**; **13** threshold rows with **9** columns
each; **14** §13.11 status rows (10 OPEN + 4 D), all non-blocking; **88** distinct `§n.m`
references outside this section, all resolvable across the six documents.

Revision history of this section:

- revision 2's run corrected a stale test count (38 → 55), a wrong column claim, and reference
  counts written from memory (45 / 22 → 65 / 21);
- revision 3's run corrected a pre-written check total but left two competing figures because
  the checker was self-referential;
- revision 4's run removed the self-referential assertions, re-measured, and stated a single
  figure (69);
- revision 5's run replaced the revision-4 geometry checks with the D-1 boundary checks, added
  the inventory and test-count reconciliation, and re-measured (64);
- revision 6's run added the eight B-1 integration checks, replaced every 34/12 with 35/13,
  excluded this section from the forbidden-phrase scan, and re-measured (92). The total rose
  because a new decision was integrated, not because a check was tightened: every revision-5
  requirement still has its check.

No correction has ever touched a requirement, a threshold value, a seed, a formula or a
status.

## 19. What this plan does not do

- No source, resource, Gradle, XML, JSON, SQL, manifest, database or test file is modified.
- No P05 code is written; Phase C requires explicit approval of this document.
- **No geometry resolver is implemented.** §15.6 is a signature-level boundary; it adds no
  helper, no default value and no UI literal.
- No P01–P04 behaviour, scoring, protocol, hash or renderer change.
- No protocol-hash literal is changed, normalised or regenerated; S-06 only reads the shipped
  identities and compares them to the U0 measurements.
- No `ScoringPolicy`, `ProtocolHasher`, `ProtocolValidator` or database change.
- No new dependency, permission, asset or schema migration.
- No commit, no staging.
- OPEN-7 is **not** performed here; it remains a separate documentation-only change.
- No diagnostic, trait-level, composite or d′/c/K claim is introduced anywhere.
- Stage 5B is not started by this document.

## 20. Audit findings that shaped this plan

1. `ExperimentEngine.submit` encodes only `search` and `changeDetection`; without the new
   branch every P05 row would store `""` — the P04 defect (ADR 0010, §14.3).
2. `Statistics.bootstrapMedianDifferenceCi(first, second)` computes
   `median(second) − median(first)`, the reverse of the documented direction, and defaults to
   10,000 resamples. Private helpers avoid both.
3. `ExperimentEngine.validateTrials()` checks block counts and `conditionCounts` only; it does
   **not** enforce run limits, so the generator must.
4. P04's analysis classifies `invalid` first and applies an upper bound; P05's order differs
   and has no upper bound, so copying the loop would violate D14.
5. `ProtocolValidator` rejects `reactionTimeMaxMs <= reactionTimeMinMs`, which is why the
   sentinel is unavoidable.
6. `ProtocolValidator` rejects `minimumCorrectTrialsPerCondition` above the smallest condition
   count; 20 ≤ 30.
7. The payload stores fractions, not grid indices, so the Chebyshev check must invert the grid
   (`col = round(x·6 − 0.5)`, `row = round(y·4 − 0.5)`); 4 decimals make it exact.
8. `Stimulus.ink` is non-null with no neutral value; P04 uses `InkColor.RED`, and P05 will
   too, with the data dictionary recording that `stimulus_ink` is not meaningful for P04/P05.
9. `HomeScreen` and `MainActivity` hardcode one entry per experiment.
10. `docs/data-dictionary.md` documents `condition` as `CONGRUENT`/`INCONGRUENT` only, and
    `docs/scoring.md` documents P01 alone; P05's entry is in scope, a general refresh is not.
11. `reactionTimeMaxMs` has four kinds of non-test consumer — declaration, hasher, validator,
    P01–P04 analyses — and `ExperimentEngine` never reads it. P05's `CaptureProtocol` supplies
    `NO_UPPER_RT_CUTOFF` to satisfy the mandatory field, and no P05 analysis reads it (§13.1).
12. The seeded `kotlin.random.Random` API disclaims cross-version sequence stability, which
    is why P05 pins its own generator.
13. Two different percentile conventions already exist in the codebase, so the method had to
    be chosen rather than inherited.
14. **`1.0 − confidenceLevel` is not exact in binary64**: it yields
    `0.025000000000000022`, whose product with 1000 is `25.00000000000002` and `ceil` is 26,
    giving index 25 instead of 24 — a one-sided, silent rank error that mimics the
    `floor(p·R)` convention. Hence the exact-probability table in §17.3 and the P-36 guard.
15. **No single `R` distinguishes all three quantile conventions.** At `R = 1000`
    nearest-rank coincides with `floor(p·(R−1))`; at `R = 997` it coincides with `floor(p·R)`
    at both tails except the upper one. The golden test therefore needs `R ∈ {40, 997, 1000}`.
16. Kotlin's `Int.takeUpperBits` mask `and ((-bitCount).shr(31))` is load-bearing for
    `bitCount == 0`, because `ushr(32)` is `ushr(0)` on the JVM; a port that omits the mask
    still returns 0 for `bitCount == 0` only by accident.
17. **The runner ViewModel takes a concrete `FrameTimer` and starts an unbounded heartbeat.**
    A JVM test can construct `FrameTimer()` (its `Choreographer` call is inside
    `awaitFrameNanos`, which the test never invokes), but `startHeartbeat()` schedules a 5 s
    `delay` loop, so `advanceUntilIdle()` never idles. U-08 therefore uses `runCurrent()` and
    never calls `onStimulusDrawn()`. If the Android stub rejects `FrameTimer` construction,
    U-08 is dropped rather than adding a production seam (D-4 is conditional).
18. **`ProtocolValidator` cannot detect P02–P04 hash drift.** It recomputes the declared hash from
    the same `protocolDraft`, so a design edit moves the canonical text and the declared hash
    together and `matchesDeclaredHash` passes. P01's declared hash is a frozen legacy constant, so
    the validator catches an edit to its canonical string but not to its fields. Only an external
    literal — S-06 — catches either case (§10.6, B-1 §1.3).
