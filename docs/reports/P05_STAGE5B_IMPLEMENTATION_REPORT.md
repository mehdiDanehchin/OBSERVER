# P05 Stage 5B — Implementation report

Status: **U1–U8 complete and green; U9 (documentation and full gate) delivered.** U0 and S-06 were
delivered before Phase C. Production changes outside the new `:experiments:capture` module and
the additive `:core:model` types are the U4 engine branch, the U5 registry entry/field, the U6
ViewModel state plus the P05 runner screens and strings, the U7 app/home entry, and the U8
results branch and rendering. Device verification was executed on an API 36 emulator; the
evidence is in §10.

Plan authority: `docs/reports/P05_STAGE5B_IMPLEMENTATION_PLAN.md` revision 6 (§3 U0 and U5, §10.2
S-06, §10.6, §13.12). Ownership authority:
`docs/reports/P05_B1_GOLDEN_HASH_OWNERSHIP_DECISION.md` §13 (B-1, Option B).

---

## 1. Baseline and provenance

| Item | Value |
|---|---|
| Baseline / HEAD commit | `be75b159b1e32f0fcd3a4f32e5d8a98f295a1ff6` (`master`, `docs(p05): finalize stage 5a design decisions`) |
| HEAD at measurement | `be75b159b1e32f0fcd3a4f32e5d8a98f295a1ff6` — HEAD equals the approved baseline |
| Working tree before U0 | three untracked documentation files only (the plan, the D-1 record, the B-1 record); `git diff` empty; nothing staged |
| Source/protocol/Gradle drift since baseline | none — `git diff be75b15 -- '*.kt' '*.kts' '*.xml'` returned empty |
| Gradle | 9.4.1 |
| Kotlin | 2.3.0 |
| Launcher JVM | 17.0.12 (Oracle, 17.0.12+8-LTS-286) |
| Measurement task | `:experiments:registry:test --tests "*ProtocolGoldenHashMeasurement*"` |
| Result XML | `experiments/registry/build/test-results/test/TEST-com.observer.experiments.registry.ProtocolGoldenHashMeasurement.xml` |
| XML timestamp | 2026-12-14T21:50:35.360Z (host name withheld) |

The working tree was clean of source changes, so the values below are the *original* P01–P04
identities, not values taken after an edit. U0 was not skipped or reconstructed from memory.

## 2. U0 procedure, exactly as executed

1. Confirm `git rev-parse HEAD` equals the plan's baseline and that `git diff` over `*.kt`,
   `*.kts` and `*.xml` is empty. — done, §1.
2. Add one throwaway JUnit class, `ProtocolGoldenHashMeasurement`, to the
   `:experiments:registry` test source set. It asserts nothing: it constructs the four shipped
   protocols and prints `protocolHash.value`, `ProtocolHasher.hash(protocol)` and
   `ProtocolHasher.matchesDeclaredHash(protocol)` for each, plus
   `ProtocolHasher.LEGACY_P01_V1_HASH`.
3. Run that class alone. Read the captured stdout from the JUnit XML.
4. Delete the throwaway class.
5. Re-run `git status` and `git diff` to prove the measurement left no tracked change. — clean,
   only the three untracked docs remain; HEAD unchanged.

The harness was deleted, so no file records the values except this report and the constants in
`ProtocolGoldenHashTest.kt`. U0 produced **no persistent file** — exactly what its verification
requires.

## 3. The five captured values

| # | Identity | Expression | Value |
|---|---|---|---|
| 1 | P01 declared (stored) hash | `StroopProtocol.protocol.protocolHash.value` | `48345873fc1ef99fff3a342a00246a55d9c3b637839ebfdf2d8c340e8c3595f7` |
| 2 | P01 canonical digest | `ProtocolHasher.hash(StroopProtocol.protocol)` | `99b5d5abb6c97a14bb1d64a38c15944738e3e0c31bbcc8d6e6b5a25841ba126c` |
| 3 | P02 declared (= canonical) | `VisualSearchProtocol.protocol.protocolHash.value` | `f982623746c17ad7f08d8aafdbddd58b81dc26e7baad6252b5a59799f1617fbd` |
| 4 | P03 declared (= canonical) | `SignalDetectionProtocol.protocol.protocolHash.value` | `5ac646fd76918b7e605a0662c51a89303d48a022ba894ec466b868ca9725ff9e` |
| 5 | P04 declared (= canonical) | `ChangeDetectionProtocol.protocol.protocolHash.value` | `76de90a4773165a8322964c6a3377db26fe351d42f7d46f772059e0612bca2d4` |

Provenance checks, all measured in the same run:

- all five are 64 lowercase hex characters and all five are distinct;
- `p01.declared` equals `ProtocolHasher.LEGACY_P01_V1_HASH`, and an independent `sha256` of
  `StroopProtocol`'s private canonical string
  (`P01|1.0.0|4colors|practice=12|readiness=8|main=120|per-condition=60|max-run=3`) reproduces
  `48345873…95f7` — the declared value is the frozen legacy constant, as documented;
- `p01.canonical` (`99b5d5ab…126c`) differs from `p01.declared`, so the two P01 assertions are
  genuinely independent and the canonical digest is not a restatement of the stored identity;
- for P02, P03 and P04, declared equals canonical (`declaredEqualsCanonical=true` for each);
- `matchesDeclaredHash` is `true` for all four protocols.

No value was normalised, rounded, re-hashed or adjusted by hand. They are pasted verbatim into
`ProtocolGoldenHashTest.kt`.

## 4. U0 side effects

| Question | Answer |
|---|---|
| Created a file? | No persistent file. One throwaway test class existed between steps 2 and 4 and was deleted in step 4. |
| Modified a tracked file? | No. `git diff` empty for `*.kt`, `*.kts`, `*.xml`; `git status` shows only the three untracked documents. |
| Modified protocol definitions or Gradle configuration? | No. |
| Build outputs written? | Yes, under `experiments/registry/build/` (gitignored): compiled test class and the JUnit XML. |
| Changed HEAD? | No. `be75b159…5a1ff6` before and after. |

## 5. S-06 delivery

| Item | Value |
|---|---|
| File | `experiments/registry/src/test/kotlin/com/observer/experiments/registry/ProtocolGoldenHashTest.kt` (plan §2.1 #13) |
| Module | `:experiments:registry` — B-1 Option B |
| Methods | 4, one per protocol: `p01IdentityIsPinned`, `p02IdentityIsPinned`, `p03IdentityIsPinned`, `p04IdentityIsPinned` |
| Literals | 5: `GOLDEN_P01_LEGACY`, `GOLDEN_P01_CANONICAL`, `GOLDEN_P02`, `GOLDEN_P03`, `GOLDEN_P04` |
| Assertions | P01: declared legacy hash, canonical digest, and `matchesDeclaredHash` (three separate assertions). P02–P04: declared hash and `ProtocolHasher.hash(...)` (two each). |
| Gradle change | none — `junit` and the four experiment modules are existing dependencies |
| Production dependency | none — the test reads `protocolHash`, `ProtocolHasher.hash` and `matchesDeclaredHash` only |
| KDoc | states that the constants must not be updated to make the test pass; a change means a P01–P04 identity changed and requires a protocol version bump, a hash update, a migration note and explicit approval (register rule 6) |
| Result | `:experiments:registry:test` — `ProtocolGoldenHashTest` 4 tests, 0 failures, 0 errors |

## 6. Drift-detection evidence (two reverted probes)

A guard that has never failed is unproven. Two controlled mutations were applied, observed, and
reverted; both files were restored to their exact pre-probe content (md5 re-checked, `git diff`
empty afterwards).

| Probe | Mutation | Expected and observed |
|---|---|---|
| P01 field drift | `StroopProtocol`: `mainTrialCount = MAIN_TRIALS` → `MAIN_TRIALS + 10` | `p01IdentityIsPinned` failed on the **canonical digest** assertion (`expected 99b5d5ab…` / `actual 5493a306…`); the declared-legacy assertion and `matchesDeclaredHash` still passed. This is the documented blind spot: the frozen declared hash does not move, so only the canonical digest catches a P01 field edit. |
| P02 parameter drift | `VisualSearchProtocol`: `SET_SIZES = listOf(6, 12, 18)` → `listOf(4, 8, 12)` | `p02IdentityIsPinned` failed (`expected f9826237…` / `actual 7e2ba5d1…`). The declared hash moved together with the canonical hash, so `ProtocolValidator` would still have passed — only the external literal caught it. |

Both probes were restored with `cp` from a byte copy taken before the mutation; the post-restore
md5 matched the pre-probe md5 (`4e1a7948…` for `StroopProtocol.kt`, `9b290c4d…` for
`VisualSearchProtocol.kt`) and `git diff` was empty. The full registry test task passed again
after restoration.

## 7. Test results at this point

| Task | Result |
|---|---|
| `:experiments:registry:test` | pass — 16 tests total (`ExperimentRegistryTest` 7, `P01RegistryParityTest` 5, `ProtocolGoldenHashTest` 4), 0 failures, 0 errors |
| `./gradlew test --rerun-tasks` | pass — **135 tests, 0 failures, 0 errors** across 21 test classes |

Baseline note: the plan's §11 criterion 10 recorded 127 tests at plan time. Measured at the same
commit, the tree has **131** tests before S-06 and **135** after it. The four-test difference is
exactly `:core:timing:testDebugUnitTest` (`FrameDropCalculatorTest`), an Android unit-test variant
that a JVM-only run omits. Revision 6 §11 criterion 10 records the measured figures; the
requirement ("count reported not inferred") is unchanged.

## 8. Phase C ledger

### U1 — `:core:model` types and the geometry boundary — COMPLETE

| Item | Detail |
|---|---|
| Files | `core/model/.../Model.kt` (mod #2): `CaptureShape`, `CaptureRole`, `CaptureItem`, `CaptureLayout` (v1 encode/decode/validate), `Stimulus.capture` as the last field with a `null` default, `ItemGeometrySpec`, `ItemGeometry.radiusDp`. `settings.gradle.kts` (mod #1): `include(":experiments:capture")`. `experiments/capture/build.gradle.kts` (new #1). |
| Tests | `experiments/capture/src/test/.../CapturePayloadTest.kt` (new #7): P-14 round trip, P-15 malformed rejection (14 cases), P-16 all-base trial, validation reason codes, encode stability. **5 tests, 0 failures.** |
| Architectural checks | One clamp (`ItemGeometry.radiusDp`); no P05 geometry key constant in `:core:model`; `Stimulus.capture` last with `null` default; payload is self-describing and carries the `v1` prefix. |
| Sequencing note | The capture module's build file and settings include land in U1 because the plan names "payload tests" as U1's verification and those tests need a module to live in. No architecture changed; rows #1/#7 of the inventory moved one unit earlier. |

### U2 — `CaptureProtocol`, `CapturePrng`, `CaptureTrialGenerator` — COMPLETE

| Item | Detail |
|---|---|
| Files | `experiments/capture/src/main/.../CaptureProtocol.kt` (new #2: identity, `NO_UPPER_RT_CUTOFF`, four cell codes, 16 design parameters + 13 threshold keys + `prngAlgorithm`, `Timing`, all accessors, `itemGeometry(protocol)`, `slotCenterFractions`, `CapturePrng`), `CaptureTrialGenerator.kt` (new #3). |
| Tests | `CaptureProtocolTest.kt` (new #5): P-01, P-02, P-30 (13 thresholds with values/types, geometry derivation incl. the mutated-protocol case), P-34 (raw stream and `nextIntBounded` vs `kotlin.random.Random`, six seeds + bounds 1/2/3/4/7/24/1000), P-35 (pinned 140-trial digest `b43e99f1…bccce` at seed 2026), P-37 (radius at 300/374/375/376/700/749/750/751/800 dp, 1e-9; spec invariants). `CaptureGeneratorTest.kt` (new #6): P-03 … P-13. **22 tests, 0 failures.** |
| Verification | `:experiments:capture:test` — 27 tests, 0 failures, 0 errors. |
| Contract notes | The PRNG reproduces the Kotlin 2.3.0 xorwow stream (verified, not assumed). Generation is deterministic from one stream; impossible designs throw instead of relaxing a constraint. The payload quantises coordinates to four decimals, so P-14 compares positions with a 1e-3 tolerance and everything else exactly — the round trip is structural, not bit-identical, and that is a property of v1, not a weakened assertion. |
| PRNG compatibility statement (§16.6) | **Claimed:** `capture-xorwow-v1` reproduces the Kotlin 2.3.0 `Random(seed)` stream for the tested seeds, established by P-34 against pinned reference vectors plus the live cross-check. **Not claimed:** identity with any other Kotlin version — the algorithm is pinned in-module, so P05's stream is whatever this contract says it is. **A post-upgrade mismatch in the live cross-check means the stdlib reference moved, not P05:** record the new reference and keep the in-module stream; never adopt the stdlib's new sequence. A mismatch against the pinned vectors means the in-module generator is wrong. Toolchain: Kotlin 2.3.0, Gradle 9.4.1, JVM 17.0.12. P-34 pins 16 raw outputs per seed and the `nextIntBounded` sequences; P-35 pins the 140-trial digest. |

### U3 — `CaptureAnalysis` — COMPLETE

| Item | Detail |
|---|---|
| Files | `experiments/capture/src/main/.../CaptureAnalysis.kt` (new #4): `CellSummary`, `DifferenceEstimate`, `ExclusionCounts`, `DataQualityFlags`, `CaptureMetrics`, `CaptureAnalysis.analyze`, private median/MAD/proportion bootstraps, `BootstrapQuantile`. |
| Tests | `CaptureAnalysisTest.kt` (new #8) and `CaptureGoldenTest.kt` (new #9): P-17 … P-29, P-31 … P-33, P-36, P-38, P-39, P-21. **32 tests, 0 failures.** |
| Verification | `:experiments:capture:test --rerun-tasks` — 59 tests (5 payload + 10 protocol + 12 generator + 25 analysis + 7 golden), 0 failures. Full suite 194 tests, 0 failures, 26 classes. S-06 still 4/4. |
| Cascade | Each main trial classified once: inconsistent → missing → invalid → incorrect → tooFast → validRt. The six counts are asserted to sum to the presented main trials, and accuracy eligibility is `presented − inconsistent`. Precedence is tested both ways (incorrect+tooFast → incorrect; invalid+incorrect → invalid). |
| Gates | `minimumValidPerCell` (RT), `minimumCorrectTrialsPerCondition` (accuracy, per cell), `cellMedianMinimum` (median/MAD), and the 10-trial Wilson minimum. A gate failure yields `null`, never zero. |
| Bootstrap | Three intervals, each with its own `CapturePrng` and its own hashed seed (50505 / 50506 / 50507), independent resampling, `bootstrapResamples` and `confidenceLevel` from `ScoringPolicy`. Direction is fixed by argument order in `bootstrapDifferenceOfMedians` / `bootstrapDifferenceOfProportions`; the shared `bootstrapMedianDifferenceCi` is not called. A resample with `MAD == 0.0` omits the variability interval and records `zero-mad-resample`. |
| Quantile | `BootstrapQuantile` computes `ceil(R·num/den) − 1` in integer arithmetic with exact tails (1/20 · 19/20, 1/40 · 39/40, 1/200 · 199/200), clamps to `[0, R−1]`, and rejects unsupported levels. The P-36 table (0.90/0.95/0.99 × R = 40/997/1000) and the 24-vs-25 guard pass. |
| Flags | All 15 implemented. A flag whose denominator is absent is `null` ("not evaluated"), not `false` (P-32); `raisedCount` counts only `true` and `notEvaluatedCount` counts `null`. |
| Interpretation recorded | Protocol §9.2 defines `missingPayload` / `inconsistentPayload` as "one or more" with a 5% *prominent-warning* threshold; plan §14.1 says the flag "fires when > 0.05". Implemented as: counts always reported (protocol), warning boolean at >5% (plan). No numeric rule was invented; the reading is stated here so it can be overridden before the results copy lands in U8. |
| Anti-claims | No d′, c, K, composite, percentile or p-value field exists (reflection over `CaptureMetrics`); `CaptureAnalysis.kt` contains no `reactionTimeMaxMs`/`tooSlow` path and is scanned as source (P-26/P-33); `NO_UPPER_RT_CUTOFF` is still `Double.MAX_VALUE` in `ScoringPolicy.reactionTimeMaxMs`. |

### U4 — engine payload chain — COMPLETE

| Item | Detail |
|---|---|
| Files | `core/experiment/.../ExperimentEngine.kt` (mod #3): one added Elvis branch in `submit`, `?: trial.stimulus.capture?.encode()`, inserted after `changeDetection` and before the `""` fallback — exactly plan §2.2 #3 and protocol §14.3. `core/experiment/.../ExperimentEngineTest.kt` (mod #4): S-01 and S-02. `experiments/capture/src/test/.../CaptureAnalysisTest.kt` (new #8, created at U3): S-07 added; no new path and no Gradle change. |
| Production change | `stimulusPayload = search?.encode() ?: changeDetection?.encode() ?: capture?.encode() ?: ""`. One expression; no new type, interface, seam, parameter, dependency or database change. `:core:experiment` still sees only `:core:model`; the capture payload type is a model type, so no P05 module edge enters the shared module. |
| S-01 | `ExperimentEngineTest.S-01` builds a valid nine-item `CaptureLayout` (diamond target, circle distractor, both present), submits it through a one-practice-trial protocol and asserts on the **stored** response (after `confirmAdvance`): non-empty, byte-identical to `layout.encode()`, decodable, `validate() == null`, with set size, flags, three colours, nine items, target shape and distractor shape preserved, and every position/shape/role round-tripped (positions at the v1 1e-3 quantisation tolerance). The shared module cannot see `:experiments:capture`, so the test uses the real payload type with a synthetic protocol; the real `CaptureProtocol` path is covered end-to-end by S-07. |
| S-02 | `ExperimentEngineTest.S-02` submits a stimulus with no layout of any kind and asserts the stored payload is `""` and does not decode. This is the regression that the new branch must not turn an unverifiable trial into a fabricated one. |
| S-07 | `CaptureAnalysisTest.S-07` generates the real 140-trial P05 list (`CaptureTrialGenerator`, seed 2026), plays it through the real `CaptureProtocol` and `ExperimentEngine` with explicit timestamps, answers every trial correctly, and gives every main trial an RT of exactly 3,600,000 ms. It asserts on `engine.responses`: 140 stored responses, 120 main, every main RT still 3,600,000 ms with unchanged `presentedAtNanos`/`respondedAtNanos`, every main payload decoding, validating and agreeing with the recorded condition. It then analyses the same stored responses: `validRt = 120`, `tooFast/invalid/incorrect/missingPayload/inconsistentPayload = 0`, `overallMedianRtMs = 3,600,000.0`, and 30 valid RTs with median 3,600,000.0 in each of the four cells (`R_c`). `incompleteSession` and `highRtExclusion` are false. |
| Payload lifecycle | `CaptureTrialGenerator` → `Stimulus.capture: CaptureLayout` → `ExperimentEngine.submit` encodes once into the immutable `TrialResponse.stimulusPayload` → `confirmAdvance` moves the same object into `storedResponses` → `RunnerViewModel.persist` → `RoomSessionRepository.TrialResponse.toEntity()` copies the string verbatim into `stimulus_payload` (free-form TEXT, unchanged) → `CaptureAnalysis.analyze` decodes the stored string. No step re-encodes, rebuilds, normalises or reconstructs the payload; the only formatting is `CaptureLayout.encode()` itself, performed once at submit. |
| S-07 placement | Plan §10.2 declares S-07's modules as `core:experiment` **+** `:experiments:capture`, but §3 U4 lists only `:core:experiment:test`. The test lives in `:experiments:capture` because `CaptureAnalysis` is there and `:core:experiment` has no test dependency on the capture module; adding one would create an unauthorised Gradle edge and a 36th inventory path. Both modules' test tasks were run, and the S-07 result is reported from `:experiments:capture:test`. |
| Mutation probe | Removing the added branch (temporary, reverted) failed `S-01` in `:core:experiment:test` (`11 tests completed, 1 failed`) and `S-07` in `:experiments:capture:test` (`60 tests completed, 1 failed`). The file was restored from a byte copy; md5 `daa6b3e6dab87a518f30f2541b712969` before and after, `git diff` shows only the one added line. |
| Test results | `:core:experiment:test --rerun-tasks` — 11 tests, 0 failures, 0 errors (9 before U4). `:experiments:capture:test --rerun-tasks` — 60 tests, 0 failures (59 before U4). `:experiments:registry:test --rerun-tasks` — 16 tests, 0 failures, including `ProtocolGoldenHashTest` 4/4. Full `./gradlew test --rerun-tasks` — **197 tests, 0 failures, 0 errors, 0 skipped, 26 classes**. |

### U5 — P05 registration and the B3 registry hand-off — COMPLETE

| Item | Detail |
|---|---|
| Files | `experiments/registry/build.gradle.kts` (mod #5): `implementation(project(":experiments:capture"))`. `experiments/registry/.../ExperimentRegistry.kt` (mod #21): `RegisteredExperiment` gains `itemGeometry: ItemGeometrySpec? = null` as its last field plus the class and field KDoc; no other registry logic changed. `experiments/registry/.../ObserverExperiments.kt` (mod #6): `CAPTURE_ANALYSIS = "P05.capture.v1"`, one hoisted `captureProtocol`, a P05 entry with `itemGeometry = CaptureProtocol.itemGeometry(captureProtocol)`. `experiments/registry/src/test/.../P05RegistryTest.kt` (new #10): S-03, S-04, S-05. |
| S-03 | Asserts P05 is registered at `1.0.0` with analysis id `"P05.capture.v1"` (literal and constant), that the entry's protocol is `CaptureProtocol.protocol`, that `entry.itemGeometry == CaptureProtocol.itemGeometry(entry.protocol)` and equals `ItemGeometrySpec(3.2, 12.0, 24.0)`, and that each of the three spec fields equals the corresponding value parsed from **this entry's** `DesignSpec.parameters` — so the geometry is derived, not a registry literal. It also asserts every P01–P04 entry's `itemGeometry` is `null`. |
| S-04 | Asserts P01–P04 still resolve to their module protocol objects with equal hashes and the unchanged literal analysis ids (`P01.stroop.v1`, `P02.visualsearch.v1`, `P03.signaldetection.v1`, `P04.changedetection.v1`), and that the registry publishes exactly P01–P05 in registration order. P04 is protocol `1.1.0`, so the lookup is by id; S-06 remains the external hash pin. |
| S-05 | Builds a duplicate `P05@1.0.0`, asserts exactly one `RegistryIssue.DuplicateVersion` naming `P05` / `1.0.0`, and that `ExperimentRegistry.of(entry, entry)` throws `ExperimentRegistryException`. |
| Propagation (U5 leg) | `DesignSpec.parameters` (`itemRadiusPercent=3.2`, `itemRadiusMinDp=12`, `itemRadiusMaxDp=24`) → `CaptureProtocol.requireParameterDouble` → `ItemGeometrySpec(3.2, 12.0, 24.0)` → `RegisteredExperiment.itemGeometry`. The registry authors no value and parses no key; the entry and the spec are built from the same hoisted `captureProtocol` instance, so they cannot disagree. U5 stops here: `RunnerViewModel`/`RunnerUiState` are U6 and `MainActivity` is U7. |
| Boundary checks | `:core:model` contains no P05 geometry key (grep for `itemRadius` / `0.032` in `core/model/src/main`: none); registry main contains no `3.2` or `ItemGeometrySpec(` literal; no `resolveItemRadiusDp` anywhere; `ItemGeometry.radiusDp` remains the only clamp (U1); P01–P04 entries carry `null`; existing 3-argument `RegisteredExperiment(...)` call sites compile unchanged through the default parameter. |
| Mutation probe | Replacing the derived spec with the literal `ItemGeometrySpec(3.0, 12.0, 24.0)` failed **only** S-03 (`19 tests completed, 1 failed`); the file was restored from a byte copy, md5 `a89e97654b0ee6f56a805f04755c2ba7` before and after. |
| Test results | `:experiments:registry:test --rerun-tasks` — 19 tests (ExperimentRegistryTest 7, P01RegistryParityTest 5, P05RegistryTest 3, ProtocolGoldenHashTest 4), 0 failures, 0 errors, 0 skipped. Full `./gradlew test --rerun-tasks` — **200 tests, 27 classes, 0 failures, 0 errors, 0 skipped**. |

### U6 — runner state, capture screens and strings — COMPLETE

| Item | Detail |
|---|---|
| Files | `feature/runner/.../RunnerViewModel.kt` (mod #22): `RunnerUiState.itemGeometry: ItemGeometrySpec? = null` as its last field; a trailing `private val itemGeometry: ItemGeometrySpec? = null` constructor parameter; both `RunnerUiState(...)` constructions (create-state and restore-state) pass it. `feature/runner/.../RunnerScreen.kt` (mod #7): `isCapture` branch, `CaptureInstructionsScreen`, `CaptureStimulusScreen`, `CaptureAnswerButton`. `feature/runner/src/main/res/values/strings.xml` and `values-en/strings.xml` (mods #8/#9): seven new capture strings in each. `feature/runner/src/test/.../RunnerViewModelGeometryTest.kt` (new #12): U-08, two JVM methods. No Gradle change: `junit` and `kotlinx-coroutines-test` were already declared. No other file changed. |
| U-08 | `U-08 runner state carries the geometry spec unchanged` constructs the VM with `ItemGeometrySpec(3.2, 12.0, 24.0)`, runs the init coroutine with `scheduler.runCurrent()`, asserts the state is INSTRUCTIONS and `assertSame` — the exact instance, not a reconstructed one — then calls `beginPractice()` (a `refresh()` → `copy()` update) and asserts the same instance survives. `U-08 runner state keeps null geometry null` constructs the VM with `null` and asserts `null` before and after the same transition. |
| Path | `RegisteredExperiment.itemGeometry` (U5) → the selected entry's caller (`MainActivity`, U7 #13) → `RunnerViewModel(itemGeometry = …)` → `RunnerUiState.itemGeometry` → every `copy()` update → `CaptureStimulusScreen`, which consumes the typed spec and calls `ItemGeometry.radiusDp(geometry, shorterSideDp)`. U6 proves the ViewModel leg with U-08 and consumes it in the screen. U7 closes the registry→ViewModel edge in `MainActivity`, and the device run in §10 exercises it end-to-end. |
| Null / compatibility | The constructor parameter and the state field both default to `null`, so `MainActivity`'s existing call site and every P01–P04 registration (S-03 asserts `null`) keep their previous behaviour. `fail()` builds an error state without geometry; that state has no experiment screen. |
| Boundary | `:feature:runner` imports only the `:core:model` types; no P05 key, no `:experiments:capture` dependency, no parser. `CaptureStimulusScreen` holds the only `ItemGeometry.radiusDp` call in the module; no clamp or radius formula is duplicated and no radius literal is used. Item colours and the dark card background come from the payload. The pre-existing P02 canvas radius `0.032f` is untouched. |
| Test scaffold note | §10.5 prescribes `Dispatchers.setMain(StandardTestDispatcher(…))` + `runCurrent()`. The `runTest` form deadlocks: `runTest` cleanup calls `advanceUntilIdleOr`, which spins the ViewModel's 5 s heartbeat delay forever (observed test worker runnable with 816 s CPU). The test therefore uses a `TestCoroutineScheduler` + `StandardTestDispatcher` + `scheduler.runCurrent()` without `runTest`. No production change, seam or dependency was added. |
| Mutation probe | Removing `itemGeometry = itemGeometry` from the create-state construction failed only the spec test (`2 tests completed, 1 failed`); restored from a byte copy, md5 `477764033be13d73433066e251de00d8` before and after. |
| Test results | `:feature:runner:testDebugUnitTest --rerun-tasks` — 2 tests, 0 failures, 0 errors, 0 skipped. `:feature:runner:assembleDebug` — BUILD SUCCESSFUL. `:feature:runner:lintDebug` — BUILD SUCCESSFUL, 0 errors; two advisory `ConfigurationScreenWidthHeight` warnings on the plan-mandated `LocalConfiguration` lines plus pre-existing warnings/hint. Full `./gradlew test --rerun-tasks` — **202 tests, 28 classes, 0 failures, 0 errors, 0 skipped**. |
| Screen & rendering | §2.2 #7: `RunnerScreen` routes P05 to the two new screens. `CaptureInstructionsScreen` states the diamond target, the ignorable red circle, the Present/Absent mapping, speed-and-accuracy, the 12/8/120 block counts, no feedback in any block, and the 6–10 minute duration. `CaptureStimulusScreen` shows badge/counter/pause, a neutral 500 ms fixation cross (`state.fixationMs`), then the nine-item array on the payload's dark background: circles and the diamond at the stored fractions, the diamond sharing the circle's bounding box, colours taken from `layout.baseColor` / `distractorColor` / `backgroundColor`, array visible until the response, no feedback. Presentation goes fixation → `withFrameNanos` → `onStimulusDrawn()` → `engine.present()`; answers use `down.uptimeMillis * 1_000_000` through `answerText`, Present leading and Absent trailing (mirrored automatically in RTL), buttons enabled only after the array appears, neutral surfaces, minimum 64 dp height, content descriptions on the container and both buttons. |
| Strings | Seven new keys in both locales — `runner_capture_title`, `_body`, `_rule`, `_prompt`, `_present`, `_absent`, `_stimulus_description`. FA uses the protocol's «هست»/«نیست» button labels; EN uses Present/Absent. Both files now hold 48 keys with identical name sets and no empty values; `:feature:runner:assembleDebug` compiles both resource sets. |
| Screen-test coverage | Revision 6 assigns no screen-test ID to U6; U-08 is the only U6 test. §10.4's U-01…U-07 are Compose/UI tests with no assigned unit and no Compose test dependency or configuration in `:feature:runner`; adding that infrastructure would change Gradle and the 35-path inventory, so none were added. Screen verification is `assembleDebug`, `lintDebug`, source checks and the full JVM regression; no device or instrumented UI test is claimed. |

### U7 — home entry, nav route and geometry pass-through — COMPLETE

| Item | Detail |
|---|---|
| Files | `feature/home/.../HomeScreen.kt` (mod #10): `onStartCapture: () -> Unit` parameter and a `QuietButton(stringResource(R.string.home_capture_start), onStartCapture)` under the P01–P04 entries. `feature/home/src/main/res/values/strings.xml`, `values-en/strings.xml` (mods #11/#12): `home_capture_start` in both locales. `app/.../MainActivity.kt` (mod #13): `onStartCapture = { navController.navigate("runner?experimentId=P05") }`, and the registry lookup hoisted out of the `initializer` block to a destination-level `val experiment = experiments.require(experimentId)` so the same entry supplies protocol, generator and geometry (`itemGeometry = experiment.itemGeometry`). |
| Geometry edge | This is the only registry→ViewModel production edge. `RegisteredExperiment.itemGeometry` (U5) is read here and passed as the trailing constructor argument to `RunnerViewModel` (U6), which puts it in `RunnerUiState`. No P05 import enters `:app`; the route is an experiment-id string, as for P01–P04. Hoisting the lookup changes no behaviour for the existing routes: the factory still resolves the same entry from the same immutable registry. |
| Verification | `:app:assembleDebug` — BUILD SUCCESSFUL. `:app:lintDebug` — 0 errors, 15 warnings (all pre-existing or advisory; see §10.4). `:app:testDebugUnitTest` — NO-SOURCE. The device run in §10 exercised home → instructions → 140 trials, so the entry and the pass-through are proven end-to-end, not only by compilation. |

### U8 — results branch, rendering and strings — COMPLETE

| Item | Detail |
|---|---|
| Files | `feature/results/build.gradle.kts` (mod #14): `implementation(project(":experiments:capture"))`. `ResultsViewModel.kt` (mod #15): `ResultsUiState.captureMetrics: CaptureMetrics? = null` and a `"P05"` branch that calls `CaptureAnalysis.analyze(loadedResponses, CaptureProtocol.protocol, loadedSession.protocolHash.value)` on the responses loaded from Room. `ResultsScreen.kt` (mod #16): the null-guard and main-trial count extended for `capture`, a P05 exclusion block, and six P05 sections — primary costs, secondary (target-absent) costs, marginals with per-marginal `n`, overall accuracy/median/MAD/present rate, the four cells, and the 15-flag list. `values/strings.xml`, `values-en/strings.xml` (mods #17/#18): 63 P05 keys each. |
| Null safety | Every P05 branch is gated on `capture != null`, so P01–P04 rendering is unchanged; within P05, a below-gate metric renders `results_insufficient` and a null flag is simply not listed (`== true` checks), matching the "absent, not false" rule. Cell labels come from `p05ConditionLabel`; the four cells are iterated from `CaptureProtocol.CONDITIONS`, so a missing cell cannot be silently invented. |
| Analysis input | The branch reads the **stored** responses (Room) and the **stored** session protocol hash. On the device run this produced six primary/secondary costs, marginals and 120 classified trials from 120 decoded payloads (§10), which is the end-to-end proof that the payload→Room→decode→score path works outside JVM fixtures. |
| Strings | 63 new keys in `values/` and `values-en/`; both results files now hold 154 keys with identical name sets and no empty values. `:app:lintDebug` reports 0 errors, so no missing-translation error was introduced. |
| Verification | `:feature:results:assembleDebug` — BUILD SUCCESSFUL; `:feature:results:testDebugUnitTest` — NO-SOURCE (no test source set in the module, unchanged); `:app:assembleDebug` and `:app:lintDebug` — pass. Rendering verified on the emulator (§10.3). |

### Remaining units

None. U1–U9 are complete; the gate results are in §10.

## 9. Scope actually changed

- U1–U9 are delivered. The production surface is exactly the 35-path inventory of plan §2:
  13 new files (the capture module, its five test classes, `P05RegistryTest`,
  `ProtocolGoldenHashTest`, `RunnerViewModelGeometryTest`, this report) and 22 modified files
  (settings, `Model.kt`, the engine branch and its test, the two registry production files and
  its build file, the runner screen/ViewModel and its two string files, home screen and its two
  string files, `MainActivity`, the results build/ViewModel/screen and its two string files,
  `docs/data-dictionary.md`, `docs/test-plan.md`). The plan, the D-1 record and the B-1 record
  are planning artefacts and are **not** part of the 35.
- No change to `Protocol.kt`, `ProtocolHasher`, `ProtocolValidator`, `ScoringPolicy`, the payload
  schema, the database schema or P01–P04 values. Gradle changes are limited to the two
  authorized edges: `include(":experiments:capture")` (U1) and
  `implementation(project(":experiments:capture"))` in `:experiments:registry` (U5) and
  `:feature:results` (U8, mod #14).
- At Stage 5B no OPEN-7 change was made to `docs/protocols/P05_ATTENTIONAL_CAPTURE.md`;
  the subsequent 2026-12-20 scientific remediation updated its implementation-status and
  PRNG documentation only (see the remediation report).
- No commit, no staging.

## 10. Verification executed on 2026-12-17

### 10.1 Toolchain and device

| Item | Value |
|---|---|
| Gradle / Kotlin / launcher JVM | 9.4.1 / 2.3.0 / 17.0.12 |
| Device | `Test_emu` AVD, `sdk_gphone64_x86_64`, API 36, Pixel 6 profile, 2048 MB |
| APK | `app/build/outputs/apk/debug/app-debug.apk`, 12,954,387 bytes |
| Sequence | build → `adb install -r -t` → complete session → export → pull DB/exports → instrumentation (data pulled **before** any task that reinstalls, so nothing was lost) |
| Driver | state-aware `uiautomator` loop: each tap resolved from a fresh dump, so the countdown screen's abort button was never hit |

### 10.2 JVM gate (measured, `--rerun-tasks`)

| Task | Result |
|---|---|
| `:experiments:capture:test` | 65 tests, 0 failures (`CaptureAnalysisTest` 31, `CaptureGeneratorTest` 12, `CaptureProtocolTest` 10, `CaptureGoldenTest` 7, `CapturePayloadTest` 5) |
| `:experiments:registry:test` | 19 tests, 0 failures (`P05RegistryTest` 3, `ProtocolGoldenHashTest` 4, `ExperimentRegistryTest` 7, `P01RegistryParityTest` 5) |
| `:core:experiment:test` | 11 tests, 0 failures |
| `:feature:runner:testDebugUnitTest` | 2 tests, 0 failures |
| `./gradlew test --rerun-tasks` | **207 tests, 28 classes, 0 failures, 0 errors, 0 skipped** |
| `:app:assembleDebug`, `:app:lintDebug` | BUILD SUCCESSFUL; lint **0 errors, 15 warnings** (6 `GradleDependency`, 5 `NewerVersionAvailable`, 2 `UseTomlInstead`, 1 `OldTargetApi`, 1 `ObsoleteSdkInt` — none in P05 code) |

`:app:testDebugUnitTest` and `:feature:results:testDebugUnitTest` are `NO-SOURCE`; that is
unchanged and is not a skipped test.

### 10.3 Real-clock P05 session (emulator)

Session (ID withheld), protocol `1.0.0`, hash `b1df8a5b…`, seed withheld, status `COMPLETED`,
`totalMainTrials = 120`. The session was answered
with `PRESENT` on every trial through the real UI: 140 accepted answers, **0 persist retries**.

| Check | Measured |
|---|---|
| Responses in Room | 140 — PRACTICE 12, READINESS 8, MAIN 120 |
| Main cells | `TP_DP` 30, `TP_DA` 30, `TA_DP` 30, `TA_DA` 30 |
| Correctness | 60 correct / 60 incorrect (expected when target-absent trials are answered PRESENT) |
| Validity / duplicates | all `VALID`; 0 duplicate `(session, trialIndex)` |
| Payload decode + validate | 120/120 main payloads decode and validate; 0 condition/flag mismatches; 20/20 practice+readiness payloads non-empty |
| Main RT | min 1093 ms, median 1681 ms, max 1809 ms — real wall clock, no upper cutoff applied |

The results screen rendered from those stored rows: main trials 120, saved responses 140,
inconsistent 0, missing 0, invalid-RT 0, incorrect 60, too-fast 0, valid RT 60, practice 12,
readiness 8, primary RT cost −1 ms (95 % CI −28…22 ms, n = 30/30), primary accuracy cost 0.0 %.
The six primary/secondary costs, marginals, cells and the flag list were all computed from
decoded payloads, so payload → Room → decode → score is proven end-to-end on device.

### 10.4 Export and database integrity

| Artifact | Check |
|---|---|
| `observer_P05_9cb03ae4….csv` | 140 data rows, 16 columns, UTF-8 BOM, stable header order, all four condition codes, every `stimulus_payload` non-empty, 120/120 main payloads parse |
| `observer_P05_9cb03ae4….json` | 140 responses, session metadata (protocol/scoring version, hash, seed, device, status), 140/140 payloads parse |
| `observer.db` (+ `-wal`, `-shm`, pulled binary-safe with `exec-out`) | `user_version = 2` — schema unchanged; CSV quoting verified against `escapeCsv`, which quotes the comma-bearing payload |

### 10.5 Instrumentation

| Suite | Result |
|---|---|
| `:core:database:connectedDebugAndroidTest` | 6 tests, 0 failures (DAO duplicate rejection, transactional insert+heartbeat, cascade delete, stale `RUNNING`→`INTERRUPTED`, session round trip, migration) |
| `:app:connectedDebugAndroidTest` (`UiFlowTest`) | 9 tests, 0 failures, 0 skipped — the shared engine/nav paths still pass after the U7 entry change |

No P05-specific instrumented test exists, and none was added: revision 6 assigns no
instrumentation ID to P05 and adding Compose test infrastructure would change the 35-path
inventory. The P05 on-device evidence is the real session in §10.3, not an instrumentation
claim.

