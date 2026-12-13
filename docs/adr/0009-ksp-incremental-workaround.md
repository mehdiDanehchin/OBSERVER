# ADR 0009 — Disable KSP incremental processing for `:core:database`

## Context

`:app:assembleDebug` failed at `:core:database:kspDebugKotlin` with:

```
java.lang.IllegalStateException: Number of loaded files in snapshots differs
  at org.jetbrains.kotlin.gradle.internal.kapt.incremental.ClasspathSnapshot.diff(ClasspathSnapshot.kt:81)
  at com.google.devtools.ksp.gradle.KspSubpluginKt.findClasspathChanges(KspSubplugin.kt:418)
  at com.google.devtools.ksp.gradle.KspSubpluginKt.getCPChanges(KspSubplugin.kt:452)
  at com.google.devtools.ksp.gradle.KspAATask.execute(KspAATask.kt:152)
```

KSP2 (2.3.15) keeps a classpath structure snapshot in `build/kspCaches/<variant>/`.
The module's own generated classes directory (`build/generated/ksp/<variant>/classes`)
is part of the KSP compile classpath, because processors must be able to reference
already-generated classes, and it is also a declared task output.

When the task is not up to date, Gradle removes stale task outputs after the input
fingerprint has been captured. The classpath structure therefore changes between
fingerprinting and execution, so the number of snapshot files differs from the number
stored in the cache (observed both 26 vs 25 and 25 vs 26). `ClasspathSnapshot.diff`
asserts that the two counts are equal and throws. The throw happens before
`writeToCache()`, so the cache is never repaired and every later build fails the same
way. Deleting `build/kspCaches` only helps for the single run that follows: the next
run hits the mismatch again.

## Decision

- Set `ksp.incremental=false` in the root `gradle.properties`.
- Only `:core:database` applies the KSP plugin, so the property is effectively scoped
  to that module's `kspDebugKotlin` / `kspReleaseKotlin` tasks.
- No Gradle, Kotlin, KSP, AGP or dependency versions were changed. No source file,
  test or scientific logic was changed.
- `incremental=false` skips `getCPChanges` entirely (`KspAATask.kt:149`), which removes
  the failing path; KSP still runs a full, correct processing pass on every build.

## Consequences

- `:core:database` KSP processing is no longer incremental: a full Room pass runs
  whenever the task executes (about 2–4 s for this module's five main source files).
- Verified paths: clean build, repeated build (up-to-date), `--no-configuration-cache`,
  and an incremental source change. All succeed and produce the same APK.
- Remove the property once KSP no longer lists the generated classes directory as both
  an input and an output of the same task.
