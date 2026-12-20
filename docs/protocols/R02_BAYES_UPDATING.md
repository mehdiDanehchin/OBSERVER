# R02 — Bayesian Updating

Protocol `1.0.0` · scoring `1.0.0` · experiment id `R02` · domain: reasoning · status: implemented and device-verified, not psychometrically validated

## 1. Construct

R02 measures **sequential belief updating**: how a person revises a probability estimate as
evidence arrives one item at a time. It is deliberately distinct from R01, which asks for a
single posterior from a base rate and one diagnostic result. In R02 the same hypothesis is
revisited after every evidence item, so the task records a trajectory rather than one choice.

The measure is task-level. It is not a measure of general intelligence, numeracy, rationality
as a trait, or clinical status, and it must not be reported as one.

## 2. Paradigm and sources

The design follows the Bayesian updating literature and the finding that people often update
less than a normative model prescribes. The medical/screening cover stories follow the
base-rate and diagnostic-inference tradition; the order and conservatism findings motivate
collecting an estimate after each item rather than only at the end.

- Bayes, T. (1763). An essay towards solving a problem in the doctrine of chances.
  *Philosophical Transactions of the Royal Society of London, 53*, 370–418.
- Phillips, L. D., & Edwards, W. (1966). Conservatism in a simple probability inference task.
  *Journal of Experimental Psychology, 72*(3), 346–354.
- Peterson, C. R., & Beach, L. R. (1967). Man as an intuitive statistician.
  *Psychological Bulletin, 68*(1), 29–46.
- Edwards, W. (1968). Conservatism in human information processing. In B. Kleinmuntz (Ed.),
  *Formal representation of human judgment* (pp. 17–52). Wiley.
- Hogarth, R. M., & Einhorn, H. J. (1992). Order effects in belief updating: The
  belief-adjustment model. *Cognitive Psychology, 24*(1), 1–55.
- Gigerenzer, G., & Hoffrage, U. (1995). How to improve Bayesian reasoning without instruction:
  Frequency formats. *Psychological Review, 102*(4), 684–704.

No citation here is a validation study of this implementation, and none is presented as one.

## 3. Materials

Each scenario declares:

| Field | Meaning |
|---|---|
| hypothesis / alternative | the two mutually exclusive states, in Persian and English |
| context | the cover story |
| prior | `P(H)` before any evidence, in `(0, 1)` |
| evidence | an ordered list of two items; each carries text and `P(E\|H)` / `P(E\|¬H)` |

Everything displayed is derived from those values: the evidence probability sentence, the
normative posterior path and the results explanation. Wording cannot contradict the numbers.

**Conditional independence is explicit.** The instructions and every scenario explanation state
that the evidence items are conditionally independent given the hypothesis. This is the
assumption under which multiplying likelihood ratios is the correct normative update. The task
does not silently assume independence.

## 4. Normative calculation

For one item:

```
P(H|E) = P(E|H)·P(H) / ( P(E|H)·P(H) + P(E|¬H)·(1 − P(H)) )
```

For a sequence `E1…En`:

```
P(H|E1…En) = sigmoid( logit(P(H)) + Σ ln P(Ei|H)/P(Ei|¬H) )
```

The implementation uses the log-odds form. It is algebraically the same as multiplying
likelihood ratios, avoids intermediate rounding, and remains stable for strong evidence. A zero
likelihood under one hypothesis yields 0 or 1; a sequence impossible under **both** hypotheses is
rejected. The only rounding is the final whole-percentage conversion, `roundToInt`, applied once.

There is one calculation path, `BayesMath`, used by the generator, the stored payload, the
analysis and the results explanation. No expected posterior is hard-coded in a test or in the
scenario catalogue.

## 5. Design

| Item | Value |
|---|---|
| Practice | 4 steps: one fixed increasing scenario, one fixed decreasing scenario |
| Readiness | 2 steps: one fixed mixed scenario |
| Main | 12 steps: 6 scenarios × 2 evidence items |
| Main families | 2 `INCREASING`, 2 `DECREASING`, 2 `MIXED` scenarios; 4 steps per family |
| Catalogue | 3 scenarios per family in the pool; 2 drawn per family per session |
| Selection | `SHA-256(seed|select|scenarioId)` rank |
| Scenario order | hash-ranked backtracking so adjacent scenarios never share a family |
| Answer format | slider, whole percentages 0–100 in steps of 5 |
| Feedback | none during the task |

Each step is one trial. The trial carries only the evidence revealed so far
(`evidence.take(stepIndex)`), so future evidence cannot leak through the model or the UI. The
same physical scenario occupies two consecutive trials, and the participant's previous estimate
is shown on step 2.

Two steps is the minimum sequence that distinguishes updating from a one-shot judgement: it
allows a direction change in `MIXED` items and a consistent direction in the other two families.
Twelve main steps keep the session length comparable to R01 without introducing fatigue-driven
noise from a longer run.

## 6. Scoring and metrics

Analysed only from `MAIN` responses with a decodable, catalogue-consistent payload:

- **Mean absolute error** — mean `|estimate − normative|` in percentage points.
- **Final posterior error** — mean absolute error at the last step of each complete scenario.
- **Directional updating accuracy** — share of successive steps where the estimate moved in the
  same direction as the normative posterior.
- **Initial prior deviation** — mean `|first estimate − prior|`. This indexes movement away from
  the anchor, not accuracy.
- **Family summaries** — mean error and final error per `INCREASING` / `DECREASING` / `MIXED`.
- **Scenario paths** — every step's estimate, normative posterior, absolute error and direction.

Exclusions, in order: `missingPayload`, `inconsistentPayload`, `invalidResponse`, then
`tooFast` for reaction-time purposes only (a fast estimate still counts for estimation error).
A stored payload is consistent only when its scenario, family, prior, evidence probabilities,
step metadata and posterior agree with the recomputed value and the shipped catalogue. The
answer key is checked against the recomputed full-precision percent; the stored posterior is an
exact round-tripping audit value, not a second answer key.

## 7. Data-quality flags

`insufficientData`, `incompleteSession`, `missingPayload`, `inconsistentPayload`,
`invalidResponse`, `fixedEstimate` (the estimate never changes within a scenario),
`fastGuessing` (median response time below 1,000 ms), `protocolHashMismatch`.

## 8. What this task does not claim

- No reliability coefficient has been measured for this implementation.
- No factor structure, norm group, cut-off, diagnosis or intelligence estimate is produced.
- Twelve main steps describe one session; they do not establish a stable individual trait.
- The Persian wording and the number sets have not been independently validated.
- A percentage slider may invite a different strategy from natural-frequency formats.
- The conditional-independence assumption is stated, not verified for a participant; if a
  participant rejects it, the normative posterior need not match their belief.
