# Phase 3.6 Economy Gate — 50-Seed Large Benchmark Report

Date: 2026-12-29
Frozen jar: `dist/rw-commander.jar`
SHA-256: `98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8`

All 200 benchmark run directories under `dev-tests/ab-runs/` contained a copy of the same jar:
`find dev-tests/ab-runs -path '*/mods/units/rw-commander.jar' -print0 | xargs -0 sha256sum`
returned 200 occurrences of `98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8`.
`dist/rw-commander.jar` has the same hash.

## Setup

- Map: `[p3]King of the Middle_spectator_1v1 (2AI).tmx` only.
- Seeds: `20270001`-`20270050`, both target teams 1 and 2, two arms: **active** (orders submitted)
  and **observer** (no orders submitted).
- 200 matches = 100 active + 100 observer; 36,000-tick cap.
- Batches:
  - `PHASE36_ECONOMY_LARGE_BATCH1_RESULTS.json` (seeds 20270001-20270017): 68 matches
  - `PHASE36_ECONOMY_LARGE_BATCH2_RESULTS.json` (seeds 20270018-20270034): 68 matches
  - `PHASE36_ECONOMY_LARGE_BATCH3_RESULTS.json` (seeds 20270035-20270050): 64 matches
- Raw journals/logs: `dev-tests/ab-runs/bench-kingmiddle-*`

## Results

Definitions: `decided` = WIN + LOSS, excluding UNKNOWN (tick limit with no defeat line).
`win share` = WIN / all matches, with UNKNOWN counted as not a win. Confidence intervals are 95% Wilson.

### Active arm (100 matches)

| Metric | Value |
|---|---:|
| W / L / U | **73 / 26 / 1** |
| Decided rate | **73/99 = 73.74%** (95% CI 64.30-81.40%) |
| Win share | **73/100 = 73.00%** (95% CI 63.57-80.73%) |
| By target team | T1 37W/13L = 74.0%; T2 36W/13L/1U = 73.47% decided |
| Total decisions | 2,005 |
| L1_HOLD | 491 / 2,005 = 24.49% |
| L2 hold | 168 / 2,005 = 8.38% |
| Mean duration | 9,404.4 ticks |
| Failed orders / errors | **0 / 0** |

### Observer control arm (100 matches, no orders submitted)

| Metric | Value |
|---|---:|
| W / L / U | **28 / 30 / 42** |
| Decided rate | **28/58 = 48.28%** (95% CI 35.93-60.84%) |
| Win share | **28/100 = 28.00%** (95% CI 20.14-37.49%) |
| Total decisions | 4,871 |
| L1_HOLD | 1,099 / 4,871 = 22.56% |
| L2 hold | 195 / 4,871 = 4.00% |
| Mean duration | 21,665.6 ticks |
| Failed orders / errors | **0 / 0** |

### Comparison to the 75/94 (79.79%) baseline

The 75/94 baseline is the earlier 50-seed paired run on the pre-economy-gate jar
(`233884aeeca5c06f0eb8f45b89afa0d09f8b48aa2ef85fa787e9fac54cd4c5f4`):

- Active: 75/94 = **79.79% decided** (95% CI 70.57-86.66%; win share 75/100 = 75.00%).
- Observer: 24/68 = **35.29% decided** (95% CI 25.00-47.16%; win share 24/100 = 24.00%).

Comparison with this run:

- Active difference: -6.05 percentage points (73.74% vs 79.79%). The old point estimate 79.79% lies inside
  the new 95% CI (64.30-81.40%). Fisher exact p = **0.395** (not statistically significant).
- Observer difference: +12.98 percentage points (48.28% vs 35.29%). The old point estimate 35.29% is just
  below the new CI lower bound 35.93%. Fisher exact p = **0.151** (not statistically significant).
- Pooling both 50-seed active runs (descriptive only, different jars): 148/193 = 76.68% decided
  (95% CI 70.23-82.09%).

Because 79.79% is within the new active CI, the new baseline is recorded as:

- **Active new baseline: 73/99 = 73.74% decided (95% CI 64.30-81.40%), win share 73.00%
  (95% CI 63.57-80.73%), on frozen jar `98fc934a...`**
- **Observer control baseline: 28/58 = 48.28% decided (95% CI 35.93-60.84%), win share 28.00%
  (95% CI 20.14-37.49%), on the same frozen jar**

The engine global seed is uncontrolled; these results are descriptive, not causal proof that the
economy gate changed the win rate by any specific amount.

## Deferred economy actions

### Earlier 24-match run (active 8W/3L/1U)

- 70 deferred expansion option-events and 69 deferred production option-events (139 total), across
  three active matches:
  - `bench-kingmiddle-t2-active-s20290102` (win): 4 deferrals
  - `bench-kingmiddle-t2-active-s20290103` (win): 8 deferrals
  - `bench-kingmiddle-t2-active-s20290104` (tick limit, no defeat line): 127 deferrals
- **0 of 70 deferred expansions and 0 of 69 deferred productions were followed by a later accepted
  same-family order in the same match.**
  - 67/70 deferred expansions and 66/69 deferred productions had at least one later decision in the
    match; none of those later decisions accepted the same family.
- Deferral breakdown: 62 expand + 62 produce were quality-blocked (quality < 0.20); 8 expand + 7
  produce were reserve-blocked (quality >= 0.20 but the order would breach the reserve).

### New 50-seed run (active 100 matches)

- **243 deferred expansion option-events** and **184 deferred production option-events** (427 total).
- Of the 243 deferred expansions, **23 (9.5%)** were followed by a later accepted expansion order;
  **8** of the 31 matches with any expansion deferral recovered enough to do so.
- Of the 184 deferred productions, **18 (9.8%)** were followed by a later accepted production order;
  **7** of the 29 matches with any production deferral recovered enough to do so.
- Overall, 41/427 (9.6%) deferred events had a later accepted same-family order; among the 400 events
  that had at least one later decision, 41 (10.25%) did. Roughly 90% were not followed by a
  same-family accepted order.
- Deferral breakdown: 152 expand + 115 produce quality-blocked; 91 expand + 69 produce
  reserve-blocked.
- The observer arm had 371 deferred expansions and 263 deferred productions and 0 accepted orders,
  confirming the no-order control.

Caveat: the journal does not store the exact action ID or target for the deferred option, so
"later performed" can only be measured as a later accepted order of the same family in the same
match, not proof that the exact deferred order was issued. One reporting defect in the frozen jar:
the `economyDeferReason` string always formats `quality X < min Y` even when the actual blocker was
reserve affordability with `quality >= min` (for example `quality 0.370 < min 0.200` for a
reserve-blocked event). The deferral counts themselves are correct.

## Association between deferrals / economy quality and losses

Active decided matches (73 wins, 26 losses):

| Metric | Wins | Losses | Test |
|---|---:|---:|---|
| Matches with any deferral | 15/73 (20.5%) | 15/26 (57.7%) | Fisher exact p = 0.00091 |
| Deferral events per match, mean (median) | 1.86 (0) | 10.62 (3) | Mann-Whitney p = 0.00119 |
| Mean economy quality | 0.971 | 0.884 | Mann-Whitney p = 0.00042 |
| Mean ticks | 7,627.4 | 13,370.8 | Mann-Whitney p = 8.2e-6 |
| Mean decisions | 16.1 | 29.0 | Mann-Whitney p = 3.3e-6 |

- Spearman correlations with win: deferral count rho = -0.328 (p = 0.00092); deferral rate
  rho = -0.339 (p = 0.00060); mean quality rho = +0.357 (p = 0.00029).
- **Confounding is strong:** losses are much longer and have more decisions. Restricting to matches
  with <=10,000 ticks gives 63 wins / 12 losses with mean deferrals 0.7 vs 0.9; <=20,000 ticks gives
  69 wins / 20 losses with 1.6 vs 3.0. In logistic regression adjusting for log(decisions), neither
  deferral rate (OR 0.48, p = 0.43), any deferral (OR 0.44, p = 0.24), nor mean quality (OR 117.8,
  p = 0.071) remained statistically significant, while log(decisions) did (p < 0.001).
- Observer arm shows no deferral/loss association: mean deferrals 4.36 in wins vs 4.57 in losses
  (p = 0.669), mean quality 0.972 vs 0.942 (p = 0.938), any-deferral Fisher p = 1.0.
- Conclusion: the raw association in the active arm is real but is largely explained by longer
  losing games/under-pressure states (lower economy, more decisions). It does not establish that
  the economy gate causes losses; reverse causation (losing games generate more deferrals) is
  plausible. It also does not prove the gate has no effect. Engine seed is uncontrolled; n = 99.

## Evidence files

- `PHASE36_ECONOMY_LARGE_ANALYSIS.json` / `PHASE36_ECONOMY_LARGE_ANALYSIS.txt` (machine-readable
  summary, correlations, 24-match and 100-match deferral follow-up)
- `PHASE36_ECONOMY_LARGE_BATCH1_BENCHMARK_REPORT.md` / `_RESULTS.json` / `_RUN.txt`
- `PHASE36_ECONOMY_LARGE_BATCH2_BENCHMARK_REPORT.md` / `_RESULTS.json` / `_RUN.txt`
- `PHASE36_ECONOMY_LARGE_BATCH3_BENCHMARK_REPORT.md` / `_RESULTS.json` / `_RUN.txt`
- `PHASE36_ECONOMY_LARGE_HASH.txt`
- `PHASE36_ECONOMY_BENCHMARK_REPORT.md` and `PHASE36_ECONOMY_RESULTS.json` (24-match run)
- `dev-tests/analyze_economy_large.py` (analysis script)
- Raw logs: `dev-tests/ab-runs/bench-kingmiddle-*`

## Addendum — throughput, potential value, and narrow deferral-threshold proposal

No game or jar change was made for this addendum; it is derived from the 100 active + 100 observer
journals of the frozen-jar run above. Full machine-readable output:
`PHASE36_ECONOMY_THROUGHPUT.json` / `PHASE36_ECONOMY_THROUGHPUT.txt` (script
`dev-tests/analyze_economy_throughput.py`).

### Actual construction/production throughput (100 active matches)

| Family | Accepted orders | Credits | Mean / median cost | Top accepted types |
|---|---:|---:|---:|---|
| Expand / build | 230 | 159,350 | 692.83 / 700 | extractorT1 217, c_turret_t1 9, c_antiAirTurret 2, extractorT2_0 1, u_c_tank 1 |
| Produce | 312 | 169,100 | 541.99 / 500 | u_builder 169, u_scout 84, u_hovercraft 23, u_c_tank 18, u_lightGunship 14, u_gunBoat 2, u_dropship 2 |
| **Combined** | **542** | **328,450** | — | 5.42 orders and 3,284.5 credits per match |

Definitions: accepted orders = `orderResult=accepted` with `chosen/executed` expand or produce;
credits are the chosen option's `resourceCost.credits` (exact in the journal).

### Deferred pressure and lost-tempo proxy

- 427 deferred option-events = **243 expand** + **184 produce**, across 243 decisions in 31 active
  matches. An option can be deferred repeatedly every 480 ticks, so raw events are not unique orders.
- Grouping consecutive same-family deferral decisions into episodes gives **95 episodes**:
  - Expand: 56 episodes, 15 recovered by a later accepted expand, **41 lost**
  - Produce: 39 episodes, 15 recovered by a later accepted produce, **24 lost**
  - Combined: **65 lost episodes** (30 recovered)
- At event level, 41/427 deferred events were followed by a later same-family accepted order;
  **386/427 = 90.4% were never followed by one**, confirming the earlier finding.
- Potential credits (proxies, not measured candidate costs, because deferred options do not log the
  candidate unit/building/cost):
  - Event-level upper bound: `243 x 692.83 + 184 x 541.99 = 268,082` credits, equal to 81.6% of the
    328,450 credits actually spent on accepted economy orders. This over-counts repeated deferrals.
  - Lost-episode proxy: `41 x 692.83 + 24 x 541.99 = 41,414` credits (12.6% of accepted economy
    spend; median-cost variant `41 x 700 + 24 x 500 = 40,700`). This is the more realistic distinct
    missed-order estimate, but an episode can end for reasons other than affordability.
- On the 243 decisions with any deferral, the chosen action was: **hold 124 (51.0%)**, attack 58,
  scout 35, produce 9, retreat 9, defend 8. Half of deferral decisions ended in no order at all.
- Observer control: 371 expand + 263 produce deferred events and 0 accepted orders, as expected.

Why the gate fires (and why threshold tuning has little simulated headroom): 267 events were
quality-blocked (quality < 0.20) and 160 were reserve-blocked (quality >= 0.20 but spendable credits
below the order cost). All 267 quality-blocked events had spendable credits <= 61.85 (median 0.0);
the 160 reserve-blocked events had median spendable 145.30. Across all 427 deferred events the median
balance was 211.65, median quality 0.128, median spendable 44.80, and 120/427 (28.1%) occurred while
`baseUnderAttack=true`, where the defense reserve is already 0. Observed `referenceCost` was 250 for
249 events, 350 for 134, 500 for 41, and 11,000 for 3.

Simulated threshold changes (each event's observed `referenceCost`, `baseUnderAttack`, and balance are
used; candidate option costs are not logged, so costs are assumed). `Newly unlocked` subtracts the
baseline-simulated pass set so that the cost assumption does not inflate the result:

| Assumed candidate cost (expand / produce) | `buildReserveFactor 0.25` newly unlocked | `buildReserveFactor 0.0` newly unlocked | `minQuality` 0.10 or 0.0 newly unlocked |
|---|---:|---:|---:|
| typical accepted 700 / 500 | 3 (2 expand, 1 produce) | 5 (3 expand, 2 produce) | 0 |
| high 700 / 700 | 2 (2 expand, 0 produce) | 3 (3 expand, 0 produce) | 0 |
| low 350 / 250 | 54 (16 expand, 38 produce) | 98 (49 expand, 49 produce) | 0 |
| observed accepted mean 692.83 / 541.99 | 2 (2 expand, 0 produce) | 4 (3 expand, 1 produce) | 0 |

**Finding:** under realistic costs (observed accepted orders are mostly 700-credit expand and
500-credit produce), no threshold change is expected to unlock more than **5 of 427** deferred events,
and lowering `minQuality` unlocks **0**. The 51.0% HOLD rate after deferral and the 90.4%
never-executed rate are therefore mostly symptoms of low available credits/income, not of an
over-conservative quality/reserve threshold. Threshold tuning is a low-yield test; the stronger Phase
3.7 lead is early economy income/expenditure or reducing the hold outcome after a deferral.

### Proposed narrow deferral-threshold adjustment and paired test

**Do not change the frozen jar.** In the next jar, fix only the misleading defer-reason string
(`EconomyQuality.deferReason`, which currently prints `quality X < min Y` for reserve-blocked events)
and optionally log the best deferred candidate's type and cost.

If a threshold knob is tested first, the only single knob with any simulated signal is
**`economy.buildReserveFactor`: `1.0` -> `0.0`** (construction reserve becomes
`baseReserveFactor * referenceCost`, i.e. 50% of the current construction reserve). Keep
`economy.baseReserveFactor=0.5`, `economy.minQuality=0.20`, `economy.defendDrawFactor=1.5`,
`economy.healthyFactor=1.0`, and `economy.defaultReferenceCost=500` unchanged. This is a single
config key and still leaves a base reserve; the expected mechanism effect is small (3-5 newly
unlocked events under typical/high/mean costs, 5 at 700/500), so treat the paired test as a
falsification test rather than an expected recovery.

Paired test design:

- Control: frozen behavior (`buildReserveFactor=1.0`). Candidate: the same jar and build with only
  `economy.buildReserveFactor=0.0` supplied through the runtime scoring override
  (`-Drwcommander.scoringConfig=<file>` or `rwcommander-scoring.properties` in the launch
  directory); verify the journal's policy string reports the override. If the harness cannot supply
  the override, build the next jar (with the log-string fix) and run both arms on that same jar with
  the config file differing only in this key.
- Same 50 seeds `20270001`-`20270050`, both target teams = **100 active matches per arm**, same
  spectator map, AI difficulty, tick cap, and jar hash. Observer arm is unchanged by this knob and
  need not be rerun.
- Mechanism outcomes (primary): accepted expand/produce orders, economy credits spent, deferred
  events, lost episodes (currently 65), deferral decisions ending in HOLD (currently 124), and
  L1_HOLD/L2 hold.
- Game outcomes: active decided rate and win share with 95% Wilson CIs; exact McNemar on paired
  seeds/orientations for decided discordant pairs; Fisher exact comparison with the 73/99 = 73.74%
  baseline. The engine global seed is uncontrolled, so label results descriptive rather than causal.
- Guardrails: 0 failed orders / 0 errors; no increase in `collapsed_economy`/`no_combat_units` holds;
  no bank-breaking behavior (negative credits or failed orders).
- Decision rule: adopt the candidate only if lost episodes/throughput improve and the decided win
  rate does not regress relative to the 73.74% baseline beyond sampling uncertainty. Do not bundle
  this with broader Phase 3.7 work or start Phase 4.
