# Contributing to OBSERVER

OBSERVER is an early-stage research application. Contributions are welcome when they preserve the
project's scientific, privacy and historical-data guarantees.

> [!WARNING]
> Do not change experiment protocols, scoring, timing, randomization, stimuli, stimulus geometry,
> database schema or historical session interpretation without an approved scientific decision and
> a protocol/scoring version bump. If a change could affect experimental meaning, stop and open an
> issue/decision record instead.

> [!IMPORTANT]
> Never commit participant data, `observer.db`, database backups, CSV/JSON exports, signing keys,
> `local.properties`, API keys, tokens or personal information. Use synthetic fixtures only.

## Before contributing

1. Read [`SCIENTIFIC_STATUS.md`](SCIENTIFIC_STATUS.md) and
   [`docs/scientific-methodology/SCIENTIFIC_STATUS.md`](docs/scientific-methodology/SCIENTIFIC_STATUS.md).
2. Read [`ARCHITECTURE.md`](ARCHITECTURE.md) and the relevant protocol in `docs/protocols/`.
3. Check the current branch (`main`) and open an issue for significant changes.

## Development workflow

```bash
./gradlew test
./gradlew :app:assembleDebug
./gradlew :app:lintDebug
```

- Use JDK 17 and Android SDK platform 36.
- Keep `:core:model`, `:core:protocol`, `:core:experiment` and `:core:measurement` free of Android
  and Compose dependencies.
- Preserve Persian RTL and English LTR resource parity; update both `values/` and `values-en/`
  strings and run `ResourceParityTest`.
- Preserve font scaling, dark/light theme behaviour and accessibility semantics.
- Keep active experimental presentation stable; do not change stimulus geometry or timing as part of
  unrelated engineering work.
- Add or update JVM tests for changed logic; add Compose/instrumented tests where UI behaviour
  changes and an emulator is available.
- Keep documentation accurate: distinguish engineering verification from scientific validation.

## Pull requests

- Keep changes focused and reviewable; avoid unrelated refactors or formatting churn.
- Describe what changed, why, how it was verified, and any scientific/version impact.
- Update `CHANGELOG.md` for user-visible engineering changes.
- Do not claim validation, reliability, norms or diagnostic utility.
- Do not add a license to the project; licensing is an owner decision.

## Reporting issues

Use GitHub Issues for non-sensitive bugs and documentation problems. Report security/privacy issues
privately as described in [`SECURITY.md`](SECURITY.md). Do not attach real session databases or
exports to any issue.
