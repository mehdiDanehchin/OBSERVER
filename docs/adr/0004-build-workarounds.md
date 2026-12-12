# ADR 0004 — Build repository mirror and SDK pinning

## Context

On this network, Google Maven (`dl.google.com`) does not serve artifacts. The original
template also pinned Compose/AndroidX versions that require compileSdk 37, while only
SDK 36 is installed locally.

## Decision

- Add `https://repo.huaweicloud.com/repository/maven/` as the first repository in
  `settings.gradle.kts` (plugin and dependency resolution).
- Pin Compose BOM `2025.09.00`, core-ktx `1.17.0`, activity-compose `1.10.1`,
  lifecycle `2.9.4`, navigation `2.9.5`, Room `2.8.5`, DataStore `1.1.7`,
  KSP `2.3.15`.
- Keep `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26` (documented deviation from the
  specification's initial 35).

## Consequences

- The project builds on this machine and on CI with the same mirror.
- The mirror is a third-party dependency; if it disappears the build must move to
  another mirror or a reachable Google Maven.
- Versions are older than the newest available and must be upgraded deliberately with
  a matching SDK update.
