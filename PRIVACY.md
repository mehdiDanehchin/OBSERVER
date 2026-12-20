# Privacy

> [!NOTE]
> OBSERVER is offline-first: the Android manifest declares no `INTERNET` permission, contains no
> analytics or advertising SDK, and has Android backup disabled.

> [!WARNING]
> Exported CSV/JSON files contain raw responses and device/session metadata. Treat exports as
> potentially identifying research data and never publish participant exports or databases.

OBSERVER is an offline-first Android application. This document describes the data behaviour of
the source in this repository.

## What the app stores

- Onboarding/consent: the accepted consent version and UTC acceptance timestamp, stored locally.
- Experiment sessions: protocol and scoring versions, protocol hash, application version, random
  seed, timestamps, session status, trial responses, reaction times, stimulus payloads and
  session events.
- Device profile: manufacturer, model, Android API level, display refresh rate, locale, font
  scale and screen dimensions.
- Preferences: language and theme choice.

Data are stored in a local Room database and local DataStore. The manifest declares no `INTERNET`
permission; the app does not transmit data to a server, and contains no analytics or advertising
SDK. Android backup is disabled (`allowBackup="false"`).

## Export and deletion

- CSV/JSON export is initiated by the user from a session's results screen and shared through
  Android's share sheet. Exported files are written to the app cache and include raw responses and
  device/session metadata; treat them as potentially identifying research data.
- A session can be deleted from its results screen; deletion is local and irreversible.
- Uninstalling the app removes its local data.

## Consent and research use

The onboarding screen explains that participation is voluntary and that data stay on the device
unless the user exports them. The app is not a medical, diagnostic, IQ or personality assessment.

Before using the app in a study, the study team must obtain the ethics/consent approvals required
in its setting and provide participants with an appropriate information sheet and withdrawal
process. The current app does not implement a full consent text, a user-facing withdrawal/erase-all
flow, separate optional research-data-donation consent, or an age gate.

## Repository data

No participant database, database backup, export file, screenshot evidence set, or local audit
report is included in this repository. Test data in the repository are synthetic fixtures.
