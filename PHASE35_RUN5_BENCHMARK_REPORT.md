# RW Commander A/B Benchmark Report

- Date: 2026-12-29T11:03:09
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
| bench-kingmiddle-t1-observe-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | B (teamId=1) | WON | 30720 (512.0s game; 16.91s wall) | @18000 tick 17760: credits=9388.5004 units=20 (combatish=10) power=6500.0 | @36000/end tick 30240: credits=3302.3015 units=82 (combatish=48) power=41250.0 | 1/64 (1.6%) | 20/64 (31.2%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 5280 (88.0s game; 15.31s wall) | @18000 tick 4800: credits=3444.5499 units=14 (combatish=8) power=5200.0 | @36000/end tick 4800: credits=3444.5499 units=14 (combatish=8) power=5200.0 | 0/12 (0.0%) | 0/12 (0.0%) | 0/0 | 4/179 | +30: move=24/94 (25.5%) keep=0/0 (n/a) dead=0 missing=0; +120: move=46/94 (48.9%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 18.56s wall) | @18000 tick 17760: credits=9402.5494 units=26 (combatish=18) power=12450.0 | @36000/end tick 36000: credits=3159.5489 units=53 (combatish=31) power=25650.0 | 0/82 (0.0%) | 13/82 (15.9%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | B (teamId=1) | LOST | 12220 (203.7s game; 15.91s wall) | @18000 tick 12000: credits=28.0499 units=1 (combatish=1) power=600.0 | @36000/end tick 12000: credits=28.0499 units=1 (combatish=1) power=600.0 | 5/27 (18.5%) | 5/27 (18.5%) | 0/0 | 14/139 | +30: move=29/97 (29.9%) keep=0/0 (n/a) dead=0 missing=6; +120: move=42/95 (44.2%) keep=0/0 (n/a) dead=0 missing=8 |
| bench-kingmiddle-t1-observe-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | B (teamId=1) | WON | 31200 (520.0s game; 16.46s wall) | @18000 tick 17760: credits=2581.3006 units=19 (combatish=10) power=6350.0 | @36000/end tick 30720: credits=6425.7009 units=58 (combatish=38) power=33500.0 | 0/66 (0.0%) | 27/66 (40.9%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 3840 (64.0s game; 14.95s wall) | @18000 tick 3360: credits=6513.1499 units=7 (combatish=4) power=2450.0 | @36000/end tick 3360: credits=6513.1499 units=7 (combatish=4) power=2450.0 | 0/8 (0.0%) | 0/8 (0.0%) | 0/0 | 2/122 | +30: move=5/38 (13.2%) keep=0/0 (n/a) dead=0 missing=0; +120: move=17/38 (44.7%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 18.19s wall) | @18000 tick 17760: credits=15318.5494 units=25 (combatish=17) power=11300.0 | @36000/end tick 36000: credits=6892.1489 units=18 (combatish=7) power=8350.0 | 6/81 (7.4%) | 18/81 (22.2%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 7200 (120.0s game; 15.42s wall) | @18000 tick 6720: credits=8272.1497 units=13 (combatish=8) power=5250.0 | @36000/end tick 6720: credits=8272.1497 units=13 (combatish=8) power=5250.0 | 0/15 (0.0%) | 0/15 (0.0%) | 0/0 | 8/117 | +30: move=33/109 (30.3%) keep=0/0 (n/a) dead=0 missing=0; +120: move=45/109 (41.3%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | B (teamId=1) | WON | 5280 (88.0s game; 15.02s wall) | @18000 tick 4800: credits=1778.8 units=5 (combatish=1) power=700.0 | @36000/end tick 4800: credits=1778.8 units=5 (combatish=1) power=700.0 | 0/11 (0.0%) | 3/11 (27.3%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 3840 (64.0s game; 14.95s wall) | @18000 tick 3360: credits=1463.4999 units=8 (combatish=4) power=2450.0 | @36000/end tick 3360: credits=1463.4999 units=8 (combatish=4) power=2450.0 | 0/8 (0.0%) | 0/8 (0.0%) | 0/0 | 4/61 | +30: move=3/41 (7.3%) keep=0/0 (n/a) dead=0 missing=0; +120: move=7/39 (17.9%) keep=0/0 (n/a) dead=0 missing=2 |
| bench-kingmiddle-t2-observe-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | C (teamId=2) | WON | 5760 (96.0s game; 14.68s wall) | @18000 tick 5280: credits=7374.5498 units=8 (combatish=5) power=3500.0 | @36000/end tick 5280: credits=7374.5498 units=8 (combatish=5) power=3500.0 | 0/12 (0.0%) | 1/12 (8.3%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | B (teamId=1) | LOST | 9740 (162.3s game; 14.8s wall) | @18000 tick 9600: credits=1294.7999 units=1 (combatish=1) power=450.0 | @36000/end tick 9600: credits=1294.7999 units=1 (combatish=1) power=450.0 | 2/22 (9.1%) | 4/22 (18.2%) | 0/0 | 7/245 | +30: move=18/80 (22.5%) keep=0/0 (n/a) dead=0 missing=2; +120: move=23/75 (30.7%) keep=0/0 (n/a) dead=0 missing=7 |
| bench-kingmiddle-t1-observe-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | B (teamId=1) | WON | 4320 (72.0s game; 15.2s wall) | @18000 tick 3840: credits=1763.1999 units=7 (combatish=3) power=1750.0 | @36000/end tick 3840: credits=1763.1999 units=7 (combatish=3) power=1750.0 | 0/9 (0.0%) | 0/9 (0.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 6240 (104.0s game; 14.8s wall) | @18000 tick 5760: credits=2452.15 units=7 (combatish=3) power=1650.0 | @36000/end tick 5760: credits=2452.15 units=7 (combatish=3) power=1650.0 | 0/13 (0.0%) | 3/13 (23.1%) | 0/0 | 4/120 | +30: move=8/41 (19.5%) keep=0/0 (n/a) dead=0 missing=2; +120: move=7/40 (17.5%) keep=0/0 (n/a) dead=0 missing=3 |
| bench-kingmiddle-t2-observe-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | B (teamId=1) | LOST | 4460 (74.3s game; 15.14s wall) | @18000 tick 4320: credits=5811.5499 units=2 (combatish=0) power=0.0 | @36000/end tick 4320: credits=5811.5499 units=2 (combatish=0) power=0.0 | 0/11 (0.0%) | 2/11 (18.2%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 7680 (128.0s game; 15.25s wall) | @18000 tick 7200: credits=159.5999 units=9 (combatish=4) power=2400.0 | @36000/end tick 7200: credits=159.5999 units=9 (combatish=4) power=2400.0 | 2/16 (12.5%) | 3/16 (18.8%) | 0/0 | 8/137 | +30: move=24/79 (30.4%) keep=0/0 (n/a) dead=0 missing=2; +120: move=33/79 (41.8%) keep=0/0 (n/a) dead=0 missing=2 |
| bench-kingmiddle-t1-observe-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 17.76s wall) | @18000 tick 17760: credits=1619.0507 units=29 (combatish=16) power=10100.0 | @36000/end tick 36000: credits=6591.4514 units=88 (combatish=51) power=39100.0 | 0/81 (0.0%) | 11/81 (13.6%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | C (teamId=2) | LOST | 7900 (131.7s game; 14.8s wall) | @18000 tick 7680: credits=1886.1501 units=1 (combatish=0) power=0.0 | @36000/end tick 7680: credits=1886.1501 units=1 (combatish=0) power=0.0 | 1/17 (5.9%) | 7/17 (41.2%) | 0/0 | 4/92 | +30: move=6/41 (14.6%) keep=0/0 (n/a) dead=0 missing=0; +120: move=9/39 (23.1%) keep=0/0 (n/a) dead=0 missing=4 |
| bench-kingmiddle-t2-observe-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | C (teamId=2) | WON | 7680 (128.0s game; 14.0s wall) | @18000 tick 7200: credits=328.0499 units=11 (combatish=5) power=3100.0 | @36000/end tick 7200: credits=328.0499 units=11 (combatish=5) power=3100.0 | 0/16 (0.0%) | 0/16 (0.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 7200 (120.0s game; 15.24s wall) | @18000 tick 6720: credits=7572.1497 units=13 (combatish=8) power=5250.0 | @36000/end tick 6720: credits=7572.1497 units=13 (combatish=8) power=5250.0 | 0/15 (0.0%) | 0/15 (0.0%) | 0/0 | 8/108 | +30: move=44/112 (39.3%) keep=0/0 (n/a) dead=0 missing=0; +120: move=58/112 (51.8%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | B (teamId=1) | WON | 9600 (160.0s game; 15.09s wall) | @18000 tick 9120: credits=1818.6501 units=15 (combatish=8) power=4900.0 | @36000/end tick 9120: credits=1818.6501 units=15 (combatish=8) power=4900.0 | 0/20 (0.0%) | 9/20 (45.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 3840 (64.0s game; 15.15s wall) | @18000 tick 3360: credits=1879.7499 units=8 (combatish=4) power=2450.0 | @36000/end tick 3360: credits=1879.7499 units=8 (combatish=4) power=2450.0 | 0/8 (0.0%) | 0/8 (0.0%) | 0/0 | 2/133 | +30: move=10/38 (26.3%) keep=0/0 (n/a) dead=0 missing=0; +120: move=12/38 (31.6%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 19.03s wall) | @18000 tick 17760: credits=2631.7003 units=42 (combatish=20) power=13900.0 | @36000/end tick 36000: credits=1943.3029 units=119 (combatish=64) power=44450.0 | 0/82 (0.0%) | 1/82 (1.2%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 13440 (224.0s game; 17.07s wall) | @18000 tick 12960: credits=1638.1497 units=42 (combatish=17) power=10850.0 | @36000/end tick 12960: credits=1638.1497 units=42 (combatish=17) power=10850.0 | 0/28 (0.0%) | 0/28 (0.0%) | 0/0 | 17/164 | +30: move=74/158 (46.8%) keep=0/0 (n/a) dead=0 missing=0; +120: move=108/158 (68.4%) keep=0/0 (n/a) dead=0 missing=0 |

## Orientation verification

Engine team letters are 0-based: `teamId=0` = Team A, `teamId=1` = Team B, `teamId=2` = Team C. `commanderTeam` below is derived directly from `team_letter(targetTeam)` and checked against the engine log's `[RWCommander] team N kept on built-in AI` line.

| targetTeam | Map | Commander team | Commander AI name (log) | Had starting units | Mod-controlled teams (log) | Journal team ids | Stock opponent teams | Preferences aiDifficulty | team 1 stock check |
|---:|---|---:|---|---:|---|---|---|---|---|
| 1 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | B (teamId=1) | AI - Impossible | true | [1] | [1] | C | ['3'] | n/a (targetTeam != 2) |
| 2 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | C (teamId=2) | AI - Impossible | true | [2] | [2] | B | ['3'] | PASS |

- Runtime log evidence for `targetTeam=1` (first run `bench-kingmiddle-t1-observe-s20261228`):
  - `2026-12-29 10:56:49.682 [main] INFO  JVM_MOD:RW Commander Decision Classifier - [RWCommander] team 1 kept on built-in AI (GAME_AI) with commander layer: AiPlayerState(teamId=1, name=AI - Impossible, enabled=true, mode=GAME_AI, agentId=rw-commander-classifier, controlledByGameAi=true, defeated=false, unitCount=1002, credits=4000.0, energy=0.0)`
- Runtime log evidence for `targetTeam=2` (first run `bench-kingmiddle-t2-observe-s20261228`):
  - `2026-12-29 10:57:22.117 [main] INFO  JVM_MOD:RW Commander Decision Classifier - [RWCommander] team 2 kept on built-in AI (GAME_AI) with commander layer: AiPlayerState(teamId=2, name=AI - Impossible, enabled=true, mode=GAME_AI, agentId=rw-commander-classifier, controlledByGameAi=true, defeated=false, unitCount=1002, credits=4000.0, energy=0.0)`

`TargetTeam2ScopeProbe` evidence:
- `PASS targetTeam=2 loads from commander.properties`
- `PASS default commandedTeams is blank`
- `PASS commandedTeamList is [2] -> multi-team controller inactive (single team)`
- `PASS team 2 is the only controlled team; team 1 is not listed`
- `RESULT: 4/4 checks passed`

## Summary: win rate by arm

| Arm | Valid matches | WON | LOST | UNKNOWN | Win rate (W/(W+L)) | Win share (W/valid) | N/A (no starting units) |
|---|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 7 | 1 | 4 | 7/8 (87.5%) | 7/12 (58.3%) | 0 |
| observeOnly=false | 12 | 9 | 3 | 0 | 9/12 (75.0%) | 9/12 (75.0%) | 0 |

`Win rate` excludes UNKNOWN from the denominator; `Win share` counts UNKNOWN as not a win. UNKNOWN is never counted as a win.

## Summary: win rate by map and orientation

| Map | targetTeam | Commander team | Stock opponent team(s) | Seeds | Observe W/L/U | Active W/L/U | Observe win rate | Active win rate |
|---|---:|---|---|---|---|---|---|---|
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | C | 20261228, 20261229, 20261230, 20261231, 20261232, 20261233 | 5/0/1 | 5/1/0 | 5/5 | 5/6 |
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | B | 20261228, 20261229, 20261230, 20261231, 20261232, 20261233 | 2/1/3 | 4/2/0 | 2/3 | 4/6 |

## Aggregate by orientation

| targetTeam | Commander team | Observe W/L/U | Observe win rate | Observe win share | Active W/L/U | Active win rate | Active win share |
|---:|---|---:|---|---:|---|---:|---:|
| 1 | B (teamId=1) | 5/0/1 | 5/5 | 5/6 | 5/1/0 | 5/6 | 5/6 |
| 2 | C (teamId=2) | 2/1/3 | 2/3 | 2/6 | 4/2/0 | 4/6 | 4/6 |

## Aggregate metrics by arm (valid matches only)

| Arm | Valid | Avg game ticks | Avg game duration | @18000 snapshots (n) | Avg @18000 credits | Avg @18000 units | Avg @18000 combat units | Avg @18000 power | L2 hold (pooled) | L2 hold (mean %) | L1_HOLD (pooled) | L1_HOLD (mean %) | Sweeper fires | Lease skips | Lease skip share | Fires per 1000 ticks | Failed orders/errors |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 20251.7 | 337.5s | 6 | 6823.6 | 26.8 | 15.2 | 10100.0 | 1.3% | 0.7% | 19.6% | 18.7% | 0 | 0 | n/a | 0.00 | 0/0 |
| observeOnly=false | 12 | 7368.3 | 122.8s | 0 | n/a | n/a | n/a | n/a | 5.3% | 3.8% | 11.6% | 10.0% | 82 | 1617 | 95.2% | 0.93 | 0/0 |

`@18000` aggregates include only matches whose last decision at/before tick 18000 was at tick >= 17000; earlier-ending matches use their final snapshot in the per-match table.

## Distinguishability

- Win-rate difference (active - observe): -12.5 percentage points (9/12 vs 7/8); descriptive only, engine global seed is uncontrolled.
- Win-share difference with UNKNOWN treated as not-win (active - observe): +16.7 percentage points (9/12 vs 7/12); descriptive only, engine global seed is uncontrolled.
- Arm win/loss counts differ: observeOnly=true 7W/1L (4 unknown), observeOnly=false 9W/3L (0 unknown). Descriptive only; engine global seed is uncontrolled.
- Mixed outcomes across valid matches: commander team 16W/4L.
- Sample size: 24 matches total; at most 6 mod seed(s) per map/orientation; each match has a different uncontrolled RWX global seed, so arm differences are descriptive only.

## L1_HOLD and sweeper cadence

| Arm | Valid matches | Decisions | L1_HOLD total | Mean L1_HOLD % | Sweeper fires | Sweeper lease skips | Skip share | Fires per 1000 ticks |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 535 | 105 | 18.7% | 0 | 0 | n/a | 0.00 |
| observeOnly=false | 12 | 189 | 22 | 10.0% | 82 | 1617 | 95.2% | 0.93 |

| Map | targetTeam | Observer L1_HOLD | Active L1_HOLD | Observer sweeper fires/skips | Active sweeper fires/skips |
|---|---:|---|---|---|---|
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | 20/64 (31.25%); 27/66 (40.91%); 3/11 (27.27%); 0/9 (0.0%); 11/81 (13.58%); 9/20 (45.0%) | 0/12 (0.0%); 0/8 (0.0%); 0/8 (0.0%); 3/13 (23.08%); 7/17 (41.18%); 0/8 (0.0%) | 0/0; 0/0; 0/0; 0/0; 0/0; 0/0 | 4/179; 2/122; 4/61; 4/120; 4/92; 2/133 |
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | 13/82 (15.85%); 18/81 (22.22%); 1/12 (8.33%); 2/11 (18.18%); 0/16 (0.0%); 1/82 (1.22%) | 5/27 (18.52%); 0/15 (0.0%); 4/22 (18.18%); 3/16 (18.75%); 0/15 (0.0%); 0/28 (0.0%) | 0/0; 0/0; 0/0; 0/0; 0/0; 0/0 | 14/139; 8/117; 7/245; 8/137; 8/108; 17/164 |

## Persistence by option (proxy, active arm only)

The API exposes only unit position and `currentTargetId`; these are proxies, not full command state.

| Run | Option | +30 evaluated: moveCloser / atTarget / nonPositional / dead / missing / retainingTargetId | +120 evaluated: moveCloser / atTarget / nonPositional / dead / missing / retainingTargetId |
|---|---|---|---|
| bench-kingmiddle-t1-active-s20261228 | CTRL_IDLE_ENGAGE | evaluated=4; move=0/4 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=0/4 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | L1_DEFEND | evaluated=45; move=12/45 (26.7%); atTarget=3; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=45; move=23/45 (51.1%); atTarget=3; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | defend | evaluated=45; move=12/45 (26.7%); atTarget=3; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=45; move=23/45 (51.1%); atTarget=3; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | CTRL_IDLE_ENGAGE | evaluated=16; move=6/16 (37.5%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=16; move=7/16 (43.8%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | L1_DEFEND | evaluated=37; move=5/34 (14.7%); atTarget=1; nonPositional=0; dead=0; missing=3; retain=0/0 (n/a) | evaluated=37; move=12/33 (36.4%); atTarget=1; nonPositional=0; dead=0; missing=4; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | L1_SCOUT | evaluated=7; move=7/7 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=7; move=6/7 (85.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | defend | evaluated=37; move=5/34 (14.7%); atTarget=1; nonPositional=0; dead=0; missing=3; retain=0/0 (n/a) | evaluated=37; move=12/33 (36.4%); atTarget=1; nonPositional=0; dead=0; missing=4; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | produce | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | retreat | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | scout | evaluated=5; move=5/5 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=4/5 (80.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | CTRL_IDLE_ENGAGE | evaluated=2; move=1/2 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=1/2 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | L1_DEFEND | evaluated=18; move=2/18 (11.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=8/18 (44.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | defend | evaluated=18; move=2/18 (11.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=8/18 (44.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | CTRL_IDLE_ENGAGE | evaluated=17; move=7/17 (41.2%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=10/17 (58.8%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | L1_DEFEND | evaluated=35; move=5/35 (14.3%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=35; move=7/35 (20.0%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | L1_ENGAGE | evaluated=21; move=16/21 (76.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=21; move=20/21 (95.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | L1_SCOUT | evaluated=1; move=0/1 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | defend | evaluated=35; move=5/35 (14.3%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=35; move=7/35 (20.0%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | produce | evaluated=4; move=0/0 (n/a); atTarget=0; nonPositional=4; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=0/0 (n/a); atTarget=0; nonPositional=4; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | CTRL_IDLE_ENGAGE | evaluated=5; move=1/5 (20.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=1/5 (20.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | L1_DEFEND | evaluated=18; move=1/18 (5.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=3/17 (17.6%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | defend | evaluated=18; move=1/18 (5.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=3/17 (17.6%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | CTRL_IDLE_ENGAGE | evaluated=9; move=3/9 (33.3%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=9; move=3/9 (33.3%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | L1_DEFEND | evaluated=34; move=6/34 (17.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=34; move=9/32 (28.1%); atTarget=0; nonPositional=0; dead=0; missing=2; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | L1_REGROUP | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | L1_SCOUT | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | defend | evaluated=34; move=6/34 (17.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=34; move=9/32 (28.1%); atTarget=0; nonPositional=0; dead=0; missing=2; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | expand | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | retreat | evaluated=2; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=0; dead=0; missing=2; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | scout | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | CTRL_IDLE_ENGAGE | evaluated=4; move=1/4 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=1/4 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | L1_DEFEND | evaluated=18; move=2/17 (11.8%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=18; move=2/17 (11.8%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | L1_REGROUP | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | L1_SCOUT | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | defend | evaluated=18; move=2/17 (11.8%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=18; move=2/17 (11.8%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | expand | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | produce | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | scout | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | CTRL_IDLE_ENGAGE | evaluated=11; move=4/11 (36.4%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=11; move=5/11 (45.5%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | L1_DEFEND | evaluated=35; move=10/34 (29.4%); atTarget=2; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=35; move=14/34 (41.2%); atTarget=2; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | defend | evaluated=35; move=10/34 (29.4%); atTarget=2; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=35; move=14/34 (41.2%); atTarget=2; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | produce | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | CTRL_IDLE_ENGAGE | evaluated=4; move=1/4 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=2/4 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | L1_DEFEND | evaluated=18; move=2/18 (11.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=3/17 (17.6%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | L1_SCOUT | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | defend | evaluated=18; move=2/18 (11.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=3/17 (17.6%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | expand | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | produce | evaluated=5; move=0/0 (n/a); atTarget=0; nonPositional=5; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=0/0 (n/a); atTarget=0; nonPositional=4; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | CTRL_IDLE_ENGAGE | evaluated=13; move=4/13 (30.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=13; move=5/13 (38.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | L1_DEFEND | evaluated=35; move=9/35 (25.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=35; move=12/35 (34.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | L1_ENGAGE | evaluated=29; move=22/29 (75.9%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=29; move=29/29 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | defend | evaluated=35; move=9/35 (25.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=35; move=12/35 (34.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | produce | evaluated=4; move=0/0 (n/a); atTarget=0; nonPositional=4; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=0/0 (n/a); atTarget=0; nonPositional=4; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | CTRL_IDLE_ENGAGE | evaluated=2; move=0/2 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/2 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | L1_DEFEND | evaluated=18; move=5/18 (27.8%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=6/18 (33.3%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | defend | evaluated=18; move=5/18 (27.8%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=6/18 (33.3%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | CTRL_IDLE_ENGAGE | evaluated=45; move=32/45 (71.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=45; move=38/45 (84.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | L1_DEFEND | evaluated=35; move=10/35 (28.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=35; move=19/35 (54.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | L1_ENGAGE | evaluated=27; move=14/27 (51.9%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=27; move=22/27 (81.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | L1_SCOUT | evaluated=7; move=7/7 (100.0%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=7; move=6/7 (85.7%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | attack | evaluated=9; move=1/9 (11.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=9; move=4/9 (44.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | defend | evaluated=35; move=10/35 (28.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=35; move=19/35 (54.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | produce | evaluated=12; move=0/0 (n/a); atTarget=0; nonPositional=12; dead=0; missing=0; retain=0/0 (n/a) | evaluated=12; move=0/0 (n/a); atTarget=0; nonPositional=12; dead=0; missing=0; retain=0/0 (n/a) |

## Exact run count

- Total benchmark matches in this report: **24**.
- Per-case mod seeds: [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=1: 20261228, 20261229, 20261230, 20261231, 20261232, 20261233; [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=2: 20261228, 20261229, 20261230, 20261231, 20261232, 20261233.
- Cases included: [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=1; [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=2.

