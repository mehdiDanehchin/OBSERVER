# OBSERVER — Scientific Status

Status date: 2026-12-20
Evidence level: **L0 — implementation based on published paradigms; not validated**

> [!WARNING]
> OBSERVER is **not** a validated psychometric instrument. No expert review, usability pilot,
> reliability study, validity study, population norms or independent replication is documented.
> Results must not be used for diagnosis, IQ/personality assessment, or clinical, educational or
> employment decisions.

> [!IMPORTANT]
> Three critical scientific findings from the independent scientific-integrity review remain
> unresolved: `AUD-C01` (governing-specification conflicts), `AUD-C02` (P04 stimulus contrast and
> theme-dependent background), and `AUD-C03` (P04 readiness gate/feedback declared but not
> executed). No fix has been approved or implemented.

## Evidence ladder and current position

| Level | Meaning | Status |
|---|---|---|
| L0 | Implementation of a published paradigm; claim limited to “based on paradigm X” | **Current level** |
| L1 | Expert review + pilot | Not achieved |
| L2 | Reliability + preliminary validity | Not achieved |
| L3 | Validation with norms for a defined population/context | Not achieved |
| L4 | Independent replication | Not achieved |

Software correctness, passing tests, a successful build, device runs and protocol documents do not
raise the evidence level.

## Experiment-specific evidence status

| ID | Implemented task | Evidence | Principal scientific caveats |
|---|---|---|---|
| P01 | Stroop | L0 | Session-level descriptive metrics; stimulus/background and statistical-gate limitations; no validation. |
| P02 | Feature visual search | L0 | Feature-only task; governing feature+conjunction design not implemented (`AUD-C01`); no validation. |
| P03 | Red-circle signal detection | L0 | Different paradigm from the governing Gabor/noise design; no mask, difficulty levels or beta (`AUD-C01`); no validation. |
| P04 | Colour change detection | L0 | Unresolved critical contrast/background (`AUD-C02`) and readiness gate/feedback (`AUD-C03`) defects; no validation. |
| P05 | Attentional capture | L0 | Approved 2×2 design and no-upper-cutoff decision; roadmap window conflict (`AUD-C01`); no validation. |
| R01 | Base rate | L0 | No natural-frequency response format or format-effect metric (`AUD-C01`); no validation. |
| R02 | Bayesian updating | L0 | Different design and missing specified metrics (`AUD-C01`); no validation. |
| R03 | Confirmation-biased evidence selection | L0 | No Wason task; fixed option order/position confound; different design (`AUD-C01`); no validation. |

## Known scientific limitations

- **Timing is not hardware-validated.** Presentation timestamps come from a `Choreographer` frame
  callback; this is not proof that stimulus pixels reached the display. No photodiode or
  high-speed-camera study exists. Device display, refresh rate, input latency and viewing distance
  affect reaction times.
- **Protocol hashes are incomplete.** Key stimulus/scenario content (for example P04 palette, P01
  font/background/words, R01–R03 scenario wording) is not content-hashed; changing such content
  without a version bump can preserve protocol identity.
- **Statistical gates vary.** Some indicators can be displayed below documented minimum-sample
  gates, and several indicators have no confidence interval.
- **Consent/ethics limitations.** Consent is stored locally with version and timestamp; full consent
  text, withdrawal/erase-all, optional research-data donation and an age gate are not implemented.
  No ethics/IRB approval evidence exists.
- **Language/stimulus validation.** Persian instructions, scenarios and stimuli are not
  participant-validated; colour-vision deficiency may affect performance.
- **No diagnostic or trait claims.** One session does not establish a stable trait, ability or
  diagnosis; no norms, percentiles or composite scores are produced.

## Open scientific audit findings

| ID | Finding | Current disposition | Required next step |
|---|---|---|---|
| AUD-C01 | Unreconciled conflicts between governing Super Prompt/roadmap designs and implemented P02/P03/P04/R01/R02/R03 protocols; P05 roadmap 4000 ms vs approved D14 no-upper-cutoff | **Expert review required** | Governance/scientific decision per experiment: amend the governing specification or revise protocols/implementations; record approval and version. |
| AUD-C02 | P04 theme-dependent background with a 9-colour palette including black/white; black ~1.09:1 on default dark; six colours <3:1 on light; effective set size and accuracy/d′/K biased | **Expert review required** | Expert/colour-vision review and pilot; choose fixed background/validated palette; bump P04 protocol version; re-pilot. |
| AUD-C03 | P04 protocol 1.1.0 declares a 60% readiness gate, practice repeat, feedback and hashed threshold; none implemented or hashed | **Decision ready; no decision approved or implemented** | Protocol owner/scientific lead chooses: implement the documented gate/feedback/repeat, correct the protocol to gate-free readiness, or retain with documented rationale; version/hash update. |

The audit also identified major and moderate findings (for example timing origin, response-enable
race, pause semantics, protocol identity content, results copy, consent/withdrawal). The public
disclosures here focus on the critical unresolved findings; the project owner maintains a separate
decision record.

## External review requirements

Before stronger claims:

1. Cognitive/experimental-design expert review of every protocol, especially the `AUD-C01` designs.
2. Measurement/psychometrics review of metrics, denominators, confidence intervals and gates.
3. Persian/English content and cultural-equivalence review.
4. Timing/device review and photodiode/high-speed-camera validation.
5. Ethics/IRB review of consent, withdrawal, research-data donation and age policy.

## Pilot and validation requirements

- **Usability/comprehension pilot:** required before an L1 claim; covers comprehension, completion,
  missing data, exclusions, ceiling/floor and qualitative issues.
- **Timing validation:** required before frame-accurate timing claims; report bias and limits of
  agreement against a hardware reference, not just “the callback works”.
- **Reliability:** test–retest/ICC, split-half/internal consistency, SEM/MDC as appropriate.
- **Preliminary validity:** convergent/discriminant evidence, content validity from expert review,
  criterion evidence only where a credible criterion exists.
- **Population validation:** required before norms/percentiles; no norms are currently produced.
- **Independent replication:** required before any L4 claim.

Sample sizes and statistical thresholds for these studies must be justified by the scientific owner
and expert/statistical review; they are not established by this repository.

## Conditions required before stronger claims

1. The three critical findings are resolved through recorded scientific decisions.
2. Protocol/scoring versions and historical-session compatibility are documented.
3. Expert review and content review are complete.
4. A usability pilot and timing validation are complete with reported methods and results.
5. Reliability and preliminary validity evidence are collected and reported with uncertainty.
6. Ethics/consent requirements for the intended research setting are satisfied.

Until then, use the app only as an early-stage research and engineering prototype.
