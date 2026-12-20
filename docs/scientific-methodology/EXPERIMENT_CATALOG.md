# OBSERVER — Experiment Catalog

> [!IMPORTANT]
> Only the eight experiments listed as implemented are registered in the application. Planned
> experiments are not implemented. “Implemented” refers to software and protocol artifacts, not
> scientific validation; every implemented experiment is at evidence level **L0**.

## Implemented experiments (8)

| ID | Name | Domain | Intended construct | Protocol | Module | Evidence |
|---|---|---|---|---|---|---|
| P01 | Stroop Task | Perception | Interference between automatic word reading and ink-colour naming | [P01_STROOP.md](../protocols/P01_STROOP.md) | `:experiments:stroop` | L0 |
| P02 | Visual Search (feature search) | Perception | Search efficiency for feature vs conjunction targets; implemented feature-only | [P02_VISUAL_SEARCH.md](../protocols/P02_VISUAL_SEARCH.md) | `:experiments:visualsearch` | L0 |
| P03 | Signal Detection | Perception | Perceptual sensitivity independent of response bias | [P03_SIGNAL_DETECTION.md](../protocols/P03_SIGNAL_DETECTION.md) | `:experiments:signaldetection` | L0 |
| P04 | Visual Working Memory Change Detection | Memory | Visual working-memory storage/fidelity via one-shot change detection | [P04_CHANGE_DETECTION.md](../protocols/P04_CHANGE_DETECTION.md) | `:experiments:changedetection` | L0 |
| P05 | Attentional Capture | Perception | Cost of an irrelevant salient colour distractor on search | [P05_ATTENTIONAL_CAPTURE.md](../protocols/P05_ATTENTIONAL_CAPTURE.md) | `:experiments:capture` | L0 |
| R01 | Base Rate Task | Reasoning | Use of population base rates with diagnostic evidence | [R01_BASE_RATE.md](../protocols/R01_BASE_RATE.md) | `:experiments:baserate` | L0 |
| R02 | Bayesian Updating | Reasoning | Sequential belief revision in response to evidence | [R02_BAYES_UPDATING.md](../protocols/R02_BAYES_UPDATING.md) | `:experiments:bayes` | L0 |
| R03 | Confirmation Bias (Evidence Selection) | Reasoning | Evidence selection, diagnostic evaluation and confidence revision | [R03_CONFIRMATION_BIAS.md](../protocols/R03_CONFIRMATION_BIAS.md) | `:experiments:confirmationbias` | L0 |

### Implementation summaries

- **P01 Stroop:** 4 colours; congruent/incongruent trials; 12 practice, 8 readiness, 120 main;
  seeded generation, median RT/delta/MAD, Wilson and bootstrap intervals. Protocol 1.0.0,
  scoring 1.0.0.
- **P02 visual search:** red-circle target among green circles; set sizes 6/12/18; 120 main;
  present/absent response; accuracy, median RT and set-size slopes. Protocol 1.0.0, scoring 1.0.0.
  Governing design expects feature+conjunction search; open `AUD-C01`.
- **P03 signal detection:** fixed 12-circle array with red target on present trials; d′, c, rates
  and bootstrap intervals with log-linear correction. Protocol 1.0.0, scoring 1.0.0. Governing
  Gabor/noise design not implemented; open `AUD-C01`.
- **P04 change detection:** set sizes 4/6/8; 12 practice, 8 readiness, 120 main; colour change only;
  accuracy, median RT, d′, c, Cowan's K; protocol 1.1.0, scoring 1.0.0. Critical contrast
  (`AUD-C02`) and readiness (`AUD-C03`) findings open.
- **P05 attentional capture:** 2×2 target present/absent × distractor present/absent; 30 trials per
  cell, 120 main; shape-defined diamond target; capture costs in RT/accuracy/variability; protocol
  1.0.0, scoring 1.0.0. Approved P05 decision register; roadmap window conflict open (`AUD-C01`).
- **R01 base rate:** 12 main items (6 conflicting/6 aligned) from a 16-scenario pool; four numeric
  percentage options; accuracy, base-rate-neglect rate, integration gap. Protocol 1.0.0. Governing
  natural-frequency format/format-effect metric absent (`AUD-C01`).
- **R02 Bayesian updating:** 6 scenarios × 2 evidence steps = 12 main; posterior slider; MAE,
  final error, directional accuracy, prior deviation. Protocol 1.0.0. Governing 5-round/prior
  slider/Brier/log-score/update-ratio design not implemented (`AUD-C01`).
- **R03 confirmation bias:** 4 scenarios × 6 phase trials = 24 main; 4 evidence options, budget 2;
  selection/evaluation/confidence indices. Protocol 1.0.0. No Wason task; fixed option order;
  governing design differences open (`AUD-C01`).

## Planned experiments (not implemented)

| ID | Name | Domain | Status |
|---|---|---|---|
| R04 | Correlation vs Causation | Reasoning | Planned |
| R05 | Deductive Reasoning | Reasoning | Planned |
| D01 | Framing Effect | Decision | Planned |
| D02 | Delay Discounting | Decision | Planned |
| D03 | Risk Preference | Decision | Planned |
| D04 | Ambiguity Aversion | Decision | Planned |
| D05 | Confidence Calibration | Decision | Planned |
| M01 | Immediate Recall | Memory | Planned |
| M02 | Recognition vs Recall | Memory | Planned |
| M03 | Working Memory (OSPAN) | Memory | Planned |
| M04 | False Memory (DRM) | Memory | Planned |
| M05 | Delayed Recall | Memory | Planned |

The Decision domain is shown as a future domain in navigation; no Decision experiment is registered.
R03 v1.1.0 exists only as an earlier proposal in project history, not as an approved or implemented
protocol in this repository.
