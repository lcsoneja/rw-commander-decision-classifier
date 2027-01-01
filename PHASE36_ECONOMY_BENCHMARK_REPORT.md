# RW Commander A/B Benchmark Report

- Date: 2026-12-29T23:25:14
- Repo: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier`
- AI difficulty: `aiDifficulty=3` (Impossible)
- Tick limit: `36000`; tick interval: `480`
- Mod seeds: `20290101, 20290102, 20290103, 20290104, 20290105, 20290106`
- Maps included: `[p3]King of the Middle_spectator_1v1 (2AI).tmx`
- Scope: spectator map only; all `[p2]` runs are excluded as evidence (Team A is the engine `Player` slot there).
- Matrix: 2 map/orientation case(s) x 2 arms x 6 seed(s) = 24 match(es)
- Orientation note: on this spectator map, starting units exist on team 1 (Team B) and team 2 (Team C); both are `AI - Impossible`.
- Artifact: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier\dist\rw-commander.jar` size `45427268` bytes, SHA-256 `98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8`
- Artifact modified: `2026-12-29T23:18:08+08:00`
- Determinism note: only the mod RNG seed is fixed; RWX's own global seed is uncontrolled and differs per match (recorded in the JSON/logs). All results are descriptive, not causal.
- Persistence is a proxy over position/currentTargetId (the API exposes no fuller command state); N/A for observeOnly.

## Per-match table

| Run | Map | targetTeam | Commander team | observeOnly | Winner | Commander outcome | Ticks (duration) | Economy/army @18000 | Economy/army @36000 or match end | L2 hold | L1_HOLD | Failed orders / errors | Sweeper fires/skips | Persistence |
|---|---|---:|---|---:|---|---|---|---|---|---|---|---|---|---|
| bench-kingmiddle-t1-observe-s20290101 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 16.67s wall) | @18000 tick 17760: credits=1915.3003 units=13 (combatish=9) power=4050.0 | @36000/end tick 36000: credits=8025.3004 units=21 (combatish=17) power=19000.0 | 0/79 (0.0%) | 15/79 (19.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20290101 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 4320 (72.0s game; 14.91s wall) | @18000 tick 3840: credits=1924.1499 units=6 (combatish=2) power=1400.0 | @36000/end tick 3840: credits=1924.1499 units=6 (combatish=2) power=1400.0 | 0/9 (0.0%) | 0/9 (0.0%) | 0/0 | 4/61 | +30: move=8/43 (18.6%) keep=0/0 (n/a) dead=0 missing=0; +120: move=8/43 (18.6%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20290101 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 18.17s wall) | @18000 tick 17760: credits=23750.1495 units=20 (combatish=15) power=10150.0 | @36000/end tick 36000: credits=17513.7488 units=17 (combatish=7) power=8600.0 | 0/82 (0.0%) | 15/82 (18.3%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20290101 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 7200 (120.0s game; 13.96s wall) | @18000 tick 6720: credits=378.5499 units=10 (combatish=6) power=3150.0 | @36000/end tick 6720: credits=378.5499 units=10 (combatish=6) power=3150.0 | 0/15 (0.0%) | 2/15 (13.3%) | 0/0 | 7/94 | +30: move=15/81 (18.5%) keep=0/0 (n/a) dead=0 missing=0; +120: move=40/79 (50.6%) keep=0/0 (n/a) dead=0 missing=2 |
| bench-kingmiddle-t1-observe-s20290102 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | C (teamId=2) | LOST | 6610 (110.2s game; 13.95s wall) | @18000 tick 6240: credits=5071.85 units=3 (combatish=1) power=700.0 | @36000/end tick 6240: credits=5071.85 units=3 (combatish=1) power=700.0 | 3/14 (21.4%) | 6/14 (42.9%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20290102 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 3840 (64.0s game; 14.69s wall) | @18000 tick 3360: credits=5879.7499 units=8 (combatish=4) power=2450.0 | @36000/end tick 3360: credits=5879.7499 units=8 (combatish=4) power=2450.0 | 0/8 (0.0%) | 0/8 (0.0%) | 0/0 | 2/114 | +30: move=10/38 (26.3%) keep=0/0 (n/a) dead=0 missing=0; +120: move=12/38 (31.6%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20290102 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | B (teamId=1) | LOST | 6160 (102.7s game; 14.73s wall) | @18000 tick 5760: credits=5844.8499 units=2 (combatish=1) power=350.0 | @36000/end tick 5760: credits=5844.8499 units=2 (combatish=1) power=350.0 | 4/14 (28.6%) | 5/14 (35.7%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20290102 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 7680 (128.0s game; 14.0s wall) | @18000 tick 7200: credits=244.7999 units=10 (combatish=6) power=3350.0 | @36000/end tick 7200: credits=244.7999 units=10 (combatish=6) power=3350.0 | 0/17 (0.0%) | 0/17 (0.0%) | 0/0 | 8/175 | +30: move=20/104 (19.2%) keep=0/0 (n/a) dead=0 missing=0; +120: move=30/104 (28.8%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20290103 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | C (teamId=2) | LOST | 33090 (551.5s game; 16.74s wall) | @18000 tick 17760: credits=8.6502 units=6 (combatish=4) power=3550.0 | @36000/end tick 32640: credits=8.6502 units=1 (combatish=0) power=0.0 | 6/72 (8.3%) | 23/72 (31.9%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20290103 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 4320 (72.0s game; 14.57s wall) | @18000 tick 3840: credits=920.4499 units=8 (combatish=3) power=2100.0 | @36000/end tick 3840: credits=920.4499 units=8 (combatish=3) power=2100.0 | 0/9 (0.0%) | 0/9 (0.0%) | 0/0 | 4/59 | +30: move=6/46 (13.0%) keep=0/0 (n/a) dead=0 missing=0; +120: move=16/44 (36.4%) keep=0/0 (n/a) dead=0 missing=2 |
| bench-kingmiddle-t2-observe-s20290103 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 17.88s wall) | @18000 tick 17760: credits=2122.3504 units=26 (combatish=11) power=6200.0 | @36000/end tick 36000: credits=529.1515 units=18 (combatish=6) power=3550.0 | 8/81 (9.9%) | 9/81 (11.1%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20290103 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 11520 (192.0s game; 14.43s wall) | @18000 tick 11040: credits=211.5499 units=8 (combatish=5) power=3450.0 | @36000/end tick 11040: credits=211.5499 units=8 (combatish=5) power=3450.0 | 1/25 (4.0%) | 1/25 (4.0%) | 0/0 | 12/165 | +30: move=20/141 (14.2%) keep=0/0 (n/a) dead=0 missing=2; +120: move=34/137 (24.8%) keep=0/0 (n/a) dead=0 missing=6 |
| bench-kingmiddle-t1-observe-s20290104 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | C (teamId=2) | LOST | 5230 (87.2s game; 14.69s wall) | @18000 tick 4800: credits=2623.45 units=1 (combatish=0) power=0.0 | @36000/end tick 4800: credits=2623.45 units=1 (combatish=0) power=0.0 | 2/11 (18.2%) | 3/11 (27.3%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20290104 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 3840 (64.0s game; 14.8s wall) | @18000 tick 3360: credits=2280.0499 units=7 (combatish=4) power=2450.0 | @36000/end tick 3360: credits=2280.0499 units=7 (combatish=4) power=2450.0 | 0/8 (0.0%) | 0/8 (0.0%) | 0/0 | 3/134 | +30: move=11/39 (28.2%) keep=0/0 (n/a) dead=0 missing=0; +120: move=11/39 (28.2%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20290104 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | C (teamId=2) | WON | 5280 (88.0s game; 14.37s wall) | @18000 tick 4800: credits=7275.3498 units=9 (combatish=6) power=3850.0 | @36000/end tick 4800: credits=7275.3498 units=9 (combatish=6) power=3850.0 | 0/11 (0.0%) | 0/11 (0.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20290104 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | none/undetermined | UNKNOWN | 36000 (600.0s game; 17.29s wall) | @18000 tick 17760: credits=44.8499 units=9 (combatish=6) power=3200.0 | @36000/end tick 36000: credits=44.8499 units=1 (combatish=0) power=0.0 | 7/79 (8.9%) | 7/79 (8.9%) | 0/0 | 48/173 | +30: move=179/353 (50.7%) keep=0/0 (n/a) dead=0 missing=0; +120: move=224/350 (64.0%) keep=0/0 (n/a) dead=0 missing=3 |
| bench-kingmiddle-t1-observe-s20290105 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | C (teamId=2) | LOST | 4890 (81.5s game; 15.37s wall) | @18000 tick 4800: credits=2064.45 units=1 (combatish=0) power=0.0 | @36000/end tick 4800: credits=2064.45 units=1 (combatish=0) power=0.0 | 2/11 (18.2%) | 3/11 (27.3%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20290105 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | C (teamId=2) | LOST | 9340 (155.7s game; 15.48s wall) | @18000 tick 9120: credits=3967.05 units=4 (combatish=0) power=0.0 | @36000/end tick 9120: credits=3967.05 units=4 (combatish=0) power=0.0 | 0/20 (0.0%) | 13/20 (65.0%) | 0/0 | 2/78 | +30: move=2/28 (7.1%) keep=0/0 (n/a) dead=0 missing=0; +120: move=5/26 (19.2%) keep=0/0 (n/a) dead=0 missing=2 |
| bench-kingmiddle-t2-observe-s20290105 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | C (teamId=2) | WON | 7680 (128.0s game; 15.87s wall) | @18000 tick 7200: credits=405.3999 units=14 (combatish=8) power=4750.0 | @36000/end tick 7200: credits=405.3999 units=14 (combatish=8) power=4750.0 | 0/16 (0.0%) | 0/16 (0.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20290105 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | B (teamId=1) | LOST | 5540 (92.3s game; 16.08s wall) | @18000 tick 5280: credits=3811.5499 units=2 (combatish=0) power=0.0 | @36000/end tick 5280: credits=3811.5499 units=2 (combatish=0) power=0.0 | 0/13 (0.0%) | 4/13 (30.8%) | 0/0 | 5/91 | +30: move=2/39 (5.1%) keep=0/0 (n/a) dead=0 missing=0; +120: move=6/39 (15.4%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20290106 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | C (teamId=2) | LOST | 7570 (126.2s game; 14.59s wall) | @18000 tick 7200: credits=3187.75 units=1 (combatish=0) power=0.0 | @36000/end tick 7200: credits=3187.75 units=1 (combatish=0) power=0.0 | 2/16 (12.5%) | 4/16 (25.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20290106 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | C (teamId=2) | LOST | 5640 (94.0s game; 15.02s wall) | @18000 tick 5280: credits=1578.15 units=2 (combatish=0) power=0.0 | @36000/end tick 5280: credits=1578.15 units=2 (combatish=0) power=0.0 | 0/12 (0.0%) | 4/12 (33.3%) | 0/0 | 2/124 | +30: move=4/36 (11.1%) keep=0/0 (n/a) dead=0 missing=0; +120: move=6/34 (17.6%) keep=0/0 (n/a) dead=0 missing=2 |
| bench-kingmiddle-t2-observe-s20290106 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | B (teamId=1) | LOST | 28940 (482.3s game; 16.21s wall) | @18000 tick 17760: credits=294.8499 units=9 (combatish=6) power=3800.0 | @36000/end tick 28800: credits=294.8499 units=1 (combatish=0) power=0.0 | 2/64 (3.1%) | 4/64 (6.2%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20290106 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 6240 (104.0s game; 14.94s wall) | @18000 tick 5760: credits=8173.7498 units=10 (combatish=7) power=4550.0 | @36000/end tick 5760: credits=8173.7498 units=10 (combatish=7) power=4550.0 | 0/13 (0.0%) | 0/13 (0.0%) | 0/0 | 8/93 | +30: move=23/101 (22.8%) keep=0/0 (n/a) dead=0 missing=0; +120: move=33/101 (32.7%) keep=0/0 (n/a) dead=0 missing=0 |

## Orientation verification

Engine team letters are 0-based: `teamId=0` = Team A, `teamId=1` = Team B, `teamId=2` = Team C. `commanderTeam` below is derived directly from `team_letter(targetTeam)` and checked against the engine log's `[RWCommander] team N kept on built-in AI` line.

| targetTeam | Map | Commander team | Commander AI name (log) | Had starting units | Mod-controlled teams (log) | Journal team ids | Stock opponent teams | Preferences aiDifficulty | team 1 stock check |
|---:|---|---:|---|---:|---|---|---|---|---|
| 1 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | B (teamId=1) | AI - Impossible | true | [1] | [1] | C | ['3'] | n/a (targetTeam != 2) |
| 2 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | C (teamId=2) | AI - Impossible | true | [2] | [2] | B | ['3'] | PASS |

- Runtime log evidence for `targetTeam=1` (first run `bench-kingmiddle-t1-observe-s20290101`):
  - `2026-12-29 23:19:05.759 [main] INFO  JVM_MOD:RW Commander Decision Classifier - [RWCommander] team 1 kept on built-in AI (GAME_AI) with commander layer: AiPlayerState(teamId=1, name=AI - Impossible, enabled=true, mode=GAME_AI, agentId=rw-commander-classifier, controlledByGameAi=true, defeated=false, unitCount=1002, credits=4000.0, energy=0.0)`
- Runtime log evidence for `targetTeam=2` (first run `bench-kingmiddle-t2-observe-s20290101`):
  - `2026-12-29 23:19:37.506 [main] INFO  JVM_MOD:RW Commander Decision Classifier - [RWCommander] team 2 kept on built-in AI (GAME_AI) with commander layer: AiPlayerState(teamId=2, name=AI - Impossible, enabled=true, mode=GAME_AI, agentId=rw-commander-classifier, controlledByGameAi=true, defeated=false, unitCount=1002, credits=4000.0, energy=0.0)`

`TargetTeam2ScopeProbe` evidence:
- `PASS targetTeam=2 loads from commander.properties`
- `PASS default commandedTeams is blank`
- `PASS commandedTeamList is [2] -> multi-team controller inactive (single team)`
- `PASS team 2 is the only controlled team; team 1 is not listed`
- `RESULT: 4/4 checks passed`

## Summary: win rate by arm

| Arm | Valid matches | WON | LOST | UNKNOWN | Win rate (W/(W+L)) | Win share (W/valid) | N/A (no starting units) |
|---|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 2 | 7 | 3 | 2/9 (22.2%) | 2/12 (16.7%) | 0 |
| observeOnly=false | 12 | 8 | 3 | 1 | 8/11 (72.7%) | 8/12 (66.7%) | 0 |

`Win rate` excludes UNKNOWN from the denominator; `Win share` counts UNKNOWN as not a win. UNKNOWN is never counted as a win.

## Summary: win rate by map and orientation

| Map | targetTeam | Commander team | Stock opponent team(s) | Seeds | Observe W/L/U | Active W/L/U | Observe win rate | Active win rate |
|---|---:|---|---|---|---|---|---|---|
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | C | 20290101, 20290102, 20290103, 20290104, 20290105, 20290106 | 0/5/1 | 4/2/0 | 0/5 | 4/6 |
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | B | 20290101, 20290102, 20290103, 20290104, 20290105, 20290106 | 2/2/2 | 4/1/1 | 2/4 | 4/5 |

## Aggregate by orientation

| targetTeam | Commander team | Observe W/L/U | Observe win rate | Observe win share | Active W/L/U | Active win rate | Active win share |
|---:|---|---:|---|---:|---|---:|---:|
| 1 | B (teamId=1) | 0/5/1 | 0/5 | 0/6 | 4/2/0 | 4/6 | 4/6 |
| 2 | C (teamId=2) | 2/2/2 | 2/4 | 2/6 | 4/1/1 | 4/5 | 4/6 |

## Aggregate metrics by arm (valid matches only)

| Arm | Valid | Avg game ticks | Avg game duration | @18000 snapshots (n) | Avg @18000 credits | Avg @18000 units | Avg @18000 combat units | Avg @18000 power | L2 hold (pooled) | L2 hold (mean %) | L1_HOLD (pooled) | L1_HOLD (mean %) | Sweeper fires | Lease skips | Lease skip share | Fires per 1000 ticks | Failed orders/errors |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 17787.5 | 296.5s | 5 | 5618.3 | 14.8 | 9.0 | 5550.0 | 6.2% | 10.0% | 18.5% | 20.4% | 0 | 0 | n/a | 0.00 | 0/0 |
| observeOnly=false | 12 | 8790.0 | 146.5s | 1 | 44.8 | 9.0 | 6.0 | 3200.0 | 3.5% | 1.1% | 13.6% | 12.9% | 105 | 1361 | 92.8% | 1.00 | 0/0 |

`@18000` aggregates include only matches whose last decision at/before tick 18000 was at tick >= 17000; earlier-ending matches use their final snapshot in the per-match table.

## Distinguishability

- Win-rate difference (active - observe): +50.5 percentage points (8/11 vs 2/9); descriptive only, engine global seed is uncontrolled.
- Win-share difference with UNKNOWN treated as not-win (active - observe): +50.0 percentage points (8/12 vs 2/12); descriptive only, engine global seed is uncontrolled.
- Arm win/loss counts differ: observeOnly=true 2W/7L (3 unknown), observeOnly=false 8W/3L (1 unknown). Descriptive only; engine global seed is uncontrolled.
- Mixed outcomes across valid matches: commander team 10W/10L.
- Sample size: 24 matches total; at most 6 mod seed(s) per map/orientation; each match has a different uncontrolled RWX global seed, so arm differences are descriptive only.

## L1_HOLD and sweeper cadence

| Arm | Valid matches | Decisions | L1_HOLD total | Mean L1_HOLD % | Sweeper fires | Sweeper lease skips | Skip share | Fires per 1000 ticks |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 471 | 87 | 20.4% | 0 | 0 | n/a | 0.00 |
| observeOnly=false | 12 | 228 | 31 | 12.9% | 105 | 1361 | 92.8% | 1.00 |

| Map | targetTeam | Observer L1_HOLD | Active L1_HOLD | Observer sweeper fires/skips | Active sweeper fires/skips |
|---|---:|---|---|---|---|
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | 15/79 (18.99%); 6/14 (42.86%); 23/72 (31.94%); 3/11 (27.27%); 3/11 (27.27%); 4/16 (25.0%) | 0/9 (0.0%); 0/8 (0.0%); 0/9 (0.0%); 0/8 (0.0%); 13/20 (65.0%); 4/12 (33.33%) | 0/0; 0/0; 0/0; 0/0; 0/0; 0/0 | 4/61; 2/114; 4/59; 3/134; 2/78; 2/124 |
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | 15/82 (18.29%); 5/14 (35.71%); 9/81 (11.11%); 0/11 (0.0%); 0/16 (0.0%); 4/64 (6.25%) | 2/15 (13.33%); 0/17 (0.0%); 1/25 (4.0%); 7/79 (8.86%); 4/13 (30.77%); 0/13 (0.0%) | 0/0; 0/0; 0/0; 0/0; 0/0; 0/0 | 7/94; 8/175; 12/165; 48/173; 5/91; 8/93 |

## Persistence by option (proxy, active arm only)

The API exposes only unit position and `currentTargetId`; these are proxies, not full command state.

| Run | Option | +30 evaluated: moveCloser / atTarget / nonPositional / dead / missing / retainingTargetId | +120 evaluated: moveCloser / atTarget / nonPositional / dead / missing / retainingTargetId |
|---|---|---|---|
| bench-kingmiddle-t1-active-s20290101 | CTRL_IDLE_ENGAGE | evaluated=5; move=2/5 (40.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=2/5 (40.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20290101 | L1_DEFEND | evaluated=19; move=3/19 (15.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=19; move=3/19 (15.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20290101 | defend | evaluated=19; move=3/19 (15.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=19; move=3/19 (15.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290101 | CTRL_IDLE_ENGAGE | evaluated=9; move=1/9 (11.1%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=9; move=4/9 (44.4%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290101 | L1_DEFEND | evaluated=34; move=5/34 (14.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=34; move=16/33 (48.5%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290101 | L1_SCOUT | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290101 | defend | evaluated=34; move=5/34 (14.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=34; move=16/33 (48.5%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290101 | retreat | evaluated=3; move=3/3 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=3/3 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20290102 | CTRL_IDLE_ENGAGE | evaluated=2; move=0/2 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/2 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20290102 | L1_DEFEND | evaluated=18; move=5/18 (27.8%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=6/18 (33.3%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20290102 | defend | evaluated=18; move=5/18 (27.8%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=6/18 (33.3%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290102 | CTRL_IDLE_ENGAGE | evaluated=8; move=0/8 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=8; move=0/8 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290102 | L1_DEFEND | evaluated=45; move=8/45 (17.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=45; move=12/45 (26.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290102 | L1_REGROUP | evaluated=2; move=2/2 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=2/2 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290102 | L1_SCOUT | evaluated=1; move=0/1 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290102 | defend | evaluated=45; move=8/45 (17.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=45; move=12/45 (26.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290102 | retreat | evaluated=2; move=2/2 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=2/2 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290102 | scout | evaluated=1; move=0/1 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20290103 | CTRL_IDLE_ENGAGE | evaluated=4; move=2/4 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=2/4 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20290103 | L1_DEFEND | evaluated=21; move=2/21 (9.5%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=21; move=7/20 (35.0%); atTarget=1; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20290103 | defend | evaluated=21; move=2/21 (9.5%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=21; move=7/20 (35.0%); atTarget=1; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290103 | CTRL_IDLE_ENGAGE | evaluated=13; move=2/13 (15.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=13; move=4/13 (30.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290103 | L1_DEFEND | evaluated=62; move=8/61 (13.1%); atTarget=2; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=62; move=13/60 (21.7%); atTarget=2; nonPositional=0; dead=0; missing=2; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290103 | L1_REGROUP | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290103 | L1_SCOUT | evaluated=2; move=0/2 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=2/2 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290103 | defend | evaluated=62; move=8/61 (13.1%); atTarget=2; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=62; move=13/60 (21.7%); atTarget=2; nonPositional=0; dead=0; missing=2; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290103 | retreat | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290103 | scout | evaluated=2; move=0/2 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=2/2 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20290104 | CTRL_IDLE_ENGAGE | evaluated=3; move=1/3 (33.3%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=1/3 (33.3%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20290104 | L1_DEFEND | evaluated=18; move=5/18 (27.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=5/18 (27.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20290104 | defend | evaluated=18; move=5/18 (27.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=5/18 (27.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290104 | CTRL_IDLE_ENGAGE | evaluated=83; move=61/83 (73.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=83; move=61/83 (73.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290104 | L1_DEFEND | evaluated=40; move=7/40 (17.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=40; move=9/39 (23.1%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290104 | L1_ENGAGE | evaluated=63; move=35/63 (55.6%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=63; move=46/63 (73.0%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290104 | L1_REGROUP | evaluated=3; move=1/3 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=2/3 (66.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290104 | L1_SCOUT | evaluated=28; move=16/28 (57.1%); atTarget=6; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=28; move=26/28 (92.9%); atTarget=6; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290104 | attack | evaluated=66; move=35/66 (53.0%); atTarget=3; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=66; move=43/65 (66.2%); atTarget=3; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290104 | defend | evaluated=40; move=7/40 (17.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=40; move=9/39 (23.1%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290104 | produce | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290104 | scout | evaluated=30; move=17/30 (56.7%); atTarget=5; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=30; move=28/30 (93.3%); atTarget=5; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20290105 | CTRL_IDLE_ENGAGE | evaluated=2; move=0/2 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=1/2 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20290105 | L1_DEFEND | evaluated=13; move=1/13 (7.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=13; move=2/12 (16.7%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20290105 | defend | evaluated=13; move=1/13 (7.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=13; move=2/12 (16.7%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20290105 | expand | evaluated=12; move=0/0 (n/a); atTarget=0; nonPositional=12; dead=0; missing=0; retain=0/0 (n/a) | evaluated=12; move=0/0 (n/a); atTarget=0; nonPositional=12; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20290105 | produce | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290105 | CTRL_IDLE_ENGAGE | evaluated=5; move=0/5 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=0/5 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290105 | L1_DEFEND | evaluated=16; move=0/16 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=16; move=2/16 (12.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290105 | L1_SCOUT | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290105 | defend | evaluated=16; move=0/16 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=16; move=2/16 (12.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290105 | expand | evaluated=4; move=0/0 (n/a); atTarget=0; nonPositional=4; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=0/0 (n/a); atTarget=0; nonPositional=4; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290105 | scout | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20290106 | CTRL_IDLE_ENGAGE | evaluated=2; move=0/2 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/2 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20290106 | L1_DEFEND | evaluated=17; move=2/17 (11.8%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=3/16 (18.8%); atTarget=1; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20290106 | defend | evaluated=17; move=2/17 (11.8%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=3/16 (18.8%); atTarget=1; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20290106 | produce | evaluated=4; move=0/0 (n/a); atTarget=0; nonPositional=4; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=0/0 (n/a); atTarget=0; nonPositional=4; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290106 | CTRL_IDLE_ENGAGE | evaluated=9; move=1/9 (11.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=9; move=3/9 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290106 | L1_DEFEND | evaluated=46; move=11/46 (23.9%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=46; move=15/46 (32.6%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20290106 | defend | evaluated=46; move=11/46 (23.9%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=46; move=15/46 (32.6%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |

## Exact run count

- Total benchmark matches in this report: **24**.
- Per-case mod seeds: [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=1: 20290101, 20290102, 20290103, 20290104, 20290105, 20290106; [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=2: 20290101, 20290102, 20290103, 20290104, 20290105, 20290106.
- Cases included: [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=1; [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=2.

