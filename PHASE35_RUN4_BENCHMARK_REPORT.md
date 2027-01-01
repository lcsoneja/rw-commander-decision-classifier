# RW Commander A/B Benchmark Report

- Date: 2026-12-29T10:53:57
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
| bench-kingmiddle-t1-observe-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 19.42s wall) | @18000 tick 17760: credits=411.7003 units=18 (combatish=9) power=5850.0 | @36000/end tick 36000: credits=812.9013 units=33 (combatish=18) power=8150.0 | 1/81 (1.2%) | 21/81 (25.9%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | C (teamId=2) | LOST | 6310 (105.2s game; 15.05s wall) | @18000 tick 6240: credits=2154.95 units=3 (combatish=0) power=0.0 | @36000/end tick 6240: credits=2154.95 units=3 (combatish=0) power=0.0 | 0/14 (0.0%) | 6/14 (42.9%) | 0/0 | 4/87 | +30: move=9/39 (23.1%) keep=0/0 (n/a) dead=0 missing=0; +120: move=13/38 (34.2%) keep=0/0 (n/a) dead=0 missing=2 |
| bench-kingmiddle-t2-observe-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 19.04s wall) | @18000 tick 17760: credits=14890.1494 units=27 (combatish=19) power=12650.0 | @36000/end tick 36000: credits=13231.3489 units=57 (combatish=41) power=33600.0 | 0/78 (0.0%) | 1/78 (1.3%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 7680 (128.0s game; 16.51s wall) | @18000 tick 7200: credits=5889.7497 units=18 (combatish=7) power=4550.0 | @36000/end tick 7200: credits=5889.7497 units=18 (combatish=7) power=4550.0 | 0/17 (0.0%) | 0/17 (0.0%) | 0/0 | 6/130 | +30: move=39/104 (37.5%) keep=0/0 (n/a) dead=0 missing=0; +120: move=63/104 (60.6%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | B (teamId=1) | WON | 33120 (552.0s game; 19.66s wall) | @18000 tick 17910: credits=2097.4507 units=28 (combatish=15) power=9950.0 | @36000/end tick 32640: credits=4530.6527 units=113 (combatish=61) power=43900.0 | 0/71 (0.0%) | 22/71 (31.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 3360 (56.0s game; 15.43s wall) | @18000 tick 2880: credits=4562.5499 units=8 (combatish=4) power=2450.0 | @36000/end tick 2880: credits=4562.5499 units=8 (combatish=4) power=2450.0 | 0/7 (0.0%) | 0/7 (0.0%) | 0/0 | 3/56 | +30: move=1/32 (3.1%) keep=0/0 (n/a) dead=0 missing=0; +120: move=2/32 (6.2%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 19.01s wall) | @18000 tick 17760: credits=11121.3494 units=29 (combatish=21) power=14300.0 | @36000/end tick 36000: credits=468.5494 units=48 (combatish=35) power=20500.0 | 0/78 (0.0%) | 10/78 (12.8%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 12960 (216.0s game; 14.72s wall) | @18000 tick 12480: credits=144.8499 units=8 (combatish=2) power=1150.0 | @36000/end tick 12480: credits=144.8499 units=8 (combatish=2) power=1150.0 | 2/28 (7.1%) | 2/28 (7.1%) | 0/0 | 13/208 | +30: move=74/180 (41.1%) keep=0/0 (n/a) dead=0 missing=0; +120: move=95/180 (52.8%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | C (teamId=2) | LOST | 5050 (84.2s game; 14.64s wall) | @18000 tick 4800: credits=3007.1 units=1 (combatish=0) power=0.0 | @36000/end tick 4800: credits=3007.1 units=1 (combatish=0) power=0.0 | 3/11 (27.3%) | 4/11 (36.4%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 3840 (64.0s game; 14.83s wall) | @18000 tick 3360: credits=646.9499 units=9 (combatish=4) power=2450.0 | @36000/end tick 3360: credits=646.9499 units=9 (combatish=4) power=2450.0 | 0/8 (0.0%) | 0/8 (0.0%) | 0/0 | 2/127 | +30: move=4/36 (11.1%) keep=0/0 (n/a) dead=0 missing=2; +120: move=10/36 (27.8%) keep=0/0 (n/a) dead=0 missing=2 |
| bench-kingmiddle-t2-observe-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 17.59s wall) | @18000 tick 17760: credits=863.15 units=15 (combatish=6) power=3400.0 | @36000/end tick 36000: credits=295.9512 units=34 (combatish=15) power=9000.0 | 0/82 (0.0%) | 23/82 (28.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 6240 (104.0s game; 15.24s wall) | @18000 tick 5760: credits=7873.7498 units=11 (combatish=7) power=4550.0 | @36000/end tick 5760: credits=7873.7498 units=11 (combatish=7) power=4550.0 | 0/13 (0.0%) | 0/13 (0.0%) | 0/0 | 7/72 | +30: move=25/85 (29.4%) keep=0/0 (n/a) dead=0 missing=0; +120: move=36/85 (42.4%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 17.47s wall) | @18000 tick 17760: credits=288.1003 units=17 (combatish=8) power=5900.0 | @36000/end tick 36000: credits=4603.3027 units=88 (combatish=41) power=25400.0 | 0/78 (0.0%) | 15/78 (19.2%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | C (teamId=2) | LOST | 7610 (126.8s game; 16.42s wall) | @18000 tick 7200: credits=2812.65 units=3 (combatish=0) power=0.0 | @36000/end tick 7200: credits=2812.65 units=3 (combatish=0) power=0.0 | 0/17 (0.0%) | 6/17 (35.3%) | 0/0 | 3/77 | +30: move=6/35 (17.1%) keep=0/0 (n/a) dead=0 missing=0; +120: move=10/34 (29.4%) keep=0/0 (n/a) dead=0 missing=1 |
| bench-kingmiddle-t2-observe-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 18.59s wall) | @18000 tick 17760: credits=10498.1494 units=33 (combatish=25) power=16250.0 | @36000/end tick 36000: credits=13356.9496 units=96 (combatish=55) power=44100.0 | 0/77 (0.0%) | 11/77 (14.3%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 35040 (584.0s game; 20.05s wall) | @18000 tick 17760: credits=1731.9498 units=62 (combatish=20) power=12900.0 | @36000/end tick 34560: credits=2212.3513 units=168 (combatish=90) power=75200.0 | 0/76 (0.0%) | 9/76 (11.8%) | 0/0 | 55/263 | +30: move=554/904 (61.3%) keep=0/0 (n/a) dead=0 missing=2; +120: move=708/899 (78.8%) keep=0/0 (n/a) dead=0 missing=7 |
| bench-kingmiddle-t1-observe-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 17.76s wall) | @18000 tick 17760: credits=830.5002 units=14 (combatish=10) power=5600.0 | @36000/end tick 36000: credits=3114.5004 units=32 (combatish=22) power=16750.0 | 1/79 (1.3%) | 24/79 (30.4%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 5760 (96.0s game; 14.82s wall) | @18000 tick 5280: credits=3505.9 units=4 (combatish=1) power=700.0 | @36000/end tick 5280: credits=3505.9 units=4 (combatish=1) power=700.0 | 0/12 (0.0%) | 2/12 (16.7%) | 0/0 | 5/132 | +30: move=6/43 (14.0%) keep=0/0 (n/a) dead=0 missing=0; +120: move=7/43 (16.3%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | B (teamId=1) | LOST | 26990 (449.8s game; 15.78s wall) | @18000 tick 17760: credits=261.8499 units=1 (combatish=0) power=0.0 | @36000/end tick 26880: credits=261.8499 units=1 (combatish=0) power=0.0 | 39/57 (68.4%) | 45/57 (78.9%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 7200 (120.0s game; 16.06s wall) | @18000 tick 6720: credits=8272.1497 units=12 (combatish=8) power=5250.0 | @36000/end tick 6720: credits=8272.1497 units=12 (combatish=8) power=5250.0 | 0/15 (0.0%) | 0/15 (0.0%) | 0/0 | 7/144 | +30: move=36/108 (33.3%) keep=0/0 (n/a) dead=0 missing=0; +120: move=66/108 (61.1%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | B (teamId=1) | WON | 23520 (392.0s game; 16.47s wall) | @18000 tick 17760: credits=722.8 units=26 (combatish=14) power=9300.0 | @36000/end tick 23040: credits=1240.8 units=37 (combatish=20) power=14250.0 | 0/49 (0.0%) | 3/49 (6.1%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 4320 (72.0s game; 15.14s wall) | @18000 tick 3840: credits=1190.9499 units=7 (combatish=2) power=1050.0 | @36000/end tick 3840: credits=1190.9499 units=7 (combatish=2) power=1050.0 | 0/9 (0.0%) | 2/9 (22.2%) | 0/0 | 3/128 | +30: move=0/31 (0.0%) keep=0/0 (n/a) dead=0 missing=0; +120: move=3/31 (9.7%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | C (teamId=2) | WON | 5280 (88.0s game; 15.05s wall) | @18000 tick 4800: credits=7275.3498 units=9 (combatish=6) power=3850.0 | @36000/end tick 4800: credits=7275.3498 units=9 (combatish=6) power=3850.0 | 0/11 (0.0%) | 0/11 (0.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | B (teamId=1) | LOST | 5000 (83.3s game; 15.38s wall) | @18000 tick 4800: credits=3628.4999 units=2 (combatish=1) power=700.0 | @36000/end tick 4800: credits=3628.4999 units=2 (combatish=1) power=700.0 | 0/11 (0.0%) | 4/11 (36.4%) | 0/0 | 3/87 | +30: move=6/29 (20.7%) keep=0/0 (n/a) dead=0 missing=0; +120: move=6/28 (21.4%) keep=0/0 (n/a) dead=0 missing=1 |

## Orientation verification

Engine team letters are 0-based: `teamId=0` = Team A, `teamId=1` = Team B, `teamId=2` = Team C. `commanderTeam` below is derived directly from `team_letter(targetTeam)` and checked against the engine log's `[RWCommander] team N kept on built-in AI` line.

| targetTeam | Map | Commander team | Commander AI name (log) | Had starting units | Mod-controlled teams (log) | Journal team ids | Stock opponent teams | Preferences aiDifficulty | team 1 stock check |
|---:|---|---:|---|---:|---|---|---|---|---|
| 1 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | B (teamId=1) | AI - Impossible | true | [1] | [1] | C | ['3'] | n/a (targetTeam != 2) |
| 2 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | C (teamId=2) | AI - Impossible | true | [2] | [2] | B | ['3'] | PASS |

- Runtime log evidence for `targetTeam=1` (first run `bench-kingmiddle-t1-observe-s20261228`):
  - `2026-12-29 10:47:17.036 [main] INFO  JVM_MOD:RW Commander Decision Classifier - [RWCommander] team 1 kept on built-in AI (GAME_AI) with commander layer: AiPlayerState(teamId=1, name=AI - Impossible, enabled=true, mode=GAME_AI, agentId=rw-commander-classifier, controlledByGameAi=true, defeated=false, unitCount=1002, credits=4000.0, energy=0.0)`
- Runtime log evidence for `targetTeam=2` (first run `bench-kingmiddle-t2-observe-s20261228`):
  - `2026-12-29 10:47:51.752 [main] INFO  JVM_MOD:RW Commander Decision Classifier - [RWCommander] team 2 kept on built-in AI (GAME_AI) with commander layer: AiPlayerState(teamId=2, name=AI - Impossible, enabled=true, mode=GAME_AI, agentId=rw-commander-classifier, controlledByGameAi=true, defeated=false, unitCount=1002, credits=4000.0, energy=0.0)`

`TargetTeam2ScopeProbe` evidence:
- `PASS targetTeam=2 loads from commander.properties`
- `PASS default commandedTeams is blank`
- `PASS commandedTeamList is [2] -> multi-team controller inactive (single team)`
- `PASS team 2 is the only controlled team; team 1 is not listed`
- `RESULT: 4/4 checks passed`

## Summary: win rate by arm

| Arm | Valid matches | WON | LOST | UNKNOWN | Win rate (W/(W+L)) | Win share (W/valid) | N/A (no starting units) |
|---|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 3 | 2 | 7 | 3/5 (60.0%) | 3/12 (25.0%) | 0 |
| observeOnly=false | 12 | 9 | 3 | 0 | 9/12 (75.0%) | 9/12 (75.0%) | 0 |

`Win rate` excludes UNKNOWN from the denominator; `Win share` counts UNKNOWN as not a win. UNKNOWN is never counted as a win.

## Summary: win rate by map and orientation

| Map | targetTeam | Commander team | Stock opponent team(s) | Seeds | Observe W/L/U | Active W/L/U | Observe win rate | Active win rate |
|---|---:|---|---|---|---|---|---|---|
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | C | 20261228, 20261229, 20261230, 20261231, 20261232, 20261233 | 2/1/3 | 4/2/0 | 2/3 | 4/6 |
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | B | 20261228, 20261229, 20261230, 20261231, 20261232, 20261233 | 1/1/4 | 5/1/0 | 1/2 | 5/6 |

## Aggregate by orientation

| targetTeam | Commander team | Observe W/L/U | Observe win rate | Observe win share | Active W/L/U | Active win rate | Active win share |
|---:|---|---:|---|---:|---|---:|---:|
| 1 | B (teamId=1) | 2/1/3 | 2/3 | 2/6 | 4/2/0 | 4/6 | 4/6 |
| 2 | C (teamId=2) | 1/1/4 | 1/2 | 1/6 | 5/1/0 | 5/6 | 5/6 |

## Aggregate metrics by arm (valid matches only)

| Arm | Valid | Avg game ticks | Avg game duration | @18000 snapshots (n) | Avg @18000 credits | Avg @18000 units | Avg @18000 combat units | Avg @18000 power | L2 hold (pooled) | L2 hold (mean %) | L1_HOLD (pooled) | L1_HOLD (mean %) | Sweeper fires | Lease skips | Lease skip share | Fires per 1000 ticks | Failed orders/errors |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 28830.0 | 480.5s | 10 | 4198.5 | 20.8 | 12.7 | 8320.0 | 5.9% | 8.2% | 23.8% | 23.7% | 0 | 0 | n/a | 0.00 | 0/0 |
| observeOnly=false | 12 | 8776.7 | 146.3s | 1 | 1731.9 | 62.0 | 20.0 | 12900.0 | 0.9% | 0.6% | 13.7% | 14.4% | 111 | 1511 | 93.2% | 1.05 | 0/0 |

`@18000` aggregates include only matches whose last decision at/before tick 18000 was at tick >= 17000; earlier-ending matches use their final snapshot in the per-match table.

## Distinguishability

- Win-rate difference (active - observe): +15.0 percentage points (9/12 vs 3/5); descriptive only, engine global seed is uncontrolled.
- Win-share difference with UNKNOWN treated as not-win (active - observe): +50.0 percentage points (9/12 vs 3/12); descriptive only, engine global seed is uncontrolled.
- Arm win/loss counts differ: observeOnly=true 3W/2L (7 unknown), observeOnly=false 9W/3L (0 unknown). Descriptive only; engine global seed is uncontrolled.
- Mixed outcomes across valid matches: commander team 12W/5L.
- Sample size: 24 matches total; at most 6 mod seed(s) per map/orientation; each match has a different uncontrolled RWX global seed, so arm differences are descriptive only.

## L1_HOLD and sweeper cadence

| Arm | Valid matches | Decisions | L1_HOLD total | Mean L1_HOLD % | Sweeper fires | Sweeper lease skips | Skip share | Fires per 1000 ticks |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 752 | 179 | 23.7% | 0 | 0 | n/a | 0.00 |
| observeOnly=false | 12 | 227 | 31 | 14.4% | 111 | 1511 | 93.2% | 1.05 |

| Map | targetTeam | Observer L1_HOLD | Active L1_HOLD | Observer sweeper fires/skips | Active sweeper fires/skips |
|---|---:|---|---|---|---|
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | 21/81 (25.93%); 22/71 (30.99%); 4/11 (36.36%); 15/78 (19.23%); 24/79 (30.38%); 3/49 (6.12%) | 6/14 (42.86%); 0/7 (0.0%); 0/8 (0.0%); 6/17 (35.29%); 2/12 (16.67%); 2/9 (22.22%) | 0/0; 0/0; 0/0; 0/0; 0/0; 0/0 | 4/87; 3/56; 2/127; 3/77; 5/132; 3/128 |
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | 1/78 (1.28%); 10/78 (12.82%); 23/82 (28.05%); 11/77 (14.29%); 45/57 (78.95%); 0/11 (0.0%) | 0/17 (0.0%); 2/28 (7.14%); 0/13 (0.0%); 9/76 (11.84%); 0/15 (0.0%); 4/11 (36.36%) | 0/0; 0/0; 0/0; 0/0; 0/0; 0/0 | 6/130; 13/208; 7/72; 55/263; 7/144; 3/87 |

## Persistence by option (proxy, active arm only)

The API exposes only unit position and `currentTargetId`; these are proxies, not full command state.

| Run | Option | +30 evaluated: moveCloser / atTarget / nonPositional / dead / missing / retainingTargetId | +120 evaluated: moveCloser / atTarget / nonPositional / dead / missing / retainingTargetId |
|---|---|---|---|
| bench-kingmiddle-t1-active-s20261228 | CTRL_IDLE_ENGAGE | evaluated=5; move=1/5 (20.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=1/4 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | L1_DEFEND | evaluated=17; move=4/17 (23.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=6/17 (35.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | defend | evaluated=17; move=4/17 (23.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=6/17 (35.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | expand | evaluated=5; move=0/0 (n/a); atTarget=0; nonPositional=5; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=0/0 (n/a); atTarget=0; nonPositional=3; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | produce | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | CTRL_IDLE_ENGAGE | evaluated=8; move=1/8 (12.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=8; move=3/8 (37.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | L1_DEFEND | evaluated=36; move=11/36 (30.6%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=36; move=21/36 (58.3%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | L1_ENGAGE | evaluated=23; move=15/23 (65.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=23; move=17/23 (73.9%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | L1_REGROUP | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | defend | evaluated=36; move=11/36 (30.6%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=36; move=21/36 (58.3%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | produce | evaluated=6; move=0/0 (n/a); atTarget=0; nonPositional=6; dead=0; missing=0; retain=0/0 (n/a) | evaluated=6; move=0/0 (n/a); atTarget=0; nonPositional=6; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | CTRL_IDLE_ENGAGE | evaluated=4; move=1/4 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=2/4 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | L1_DEFEND | evaluated=14; move=0/14 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=14; move=0/14 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | defend | evaluated=14; move=0/14 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=14; move=0/14 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | CTRL_IDLE_ENGAGE | evaluated=14; move=2/14 (14.3%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=14; move=5/14 (35.7%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | L1_DEFEND | evaluated=41; move=14/41 (34.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=41; move=17/41 (41.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | L1_ENGAGE | evaluated=42; move=22/42 (52.4%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=42; move=28/42 (66.7%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | L1_SCOUT | evaluated=3; move=3/3 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=3/3 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | attack | evaluated=36; move=16/36 (44.4%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=36; move=22/36 (61.1%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | defend | evaluated=41; move=14/41 (34.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=41; move=17/41 (41.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | produce | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | scout | evaluated=3; move=3/3 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=3/3 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | CTRL_IDLE_ENGAGE | evaluated=2; move=0/2 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/2 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | L1_DEFEND | evaluated=18; move=2/17 (11.8%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=18; move=5/17 (29.4%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | defend | evaluated=18; move=2/17 (11.8%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=18; move=5/17 (29.4%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | CTRL_IDLE_ENGAGE | evaluated=9; move=4/9 (44.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=9; move=4/9 (44.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | L1_DEFEND | evaluated=29; move=4/29 (13.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=29; move=7/29 (24.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | L1_ENGAGE | evaluated=18; move=13/18 (72.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=18/18 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | defend | evaluated=29; move=4/29 (13.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=29; move=7/29 (24.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | produce | evaluated=3; move=0/0 (n/a); atTarget=0; nonPositional=3; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=0/0 (n/a); atTarget=0; nonPositional=3; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | CTRL_IDLE_ENGAGE | evaluated=3; move=0/3 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=0/2 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | L1_DEFEND | evaluated=13; move=1/13 (7.7%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=13; move=2/13 (15.4%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | L1_SCOUT | evaluated=3; move=2/3 (66.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=3/3 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | defend | evaluated=13; move=1/13 (7.7%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=13; move=2/13 (15.4%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | expand | evaluated=4; move=0/0 (n/a); atTarget=0; nonPositional=4; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=0/0 (n/a); atTarget=0; nonPositional=4; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | produce | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | scout | evaluated=3; move=2/3 (66.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=3/3 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | CTRL_IDLE_ENGAGE | evaluated=482; move=315/481 (65.5%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=482; move=380/479 (79.3%); atTarget=0; nonPositional=0; dead=0; missing=3; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | L1_DEFEND | evaluated=63; move=31/63 (49.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=63; move=40/63 (63.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | L1_ENGAGE | evaluated=92; move=54/92 (58.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=92; move=76/91 (83.5%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | L1_REGROUP | evaluated=15; move=9/14 (64.3%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=15; move=12/14 (85.7%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | L1_SCOUT | evaluated=23; move=11/23 (47.8%); atTarget=3; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=23; move=18/23 (78.3%); atTarget=3; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | attack | evaluated=168; move=103/168 (61.3%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=168; move=142/166 (85.5%); atTarget=2; nonPositional=0; dead=0; missing=2; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | defend | evaluated=63; move=31/63 (49.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=63; move=40/63 (63.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | produce | evaluated=40; move=0/0 (n/a); atTarget=0; nonPositional=40; dead=0; missing=0; retain=0/0 (n/a) | evaluated=40; move=0/0 (n/a); atTarget=0; nonPositional=40; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | CTRL_IDLE_ENGAGE | evaluated=5; move=0/5 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=1/5 (20.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | L1_DEFEND | evaluated=18; move=3/18 (16.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=3/18 (16.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | L1_ENGAGE | evaluated=1; move=0/1 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/1 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | attack | evaluated=1; move=0/1 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/1 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | defend | evaluated=18; move=3/18 (16.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=3/18 (16.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | expand | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | CTRL_IDLE_ENGAGE | evaluated=9; move=3/9 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=9; move=4/9 (44.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | L1_DEFEND | evaluated=35; move=8/35 (22.9%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=35; move=17/35 (48.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | L1_ENGAGE | evaluated=29; move=17/29 (58.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=29; move=28/29 (96.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | defend | evaluated=35; move=8/35 (22.9%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=35; move=17/35 (48.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | produce | evaluated=4; move=0/0 (n/a); atTarget=0; nonPositional=4; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=0/0 (n/a); atTarget=0; nonPositional=4; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | CTRL_IDLE_ENGAGE | evaluated=3; move=0/3 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=1/3 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | L1_DEFEND | evaluated=14; move=0/14 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=14; move=1/14 (7.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | defend | evaluated=14; move=0/14 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=14; move=1/14 (7.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | expand | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | CTRL_IDLE_ENGAGE | evaluated=3; move=0/3 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/2 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | L1_DEFEND | evaluated=13; move=3/13 (23.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=13; move=3/13 (23.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | defend | evaluated=13; move=3/13 (23.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=13; move=3/13 (23.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | produce | evaluated=4; move=0/0 (n/a); atTarget=0; nonPositional=4; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=0/0 (n/a); atTarget=0; nonPositional=3; dead=0; missing=1; retain=0/0 (n/a) |

## Exact run count

- Total benchmark matches in this report: **24**.
- Per-case mod seeds: [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=1: 20261228, 20261229, 20261230, 20261231, 20261232, 20261233; [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=2: 20261228, 20261229, 20261230, 20261231, 20261232, 20261233.
- Cases included: [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=1; [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=2.

