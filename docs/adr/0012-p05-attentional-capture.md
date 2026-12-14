# ADR 0012 — P05 attentional capture design proposal (Stage 5A)

Status: **21 Approved · 1 Rejected (D14) · 0 Proposed.** The user explicitly approved
D01–D13, D15–D19 and D20–D22, and rejected D14. D19 is approved as **Option C**: bootstrap
seeds remain in `DesignSpec.parameters` for P05 v1; no shared-model change is approved.
Stage 5B is unblocked. The consolidated `docs/P05_DECISION_REGISTER.md` is authoritative for
decision IDs, counts, statuses and blocking state (22 items: D01–D22).

## Context

P05 is the first experiment in the perception suite that needs a multi-element stimulus with
two independent visual dimensions: a shape-defined target and a task-irrelevant colour
singleton. P02 and P03 use a single boolean target flag and a fixed colour mapping; P04 uses
a richer two-array payload. P05 needs a new payload, a new renderer and a new analysis, but
it should reuse the shared engine, persistence, timing and export infrastructure.

The brief asks for 60 trials with a salient colour distractor and 60 without, target-present
and target-absent conditions, a rule that target colour never matches distractor colour,
controlled distractor size and contrast, and RT/accuracy/variability outcomes. It also asks
for the methodological weaknesses of the initial proposal to be identified rather than
implemented silently.

The attentional-capture literature is not settled. Theeuwes (1992, 1994) argued for
stimulus-driven capture by the most salient singleton, whereas Folk, Remington, and Johnston
(1992) argued that capture is contingent on the observer's attentional control settings;
Bacon and Egeth (1994) showed that a singleton-detection strategy can produce capture that a
feature-specific search reduces. The proposed shape-defined target is a choice within this
debate, not a resolution of it. A colour-defined target would move the distractor into the
task-relevant dimension and make contingent capture a central confound. That is why the
proposal keeps colour task-irrelevant, while acknowledging that the opposite theoretical
position exists.

## Decisions (approved, rejected and proposed)

### 1. Target defined by shape, not colour (D01)

The proposed direction is a diamond among circles. Colour is task-irrelevant. The target
always uses the base colour; the colour singleton is always a red circle and is never the
target.

A colour-defined target was considered but is not proposed for v1: it would make colour the
task-relevant dimension and turn the distractor into a singleton in the monitored dimension,
confounding capture with contingent capture (Folk, Remington, & Johnston, 1992;
Folk & Remington, 1998). Theeuwes (1994) argued that capture can be independent of
attentional set; the design therefore treats shape-defined search as one task context, not
as a refutation of the stimulus-driven account. The brief's "target colour must never match
the distractor colour" is enforced by construction, not by post-hoc validation.

### 2. 2 × 2 design with 30 trials per cell (D02, D03, D22)

The proposed factors are target presence (present/absent) and colour-distractor presence
(present/absent). The main block has 30 trials in each of `TP_DP`, `TP_DA`, `TA_DP` and
`TA_DA`: 120 main trials, with exact 60/60 marginals for both factors. Practice has 3 per
cell (12) and readiness 2 per cell (8); total 140 trials.

The 2 × 2 design satisfies both the brief's 60/60 distractor split and its
target-present/absent requirement. **Primary outcomes** are the target-present comparisons
`TP_DP` vs `TP_DA` (RT capture cost, accuracy capture cost, RT variability capture cost).
**Secondary outcomes** are the target-absent comparisons `TA_DP` vs `TA_DA` and marginal
comparisons. This is a deliberate deviation from the classic target-present-only
localization task, which has the target present on every trial and uses a localization
response; the deviation is stated on the results screen.

### 3. Fixed stimulus properties (D05, D09, D10, D21)

- Nine items on the existing 6 × 4 grid, sampled without replacement.
- All items have the same bounding-box diameter; the distractor is the same size as the
  base circles.
- Item **radius** is 3.2% of the shorter screen side, clamped to 12–24 dp; the same geometry
  applies to all items. This is a radius, not a diameter. The target diamond uses the same
  bounding-box diameter.
- Base colour `#3B82F6` (blue); distractor colour `#E5484D` (red). They are
  near-isoluminant (L* 55.63 vs 53.85, difference 1.78) with a large chromatic separation
  (CIE ΔE00 43.97), and both have contrast above 4.5:1 against the fixed background.
- The stimulus background is fixed at `#0B0F14` in both themes, so item-background contrast
  does not vary with the app theme.
- Target and distractor positions are at least two grid steps (Chebyshev distance ≥ 2)
  apart when both are present (D11).
- All items appear simultaneously. This is a static colour-singleton manipulation, not an
  abrupt-onset manipulation (Yantis & Jonides, 1984; Theeuwes, 1995).
- No eye tracking or ERP is included in v1 (D12); the RT cost is therefore an indirect
  behavioural measure.

**Distractor-colour qualification (D05).** Red is also the target colour in P02 and P03. A
participant with prior exposure may have a learned red-target association, which could
inflate the capture cost. The app does not randomize experiment order or counterbalance
colour history; this is a carryover limitation, not something the current design eliminates.
Orange `#F97316` is not automatically preferable: its luminance difference from blue is
substantially larger (ΔL* 8.10 vs 1.78), so switching trades a carryover confound for a
luminance confound. Randomizing **within** a session is not proposed for v1 because it adds
a factor, reduces trials per colour and introduces colour priming. Randomizing **across
sessions** is a future option, not a v1 decision.

### 4. Response mapping, timing and feedback (D06, D14, D15)

- Two text buttons: Present and Absent. Button order is fixed (present leading in LTR,
  mirrored in RTL); there is no between-subject counterbalancing in v1. Record the
  Present-response rate.
- Fixation 500 ms, then the array until response. No mask or deadline.
- Reaction time is measured from the frame callback after the array is drawn to
  pointer-down, on the single `SystemClock.uptimeMillis()` base (ADR 0011). The
  Choreographer `frameTimeNanos` is not used as the RT base.
- RT analysis lower bound: 200 ms. There is **no upper RT cutoff** in P05 v1. The 200 ms
  lower bound is the brief's explicit requirement; the previously proposed upper bound was
  rejected (D14) and is not part of the procedure. Long correct/valid responses stay in RT
  and in the accuracy denominator; median and MAD are used because they are robust to long
  tails. Reintroducing an upper cutoff requires separately approved scientific justification
  and a protocol version bump.
- **No correctness feedback in any block — practice, readiness or main.** Feedback could
  teach participants to ignore the red singleton or otherwise alter their attentional
  strategy, reducing the capture effect. This is a deliberate deviation from P01–P04.
  Omitting feedback slows response-mapping learning and removes a feedback-based
  comprehension check; those are accepted costs of protecting the construct.

### 5. Scoring: separate RT, accuracy and variability costs (D07, D08, D18, D19, D22)

- Primary outcomes: `RT_capture_cost = RT_TP_DP - RT_TP_DA` (headline estimand;
  positive = slower with the distractor), accuracy capture cost
  `Acc_TP_DA - Acc_TP_DP` (positive = fewer correct with the distractor), and RT
  variability cost `MAD_TP_DP - MAD_TP_DA` plus a relative MAD ratio.
- Secondary: the same three costs for target-absent trials (`TA_DP` vs `TA_DA`) and
  marginal comparisons.
- CIs are percentile bootstrap intervals with 1000 resamples and fixed seeds
  `50505`/`50506`/`50507`; each cell's accuracy also gets a Wilson interval.
- **D19 is approved as Option C.** The seeds stay in `DesignSpec.parameters` for P05 v1 and
  are hashed through the canonical parameter lines; `cellMedianMinimum` also stays there.
  No `ScoringPolicy` or `ProtocolHasher` change, no conditional hashing and no schema
  migration is approved. A future relocation is a separate architectural decision.
- Minimum sample gates: 20 valid RTs per factorial cell for capture costs; 20
  accuracy-eligible trials per factorial cell for accuracy costs; 10 per cell for medians.
  `minimumCorrectTrialsPerCondition = 20` is applied **per factorial cell**, not across a
  broader condition, despite its inherited name (D18). Below a gate, the metric is null and
  the UI shows "insufficient data."
- Results present estimates, confidence intervals, sample sizes and interpretation warnings
  (D13). Ceiling flags are response-specific: target-present and target-absent have separate
  flags (D20).

No d′, c, Cowan's K, composite efficiency score, percentile, norm or p-value is computed.
d′ would mix target detection with distractor presence; an inverse-efficiency score would
mix speed and accuracy; a composite capture score would obscure the separate outcomes.

### 6. Exclusion and payload integrity (D17)

The exclusion cascade is: inconsistent payload, missing payload, invalid, incorrect, too
fast, too slow, valid. The precise rules are:

- **Inconsistent payload** (decodes but fails validation, or contradicts the recorded
  condition): excluded from accuracy and RT; counted as `inconsistentPayload`.
- **Missing payload** (empty or undecodable): accuracy may still be computable from the
  recorded condition and response if those fields are valid; RT/capture must exclude it.
  Counted as `missingPayload`.
- **Invalid, incorrect, too fast, too slow:** stay in the accuracy denominator; excluded
  from RT.
- **Valid RT:** correct, valid, in-window, consistent payload; enters RT analysis.

Inconsistent payload is the only class removed from the accuracy denominator. Missing
payload stays in the accuracy denominator but is excluded from RT because the stimulus
cannot be reconstructed. The two classes are counted separately. This matches P02–P04, with
P04's payload-integrity rule extended to P05.

`CaptureLayout.validate()` checks the item count, unique positions, exactly one diamond on
target-present trials, exactly one red circle on distractor-present trials, target colour
= base, distractor colour = distractor, no item both target and distractor, and the
target/distractor separation. Analysis also cross-checks the payload flags against the
recorded condition; a contradiction is an `inconsistentPayload`, not a scored trial.

### 7. No readiness accuracy gate and no repeat in v1 (D04, D16)

The engine has no readiness accuracy gate. P04's protocol declared a 60% gate that the
runner never executed (ADR 0010). P05 does not repeat that: the 8 readiness trials are
familiarization and are excluded from analysis. Practice and readiness are not repeatable in
v1; a repeat would change the protocol, persistence and session resume. If a gate or repeat
is added later, it must be implemented, tested, applied consistently or explicitly scoped,
and hashed with a protocol version bump. This is a separate decision, not a silent addition
to P05.

### 8. New module and payload; no schema migration (D17, D19)

- New pure-JVM module `:experiments:capture` with `CaptureProtocol`,
  `CaptureTrialGenerator` and `CaptureAnalysis`.
- Register `P05` with analysis id `P05.capture.v1` in `ObserverExperiments`.
- Add `CaptureShape`, `CaptureRole`, `CaptureItem`, `CaptureLayout` (background, base and
  distractor colours plus items) and `Stimulus.capture` to `:core:model`.
- Payload v1: `v1|size=9|target=1/0|distractor=1/0|bg=RRGGBB|base=RRGGBB|dist=RRGGBB|items=...`.
  The payload is self-describing and stores every position.
- `ExperimentEngine.submit` must add `capture?.encode()` to its stimulus-payload chain.
  If it does not, every P05 row stores an empty payload. Accuracy may still be computable
  from the recorded condition and response if those fields are valid, but no RT or capture
  metric can be verified from the stimulus. This is the P04 defect recorded in ADR 0010. A
  regression test is mandatory.
- No database migration: `stimulusPayload` is already a free-form column. No new export
  columns; the condition column stores `TP_DP`, `TP_DA`, `TA_DP` or `TA_DA`.
- P01–P04 protocols, scoring, hashes and UI paths remain unchanged.
- The safe on-device validation route is documented in the protocol: build, install both
  APKs manually, confirm instrumentation, run with `am instrument`, execute the session,
  pull DB/export with package access, verify 120 main rows and payloads. Do not rely on
  `connectedDebugAndroidTest` before pulling data because it can uninstall the app.

## Consequences

- P05 implementation is larger than P02/P03: new model type, payload, renderer and results
  branch, comparable in scope to P04.
- The 30-trials-per-cell design gives a descriptive estimate with a wide interval. A single
  session cannot resolve a small capture cost; the results screen reports the interval, not
  a significance claim.
- Accuracy may be at ceiling, so the accuracy cost is co-primary but carries a
  response-specific ceiling flag.
- The 2 × 2 design is not the classic additional-singleton task; the target-absent costs
  are secondary and the deviation is disclosed.
- Omitting feedback in practice/readiness may slow learning and increase early errors; it
  protects the capture construct but is a trade-off, not a free improvement.
- Red remains a provisional choice with a documented P02/P03 carryover limitation.
- D14 is rejected: there is no upper RT cutoff. Long correct/valid responses remain in RT
  and in the accuracy denominator; median/MAD are used because they are robust to long tails.
- D19 is approved as Option C: seeds stay in `DesignSpec.parameters`; no shared
  `ScoringPolicy`/`ProtocolHasher` change is approved or required.
- The fixed dark stimulus card differs from the light theme. This is a deliberate
  contrast-control choice, not a theme regression.
- No database migration, no new dependency and no new permission are required.

## Alternatives considered

None of these is a formal rejection; they are alternatives that were considered and are not
proposed for v1. They remain available if the user changes the relevant decision.

- **Colour-defined target.** Considered and not proposed: it would make the distractor
  dimension task-relevant and confound capture with contingent capture, although Theeuwes
  (1994) argued capture can be independent of set.
- **Target-present-only localization task.** Considered: closer to Theeuwes's paradigm and
  more precise for the RT cost, but it does not provide the target-present/absent
  conditions the brief requires. Retained as a future option if precision matters more than
  absent trials.
- **60 target-present + 60 target-absent with the distractor factor collapsed.** Considered
  and not proposed: it would not preserve the 60/60 distractor split.
- **Variable set size.** Considered and not proposed: adds a factor, changes the
  attentional-window manipulation and multiplies cells without a brief requirement.
- **Across-session distractor-colour randomization.** Considered as a future option: better
  generalization, but more sessions per colour and between-session variance. Not proposed
  for v1.
- **Within-session distractor-colour randomization.** Considered and not proposed: adds a
  factor, reduces trials per colour and introduces colour priming. This is different from
  across-session randomization and must not be conflated with it.
- **Fixed orange distractor.** Considered and not proposed for v1: avoids the red
  P02/P03 carryover but has a substantially larger luminance difference (ΔL* 8.10 vs 1.78),
  trading a carryover confound for a luminance confound.
- **SD or mean RT.** Considered and not proposed: RT distributions are skewed and
  outlier-sensitive; median and MAD are the proposed primary measures (Ratcliff, 1993;
  Whelan, 2008).
- **d′/c and a composite capture score.** Considered and not proposed: they answer
  different questions and invite over-interpretation.
- **Readiness gate in P05 only.** Considered and not proposed for v1: the engine has no
  gate, and a P05-specific gate without a shared implementation would be another
  declared-vs-executed mismatch. A shared gate needs its own ADR.
- **Correctness feedback in practice/readiness.** Considered and not proposed for v1:
  feedback could teach participants to ignore the red singleton or change strategy.

## Implementation status

Not implemented. Stage 5A is design only. Protocol version `1.0.0` and scoring version
`1.0.0` are proposed; the hash is not computed and the protocol is not registered until
Stage 5B executes the documented procedure. No P05 test, build, device session or export
validation has been executed or claimed.

## Open questions

See the consolidated `docs/P05_DECISION_REGISTER.md` for all 22 items and statuses. The
protocol's §19 covers the 13 original design questions (D01–D13) and §19.1 covers the
additional protocol decisions (D14–D22). Current status: **21 Approved, D14 Rejected, 0
Proposed.** D19 is approved as Option C (seeds remain in `DesignSpec.parameters`), so no
item blocks Stage 5B; the impact assessment is
`docs/reports/P05_D19_BOOTSTRAP_SEED_IMPACT_ASSESSMENT.md`.
D14 must not be reintroduced without separately approved scientific justification.

## Limitations

- Red is also a P02/P03 target; cross-experiment carryover is a limitation, not eliminated.
- No participant validation of the Persian instructions, the blue/red pair or the
  on-device legibility of the diamond.
- Capture is strategy- and window-dependent; the task is not a pure salience measure.
- A single session is not a reliable trait estimate.
- No eye tracking; the RT cost is an indirect behavioural measure.
- Practice/readiness have no correctness feedback in v1; slower learning and more early
  errors are accepted costs.
- D14 is rejected: there is no upper RT cutoff. Long correct/valid responses remain in RT
  and may widen variability; median/MAD are used. The brief specified only RT < 200 ms.
- D19 is approved as Option C: seeds stay in `DesignSpec.parameters`; this is a documented
  conceptual impurity and no shared-model change is approved.
- The fixed dark stimulus card is an experimental control that differs from the light theme.
- The 12–24 dp item-radius clamp makes rendered size slightly screen-dependent within a
  bounded range.
