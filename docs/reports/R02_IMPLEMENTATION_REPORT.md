# R02 — Implementation and verification report

Status: **ACCEPTED** (implementation, mathematics, build, device, persistence, results and export checks pass)
Base: branch `master`, HEAD `be75b15`, nothing staged or committed.

## 1. Scope

R02 Bayesian Updating is implemented as a complete vertical slice on the existing experiment
rails. No architecture was added or replaced. R01 and P01–P05 behaviour is unchanged apart from
additive CSV metadata columns described below.

New files:

- `core/model/.../Bayes.kt` — `BayesEvidence`, `BayesTrial`, `BayesPayload`
- `experiments/bayes/` — protocol, sources, scenarios, math, generator, analysis, four test classes
- `experiments/registry/src/test/.../R02RegistryTest.kt`
- `feature/results/.../BayesResults.kt`
- `docs/protocols/R02_BAYES_UPDATING.md`
- `docs/reports/R02_IMPLEMENTATION_REPORT.md` (this file)
- an external device driver (not part of the repository)

Modified integration points: `Model.kt` (`Stimulus.bayes`, last field with null default),
`ExperimentEngine.kt` (one payload branch), `settings.gradle.kts`, registry build/entries,
results build/ViewModel/Screen/strings, runner Screen/ViewModel/strings, home Screen/strings,
`MainActivity.kt`, `RoomExportService.kt`, `UiFlowTest.kt`, data dictionary and test plan.

## 2. Scientific design

Each scenario declares a hypothesis, alternative, context, prior and two ordered evidence items,
each with `P(E|H)` and `P(E|¬H)`. Evidence is revealed one item at a time; the participant gives
a probability estimate after each item. Conditional independence is stated explicitly in the
instructions and every explanation.

| Item | Value |
|---|---|
| Practice | 4 steps: fixed increasing scenario + fixed decreasing scenario |
| Readiness | 2 steps: fixed mixed scenario |
| Main | 12 steps: 6 scenarios × 2 items |
| Main families | 4 steps each of `INCREASING`, `DECREASING`, `MIXED` |
| Pool | 3 scenarios per family; 2 drawn per family by SHA-256 rank |
| Scenario order | hash-ranked backtracking, no adjacent same-family scenarios |
| Response | slider 0–100% in 5-point steps, submit per step |
| Feedback | none during the task |

A step's trial contains only `evidence.take(stepIndex)`, so future evidence is absent from the
model and cannot leak through the UI. The previous estimate is shown on step 2.

## 3. Calculation

One path, `BayesMath`:

```
P(H|E1…En) = sigmoid(logit(P(H)) + Σ ln P(Ei|H)/P(Ei|¬H))
```

This is algebraically the likelihood-ratio product, with no intermediate rounding. Zero
likelihoods are handled explicitly; a sequence impossible under both hypotheses is rejected.
Only the final whole-percent conversion rounds. The persisted `post` is the full-precision
double encoded with `Double.toString()`, so it round-trips exactly.

## 4. Analysis and exclusions

Metrics: mean absolute error (percentage points), final-step error over complete scenarios,
directional updating accuracy, initial-prior deviation (movement from the anchor, not accuracy),
per-family summaries, per-scenario paths, and estimate/normative/error per step. Exclusions:
`missingPayload`, `inconsistentPayload`, `invalidResponse`; `tooFast` counts only for
reaction-time purposes. Flags: insufficient data, incomplete session, missing/inconsistent
payload, invalid response, fixed estimate within a scenario, fast guessing, protocol hash
mismatch. No ability score, reliability coefficient or diagnosis is produced.

A payload is consistent only when its scenario, family, prior, evidence, step metadata and
posterior agree with the recomputed value and the shipped catalogue. The answer key is compared
to the recomputed full-precision percent; the stored `post` is an audit value.

## 5. Defects found and fixed during acceptance

1. **Rounded audit value used as the answer key.** The first fix compared
   `round(post)` to the stored answer; at 37.5% the six-decimal value rounded to 38 while the
   full computation gave 37, so one step was wrongly excluded. The answer key is now compared
   only to the recomputed percent.
2. **Outcome displayed a different normative value than validation used.** Validation used the
   recomputed 37 but the outcome rendered the stored 38, producing a wrong error (22 vs 23) and
   MAE 18.7 instead of 18.8. Outcomes now carry the validated recomputed percent.
3. **Six-decimal `post` could not reliably round-trip across a half-percent boundary.** `post`
   is now encoded with `Double.toString()`; the boundary value is stored as
   `0.37499999999999994` and `round(100·post) = 37`, matching the key.
4. **Legacy Stroop-style table was misleading for R02.** The binary correct/incorrect table is
   suppressed for R02 only; the sequential table in `BayesResultsSection` already shows evidence
   step, estimate, normative posterior, absolute error and direction.
5. **CSV lacked protocol metadata.** `protocol_version` and `protocol_hash` are now repeated on
   every CSV row; `UiFlowTest` was updated for the shifted trial-index column.

## 6. Verification evidence

### JVM tests

`./gradlew test --rerun-tasks` — BUILD SUCCESSFUL.

- 38 classes, **323 tests, 0 failures, 0 errors, 0 skipped**.
- R02 module: **60 tests** — `BayesMathTest` 17, `BayesScenarioTest` 12,
  `BayesGeneratorTest` 12, `BayesAnalysisTest` 19.
- R02 registry: 7 tests in `R02RegistryTest`.

### Build and lint

- `./gradlew :app:assembleDebug` — BUILD SUCCESSFUL.
- `./gradlew :app:lintDebug` — **0 errors, 15 warnings**, all pre-existing version hygiene:
  6 `GradleDependency`, 5 `NewerVersionAvailable`, 2 `UseTomlInstead`, 1 `OldTargetApi`,
  1 `ObsoleteSdkInt`.

### Instrumentation

- `:core:database:connectedDebugAndroidTest` — 6 tests, 0 failed, 0 skipped.
- `:app:connectedDebugAndroidTest` — 9 tests, 0 failed, 0 skipped.
- Total **15/15**, BUILD SUCCESSFUL.

## 7. Device verification

Fresh session on the API 36 emulator (`Test_emu`), final build:

- Session (ID withheld), experiment `R02`, protocol `1.0.0`,
  hash `c473c658588a…`, status `COMPLETED`, `totalMainTrials = 12`.
- 18 responses: 4 `PRACTICE`, 2 `READINESS`, 12 `MAIN`; main families 4/4/4.
- Six scenarios: `sensor-drift`, `startup-pilot`, `flu-clinic`, `allergy-panel`,
  `server-breach`, `outbreak-control`, each with steps 1 and 2.
- Results screen: `inconsistentPayload = 0`, 12 analysed steps, 6 complete scenarios,
  MAE 18.1, final-step error 18.3, no crash, no legacy trial table.
- Manual recomputation from Room rows matched every displayed step (for example
  `outbreak-control` step 1: estimate 30, normative 37, error 7).
- Reopened from History: same session id/metadata and the same metrics, all six scenario paths
  present. No transient in-memory state is required.
- English final-build check: session `8da75776`, 12 analysed steps, 6 complete scenarios,
  12 step rows, no legacy table, no crash; reopening it from History reproduced MAE 15.3 and
  final-step error 11.3. Labels render in English with LTR left alignment. Persian uses RTL.

## 8. Export verification

CSV and JSON pulled from `cache/exports/20261218/` and compared field-by-field with
`trial_responses`:

- Source rows 18 / CSV rows 18 / JSON responses 18; no duplicate `trial_index`; indices 0–17.
- Every row matched on block, condition, scenario `stimulus_word`, `correct_answer`,
  `user_answer`, `is_correct`, `reaction_time_ms`, `validity` and the exact `stimulus_payload`.
- CSV carries `protocol_version` and `protocol_hash` on every row; JSON carries them at the
  session level. Both match the Room session row.
- All 18 payloads parse; scenario id equals `stimulus_word`, family equals `condition`,
  `step` equals the number of `ev` pairs, and every scenario has ordered steps 1 then 2.
- For all 12 main rows, `round(100·post)` equals the stored answer key. No missing required
  fields; no numeric mismatches.
- **Comparison result: 18/18 rows clean, 0 mismatches.**

## 9. Limitations

- No reliability coefficient, factor structure, norm group, cut-off or clinical use. This is an
  L0 task-level implementation.
- Two evidence items per scenario and 12 main steps describe a session, not a stable trait.
- The conditional-independence assumption is explicitly stated, not verified per participant.
- The percentage-slider format may invite different strategies from natural frequencies.
- Persian content is authored but not independently validated.
- Instrumentation reinstalls the app; device-created sessions may be cleared by a later
  `connectedDebugAndroidTest` run. The acceptance session and exports above were inspected and
  pulled before that run.

## 10. Repository status

Branch `master`, HEAD `be75b15`, nothing staged, nothing committed. All pre-existing R01/P05
modified and untracked work is preserved. No reset, clean, stash or destructive restore was used.
