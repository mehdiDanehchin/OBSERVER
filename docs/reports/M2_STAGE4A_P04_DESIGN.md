# M2 Stage 4A — P04 change detection (design only)

Status: design complete; implementation not started. Awaiting review and approval.

## Deliverables

- Scientific design and protocol specification: `docs/protocols/P04_CHANGE_DETECTION.md`
- Architecture decisions: `docs/adr/0008-p04-change-detection.md`

## Summary

P04 is a whole-display visual working memory change detection task (Phillips, 1974;
Luck & Vogel, 1997; Cowan, 2001). It uses coloured squares on the shared 6 × 4 grid,
set sizes 4/6/8, 12 practice, 8 readiness and 120 main trials, 250 ms encoding,
1000 ms retention, and a test array shown until response. It is registered in the
memory domain as experiment id `P04`.

Scoring includes accuracy overall and by set size, reaction time for correct responses,
sensitivity and bias (`d′`, `c`), and an optional Cowan's K with stated assumptions.
Practice and readiness trials are excluded. Raw payloads store both arrays.

## Open questions

1. Whether K is shown by default or behind an advanced-metrics toggle.
2. Whether the test array has a maximum duration.
3. Whether shape redundancy is added for colour-blind accessibility.
4. Whether the set-size set should be 4/6/8 or an alternative.

## Compatibility

No change to P01–P03. No database migration. No implementation code added.
EOF