# RW Commander A/B Benchmark Report

- Date: 2026-12-29T15:18:15
- Repo: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier`
- AI difficulty: `aiDifficulty=3` (Impossible)
- Tick limit: `36000`; tick interval: `480`
- Mod seeds: `20261228, 20261229, 20261230, 20261231, 20261232, 20261233`
- Maps included: `[p3]King of the Middle_spectator_1v1 (2AI).tmx`
- Scope: spectator map only; all `[p2]` runs are excluded as evidence (Team A is the engine `Player` slot there).
- Matrix: 2 map/orientation case(s) x 2 arms x 6 seed(s) = 24 match(es)
- Orientation note: on this spectator map, starting units exist on team 1 (Team B) and team 2 (Team C); both are `AI - Impossible`.
- Artifact: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier\dist\rw-commander.jar` size `45415249` bytes, SHA-256 `233884aeeca5c06f0eb8f45b89afa0d09f8b48aa2ef85fa787e9fac54cd4c5f4`
- Artifact modified: `2026-12-29T15:09:17+08:00`
- Determinism note: only the mod RNG seed is fixed; RWX's own global seed is uncontrolled and differs per match (recorded in the JSON/logs). All results are descriptive, not causal.
- Persistence is a proxy over position/currentTargetId (the API exposes no fuller command state); N/A for observeOnly.

## Per-match table

| Run | Map | targetTeam | Commander team | observeOnly | Winner | Commander outcome | Ticks (duration) | Economy/army @18000 | Economy/army @36000 or match end | L2 hold | L1_HOLD | Failed orders / errors | Sweeper fires/skips | Persistence |
|---|---|---:|---|---:|---|---|---|---|---|---|---|---|---|---|
| bench-kingmiddle-t1-observe-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | C (teamId=2) | LOST | 7290 (121.5s game; 19.71s wall) | @18000 tick 7200: credits=5198.35 units=1 (combatish=0) power=0.0 | @36000/end tick 7200: credits=5198.35 units=1 (combatish=0) power=0.0 | 5/16 (31.2%) | 8/16 (50.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | C (teamId=2) | LOST | 9380 (156.3s game; 20.03s wall) | @18000 tick 9120: credits=3654.95 units=1 (combatish=1) power=700.0 | @36000/end tick 9120: credits=3654.95 units=1 (combatish=1) power=700.0 | 1/20 (5.0%) | 4/20 (20.0%) | 0/0 | 6/135 | +30: move=14/52 (26.9%) keep=0/0 (n/a) dead=0 missing=0; +120: move=16/50 (32.0%) keep=0/0 (n/a) dead=0 missing=2 |
| bench-kingmiddle-t2-observe-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | B (teamId=1) | LOST | 4060 (67.7s game; 19.75s wall) | @18000 tick 3840: credits=4678.0499 units=3 (combatish=1) power=350.0 | @36000/end tick 3840: credits=4678.0499 units=3 (combatish=1) power=350.0 | 0/10 (0.0%) | 1/10 (10.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 6720 (112.0s game; 20.45s wall) | @18000 tick 6240: credits=4422.9498 units=16 (combatish=8) power=5000.0 | @36000/end tick 6240: credits=4422.9498 units=16 (combatish=8) power=5000.0 | 0/14 (0.0%) | 0/14 (0.0%) | 0/0 | 7/73 | +30: move=26/88 (29.5%) keep=0/0 (n/a) dead=0 missing=0; +120: move=53/88 (60.2%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | C (teamId=2) | LOST | 5740 (95.7s game; 19.42s wall) | @18000 tick 5280: credits=2172.9 units=1 (combatish=0) power=0.0 | @36000/end tick 5280: credits=2172.9 units=1 (combatish=0) power=0.0 | 3/12 (25.0%) | 5/12 (41.7%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 4320 (72.0s game; 18.84s wall) | @18000 tick 3840: credits=687.3499 units=7 (combatish=2) power=1050.0 | @36000/end tick 3840: credits=687.3499 units=7 (combatish=2) power=1050.0 | 0/9 (0.0%) | 1/9 (11.1%) | 0/0 | 3/126 | +30: move=8/37 (21.6%) keep=0/0 (n/a) dead=0 missing=0; +120: move=8/37 (21.6%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | C (teamId=2) | WON | 4800 (80.0s game; 18.35s wall) | @18000 tick 4320: credits=6476.1498 units=9 (combatish=6) power=3850.0 | @36000/end tick 4320: credits=6476.1498 units=9 (combatish=6) power=3850.0 | 0/10 (0.0%) | 0/10 (0.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 9120 (152.0s game; 18.9s wall) | @18000 tick 8640: credits=412.6499 units=12 (combatish=5) power=2250.0 | @36000/end tick 8640: credits=412.6499 units=12 (combatish=5) power=2250.0 | 0/19 (0.0%) | 0/19 (0.0%) | 0/0 | 11/88 | +30: move=34/99 (34.3%) keep=0/0 (n/a) dead=0 missing=2; +120: move=47/99 (47.5%) keep=0/0 (n/a) dead=0 missing=2 |
| bench-kingmiddle-t1-observe-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 23.24s wall) | @18000 tick 17760: credits=2107.3008 units=34 (combatish=17) power=10950.0 | @36000/end tick 36000: credits=4237.303 units=118 (combatish=55) power=37050.0 | 0/84 (0.0%) | 21/84 (25.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 4320 (72.0s game; 19.85s wall) | @18000 tick 3840: credits=1907.4999 units=6 (combatish=2) power=1400.0 | @36000/end tick 3840: credits=1907.4999 units=6 (combatish=2) power=1400.0 | 0/9 (0.0%) | 0/9 (0.0%) | 0/0 | 4/84 | +30: move=9/43 (20.9%) keep=0/0 (n/a) dead=0 missing=0; +120: move=9/43 (20.9%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | C (teamId=2) | WON | 5280 (88.0s game; 18.88s wall) | @18000 tick 4800: credits=6575.3498 units=10 (combatish=6) power=3850.0 | @36000/end tick 4800: credits=6575.3498 units=10 (combatish=6) power=3850.0 | 0/11 (0.0%) | 0/11 (0.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | none/undetermined | UNKNOWN | 36000 (600.0s game; 25.31s wall) | @18000 tick 17760: credits=3496.3498 units=65 (combatish=28) power=19100.0 | @36000/end tick 36000: credits=4139.1514 units=171 (combatish=93) power=66150.0 | 0/84 (0.0%) | 1/84 (1.2%) | 0/0 | 55/195 | +30: move=1436/1932 (74.3%) keep=0/0 (n/a) dead=0 missing=4; +120: move=1678/1925 (87.2%) keep=0/0 (n/a) dead=0 missing=11 |
| bench-kingmiddle-t1-observe-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 22.82s wall) | @18000 tick 17760: credits=2593.2008 units=34 (combatish=18) power=11400.0 | @36000/end tick 36000: credits=3410.6028 units=85 (combatish=48) power=37100.0 | 0/83 (0.0%) | 12/83 (14.5%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 3840 (64.0s game; 16.66s wall) | @18000 tick 3360: credits=2280.0499 units=7 (combatish=4) power=2450.0 | @36000/end tick 3360: credits=2280.0499 units=7 (combatish=4) power=2450.0 | 0/8 (0.0%) | 0/8 (0.0%) | 0/0 | 2/120 | +30: move=9/38 (23.7%) keep=0/0 (n/a) dead=0 missing=0; +120: move=13/38 (34.2%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | B (teamId=1) | LOST | 7740 (129.0s game; 19.4s wall) | @18000 tick 7680: credits=3361.5499 units=1 (combatish=1) power=350.0 | @36000/end tick 7680: credits=3361.5499 units=1 (combatish=1) power=350.0 | 1/17 (5.9%) | 3/17 (17.6%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 36000 (600.0s game; 19.68s wall) | @18000 tick 17760: credits=94.7999 units=10 (combatish=6) power=3250.0 | @36000/end tick 36000: credits=94.7999 units=10 (combatish=6) power=3250.0 | 0/76 (0.0%) | 0/76 (0.0%) | 0/0 | 56/192 | +30: move=140/284 (49.3%) keep=0/0 (n/a) dead=0 missing=0; +120: move=203/282 (72.0%) keep=0/0 (n/a) dead=0 missing=2 |
| bench-kingmiddle-t1-observe-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | C (teamId=2) | LOST | 5640 (94.0s game; 16.06s wall) | @18000 tick 5280: credits=5190.15 units=2 (combatish=0) power=0.0 | @36000/end tick 5280: credits=5190.15 units=2 (combatish=0) power=0.0 | 2/12 (16.7%) | 4/12 (33.3%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 3840 (64.0s game; 17.64s wall) | @18000 tick 3360: credits=6267.0999 units=7 (combatish=4) power=2450.0 | @36000/end tick 3360: credits=6267.0999 units=7 (combatish=4) power=2450.0 | 0/8 (0.0%) | 0/8 (0.0%) | 0/0 | 3/86 | +30: move=0/37 (0.0%) keep=0/0 (n/a) dead=0 missing=0; +120: move=11/37 (29.7%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | C (teamId=2) | WON | 5280 (88.0s game; 18.6s wall) | @18000 tick 4800: credits=7275.3498 units=9 (combatish=6) power=3850.0 | @36000/end tick 4800: credits=7275.3498 units=9 (combatish=6) power=3850.0 | 0/11 (0.0%) | 0/11 (0.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | none/undetermined | UNKNOWN | 36000 (600.0s game; 23.1s wall) | @18000 tick 17760: credits=366.1 units=31 (combatish=21) power=8850.0 | @36000/end tick 36000: credits=1882.1011 units=68 (combatish=41) power=25950.0 | 1/77 (1.3%) | 14/77 (18.2%) | 0/0 | 53/152 | +30: move=335/578 (58.0%) keep=0/0 (n/a) dead=0 missing=3; +120: move=492/571 (86.2%) keep=0/0 (n/a) dead=0 missing=10 |
| bench-kingmiddle-t1-observe-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 23.47s wall) | @18000 tick 17760: credits=2396.5007 units=32 (combatish=15) power=9400.0 | @36000/end tick 36000: credits=1590.1016 units=53 (combatish=20) power=19300.0 | 0/81 (0.0%) | 30/81 (37.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 4320 (72.0s game; 16.06s wall) | @18000 tick 3840: credits=1803.8999 units=6 (combatish=2) power=1400.0 | @36000/end tick 3840: credits=1803.8999 units=6 (combatish=2) power=1400.0 | 0/9 (0.0%) | 1/9 (11.1%) | 0/0 | 4/59 | +30: move=7/38 (18.4%) keep=0/0 (n/a) dead=0 missing=0; +120: move=8/38 (21.1%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | B (teamId=1) | LOST | 9220 (153.7s game; 16.99s wall) | @18000 tick 9120: credits=1411.5499 units=1 (combatish=0) power=0.0 | @36000/end tick 9120: credits=1411.5499 units=1 (combatish=0) power=0.0 | 1/20 (5.0%) | 7/20 (35.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 7200 (120.0s game; 15.36s wall) | @18000 tick 6720: credits=8272.1497 units=13 (combatish=8) power=5250.0 | @36000/end tick 6720: credits=8272.1497 units=13 (combatish=8) power=5250.0 | 0/15 (0.0%) | 0/15 (0.0%) | 0/0 | 8/95 | +30: move=35/104 (33.7%) keep=0/0 (n/a) dead=0 missing=0; +120: move=58/104 (55.8%) keep=0/0 (n/a) dead=0 missing=0 |

## Orientation verification

Engine team letters are 0-based: `teamId=0` = Team A, `teamId=1` = Team B, `teamId=2` = Team C. `commanderTeam` below is derived directly from `team_letter(targetTeam)` and checked against the engine log's `[RWCommander] team N kept on built-in AI` line.

| targetTeam | Map | Commander team | Commander AI name (log) | Had starting units | Mod-controlled teams (log) | Journal team ids | Stock opponent teams | Preferences aiDifficulty | team 1 stock check |
|---:|---|---:|---|---:|---|---|---|---|---|
| 1 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | B (teamId=1) | AI - Impossible | true | [1] | [1] | C | ['3'] | n/a (targetTeam != 2) |
| 2 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | C (teamId=2) | AI - Impossible | true | [2] | [2] | B | ['3'] | PASS |

- Runtime log evidence for `targetTeam=1` (first run `bench-kingmiddle-t1-observe-s20261228`):
  - `2026-12-29 15:10:28.721 [main] INFO  JVM_MOD:RW Commander Decision Classifier - [RWCommander] team 1 kept on built-in AI (GAME_AI) with commander layer: AiPlayerState(teamId=1, name=AI - Impossible, enabled=true, mode=GAME_AI, agentId=rw-commander-classifier, controlledByGameAi=true, defeated=false, unitCount=1002, credits=4000.0, energy=0.0)`
- Runtime log evidence for `targetTeam=2` (first run `bench-kingmiddle-t2-observe-s20261228`):
  - `2026-12-29 15:11:08.848 [main] INFO  JVM_MOD:RW Commander Decision Classifier - [RWCommander] team 2 kept on built-in AI (GAME_AI) with commander layer: AiPlayerState(teamId=2, name=AI - Impossible, enabled=true, mode=GAME_AI, agentId=rw-commander-classifier, controlledByGameAi=true, defeated=false, unitCount=1002, credits=4000.0, energy=0.0)`

`TargetTeam2ScopeProbe` evidence:
- `PASS targetTeam=2 loads from commander.properties`
- `PASS default commandedTeams is blank`
- `PASS commandedTeamList is [2] -> multi-team controller inactive (single team)`
- `PASS team 2 is the only controlled team; team 1 is not listed`
- `RESULT: 4/4 checks passed`

## Summary: win rate by arm

| Arm | Valid matches | WON | LOST | UNKNOWN | Win rate (W/(W+L)) | Win share (W/valid) | N/A (no starting units) |
|---|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 3 | 6 | 3 | 3/9 (33.3%) | 3/12 (25.0%) | 0 |
| observeOnly=false | 12 | 9 | 1 | 2 | 9/10 (90.0%) | 9/12 (75.0%) | 0 |

`Win rate` excludes UNKNOWN from the denominator; `Win share` counts UNKNOWN as not a win. UNKNOWN is never counted as a win.

## Summary: win rate by map and orientation

| Map | targetTeam | Commander team | Stock opponent team(s) | Seeds | Observe W/L/U | Active W/L/U | Observe win rate | Active win rate |
|---|---:|---|---|---|---|---|---|---|
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | C | 20261228, 20261229, 20261230, 20261231, 20261232, 20261233 | 0/3/3 | 5/1/0 | 0/3 | 5/6 |
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | B | 20261228, 20261229, 20261230, 20261231, 20261232, 20261233 | 3/3/0 | 4/0/2 | 3/6 | 4/4 |

## Aggregate by orientation

| targetTeam | Commander team | Observe W/L/U | Observe win rate | Observe win share | Active W/L/U | Active win rate | Active win share |
|---:|---|---:|---|---:|---|---:|---:|
| 1 | B (teamId=1) | 0/3/3 | 0/3 | 0/6 | 5/1/0 | 5/6 | 5/6 |
| 2 | C (teamId=2) | 3/3/0 | 3/6 | 3/6 | 4/0/2 | 4/4 | 4/6 |

## Aggregate metrics by arm (valid matches only)

| Arm | Valid | Avg game ticks | Avg game duration | @18000 snapshots (n) | Avg @18000 credits | Avg @18000 units | Avg @18000 combat units | Avg @18000 power | L2 hold (pooled) | L2 hold (mean %) | L1_HOLD (pooled) | L1_HOLD (mean %) | Sweeper fires | Lease skips | Lease skip share | Fires per 1000 ticks | Failed orders/errors |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 13587.5 | 226.5s | 3 | 2365.7 | 33.3 | 16.7 | 10583.3 | 3.3% | 7.0% | 24.8% | 22.0% | 0 | 0 | n/a | 0.00 | 0/0 |
| observeOnly=false | 12 | 13421.7 | 223.7s | 3 | 1319.1 | 35.3 | 18.3 | 10400.0 | 0.6% | 0.5% | 6.0% | 5.1% | 212 | 1405 | 86.9% | 1.32 | 0/0 |

`@18000` aggregates include only matches whose last decision at/before tick 18000 was at tick >= 17000; earlier-ending matches use their final snapshot in the per-match table.

## Distinguishability

- Win-rate difference (active - observe): +56.7 percentage points (9/10 vs 3/9); descriptive only, engine global seed is uncontrolled.
- Win-share difference with UNKNOWN treated as not-win (active - observe): +50.0 percentage points (9/12 vs 3/12); descriptive only, engine global seed is uncontrolled.
- Arm win/loss counts differ: observeOnly=true 3W/6L (3 unknown), observeOnly=false 9W/1L (2 unknown). Descriptive only; engine global seed is uncontrolled.
- Mixed outcomes across valid matches: commander team 12W/7L.
- Sample size: 24 matches total; at most 6 mod seed(s) per map/orientation; each match has a different uncontrolled RWX global seed, so arm differences are descriptive only.

## L1_HOLD and sweeper cadence

| Arm | Valid matches | Decisions | L1_HOLD total | Mean L1_HOLD % | Sweeper fires | Sweeper lease skips | Skip share | Fires per 1000 ticks |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 367 | 91 | 22.0% | 0 | 0 | n/a | 0.00 |
| observeOnly=false | 12 | 348 | 21 | 5.1% | 212 | 1405 | 86.9% | 1.32 |

| Map | targetTeam | Observer L1_HOLD | Active L1_HOLD | Observer sweeper fires/skips | Active sweeper fires/skips |
|---|---:|---|---|---|---|
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | 8/16 (50.0%); 5/12 (41.67%); 21/84 (25.0%); 12/83 (14.46%); 4/12 (33.33%); 30/81 (37.04%) | 4/20 (20.0%); 1/9 (11.11%); 0/9 (0.0%); 0/8 (0.0%); 0/8 (0.0%); 1/9 (11.11%) | 0/0; 0/0; 0/0; 0/0; 0/0; 0/0 | 6/135; 3/126; 4/84; 2/120; 3/86; 4/59 |
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | 1/10 (10.0%); 0/10 (0.0%); 0/11 (0.0%); 3/17 (17.65%); 0/11 (0.0%); 7/20 (35.0%) | 0/14 (0.0%); 0/19 (0.0%); 1/84 (1.19%); 0/76 (0.0%); 14/77 (18.18%); 0/15 (0.0%) | 0/0; 0/0; 0/0; 0/0; 0/0; 0/0 | 7/73; 11/88; 55/195; 56/192; 53/152; 8/95 |

## Persistence by option (proxy, active arm only)

The API exposes only unit position and `currentTargetId`; these are proxies, not full command state.

| Run | Option | +30 evaluated: moveCloser / atTarget / nonPositional / dead / missing / retainingTargetId | +120 evaluated: moveCloser / atTarget / nonPositional / dead / missing / retainingTargetId |
|---|---|---|---|
| bench-kingmiddle-t1-active-s20261228 | CTRL_IDLE_ENGAGE | evaluated=6; move=0/6 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=6; move=2/6 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | L1_DEFEND | evaluated=21; move=5/21 (23.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=21; move=6/21 (28.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | L1_REGROUP | evaluated=2; move=2/2 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=0; dead=0; missing=2; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | L1_SCOUT | evaluated=2; move=2/2 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=2/2 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | defend | evaluated=21; move=5/21 (23.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=21; move=6/21 (28.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | produce | evaluated=7; move=0/0 (n/a); atTarget=0; nonPositional=7; dead=0; missing=0; retain=0/0 (n/a) | evaluated=7; move=0/0 (n/a); atTarget=0; nonPositional=7; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | CTRL_IDLE_ENGAGE | evaluated=9; move=2/9 (22.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=9; move=4/9 (44.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | L1_DEFEND | evaluated=29; move=5/29 (17.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=29; move=14/29 (48.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | L1_ENGAGE | evaluated=20; move=14/20 (70.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=20; move=20/20 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | L1_REGROUP | evaluated=1; move=0/1 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | defend | evaluated=29; move=5/29 (17.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=29; move=14/29 (48.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | produce | evaluated=4; move=0/0 (n/a); atTarget=0; nonPositional=4; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=0/0 (n/a); atTarget=0; nonPositional=4; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | CTRL_IDLE_ENGAGE | evaluated=3; move=0/3 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=0/3 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | L1_DEFEND | evaluated=17; move=4/17 (23.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=4/17 (23.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | defend | evaluated=17; move=4/17 (23.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=4/17 (23.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | expand | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | CTRL_IDLE_ENGAGE | evaluated=13; move=4/13 (30.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=13; move=9/13 (69.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | L1_DEFEND | evaluated=33; move=8/32 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=33; move=9/32 (28.1%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | L1_ENGAGE | evaluated=22; move=14/22 (63.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=22; move=20/22 (90.9%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | defend | evaluated=33; move=8/32 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=33; move=9/32 (28.1%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | produce | evaluated=6; move=0/0 (n/a); atTarget=0; nonPositional=6; dead=0; missing=0; retain=0/0 (n/a) | evaluated=6; move=0/0 (n/a); atTarget=0; nonPositional=6; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | CTRL_IDLE_ENGAGE | evaluated=5; move=1/5 (20.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=1/5 (20.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | L1_DEFEND | evaluated=19; move=4/19 (21.1%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=19; move=4/19 (21.1%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | defend | evaluated=19; move=4/19 (21.1%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=19; move=4/19 (21.1%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | CTRL_IDLE_ENGAGE | evaluated=468; move=322/465 (69.2%); atTarget=0; nonPositional=0; dead=0; missing=3; retain=0/0 (n/a) | evaluated=468; move=385/464 (83.0%); atTarget=0; nonPositional=0; dead=0; missing=4; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | L1_DEFEND | evaluated=331; move=254/331 (76.7%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=331; move=288/330 (87.3%); atTarget=2; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | L1_ENGAGE | evaluated=358; move=269/358 (75.1%); atTarget=7; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=358; move=315/358 (88.0%); atTarget=7; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | L1_REGROUP | evaluated=10; move=4/9 (44.4%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=10; move=3/5 (60.0%); atTarget=0; nonPositional=0; dead=0; missing=5; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | L1_SCOUT | evaluated=18; move=13/18 (72.2%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=17/18 (94.4%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | attack | evaluated=420; move=320/420 (76.2%); atTarget=9; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=420; move=382/420 (91.0%); atTarget=9; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | defend | evaluated=331; move=254/331 (76.7%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=331; move=288/330 (87.3%); atTarget=2; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | produce | evaluated=35; move=0/0 (n/a); atTarget=0; nonPositional=35; dead=0; missing=0; retain=0/0 (n/a) | evaluated=35; move=0/0 (n/a); atTarget=0; nonPositional=35; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | CTRL_IDLE_ENGAGE | evaluated=2; move=1/2 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=1/2 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | L1_DEFEND | evaluated=18; move=4/18 (22.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=6/18 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | defend | evaluated=18; move=4/18 (22.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=6/18 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | CTRL_IDLE_ENGAGE | evaluated=99; move=51/99 (51.5%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=99; move=72/99 (72.7%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | L1_DEFEND | evaluated=32; move=5/32 (15.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=32; move=5/31 (16.1%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | L1_SCOUT | evaluated=61; move=40/61 (65.6%); atTarget=28; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=61; move=61/61 (100.0%); atTarget=28; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | defend | evaluated=32; move=5/32 (15.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=32; move=5/31 (16.1%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | produce | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | scout | evaluated=60; move=39/60 (65.0%); atTarget=28; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=60; move=60/60 (100.0%); atTarget=28; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | CTRL_IDLE_ENGAGE | evaluated=3; move=0/3 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=1/3 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | L1_DEFEND | evaluated=17; move=0/17 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=5/17 (29.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | defend | evaluated=17; move=0/17 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=5/17 (29.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | CTRL_IDLE_ENGAGE | evaluated=285; move=180/284 (63.4%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=285; move=249/282 (88.3%); atTarget=0; nonPositional=0; dead=0; missing=3; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | L1_DEFEND | evaluated=56; move=21/56 (37.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=56; move=35/56 (62.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | L1_ENGAGE | evaluated=57; move=36/57 (63.2%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=57; move=56/57 (98.2%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | L1_REGROUP | evaluated=11; move=5/10 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=11; move=6/7 (85.7%); atTarget=0; nonPositional=0; dead=0; missing=4; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | L1_SCOUT | evaluated=28; move=15/28 (53.6%); atTarget=7; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=28; move=27/28 (96.4%); atTarget=7; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | attack | evaluated=87; move=57/86 (66.3%); atTarget=1; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=87; move=83/84 (98.8%); atTarget=1; nonPositional=0; dead=0; missing=3; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | defend | evaluated=56; move=21/56 (37.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=56; move=35/56 (62.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | produce | evaluated=48; move=0/0 (n/a); atTarget=0; nonPositional=48; dead=0; missing=0; retain=0/0 (n/a) | evaluated=48; move=0/0 (n/a); atTarget=0; nonPositional=48; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | scout | evaluated=1; move=0/1 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | CTRL_IDLE_ENGAGE | evaluated=4; move=1/4 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=2/4 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | L1_DEFEND | evaluated=17; move=3/17 (17.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=3/17 (17.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | defend | evaluated=17; move=3/17 (17.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=3/17 (17.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | produce | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | CTRL_IDLE_ENGAGE | evaluated=10; move=3/10 (30.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=10; move=6/10 (60.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | L1_DEFEND | evaluated=35; move=11/35 (31.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=35; move=15/35 (42.9%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | L1_ENGAGE | evaluated=24; move=10/24 (41.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=24; move=22/24 (91.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | defend | evaluated=35; move=11/35 (31.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=35; move=15/35 (42.9%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | produce | evaluated=4; move=0/0 (n/a); atTarget=0; nonPositional=4; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=0/0 (n/a); atTarget=0; nonPositional=4; dead=0; missing=0; retain=0/0 (n/a) |

## Exact run count

- Total benchmark matches in this report: **24**.
- Per-case mod seeds: [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=1: 20261228, 20261229, 20261230, 20261231, 20261232, 20261233; [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=2: 20261228, 20261229, 20261230, 20261231, 20261232, 20261233.
- Cases included: [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=1; [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=2.

