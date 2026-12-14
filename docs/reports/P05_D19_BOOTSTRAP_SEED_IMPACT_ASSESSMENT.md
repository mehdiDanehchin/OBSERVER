# P05 D19 — Bootstrap seed placement: architectural impact assessment

Status: **assessment complete; D19 decided — approved as Option C.** No shared model,
hasher, protocol, source file or database was changed. The user approved Option C: bootstrap
seeds stay in `DesignSpec.parameters` for P05 v1, hashed through the existing canonical
parameter lines. This document remains the record of the alternatives and their risks.

## 1. Question

D19 proposes moving the P05 bootstrap seeds (RT, accuracy, variability) out of
`DesignSpec.parameters` and into a scoring/analysis configuration such as `ScoringPolicy`.
The goal is conceptual cleanliness: seeds affect confidence intervals, not the experimental
design. The question is whether that move can be made without breaking P01–P04 source
compatibility, hashes, stored sessions or export identity.

Decided placement (D19 Option C): keep the seeds in `DesignSpec.parameters` for P05 v1. The
assessment below records why the relocation into `ScoringPolicy` was not adopted and what it
would require, including backward compatibility with P01–P04.

## 2. Current implementation facts

### 2.1 ScoringPolicy

`core/model/src/main/kotlin/com/observer/core/model/Protocol.kt` defines:

- `ScoringPolicy(version, reactionTimeMinMs, reactionTimeMaxMs,
  minimumCorrectTrialsPerCondition, bootstrapResamples, confidenceLevel,
  minimumValidPerCell = 0)`.
- There are **no seed fields** and no `cellMedianMinimum` field.
- `minimumValidPerCell` has a default; the other fields are mandatory.
- P01–P04 protocols construct `ScoringPolicy` with named arguments; one test uses six
  positional arguments (`core/experiment/src/test/.../ExperimentEngineTest.kt`). Adding
  fields at the end with defaults preserves source compatibility for both patterns.

### 2.2 ProtocolHasher

`core/protocol/src/main/kotlin/com/observer/core/protocol/ProtocolHasher.kt` canonical text
currently includes:

- schema, id, protocol version, domain;
- practice/readiness/main counts and sorted condition counts;
- `maxRun`;
- every `DesignSpec.parameters` entry, sorted by key;
- scoring version, `rtMin`, `rtMax`, `minCorrect`, `bootstrap`, `minCell`, `ci`.

It does **not** include per-metric bootstrap seeds. The canonical text ends with
`append("ci=...")` without a trailing newline. Adding lines after `ci` without a schema
change would alter the canonical format for every protocol, including protocols whose seeds
are absent or null.

### 2.3 Existing seeds

Seeds are currently implementation constants, not protocol data:

- P01 Stroop: `Statistics.bootstrapMedianDifferenceCi` default seed `20_260_101L`
  (`core/measurement/.../Statistics.kt`).
- P02 Visual Search: private `BOOTSTRAP_SEED = 12_345L`
  (`experiments/visualsearch/.../VisualSearchAnalysis.kt`).
- P03 Signal Detection: private `BOOTSTRAP_SEED = 424_242L`
  (`experiments/signaldetection/.../SignalDetectionAnalysis.kt`).
- P04 Change Detection: private `BOOTSTRAP_SEED = 424_242L`
  (`experiments/changedetection/.../ChangeDetectionAnalysis.kt`).

None of these seeds is in `ScoringPolicy` or in the canonical hash. P05 would be the first
experiment to make its seeds protocol-visible.

### 2.4 Hash storage, validation and resume

- `ExperimentSession` stores `protocolHash` (`core/model/.../Model.kt`).
- `RoomSessionRepository` writes and reads the hash (`core/database/.../RoomSessionRepository.kt`).
- `ProtocolValidator` rejects a declared hash that does not match the canonical hash
  (`core/protocol/.../ProtocolValidator.kt`).
- `RunnerViewModel.restoreSession` rejects a saved session when
  `found.protocolHash != protocol.protocolHash` with `protocol-mismatch`
  (`feature/runner/.../RunnerViewModel.kt:155`).
- P01 v1.0.0 has a legacy hash fallback in `ProtocolHasher`; P02–P04 do not. A changed
  canonical format can therefore break P02–P04 resume and stored-session identity.
- CSV/JSON export includes `protocol_hash` (`core/database/.../RoomExportService.kt`), so a
  hash change also changes exported identity and any downstream comparison.

## 3. Options

### Option A — Add optional nullable seed fields to ScoringPolicy; hash only non-null values

Shape:

```kotlin
data class ScoringPolicy(
    ... existing fields ...,
    val bootstrapSeedRt: Long? = null,
    val bootstrapSeedAccuracy: Long? = null,
    val bootstrapSeedVariability: Long? = null,
)
```

`ProtocolHasher` appends seed lines only when the corresponding value is non-null. P05 sets
all three; P01–P04 leave them null.

Advantages:

- Source compatibility: named and positional constructors keep working because the fields
  have defaults at the end.
- P01–P04 hashes can remain unchanged if the canonical text is extended only for non-null
  seeds (but the `ci` line ending problem still needs a schema/version marker or careful
  conditional formatting).
- P05 gets explicit, hashed seeds in the scoring configuration.
- No database migration.

Risks:

- Optional fields create hidden state: a protocol can omit seeds and silently fall back to
  implementation constants. The hash cannot prove which seed was used unless presence is
  mandatory for P05.
- Conditional canonical text is easy to get wrong; it needs golden tests for P01–P04 hashes
  and P05 seed changes.
- ProtocolValidator should reject partial seed sets (e.g., RT seed present but accuracy seed
  absent) for protocols that opt in.
- `ScoringPolicy.copy`, test fixtures and any JSON/serialization need review.

### Option B — Add mandatory seed fields with defaults; hash all seeds unconditionally

Advantages:

- Explicit and simple: every protocol has seeds; no hidden fallback.
- Hash always covers the seeds.

Risks:

- All P01–P04 canonical hashes change, so stored sessions fail `restoreSession` with
  `protocol-mismatch`, and exported `protocol_hash` values change.
- P01 legacy fallback covers only P01 v1.0.0; P02–P04 have no fallback.
- Requires a protocol schema/version migration and a decision about old sessions (reject,
  migrate, or keep legacy canonical paths).
- More test churn across every protocol and registry parity test.
- Not suitable for a small P05-only need without a separate migration ADR.

### Option C — Keep seeds in DesignSpec.parameters (adopted for P05 v1)

Advantages:

- No `ScoringPolicy` or `ProtocolHasher` changes.
- Existing P01–P04 hashes and resume behavior are untouched.
- The existing hasher already includes every design parameter, so P05 seeds are still
  hashed and reproducible.
- Minimal implementation risk.

Risks:

- Conceptually mixes analysis configuration with experimental design.
- `DesignSpec.parameters` becomes a bag for analysis values; future readers may not know
  which entries affect trials vs intervals.
- If seeds are later moved, the P05 hash changes and a protocol version bump is required.

### Option D — Add a separate AnalysisConfig with a schema version

Advantages:

- Clean separation of design and analysis configuration.
- Can be introduced as a new protocol schema version with explicit migration.

Risks:

- Largest change: model, hasher, validator, all protocols, tests, export identity and
  session compatibility.
- Overkill for the immediate P05 need.
- Requires its own ADR and migration plan, not a D19 quick change.

### Option E — Move seeds to ScoringPolicy but exclude them from the hash

Rejected in principle: the reported CIs would not be reproducible from the hashed protocol.
It defeats the purpose of protocol identity and is not recommended.

## 4. Impact matrix

| Area | Option A (optional fields) | Option B (mandatory fields) | Option C (keep in DesignSpec) | Option D (new AnalysisConfig) |
|---|---|---|---|---|
| P01–P04 source compatibility | High (defaults at end) | High with named args, but tests/constructors need review | None | High |
| P01–P04 hash stability | Can preserve if null seeds are omitted; needs golden tests | Breaks all hashes | Preserved | Breaks by schema version |
| Stored-session resume | Preserved if hashes unchanged | Breaks P02–P04 and likely P01 current hash | Preserved | Requires migration |
| Export identity | Preserved if hashes unchanged | Changes | Preserved | Changes |
| P05 seeds hashed | Yes, when set | Yes | Yes (as design params) | Yes |
| Conceptual cleanliness | Medium-high | High | Low-medium | High |
| Implementation risk | Medium | High | Low | Very high |
| Validator changes | Need opt-in/partial-seed checks | Need seed checks for all protocols | None | Need new schema checks |
| Database migration | None | None for column, but session compatibility issue | None | None for column, but schema/identity issue |
| Test scope | P01–P04 hash goldens + P05 | Full protocol/test suite | P05 only | Full suite + migration |

## 5. Recommended direction (adopted: Option C)

1. **The relocation as originally written was not adopted.** The current `ProtocolHasher`
   canonical format ends with an unterminated `ci` line and P02–P04 have no legacy hash
   fallback; an unconditional `ScoringPolicy` change has a real stored-session/export blast
   radius.
2. **Option C was adopted for P05 v1** (seeds stay in `DesignSpec.parameters`) because a
   relocation would need a separate hash/schema migration. It preserves P01–P04 behavior
   and still hashes the P05 seeds as design parameters. The cost is conceptual: analysis
   values sit in `DesignSpec.parameters`.
3. If D19 is later approved, prefer **Option A** with:
   - nullable seed fields at the end of `ScoringPolicy`;
   - a new canonical-format version marker (or strictly conditional lines) so P01–P04
     hashes remain byte-identical when seeds are null;
   - validator rules for partial seed sets;
   - golden tests for P01–P04 hashes and P05 seed changes;
   - a documented decision that P05 must set all three seeds.
4. Do not choose Option B or D for P05 v1 without a dedicated migration ADR and an explicit
   decision about old sessions and export identity.

## 6. What would need to change if D19 is approved later

- `core:model` `ScoringPolicy`: add the three optional seed fields (and decide whether
  `cellMedianMinimum` joins them).
- `core:protocol` `ProtocolHasher.canonical`: add seed lines conditionally/versioned; preserve
  P01–P04 canonical bytes when seeds are null.
- `core:protocol` `ProtocolValidator`: validate partial seed sets and seed values.
- All protocol constructors/tests: verify source compatibility; P01–P04 must remain
  byte-identical.
- `docs/data-dictionary.md` and export documentation: note that `protocol_hash` may or may not
  cover seeds depending on the schema version.
- Regression tests: P01 legacy hash, P02–P04 current hashes, P05 seed sensitivity, stored
  session resume and export hash.

## 7. What is not changed

- No `ScoringPolicy`, `ProtocolHasher`, `ProtocolValidator`, protocol object, source file,
  test, database or export code was changed.
- D19 was decided after this assessment: approved as Option C (seeds stay in
  `DesignSpec.parameters`).
- Stage 5B is unblocked by that decision; no shared code change is authorized.

## 8. Decision recorded

The user chose **Option C**: keep the P05 bootstrap seeds in `DesignSpec.parameters` for v1.
They remain part of the canonical protocol hash through the existing parameter lines.

Consequences:

- No `ScoringPolicy`, `ProtocolHasher` or `ProtocolValidator` change is made.
- No conditional hashing, `AnalysisConfig` or schema migration is introduced.
- P01–P04 canonical hashes and stored sessions are unaffected.
- The conceptual impurity (analysis values in a design parameter map) is accepted for P05 v1.
- Stage 5B is unblocked under the approved P05 items.
- The consolidated `docs/P05_DECISION_REGISTER.md` records the decision and counts.

Options A, B and D remain documented above but are not approved; a future relocation needs
its own architectural decision and ADR.
