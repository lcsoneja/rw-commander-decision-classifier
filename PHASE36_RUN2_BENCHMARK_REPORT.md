# RW Commander A/B Benchmark Report

- Date: 2026-12-29T15:25:09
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
| bench-kingmiddle-t1-observe-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 17.15s wall) | @18000 tick 17760: credits=2862.2503 units=20 (combatish=9) power=6900.0 | @36000/end tick 36000: credits=4063.1513 units=90 (combatish=45) power=35700.0 | 0/79 (0.0%) | 13/79 (16.5%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | C (teamId=2) | LOST | 6190 (103.2s game; 14.36s wall) | @18000 tick 5760: credits=2610.95 units=2 (combatish=0) power=0.0 | @36000/end tick 5760: credits=2610.95 units=2 (combatish=0) power=0.0 | 0/13 (0.0%) | 5/13 (38.5%) | 0/0 | 4/59 | +30: move=4/39 (10.3%) keep=0/0 (n/a) dead=0 missing=0; +120: move=5/37 (13.5%) keep=0/0 (n/a) dead=0 missing=2 |
| bench-kingmiddle-t2-observe-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 17.83s wall) | @18000 tick 17760: credits=1072.3502 units=28 (combatish=11) power=7100.0 | @36000/end tick 36000: credits=1452.7517 units=49 (combatish=17) power=11000.0 | 0/100 (0.0%) | 6/100 (6.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | none/undetermined | UNKNOWN | 36000 (600.0s game; 17.04s wall) | @18000 tick 17760: credits=1544.85 units=19 (combatish=10) power=3600.0 | @36000/end tick 36000: credits=2330.2521 units=88 (combatish=42) power=27600.0 | 0/81 (0.0%) | 14/81 (17.3%) | 0/0 | 50/215 | +30: move=357/577 (61.9%) keep=0/0 (n/a) dead=0 missing=0; +120: move=459/571 (80.4%) keep=0/0 (n/a) dead=0 missing=6 |
| bench-kingmiddle-t1-observe-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 17.87s wall) | @18000 tick 17760: credits=3307.8503 units=26 (combatish=15) power=9350.0 | @36000/end tick 36000: credits=3979.451 units=73 (combatish=45) power=36300.0 | 0/87 (0.0%) | 15/87 (17.2%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 3360 (56.0s game; 14.36s wall) | @18000 tick 2880: credits=5262.5499 units=8 (combatish=4) power=2450.0 | @36000/end tick 2880: credits=5262.5499 units=8 (combatish=4) power=2450.0 | 0/7 (0.0%) | 0/7 (0.0%) | 0/0 | 2/112 | +30: move=3/30 (10.0%) keep=0/0 (n/a) dead=0 missing=0; +120: move=3/30 (10.0%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | B (teamId=1) | LOST | 9910 (165.2s game; 15.0s wall) | @18000 tick 9600: credits=11.3999 units=2 (combatish=1) power=350.0 | @36000/end tick 9600: credits=11.3999 units=2 (combatish=1) power=350.0 | 2/22 (9.1%) | 3/22 (13.6%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 6720 (112.0s game; 14.6s wall) | @18000 tick 6240: credits=3244.3499 units=11 (combatish=6) power=3350.0 | @36000/end tick 6240: credits=3244.3499 units=11 (combatish=6) power=3350.0 | 0/14 (0.0%) | 0/14 (0.0%) | 0/0 | 7/89 | +30: move=37/100 (37.0%) keep=0/0 (n/a) dead=0 missing=0; +120: move=47/100 (47.0%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 17.61s wall) | @18000 tick 17760: credits=6212.5003 units=23 (combatish=9) power=4750.0 | @36000/end tick 36000: credits=2731.7012 units=97 (combatish=49) power=39550.0 | 0/82 (0.0%) | 42/82 (51.2%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 4320 (72.0s game; 14.41s wall) | @18000 tick 3840: credits=5907.4999 units=6 (combatish=2) power=1400.0 | @36000/end tick 3840: credits=5907.4999 units=6 (combatish=2) power=1400.0 | 0/9 (0.0%) | 1/9 (11.1%) | 0/0 | 4/59 | +30: move=2/39 (5.1%) keep=0/0 (n/a) dead=0 missing=0; +120: move=8/39 (20.5%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | C (teamId=2) | WON | 5280 (88.0s game; 14.27s wall) | @18000 tick 4800: credits=7275.3498 units=9 (combatish=6) power=3850.0 | @36000/end tick 4800: credits=7275.3498 units=9 (combatish=6) power=3850.0 | 0/11 (0.0%) | 0/11 (0.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | B (teamId=1) | LOST | 5770 (96.2s game; 15.21s wall) | @18000 tick 5760: credits=5911.4499 units=2 (combatish=1) power=700.0 | @36000/end tick 5760: credits=5911.4499 units=2 (combatish=1) power=700.0 | 0/14 (0.0%) | 2/14 (14.3%) | 0/0 | 6/149 | +30: move=7/50 (14.0%) keep=0/0 (n/a) dead=0 missing=1; +120: move=21/50 (42.0%) keep=0/0 (n/a) dead=0 missing=1 |
| bench-kingmiddle-t1-observe-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | C (teamId=2) | LOST | 5310 (88.5s game; 15.15s wall) | @18000 tick 5280: credits=2472.9 units=1 (combatish=0) power=0.0 | @36000/end tick 5280: credits=2472.9 units=1 (combatish=0) power=0.0 | 1/12 (8.3%) | 4/12 (33.3%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | C (teamId=2) | LOST | 6610 (110.2s game; 14.98s wall) | @18000 tick 6240: credits=4728.3999 units=1 (combatish=0) power=0.0 | @36000/end tick 6240: credits=4728.3999 units=1 (combatish=0) power=0.0 | 3/14 (21.4%) | 6/14 (42.9%) | 0/0 | 3/106 | +30: move=1/33 (3.0%) keep=0/0 (n/a) dead=0 missing=0; +120: move=1/31 (3.2%) keep=0/0 (n/a) dead=0 missing=2 |
| bench-kingmiddle-t2-observe-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | B (teamId=1) | LOST | 6300 (105.0s game; 15.79s wall) | @18000 tick 6240: credits=3244.9499 units=1 (combatish=0) power=0.0 | @36000/end tick 6240: credits=3244.9499 units=1 (combatish=0) power=0.0 | 0/15 (0.0%) | 6/15 (40.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | B (teamId=1) | LOST | 3940 (65.7s game; 15.31s wall) | @18000 tick 3840: credits=6011.5499 units=2 (combatish=0) power=0.0 | @36000/end tick 3840: credits=6011.5499 units=2 (combatish=0) power=0.0 | 0/10 (0.0%) | 1/10 (10.0%) | 0/0 | 4/41 | +30: move=5/32 (15.6%) keep=0/0 (n/a) dead=0 missing=0; +120: move=5/32 (15.6%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | C (teamId=2) | LOST | 6230 (103.8s game; 15.66s wall) | @18000 tick 5760: credits=2239.05 units=1 (combatish=0) power=0.0 | @36000/end tick 5760: credits=2239.05 units=1 (combatish=0) power=0.0 | 4/13 (30.8%) | 4/13 (30.8%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 3840 (64.0s game; 14.21s wall) | @18000 tick 3360: credits=5716.9499 units=8 (combatish=4) power=2450.0 | @36000/end tick 3360: credits=5716.9499 units=8 (combatish=4) power=2450.0 | 0/8 (0.0%) | 0/8 (0.0%) | 0/0 | 2/120 | +30: move=7/38 (18.4%) keep=0/0 (n/a) dead=0 missing=0; +120: move=11/38 (28.9%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 17.14s wall) | @18000 tick 17760: credits=11706.1494 units=26 (combatish=19) power=11900.0 | @36000/end tick 36000: credits=3353.1491 units=68 (combatish=39) power=36900.0 | 0/79 (0.0%) | 8/79 (10.1%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 7680 (128.0s game; 14.76s wall) | @18000 tick 7200: credits=5089.7497 units=17 (combatish=7) power=4550.0 | @36000/end tick 7200: credits=5089.7497 units=17 (combatish=7) power=4550.0 | 0/16 (0.0%) | 0/16 (0.0%) | 0/0 | 9/71 | +30: move=38/104 (36.5%) keep=0/0 (n/a) dead=0 missing=0; +120: move=53/104 (51.0%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 17.16s wall) | @18000 tick 17760: credits=2933.8505 units=24 (combatish=13) power=7550.0 | @36000/end tick 36000: credits=4384.8527 units=91 (combatish=41) power=29800.0 | 0/80 (0.0%) | 25/80 (31.2%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 4800 (80.0s game; 14.88s wall) | @18000 tick 4320: credits=2195.75 units=6 (combatish=2) power=1050.0 | @36000/end tick 4320: credits=2195.75 units=6 (combatish=2) power=1050.0 | 0/10 (0.0%) | 0/10 (0.0%) | 0/0 | 4/142 | +30: move=5/42 (11.9%) keep=0/0 (n/a) dead=0 missing=0; +120: move=13/40 (32.5%) keep=0/0 (n/a) dead=0 missing=2 |
| bench-kingmiddle-t2-observe-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | C (teamId=2) | WON | 6240 (104.0s game; 14.65s wall) | @18000 tick 5760: credits=3477.5499 units=8 (combatish=4) power=2450.0 | @36000/end tick 5760: credits=3477.5499 units=8 (combatish=4) power=2450.0 | 0/14 (0.0%) | 0/14 (0.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | B (teamId=1) | LOST | 9880 (164.7s game; 14.57s wall) | @18000 tick 9600: credits=4828.1999 units=1 (combatish=0) power=0.0 | @36000/end tick 9600: credits=4828.1999 units=1 (combatish=0) power=0.0 | 0/22 (0.0%) | 10/22 (45.5%) | 0/0 | 8/91 | +30: move=11/58 (19.0%) keep=0/0 (n/a) dead=0 missing=0; +120: move=20/58 (34.5%) keep=0/0 (n/a) dead=0 missing=0 |

## Orientation verification

Engine team letters are 0-based: `teamId=0` = Team A, `teamId=1` = Team B, `teamId=2` = Team C. `commanderTeam` below is derived directly from `team_letter(targetTeam)` and checked against the engine log's `[RWCommander] team N kept on built-in AI` line.

| targetTeam | Map | Commander team | Commander AI name (log) | Had starting units | Mod-controlled teams (log) | Journal team ids | Stock opponent teams | Preferences aiDifficulty | team 1 stock check |
|---:|---|---:|---|---:|---|---|---|---|---|
| 1 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | B (teamId=1) | AI - Impossible | true | [1] | [1] | C | ['3'] | n/a (targetTeam != 2) |
| 2 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | C (teamId=2) | AI - Impossible | true | [2] | [2] | B | ['3'] | PASS |

- Runtime log evidence for `targetTeam=1` (first run `bench-kingmiddle-t1-observe-s20261228`):
  - `2026-12-29 15:18:55.373 [main] INFO  JVM_MOD:RW Commander Decision Classifier - [RWCommander] team 1 kept on built-in AI (GAME_AI) with commander layer: AiPlayerState(teamId=1, name=AI - Impossible, enabled=true, mode=GAME_AI, agentId=rw-commander-classifier, controlledByGameAi=true, defeated=false, unitCount=1002, credits=4000.0, energy=0.0)`
- Runtime log evidence for `targetTeam=2` (first run `bench-kingmiddle-t2-observe-s20261228`):
  - `2026-12-29 15:19:27.102 [main] INFO  JVM_MOD:RW Commander Decision Classifier - [RWCommander] team 2 kept on built-in AI (GAME_AI) with commander layer: AiPlayerState(teamId=2, name=AI - Impossible, enabled=true, mode=GAME_AI, agentId=rw-commander-classifier, controlledByGameAi=true, defeated=false, unitCount=1002, credits=4000.0, energy=0.0)`

`TargetTeam2ScopeProbe` evidence:
- `PASS targetTeam=2 loads from commander.properties`
- `PASS default commandedTeams is blank`
- `PASS commandedTeamList is [2] -> multi-team controller inactive (single team)`
- `PASS team 2 is the only controlled team; team 1 is not listed`
- `RESULT: 4/4 checks passed`

## Summary: win rate by arm

| Arm | Valid matches | WON | LOST | UNKNOWN | Win rate (W/(W+L)) | Win share (W/valid) | N/A (no starting units) |
|---|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 2 | 4 | 6 | 2/6 (33.3%) | 2/12 (16.7%) | 0 |
| observeOnly=false | 12 | 6 | 5 | 1 | 6/11 (54.5%) | 6/12 (50.0%) | 0 |

`Win rate` excludes UNKNOWN from the denominator; `Win share` counts UNKNOWN as not a win. UNKNOWN is never counted as a win.

## Summary: win rate by map and orientation

| Map | targetTeam | Commander team | Stock opponent team(s) | Seeds | Observe W/L/U | Active W/L/U | Observe win rate | Active win rate |
|---|---:|---|---|---|---|---|---|---|
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | C | 20261228, 20261229, 20261230, 20261231, 20261232, 20261233 | 0/2/4 | 4/2/0 | 0/2 | 4/6 |
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | B | 20261228, 20261229, 20261230, 20261231, 20261232, 20261233 | 2/2/2 | 2/3/1 | 2/4 | 2/5 |

## Aggregate by orientation

| targetTeam | Commander team | Observe W/L/U | Observe win rate | Observe win share | Active W/L/U | Active win rate | Active win share |
|---:|---|---:|---|---:|---|---:|---:|
| 1 | B (teamId=1) | 0/2/4 | 0/2 | 0/6 | 4/2/0 | 4/6 | 4/6 |
| 2 | C (teamId=2) | 2/2/2 | 2/4 | 2/6 | 2/3/1 | 2/5 | 2/6 |

## Aggregate metrics by arm (valid matches only)

| Arm | Valid | Avg game ticks | Avg game duration | @18000 snapshots (n) | Avg @18000 credits | Avg @18000 units | Avg @18000 combat units | Avg @18000 power | L2 hold (pooled) | L2 hold (mean %) | L1_HOLD (pooled) | L1_HOLD (mean %) | Sweeper fires | Lease skips | Lease skip share | Fires per 1000 ticks | Failed orders/errors |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 21272.5 | 354.5s | 6 | 4682.5 | 24.5 | 12.7 | 7925.0 | 1.2% | 4.0% | 21.2% | 20.8% | 0 | 0 | n/a | 0.00 | 0/0 |
| observeOnly=false | 12 | 8259.2 | 137.7s | 1 | 1544.8 | 19.0 | 10.0 | 3600.0 | 1.4% | 1.8% | 17.9% | 15.0% | 103 | 1254 | 92.4% | 1.04 | 0/0 |

`@18000` aggregates include only matches whose last decision at/before tick 18000 was at tick >= 17000; earlier-ending matches use their final snapshot in the per-match table.

## Distinguishability

- Win-rate difference (active - observe): +21.2 percentage points (6/11 vs 2/6); descriptive only, engine global seed is uncontrolled.
- Win-share difference with UNKNOWN treated as not-win (active - observe): +33.3 percentage points (6/12 vs 2/12); descriptive only, engine global seed is uncontrolled.
- Arm win/loss counts differ: observeOnly=true 2W/4L (6 unknown), observeOnly=false 6W/5L (1 unknown). Descriptive only; engine global seed is uncontrolled.
- Mixed outcomes across valid matches: commander team 8W/9L.
- Sample size: 24 matches total; at most 6 mod seed(s) per map/orientation; each match has a different uncontrolled RWX global seed, so arm differences are descriptive only.

## L1_HOLD and sweeper cadence

| Arm | Valid matches | Decisions | L1_HOLD total | Mean L1_HOLD % | Sweeper fires | Sweeper lease skips | Skip share | Fires per 1000 ticks |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 594 | 126 | 20.8% | 0 | 0 | n/a | 0.00 |
| observeOnly=false | 12 | 218 | 39 | 15.0% | 103 | 1254 | 92.4% | 1.04 |

| Map | targetTeam | Observer L1_HOLD | Active L1_HOLD | Observer sweeper fires/skips | Active sweeper fires/skips |
|---|---:|---|---|---|---|
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | 13/79 (16.46%); 15/87 (17.24%); 42/82 (51.22%); 4/12 (33.33%); 4/13 (30.77%); 25/80 (31.25%) | 5/13 (38.46%); 0/7 (0.0%); 1/9 (11.11%); 6/14 (42.86%); 0/8 (0.0%); 0/10 (0.0%) | 0/0; 0/0; 0/0; 0/0; 0/0; 0/0 | 4/59; 2/112; 4/59; 3/106; 2/120; 4/142 |
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | 6/100 (6.0%); 3/22 (13.64%); 0/11 (0.0%); 6/15 (40.0%); 8/79 (10.13%); 0/14 (0.0%) | 14/81 (17.28%); 0/14 (0.0%); 2/14 (14.29%); 1/10 (10.0%); 0/16 (0.0%); 10/22 (45.45%) | 0/0; 0/0; 0/0; 0/0; 0/0; 0/0 | 50/215; 7/89; 6/149; 4/41; 9/71; 8/91 |

## Persistence by option (proxy, active arm only)

The API exposes only unit position and `currentTargetId`; these are proxies, not full command state.

| Run | Option | +30 evaluated: moveCloser / atTarget / nonPositional / dead / missing / retainingTargetId | +120 evaluated: moveCloser / atTarget / nonPositional / dead / missing / retainingTargetId |
|---|---|---|---|
| bench-kingmiddle-t1-active-s20261228 | CTRL_IDLE_ENGAGE | evaluated=5; move=0/5 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=1/5 (20.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | L1_DEFEND | evaluated=17; move=2/17 (11.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=2/16 (12.5%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | defend | evaluated=17; move=2/17 (11.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=2/16 (12.5%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | expand | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | produce | evaluated=3; move=0/0 (n/a); atTarget=0; nonPositional=3; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=0/0 (n/a); atTarget=0; nonPositional=3; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | CTRL_IDLE_ENGAGE | evaluated=131; move=80/131 (61.1%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=131; move=105/131 (80.2%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | L1_DEFEND | evaluated=116; move=71/116 (61.2%); atTarget=15; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=116; move=85/113 (75.2%); atTarget=15; nonPositional=0; dead=0; missing=3; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | L1_ENGAGE | evaluated=176; move=107/176 (60.8%); atTarget=4; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=176; move=148/176 (84.1%); atTarget=4; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | L1_REGROUP | evaluated=2; move=1/2 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=2/2 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | L1_SCOUT | evaluated=18; move=12/18 (66.7%); atTarget=5; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=16/18 (88.9%); atTarget=5; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | attack | evaluated=17; move=14/17 (82.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=17/17 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | defend | evaluated=116; move=71/116 (61.2%); atTarget=15; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=116; move=85/113 (75.2%); atTarget=15; nonPositional=0; dead=0; missing=3; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | expand | evaluated=26; move=0/0 (n/a); atTarget=0; nonPositional=26; dead=0; missing=0; retain=0/0 (n/a) | evaluated=26; move=0/0 (n/a); atTarget=0; nonPositional=26; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | produce | evaluated=28; move=0/0 (n/a); atTarget=0; nonPositional=28; dead=0; missing=0; retain=0/0 (n/a) | evaluated=28; move=0/0 (n/a); atTarget=0; nonPositional=28; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | scout | evaluated=1; move=1/1 (100.0%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | CTRL_IDLE_ENGAGE | evaluated=2; move=1/2 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=1/2 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | L1_DEFEND | evaluated=14; move=1/14 (7.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=14; move=1/14 (7.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | defend | evaluated=14; move=1/14 (7.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=14; move=1/14 (7.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | CTRL_IDLE_ENGAGE | evaluated=8; move=1/8 (12.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=8; move=3/8 (37.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | L1_DEFEND | evaluated=46; move=18/46 (39.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=46; move=22/46 (47.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | defend | evaluated=46; move=18/46 (39.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=46; move=22/46 (47.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | CTRL_IDLE_ENGAGE | evaluated=5; move=2/5 (40.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=2/5 (40.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | L1_DEFEND | evaluated=17; move=0/17 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=3/17 (17.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | defend | evaluated=17; move=0/17 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=3/17 (17.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | produce | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | CTRL_IDLE_ENGAGE | evaluated=6; move=0/6 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=6; move=2/6 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | L1_DEFEND | evaluated=18; move=1/18 (5.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=7/18 (38.9%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | L1_REGROUP | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | L1_SCOUT | evaluated=3; move=1/3 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=0/3 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | defend | evaluated=18; move=1/18 (5.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=7/18 (38.9%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | retreat | evaluated=5; move=3/4 (75.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=5; move=4/4 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | CTRL_IDLE_ENGAGE | evaluated=3; move=1/3 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=1/3 (33.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | L1_DEFEND | evaluated=15; move=0/15 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=15; move=0/14 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | defend | evaluated=15; move=0/15 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=15; move=0/14 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | expand | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | produce | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | CTRL_IDLE_ENGAGE | evaluated=4; move=1/4 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=1/4 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | L1_DEFEND | evaluated=13; move=1/13 (7.7%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=13; move=1/13 (7.7%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | L1_SCOUT | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | defend | evaluated=13; move=1/13 (7.7%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=13; move=1/13 (7.7%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | expand | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) | evaluated=0; move=0/0 (n/a); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | scout | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | CTRL_IDLE_ENGAGE | evaluated=2; move=1/2 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=1/2 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | L1_DEFEND | evaluated=18; move=3/18 (16.7%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=5/18 (27.8%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | defend | evaluated=18; move=3/18 (16.7%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=5/18 (27.8%); atTarget=2; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | CTRL_IDLE_ENGAGE | evaluated=10; move=5/10 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=10; move=6/10 (60.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | L1_DEFEND | evaluated=29; move=6/29 (20.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=29; move=6/29 (20.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | L1_ENGAGE | evaluated=36; move=21/36 (58.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=36; move=35/36 (97.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | defend | evaluated=29; move=6/29 (20.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=29; move=6/29 (20.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | produce | evaluated=6; move=0/0 (n/a); atTarget=0; nonPositional=6; dead=0; missing=0; retain=0/0 (n/a) | evaluated=6; move=0/0 (n/a); atTarget=0; nonPositional=6; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | CTRL_IDLE_ENGAGE | evaluated=4; move=0/4 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=1/4 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | L1_DEFEND | evaluated=18; move=2/18 (11.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=5/17 (29.4%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | L1_REGROUP | evaluated=2; move=1/2 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=2/2 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | defend | evaluated=18; move=2/18 (11.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=18; move=5/17 (29.4%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | produce | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | CTRL_IDLE_ENGAGE | evaluated=10; move=1/10 (10.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=10; move=2/10 (20.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | L1_DEFEND | evaluated=22; move=4/22 (18.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=22; move=7/22 (31.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | L1_SCOUT | evaluated=2; move=1/2 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=2/2 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | defend | evaluated=22; move=4/22 (18.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=22; move=7/22 (31.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | expand | evaluated=10; move=0/0 (n/a); atTarget=0; nonPositional=10; dead=0; missing=0; retain=0/0 (n/a) | evaluated=10; move=0/0 (n/a); atTarget=0; nonPositional=10; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | scout | evaluated=2; move=1/2 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=2/2 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |

## Exact run count

- Total benchmark matches in this report: **24**.
- Per-case mod seeds: [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=1: 20261228, 20261229, 20261230, 20261231, 20261232, 20261233; [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=2: 20261228, 20261229, 20261230, 20261231, 20261232, 20261233.
- Cases included: [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=1; [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=2.

