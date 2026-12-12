# P01 — Stroop Task (protocol 1.0.0, scoring 1.0.0)

## 1. Construct

Interference between automatic word reading and colour naming.

## 2. Operational definition

The Stroop delta is the median reaction time of valid incongruent trials minus the median
reaction time of valid congruent trials in the main block.

## 3. Theoretical basis

Reading a word is more automatic than naming its ink colour. An incongruent word competes
with the required colour response and slows it.

## 4. Primary source

Stroop, J. R. (1935). Studies of interference in serial verbal reactions.
*Journal of Experimental Psychology, 18*(6), 643–662.

## 5. Secondary sources

MacLeod, C. M. (1991). Half a century of research on the Stroop effect: An integrative
review. *Psychological Bulletin, 109*(2), 163–203.

## 6. Stimuli

Four Persian colour words: قرمز، آبی، سبز، زرد. Each is rendered in one of the four ink
colours. Congruent: word and ink match. Incongruent: word and ink differ.

## 7. Apparatus

Android device, face-up, at normal viewing distance. Stimulus font 76 sp, centred.
Response: four coloured buttons.

## 8. Design

Within-subject. 12 practice trials (6/6), 8 readiness trials (4/4), 120 main trials
(60 congruent / 60 incongruent). Maximum three consecutive trials of one condition across
the whole session. No identical word+ink tuple repeats immediately.

## 9. Trial sequence

Seeded generation (`Random(seed)`), full sequence built before the first trial. The seed
is stored with the session, so a session can be regenerated exactly.

## 10. Variables

Condition (congruent/incongruent); reaction time in ms; correctness; block; trial index.

## 11. Metrics

Accuracy (Wilson 95% CI), median RT per condition, Stroop delta with fixed-seed bootstrap
95% CI, median absolute deviation per condition, exclusion counts. See `docs/scoring.md`.

## 12. Scoring rules

Correct main-block responses with RT in [150, 3000] ms. Median is primary. Minimum 10
valid responses per condition for the delta. Bootstrap: 10,000 resamples, seed 20260101.

## 13. Exclusions

Incorrect responses (from RT analysis), RT < 150 ms, RT > 3000 ms, invalid responses,
practice and readiness trials.

## 14. Known reliability

Published test–retest reliability exists for the paradigm. This implementation and its
Persian stimuli have **not** been tested for reliability.

## 15. Known validity

Evidence level **L0**: a published paradigm is implemented. No independent validation.

## 16. Known moderators

Display refresh rate, device latency, age, reading fluency, color vision, language
proficiency, fatigue.

## 17. Limitations

One session does not establish a stable measure of cognitive control. Device timing
affects RT. The Persian implementation requires validation. Colour-blind users may be
unable to perform the task reliably.

## 18. Target population

Adults 18 years and older.

## 19. Protocol version

`1.0.0`, hash stored on every session.

## 20. Changelog

- 1.0.0 — initial implementation (M1).
