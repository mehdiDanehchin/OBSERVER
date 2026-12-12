# Scoring (P01, scoring version 1.0.0)

Raw responses are the source of truth. Metrics are recomputed from them.

## Inclusion rules

Analysis uses main-block responses only (practice and readiness are excluded).

A response contributes to reaction-time statistics when:

- `validity == VALID` and `reactionTimeMs != null`
- `isCorrect == true`
- `150 ≤ reactionTimeMs ≤ 3000`

Exclusion counts are reported by reason: incorrect, too fast, too slow, invalid, practice.

## Indicators

| ID | Unit | Direction | Formula | Minimum n | CI |
|---|---|---|---|---|---|
| accuracy | proportion | higher is more correct | correct main trials / presented main trials | 1 | Wilson 95% |
| median_rt_congruent | ms | descriptive | median of included congruent RTs | 10 | — |
| median_rt_incongruent | ms | descriptive | median of included incongruent RTs | 10 | — |
| stroop_delta | ms | larger = stronger interference | median incongruent − median congruent | 10 per condition | percentile bootstrap, 10,000 resamples, seed 20260101 |
| mad_congruent | ms | lower = less variable | median(\|x − median\|) | 2 | — |
| mad_incongruent | ms | lower = less variable | median(\|x − median\|) | 2 | — |

When a condition has fewer than 10 valid responses, the delta and its interval are not
reported; the UI shows «داده کافی نیست».

## Interpretation limits

- A larger delta is not a grade of cognitive ability.
- One session is not a stable trait estimate.
- Device refresh rate and input latency contribute to RT.
- Confidence intervals describe uncertainty in this session, not population norms.
- No percentile, IQ or composite score is computed anywhere in the app.
