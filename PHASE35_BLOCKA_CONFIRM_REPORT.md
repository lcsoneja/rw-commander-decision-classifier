# RW Commander A/B Benchmark Report

- Date: 2026-12-29T14:19:50
- Repo: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier`
- AI difficulty: `aiDifficulty=3` (Impossible)
- Tick limit: `36000`; tick interval: `480`
- Mod seeds: `20261228, 20261229, 20261230, 20261231, 20261232, 20261233`
- Maps included: `[p3]King of the Middle_spectator_1v1 (2AI).tmx`
- Scope: spectator map only; all `[p2]` runs are excluded as evidence (Team A is the engine `Player` slot there).
- Matrix: 2 map/orientation case(s) x 2 arms x 6 seed(s) = 24 match(es)
- Orientation note: on this spectator map, starting units exist on team 1 (Team B) and team 2 (Team C); both are `AI - Impossible`.
- Artifact: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier\dist\rw-commander.jar` size `45412658` bytes, SHA-256 `d21a4744cc0d62ee9917d939d445d352b6fab8fe1496384b98df393b6430b287`
- Artifact modified: `2026-12-29T10:46:29+08:00`
- Determinism note: only the mod RNG seed is fixed; RWX's own global seed is uncontrolled and differs per match (recorded in the JSON/logs). All results are descriptive, not causal.
- Persistence is a proxy over position/currentTargetId (the API exposes no fuller command state); N/A for observeOnly.

## Per-match table

| Run | Map | targetTeam | Commander team | observeOnly | Winner | Commander outcome | Ticks (duration) | Economy/army @18000 | Economy/army @36000 or match end | L2 hold | L1_HOLD | Failed orders / errors | Sweeper fires/skips | Persistence |
|---|---|---:|---|---:|---|---|---|---|---|---|---|---|---|---|
| bench-kingmiddle-t1-observe-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | B (teamId=1) | WON | 6720 (112.0s game; 16.77s wall) | @18000 tick 6240: credits=977.2 units=11 (combatish=6) power=4050.0 | @36000/end tick 6240: credits=977.2 units=11 (combatish=6) power=4050.0 | 0/14 (0.0%) | 0/14 (0.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | none/undetermined | LOST | 7720 (128.7s game; 15.79s wall) | @18000 tick 7680: credits=3719.35 units=1 (combatish=0) power=0.0 | @36000/end tick 7680: credits=3719.35 units=1 (combatish=0) power=0.0 | 2/17 (11.8%) | 10/17 (58.8%) | 0/0 | 2/81 | +30: move=6/26 (23.1%) keep=0/0 (n/a) dead=0 missing=1; +120: move=8/26 (30.8%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | B (teamId=1) | LOST | 27170 (452.8s game; 18.18s wall) | @18000 tick 17760: credits=1420.0 units=17 (combatish=9) power=5500.0 | @36000/end tick 26880: credits=116.0001 units=2 (combatish=0) power=0.0 | 12/60 (20.0%) | 26/60 (43.3%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 8160 (136.0s game; 14.24s wall) | @18000 tick 7680: credits=228.0499 units=9 (combatish=5) power=2650.0 | @36000/end tick 7680: credits=228.0499 units=9 (combatish=5) power=2650.0 | 0/18 (0.0%) | 0/18 (0.0%) | 0/0 | 8/220 | +30: move=43/113 (38.1%) keep=0/0 (n/a) dead=0 missing=0; +120: move=45/107 (42.1%) keep=0/0 (n/a) dead=0 missing=6 |
| bench-kingmiddle-t1-observe-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | C (teamId=2) | LOST | 4620 (77.0s game; 14.77s wall) | @18000 tick 4320: credits=2879.45 units=1 (combatish=0) power=0.0 | @36000/end tick 4320: credits=2879.45 units=1 (combatish=0) power=0.0 | 1/10 (10.0%) | 2/10 (20.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 3360 (56.0s game; 19.29s wall) | @18000 tick 2880: credits=4562.5499 units=8 (combatish=4) power=2450.0 | @36000/end tick 2880: credits=4562.5499 units=8 (combatish=4) power=2450.0 | 0/7 (0.0%) | 0/7 (0.0%) | 0/0 | 3/56 | +30: move=7/32 (21.9%) keep=0/0 (n/a) dead=0 missing=0; +120: move=8/32 (25.0%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 19.47s wall) | @18000 tick 17760: credits=12337.3495 units=24 (combatish=16) power=9800.0 | @36000/end tick 36000: credits=9346.6494 units=119 (combatish=70) power=54850.0 | 0/78 (0.0%) | 1/78 (1.3%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 6720 (112.0s game; 14.46s wall) | @18000 tick 6240: credits=1127.6999 units=11 (combatish=5) power=2900.0 | @36000/end tick 6240: credits=1127.6999 units=11 (combatish=5) power=2900.0 | 0/14 (0.0%) | 0/14 (0.0%) | 0/0 | 8/81 | +30: move=23/101 (22.8%) keep=0/0 (n/a) dead=0 missing=0; +120: move=36/101 (35.6%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | C (teamId=2) | LOST | 17210 (286.8s game; 15.9s wall) | @18000 tick 16800: credits=17.8502 units=3 (combatish=1) power=900.0 | @36000/end tick 16800: credits=17.8502 units=3 (combatish=1) power=900.0 | 4/36 (11.1%) | 16/36 (44.4%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 4800 (80.0s game; 15.78s wall) | @18000 tick 4320: credits=2275.6499 units=7 (combatish=3) power=2100.0 | @36000/end tick 4320: credits=2275.6499 units=7 (combatish=3) power=2100.0 | 0/10 (0.0%) | 0/10 (0.0%) | 0/0 | 4/59 | +30: move=8/47 (17.0%) keep=0/0 (n/a) dead=0 missing=0; +120: move=17/45 (37.8%) keep=0/0 (n/a) dead=0 missing=2 |
| bench-kingmiddle-t2-observe-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 18.9s wall) | @18000 tick 17760: credits=1577.0003 units=31 (combatish=18) power=10950.0 | @36000/end tick 36000: credits=1236.4021 units=47 (combatish=19) power=14350.0 | 0/85 (0.0%) | 7/85 (8.2%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 7680 (128.0s game; 19.03s wall) | @18000 tick 7200: credits=6371.3497 units=17 (combatish=7) power=4550.0 | @36000/end tick 7200: credits=6371.3497 units=17 (combatish=7) power=4550.0 | 0/16 (0.0%) | 0/16 (0.0%) | 0/0 | 5/257 | +30: move=28/90 (31.1%) keep=0/0 (n/a) dead=0 missing=0; +120: move=45/88 (51.1%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 23.78s wall) | @18000 tick 18000: credits=2653.7003 units=19 (combatish=8) power=4900.0 | @36000/end tick 36000: credits=1036.5016 units=38 (combatish=14) power=8100.0 | 0/88 (0.0%) | 15/88 (17.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | none/undetermined | UNKNOWN | 36000 (600.0s game; 21.55s wall) | @18000 tick 17760: credits=3671.3506 units=12 (combatish=2) power=1800.0 | @36000/end tick 36000: credits=2224.7522 units=77 (combatish=29) power=21000.0 | 9/86 (10.5%) | 31/86 (36.0%) | 0/0 | 45/239 | +30: move=288/527 (54.6%) keep=0/0 (n/a) dead=0 missing=4; +120: move=364/511 (71.2%) keep=0/0 (n/a) dead=0 missing=20 |
| bench-kingmiddle-t2-observe-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 23.87s wall) | @18000 tick 17760: credits=1277.7002 units=27 (combatish=12) power=7050.0 | @36000/end tick 36000: credits=1366.9016 units=35 (combatish=16) power=8400.0 | 0/88 (0.0%) | 5/88 (5.7%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 7680 (128.0s game; 24.01s wall) | @18000 tick 7200: credits=6971.3497 units=17 (combatish=7) power=4550.0 | @36000/end tick 7200: credits=6971.3497 units=17 (combatish=7) power=4550.0 | 0/16 (0.0%) | 0/16 (0.0%) | 0/0 | 6/155 | +30: move=42/109 (38.5%) keep=0/0 (n/a) dead=0 missing=0; +120: move=55/109 (50.5%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | C (teamId=2) | LOST | 7900 (131.7s game; 19.65s wall) | @18000 tick 7680: credits=3482.55 units=1 (combatish=0) power=0.0 | @36000/end tick 7680: credits=3482.55 units=1 (combatish=0) power=0.0 | 2/17 (11.8%) | 9/17 (52.9%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 4320 (72.0s game; 19.04s wall) | @18000 tick 3840: credits=1907.4999 units=6 (combatish=2) power=1400.0 | @36000/end tick 3840: credits=1907.4999 units=6 (combatish=2) power=1400.0 | 0/9 (0.0%) | 1/9 (11.1%) | 0/0 | 4/59 | +30: move=7/38 (18.4%) keep=0/0 (n/a) dead=0 missing=0; +120: move=8/38 (21.1%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | C (teamId=2) | WON | 4800 (80.0s game; 23.03s wall) | @18000 tick 4320: credits=6476.1498 units=9 (combatish=6) power=3850.0 | @36000/end tick 4320: credits=6476.1498 units=9 (combatish=6) power=3850.0 | 0/10 (0.0%) | 0/10 (0.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 9600 (160.0s game; 24.63s wall) | @18000 tick 9120: credits=3317.3497 units=26 (combatish=9) power=5600.0 | @36000/end tick 9120: credits=3317.3497 units=26 (combatish=9) power=5600.0 | 0/20 (0.0%) | 0/20 (0.0%) | 0/0 | 11/129 | +30: move=51/152 (33.6%) keep=0/0 (n/a) dead=0 missing=0; +120: move=72/152 (47.4%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | C (teamId=2) | LOST | 5150 (85.8s game; 23.73s wall) | @18000 tick 4800: credits=2906.6 units=1 (combatish=0) power=0.0 | @36000/end tick 4800: credits=2906.6 units=1 (combatish=0) power=0.0 | 2/11 (18.2%) | 3/11 (27.3%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 3840 (64.0s game; 20.68s wall) | @18000 tick 3360: credits=5879.7499 units=8 (combatish=4) power=2450.0 | @36000/end tick 3360: credits=5879.7499 units=8 (combatish=4) power=2450.0 | 0/8 (0.0%) | 0/8 (0.0%) | 0/0 | 3/91 | +30: move=5/37 (13.5%) keep=0/0 (n/a) dead=0 missing=0; +120: move=9/37 (24.3%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | B (teamId=1) | LOST | 7300 (121.7s game; 23.7s wall) | @18000 tick 7200: credits=1911.5999 units=1 (combatish=0) power=0.0 | @36000/end tick 7200: credits=1911.5999 units=1 (combatish=0) power=0.0 | 0/16 (0.0%) | 6/16 (37.5%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 5760 (96.0s game; 20.64s wall) | @18000 tick 5280: credits=3061.6499 units=8 (combatish=5) power=3150.0 | @36000/end tick 5280: credits=3061.6499 units=8 (combatish=5) power=3150.0 | 0/13 (0.0%) | 0/13 (0.0%) | 0/0 | 4/182 | +30: move=17/82 (20.7%) keep=0/0 (n/a) dead=0 missing=0; +120: move=29/82 (35.4%) keep=0/0 (n/a) dead=0 missing=0 |

## Orientation verification

Engine team letters are 0-based: `teamId=0` = Team A, `teamId=1` = Team B, `teamId=2` = Team C. `commanderTeam` below is derived directly from `team_letter(targetTeam)` and checked against the engine log's `[RWCommander] team N kept on built-in AI` line.

| targetTeam | Map | Commander team | Commander AI name (log) | Had starting units | Mod-controlled teams (log) | Journal team ids | Stock opponent teams | Preferences aiDifficulty | team 1 stock check |
|---:|---|---:|---|---:|---|---|---|---|---|
| 1 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | B (teamId=1) | AI - Impossible | true | [1] | [1] | C | ['3'] | n/a (targetTeam != 2) |
| 2 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | C (teamId=2) | AI - Impossible | true | [2] | [2] | B | ['3'] | PASS |

- Runtime log evidence for `targetTeam=1` (first run `bench-kingmiddle-t1-observe-s20261228`):
  - `2026-12-29 14:12:00.339 [main] INFO  JVM_MOD:RW Commander Decision Classifier - [RWCommander] team 1 kept on built-in AI (GAME_AI) with commander layer: AiPlayerState(teamId=1, name=AI - Impossible, enabled=true, mode=GAME_AI, agentId=rw-commander-classifier, controlledByGameAi=true, defeated=false, unitCount=1002, credits=4000.0, energy=0.0)`
- Runtime log evidence for `targetTeam=2` (first run `bench-kingmiddle-t2-observe-s20261228`):
  - `2026-12-29 14:12:32.698 [main] INFO  JVM_MOD:RW Commander Decision Classifier - [RWCommander] team 2 kept on built-in AI (GAME_AI) with commander layer: AiPlayerState(teamId=2, name=AI - Impossible, enabled=true, mode=GAME_AI, agentId=rw-commander-classifier, controlledByGameAi=true, defeated=false, unitCount=1002, credits=4000.0, energy=0.0)`

`TargetTeam2ScopeProbe` evidence:
- `PASS targetTeam=2 loads from commander.properties`
- `PASS default commandedTeams is blank`
- `PASS commandedTeamList is [2] -> multi-team controller inactive (single team)`
- `PASS team 2 is the only controlled team; team 1 is not listed`
- `RESULT: 4/4 checks passed`

## Summary: win rate by arm

| Arm | Valid matches | WON | LOST | UNKNOWN | Win rate (W/(W+L)) | Win share (W/valid) | N/A (no starting units) |
|---|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 2 | 6 | 4 | 2/8 (25.0%) | 2/12 (16.7%) | 0 |
| observeOnly=false | 12 | 10 | 1 | 1 | 10/11 (90.9%) | 10/12 (83.3%) | 0 |

`Win rate` excludes UNKNOWN from the denominator; `Win share` counts UNKNOWN as not a win. UNKNOWN is never counted as a win.

## Summary: win rate by map and orientation

| Map | targetTeam | Commander team | Stock opponent team(s) | Seeds | Observe W/L/U | Active W/L/U | Observe win rate | Active win rate |
|---|---:|---|---|---|---|---|---|---|
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | C | 20261228, 20261229, 20261230, 20261231, 20261232, 20261233 | 1/4/1 | 4/1/1 | 1/5 | 4/5 |
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | B | 20261228, 20261229, 20261230, 20261231, 20261232, 20261233 | 1/2/3 | 6/0/0 | 1/3 | 6/6 |

## Aggregate by orientation

| targetTeam | Commander team | Observe W/L/U | Observe win rate | Observe win share | Active W/L/U | Active win rate | Active win share |
|---:|---|---:|---|---:|---|---:|---:|
| 1 | B (teamId=1) | 1/4/1 | 1/5 | 1/6 | 4/1/1 | 4/5 | 4/6 |
| 2 | C (teamId=2) | 1/2/3 | 1/3 | 1/6 | 6/0/0 | 6/6 | 6/6 |

## Aggregate metrics by arm (valid matches only)

| Arm | Valid | Avg game ticks | Avg game duration | @18000 snapshots (n) | Avg @18000 credits | Avg @18000 units | Avg @18000 combat units | Avg @18000 power | L2 hold (pooled) | L2 hold (mean %) | L1_HOLD (pooled) | L1_HOLD (mean %) | Sweeper fires | Lease skips | Lease skip share | Fires per 1000 ticks | Failed orders/errors |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 18739.2 | 312.3s | 5 | 3853.2 | 23.6 | 12.6 | 7640.0 | 4.1% | 5.9% | 17.5% | 21.5% | 0 | 0 | n/a | 0.00 | 0/0 |
| observeOnly=false | 12 | 8803.3 | 146.7s | 1 | 3671.4 | 12.0 | 2.0 | 1800.0 | 4.7% | 1.9% | 17.9% | 8.8% | 103 | 1609 | 94.0% | 0.98 | 0/0 |

`@18000` aggregates include only matches whose last decision at/before tick 18000 was at tick >= 17000; earlier-ending matches use their final snapshot in the per-match table.

## Distinguishability

- Win-rate difference (active - observe): +65.9 percentage points (10/11 vs 2/8); descriptive only, engine global seed is uncontrolled.
- Win-share difference with UNKNOWN treated as not-win (active - observe): +66.7 percentage points (10/12 vs 2/12); descriptive only, engine global seed is uncontrolled.
- Arm win/loss counts differ: observeOnly=true 2W/6L (4 unknown), observeOnly=false 10W/1L (1 unknown). Descriptive only; engine global seed is uncontrolled.
- Mixed outcomes across valid matches: commander team 12W/7L.
- Sample size: 24 matches total; at most 6 mod seed(s) per map/orientation; each match has a different uncontrolled RWX global seed, so arm differences are descriptive only.

## L1_HOLD and sweeper cadence

| Arm | Valid matches | Decisions | L1_HOLD total | Mean L1_HOLD % | Sweeper fires | Sweeper lease skips | Skip share | Fires per 1000 ticks |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 513 | 90 | 21.5% | 0 | 0 | n/a | 0.00 |
| observeOnly=false | 12 | 234 | 42 | 8.8% | 103 | 1609 | 94.0% | 0.98 |

| Map | targetTeam | Observer L1_HOLD | Active L1_HOLD | Observer sweeper fires/skips | Active sweeper fires/skips |
|---|---:|---|---|---|---|
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | 0/14 (0.0%); 2/10 (20.0%); 16/36 (44.44%); 15/88 (17.05%); 9/17 (52.94%); 3/11 (27.27%) | 10/17 (58.82%); 0/7 (0.0%); 0/10 (0.0%); 31/86 (36.05%); 1/9 (11.11%); 0/8 (0.0%) | 0/0; 0/0; 0/0; 0/0; 0/0; 0/0 | 2/81; 3/56; 4/59; 45/239; 4/59; 3/91 |
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | 26/60 (43.33%); 1/78 (1.28%); 7/85 (8.24%); 5/88 (5.68%); 0/10 (0.0%); 6/16 (37.5%) | 0/18 (0.0%); 0/14 (0.0%); 0/16 (0.0%); 0/16 (0.0%); 0/20 (0.0%); 0/13 (0.0%) | 0/0; 0/0; 0/0; 0/0; 0/0; 0/0 | 8/220; 8/81; 5/257; 6/155; 11/129; 4/182 |

## Persistence by option (proxy, active arm only)

The API exposes only unit position and `currentTargetId`; these are proxies, not full command state.

| Run | Option | +30 evaluated: moveCloser / atTarget / nonPositional / dead / missing / retainingTargetId | +120 evaluated: moveCloser / atTarget / nonPositional / dead / missing / retainingTargetId |
|---|---|---|---|
| bench-kingmiddle-t1-active-s20261228 | CTRL_IDLE_ENGAGE | evaluated=2; move=0/2 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/2 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | L1_DEFEND | evaluated=12; move=3/12 (25.0%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=12; move=4/12 (33.3%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | defend | evaluated=12; move=3/12 (25.0%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=12; move=4/12 (33.3%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | expand | evaluated=6; move=0/0 (n/a); atTarget=0; nonPositional=5; dead=0; missing=1; retain=0/0 (n/a) | evaluated=5; move=0/0 (n/a); atTarget=0; nonPositional=5; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | produce | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | CTRL_IDLE_ENGAGE | evaluated=11; move=3/11 (27.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=11; move=5/11 (45.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | L1_DEFEND | evaluated=48; move=17/48 (35.4%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=48; move=18/46 (39.1%); atTarget=1; nonPositional=0; dead=0; missing=2; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | L1_REGROUP | evaluated=3; move=3/3 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=2/2 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | defend | evaluated=48; move=17/48 (35.4%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=48; move=18/46 (39.1%); atTarget=1; nonPositional=0; dead=0; missing=2; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | retreat | evaluated=3; move=3/3 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=2/2 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | CTRL_IDLE_ENGAGE | evaluated=4; move=1/4 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=2/4 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | L1_DEFEND | evaluated=14; move=3/14 (21.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=14; move=3/14 (21.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | defend | evaluated=14; move=3/14 (21.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=14; move=3/14 (21.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | CTRL_IDLE_ENGAGE | evaluated=9; move=1/9 (11.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=9; move=4/9 (44.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | L1_DEFEND | evaluated=46; move=11/46 (23.9%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=46; move=16/46 (34.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | defend | evaluated=46; move=11/46 (23.9%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=46; move=16/46 (34.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | CTRL_IDLE_ENGAGE | evaluated=4; move=2/4 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=2/4 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | L1_DEFEND | evaluated=21; move=3/21 (14.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=21; move=7/20 (35.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | L1_REGROUP | evaluated=1; move=0/1 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | defend | evaluated=21; move=3/21 (14.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=21; move=7/20 (35.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | produce | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | CTRL_IDLE_ENGAGE | evaluated=7; move=5/7 (71.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=3/5 (60.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | L1_DEFEND | evaluated=28; move=4/28 (14.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=28; move=9/28 (32.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | L1_ENGAGE | evaluated=27; move=15/27 (55.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=27; move=24/27 (88.9%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | defend | evaluated=28; move=4/28 (14.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=28; move=9/28 (32.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | produce | evaluated=6; move=0/0 (n/a); atTarget=0; nonPositional=6; dead=0; missing=0; retain=0/0 (n/a) | evaluated=6; move=0/0 (n/a); atTarget=0; nonPositional=6; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | CTRL_IDLE_ENGAGE | evaluated=100; move=53/100 (53.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=100; move=64/99 (64.6%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | L1_DEFEND | evaluated=44; move=22/44 (50.0%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=44; move=25/41 (61.0%); atTarget=1; nonPositional=0; dead=0; missing=3; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | L1_ENGAGE | evaluated=232; move=125/230 (54.3%); atTarget=6; nonPositional=0; dead=0; missing=2; retain=0/0 (n/a) | evaluated=232; move=163/226 (72.1%); atTarget=6; nonPositional=0; dead=0; missing=6; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | L1_REGROUP | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | L1_SCOUT | evaluated=10; move=5/10 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=10; move=9/9 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | attack | evaluated=82; move=51/82 (62.2%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=82; move=66/82 (80.5%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | defend | evaluated=44; move=22/44 (50.0%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=44; move=25/41 (61.0%); atTarget=1; nonPositional=0; dead=0; missing=3; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | expand | evaluated=28; move=0/0 (n/a); atTarget=0; nonPositional=28; dead=0; missing=0; retain=0/0 (n/a) | evaluated=28; move=0/0 (n/a); atTarget=0; nonPositional=28; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | produce | evaluated=6; move=0/0 (n/a); atTarget=0; nonPositional=6; dead=0; missing=0; retain=0/0 (n/a) | evaluated=6; move=0/0 (n/a); atTarget=0; nonPositional=6; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | retreat | evaluated=12; move=6/11 (54.5%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=12; move=6/7 (85.7%); atTarget=0; nonPositional=0; dead=0; missing=5; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | scout | evaluated=6; move=4/6 (66.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=6; move=6/6 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | CTRL_IDLE_ENGAGE | evaluated=10; move=3/10 (30.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=10; move=7/10 (70.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | L1_DEFEND | evaluated=29; move=7/29 (24.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=29; move=6/29 (20.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | L1_ENGAGE | evaluated=41; move=25/41 (61.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=41; move=36/41 (87.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | defend | evaluated=29; move=7/29 (24.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=29; move=6/29 (20.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | produce | evaluated=6; move=0/0 (n/a); atTarget=0; nonPositional=6; dead=0; missing=0; retain=0/0 (n/a) | evaluated=6; move=0/0 (n/a); atTarget=0; nonPositional=6; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | CTRL_IDLE_ENGAGE | evaluated=4; move=1/4 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=2/4 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | L1_DEFEND | evaluated=17; move=3/17 (17.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=3/17 (17.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | defend | evaluated=17; move=3/17 (17.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=3/17 (17.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | produce | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | CTRL_IDLE_ENGAGE | evaluated=13; move=3/13 (23.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=13; move=5/13 (38.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | L1_DEFEND | evaluated=42; move=11/42 (26.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=42; move=14/42 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | L1_ENGAGE | evaluated=54; move=25/54 (46.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=54; move=38/54 (70.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | L1_SCOUT | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | defend | evaluated=42; move=11/42 (26.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=42; move=14/42 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | produce | evaluated=8; move=0/0 (n/a); atTarget=0; nonPositional=8; dead=0; missing=0; retain=0/0 (n/a) | evaluated=8; move=0/0 (n/a); atTarget=0; nonPositional=8; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | CTRL_IDLE_ENGAGE | evaluated=3; move=1/3 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=1/3 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | L1_DEFEND | evaluated=17; move=2/17 (11.8%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=4/17 (23.5%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | defend | evaluated=17; move=2/17 (11.8%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=4/17 (23.5%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | CTRL_IDLE_ENGAGE | evaluated=4; move=1/4 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=1/4 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | L1_DEFEND | evaluated=39; move=8/39 (20.5%); atTarget=3; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=39; move=14/39 (35.9%); atTarget=3; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | defend | evaluated=39; move=8/39 (20.5%); atTarget=3; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=39; move=14/39 (35.9%); atTarget=3; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |

## Exact run count

- Total benchmark matches in this report: **24**.
- Per-case mod seeds: [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=1: 20261228, 20261229, 20261230, 20261231, 20261232, 20261233; [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=2: 20261228, 20261229, 20261230, 20261231, 20261232, 20261233.
- Cases included: [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=1; [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=2.

