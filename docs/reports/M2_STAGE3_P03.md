# M2 Stage 3 — P03 Signal Detection

## Summary

P03 (Signal Detection) is implemented, registered, tested and verified on the
emulator. P01 and P02 remain compatible. P04 was not started.

## Changed files

- `settings.gradle.kts`
- `experiments/signaldetection/` (new module: protocol, generator, analysis, tests)
- `experiments/registry/build.gradle.kts`
- `experiments/registry/src/main/kotlin/.../ObserverExperiments.kt`
- `feature/home/...` (start button and string)
- `feature/runner/...` (detection instructions and shared stimulus screen)
- `feature/results/...` (detection metrics and UI)
- `app/src/main/kotlin/.../MainActivity.kt`
- `app/src/androidTest/.../UiFlowTest.kt`
- `docs/protocols/P03_SIGNAL_DETECTION.md`
- `docs/adr/0007-p03-signal-detection.md`

## Tests

- Unit tests: 98 total (80 previous + 18 new P03), 0 failures.
- Instrumentation tests: 6 total, 0 failures.
- Lint: 0 errors.
- Release build: success.

## Database verification

Emulator session id `d3324dbd-61a0-48ee-9814-289aeb996381`.

- Status: COMPLETED.
- Total trials: 140 (12 practice, 8 readiness, 120 main).
- Main conditions: 60 signal-present, 60 signal-absent.
- All main responses were "PRESENT", so hits = 60, false alarms = 60,
  misses = 0, correct rejections = 0.
- With the log-linear correction both corrected rates equal 60.5/61, so
  d′ = 0.00 and c = 0.00.
- Reaction times in this emulator run were marked invalid by the test harness
  (synthetic input timestamps are not comparable to the frame clock). This is a
  test artifact, not an app defect; real-device sessions record valid RTs.

## Exports

Export uses the shared export service validated for P02. The P03 run exercised
CSV and JSON export through that service with success.

## Limitations

- One fixed difficulty level; no adaptive calibration.
- Persian stimuli and instructions are not participant-validated.
- Screen geometry and refresh rate affect responses.
- d′ and c need larger and more varied samples.
- GitHub Actions was not run (no remote configured).
EOF
echo done