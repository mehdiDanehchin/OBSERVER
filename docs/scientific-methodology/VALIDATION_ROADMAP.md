# OBSERVER — Validation Roadmap

Status date: 2026-12-20

> [!WARNING]
> This roadmap describes work that has **not** been completed. OBSERVER remains at evidence level
> L0. No step here should be represented as done, and no sample size, threshold or result is
> established by this document.

## 1. Expert review

- Independent cognitive/experimental-design review of every implemented protocol, focusing on
  construct validity, operational definitions, demand characteristics, practice/fatigue, ceiling and
  floor, and whether the task supports the reported metric.
- Resolve `AUD-C01` (governing specification vs implemented protocols) and review the P05 design
  decisions against the governing documents.
- Output: written review, required changes, approval/version record per experiment.

## 2. Content review in Persian and English

- Review instructions, scenario wording, Stroop words, R03 findings, P05 titles and all user-facing
  copy in both languages for clarity, cultural neutrality and linguistic equivalence.
- Verify RTL/LTR layout, font scaling and accessibility.
- Output: reviewed text, corrections, versioned protocol updates where meaning changes.

## 3. Usability and comprehension pilot

- Recruit participants appropriate to the intended population and obtain ethics/consent approvals.
- Measure comprehension, completion time, missing data, exclusion rates, crashes, ceiling/floor and
  qualitative issues; include both languages and dark/light themes.
- The project's earlier internal planning suggested a small pilot (roughly 20–30 per task or
  approved protocol family) as a starting range; the final sample size must be justified by the
  scientific owner and statistical review, not treated as an established requirement.
- Output: pilot report; any change discovered requires a protocol/scoring version decision.

## 4. Timing validation

- Establish a presentation timestamp tied to actual stimulus visibility and quantify display/input
  latency against a hardware reference (photodiode or high-speed camera) on a defined device matrix.
- Report bias and limits of agreement, not only frame-callback behaviour.
- Output: timing validation report; any timing-origin change requires protocol/scoring review and a
  historical-session note.

## 5. Reliability studies

- Test–retest reliability with an appropriate interval and ICC/confidence intervals.
- Split-half/internal consistency where meaningful, with Spearman–Brown correction as appropriate.
- Report SEM and MDC where applicable; do not claim L2 before these exist.

## 6. Preliminary validity studies

- Content validity from expert review.
- Convergent/discriminant evidence against established tasks where feasible.
- Criterion evidence only where a credible criterion exists.
- Report uncertainty and limitations; avoid diagnostic or trait claims.

## 7. Population studies

- Define the target population and context; examine measurement invariance before group comparisons.
- Develop norms/percentiles only after a population validation study; none exist today.

## 8. Independent replication and dissemination

- Preregister hypotheses, primary analyses, exclusions and sample size where appropriate.
- Share de-identified data only with consent.
- Independent replication is required before any L4-style claim.

## Ethics and governance prerequisites

- Ethics/IRB approval evidence must exist before research use.
- Consent record must include the accepted text/version; withdrawal/erase-all, optional
  research-data-donation consent and age eligibility policy need review and implementation.
- Resolve all three critical findings through recorded decisions before stronger scientific claims.
