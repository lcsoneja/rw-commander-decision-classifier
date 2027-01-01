# RW Commander A/B Benchmark Report

- Date: 2026-12-29T04:01:18
- Repo: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier`
- AI difficulty: `aiDifficulty=3` (Impossible)
- Tick limit: `36000`; tick interval: `480`
- Mod seeds: `20261228, 20261229, 20261230, 20261231, 20261232, 20261233`
- Maps included: `[p3]King of the Middle_spectator_1v1 (2AI).tmx`
- Scope: spectator map only; all `[p2]` runs are excluded as evidence (Team A is the engine `Player` slot there).
- Matrix: 2 map/orientation case(s) x 2 arms x 6 seed(s) = 24 match(es)
- Orientation note: on this spectator map, starting units exist on team 1 (Team B) and team 2 (Team C); both are `AI - Impossible`.
- Artifact: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier\dist\rw-commander.jar` size `45407745` bytes, SHA-256 `5a6bbef750fd654170bb87a9659bf3fe418290c9ed0b9dc134ba6702c510e504`
- Artifact modified: `2026-12-29T03:52:44+08:00`
- Determinism note: only the mod RNG seed is fixed; RWX's own global seed is uncontrolled and differs per match (recorded in the JSON/logs). All results are descriptive, not causal.
- Persistence is a proxy over position/currentTargetId (the API exposes no fuller command state); N/A for observeOnly.

## Per-match table

| Run | Map | targetTeam | Commander team | observeOnly | Winner | Commander outcome | Ticks (duration) | Economy/army @18000 | Economy/army @36000 or match end | L2 hold | L1_HOLD | Failed orders / errors | Sweeper fires/skips | Persistence |
|---|---|---:|---|---:|---|---|---|---|---|---|---|---|---|---|
| bench-kingmiddle-t1-observe-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 22.01s wall) | @18000 tick 17760: credits=764.2507 units=29 (combatish=15) power=9950.0 | @36000/end tick 36000: credits=1653.0522 units=104 (combatish=43) power=33150.0 | 1/82 (1.2%) | 24/82 (29.3%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | C (teamId=2) | LOST | 8020 (133.7s game; 18.09s wall) | @18000 tick 7680: credits=1868.95 units=1 (combatish=0) power=0.0 | @36000/end tick 7680: credits=1868.95 units=1 (combatish=0) power=0.0 | 3/17 (17.6%) | 8/17 (47.1%) | 0/0 | 4/85 | +30: move=12/38 (31.6%) keep=0/0 (n/a) dead=0 missing=1; +120: move=12/38 (31.6%) keep=0/0 (n/a) dead=0 missing=2 |
| bench-kingmiddle-t2-observe-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | C (teamId=2) | WON | 7680 (128.0s game; 18.65s wall) | @18000 tick 7200: credits=27.6999 units=13 (combatish=8) power=5200.0 | @36000/end tick 7200: credits=27.6999 units=13 (combatish=8) power=5200.0 | 0/17 (0.0%) | 0/17 (0.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | B (teamId=1) | LOST | 9600 (160.0s game; 18.56s wall) | @18000 tick 9120: credits=511.5499 units=2 (combatish=1) power=700.0 | @36000/end tick 9120: credits=511.5499 units=2 (combatish=1) power=700.0 | 0/21 (0.0%) | 0/21 (0.0%) | 0/0 | 9/128 | +30: move=23/79 (29.1%) keep=0/0 (n/a) dead=0 missing=0; +120: move=26/71 (36.6%) keep=0/0 (n/a) dead=0 missing=8 |
| bench-kingmiddle-t1-observe-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 20.57s wall) | @18000 tick 17760: credits=1102.9007 units=14 (combatish=5) power=6100.0 | @36000/end tick 36000: credits=3034.7021 units=68 (combatish=34) power=26700.0 | 0/80 (0.0%) | 30/80 (37.5%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 5280 (88.0s game; 17.57s wall) | @18000 tick 4800: credits=4283.3499 units=10 (combatish=6) power=3850.0 | @36000/end tick 4800: credits=4283.3499 units=10 (combatish=6) power=3850.0 | 0/11 (0.0%) | 0/11 (0.0%) | 0/0 | 7/66 | +30: move=20/83 (24.1%) keep=0/0 (n/a) dead=0 missing=0; +120: move=24/83 (28.9%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | C (teamId=2) | WON | 10080 (168.0s game; 16.76s wall) | @18000 tick 9600: credits=161.4499 units=7 (combatish=4) power=2750.0 | @36000/end tick 9600: credits=161.4499 units=7 (combatish=4) power=2750.0 | 5/22 (22.7%) | 6/22 (27.3%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | B (teamId=1) | LOST | 31300 (521.7s game; 18.78s wall) | @18000 tick 17940: credits=1585.45 units=11 (combatish=4) power=2600.0 | @36000/end tick 31200: credits=168.25 units=1 (combatish=0) power=0.0 | 19/71 (26.8%) | 28/71 (39.4%) | 0/0 | 26/251 | +30: move=99/186 (53.2%) keep=0/0 (n/a) dead=0 missing=2; +120: move=112/184 (60.9%) keep=0/0 (n/a) dead=0 missing=4 |
| bench-kingmiddle-t1-observe-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | C (teamId=2) | LOST | 6690 (111.5s game; 18.08s wall) | @18000 tick 6240: credits=4033.35 units=3 (combatish=2) power=1300.0 | @36000/end tick 6240: credits=4033.35 units=3 (combatish=2) power=1300.0 | 0/14 (0.0%) | 5/14 (35.7%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 3840 (64.0s game; 19.22s wall) | @18000 tick 3360: credits=5716.9499 units=8 (combatish=4) power=2450.0 | @36000/end tick 3360: credits=5716.9499 units=8 (combatish=4) power=2450.0 | 0/8 (0.0%) | 0/8 (0.0%) | 0/0 | 3/98 | +30: move=9/37 (24.3%) keep=0/0 (n/a) dead=0 missing=0; +120: move=9/37 (24.3%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | B (teamId=1) | LOST | 9980 (166.3s game; 18.23s wall) | @18000 tick 9600: credits=344.8499 units=1 (combatish=0) power=0.0 | @36000/end tick 9600: credits=344.8499 units=1 (combatish=0) power=0.0 | 3/22 (13.6%) | 10/22 (45.5%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 8640 (144.0s game; 19.79s wall) | @18000 tick 8160: credits=1110.7001 units=5 (combatish=2) power=700.0 | @36000/end tick 8160: credits=1110.7001 units=5 (combatish=2) power=700.0 | 0/18 (0.0%) | 8/18 (44.4%) | 0/0 | 11/69 | +30: move=3/49 (6.1%) keep=0/0 (n/a) dead=0 missing=1; +120: move=5/49 (10.2%) keep=0/0 (n/a) dead=0 missing=1 |
| bench-kingmiddle-t1-observe-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | B (teamId=1) | WON | 30240 (504.0s game; 21.35s wall) | @18000 tick 17760: credits=2146.5007 units=29 (combatish=16) power=9600.0 | @36000/end tick 29760: credits=1761.501 units=85 (combatish=51) power=39500.0 | 0/64 (0.0%) | 23/64 (35.9%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 3840 (64.0s game; 17.96s wall) | @18000 tick 3360: credits=5391.3499 units=8 (combatish=4) power=2450.0 | @36000/end tick 3360: credits=5391.3499 units=8 (combatish=4) power=2450.0 | 0/8 (0.0%) | 0/8 (0.0%) | 0/0 | 4/58 | +30: move=2/41 (4.9%) keep=0/0 (n/a) dead=0 missing=0; +120: move=7/39 (17.9%) keep=0/0 (n/a) dead=0 missing=2 |
| bench-kingmiddle-t2-observe-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | B (teamId=1) | LOST | 7800 (130.0s game; 19.54s wall) | @18000 tick 7680: credits=1294.8499 units=2 (combatish=1) power=900.0 | @36000/end tick 7680: credits=1294.8499 units=2 (combatish=1) power=900.0 | 0/17 (0.0%) | 3/17 (17.6%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | B (teamId=1) | LOST | 28880 (481.3s game; 19.19s wall) | @18000 tick 17760: credits=161.5499 units=7 (combatish=4) power=1500.0 | @36000/end tick 28800: credits=161.5499 units=2 (combatish=0) power=0.0 | 28/65 (43.1%) | 28/65 (43.1%) | 0/0 | 28/161 | +30: move=81/191 (42.4%) keep=0/0 (n/a) dead=0 missing=2; +120: move=124/189 (65.6%) keep=0/0 (n/a) dead=0 missing=4 |
| bench-kingmiddle-t1-observe-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | B (teamId=1) | WON | 36000 (600.0s game; 18.54s wall) | @18000 tick 17760: credits=228.4999 units=1 (combatish=0) power=0.0 | @36000/end tick 36000: credits=228.4999 units=1 (combatish=0) power=0.0 | 52/76 (68.4%) | 55/76 (72.4%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 3360 (56.0s game; 18.03s wall) | @18000 tick 2880: credits=4562.5499 units=8 (combatish=4) power=2450.0 | @36000/end tick 2880: credits=4562.5499 units=8 (combatish=4) power=2450.0 | 0/7 (0.0%) | 0/7 (0.0%) | 0/0 | 3/56 | +30: move=0/32 (0.0%) keep=0/0 (n/a) dead=0 missing=0; +120: move=1/32 (3.1%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | C (teamId=2) | WON | 5760 (96.0s game; 17.61s wall) | @18000 tick 5280: credits=8074.5498 units=10 (combatish=7) power=4550.0 | @36000/end tick 5280: credits=8074.5498 units=10 (combatish=7) power=4550.0 | 0/12 (0.0%) | 0/12 (0.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | B (teamId=1) | LOST | 4370 (72.8s game; 17.81s wall) | @18000 tick 4320: credits=2596.3999 units=1 (combatish=0) power=0.0 | @36000/end tick 4320: credits=2596.3999 units=1 (combatish=0) power=0.0 | 2/10 (20.0%) | 3/10 (30.0%) | 0/0 | 2/87 | +30: move=0/28 (0.0%) keep=0/0 (n/a) dead=0 missing=0; +120: move=0/28 (0.0%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | B (teamId=1) | WON | 26880 (448.0s game; 19.59s wall) | @18000 tick 17760: credits=1099.7006 units=25 (combatish=11) power=5450.0 | @36000/end tick 26400: credits=3494.1016 units=71 (combatish=38) power=27250.0 | 0/57 (0.0%) | 18/57 (31.6%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 4320 (72.0s game; 18.9s wall) | @18000 tick 3900: credits=1623.9499 units=6 (combatish=2) power=1400.0 | @36000/end tick 3900: credits=1623.9499 units=6 (combatish=2) power=1400.0 | 0/10 (0.0%) | 2/10 (20.0%) | 0/0 | 5/60 | +30: move=3/39 (7.7%) keep=0/0 (n/a) dead=0 missing=0; +120: move=5/37 (13.5%) keep=0/0 (n/a) dead=0 missing=2 |
| bench-kingmiddle-t2-observe-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | B (teamId=1) | LOST | 3930 (65.5s game; 18.45s wall) | @18000 tick 3840: credits=6411.6499 units=1 (combatish=1) power=350.0 | @36000/end tick 3840: credits=6411.6499 units=1 (combatish=1) power=350.0 | 1/9 (11.1%) | 1/9 (11.1%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 5760 (96.0s game; 19.12s wall) | @18000 tick 5310: credits=6924.4998 units=10 (combatish=7) power=4550.0 | @36000/end tick 5310: credits=6924.4998 units=10 (combatish=7) power=4550.0 | 0/13 (0.0%) | 0/13 (0.0%) | 0/0 | 5/145 | +30: move=31/96 (32.3%) keep=0/0 (n/a) dead=0 missing=0; +120: move=44/96 (45.8%) keep=0/0 (n/a) dead=0 missing=0 |

## Orientation verification

Engine team letters are 0-based: `teamId=0` = Team A, `teamId=1` = Team B, `teamId=2` = Team C. `commanderTeam` below is derived directly from `team_letter(targetTeam)` and checked against the engine log's `[RWCommander] team N kept on built-in AI` line.

| targetTeam | Map | Commander team | Commander AI name (log) | Had starting units | Mod-controlled teams (log) | Journal team ids | Stock opponent teams | Preferences aiDifficulty | team 1 stock check |
|---:|---|---:|---|---:|---|---|---|---|---|
| 1 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | B (teamId=1) | AI - Impossible | true | [1] | [1] | C | ['3'] | n/a (targetTeam != 2) |
| 2 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | C (teamId=2) | AI - Impossible | true | [2] | [2] | B | ['3'] | PASS |

- Runtime log evidence for `targetTeam=1` (first run `bench-kingmiddle-t1-observe-s20261228`):
  - `2026-12-29 03:53:46.682 [main] INFO  JVM_MOD:RW Commander Decision Classifier - [RWCommander] team 1 kept on built-in AI (GAME_AI) with commander layer: AiPlayerState(teamId=1, name=AI - Impossible, enabled=true, mode=GAME_AI, agentId=rw-commander-classifier, controlledByGameAi=true, defeated=false, unitCount=1002, credits=4000.0, energy=0.0)`
- Runtime log evidence for `targetTeam=2` (first run `bench-kingmiddle-t2-observe-s20261228`):
  - `2026-12-29 03:54:27.089 [main] INFO  JVM_MOD:RW Commander Decision Classifier - [RWCommander] team 2 kept on built-in AI (GAME_AI) with commander layer: AiPlayerState(teamId=2, name=AI - Impossible, enabled=true, mode=GAME_AI, agentId=rw-commander-classifier, controlledByGameAi=true, defeated=false, unitCount=1002, credits=4000.0, energy=0.0)`

`TargetTeam2ScopeProbe` evidence:
- `PASS targetTeam=2 loads from commander.properties`
- `PASS default commandedTeams is blank`
- `PASS commandedTeamList is [2] -> multi-team controller inactive (single team)`
- `PASS team 2 is the only controlled team; team 1 is not listed`
- `RESULT: 4/4 checks passed`

## Summary: win rate by arm

| Arm | Valid matches | WON | LOST | UNKNOWN | Win rate (W/(W+L)) | Win share (W/valid) | N/A (no starting units) |
|---|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 6 | 4 | 2 | 6/10 (60.0%) | 6/12 (50.0%) | 0 |
| observeOnly=false | 12 | 7 | 5 | 0 | 7/12 (58.3%) | 7/12 (58.3%) | 0 |

`Win rate` excludes UNKNOWN from the denominator; `Win share` counts UNKNOWN as not a win. UNKNOWN is never counted as a win.

## Summary: win rate by map and orientation

| Map | targetTeam | Commander team | Stock opponent team(s) | Seeds | Observe W/L/U | Active W/L/U | Observe win rate | Active win rate |
|---|---:|---|---|---|---|---|---|---|
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | C | 20261228, 20261229, 20261230, 20261231, 20261232, 20261233 | 3/1/2 | 5/1/0 | 3/4 | 5/6 |
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | B | 20261228, 20261229, 20261230, 20261231, 20261232, 20261233 | 3/3/0 | 2/4/0 | 3/6 | 2/6 |

## Aggregate by orientation

| targetTeam | Commander team | Observe W/L/U | Observe win rate | Observe win share | Active W/L/U | Active win rate | Active win share |
|---:|---|---:|---|---:|---|---:|---:|
| 1 | B (teamId=1) | 3/1/2 | 3/4 | 3/6 | 5/1/0 | 5/6 | 5/6 |
| 2 | C (teamId=2) | 3/3/0 | 3/6 | 3/6 | 2/4/0 | 2/6 | 2/6 |

## Aggregate metrics by arm (valid matches only)

| Arm | Valid | Avg game ticks | Avg game duration | @18000 snapshots (n) | Avg @18000 credits | Avg @18000 units | Avg @18000 combat units | Avg @18000 power | L2 hold (pooled) | L2 hold (mean %) | L1_HOLD (pooled) | L1_HOLD (mean %) | Sweeper fires | Lease skips | Lease skip share | Fires per 1000 ticks | Failed orders/errors |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 18086.7 | 301.4s | 5 | 1068.4 | 19.6 | 9.4 | 6220.0 | 13.1% | 9.8% | 37.1% | 28.7% | 0 | 0 | n/a | 0.00 | 0/0 |
| observeOnly=false | 12 | 9767.5 | 162.8s | 2 | 873.5 | 9.0 | 4.0 | 2050.0 | 20.1% | 9.0% | 29.7% | 18.7% | 107 | 1264 | 92.2% | 0.91 | 0/0 |

`@18000` aggregates include only matches whose last decision at/before tick 18000 was at tick >= 17000; earlier-ending matches use their final snapshot in the per-match table.

## Distinguishability

- Win-rate difference (active - observe): -1.7 percentage points (7/12 vs 6/10); descriptive only, engine global seed is uncontrolled.
- Win-share difference with UNKNOWN treated as not-win (active - observe): +8.3 percentage points (7/12 vs 6/12); descriptive only, engine global seed is uncontrolled.
- Arm win/loss counts differ: observeOnly=true 6W/4L (2 unknown), observeOnly=false 7W/5L (0 unknown). Descriptive only; engine global seed is uncontrolled.
- Mixed outcomes across valid matches: commander team 13W/9L.
- Sample size: 24 matches total; at most 6 mod seed(s) per map/orientation; each match has a different uncontrolled RWX global seed, so arm differences are descriptive only.

## L1_HOLD and sweeper cadence

| Arm | Valid matches | Decisions | L1_HOLD total | Mean L1_HOLD % | Sweeper fires | Sweeper lease skips | Skip share | Fires per 1000 ticks |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 472 | 175 | 28.7% | 0 | 0 | n/a | 0.00 |
| observeOnly=false | 12 | 259 | 77 | 18.7% | 107 | 1264 | 92.2% | 0.91 |

| Map | targetTeam | Observer L1_HOLD | Active L1_HOLD | Observer sweeper fires/skips | Active sweeper fires/skips |
|---|---:|---|---|---|---|
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | 24/82 (29.27%); 30/80 (37.5%); 5/14 (35.71%); 23/64 (35.94%); 55/76 (72.37%); 18/57 (31.58%) | 8/17 (47.06%); 0/11 (0.0%); 0/8 (0.0%); 0/8 (0.0%); 0/7 (0.0%); 2/10 (20.0%) | 0/0; 0/0; 0/0; 0/0; 0/0; 0/0 | 4/85; 7/66; 3/98; 4/58; 3/56; 5/60 |
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | 0/17 (0.0%); 6/22 (27.27%); 10/22 (45.45%); 3/17 (17.65%); 0/12 (0.0%); 1/9 (11.11%) | 0/21 (0.0%); 28/71 (39.44%); 8/18 (44.44%); 28/65 (43.08%); 3/10 (30.0%); 0/13 (0.0%) | 0/0; 0/0; 0/0; 0/0; 0/0; 0/0 | 9/128; 26/251; 11/69; 28/161; 2/87; 5/145 |

## Persistence by option (proxy, active arm only)

The API exposes only unit position and `currentTargetId`; these are proxies, not full command state.

| Run | Option | +30 evaluated: moveCloser / atTarget / nonPositional / dead / missing / retainingTargetId | +120 evaluated: moveCloser / atTarget / nonPositional / dead / missing / retainingTargetId |
|---|---|---|---|
| bench-kingmiddle-t1-active-s20261228 | CTRL_IDLE_ENGAGE | evaluated=4; move=0/4 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=0/4 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | L1_DEFEND | evaluated=16; move=5/16 (31.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=16; move=5/16 (31.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | L1_SCOUT | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | defend | evaluated=16; move=5/16 (31.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=16; move=5/16 (31.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | expand | evaluated=5; move=0/0 (n/a); atTarget=0; nonPositional=4; dead=0; missing=1; retain=0/0 (n/a) | evaluated=5; move=0/0 (n/a); atTarget=0; nonPositional=3; dead=0; missing=2; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | scout | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | CTRL_IDLE_ENGAGE | evaluated=9; move=0/9 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=9; move=2/9 (22.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | L1_DEFEND | evaluated=29; move=7/29 (24.1%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=29; move=8/27 (29.6%); atTarget=2; nonPositional=0; dead=0; missing=2; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | L1_REGROUP | evaluated=2; move=2/2 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | L1_SCOUT | evaluated=6; move=4/6 (66.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=6; move=5/5 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | defend | evaluated=29; move=7/29 (24.1%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=29; move=8/27 (29.6%); atTarget=2; nonPositional=0; dead=0; missing=2; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | produce | evaluated=4; move=0/0 (n/a); atTarget=0; nonPositional=4; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=0/0 (n/a); atTarget=0; nonPositional=4; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | retreat | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | scout | evaluated=3; move=2/3 (66.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=2/2 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | CTRL_IDLE_ENGAGE | evaluated=9; move=2/9 (22.2%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=9; move=2/9 (22.2%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | L1_DEFEND | evaluated=37; move=9/37 (24.3%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=37; move=11/37 (29.7%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | defend | evaluated=37; move=9/37 (24.3%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=37; move=11/37 (29.7%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | CTRL_IDLE_ENGAGE | evaluated=30; move=17/30 (56.7%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=30; move=16/30 (53.3%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | L1_DEFEND | evaluated=40; move=12/40 (30.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=40; move=16/39 (41.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | L1_ENGAGE | evaluated=20; move=12/19 (63.2%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=20; move=15/19 (78.9%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | L1_REGROUP | evaluated=10; move=7/10 (70.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=10; move=7/10 (70.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | L1_SCOUT | evaluated=11; move=8/11 (72.7%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=11; move=9/11 (81.8%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | attack | evaluated=12; move=10/12 (83.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=12; move=11/12 (91.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | defend | evaluated=40; move=12/40 (30.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=40; move=16/39 (41.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | expand | evaluated=9; move=0/0 (n/a); atTarget=0; nonPositional=9; dead=0; missing=0; retain=0/0 (n/a) | evaluated=9; move=0/0 (n/a); atTarget=0; nonPositional=9; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | retreat | evaluated=12; move=11/11 (100.0%); atTarget=3; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=12; move=11/11 (100.0%); atTarget=3; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | scout | evaluated=13; move=10/13 (76.9%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=13; move=11/13 (84.6%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | CTRL_IDLE_ENGAGE | evaluated=3; move=1/3 (33.3%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=1/3 (33.3%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | L1_DEFEND | evaluated=17; move=4/17 (23.5%); atTarget=3; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=4/17 (23.5%); atTarget=3; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | defend | evaluated=17; move=4/17 (23.5%); atTarget=3; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=4/17 (23.5%); atTarget=3; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | CTRL_IDLE_ENGAGE | evaluated=14; move=2/14 (14.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=14; move=4/14 (28.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | L1_DEFEND | evaluated=17; move=0/17 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=0/17 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | L1_REGROUP | evaluated=2; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=2; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | defend | evaluated=17; move=0/17 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=0/17 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | produce | evaluated=10; move=0/0 (n/a); atTarget=0; nonPositional=10; dead=0; missing=0; retain=0/0 (n/a) | evaluated=10; move=0/0 (n/a); atTarget=0; nonPositional=10; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | CTRL_IDLE_ENGAGE | evaluated=5; move=2/5 (40.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=3/5 (60.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | L1_DEFEND | evaluated=18; move=0/18 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=2/17 (11.8%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | defend | evaluated=18; move=0/18 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=2/17 (11.8%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | CTRL_IDLE_ENGAGE | evaluated=45; move=29/45 (64.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=45; move=36/45 (80.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | L1_DEFEND | evaluated=38; move=5/38 (13.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=38; move=10/37 (27.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | L1_ENGAGE | evaluated=16; move=9/16 (56.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=16; move=14/16 (87.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | L1_REGROUP | evaluated=10; move=3/9 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=10; move=9/9 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | L1_SCOUT | evaluated=10; move=9/10 (90.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=10; move=10/10 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | attack | evaluated=14; move=8/14 (57.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=14; move=14/14 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | defend | evaluated=38; move=5/38 (13.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=38; move=10/37 (27.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | retreat | evaluated=10; move=3/9 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=10; move=9/9 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | scout | evaluated=12; move=10/12 (83.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=12; move=12/12 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | CTRL_IDLE_ENGAGE | evaluated=4; move=0/4 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=1/4 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | L1_DEFEND | evaluated=14; move=0/14 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=14; move=0/14 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | defend | evaluated=14; move=0/14 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=14; move=0/14 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | CTRL_IDLE_ENGAGE | evaluated=2; move=0/2 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/2 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | L1_DEFEND | evaluated=13; move=0/13 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=13; move=0/13 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | defend | evaluated=13; move=0/13 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=13; move=0/13 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | produce | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | CTRL_IDLE_ENGAGE | evaluated=5; move=1/5 (20.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=3/5 (60.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | L1_DEFEND | evaluated=17; move=1/17 (5.9%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=1/16 (6.3%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | defend | evaluated=17; move=1/17 (5.9%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=1/16 (6.3%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | produce | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | CTRL_IDLE_ENGAGE | evaluated=5; move=0/5 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=1/5 (20.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | L1_DEFEND | evaluated=42; move=15/42 (35.7%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=42; move=21/42 (50.0%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | L1_ENGAGE | evaluated=7; move=1/7 (14.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=7; move=1/7 (14.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | defend | evaluated=42; move=15/42 (35.7%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=42; move=21/42 (50.0%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | produce | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) |

## Exact run count

- Total benchmark matches in this report: **24**.
- Per-case mod seeds: [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=1: 20261228, 20261229, 20261230, 20261231, 20261232, 20261233; [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=2: 20261228, 20261229, 20261230, 20261231, 20261232, 20261233.
- Cases included: [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=1; [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=2.

