# Security Policy

> [!IMPORTANT]
> OBSERVER is a pre-release research prototype. Never attach participant data, `observer.db`
> databases, exports, keystores or credentials to an issue, pull request or discussion.

## Status

OBSERVER is a pre-release research prototype. There is no supported stable release; security
fixes are applied to the `master` branch.

## Reporting a vulnerability

Please report security or privacy issues privately using GitHub's **Report a vulnerability**
feature for this repository (Security → Advisories). Do not open a public issue that contains
participant data, database contents, export files, access tokens, credentials or other sensitive
information.

Include:

- a short description of the issue and its impact;
- the affected file, screen or version;
- minimal reproduction steps;
- any suggested fix.

## Scope and data handling

- The Android application is offline-first and has no `INTERNET` permission, no analytics and no
  advertising libraries.
- Application data are stored locally in Room/DataStore; exports are user-initiated through
  Android's share mechanism.
- Never attach a real participant database (`observer.db`), database backup, CSV/JSON export,
  signing key or `local.properties` to an issue, pull request or discussion. Use synthetic data.
- Do not include personal information about participants in reports.

## Secrets and build files

- `local.properties`, keystores, APK/AAB artifacts, build outputs, IDE state and logs are ignored by
  Git and must not be committed.
- The repository contains no signing keys, API keys, tokens or credentials.
