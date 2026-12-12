# Data dictionary

## experiment_sessions

| Column | Type | Meaning |
|---|---|---|
| sessionId | TEXT PK | UUID of the session |
| participantId | TEXT | Random local participant identifier |
| experimentId | TEXT | e.g. `P01` |
| protocolVersion | TEXT | Semantic protocol version |
| protocolHash | TEXT | SHA-256 of the canonical protocol |
| scoringVersion | TEXT | Scoring rules used |
| applicationVersion | TEXT | App version that wrote the record |
| randomSeed | INTEGER | Seed for trial generation |
| startedAtEpochMillis | INTEGER | UTC epoch ms |
| completedAtEpochMillis | INTEGER NULL | UTC epoch ms, null while unfinished |
| status | TEXT | `RUNNING`, `COMPLETED`, `ABORTED`, `INTERRUPTED` |
| totalMainTrials | INTEGER | Main-block trial count from the protocol |
| resumeCount | INTEGER | Number of resumes |
| timingQuality | TEXT | Refresh-rate label at session start |
| manufacturer, model | TEXT | Device identity |
| androidApi | INTEGER | API level |
| refreshRateHz | REAL | Display refresh rate |
| locale, fontScale | TEXT/REAL | App language (`fa-IR`/`en`) and font scale at session start |
| screenWidthPx, screenHeightPx | INTEGER | Display size in px |
| lastHeartbeatAtEpochMillis | INTEGER | Last write time |
| abortReason | TEXT NULL | Reason for abort |

## trial_responses

Append-only. Unique `(sessionId, trialIndex)`, foreign key to the session with cascade
delete.

| Column | Type | Meaning |
|---|---|---|
| id | INTEGER PK | Local row id |
| sessionId | TEXT FK | Session |
| trialIndex | INTEGER | Global trial index in the generated sequence |
| block | TEXT | `PRACTICE`, `READINESS`, `MAIN` |
| condition | TEXT | `CONGRUENT`, `INCONGRUENT` |
| stimulusWord | TEXT | Displayed word |
| stimulusInk | TEXT | Ink colour name (`RED`…) |
| correctAnswer | TEXT | Ink colour name |
| userAnswer | TEXT | Chosen colour name |
| isCorrect | INTEGER | Boolean |
| reactionTimeMs | REAL NULL | Null only for invalid responses |
| presentedAtNanos | INTEGER | Monotonic presentation timestamp |
| respondedAtNanos | INTEGER | Monotonic response timestamp |
| droppedFrames | INTEGER | Frames the display skipped while the stimulus was visible (diagnostic) |
| validity | TEXT | `VALID`, `INVALID` |
| invalidityReason | TEXT NULL | Reason |
| stimulusPayload | TEXT | Encoded search array for P02 (`v1|size=…|present=…|items=…`); empty for P01 |

Schema v2 adds `stimulusPayload` with default `''`. Migration 1→2 only adds the column.

## session_events

`id, sessionId, event, detail, atEpochMillis` — lifecycle events such as `resumed`.

## consent_records

`consentVersion` (PK), `acceptedAtEpochMillis`.

## Export columns (CSV)

Stable order: `session_id, trial_index, block, condition, stimulus_word, stimulus_ink,
correct_answer, user_answer, is_correct, reaction_time_ms, presented_at_nanos,
responded_at_nanos, dropped_frames, validity, invalidity_reason, stimulus_payload`.

Encoding: UTF-8 with BOM, one row per trial. JSON export includes session metadata,
protocol/scoring versions, device profile and all responses.
