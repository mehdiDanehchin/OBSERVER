# P02 — Visual search (feature search)

Version 1.0.0 · Scoring 1.0.0 · Domain: perception · Status: L0 (implemented, not
independently validated)

## Paradigm

A target is a red circle. Distractors are green circles. In each trial a group of circles
appears; the participant decides whether the red target is present. This is a
single-feature (colour) search task.

Published basis: Treisman & Gelade (1980) feature-integration theory; Treisman & Souther
(1985) search asymmetry; Wolfe (1994) guided search. Feature search usually gives shallow
present slopes; absent trials often have steeper slopes because the whole array must be
checked. This implementation does not test a theory of attention and one session is not a
stable trait measure.

## Design

| Block | Trials |
|---|---|
| Practice | 8 (4 present, 4 absent) |
| Readiness | 4 (2 present, 2 absent) |
| Main | 120 (60 present, 60 absent) |

Main set sizes: 6, 12 and 18 items. Each condition × set size cell has 20 trials. Condition
runs are limited to 3. Positions come from a fixed 6×4 grid; the slot shuffle uses the
session seed. Practice and readiness use sizes 6, 12 and 18 with a smaller count.

Stimuli: red (`#E5484D`) target, green (`#22C55E`) distractors, circle radius
approximately 3.2% of the shorter screen side, fixed grid positions. Background follows the
app theme.

Response: two buttons, present and absent. Timing starts at the frame callback after the
array is drawn and stops at pointer-down. Every trial is stored immediately with its raw
layout string.

## Scoring

Denominators are not shared:

- Accuracy denominator: every presented main trial (120 in a full session). Correct
  responses are counted even when their reaction time is outside the window.
- Reaction-time denominator: main trials that are valid, correct, carry a readable layout
  and fall inside 200–4000 ms. The results screen shows this count as valid
  reaction-time trials.

The exclusion counts and the valid count add up to the presented main trials. Each main
response is counted once, in this order: invalid, incorrect, missing layout, too fast,
too slow, valid.

- Accuracy = correct / all main trials, with a 95% Wilson interval.
- Reaction time window: 200–4000 ms. Incorrect, invalid, too fast and too slow responses
  are excluded from RT analysis and counted.
- Median RT is reported per condition and per condition × set-size cell.
- Slope = ordinary least-squares slope of cell median RT on set size, in ms/item. It is
  reported only when every cell has at least 10 valid responses.
- A 95% bootstrap interval (1000 resamples, fixed seed 12345) is reported for each slope.
- A missing or unreadable stimulus payload is counted and excluded; it is never guessed.

These are descriptive session metrics. They are not diagnostic, not an IQ measure and not
a validated index of attention.

## Known limitations

- Persian instructions and stimulus colours are not validated with participants.
- Screen size, item spacing and refresh rate affect RT.
- Only feature search is measured; conjunction search is not.
- The slope needs large samples to be stable; one session is not enough.
