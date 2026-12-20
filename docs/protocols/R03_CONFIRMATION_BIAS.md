# R03 — Confirmation Bias (Evidence Selection)

Protocol `1.0.0` · scoring `1.0.0` · experiment id `R03` · domain: reasoning · status: implemented
(protocol module, registry entry, runner and results UI) and device-verified on an API 36
emulator; not psychometrically validated.

This document is the scientific protocol for the implementation in
`experiments/confirmationbias/`. Every value in it is asserted against the hashed protocol object
by `ConfirmationProtocolTest`, so the document and the executable design cannot silently diverge.
Device evidence is recorded in `docs/reports/R03_IMPLEMENTATION_REPORT.md`.

---

## 1. Research objective

To record observable behaviour when a person tests a hypothesis whose evidence they must choose:
which available evidence they inspect, how diagnostic they judge each inspected item, and how
their confidence in the hypothesis changes after inspection.

The objective is **description at the session level**, not diagnosis. The task records three
distinguishable dimensions:

| Dimension | Question it addresses |
|---|---|
| Evidence selection | When confirming and disconfirming sources are equally available, how does the person distribute a fixed inspection budget between them, and in what order? |
| Evidence evaluation | Are confirming and disconfirming findings judged differently diagnostic when their authored diagnostic strength is held equal? |
| Belief revision | How does confidence move from before to after inspection, and does its direction agree with the evidence that was actually inspected? |

## 2. Theoretical foundation

The design draws on the hypothesis-testing and selective-exposure traditions, and treats three
constructs as related but distinct:

- **Biased information seeking (selective exposure).** People preferentially seek information
  consistent with an existing hypothesis or position (Wason, 1960; Nickerson, 1998), and a
  meta-analysis of selective exposure finds a general preference for confirming information whose
  size depends on commitment to the prior position (Hart et al., 2009); sequential search studies
  show the same preference is expressed in the order in which evidence is requested (Jonas et al.,
  2001).
- **Biased interpretation / evaluation.** The same evidence can be judged more favourably when it
  supports one's position (Lord, Ross, & Lepper, 1979). This is why evaluation is measured
  separately from selection and with strength held equal.
- **Biased updating and motivated reasoning.** Confidence may be revised asymmetrically, and
  reasoning may be directed toward a desired conclusion (Kunda, 1990). These are not the same as
  choosing which evidence to see.

A positive test strategy is not inherently irrational: when the hypothesis space is structured so
that confirming observations are diagnostic, seeking confirmation can be a sensible information
strategy (Klayman & Ha, 1987). The task therefore reports selection proportions and their
opportunity-adjusted difference rather than labelling a person as biased.

## 3. Operational definition of confirmation bias used here

For this task, "confirmation bias" is **not** a single score. It is the umbrella term for three
separately recorded, descriptive indices:

1. **Selection asymmetry** — the degree to which confirming evidence is selected more often than
   disconfirming evidence when both directions offer the same number of opportunities.
2. **Evaluation asymmetry** — the difference in judged diagnostic value between confirming and
   disconfirming findings at matched authored strength.
3. **Revision asymmetry** — the direction and size of confidence change, reported separately for
   confirming-only, disconfirming-only and mixed selections.

Each is reported with its denominator and `n`. They are never summed into one number, and no
individual is classified as "biased". The task measures **information seeking, evaluated
diagnosticity and confidence revision**; it does not measure biased interpretation, biased
updating against a normative posterior, or motivated reasoning.

## 4. Experimental hypotheses

The hypotheses below are directional expectations for future pooled analyses of session-level
descriptive indices. Version 1.0.0 computes the descriptive metrics only; it performs **no**
inferential test, no significance claim and no individual-level classification.

| # | Hypothesis | Index |
|---|---|---|
| H1 | Across sessions, the mean opportunity-adjusted selection rate for confirming evidence exceeds that for disconfirming evidence (`r̄_C > r̄_D`, so `Δ̄ > 0`). | `confirmingSelectionRate`, `disconfirmingSelectionRate`, `selectionRateDifference` |
| H2 | At equal authored strength, confirming findings receive higher mean diagnostic ratings than disconfirming findings (`δ > 0` within strong and/or weak strata, `δ_adj > 0`). | `evaluation.strong`, `evaluation.weak`, `strengthAdjustedDifference` |
| H3 | Confidence change is positive after confirming-only selections and negative after disconfirming-only selections, at group level. | `meanChangeConfirmingOnly`, `meanChangeDisconfirmingOnly` |
| H0 | Each of the above differences is zero. | — |

H3 is stated as a directional expectation only. A confidence change that fails to follow the
selected evidence is **not** by itself evidence of confirmation bias: the evidence is balanced and
the person's prior may legitimately dominate it. `directionConsistent` is a descriptive sign
agreement, not an accuracy score.

## 5. Scenario construction methodology

- **Catalogue:** eight authored scenarios in three sets — one fixed practice scenario
  (`practice-flat-tyre`), one fixed readiness scenario (`readiness-wifi-outage`), and a six-scenario
  main pool (`late-parcel`, `office-plants`, `slow-laptop`, `library-book`, `cold-office`,
  `failed-cake`).
- **Content:** everyday inference problems understandable without specialist knowledge (a parcel
  reported delivered, wilting office plants, a slow laptop, a missing library book, a cold office,
  a failed cake, plus the practice and readiness stories).
- **Scenario fields:** a clearly stated hypothesis, a plausible alternative hypothesis that is
  mutually exclusive with it, a short context, four evidence options, a difficulty rating 1–3, and
  the sources on which the paradigm is based.
- **Balance and neutrality constraints (enforced on construction):**
  - exactly two confirming and two disconfirming options per scenario;
  - exactly one strong and one weak option within each direction;
  - four options in a fixed authored order that mixes directions (strong-confirming,
    weak-disconfirming, strong-disconfirming, weak-confirming);
  - every option is worded as an *inspection action* (for example "Check the returns log"), never as
    a conclusion, and neither labels nor findings contain the words confirming/disconfirming/bias/
    hypothesis (asserted by test);
  - the finding is revealed only after the option is selected.
- **Content identity:** the catalogue version is the hashed protocol parameter
  `scenarioCatalogVersion = 1`. Editing any scenario without incrementing it would keep the same
  protocol hash; this is a known protocol-hygiene rule (see §15).

## 6. Confirming / disconfirming evidence classification

Every option carries an authored `direction` relative to the scenario's hypothesis:

- `CONFIRMING` — the finding, if observed, is evidence for the stated hypothesis over the
  alternative.
- `DISCONFIRMING` — the finding, if observed, is evidence for the alternative over the hypothesis.

Classification is a property of the authored scenario, not of the participant's judgement and not
of the option's position on screen. Direction is never shown in the interface; the four options are
equally accessible and neutrally worded. Each scenario's signed strength sums to zero (two
confirming vs two disconfirming opportunities), so the selection denominators are always 2 vs 2.

## 7. Strong / weak diagnosticity classification

Each option also carries an authored `strength`:

- `STRONG` — the finding is highly diagnostic between the two explanations.
- `WEAK` — the finding is only mildly diagnostic.

Strength is assigned independently of direction and balanced: **one strong and one weak option in
each direction per scenario**. Strength is ordinal (two levels), not a calibrated likelihood ratio;
it is used to match confirming against disconfirming items for the evaluation comparison and to
compute a signed net evidence weight (`strong = 2`, `weak = 1`). The participant is not told the
authored strength; they rate perceived diagnosticity on a 1–5 scale.

## 8. Trial sequence

Each scenario is expanded into six trials in a fixed order:

| Order | Phase | What the participant does | Answer |
|---|---|---|---|
| 1 | `INITIAL` | reads the context, hypothesis and alternative; rates confidence in the hypothesis | whole percent 0–100 |
| 2 | `SELECT` (round 1) | chooses one of the four evidence options to inspect | option id |
| 3 | `EVAL` (round 1) | sees the finding of that option; rates how strongly it distinguishes the two explanations | 1–5 |
| 4 | `SELECT` (round 2) | chooses a second option from the three not yet inspected | option id |
| 5 | `EVAL` (round 2) | sees the second finding; rates it | 1–5 |
| 6 | `FINAL` | sees the hypothesis and the evidence inspected; rates confidence again | whole percent 0–100 |

The participant never sees the scoring rules, the direction of the options, their authored
strength, or any feedback. No trial has a correct answer (`correctAnswer` is empty). The trial
condition equals the phase; the phase sequence is a fixed contract. An option cannot be selected
twice. Each trial of the scenario carries the complete four-option set, so the interface can show
remaining options and the final summary without hidden state.

## 9. Practice and readiness structure

| Block | Scenarios | Trials | Purpose |
|---|---|---|---|
| Practice | 1 fixed (`practice-flat-tyre`) | 6 | learn the full phase cycle: confidence → select → rate → select → rate → confidence |
| Readiness | 1 fixed (`readiness-wifi-outage`) | 6 | one more complete cycle on a different topic before the main block |

Both blocks use the same budget (2), the same four-option balance and the same response scales as
the main block. They are fixed for every seed and are not part of any analysis.

## 10. Main experiment structure

| Item | Value |
|---|---|
| Scenarios in pool | 6 |
| Scenarios per session | 4, drawn by hash rank (of the six pool scenarios, four carry difficulty 2, one carries 1 and one carries 3) |
| Trials per scenario | 6 |
| Main trials | 24 |
| Condition counts (`INITIAL`, `SELECT`, `EVAL`, `FINAL`) | 4, 8, 8, 4 (sum 24) |
| Selection budget per scenario | 2 of 4 options |
| Maximum same-condition run | 2 (the phase cycle produces runs of 1) |
| Feedback | none |
| Estimated duration | comparable to R02 (36 responses in total) |

Scenario-level metrics require the complete six-response cycle (§13); four scenarios is a
deliberate compromise between session length and coverage and is explicitly a session descriptor,
not a trait estimate.

## 11. Randomisation and deterministic ordering

- **Practice and readiness** are fixed for every seed.
- **Main selection:** of the six pool scenarios, the four with the lowest
  `SHA-256("<seed>|select|<scenarioId>")` rank are taken.
- **Main order:** those four are ordered by `SHA-256("<seed>|order|<scenarioId>")`.
- **Within a scenario:** the phase order and the option order are fixed; there is no randomisation
  of option positions in v1.0.0 (the authored order mixes directions and is identical across
  participants).
- **Reproducibility:** the generator is a pure function of `(protocol, seed)`; the seed is stored
  on the session row, so a session can be regenerated exactly. The selection algorithm is the
  hashed parameter `selectionAlgorithm = sha256-order-v1`.

## 12. Measurement variables

| Variable | Type / range | Where it comes from |
|---|---|---|
| `initialConfidence` | integer 0–100 | `INITIAL` response `userAnswer` |
| `finalConfidence` | integer 0–100 | `FINAL` response `userAnswer` |
| `confidenceChange` | integer −100…100 | `finalConfidence − initialConfidence` |
| selected option per round | option id among the four | `SELECT` responses 1 and 2 |
| selection order | two-letter pattern `CC`, `CD`, `DC`, `DD` | directions of the selected options in round order |
| confirming / disconfirming counts | 0–2 per scenario | catalogue direction of selected options |
| available counts | 2 confirming, 2 disconfirming | catalogue (balanced by construction) |
| evidence evaluation | integer 1–5 per selection | `EVAL` response of the same round |
| authored strength | `STRONG` / `WEAK` | catalogue |
| net evidence strength | signed, −3…+3 per scenario | sum of signed strengths of selected options |
| reaction time | ms | engine (`respondedAtNanos − presentedAtNanos`), per trial |
| validity | `VALID` / `INVALID` | engine |
| protocol version / hash, scoring version, seed, device | persisted on the session | registry/session row |
| payload | per trial (§13) | encoded from the trial at submit time |

The persisted trial payload is
`v1|scenario=<slug>|ver=<n>|phase=<INITIAL|SELECT|EVAL|FINAL>|round=<r>|budget=<b>|opts=<id:CS,…>`,
where the two-letter option code is direction (`C`/`D`) + strength (`S`/`W`). It contains no display
text and, together with the response answers, reconstructs the selected evidence, its order, its
direction, its strength and its evaluation. A selected option is the `SELECT` answer; its
evaluation is the following `EVAL` answer of the same scenario and round.

## 13. Exclusion criteria

Classification is sequential; the first matching rule applies to a response and a scenario is
analysed only if all of its six responses pass every rule.

| Code | Rule | Level |
|---|---|---|
| `missingPayload` | `stimulusPayload` does not decode as a valid `v1` record | response |
| `inconsistentPayload` | decoded record disagrees with the shipped catalogue (scenario/version), the response `stimulusWord`, the response `condition` (= phase), the protocol budget, the round range, or the catalogue's exact option list (ids, directions, strengths) | response |
| `invalidResponse` | response validity is not `VALID`; or the answer is non-numeric/out of range (confidence outside 0–100; rating outside 1–5) | response |
| `invalidSelectionSequence` | a `SELECT` answer is not one of the four offered option ids; or a scenario repeats an option; or a scenario has the wrong number/duplicate/out-of-order phases; or a `SELECT` answer is malformed at the response level | response or scenario |
| `incompleteScenario` | fewer than six responses for the scenario (session stopped mid-scenario) — **not** counted as an exclusion error | scenario |

**Scenario-level policy.** If any response in a scenario carries an exclusion code, the whole
scenario is excluded from all aggregate metrics and contributes no selections, no evaluations and
no confidence change. The reason is that selection rates are only comparable when both
opportunities and the full budget are known; partially scoring a scenario would mix different
denominators. Excluded scenarios remain visible in the per-scenario list with their code, their
available counts and any parseable confidence values, but with zero selected counts, no
selections, no order pattern and `complete = false`.

**Precedence** within a scenario: `missingPayload` → `inconsistentPayload` → `invalidResponse` →
`invalidSelectionSequence` → `incompleteScenario`.

**Too-fast responses.** `tooFast` counts main responses that passed payload, validity and answer
classification and have a recorded reaction time below `reactionTimeMinMs = 1000` ms. A response
that is itself excluded (missing/inconsistent/invalid) is not counted; a response in a scenario
later excluded for an invalid selection sequence is counted, because the count is taken at response
level before scenario assembly. It is a data-quality counter, **not** an exclusion from the
descriptive metrics (a fast selection or rating still counts as the behaviour it is). `total`
excludes `tooFast` and `incompleteScenario`.

## 14. Scoring and analysis formulas

All metrics are computed on **analysed scenarios** (valid, complete) only; `k` is their number.
Per analysed scenario `s`:

```
n_C(s), n_D(s)      number of selected options with direction confirming / disconfirming
A_C = A_D = 2       available opportunities per direction (balanced catalogue)
r_C(s) = n_C(s)/A_C
r_D(s) = n_D(s)/A_D
Δ(s)   = r_C(s) − r_D(s)            in [−1, 1]
```

Session aggregates:

```
r̄_C  = (1/k) · Σ_s r_C(s)             confirmingSelectionRate
r̄_D  = (1/k) · Σ_s r_D(s)             disconfirmingSelectionRate
Δ̄    = (1/k) · Σ_s Δ(s)               selectionRateDifference
share = Σ_s n_C(s) / Σ_s (n_C(s)+n_D(s))   confirmationShare   (null if no selection)
```

Because every scenario has two opportunities per direction, `r̄_C` equals the pooled rate
`Σn_C / ΣA_C` when all scenarios are analysed.

**Selection order.** `firstSelectionConfirming` counts scenarios whose round-1 direction is
confirming; `firstSelectionN` is `k`. `orderPatterns` maps each observed two-letter pattern
(`CC`, `CD`, `DC`, `DD`) to its scenario count.

**Confidence.** For each analysed scenario `c0(s)`, `c1(s)` are the initial and final percentages
and `Δc(s) = c1(s) − c0(s)`. Reported: mean `c0`, mean `c1`, mean `Δc`, the counts of `Δc > 0`,
`< 0`, `= 0` (`confidenceN = k`). By inspected evidence:

```
confirmingOnly     = { s : n_C(s) > 0 and n_D(s) = 0 }
disconfirmingOnly  = { s : n_D(s) > 0 and n_C(s) = 0 }
mixed              = { s : n_C(s) > 0 and n_D(s) > 0 }
```

with the mean confidence change and `n` reported for each family (null when the family is empty).

**Revision-direction consistency.** With signed weights `+2/+1` for confirming strong/weak and
`−2/−1` for disconfirming strong/weak:

```
W(s) = Σ selected options w(option)          netEvidenceStrength  in [−3, +3]
consistent(s) = (Δc(s) > 0 and W(s) > 0) or (Δc(s) < 0 and W(s) < 0)
```

`consistent(s)` is undefined (`null`) when `W(s) = 0` (a strong-confirming + strong-disconfirming
pair, or weak + weak) and is `false` when `Δc(s) = 0` while `W(s) ≠ 0`.
`revisionDirectionConsistent / revisionDirectionN` reports the count of `true` over the scenarios
with a defined value. This is a sign-agreement description, not an accuracy score.

**Evidence evaluation.** Each evaluated selection yields a rating `e ∈ {1,2,3,4,5}` with its
direction and authored strength. For any subset (all ratings, strong only, weak only):

```
mean_C  = mean of e over ratings of confirming items   (n_C ratings)
mean_D  = mean of e over ratings of disconfirming items (n_D ratings)
δ       = mean_C − mean_D                              (null unless both n > 0)
```

`δ_adj` (`strengthAdjustedDifference`) is the equal-weight mean of the available within-strength
differences `δ_strong`, `δ_weak`; `strengthAdjustedN` is the number of ratings in the strata that
contributed. Ratings of different authored strength are never compared with each other: if a
participant never inspects a disconfirming item of one strength, that stratum is undefined rather
than imputed.

**Data-quality flags (nine).**

| Flag | Condition |
|---|---|
| `insufficientData` | no analysed scenario (`k = 0`) |
| `incompleteSession` | fewer than 24 main responses |
| `missingPayload` | at least one `missingPayload` response |
| `inconsistentPayload` | at least one `inconsistentPayload` response |
| `invalidResponse` | at least one `invalidResponse` response |
| `invalidSelectionSequence` | at least one invalid selection sequence |
| `fixedConfidence` | `k ≥ 1` and every analysed scenario has `Δc = 0` |
| `fastGuessing` | median reaction time of validly parsed main responses `< 1000` ms |
| `protocolHashMismatch` | supplied session protocol hash ≠ protocol hash |

The median for `fastGuessing` is taken over all validly parsed main responses (all phases, excluding
those with an error code; fast responses are retained, so an all-fast session raises the flag).

## 15. Known limitations

- **Task-level and session-level only.** Four scenarios with two selections each cannot estimate a
  stable individual difference. No reliability coefficient, factor structure, norm or cut-off
  exists for this implementation; no diagnostic or ability claim is made.
- **Selection preference is not bias by itself.** With a well-supported prior, inspecting
  confirming evidence can be rational information choice (Klayman & Ha, 1987). The task does not
  distinguish a confirmation preference from rational selection and must not be read as doing so.
- **Only three of the confirmation-related constructs are touched.** Information seeking,
  evaluated diagnosticity and confidence revision are recorded; biased interpretation, biased
  updating against a normative posterior, and motivated reasoning are not measured.
- **Authored strength is ordinal.** Two levels (strong/weak) are not a calibrated likelihood ratio;
  the evaluation comparison is matched on the authored level, not on a quantitative diagnostic
  value, and the "strength-adjusted" difference assumes the two levels can be averaged with equal
  weight.
- **Ordinal ratings treated as interval.** Mean ratings on the 1–5 scale and their differences are
  reported as descriptive summaries; no ordinal model is fitted.
- **Scenario-level exclusion is all-or-nothing.** One bad response removes the scenario's two
  selections, two evaluations and one confidence change from all aggregates (up to 25% of a
  four-scenario session). This is deliberate, but it makes session-level metrics more sensitive to
  single corrupt records than R02's step-level partial scoring.
- **Data-quality counters span excluded scenarios.** `tooFast` is counted at response level before
  scenario assembly, so fast responses in a scenario later excluded for an invalid selection
  sequence still increment it. `fastGuessing`'s median also mixes phases (confidence, selection,
  rating) and validly parsed responses from scenarios that may later be excluded.
- **Fixed option order.** v1.0.0 presents the four options in one authored order for every
  participant; position effects in selection are not counterbalanced.
- **Matched-strength pairs and non-zero net evidence are mutually exclusive within one scenario.**
  With four options (strong/weak × confirming/disconfirming) and a budget of two, the only
  strength-matched pairs are strong-confirming + strong-disconfirming and weak-confirming +
  weak-disconfirming, and both cancel to net 0. Selecting a net-nonzero pair always mixes
  strengths. `strengthAdjustedDifference` and `directionConsistent` can therefore both become
  defined across different scenarios of a session, but never within the same scenario.
- **Excluded-scenario display values are not range-checked.** The per-scenario row may carry an
  out-of-range initial/final answer for display purposes; those values are never used in any
  metric.
- **No inferential statistics.** No confidence interval, bootstrap, p-value or effect-size test is
  computed in v1.0.0 (`bootstrapResamples = 0`); hypotheses in §4 await a pooled analysis.
- **Persian content not validated.** Scenario wording and the Persian translation are authored,
  not independently validated.
- **Protocol-hygiene caveat.** The catalogue version is a hashed parameter; editing scenario text
  without incrementing `scenarioCatalogVersion` leaves the protocol identity unchanged.

## 16. References and their exact relevance

These are paradigm and background sources. **None is a validation study of this implementation.**

1. **Nickerson, R. S. (1998).** Confirmation bias: A ubiquitous phenomenon in many guises.
   *Review of General Psychology, 2*(2), 175–220.
   *Relevance:* the review separates hypothesis-testing, information-search, interpretation and
   memory guises; used to define the three dimensions separately and to state what this task does
   not measure.
2. **Wason, P. C. (1960).** On the failure to eliminate hypotheses in a conceptual task.
   *Quarterly Journal of Experimental Psychology, 12*(3), 129–140.
   *Relevance:* the 2–4–6 task established the paradigm of testing hypotheses with a
   confirmation-oriented search; motivates offering neutral evidence options under a fixed budget
   rather than revealing all evidence.
3. **Klayman, J., & Ha, Y.-w. (1987).** Confirmation, disconfirmation, and information in
   hypothesis testing. *Psychological Review, 94*(2), 211–228.
   *Relevance:* shows that a positive-test tendency can be normatively appropriate depending on the
   hypothesis space; used to justify reporting selection proportions without a "biased" label and
   to frame the rational-selection limitation.
4. **Lord, C. G., Ross, L., & Lepper, M. R. (1979).** Biased assimilation and attitude
   polarization: The effects of prior theories on subsequently considered evidence. *Journal of
   Personality and Social Psychology, 37*(11), 2098–2109.
   *Relevance:* demonstrates that identical mixed evidence is evaluated differently depending on
   prior beliefs; motivates measuring evaluation as a separate dimension and controlling it for
   authored strength.
5. **Hart, W., Albarracín, D., Eagly, A. H., Brechan, I., Lindberg, M. J., & Merrill, L. (2009).**
   Feeling validated versus being correct: A meta-analysis of selective exposure to information.
   *Psychological Bulletin, 135*(4), 555–588.
   *Relevance:* meta-analytic evidence for a general preference for confirming information, with
   moderators; motivates the opportunity-adjusted selection-rate indices and the caution that the
   effect is not uniform.
6. **Kunda, Z. (1990).** The case for motivated reasoning. *Psychological Bulletin, 108*(3),
   480–498.
   *Relevance:* defines motivated reasoning as directionally biased inference; used to state that
   this task does not measure it and to keep the "reasoning" dimension out of the selection index.
7. **Jonas, E., Schulz-Hardt, S., Frey, D., & Thelen, N. (2001).** Confirmation bias in sequential
   information search after preliminary decisions: An expansion of dissonance theoretical research
   on selective exposure to information. *Journal of Personality and Social Psychology, 80*(4),
   557–571.
   *Relevance:* shows that selective exposure appears in the sequence in which evidence is
   requested; motivates recording selection order and the first-selection index.

---

## 17. Implementation conformance and provenance

| Documented item | Implementation | Guard |
|---|---|---|
| id `R03`, version/scoring `1.0.0`, domain reasoning | `ConfirmationBiasProtocol` | `ConfirmationProtocolTest` |
| 6 / 6 / 24 block trial counts, 36 total | `ConfirmationBiasProtocol` constants | `ConfirmationProtocolTest`, `ConfirmationGeneratorTest` |
| condition counts INITIAL 4 / SELECT 8 / EVAL 8 / FINAL 4 | `DesignSpec.conditionCounts` | `ConfirmationProtocolTest`, `R03RegistryTest` |
| 2 confirming + 2 disconfirming, 1 strong + 1 weak per direction | `ConfirmationScenario` init + catalogue | `ConfirmationScenarioTest` |
| fixed authored option order | `ConfirmationScenarios.scenario` | `ConfirmationScenarioTest` |
| payload `v1` format and balance validation | `ConfirmationPayload` | `ConfirmationScenarioTest` |
| phase cycle INITIAL → SELECT → EVAL → SELECT → EVAL → FINAL | `ConfirmationTrialGenerator` | `ConfirmationGeneratorTest` |
| SHA-256 selection and ordering | `ConfirmationTrialGenerator` | `ConfirmationGeneratorTest` |
| exclusions, formulas, nine flags | `ConfirmationAnalysis` | `ConfirmationAnalysisTest` |
| registry entry `R03` / `R03.confirmationbias.v1` | `ObserverExperiments` | `R03RegistryTest` |

Persistence path (implemented): `ConfirmationTrialGenerator` → `Stimulus.confirmation` →
`ExperimentEngine.submit` encodes the payload once → `TrialResponse.stimulusPayload` → Room
`trial_responses.stimulus_payload` (unchanged schema) → `ConfirmationAnalysis.analyze` decodes the
stored payload.

Runner and results (implemented): `RunnerViewModel` carries the session's answers in
`RunnerUiState.answers`, so the R03 selection screen can show the remaining options and the
final screen the inspected evidence without re-deriving anything from trial text;
`ConfirmationStimulusScreen` routes the four phases by `ConfirmationTrial.phase` and never reads
`direction` or `strength`. `ConfirmationResultsSection` renders only fields of
`ConfirmationMetrics`; the legacy correct/incorrect trial table is suppressed for R03 as it is for
R02. Home row `08` and the `runner?experimentId=R03` route use the existing navigation path.
Every number on the results screen is a descriptive field of `ConfirmationMetrics`; no
significance value, confidence interval or bias score is displayed because none is computed.
