# P05 Stage 5B — B-1 resolution: golden-hash test ownership

Status: **APPROVED — Option B (revision 2).** The user approved Option B on 2026-12-15: S-06 is
owned by `:experiments:registry` as a dedicated `ProtocolGoldenHashTest.kt`, +1 new path. The
approval record is §13. §1–§12 are the proposal as written at revision 1 and are preserved as the
analysis record; where they describe the pre-approval state ("proposal only", "not applied", "plan
remains revision 5"), §13 supersedes them. Documentation-only: no Kotlin, Gradle, protocol or
production file is modified by this record. Phase C is not authorized by this document.

Baseline: `be75b159b1e32f0fcd3a4f32e5d8a98f295a1ff6` (`master`). Working tree at the time of
writing: the two untracked revision-5 documents plus this report. No U0 unit has run.

Labels: **[VERIFIED]** read from the repository; **[INTERPRETATION]** my reading of an approved
document; **[RECOMMENDATION]** proposal requiring approval; **[DECISION REQUIRED]** a choice only
the user can make.

---

## 1. Problem definition

B-1 is the audit blocker that the **U0/S-06 golden-hash test has no valid home**. Revision 5
places S-06 in `:core:protocol`; that module cannot see the P02–P04 protocol objects without a
test-scope dependency inversion. The blocker is about **ownership and placement**, not about
whether the goldens are required.

### 1.1 U0 and S-06 are different things

| Item | What it is | When it runs | Produces a file? |
|---|---|---|---|
| **U0** | A one-off measurement at the baseline commit: print the P01–P04 hash values before any edit. | Once, before U1 | No. The plan's U0 verification is "recorded values + `git status` unchanged" (plan `:224`). |
| **S-06** | A permanent regression test that asserts the shipped P01–P04 protocol identities still equal the U0 values. | Every JVM test run | Yes — this is the file whose home is B-1. |

Consequence: the placement decision concerns **S-06 only**. It does not move U0, does not change
its timing and does not authorize executing it. U0 must still happen first, at the baseline
commit, before any source edit.

The plan's U0 description says "throwaway print, values pinned in a new test" while its
verification says `git status` unchanged. Those two statements are only consistent if U0 is
**measurement-only** and the test file is created in a later unit. §10 recommends rewording U0 to
say so.

### 1.2 Exact scope of S-06 [VERIFIED from the code, test design proposed]

S-06 pins **four protocol identities**, which require **five 64-hex literals**:

| # | Value | Why it is needed |
|---|---|---|
| 1 | P01 **declared** `protocolHash` (the legacy P01 v1 constant) | P01's stored identity. `StroopProtocol` builds it from a hard-coded canonical string (`StroopProtocol.kt:73, 77-80`), not from its `DesignSpec`. |
| 2 | P01 **canonical digest** `ProtocolHasher.hash(StroopProtocol.protocol)` | The field-drift tripwire. Because P01's declared hash is detached from its fields, pinning only the declared value is nearly tautological; the canonical digest changes if a hashed P01 field changes. |
| 3 | P02 declared hash (= canonical) | `VisualSearchProtocol.kt:96-100` |
| 4 | P03 declared hash (= canonical) | `SignalDetectionProtocol.kt:101-105` |
| 5 | P04 declared hash (= canonical) | `ChangeDetectionProtocol.kt:135-139` |

Out of scope: the hasher algorithm itself (`ProtocolHasherTest` already covers canonical
stability), P05's own hash (P-02), registry wiring (S-04), scoring, database, sessions and UI.

The fifth value is a test-design refinement discovered during this investigation. It changes no
protocol value and no production code; it makes the P01 assertion meaningful rather than
tautological.

### 1.3 Why an external literal is the only real guard [VERIFIED]

`ProtocolValidator` checks `declaredHash == hash(protocol) || declaredHash == legacyHashFor(protocol)`
(`ProtocolValidator.kt:198-209`; `ProtocolHasher.kt:72-74`). For P02–P04 the declared hash is
recomputed from the same `protocolDraft` (`VisualSearchProtocol.kt:100`,
`SignalDetectionProtocol.kt:105`, `ChangeDetectionProtocol.kt:139`). A design edit therefore moves
the canonical text **and** the declared hash together, and the validator still passes. Only a
literal captured before the edit can detect the drift. For P01 the declared hash is a frozen
legacy constant, so the validator catches an edit to `CANONICAL` but not an edit to the fields;
the canonical digest (value 2 above) closes that gap.

---

## 2. Existing architecture evidence

### 2.1 Module and test dependencies [VERIFIED]

```
:core:protocol (pure Kotlin/JVM)
  api                :core:model
  testImplementation :experiments:stroop          ← one-way; stroop has no :core:protocol dep
  testImplementation junit

:experiments:stroop (pure JVM)
  api                :core:model
  implementation     :core:experiment, :core:measurement
  (no :core:protocol — it carries a legacy hash)

:experiments:visualsearch / signaldetection / changedetection (pure JVM)
  api                :core:model
  implementation     :core:experiment, :core:measurement, :core:protocol   ← back-edge target

:experiments:registry (pure JVM)
  api                :core:model, :core:experiment
  implementation     :core:protocol
  implementation     :experiments:{stroop, visualsearch, signaldetection, changedetection}
  testImplementation junit

:feature:results (Android UI)
  sees all four experiments, but is a consumer layer above the registry

:app (Android application)
  sees :experiments:stroop and :experiments:visualsearch in main, :experiments:changedetection
  only in androidTest, and never :experiments:signaldetection — it cannot host S-06 without new
  Gradle dependencies
```

Sources: `core/protocol/build.gradle.kts:14-19`, `experiments/stroop/build.gradle.kts:14-19`,
`experiments/visualsearch/build.gradle.kts:15-18`,
`experiments/signaldetection/build.gradle.kts:15-18`,
`experiments/changedetection/build.gradle.kts:15-18`,
`experiments/registry/build.gradle.kts:14-23`, `feature/results/build.gradle.kts:19-22`,
`app/build.gradle.kts:64-66, 98`.

### 2.2 Test ownership today [VERIFIED]

| Module | Existing tests | What they own |
|---|---|---|
| `:core:protocol` | `ProtocolHasherTest`, `ProtocolValidatorTest`, `SemanticVersionTest`, `TestProtocols` | Hasher algorithm, validator rules, semantic versions. `ProtocolValidatorTest` imports `StroopProtocol` (`:4, 18-20`) — the only real protocol visible there, and only because stroop does not depend on `:core:protocol`. |
| `:experiments:registry` | `ExperimentRegistryTest` | Registry construction, duplicate rejection, hash validation, P01 hash parity. It already imports `ProtocolHasher` and `StroopProtocol` (`:4-5`) and asserts `StroopProtocol.protocol.protocolHash == entry.protocol.protocolHash` (`:21`). |
| `:experiments:registry` | `P01RegistryParityTest` | P01 identity, generator and scoring parity between the registry and the Stroop module (`:29-35`). Its identity check compares the module's hash to the registry entry and to the legacy constant; it is a parity test, not an external golden — the constant is production code, so it cannot detect a P01 field drift. |
| `:experiments:registry` (planned) | `P05RegistryTest` (revision 5, new #10) | P05 registration, analysis id, geometry spec agreement, P01–P04 parity (S-03/S-04/S-05). |
| everywhere | — | **No test currently pins any P01–P04 hash to an external literal.** P02–P04 have no hash test at all; P01 is checked only against its own legacy constant. |

### 2.3 Why `:core:protocol` cannot own S-06 as written [VERIFIED + INTERPRETATION]

To compute P02–P04 hashes, the test must import three modules that already
`implementation`-depend on `:core:protocol`. Adding them as `testImplementation` to
`:core:protocol` would create test-scope back-edges (core's tests → experiments → core). Even if
Gradle's task graph tolerates that shape (test compilation is a leaf task), the direction is
inverted: the shared protocol module's tests would depend on every experiment, and a compile
failure in any experiment would block the core module's tests. The existing stroop test
dependency is **not** a precedent for this: stroop has no `:core:protocol` dependency, so that
edge is one-way.

The architectural rule is therefore: **S-06 belongs at the lowest layer that can see all four
protocol objects without an inverted edge.** That layer is `:experiments:registry`.
`:feature:results` also sees all four, but it is a UI consumer above the registry, not the owner
of protocol identity. `:app` cannot see all four even in its main source set (§2.1).

---

## 3. Available options

### Option A — keep S-06 in `:core:protocol`, add test dependencies

Add `testImplementation` on `:experiments:visualsearch`, `:signaldetection` and
`:changedetection` to `core/protocol/build.gradle.kts`, plus the test file.

- Inventory: **+2** (one modified Gradle file, one new test file) → 36.
- Dependency direction: inverted test-scope back-edges.
- Isolation: core's test compilation now depends on three experiment modules.
- Verdict: **rejected.** It buys nothing over the registry and relies on a dependency shape the
  project otherwise avoids. The one-way stroop edge is not a precedent.

### Option B — dedicated golden test in `:experiments:registry` [RECOMMENDED]

New `experiments/registry/src/test/kotlin/.../ProtocolGoldenHashTest.kt`, importing the four
protocol objects and `ProtocolHasher`.

- Inventory: **+1 new** → 35 (13 new + 22 modified).
- Dependency direction: registry → experiments is the existing, approved direction.
- Isolation: pure JVM module, no Android unit-test variant, no DB/clock/network.
- Ownership: the class name states its purpose; failures name the protocol.
- Gradle: none; `junit` and all four experiment modules are already dependencies.
- Verdict: **recommended.**

### Option C — fold S-06 into the planned `P05RegistryTest.kt` (new #10)

The same assertions live in the registry test file that revision 5 already plans for S-03/S-04.

- Inventory: **0** → 34 stays.
- Dependency direction and isolation: identical to Option B.
- Drawback: a P05-named file owns P01–P04 goldens; discoverability is slightly worse.
- Verdict: **valid zero-cost alternative**, and the absolute minimum. S-04 (P01–P04 unchanged)
  already lives there, so the scope is not foreign.

### Option D — add a method to the existing `ExperimentRegistryTest.kt`

- Inventory: **+1 modified** → 35 (12 new + 23 modified).
- Natural home for general registry invariants; no new class.
- Drawback: mixes the goldens with unrelated registry tests; same total as Option B.
- Verdict: **valid variant**, less discoverable than B.

### Option E — `:app` unit test

`:app` does **not** currently see all four protocols: `:experiments:stroop` and
`:experiments:visualsearch` are main dependencies, `:experiments:changedetection` is
`androidTestImplementation` only, and `:experiments:signaldetection` is absent
(`app/build.gradle.kts:64-66, 98`). A unit test would need new `testImplementation` edges for the
missing two, plus the test file.

- Inventory: **+2** (one modified Gradle file, one new test file) → 36.
- Dependency direction is otherwise fine (app → experiments), but these test edges do not exist.
- Drawback: the app is the composition root; protocol identity is not an app concern. The test
  would run under the Android unit-test variant rather than a pure JVM test task, and it would
  turn the currently `NO-SOURCE` `:app:testDebugUnitTest` gate into a P05-relevant gate.
- Verdict: **rejected.** Wrong layer, requires a Gradle change, slower task.

### Option F — new test-only module

- Inventory: +2 or more (settings, build file, test), plus a new module in the dependency gate.
- Verdict: **rejected.** Violates "no new architectural seams" and adds module overhead for one
  test file.

---

## 4. Comparison table

| Criterion | A: core:protocol + deps | **B: registry, dedicated** | C: registry, fold into #10 | D: existing registry test | E: app test |
|---|---|---|---|---|---|
| Owner layer | shared protocol module | aggregation/registry | aggregation/registry | aggregation/registry | application |
| Sees all four protocols without an inverted edge | **no** | yes | yes | yes | **no** (two missing) |
| Dependency change | +3 testImplementation edges | none | none | none | +2 testImplementation edges |
| Gradle file modified | yes | no | no | no | yes |
| Coupling / blast radius | core tests depend on all experiments | registry test only | registry test only | registry test only | app test only |
| Test isolation | pure JVM but inverted graph | pure JVM | pure JVM | pure JVM | Android unit-test variant |
| Discoverability | medium | **best** (named class) | medium (P05-named file) | medium | poor |
| Inventory delta | +2 (36) | **+1 (35)** | **0 (34)** | +1 (35) | +2 (36) |
| Protocol/hash compliance | test-only, but inverted deps | **test-only, clean** | test-only, clean | test-only, clean | test-only, clean |
| Verdict | rejected | **recommended** | valid minimum | valid variant | rejected |

---

## 5. Recommended ownership and location [RECOMMENDATION]

**Owner: `:experiments:registry` (test source set).**
**Location: `experiments/registry/src/test/kotlin/com/observer/experiments/registry/ProtocolGoldenHashTest.kt`.**
**New file, one class, four test methods (one per protocol).**

Why the registry:

1. **It is the lowest module that can see all four protocols without an inverted edge.** The
   registry already depends on `:core:protocol` and all four experiment modules
   (`experiments/registry/build.gradle.kts:17-21`). No new edge, no cycle.
2. **It already owns the same invariant.** `ExperimentRegistryTest` imports `ProtocolHasher` and
   `StroopProtocol` and asserts hash parity (`:4-5, 21`); `P01RegistryParityTest` already owns
   P01 identity/generator/scoring parity (`:29-35`); the planned `P05RegistryTest` owns S-04
   (P01–P04 unchanged). S-06 is the external-literal counterpart of that parity work: parity
   proves the registry and the module agree, the golden proves the module still equals the
   baseline.
3. **It runs in an already-required gate.** `:experiments:registry:test` is acceptance criterion
   2 (plan `:561`); no new gate, no Android variant, no Robolectric, no `NO-SOURCE` change.
4. **It is not a UI module.** `:feature:results` also sees all four, but it is a consumer above the
   registry; `:app` cannot see all four without new dependencies (§2.1). Neither owns protocol
   identity.

Test design (assertions only; the file is not part of this proposal):

```
class ProtocolGoldenHashTest

  p01IdentityIsPinned()
    assertEquals(GOLDEN_P01_LEGACY, StroopProtocol.protocol.protocolHash.value)
    assertEquals(GOLDEN_P01_CANONICAL, ProtocolHasher.hash(StroopProtocol.protocol))
    assertTrue(ProtocolHasher.matchesDeclaredHash(StroopProtocol.protocol))

  p02IdentityIsPinned()
    assertEquals(GOLDEN_P02, VisualSearchProtocol.protocol.protocolHash.value)
    assertEquals(GOLDEN_P02, ProtocolHasher.hash(VisualSearchProtocol.protocol))

  p03IdentityIsPinned()
    assertEquals(GOLDEN_P03, SignalDetectionProtocol.protocol.protocolHash.value)
    assertEquals(GOLDEN_P03, ProtocolHasher.hash(SignalDetectionProtocol.protocol))

  p04IdentityIsPinned()
    assertEquals(GOLDEN_P04, ChangeDetectionProtocol.protocol.protocolHash.value)
    assertEquals(GOLDEN_P04, ProtocolHasher.hash(ChangeDetectionProtocol.protocol))
```

The five golden literals are captured by U0, not by this document. A KDoc on the class must say:
**"Do not update these constants to make the test pass. A change here means a P01–P04 protocol
identity changed; that requires a protocol version bump, a hash update, a migration note and
explicit approval"** (decision-register rule 6, `docs/P05_DECISION_REGISTER.md:56-57`).

Why not the 0-cost fold (Option C): it is the minimum inventory answer, but the failure would
surface in a file named for P05. The dedicated class makes the ownership explicit and the failure
obvious, for one path. If the inventory must stay at 34, Option C is approved-ready: the same
assertions move into `P05RegistryTest.kt`, and B-1 closes without any new path.

---

## 6. Exact affected-file inventory delta

Relative to plan revision 5 (12 new + 22 modified = 34):

| Option | File | Status | New | Modified | Total |
|---|---|---|---:|---:|---:|
| **B (recommended)** | `experiments/registry/src/test/kotlin/com/observer/experiments/registry/ProtocolGoldenHashTest.kt` | new | +1 | 0 | **35** |
| C | S-06 assertions inside planned `P05RegistryTest.kt` (new #10) | already counted | 0 | 0 | **34** |
| D | `experiments/registry/src/test/kotlin/.../ExperimentRegistryTest.kt` | modified | 0 | +1 | **35** |
| A | `core/protocol/build.gradle.kts` + new test file | modified + new | +1 | +1 | **36** |
| E | `app/build.gradle.kts` + `app/src/test/kotlin/.../ProtocolGoldenHashTest.kt` | modified + new | +1 | +1 | **36** |

The recommended total is **35 = 13 new + 22 modified**. No Gradle path, no production source
file, no schema change. B-1 is the only delta; D-1's 34 remains the base.

---

## 7. Test implications

| Item | Effect |
|---|---|
| S-06 module | changes from `core:protocol` to `experiments:registry` (plan `:509`) |
| S-06 test ID count | unchanged; the plan's 58 IDs stay 58 |
| Executed test count | +4 JUnit methods in the registry module (one per protocol); acceptance criterion 10 reports the actual count, not an inferred one |
| Test task | `:experiments:registry:test` — already acceptance criterion 2 (plan `:561`) |
| Runtime | pure JVM, four protocol constructions plus five SHA-256 computations; no Android, clock, DB, network or file I/O |
| Failure diagnostics | one method per protocol, so a drift names the protocol immediately |
| U0 | unchanged timing; it must capture **five** values (four declared hashes + P01 canonical digest) at the baseline commit, before any edit |
| U0 file timing | U0 stays measurement-only; the test file is created in U5 with the captured literals, so U0's "`git status` unchanged" verification remains true |
| P05 | unaffected; P-02 already pins P05's own hash |
| CI filtering | no special filter; the test is part of the module's normal test task |

---

## 8. Protocol and hashing compliance [VERIFIED]

| Requirement | Effect of the recommendation |
|---|---|
| D19 Option C: no `ScoringPolicy`/`ProtocolHasher` change | none — the test only reads both |
| Protocol §14.8: P01–P04 versions, hashes, scoring and UI paths unchanged | the test adds evidence; it changes nothing |
| Protocol §14.1: P05 uses `ProtocolHasher.hash`; P01–P04 identities unaffected | unchanged; S-06 proves the P01–P04 side |
| No new production dependency | none — the registry already depends on all five modules |
| No schema migration, no payload change, no version bump | none |
| `ProtocolValidator` behaviour | unchanged; the test supplements it where it cannot see drift (§1.3) |
| Golden update discipline | enforced by the class KDoc and register rule 6, not by code |
| P05 hash registration | unchanged; P-02 still owns it |

No approved protocol, scoring, hash or decision requirement is re-opened.

---

## 9. Remaining risks

| ID | Risk | Mitigation |
|---|---|---|
| B1-R1 | U0 is run after an edit, so the goldens record a drifted identity. | U0 runs first at the baseline commit; record values and `git status`; the test is written later with the recorded values. |
| B1-R2 | P01's declared legacy hash is mistaken for a canonical hash. | Pin both values (§1.2); KDoc explains that the canonical digest is a field-drift tripwire, not the stored identity. |
| B1-R3 | A reviewer "fixes" a failing golden by editing the literal. | Class KDoc + register rule 6: a change requires a version bump, hash update, migration note and approval. |
| B1-R4 | The registry test now imports four experiment modules; a compile failure in one blocks the test. | The registry's main source already has the same dependency; no new coupling or task. |
| B1-R5 | The plan still says 34 until a revision records B-1. | §10 lists the exact post-approval delta; the plan is intentionally unchanged in this task. |
| B1-R6 | Option C (fold, 0 paths) is chosen later and the class name disappears. | If chosen, keep the `p01ToP04...` method name and the KDoc; the ownership is still registry. |
| B1-R7 | Future experiments are assumed covered. | S-06 is scoped to P01–P04; each new protocol needs its own hash test (P-02 covers P05). |
| B1-R8 | A shared-model change alters P01's canonical digest but not its legacy declared hash. | The canonical digest assertion (value 2) catches it; without it, P01 drift would be invisible. |

---

## 10. Post-approval plan delta (not applied)

If Option B is approved, revision 5 of the plan needs one narrow documentation revision:

| Plan section | Change |
|---|---|
| §2.1 | add new #13: `experiments/registry/src/test/kotlin/com/observer/experiments/registry/ProtocolGoldenHashTest.kt` — P01–P04 golden hashes (four declared + P01 canonical digest) |
| §2 inventory | 13 new + 22 modified = **35** |
| §3 U0 | state that U0 is measurement-only, captures five values, and creates no file |
| §3 U5 | add "P01–P04 golden test" to the registry unit; verification `:experiments:registry:test` already covers it |
| §10.2 S-06 | module `experiments:registry`; test text unchanged; file named in §2.1 #13 |
| §11 criterion 19 | 35 paths; criterion 2 already runs the task; criterion 9 unchanged |
| §13.11 | B-1 resolved; remove it from the "tracked" note; U-08 contingency remains |
| §18 | re-run the checker; update the measured path total and any counts that move |

If Option C is approved instead: no new file, no inventory change; update §10.2 S-06's module and
file reference, §3 U0 wording, and §13.11. No other plan change.

No plan edit is made now. The report is the approval artifact; the plan changes only after the
user approves one option.

---

## 11. Verification

- `git status` before this report: the two untracked revision-5 documents only.
- This task creates **one** new documentation file (this report). It does not modify Kotlin,
  Gradle, test, resource or implementation-plan files.
- No U0 execution; no protocol hashing was run for this report (the goldens are deliberately
  absent).
- Phase C remains unauthorized.

---

## 12. Status

**[DECISION REQUIRED]** B-1 ownership: Option B (registry, dedicated file, +1 → 35) is
recommended. Option C (registry, fold into the planned P05RegistryTest, 0 → 34) is the
zero-cost alternative. Option A (+2, core:protocol) and Option E (app) are rejected.

**AWAITING USER APPROVAL — PHASE C NOT AUTHORIZED.**

---

## 13. APPROVAL RECORD (revision 2)

**Approved by the user on 2026-12-15: Option B.**

| Item | Approved decision |
|---|---|
| **B-1** | **Option B.** S-06 lives in `:experiments:registry` (test source set) as a dedicated `experiments/registry/src/test/kotlin/com/observer/experiments/registry/ProtocolGoldenHashTest.kt`. Four JUnit methods, one per protocol, five literals: P01 declared legacy hash, P01 canonical digest, P02, P03 and P04 declared (= canonical) hashes. |
| **Inventory** | +1 new path. **35 = 13 new + 22 modified**, no Gradle change. |
| **Test ID** | S-06 keeps its ID and scope; the plan's 58 test IDs are unchanged. |
| **U0 timing** | Unchanged: measurement-only, five values, before any edit, creates no file. |

**What the approval authorizes.** A documentation-only revision of the implementation plan
(revision 6) applying §10's delta, and the test-only S-06 file described in §5 and §7.

**What it does not authorize.** Any production Kotlin, any Gradle or protocol change, Phase C, or
any change to `ProtocolHasher`, `ScoringPolicy`, P01–P04 values, payload schema or database.

**Superseded statements in §1–§12** (historical, kept for the analysis trail):

| Section | Revision-1 claim | Now |
|---|---|---|
| banner / §10 | "not applied"; "plan remains revision 5 (34 paths)" | applied in plan revision 6; 35 paths |
| §6 | recommended total 35, "D-1's 34 remains the base" | 35 is the operative total; D-1's 34 is history |
| §7 | "S-06 module changes from `core:protocol` to `experiments:registry` (plan `:509`)" | done in revision 6 §10.2 |
| §9 B1-R5 | "the plan still says 34 until a revision records B-1" | resolved by revision 6; risk closed |
| §11 | "this task creates one documentation file" | that statement described the proposal task, not this approval |
| §12 | `[DECISION REQUIRED]` / `AWAITING USER APPROVAL` | resolved by this section |

Options C, D, A, E and F remain rejected or declined exactly as analysed; approving B does not
authorise any of them later without a new decision.

**Status: B-1 RESOLVED — OPTION B. PHASE C NOT AUTHORIZED.**
