# P03 — Signal detection

Version 1.0.0 · Scoring 1.0.0 · Domain: perception · Status: L0 (implemented, not
independently validated)

## 1. Exact paradigm

A yes/no detection task. Each trial shows a fixed array of 12 green circles. On a
signal-present trial one of the circles is red. On a signal-absent trial all
circles are green. The participant answers "signal present" or "signal absent".

## 2. Signal and noise definitions

- Signal: one red circle (`#E5484D`) among the array.
- Noise: green circles (`#22C55E`), 12 per trial.
- Display: fixed 6×4 slot grid, same geometry as P02.

## 3. Signal-present and signal-absent distributions

- Main block: 60 signal-present and 60 signal-absent trials.
- Practice: 6 present and 6 absent.
- Readiness: 4 present and 4 absent.
- Condition runs are limited to 3.

## 4. Stimulus duration and inter-trial timing

The array stays on screen until the participant responds. Reaction time is measured
from the frame callback after the array is drawn to pointer-down. Responses outside
200–4000 ms are counted as exclusions.

## 5. Difficulty calibration

No adaptive staircase is used. Signal strength is fixed (one red target among 12
green items). The fixed level is intended to avoid floor and ceiling performance;
it is not calibrated to a target accuracy.

## 6. Practice, readiness and main counts

| Block | Trials |
|---|---|
| Practice | 12 (6 present, 6 absent) |
| Readiness | 8 (4 present, 4 absent) |
| Main | 120 (60 present, 60 absent) |

## 7. Randomization and reproducibility

Generation is deterministic from the session seed. Conditions are balanced and
shuffled with no run longer than 3. Slot positions come from the fixed 6×4 grid
shuffled with the session seed. The full layout is stored with each response.

## 8. Response mapping and response window

- Answer "PRESENT" for a signal-present decision.
- Answer "ABSENT" for a signal-absent decision.
- Correct answer equals the trial condition.
- Reaction-time window: 200–4000 ms.

## 9. Exclusion criteria

Invalid (negative reaction time), too fast (<200 ms), too slow (>4000 ms),
missing or unreadable payload, and practice trials are counted and excluded from
the SDT rates. Signal detection errors (misses and false alarms) are not
exclusions; they are the outcome of interest.

## 10. Minimum valid sample

At least 20 valid trials are required in each condition. If either condition has
fewer, `d′`, `c` and their intervals are not reported.

## 11. Scoring formulas and limits

- Hits (H): present trials answered present.
- Misses (M): present trials answered absent.
- False alarms (FA): absent trials answered present.
- Correct rejections (CR): absent trials answered absent.
- Hit rate = H / valid present trials.
- False-alarm rate = FA / valid absent trials.
- Miss rate = M / valid present trials.
- Correct-rejection rate = CR / valid absent trials.
- Rates use the log-linear correction (Hautus, 1995): HR = (H + 0.5) / (Np + 1),
  FAR = (FA + 0.5) / (Na + 1).
- d′ = z(HR) − z(FAR).
- c = −(z(HR) + z(FAR)) / 2.
- Wilson intervals are reported for each rate.
- A percentile bootstrap interval (1000 resamples, fixed seed 424242) is reported
  for d′ and c.
- Sensitivity (d′) and response bias (c) are reported separately.
- No composite cognitive score is produced.

These are descriptive session metrics. They are not diagnostic, not an IQ measure
and not a validated index of perception.

## 12. Scientific references

- Green, D. M., & Swets, J. A. (1966). Signal detection theory and psychophysics.
  Wiley.
- Macmillan, N. A., & Creelman, C. D. (2005). Detection theory: A user's guide
  (2nd ed.). Lawrence Erlbaum.
- Hautus, M. J. (1995). Corrections for extreme proportions and their biasing
  effects on estimated values of d'. Behavior Research Methods, Instruments, &
  Computers, 27(1), 46-51.
EOF
echo done