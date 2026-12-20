# R03 — Analysis audit

Scope: `experiments/confirmationbias/src/main/kotlin/com/observer/experiments/confirmationbias/ConfirmationAnalysis.kt`
and `ConfirmationPayload.decode` in `core/model/.../Confirmation.kt`. The audit traces each metric
from responses to output, checks denominators, empty and degenerate inputs, and whether excluded
scenarios can influence aggregate metrics. It is a code-and-test audit; the UI was subsequently
implemented and device-verified as recorded in `R03_IMPLEMENTATION_REPORT.md`.

Result: **no production defect found; five test defects fixed.** The five failures in the previous
run were incorrect expectations or a malformed fixture, not analysis errors (see §5).

## 1. What the analysis receives and how it groups

- Input: `List<TrialResponse>` for one session; only `block == MAIN` is analysed (sorted by
  `trialIndex`); practice count is reported, never scored.
- Each main response is decoded, checked against the shipped catalogue and answer range, and
  classified (`Classified`). Classification order: decode → catalogue consistency → validity and
  answer range → selection syntax → reaction time.
- Responses are grouped by `scenarioId` (payload id, falling back to `stimulusWord` when the
  payload is missing). A scenario is scored only when all six responses are present, error-free and
  ordered; otherwise it is an excluded outcome (or `incompleteScenario` when short).

## 2. Verification matrix

| Required check | Verified behaviour | Evidence |
|---|---|---|
| Selection counts and rates | `confirmingSelected`/`disconfirmingSelected` count selected options by authored direction; per-scenario rate divides by the two available options in that direction; session rate is the mean of scenario rates; counts equal `k × 2` for fully analysed sessions | `a confirming session…`, `a mixed selection…`, `a disconfirming session…` |
| Opportunity-adjusted difference / share | per-scenario `Δ = r_C − r_D ∈ [−1, 1]`; session `Δ̄` is the mean over analysed scenarios; `confirmationShare` is pooled `Σn_C / Σ(n_C+n_D)`; `Δ̄ = 0` for mixed, `+1` for confirming-only, `−1` for disconfirming-only | same three tests |
| First-selection analysis | `firstSelectionConfirming` counts round-1 confirming directions; `firstSelectionN = k` | same tests (`4/4`, `4/4`, `0/4`) |
| Selection-order patterns | `orderPattern` is `C`/`D` per round in selection order; session map counts each pattern (`CC`, `CD`, `DD` asserted) | same tests |
| Strong vs weak evaluation | overall, `STRONG` and `WEAK` summaries each carry `n`, mean per direction and `difference` (null unless both sides have ratings); `strengthAdjustedDifference` averages only within-strength differences; mixed-strength pairs are never compared | `evaluation overall compares…`, `ratings of different strength are never adjusted…` |
| Initial / final confidence | means over analysed scenarios, `confidenceN = k`, `revisionUp/Down/Unchanged` sum to `k` | `a confirming session…`, `a fixed confidence…` |
| Confidence change by evidence type | families `confirmingOnly`, `disconfirmingOnly`, `mixed` are disjoint and cover all analysed scenarios; means and `n` reported per family | `a confirming session…` (`n=4` confirming-only, `20.0`), `a mixed selection…` (`mixedN=4`, `5.0`), `a disconfirming session…` (`n=4`, `−20.0`) |
| Revision-direction consistency | `netEvidenceStrength` sums signed weights (+2/+1/−2/−1); `directionConsistent` requires same sign of change and net evidence, is `null` when net = 0, `false` when change = 0 with non-zero net; count/N excludes the null cases | `a confirming session…` (`4/4`), `a mixed selection…` (`0` defined), `a disconfirming session…` (`4/4`) |
| Missing payload exclusion | one undecodable response excludes its whole scenario; `missingPayload = 1`, flag raised, `analysedScenarios = 3`, remaining metrics from three scenarios only | `a missing payload excludes…` |
| Inconsistent payload exclusion | wrong phase/condition, wrong option order or tampered strength is `inconsistentPayload`; decodable but unbalanced record is rejected by `decode` | `a payload that contradicts…`, `a tampered option list…`, payload decode tests |
| Invalid response exclusion | invalid validity flag, confidence outside 0–100, rating outside 1–5 → `invalidResponse`; scenario excluded | `an invalid response…`, `out of range…` |
| Too-fast handling | `tooFast` counts validly parsed main responses below 1,000 ms and does **not** remove them from metrics; `fastGuessing` uses the median of those validly parsed responses | `fast responses are counted…` |
| Per-scenario analysis | outcomes sorted by scenario id; excluded outcomes carry code, availability, no selections, zero counts, `complete = false`; excluded scenario contributes nothing to aggregates or evaluations | `scenarios are reported in a stable order…`, `a missing payload…` |
| Nine quality flags | `insufficientData`, `incompleteSession`, `missingPayload`, `inconsistentPayload`, `invalidResponse`, `invalidSelectionSequence`, `fixedConfidence`, `fastGuessing`, `protocolHashMismatch` — each has a triggering test | analysis tests incl. `empty input…`, `practice-only…`, `too few main responses…`, `protocol hash mismatch…` |

## 3. Edge cases checked

- **Empty input** — `presentedMain = 0`, `analysedScenarios = 0`, `insufficientData = true`, all
  rates/means/differences `null`, no exception (`empty input is explicit…`).
- **Practice-only input** — six practice responses, zero main: no metrics, `insufficientData` and
  `incompleteSession` raised (`practice-only…`).
- **Short session** — six main responses = one complete scenario: one analysed scenario,
  `incompleteSession` true, no exclusion error (`too few main responses…`).
- **Partial scenario** — five of six responses: `incompleteScenario = 1`, not counted in
  `exclusions.total`, remaining three scenarios analysed (`an incomplete scenario…`).
- **Invalid selection sequences** — repeated option and option id not among the four: scenario
  excluded, `invalidSelectionSequence = 1`, other scenarios untouched (`selecting the same option
  twice…`, `selecting an option that was never offered…`).
- **Denominators** — every analysed scenario has exactly 2 confirming and 2 disconfirming options
  (catalogue invariant + payload balance check), so rates always have denominator 2 and no division
  by zero is possible; `confirmationShare` is null only when no selection exists.
- **Contamination by excluded scenarios** — excluded outcomes have `selections = emptyList()`;
  `ratedItems` is built from `results.flatMap { it.selections }`, so an excluded scenario adds no
  evaluation ratings; selection, confidence, order and evaluation aggregates use only
  `outcome.exclusion == null`. Asserted in the missing-payload and duplicate-selection tests
  (3/3 selection counts and 3/3 evaluation `n` after one scenario is lost).
- **Tampered payload targeting another scenario** — a payload whose `scenarioId` differs from the
  response `stimulusWord` is `inconsistentPayload`; the response is grouped under the payload id
  and both affected groups are excluded. This is a corrupt-record edge, not a scoring path.
- **Duplicate full scenario** (12 responses for one id) — fails the exact-shape check and is
  excluded as `invalidSelectionSequence`.

## 4. Statistical limitations (explicit)

1. **Descriptive only.** No confidence interval, bootstrap, p-value or effect size is computed
   (`bootstrapResamples = 0`). n = 4 scenarios per session; rates are multiples of 0.5 per
   scenario and means of four values.
2. **Ordinal ratings as interval.** 1–5 ratings are averaged; no ordinal or mixed model is used.
3. **Strength is ordinal, two levels.** `δ_adj` gives equal weight to the strong and weak strata
   regardless of how many ratings each contains; if a stratum lacks one direction it is undefined
   and excluded from the mean. Non-random missingness (e.g. a participant who never inspects
   disconfirming evidence) is therefore structural, not imputable.
4. **All-or-nothing scenario exclusion.** One bad response removes up to two selections, two
   ratings and one confidence change (up to 25% of main data). This avoids mismatched denominators
   but makes session metrics more fragile than R02's step-level partial scoring.
5. **Response-level data-quality counters span excluded scenarios.** `tooFast` counts validly
   parsed responses before scenario assembly; fast responses in a scenario later excluded for a
   sequence error still count. Locked by test `fast responses in a scenario excluded for sequence…`.
6. **`fastGuessing` median mixes phases** (confidence slider, selection tap, rating tap) and
   includes responses from later-excluded scenarios; a median below 1,000 ms is a heuristic, not a
   validated effort check.
7. **`directionConsistent` is a sign agreement**, not accuracy: it ignores magnitude and treats an
   unchanged confidence as inconsistent whenever selected evidence has a non-zero net weight. It
   does not account for the participant's prior, so it must not be read as "correct updating".
8. **Selection rate alone cannot distinguish bias from rational choice**; the task does not model
   the hypothesis space or the participant's prior (protocol §15).
9. **Fixed option order** across participants; position effects are not counterbalanced and cannot
   be separated from direction in within-session data.
10. **No reliability/validity evidence**; no norms, cut-offs or clinical interpretation.

## 5. Resolution of the five failing tests

All five were test defects. No production formula, exclusion rule or flag was changed.

| # | Test | Failure | Cause | Resolution |
|---|---|---|---|---|
| 1 | `a missing payload excludes its scenario and raises the flag` | expected 6 confirming, got 3 | Test assumed a confirming-only session, but the helper's default session selects `o1` (confirming) and `o2` (disconfirming) per scenario; with one scenario excluded, 3 scenarios × 1 = 3 is correct | Corrected expectation to 3/3; added assertions that the excluded scenario has no selections, zero counts, and that evaluation `n` is 3/3 (no contamination) |
| 2 | `selecting the same option twice is an invalid sequence` | expected 1 invalid, got 4 | The helper applied the duplicate selection to all four scenarios, so the analysis correctly excluded all four (one count per scenario) | Test now corrupts one scenario's round-2 selection only; expects 1 invalid, 3 analysed, 3/3 counts, excluded scenario empty |
| 3 | `selecting an option that was never offered is an invalid sequence` | expected 1 invalid, got 4 | Same helper-wide mutation as #2: one response-level `invalidSelectionSequence` per scenario | Test now corrupts one scenario's round-1 selection; expects 1 invalid, 3 analysed |
| 4 | `fast responses are counted and stay in the descriptive metrics` | expected 20.0 mean change, got 10.0 | Helper default is initial 50 → final 60 (change 10); the 20.0 value belongs to a different test's 50 → 70 | Corrected to 10.0; added selection-count and `exclusions.total = 0` assertions |
| 5 | `payload decode rejects malformed, unbalanced or out of range records` | expected null, got a payload | The "unbalanced" fixture `o1:CS,o2:CW,o3:DS,o4:DW` is actually balanced (2 confirming with 1 strong + 1 weak, 2 disconfirming with 1 strong + 1 weak) — the decoder was right to accept it | Replaced fixture with a genuinely unbalanced record (`3` confirming + `1` disconfirming) |

Seven tests were added during the audit: a protocol-conformance test class
(`ConfirmationProtocolTest`, 5 tests) that pins every documented design value, and two analysis
tests (`practice-only responses…`, `fast responses in a scenario excluded for sequence…`).

## 6. Audit conclusion and remaining risks

The analysis matches the documented protocol (sections 12–14 of
`docs/protocols/R03_CONFIRMATION_BIAS.md`). Remaining risks are the documented limitations above,
not defects: all-or-nothing scenario exclusion, response-level `tooFast` counting, phase-mixed RT
median, ordinal/interval treatment of ratings, equal-weight strength adjustment, fixed option
order, and the absence of any inferential or psychometric evidence. These are acceptable for a
descriptive L0 vertical slice and are restated in the protocol dossier.
