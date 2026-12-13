# ADR 0007 — P03 signal detection on the shared engine

## Context

P03 needs a yes/no detection task and signal detection theory scoring. The runner,
storage and export infrastructure are shared with P01 and P02.

## Decision

- Add `:experiments:signaldetection` with protocol, generator and analysis.
- Register P03 as experiment id `P03` through `ExperimentRegistry`.
- Reuse `SearchLayout` for the fixed 12-item array; target presence encodes the
  signal.
- Add `DetectionMetrics` and `SignalDetectionAnalysis` with hit, miss, false alarm,
  correct rejection, d′, c and intervals.
- Use the log-linear correction for rates of 0 or 1.
- Results screen chooses the analysis by `experimentId`.

## Consequences

- P01 and P02 behaviour is unchanged.
- Raw P03 data stores the exact array shown.
- UI uses the same present/absent answer buttons as P02.
EOF
echo done