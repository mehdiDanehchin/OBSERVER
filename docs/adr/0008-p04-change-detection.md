# ADR 0008 — P04 change detection design (Stage 4A)

## Context

P04 is a visual working memory change detection task. It reuses the shared engine,
storage and export infrastructure, but it needs a timed two-phase stimulus presentation
(sample, delay, test) and a richer stimulus payload than P02/P03.

## Decision

- Add `:experiments:changedetection` as a pure Kotlin/JVM module with protocol,
  generator and analysis, following the P02/P03 pattern.
- Register P04 in `ExperimentRegistry` as experiment id `P04`, analysis id
  `P04.changedetection.v1`.
- Domain is `CognitiveDomain.MEMORY`.
- Protocol and scoring versions are both `1.0.0`; the hash uses `ProtocolHasher.hash`.
- Reuse the `stimulusPayload` column; no schema migration. Introduce a new payload
  format that encodes both the sample and the test array:
  `v1|size=N|changed=0/1|changeIndex=-1|sample=...|test=...`.
- Add an additive `ChangeDetectionLayout` (or equivalent) to `core:model` for the two
  arrays, including item positions and colours. This does not affect P01–P03.
- The runner needs a timed presentation path (sample → delay → test) driven by the
  ViewModel. The engine state machine and persistence order are unchanged.
- Report Cowan's K as an optional secondary metric with its assumptions stated. K is
  not a primary or graded score.
- Set sizes are 4, 6 and 8; trial counts are 12 practice, 8 readiness, 120 main.

## Consequences

- P01–P03 are untouched except for registry registration, which adds a module
  dependency but no behaviour change.
- Raw P04 data stores both arrays, so any session can be recomputed independently.
- The timed presentation path is new engineering work in the runner.
- K is reported as a secondary metric with assumptions stated; no toggle is used.

## Alternatives considered

- Reuse `SearchLayout` with `isTarget` only: rejected, because colour identity is
  essential and cannot be recovered from a boolean.
- Single-probe change detection (one test item): rejected, because the requested
  paradigm presents a full test array.
- Adaptive encoding time by set size: rejected, because it departs from the standard
  paradigm and would confound capacity with encoding time.

## Implementation status

- Implemented in Stage 4B as `:experiments:changedetection`, registered as P04.

## Limitations
- No validation of Persian instructions or colours.
- Viewing distance and device variability are uncontrolled.
- The 250 ms encoding duration is an engineering choice within a published range.
EOF