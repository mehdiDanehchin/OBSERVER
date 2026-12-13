# P04 — Visual working memory change detection

Status: **Implemented (Stage 4D).** Protocol 1.1.0 · Scoring 1.0.0 · Domain: memory · Evidence level: L0.
Version: protocol 1.1.0 · Scoring 1.0.0 · Domain: memory · Evidence level: L0.

---

## 0. Scope and compatibility statement

This document designs P04 only. It does not change P01, P02 or P03.

- P01–P03 behaviour, data and hashes stay unchanged.
- P04 is added as a new module `:experiments:changedetection` and registered in
  `ExperimentRegistry` as experiment id `P04`.
- Raw trial storage, export columns and the session schema are reused. P04 needs a new
  stimulus payload format, but no database migration, because `stimulusPayload` is already
  a free-form string.
- The engine state machine, persistence order and crash recovery are reused unchanged.

---

## 1. Scientific paradigm and references

### 1.1 Paradigm

Whole-display, one-shot **visual working memory change detection** (Phillips, 1974;
Luck & Vogel, 1997; Cowan, 2001). The participant briefly sees a sample array of
simple coloured items, holds them in memory across a blank delay, then sees a test array.
The test array is either identical to the sample array or differs in the colour of one
item. The participant answers "changed" or "unchanged". Accuracy falls as set size grows;
the drop is used to estimate how many items were retained.

### 1.2 Is the proposed structure appropriate?

The proposed structure (present array → retention interval → test array → changed? →
record response and reaction time) is appropriate and matches the established paradigm.
The following modifications are required for OBSERVER:

1. **Fixed encoding duration.** The sample array must disappear after a fixed duration
   (250 ms). If it stays until response, the task becomes a perceptual comparison task,
   not a memory task.
2. **Fixed retention interval.** A blank delay of 1000 ms separates sample and test.
3. **One change at most.** On change trials exactly one item changes colour. On
   no-change trials the arrays are identical.
4. **Change colour rule.** The changed colour is a colour not present in the sample
   array, so the change is unambiguous.
5. **No correctness feedback in the main block.** Feedback in practice and readiness is
   allowed.
6. **Set size varies.** Set size is a within-subject factor (4, 6, 8 items).
7. **Reaction time is recorded but the test array stays visible until response.** The
   task is not speeded by design, but a response window is applied in analysis.
8. **Domain is memory, not perception.** The construct is visual working memory storage
   and comparison.

### 1.3 Construct and operational definition

- **Construct:** visual working memory storage capacity and fidelity for simple coloured
  objects, plus the comparison and decision processes that support change detection.
- **Operational definition:** proportion of correct change/no-change decisions, reaction
  time for correct decisions, sensitivity and response bias for "changed" reports, and an
  optional capacity estimate (Cowan's K) derived from hit and false-alarm rates.

### 1.4 What this task is not

This task is not a pure measure of storage capacity. Performance also reflects attention
at encoding, consolidation, maintenance, comparison, decision bias and guessing. A single
session is not a stable trait estimate.

---

## 2. Stimulus types and visual properties

### 2.1 Items

- Simple filled squares. (Established method: coloured squares are the standard stimulus
  in the change detection literature.)
- Each square has one colour drawn from a fixed pool of 9 colours:
  red, green, blue, yellow, magenta, cyan, orange, white, black.
- No colour repeats within one array.
- On change trials the changed item takes a colour that was not in the sample array.

### 2.2 Layout

- Items are placed on the same fixed 6 × 4 slot grid used by P02 and P03 (24 slots).
- Slot centres are at `(column + 0.5) / 6`, `(row + 0.5) / 4`, for columns 0..5 and
  rows 0..3.
- Set size items are sampled without replacement from the 24 slots, using the session
  seed.
- Minimum separation is one slot; the grid already guarantees this.

### 2.3 Visual properties (engineering decisions)

- Square side ≈ 5% of the shorter screen side, minimum 24 dp, maximum 48 dp.
- Colours are the 9 standard RGB values used in the literature (see references).
- Background follows the app theme (light/dark).
- A central fixation cross is shown for 500 ms before the sample array.
- No item is drawn at the exact centre slot region? Items may occupy any slot; the
  fixation cross disappears before the array.

### 2.4 Accessibility notes

- Stimuli are colour-only. Colour-vision deficiency may impair performance; this is a
  known limitation and is not corrected with shape redundancy, because shape would change
  the construct.
- Colours are chosen for maximum separation in RGB space; red and green are both used,
  which is a limitation for red-green colour blindness.
- Touch targets for the two response buttons are at least 48 dp.
- All button labels carry content descriptions for screen readers.

---

## 3. Set sizes and trial distribution

### 3.1 Set sizes

- 4, 6 and 8 items.
- Rationale: these values bracket the commonly reported capacity of 3–4 items and
  produce measurable decline without reaching floor performance for most participants.

### 3.2 Trial counts

| Block | Trials | Change | No change |
|---|---:|---:|---:|
| Practice | 12 | 6 | 6 |
| Readiness | 8 | 4 | 4 |
| Main | 120 | 60 | 60 |

Main block distribution by set size and condition: 20 trials per cell
(3 set sizes × 2 conditions × 20 = 120).

### 3.3 Total session length

140 trials. With fixed timings (500 ms fixation + 250 ms sample + 1000 ms delay + response),
a full session takes roughly 6–10 minutes depending on response speed.

---

## 4. Same/change trial balance

- Main block: 60 change and 60 no-change trials (50/50).
- Practice: 6 change and 6 no-change.
- Readiness: 4 change and 4 no-change.
- The global change rate is 0.5, matching the standard paradigm and preventing a
  response bias toward either answer.
- Balance is exact, not approximate, in every block.

---

## 5. Change location and change magnitude rules

### 5.1 Change location

- On change trials, exactly one of the `N` items changes.
- The changed position is chosen uniformly at random from the `N` item positions,
  independently of set size and seed-derived position order.
- Across the 60 change trials of a session, change positions are distributed across all
  slots; no formal counterbalancing beyond uniform random selection is required.

### 5.2 Change magnitude

- Colour change only. Shape does not change.
- The new colour is sampled uniformly from the colours not present in the sample array.
  It is therefore always a "new" colour, not a swap with another item in the array.
- This avoids ambiguous changes (e.g. two items swapping colours) and matches the
  standard "one item changes to a new colour" procedure.

### 5.3 No-change trials

- The test array is byte-identical to the sample array (same colours in same positions).

---

## 6. Encoding duration and retention interval

| Parameter | Value | Source |
|---|---:|---|
| Fixation | 500 ms | Engineering convention; within published range |
| Sample (encoding) duration | 250 ms | Within published range (100–500 ms); Vogel, Woodman & Luck (2001) |
| Retention (delay) interval | 1000 ms | Within published range (500–2000 ms) |
| Test array | Until response | Standard unspeeded change detection |

- The sample duration is fixed and identical for all set sizes. (Established method:
  encoding time does not scale with set size in the standard paradigm.)
- The delay is a blank screen with a central fixation point.
- Dropped frames during the sample and delay are recorded per trial as a diagnostic
  flag and never change scoring.

---

## 7. Test-array presentation and response window

- The test array is shown in the same positions as the sample array.
- It stays on screen until the participant responds.
- Two response buttons: "changed" and "unchanged" (Persian: "تغییر کرده" / "بدون تغییر").
- Reaction time is measured from the frame callback after the test array is drawn to
  pointer-down, using the same timing path as P01–P03.
- For analysis, reaction times are accepted only when `200 ≤ RT ≤ 4000 ms`.
- Responses outside the window are counted as exclusions but still carry an
  `isCorrect` value and remain in the raw data.
- No correctness feedback is shown in the main block. Practice and readiness may show
  brief feedback (engineering decision, consistent with the app's other tasks).

---

## 8. Practice, readiness and main trial counts

| Block | Trials | Purpose |
|---|---:|---|
| Practice | 12 | Learn the response mapping and timing |
| Readiness | 8 | Confirm readiness; must be passed to continue |
| Main | 120 | Analysed trials |

- Practice and readiness trials are excluded from all analysis.
- Readiness gating uses the same rule as P01–P03: the participant must reach a minimum
  accuracy (engineering decision: ≥ 60% correct in readiness) to proceed; otherwise
  practice repeats. This threshold is an engineering decision, not a published rule.
- The readiness threshold and counts are part of the protocol and its hash.

---

## 9. Seeded randomization and counterbalancing

- Generation uses `kotlin.random.Random(seed)` with the session seed, matching P01–P03.
- The full trial list is built before the first trial and stored with the session.
- Balancing:
  - Condition (change / no-change) counts are exact in every block.
  - Set size counts are exact in the main block (20 per cell).
  - Maximum run of identical condition: 3, across the main block.
- Positions and colours are sampled with the session seed.
- Change positions are sampled with the same generator instance, in trial order.
- Reproducibility: two sessions with the same seed produce identical trial lists,
  including positions, colours, change locations and change colours.
- Counterbalancing of left/right or button order is not used; button order is fixed
  (changed on the left, unchanged on the right in LTR; mirrored in RTL). This is an
  engineering decision.

---

## 10. Exclusion criteria and minimum valid sample

### 10.1 Exclusions (from reaction-time analysis)

A main trial is excluded from reaction-time statistics when any of:

1. `validity == INVALID` or `reactionTimeMs == null`.
2. The response is incorrect (`isCorrect == false`).
3. `stimulusPayload` is missing or unreadable.
4. `reactionTimeMs < 200 ms` (too fast).
5. `reactionTimeMs > 4000 ms` (too slow).

Practice and readiness trials are excluded from all analysis by block.

Each main trial is counted once, in this order: invalid, incorrect, missing payload,
too fast, too slow, valid. The counts sum to the number of presented main trials.

### 10.2 Accuracy denominator

- Accuracy uses every presented main trial (120 in a full session), including trials
  whose reaction time is outside the window. Correct responses are counted even when
  their reaction time is excluded.
- This matches P02 and P03.

### 10.3 Minimum valid sample

- Accuracy: reported for any non-empty main block, with a Wilson 95% interval.
- Reaction-time medians: reported only when a group has at least 10 valid responses.
- Sensitivity (`d′`) and bias (`c`): reported only when both conditions have at least
  20 valid responses. (Matches P03.)
- Cowan's K by set size: reported only when that set size has at least 10 valid
  responses in each condition.
- Cowan's K overall: reported only when both conditions have at least 20 valid
  responses.
- When a value cannot be reported, the UI shows "داده کافی نیست" (insufficient data).

---

## 11. Scoring methodology and interpretation limits

### 11.1 Accuracy

- `accuracy = correct main trials / presented main trials`.
- 95% Wilson interval.
- Reported overall and by set size (4, 6, 8).

### 11.2 Reaction time

- Median and median absolute deviation (MAD) for correct, valid responses.
- Reported overall, by condition (change / no-change) and by set size.
- RT window: 200–4000 ms.

### 11.3 Sensitivity and response bias

Treat "changed" as the signal.

- Hits (H): change trials answered "changed".
- Misses (M): change trials answered "unchanged".
- False alarms (FA): no-change trials answered "changed".
- Correct rejections (CR): no-change trials answered "unchanged".
- Rates use the log-linear correction (Hautus, 1995):
  `HR = (H + 0.5) / (N_change + 1)`,
  `FAR = (FA + 0.5) / (N_nochange + 1)`.
- `d′ = z(HR) − z(FAR)`.
- `c = −(z(HR) + z(FAR)) / 2`.
- Wilson 95% intervals for the four rates.
- Percentile bootstrap interval (1000 resamples, fixed seed) for `d′` and `c`.

These are descriptive. `d′` here reflects the ability to discriminate changed from
unchanged arrays, which includes storage, comparison and decision noise; it is not a
pure measure of memory fidelity.

### 11.4 Cowan's K (optional secondary metric)

Formula (Cowan, 2001, as commonly applied):

`K = N × (H − F)`

where `N` is the set size, `H` the hit rate and `F` the false-alarm rate, computed on
valid responses.

- Reported by set size and, when the minimum sample is met, as an overall value using
  the largest set size.
- **Assumptions (must be stated wherever K is shown):**
  1. A high-threshold, all-or-none storage model: an item is either in memory or not.
  2. Items are stored independently; no chunking or grouping.
  3. A change is detected when the changed item is among the stored items.
  4. Guessing is captured by the false-alarm rate.
  5. The change involves exactly one item and its colour becomes a colour not present
     in the sample array.
  6. Capacity is constant across trials (no trial-by-trial variability).
- **Limitations:**
  1. K can be negative or exceed the set size; such values are reported as computed,
     not clamped.
  2. Whole-display change detection may be better described by Pashler's formula
     `K = N × (H − F) / (1 − F)`. The two formulas can disagree. This design reports
     Cowan's K for comparability with published norms; the alternative is documented
     here and in the ADR.
  3. K conflates storage with comparison and decision processes.
  4. K is unstable in a single session; it is not a diagnostic score.
  5. No norms, percentiles or composite score are produced.

### 11.5 Performance across set sizes

Reported as:
- Accuracy by set size (with Wilson intervals).
- Median RT by set size (correct valid responses).
- K by set size (when valid).
- A descriptive note when accuracy declines with set size. No single "capacity"
  number is presented as a grade.

### 11.6 Interpretation limits (mandatory on results screen)

- One session does not establish a stable measure of working memory.
- Device display size, viewing distance and refresh rate affect encoding and RT.
- Colour vision affects performance.
- K is a model-based estimate with the assumptions in §11.4.
- The Persian instructions and stimuli have not been participant-validated.
- No percentile, IQ or composite score is computed anywhere in the app.

---

## 12. Persian RTL and English LTR requirements

- The app language is Persian (`fa-IR`) by default, English (`en`) optional. Layout
  direction follows the language.
- Stimulus arrays are spatial and are **not** mirrored in RTL. Only text, buttons and
  navigation mirror. The slot coordinate system is physical and language-independent.
- Button labels: Persian "تغییر کرده" / "بدون تغییر"; English "Changed" / "Unchanged".
- Numeric values and units are wrapped in bidi isolation (`RT 448 ms`, not `ms 448`),
  matching P01–P03.
- All user-facing strings exist in both `values/` and `values-fa/`.
- Layouts are tested at 100% and 200% font scale in both directions.

---

## 13. Accessibility and visual-display considerations

- Minimum touch target 48 dp for response buttons.
- Content descriptions for both response buttons and the stimulus container.
- High-contrast colours for buttons in both themes.
- Font scaling up to 200%: labels wrap, buttons grow, stimulus squares scale with
  screen size but never below 24 dp.
- Dropped-frame counts are recorded and shown as a data-quality flag, not as a score.
- The fixed 250 ms encoding duration is a multiple of common refresh intervals
  (60/90/120 Hz) only approximately; dropped frames are reported.
- No sound is required; the task is fully visual.

---

## 14. Architecture requirements (engineering)

- New module: `:experiments:changedetection`, pure Kotlin/JVM, no Android or Compose.
- Files: `ChangeDetectionProtocol`, `ChangeDetectionTrialGenerator`, `ChangeDetectionAnalysis`.
- Registered in `ObserverExperiments.default()` as:
  - experiment id `P04`
  - analysis id `P04.changedetection.v1`
- Domain: `CognitiveDomain.MEMORY`.
- Protocol version `1.0.0`, scoring version `1.0.0`.
- Protocol hash via `ProtocolHasher.hash` (not a legacy hash).
- The runner resolves protocol and generator from the registry, as for P02 and P03.
- The stimulus renderer needs a timed two-phase presentation (sample, delay, test).
  This is a runner-level change; the engine state machine is unchanged.
- Raw payload: a new `ChangeDetectionLayout` (or equivalent) must encode both the
  sample and the test arrays, including item positions and colours and the change index.
  Proposed format:
  `v1|size=N|changed=0/1|changeIndex=-1|sample=...|test=...`
  where each array is `x,y,color` triples. This keeps P01–P03 payloads readable.
- Adding this layout to `core:model` is an additive change and does not affect P01–P03.
- No change to `trial_responses` schema; `stimulusPayload` stores the new format.
- Results screen selects `ChangeDetectionAnalysis` by `experimentId`.
- Export uses the shared export service; the payload column already exists.

---

## 15. Trial flow

### 15.1 Single trial

1. Fixation cross for 500 ms.
2. Sample array for 250 ms.
3. Blank delay for 1000 ms (fixation cross shown).
4. Test array appears and stays until response.
5. Participant presses "changed" or "unchanged".
6. Reaction time captured; response persisted; advance.

### 15.2 Block flow

1. Instructions screen (language-aware).
2. Practice block (12 trials) with feedback.
3. Readiness block (8 trials) with feedback and gating.
4. Main block (120 trials) without feedback.
5. Completion → results.

### 15.3 Timing capture

- `presentedAtNanos` is captured in the Choreographer callback after the test array is
  drawn (not after the sample).
- `respondedAtNanos` from the pointer-down event.
- Dropped frames counted during the sample presentation window and during the test
  presentation window separately (engineering decision: store as one combined count for
  v1, matching P01–P03).

---

## 16. Proposed test strategy

### 16.1 Unit tests (JVM)

- Protocol validation: counts, balance, hash, dossier fields.
- Generator:
  - 140 trials total; 12 practice, 8 readiness, 120 main.
  - 60 change and 60 no-change in main; 20 per cell.
  - Set sizes 4, 6, 8 only.
  - Maximum condition run ≤ 3.
  - No colour repeats within an array.
  - Change trials have exactly one changed item with a new colour.
  - No-change trials have identical sample and test arrays.
  - Seed reproducibility for seeds 0, 1, 42, −7, `Long.MAX_VALUE`, `Long.MIN_VALUE`.
  - Payload round-trips through encode/decode.
- Analysis:
  - Exclusion counts sum to presented main trials.
  - Accuracy and Wilson interval.
  - Accuracy by set size.
  - RT median and MAD for correct valid responses.
  - `d′`, `c` and intervals with log-linear correction.
  - Cowan's K by set size and its assumptions (formula check).
  - Minimum-sample gating and "insufficient data" flags.
  - Empty input returns a valid empty result.

### 16.2 Golden data

- One fixed seed with hand-verified (or independently computed) expected metrics,
  matching the golden-test style of P01–P03.

### 16.3 Compose / UI tests

- Instructions → practice → readiness → main → results flow.
- Practice feedback shown; main feedback absent.
- Pause and resume in all blocks.
- RTL and LTR layouts at 100% and 200% font scale.
- Buttons usable at 200% font scale.

### 16.4 Instrumented tests

- Room round trip and unique constraint (reused).
- Export contains the payload column (reused service).

### 16.5 Manual checks

- Colour-vision-deficient participant can identify at least the button labels.
- Timing sanity on a real device (sample visibly brief; delay visibly blank).
- No crash on process death and resume.

---

## 17. Scientific references

- Phillips, W. A. (1974). On the distinction between sensory storage and short-term
  visual memory. *Perception & Psychophysics, 16*(2), 283–290.
- Luck, S. J., & Vogel, E. K. (1997). The capacity of visual working memory for
  features and conjunctions. *Nature, 390*(6657), 279–281.
- Cowan, N. (2001). The magical number 4 in short-term memory: A reconsideration of
  mental storage capacity. *Behavioral and Brain Sciences, 24*(1), 87–114.
- Pashler, H. (1988). Familiarity and visual change detection. *Perception &
  Psychophysics, 44*(4), 369–378.
- Vogel, E. K., Woodman, G. F., & Luck, S. J. (2001). Storage of features,
  conjunctions, and objects in visual working memory. *Journal of Experimental
  Psychology: Human Perception and Performance, 27*(1), 92–114.
- Vogel, E. K., Woodman, G. F., & Luck, S. J. (2006). The time course of
  consolidation in visual working memory. *Journal of Experimental Psychology: Human
  Perception and Performance, 32*(6), 1436–1451.
- Rouder, J. N., Morey, R. D., Morey, C. C., & Cowan, N. (2011). How to measure
  working memory capacity in the change detection paradigm. *Psychonomic Bulletin &
  Review, 18*(2), 324–330.
- Hautus, M. J. (1995). Corrections for extreme proportions and their biasing effects
  on estimated values of d′. *Behavior Research Methods, Instruments, & Computers,
  27*(1), 46–51.
- Zhang, W., & Luck, S. J. (2008). Discrete fixed-resolution representations in
  visual working memory. *Nature, 453*(7192), 233–235.
- Alvarez, G. A., & Cavanagh, P. (2004). The capacity of visual short-term memory is
  set both by visual information load and by number of objects. *Psychological
  Science, 15*(2), 106–111.

---

## 18. Established methods vs engineering decisions

### Established scientific methods

- Whole-display change detection paradigm and its timing ranges.
- 50/50 change/no-change balance.
- Colour pool of 9 with no within-array repeats and a new colour on change trials.
- Set sizes in the 4–8 range.
- Cowan's K formula and its high-threshold assumptions.
- `d′` and `c` from signal detection theory with log-linear correction.
- Exclusion of practice trials from analysis.

### Engineering decisions and assumptions

- Exact encoding duration (250 ms) and delay (1000 ms) chosen within published ranges.
- Exact set sizes (4, 6, 8) and trial counts (12/8/120).
- Readiness pass threshold (60%).
- RT window (200–4000 ms), matching P01–P03.
- Square size in dp/percent of screen.
- Fixed 6 × 4 slot grid, reused from P02/P03.
- Button order and RTL mirroring rules.
- Payload string format.
- Minimum valid sample thresholds (10/20), matching P01–P03 conventions.
- Combined dropped-frame count for sample and test.

### Assumptions requiring validation

- Persian instructions are understandable and unambiguous.
- The chosen colours are discriminable on the target devices.
- The 250 ms encoding duration is sufficient for 8 items on mobile screens.
- The task measures the same construct as laboratory versions despite uncontrolled
  viewing distance and device variability.

---

## 19. Resolved design decisions (Stage 4B)

1. **Cowan's K visibility.** K is reported as a secondary, model-based estimate. It is
   shown on the results screen with its assumptions and limitations, not behind a toggle,
   and it is never a graded or primary score.
2. **Test-array timeout.** There is no hard maximum duration. The test array stays
   visible until response. Reaction times outside 200–4000 ms are excluded from RT
   statistics (counted as too-fast/too-slow) but the trial still counts toward accuracy.
   This matches P02 and P03.
3. **Colour-blind accessibility.** Stimuli remain colour-only; shape redundancy is not
   added because it would change the construct. Accessibility is provided through
   button labels, content descriptions and high-contrast buttons. Colour vision is
   listed as a known limitation.
4. **Set-size set.** Set sizes remain 4, 6 and 8 items.

The four Stage 4A open questions are thereby resolved. No further open questions block
implementation.

---

## Stage 4D amendments (protocol 1.1.0)

- **Timings are executed as declared.** Each trial runs fixation 500 ms → sample 250 ms →
  retention 1000 ms → test array until the response. The runner reads `fixationMs`,
  `encodingMs` and `retentionMs` from `DesignSpec.parameters`; the fixation interval,
  which earlier builds declared but did not run, is now part of the procedure.
- **Protocol version 1.1.0.** The hash covers the timing parameters, the new
  `kMinimumValidPerCell` threshold and the set sizes, so a change to any of them changes
  the protocol identity.
- **Payload format v2.** The stimulus record now carries the palette
  (`palette=RRGGBB,...`), so an exported row can be rendered without the application.
  v1 records still decode, using the canonical palette they were shown with.
- **Payload integrity.** A record is inconsistent when the decoded array contradicts the
  trial: `changed` disagrees with the condition, `changeIndex` is out of range, the item
  count differs from the set size, sample and test positions differ, a change trial does
  not have exactly one new colour, or a no-change trial differs. Such records are counted
  in `inconsistentPayload` and excluded from accuracy, SDT and reaction times.
- **Scoring contract.** `minimumCorrectTrialsPerCondition` is unused by P04;
  `minimumValidPerCell` is applied per condition rather than per cell; accuracy keeps
  invalid responses in the denominator exactly as P02/P03 do. These points are recorded
  with recommendations in `docs/adr/0010-p04-protocol-scoring-payload.md`; no scoring rule
  was changed on assumption.
EOF