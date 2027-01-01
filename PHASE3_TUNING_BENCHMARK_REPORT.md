# RW Commander A/B Benchmark Report

- Date: 2026-12-29T03:13:20
- Repo: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier`
- AI difficulty: `aiDifficulty=3` (Impossible)
- Tick limit: `36000`; tick interval: `480`
- Mod seeds: `20261228, 20261229, 20261230, 20261231, 20261232, 20261233`
- Maps included: `[p3]King of the Middle_spectator_1v1 (2AI).tmx`
- Scope: spectator map only; all `[p2]` runs are excluded as evidence (Team A is the engine `Player` slot there).
- Matrix: 2 map/orientation case(s) x 2 arms x 6 seed(s) = 24 match(es)
- Orientation note: on this spectator map, starting units exist on team 1 (Team B) and team 2 (Team C); both are `AI - Impossible`.
- Artifact: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier\dist\rw-commander.jar` size `45383286` bytes, SHA-256 `b13532e690cd3a656b9e8076bcf3ed03039f344d8b949a6bf76fca6f38f5b5cf`
- Artifact modified: `2026-12-29T03:06:21+08:00`
- Determinism note: only the mod RNG seed is fixed; RWX's own global seed is uncontrolled and differs per match (recorded in the JSON/logs). All results are descriptive, not causal.
- Persistence is a proxy over position/currentTargetId (the API exposes no fuller command state); N/A for observeOnly.

## Per-match table

| Run | Map | targetTeam | Commander team | observeOnly | Winner | Commander outcome | Ticks (duration) | Economy/army @18000 | Economy/army @36000 or match end | L2 hold | L1_HOLD | Failed orders / errors | Sweeper fires/skips | Persistence |
|---|---|---:|---|---:|---|---|---|---|---|---|---|---|---|---|
| bench-kingmiddle-t1-observe-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | C (teamId=2) | LOST | 5040 (84.0s game; 14.26s wall) | @18000 tick 4800: credits=1728.9 units=2 (combatish=0) power=0.0 | @36000/end tick 4800: credits=1728.9 units=2 (combatish=0) power=0.0 | 3/11 (27.3%) | 3/11 (27.3%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 6240 (104.0s game; 14.26s wall) | @18000 tick 5760: credits=568.55 units=6 (combatish=3) power=1200.0 | @36000/end tick 5760: credits=568.55 units=6 (combatish=3) power=1200.0 | 2/13 (15.4%) | 4/13 (30.8%) | 0/0 | 6/64 | +30: move=4/46 (8.7%) keep=0/0 (n/a) dead=0 missing=0; +120: move=10/44 (22.7%) keep=0/0 (n/a) dead=0 missing=2 |
| bench-kingmiddle-t2-observe-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | B (teamId=1) | LOST | 14310 (238.5s game; 14.74s wall) | @18000 tick 13920: credits=317.45 units=1 (combatish=0) power=0.0 | @36000/end tick 13920: credits=317.45 units=1 (combatish=0) power=0.0 | 12/30 (40.0%) | 17/30 (56.7%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 6240 (104.0s game; 15.08s wall) | @18000 tick 5970: credits=5615.7999 units=12 (combatish=8) power=5250.0 | @36000/end tick 5970: credits=5615.7999 units=12 (combatish=8) power=5250.0 | 0/14 (0.0%) | 0/14 (0.0%) | 0/0 | 5/216 | +30: move=33/119 (27.7%) keep=0/0 (n/a) dead=0 missing=0; +120: move=67/119 (56.3%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | C (teamId=2) | LOST | 6200 (103.3s game; 15.43s wall) | @18000 tick 5760: credits=3077.85 units=1 (combatish=0) power=0.0 | @36000/end tick 5760: credits=3077.85 units=1 (combatish=0) power=0.0 | 3/13 (23.1%) | 5/13 (38.5%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 4800 (80.0s game; 14.39s wall) | @18000 tick 4320: credits=1529.1 units=5 (combatish=1) power=700.0 | @36000/end tick 4320: credits=1529.1 units=5 (combatish=1) power=700.0 | 0/10 (0.0%) | 1/10 (10.0%) | 0/0 | 4/130 | +30: move=6/44 (13.6%) keep=0/0 (n/a) dead=0 missing=0; +120: move=9/40 (22.5%) keep=0/0 (n/a) dead=0 missing=4 |
| bench-kingmiddle-t2-observe-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 17.54s wall) | @18000 tick 17760: credits=8822.9494 units=29 (combatish=21) power=13000.0 | @36000/end tick 36000: credits=896.5488 units=52 (combatish=31) power=23600.0 | 0/80 (0.0%) | 13/80 (16.2%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 6240 (104.0s game; 14.47s wall) | @18000 tick 5760: credits=7873.7498 units=10 (combatish=6) power=3850.0 | @36000/end tick 5760: credits=7873.7498 units=10 (combatish=6) power=3850.0 | 0/13 (0.0%) | 0/13 (0.0%) | 0/0 | 6/78 | +30: move=25/75 (33.3%) keep=0/0 (n/a) dead=0 missing=0; +120: move=35/73 (47.9%) keep=0/0 (n/a) dead=0 missing=2 |
| bench-kingmiddle-t1-observe-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 15.49s wall) | @18000 tick 17760: credits=3476.6505 units=25 (combatish=15) power=7900.0 | @36000/end tick 36000: credits=8818.6511 units=18 (combatish=10) power=15450.0 | 1/80 (1.2%) | 23/80 (28.8%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 3840 (64.0s game; 13.85s wall) | @18000 tick 3360: credits=2280.0499 units=7 (combatish=4) power=2450.0 | @36000/end tick 3360: credits=2280.0499 units=7 (combatish=4) power=2450.0 | 0/8 (0.0%) | 0/8 (0.0%) | 0/0 | 2/115 | +30: move=0/38 (0.0%) keep=0/0 (n/a) dead=0 missing=0; +120: move=8/38 (21.1%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | C (teamId=2) | WON | 11040 (184.0s game; 13.25s wall) | @18000 tick 10560: credits=361.0999 units=8 (combatish=3) power=1600.0 | @36000/end tick 10560: credits=361.0999 units=8 (combatish=3) power=1600.0 | 0/24 (0.0%) | 11/24 (45.8%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 6240 (104.0s game; 13.85s wall) | @18000 tick 5760: credits=1744.2999 units=9 (combatish=4) power=2100.0 | @36000/end tick 5760: credits=1744.2999 units=9 (combatish=4) power=2100.0 | 0/13 (0.0%) | 0/13 (0.0%) | 0/0 | 7/85 | +30: move=6/80 (7.5%) keep=0/0 (n/a) dead=0 missing=2; +120: move=24/80 (30.0%) keep=0/0 (n/a) dead=0 missing=2 |
| bench-kingmiddle-t1-observe-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 16.77s wall) | @18000 tick 17760: credits=5038.2506 units=25 (combatish=11) power=7900.0 | @36000/end tick 36000: credits=5692.652 units=125 (combatish=68) power=60400.0 | 0/78 (0.0%) | 10/78 (12.8%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 4800 (80.0s game; 13.94s wall) | @18000 tick 4320: credits=1256.9499 units=7 (combatish=2) power=1400.0 | @36000/end tick 4320: credits=1256.9499 units=7 (combatish=2) power=1400.0 | 0/11 (0.0%) | 1/11 (9.1%) | 0/0 | 5/59 | +30: move=6/48 (12.5%) keep=0/0 (n/a) dead=0 missing=0; +120: move=16/48 (33.3%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 17.36s wall) | @18000 tick 17760: credits=20048.5495 units=26 (combatish=16) power=10850.0 | @36000/end tick 36000: credits=14442.6496 units=101 (combatish=57) power=38300.0 | 0/77 (0.0%) | 1/77 (1.3%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 7200 (120.0s game; 14.29s wall) | @18000 tick 6720: credits=4472.1497 units=16 (combatish=7) power=4550.0 | @36000/end tick 6720: credits=4472.1497 units=16 (combatish=7) power=4550.0 | 0/15 (0.0%) | 0/15 (0.0%) | 0/0 | 8/81 | +30: move=29/93 (31.2%) keep=0/0 (n/a) dead=0 missing=0; +120: move=53/93 (57.0%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | C (teamId=2) | LOST | 5530 (92.2s game; 13.57s wall) | @18000 tick 5280: credits=5640.5 units=2 (combatish=1) power=450.0 | @36000/end tick 5280: credits=5640.5 units=2 (combatish=1) power=450.0 | 1/12 (8.3%) | 3/12 (25.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | C (teamId=2) | LOST | 8020 (133.7s game; 13.72s wall) | @18000 tick 7680: credits=2232.95 units=4 (combatish=2) power=1600.0 | @36000/end tick 7680: credits=2232.95 units=4 (combatish=2) power=1600.0 | 5/17 (29.4%) | 8/17 (47.1%) | 0/0 | 6/77 | +30: move=10/43 (23.3%) keep=0/0 (n/a) dead=0 missing=0; +120: move=12/40 (30.0%) keep=0/0 (n/a) dead=0 missing=3 |
| bench-kingmiddle-t2-observe-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | B (teamId=1) | LOST | 35150 (585.8s game; 17.68s wall) | @18000 tick 17760: credits=714.8 units=11 (combatish=5) power=2450.0 | @36000/end tick 35040: credits=120.8004 units=1 (combatish=0) power=0.0 | 14/79 (17.7%) | 20/79 (25.3%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 5280 (88.0s game; 16.51s wall) | @18000 tick 4800: credits=7275.3498 units=9 (combatish=6) power=3850.0 | @36000/end tick 4800: credits=7275.3498 units=9 (combatish=6) power=3850.0 | 0/11 (0.0%) | 0/11 (0.0%) | 0/0 | 6/84 | +30: move=30/78 (38.5%) keep=0/0 (n/a) dead=0 missing=0; +120: move=38/78 (48.7%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | C (teamId=2) | LOST | 4580 (76.3s game; 16.6s wall) | @18000 tick 4320: credits=6361.4499 units=1 (combatish=0) power=0.0 | @36000/end tick 4320: credits=6361.4499 units=1 (combatish=0) power=0.0 | 1/10 (10.0%) | 2/10 (20.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 4320 (72.0s game; 17.72s wall) | @18000 tick 3840: credits=1907.4999 units=6 (combatish=2) power=1400.0 | @36000/end tick 3840: credits=1907.4999 units=6 (combatish=2) power=1400.0 | 0/9 (0.0%) | 1/9 (11.1%) | 0/0 | 4/59 | +30: move=7/38 (18.4%) keep=0/0 (n/a) dead=0 missing=0; +120: move=7/38 (18.4%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | B (teamId=1) | LOST | 9250 (154.2s game; 18.93s wall) | @18000 tick 9120: credits=178.1999 units=2 (combatish=1) power=450.0 | @36000/end tick 9120: credits=178.1999 units=2 (combatish=1) power=450.0 | 0/21 (0.0%) | 2/21 (9.5%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 5280 (88.0s game; 18.02s wall) | @18000 tick 4800: credits=7275.3498 units=9 (combatish=6) power=3850.0 | @36000/end tick 4800: credits=7275.3498 units=9 (combatish=6) power=3850.0 | 0/11 (0.0%) | 0/11 (0.0%) | 0/0 | 4/182 | +30: move=6/72 (8.3%) keep=0/0 (n/a) dead=0 missing=0; +120: move=19/72 (26.4%) keep=0/0 (n/a) dead=0 missing=0 |

## Orientation verification

Engine team letters are 0-based: `teamId=0` = Team A, `teamId=1` = Team B, `teamId=2` = Team C. `commanderTeam` below is derived directly from `team_letter(targetTeam)` and checked against the engine log's `[RWCommander] team N kept on built-in AI` line.

| targetTeam | Map | Commander team | Commander AI name (log) | Had starting units | Mod-controlled teams (log) | Journal team ids | Stock opponent teams | Preferences aiDifficulty | team 1 stock check |
|---:|---|---:|---|---:|---|---|---|---|---|
| 1 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | B (teamId=1) | AI - Impossible | true | [1] | [1] | C | ['3'] | n/a (targetTeam != 2) |
| 2 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | C (teamId=2) | AI - Impossible | true | [2] | [2] | B | ['3'] | PASS |

- Runtime log evidence for `targetTeam=1` (first run `bench-kingmiddle-t1-observe-s20261228`):
  - `2026-12-29 03:07:09.806 [main] INFO  JVM_MOD:RW Commander Decision Classifier - [RWCommander] team 1 kept on built-in AI (GAME_AI) with commander layer: AiPlayerState(teamId=1, name=AI - Impossible, enabled=true, mode=GAME_AI, agentId=rw-commander-classifier, controlledByGameAi=true, defeated=false, unitCount=1002, credits=4000.0, energy=0.0)`
- Runtime log evidence for `targetTeam=2` (first run `bench-kingmiddle-t2-observe-s20261228`):
  - `2026-12-29 03:07:38.802 [main] INFO  JVM_MOD:RW Commander Decision Classifier - [RWCommander] team 2 kept on built-in AI (GAME_AI) with commander layer: AiPlayerState(teamId=2, name=AI - Impossible, enabled=true, mode=GAME_AI, agentId=rw-commander-classifier, controlledByGameAi=true, defeated=false, unitCount=1002, credits=4000.0, energy=0.0)`

`TargetTeam2ScopeProbe` evidence:
- `PASS targetTeam=2 loads from commander.properties`
- `PASS default commandedTeams is blank`
- `PASS commandedTeamList is [2] -> multi-team controller inactive (single team)`
- `PASS team 2 is the only controlled team; team 1 is not listed`
- `RESULT: 4/4 checks passed`

## Summary: win rate by arm

| Arm | Valid matches | WON | LOST | UNKNOWN | Win rate (W/(W+L)) | Win share (W/valid) | N/A (no starting units) |
|---|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 1 | 7 | 4 | 1/8 (12.5%) | 1/12 (8.3%) | 0 |
| observeOnly=false | 12 | 11 | 1 | 0 | 11/12 (91.7%) | 11/12 (91.7%) | 0 |

`Win rate` excludes UNKNOWN from the denominator; `Win share` counts UNKNOWN as not a win. UNKNOWN is never counted as a win.

## Summary: win rate by map and orientation

| Map | targetTeam | Commander team | Stock opponent team(s) | Seeds | Observe W/L/U | Active W/L/U | Observe win rate | Active win rate |
|---|---:|---|---|---|---|---|---|---|
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | C | 20261228, 20261229, 20261230, 20261231, 20261232, 20261233 | 0/4/2 | 5/1/0 | 0/4 | 5/6 |
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | B | 20261228, 20261229, 20261230, 20261231, 20261232, 20261233 | 1/3/2 | 6/0/0 | 1/4 | 6/6 |

## Aggregate by orientation

| targetTeam | Commander team | Observe W/L/U | Observe win rate | Observe win share | Active W/L/U | Active win rate | Active win share |
|---:|---|---:|---|---:|---|---:|---:|
| 1 | B (teamId=1) | 0/4/2 | 0/4 | 0/6 | 5/1/0 | 5/6 | 5/6 |
| 2 | C (teamId=2) | 1/3/2 | 1/4 | 1/6 | 6/0/0 | 6/6 | 6/6 |

## Aggregate metrics by arm (valid matches only)

| Arm | Valid | Avg game ticks | Avg game duration | @18000 snapshots (n) | Avg @18000 credits | Avg @18000 units | Avg @18000 combat units | Avg @18000 power | L2 hold (pooled) | L2 hold (mean %) | L1_HOLD (pooled) | L1_HOLD (mean %) | Sweeper fires | Lease skips | Lease skip share | Fires per 1000 ticks | Failed orders/errors |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 19591.7 | 326.5s | 5 | 7620.2 | 23.2 | 13.6 | 8420.0 | 6.8% | 10.6% | 21.4% | 25.6% | 0 | 0 | n/a | 0.00 | 0/0 |
| observeOnly=false | 12 | 5708.3 | 95.1s | 0 | n/a | n/a | n/a | n/a | 4.8% | 3.7% | 10.3% | 9.0% | 63 | 1230 | 95.1% | 0.92 | 0/0 |

`@18000` aggregates include only matches whose last decision at/before tick 18000 was at tick >= 17000; earlier-ending matches use their final snapshot in the per-match table.

## Distinguishability

- Win-rate difference (active - observe): +79.2 percentage points (11/12 vs 1/8); descriptive only, engine global seed is uncontrolled.
- Win-share difference with UNKNOWN treated as not-win (active - observe): +83.3 percentage points (11/12 vs 1/12); descriptive only, engine global seed is uncontrolled.
- Arm win/loss counts differ: observeOnly=true 1W/7L (4 unknown), observeOnly=false 11W/1L (0 unknown). Descriptive only; engine global seed is uncontrolled.
- Mixed outcomes across valid matches: commander team 12W/8L.
- Sample size: 24 matches total; at most 6 mod seed(s) per map/orientation; each match has a different uncontrolled RWX global seed, so arm differences are descriptive only.

## L1_HOLD and sweeper cadence

| Arm | Valid matches | Decisions | L1_HOLD total | Mean L1_HOLD % | Sweeper fires | Sweeper lease skips | Skip share | Fires per 1000 ticks |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 515 | 110 | 25.6% | 0 | 0 | n/a | 0.00 |
| observeOnly=false | 12 | 145 | 15 | 9.0% | 63 | 1230 | 95.1% | 0.92 |

| Map | targetTeam | Observer L1_HOLD | Active L1_HOLD | Observer sweeper fires/skips | Active sweeper fires/skips |
|---|---:|---|---|---|---|
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | 3/11 (27.27%); 5/13 (38.46%); 23/80 (28.75%); 10/78 (12.82%); 3/12 (25.0%); 2/10 (20.0%) | 4/13 (30.77%); 1/10 (10.0%); 0/8 (0.0%); 1/11 (9.09%); 8/17 (47.06%); 1/9 (11.11%) | 0/0; 0/0; 0/0; 0/0; 0/0; 0/0 | 6/64; 4/130; 2/115; 5/59; 6/77; 4/59 |
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | 17/30 (56.67%); 13/80 (16.25%); 11/24 (45.83%); 1/77 (1.3%); 20/79 (25.32%); 2/21 (9.52%) | 0/14 (0.0%); 0/13 (0.0%); 0/13 (0.0%); 0/15 (0.0%); 0/11 (0.0%); 0/11 (0.0%) | 0/0; 0/0; 0/0; 0/0; 0/0; 0/0 | 5/216; 6/78; 7/85; 8/81; 6/84; 4/182 |

## Persistence by option (proxy, active arm only)

The API exposes only unit position and `currentTargetId`; these are proxies, not full command state.

| Run | Option | +30 evaluated: moveCloser / atTarget / nonPositional / dead / missing / retainingTargetId | +120 evaluated: moveCloser / atTarget / nonPositional / dead / missing / retainingTargetId |
|---|---|---|---|
| bench-kingmiddle-t1-active-s20261228 | CTRL_IDLE_ENGAGE | evaluated=8; move=0/8 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=8; move=0/8 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | L1_DEFEND | evaluated=19; move=2/19 (10.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=19; move=5/18 (27.8%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | defend | evaluated=19; move=2/19 (10.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=19; move=5/18 (27.8%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | produce | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | CTRL_IDLE_ENGAGE | evaluated=7; move=3/7 (42.9%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=7; move=3/7 (42.9%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | L1_DEFEND | evaluated=56; move=15/56 (26.8%); atTarget=3; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=56; move=32/56 (57.1%); atTarget=3; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | defend | evaluated=56; move=15/56 (26.8%); atTarget=3; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=56; move=32/56 (57.1%); atTarget=3; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | CTRL_IDLE_ENGAGE | evaluated=4; move=0/4 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=1/4 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | L1_DEFEND | evaluated=20; move=3/20 (15.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=20; move=4/18 (22.2%); atTarget=0; nonPositional=0; dead=0; missing=2; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | defend | evaluated=20; move=3/20 (15.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=20; move=4/18 (22.2%); atTarget=0; nonPositional=0; dead=0; missing=2; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | expand | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | CTRL_IDLE_ENGAGE | evaluated=6; move=2/6 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=6; move=4/6 (66.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | L1_DEFEND | evaluated=26; move=5/26 (19.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=26; move=7/25 (28.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | L1_ENGAGE | evaluated=17; move=13/17 (76.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=17/17 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | defend | evaluated=26; move=5/26 (19.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=26; move=7/25 (28.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | produce | evaluated=3; move=0/0 (n/a); atTarget=0; nonPositional=3; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=0/0 (n/a); atTarget=0; nonPositional=3; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | CTRL_IDLE_ENGAGE | evaluated=2; move=0/2 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/2 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | L1_DEFEND | evaluated=18; move=0/18 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=4/18 (22.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | defend | evaluated=18; move=0/18 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=4/18 (22.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | CTRL_IDLE_ENGAGE | evaluated=8; move=0/8 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=8; move=2/8 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | L1_DEFEND | evaluated=37; move=3/36 (8.3%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=37; move=11/36 (30.6%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | defend | evaluated=37; move=3/36 (8.3%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=37; move=11/36 (30.6%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | CTRL_IDLE_ENGAGE | evaluated=6; move=2/6 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=6; move=2/6 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | L1_DEFEND | evaluated=21; move=2/21 (9.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=21; move=7/21 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | defend | evaluated=21; move=2/21 (9.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=21; move=7/21 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | produce | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | CTRL_IDLE_ENGAGE | evaluated=9; move=3/9 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=9; move=5/9 (55.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | L1_DEFEND | evaluated=29; move=5/29 (17.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=29; move=13/29 (44.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | L1_ENGAGE | evaluated=26; move=16/26 (61.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=26; move=22/26 (84.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | defend | evaluated=29; move=5/29 (17.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=29; move=13/29 (44.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | produce | evaluated=5; move=0/0 (n/a); atTarget=0; nonPositional=5; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=0/0 (n/a); atTarget=0; nonPositional=5; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | CTRL_IDLE_ENGAGE | evaluated=7; move=2/7 (28.6%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=7; move=2/6 (33.3%); atTarget=1; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | L1_DEFEND | evaluated=18; move=4/18 (22.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=5/17 (29.4%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | defend | evaluated=18; move=4/18 (22.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=5/17 (29.4%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | expand | evaluated=3; move=0/0 (n/a); atTarget=0; nonPositional=3; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=0/0 (n/a); atTarget=0; nonPositional=3; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | CTRL_IDLE_ENGAGE | evaluated=8; move=4/8 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=8; move=6/8 (75.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | L1_DEFEND | evaluated=35; move=13/35 (37.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=35; move=16/35 (45.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | defend | evaluated=35; move=13/35 (37.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=35; move=16/35 (45.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | CTRL_IDLE_ENGAGE | evaluated=4; move=1/4 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=1/4 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | L1_DEFEND | evaluated=17; move=3/17 (17.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=3/17 (17.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | defend | evaluated=17; move=3/17 (17.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=3/17 (17.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | produce | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | CTRL_IDLE_ENGAGE | evaluated=4; move=0/4 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=1/4 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | L1_DEFEND | evaluated=34; move=3/34 (8.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=34; move=9/34 (26.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | defend | evaluated=34; move=3/34 (8.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=34; move=9/34 (26.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |

## Exact run count

- Total benchmark matches in this report: **24**.
- Per-case mod seeds: [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=1: 20261228, 20261229, 20261230, 20261231, 20261232, 20261233; [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=2: 20261228, 20261229, 20261230, 20261231, 20261232, 20261233.
- Cases included: [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=1; [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=2.

