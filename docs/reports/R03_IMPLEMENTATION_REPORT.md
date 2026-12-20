# R03 — Implementation and verification report

Status: **implemented and device-verified** in Persian and English on the API 36 emulator
(`Test_emu`). Not psychometrically validated. Branch `master`, HEAD `be75b15`, nothing staged or
committed.

Protocol authority: `docs/protocols/R03_CONFIRMATION_BIAS.md`. Analysis audit:
`docs/reports/R03_ANALYSIS_AUDIT.md`.

## 1. Scope

R03 Confirmation Bias (evidence selection) is implemented as a complete vertical slice on the
existing experiment rails. The scientific module (protocol, scenarios, generator, analysis,
payload) was implemented and verified in the preceding boundary task and was **not modified** by
the UI work: its files are unchanged since the 44/44 module test acceptance.

New files in this phase:

- `feature/results/src/main/kotlin/com/observer/feature/results/ConfirmationResults.kt` — R03
  results section and local formatting helpers.
- `docs/reports/R03_IMPLEMENTATION_REPORT.md` — this report.

Earlier R03 files (from the verification boundary): `core/model/.../Confirmation.kt`,
`experiments/confirmationbias/` (protocol, sources, scenarios, generator, analysis, four test
classes), `experiments/registry/.../R03RegistryTest.kt`, `docs/protocols/R03_CONFIRMATION_BIAS.md`,
`docs/reports/R03_ANALYSIS_AUDIT.md`.

Modified in this phase:

- `feature/runner/.../RunnerViewModel.kt` — additive `RunnerUiState.answers: List<String>`
  (answers in trial order), set in `refresh()` and in `restoreSession()`.
- `feature/runner/.../RunnerScreen.kt` — `isConfirmation` branch; `ConfirmationInstructionsScreen`;
  `ConfirmationStimulusScreen` routing `ConfirmationTrial.phase` to confidence, selection and
  evaluation content; option card, rating button and submit button helpers.
- `feature/runner/res/values/strings.xml`, `values-en/strings.xml` — 34 R03 strings each.
- `feature/home/.../HomeScreen.kt` + `values{,-en}/strings.xml` — `onStartConfirmation`, row 08,
  reasoning meta updated to three active tasks.
- `app/src/main/kotlin/com/observer/MainActivity.kt` — `onStartConfirmation` navigation to
  `runner?experimentId=R03`.
- `feature/results/.../ResultsViewModel.kt` — `confirmationMetrics` state field and `"R03"` branch
  calling `ConfirmationAnalysis.analyze(loadedResponses, ConfirmationBiasProtocol.protocol, session hash)`.
- `feature/results/.../ResultsScreen.kt` — R03 branches for the empty guard, section title,
  section dispatch, legacy trial-table suppression, `qualityState`, `hardIssueCount`,
  `declaredFlags` (all nine flags), `qualityRows`, `InterpretationCard`, `limitationRes`.
- `feature/results/build.gradle.kts` — `implementation(project(":experiments:confirmationbias"))`.
- `feature/results/res/values/strings.xml`, `values-en/strings.xml` — 84 R03 strings each.
- `docs/data-dictionary.md` — R03 condition values, payload column, new "R03 confirmation payload
  v1" section.
- `docs/test-plan.md` — R03 test-class rows.
- `docs/protocols/R03_CONFIRMATION_BIAS.md` — implemented status, runner/results conformance,
  added the matched-strength/net-evidence limitation.

## 2. Screens and interaction

- **Instructions** — `ExperimentInstructions` with title, neutral body, budget rule, no-feedback
  note and a 1–5 scale explanation card.
- **Initial confidence** — context card, hypothesis/alternative card, 0–100 slider (5-point steps)
  with numeric value and range labels, "Submit confidence".
- **Evidence selection** — context + hypothesis card, phase eyebrow, "Selection k of 2" pill,
  remaining count, four neutral option cards (index tile, label, selectable border; a chosen card
  becomes disabled and shows an "Inspected" pill). No direction, strength or finding is shown
  before selection.
- **Evaluation** — finding card (selected source label + finding), phase eyebrow and "Rating k of 2"
  pill, the 1–5 question, five rating buttons with "Rating N of 5" content descriptions and
  low/high anchors.
- **Final confidence** — same scenario cards, inspected-evidence recap, initial-confidence line
  ("Your initial confidence: X%"), slider seeded at the initial confidence, distinct
  "Submit final confidence".
- **Results** — six top metrics (confirming, disconfirming, selection-rate difference, confirming
  share, first-choice confirming, strength-adjusted evaluation difference), per-scenario selection
  table, order-pattern distribution table, evaluation table by strength (all/strong/weak with
  mean (n) and difference), confidence revision metrics and change-by-evidence-type table,
  revision-consistency row, per-scenario detail cards, nine-flag list, descriptive note. No
  significance test, confidence interval or bias score is displayed.

All R03 screens use the existing design system: `ObserverScreen`, `InfoCard`, `MetricGrid` /
`MetricItem` / `MetricTone`, `ResultsTable` / `TableColumn` / `TableCell` / `TableRowData`,
`SectionTitle`, `LabelValueRow`, `StatusBanner` / `BannerTone`, `ObserverTopBar`,
`ObserverStatusPill` / `StatusTone`, `ObserverEyebrow`, `ObserverExperimentRow`, `PrimaryButton`,
`QuietButton`, `Spacing`, `Radius`, `Dimensions` and the `ObserverTokens` palette. Rendering was
confirmed by sampling the Persian screenshots (background `#0B0F14`, card `#121821`, elevated
`#1A2330`, mint `#5EEAD4`).

## 3. Scientific and engineering integrity

- Not modified: `ConfirmationAnalysis`, `ConfirmationTrialGenerator`, `ConfirmationBiasProtocol`,
  `ConfirmationPayload`, `Confirmation.kt`, scenario catalogue, ordering, scoring, exclusions,
  measurement timing, P01–P05/R01/R02 modules.
- Additive changes only outside the new UI files: `Stimulus.confirmation` (already present before
  this phase), `RunnerUiState.answers`, Home callback + row, MainActivity route, results build
  dependency and branches.
- Participants never see `direction` or authored `strength`; the runner reads only scenario text,
  option labels and findings. The results section intentionally shows both classifications because
  reporting requires them.
- `correctAnswer` remains empty for all R03 trials; the binary correct/incorrect trial table is
  suppressed for R03 as for R02.

## 4. Build and test evidence (measured)

Executed after the final string edit:

| Task | Result |
|---|---|
| `./gradlew :experiments:confirmationbias:test` | 44 tests, 0 failures (Analysis 22, Generator 9, Protocol 5, Scenario 8) |
| `./gradlew :experiments:registry:test` | 40 tests, 0 failures (R03RegistryTest 8) |
| `./gradlew test --rerun-tasks` | **375 tests, 43 classes, 0 failures, 0 errors, 0 skipped** |
| `:app:lintDebug` | **0 errors, 15 warnings** (pre-existing dependency/version hygiene) |
| `:app:assembleDebug` | BUILD SUCCESSFUL; APK 13,430,003 bytes |

## 5. Device verification

Device: `Test_emu` AVD, `sdk_gphone64_x86_64`, API 36, 1080 × 2400, refresh 60.
Driver: external device driver (not part of the repository); every action resolved from a fresh
uiautomator dump, with a signature-change wait after each input to prevent double answers.

### 5.1 Persian session (completed)

- Local test session (ID withheld), R03, protocol 1.0.0, hash `c0118c510054…`,
  seed withheld, locale `fa-IR`, status `COMPLETED`.
- 36 responses (PRACTICE 6, READINESS 6, MAIN 24), all `VALID`, 0 persist retries; the driver
  reached the results screen after 36 actions over 6 scenarios (practice-flat-tyre,
  readiness-wifi-outage, cold-office, late-parcel, library-book, slow-laptop).
- Every scenario: initial 30, final 50; selections o1 then o2 with ratings 4 and 4 (driver log ↔
  database: **0 mismatches** on labels, ids, confidences and ratings).
- Results screen: 24 main, 36 saved, 4 analysed, 0 exclusions, confirming 4, disconfirming 4,
  rate difference +0.00, share 50 %, first-choice confirming 4/4, order patterns `CD` × 4,
  evaluation overall 4.00 (4) vs 4.00 (4) difference +0.00, strength-adjusted difference "—"
  (n = 0; both selections per scenario mixed strengths), initial 30.0, final 50.0, mean change
  +20.0, up/down/same 4/0/0, mixed n = 4 mean +20.0, consistency 4/4, no flags.
- Manual recomputation from Room rows matched every displayed value.
- History: session listed as R03 / کامل / `2026-12-18 18:56`; reopening it returned the same
  session id and metrics.
- Exports: CSV 36 rows × 18 columns, UTF-8 BOM, indices 0–35, protocol metadata per row; JSON 36
  responses. Field-by-field comparison with the DB: **0 mismatches** (CSV boolean convention
  `true`/`false`). `quick_check` on the pulled database: ok.

### 5.2 English session (completed)

- Local test session (ID withheld), R03, protocol 1.0.0, hash `c0118c510054…`,
  seed withheld, locale `en`, status `COMPLETED`, 36 responses, all `VALID`.
- Main scenarios and selections: slow-laptop (o1 strong confirming, o3 strong disconfirming),
  office-plants (o1, o2), library-book (o2 weak disconfirming, o4 weak confirming), cold-office
  (o1, o2); initial 70, final 40, ratings 5 then 2 in each scenario.
- Results screen: confirming 4, disconfirming 4, rate difference +0.00, share 50 %, first-choice
  confirming 3/4, order patterns `CD` × 3 and `DC` × 1; evaluation overall 4.25 (4) vs 2.75 (4)
  difference +1.50; strong 5.00 (3) vs 2.00 (1) difference +3.00; weak 2.00 (1) vs 3.00 (3)
  difference −1.00; strength-adjusted difference +1.00 (n = 8); initial 70.0, final 40.0, mean
  change −30.0, up/down/same 0/4/0, mixed n = 4 mean −30.0; consistency 0/2; no flags.
- Manual recomputation from the Room rows matched every displayed value.
- History (English): R03 / Completed / `2026-12-18 19:26` at the top; "Open" reopened the same
  session id and metrics.
- Exports: CSV and JSON each 36 rows/responses, compared field-by-field with the DB: **0
  mismatches**. `quick_check`: ok.
- Two test-driving sessions were aborted during English setup (`Ended early` at 19:14 and 19:18:
  a probe and a run stalled by a driver regex before the rating fix). They are stored as `ABORTED`
  and are not part of any analysis above.

### 5.3 Screenshots

Screenshots were captured externally (not part of the repository): the Persian and English sets
each contain home, final-confidence, results (top and scrolled), history and reopened-results views.

## 6. Verification artefacts (external, not in repository)

- an external device driver;
- driver transcripts;
- an external copy of the app database, CSV and JSON exports, and working copies used for
  verification. These are withheld from the public repository.

## 7. Limitations and residual risks

- Descriptive design only: 4 scenarios × 2 selections, no inferential statistic, no reliability
  or validity evidence, no individual-bias label.
- Structural coupling: with a budget of two, matched-strength pairs always have net weight 0, so
  `strengthAdjustedDifference` and `directionConsistent` were exercised in different scenarios of
  the English session rather than the same one.
- Fixed option order across participants; position effects are not counterbalanced.
- Screenshots were checked by automated UI dumps and palette sampling; no pixel-level visual diff
  against the reference image was performed.
- Light theme and large font scales were not exercised for the R03 screens in this pass.
- Compose instrumentation tests were not added for R03.

## 8. Repository state

Branch `master`, HEAD `be75b159b1e32f0fcd3a4f32e5d8a98f295a1ff6`, nothing staged, nothing committed.
All pre-existing P01–P05/R01/R02/UI-redesign work and all R03 work is present in the working tree.
