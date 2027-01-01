# Phase 3.6 Block 3 — Economy Quality and Reserve Policy Report

Date: 2026-12-29  
Repo: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier`

## Result

The economy-quality and build/production reserve policy is implemented, wired into option generation, validation, execution, scoring, journals, and reports, and verified with probes, the full regression suite, and an official 24-match benchmark.

**Final jar:** `dist/rw-commander.jar`  
**SHA-256:** `98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8`  
**Size:** 45,427,268 bytes

## Behavior

Everything is computed from the fog-legal `ObservationSnapshot` only: current balances, observed live production, and the known cost of the cheapest currently legal build/produce action. No unseen enemy or hidden map information is read.

- Reference cost = cheapest positive cost among currently legal, available, non-queued build/produce actions; falls back to `economy.defaultReferenceCost=500` when none is exposed.
- Construction reserve = `(economy.baseReserveFactor + economy.buildReserveFactor) * reference` = `(0.5 + 1.0) * 500 = 750` at defaults.
- Defense reserve = `max(0, constructionReserve - economy.defendDrawFactor * reference)` = 0 at defaults; used when the category is defense or the base is under attack.
- Effective reserve = construction reserve normally, defense reserve under attack / for defense.
- Quality = `clamp01((balance - effectiveReserve) / (reference * economy.healthyFactor))`.
- Levels: `critical` at quality <= 0, `low` at `0 < quality < 0.20`, `healthy` at `quality >= 0.20`.
- Expansion and production are deferred when quality `< economy.minQuality` (0.20), unless the option is a defense option. Reserve maps are re-checked by `Validator` and `ActionExecutor` against fresh balances.
- Expand/produce factor scores use `max(economy.minScoringFactor, quality)` = at least 0.35.
- All thresholds are configurable via `economy.*` keys in `rw-commander-mod/assets/rwcommander-scoring.properties` or a scoring properties override.
- The shipped resource keeps `switch.replaceFixedGap=false`, `switch.margin=0.20`; library defaults in `ScoringConfig` remain unchanged. `LocalOrderOdds` stays at 0.75 and the ONNX focus path remains active.

## Evidence in journals and reports

`DecisionJournal` records economy fields per decision; `PerformanceReport` prints an "Economy quality and reserve policy" section with the policy line, assessment count, quality mean/min/max, healthy/low/critical counts, deferred expansion/production counts, last quality/level/reserve/spendable/income/burn, and last defer reason.

Across the 12 active matches of the official benchmark:

- 228 assessments: 166 healthy, 8 low, 54 critical
- 70 deferred expansions, 69 deferred production decisions
- 0 failed orders, 0 errors

Across the 12 observer matches:

- 471 assessments: 383 healthy, 29 low, 59 critical
- 104 deferred expansions, 106 deferred production decisions
- 0 failed orders, 0 errors

## Tests

- Build: passed.
- Phase 3.5 probe: **66/66 passed**.
- Phase 3.6 probe: **27/27 passed**.
- Full regression: **123/123 passed**, `ALL CHECKS PASSED`.
- Phase 3.6 probe coverage includes reserve arithmetic (base + build), healthy/low/critical levels, defense/base-under-attack reserve draw, category reserve selection, affordability below reserve, quality scaling and deferral, threshold override, journal and report fields, and the shipped scoring asset.

## Benchmark

Official 24-match run on `[p3]King of the Middle_spectator_1v1 (2AI).tmx` only, seeds `20290101`–`20290106`, both target teams, 36,000-tick cap:

- **Active:** 8W/3L/1U = **72.7% decided** (8/11), 66.7% win share; targetTeam 1 4W/2L, targetTeam 2 4W/1L/1U; L1_HOLD 31/228 = 13.60%; L2 hold 8/228 = 3.51%; average 8,790.0 ticks; 0 failed orders / 0 errors.
- **Observer:** 2W/7L/3U; L1_HOLD 87/471 = 18.47%; L2 hold 29/471 = 6.16%; 0 failed orders / 0 errors.
- Active 8/11 vs the frozen prior 75/94 baseline: Fisher exact p = 0.695. The engine global seed is uncontrolled, so this is descriptive only; the sample is small and does not precisely estimate the economy gate's causal effect.

Raw files: `PHASE36_ECONOMY_BENCHMARK_REPORT.md`, `PHASE36_ECONOMY_RESULTS.json`, `PHASE36_ECONOMY_BENCHMARK_RUN.txt`.

## Deliberately unchanged

- No RWX changes.
- No playtest-jar deployment.
- No `api.commands` use to bypass `api.ai.submitActions`.
- No test expectations disabled or rewritten.
- ONNX focus model path kept because it is active.
- `LocalOrderOdds` attack power ratio kept at 0.75.
- Phase 4 not started.

## Addendum — 50-seed large-sample confirmation (2026-12-29)

See `PHASE36_ECONOMY_LARGE_BENCHMARK_REPORT.md` for the full report. Frozen jar SHA-256 `98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8`.

- Active, 100 matches (50 seeds x both target teams): **73W/26L/1U = 73.74% decided** (73/99; 95% CI 64.30-81.40%), win share 73.00% (95% CI 63.57-80.73%), 0 failed orders / 0 errors.
- Observer, 100 matches, no orders: **28W/30L/42U = 48.28% decided** (28/58; 95% CI 35.93-60.84%), 0 failed orders / 0 errors.
- Compared with the previous 50-seed active baseline 75/94 = 79.79% (95% CI 70.57-86.66%): 79.79% is inside the new CI, Fisher exact p = 0.395. **New baseline recorded: active 73.74% decided (95% CI 64.30-81.40%), observer 48.28% decided (95% CI 35.93-60.84%)** on frozen jar `98fc934a...`.
- The 24-match run's 70 deferred expansions and 69 deferred productions were followed by 0 later accepted same-family orders. In the 100-match active run, 243 expansions and 184 productions were deferred; 23 (9.5%) and 18 (9.8%) were followed by later accepted same-family orders.
- Raw deferral/loss association (active n=99): Fisher p = 0.00091 for any deferral; Mann-Whitney p = 0.00119 for deferral count; p = 0.00042 for mean quality. Losses were much longer (p = 8.2e-6) and had more decisions (p = 3.3e-6); after adjusting for log(decisions), deferral rate (p = 0.43), any deferral (p = 0.24), and quality (p = 0.071) were not significant. Causality is not established; observer showed no association.
- The frozen jar's deferral reason string can read `quality X < min Y` when the actual blocker was reserve affordability at quality >= min. Counts are unaffected.
