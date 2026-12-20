# P05 — Attentional capture by an irrelevant colour singleton

Status: **Implemented (Stage 5B).** Protocol 1.0.0 · scoring 1.0.0 · Domain: perception ·
Evidence level: L0 (implementation only; no independent validation).

Decision status: **D01–D13, D15–D19 and D20–D22 approved; D14 rejected; 0 proposed.**
The consolidated `docs/P05_DECISION_REGISTER.md` is authoritative for decision IDs, counts,
statuses and blocking state (22 items: 21 approved, 1 rejected, 0 proposed/unresolved).
D14 is rejected: there is no upper RT cutoff. **D19 is approved as Option C:** bootstrap
seeds remain in `DesignSpec.parameters` and are hashed through the existing canonical
parameter lines; no shared-model change is approved. Stage 5B is unblocked. The D19
assessment is `docs/reports/P05_D19_BOOTSTRAP_SEED_IMPACT_ASSESSMENT.md`.

---

## 0. Scope and compatibility statement

This document designs P05 only. It does not change P01, P02, P03 or P04.

- P01–P04 behaviour, data, protocol versions and hashes stay unchanged.
- P05 is proposed as a new module `:experiments:capture`, registered as experiment id
  `P05` with analysis id `P05.capture.v1`.
- The shared engine, persistence order, crash recovery, timing path, database schema and
  export columns are reused. `stimulusPayload` is already a free-form string, so no
  database migration is required.
- P05 needs a new stimulus payload and a new runner renderer. Those are additive model and
  UI changes; they do not alter existing experiment paths.
- No code is written in Stage 5A. This document is the specification that Stage 5B must
  implement, or revise before implementation.

---

## 1. Scientific paradigm and evidence

### 1.1 Paradigm

An **additional-singleton task** (Theeuwes, 1992). Each trial shows nine simple items on a
fixed grid. The participant searches for a target defined by **shape**: one diamond among
circles. On distractor-present trials one of the circles is a **colour singleton** (red
among blue items). The colour singleton is task-irrelevant: it is never the target, and
the target is never drawn in the distractor colour. The participant answers whether the
target diamond was present or absent.

The primary comparison is the same target-present search with and without the colour
singleton. A slower or less accurate response on distractor-present trials is the
**capture cost**.

The design is a 2 × 2 within-subject factorial:

- target present vs target absent;
- colour distractor present vs colour distractor absent.

This preserves the proposed 60 trials with a distractor and 60 without, while also
defining the target-present and target-absent conditions required by the brief:
30 trials in each of the four cells.

### 1.2 Why the target is defined by shape, not colour

If the target were defined by colour (for example, "find the red circle") and the
distractor were another colour singleton (for example, green), then colour would be the
task-relevant dimension. The distractor would be a singleton in the same dimension the
participant is already monitoring. Under contingent-capture accounts, that is exactly the
condition in which an irrelevant featural singleton is most likely to capture (Folk,
Remington, & Johnston, 1992; Folk & Remington, 1998). The result would confound capture
with target-distractor discrimination and with the participant's colour set.

Defining the target by shape keeps colour task-irrelevant. The target's colour is the
common base colour; the distractor's colour is a different, fixed colour. This satisfies
the rule that the target colour must never match the distractor colour by construction,
rather than by post-hoc checking.

This is the most important correction to the initial proposal. If the intended construct
was a colour-defined target, the design must be revised and the construct renamed; see
§19.

### 1.3 What the task measures, and what it does not

- **Construct:** the cost of an irrelevant salient colour singleton on search for a
  shape-defined target, under a fixed, wide-attention display.
- **Operational definition:** the difference in median correct reaction time between
  distractor-present and distractor-absent target-present trials (headline estimand), with
  accuracy capture cost and reaction-time variability capture cost as co-primary outcomes.
- **Not:** a pure measure of bottom-up salience, a diagnostic test, an IQ measure, a
  stable trait, or a measure of attention in general. Capture depends on attentional set,
  attentional-window size, selection history and statistical regularities
  (Folk et al., 1992; Bacon & Egeth, 1994; Belopolsky, Zwaan, Theeuwes, & Kramer, 2007;
  Wang & Theeuwes, 2018), and can be actively suppressed (Gaspelin & Luck, 2018).

### 1.4 Evidence status

The design distinguishes three kinds of statement.

**Established empirical findings (cited):**

- An irrelevant colour singleton can slow search for a shape singleton in the
  additional-singleton paradigm (Theeuwes, 1992; Bacon & Egeth, 1994).
- The literature disagrees about how strongly attentional set gates capture: Theeuwes
  (1994) reported capture by the most salient singleton irrespective of set, whereas Folk
  et al. (1992) and Bacon & Egeth (1994) reported set-dependent capture. P05 measures
  capture under one shape-search set and does not adjudicate the debate.
- Capture depends on the participant's attentional set: a singleton-detection strategy can
  produce capture that a feature-specific search strategy reduces or eliminates
  (Folk et al., 1992; Bacon & Egeth, 1994).
- Capture by a colour singleton depends on the breadth of the attentional window; a wide
  or diffuse window is associated with capture, a narrow or focused window with reduced
  capture (Belopolsky et al., 2007).
- Salient-but-irrelevant singletons can be actively suppressed under some conditions
  (Gaspelin, Leonard, & Luck, 2015, 2017; Gaspelin & Luck, 2018), and statistical
  regularities can modulate capture (Wang & Theeuwes, 2018). A single session cannot tell
  which of these processes produced a particular capture cost.
- Abrupt onsets and colour singletons are not interchangeable manipulations
  (Yantis & Jonides, 1984; Theeuwes, 1995). P05 uses a static colour singleton; all items
  appear at the same time, so onset capture is not manipulated.

**Established methodological findings (cited):**

- Reaction-time distributions are skewed and outlier-sensitive; robust location and
  spread measures are preferable to mean and standard deviation (Ratcliff, 1993;
  Whelan, 2008).
- Speed and accuracy trade off; a reaction-time difference on correct trials can
  understate or reverse an accuracy difference (Wickelgren, 1977).
- Robust experimental effects do not guarantee reliable individual differences
  (Hedge, Powell, & Sumner, 2018). Test-retest reliability has been examined directly for
  value-driven capture (Anderson & Kim, 2019), and a large multiverse analysis of
  value-modulated capture found many preprocessing specifications with low reliability
  (Garre-Frutos, Vadillo, González, & Lupiáñez, 2024). P05 therefore reports a
  session-level estimate, not a trait; no reliability claim is made for this
  colour-singleton task.
- Intertrial priming and dimension weighting can affect search speed
  (Maljkovic & Nakayama, 1994; Found & Müller, 1996), and target-distractor similarity
  affects search efficiency (Duncan & Humphreys, 1989). These are treated as confounds,
  not as the construct.

**Design assumptions (not established by the cited literature):**

- Nine items, a 6 × 4 grid, a 3.2%-of-shorter-side item radius, and a 500 ms fixation are
  appropriate for a phone-sized display.
- The blue base (`#3B82F6`) and red distractor (`#E5484D`) are sufficiently discriminable
  and close enough in luminance for a colour-singleton manipulation (L* 55.63 vs 53.85,
  difference 1.78; CIE ΔE00 43.97).
- A fixed dark stimulus background (`#0B0F14`) is acceptable in both app themes and
  controls item-background contrast better than a theme-dependent background.
- 30 trials per cell are enough for a descriptive session estimate; they are not enough
  for a precise individual-difference measurement. See §8.11.
- The exact trial counts, reaction-time window, bootstrap seeds, minimum-sample gates and
  data-quality thresholds below are engineering decisions, not published constants.

---

## 2. Methodological weaknesses in the initial proposal, and corrections

The corrections below are **proposed**; none is approved. The table records why the initial
proposal is not adopted as written, not a set of finalized decisions. Decision IDs refer to
`docs/P05_DECISION_REGISTER.md`.

| # | Weakness in the initial proposal | Why it matters | Correction in this design | Basis |
|---|---|---|---|---|
| 1 | A colour-defined target would make the distractor colour task-relevant. | The distractor would be a singleton in the monitored dimension; capture would be contingent capture, not an irrelevant-colour effect. | Target is a shape singleton (diamond); colour is task-irrelevant; target always uses the base colour. | Folk et al. (1992); Folk & Remington (1998) |
| 2 | 60 with / 60 without a distractor leaves no target-present/absent factor. | The brief requires target-present and target-absent conditions. | 2 × 2 design, 30 trials per cell; the distractor marginal remains 60/60 and the target marginal is 60/60. | Design decision |
| 3 | The classic additional-singleton task has the target always present and uses a localization response. | Adding target-absent trials turns the task into yes/no detection; absent-trial RT includes search termination and decision. | The headline RT capture cost is computed on target-present trials; target-absent capture costs are secondary. The deviation is stated on the results screen. | Theeuwes (1992); design decision |
| 4 | Distractor presence also changes colour heterogeneity (one-colour vs two-colour display). | The comparison is not a pure "capture vs no capture" manipulation; heterogeneity itself can affect search. | Base and distractor colours are fixed, item size is fixed, and the only difference is the singleton. The residual heterogeneity confound is documented, not hidden. | Duncan & Humphreys (1989); design decision |
| 5 | A shape-singleton target invites a singleton-detection strategy. | Capture is strategy-dependent; a participant searching for "any odd item" may show capture that a feature-specific search would not. | Instructions specify "search for the diamond"; the target shape is fixed; results describe capture as task-dependent, not automatic. | Bacon & Egeth (1994) |
| 6 | A fixed display can make the attentional window wide. | Colour-singleton capture is modulated by attentional-window breadth; a wide window favours capture. | Nine-item fixed display is chosen deliberately to keep the window wide; generalization to cluttered displays is a stated limitation. | Belopolsky et al. (2007) |
| 7 | Uncontrolled distractor size or luminance could produce the effect. | A larger or brighter distractor would capture for reasons other than colour. | All items have the same radius; the distractor is the same size as base circles; blue/red are near-isoluminant; the stimulus background is fixed. | Design decision |
| 8 | "Target colour must never match distractor colour" was stated but not enforced. | If the target could take the distractor colour, the distractor could be a valid target. | The generator and payload validator enforce: target role always base colour; distractor role always distractor colour; no item is both. | Design decision |
| 9 | Accuracy capture cost may be near ceiling. | Nine-item shape search is easy; accuracy may be at or near 100%, making the accuracy cost uninformative. | Accuracy cost is co-primary but caveated; response-specific ceiling flags are reported (D20); no response deadline is added, because a deadline would induce a speed-accuracy trade-off. | Design decision |
| 10 | Reaction-time variability can be inflated by a few slow trials. | Standard deviation is outlier-sensitive and can differ between conditions for reasons unrelated to capture. | Median absolute deviation (MAD) is the primary variability measure; a robust relative measure (MAD/median) is secondary; no SD-based primary metric. | Ratcliff (1993); Whelan (2008) |
| 11 | A fixed RT < 200 ms cutoff can remove genuine fast responses. | It can also remove anticipations; the choice affects the denominator differently across conditions. | 200 ms is retained for consistency with P02–P04; every exclusion is counted and displayed. No relative or condition-specific trimming. | Design decision; P02–P04 convention |
| 12 | RT capture cost on correct trials can be distorted by a speed-accuracy trade-off. | Faster but less accurate distractor trials can produce a negative RT cost. | RT and accuracy costs are reported separately; no composite efficiency score; a trade-off flag is raised when the signs diverge. | Wickelgren (1977); design decision |
| 13 | 30 trials per cell give a wide confidence interval. | A small capture cost cannot be resolved in one session; a null interval is not evidence of no capture. | Report bootstrap CIs, n for every metric, and an explicit precision caution; make no significance claims. | Design decision; §8.11 |
| 14 | Intertrial priming can affect search speed. | Target shape and distractor colour are constant; position and response repetitions can prime. | Positions are sampled without replacement per trial; run limits are applied; priming remains a documented limitation, not a controlled factor. | Maljkovic & Nakayama (1994); Found & Müller (1996) |
| 15 | Capture is inferred from RT, not measured directly. | RT cost can reflect delayed disengagement as well as initial orienting. | No oculomotor claim is made; the task is described as an indirect behavioural measure. | Design decision |
| 16 | Device and viewing variability affect RT. | Screen size, viewing distance, refresh rate and touch latency are uncontrolled. | Fixed stimulus background and item size; device profile recorded; no cross-device norms. | P01–P04 convention |
| 17 | Red/blue is not equally discriminable for every colour-vision profile. | A colour-vision-deficient participant may see a luminance singleton or may not see the distractor as a colour singleton. | Colour vision is a stated limitation; no CVD screening; no clinical claim. Button labels and text carry the response, not colour. | Design decision |
| 18 | Fixed present/absent button order can induce response bias. | A bias toward one button changes accuracy and RT. | Button order is fixed and recorded; present-response rate is reported; counterbalancing is deferred to a future version. | Design decision |
| 19 | The P04 protocol declared a readiness gate that the runner did not execute. | A hashed protocol must describe the procedure that actually runs. | P05 v1 declares **no accuracy gate**; the 8 readiness trials are familiarization and are excluded. A gate requires runner support and a protocol version bump. | ADR 0010; §7.2 |

---

## 3. Stimulus properties

### 3.1 Items and shapes

- Display size: exactly **9 items** on every trial.
- Base item: a filled **circle**.
- Target item: a filled **diamond** (a square rotated 45°, vertices at top, right, bottom
  and left).
- The target is the only diamond on a target-present trial. On a target-absent trial all
  nine items are circles.
- All items are filled shapes. There are no outlines, borders or drop shadows that could
  add a second colour to an item.
- The colour singleton is always a **circle**. It is never the target and is never drawn
  as a diamond.
- All items have the same bounding-box diameter. The diamond's area is smaller than a
  circle's area for the same bounding box; this difference is constant across
  distractor-present and distractor-absent trials, so it cancels in the capture contrast.
  It is not treated as a size manipulation.
- Item **radius** is 3.2% of the shorter screen side, matching P02; this is a radius, not a
  diameter. The renderer clamps it to a practical minimum of 12 dp and maximum of 24 dp if
  the screen is very small or very large; the same geometry applies to all items. The clamp
  is a protocol parameter, not a hidden UI choice (D21).

### 3.2 Colours and luminance control

| Role | Colour | Relative luminance | CIE L* | CIE a* | CIE b* |
|---|---|---:|---:|---:|---:|
| Base items and target diamond | `#3B82F6` (blue) | 0.2355 | 55.63 | 17.54 | -64.42 |
| Colour-singleton distractor | `#E5484D` (red) | 0.2183 | 53.85 | 60.60 | 32.23 |

- The two colours differ by **1.78 L\*** units; they are near-isoluminant. CIE ΔE00 is
  43.97, so the chromatic difference is large.
- Both colours have a contrast ratio above 4.5:1 against the fixed stimulus background
  `#0B0F14` (5.23:1 for blue, 4.91:1 for red).
- The target always uses the base colour. The distractor always uses the distractor colour.
  The two values are never equal. The payload carries the background and both item colours,
  so an exported record can be rendered without the app.
- The distractor is the same size as every other circle. There is no size, luminance,
  motion or onset difference between distractor-present and distractor-absent trials
  other than the presence of the red singleton. All items appear simultaneously, so this
  is a static colour-singleton manipulation, not an abrupt-onset manipulation
  (Yantis & Jonides, 1984; Theeuwes, 1995).
- The stimulus background is **fixed** at `#0B0F14` in both app themes. The surrounding
  screen may follow the theme, but the stimulus card does not. This keeps item-background
  contrast constant across participants and sessions.

### 3.3 Layout

- The same fixed 6 × 4 slot grid used by P02–P04 (24 slots). Slot centres are at
  `(column + 0.5) / 6`, `(row + 0.5) / 4`.
- Nine slots are sampled without replacement with the session seed.
- When both the target and the distractor are present, their slots must be separated by at
  least **2 grid steps** in Chebyshev distance (not adjacent, not diagonal-adjacent). The
  generator resamples until the constraint is met.
- No item is drawn at the exact centre of the display; the grid places items between slot
  boundaries, so the fixation cross remains unobstructed before the array appears.
- Positions are stored with the item in the payload, so the display can be reconstructed
  from the response record.

### 3.4 Fixation and trial timing

| Interval | Value | Notes |
|---|---:|---|
| Fixation cross | 500 ms | Central, neutral colour, no items |
| Search array | Until response | No mask, no deadline |
| Response window for analysis | RT ≥ 200 ms; no upper cutoff | Responses below 200 ms are counted and excluded from RT; all longer valid/correct RTs enter RT analysis |

- Reaction time is measured from the frame callback after the search array has been drawn
  to the pointer-down event, using the same monotonic clock domain as P01–P04
  (`SystemClock.uptimeMillis()`; see ADR 0011). The Choreographer callback timestamp is
  not used as the reaction-time base.
- The array stays visible until the participant answers. There is no response deadline and
  no mask. A deadline would add a speed-accuracy trade-off that the design is trying to
  measure, not impose.
- Dropped frames during the array presentation are recorded per trial and displayed as a
  data-quality flag. They do not change scoring.
- **There is no upper RT cutoff in P05 v1.** The brief explicitly required only excluding
  responses below 200 ms. The previously proposed upper bound was rejected (D14); it is not
  part of the procedure. Responses above any large value remain in the accuracy denominator
  and, when correct/valid, in RT analysis; the median and MAD are used because they are
  robust to long tails. Reintroducing an upper cutoff requires separately approved scientific
  justification and a protocol version bump.

### 3.5 Accessibility and colour vision

- Response buttons are labelled with text; the response is not encoded by colour.
- Button touch targets are at least 48 dp.
- The stimulus is colour-dependent by design. A participant with colour-vision deficiency
  may see the distractor as a luminance singleton or may not see it as a colour singleton.
  This is a known limitation; the app does not screen for colour vision and makes no
  clinical claim.
- The fixed background is dark in both themes. This is a deliberate contrast-control
  choice; it is not a decorative theme change.

---

## 4. Design, cells and trial distribution

### 4.1 Factors and cells

| Cell code | Target | Colour distractor | Correct answer | Main trials |
|---|---|---|---:|---:|
| `TP_DP` | present (one diamond) | present (one red circle) | `PRESENT` | 30 |
| `TP_DA` | present (one diamond) | absent (all blue) | `PRESENT` | 30 |
| `TA_DP` | absent (all circles) | present (one red circle) | `ABSENT` | 30 |
| `TA_DA` | absent (all circles) | absent (all blue) | `ABSENT` | 30 |

The four cells give exact 60/60 marginals for both factors: 60 target-present and 60
target-absent trials; 60 distractor-present and 60 distractor-absent trials. The cell
counts are exact, not approximate.

### 4.2 Block counts

| Block | `TP_DP` | `TP_DA` | `TA_DP` | `TA_DA` | Total |
|---|---:|---:|---:|---:|---:|
| Practice | 3 | 3 | 3 | 3 | 12 |
| Readiness | 2 | 2 | 2 | 2 | 8 |
| Main | 30 | 30 | 30 | 30 | 120 |
| **Total** | **35** | **35** | **35** | **35** | **140** |

- Practice and readiness use the same four cells at smaller counts, so the participant
  sees every response mapping before the main block.
- The main block is analysed; practice and readiness are excluded from every metric.
- The total session is 140 trials, the same count as P04. With a 500 ms fixation and a
  self-paced response, a full session is expected to take roughly 6–10 minutes. This is an
  estimate, not a measured value; response speed and device performance vary.

### 4.3 Why 30 trials per cell

The brief fixes 60 trials with and 60 without the distractor. Adding the required
target-present/absent factor splits each 60 into two cells of 30. The alternative — 60
target-present trials only, with a localization response — would be closer to the classic
additional-singleton task but would not provide target-absent conditions.

Thirty trials per cell give a descriptive estimate, not a precise individual-difference
measurement. After exclusions, a cell may have roughly 20–25 correct valid responses. The
bootstrap interval for a median difference will therefore be wide; see §8.11. This is
stated on the results screen and is not hidden by reporting a point estimate alone.

### 4.4 Condition run limits

- No more than **3 consecutive main trials** with the same cell code.
- No more than **3 consecutive main trials** with the same target state (present/absent).
- No more than **3 consecutive main trials** with the same distractor state
  (present/absent).

The first limit is part of the protocol's `maxConsecutiveSameCondition`. The second and
third are generator-level constraints: the engine validates only the cell condition, so
the generator and its tests must enforce the target and distractor marginals explicitly.
This prevents a sequence that alternates `TP_DP` and `TP_DA` for many trials, which would
be a long target-present run even though the cell code changes.

---

## 5. Target-present/absent conditions and response mapping

### 5.1 Target definition

- **Target present:** exactly one item is a diamond; the other eight are circles.
- **Target absent:** all nine items are circles; there is no diamond.
- The target is always drawn in the base colour (`#3B82F6`). It is never drawn in the
  distractor colour.
- The distractor is always a circle in the distractor colour (`#E5484D`). It is never a
  diamond and never the target.
- On a target-absent + distractor-present trial, a participant who monitors for any
  singleton may false-alarm to the red circle. That is measured as an accuracy cost and is
  a signature of the strategy; it is not treated as a data error.

### 5.2 Response mapping

- Two response buttons: **Present** (Persian: «هست») and **Absent** (Persian: «نیست»).
- Correct answer is `PRESENT` when the target is present and `ABSENT` when it is absent.
- The engine's `correctAnswer` field carries `PRESENT` or `ABSENT`; `isCorrect` is computed
  by the shared engine, not by P05 analysis.
- Button labels are text. Button surfaces use neutral theme colours, not the blue or red
  stimulus colours, to avoid a compatibility effect between response colour and stimulus
  colour.
- Button order is fixed: present on the left and absent on the right in LTR; mirrored in
  RTL. The order is recorded in the UI implementation and reported as a limitation. There
  is no between-subject counterbalancing in v1.
- Buttons become active only after the presentation timestamp has been captured. A tap
  before the array is on screen is rejected by the engine and is not recorded as a trial
  response.

### 5.3 Response window and feedback

- The array stays visible until a response. There is no timeout and no mask.
- Responses with `RT ≥ 200 ms` enter reaction-time analysis. There is **no upper RT cutoff**
  in v1: the previously proposed upper bound was rejected (D14). Responses below 200 ms are
  stored, counted and included in the accuracy denominator, but excluded from reaction-time
  statistics. Longer correct/valid responses stay in RT; median and MAD are robust to long
  tails.
- **No correctness feedback is shown in practice, readiness or main in P05 v1.** This is a
  deliberate deviation from P01–P04: feedback could teach participants to ignore the red
  singleton or otherwise change their attentional strategy, reducing the capture effect
  (D15). If a future version adds feedback, it must be treated as a strategy manipulation,
  documented and versioned.
- Because no feedback is shown, there is no feedback colour that could interact with the
  stimulus colours.

---

## 6. Randomization, counterbalancing and reproducibility

### 6.1 Seeded generation

- Generation uses `kotlin.random.Random(sessionSeed)`, matching P01–P04.
- Implementation note (Stage 5B): the code uses the pinned in-module `capture-xorwow-v1`
  stream, documented as reproducing the Kotlin 2.3.0 `Random(seed)` stream for the tested
  seeds; the algorithm identifier is part of the hashed parameters. This note records the
  executed implementation, not a change to the approved statistical model.
- The full trial list is built before the first trial and stored with the session.
- The seed is stored in `experiment_sessions.randomSeed`, so a session can be regenerated
  exactly.
- Two sessions with the same seed must produce identical cell order, positions, shapes and
  colour roles.

### 6.2 Balancing

- Exact cell counts in every block: practice 3 per cell, readiness 2 per cell, main 30 per
  cell.
- Exact marginals in the main block: 60 target-present, 60 target-absent, 60
  distractor-present, 60 distractor-absent.
- Run limits as in §4.4.
- The sequence is constructed in rounds, one instance of each cell per round (30 rounds),
  with each round shuffled; a round boundary must not extend a run beyond the limit. This
  follows the P02 generator pattern and is deterministic from the seed.
- Counterbalancing is limited to the exact cell counts. Button order and target shape are
  fixed; positions are randomized. There is no between-subject counterbalancing because the
  app has no participant-assignment mechanism. This is a stated limitation.

### 6.3 Position sampling

- Nine slots are sampled without replacement from the fixed 6 × 4 grid.
- On target-present trials, one of the nine slots is chosen uniformly as the target slot.
- On distractor-present trials, one of the remaining slots is chosen uniformly as the
  distractor slot; when both are present, the target and distractor must be at least two
  grid steps apart (Chebyshev distance ≥ 2). If the constraint fails, the generator retries
  the slot sample and the role assignment; it does not relax the constraint.
- On target-absent trials, the distractor slot is chosen uniformly from the nine slots.
- No exact quadrant balancing is applied. Positions are randomized, recorded in the
  payload, and treated as a source of noise. The response is present/absent, not a
  localization, so a left/right position bias is not expected to map onto the response
  keys; this is a design assumption, not a measured fact.

### 6.4 Intertrial priming

- Target shape (diamond) and distractor colour (red) are constant within a session.
  Feature priming is therefore constant across conditions and cannot explain a
  distractor-present vs distractor-absent difference.
- Position and response repetitions can still prime search. The design randomizes
  positions and does not constrain response repetitions beyond the cell run limits.
  Intertrial priming remains a documented limitation (Maljkovic & Nakayama, 1994;
  Found & Müller, 1996), not a controlled factor.

### 6.5 Reproducibility checks

- Seeds 0, 1, 42, -7, `Long.MAX_VALUE` and `Long.MIN_VALUE` must produce valid, identical
  lists on repeated generation.
- The payload must round-trip through encode/decode without loss.
- The generator must fail loudly if a requested count cannot be balanced under the run
  and separation constraints; it must not silently relax a constraint.

---

## 7. Practice and readiness

### 7.1 Practice

- 12 trials, 3 per cell, **without correctness feedback in v1** (D15).
- The participant sees both target states and both distractor states before the main
  block.
- Practice trials are excluded from all analysis.
- Practice is not repeatable in v1 (D16). The participant can pause or abort and start a
  new session from Home; that creates a new session with a new seed, not a continuation of
  the current one.

### 7.2 Readiness

- 8 trials, 2 per cell, **without correctness feedback in v1** (D15).
- Readiness is a familiarization block. Its trials are excluded from all analysis.
- **No accuracy gate is declared in P05 v1.** The current engine has no readiness
  accuracy gate; `ExperimentEngine` advances from the readiness block to `READY` after the
  last readiness trial. Declaring a gate in the protocol would repeat the P04 defect of a
  hashed procedure that the runner does not execute (ADR 0010; D04).
- If a gate is required, it must be implemented in the runner or engine, covered by tests,
  applied consistently (or explicitly scoped to P05), and included in the protocol hash
  with a version bump. Until then, the results screen must not claim that readiness was
  passed.
- If a gate is added later, a reasonable engineering rule is at least 6 of 8 correct
  (75%) to proceed. Any repeat of practice and readiness is **only** part of that future
  formally revised protocol, not P05 v1 (D16). The current v1 has no repeat.

### 7.3 Instructions

The instruction screen must state, in the app language:

- a diamond is the target; circles are not the target;
- a red circle may appear and should be ignored;
- answer "present" if a diamond is present, "absent" if there is no diamond;
- answer as quickly and accurately as possible;
- **no correctness feedback is shown in any block — practice, readiness or main** (D15);
- the task takes about 6–10 minutes.

The instructions must not say "the red circle will capture your attention" or otherwise
prime a capture response. They must not promise a diagnosis or a score. Omitting feedback is
deliberate: feedback could teach participants to ignore the red singleton and reduce the
effect being measured.

---

## 8. Scoring

### 8.1 Notation

For a cell `c` in {`TP_DP`, `TP_DA`, `TA_DP`, `TA_DA`}:

| Symbol | Meaning |
|---|---|
| `P_c` | presented main trials in cell `c` |
| `A_c` | accuracy-eligible trials in cell `c` (payload not inconsistent; a missing payload is allowed) |
| `C_c` | correct responses among `A_c` |
| `R_c` | correct, valid, RT ≥ 200 ms reaction times in cell `c` with a consistent payload; no upper cutoff |
| `n_c` | number of reaction times in `R_c` |
| `Acc_c` | `C_c / A_c` |
| `RT_c` | median of `R_c` |
| `MAD_c` | median of `|r - RT_c|` for `r` in `R_c` |

Practice and readiness trials never enter `P_c` or any metric.

P05 has three **primary outcomes**, all computed on the target-present cells:

| Tier | Cells / comparison | Outcomes |
|---|---|---|
| Primary | `TP_DP` vs `TP_DA` | RT capture cost, accuracy capture cost, RT variability capture cost |
| Secondary | `TA_DP` vs `TA_DA` | The same three costs for target-absent trials |
| Secondary (descriptive) | Distractor-present marginal vs distractor-absent marginal | Marginal RT, accuracy and variability comparisons |

The RT capture cost is the **headline estimand** because it is closest to the classic
additional-singleton comparison. Accuracy and variability are co-primary but caveated:
accuracy may be at ceiling, and MAD is noisy with 20–30 trials per cell. Target-absent and
marginal costs are secondary and must never be presented as the primary capture estimate
(D22).

### 8.2 Primary outcome: RT capture cost on target-present trials

```
RT_capture_cost = RT_TP_DP - RT_TP_DA
```

- Positive values mean slower responses when the colour distractor is present.
- Computed only from correct, valid responses with RT ≥ 200 ms; there is no upper cutoff.
- Reported only when `n_TP_DP ≥ 20` and `n_TP_DA ≥ 20`.
- 95% percentile bootstrap interval: resample `R_TP_DP` and `R_TP_DA` independently with
  replacement, compute the difference of medians, repeat 1000 times with fixed seed
  `50505`, and take the 2.5th and 97.5th percentiles.
- The bootstrap resamples trials within each cell; the two cells are independent, not
  paired.

### 8.3 Primary outcome (co-primary): accuracy capture cost

```
Accuracy_capture_cost = Acc_TP_DA - Acc_TP_DP
```

- Positive values mean fewer correct responses when the colour distractor is present.
- Accuracy uses every accuracy-eligible main trial; invalid responses, incorrect
  responses and out-of-window responses stay in the denominator. Missing payloads also
  stay in the denominator; only inconsistent payloads are removed (see §8.7).
- Reported only when `A_TP_DP ≥ 20` and `A_TP_DA ≥ 20`.
- 95% percentile bootstrap interval: resample correctness (0/1) within each cell with
  replacement, compute the difference of proportions, repeat 1000 times with fixed seed
  `50506`, and take the 2.5th and 97.5th percentiles.
- Each cell's accuracy is also reported with a 95% Wilson interval.

### 8.4 Primary outcome (co-primary): RT variability capture cost

```
RT_variability_cost = MAD_TP_DP - MAD_TP_DA
Relative_variability = MAD_TP_DP / MAD_TP_DA   (reported only when MAD_TP_DA > 0)
```

- Positive values mean more variable correct reaction times when the distractor is
  present.
- MAD is the primary variability measure; it is robust to a small number of slow trials
  (Ratcliff, 1993; Whelan, 2008).
- Reported only when `n_TP_DP ≥ 20` and `n_TP_DA ≥ 20`, and only when both MADs are
  defined.
- A 1000-resample bootstrap interval (fixed seed `50507`) may be reported as a descriptive
  interval. It is not a significance test. If the interval is unstable because a resample
  has a zero or near-zero MAD, the interval is omitted and the point estimate is labelled
  descriptive.
- The relative measure is unitless but unstable when `MAD_TP_DA` is small; it is shown only
  when `MAD_TP_DA` is above a practical floor (for example, 5 ms) and the sample gates are
  met.

### 8.5 Secondary outcomes: target-absent and marginal costs

The same three formulas are computed for the target-absent cells:

```
RT_capture_cost_absent      = RT_TA_DP - RT_TA_DA
Accuracy_capture_cost_absent = Acc_TA_DA - Acc_TA_DP
RT_variability_cost_absent  = MAD_TA_DP - MAD_TA_DA
```

These describe interference with rejecting target absence. They are secondary because the
classic additional-singleton task has the target present on every trial, and because
target-absent reaction times include search termination and decision processes. They are
reported with the same sample gates and CIs (seeds `50505`/`50506`/`50507` applied to the
absent cells).

Marginal comparisons collapse across the other factor:

```
RT_capture_cost_marginal      = median(RT of all distractor-present cells)
                              - median(RT of all distractor-absent cells)
Accuracy_capture_cost_marginal = accuracy(all distractor-absent cells)
                              - accuracy(all distractor-present cells)
```

The target-present/absent mix is exactly 60/60 within each distractor level, so the
marginal is not confounded by an unequal target mix. It is still **secondary and
descriptive** and is not a substitute for the cell-level primary comparison (D22).

### 8.6 Overall descriptive metrics

- Overall accuracy = total correct / total accuracy-eligible main trials, with a 95%
  Wilson interval.
- Overall median RT and MAD for all correct, valid main trials with RT ≥ 200 ms.
- Per-cell accuracy, median RT and MAD, with `n` and the applicable interval.
- Present-response rate = `PRESENT` answers / all accuracy-eligible main trials. Target
  presence is 50/50, so this rate is also a response-bias diagnostic.
- Counts for every exclusion category and every data-quality flag.

### 8.7 Exclusion cascade and accuracy denominator

Each main trial is classified once, in this order:

1. **Inconsistent payload** — the payload decodes but fails `CaptureLayout.validate()`, or
   its target/distractor flags contradict the recorded condition. Counted in
   `inconsistentPayload` and excluded from both accuracy and reaction-time analysis. It is
   the only class excluded from the accuracy denominator.
2. **Missing payload** — the payload is empty or cannot be decoded. Counted in
   `missingPayload`, included in the accuracy denominator (the recorded condition and the
   answer are still known), excluded from reaction time.
3. **Invalid** — `validity == INVALID` or `reactionTimeMs == null`. Counted in `invalid`,
   included in the accuracy denominator, excluded from reaction time.
4. **Incorrect** — `isCorrect == false`. Counted in `incorrect`, included in the accuracy
   denominator, excluded from reaction time.
5. **Too fast** — `reactionTimeMs < 200`. Counted in `tooFast`, included in the accuracy
   denominator, excluded from reaction time.
6. **Valid RT** — correct, valid, RT ≥ 200 ms, with a consistent payload. Counted in
   `validRt` and entered into `R_c`. There is no upper cutoff.

The six counts sum to the number of presented main trials. The accuracy denominator is
`presented main trials - inconsistentPayload`. A trial that is both incorrect and too fast
is counted as incorrect because correctness precedes the RT bound; a trial that is invalid
and incorrect is counted as invalid. This precedence must be tested.

**Payload rule (D17):** a missing payload cannot verify the stimulus configuration, but
accuracy may still be computed from the recorded condition and response if those fields are
valid; RT/capture must exclude it. An inconsistent payload cannot be trusted at all and is
excluded from both accuracy and RT. The two classes must be counted separately.

Accuracy includes missing-payload, invalid, incorrect and too-fast responses because their
`isCorrect` value is still defined. This matches P02–P04. An inconsistent payload is
different: the trial contradicts itself or its recorded condition, so it is excluded from
accuracy as well as RT. This matches P04's `inconsistentPayload` treatment. A missing payload
stays in the accuracy denominator, matching P04's `missingPayload` treatment; it is excluded
only from RT because the stimulus cannot be reconstructed. Long RTs are not a separate
exclusion class in P05 v1; they remain in accuracy and in RT when correct/valid.

### 8.8 Minimum sample gates

| Metric | Gate | If not met |
|---|---|---|
| Cell accuracy point estimate | `A_c ≥ 1` | not reported |
| Cell accuracy Wilson interval | `A_c ≥ 10` | point estimate only |
| Cell median RT / MAD | `n_c ≥ 10` | not reported |
| Primary RT capture cost (`TP_DP` vs `TP_DA`) | `n_c ≥ 20` in both compared cells | not reported |
| Secondary target-absent RT cost (`TA_DP` vs `TA_DA`) | `n_c ≥ 20` in both compared cells | not reported |
| Primary accuracy capture cost (`TP_DP` vs `TP_DA`) | `A_c ≥ 20` in both compared cells | not reported |
| Secondary target-absent accuracy cost (`TA_DP` vs `TA_DA`) | `A_c ≥ 20` in both compared cells | not reported |
| Variability capture cost | `n_c ≥ 20` in both cells and both MADs defined | point estimate only or not reported |
| Overall accuracy | any accuracy-eligible main trial | not reported |
| Overall median RT / MAD | any valid RT | not reported |

The shared `ScoringPolicy.minimumValidPerCell` (20) is used as the per-cell RT gate for
capture costs. The shared `minimumCorrectTrialsPerCondition` (20) is used as the gate for
accuracy capture costs. **Both gates are applied per factorial cell**, not across a broader
condition (D18). This is a deliberate reading of fields whose names are inherited from
P01–P04; the `minimumCorrectTrialsPerCondition` name says "per condition" but P05 uses it
per cell. This naming mismatch is documented here and in ADR 0012; a future shared-type
migration should rename the fields to `minimumValidRtPerCell` and
`minimumAccuracyPerCell`. The semantic mapping must be explicit in code and tests.

A separate `cellMedianMinimum=10` remains in `DesignSpec.parameters`. D19 Option C makes
no shared-model change, so no scoring-configuration field is added.

When a metric is not reported, the results screen shows the app's "insufficient data"
label and the relevant `n`; it does not show a zero or a guessed value.

### 8.9 What is deliberately not computed

- **No composite capture score.** RT cost, accuracy cost and variability cost are
  separate. An inverse-efficiency score (`RT / accuracy`) would mix speed and accuracy and
  has unstable variance.
- **No d′ or c.** The task is a yes/no detection task, but the question is the distractor
  effect, not absolute sensitivity. A d′ contrast between distractor-present and
  distractor-absent trials would mix target detection with distractor presence and would
  invite an over-read. If a future version needs SDT, it must be a separate, documented
  metric with its own assumptions.
- **No Cowan's K or capacity estimate.** The task is not a working-memory task.
- **No percentile, IQ, norm or diagnosis.** The app has no normative sample for P05.
- **No p-values and no significance claims.** CIs describe precision in this session.

### 8.10 Interpretation rules for the results screen

- Report the primary RT capture cost with its 95% CI and `n` on both cells.
- If the CI includes zero, say: "This session's estimate is compatible with no difference;
  it is not evidence that capture is absent." Do not say "no capture."
- If accuracy is at or near ceiling in both distractor conditions, say that the accuracy
  cost is uninformative.
- If the RT cost is negative while the accuracy cost is positive, show the speed-accuracy
  trade-off caution and do not interpret the RT cost alone.
- If the response-bias flag is raised, say that the present/absent rate was unbalanced.
- If the exclusion rate is high, show the exclusion counts before the capture cost.
- Always show the limitations: one session, wide interval, strategy-dependent capture,
  device/viewing variability, colour vision, no eye tracking, L0 evidence.
- Never say "your attention was captured," "you have poor attentional control," or any
  diagnostic/trait claim. Say "in this session, correct target-present responses were
  X ms slower with the colour distractor (95% CI [a, b])."

### 8.11 Precision caution

With 30 trials per cell and a typical reaction-time standard deviation of roughly
200 ms, the standard error of a median is roughly 45 ms per cell and the standard error of
a difference of medians is roughly 65 ms. These are illustrative calculations from an
assumed SD, not measured values. A 20–30 ms capture cost is therefore small relative to
the sampling error of a single session. The interval, not the point estimate, is the
honest summary. If a precise individual estimate is required, a future version needs more
trials per cell (for example, 60) and a reliability study; that is a separate protocol
version, not a silent change to P05 v1.

---

## 9. Exclusion rules and data-quality flags

### 9.1 Trial-level exclusions

The exclusion cascade is defined in §8.7. It is the only place where trials are removed
from a metric. The results screen must show every count, not just the valid count:

| Count | Meaning | Enters accuracy denominator? | Enters RT analysis? |
|---|---|---:|---:|
| `inconsistentPayload` | decodes but fails validation or contradicts the recorded condition | no | no |
| `missingPayload` | empty or undecodable payload | yes | no |
| `invalid` | negative/missing reaction time | yes | no |
| `incorrect` | wrong present/absent answer | yes | no |
| `tooFast` | RT < 200 ms | yes | no |
| `validRt` | correct, valid, RT ≥ 200 ms, payload consistent | yes | yes |

Practice and readiness are excluded by block before this cascade. They are counted
separately as `practiceTrials` and `readinessTrials`; they are not part of the main-trial
denominator.

### 9.2 Data-quality flags

Flags are descriptive labels shown with the metrics. They are not scores, grades or
diagnoses. Thresholds are engineering decisions; a change to a threshold is a protocol
change and must be hashed and versioned.

| Flag | Definition | Action |
|---|---|---|
| `missingPayload` | one or more main responses have an empty or undecodable payload | show the count; these stay in accuracy and are excluded from RT; if > 5% of main trials, show a prominent warning |
| `inconsistentPayload` | one or more payloads fail validation or contradict the recorded condition | show the count; these are excluded from accuracy and RT; if > 5% of main trials, show a prominent warning and do not present the capture cost as interpretable |
| `invalidRt` | one or more main responses are `INVALID` or have a null RT | show the count; these stay in accuracy |
| `highRtExclusion` | `(invalid + tooFast) / P_main > 0.20` | show the exclusion counts before the capture cost; interpret with caution. Long RTs are not excluded in v1 |
| `lowAccuracy` | overall accuracy < 0.60 | show the caution; near-chance performance makes the RT cost hard to interpret |
| `chanceAccuracy` | the 95% Wilson interval for overall accuracy includes 0.50 | show "performance was compatible with chance"; do not present a capture cost as meaningful |
| `ceilingAccuracyTargetPresent` | accuracy ≥ 0.95 in both `TP_DP` and `TP_DA` | report the target-present accuracy cost as uninformative; the RT cost may still be reported |
| `ceilingAccuracyTargetAbsent` | accuracy ≥ 0.95 in both `TA_DP` and `TA_DA` | report the target-absent accuracy cost as uninformative; this flag is separate from the target-present flag |
| `responseBias` | present-response rate outside 0.35–0.65 | show the rate; target presence is 50/50, so an extreme rate suggests a bias |
| `underpoweredCell` | any cell has `A_c < 20` or `n_c < 20` | show "insufficient data" for the affected metric; never show a capture cost computed from fewer trials |
| `fastGuessing` | median correct RT < 300 ms, or more than 20% of correct RTs < 300 ms | show the caution; the participant may be responding before searching |
| `droppedFrames` | more than 10% of main trials have `droppedFrames > 0` | show the count; timing quality may be reduced |
| `speedAccuracyTradeoff` | target-present accuracy cost > 0.05 and RT cost < 0, or accuracy cost < -0.05 and RT cost > 0 | show the caution in §10; do not interpret the RT cost alone |
| `incompleteSession` | fewer than 120 main trials were presented | show the presented count; all metrics use the presented denominator |
| `protocolHashMismatch` | the session's stored protocol hash differs from the hash of the protocol used to analyse it | show a warning; do not compare the session with other sessions or norms |

P05 v1 also shows a readiness limitation: no accuracy gate was applied, and the 8
readiness trials are familiarization. This is a limitation, not a data-quality flag.

The two ceiling flags are deliberately separate (D20): a ceiling in target-present
accuracy does not imply a ceiling in target-absent accuracy, or vice versa. Each flag
applies only to its own cell pair.

The flags may be combined. For example, `lowAccuracy` and `fastGuessing` together suggest
that the participant traded accuracy for speed; the results screen should say so in plain
language.

### 9.3 What is never done

- No trial is silently dropped. Every exclusion is counted and displayed.
- No capture cost is computed from a cell below the minimum sample gate.
- No metric is imputed, interpolated or replaced with a zero.
- No session is compared with a norm, because there is no P05 norm.
- No participant is labelled "inattentive," "impaired" or "low ability" on the basis of a
  flag.

---

## 10. Speed-accuracy trade-offs

- The instructions ask for both speed and accuracy. There is no deadline and no instruction
  to prioritise speed.
- RT capture cost is computed on correct trials only. Accuracy capture cost is computed on
  every accuracy-eligible trial. They answer different questions and are never combined
  into a single score.
- If the distractor makes responses faster but less accurate, the RT cost can be negative
  while the accuracy cost is positive. This is a speed-accuracy trade-off, not facilitation.
  The `speedAccuracyTradeoff` flag is raised and the results screen says that the RT cost
  should not be interpreted alone.
- If the distractor makes responses slower but more accurate, the same caution applies in
  the opposite direction: the RT cost may overstate interference.
- If accuracy is at ceiling in both conditions, the accuracy cost is uninformative and the
  RT cost is the primary signal. If accuracy is near floor, the RT cost is uninterpretable
  because correct trials are a selected subset.
- The design does not fit a drift-diffusion or race model in v1. Such a model would need
  more trials per cell and explicit assumptions; it is future work, not a silent addition.
- The design does not compute an inverse-efficiency score (`RT / accuracy`) or any other
  composite. Those scores mix distinct processes and have unstable variance.

---

## 11. Scientific limitations and confounding variables

### 11.1 Construct and strategy

- Capture is not a pure stimulus-driven quantity. It depends on the participant's
  attentional set (Folk et al., 1992; Bacon & Egeth, 1994), the breadth of the attentional
  window (Belopolsky et al., 2007), selection history and statistical regularities
  (Wang & Theeuwes, 2018), and can be actively suppressed (Gaspelin et al., 2015, 2017;
  Gaspelin & Luck, 2018).
- A shape-singleton target may encourage a singleton-detection strategy. The instructions
  ask for the diamond, but strategy cannot be fully controlled. A capture cost in this task
  is therefore conditional on the search set, not a general "salience" effect.
- The task uses a static colour singleton, not an abrupt onset. It does not measure onset
  capture (Yantis & Jonides, 1984; Theeuwes, 1995).
- Target-absent trials turn the task into yes/no detection. Their RTs include search
  termination and decision processes; they are secondary by design.

### 11.2 Design and stimulus

- Distractor presence changes the display from one colour to two colours. The comparison
  is the standard additional-singleton comparison, but colour heterogeneity is a residual
  confound that cannot be removed without changing the manipulation.
- The target diamond has a smaller area than a circle with the same bounding box. This
  difference is constant across distractor conditions, so it cancels in the capture
  contrast, but it may affect overall difficulty.
- The distractor colour is fixed (red) within a session. A different distractor colour
  might produce a different capture cost; the design does not generalize across colours.
- Red is also the target colour in P02 and P03. A participant with prior exposure may have
  a learned red-target association, which could inflate the capture cost. The app does not
  randomize experiment order or counterbalance colour history; this is a carryover
  limitation, not something the current design eliminates. A future version could use a
  colour that is not a target elsewhere (for example orange) or randomize the distractor
  colour **across sessions**. Orange is not automatically preferable: its luminance
  difference from the blue base is substantially larger (ΔL* 8.10 vs 1.78), so switching
  trades a carryover confound for a luminance confound. Randomizing **within** a session is
  not proposed for v1 because it adds a factor, reduces trials per colour and introduces
  colour priming (D05).
- P05 v1 deliberately omits correctness feedback in practice and readiness (D15). Feedback
  could teach participants to ignore the red singleton or otherwise alter their strategy,
  reducing capture in the main block. The cost is slower response-mapping learning and no
  feedback-based comprehension check; whether no-feedback practice is sufficient is an
  assumption, not a measured fact. If a future version adds feedback, it must be treated as
  a strategy manipulation and versioned.
- The item radius is 3.2% of the shorter screen side, clamped to 12–24 dp; the clamp makes
  rendered size slightly screen-dependent within a bounded range (D21). The target diamond
  uses the same bounding-box diameter as the circles.
- The base and distractor colours are near-isoluminant for normal colour vision. A
  participant with colour-vision deficiency may see a luminance difference instead of, or
  in addition to, a chromatic difference.
- The fixed dark stimulus background controls contrast but differs from the app's light
  theme. This is deliberate; it is not a general UI redesign.
- The display size is fixed at nine items. The design cannot estimate a set-size slope and
  does not generalize to cluttered scenes or to a narrow attentional window.
- Target and distractor positions are randomized, not exactly counterbalanced by quadrant.
  Position and response priming remain possible (Maljkovic & Nakayama, 1994;
  Found & Müller, 1996).

### 11.3 Measurement and sample

- Reaction time is an indirect measure of capture. A RT cost can reflect initial orienting,
  delayed disengagement, or both. No eye tracking or ERP is used, so no oculomotor or
  neural claim is made.
- Thirty trials per cell give a wide confidence interval. A single session cannot resolve a
  small capture cost; a CI that includes zero is not evidence that capture is absent.
- Accuracy may be at ceiling, making the accuracy capture cost uninformative.
- MAD is more robust than SD but still noisy with 20–30 trials per cell. The variability
  cost is descriptive, not a precise individual estimate.
- The 200 ms lower cutoff removes anticipations but may also remove some genuine fast
  responses. There is **no upper RT cutoff** in v1 (D14 rejected); long correct/valid
  responses stay in RT, so median and MAD are used and the distribution may have a long
  right tail. The exclusion counts are reported.
- The task has no readiness accuracy gate in v1. Inattentive or confused participants may
  contribute noisy main-block data; the data-quality flags are the only mitigation.

### 11.4 Device, language and evidence

- Screen size, viewing distance, refresh rate and touch latency vary across devices and are
  not controlled. Reaction times include input dispatch latency.
- The Persian instructions and the stimulus colours have not been participant-validated.
- P05 is designed at evidence level L0: the protocol follows a published paradigm, but
  this implementation has no independent validation, no normative sample and no
  test-retest study.
- One session is not a stable trait estimate. Robust experimental effects do not guarantee
  reliable individual differences (Hedge et al., 2018); test-retest reliability is a known
  concern for value-driven and value-modulated capture measures (Anderson & Kim, 2019;
  Garre-Frutos et al., 2024). No reliability claim is made for P05.
- The results are descriptive and must not be presented as a diagnosis, an IQ score, a
  percentile or a measure of "attention ability."

---

## 12. Persian RTL and English LTR requirements

- The app language is Persian (`fa-IR`) by default; English (`en`) is optional. The layout
  direction follows the language.
- The stimulus array is spatial and is **not** mirrored in RTL. Only text, buttons and
  navigation mirror. Slot coordinates are physical and language-independent.
- All user-facing strings must exist in `values/` (Persian default) and `values-en/`
  (English), following the existing P02–P04 convention in this repository. There is no
  separate `values-fa/` in this app.
- Required strings include: task title, instruction title, instruction body, instruction
  rule, start-practice label, present/absent button labels, practice/readiness/main badges,
  pause/resume labels, trial counter, exclusion labels, metric labels, data-quality flag
  labels, "insufficient data", and the limitation text.
- The Persian title is provisionally «آزمون ربایش توجه» and the English title is
  "Attentional Capture Task". The Persian wording requires language review before release;
  it is not a scientific claim.
- Numeric values and units are wrapped in bidi isolation (`RT 448 ms`, not `ms 448`),
  matching P01–P04.
- Button order is mirrored in RTL: present on the leading side, absent on the trailing
  side. The order is fixed within a language and recorded as a limitation.
- Layouts are tested at 100% and 200% font scale in both directions. Button labels wrap;
  buttons grow; touch targets remain at least 48 dp.
- No user-facing string is hardcoded in a Kotlin file. Earlier stabilization work found
  hardcoded Persian history/status labels; P05 must not repeat that.

---

## 13. Accessibility and visual-display considerations

- Minimum touch target 48 dp for both response buttons.
- Content descriptions for both response buttons and the stimulus container.
- High-contrast button surfaces and text in both themes; button colours are neutral and do
  not reuse the blue/red stimulus colours.
- Font scaling up to 200%: labels wrap, buttons grow, and the stimulus card remains
  visible. The nine-item array scales with the stimulus card; item radius is clamped to a
  practical range.
- Dropped-frame counts are recorded and shown as a data-quality flag, never as a score.
- The task is fully visual; no sound is required.
- The stimulus background is fixed dark (`#0B0F14`) in both themes to hold contrast
  constant. This is a deliberate experimental control, not a theme regression.
- Colour vision is a known limitation. The app does not screen for colour-vision
  deficiency and must not claim that the task is colour-blind friendly.

---

## 14. Architecture requirements (Stage 5B)

### 14.1 Module and registry

- New module: `:experiments:capture`, pure Kotlin/JVM, no Android or Compose.
- Files: `CaptureProtocol`, `CaptureTrialGenerator`, `CaptureAnalysis`.
- Register in `ObserverExperiments.default()` as:
  - experiment id `P05`
  - analysis id `P05.capture.v1`
- Domain: `CognitiveDomain.PERCEPTION`.
- Proposed protocol version `1.0.0`, scoring version `1.0.0`. The version is frozen only
  when the executed procedure matches this document; if the runner cannot execute a
  declared rule, the document or the runner must change before registration.
- Protocol hash via `ProtocolHasher.hash`; never a legacy hash.
- The runner resolves protocol and generator from the registry, as for P02–P04.

Every value that changes the trials, the stimulus or the metrics must be hashed. **D19 is
approved as Option C:** all of the values below, including the bootstrap seeds, live in
`DesignSpec.parameters` and are hashed through the existing canonical `parameter.<key>`
lines. No seed field is added to `ScoringPolicy`, `ProtocolHasher` is not modified, no
conditional hashing and no `AnalysisConfig`/schema migration is introduced, and P01–P04
canonical hashes and stored sessions are unaffected.

| Parameter | Value | Why it must be hashed |
|---|---:|---|
| `setSize` | 9 | Changes the display and the task difficulty |
| `fixationMs` | 500 | Changes the executed procedure |
| `itemRadiusPercent` | 3.2 | Changes stimulus size |
| `itemRadiusMinDp` | 12 | Changes the rendered size on small screens |
| `itemRadiusMaxDp` | 24 | Changes the rendered size on large screens |
| `background` | `0B0F14` | Changes item-background contrast |
| `baseColor` | `3B82F6` | Changes the target/base colour |
| `distractorColor` | `E5484D` | Changes the colour singleton |
| `targetShape` | `DIAMOND` | Changes the target-defining feature |
| `targetStateMaxRun` | 3 | Generator-level run constraint |
| `distractorStateMaxRun` | 3 | Generator-level run constraint |
| `positionMinSeparation` | 2 | Target/distractor spacing constraint |
| `bootstrapSeedRt` | 50505 | Makes the RT bootstrap interval deterministic and reproducible |
| `bootstrapSeedAccuracy` | 50506 | Makes the accuracy bootstrap interval deterministic and reproducible |
| `bootstrapSeedVariability` | 50507 | Makes the variability bootstrap interval deterministic and reproducible |
| `cellMedianMinimum` | 10 | Gates the cell median/MAD display |

The following values already live in `ScoringPolicy` and are hashed by the existing canonical
scoring lines. D19 Option C does not change them.

| Scoring parameter | Current value | Why it must be hashed |
|---|---:|---|
| `minimumValidPerCell` (RT) | 20 per factorial cell | Gates RT capture costs |
| `minimumCorrectTrialsPerCondition` (accuracy) | 20 per factorial cell | Gates accuracy capture costs; name is inherited and documented as a mismatch (D18) |
| `bootstrapResamples` | 1000 | Changes every bootstrap interval |
| `confidenceLevel` | 0.95 | Changes every interval |

Stage 5B may add keys if a new value changes behaviour, but it must not introduce a
procedure or metric value that is absent from the hash. A change to any design or scoring
value changes the protocol identity and requires a version bump. Under D19 Option C the
seeds stay in `DesignSpec.parameters` for P05 v1; a future relocation is a separate
architectural decision and must not be folded into P05.

### 14.2 Model and payload

Additive changes to `:core:model`:

- `CaptureShape` enum: `CIRCLE`, `DIAMOND`.
- `CaptureRole` enum: `BASE`, `TARGET`, `DISTRACTOR`.
- `CaptureItem(x: Float, y: Float, shape: CaptureShape, role: CaptureRole)`.
- `CaptureLayout(setSize: Int, targetPresent: Boolean, distractorPresent: Boolean,
  backgroundColor: Int, baseColor: Int, distractorColor: Int, items: List<CaptureItem>)`
  with `encode()`, `decode()` and `validate()`.
- `Stimulus.capture: CaptureLayout? = null`.

Proposed payload format v1:

```
v1|size=9|target=1|distractor=1|bg=0B0F14|base=3B82F6|dist=E5484D|items=x,y,shape,role;...
```

- `shape` is `C` (circle) or `D` (diamond).
- `role` is `B` (base), `T` (target) or `X` (distractor).
- `target` and `distractor` are `1`/`0` flags; they must agree with the item roles.
- `bg`, `base` and `dist` are `RRGGBB` hex values. The payload is self-describing, so an
  exported row can be rendered without the app.
- `validate()` must check:
  - `setSize == 9` and item count == 9;
  - positions are unique and inside `[0,1]`;
  - exactly one `T` item when `targetPresent`, zero otherwise;
  - exactly one `X` item when `distractorPresent`, zero otherwise;
  - the `T` item is a diamond; the `X` item is a circle; all other items are circles;
  - the `T` item uses the base colour and the `X` item uses the distractor colour;
  - no item is both `T` and `X`;
  - `base != dist`;
  - when both `T` and `X` are present, their grid positions are at least two steps apart.
- `validate()` checks the flags against the item roles; the analysis separately
  cross-checks both against the recorded condition. A mismatch is an
  `inconsistentPayload`.
- A payload that decodes but fails validation or contradicts the condition is counted as
  `inconsistentPayload` and excluded from accuracy and RT. An empty or undecodable payload
  is counted as `missingPayload`, stays in the accuracy denominator and is excluded from
  RT. Neither is guessed or repaired. This is the same rule as §8.7 (D17): accuracy may
  still be computable from the recorded condition and response, but RT/capture must not use
  a stimulus that cannot be verified.
- v1 records are the first format. If the format ever changes, follow P04's versioned
  decode pattern (v1 remains readable, encode writes the new version).

### 14.3 Engine payload encoding (critical)

`ExperimentEngine.submit` currently encodes the stimulus payload as:

```kotlin
stimulusPayload = trial.stimulus.search?.encode()
    ?: trial.stimulus.changeDetection?.encode()
    ?: ""
```

P05 must add `trial.stimulus.capture?.encode()` to this chain. If this is missed, every P05
response stores an empty payload, every trial is counted as `missingPayload`, accuracy may
still be computable from the stored condition, but no RT or capture metric can be verified
from the stimulus. This is exactly the P04 defect recorded in ADR 0010. Stage 5B must
include a test that submits a P05 trial through the engine and asserts that the stored
`TrialResponse.stimulusPayload` is non-empty, decodes, and validates.

### 14.4 Runner

- New P05 instruction screen and stimulus screen in `:feature:runner`.
- The stimulus renderer draws circles and diamonds from `CaptureLayout`, using the
  background, base and distractor hex colours in the payload. It must not hardcode colours
  in UI code in a way that can drift from the payload.
- Layout: nine items on the 6 × 4 grid; the stimulus card uses the fixed background; the
  array is drawn after a 500 ms fixation cross.
- Presentation timing: call the existing `onStimulusDrawn()` path, which posts
  `FrameTimer.awaitFrameNanos()` and records `presentedAtNanos` in the Choreographer
  callback after the array is drawn. Do not use `frameTimeNanos` as the RT base
  (ADR 0011).
- Response buttons: present/absent, neutral colours, enabled after presentation, pointer
  events use `down.uptimeMillis * 1_000_000` (the existing `SearchAnswerButton` pattern).
- **No correctness feedback in any block — practice, readiness or main** (D15). This is a
  deliberate P05 v1 choice so feedback does not teach participants to ignore the red
  singleton or change strategy. The UI must not show a correctness label, checkmark,
  colour-coded border or toast in any block.
- Pause/resume must work in practice, readiness and main, matching P01–P04.
- The runner reads the protocol from the registry; it must not import P05 internals.

### 14.5 Results

- Add a P05 branch to `ResultsViewModel`/`ResultsScreen`.
- Do not dereference a nullable metric unconditionally. The P04 Stage 4D defect
  (`detection!!` crashed P04 results) is the precedent. Use an explicit `when` on
  `experimentId` and a null-safe fallback.
- Display: overall accuracy with Wilson CI; per-cell accuracy, median RT and MAD with `n`;
  the **primary target-present** costs (`TP_DP` vs `TP_DA`) for RT, accuracy and
  variability with bootstrap CIs; the **secondary target-absent** costs (`TA_DP` vs
  `TA_DA`) and marginal comparisons, clearly labelled as secondary; exclusion counts;
  data-quality flags; limitations.
- Show "insufficient data" for every metric below its gate. Never show a zero in place of a
  missing metric.
- Show the session's protocol version/hash and a warning if the hash differs from the
  current protocol.
- No composite score, percentile, diagnosis or trait language.

### 14.6 Statistics

- Reuse `Statistics.median`, `Statistics.medianAbsoluteDeviation` and `Statistics.wilson`.
- P05 needs percentile bootstrap intervals for a difference of medians, a difference of
  proportions and a difference of MADs. They may be implemented privately in
  `CaptureAnalysis`, following the P02/P04 pattern, or added as additive helpers in
  `:core:measurement` with tests. If added to shared code, do not change existing
  behaviour.
- Fixed bootstrap seeds: `50505` (RT), `50506` (accuracy), `50507` (variability). The
  resample count is `bootstrapResamples` (1000 in v1) and the confidence level is
  `confidenceLevel` (0.95). **D19 is approved as Option C:** the seeds stay in
  `DesignSpec.parameters` for P05 v1 and remain hashed through the canonical
  `parameter.<key>` lines. No `ScoringPolicy`/`ProtocolHasher` change, no conditional
  hashing and no `AnalysisConfig`/schema migration is required or approved.
- No p-values; no normal-theory tests; no multiple-comparison claims.

### 14.7 Database and export

- No schema migration. `trial_responses.stimulusPayload` stores the P05 v1 payload.
- `condition` stores one of `TP_DP`, `TP_DA`, `TA_DP`, `TA_DA`.
- CSV export uses the existing stable column order; the payload column is already present.
  JSON export includes the session metadata and all responses. The payload is
  self-describing, so an exported row can be rendered independently.
- The data dictionary should be updated in Stage 5B to document the P05 payload and
  condition codes; it is not modified in Stage 5A to keep the deliverable scope exact.

### 14.8 Compatibility and performance

- P01–P04 protocol versions, hashes, scoring and UI paths must remain unchanged. Registry
  parity tests must still pass.
- No new permissions, no network, no new image assets, no new third-party dependency.
- Nine items are drawn in a single Compose `Canvas`; there is no async image loading and no
  per-item recomposition. The renderer must not allocate per-frame state unnecessarily.
- The protocol/scoring parameters that change the procedure or the metrics must be in
  `DesignSpec.parameters` or `ScoringPolicy` so they are covered by the protocol hash.

---

## 15. Trial flow

### 15.1 Single trial

1. A central fixation cross is shown for 500 ms.
2. The fixation disappears and the nine-item search array is drawn on the fixed dark
   stimulus card.
3. The frame callback records `presentedAtNanos`; response buttons become active.
4. The participant presses Present or Absent.
5. The pointer-down timestamp is recorded; the engine builds the response; the response is
   persisted before the engine advances.
6. The next trial begins with a fixation cross.

No correctness feedback is shown in any block in P05 v1 — practice, readiness or main
(D15). This avoids teaching participants to ignore the red singleton or change strategy.

### 15.2 Block flow

1. Instructions screen (language-aware), with a start-practice action.
2. Practice block: 12 trials, 3 per cell, without correctness feedback (D15).
3. Readiness block: 8 trials, 2 per cell, without correctness feedback; no accuracy gate in
   v1 (D04, D15).
4. Ready countdown, then the main block: 120 trials, 30 per cell, without correctness
   feedback (D15).
5. Completion → results.

Pause is available in practice, readiness and main. Resume returns to a ready countdown,
not directly into a trial, so the participant is not asked to respond before the array is
on screen.

### 15.3 Timing and crash recovery

- `presentedAtNanos` is captured in the Choreographer callback after the array is drawn.
- `respondedAtNanos` comes from the pointer-down event, on the same
  `SystemClock.uptimeMillis()` base (ADR 0011).
- Dropped frames are counted during the array presentation window.
- Every response is persisted before the session advances. A failed write blocks the
  advance and offers a retry; it does not lose the trial.
- A killed app restores the session, replays persisted responses and lands on the next
  unsaved trial. The P05 protocol hash and seed are stored on the session, so the trial
  list can be regenerated exactly.

---

## 16. Proposed test strategy

### 16.1 Protocol and generator (JVM)

- Protocol passes `ProtocolValidator`; hash is canonical, stable and 64 lowercase hex.
- 140 trials total: 12 practice, 8 readiness, 120 main.
- Practice 3 per cell; readiness 2 per cell; main 30 per cell.
- Main marginals: 60 target-present, 60 target-absent, 60 distractor-present, 60
  distractor-absent.
- No run longer than 3 for the cell code, the target state or the distractor state.
- Every target-present trial has exactly one diamond; every target-absent trial has zero.
- Every distractor-present trial has exactly one red circle; every distractor-absent trial
  has zero.
- The target is never red; the distractor is never a diamond; no item is both.
- All items have unique positions; target/distractor separation is at least two grid steps
  when both are present.
- Seeded reproducibility for seeds `0`, `1`, `42`, `-7`, `Long.MAX_VALUE`,
  `Long.MIN_VALUE`.
- The generator fails loudly if a constraint cannot be satisfied.

### 16.2 Payload

- Encode/decode round-trip preserves size, flags, background, base/distractor colours, item
  positions, shapes and roles.
- Malformed payloads are rejected: wrong size, wrong item count, duplicate positions,
  unknown shape/role, two targets, two distractors, target as circle, distractor as
  diamond, target using distractor colour, distractor using base colour, equal base and
  distractor colours, adjacent target/distractor.
- A valid payload with `targetPresent=false`/`distractorPresent=false` decodes and
  validates.

### 16.3 Analysis

- Exclusion cascade counts sum to presented main trials.
- Accuracy denominator = presented main - inconsistentPayload; missing payloads stay in
  accuracy.
- Accuracy includes missing-payload, invalid, incorrect, too-fast and too-slow trials;
  inconsistent payloads are excluded.
- Cell accuracy, median RT and MAD with the documented gates.
- Primary RT capture cost, accuracy capture cost and variability cost match hand-computed
  values on a small synthetic response set.
- Bootstrap intervals use the fixed seeds and are deterministic; an empty or underpowered
  cell returns null, not a fabricated interval.
- Each data-quality flag fires at its threshold and does not fire below it.
- A response whose payload condition contradicts its recorded condition is counted as
  `inconsistentPayload` and excluded.
- Empty input returns an empty, valid result; it does not crash.
- The analysis does not compute d′, c, K, a composite score or a p-value.

### 16.4 Golden data

- One fixed seed with hand-computed expected counts, cell assignments and at least one
  synthetic response set with known accuracy/RT costs. The golden values are computed from
  the formulas in §8, not copied from a real participant.
- The golden test covers the exclusion cascade, the sample gates and the CI seeds.

### 16.5 Engine and registry

- Submitting a P05 trial through `ExperimentEngine` stores a non-empty, decodable,
  valid payload (the P04 defect regression test).
- `ExperimentRegistry` registers P05 with analysis id `P05.capture.v1`; duplicate
  `id@version` is rejected; P01–P04 remain registered and unchanged.
- A restored P05 session replays persisted responses and resumes at the next unsaved trial.

### 16.6 Compose and UI

- Instructions → practice → readiness → ready → main → results flow with a fake clock.
- No correctness feedback is shown in practice, readiness or main; the test asserts that no
  feedback label/checkmark/colour-coded state appears in any block (D15).
- Present and Absent buttons are usable at 100% and 200% font scale, in RTL and LTR.
- Pause and resume work in all blocks.
- The results screen shows every required metric, `n`, the CI and the limitations; it does
  not crash when a metric is null. Primary target-present and secondary target-absent
  results are visually distinguished (D22).
- The P05 entry is visible on Home and navigates to the runner.

### 16.7 Instrumented and on-device

- Room round trip, unique constraint and cascade delete remain unchanged (reused).
- Export contains the payload column and the P05 condition codes; the payload parses.
- A real-clock UI flow test injects pointer events stamped with
  `SystemClock.uptimeMillis()`; Compose `performClick` timestamps are not used for P05
  timing (ADR 0011).
- **Safe on-device validation route (proposed; none of these steps has been executed in
  Stage 5A):**
  1. Build the debug APK.
  2. Install the app and test APKs manually with `adb install -r -t` (the app-debug APK and
     the androidTest APK).
  3. Confirm the instrumentation is registered with `pm list instrumentation`.
  4. Run the instrumented test with
     `adb shell am instrument -w -r -e class <test-class> <pkg>.test/androidx.test.runner.AndroidJUnitRunner`.
  5. Execute a complete P05 session on a real device or emulator.
  6. Pull the database and exported files through the package-access workflow
     (`adb exec-out run-as <pkg> ...`), including `-wal` and `-shm` companions for the DB.
  7. Verify 120 main rows, the four cell counts, non-empty parseable payloads and a
     computable capture cost.
- **Do not** run `connectedDebugAndroidTest` before pulling the database: that task can
  uninstall the app, after which `run-as`/package access fails. If it is used, reinstall the
  APKs and re-run the manual route before pulling data.
- A green build or a passing unit test is not evidence that the on-device science reached
  the data. Report actual `TEST-*.xml` / `am instrument` counts, device/API level and the
  DB-vs-export comparison. No such execution has been claimed in Stage 5A.

### 16.8 Acceptance criteria for Stage 5B

- `:experiments:capture:test` passes.
- `:experiments:registry:test` passes; P01–P04 parity tests pass.
- `:feature:runner:assembleDebug` and `:feature:results:assembleDebug` pass.
- `:app:assembleDebug` passes.
- `:app:lintDebug` has zero errors attributable to P05; pre-existing lint issues are
  reported separately.
- `:app:testDebugUnitTest` passes.
- A real-device or emulator P05 session completes; its payloads parse and its metrics are
  computed.
- The exported CSV/JSON contains the P05 payload and the four condition codes.
- No P01–P04 protocol or scoring change.

---

## 17. Scientific references

All bibliographic metadata below was checked against Crossref (DOI, title, journal,
volume, issue, pages and year) during Stage 5A. Where a publisher's online-first year
differs from the volume year, the volume year is used and the DOI is given so the record
can be checked.

- Anderson, B. A., & Kim, H. (2019). Test–retest reliability of value-driven attentional
  capture. *Behavior Research Methods, 51*(2), 720–726.
  https://doi.org/10.3758/s13428-018-1079-7
- Bacon, W. F., & Egeth, H. E. (1994). Overriding stimulus-driven attentional capture.
  *Perception & Psychophysics, 55*(5), 485–496. https://doi.org/10.3758/BF03205306
- Belopolsky, A. V., Zwaan, L., Theeuwes, J., & Kramer, A. F. (2007). The size of an
  attentional window modulates attentional capture by color singletons. *Psychonomic
  Bulletin & Review, 14*(5), 934–938. https://doi.org/10.3758/BF03194124
- Duncan, J., & Humphreys, G. W. (1989). Visual search and stimulus similarity.
  *Psychological Review, 96*(3), 433–458. https://doi.org/10.1037/0033-295X.96.3.433
- Folk, C. L., & Remington, R. (1998). Selectivity in distraction by irrelevant featural
  singletons: Evidence for two forms of attentional capture. *Journal of Experimental
  Psychology: Human Perception and Performance, 24*(3), 847–858.
  https://doi.org/10.1037/0096-1523.24.3.847
- Folk, C. L., Remington, R. W., & Johnston, J. C. (1992). Involuntary covert orienting is
  contingent on attentional control settings. *Journal of Experimental Psychology: Human
  Perception and Performance, 18*(4), 1030–1044.
  https://doi.org/10.1037/0096-1523.18.4.1030
- Found, A., & Müller, H. J. (1996). Searching for unknown feature targets on more than one
  dimension: Investigating a "dimension-weighting" account. *Perception & Psychophysics,
  58*(1), 88–101. https://doi.org/10.3758/BF03205479
- Garre-Frutos, F., Vadillo, M. A., González, F., & Lupiáñez, J. (2024). On the reliability
  of value-modulated attentional capture: An online replication and multiverse analysis.
  *Behavior Research Methods, 56*(6), 5986–6003.
  https://doi.org/10.3758/s13428-023-02329-5
- Gaspelin, N., Leonard, C. J., & Luck, S. J. (2015). Direct evidence for active
  suppression of salient-but-irrelevant sensory inputs. *Psychological Science, 26*(11),
  1740–1750. https://doi.org/10.1177/0956797615597913
- Gaspelin, N., Leonard, C. J., & Luck, S. J. (2017). Suppression of overt attentional
  capture by salient-but-irrelevant color singletons. *Attention, Perception, &
  Psychophysics, 79*(1), 45–62. https://doi.org/10.3758/s13414-016-1209-1
- Gaspelin, N., & Luck, S. J. (2018). The role of inhibition in avoiding distraction by
  salient stimuli. *Trends in Cognitive Sciences, 22*(1), 79–92.
  https://doi.org/10.1016/j.tics.2017.11.001
- Hedge, C., Powell, G., & Sumner, P. (2018). The reliability paradox: Why robust cognitive
  tasks do not produce reliable individual differences. *Behavior Research Methods, 50*(3),
  1166–1186. https://doi.org/10.3758/s13428-017-0935-1
- Maljkovic, V., & Nakayama, K. (1994). Priming of pop-out: I. Role of features. *Memory &
  Cognition, 22*(6), 657–672. https://doi.org/10.3758/BF03209251
- Ratcliff, R. (1993). Methods for dealing with reaction time outliers. *Psychological
  Bulletin, 114*(3), 510–532. https://doi.org/10.1037/0033-2909.114.3.510
- Theeuwes, J. (1992). Perceptual selectivity for color and form. *Perception &
  Psychophysics, 51*(6), 599–606. https://doi.org/10.3758/BF03211656
- Theeuwes, J. (1994). Stimulus-driven capture and attentional set: Selective search for
  color and visual abrupt onsets. *Journal of Experimental Psychology: Human Perception and
  Performance, 20*(4), 799–806. https://doi.org/10.1037/0096-1523.20.4.799
- Theeuwes, J. (1995). Abrupt luminance change pops out; abrupt color change does not.
  *Perception & Psychophysics, 57*(5), 637–644. https://doi.org/10.3758/BF03213269
- Theeuwes, J. (2010). Top–down and bottom–up control of visual selection. *Acta
  Psychologica, 135*(2), 77–99. https://doi.org/10.1016/j.actpsy.2010.02.006
- Wang, B., & Theeuwes, J. (2018). Statistical regularities modulate attentional capture.
  *Journal of Experimental Psychology: Human Perception and Performance, 44*(1), 13–17.
  https://doi.org/10.1037/xhp0000472
- Whelan, R. (2008). Effective analysis of reaction time data. *The Psychological Record,
  58*(3), 475–482. https://doi.org/10.1007/BF03395630
- Wickelgren, W. A. (1977). Speed-accuracy tradeoff and information processing dynamics.
  *Acta Psychologica, 41*(1), 67–85.
  https://doi.org/10.1016/0001-6918(77)90012-9
- Yantis, S., & Jonides, J. (1984). Abrupt visual onsets and selective attention: Evidence
  from visual search. *Journal of Experimental Psychology: Human Perception and
  Performance, 10*(5), 601–621. https://doi.org/10.1037/0096-1523.10.5.601

Project-internal references:

- `docs/adr/0010-p04-protocol-scoring-payload.md` — the payload-encoding and
  declared-vs-executed defects that P05 must not repeat.
- `docs/adr/0011-monotonic-clock-domain.md` — the single clock domain for reaction times.
- `docs/protocols/P02_VISUAL_SEARCH.md`, `P03_SIGNAL_DETECTION.md`,
  `P04_CHANGE_DETECTION.md` — shared design, exclusion and reporting conventions.

---

## 18. Established methods, engineering decisions and assumptions

### 18.1 Established scientific methods

- Additional-singleton paradigm with a task-irrelevant colour singleton
  (Theeuwes, 1992, 1994).
- Shape-defined target to keep colour task-irrelevant; attention-set and
  attentional-window caveats (Folk et al., 1992; Bacon & Egeth, 1994; Belopolsky et al.,
  2007).
- Median RT and MAD for skewed RT distributions (Ratcliff, 1993; Whelan, 2008).
- Separate RT and accuracy outcomes; no composite (Wickelgren, 1977).
- Descriptive session metrics with confidence intervals; no diagnostic or trait claim;
  reliability caution (Hedge et al., 2018; Anderson & Kim, 2019).
- Practice and readiness excluded from analysis, matching P01–P04.

### 18.2 Engineering decisions and assumptions

- Exact trial counts: 12 practice, 8 readiness, 120 main; 30 per cell.
- Nine items, 6 × 4 grid, 3.2% item radius, clamped to 12–24 dp, 500 ms fixation.
- Base `#3B82F6` and distractor `#E5484D`; fixed dark background `#0B0F14`.
- RT analysis: lower cutoff 200 ms (brief requirement); **no upper cutoff** (D14 rejected).
  Long correct/valid responses remain in RT; median/MAD are used.
- 1000 bootstrap resamples; fixed seeds 50505/50506/50507; 95% confidence. D19 is approved
  as Option C: the seeds stay in `DesignSpec.parameters`, hashed through the canonical
  parameter lines; no `ScoringPolicy` change is required or approved.
- Minimum sample gates: 20 per factorial cell for capture costs; 10 per cell for medians.
  `minimumCorrectTrialsPerCondition` is applied per cell, despite its inherited name (D18).
- Data-quality thresholds in §9.2; the two ceiling flags are separate by response type
  (D20).
- No readiness accuracy gate in v1 and no practice/readiness repeatability (D04, D16).
- No correctness feedback in any block (D15).
- Fixed present/absent button order; no between-subject counterbalancing (D06).
- Payload format v1, condition codes `TP_DP`/`TP_DA`/`TA_DP`/`TA_DA`; missing and
  inconsistent payloads are handled separately (D17).
- Primary target-present and secondary target-absent classifications (D22).
- No d′, c, K, composite score, percentile or norm (D07).
- Persian title «آزمون ربایش توجه»; English title "Attentional Capture Task".
- Final decision statuses: 21 approved, D14 rejected, 0 proposed; see
  `docs/P05_DECISION_REGISTER.md`. D19 is approved as Option C, so Stage 5B is unblocked.

### 18.3 Assumptions requiring validation

- The blue/red pair is discriminable on the target devices and the near-isoluminance is
  sufficient to avoid a luminance-driven effect for typical participants.
- The red distractor's prior role as the P02/P03 target does not materially inflate capture
  in this task, or any carryover is acknowledged when the results are interpreted. The
  design does not eliminate this carryover.
- Omitting correctness feedback in practice/readiness does not leave participants unable to
  learn the response mapping; no-feedback practice is sufficient is an assumption, not a
  measured fact.
- Nine items produce a wide enough attentional window for colour-singleton capture while
  remaining usable on a phone.
- A 500 ms fixation is long enough to settle attention without inducing fatigue.
- Accuracy will not be so close to ceiling that the accuracy cost is useless; if it is, the
  response-specific ceiling flag will say so.
- The target-absent cells are worth their trial cost; if they are not, a future version can
  switch to the classic target-present-only localization task.
- 30 trials per cell are sufficient for a descriptive estimate, not for a precise
  individual measure.
- The fixed dark stimulus card is acceptable in the light theme.
- The Persian instructions are understandable and do not prime capture.

### 18.4 Statements that require empirical validation and are therefore not claimed

- That P05 measures "attention" or "distractibility" as a trait.
- That a capture cost in one session predicts everyday performance.
- That the task is diagnostic of any clinical condition.
- That the participant's attention was "captured" rather than delayed, suppressed or
  strategically filtered.
- That the app's blue/red pair is colour-blind friendly.
- That the task generalizes to cluttered real-world scenes, other colours or other set
  sizes.

---

## 19. Open scientific questions and decisions requested before Stage 5B

These are the **13 original** design questions (D01–D13). Current status: **D01–D13 and
D15–D22 approved; D14 rejected; 0 proposed.** The consolidated
`docs/P05_DECISION_REGISTER.md` is authoritative for statuses and adds D14–D22 (nine
additional protocol decisions), for **22 items total**. D19 is approved as Option C, so
Stage 5B may start under the approved items.

1. **Shape-defined target vs colour-defined target (D01).** This design proposes a diamond
   target and a red colour singleton because a colour-defined target would make colour
   task-relevant and confound capture with contingent capture. If the original intent was a
   colour-defined target, the construct and protocol must be revised. Status: Approved.
2. **2 × 2 design vs classic target-present-only localization (D02).** The 2 × 2 design
   satisfies the brief's target-present/absent requirement and keeps 60/60 distractor
   marginals, but it gives 30 trials per cell and turns the task into yes/no detection. The
   classic target-present-only localization task would give better precision for the RT
   capture cost but no target-absent conditions. Approved direction: keep the 2 × 2 for v1;
   target-present cells (`TP_DP`/`TP_DA`) are primary and target-absent cells
   (`TA_DP`/`TA_DA`) are secondary (D22). Status: Approved.
3. **Trial count (D03).** Keep 60/60 as specified, with 30 per cell and wide CIs, or
   increase to 80/80 or more in a future version for precision. If "80/80" is used, it means
   80 distractor-present + 80 distractor-absent main trials (160 main), not 80 total.
   Approved direction: keep 60/60 in v1; do not silently change the brief. Status: Approved.
4. **Readiness gate (D04).** Implement a shared accuracy gate (and accept a
   cross-experiment change), or keep P05 gate-free. Approved direction: keep P05 gate-free
   in v1 and open a separate ADR for a shared gate; do not declare a gate the runner does
   not execute. Practice/readiness are also not repeatable in v1 (D16). Status: Approved.
5. **Distractor colour (D05).** Fixed red vs randomization. The only randomization
   considered is **across sessions**; within-session randomization is not proposed for v1
   because it adds a factor, reduces trials per colour and introduces colour priming.
   Approved direction: fixed red provisionally because it is near-isoluminant with the blue
   base, with the P02/P03 red-target carryover documented. Orange is not automatically
   preferable: its luminance difference is substantially larger (ΔL* 8.10 vs 1.78). Status: Approved.
6. **Button order (D06).** Fixed vs counterbalanced. Approved direction: fixed in v1,
   record the Present-response rate, and revisit if response bias is large. Status: Approved.
7. **d′ and c (D07).** Include or omit. Approved direction: omit in v1; capture cost, not
   absolute sensitivity, is the question. Status: Approved.
8. **Variability metric (D08).** MAD vs SD vs CV. Approved direction: MAD primary,
   MAD/median secondary; no SD primary. Status: Approved.
9. **Stimulus background (D09).** Fixed dark vs theme-dependent. Approved direction: fixed
   dark `#0B0F14` for contrast control; document the visual difference. Status: Approved.
10. **Target shape (D10).** Diamond vs another shape. Approved direction: diamond, the
    established additional-singleton stimulus; validate on-device legibility. Status: Approved.
11. **Position counterbalancing (D11).** Uniform random vs exact quadrant balance. Proposed
    direction: uniform random with a minimum Chebyshev distance of 2 grid steps between
    target and distractor; no exact quadrant balance in v1. Status: Approved.
12. **Eye tracking or ERP (D12).** Add or defer. Approved direction: defer; the app is a
    behavioural session tool, not a laboratory instrument. Status: Approved.
13. **Results wording (D13).** Show the capture cost even when the CI includes zero.
    Approved direction: yes, with the explicit caution that the interval is compatible with
    no difference and is not evidence of no capture. Show estimates, CIs, sample sizes and
    warnings. Status: Approved.

### 19.1 Additional protocol decisions (D14–D22)

These are implementation-independent protocol decisions identified in the design review.
Their statuses are recorded in the consolidated register: **D14 Rejected; D15–D22
Approved; 0 Proposed.**

- **D14 — RT upper threshold:** **Rejected.** No upper RT cutoff in P05 v1; retain only the
  brief-specified lower exclusion `RT < 200 ms`. Long correct/valid responses remain in RT.
  Reintroducing an upper cutoff requires separately approved scientific justification.
- **D15 — Practice/readiness feedback:** no correctness feedback in practice, readiness or
  main in v1; feedback could teach participants to ignore the red singleton.
- **D16 — Practice/readiness repeatability:** not repeatable in v1 unless the protocol is
  formally revised.
- **D17 — Payload integrity:** missing payload may still allow accuracy if the recorded
  condition/response are valid; RT/capture excludes it. Inconsistent payload is excluded
  from both accuracy and RT. Count them separately.
- **D18 — Minimum correct trials:** `minimumCorrectTrialsPerCondition = 20` is applied per
  factorial cell, not across a broader condition; the inherited name is documented as a
  mismatch.
- **D19 — Bootstrap seed placement:** **Approved — Option C.** The seeds stay in
  `DesignSpec.parameters` for P05 v1 and are hashed through the existing canonical parameter
  lines. No seed field is added to `ScoringPolicy`, `ProtocolHasher` is not modified, and no
  conditional hashing or schema migration is introduced. P01–P04 hashes and stored sessions
  are unchanged. A future relocation is a separate architectural decision.
- **D20 — Ceiling accuracy flags:** separate flags for target-present and target-absent
  accuracy; one does not imply the other.
- **D21 — Stimulus geometry:** item radius 3.2% of the shorter side, clamped to 12–24 dp;
  same geometry for all items; diamond uses the same bounding-box diameter.
- **D22 — Primary/secondary outcomes:** `TP_DP` vs `TP_DA` primary; `TA_DP` vs `TA_DA` and
  marginal comparisons secondary.

No implementation code is written in Stage 5A. D19 is resolved as Option C, so Stage 5B may
start under the approved items.



