# P05 Stage 5B — Item-radius geometry: architecture decision proposal

Status: **decision record — revision 3 (D-1 approved).** No Kotlin, Gradle, test or plan file was
modified by this document. **D-1 is approved as B3 (state-routed `ItemGeometrySpec`); D-2 and
D-3 are obviated; D-4 is included in plan revision 5.** Phase C is **not** authorized by this
document; the implementation plan has its own authorization gate.

Baseline: `be75b159b1e32f0fcd3a4f32e5d8a98f295a1ff6` (`master`). Working tree at the time of
writing: only `docs/reports/P05_STAGE5B_IMPLEMENTATION_PLAN.md` and this document are
untracked. No Phase C unit has started.

Revision history:

| Revision | Change | Recommendation / status |
|---|---|---|
| 1 | Initial analysis: options A/B/C, technical comparison, inventory and test impact; D-1–D-4 raised (§1–§12). | Option B — three scalar fields in `RunnerUiState` |
| 2 | Adds §13 (D-1 resolution): exact §14.4 interpretation, B1/B2/B3 re-comparison, B2's missing delivery channel, revised boundary, signatures, data flow, files, inventory, tests, risks. §5 and §12 are retained unchanged and marked superseded. | **B3** — registry-provided immutable `ItemGeometrySpec`, carried through `RunnerUiState` |
| 3 | Records the user's D-1 approval (B3 state-routed), the obviation of D-2 and D-3, and the inclusion of D-4; adds §14 (approval record). §13 is retained intact apart from status pointers. | **Approved.** Plan revision 5 implements it; Phase C remains unauthorized. |

Scope: this document answers one question — **how does the P05 stimulus renderer obtain the
item radius without violating protocol §14.4?** It does not re-open any other P05 decision.

Labels used throughout:

- **[VERIFIED]** — read directly from the repository at the baseline commit, or computed.
- **[INTERPRETATION]** — my reading of an approved document; not a fact about the code.
- **[RECOMMENDATION]** — my proposal; requires approval before it becomes a requirement.
- **[DECISION REQUIRED]** — a choice only the user can make.

---

## 1. Problem statement

### 1.1 The conflicting requirements

The implementation plan (revision 4) states:

> §2.1 item 2: `CaptureProtocol.kt` contains "…parameter accessors for all 13 thresholds, **the
> geometry resolver (§15)**, `CapturePrng`…".
>
> §15.4 "One resolver, two consumers":
> | `CaptureStimulusScreen` | `CaptureProtocol.resolveItemRadiusDp(shorterSideDp)` → `.dp.toPx()` | … |

The protocol (1.0.0, §14.4, line 1088) states:

> "The runner reads the protocol from the registry; **it must not import P05 internals**."

### 1.2 Why this is a real defect, not a wording preference

**[VERIFIED]** `feature/runner/build.gradle.kts` declares:

```
implementation(project(":core:designsystem"))
implementation(project(":core:model"))
implementation(project(":core:experiment"))
implementation(project(":core:timing"))
implementation(project(":experiments:stroop"))      // <-- no import of it exists anywhere
```

`grep -rn 'import com.observer.experiments' feature/runner/src` returns **zero hits**: the
existing experiment dependency is unused. A call to `CaptureProtocol.resolveItemRadiusDp` would
therefore be the first compile-time link from the generic runner to a specific experiment
module — and it would require adding a 32nd path (`feature/runner/build.gradle.kts`) to an
inventory that the plan freezes at 31 and checks in acceptance criterion 19.

### 1.3 Two constraints discovered while investigating

These are not in the plan or the audit summary and they shape the options:

**(a) The resolved radius cannot be computed before composition.** It depends on the live app
window's shorter side in dp. **[VERIFIED]** `DeviceProfile` (Model.kt:275-284) carries
`screenWidthPx`/`screenHeightPx` but **no density**, and `ObserverApplication.buildDeviceProfile`
(ObserverApplication.kt:53-70) reads `resources.displayMetrics` — the *display*, not the app
window. So the ViewModel cannot compute dp from it, cannot follow a split-screen resize, and
adding a density field would change the session payload (no schema migration is permitted,
protocol §14.7).

**(b) `DesignSpec.parameterLong` cannot read `3.2`.** **[VERIFIED]** `Protocol.kt:30`:

```kotlin
fun DesignSpec.parameterLong(key: String): Long? = parameters[key]?.toLongOrNull()
```

`"3.2".toLongOrNull()` is `null`. The protocol's approved value for `itemRadiusPercent` is
`3.2` (protocol §14.1), and no `parameterDouble` accessor exists anywhere in the repository
(`grep -rn 'parameterDouble'` → zero hits). Any design in which the runner reads the percent
parameter must solve this.

---

## 2. Existing architecture and dependency graph

### 2.1 Module graph [VERIFIED from the Gradle files]

```
:app
 ├─ :core:{model, protocol, experiment, measurement, database, datastore, timing, designsystem}
 ├─ :experiments:registry
 │    ├─ api  :core:model, :core:experiment
 │    ├─ impl :core:protocol
 │    └─ impl :experiments:{stroop, visualsearch, signaldetection, changedetection}
 ├─ :feature:{onboarding, home, runner, results, history, settings}
 │    └─ :feature:runner
 │         ├─ :core:designsystem, :core:model, :core:experiment, :core:timing
 │         ├─ :experiments:stroop            (declared, unused)
 │         └─ compose ui / foundation / material3, lifecycle, coroutines
 └─ :experiments:capture                    (planned by the P05 plan)
      ├─ api  :core:model
      └─ impl :core:experiment, :core:measurement, :core:protocol

:core:model  — no project dependencies (leaf); JUnit configured for tests, no test files yet.
```

Two observations drive the options:

- **`:core:model` is the only leaf module both the experiment module and the runner already
  depend on.** `:core:experiment` is also shared (both declare it), but it is the engine
  module (`ExperimentEngine`, `TrialGenerator`), not a model/geometry layer.
- **No module currently imports an experiment module from the UI layer except the unused
  `:experiments:stroop` declaration in the runner.**

### 2.2 Runtime path today [VERIFIED]

```
MainActivity.kt:142-157
  experiments.require(experimentId)            // :experiments:registry
    → RegisteredExperiment(protocol, generator, analysisId)
      → RunnerViewModel(protocol, generator, clock, …)
          protocol.design.parameterLong("fixationMs")   // P04-specific key, read generically
          protocol.design.parameterLong("encodingMs")
          protocol.design.parameterLong("retentionMs")
        → RunnerUiState(fixationMs, encodingMs, retentionMs, …)
          → RunnerScreen(viewModel = …)  → per-experiment stimulus screen
```

`RunnerUiState` is constructed in exactly two places (RunnerViewModel.kt:134 and :168); every
later update uses `.copy(…)` (:291), so adding fields does **not** require touching `refresh()`.

### 2.3 Existing geometry practice [VERIFIED]

There is no shared geometry helper anywhere. The runner hardcodes per-experiment geometry:

| Site | Code | Experiment |
|---|---|---|
| `RunnerScreen.kt:323` | `val radius = size.minDimension * 0.032f` | P02 |
| `RunnerScreen.kt:588` | `val side = (size.minDimension * 0.05f).coerceAtLeast(24.dp.toPx()).coerceAtMost(48.dp.toPx())` | P04 |

`grep -rn 'LocalConfiguration'` over `core/`, `feature/`, `app/` returns **zero hits** — P05
would be the first use. Compose BOM is `2025.09.00`; the artifact resolves `ui-android:1.9.1`.
I extracted `AndroidCompositionLocals_androidKt.class` from that AAR and confirmed
`getLocalConfiguration()` exists and carries **no** `@Deprecated` annotation (there is no
`getLocalConfiguration$annotations` synthetic method, which is how Kotlin metadata marks a
deprecated property). The plan's §15.2 choice of `LocalConfiguration` is therefore usable on
the current toolchain.

The runner is already experiment-aware at the UI level (three `experimentId` branches and three
stimulus screens). Protocol §14.4 constrains **imports**, not UI branching — an important
distinction for the options below.

---

## 3. The three alternatives

### 3.1 Option A — public resolver in `:experiments:capture`

**Mechanics.** Keep `CaptureProtocol.resolveItemRadiusDp(shorterSideDp)` as planned; add
`implementation(project(":experiments:capture"))` to `:feature:runner`; `CaptureStimulusScreen`
calls it directly; keep `RunnerViewModel` untouched.

**Changes.** `feature/runner/build.gradle.kts` (+1 modified path), `RunnerScreen.kt` (already
counted), `CaptureProtocol.kt` (already counted). No `RunnerViewModel` change.

**Assessment.**

- §14.4: **[INTERPRETATION]** Fails the plain reading. The sentence's first clause — "the
  runner reads the protocol from the registry" — describes a runner that is *driven by* the
  registry, not compiled against an experiment. A public function on the P05 protocol object is
  still a P05 module import.
- Dependency direction: feature → experiment. The generic layer would depend on one specific
  experiment; every future experiment with device-relative geometry would add another
  dependency to the same module. The already-unused `:experiments:stroop` declaration is the
  precedent for how such dependencies rot.
- Cost: one Gradle path, one experiment coupling, and the plan's "31 paths" corrected to 32.

**Conclusion.** Rejected. It is the only option that requires reading §14.4 against its plain
text, and it couples the generic runner to one experiment for a pure arithmetic helper.

### 3.2 Option B — canonical formula in `:core:model`, values through `RunnerUiState`

**Mechanics.**

1. `:core:model` gains a pure, generic helper — no P05 values, no P05 types:

   ```
   object ItemGeometry {
       const val KEY_PERCENT = "itemRadiusPercent"
       const val KEY_MIN_DP  = "itemRadiusMinDp"
       const val KEY_MAX_DP  = "itemRadiusMaxDp"

       fun radiusDp(
           percentOfShorterSide: Double,
           minDp: Double,
           maxDp: Double,
           shorterSideDp: Double,
       ): Double
   }
   ```

2. `CaptureProtocol` keeps ownership of the three approved values, reads them from its own
   `DesignSpec.parameters` via a `parameterDouble` accessor, and exposes them as typed getters
   (`itemRadiusPercent`, `itemRadiusMinDp`, `itemRadiusMaxDp`). No resolver function is needed
   on the protocol object (see §6.4 for the variant that keeps one).
3. `RunnerViewModel` reads the same three keys from `protocol.design.parameters` — exactly the
   pattern it already uses for P04's timings — and adds three nullable fields to
   `RunnerUiState`.
4. `CaptureStimulusScreen` reads `LocalConfiguration.current`, computes
   `shorterSideDp = min(screenWidthDp, screenHeightDp)`, and calls
   `ItemGeometry.radiusDp(percent, min, max, shorterSideDp).dp.toPx()`.

**Changes.** `Model.kt` (already path #2 of the modified list), `CaptureProtocol.kt` (already
path #2 of the new list), `RunnerScreen.kt` (already path #7), and **`RunnerViewModel.kt` moves
from "must remain untouched" to modified** (`RunnerUiState` + 3 fields, 3 private vals, 2
construction sites). No Gradle change. Optionally `Protocol.kt` for `parameterDouble`
(§6.3 / decision D-2).

**Assessment.**

- §14.4: the runner imports only `:core:model`. No `com.observer.experiments.capture` symbol
  reaches the UI module. **[INTERPRETATION]** The runner does learn three parameter *key names*
  through shared constants; that is knowledge, not an import, and it is the same kind of
  knowledge the runner already holds for `fixationMs`/`encodingMs`/`retentionMs`.
- The formula is written once, is pure, and is directly unit-testable at exact dp inputs; the
  experiment layer owns the values and the clamp bounds.
- The renderer still resolves against the **live window**, satisfying §15.3's rotation,
  split-screen and fold behaviour.

### 3.3 Option C — explicit resolved-geometry boundary (injected policy)

**Mechanics.** Keep the formula and parameter interpretation inside the experiment layer. Add a
generic, typed seam to `:core:model`:

```
fun interface StimulusGeometry { fun itemRadiusDp(shorterSideDp: Float): Float }
```

`RegisteredExperiment` (in `:experiments:registry`) gains `val geometry: StimulusGeometry? =
null`; `ObserverExperiments` supplies the P05 implementation (ideally a singleton object that
delegates to `CaptureProtocol.resolveItemRadiusDp`, so data-class equality stays stable);
`MainActivity` passes `experiment.geometry` to `RunnerScreen`; the P05 screen calls
`geometry.itemRadiusDp(shorterSideDp)`. `RunnerViewModel` is untouched; the runner never sees
the three parameter values or their key names.

**Changes.** `ExperimentRegistry.kt` **+1 modified** (not currently in the inventory),
`Model.kt` (already counted, for the interface), `ObserverExperiments.kt` (already counted),
`MainActivity.kt` (already counted), `RunnerScreen.kt` (already counted). `CaptureProtocol.kt`
keeps its resolver (already counted). No `RunnerViewModel` change, no Gradle change.

**Assessment.**

- §14.4: passes, and is the strongest option on "the runner knows nothing about P05".
- But it changes the registry's public shape and its stated purpose ("its protocol, its
  deterministic trial generator and the identifier of its scoring module"; "The registry does
  not run trials or score them") to also carry a rendering policy — for exactly one consumer.
- A nullable function field in a data class is a known hazard: two `RegisteredExperiment`s
  constructed separately compare unequal if the field holds a lambda. No current test compares
  whole entries, so nothing breaks today, but the trap is real and must be designed around
  (singleton object rather than lambda).
- It does **not** actually "resolve before rendering": resolution still happens at render time
  in the composable, because the window size is only known there. The difference from B is
  *where the arithmetic and the parameter values live*, not *when* the radius is computed.
- It adds a cross-cutting abstraction for a single experiment today. It would pay off only if
  several experiments needed device-relative geometry — which is plausible but not established.

**Conclusion.** Feasible and clean on §14.4, but it pays a registry API change and a new
extension point for one consumer, and it does not remove render-time resolution. It is the
right answer if the priority is "the runner must never see a P05 parameter name"; that is a
user decision, not a technical necessity (§12, D-1).

### 3.4 Alternatives considered and rejected without a full option

- **`:core:designsystem`** (an Android module already visible to the runner): the P05 module is
  pure JVM and cannot depend on an Android module, so the formula would have to be duplicated.
  Rejected.
- **`:core:experiment`**: technically visible to both modules, but it is the engine/generator
  module, not a model layer; a stimulus-geometry helper there would be misplaced. Rejected.
- **Store the radius in the payload**: the payload schema v1 is fixed by protocol §14.2 and
  carries no radius; the radius is device-dependent, not session-dependent. Rejected.
- **Resolve in `RunnerViewModel` from `DeviceProfile`**: impossible (no density, display not
  window) and would freeze the radius at session start, breaking §15.3. Rejected.
- **A new `:core:geometry` module**: a whole module for one pure function violates the
  dependency gate. Rejected.

---

## 4. Technical comparison

Path counts assume the revision-4 baseline (11 new + 20 modified = 31). "Optional" means the
`parameterDouble` helper (D-2), which all three options may need if the runner reads the percent
parameter.

| # | Criterion | A — P05 resolver imported | B — shared formula + state boundary | C — injected policy |
|---|---|---|---|---|
| 1 | Protocol §14.4 compliance | **Fails** plain reading (P05 import in runner) | **Passes** — runner imports only `:core:model` | **Passes** — runner imports only `:core:model`; zero P05 knowledge |
| 2 | Dependency direction | feature → experiment (generic → specific) | both → leaf model module; no cycle possible | both → leaf model module; registry gains a field |
| 3 | Ownership of hashed parameters | experiment | experiment (values) + shared (pure arithmetic) | experiment (values and arithmetic) |
| 4 | Consistency with D21 | yes | yes — clamp bounds remain hashed parameters; no UI literal | yes |
| 5 | Runner extensibility | **worst** — each new experiment adds a runner dependency | good — reuse the helper, add state fields per experiment | **best for the runner** — supply a policy; runner unchanged; registry grows |
| 6 | Testability / determinism | good (P-37) | **best** — pure function, exact dp inputs, no Android types | medium — interface + fake; the real implementation is still tested by P-37 |
| 7 | Files | 32 (`runner/build.gradle.kts`) | 32, or 33 with D-2 (`RunnerViewModel.kt`, optional `Protocol.kt`) | 32, or 33 with D-2 (`ExperimentRegistry.kt`, optional `Protocol.kt`) |
| 8 | Duplication / hardcoded values | one resolver, but a per-experiment dependency | **lowest** — one formula, shared key constants, values from the hashed map | low — one formula behind the protocol; the runner cannot hardcode because it has no values |
| 9 | Registry / navigation compatibility | unchanged | unchanged | registry data class + `MainActivity` pass-through |
| 10 | Long-term maintenance | grows with every experiment | one utility, one established pattern; the VM accumulates geometry fields if many experiments need them | a new extension point kept for one consumer; the registry's stated purpose broadens |

**Path count does not discriminate**: all three land on 32 (33 with the Double helper). The
decision is where the coupling lives, not how many files change.

**Trade-off summary.**

- A trades protocol compliance for the smallest conceptual change. It is the only option that
  requires a strained reading of an approved requirement, and it makes the generic runner
  depend on one experiment — the dependency direction the codebase otherwise avoids.
- B trades a small amount of runner purity (three key names, three state fields) for a single
  shared formula, zero new dependencies, an untouched registry, and the easiest possible unit
  test. It matches the pattern the runner already uses for protocol-derived timings.
- C trades a registry API change and a new abstraction for maximal runner purity. It is
  architecturally the most decoupled and the most expensive to justify for one consumer.

---

## 5. Recommended option

> **Revision 2 — superseded.** This section is the revision-1 recommendation and is retained
> for the audit trail only. It is superseded by §13, which recommends B3 after establishing
> that B2's stated data flow has no delivery channel and that B3 satisfies both readings of
> §14.4. Do not implement this section.

**[RECOMMENDATION] Option B**, with the explicit state boundary that Option C proposes and
without C's registry injection.

Reasons, in order of weight:

1. **It does not put a P05 import in the runner.** `:feature:runner` imports nothing from
   `:experiments:capture`; the only new shared symbols are a generic function and three generic
   key constants in `:core:model`, a module that already carries the P05 payload types by
   approved design (protocol §14.2). The remaining §14.4 question — whether three parameter
   *key names* count as "internals" — is interpretive and is recorded as D-1/R-1, not hidden.
2. **It keeps one formula.** A single pure implementation is used by the renderer and by the
   protocol-level test. No duplicated clamp, no second literal, no drift between the hash and
   the drawn size.
3. **It leaves the registry and navigation untouched.** `RegisteredExperiment`, the nav graph
   and the route arguments do not change; Option C would change the registry entry's shape and
   add a pass-through in `MainActivity` for a rendering concern.
4. **It uses the pattern the codebase already established.** `RunnerUiState` already carries
   protocol-derived values read by key (`fixationMs`, `encodingMs`, `retentionMs`) — P04-specific
   keys in a generic state object. Adding three geometry fields is the same pattern, not a new
   one.
5. **It preserves the approved geometry source.** The screen still reads
   `LocalConfiguration.screenWidthDp/screenHeightDp` and re-resolves on every configuration
   change, exactly as plan §15.2/§15.3 require. No stale radius is possible.

What B gives up, stated plainly: the ViewModel now knows three P05 parameter key names, and
`RunnerUiState` grows three nullable fields. The key names are shared constants from
`:core:model` (not string literals in two modules), and the fields are `null` for P01–P04. If
the team judges that even this much experiment knowledge in the runner is unacceptable, C is the
correct choice and is fully feasible — see D-1.

---

## 6. Exact proposed API and data flow

Nothing below is implemented; these are the signatures and the flow the plan revision would
specify. **[RECOMMENDATION]**

### 6.1 Shared geometry (new content in `core/model/.../Model.kt`)

```
object ItemGeometry {
    const val KEY_PERCENT: String = "itemRadiusPercent"
    const val KEY_MIN_DP:  String = "itemRadiusMinDp"
    const val KEY_MAX_DP:  String = "itemRadiusMaxDp"

    /**
     * P05/D21 geometry: percent of the shorter side, clamped to a dp range.
     * Pure; no Android types; deterministic.
     */
    fun radiusDp(
        percentOfShorterSide: Double,
        minDp: Double,
        maxDp: Double,
        shorterSideDp: Double,
    ): Double
}
```

Semantics to pin in the KDoc and in the test:

- `percentOfShorterSide` is a percentage (`3.2` means 3.2%), matching the protocol parameter and
  plan §15.1's `0.032 · side`.
- The arithmetic order is `(percentOfShorterSide / 100.0) * shorterSideDp`, then
  `coerceIn(minDp, maxDp)`.
- `require(minDp >= 0.0 && minDp <= maxDp)`; callers guarantee the rest.
- No default values: a missing parameter must not silently become 0 dp.

### 6.2 Experiment side (`experiments/capture/.../CaptureProtocol.kt`)

```
class CaptureProtocol {                       // object/companion, per the plan
    val itemRadiusPercent: Double             // requireParameterDouble(ItemGeometry.KEY_PERCENT) = 3.2
    val itemRadiusMinDp:  Double              // requireParameterDouble(ItemGeometry.KEY_MIN_DP)  = 12.0
    val itemRadiusMaxDp:  Double              // requireParameterDouble(ItemGeometry.KEY_MAX_DP)  = 24.0
}
```

`requireParameterDouble` throws when the key is missing or unparseable, matching the existing
`ChangeDetectionProtocol.requireParameter` policy (ChangeDetectionProtocol.kt:72). The three
values are also written into `DesignSpec.parameters` with the same constants, so the hash text
and the getters cannot disagree about the key names.

The plan's §15.1 formula is unchanged. No protocol hash changes: the protocol document specifies
the formula and the three values, not a function location, so this is an implementation-only
change.

### 6.3 Runner boundary (`feature/runner/.../RunnerViewModel.kt`)

```
data class RunnerUiState(
    …,
    /** P05 item geometry, read from the hashed protocol parameters. Null for other experiments. */
    val itemRadiusPercent: Double? = null,
    val itemRadiusMinDp: Double? = null,
    val itemRadiusMaxDp: Double? = null,
)

private val protocolItemRadiusPercent = protocol.design.parameterDouble(ItemGeometry.KEY_PERCENT)
private val protocolItemRadiusMinDp  = protocol.design.parameterDouble(ItemGeometry.KEY_MIN_DP)
private val protocolItemRadiusMaxDp  = protocol.design.parameterDouble(ItemGeometry.KEY_MAX_DP)
```

and the two `RunnerUiState(…)` constructions (RunnerViewModel.kt:134, :168) gain the three
values. `refresh()` is unaffected because it uses `copy()`.

### 6.4 Renderer (`feature/runner/.../RunnerScreen.kt`, P05 screen)

```
val config = LocalConfiguration.current
val shorterSideDp = minOf(config.screenWidthDp, config.screenHeightDp).toDouble()
val percent = requireNotNull(state.itemRadiusPercent) { "P05 geometry parameters missing" }
val minDp   = requireNotNull(state.itemRadiusMinDp)  { "P05 geometry parameters missing" }
val maxDp   = requireNotNull(state.itemRadiusMaxDp)  { "P05 geometry parameters missing" }
val radiusDp = ItemGeometry.radiusDp(percent, minDp, maxDp, shorterSideDp).dp
```

The `requireNotNull` is a fail-loud choice: a protocol that passed registry validation always
carries the three keys (P-30 asserts them), so this is unreachable in practice; it is preferred
over a fallback that would render the wrong size silently. The alternative — a default of `0.0`
— is rejected because `radiusDp(0.0, 0.0, 0.0, side)` is `0 dp`, i.e. invisible items.

### 6.5 Data flow

```
CaptureProtocol builds DesignSpec.parameters: "itemRadiusPercent"=3.2, "itemRadiusMinDp"=12,
                                              "itemRadiusMaxDp"=24          (hashed)
        │  same immutable map, two readers
        ├──────────────────────────────┐
        ▼                              ▼
CaptureProtocol typed getters     RunnerViewModel.parameterDouble(...)
(P-37 / P-30, future consumers)         │
                                        ▼
                                 RunnerUiState(itemRadiusPercent, MinDp, MaxDp)
                                        │
                                        ▼
                            CaptureStimulusScreen + LocalConfiguration.current
                                        │
                                        ▼
                     ItemGeometry.radiusDp(percent, min, max, shorterSideDp)
                                        │
                                        ▼
                                  .dp.toPx()  → drawn radius
```

### 6.6 Answers to the required questions

| Question | Answer |
|---|---|
| Where should the canonical radius formula live? | Exactly once, in `:core:model` as `ItemGeometry.radiusDp` (pure, no Android types). |
| Which layer owns the three radius parameters? | The experiment layer: `CaptureProtocol` writes them into `DesignSpec.parameters` (hashed) and exposes them as typed getters. `ItemGeometry` holds no values. |
| How does the renderer receive the resolved radius? | It receives the three **values** through `RunnerUiState` and resolves against the live window with the shared formula. It never receives or imports P05 code. |
| How is the value guaranteed to correspond to the hashed protocol? | There is one map. The protocol getters and the VM read the same keys (shared constants) from the same immutable `parameters` map; the renderer has no other source, and no literal. P-30 asserts the real protocol carries the three keys with `3.2 / 12 / 24`. |
| Can the renderer use a stale or independently calculated radius? | **Stale: no** — the values are session constants and the radius is recomputed from `LocalConfiguration` on every composition/configuration change. **Independently calculated: only by editing the code** to reintroduce a literal; the formula exists once, and an optional source-level assertion can forbid `0.032`/`12`/`24` literals in `:feature:runner`. |
| How can the resolver be unit-tested? | `ItemGeometry.radiusDp` is a pure function: P-37 calls it with the protocol's values at 300/375/700/800 dp and at both clamp edges (see §9). The protocol getters and the VM keys are covered by P-30. |
| Does it require changing `RunnerViewModel.kt`? | **Yes** — three nullable `RunnerUiState` fields, three private vals, two construction sites (RunnerViewModel.kt:134, :168). It currently sits in the plan's "must remain untouched" list, so that table changes. |
| Does it require changing `feature/runner/build.gradle.kts`? | **No.** `:core:model` is already an `implementation` dependency. No experiment dependency is added. |
| Exact effect on the 31-path inventory? | **+1 modified** (`RunnerViewModel.kt`) → 32; **+1 more** if `parameterDouble` is added to `Protocol.kt` (D-2) → 33. The optional runner test (§9.4) would add +1 new. B-1's golden-hash home is a separate correction (see §8.3). |

---

## 7. Exact affected-file list

### 7.1 Code under the recommended option

| Path | Revision-4 status | Change | Inventory effect |
|---|---|---|---|
| `core/model/src/main/kotlin/.../Model.kt` | modified #2 | add `ItemGeometry` (3 key constants + `radiusDp`) | none (already counted) |
| `experiments/capture/src/main/kotlin/.../CaptureProtocol.kt` | new #2 | read the three params via `parameterDouble`; expose typed getters; no resolver delegate | none (already counted) |
| `feature/runner/src/main/kotlin/.../RunnerViewModel.kt` | **untouched (§2.3)** | 3 nullable state fields, 3 private vals, 2 construction sites | **+1 modified** |
| `feature/runner/src/main/kotlin/.../RunnerScreen.kt` | modified #7 | P05 screen resolves via `ItemGeometry` + `LocalConfiguration`; no P05 import | none (already counted) |
| `core/model/src/main/kotlin/.../Protocol.kt` | **untouched (§2.3)** | add `parameterDouble` (D-2) | **+1 modified (optional)** |
| `feature/runner/build.gradle.kts` | untouched | **no change** | none |
| `experiments/registry/**`, `MainActivity.kt`, `settings.gradle.kts` | mostly untouched / already counted | no geometry change | none |
| `feature/runner/src/test/kotlin/.../RunnerViewModelGeometryTest.kt` | does not exist | optional VM wiring test (D-4) | **+1 new (optional)** |

### 7.2 Plan text that must change in the next revision (documentation only)

- §2.1 item 2: replace "the geometry resolver (§15)" in `CaptureProtocol.kt` with "typed getters
  for the three geometry parameters"; move the resolver description to `Model.kt`.
- §2.2 #2 (`Model.kt`): add `ItemGeometry`.
- §2.2 / §2.3: **remove** `RunnerViewModel.kt` from "must remain untouched" and add it as a
  modified path; if D-2 is approved, do the same for `Protocol.kt` with its reason recorded
  (the freeze reason was `ScoringPolicy`, not the extension helpers).
- §15.4: rewrite "One resolver, two consumers". The generator never consumed the radius (it uses
  slot centres), so the table should read: one formula in `:core:model`; the protocol owns the
  three values; the renderer resolves against the live window.
- §15.1: state the evaluation order `(percent / 100) · shorterSideDp`.
- P-37: retarget from `CaptureProtocol.resolveItemRadiusDp` to `ItemGeometry.radiusDp` with the
  protocol's values; add a tolerance (§9.2) and the two clamp-edge probes.
- P-30: add the three geometry keys and their parse-as-Double requirement.
- §11 criterion 18 and §18's inventory/test-count lines: re-measure after the correction.
- §11 criterion 19: the new path count (32 or 33 plus B-1's golden-hash home).

No protocol-document change is required (the protocol specifies the formula and values, not a
function location), and no hash changes.

---

## 8. Updated inventory implications

### 8.1 Per-option arithmetic

| Baseline | 11 new + 20 modified = 31 |
|---|---|
| A | +1 modified (`runner/build.gradle.kts`) → **32**, unless D-2 also applies → 33 |
| **B (recommended)** | +1 modified (`RunnerViewModel.kt`) → **32**; +1 with D-2 → **33**; +1 new with D-4 → 33/34 |
| C | +1 modified (`ExperimentRegistry.kt`) → **32**; +1 with D-2 → **33** |

### 8.2 Interaction with audit blocker B-1

B-1 has two independent parts. The geometry decision **removes** the `feature/runner/build.gradle.kts`
part under B (and C), because neither adds a Gradle dependency. The **golden-hash home** part
(U0/S-06) remains open regardless of this decision: it needs either `core/protocol/build.gradle.kts`
+ a test file, or a move of S-06 into `:experiments:registry` with a test file there (+1 or +2
paths, independently of geometry).

### 8.3 What the next plan revision must state

A single measured total after both corrections, e.g. "11 new + 22 modified = 33" (B with D-2,
S-06 hosted in the registry), replacing every "31" in §2, §11 criterion 19 and §18. The number
is the user's decision set; the point is that it must be measured, not asserted.

---

## 9. Testing strategy

### 9.1 P-37 — the formula (rewritten)

```
ItemGeometry.radiusDp(3.2, 12.0, 24.0, side)
  300 dp → 12.0            (9.6 clamped up)
  375 dp → 12.0            (0.032 × 375 = 12.0 exactly)
  700 dp → 22.400000000000002   (NOT 22.4 — see §9.2)
  800 dp → 24.0            (25.6 clamped down)
  lower clamp edge: 374 → 12.0, 376 → 12.032
  upper clamp edge: 749 → 23.968, 750 → 24.0, 751 → 24.0
```

Also assert that `CaptureProtocol` exposes `3.2 / 12.0 / 24.0` and that its `DesignSpec.parameters`
contains the same three keys with the same values (this is the P-30 extension).

### 9.2 Binary64 evaluation order — a real precision trap [VERIFIED, computed]

`0.032 × 700` in binary64 is `22.400000000000002`, not `22.4`; `3.2 / 100.0 * 700` gives the same
value, while `3.2 * 700 / 100.0` gives exactly `22.4`. Therefore:

- the formula's evaluation order must be pinned in the KDoc and the test:
  `(percent / 100.0) * shorterSideDp`, matching the protocol's `0.032 · side`;
- P-37 must use a tolerance (`assertEquals(expected, actual, 1e-9)`), not exact equality, at
  700 dp and the upper clamp edge. The plan's current wording ("matches `clamp(0.032·…, 12, 24)`")
  does not state a tolerance and would fail an exact-equality test.

### 9.3 Renderer path

- U-01/U-03 already exercise the P05 flow; the P05 screen resolves on every composition, so a
  rotation/resize re-resolves with the new configuration.
- A cheap source-level guard (verification script, not JUnit) can assert that
  `feature/runner/src` contains no `0.032`, `* 12`, `* 24` or `itemRadius` literals — the P02/P04
  hardcoding pattern that must not be repeated for P05.

### 9.4 Optional VM wiring test (D-4)

`RunnerViewModelGeometryTest` (new `feature/runner/src/test`): build a synthetic
`ExperimentProtocol` whose `parameters` contain the three keys, construct the VM, assert the
three state fields; build one without them, assert `null`. This closes the last link (VM reads
the right keys) with a test rather than by construction. The module already declares
`testImplementation(libs.junit)` and `kotlinx-coroutines-test`, but has no test sources today,
so the file and directory are new.

Note: the chain is already closed **structurally** by shared key constants + P-30 + P-37: the
keys cannot diverge (one constant), the real protocol must carry them (P-30), and the arithmetic
is pinned (P-37). The VM test is defence in depth, not the only guard.

---

## 10. Compatibility with protocol §14.4 and D21

### 10.1 §14.4 [VERIFIED quote + INTERPRETATION]

> "The runner reads the protocol from the registry; it must not import P05 internals."

Under B: `:feature:runner` imports `com.observer.core.model.ItemGeometry` and nothing from
`com.observer.experiments.capture`. The runner still obtains protocol and generator from the
registry through `MainActivity`; the protocol object is not new in the runner (it already
receives `ExperimentProtocol` in the VM constructor).

The interpretation that needs approval (D-1): **"import P05 internals" means a compile-time
dependency on the `:experiments:capture` module or its P05-specific types. A pure generic helper
plus three generic key constants in the shared model module is not a P05 internal.** This is the
one interpretive step in the recommendation; if the user reads §14.4 as also forbidding
experiment parameter *keys* in the runner, Option C is the answer.

### 10.2 D21 [VERIFIED]

> "Item radius is 3.2% of the shorter screen side, clamped to 12–24 dp; the same geometry applies
> to all items; the diamond uses the same bounding-box diameter."

Under B: the three values remain `DesignSpec.parameters` entries, so they are hashed and covered
by the protocol identity; the formula takes them as arguments; no UI literal exists; P-37 pins
the rendered value at both clamp ends. D21's "the clamp is a protocol parameter, not a hidden UI
choice" is satisfied by construction.

### 10.3 Plan §15.2/§15.3 [VERIFIED]

The renderer keeps `LocalConfiguration.current` as the dimension source and recomputes on every
configuration change, so rotation, split-screen, fold and resize behave as the plan's §15.3 table
specifies. Resolving in the ViewModel would have broken this (no density, display-not-window).

---

## 11. Risks and unresolved questions

| ID | Item | Status |
|---|---|---|
| R-1 | The §14.4 interpretation ("imports" vs "knowledge") is a judgement call. | [RESOLVED] D-1 approved (B3, §14). |
| R-2 | The VM learns three P05 key names. Mitigated by shared constants; still experiment knowledge in a generic class. | [INTERPRETATION] Accepted under B; unacceptable under C. Under B3 the VM learns no key names. |
| R-3 | `parameterLong` cannot read `3.2`; a Double accessor is needed or the VM parses inline. | [RESOLVED] D-2 obviated — no shared accessor; `CaptureProtocol` parses privately (§14). |
| R-4 | `CaptureProtocol.resolveItemRadiusDp` becomes test-only if the renderer calls `ItemGeometry` directly. | [RESOLVED] D-3 obviated — no protocol resolver exists (§14). |
| R-5 | Binary64 evaluation order: 700 dp is `22.400000000000002`. | [VERIFIED] Pin the order and use a 1e-9 tolerance (P-37). |
| R-6 | Nullable state fields: fail-loud (`requireNotNull`) vs a silent fallback. | [RECOMMENDATION] Fail loud; a 0 dp fallback renders invisible items. |
| R-7 | `LocalConfiguration` is present and not deprecated in compose-ui 1.9.1; a future Compose upgrade could deprecate it. | [VERIFIED] current; future risk only, `LocalWindowInfo` is the fallback. |
| R-8 | The optional VM test adds a new test source set to `:feature:runner` (currently none). | [RESOLVED] D-4 included as U-08 (§14). |
| R-9 | If many future experiments need device-relative geometry, B's per-experiment state fields could be generalised into a shared `GeometrySpec` in `RunnerUiState`. | [RESOLVED] B3 already carries one shared `ItemGeometrySpec` value. |
| R-10 | Audit blocker B-2 is **not** resolved by this document. | [RESOLVED] D-1 approved; plan revision 5 records it. |
| R-11 | B-1's golden-hash home (U0/S-06) is independent of this decision and remains open. | Open. |

---

## 12. Final recommendation and decisions required

> **Revision 2 — superseded.** Retained for the audit trail. The operative recommendation,
> decision table and status are in §13.10; D-2 and D-3 are obviated by B3 and D-1 is approved
> (§14).

**[RECOMMENDATION]** Adopt **Option B**: one pure `ItemGeometry.radiusDp` in `:core:model`, the
three values owned by `CaptureProtocol` and hashed in `DesignSpec.parameters`, delivered to the
renderer through `RunnerUiState`, resolved against `LocalConfiguration` in the P05 screen.
`RunnerViewModel.kt` moves from "untouched" to modified (+1 path); `feature/runner` gains no
dependency; the registry and navigation are untouched.

Why not A: it requires reading §14.4 against its plain text and makes the generic runner depend
on one experiment — the direction the codebase otherwise avoids, with an already-unused
`:experiments:stroop` declaration as the warning.

Why not C: it is feasible and is the cleanest on "the runner knows nothing", but it changes the
registry's public data class and stated purpose to carry a rendering policy for one consumer, and
it still resolves at render time. C is the right choice only if the user rejects R-2 outright.

**Decisions requiring explicit user approval**

| ID | Decision | Options | Recommendation |
|---|---|---|---|
| D-1 | Architecture and the §14.4 reading | A / **B** / C | B, with the interpretation in §10.1 |
| D-2 | Double parameter access | add `parameterDouble` to `Protocol.kt` (+1 path) / parse inline in the VM (32 paths) | add the helper — one null policy, mirrors `parameterLong`, testable |
| D-3 | Protocol-side resolver | drop `resolveItemRadiusDp` (P-37 targets `ItemGeometry`) / keep it as a tested convenience API | drop it; avoid a production symbol with no production caller |
| D-4 | Runner VM geometry test | add `feature/runner/src/test/...` (+1 new) / rely on P-30 + constants + P-37 | add it if the inventory budget allows; otherwise document the structural argument in §9.4 |

After approval, the implementation plan needs a revision that: records the chosen option; moves
`RunnerViewModel.kt` (and `Protocol.kt` if D-2) between the inventory tables; rewrites §15.4 and
P-37; adds the three geometry keys to P-30; and re-measures the path total (§8). Only then can
Phase C start.

**B-2 was open at revision 1; D-1 approval (§14) resolves it. Phase C was not authorized at
revision 1.**

**Status at revision 1: awaiting architecture approval. Superseded — see §14.**

---

## 13. D-1 RESOLUTION ANALYSIS (Revision 2 — supersedes §5 and §12)

Status of this section: **[RECOMMENDATION] — approved.** D-1 was approved on 2026-12-15 as B3
(state-routed); see §14. Nothing in this section authorizes Phase C. The revision-1 analysis
above is retained intact; this section is the analysis that supported the decision.

### 13.0 The question and the short answer

**Question.** Do three P05-specific geometry parameters inside `RunnerUiState` violate protocol
§14.4, even when the runner has no compile-time dependency on `:experiments:capture`?

**Answer.** No — not §14.4. The protocol sentence is an *import* prohibition plus a *mediation*
rule, and B1 satisfies both: the values reach the runner through the `ExperimentProtocol` data
object that the registry publishes, and the runner imports only `:core:model`. But B1 does put
P05-only parameter identity into the generic state type, which the objective's three-layer
boundary (experiment protocol ownership / generic runner state and rendering / shared
calculation) excludes. B2 repairs the *container* but not the *provenance*: with no delivery
channel from the experiment layer to `RunnerUiState`, the ViewModel must still read the three
P05 keys, so B2 collapses into B1 with a nicer shape. B3 repairs both: the experiment layer
derives an immutable `:core:model` value at registration, the registry carries it, and the
runner never sees one of the three P05 geometry parameter names. B3 also satisfies the strict
reading of §14.4, so
recommending it removes the interpretation question instead of asking the user to adjudicate it.

### 13.1 Exact interpretation of protocol §14.4

#### 13.1.1 The text [VERIFIED]

`docs/protocols/P05_ATTENTIONAL_CAPTURE.md:1088`, inside §14.4 ("Runner", line 1069):

> "The runner reads the protocol from the registry; it must not import P05 internals."

The sentence has two clauses:

| Clause | Operative verb | Object | What it constrains |
|---|---|---|---|
| A | "reads … from the registry" | the protocol | the channel: the registry is the only source of experiment-specific protocol data |
| B | "must not import" | P05 internals | the dependency graph: no compile-time edge from `:feature:runner` to P05 code |

It does not say "must not know", "must not name", or "must not branch on". The verb is
*import*; the object is *internals*.

#### 13.1.2 What the runner already receives, and from where [VERIFIED]

`MainActivity` builds one validated registry per screen lifetime
(`app/src/main/kotlin/com/observer/MainActivity.kt:104`), resolves the entry
(`:144 val experiment = experiments.require(experimentId)`), and passes exactly two
experiment-derived objects into the ViewModel (`:153-154`):

| Constructor parameter | Static type | Module | What it carries |
|---|---|---|---|
| `protocol` | `ExperimentProtocol` | `:core:model` | the published protocol *data*: design counts, `DesignSpec.parameters`, scoring, hash |
| `generator` | `TrialGenerator` | `:core:experiment` | one method, `generate(protocol, seed)` |
| all other parameters | repository, clock, frame timer, participant id, device profile, app version | shared / app | no experiment identity |

The `CaptureProtocol` **object** is never passed. It is erased at registration into its
`ExperimentProtocol` value, so P05 behaviour (protocol object, generator class, analysis) does
not reach the runner at all. That is clause A working as designed.

#### 13.1.3 What §14.4 does not forbid [VERIFIED]

- **It does not forbid experiment-id branching.** `RunnerScreen.kt:132-134` already branches on
  `P02`, `P03` and `P04`; the plan adds `P05` (`P05_STAGE5B_IMPLEMENTATION_PLAN.md:144`).
- **It does not forbid rendering an experiment's payload type.** `CaptureLayout` is approved
  into `:core:model` (protocol §14.2:1007-1016; plan modified path #2:139), and the existing
  P02/P04 renderers already read `SearchLayout` / `ChangeDetectionLayout` from `:core:model`
  (`Model.kt:29, 111`; `RunnerScreen.kt:320, 583`).
- **It does not forbid reading a hashed parameter key.** The approved plan requires the runner
  to read P05's `fixationMs` through the existing state field and the existing VM accessor: P05
  hashes `fixationMs` (protocol §14.1:975), the VM reads it (`RunnerViewModel.kt:86`), and the
  plan states the VM "already reads `fixationMs` from the protocol" and must remain untouched
  (`:172`), with the P05 flow using `fixationMs from design.parameters` (`:212`).

So the runner's sanctioned inputs are: `experimentId`, the payload model in `:core:model`, and
the hashed design/scoring data published by the registry. §14.4 governs *how* the runner obtains
experiment behaviour, not *whether* it knows which experiment it is running.

#### 13.1.4 The strict reading is a different requirement

A stricter reading — "the runner must not contain a P05-specific parameter identity" — is a
coherent design goal, and it is the goal the objective's three-layer boundary states. But it is
not what §14.4 says, and taken literally it would also condemn the approved `fixationMs` flow.
What keeps the strict reading alive is *specificity*: `fixationMs` is a generic timing key that
P04 and P05 share, whereas `itemRadiusPercent` / `itemRadiusMinDp` / `itemRadiusMaxDp` exist
only in P05's table (protocol §14.1:976-978).

#### 13.1.5 Finding

**B1 does not violate §14.4.** It strains the stricter boundary in the objective, which is a
design choice, not a protocol requirement. **B3 satisfies both readings**, so it removes the
need to decide which one governs.

### 13.2 Comparison of B1, B2 and B3

Terminology: **B1** is rev 1's Option B (three scalar fields). **B2** is the generic
`ItemGeometrySpec` carried in `RunnerUiState` without specifying who builds it. **B3** is rev 1's
Option C (an explicit registry-provided boundary) with an immutable data object instead of a
function field. Rev 1's Option A (import `:experiments:capture` into the runner) is not
re-opened: it fails §14.4 clause B and is rejected in §3.1.

#### 13.2.1 B1 — three scalar fields in `RunnerUiState`

Fields (`Double? = null`): `itemRadiusPercent`, `itemRadiusMinDp`, `itemRadiusMaxDp`; the VM
reads the three keys; the P05 screen clamps with the shared formula.

- **§14.4:** passes clause A (the same `parameters` map the registry published) and clause B
  (only `:core:model` imports).
- **Boundary:** fails the objective's three-layer split. Three P05-only names sit in the most
  widely shared state type in the app; the joint invariant `min ≤ max` is not expressed by the
  type; the screen must null-check three independent fields; a second experiment with
  device-relative geometry adds three more fields (rev 1's R-9).
- **Cost:** `RunnerViewModel.kt` +1 modified. If the extraction uses a shared
  `DesignSpec.parameterDouble` (rev 1's D-2), `core/model/Protocol.kt` also changes — a file
  the plan lists as must-remain-untouched (`:168`). Inline `toDoubleOrNull()` parsing avoids
  that at the price of string-key parsing in the generic ViewModel.
- **Verdict:** legitimate and the smallest delta, but it is the design the objective asks us to
  move away from.

#### 13.2.2 B2 — a generic `ItemGeometrySpec` in `RunnerUiState`

The type is right; the stated flow is not implementable as written.

B2 says "the experiment layer constructs this specification from its hashed `DesignSpec`
parameters" and "`RunnerUiState` carries the generic specification". Between those two steps
there must be a **channel**, and the current graph has none:

| Possible channel | What it requires | Why it fails |
|---|---|---|
| C-1: the VM builds the spec from keys | no new API | the VM still knows the three P05 keys → B1 in a wrapper; provenance unchanged |
| C-2: the registry entry carries the spec | `RegisteredExperiment` field | this *is* B3 (see 13.2.3) |
| C-3: a method on `TrialGenerator` (or widening `generate`'s return type) | change to `:core:experiment` | puts presentation on the trial generator; the generator interface would carry a rendering concern for every implementation; wider blast radius |
| C-4: a field on `DesignSpec` / `ExperimentProtocol` | change to `:core:model` | a typed field would be *unhashed* unless `ProtocolHasher` changes (forbidden by D19, plan `:165`); mirroring `parameters` would create a second source of truth |
| C-5: a field on `CaptureLayout` | change to the payload type | payload v1 is fixed (protocol §14.2:1022-1026); `CaptureLayout` is the encoded payload type; P-14 asserts encode/decode equality; 140 redundant copies per session |
| C-6: `:app` imports `CaptureProtocol` | new Gradle edge | puts P05 in `:app`, the same coupling §14.4 forbids one module lower; also a Gradle change |
| C-7: a field on `Stimulus`, set by the generator | change to `:core:model` plus the new generator | the cheapest path-wise (no new paths) but the weakest boundary: a session-constant presentation policy is copied onto all 140 trials, trial generation starts carrying rendering data, and a P05-only field is added to a shared trial model outside the approved `CaptureLayout` / `Stimulus.capture` change (plan #2) |

C-7 is the cheapest option on paper, and it is rejected on the boundary test rather than on
cost: it moves the P05-only identity out of `RunnerUiState` and into `Stimulus`, where every
experiment and the engine pay for it, and it turns the trial generator into a presentation
carrier. The objective asks for a clean boundary, not the smallest diff.

`RunnerViewModel`'s constructor (`RunnerViewModel.kt:69-79`) receives only `protocol` and
`generator` from the experiment, and `:app` has no dependency on `:experiments:capture`
(`app/build.gradle.kts`, dependencies). So B2-as-stated has no legal path from the experiment
layer to the state object.

- **§14.4:** passes, for the same reason B1 does (the VM reads the published map).
- **Boundary:** better *shape* (one cohesive value with invariants, one null check, one
  fail-loud point) but identical *provenance* (the VM still extracts P05 keys). If the keys
  move into `:core:model` as shared constants — rev 1's design — the most shared module in the
  repo learns P05's parameter vocabulary, which is worse than B1 on the stated boundary.
- **Nullability and defaults:** nullable at the state boundary is correct (null = "this
  experiment declares no device-relative geometry"); *no* defaults inside the spec (a default
  radius would be a fabricated protocol value; `0.0` renders invisible items). Fail loud at the
  single consumption point.
- **`:core:model` placement:** correct, and required by any B2/B3 variant: it is the only leaf
  module that both `:experiments:capture` and `:feature:runner` already depend on
  (`feature/runner/build.gradle.kts:19`; plan new path #1:122), it is pure Kotlin/JVM
  (`core/model/build.gradle.kts`), and the payload models already live there.
- **Name and semantics:** `ItemGeometrySpec` follows the §15/D21 vocabulary, but it
  parameterises *radius only* — it is a size policy, not a geometry engine. The KDoc must say
  so, or a future reader will expect positions.
- **Verdict:** correct type, incomplete design. It becomes B1 (C-1) or B3 (C-2); there is no
  third state.

#### 13.2.3 B3 — an explicit registry-provided specification

`CaptureProtocol` derives an `ItemGeometrySpec` from its own hashed parameters;
`RegisteredExperiment` carries it; `MainActivity` passes it into `RunnerUiState`; the P05 screen
consumes it and calls the shared calculator.

- **§14.4:** passes clause A (the registry publishes the value with the protocol) and clause B
  (the runner imports only `:core:model`). It also passes the strict reading on the geometry
  question: no P05 geometry parameter name and no `:experiments:capture` symbol in the runner;
  the P05 payload type it already renders (`CaptureLayout`) stays in `:core:model` by §14.2 and
  is outside this question.
- **Data flow through `MainActivity`:** the entry must be hoisted out of the
  `viewModelFactory { initializer { … } }` block (`MainActivity.kt:142-157`) so the same
  immutable entry feeds both the VM and (if wanted) the screen. That is a local restructuring
  of an already-modified file; no navigation or lifecycle change.
- **Function field or data object?** **Data object.** A function field (rev 1's Option C,
  `fun interface StimulusGeometry`) would (i) capture the P05 protocol object inside the
  registry entry, (ii) make data-class equality depend on lambda identity unless a singleton is
  forced, (iii) hide the three values from tests and logs, (iv) re-derive values at render time
  from a captured protocol, and (v) add a SAM to `:core:model` for one consumer. A data object
  is computed once from the same protocol instance, has structural equality, is printable,
  assertable and validated at construction, and carries no behaviour into the registry.
- **Does it add rendering responsibility to the registry?** It adds one immutable *value*,
  derived elsewhere. The registry still does not compute dp, read a window, touch Compose or
  draw. The doc comment at `ExperimentRegistry.kt:10-13` must be extended from "its protocol,
  its generator and the identifier of its scoring module" to also mention the optional
  presentation spec. That is a genuine broadening, and it is the minimum price for keeping
  P05's parameter identity out of the runner.
- **Cost:** `ExperimentRegistry.kt` **+1 modified**; `RunnerViewModel.kt` **+1 modified** (if
  state-routed, as recommended); everything else is already in the inventory.
- **Verdict:** the only design that satisfies both §14.4 readings and the objective's boundary,
  at the price of one registry field.

#### 13.2.4 Comparison table

| # | Criterion | B1 scalars | B2 spec without a channel | B3 registry-provided spec |
|---|---|---|---|---|
| 1 | §14.4 clause A (mediation) | pass | pass | pass |
| 2 | §14.4 clause B (no P05 import) | pass | pass | pass |
| 3 | Strict reading (no P05 geometry parameter identity in the runner) | **fail** | **fail** (VM still reads keys) | **pass** |
| 4 | Objective's three-layer boundary | fail | partial (shape only) | **pass** |
| 5 | Experiment layer owns extraction | no (VM extracts) | no (VM extracts) | **yes** (`CaptureProtocol.itemGeometry`) |
| 6 | P05 key names in shared code | no (VM only) | **yes, if constants move to `:core:model`** | **no** |
| 7 | One formula, one clamp | yes | yes | yes |
| 8 | Values hashed | yes | yes | yes (derived from the same map; no new hash input) |
| 9 | `RunnerViewModel` untouched | no | no | **no** (state-routed) / yes (direct variant) |
| 10 | `Protocol.kt` untouched | only with inline parsing | only with inline parsing | **yes** (D-2 obviated) |
| 11 | Gradle change | none | none | none |
| 12 | Inventory | 32 (33 with D-2) | 32 or 33 | **33** (32 direct) |
| 13 | Registry API change | none | none | **+1 field** |
| 14 | Extensible to a second experiment | adds fields | adds fields or a spec variant | **same field, new value** |

### 13.3 Recommended API boundary [RECOMMENDATION]

**B3, state-routed, data object.** In one sentence: *the experiment layer converts its hashed
parameters into an immutable `ItemGeometrySpec`; the registry publishes that value with its
entry; the ViewModel carries it in `RunnerUiState`; the P05 screen resolves it against the live
window with the shared calculator in `:core:model`.*

Why this and not B1: it removes the three P05 geometry parameter names from the generic runner
*and* from `:core:model`, keeps `Protocol.kt` untouched, and satisfies both readings of §14.4.
Why not B2:
B2 has no channel, so it is B1 or B3 in disguise. Why not rev 1's Option C registry function: a
data object is strictly better for this value (13.2.3).

State-routing is deliberate. `RunnerUiState` is already the single immutable snapshot of the
values the runner screen renders, including session-constant protocol values it never
transforms itself (`fixationMs`, `encodingMs`, `retentionMs`, `RunnerViewModel.kt:58-61,
86-88`). Sending the spec through the same funnel keeps one input to `RunnerScreen` and one
place to inspect the screen's data; a composable parameter would create a second channel for a
single experiment. The ViewModel only carries the value; it does not read, parse or clamp it.

Reversal note: rev 1 recommended B (B1). The reversal rests on two findings rev 1 did not
establish: (a) B2's data flow has no delivery channel, so the only way to meet the objective's
"typed extraction by the experiment layer" is a registry field; (b) B3 then costs one path more
than the cheapest B1 and is path-neutral against B1 + D-2, while removing the interpretation
risk and keeping `Protocol.kt` frozen.

**Documented variant (approvable, not recommended):** B3-direct passes `itemGeometry` from
`MainActivity` straight to `RunnerScreen` instead of through the VM. It keeps
`RunnerViewModel.kt` untouched (32 paths) but creates a second input channel into the screen and
splits the P05 screen's inputs across the state snapshot and a composable parameter. The
recommendation keeps the single state funnel; the difference is one path.

### 13.4 Exact type signatures (signatures only — no implementation)

```kotlin
// :core:model — Model.kt (modified #2)
data class ItemGeometrySpec(
    val percentOfShorterSide: Double,
    val minDp: Double,
    val maxDp: Double,
)
// invariant, enforced in init: percentOfShorterSide > 0.0, 0.0 <= minDp <= maxDp

object ItemGeometry {
    fun radiusDp(geometry: ItemGeometrySpec, shorterSideDp: Double): Double
}
```

```kotlin
// :experiments:capture — CaptureProtocol.kt (new #2)
object CaptureProtocol {
    const val KEY_ITEM_RADIUS_PERCENT: String = "itemRadiusPercent"
    const val KEY_ITEM_RADIUS_MIN_DP: String = "itemRadiusMinDp"
    const val KEY_ITEM_RADIUS_MAX_DP: String = "itemRadiusMaxDp"

    fun itemGeometry(protocol: ExperimentProtocol? = null): ItemGeometrySpec

    private fun requireParameterDouble(protocol: ExperimentProtocol, key: String): Double
}
```

```kotlin
// :experiments:registry — ExperimentRegistry.kt (+1 modified)
data class RegisteredExperiment(
    val protocol: ExperimentProtocol,
    val generator: TrialGenerator,
    val analysisId: String,
    /** Immutable presentation geometry derived by the experiment; null when it declares none. */
    val itemGeometry: ItemGeometrySpec? = null,
)
```

```kotlin
// :feature:runner — RunnerViewModel.kt (+1 modified)
data class RunnerUiState(
    /* existing fields unchanged */
    val itemGeometry: ItemGeometrySpec? = null,
)

class RunnerViewModel(
    /* existing parameters unchanged */
    private val itemGeometry: ItemGeometrySpec? = null,
)
```

```kotlin
// :feature:runner — RunnerScreen.kt (modified #7), P05 branch only
@Composable
private fun CaptureStimulusScreen(
    state: RunnerUiState,
    onDrawn: () -> Unit,
    onAnswer: (String, Long) -> Unit,
    onPause: () -> Unit,
)
```

```kotlin
// :app — MainActivity.kt (modified #13)
val experiment = experiments.require(experimentId)          // hoisted out of the factory
RunnerViewModel(…, itemGeometry = experiment.itemGeometry)
```

`experiments/registry/.../ObserverExperiments.kt` (modified #6) constructs the P05 entry from
one hoisted protocol value, so the spec and the protocol cannot come from different instances:
`val protocol = CaptureProtocol.protocol`, then
`RegisteredExperiment(protocol = protocol, generator = …, analysisId = CAPTURE_ANALYSIS,
itemGeometry = CaptureProtocol.itemGeometry(protocol))`. No lambda, no second protocol instance,
no geometry value authored in the registry.

No `DesignSpec.parameterDouble` is added. No change to `Protocol.kt`, `ScoringPolicy`,
`ProtocolHasher`, `ProtocolValidator`, the payload schema or the database.

### 13.5 Complete data flow

```
CaptureProtocol builds DesignSpec.parameters
    "itemRadiusPercent" = "3.2"   ─┐
    "itemRadiusMinDp"   = "12"     ├─ hashed as parameter.<key>   (ProtocolHasher.kt:41-42)
    "itemRadiusMaxDp"   = "24"    ─┘   no hash change: the keys are already approved in §14.1
            │
            │  private requireParameterDouble(protocol, key) — typed extraction, fails loud
            ▼
CaptureProtocol.itemGeometry(protocol)  →  ItemGeometrySpec(3.2, 12.0, 24.0)
            │                              (init validates 0 ≤ min ≤ max)
            │  called once, at registration, with the same protocol instance
            ▼
ObserverExperiments.default() → RegisteredExperiment(protocol, generator, analysisId, itemGeometry)
            │                              explicit API boundary; the entry is the registry's
            │                              published view of the experiment
            ▼
MainActivity → RunnerViewModel(…, itemGeometry = experiment.itemGeometry)
            │                              a value, not a key lookup
            ▼
RunnerUiState.itemGeometry : ItemGeometrySpec?      (null for P01–P04)
            │
            ▼
CaptureStimulusScreen
    val config = LocalConfiguration.current                        (live window, every composition)
    val shorterSideDp = minOf(config.screenWidthDp, config.screenHeightDp).toDouble()
    val geometry = requireNotNull(state.itemGeometry)              (fail loud; unreachable for registered P05)
            │
            ▼
ItemGeometry.radiusDp(geometry, shorterSideDp)                      [:core:model, pure JVM]
    (percentOfShorterSide / 100.0) * shorterSideDp  →  coerceIn(minDp, maxDp)
            │
            ▼
.dp.toPx()  →  drawCircle(radius = …) / drawPath(diamond, same bounding box)
```

**Protocol-integrity checks.**

| Requirement | How the flow satisfies it |
|---|---|
| Radius derived from approved, hashed parameters | the only source is `DesignSpec.parameters`; the spec is derived by `CaptureProtocol`; the screen has no values of its own |
| Renderer does not hardcode 3.2 / 12 / 24 | it holds no literals; P-30 proves derivation by re-reading a mutated protocol; a source guard greps `feature/runner/src` |
| Renderer does not recreate the clamp | the only clamp is inside `ItemGeometry.radiusDp`; the screen passes values through |
| Renderer does not read P05 protocol internals | it imports `ItemGeometrySpec` / `ItemGeometry` from `:core:model`; no `:experiments:capture` symbol |
| No stale dimensions after rotation or resize | the spec is dp *policy*, not px; the window is read in the composable; activity recreation re-composes; plan §15.2/§15.3 unchanged |
| Runtime resolution via `LocalConfiguration` | unchanged from plan §15.2; the spec does not freeze a window size |

**Where the formula lives, and why [RECOMMENDATION].**

- **Experiment-agnostic.** `ItemGeometry.radiusDp` contains no P05 constant, type, colour, item
  count or protocol reference; it is parameterised entirely by `ItemGeometrySpec` and the side
  length. `3.2` / `12` / `24` exist only in P05's hashed map.
- **Module.** `:core:model` is the only module that satisfies all four constraints: pure
  Kotlin/JVM (`core/model/build.gradle.kts`), already visible to `:experiments:capture`
  (`api(:core:model)`, plan new #1) and to `:feature:runner` (`:19`), a leaf with no project
  dependencies, and the existing home of the payload models (`Model.kt:29, 111`).
  `:core:designsystem` is Android, so the pure-JVM experiment module cannot depend on it;
  `:core:measurement` is the statistics module and the runner does not depend on it (a new
  Gradle path); `:core:experiment` is the engine, not a model layer.
- **Pure and deterministic.** Two `Double` inputs, one `Double` output, no state, no locale, no
  clock, no allocation; IEEE-754 binary64 only, with the order documented as
  `(percent / 100.0) * shorterSideDp`. `.dp` / `.toPx()` stay in the renderer, so the function
  has no Android types and P-37 runs as a JVM test.
- **P-37.** Probes and tolerance in 13.8: 300/375/700/800 dp plus 374/376/749/750/751, all at
  `1e-9`; the evaluation order is documented, not ulp-pinned; the clamp edges are probed on
  both sides.

### 13.6 Exact affected files

| Path | Rev-4 status | Change | Inventory effect |
|---|---|---|---|
| `core/model/src/main/kotlin/com/observer/core/model/Model.kt` | modified #2 | add `ItemGeometrySpec` + `ItemGeometry` (no P05 constants) | none |
| `experiments/capture/src/main/kotlin/.../CaptureProtocol.kt` | new #2 | 3 key constants, `requireParameterDouble`, `itemGeometry(protocol)`; no resolver | none |
| `experiments/registry/src/main/kotlin/.../ExperimentRegistry.kt` | **untouched** | `RegisteredExperiment.itemGeometry: ItemGeometrySpec? = null` + KDoc | **+1 modified** |
| `experiments/registry/src/main/kotlin/.../ObserverExperiments.kt` | modified #6 | hoist `protocol`; pass `itemGeometry` for P05 | none |
| `feature/runner/src/main/kotlin/.../RunnerViewModel.kt` | **untouched (§2.3)** | constructor param, state field, 2 construction sites | **+1 modified** |
| `feature/runner/src/main/kotlin/.../RunnerScreen.kt` | modified #7 | P05 screen: `state.itemGeometry` + `LocalConfiguration` + `ItemGeometry` | none |
| `app/src/main/kotlin/com/observer/MainActivity.kt` | modified #13 | hoist the entry; pass `itemGeometry` | none |
| `core/model/src/main/kotlin/.../Protocol.kt` | **untouched** | no change (D-2 obviated) | none |
| `feature/runner/build.gradle.kts` | untouched | no change | none |
| `experiments/capture/src/test/kotlin/.../CaptureProtocolTest.kt` | new #5 | P-30 derivation assertions; P-37 retargeted | none |
| `experiments/registry/src/test/kotlin/.../P05RegistryTest.kt` | new #10 | spec agreement; null for P01–P04 | none |
| `feature/runner/src/test/kotlin/.../RunnerViewModelGeometryTest.kt` | does not exist | optional D-4 | **+1 new (optional)** |

`docs/reports/P05_STAGE5B_IMPLEMENTATION_PLAN.md` must be revised in a later, separately
authorized step; it is **not** modified by this document.

### 13.7 Inventory implications

| Design | Delta vs 31 | Total | Files added/modified |
|---|---|---|---|
| B1 (inline parse) | +1 modified | 32 | `RunnerViewModel.kt` |
| B1 + D-2 | +2 modified | 33 | `RunnerViewModel.kt`, `Protocol.kt` |
| B2 (C-1) | +1 modified | 32 | `RunnerViewModel.kt` |
| **B3 state-routed** | **+2 modified** | **33** | `ExperimentRegistry.kt`, `RunnerViewModel.kt` |
| B3 direct | +1 modified | 32 | `ExperimentRegistry.kt` |
| + D-4 (included 2026-12-15) | +1 new | 34 | `RunnerViewModelGeometryTest.kt` |

- The approved boundary is **33 = 11 new + 22 modified** before D-4; with D-4 included the
  operative plan total is **34 = 12 new + 22 modified** (plan revision 5, §2). No Gradle path
  and no `Protocol.kt` change.
- B-1 (the golden-hash home for U0/S-06) is independent and still open; it adds +1 or +2 paths
  whichever geometry design is chosen (rev 1 §8.2 remains correct).
- Plan acceptance criterion 19 now states the re-measured **34** (revision 5).

### 13.8 Test implications

| Test | Change |
|---|---|
| P-30 | assert `CaptureProtocol.itemGeometry()` equals `ItemGeometrySpec(3.2, 12.0, 24.0)`; assert the three keys are present and parse as `Double`; **assert `itemGeometry(modifiedProtocol)` reflects a modified percent** — the proof that the spec is derived, not a literal |
| P-37 | retarget to `ItemGeometry.radiusDp`; probes 300/375/700/800 dp and 374/376/749/750/751; `assertEquals(expected, actual, 1e-9)`; add spec-invariant assertions (`min > max` rejected, negative `minDp` rejected, `percent <= 0` rejected) |
| P05 registry (S-03 area) | `require("P05").itemGeometry == CaptureProtocol.itemGeometry(entry.protocol)`; `require("P01".."P04").itemGeometry == null` |
| P-14 / P-15 | unchanged — the payload schema and `CaptureLayout` are untouched |
| S-04 | unchanged — the P01–P04 hashes are untouched (the spec is derived, not hashed) |
| U-01 / U-03 | unchanged; the P05 screen still re-resolves on every composition, so rotation/resize re-derives the radius |
| D-4 (included) | `RunnerViewModelGeometryTest` (U-08) builds a VM with a spec and asserts the state field; builds one with `null` and asserts `null` |

**P-37 and floating point — exact numbers [VERIFIED, computed in binary64]:**

| `shorterSideDp` | `(p/100)·side` | `p·side/100` | clamped |
|---:|---:|---:|---:|
| 300 | 9.6 | 9.6 | 12.0 |
| 374 | 11.968 | 11.968 | 12.0 |
| 375 | 12.0 | 12.0 | 12.0 |
| 376 | 12.032 | 12.032 | 12.032 |
| 700 | 22.400000000000002 | 22.4 | 22.400000000000002 |
| 749 | 23.968 | 23.968000000000004 | 23.968 |
| 750 | 24.0 | 24.0 | 24.0 |
| 751 | 24.032 | 24.032000000000004 | 24.0 |
| 800 | 25.6 | 25.6 | 24.0 |

- The two algebraically equivalent orders differ by at most `7.1e-15` dp over 200–1200 dp.
  That is ~14 orders of magnitude below a pixel and far below the `1e-9` tolerance.
- A `1e-9` tolerance is therefore the correct assertion. It tests the *mathematical* contract
  (`3.2% of the side, clamped`) and does not discriminate the evaluation order.
- The order `(percent / 100.0) * shorterSideDp` should be **documented in the KDoc** and written
  once. Do **not** add a `delta = 0.0` assertion at 700 dp: it would pin
  `22.400000000000002` and would fail the algebraically equivalent `percent * side / 100.0`
  (`22.4`) — an over-specification of an unobservable difference. Rev 1 §9.2 correctly required
  a tolerance; this section corrects the stronger claim that the *test* must pin the order. Pin
  the order in the KDoc; test the value with a tolerance.

### 13.9 Remaining risks

| ID | Risk | Status / mitigation |
|---|---|---|
| R-12 | The registry entry now carries a derived presentation value; a hand-built entry could pair a spec with a different protocol. | Mitigated by one construction site with a hoisted `protocol` (13.4), the P05 registry test, and derivation from the same instance. A future `RegistryIssue` could enforce it structurally. |
| R-13 | `RunnerViewModel.kt` still moves from "must remain untouched" to modified (+1 path), exactly as in B1. | Accepted; the B3-direct variant keeps it untouched at 32 paths but adds a second screen input channel. |
| R-14 | `ItemGeometrySpec` expresses one policy family (percent + clamp); it is not a universal geometry engine. | Stated in the KDoc; a different family needs a new type/function, not a change to this one. The same limitation B1 has, made explicit. |
| R-15 | `CaptureProtocol.itemGeometry` fails fast at registration if a key is missing or unparseable; `ObserverExperiments.default()` runs during composition, so a malformed protocol crashes at startup. | Acceptable: the protocol is a compile-time constant, P-30 and the registry test catch it pre-ship, and the alternative (silent `null`/0 dp) renders invisible items. Failure mode documented. |
| R-16 | Binary64: 700 dp is `22.400000000000002` in the documented order. | Tolerance 1e-9; order documented, not ulp-pinned (13.8). |
| R-17 | Null `itemGeometry` in state must fail loud. | `requireNotNull` in the P05 screen only; no fabricated fallback; null is unreachable for a registered P05 entry. |
| R-18 | `LocalConfiguration` could be deprecated in a future Compose upgrade. | Unchanged from rev 1; verified present and undeprecated in `ui-android:1.9.1`; `LocalWindowInfo` is the fallback. |
| R-19 | D-4 (optional VM wiring test) remains a decision. | Open; the chain is closed structurally by P-30 + P-37 + the registry test. |
| R-20 | B-1's golden-hash home (U0/S-06) is independent. | Open, unchanged. |
| R-21 | If the user rejects any registry change, B1 remains the only compliant fallback, and D-1 then requires approving the plain-text reading of §14.4. | Explicit decision, not a silent fallback. |

### 13.10 Decisions requiring explicit approval

| ID | Decision | Options | Recommendation | Status |
|---|---|---|---|---|
| **D-1** | API boundary for P05 geometry | B1 / B2 / **B3 state-routed** / B3 direct | **B3 state-routed** | **APPROVED (2026-12-15; §14)** |
| D-2 | `parameterDouble` in `Protocol.kt` | — | **withdrawn — obviated by B3** | **obviated; approved 2026-12-15 (§14)** |
| D-3 | protocol-side `resolveItemRadiusDp` | — | **withdrawn — no resolver exists; `itemGeometry` is a value accessor** | **obviated; approved 2026-12-15 (§14)** |
| D-4 | optional `RunnerViewModelGeometryTest` | add (+1 new) / rely on P-30 + P-37 + registry test | add if the inventory allows | **included, conditional on no new production seam (§14)** |

Approving D-1 means approving: (a) the §14.4 interpretation in 13.1 — an import and mediation
constraint, with B3 additionally satisfying the strict reading; (b) the boundary in 13.3;
(c) the signatures in 13.4; (d) the inventory in 13.7 (**34** paths, including D-4); (e) the
test changes in 13.8.
It does **not** authorize Phase C. After approval, revision 4 of the implementation plan must be
revised (documentation only) to record the chosen option, move `ExperimentRegistry.kt` and
`RunnerViewModel.kt` into the modified table, rewrite §15.4, retarget P-37, extend P-30, and
re-measure the path total.

**D-1 is approved (2026-12-15); the record is in §14. Phase C is not authorized by this
document.**

**Status: D-1 APPROVED — PHASE C NOT AUTHORIZED.**

### 13.11 Revision 2 evidence index

| Claim | Source |
|---|---|
| §14.4 sentence | `docs/protocols/P05_ATTENTIONAL_CAPTURE.md:1088` (§14.4 at 1069) |
| P05 hashes `fixationMs` and the three geometry keys | protocol §14.1 table, `:975-978` |
| Payload model in `:core:model` | protocol §14.2, `:1007-1016`; plan modified #2 `:139` |
| Runner receives only `ExperimentProtocol` + `TrialGenerator` | `MainActivity.kt:144-155` |
| Runner has no experiment imports | `grep -rn 'import com.observer.experiments' feature/runner/src` → 0 |
| Runner dependencies (no capture) | `feature/runner/build.gradle.kts:17-33` |
| `:app` has no capture dependency | `app/build.gradle.kts` dependencies |
| `:experiments:registry` exposes `:core:model` as `api` | `experiments/registry/build.gradle.kts:15` |
| `RegisteredExperiment` shape and doc comment | `ExperimentRegistry.kt:10-23` |
| Registry tests construct 3-arg entries positionally | `ExperimentRegistryTest.kt:37-41, 51-55, 63-67, 75-80` |
| `RunnerUiState` fields, fixation reads, two constructions | `RunnerViewModel.kt:48-62, 86-88, 134-141, 168-179` |
| `refresh()` uses `copy()` | `RunnerViewModel.kt:291` |
| Runner branches on experiment id | `RunnerScreen.kt:132-134` |
| Existing renderers read `:core:model` payloads | `RunnerScreen.kt:320, 583`; `Model.kt:29, 111` |
| Parameters hashed as `parameter.<key>` | `ProtocolHasher.kt:41-42` |
| No `parameterDouble` exists | `grep -rn 'parameterDouble'` → 0; `Protocol.kt:30` |
| Plan freezes `Protocol.kt` and `RunnerViewModel` | plan `:168`, `:172` |
| Plan's current geometry flow uses a protocol resolver | plan `:213`, `:444`, `:812` |
| Binary64 table | computed with Python (binary64) during this analysis |

---

## 14. D-1 APPROVAL RECORD (Revision 3)

**Approved by the user on 2026-12-15.**

| Item | Approved decision |
|---|---|
| **D-1** | **B3, state-routed.** `CaptureProtocol.itemGeometry(protocol)` derives an immutable `ItemGeometrySpec` from the three hashed `DesignSpec.parameters`; `RegisteredExperiment` carries it; `MainActivity` passes it into `RunnerViewModel`; `RunnerUiState.itemGeometry` delivers it; `CaptureStimulusScreen` resolves it against `LocalConfiguration` through `ItemGeometry.radiusDp` in `:core:model`. |
| **D-2** | **Obviated.** No `DesignSpec.parameterDouble` helper; `CaptureProtocol` parses its own values privately. `core/model/Protocol.kt` stays untouched. |
| **D-3** | **Obviated.** No protocol-side `resolveItemRadiusDp`; the only calculator is `ItemGeometry.radiusDp`. |
| **D-4** | **Included**, conditional on adding no production seam: `RunnerViewModelGeometryTest` (U-08) in a new `:feature:runner` JVM test source set. If the concrete `FrameTimer` blocks JVM construction, the test is dropped and the implementation report records the structural argument. |

**What the approval authorizes.** A documentation-only revision of the implementation plan
(revision 5) implementing this boundary, including the 34-path inventory and the test changes in
§13.8.

**What it does not authorize.** Any Kotlin, Gradle or test implementation; U0; Phase C; or a
change to `Protocol.kt`, `ScoringPolicy`, `ProtocolHasher`, the payload schema, the database or
P01–P04.

The operative plan is revision 5; this section is the architecture decision record it cites.

**Status: D-1 APPROVED. PHASE C NOT AUTHORIZED.**

---

## Appendix — evidence index

| Claim | Source |
|---|---|
| §14.4 text | `docs/protocols/P05_ATTENTIONAL_CAPTURE.md:1088` |
| Plan §15.1/§15.2/§15.3/§15.4 | `docs/reports/P05_STAGE5B_IMPLEMENTATION_PLAN.md:778-816` |
| Plan §2.1 item 2, §2.2 #2/#7, §2.3 RunnerViewModel | same file: 123, 139, 144, 172 |
| P-37, P-30, P-10 | same file: 444, 437, 417 |
| D21, D19, register counts | `docs/P05_DECISION_REGISTER.md` |
| Runner module dependencies | `feature/runner/build.gradle.kts` |
| Runner has no experiment imports | `grep -rn 'import com.observer.experiments' feature/runner/src` → 0 |
| `RunnerUiState` fields and two constructions | `feature/runner/.../RunnerViewModel.kt:48-62, 134-141, 168-179` |
| `refresh()` uses `copy()` | `RunnerViewModel.kt:291` |
| `parameterLong` only | `core/model/.../Protocol.kt:30`; no `parameterDouble` in the repo |
| `DeviceProfile` has no density | `core/model/.../Model.kt:275-284`; `app/.../ObserverApplication.kt:53-70` |
| P02/P04 hardcoded geometry | `RunnerScreen.kt:323, 588` |
| No `LocalConfiguration` use today | `grep -rn 'LocalConfiguration' core feature app` → 0 |
| `LocalConfiguration` present, not deprecated | compose-ui `ui-android:1.9.1` class metadata (§2.3) |
| Compose BOM / Kotlin versions | `gradle/libs.versions.toml:3, 11` |
| `:core:model` is a leaf with JUnit | `core/model/build.gradle.kts` |
| `:core:experiment` api-depends on model | `core/experiment/build.gradle.kts` |
| Registry entry shape | `experiments/registry/.../ExperimentRegistry.kt:11-22` |
| P04 resolver pattern | `experiments/changedetection/.../ChangeDetectionProtocol.kt:72` |
| Binary64 values at 300/375/700/800 | computed with Python at writing time (§9.1/§9.2) |
