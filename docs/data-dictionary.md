# Data dictionary

## experiment_sessions

| Column | Type | Meaning |
|---|---|---|
| sessionId | TEXT PK | UUID of the session |
| participantId | TEXT | Random local participant identifier |
| experimentId | TEXT | e.g. `P01` |
| protocolVersion | TEXT | Semantic protocol version |
| protocolHash | TEXT | SHA-256 of the canonical protocol |
| scoringVersion | TEXT | Scoring rules used |
| applicationVersion | TEXT | App version that wrote the record |
| randomSeed | INTEGER | Seed for trial generation |
| startedAtEpochMillis | INTEGER | UTC epoch ms |
| completedAtEpochMillis | INTEGER NULL | UTC epoch ms, null while unfinished |
| status | TEXT | `RUNNING`, `COMPLETED`, `ABORTED`, `INTERRUPTED` |
| totalMainTrials | INTEGER | Main-block trial count from the protocol |
| resumeCount | INTEGER | Number of resumes |
| timingQuality | TEXT | Refresh-rate quality label at session start (`unknown`, `low_refresh`, `standard`, `high_refresh`); historical rows may contain numeric strings |
| manufacturer, model | TEXT | Device identity |
| androidApi | INTEGER | API level |
| refreshRateHz | REAL | Display refresh rate |
| locale, fontScale | TEXT/REAL | App language (`fa-IR`/`en`) and font scale at session start |
| screenWidthPx, screenHeightPx | INTEGER | Display size in px |
| lastHeartbeatAtEpochMillis | INTEGER | Last write time |
| abortReason | TEXT NULL | Reason for abort; stored in Room and included in JSON export |

## trial_responses

Append-only. Unique `(sessionId, trialIndex)`, foreign key to the session with cascade
delete.

| Column | Type | Meaning |
|---|---|---|
| id | INTEGER PK | Local row id |
| sessionId | TEXT FK | Session |
| trialIndex | INTEGER | Global trial index in the generated sequence |
| block | TEXT | `PRACTICE`, `READINESS`, `MAIN` |
| condition | TEXT | P01: `CONGRUENT`, `INCONGRUENT`; P02: `PRESENT`, `ABSENT`; P03: `SIGNAL_PRESENT`, `SIGNAL_ABSENT`; P04: `CHANGE`, `NO_CHANGE`; P05: `TP_DP`, `TP_DA`, `TA_DP`, `TA_DA` (target present/absent × distractor present/absent); R01: `CONFLICTING`, `ALIGNED`; R02: `INCREASING`, `DECREASING`, `MIXED`; R03: `INITIAL`, `SELECT`, `EVAL`, `FINAL` (trial phase) |
| stimulusWord | TEXT | Displayed word |
| stimulusInk | TEXT | Ink colour name (`RED`…) |
| correctAnswer | TEXT | Ink colour name |
| userAnswer | TEXT | Chosen colour name |
| isCorrect | INTEGER | Boolean |
| reactionTimeMs | REAL NULL | Null only for invalid responses |
| presentedAtNanos | INTEGER | Monotonic presentation timestamp |
| respondedAtNanos | INTEGER | Monotonic response timestamp |
| droppedFrames | INTEGER | Frames the display skipped while the stimulus was visible (diagnostic) |
| validity | TEXT | `VALID`, `INVALID` |
| invalidityReason | TEXT NULL | Reason |
| stimulusPayload | TEXT | Encoded stimulus for the experiments that need a layout: P02 and P03 (`v1\|size=…\|present=…\|items=…`), P04 (`v2\|size=…\|changed=…\|changeIndex=…\|…`), P05 (`v1\|size=9\|target=…\|distractor=…\|bg=…\|base=…\|dist=…\|items=…`), R01 (`v1\|scenario=…\|ver=…\|family=…\|pr=…\|se=…\|fpr=…\|opts=…\|correct=…`), R02 (`v1\|scenario=…\|ver=…\|family=…\|step=…\|steps=…\|prior=…\|ev=…\|post=…`) and R03 (`v1\|scenario=…\|ver=…\|phase=…\|round=…\|budget=…\|opts=…`). Empty for P01. Undecodable values are never repaired; P05, R01, R02 and R03 analysis count them as `missingPayload`. |

Schema v2 adds `stimulusPayload` with default `''`. Migration 1→2 only adds the column.

### P05 stimulus payload v1

Self-describing, ASCII-only, `|`-separated with fixed key order and no version drift inside `v1`:

| Field | Meaning |
|---|---|
| `size` | Item count; always `9` |
| `target` / `distractor` | `1`/`0` presence flags; must agree with the recorded `condition` |
| `bg`, `base`, `dist` | `RRGGBB` colours (background, base items, distractor); no alpha |
| `items` | `;`-separated `x,y,shape,role`; `x`/`y` are fractions of the array box to four decimals, `shape` is `C` (circle) or `D` (diamond), `role` is `B` (base), `T` (target) or `X` (distractor) |

The array is drawn on a 6 × 4 slot grid; `validate()` recovers the slot from the stored
fractions and requires a Chebyshev separation ≥ 2 between target and distractor. Geometry is
**not** stored: the three radius values (`itemRadiusPercent`, `itemRadiusMinDp`,
`itemRadiusMaxDp`) ride the hashed `DesignSpec.parameters` and reach the renderer as an
`ItemGeometrySpec`, so the pixel radius is resolved against the live window.

### R01 reasoning payload v1

Compact and ASCII-only, so an exported record can be scored without the app's scenario catalogue:

| Field | Meaning |
|---|---|
| `scenario` | stable slug of the scenario; the catalogue supplies the wording |
| `ver` | scenario version, incremented when the wording or numbers change |
| `family` | `CONFLICTING` (base rate and evidence disagree) or `ALIGNED` (they agree) |
| `pr`, `se`, `fpr` | prevalence, sensitivity and false-positive rate, six decimals |
| `opts` | the four displayed percentages, in the order shown |
| `correct` | the normative posterior as a whole percentage; always one of `opts` |

The analysis recomputes `P(H|E)` and the full option set from `pr`, `se` and `fpr`. A record whose
`correct` or `opts` disagree with that arithmetic is counted as `inconsistentPayload` and is never
scored. `stimulusWord` carries the same scenario slug for readability; the prompt text is not
stored, so a shipped scenario must keep its id stable.

### R02 Bayesian payload v1

Format:

```
v1|scenario=<slug>|ver=<n>|family=<F>|step=<i>|steps=<n>|prior=<p>|ev=<ph:pn,…>|post=<p>
```

| Field | Meaning |
|---|---|
| `scenario` | stable slug; the catalogue supplies all wording |
| `ver` | scenario version, incremented when wording or numbers change |
| `family` | `INCREASING`, `DECREASING` or `MIXED` |
| `step` | 1-based evidence step shown in this trial |
| `steps` | total evidence items in the scenario (2 in protocol 1.0.0) |
| `prior` | `P(H)` before evidence, six decimals |
| `ev` | comma-separated `P(E\|H):P(E\|¬H)` for the evidence **revealed so far**; there are exactly `step` pairs |
| `post` | full-precision normative posterior after those items, encoded with `Double.toString()` so it round-trips exactly |

The payload never contains future evidence. The analysis recomputes the posterior from `prior`
and `ev`, checks the scenario/family/prior/likelihoods against the shipped catalogue, and
requires `correctAnswer` to equal the recomputed whole percent. The stored `post` is an audit
value compared at `1e-5`, not a second answer key: at the 37.5% boundary it round-trips as
`0.37499999999999994` while the answer key is 37. `stimulusWord` repeats the scenario slug.

### R03 confirmation payload v1

Format:

```
v1|scenario=<slug>|ver=<n>|phase=<INITIAL|SELECT|EVAL|FINAL>|round=<r>|budget=<b>|opts=<id:CS,id:DW,id:DS,id:CW>
```

| Field | Meaning |
|---|---|
| `scenario` | stable slug; the catalogue supplies all wording |
| `ver` | scenario version, incremented when wording or options change |
| `phase` | trial phase in the fixed six-trial cycle: `INITIAL`, `SELECT`, `EVAL`, `FINAL` |
| `round` | 0 for `INITIAL`/`FINAL`; 1..`budget` for `SELECT`/`EVAL` |
| `budget` | selection budget of the protocol (2 in protocol 1.0.0) |
| `opts` | the four options in authored order; each is `id` + a two-character code: direction `C`/`D` followed by strength `S`/`W` |

The payload contains no display text. The selected option is the response `userAnswer` of the
`SELECT` trial (an option id), and its 1–5 diagnostic rating is the `userAnswer` of the following
`EVAL` trial of the same scenario and round; together the six responses of a scenario reconstruct
the selection order, direction, authored strength, ratings and both confidence values. The
decoder requires exactly four options with two confirming and two disconfirming, one strong and
one weak in each direction. Analysis counts undecodable records as `missingPayload` and records
that disagree with the catalogue (scenario/version, `stimulusWord`, `condition` = phase, budget,
round or exact option list) as `inconsistentPayload`.

## session_events

`id, sessionId, event, detail, atEpochMillis` — lifecycle events such as `resumed`.

## consent_records

`consentVersion` (PK), `acceptedAtEpochMillis`. Onboarding records the current consent
version and a UTC timestamp in this table when the consent checkbox is accepted; the
DataStore copy remains the gate for the onboarding flow. The table does not yet store the
full consent text or support user-facing withdrawal (known limitation).

## Export columns (CSV)

Stable order: `session_id, protocol_version, protocol_hash, trial_index, block, condition,
stimulus_word, stimulus_ink, correct_answer, user_answer, is_correct, reaction_time_ms,
presented_at_nanos, responded_at_nanos, dropped_frames, validity, invalidity_reason,
stimulus_payload`.

Encoding: UTF-8 with BOM, one row per trial. The protocol version and hash are repeated on every
row so a single exported row is self-identifying. JSON export includes session metadata,
protocol/scoring versions, device profile and all responses.
