# Release and Versioning Policy

Status date: 2026-12-20

> [!IMPORTANT]
> Application, protocol, scoring, database and protocol-hash identities are separate. An
> application release must not silently change the meaning of historical sessions or scientific
> parameters.

## Version identities

| Identity | Owner | Example | Rule |
|---|---|---|---|
| Application version | `app/build.gradle.kts` | `0.1.0` | SemVer-style for app/UI/engineering releases. |
| Protocol version | Each experiment module | P01 1.0.0, P04 1.1.0 | Bump for any change to trial design, counts, stimuli, timing, randomization, instructions affecting measurement, or hashed parameters. |
| Scoring version | `ScoringPolicy` per protocol | 1.0.0 | Bump for formula, exclusion, denominator, threshold or interval changes. |
| Database schema version | Room | v2 | Migration required; no destructive migration configured. |
| Protocol hash | `ProtocolHasher` | P04 `76de90a4…` | Canonical identity of design/scoring parameters; pinned by golden-hash tests. |
| App/package identity | `com.observer` | — | Package change is a breaking compatibility change. |

## Initial public release

- **Application version:** `0.1.0` (matches `versionName`; `versionCode 1`).
- **Release label:** initial public source release, **not stable**, **not scientifically validated**.
- **Evidence level:** L0.
- **License:** none selected; all rights reserved beyond GitHub terms; third-party licenses retained.
- **Binary artifacts:** no signed APK/AAB is published by this repository release.

## Change rules

1. A protocol change requires an approved scientific decision, a protocol version bump, a hash
   update, tests and a historical-session compatibility note.
2. A scoring change requires a scoring version bump and updated golden/regression tests.
3. A schema change requires a Room migration, migration tests and a compatibility note.
4. Historical sessions retain their stored protocol/scoring/app versions and hashes; they must not be
   re-labelled or silently re-scored under a different protocol.
5. Existing sessions with a different protocol hash must not be resumed under the new protocol
   without an explicit compatibility path (`RunnerViewModel` rejects hash mismatch).
6. Do not rewrite Git history or force-push to change released identities.
7. Do not add a license without owner approval.
8. Do not describe an application release as a scientific validation milestone.

## Release checklist

- [ ] Scientific status and unresolved critical findings disclosed.
- [ ] No secrets, participant data, database backups, signing files or machine-specific paths.
- [ ] Unit tests, debug build and lint pass.
- [ ] Protocol/scoring/database versions unchanged unless separately approved.
- [ ] Changelog updated and historical compatibility noted.
- [ ] Public repository visibility and branch verified after push.
