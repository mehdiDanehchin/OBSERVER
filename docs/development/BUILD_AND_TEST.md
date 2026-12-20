# Build and Test

> [!NOTE]
> These commands are verified on the development machine and the local release gate. On a fresh
> machine, create `local.properties` with your Android SDK path; never commit it.

## Prerequisites

- JDK 17
- Android SDK platform 36 (compileSdk/targetSdk 36)
- Gradle wrapper 9.4.1 (included)
- An Android emulator/device only for `connectedDebugAndroidTest`

## Commands

```bash
./gradlew test                              # JVM unit tests
./gradlew :app:assembleDebug                # debug APK
./gradlew :app:lintDebug                    # Android lint
./gradlew :app:connectedDebugAndroidTest    # requires emulator/device
```

The repository configures `repo.huaweicloud.com` as a first Maven mirror because the original
development network returned 404 for `dl.google.com`. If that mirror is unreachable on your
network, adjust repository ordering in `settings.gradle.kts`.

## Current public-release verification (2026-12-20)

| Check | Command | Result |
|---|---|---|
| JVM tests | `./gradlew test` | 367 tests in 40 suites, 0 failures, 0 errors, 0 skipped |
| Debug APK | `./gradlew :app:assembleDebug` | BUILD SUCCESSFUL |
| Android lint | `./gradlew :app:lintDebug` | 0 errors, 15 warnings |
| P04 module tests | `./gradlew :experiments:changedetection:test` | 32 tests, 0 failures |
| Full build/lint/test gate | `./gradlew test :app:assembleDebug :app:lintDebug --no-daemon` | BUILD SUCCESSFUL (2m 4s) |
| App launch | install + `am start` on `Test_emu` | launched; no crash in inspected logcat |

Lint warnings are dependency/version hygiene (`GradleDependency`, `NewerVersionAvailable`,
`UseTomlInstead`, `OldTargetApi`, `ObsoleteSdkInt`), not code errors.

## Not covered by these checks

- The full instrumented/Compose test suite requires an emulator and was not re-run in the final
  public-release gate.
- No photodiode/high-speed-camera timing validation exists.
- Passing tests do not establish scientific validity; see
  [`docs/scientific-methodology/SCIENTIFIC_STATUS.md`](../scientific-methodology/SCIENTIFIC_STATUS.md).

## Continuous integration

`.github/workflows/ci.yml` runs on pushes and pull requests to `main`: JDK 17 setup, Gradle setup,
`./gradlew test`, debug assembly, lint and test-report upload. It uses GitHub-hosted Ubuntu and
standard `actions/*`/`gradle/actions/*` actions with read-only `contents` permission. Instrumented
tests are not part of CI.
