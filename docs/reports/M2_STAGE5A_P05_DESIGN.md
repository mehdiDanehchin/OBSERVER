# M2 Stage 5A — P05 design review revisions

Status: **documentation updates complete; implementation not started.** The user approved
D01–D13, D15–D19 and D20–D22, and rejected D14. D19 is approved as **Option C**: seeds stay
in `DesignSpec.parameters`; 0 items remain proposed and Stage 5B is unblocked. The
consolidated `docs/P05_DECISION_REGISTER.md` is authoritative for IDs, counts, statuses and
blocking state (22 items: 21 approved, 1 rejected, 0 proposed/unresolved). No source code,
build configuration, experiment behavior or Git commit was changed.

Baseline: `a712192617e0addca50b096434f4ab45c861b066` (`master`). The work was
documentation-only.

## 1. Files created and modified

Created:

- `docs/P05_DECISION_REGISTER.md` — consolidated 22-item register with final statuses.
- `docs/reports/P05_D19_BOOTSTRAP_SEED_IMPACT_ASSESSMENT.md` — focused D19 architectural
  impact assessment (ScoringPolicy, ProtocolHasher, P01–P04 backward compatibility).

Modified:

- `docs/protocols/P05_ATTENTIONAL_CAPTURE.md` — decision statuses, D14 rejection (no upper
  RT cutoff), D19 Option C seed placement, feedback, payload rules, primary/secondary
  outcomes, minimum-correct semantics, ceiling flags, geometry and safe on-device
  validation.
- `docs/adr/0012-p05-attentional-capture.md` — statuses, D14 rejection, D19 Option C,
  corrected RT rules and seed placement.
- `docs/reports/P05_D19_BOOTSTRAP_SEED_IMPACT_ASSESSMENT.md` — recorded decision (Option C)
  and closure of the blocking state.
- `docs/reports/M2_STAGE5A_P05_DESIGN.md` — this report.

Not modified: Kotlin/Kotlin DSL source, resources, manifest, Gradle configuration,
dependencies, database schema, existing protocols and existing experiment behavior.

## 2. Summary of the revised proposal

P05 remains an additional-singleton task measuring the cost of an irrelevant colour
singleton on search for a shape-defined target:

- one diamond among circles is the target; colour is task-irrelevant;
- nine items on the 6 × 4 grid; item radius 3.2% of the shorter side, clamped to 12–24 dp;
- 2 × 2 factorial: target present/absent × colour distractor present/absent;
- 30 trials per cell, 120 main trials, 60/60 distractor and 60/60 target marginals;
- 12 practice and 8 readiness trials, both excluded from analysis;
- fixed red distractor `#E5484D` for v1, with the explicit P02/P03 carryover limitation;
- fixed dark stimulus background `#0B0F14`;
- no correctness feedback in practice, readiness or main in v1;
- no readiness accuracy gate and no practice/readiness repeat in v1;
- **RT analysis lower bound 200 ms only; no upper RT cutoff** (D14 rejected);
- primary outcomes are target-present `TP_DP` vs `TP_DA`; target-absent `TA_DP` vs `TA_DA`
  and marginal comparisons are secondary;
- MAD primary variability, MAD/median secondary; no d′, c, K, composite or percentile;
- estimates, CIs, sample sizes and interpretation warnings on the results screen.

D19 is resolved as Option C: bootstrap seeds stay in `DesignSpec.parameters` and remain part
of the canonical hash; no shared-model change is approved or required.

## 3. Substantive corrections and final decisions

### A. Empty/missing payload interpretation (D17, approved)

The three documents use one rule:

- an empty/missing payload cannot verify the stimulus configuration;
- accuracy may still be computable from the recorded condition and response if those fields
  are valid;
- RT/capture metrics must not use a trial whose stimulus configuration cannot be verified;
- missing payload and inconsistent payload are counted separately;
- inconsistent payload is the only class excluded from the accuracy denominator; missing
  payload stays in accuracy and is excluded from RT.

### B. Decision status (final)

The register now records the user's decisions exactly:

- **Approved:** D01–D13, D15–D19, D20–D22.
- **Rejected:** D14.
- **Proposed:** none.

No item is Proposed or blocking. The ADR and protocol headers state the same counts. The ADR no
longer describes a colour-defined target as formally rejected; it was considered and is not
proposed for v1. All alternative wording is "considered and not proposed," except D14, which
the user explicitly rejected.

### C. Distractor-colour randomization (D05, approved)

The documents distinguish:

- **across-session** randomization: a future option; increases between-session variance and
  requires more sessions per colour;
- **within-session** randomization: not proposed for v1; adds a factor, reduces trials per
  colour and introduces colour priming.

The approved v1 choice is fixed red `#E5484D`, with the P02/P03 red-target carryover stated.
Orange `#F97316` is not automatically preferable: its luminance difference is substantially
larger (ΔL* 8.10 vs 1.78).

### D. Practice and readiness feedback (D15, approved)

P05 v1 has **no correctness feedback in practice, readiness or main**. Feedback could teach
participants to ignore the red singleton or otherwise alter their strategy, reducing the
effect being measured. Slower mapping learning and more early errors are accepted costs.
This is a deliberate deviation from P01–P04.

### E. RT upper threshold (D14, rejected)

The user rejected the provisional upper RT exclusion threshold. P05 v1 now has:

- **only** the brief-specified lower exclusion `RT < 200 ms`;
- **no upper RT cutoff**;
- long correct/valid responses remain in RT analysis and in the accuracy denominator;
- median and MAD are used because they are robust to long tails;
- no upper-bound exclusion class;
- reintroducing any upper cutoff requires separately approved scientific justification and
  a protocol version bump.

This is not presented as an original brief requirement because it is not part of v1.

### F. Practice/readiness repeatability (D16, approved)

Practice and readiness are not repeatable in v1 unless the protocol is formally revised. The
future readiness-gate discussion no longer implies a v1 repeat; any repeat belongs only to a
future, separately versioned protocol.

### G. Primary and secondary outcomes (D22, approved)

The classification is explicit:

- **Primary:** `TP_DP` vs `TP_DA` for RT capture cost, accuracy capture cost and RT
  variability capture cost.
- **Secondary:** `TA_DP` vs `TA_DA` for the same three costs.
- **Secondary (descriptive):** marginal distractor-present vs distractor-absent comparisons.

The primary estimate is never described as if it included target-absent trials.

### H. Minimum correct trials (D18, approved)

`minimumCorrectTrialsPerCondition = 20` is applied **per factorial cell**, not across a
broader condition. The inherited name is documented as a mismatch; a future shared-type
migration should rename it to `minimumAccuracyPerCell`.

### I. Ceiling accuracy (D20, approved)

The single `ceilingAccuracy` flag was replaced by two flags:

- `ceilingAccuracyTargetPresent` for `TP_DP` and `TP_DA`;
- `ceilingAccuracyTargetAbsent` for `TA_DP` and `TA_DA`.

Each applies only to its own response type; one does not imply the other.

### J. Theoretical rationale

The ADR acknowledges both sides of the debate:

- Theeuwes (1992, 1994): stimulus-driven capture by the most salient singleton;
- Folk, Remington, and Johnston (1992): contingent capture based on attentional control
  settings;
- Bacon and Egeth (1994): singleton-detection vs feature-search strategy.

The shape-defined target is a choice within that debate, not a settled resolution.

### K. Cross-experiment carryover (D05, approved with limitation)

The protocol, ADR and report document that red is also the P02/P03 target and that prior
exposure may inflate capture. This is a limitation, not something the design eliminates. The
orange alternative and its larger luminance difference are documented; within-session
randomization is explicitly not proposed.

### L. Bootstrap seed placement (D19, approved — Option C)

D19 is **approved as Option C**: bootstrap seeds stay in `DesignSpec.parameters` for P05 v1
and remain hashed through the existing canonical parameter lines. No `ScoringPolicy` or
`ProtocolHasher` change, no conditional hashing and no schema/`AnalysisConfig` migration is
approved or required; P01–P04 hashes and stored sessions are unaffected. See
`docs/reports/P05_D19_BOOTSTRAP_SEED_IMPACT_ASSESSMENT.md`, which records the decision.

### M. Stimulus geometry (D21, approved)

The item radius is consistently documented as 3.2% of the shorter screen side, clamped to
12–24 dp, with the same geometry for all items and the same bounding-box diameter for the
diamond. This appears in the protocol, ADR and report.

### N. On-device validation

The protocol documents a safe route that does not depend on `connectedDebugAndroidTest`
before data inspection:

1. build the debug APK;
2. install the app and test APKs manually with `adb install -r -t`;
3. confirm instrumentation with `pm list instrumentation`;
4. run the test with `am instrument`;
5. execute a complete P05 session;
6. pull the database and exports through package access, including `-wal` and `-shm`;
7. verify 120 main rows, four cell counts and non-empty parseable payloads.

The documents explicitly state that none of these steps has been executed in Stage 5A and
that `connectedDebugAndroidTest` can uninstall the app before data inspection.

## 4. Decision register entries and final statuses

`docs/P05_DECISION_REGISTER.md` contains 22 items: **21 Approved, 1 Rejected, 0
Proposed/unresolved.**

| ID | Topic | Status |
|---|---|---|
| D01 | Target definition: shape-defined diamond | Approved |
| D02 | Experimental design: 2 × 2 factorial | Approved |
| D03 | Trial count: 60/60, 120 main | Approved |
| D04 | Readiness gate: none in v1 | Approved |
| D05 | Distractor colour: fixed red, carryover documented | Approved |
| D06 | Response-button order: fixed in v1 | Approved |
| D07 | Signal-detection metrics: omit d′/c | Approved |
| D08 | RT variability: MAD primary | Approved |
| D09 | Background: fixed dark | Approved |
| D10 | Target shape: diamond; on-device legibility test required | Approved |
| D11 | Position balancing: uniform + Chebyshev 2 | Approved |
| D12 | Eye tracking/ERP: defer | Approved |
| D13 | Results presentation: estimates + CI + n + warnings | Approved |
| D14 | RT upper threshold: **rejected; no upper cutoff** | Rejected |
| D15 | Practice/readiness feedback: none in v1 | Approved |
| D16 | Practice/readiness repeatability: none in v1 | Approved |
| D17 | Payload integrity: missing vs inconsistent | Approved |
| D18 | Minimum correct trials: per factorial cell | Approved |
| D19 | Bootstrap seed placement: `DesignSpec.parameters` (Option C) | Approved |
| D20 | Ceiling accuracy flags: separate TP/TA flags | Approved |
| D21 | Stimulus geometry: 3.2%, 12–24 dp | Approved |
| D22 | Primary/secondary outcomes: TP primary, TA secondary | Approved |

Count reconciliation: D01–D13 are the 13 original design questions; D14–D22 are nine
additional implementation-independent protocol decisions; total 22. The protocol §19 covers
D01–D13 in detail and §19.1 summarizes D14–D22; the register is authoritative.

## 5. Decision resolution

No item remains unresolved: **D19 is approved as Option C**, so seeds stay in
`DesignSpec.parameters` and Stage 5B is unblocked. Final counts: 21 approved, D14 rejected,
0 proposed. The approval covers seed placement for P05 v1 only; it does not authorize a
shared-model change or any unrelated architectural change.

## 6. Consistency checks performed

The checks below were run after the edits. Actual results are in §6.1.

- All three documents reference the consolidated register and its final statuses.
- The register has exactly 21 Approved, 1 Rejected (D14), 0 Proposed (D19 approved as C).
- No document claims D14 is approved or still part of v1.
- Every document records D19 as approved (Option C) and not implemented as a relocation.
- No document claims P05 implementation or testing has occurred.
- The 2 × 2 counts, 60/60 marginals, 120 main trials, 12 practice and 8 readiness trials
  agree across the protocol, ADR and report.
- The nine-item display, 3.2% radius, 12–24 dp clamp, blue/red values, fixed background and
  Chebyshev distance are consistent.
- The primary (TP) and secondary (TA/marginal) classifications are consistent.
- The payload rules distinguish missing from inconsistent payload and agree across
  protocol/ADR/report.
- The no-upper-RT-cutoff rule appears in the protocol, ADR and report.
- The no-feedback rule appears in every document.
- D19 is described as approved Option C in every document; no seed relocation is implemented.
- Scientific references remain traceable; no new unsupported claim was introduced.

### 6.1 Actual verification results

- A 74-check documentation consistency script passed **74/74**: statuses, D14 rejection,
  no upper RT cutoff, D19 approved as Option C, register counts, payload rules, ceiling
  flags, geometry, D19 assessment references, safe on-device route and no
  implementation/testing claims.
- `docs/P05_DECISION_REGISTER.md`: **22** decision rows; **21 Approved**, **1 Rejected
  (D14)**, **0 Proposed**; no other status.
- Protocol references: **22** DOI-bearing references preserved; no reference was removed or
  invented.
- `grep` found no remaining positive-feedback phrasing from the previous draft.
- `grep` found no remaining old empty-payload overstatement or the old P04 “no session
  analysed” wording.
- `grep` found no remaining upper-bound exclusion class or old RT window in P05 v1.
- `git status --porcelain` shows only the five documentation paths: the protocol, ADR,
  report, decision register and D19 assessment.
- `git diff --stat` is empty; no tracked source/build file changed.
- `HEAD` is still `a712192617e0addca50b096434f4ab45c861b066`; `git log -1` still shows the
  P04 commit. No commit was created.

## 7. Confirmation: no source code modified

No Kotlin, Kotlin DSL, resource, manifest, Gradle, dependency, database or experiment source
file was modified. Only the documentation files listed in §1 were created or changed.
`git diff --stat` for tracked files is empty; the changed paths are documentation only.

## 8. Confirmation: no Git commit created

No commit was created. `HEAD` remains `a712192617e0addca50b096434f4ab45c861b066`, the same
baseline as the start of Stage 5A. No staging, amendment, reset, restore or history rewrite
was performed.

## 9. Recommendation for Stage 5B

1. **D19 is resolved (Option C) and no longer blocks Stage 5B.** Seeds stay in
   `DesignSpec.parameters`; do not relocate them or change `ScoringPolicy`/`ProtocolHasher`.
2. Stage 5B may start under the approved items; any later seed relocation is a separate
   architectural decision with its own ADR.
3. Implement the approved P05 design in the documented order:
   `core:model` payload types and tests; `:experiments:capture` protocol/generator/analysis;
   `ExperimentEngine` payload encoding regression test; registry; runner; Home; results; then
   a separate ADR for any shared readiness gate.
4. Freeze protocol/scoring 1.0.0 only when the runner executes every declared rule. D14 is
   not part of v1; do not reintroduce an upper RT cutoff.
5. Run the verification gate: JVM tests, registry parity, module/app builds, unit tests,
   lint, then the safe on-device route in §3.N. Report actual `TEST-*.xml` / `am instrument`
   counts, device/API level and DB-vs-export comparison.
6. Do not tune stimuli, colours, counts or scoring after seeing data without a protocol
   version bump and an ADR.

## 10. What has not been done

- No P05 implementation.
- No Kotlin/resource/Gradle/manifest/database change.
- No unit, instrumented or on-device test execution.
- No export/DB validation.
- No Git commit.
- No D19 seed relocation or shared-model change.

Stop after the documentation updates and the D19 assessment. D19 is resolved as Option C and
Stage 5B is unblocked.
