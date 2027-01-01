# Phase 3.6 single-knob paired test preregistration

Date: 2026-12-30 08:23 TST
Status: written before running the candidate arm.
Scope: Phase 3.6 only. No Phase 4, no broader Phase 3.7 work, no jar rebuild, no source edits.

## Candidate and control

- Frozen jar (unchanged): `dist/rw-commander.jar`
- Expected SHA-256: `98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8`
- Control: frozen jar defaults, `economy.buildReserveFactor=1.0`, using the existing
  Phase 3.6 50-seed active arm (`PHASE36_ECONOMY_LARGE_BATCH1_RESULTS.json` through
  `PHASE36_ECONOMY_LARGE_BATCH3_RESULTS.json`; same jar hash, 50 seeds, both target teams,
  100 active matches).
- Candidate: identical frozen jar with runtime scoring override only:
  `-Drwcommander.scoringConfig=dev-tests/rwcommander-scoring.brf0.properties`
  (copy of the shipped resource with only `economy.buildReserveFactor=0.0` changed).
- Unchanged knobs: `economy.baseReserveFactor=0.5`, `economy.defendDrawFactor=1.5`,
  `economy.healthyFactor=1.0`, `economy.minQuality=0.20`,
  `economy.defaultReferenceCost=500`, `economy.minScoringFactor=0.35`,
  `switch.replaceFixedGap=false`, `switch.margin=0.20`.
- The defer-reason string in the jar is not modified.
- Observer remains the prior 100-match no-order control; the knob does not affect it and
  it is not rerun.

## Match matrix

- Map: `[p3]King of the Middle_spectator_1v1 (2AI).tmx` only.
- Seeds: `20270001`-`20270050`, both target teams 1 and 2.
- 100 active candidate matches; 100 matched control pairs by seed and target team.
- Tick cap 36,000; tick interval 480; AI difficulty Impossible; same headless runner.
- Jar hash verified before and after the candidate run.
- Guardrail: 0 failed orders / 0 errors in every match.

## Outcomes and definitions

- **Decided**: result is WIN or LOSS; UNKNOWN (tick limit with no defeat line) is excluded.
- **Decided win rate**: wins / (wins + losses).
- **Win share**: wins / 100.
- **Paired win-rate difference** (primary): candidate decided win rate minus control
  decided win rate, paired by (seed, targetTeam). A pair contributes to the decided-rate
  calculation only when the arm has a decided outcome; the paired bootstrap resamples the
  100 (seed, targetTeam) pairs and recomputes each arm's decided rate within the resample.
- **Paired win-share difference** (secondary): candidate win share minus control win share
  over all 100 pairs.
- **CIs**: 95% Wilson for each arm's decided rate and win share; 95% paired percentile
  bootstrap (10,000 resamples, fixed seed 20261230) for differences.
- **Paired tests**: exact McNemar on win vs non-win indicators, and exact McNemar on
  win/loss among pairs decided in both arms; Fisher exact on arm 2x2 tables.
- **Mechanism metrics**: accepted economy orders and credits, deferred events, recovered and
  lost episodes, decisions with any deferral ending in HOLD, L1_HOLD, L2 hold, and average
  duration. Definitions follow `analyze_economy_throughput.py`.

## Predefined decision rule

1. **Adopt only if mechanism improvement is material AND non-inferiority passes.**
2. **Material mechanism improvement** means both:
   - accepted economy orders increase by at least 5% (>=27 of 542) or accepted economy
     credits increase by at least 5% (>=16,423 of 328,450); and
   - lost episodes decrease by at least 5% (>=4 of 65) or deferred events decrease by at
     least 5% (>=22 of 427).
   Additionally there must be no increase in L1_HOLD percentage, no increase in L2 hold
   percentage, and 0 failed orders / 0 errors.
3. **Non-inferiority** means the lower 95% CI bound of the paired decided win-rate
   difference is no worse than -5.0 percentage points. The paired win-share difference
   lower bound is also required to be no worse than -5.0 percentage points as a robustness
   check.
4. If the mechanism improvement is only 3-5 unlocked events or otherwise immaterial, do
   not adopt. Report that the bottleneck is low credits/income and recommend the next
   investigation into HOLD-after-deferral and income.
5. No matches are excluded; any failed order or error is reported and blocks adoption.
