# ADR 0010 — P04 protocol, scoring and payload contract (Stage 4D)

## Context

The Stage 4C audit found seven inconsistencies between what P04 declares, what it runs,
and what it exports. This ADR records the corrections and the decisions that were
deliberately *not* taken, so no scoring rule changes silently.

## Decisions

### 1. The runner executes the timings the protocol declares

`DesignSpec.parameters` always contained `fixationMs=500`, `encodingMs=250`,
`retentionMs=1000`, but the runner hard-coded `delay(250)` and `delay(1000)` and never
applied a fixation interval. The protocol hash therefore described a procedure that was
never executed.

The presentation sequence is now fixation → sample → retention → test, and every duration
is read from the protocol (`ChangeDetectionProtocol.timing`), carried through
`RunnerUiState`, and consumed by `ChangeDetectionStimulusScreen`. `fixationMs` keeps its
literal meaning: a fixation interval **before** the sample. It is not re-interpreted as
the retention mask.

Consequence: the executed procedure now matches the declared, hashed protocol. The
protocol version is bumped to `1.1.0` because the runtime behaviour and the parameter set
changed; sessions recorded before this stage were executed without the fixation interval.

### 2. Export carries the palette (payload format v2)

v1 payloads stored colour indices only; the RGB values lived in UI code, so an exported
record could not be rendered independently. Format v2 adds
`palette=RRGGBB,...` while keeping the indices for the items. `decode` accepts v1 and v2;
v1 records decode with `ChangeDetectionPalette.DEFAULT`, which is exactly the palette
they were shown with. `encode` always writes v2.

### 3. Inconsistent payloads are excluded, not scored

`ChangeDetectionLayout.validate(allowedSetSizes)` checks: item count equals set size,
sample/test positions are identical, colours are inside the palette and distinct, a
change trial has exactly one changed item at a valid `changeIndex` with a colour that was
not already present, and a no-change trial has `changeIndex == -1` and identical arrays.
The analysis additionally requires that `layout.changed` agrees with `response.condition`.

A record that fails either check is counted in the new
`ChangeDetectionExclusions.inconsistentPayload` and is excluded from accuracy, SDT and
reaction times. It is not silently dropped: the counter is reported with the metrics.
Records that are `INVALID` or have no decodable payload keep their previous treatment
(see 4).

### 4. Scoring contract: what was kept and what stays ambiguous

- **Accuracy treatment of `INVALID` responses.** P02 and P03 compute
  `accuracy = correct / main.size`, i.e. invalid responses stay in the denominator; the
  reaction-time statistics exclude them. P04 already behaved this way and is unchanged.
  The new `inconsistentPayload` class is the only record type excluded from the accuracy
  denominator, because the trial itself cannot be reconstructed.
- **`minimumCorrectTrialsPerCondition` is unused.** It is a shared `ScoringPolicy` field,
  declared as 20. P04 gates its confidence intervals on `minimumValidPerCell` (also 20)
  counted per condition, and gates Cowan's K on `kMinimumValidPerCell`. The field is
  redundant for P04 but is not removed: it is part of the shared policy type and of the
  P01–P03 contract. **Recommendation:** when the scoring policy is next revised, either
  use it as the accuracy gate or delete it from the shared type in a dedicated migration.
- **`minimumValidPerCell` is applied per condition, not per cell.** The name says "cell"
  (condition × set size), the code counts per condition. For d′ this is the defensible
  reading (d′ is a per-condition statistic); the naming is the defect. The behaviour is
  unchanged and documented here rather than changed on assumption.
- **Cowan's K sample threshold** was the literal `10` inside the analysis. It is now the
  protocol parameter `kMinimumValidPerCell=10`, so it is explicit and covered by
  `ProtocolHasher` (which hashes every `DesignSpec.parameters` entry). Behaviour is
  identical.
- **`normalQuantile`** is the Abramowitz & Stegun 26.2.23 rational approximation. Its
  absolute error is below 4.5e-4 across (0,1), which moves d′ and c by less than 1e-3 —
  below the displayed precision. A unit test pins the error against high-precision
  reference values.

### 5. P04 is launchable from Home

P04 was registered in `ExperimentRegistry` but Home had no entry for it, so the task was
unreachable through the app. Home now has a "change detection" entry that navigates to
`runner?experimentId=P04`, matching the P02/P03 pattern.

### 6. Runtime defects found by the end-to-end session

The UI-driven session (Phase 6) exposed two defects that unit tests could not:

- **Stimulus was never persisted.** `ExperimentEngine` wrote
  `trial.stimulus.search?.encode() ?: ""`, i.e. only the P02 visual-search payload. Every
  real P04 response therefore stored an empty `stimulusPayload`, so no recorded session
  could be analysed (all trials counted as `missingPayload`, d′, c and K all null). The
  engine now encodes whichever stimulus description the trial carries; P01/P03 still store
  an empty payload exactly as before.
- **Results crashed for P04.** The "main trials presented" row dereferenced the
  signal-detection metrics unconditionally (`detection!!`), so opening P04 results threw a
  NullPointerException. The row now falls back through Stroop → search → detection →
  change detection.

## Consequences

- Protocol hash for P04 changes (new parameter + version 1.1.0). Sessions created before
  this stage do not share the hash; there is no production P04 data.
- Exported CSV/JSON now contain `v2` payloads. Downstream readers must tolerate the extra
  `palette` field; v1 records remain readable by this build.
- KSP incremental processing stays disabled (ADR 0009); nothing here changes that.
