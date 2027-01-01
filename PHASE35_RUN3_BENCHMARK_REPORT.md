# RW Commander A/B Benchmark Report

- Date: 2026-12-29T09:33:28
- Repo: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier`
- AI difficulty: `aiDifficulty=3` (Impossible)
- Tick limit: `36000`; tick interval: `480`
- Mod seeds: `20261228, 20261229, 20261230, 20261231, 20261232, 20261233`
- Maps included: `[p3]King of the Middle_spectator_1v1 (2AI).tmx`
- Scope: spectator map only; all `[p2]` runs are excluded as evidence (Team A is the engine `Player` slot there).
- Matrix: 2 map/orientation case(s) x 2 arms x 6 seed(s) = 24 match(es)
- Orientation note: on this spectator map, starting units exist on team 1 (Team B) and team 2 (Team C); both are `AI - Impossible`.
- Artifact: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier\dist\rw-commander.jar` size `45410813` bytes, SHA-256 `32468cd451b1c230506905f2dbfcac3ff13806474aa42d3267be1dca5a67d4ea`
- Artifact modified: `2026-12-29T09:24:55+08:00`
- Determinism note: only the mod RNG seed is fixed; RWX's own global seed is uncontrolled and differs per match (recorded in the JSON/logs). All results are descriptive, not causal.
- Persistence is a proxy over position/currentTargetId (the API exposes no fuller command state); N/A for observeOnly.

## Per-match table

| Run | Map | targetTeam | Commander team | observeOnly | Winner | Commander outcome | Ticks (duration) | Economy/army @18000 | Economy/army @36000 or match end | L2 hold | L1_HOLD | Failed orders / errors | Sweeper fires/skips | Persistence |
|---|---|---:|---|---:|---|---|---|---|---|---|---|---|---|---|
| bench-kingmiddle-t1-observe-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 18.18s wall) | @18000 tick 17760: credits=2086.7003 units=20 (combatish=9) power=4700.0 | @36000/end tick 36000: credits=997.1019 units=47 (combatish=17) power=10200.0 | 2/82 (2.4%) | 22/82 (26.8%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | none/undetermined | UNKNOWN | 36000 (600.0s game; 16.96s wall) | @18000 tick 17760: credits=650.7003 units=6 (combatish=0) power=0.0 | @36000/end tick 36000: credits=3349.1009 units=7 (combatish=1) power=350.0 | 6/80 (7.5%) | 47/80 (58.8%) | 0/0 | 25/117 | +30: move=74/141 (52.5%) keep=0/0 (n/a) dead=0 missing=3; +120: move=90/135 (66.7%) keep=0/0 (n/a) dead=0 missing=8 |
| bench-kingmiddle-t2-observe-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 18.49s wall) | @18000 tick 17760: credits=15426.5495 units=29 (combatish=22) power=14000.0 | @36000/end tick 36000: credits=7690.1488 units=45 (combatish=31) power=33850.0 | 0/80 (0.0%) | 7/80 (8.8%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | B (teamId=1) | LOST | 7340 (122.3s game; 16.63s wall) | @18000 tick 7200: credits=5894.7999 units=1 (combatish=0) power=0.0 | @36000/end tick 7200: credits=5894.7999 units=1 (combatish=0) power=0.0 | 0/17 (0.0%) | 8/17 (47.1%) | 0/0 | 8/47 | +30: move=4/42 (9.5%) keep=0/0 (n/a) dead=0 missing=0; +120: move=5/38 (13.2%) keep=0/0 (n/a) dead=0 missing=4 |
| bench-kingmiddle-t1-observe-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 16.94s wall) | @18000 tick 17760: credits=5710.6503 units=18 (combatish=8) power=5800.0 | @36000/end tick 36000: credits=628.6516 units=74 (combatish=34) power=29650.0 | 0/78 (0.0%) | 14/78 (17.9%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 4800 (80.0s game; 14.86s wall) | @18000 tick 4320: credits=2412.55 units=5 (combatish=1) power=700.0 | @36000/end tick 4320: credits=2412.55 units=5 (combatish=1) power=700.0 | 0/10 (0.0%) | 2/10 (20.0%) | 0/0 | 4/95 | +30: move=1/36 (2.8%) keep=0/0 (n/a) dead=0 missing=0; +120: move=11/36 (30.6%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | C (teamId=2) | WON | 7200 (120.0s game; 13.5s wall) | @18000 tick 6720: credits=127.7999 units=12 (combatish=6) power=3250.0 | @36000/end tick 6720: credits=127.7999 units=12 (combatish=6) power=3250.0 | 0/15 (0.0%) | 0/15 (0.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 32160 (536.0s game; 15.17s wall) | @18000 tick 17760: credits=7391.2003 units=8 (combatish=2) power=700.0 | @36000/end tick 31680: credits=23498.0006 units=50 (combatish=31) power=21850.0 | 0/67 (0.0%) | 9/67 (13.4%) | 0/0 | 37/307 | +30: move=138/271 (50.9%) keep=0/0 (n/a) dead=0 missing=0; +120: move=163/263 (62.0%) keep=0/0 (n/a) dead=0 missing=8 |
| bench-kingmiddle-t1-observe-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 16.64s wall) | @18000 tick 17760: credits=2539.7502 units=18 (combatish=5) power=3800.0 | @36000/end tick 36000: credits=11191.9522 units=120 (combatish=62) power=39800.0 | 0/81 (0.0%) | 22/81 (27.2%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 4320 (72.0s game; 14.48s wall) | @18000 tick 3840: credits=5803.8999 units=6 (combatish=2) power=1400.0 | @36000/end tick 3840: credits=5803.8999 units=6 (combatish=2) power=1400.0 | 0/9 (0.0%) | 0/9 (0.0%) | 0/0 | 4/59 | +30: move=3/40 (7.5%) keep=0/0 (n/a) dead=0 missing=0; +120: move=9/40 (22.5%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 17.27s wall) | @18000 tick 17760: credits=13194.1494 units=25 (combatish=16) power=10400.0 | @36000/end tick 36000: credits=3352.5493 units=65 (combatish=31) power=26500.0 | 0/80 (0.0%) | 11/80 (13.8%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 7200 (120.0s game; 20.27s wall) | @18000 tick 6720: credits=6672.1497 units=16 (combatish=7) power=4550.0 | @36000/end tick 6720: credits=6672.1497 units=16 (combatish=7) power=4550.0 | 0/15 (0.0%) | 0/15 (0.0%) | 0/0 | 7/75 | +30: move=31/86 (36.0%) keep=0/0 (n/a) dead=0 missing=0; +120: move=54/86 (62.8%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 23.61s wall) | @18000 tick 17760: credits=589.3003 units=18 (combatish=8) power=5200.0 | @36000/end tick 36000: credits=1049.3022 units=63 (combatish=27) power=20050.0 | 0/81 (0.0%) | 16/81 (19.8%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 4320 (72.0s game; 19.59s wall) | @18000 tick 3840: credits=1996.2999 units=6 (combatish=2) power=1400.0 | @36000/end tick 3840: credits=1996.2999 units=6 (combatish=2) power=1400.0 | 0/9 (0.0%) | 0/9 (0.0%) | 0/0 | 4/59 | +30: move=3/40 (7.5%) keep=0/0 (n/a) dead=0 missing=0; +120: move=9/40 (22.5%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 22.86s wall) | @18000 tick 17760: credits=5492.1494 units=39 (combatish=29) power=17150.0 | @36000/end tick 36000: credits=3210.1488 units=57 (combatish=38) power=27150.0 | 0/80 (0.0%) | 4/80 (5.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 6240 (104.0s game; 18.98s wall) | @18000 tick 5760: credits=7673.7498 units=11 (combatish=8) power=5250.0 | @36000/end tick 5760: credits=7673.7498 units=11 (combatish=8) power=5250.0 | 0/13 (0.0%) | 0/13 (0.0%) | 0/0 | 7/78 | +30: move=24/83 (28.9%) keep=0/0 (n/a) dead=0 missing=0; +120: move=37/83 (44.6%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 22.13s wall) | @18000 tick 17760: credits=638.5503 units=21 (combatish=11) power=5700.0 | @36000/end tick 36000: credits=169.7514 units=18 (combatish=9) power=2700.0 | 4/84 (4.8%) | 29/84 (34.5%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 3840 (64.0s game; 18.94s wall) | @18000 tick 3360: credits=1463.4999 units=8 (combatish=4) power=2450.0 | @36000/end tick 3360: credits=1463.4999 units=8 (combatish=4) power=2450.0 | 0/8 (0.0%) | 0/8 (0.0%) | 0/0 | 2/134 | +30: move=9/37 (24.3%) keep=0/0 (n/a) dead=0 missing=2; +120: move=8/36 (22.2%) keep=0/0 (n/a) dead=0 missing=2 |
| bench-kingmiddle-t2-observe-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | B (teamId=1) | LOST | 7480 (124.7s game; 18.73s wall) | @18000 tick 7200: credits=2044.9499 units=2 (combatish=0) power=0.0 | @36000/end tick 7200: credits=2044.9499 units=2 (combatish=0) power=0.0 | 6/16 (37.5%) | 8/16 (50.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 7680 (128.0s game; 18.69s wall) | @18000 tick 7200: credits=6871.3497 units=16 (combatish=7) power=4550.0 | @36000/end tick 7200: credits=6871.3497 units=16 (combatish=7) power=4550.0 | 0/16 (0.0%) | 0/16 (0.0%) | 0/0 | 9/76 | +30: move=34/103 (33.0%) keep=0/0 (n/a) dead=0 missing=0; +120: move=53/103 (51.5%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | C (teamId=2) | LOST | 5430 (90.5s game; 18.32s wall) | @18000 tick 5280: credits=6247.45 units=1 (combatish=0) power=0.0 | @36000/end tick 5280: credits=6247.45 units=1 (combatish=0) power=0.0 | 1/12 (8.3%) | 5/12 (41.7%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 4320 (72.0s game; 19.96s wall) | @18000 tick 3840: credits=2012.9499 units=6 (combatish=2) power=1400.0 | @36000/end tick 3840: credits=2012.9499 units=6 (combatish=2) power=1400.0 | 0/9 (0.0%) | 0/9 (0.0%) | 0/0 | 4/59 | +30: move=3/42 (7.1%) keep=0/0 (n/a) dead=0 missing=0; +120: move=13/42 (31.0%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | B (teamId=1) | LOST | 31550 (525.8s game; 22.07s wall) | @18000 tick 17760: credits=44.3499 units=11 (combatish=7) power=4650.0 | @36000/end tick 31200: credits=44.3499 units=1 (combatish=0) power=0.0 | 13/68 (19.1%) | 13/68 (19.1%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 7680 (128.0s game; 20.67s wall) | @18000 tick 7200: credits=4539.7497 units=17 (combatish=7) power=4550.0 | @36000/end tick 7200: credits=4539.7497 units=17 (combatish=7) power=4550.0 | 0/16 (0.0%) | 0/16 (0.0%) | 0/0 | 7/86 | +30: move=32/100 (32.0%) keep=0/0 (n/a) dead=0 missing=0; +120: move=61/100 (61.0%) keep=0/0 (n/a) dead=0 missing=0 |

## Orientation verification

Engine team letters are 0-based: `teamId=0` = Team A, `teamId=1` = Team B, `teamId=2` = Team C. `commanderTeam` below is derived directly from `team_letter(targetTeam)` and checked against the engine log's `[RWCommander] team N kept on built-in AI` line.

| targetTeam | Map | Commander team | Commander AI name (log) | Had starting units | Mod-controlled teams (log) | Journal team ids | Stock opponent teams | Preferences aiDifficulty | team 1 stock check |
|---:|---|---:|---|---:|---|---|---|---|---|
| 1 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | B (teamId=1) | AI - Impossible | true | [1] | [1] | C | ['3'] | n/a (targetTeam != 2) |
| 2 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | C (teamId=2) | AI - Impossible | true | [2] | [2] | B | ['3'] | PASS |

- Runtime log evidence for `targetTeam=1` (first run `bench-kingmiddle-t1-observe-s20261228`):
  - `2026-12-29 09:26:04.521 [main] INFO  JVM_MOD:RW Commander Decision Classifier - [RWCommander] team 1 kept on built-in AI (GAME_AI) with commander layer: AiPlayerState(teamId=1, name=AI - Impossible, enabled=true, mode=GAME_AI, agentId=rw-commander-classifier, controlledByGameAi=true, defeated=false, unitCount=1002, credits=4000.0, energy=0.0)`
- Runtime log evidence for `targetTeam=2` (first run `bench-kingmiddle-t2-observe-s20261228`):
  - `2026-12-29 09:26:40.434 [main] INFO  JVM_MOD:RW Commander Decision Classifier - [RWCommander] team 2 kept on built-in AI (GAME_AI) with commander layer: AiPlayerState(teamId=2, name=AI - Impossible, enabled=true, mode=GAME_AI, agentId=rw-commander-classifier, controlledByGameAi=true, defeated=false, unitCount=1002, credits=4000.0, energy=0.0)`

`TargetTeam2ScopeProbe` evidence:
- `PASS targetTeam=2 loads from commander.properties`
- `PASS default commandedTeams is blank`
- `PASS commandedTeamList is [2] -> multi-team controller inactive (single team)`
- `PASS team 2 is the only controlled team; team 1 is not listed`
- `RESULT: 4/4 checks passed`

## Summary: win rate by arm

| Arm | Valid matches | WON | LOST | UNKNOWN | Win rate (W/(W+L)) | Win share (W/valid) | N/A (no starting units) |
|---|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 1 | 3 | 8 | 1/4 (25.0%) | 1/12 (8.3%) | 0 |
| observeOnly=false | 12 | 10 | 1 | 1 | 10/11 (90.9%) | 10/12 (83.3%) | 0 |

`Win rate` excludes UNKNOWN from the denominator; `Win share` counts UNKNOWN as not a win. UNKNOWN is never counted as a win.

## Summary: win rate by map and orientation

| Map | targetTeam | Commander team | Stock opponent team(s) | Seeds | Observe W/L/U | Active W/L/U | Observe win rate | Active win rate |
|---|---:|---|---|---|---|---|---|---|
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | C | 20261228, 20261229, 20261230, 20261231, 20261232, 20261233 | 0/1/5 | 5/0/1 | 0/1 | 5/5 |
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | B | 20261228, 20261229, 20261230, 20261231, 20261232, 20261233 | 1/2/3 | 5/1/0 | 1/3 | 5/6 |

## Aggregate by orientation

| targetTeam | Commander team | Observe W/L/U | Observe win rate | Observe win share | Active W/L/U | Active win rate | Active win share |
|---:|---|---:|---|---:|---|---:|---:|
| 1 | B (teamId=1) | 0/1/5 | 0/1 | 0/6 | 5/0/1 | 5/5 | 5/6 |
| 2 | C (teamId=2) | 1/2/3 | 1/3 | 1/6 | 5/1/0 | 5/6 | 5/6 |

## Aggregate metrics by arm (valid matches only)

| Arm | Valid | Avg game ticks | Avg game duration | @18000 snapshots (n) | Avg @18000 credits | Avg @18000 units | Avg @18000 combat units | Avg @18000 power | L2 hold (pooled) | L2 hold (mean %) | L1_HOLD (pooled) | L1_HOLD (mean %) | Sweeper fires | Lease skips | Lease skip share | Fires per 1000 ticks | Failed orders/errors |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 28305.0 | 471.8s | 9 | 5080.2 | 22.1 | 12.8 | 7933.3 | 3.4% | 6.0% | 19.9% | 22.0% | 0 | 0 | n/a | 0.00 | 0/0 |
| observeOnly=false | 12 | 10491.7 | 174.9s | 2 | 4021.0 | 7.0 | 1.0 | 350.0 | 2.2% | 0.6% | 24.5% | 11.6% | 118 | 1192 | 91.0% | 0.94 | 0/0 |

`@18000` aggregates include only matches whose last decision at/before tick 18000 was at tick >= 17000; earlier-ending matches use their final snapshot in the per-match table.

## Distinguishability

- Win-rate difference (active - observe): +65.9 percentage points (10/11 vs 1/4); descriptive only, engine global seed is uncontrolled.
- Win-share difference with UNKNOWN treated as not-win (active - observe): +75.0 percentage points (10/12 vs 1/12); descriptive only, engine global seed is uncontrolled.
- Arm win/loss counts differ: observeOnly=true 1W/3L (8 unknown), observeOnly=false 10W/1L (1 unknown). Descriptive only; engine global seed is uncontrolled.
- Mixed outcomes across valid matches: commander team 11W/4L.
- Sample size: 24 matches total; at most 6 mod seed(s) per map/orientation; each match has a different uncontrolled RWX global seed, so arm differences are descriptive only.

## L1_HOLD and sweeper cadence

| Arm | Valid matches | Decisions | L1_HOLD total | Mean L1_HOLD % | Sweeper fires | Sweeper lease skips | Skip share | Fires per 1000 ticks |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 757 | 151 | 22.0% | 0 | 0 | n/a | 0.00 |
| observeOnly=false | 12 | 269 | 66 | 11.6% | 118 | 1192 | 91.0% | 0.94 |

| Map | targetTeam | Observer L1_HOLD | Active L1_HOLD | Observer sweeper fires/skips | Active sweeper fires/skips |
|---|---:|---|---|---|---|
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | 22/82 (26.83%); 14/78 (17.95%); 22/81 (27.16%); 16/81 (19.75%); 29/84 (34.52%); 5/12 (41.67%) | 47/80 (58.75%); 2/10 (20.0%); 0/9 (0.0%); 0/9 (0.0%); 0/8 (0.0%); 0/9 (0.0%) | 0/0; 0/0; 0/0; 0/0; 0/0; 0/0 | 25/117; 4/95; 4/59; 4/59; 2/134; 4/59 |
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | 7/80 (8.75%); 0/15 (0.0%); 11/80 (13.75%); 4/80 (5.0%); 8/16 (50.0%); 13/68 (19.12%) | 8/17 (47.06%); 9/67 (13.43%); 0/15 (0.0%); 0/13 (0.0%); 0/16 (0.0%); 0/16 (0.0%) | 0/0; 0/0; 0/0; 0/0; 0/0; 0/0 | 8/47; 37/307; 7/75; 7/78; 9/76; 7/86 |

## Persistence by option (proxy, active arm only)

The API exposes only unit position and `currentTargetId`; these are proxies, not full command state.

| Run | Option | +30 evaluated: moveCloser / atTarget / nonPositional / dead / missing / retainingTargetId | +120 evaluated: moveCloser / atTarget / nonPositional / dead / missing / retainingTargetId |
|---|---|---|---|
| bench-kingmiddle-t1-active-s20261228 | CTRL_IDLE_ENGAGE | evaluated=57; move=30/57 (52.6%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=56; move=38/55 (69.1%); atTarget=2; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | L1_DEFEND | evaluated=21; move=6/21 (28.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=21; move=7/20 (35.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | L1_ENGAGE | evaluated=27; move=23/27 (85.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=27; move=25/27 (92.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | L1_REGROUP | evaluated=6; move=2/5 (40.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=6; move=4/4 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=2; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | L1_SCOUT | evaluated=10; move=6/9 (66.7%); atTarget=2; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=10; move=8/8 (100.0%); atTarget=1; nonPositional=0; dead=0; missing=2; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | defend | evaluated=21; move=6/21 (28.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=21; move=7/20 (35.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | expand | evaluated=19; move=0/0 (n/a); atTarget=0; nonPositional=19; dead=0; missing=0; retain=0/0 (n/a) | evaluated=19; move=0/0 (n/a); atTarget=0; nonPositional=19; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | produce | evaluated=41; move=0/0 (n/a); atTarget=0; nonPositional=41; dead=0; missing=0; retain=0/0 (n/a) | evaluated=41; move=0/0 (n/a); atTarget=0; nonPositional=41; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | retreat | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | scout | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | CTRL_IDLE_ENGAGE | evaluated=8; move=0/8 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=8; move=1/8 (12.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | L1_DEFEND | evaluated=16; move=1/16 (6.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=16; move=2/15 (13.3%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | L1_REGROUP | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | defend | evaluated=16; move=1/16 (6.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=16; move=2/15 (13.3%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | expand | evaluated=8; move=0/0 (n/a); atTarget=0; nonPositional=8; dead=0; missing=0; retain=0/0 (n/a) | evaluated=8; move=0/0 (n/a); atTarget=0; nonPositional=8; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | retreat | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | CTRL_IDLE_ENGAGE | evaluated=4; move=1/4 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=1/4 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | L1_DEFEND | evaluated=16; move=0/16 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=16; move=5/16 (31.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | defend | evaluated=16; move=0/16 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=16; move=5/16 (31.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | expand | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | CTRL_IDLE_ENGAGE | evaluated=76; move=33/76 (43.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=76; move=48/76 (63.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | L1_DEFEND | evaluated=48; move=13/48 (27.1%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=48; move=21/47 (44.7%); atTarget=1; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | L1_ENGAGE | evaluated=38; move=30/38 (78.9%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=38; move=31/38 (81.6%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | L1_SCOUT | evaluated=32; move=26/32 (81.3%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=32; move=20/26 (76.9%); atTarget=2; nonPositional=0; dead=0; missing=6; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | attack | evaluated=28; move=22/28 (78.6%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=28; move=21/28 (75.0%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | defend | evaluated=48; move=13/48 (27.1%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=48; move=21/47 (44.7%); atTarget=1; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | expand | evaluated=10; move=0/0 (n/a); atTarget=0; nonPositional=10; dead=0; missing=0; retain=0/0 (n/a) | evaluated=10; move=0/0 (n/a); atTarget=0; nonPositional=10; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | produce | evaluated=33; move=0/0 (n/a); atTarget=0; nonPositional=33; dead=0; missing=0; retain=0/0 (n/a) | evaluated=33; move=0/0 (n/a); atTarget=0; nonPositional=33; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | scout | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | CTRL_IDLE_ENGAGE | evaluated=5; move=2/5 (40.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=2/5 (40.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | L1_DEFEND | evaluated=17; move=0/17 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=3/17 (17.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | L1_SCOUT | evaluated=1; move=1/1 (100.0%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | defend | evaluated=17; move=0/17 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=3/17 (17.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | produce | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | CTRL_IDLE_ENGAGE | evaluated=10; move=3/10 (30.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=10; move=5/10 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | L1_DEFEND | evaluated=29; move=7/29 (24.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=29; move=16/29 (55.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | L1_ENGAGE | evaluated=16; move=14/16 (87.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=16; move=15/16 (93.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | L1_REGROUP | evaluated=2; move=0/2 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=2/2 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | defend | evaluated=29; move=7/29 (24.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=29; move=16/29 (55.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | produce | evaluated=5; move=0/0 (n/a); atTarget=0; nonPositional=5; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=0/0 (n/a); atTarget=0; nonPositional=5; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | CTRL_IDLE_ENGAGE | evaluated=5; move=2/5 (40.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=2/5 (40.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | L1_DEFEND | evaluated=17; move=0/17 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=3/17 (17.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | L1_REGROUP | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | defend | evaluated=17; move=0/17 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=3/17 (17.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | produce | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | CTRL_IDLE_ENGAGE | evaluated=11; move=3/11 (27.3%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=11; move=3/11 (27.3%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | L1_DEFEND | evaluated=35; move=10/35 (28.6%); atTarget=4; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=35; move=16/35 (45.7%); atTarget=4; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | L1_REGROUP | evaluated=2; move=1/2 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=2/2 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | defend | evaluated=35; move=10/35 (28.6%); atTarget=4; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=35; move=16/35 (45.7%); atTarget=4; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | produce | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | CTRL_IDLE_ENGAGE | evaluated=3; move=1/3 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/2 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | L1_DEFEND | evaluated=18; move=4/17 (23.5%); atTarget=1; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=18; move=4/17 (23.5%); atTarget=1; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | defend | evaluated=18; move=4/17 (23.5%); atTarget=1; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=18; move=4/17 (23.5%); atTarget=1; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | CTRL_IDLE_ENGAGE | evaluated=10; move=2/10 (20.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=10; move=5/10 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | L1_DEFEND | evaluated=33; move=8/33 (24.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=33; move=13/33 (39.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | L1_ENGAGE | evaluated=26; move=16/26 (61.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=26; move=21/26 (80.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | L1_REGROUP | evaluated=1; move=0/1 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | defend | evaluated=33; move=8/33 (24.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=33; move=13/33 (39.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | produce | evaluated=5; move=0/0 (n/a); atTarget=0; nonPositional=5; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=0/0 (n/a); atTarget=0; nonPositional=5; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | CTRL_IDLE_ENGAGE | evaluated=4; move=1/4 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=1/4 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | L1_DEFEND | evaluated=19; move=1/19 (5.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=19; move=6/19 (31.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | defend | evaluated=19; move=1/19 (5.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=19; move=6/19 (31.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | CTRL_IDLE_ENGAGE | evaluated=8; move=1/8 (12.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=8; move=3/8 (37.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | L1_DEFEND | evaluated=29; move=9/29 (31.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=29; move=13/29 (44.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | L1_ENGAGE | evaluated=33; move=13/33 (39.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=33; move=31/33 (93.9%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | L1_REGROUP | evaluated=1; move=0/1 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | defend | evaluated=29; move=9/29 (31.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=29; move=13/29 (44.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | produce | evaluated=6; move=0/0 (n/a); atTarget=0; nonPositional=6; dead=0; missing=0; retain=0/0 (n/a) | evaluated=6; move=0/0 (n/a); atTarget=0; nonPositional=6; dead=0; missing=0; retain=0/0 (n/a) |

## Exact run count

- Total benchmark matches in this report: **24**.
- Per-case mod seeds: [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=1: 20261228, 20261229, 20261230, 20261231, 20261232, 20261233; [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=2: 20261228, 20261229, 20261230, 20261231, 20261232, 20261233.
- Cases included: [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=1; [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=2.

