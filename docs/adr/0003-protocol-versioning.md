# ADR 0003 — Immutable raw trials, versioned protocols and scoring

## Context

Changing stimuli, trial counts, timing, randomization or exclusion rules changes the
meaning of a result. Raw observations must never be overwritten by re-analysis.

## Decision

- Every protocol declares a semantic `protocolVersion` and a SHA-256 `protocolHash`
  computed from a canonical description. Both are stored on each session.
- Every session stores the `scoringVersion` and the application version.
- Raw responses are append-only. A correction would be a new record with a reason; the
  current code has no correction path and therefore never mutates saved trials.
- Metrics are recomputed from raw responses at read time; they are not stored as the
  source of truth.
- Any change to formulas, exclusion thresholds, minimum sample sizes or analysis rules
  requires a new scoring version.

## Consequences

- A session can always be traced to the exact protocol and scoring rules.
- Comparing sessions across different hashes is not supported.
- The current protocol hash covers a fixed canonical string; a JSON-schema protocol
  loader (M2) must compute the hash from the serialized protocol instead.
