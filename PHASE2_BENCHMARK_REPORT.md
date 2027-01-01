# Phase 2 Benchmark Report

- Date: 2026-12-29T00:55:58
- Repo: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier`
- AI difficulty: `aiDifficulty=3` (Impossible)
- Tick limit: `36000`; tick interval: `480`
- Mod seeds: `20261228, 20261229, 20261230, 20261231, 20261232, 20261233`
- Maps included: `[p3]King of the Middle_spectator_1v1 (2AI).tmx`
- Scope: spectator map only; all `[p2]` runs are excluded as evidence (Team A is the engine `Player` slot there).
- Matrix: 2 map/orientation case(s) x 2 arms x 6 seed(s) = 24 match(es)
- Orientation note: on this spectator map, starting units exist on team 1 (Team B) and team 2 (Team C); both are `AI - Impossible`.
- Artifact: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier\dist\rw-commander.jar` size `45374968` bytes, SHA-256 `e8131faa89fbb5044910a70c68cae1486b0112c44bbca16e8ef61970654d0cf0`
- Artifact modified: `2026-12-29T00:01:32+08:00`
- Determinism note: only the mod RNG seed is fixed; RWX's own global seed is uncontrolled and differs per match (recorded in the JSON/logs). All results are descriptive, not causal.
- Persistence is a proxy over position/currentTargetId (the API exposes no fuller command state); N/A for observeOnly.

## Per-match table

| Run | Map | targetTeam | Commander team | observeOnly | Winner | Commander outcome | Ticks (duration) | Economy/army @18000 | Economy/army @36000 or match end | L2 hold | L1_HOLD | Failed orders / errors | Sweeper fires/skips | Persistence |
|---|---|---:|---|---:|---|---|---|---|---|---|---|---|---|---|
| bench-kingmiddle-t1-observe-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 16.9s wall) | @18000 tick 17760: credits=2540.2503 units=23 (combatish=10) power=7200.0 | @36000/end tick 36000: credits=3654.8518 units=100 (combatish=57) power=41500.0 | 6/83 (7.2%) | 32/83 (38.6%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 4320 (72.0s game; 13.84s wall) | @18000 tick 3840: credits=2254.2499 units=9 (combatish=3) power=1400.0 | @36000/end tick 3840: credits=2254.2499 units=9 (combatish=3) power=1400.0 | 0/9 (0.0%) | 0/9 (0.0%) | 0/0 | 3/103 | +30: move=10/41 (24.4%) keep=0/0 (n/a) dead=0 missing=0; +120: move=12/39 (30.8%) keep=0/0 (n/a) dead=0 missing=2 |
| bench-kingmiddle-t2-observe-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | C (teamId=2) | WON | 8160 (136.0s game; 12.99s wall) | @18000 tick 7680: credits=161.3999 units=11 (combatish=7) power=3400.0 | @36000/end tick 7680: credits=161.3999 units=11 (combatish=7) power=3400.0 | 0/18 (0.0%) | 0/18 (0.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 6720 (112.0s game; 13.95s wall) | @18000 tick 6240: credits=7972.9498 units=11 (combatish=7) power=4550.0 | @36000/end tick 6240: credits=7972.9498 units=11 (combatish=7) power=4550.0 | 0/14 (0.0%) | 0/14 (0.0%) | 0/0 | 5/130 | +30: move=39/106 (36.8%) keep=0/0 (n/a) dead=0 missing=0; +120: move=48/106 (45.3%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | B (teamId=1) | WON | 31680 (528.0s game; 16.61s wall) | @18000 tick 17760: credits=3748.6502 units=31 (combatish=15) power=7600.0 | @36000/end tick 31200: credits=2204.4512 units=97 (combatish=45) power=34250.0 | 2/66 (3.0%) | 23/66 (34.8%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 8640 (144.0s game; 14.41s wall) | @18000 tick 8160: credits=290.55 units=12 (combatish=7) power=3300.0 | @36000/end tick 8160: credits=290.55 units=12 (combatish=7) power=3300.0 | 7/18 (38.9%) | 10/18 (55.6%) | 0/0 | 9/114 | +30: move=7/47 (14.9%) keep=0/0 (n/a) dead=0 missing=0; +120: move=8/47 (17.0%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | B (teamId=1) | LOST | 4410 (73.5s game; 14.9s wall) | @18000 tick 4320: credits=5828.1999 units=2 (combatish=1) power=350.0 | @36000/end tick 4320: credits=5828.1999 units=2 (combatish=1) power=350.0 | 1/11 (9.1%) | 1/11 (9.1%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 7680 (128.0s game; 15.13s wall) | @18000 tick 7200: credits=6771.3497 units=14 (combatish=9) power=5950.0 | @36000/end tick 7200: credits=6771.3497 units=14 (combatish=9) power=5950.0 | 0/16 (0.0%) | 0/16 (0.0%) | 0/0 | 6/114 | +30: move=36/101 (35.6%) keep=0/0 (n/a) dead=0 missing=0; +120: move=50/101 (49.5%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | C (teamId=2) | LOST | 7570 (126.2s game; 14.05s wall) | @18000 tick 7200: credits=1511.8499 units=2 (combatish=0) power=0.0 | @36000/end tick 7200: credits=1511.8499 units=2 (combatish=0) power=0.0 | 0/16 (0.0%) | 6/16 (37.5%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 4320 (72.0s game; 13.83s wall) | @18000 tick 3840: credits=1731.7499 units=7 (combatish=3) power=1750.0 | @36000/end tick 3840: credits=1731.7499 units=7 (combatish=3) power=1750.0 | 0/9 (0.0%) | 0/9 (0.0%) | 0/0 | 3/127 | +30: move=4/43 (9.3%) keep=0/0 (n/a) dead=0 missing=2; +120: move=10/43 (23.3%) keep=0/0 (n/a) dead=0 missing=2 |
| bench-kingmiddle-t2-observe-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 16.0s wall) | @18000 tick 17760: credits=12504.1495 units=28 (combatish=19) power=13250.0 | @36000/end tick 36000: credits=1195.7488 units=46 (combatish=29) power=33650.0 | 0/80 (0.0%) | 31/80 (38.8%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | B (teamId=1) | LOST | 6220 (103.7s game; 14.0s wall) | @18000 tick 5760: credits=4744.8499 units=2 (combatish=0) power=0.0 | @36000/end tick 5760: credits=4744.8499 units=2 (combatish=0) power=0.0 | 2/14 (14.3%) | 4/14 (28.6%) | 0/0 | 6/66 | +30: move=15/46 (32.6%) keep=0/0 (n/a) dead=0 missing=0; +120: move=16/45 (35.6%) keep=0/0 (n/a) dead=0 missing=1 |
| bench-kingmiddle-t1-observe-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | B (teamId=1) | WON | 4320 (72.0s game; 14.02s wall) | @18000 tick 3840: credits=879.7499 units=8 (combatish=3) power=1750.0 | @36000/end tick 3840: credits=879.7499 units=8 (combatish=3) power=1750.0 | 0/9 (0.0%) | 0/9 (0.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 3840 (64.0s game; 13.81s wall) | @18000 tick 3360: credits=6163.4999 units=7 (combatish=4) power=2450.0 | @36000/end tick 3360: credits=6163.4999 units=7 (combatish=4) power=2450.0 | 0/8 (0.0%) | 0/8 (0.0%) | 0/0 | 3/133 | +30: move=0/37 (0.0%) keep=0/0 (n/a) dead=0 missing=2; +120: move=3/37 (8.1%) keep=0/0 (n/a) dead=0 missing=2 |
| bench-kingmiddle-t2-observe-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | B (teamId=1) | LOST | 19330 (322.2s game; 14.19s wall) | @18000 tick 17760: credits=111.4499 units=1 (combatish=0) power=0.0 | @36000/end tick 19200: credits=111.4499 units=1 (combatish=0) power=0.0 | 26/44 (59.1%) | 27/44 (61.4%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 10080 (168.0s game; 14.28s wall) | @18000 tick 9600: credits=3613.7497 units=26 (combatish=10) power=6750.0 | @36000/end tick 9600: credits=3613.7497 units=26 (combatish=10) power=6750.0 | 0/21 (0.0%) | 0/21 (0.0%) | 0/0 | 8/119 | +30: move=57/163 (35.0%) keep=0/0 (n/a) dead=0 missing=0; +120: move=115/163 (70.6%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | B (teamId=1) | WON | 34080 (568.0s game; 16.11s wall) | @18000 tick 17760: credits=1065.8506 units=36 (combatish=21) power=12400.0 | @36000/end tick 33600: credits=3396.6532 units=113 (combatish=57) power=41550.0 | 2/73 (2.7%) | 24/73 (32.9%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | C (teamId=2) | LOST | 6260 (104.3s game; 13.58s wall) | @18000 tick 6240: credits=3751.35 units=1 (combatish=0) power=0.0 | @36000/end tick 6240: credits=3751.35 units=1 (combatish=0) power=0.0 | 4/14 (28.6%) | 5/14 (35.7%) | 0/0 | 4/59 | +30: move=6/43 (14.0%) keep=0/0 (n/a) dead=0 missing=0; +120: move=6/41 (14.6%) keep=0/0 (n/a) dead=0 missing=3 |
| bench-kingmiddle-t2-observe-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | C (teamId=2) | WON | 5280 (88.0s game; 13.66s wall) | @18000 tick 4800: credits=6575.3498 units=10 (combatish=6) power=3850.0 | @36000/end tick 4800: credits=6575.3498 units=10 (combatish=6) power=3850.0 | 0/11 (0.0%) | 0/11 (0.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 10560 (176.0s game; 13.43s wall) | @18000 tick 10080: credits=94.7999 units=11 (combatish=5) power=2600.0 | @36000/end tick 10080: credits=94.7999 units=11 (combatish=5) power=2600.0 | 0/22 (0.0%) | 0/22 (0.0%) | 0/0 | 13/99 | +30: move=56/126 (44.4%) keep=0/0 (n/a) dead=0 missing=0; +120: move=75/126 (59.5%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | B (teamId=1) | WON | 4800 (80.0s game; 14.12s wall) | @18000 tick 4320: credits=1857.1999 units=7 (combatish=3) power=1750.0 | @36000/end tick 4320: credits=1857.1999 units=7 (combatish=3) power=1750.0 | 0/10 (0.0%) | 0/10 (0.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 3840 (64.0s game; 13.61s wall) | @18000 tick 3360: credits=5716.9499 units=8 (combatish=4) power=2450.0 | @36000/end tick 3360: credits=5716.9499 units=8 (combatish=4) power=2450.0 | 0/8 (0.0%) | 0/8 (0.0%) | 0/0 | 2/97 | +30: move=16/36 (44.4%) keep=0/0 (n/a) dead=0 missing=0; +120: move=16/36 (44.4%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | C (teamId=2) | WON | 4800 (80.0s game; 13.58s wall) | @18000 tick 4320: credits=6476.1498 units=9 (combatish=5) power=3150.0 | @36000/end tick 4320: credits=6476.1498 units=9 (combatish=5) power=3150.0 | 0/10 (0.0%) | 0/10 (0.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 8160 (136.0s game; 13.86s wall) | @18000 tick 7680: credits=251.5499 units=11 (combatish=3) power=1750.0 | @36000/end tick 7680: credits=251.5499 units=11 (combatish=3) power=1750.0 | 1/18 (5.6%) | 0/18 (0.0%) | 0/0 | 10/116 | +30: move=19/86 (22.1%) keep=0/0 (n/a) dead=0 missing=0; +120: move=39/86 (45.3%) keep=0/0 (n/a) dead=0 missing=0 |

## Orientation verification

Engine team letters are 0-based: `teamId=0` = Team A, `teamId=1` = Team B, `teamId=2` = Team C. `commanderTeam` below is derived directly from `team_letter(targetTeam)` and checked against the engine log's `[RWCommander] team N kept on built-in AI` line.

| targetTeam | Map | Commander team | Commander AI name (log) | Had starting units | Mod-controlled teams (log) | Journal team ids | Stock opponent teams | Preferences aiDifficulty | team 1 stock check |
|---:|---|---:|---|---:|---|---|---|---|---|
| 1 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | B (teamId=1) | AI - Impossible | true | [1] | [1] | C | ['3'] | n/a (targetTeam != 2) |
| 2 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | C (teamId=2) | AI - Impossible | true | [2] | [2] | B | ['3'] | PASS |

- Runtime log evidence for `targetTeam=1` (first run `bench-kingmiddle-t1-observe-s20261228`):
  - `2026-12-29 00:34:23.691 [main] INFO  JVM_MOD:RW Commander Decision Classifier - [RWCommander] team 1 kept on built-in AI (GAME_AI) with commander layer: AiPlayerState(teamId=1, name=AI - Impossible, enabled=true, mode=GAME_AI, agentId=rw-commander-classifier, controlledByGameAi=true, defeated=false, unitCount=1002, credits=4000.0, energy=0.0)`
- Runtime log evidence for `targetTeam=2` (first run `bench-kingmiddle-t2-observe-s20261228`):
  - `2026-12-29 00:34:54.569 [main] INFO  JVM_MOD:RW Commander Decision Classifier - [RWCommander] team 2 kept on built-in AI (GAME_AI) with commander layer: AiPlayerState(teamId=2, name=AI - Impossible, enabled=true, mode=GAME_AI, agentId=rw-commander-classifier, controlledByGameAi=true, defeated=false, unitCount=1002, credits=4000.0, energy=0.0)`

`TargetTeam2ScopeProbe` evidence:
- `PASS targetTeam=2 loads from commander.properties`
- `PASS default commandedTeams is blank`
- `PASS commandedTeamList is [2] -> multi-team controller inactive (single team)`
- `PASS team 2 is the only controlled team; team 1 is not listed`
- `RESULT: 4/4 checks passed`

## Summary: win rate by arm

| Arm | Valid matches | WON | LOST | UNKNOWN | Win rate (W/(W+L)) | Win share (W/valid) | N/A (no starting units) |
|---|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 7 | 3 | 2 | 7/10 (70.0%) | 7/12 (58.3%) | 0 |
| observeOnly=false | 12 | 10 | 2 | 0 | 10/12 (83.3%) | 10/12 (83.3%) | 0 |

`Win rate` excludes UNKNOWN from the denominator; `Win share` counts UNKNOWN as not a win. UNKNOWN is never counted as a win.

## Summary: win rate by map and orientation

| Map | targetTeam | Commander team | Stock opponent team(s) | Seeds | Observe W/L/U | Active W/L/U | Observe win rate | Active win rate |
|---|---:|---|---|---|---|---|---|---|
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | C | 20261228, 20261229, 20261230, 20261231, 20261232, 20261233 | 4/1/1 | 5/1/0 | 4/5 | 5/6 |
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | B | 20261228, 20261229, 20261230, 20261231, 20261232, 20261233 | 3/2/1 | 5/1/0 | 3/5 | 5/6 |

## Aggregate by orientation

| targetTeam | Commander team | Observe W/L/U | Observe win rate | Observe win share | Active W/L/U | Active win rate | Active win share |
|---:|---|---:|---|---:|---|---:|---:|
| 1 | B (teamId=1) | 4/1/1 | 4/5 | 4/6 | 5/1/0 | 5/6 | 5/6 |
| 2 | C (teamId=2) | 3/2/1 | 3/5 | 3/6 | 5/1/0 | 5/6 | 5/6 |

## Aggregate metrics by arm (valid matches only)

| Arm | Valid | Avg game ticks | Avg game duration | @18000 snapshots (n) | Avg @18000 credits | Avg @18000 units | Avg @18000 combat units | Avg @18000 power | Avg L1_HOLD % | Sweeper fires | Lease skips | Skip share |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 16369.2 | 272.8s | 5 | 3994.1 | 23.8 | 13.0 | 8090.0 | 21.1% | 0 | 0 | n/a |
| observeOnly=false | 12 | 6720.0 | 112.0s | 0 | n/a | n/a | n/a | n/a | 10.0% | 72 | 1277 | 94.7% |

`@18000` aggregates include only matches whose last decision at/before tick 18000 was at tick >= 17000; earlier-ending matches use their final snapshot in the per-match table.

## Distinguishability

- Win-rate difference (active - observe): +13.3 percentage points (10/12 vs 7/10); descriptive only, engine global seed is uncontrolled.
- Win-share difference with UNKNOWN treated as not-win (active - observe): +25.0 percentage points (10/12 vs 7/12); descriptive only, engine global seed is uncontrolled.
- Arm win/loss counts differ: observeOnly=true 7W/3L (2 unknown), observeOnly=false 10W/2L (0 unknown). Descriptive only; engine global seed is uncontrolled.
- Mixed outcomes across valid matches: commander team 17W/5L.
- Sample size: 24 matches total; at most 6 mod seed(s) per map/orientation; each match has a different uncontrolled RWX global seed, so arm differences are descriptive only.

## L1_HOLD and sweeper cadence

| Arm | Valid matches | Decisions | L1_HOLD total | Mean L1_HOLD % | Sweeper fires | Sweeper lease skips | Skip share | Fires per 1000 ticks |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 431 | 144 | 21.1% | 0 | 0 | n/a | 0.00 |
| observeOnly=false | 12 | 171 | 19 | 10.0% | 72 | 1277 | 94.7% | 0.89 |

| Map | targetTeam | Observer L1_HOLD | Active L1_HOLD | Observer sweeper fires/skips | Active sweeper fires/skips |
|---|---:|---|---|---|---|
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | 32/83 (38.55%); 23/66 (34.85%); 6/16 (37.5%); 0/9 (0.0%); 24/73 (32.88%); 0/10 (0.0%) | 0/9 (0.0%); 10/18 (55.56%); 0/9 (0.0%); 0/8 (0.0%); 5/14 (35.71%); 0/8 (0.0%) | 0/0; 0/0; 0/0; 0/0; 0/0; 0/0 | 3/103; 9/114; 3/127; 3/133; 4/59; 2/97 |
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | 0/18 (0.0%); 1/11 (9.09%); 31/80 (38.75%); 27/44 (61.36%); 0/11 (0.0%); 0/10 (0.0%) | 0/14 (0.0%); 0/16 (0.0%); 4/14 (28.57%); 0/21 (0.0%); 0/22 (0.0%); 0/18 (0.0%) | 0/0; 0/0; 0/0; 0/0; 0/0; 0/0 | 5/130; 6/114; 6/66; 8/119; 13/99; 10/116 |

## Persistence by option (proxy, active arm only)

The API exposes only unit position and `currentTargetId`; these are proxies, not full command state.

| Run | Option | +30 evaluated: moveCloser / atTarget / nonPositional / dead / missing / retainingTargetId | +120 evaluated: moveCloser / atTarget / nonPositional / dead / missing / retainingTargetId |
|---|---|---|---|
| bench-kingmiddle-t1-active-s20261228 | CTRL_IDLE_ENGAGE | evaluated=3; move=0/3 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=0/3 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | L1_DEFEND | evaluated=19; move=5/19 (26.3%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=19; move=6/18 (33.3%); atTarget=2; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | defend | evaluated=19; move=5/19 (26.3%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=19; move=6/18 (33.3%); atTarget=2; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | CTRL_IDLE_ENGAGE | evaluated=7; move=1/7 (14.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=7; move=1/7 (14.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | L1_DEFEND | evaluated=29; move=3/29 (10.3%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=29; move=4/29 (13.8%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | L1_ENGAGE | evaluated=27; move=20/27 (74.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=27; move=26/27 (96.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | attack | evaluated=14; move=12/14 (85.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=14; move=13/14 (92.9%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | defend | evaluated=29; move=3/29 (10.3%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=29; move=4/29 (13.8%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | produce | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | CTRL_IDLE_ENGAGE | evaluated=13; move=3/13 (23.1%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=13; move=4/13 (30.8%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | L1_DEFEND | evaluated=17; move=2/17 (11.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=2/17 (11.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | defend | evaluated=17; move=2/17 (11.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=2/17 (11.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | expand | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | produce | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | CTRL_IDLE_ENGAGE | evaluated=7; move=4/7 (57.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=7; move=3/7 (42.9%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | L1_DEFEND | evaluated=35; move=9/35 (25.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=35; move=12/35 (34.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | L1_ENGAGE | evaluated=24; move=14/24 (58.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=24; move=23/24 (95.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | defend | evaluated=35; move=9/35 (25.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=35; move=12/35 (34.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | expand | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | produce | evaluated=3; move=0/0 (n/a); atTarget=0; nonPositional=3; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=0/0 (n/a); atTarget=0; nonPositional=3; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | CTRL_IDLE_ENGAGE | evaluated=3; move=2/3 (66.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=2/3 (66.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | L1_DEFEND | evaluated=21; move=1/20 (5.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=21; move=4/20 (20.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | defend | evaluated=21; move=1/20 (5.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=21; move=4/20 (20.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | CTRL_IDLE_ENGAGE | evaluated=7; move=1/7 (14.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=7; move=2/7 (28.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | L1_DEFEND | evaluated=20; move=6/20 (30.0%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=20; move=6/19 (31.6%); atTarget=1; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | L1_SCOUT | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | defend | evaluated=17; move=6/17 (35.3%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=6/17 (35.3%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | expand | evaluated=3; move=0/0 (n/a); atTarget=0; nonPositional=3; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=0/0 (n/a); atTarget=0; nonPositional=3; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | scout | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | CTRL_IDLE_ENGAGE | evaluated=3; move=0/3 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=1/3 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | L1_DEFEND | evaluated=18; move=0/17 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=18; move=1/17 (5.9%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | defend | evaluated=18; move=0/17 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=18; move=1/17 (5.9%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | CTRL_IDLE_ENGAGE | evaluated=11; move=0/11 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=11; move=7/11 (63.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | L1_DEFEND | evaluated=35; move=9/35 (25.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=35; move=18/35 (51.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | L1_ENGAGE | evaluated=73; move=38/73 (52.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=73; move=64/73 (87.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | attack | evaluated=7; move=1/7 (14.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=7; move=6/7 (85.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | defend | evaluated=35; move=9/35 (25.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=35; move=18/35 (51.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | produce | evaluated=7; move=0/0 (n/a); atTarget=0; nonPositional=7; dead=0; missing=0; retain=0/0 (n/a) | evaluated=7; move=0/0 (n/a); atTarget=0; nonPositional=7; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | retreat | evaluated=1; move=0/1 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | scout | evaluated=1; move=0/1 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | CTRL_IDLE_ENGAGE | evaluated=5; move=0/5 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=0/5 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | L1_DEFEND | evaluated=19; move=3/19 (15.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=19; move=3/18 (16.7%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | defend | evaluated=19; move=3/19 (15.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=19; move=3/18 (16.7%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | expand | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | CTRL_IDLE_ENGAGE | evaluated=14; move=3/14 (21.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=14; move=6/14 (42.9%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | L1_DEFEND | evaluated=20; move=7/20 (35.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=20; move=10/20 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | L1_ENGAGE | evaluated=37; move=19/37 (51.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=37; move=22/37 (59.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | L1_REGROUP | evaluated=6; move=4/6 (66.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=6; move=4/6 (66.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | L1_SCOUT | evaluated=1; move=0/1 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | attack | evaluated=24; move=13/24 (54.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=24; move=18/24 (75.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | defend | evaluated=20; move=7/20 (35.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=20; move=10/20 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | produce | evaluated=4; move=0/0 (n/a); atTarget=0; nonPositional=4; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=0/0 (n/a); atTarget=0; nonPositional=4; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | scout | evaluated=4; move=3/4 (75.0%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=4/4 (100.0%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | CTRL_IDLE_ENGAGE | evaluated=2; move=2/2 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=2/2 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | L1_DEFEND | evaluated=17; move=7/17 (41.2%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=7/17 (41.2%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | defend | evaluated=17; move=7/17 (41.2%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=7/17 (41.2%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | CTRL_IDLE_ENGAGE | evaluated=13; move=1/13 (7.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=13; move=5/13 (38.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | L1_DEFEND | evaluated=30; move=8/30 (26.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=30; move=14/30 (46.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | L1_ENGAGE | evaluated=12; move=3/12 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=12; move=5/12 (41.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | L1_REGROUP | evaluated=3; move=1/3 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=3/3 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | defend | evaluated=26; move=4/26 (15.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=26; move=10/26 (38.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | produce | evaluated=5; move=0/0 (n/a); atTarget=0; nonPositional=5; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=0/0 (n/a); atTarget=0; nonPositional=5; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | scout | evaluated=2; move=2/2 (100.0%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=2/2 (100.0%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |

## Exact run count

- Total benchmark matches in this report: **24**.
- Per-case mod seeds: [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=1: 20261228, 20261229, 20261230, 20261231, 20261232, 20261233; [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=2: 20261228, 20261229, 20261230, 20261231, 20261232, 20261233.
- Cases included: [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=1; [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=2.

