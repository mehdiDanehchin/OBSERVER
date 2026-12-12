# ADR 0005 — Protocol infrastructure

## Context

Experiments were defined as Kotlin objects with no shared way to check a protocol, compare
its version or prove that its stored hash matches its content. Adding P02–P05 without this
would let a malformed or silently edited protocol reach a session.

## Decision

Two new pure Kotlin modules:

- `:core:protocol` — `ProtocolValidator`, `ProtocolHasher`, `SemanticVersion`.
- `:experiments:registry` — `ExperimentRegistry` and `ObserverExperiments.default()`.

`ProtocolValidator` returns a list of `ProtocolIssue(code, field, message)`. It checks:

- supported schema version and `P00`-style id,
- `major.minor.patch` protocol and scoring versions,
- non-negative practice/readiness, positive main count,
- condition counts: non-negative, non-blank names, sum equal to main count,
- positive maximum run,
- ordered reaction-time bounds, minimum correct trials not larger than the smallest
  condition, non-negative bootstrap count, confidence inside (0, 1),
- 64-character lowercase hash that matches the canonical text,
- construct, operational definition and primary reference present.

`ExperimentRegistry` rejects duplicate `id@version`, invalid protocols and empty analysis
ids. It can hold more than one version of an experiment; `find` returns the highest version
unless one is requested.

## Canonical hash

`ProtocolHasher.canonical` writes explicit lines: schema, id, version, domain, practice,
readiness, main, sorted condition counts, maximum run, scoring version, RT bounds, minimum
correct, bootstrap count and confidence level. It hashes the UTF-8 text with SHA-256.
Titles, language, dossier text and reference strings are excluded: a translation must not
change protocol identity.

P01 v1.0.0 was released with an older, protocol-specific hash. It is kept as
`LEGACY_P01_V1_HASH` so existing sessions still resume after an upgrade. New protocols must
use `ProtocolHasher.hash`.

## Consequences

- Every new protocol must pass `ProtocolValidator` before registration.
- A content change without a hash update is caught.
- The registry is not yet used by the runner. Stage 2 will make the runner read the
  protocol and generator from `ObserverExperiments` instead of hardcoding `StroopProtocol`.

## Limitations

- No JSON Schema serialization. Validation is in code and covers the fields the app uses.
- The canonical format is version 1. A future format change needs its own version marker
  and a migration note.
