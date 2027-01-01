# RW Commander A/B Benchmark Report

- Date: 2026-12-29T02:20:58
- Repo: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier`
- AI difficulty: `aiDifficulty=3` (Impossible)
- Tick limit: `36000`; tick interval: `480`
- Mod seeds: `20261234, 20261235, 20261236, 20261237, 20261238, 20261239`
- Maps included: `[p3]King of the Middle_spectator_1v1 (2AI).tmx`
- Scope: spectator map only; all `[p2]` runs are excluded as evidence (Team A is the engine `Player` slot there).
- Matrix: 2 map/orientation case(s) x 2 arms x 6 seed(s) = 24 match(es)
- Orientation note: on this spectator map, starting units exist on team 1 (Team B) and team 2 (Team C); both are `AI - Impossible`.
- Artifact: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier\dist\rw-commander.jar` size `45378574` bytes, SHA-256 `55912d4300f809c6dcdd5a1dac39415f2536be421638641573038c1d393922f1`
- Artifact modified: `2026-12-29T01:40:11+08:00`
- Determinism note: only the mod RNG seed is fixed; RWX's own global seed is uncontrolled and differs per match (recorded in the JSON/logs). All results are descriptive, not causal.
- Persistence is a proxy over position/currentTargetId (the API exposes no fuller command state); N/A for observeOnly.

## Per-match table

| Run | Map | targetTeam | Commander team | observeOnly | Winner | Commander outcome | Ticks (duration) | Economy/army @18000 | Economy/army @36000 or match end | L2 hold | L1_HOLD | Failed orders / errors | Sweeper fires/skips | Persistence |
|---|---|---:|---|---:|---|---|---|---|---|---|---|---|---|---|
| bench-kingmiddle-t1-observe-s20261234 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | C (teamId=2) | LOST | 8270 (137.8s game; 13.28s wall) | @18000 tick 8160: credits=1411.2001 units=1 (combatish=1) power=600.0 | @36000/end tick 8160: credits=1411.2001 units=1 (combatish=1) power=600.0 | 5/18 (27.8%) | 8/18 (44.4%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261234 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 10080 (168.0s game; 13.62s wall) | @18000 tick 9600: credits=2706.95 units=11 (combatish=7) power=2900.0 | @36000/end tick 9600: credits=2706.95 units=11 (combatish=7) power=2900.0 | 5/21 (23.8%) | 12/21 (57.1%) | 0/0 | 11/118 | +30: move=16/58 (27.6%) keep=0/0 (n/a) dead=0 missing=0; +120: move=25/58 (43.1%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261234 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 16.46s wall) | @18000 tick 17760: credits=721.0502 units=21 (combatish=7) power=4400.0 | @36000/end tick 36000: credits=2435.4531 units=83 (combatish=29) power=16950.0 | 0/81 (0.0%) | 27/81 (33.3%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261234 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 5760 (96.0s game; 13.79s wall) | @18000 tick 5280: credits=7374.5498 units=10 (combatish=7) power=4550.0 | @36000/end tick 5280: credits=7374.5498 units=10 (combatish=7) power=4550.0 | 0/12 (0.0%) | 0/12 (0.0%) | 0/0 | 4/171 | +30: move=25/87 (28.7%) keep=0/0 (n/a) dead=0 missing=0; +120: move=45/87 (51.7%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261235 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | B (teamId=1) | WON | 5760 (96.0s game; 13.95s wall) | @18000 tick 5280: credits=369.2 units=8 (combatish=4) power=1200.0 | @36000/end tick 5280: credits=369.2 units=8 (combatish=4) power=1200.0 | 3/12 (25.0%) | 4/12 (33.3%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261235 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 3840 (64.0s game; 13.77s wall) | @18000 tick 3360: credits=5716.9499 units=8 (combatish=4) power=2450.0 | @36000/end tick 3360: credits=5716.9499 units=8 (combatish=4) power=2450.0 | 0/8 (0.0%) | 0/8 (0.0%) | 0/0 | 3/55 | +30: move=10/40 (25.0%) keep=0/0 (n/a) dead=0 missing=0; +120: move=16/40 (40.0%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261235 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 16.87s wall) | @18000 tick 17760: credits=16348.9493 units=20 (combatish=15) power=10150.0 | @36000/end tick 36000: credits=10573.7488 units=29 (combatish=19) power=20550.0 | 1/80 (1.2%) | 29/80 (36.2%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261235 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | B (teamId=1) | LOST | 26410 (440.2s game; 15.75s wall) | @18000 tick 17760: credits=11.6999 units=5 (combatish=1) power=350.0 | @36000/end tick 26400: credits=11.6999 units=0 (combatish=0) power=0.0 | 33/57 (57.9%) | 34/57 (59.6%) | 0/0 | 19/132 | +30: move=25/96 (26.0%) keep=0/0 (n/a) dead=0 missing=0; +120: move=42/96 (43.8%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261236 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 17.68s wall) | @18000 tick 18000: credits=6021.3003 units=24 (combatish=12) power=6450.0 | @36000/end tick 36000: credits=5152.5017 units=85 (combatish=36) power=35100.0 | 6/80 (7.5%) | 45/80 (56.2%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261236 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 3840 (64.0s game; 14.79s wall) | @18000 tick 3360: credits=1879.7499 units=8 (combatish=4) power=2450.0 | @36000/end tick 3360: credits=1879.7499 units=8 (combatish=4) power=2450.0 | 0/8 (0.0%) | 0/8 (0.0%) | 0/0 | 3/58 | +30: move=18/41 (43.9%) keep=0/0 (n/a) dead=0 missing=0; +120: move=24/41 (58.5%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261236 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 17.76s wall) | @18000 tick 17760: credits=636.5003 units=23 (combatish=14) power=9000.0 | @36000/end tick 36000: credits=1174.5011 units=33 (combatish=17) power=6450.0 | 2/81 (2.5%) | 34/81 (42.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261236 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | B (teamId=1) | LOST | 26270 (437.8s game; 15.89s wall) | @18000 tick 17760: credits=144.8499 units=6 (combatish=2) power=600.0 | @36000/end tick 25920: credits=144.8499 units=2 (combatish=0) power=0.0 | 35/56 (62.5%) | 34/56 (60.7%) | 0/0 | 24/99 | +30: move=36/107 (33.6%) keep=0/0 (n/a) dead=0 missing=1; +120: move=58/107 (54.2%) keep=0/0 (n/a) dead=0 missing=1 |
| bench-kingmiddle-t1-observe-s20261237 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | B (teamId=1) | WON | 14880 (248.0s game; 14.55s wall) | @18000 tick 14400: credits=784.7 units=15 (combatish=9) power=6400.0 | @36000/end tick 14400: credits=784.7 units=15 (combatish=9) power=6400.0 | 4/31 (12.9%) | 16/31 (51.6%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261237 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 4320 (72.0s game; 14.45s wall) | @18000 tick 3840: credits=1996.2999 units=6 (combatish=2) power=1400.0 | @36000/end tick 3840: credits=1996.2999 units=6 (combatish=2) power=1400.0 | 0/9 (0.0%) | 0/9 (0.0%) | 0/0 | 4/59 | +30: move=2/40 (5.0%) keep=0/0 (n/a) dead=0 missing=0; +120: move=7/39 (17.9%) keep=0/0 (n/a) dead=0 missing=1 |
| bench-kingmiddle-t2-observe-s20261237 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | C (teamId=2) | WON | 4800 (80.0s game; 13.94s wall) | @18000 tick 4320: credits=4476.1498 units=10 (combatish=6) power=3850.0 | @36000/end tick 4320: credits=4476.1498 units=10 (combatish=6) power=3850.0 | 0/10 (0.0%) | 0/10 (0.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261237 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 11040 (184.0s game; 14.13s wall) | @18000 tick 10560: credits=790.7499 units=11 (combatish=3) power=1750.0 | @36000/end tick 10560: credits=790.7499 units=11 (combatish=3) power=1750.0 | 0/23 (0.0%) | 0/23 (0.0%) | 0/0 | 12/115 | +30: move=39/132 (29.5%) keep=0/0 (n/a) dead=0 missing=0; +120: move=62/132 (47.0%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261238 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 16.91s wall) | @18000 tick 17760: credits=3036.5008 units=24 (combatish=15) power=11200.0 | @36000/end tick 36000: credits=1287.902 units=81 (combatish=40) power=25950.0 | 15/80 (18.8%) | 25/80 (31.2%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261238 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 6240 (104.0s game; 14.31s wall) | @18000 tick 5760: credits=1227.5 units=7 (combatish=3) power=2100.0 | @36000/end tick 5760: credits=1227.5 units=7 (combatish=3) power=2100.0 | 0/13 (0.0%) | 1/13 (7.7%) | 0/0 | 7/61 | +30: move=6/50 (12.0%) keep=0/0 (n/a) dead=0 missing=0; +120: move=13/48 (27.1%) keep=0/0 (n/a) dead=0 missing=2 |
| bench-kingmiddle-t2-observe-s20261238 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | B (teamId=1) | LOST | 32570 (542.8s game; 16.2s wall) | @18000 tick 17760: credits=852.65 units=14 (combatish=6) power=3400.0 | @36000/end tick 32160: credits=274.2502 units=1 (combatish=1) power=1200.0 | 12/75 (16.0%) | 26/75 (34.7%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261238 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 5760 (96.0s game; 13.88s wall) | @18000 tick 5280: credits=7374.5498 units=10 (combatish=7) power=4550.0 | @36000/end tick 5280: credits=7374.5498 units=10 (combatish=7) power=4550.0 | 0/12 (0.0%) | 0/12 (0.0%) | 0/0 | 6/78 | +30: move=25/92 (27.2%) keep=0/0 (n/a) dead=0 missing=0; +120: move=36/92 (39.1%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261239 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | C (teamId=2) | LOST | 4890 (81.5s game; 13.52s wall) | @18000 tick 4800: credits=2728.9 units=1 (combatish=0) power=0.0 | @36000/end tick 4800: credits=2728.9 units=1 (combatish=0) power=0.0 | 2/11 (18.2%) | 3/11 (27.3%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261239 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 3840 (64.0s game; 13.88s wall) | @18000 tick 3360: credits=5879.7499 units=8 (combatish=4) power=2450.0 | @36000/end tick 3360: credits=5879.7499 units=8 (combatish=4) power=2450.0 | 0/8 (0.0%) | 0/8 (0.0%) | 0/0 | 2/134 | +30: move=4/38 (10.5%) keep=0/0 (n/a) dead=0 missing=0; +120: move=9/38 (23.7%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261239 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | C (teamId=2) | WON | 8160 (136.0s game; 14.33s wall) | @18000 tick 7680: credits=777.7999 units=14 (combatish=7) power=4150.0 | @36000/end tick 7680: credits=777.7999 units=14 (combatish=7) power=4150.0 | 0/17 (0.0%) | 0/17 (0.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261239 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | B (teamId=1) | LOST | 6360 (106.0s game; 14.15s wall) | @18000 tick 6240: credits=1045.0499 units=1 (combatish=0) power=0.0 | @36000/end tick 6240: credits=1045.0499 units=1 (combatish=0) power=0.0 | 5/14 (35.7%) | 6/14 (42.9%) | 0/0 | 3/88 | +30: move=4/33 (12.1%) keep=0/0 (n/a) dead=0 missing=0; +120: move=4/32 (12.5%) keep=0/0 (n/a) dead=0 missing=1 |

## Orientation verification

Engine team letters are 0-based: `teamId=0` = Team A, `teamId=1` = Team B, `teamId=2` = Team C. `commanderTeam` below is derived directly from `team_letter(targetTeam)` and checked against the engine log's `[RWCommander] team N kept on built-in AI` line.

| targetTeam | Map | Commander team | Commander AI name (log) | Had starting units | Mod-controlled teams (log) | Journal team ids | Stock opponent teams | Preferences aiDifficulty | team 1 stock check |
|---:|---|---:|---|---:|---|---|---|---|---|
| 1 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | B (teamId=1) | AI - Impossible | true | [1] | [1] | C | ['3'] | n/a (targetTeam != 2) |
| 2 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | C (teamId=2) | AI - Impossible | true | [2] | [2] | B | ['3'] | PASS |

- Runtime log evidence for `targetTeam=1` (first run `bench-kingmiddle-t1-observe-s20261234`):
  - `2026-12-29 02:15:00.873 [main] INFO  JVM_MOD:RW Commander Decision Classifier - [RWCommander] team 1 kept on built-in AI (GAME_AI) with commander layer: AiPlayerState(teamId=1, name=AI - Impossible, enabled=true, mode=GAME_AI, agentId=rw-commander-classifier, controlledByGameAi=true, defeated=false, unitCount=1002, credits=4000.0, energy=0.0)`
- Runtime log evidence for `targetTeam=2` (first run `bench-kingmiddle-t2-observe-s20261234`):
  - `2026-12-29 02:15:27.905 [main] INFO  JVM_MOD:RW Commander Decision Classifier - [RWCommander] team 2 kept on built-in AI (GAME_AI) with commander layer: AiPlayerState(teamId=2, name=AI - Impossible, enabled=true, mode=GAME_AI, agentId=rw-commander-classifier, controlledByGameAi=true, defeated=false, unitCount=1002, credits=4000.0, energy=0.0)`

`TargetTeam2ScopeProbe` evidence:
- `PASS targetTeam=2 loads from commander.properties`
- `PASS default commandedTeams is blank`
- `PASS commandedTeamList is [2] -> multi-team controller inactive (single team)`
- `PASS team 2 is the only controlled team; team 1 is not listed`
- `RESULT: 4/4 checks passed`

## Summary: win rate by arm

| Arm | Valid matches | WON | LOST | UNKNOWN | Win rate (W/(W+L)) | Win share (W/valid) | N/A (no starting units) |
|---|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 4 | 3 | 5 | 4/7 (57.1%) | 4/12 (33.3%) | 0 |
| observeOnly=false | 12 | 9 | 3 | 0 | 9/12 (75.0%) | 9/12 (75.0%) | 0 |

`Win rate` excludes UNKNOWN from the denominator; `Win share` counts UNKNOWN as not a win. UNKNOWN is never counted as a win.

## Summary: win rate by map and orientation

| Map | targetTeam | Commander team | Stock opponent team(s) | Seeds | Observe W/L/U | Active W/L/U | Observe win rate | Active win rate |
|---|---:|---|---|---|---|---|---|---|
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | C | 20261234, 20261235, 20261236, 20261237, 20261238, 20261239 | 2/2/2 | 6/0/0 | 2/4 | 6/6 |
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | B | 20261234, 20261235, 20261236, 20261237, 20261238, 20261239 | 2/1/3 | 3/3/0 | 2/3 | 3/6 |

## Aggregate by orientation

| targetTeam | Commander team | Observe W/L/U | Observe win rate | Observe win share | Active W/L/U | Active win rate | Active win share |
|---:|---|---:|---|---:|---|---:|---:|
| 1 | B (teamId=1) | 2/2/2 | 2/4 | 2/6 | 6/0/0 | 6/6 | 6/6 |
| 2 | C (teamId=2) | 2/1/3 | 2/3 | 2/6 | 3/3/0 | 3/6 | 3/6 |

## Aggregate metrics by arm (valid matches only)

| Arm | Valid | Avg game ticks | Avg game duration | @18000 snapshots (n) | Avg @18000 credits | Avg @18000 units | Avg @18000 combat units | Avg @18000 power | L2 hold (pooled) | L2 hold (mean %) | L1_HOLD (pooled) | L1_HOLD (mean %) | Sweeper fires | Lease skips | Lease skip share | Fires per 1000 ticks | Failed orders/errors |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 21610.8 | 360.2s | 6 | 4602.8 | 21.0 | 11.5 | 7433.3 | 8.7% | 10.8% | 37.7% | 32.5% | 0 | 0 | n/a | 0.00 | 0/0 |
| observeOnly=false | 12 | 9480.0 | 158.0s | 2 | 78.3 | 5.5 | 1.5 | 475.0 | 32.4% | 15.0% | 36.1% | 19.0% | 98 | 1168 | 92.3% | 0.86 | 0/0 |

`@18000` aggregates include only matches whose last decision at/before tick 18000 was at tick >= 17000; earlier-ending matches use their final snapshot in the per-match table.

## Distinguishability

- Win-rate difference (active - observe): +17.9 percentage points (9/12 vs 4/7); descriptive only, engine global seed is uncontrolled.
- Win-share difference with UNKNOWN treated as not-win (active - observe): +41.7 percentage points (9/12 vs 4/12); descriptive only, engine global seed is uncontrolled.
- Arm win/loss counts differ: observeOnly=true 4W/3L (5 unknown), observeOnly=false 9W/3L (0 unknown). Descriptive only; engine global seed is uncontrolled.
- Mixed outcomes across valid matches: commander team 13W/6L.
- Sample size: 24 matches total; at most 6 mod seed(s) per map/orientation; each match has a different uncontrolled RWX global seed, so arm differences are descriptive only.

## L1_HOLD and sweeper cadence

| Arm | Valid matches | Decisions | L1_HOLD total | Mean L1_HOLD % | Sweeper fires | Sweeper lease skips | Skip share | Fires per 1000 ticks |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 576 | 217 | 32.5% | 0 | 0 | n/a | 0.00 |
| observeOnly=false | 12 | 241 | 87 | 19.0% | 98 | 1168 | 92.3% | 0.86 |

| Map | targetTeam | Observer L1_HOLD | Active L1_HOLD | Observer sweeper fires/skips | Active sweeper fires/skips |
|---|---:|---|---|---|---|
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | 8/18 (44.44%); 4/12 (33.33%); 45/80 (56.25%); 16/31 (51.61%); 25/80 (31.25%); 3/11 (27.27%) | 12/21 (57.14%); 0/8 (0.0%); 0/8 (0.0%); 0/9 (0.0%); 1/13 (7.69%); 0/8 (0.0%) | 0/0; 0/0; 0/0; 0/0; 0/0; 0/0 | 11/118; 3/55; 3/58; 4/59; 7/61; 2/134 |
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | 27/81 (33.33%); 29/80 (36.25%); 34/81 (41.98%); 0/10 (0.0%); 26/75 (34.67%); 0/17 (0.0%) | 0/12 (0.0%); 34/57 (59.65%); 34/56 (60.71%); 0/23 (0.0%); 0/12 (0.0%); 6/14 (42.86%) | 0/0; 0/0; 0/0; 0/0; 0/0; 0/0 | 4/171; 19/132; 24/99; 12/115; 6/78; 3/88 |

## Persistence by option (proxy, active arm only)

The API exposes only unit position and `currentTargetId`; these are proxies, not full command state.

| Run | Option | +30 evaluated: moveCloser / atTarget / nonPositional / dead / missing / retainingTargetId | +120 evaluated: moveCloser / atTarget / nonPositional / dead / missing / retainingTargetId |
|---|---|---|---|
| bench-kingmiddle-t1-active-s20261234 | CTRL_IDLE_ENGAGE | evaluated=22; move=12/22 (54.5%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=22; move=13/22 (59.1%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261234 | L1_DEFEND | evaluated=17; move=2/17 (11.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=5/17 (29.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261234 | L1_SCOUT | evaluated=1; move=0/1 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261234 | defend | evaluated=17; move=2/17 (11.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=5/17 (29.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261234 | expand | evaluated=5; move=0/0 (n/a); atTarget=0; nonPositional=5; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=0/0 (n/a); atTarget=0; nonPositional=5; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261234 | produce | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261234 | scout | evaluated=1; move=0/1 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261234 | CTRL_IDLE_ENGAGE | evaluated=5; move=1/5 (20.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=1/5 (20.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261234 | L1_DEFEND | evaluated=41; move=12/41 (29.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=41; move=22/41 (53.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261234 | defend | evaluated=41; move=12/41 (29.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=41; move=22/41 (53.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261235 | CTRL_IDLE_ENGAGE | evaluated=4; move=0/4 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=0/4 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261235 | L1_DEFEND | evaluated=18; move=5/18 (27.8%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=8/18 (44.4%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261235 | defend | evaluated=18; move=5/18 (27.8%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=8/18 (44.4%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261235 | CTRL_IDLE_ENGAGE | evaluated=20; move=5/20 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=20; move=14/20 (70.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261235 | L1_DEFEND | evaluated=31; move=5/31 (16.1%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=31; move=7/31 (22.6%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261235 | L1_SCOUT | evaluated=7; move=5/7 (71.4%); atTarget=3; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=7; move=7/7 (100.0%); atTarget=3; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261235 | defend | evaluated=31; move=5/31 (16.1%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=31; move=7/31 (22.6%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261235 | produce | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261235 | scout | evaluated=7; move=5/7 (71.4%); atTarget=3; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=7; move=7/7 (100.0%); atTarget=3; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261236 | CTRL_IDLE_ENGAGE | evaluated=5; move=4/5 (80.0%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=4/5 (80.0%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261236 | L1_DEFEND | evaluated=18; move=7/18 (38.9%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=10/18 (55.6%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261236 | defend | evaluated=18; move=7/18 (38.9%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=10/18 (55.6%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261236 | CTRL_IDLE_ENGAGE | evaluated=26; move=11/25 (44.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=26; move=16/25 (64.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261236 | L1_DEFEND | evaluated=26; move=4/26 (15.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=26; move=8/26 (30.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261236 | L1_ENGAGE | evaluated=13; move=9/13 (69.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=13; move=11/13 (84.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261236 | L1_REGROUP | evaluated=4; move=1/4 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=4/4 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261236 | L1_SCOUT | evaluated=2; move=1/2 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=2/2 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261236 | attack | evaluated=9; move=5/9 (55.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=9; move=7/9 (77.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261236 | defend | evaluated=26; move=4/26 (15.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=26; move=8/26 (30.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261236 | produce | evaluated=5; move=0/0 (n/a); atTarget=0; nonPositional=5; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=0/0 (n/a); atTarget=0; nonPositional=5; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261236 | scout | evaluated=2; move=1/2 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=2/2 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261237 | CTRL_IDLE_ENGAGE | evaluated=5; move=1/5 (20.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=1/5 (20.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261237 | L1_DEFEND | evaluated=17; move=0/17 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=3/17 (17.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261237 | L1_REGROUP | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261237 | defend | evaluated=17; move=0/17 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=3/17 (17.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261237 | produce | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261237 | CTRL_IDLE_ENGAGE | evaluated=14; move=1/14 (7.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=14; move=4/14 (28.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261237 | L1_DEFEND | evaluated=30; move=7/30 (23.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=30; move=10/30 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261237 | L1_ENGAGE | evaluated=30; move=13/30 (43.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=30; move=19/30 (63.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261237 | L1_SCOUT | evaluated=1; move=1/1 (100.0%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261237 | attack | evaluated=27; move=10/27 (37.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=27; move=18/27 (66.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261237 | defend | evaluated=30; move=7/30 (23.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=30; move=10/30 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261237 | expand | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261238 | CTRL_IDLE_ENGAGE | evaluated=8; move=3/8 (37.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=8; move=3/8 (37.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261238 | L1_DEFEND | evaluated=19; move=0/19 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=19; move=3/18 (16.7%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261238 | L1_ENGAGE | evaluated=4; move=3/4 (75.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=4/4 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261238 | defend | evaluated=19; move=0/19 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=19; move=3/18 (16.7%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261238 | produce | evaluated=4; move=0/0 (n/a); atTarget=0; nonPositional=4; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=0/0 (n/a); atTarget=0; nonPositional=4; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261238 | CTRL_IDLE_ENGAGE | evaluated=8; move=1/8 (12.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=8; move=2/8 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261238 | L1_DEFEND | evaluated=42; move=12/42 (28.6%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=42; move=17/42 (40.5%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261238 | defend | evaluated=42; move=12/42 (28.6%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=42; move=17/42 (40.5%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261239 | CTRL_IDLE_ENGAGE | evaluated=2; move=0/2 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=1/2 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261239 | L1_DEFEND | evaluated=18; move=2/18 (11.1%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=4/18 (22.2%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261239 | defend | evaluated=18; move=2/18 (11.1%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=4/18 (22.2%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261239 | CTRL_IDLE_ENGAGE | evaluated=3; move=0/3 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=0/2 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261239 | L1_DEFEND | evaluated=15; move=2/15 (13.3%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=15; move=2/15 (13.3%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261239 | defend | evaluated=15; move=2/15 (13.3%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=15; move=2/15 (13.3%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261239 | expand | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) |

## Exact run count

- Total benchmark matches in this report: **24**.
- Per-case mod seeds: [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=1: 20261234, 20261235, 20261236, 20261237, 20261238, 20261239; [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=2: 20261234, 20261235, 20261236, 20261237, 20261238, 20261239.
- Cases included: [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=1; [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=2.

