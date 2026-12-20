# OBSERVER — Scientific Decisions

Status date: 2026-12-20

> [!IMPORTANT]
> This page records only decisions that are actually recorded in the repository. A protocol
> document restating a design is not, by itself, an approved amendment to the governing Super
> Prompt/roadmap. Unresolved proposals are listed separately and must not be treated as approved.

## Governing sources

- OBSERVER Super Prompt v1.0 — defines the 20 experiment catalog entries as minimum specifications;
  implementations may add detail but may not weaken scientific constraints.
- OBSERVER roadmap source parts — operationalise the experiment designs.
- Experiment protocols in [`docs/protocols/`](../protocols/) — experiment-level operational
  specifications.
- ADRs in [`docs/adr/`](../adr/) and [`docs/P05_DECISION_REGISTER.md`](../P05_DECISION_REGISTER.md)
  — recorded architectural/scientific decisions.

## Approved decisions recorded in the repository

### P05 decision register (22 items)

`docs/P05_DECISION_REGISTER.md` records **21 approved and 1 rejected** decision for P05 v1.0.0:

- **D02 (approved):** 2×2 factorial design (target present/absent × colour distractor
  present/absent), 30 trials per cell, 120 main trials, Present/Absent response.
- **D04 (approved):** no accuracy-based readiness gate in P05 v1; the 8 readiness trials are
  familiarization and excluded from analysis. The register explicitly cites the P04 defect of a
  declared gate not executed by the runner.
- **D05 (approved):** fixed red `#E5484D` distractor for v1; red/blue near-isoluminance.
- **D06 (approved):** fixed response-button order (Present leading in LTR, mirrored in RTL); record
  Present-response rate.
- **D09 (approved):** fixed dark stimulus background `#0B0F14` in both app themes.
- **D14 (rejected by the owner):** no upper RT exclusion threshold in P05 v1; keep only `RT < 200 ms`.
  Reintroducing an upper cutoff requires separately approved scientific justification.
- **D15 (approved):** no correctness feedback in practice, readiness or main in v1.
- **D16 (approved):** practice and readiness are not repeatable in v1.
- **D19 (approved as Option C):** bootstrap seeds remain in `DesignSpec.parameters` and are hashed
  through existing canonical parameter lines.
- D01–D13, D15–D19 and D20–D22 are recorded as approved; D14 is the only rejected item.

### P04 Stage 4D protocol/scoring/payload decisions

`docs/adr/0010-p04-protocol-scoring-payload.md` records corrections and deliberate non-changes:

- P04 protocol version bumped to **1.1.0** because runtime behaviour and parameters changed.
- The runner executes the hashed timings: fixation 500 ms → sample 250 ms → retention 1000 ms →
  test until response.
- Export payload **v2** carries the palette; v1 remains decodable with its historical palette.
- Inconsistent payloads are counted and excluded from accuracy/SDT/RT; accuracy treatment of
  invalid responses is kept as P02/P03.
- `kMinimumValidPerCell=10` is an explicit hashed parameter for Cowan's K.
- No production P04 data existed at the 1.1.0 transition according to the ADR.

### Protocol and scoring versions (current)

| Experiment | Protocol | Scoring | Recorded identity |
|---|---|---|---|
| P01 | 1.0.0 | 1.0.0 | Pinned legacy/canonical hashes in `ProtocolGoldenHashTest` |
| P02 | 1.0.0 | 1.0.0 | Canonical hash pinned |
| P03 | 1.0.0 | 1.0.0 | Canonical hash pinned |
| P04 | 1.1.0 | 1.0.0 | Canonical hash pinned |
| P05 | 1.0.0 | 1.0.0 | P05 decision register |
| R01 | 1.0.0 | 1.0.0 | Protocol module |
| R02 | 1.0.0 | 1.0.0 | Protocol module |
| R03 | 1.0.0 | 1.0.0 | Protocol module |

Application version `0.1.0`, database schema version 2 and the protocol/scoring versions are
separate identities. An application release does not change protocol meaning.

## Unresolved decisions and proposals (NOT approved)

- **Governing-design alignment (AUD-C01):** whether P02/P03/P04/R01/R02/R03 protocols are approved
  replacements for the Super Prompt/roadmap designs, or must be revised. No decision is recorded.
- **P04 readiness gate (AUD-C03):** protocol 1.1.0 declares a 60% gate/repeat/feedback that is not
  implemented or hashed. No option has been approved; no fix implemented.
- **P04 contrast/background (AUD-C02):** palette/background choice is not decided or implemented.
- **P05 roadmap 4000 ms vs D14:** the P05 register records D14 (no upper cutoff) as approved, but the
  roadmap sentence has not been formally amended. A governance decision is required.
- **P05 target-absent 2×2 factor vs Super Prompt wording:** D02 is approved in the P05 register; its
  justification relative to the Super Prompt's minimum wording is unresolved.
- **R03 v1.1.0 redesign:** referenced in earlier project history as a proposal only; it is not an
  approved protocol and is not implemented in this repository.
- **Protocol hash content policy:** which stimulus/scenario content must be hashed is not decided.
- **Consent/withdrawal/research-donation policy and age gate:** not decided; ethics review required.

> [!WARNING]
> Unresolved items above must not be cited as approved design changes. Implementing any of them
> requires a recorded decision, protocol/scoring version handling, tests and a historical-data note.
