# ADR 0006 — P02 visual search on the shared engine

## Context

P02 needs a different stimulus (an array of circles) and a different response (present or
absent), while P01 must keep its behaviour. The runner, engine and storage were built
around a Stroop word and four colour buttons.

## Decision

- `Stimulus` keeps its existing fields and gains an optional `SearchLayout`. Stroop
  protocols do not set it, so P01 trial generation and equality checks do not change.
- `SearchLayout` stores set size, target presence and every item position. It is encoded
  into `TrialResponse.stimulusPayload` and persisted with the response. The display can be
  reconstructed from the database alone.
- Database schema v2 adds `trial_responses.stimulusPayload` with default `''`; migration
  1→2 only adds that column. P01 rows keep every value.
- `ScoringPolicy` gains `minimumValidPerCell` (default 0) and `DesignSpec` gains
  `parameters` (default empty). Both are part of the canonical protocol hash.
- The runner resolves one `RegisteredExperiment` from `ExperimentRegistry` and receives its
  protocol and generator. It no longer imports `StroopProtocol`.
- `RunnerScreen` selects a search layout and two answer buttons when the experiment is P02;
  `RunnerViewModel.answerText` submits the answer through the same submit/persist/advance
  path.
- P02 protocol: 8 practice, 4 readiness, 120 main trials; 60 present and 60 absent; set
  sizes 6, 12 and 18; 20 trials per condition-and-size cell. Feature search: red circle
  target among green circles.
- Scoring: accuracy with Wilson interval; median RT per condition and per cell; OLS slope
  of median RT on set size; seeded bootstrap CI for each slope; explicit exclusions. Slope
  requires every cell to reach 10 valid responses.

## Consequences

- P01 sessions created before this change resume with the same hash and scoring.
- Raw P02 data includes the exact array shown.
- Results screen chooses the analysis by `experimentId`; export keeps one stable column set
  with `stimulus_payload` added at the end.
- P02 remains one version of one protocol. A change to set sizes or colours needs a new
  protocol version and hash.

## Limitations

- No validation of the Persian instructions or stimuli with participants.
- The slope is descriptive; it is not evidence of a specific attention mechanism.
- The runner still has experiment-specific screens. A third experiment with a new stimulus
  type will need another branch or a small renderer registry.
