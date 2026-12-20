# R01 — Base Rate Task

Protocol `1.0.0` · scoring `1.0.0` · experiment id `R01` · domain: reasoning · status: implemented, not validated

## 1. Construct

The task measures how a person combines a **population base rate** with **diagnostic evidence**
when judging the probability that a specific case belongs to a category. The behaviour of interest
is *base-rate neglect*: judging by the test's sensitivity while ignoring how rare the condition is.

This is a task-level measure of Bayesian integration on medical/screening-style cover stories. It
is **not** a measure of general intelligence, numeracy, educational attainment or "rationality" as
a trait, and it must not be reported as one.

## 2. Paradigm and sources

The design follows the base-rate literature. The cover-story format (a positive diagnostic test
for a rare condition) is the medical version introduced by Casscells and colleagues; the general
finding that base rates are underweighted relative to case evidence is from Kahneman and Tversky;
the natural-frequency explanation format is from Gigerenzer and Hoffrage; the debate about whether
the effect reflects a fundamental bias or a format/representation effect is from Cosmides and
Tooby and from Bar-Hillel.

- Tversky, A., & Kahneman, D. (1974). Judgment under uncertainty: Heuristics and biases. *Science, 185*(4157), 1124–1131.
- Kahneman, D., & Tversky, A. (1973). On the psychology of prediction. *Psychological Review, 80*(4), 237–251.
- Casscells, W., Schoenberger, A., & Graboys, T. (1978). Interpretation by physicians of clinical laboratory results. *New England Journal of Medicine, 299*(18), 999–1001.
- Gigerenzer, G., & Hoffrage, U. (1995). How to improve Bayesian reasoning without instruction: Frequency formats. *Psychological Review, 102*(4), 684–704.
- Cosmides, L., & Tooby, J. (1996). Are humans good intuitive statisticians after all? *Cognition, 58*(1), 1–73.
- Bar-Hillel, M. (1980). The base-rate fallacy in probability judgments. *Acta Psychologica, 44*(3), 211–233.
- Eddy, D. M. (1982). Probabilistic reasoning in clinical medicine. In *Judgment under uncertainty: Heuristics and biases* (pp. 249–267). Cambridge University Press.

No citation here is a validation study of *this* implementation, and none is presented as one.

## 3. Materials

Each trial is one scenario. A scenario declares:

| Field | Meaning |
|---|---|
| `prevalence` | `P(H)` — the share of the population with the condition |
| `sensitivity` | `P(E\|H)` — the share of affected people the test flags |
| `falsePositiveRate` | `P(E\|¬H)` — the share of unaffected people the test falsely flags |
| vignette, condition | the cover story, in Persian and English |
| sources | the references that support the paradigm |

Everything else is derived: the prompt, the population line, the test line, the four options, the
normative answer and the explanation. Wording therefore cannot contradict the arithmetic.

## 4. Normative answer

For a positive test result:

```
P(H|E) = P(E|H)·P(H) / ( P(E|H)·P(H) + P(E|¬H)·(1 − P(H)) )
```

The correct option is `round(100 · P(H|E))`. Options are whole percentages, and the set is
constructed so that no two are closer than six points. The canonical example — 1% prevalence, 95%
sensitivity, 5% false-positive rate — has a posterior of 16.1%, so the answer is **16%**, not 95%.

## 5. Two families, and why both are needed

| Family | Prevalence | Options | Effect of base-rate neglect |
|---|---|---|---|
| `CONFLICTING` | low (0.1%–4%) | posterior, **sensitivity (trap)**, complement, false-positive rate | choosing the sensitivity is wrong by a wide margin |
| `ALIGNED` | high (25%–60%) | posterior, complement, false-positive rate, neutral 50% | the sensitivity trap is **not shown**; the posterior is the highest option |

`CONFLICTING` items are where neglect is detectable. `ALIGNED` items are the control that keeps a
simple strategy from winning: a participant who always picks the largest number is right on
aligned items and wrong on conflicting ones, which yields the diagnostic dissociation rather than
a high score. A participant who always picks the smallest number fails both.

Because aligned items omit the sensitivity, the two families measure the same construct from
opposite directions instead of testing a single response bias.

## 6. Design

| Item | Value |
|---|---|
| Practice | 3 trials, fixed order, same for everyone |
| Readiness | 2 trials, fixed order |
| Main | 12 trials: 6 `CONFLICTING`, 6 `ALIGNED` |
| Max run of one family | 2 |
| Catalogs | 8 conflicting + 8 aligned in the pool; 6 per family drawn per session |
| Selection | `SHA-256(seed\|select\|scenarioId)` rank, first 6 per family |
| Option order | `SHA-256(seed\|option\|scenarioId\|value)` rank |
| Answer format | one of four whole-percentage options |
| Feedback | **none** during practice, readiness or main |

Selection and option order are hash orders, not a pseudo-random stream, so a session is
reproducible on any JVM and any Kotlin version, and the stored record contains the exact option
order that was shown.

**Feedback rule.** No item-level correctness feedback is given. The paradigm is administered
without feedback so that answers reflect prior beliefs rather than learned item-specific mappings;
the full explanation for every scenario appears on the results screen. This is a design decision,
not an omission.

## 7. Scoring

Analysed only from main trials with a decodable, internally consistent payload:

- **Accuracy overall** — correct / accuracy-eligible, with a Wilson 95% interval.
- **Accuracy by family** — `CONFLICTING` and `ALIGNED` separately.
- **Base-rate neglect rate** — on conflicting trials, the share of answers equal to the
  sensitivity option. The sensitivity is never the normative answer on those items.
- **Integration gap** — aligned accuracy minus conflicting accuracy. A large gap means answers
  track the evidence rather than the base rate.
- **Median response time** — valid responses slower than 1,000 ms; there is no upper cutoff.

Exclusions, in order: `missingPayload`, `inconsistentPayload`, `invalid`, then `tooFast` for
reaction time only (a fast answer still counts for accuracy). A consistency check recomputes the
posterior and the full option set from the stored rates, so a tampered or stale record cannot be
scored.

## 8. Data-quality flags

`insufficientData`, `incompleteSession`, `missingPayload`, `inconsistentPayload`, `lowAccuracy`
(at or below 25% chance), `ceilingAccuracy`, `responseBias` (one option above 60%),
`fastGuessing` (median below 1,500 ms), `protocolHashMismatch`.

## 9. What this task does not claim

- No reliability coefficient is reported; none has been measured for this implementation.
- No factor structure, no norm group, no cut-off, no diagnosis, no intelligence estimate.
- 12 main trials are enough for a session-level description, not for a stable individual trait.
- The Persian wording and the number sets have not been independently validated; scenario content
  is fixed per protocol version and hashed through its catalogue version parameter.
- Numeric percentage options may invite a different strategy than natural-frequency options; the
  explanation uses frequencies, but the response format is numeric. This is a deliberate
  trade-off and a known limitation.
