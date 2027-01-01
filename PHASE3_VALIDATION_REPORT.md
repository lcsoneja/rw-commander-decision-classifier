# RW Commander A/B Benchmark Report

- Date: 2026-12-29T02:05:50
- Repo: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier`
- AI difficulty: `aiDifficulty=3` (Impossible)
- Tick limit: `36000`; tick interval: `480`
- Mod seeds: `20261228, 20261229, 20261230, 20261231, 20261232, 20261233`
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
| bench-kingmiddle-t1-observe-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 15.23s wall) | @18000 tick 17760: credits=610.5503 units=18 (combatish=7) power=4550.0 | @36000/end tick 36000: credits=3241.9526 units=100 (combatish=38) power=30600.0 | 2/76 (2.6%) | 16/76 (21.1%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | C (teamId=2) | LOST | 5480 (91.3s game; 13.63s wall) | @18000 tick 5280: credits=2169.2 units=1 (combatish=0) power=0.0 | @36000/end tick 5280: credits=2169.2 units=1 (combatish=0) power=0.0 | 4/12 (33.3%) | 4/12 (33.3%) | 0/0 | 2/111 | +30: move=4/34 (11.8%) keep=0/0 (n/a) dead=0 missing=0; +120: move=4/34 (11.8%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 16.58s wall) | @18000 tick 17760: credits=2503.4002 units=21 (combatish=12) power=7750.0 | @36000/end tick 36000: credits=249.0007 units=10 (combatish=5) power=4500.0 | 1/83 (1.2%) | 18/83 (21.7%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261228 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 8640 (144.0s game; 15.08s wall) | @18000 tick 8160: credits=1352.5497 units=24 (combatish=10) power=6800.0 | @36000/end tick 8160: credits=1352.5497 units=24 (combatish=10) power=6800.0 | 0/18 (0.0%) | 0/18 (0.0%) | 0/0 | 9/139 | +30: move=40/132 (30.3%) keep=0/0 (n/a) dead=0 missing=0; +120: move=84/132 (63.6%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 16.3s wall) | @18000 tick 17760: credits=2936.5005 units=21 (combatish=12) power=8300.0 | @36000/end tick 36000: credits=1499.0017 units=77 (combatish=48) power=32850.0 | 6/87 (6.9%) | 46/87 (52.9%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 29760 (496.0s game; 14.1s wall) | @18000 tick 17760: credits=721.5002 units=6 (combatish=0) power=0.0 | @36000/end tick 29280: credits=12737.5008 units=9 (combatish=3) power=2200.0 | 5/63 (7.9%) | 46/63 (73.0%) | 0/0 | 13/93 | +30: move=16/65 (24.6%) keep=0/0 (n/a) dead=0 missing=0; +120: move=24/61 (39.3%) keep=0/0 (n/a) dead=0 missing=5 |
| bench-kingmiddle-t2-observe-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 16.6s wall) | @18000 tick 17760: credits=12979.3494 units=20 (combatish=14) power=9650.0 | @36000/end tick 36000: credits=12054.1488 units=32 (combatish=14) power=12600.0 | 3/82 (3.7%) | 15/82 (18.3%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261229 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | none/undetermined | UNKNOWN | 36000 (600.0s game; 16.72s wall) | @18000 tick 17760: credits=1707.3003 units=38 (combatish=10) power=5550.0 | @36000/end tick 36000: credits=4719.5029 units=111 (combatish=49) power=31650.0 | 1/80 (1.2%) | 11/80 (13.8%) | 0/0 | 53/270 | +30: move=437/679 (64.4%) keep=0/0 (n/a) dead=0 missing=3; +120: move=582/659 (88.3%) keep=0/0 (n/a) dead=0 missing=13 |
| bench-kingmiddle-t1-observe-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 16.84s wall) | @18000 tick 17760: credits=1875.8502 units=13 (combatish=1) power=350.0 | @36000/end tick 36000: credits=1237.8511 units=51 (combatish=17) power=11450.0 | 15/82 (18.3%) | 38/82 (46.3%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 3360 (56.0s game; 13.57s wall) | @18000 tick 2880: credits=4562.5499 units=8 (combatish=4) power=2450.0 | @36000/end tick 2880: credits=4562.5499 units=8 (combatish=4) power=2450.0 | 0/7 (0.0%) | 0/7 (0.0%) | 0/0 | 3/56 | +30: move=5/32 (15.6%) keep=0/0 (n/a) dead=0 missing=0; +120: move=11/32 (34.4%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | C (teamId=2) | WON | 12480 (208.0s game; 13.85s wall) | @18000 tick 12000: credits=12766.5495 units=4 (combatish=1) power=700.0 | @36000/end tick 12000: credits=12766.5495 units=4 (combatish=1) power=700.0 | 5/26 (19.2%) | 5/26 (19.2%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261230 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 7680 (128.0s game; 14.21s wall) | @18000 tick 7200: credits=4429.7497 units=17 (combatish=7) power=4550.0 | @36000/end tick 7200: credits=4429.7497 units=17 (combatish=7) power=4550.0 | 0/16 (0.0%) | 0/16 (0.0%) | 0/0 | 6/87 | +30: move=40/103 (38.8%) keep=0/0 (n/a) dead=0 missing=0; +120: move=53/103 (51.5%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 16.05s wall) | @18000 tick 17760: credits=3938.7003 units=18 (combatish=7) power=4400.0 | @36000/end tick 36000: credits=5260.1017 units=114 (combatish=62) power=49300.0 | 2/83 (2.4%) | 23/83 (27.7%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 4320 (72.0s game; 13.96s wall) | @18000 tick 3840: credits=907.4999 units=7 (combatish=2) power=1400.0 | @36000/end tick 3840: credits=907.4999 units=7 (combatish=2) power=1400.0 | 0/9 (0.0%) | 0/9 (0.0%) | 0/0 | 4/60 | +30: move=5/43 (11.6%) keep=0/0 (n/a) dead=0 missing=0; +120: move=15/43 (34.9%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 15.85s wall) | @18000 tick 17760: credits=900.3501 units=21 (combatish=12) power=7400.0 | @36000/end tick 36000: credits=82.3507 units=21 (combatish=13) power=7000.0 | 3/82 (3.7%) | 18/82 (22.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261231 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 5280 (88.0s game; 13.39s wall) | @18000 tick 4800: credits=7275.3498 units=9 (combatish=6) power=3850.0 | @36000/end tick 4800: credits=7275.3498 units=9 (combatish=6) power=3850.0 | 0/11 (0.0%) | 0/11 (0.0%) | 0/0 | 5/160 | +30: move=21/73 (28.8%) keep=0/0 (n/a) dead=0 missing=0; +120: move=33/73 (45.2%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t1-observe-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | none/undetermined | UNKNOWN | 36000 (600.0s game; 16.2s wall) | @18000 tick 17760: credits=1844.5007 units=25 (combatish=15) power=9500.0 | @36000/end tick 36000: credits=12511.3019 units=90 (combatish=41) power=37500.0 | 2/84 (2.4%) | 38/84 (45.2%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 4320 (72.0s game; 13.72s wall) | @18000 tick 3840: credits=6112.9499 units=7 (combatish=3) power=2100.0 | @36000/end tick 3840: credits=6112.9499 units=7 (combatish=3) power=2100.0 | 0/9 (0.0%) | 0/9 (0.0%) | 0/0 | 4/60 | +30: move=13/45 (28.9%) keep=0/0 (n/a) dead=0 missing=0; +120: move=15/45 (33.3%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | C (teamId=2) | WON | 9120 (152.0s game; 13.12s wall) | @18000 tick 8640: credits=11.2999 units=6 (combatish=4) power=3200.0 | @36000/end tick 8640: credits=11.2999 units=6 (combatish=4) power=3200.0 | 4/19 (21.1%) | 3/19 (15.8%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261232 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | B (teamId=1) | LOST | 9050 (150.8s game; 13.85s wall) | @18000 tick 8640: credits=2244.7999 units=1 (combatish=0) power=0.0 | @36000/end tick 8640: credits=2244.7999 units=1 (combatish=0) power=0.0 | 5/20 (25.0%) | 6/20 (30.0%) | 0/0 | 8/120 | +30: move=6/56 (10.7%) keep=0/0 (n/a) dead=0 missing=0; +120: move=19/52 (36.5%) keep=0/0 (n/a) dead=0 missing=4 |
| bench-kingmiddle-t1-observe-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | true | C (teamId=2) | LOST | 4790 (79.8s game; 13.41s wall) | @18000 tick 4320: credits=2179.45 units=1 (combatish=0) power=0.0 | @36000/end tick 4320: credits=2179.45 units=1 (combatish=0) power=0.0 | 1/10 (10.0%) | 2/10 (20.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t1-active-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | false | B (teamId=1) | WON | 3840 (64.0s game; 13.53s wall) | @18000 tick 3360: credits=2046.9499 units=7 (combatish=4) power=2450.0 | @36000/end tick 3360: credits=2046.9499 units=7 (combatish=4) power=2450.0 | 0/8 (0.0%) | 0/8 (0.0%) | 0/0 | 2/103 | +30: move=3/36 (8.3%) keep=0/0 (n/a) dead=0 missing=0; +120: move=15/36 (41.7%) keep=0/0 (n/a) dead=0 missing=0 |
| bench-kingmiddle-t2-observe-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | true | C (teamId=2) | WON | 6240 (104.0s game; 13.71s wall) | @18000 tick 5760: credits=1561.1499 units=11 (combatish=5) power=3350.0 | @36000/end tick 5760: credits=1561.1499 units=11 (combatish=5) power=3350.0 | 0/14 (0.0%) | 0/14 (0.0%) | 0/0 | 0/0 | N/A (observeOnly) |
| bench-kingmiddle-t2-active-s20261233 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | false | C (teamId=2) | WON | 6240 (104.0s game; 13.95s wall) | @18000 tick 5760: credits=6823.7498 units=13 (combatish=8) power=4900.0 | @36000/end tick 5760: credits=6823.7498 units=13 (combatish=8) power=4900.0 | 0/13 (0.0%) | 0/13 (0.0%) | 0/0 | 6/70 | +30: move=30/84 (35.7%) keep=0/0 (n/a) dead=0 missing=0; +120: move=38/84 (45.2%) keep=0/0 (n/a) dead=0 missing=0 |

## Orientation verification

Engine team letters are 0-based: `teamId=0` = Team A, `teamId=1` = Team B, `teamId=2` = Team C. `commanderTeam` below is derived directly from `team_letter(targetTeam)` and checked against the engine log's `[RWCommander] team N kept on built-in AI` line.

| targetTeam | Map | Commander team | Commander AI name (log) | Had starting units | Mod-controlled teams (log) | Journal team ids | Stock opponent teams | Preferences aiDifficulty | team 1 stock check |
|---:|---|---:|---|---:|---|---|---|---|---|
| 1 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | B (teamId=1) | AI - Impossible | true | [1] | [1] | C | ['3'] | n/a (targetTeam != 2) |
| 2 | [p3]King of the Middle_spectator_1v1 (2AI).tmx | C (teamId=2) | AI - Impossible | true | [2] | [2] | B | ['3'] | PASS |

- Runtime log evidence for `targetTeam=1` (first run `bench-kingmiddle-t1-observe-s20261228`):
  - `2026-12-29 01:58:50.970 [main] INFO  JVM_MOD:RW Commander Decision Classifier - [RWCommander] team 1 kept on built-in AI (GAME_AI) with commander layer: AiPlayerState(teamId=1, name=AI - Impossible, enabled=true, mode=GAME_AI, agentId=rw-commander-classifier, controlledByGameAi=true, defeated=false, unitCount=1002, credits=4000.0, energy=0.0)`
- Runtime log evidence for `targetTeam=2` (first run `bench-kingmiddle-t2-observe-s20261228`):
  - `2026-12-29 01:59:20.032 [main] INFO  JVM_MOD:RW Commander Decision Classifier - [RWCommander] team 2 kept on built-in AI (GAME_AI) with commander layer: AiPlayerState(teamId=2, name=AI - Impossible, enabled=true, mode=GAME_AI, agentId=rw-commander-classifier, controlledByGameAi=true, defeated=false, unitCount=1002, credits=4000.0, energy=0.0)`

`TargetTeam2ScopeProbe` evidence:
- `PASS targetTeam=2 loads from commander.properties`
- `PASS default commandedTeams is blank`
- `PASS commandedTeamList is [2] -> multi-team controller inactive (single team)`
- `PASS team 2 is the only controlled team; team 1 is not listed`
- `RESULT: 4/4 checks passed`

## Summary: win rate by arm

| Arm | Valid matches | WON | LOST | UNKNOWN | Win rate (W/(W+L)) | Win share (W/valid) | N/A (no starting units) |
|---|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 3 | 1 | 8 | 3/4 (75.0%) | 3/12 (25.0%) | 0 |
| observeOnly=false | 12 | 9 | 2 | 1 | 9/11 (81.8%) | 9/12 (75.0%) | 0 |

`Win rate` excludes UNKNOWN from the denominator; `Win share` counts UNKNOWN as not a win. UNKNOWN is never counted as a win.

## Summary: win rate by map and orientation

| Map | targetTeam | Commander team | Stock opponent team(s) | Seeds | Observe W/L/U | Active W/L/U | Observe win rate | Active win rate |
|---|---:|---|---|---|---|---|---|---|
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | B (teamId=1) | C | 20261228, 20261229, 20261230, 20261231, 20261232, 20261233 | 0/1/5 | 5/1/0 | 0/1 | 5/6 |
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | C (teamId=2) | B | 20261228, 20261229, 20261230, 20261231, 20261232, 20261233 | 3/0/3 | 4/1/1 | 3/3 | 4/5 |

## Aggregate by orientation

| targetTeam | Commander team | Observe W/L/U | Observe win rate | Observe win share | Active W/L/U | Active win rate | Active win share |
|---:|---|---:|---|---:|---|---:|---:|
| 1 | B (teamId=1) | 0/1/5 | 0/1 | 0/6 | 5/1/0 | 5/6 | 5/6 |
| 2 | C (teamId=2) | 3/0/3 | 3/3 | 3/6 | 4/1/1 | 4/5 | 4/6 |

## Aggregate metrics by arm (valid matches only)

| Arm | Valid | Avg game ticks | Avg game duration | @18000 snapshots (n) | Avg @18000 credits | Avg @18000 units | Avg @18000 combat units | Avg @18000 power | L2 hold (pooled) | L2 hold (mean %) | L1_HOLD (pooled) | L1_HOLD (mean %) | Sweeper fires | Lease skips | Lease skip share | Fires per 1000 ticks | Failed orders/errors |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 26719.2 | 445.3s | 8 | 3448.7 | 19.6 | 10.0 | 6487.5 | 6.0% | 7.6% | 30.5% | 25.8% | 0 | 0 | n/a | 0.00 | 0/0 |
| observeOnly=false | 12 | 10330.8 | 172.2s | 2 | 1214.4 | 22.0 | 5.0 | 2775.0 | 5.6% | 5.6% | 25.2% | 12.5% | 115 | 1329 | 92.0% | 0.93 | 0/0 |

`@18000` aggregates include only matches whose last decision at/before tick 18000 was at tick >= 17000; earlier-ending matches use their final snapshot in the per-match table.

## Distinguishability

- Win-rate difference (active - observe): +6.8 percentage points (9/11 vs 3/4); descriptive only, engine global seed is uncontrolled.
- Win-share difference with UNKNOWN treated as not-win (active - observe): +50.0 percentage points (9/12 vs 3/12); descriptive only, engine global seed is uncontrolled.
- Arm win/loss counts differ: observeOnly=true 3W/1L (8 unknown), observeOnly=false 9W/2L (1 unknown). Descriptive only; engine global seed is uncontrolled.
- Mixed outcomes across valid matches: commander team 12W/3L.
- Sample size: 24 matches total; at most 6 mod seed(s) per map/orientation; each match has a different uncontrolled RWX global seed, so arm differences are descriptive only.

## L1_HOLD and sweeper cadence

| Arm | Valid matches | Decisions | L1_HOLD total | Mean L1_HOLD % | Sweeper fires | Sweeper lease skips | Skip share | Fires per 1000 ticks |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 728 | 222 | 25.8% | 0 | 0 | n/a | 0.00 |
| observeOnly=false | 12 | 266 | 67 | 12.5% | 115 | 1329 | 92.0% | 0.93 |

| Map | targetTeam | Observer L1_HOLD | Active L1_HOLD | Observer sweeper fires/skips | Active sweeper fires/skips |
|---|---:|---|---|---|---|
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | 16/76 (21.05%); 46/87 (52.87%); 38/82 (46.34%); 23/83 (27.71%); 38/84 (45.24%); 2/10 (20.0%) | 4/12 (33.33%); 46/63 (73.02%); 0/7 (0.0%); 0/9 (0.0%); 0/9 (0.0%); 0/8 (0.0%) | 0/0; 0/0; 0/0; 0/0; 0/0; 0/0 | 2/111; 13/93; 3/56; 4/60; 4/60; 2/103 |
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | 18/83 (21.69%); 15/82 (18.29%); 5/26 (19.23%); 18/82 (21.95%); 3/19 (15.79%); 0/14 (0.0%) | 0/18 (0.0%); 11/80 (13.75%); 0/16 (0.0%); 0/11 (0.0%); 6/20 (30.0%); 0/13 (0.0%) | 0/0; 0/0; 0/0; 0/0; 0/0; 0/0 | 9/139; 53/270; 6/87; 5/160; 8/120; 6/70 |

## Persistence by option (proxy, active arm only)

The API exposes only unit position and `currentTargetId`; these are proxies, not full command state.

| Run | Option | +30 evaluated: moveCloser / atTarget / nonPositional / dead / missing / retainingTargetId | +120 evaluated: moveCloser / atTarget / nonPositional / dead / missing / retainingTargetId |
|---|---|---|---|
| bench-kingmiddle-t1-active-s20261228 | CTRL_IDLE_ENGAGE | evaluated=2; move=0/2 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/2 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | L1_DEFEND | evaluated=16; move=2/16 (12.5%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=16; move=2/16 (12.5%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261228 | defend | evaluated=16; move=2/16 (12.5%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=16; move=2/16 (12.5%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | CTRL_IDLE_ENGAGE | evaluated=12; move=5/12 (41.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=12; move=9/12 (75.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | L1_DEFEND | evaluated=34; move=5/34 (14.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=34; move=15/34 (44.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | L1_ENGAGE | evaluated=52; move=25/52 (48.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=52; move=45/52 (86.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | defend | evaluated=34; move=5/34 (14.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=34; move=15/34 (44.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261228 | produce | evaluated=7; move=0/0 (n/a); atTarget=0; nonPositional=7; dead=0; missing=0; retain=0/0 (n/a) | evaluated=7; move=0/0 (n/a); atTarget=0; nonPositional=7; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | CTRL_IDLE_ENGAGE | evaluated=14; move=5/14 (35.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=14; move=7/12 (58.3%); atTarget=0; nonPositional=0; dead=0; missing=2; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | L1_DEFEND | evaluated=21; move=2/21 (9.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=21; move=5/20 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | L1_SCOUT | evaluated=6; move=5/6 (83.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=6; move=5/6 (83.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | defend | evaluated=21; move=2/21 (9.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=21; move=5/20 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | expand | evaluated=22; move=0/0 (n/a); atTarget=0; nonPositional=22; dead=0; missing=0; retain=0/0 (n/a) | evaluated=22; move=0/0 (n/a); atTarget=0; nonPositional=22; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | produce | evaluated=22; move=0/0 (n/a); atTarget=0; nonPositional=22; dead=0; missing=0; retain=0/0 (n/a) | evaluated=22; move=0/0 (n/a); atTarget=0; nonPositional=21; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | retreat | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261229 | scout | evaluated=2; move=1/2 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=1/2 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | CTRL_IDLE_ENGAGE | evaluated=234; move=146/233 (62.7%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=224; move=189/222 (85.1%); atTarget=0; nonPositional=0; dead=0; missing=2; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | L1_DEFEND | evaluated=154; move=91/154 (59.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=154; move=135/154 (87.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | L1_ENGAGE | evaluated=51; move=41/50 (82.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=51; move=43/46 (93.5%); atTarget=0; nonPositional=0; dead=0; missing=5; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | L1_REGROUP | evaluated=5; move=3/5 (60.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=3/3 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=2; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | L1_SCOUT | evaluated=35; move=27/35 (77.1%); atTarget=18; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=35; move=35/35 (100.0%); atTarget=18; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | attack | evaluated=46; move=38/45 (84.4%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) | evaluated=46; move=40/42 (95.2%); atTarget=0; nonPositional=0; dead=0; missing=4; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | defend | evaluated=154; move=91/154 (59.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=154; move=135/154 (87.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | produce | evaluated=49; move=0/0 (n/a); atTarget=0; nonPositional=49; dead=0; missing=0; retain=0/0 (n/a) | evaluated=49; move=0/0 (n/a); atTarget=0; nonPositional=49; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261229 | scout | evaluated=3; move=0/3 (0.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=2/3 (66.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | CTRL_IDLE_ENGAGE | evaluated=4; move=1/4 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=4; move=1/4 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | L1_DEFEND | evaluated=14; move=2/14 (14.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=14; move=5/14 (35.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261230 | defend | evaluated=14; move=2/14 (14.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=14; move=5/14 (35.7%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | CTRL_IDLE_ENGAGE | evaluated=7; move=1/7 (14.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=7; move=2/7 (28.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | L1_DEFEND | evaluated=28; move=6/28 (21.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=28; move=7/28 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | L1_ENGAGE | evaluated=40; move=27/40 (67.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=40; move=37/40 (92.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | defend | evaluated=28; move=6/28 (21.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=28; move=7/28 (25.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261230 | produce | evaluated=6; move=0/0 (n/a); atTarget=0; nonPositional=6; dead=0; missing=0; retain=0/0 (n/a) | evaluated=6; move=0/0 (n/a); atTarget=0; nonPositional=6; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | CTRL_IDLE_ENGAGE | evaluated=5; move=1/5 (20.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=1/5 (20.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | L1_DEFEND | evaluated=19; move=2/19 (10.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=19; move=7/19 (36.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261231 | defend | evaluated=19; move=2/19 (10.5%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=19; move=7/19 (36.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | CTRL_IDLE_ENGAGE | evaluated=5; move=1/5 (20.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=1/5 (20.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | L1_DEFEND | evaluated=34; move=10/34 (29.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=34; move=16/34 (47.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261231 | defend | evaluated=34; move=10/34 (29.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=34; move=16/34 (47.1%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | CTRL_IDLE_ENGAGE | evaluated=5; move=1/5 (20.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=5; move=1/5 (20.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | L1_DEFEND | evaluated=20; move=6/20 (30.0%); atTarget=3; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=20; move=7/20 (35.0%); atTarget=3; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261232 | defend | evaluated=20; move=6/20 (30.0%); atTarget=3; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=20; move=7/20 (35.0%); atTarget=3; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | CTRL_IDLE_ENGAGE | evaluated=8; move=1/8 (12.5%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=7; move=2/7 (28.6%); atTarget=1; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | L1_DEFEND | evaluated=21; move=1/21 (4.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=21; move=6/20 (30.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | L1_REGROUP | evaluated=2; move=1/2 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=1/1 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | L1_SCOUT | evaluated=2; move=1/2 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=2/2 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | defend | evaluated=21; move=1/21 (4.8%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=21; move=6/20 (30.0%); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | expand | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=1; dead=0; missing=0; retain=0/0 (n/a) | evaluated=1; move=0/0 (n/a); atTarget=0; nonPositional=0; dead=0; missing=1; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | produce | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=0/0 (n/a); atTarget=0; nonPositional=2; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261232 | scout | evaluated=2; move=1/2 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=2/2 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | CTRL_IDLE_ENGAGE | evaluated=2; move=1/2 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=2; move=1/2 (50.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | L1_DEFEND | evaluated=17; move=1/17 (5.9%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=7/17 (41.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t1-active-s20261233 | defend | evaluated=17; move=1/17 (5.9%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=17; move=7/17 (41.2%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | CTRL_IDLE_ENGAGE | evaluated=7; move=1/7 (14.3%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=7; move=3/7 (42.9%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | L1_DEFEND | evaluated=29; move=8/29 (27.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=29; move=8/29 (27.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | L1_ENGAGE | evaluated=19; move=13/19 (68.4%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=19; move=19/19 (100.0%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | defend | evaluated=29; move=8/29 (27.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) | evaluated=29; move=8/29 (27.6%); atTarget=0; nonPositional=0; dead=0; missing=0; retain=0/0 (n/a) |
| bench-kingmiddle-t2-active-s20261233 | produce | evaluated=3; move=0/0 (n/a); atTarget=0; nonPositional=3; dead=0; missing=0; retain=0/0 (n/a) | evaluated=3; move=0/0 (n/a); atTarget=0; nonPositional=3; dead=0; missing=0; retain=0/0 (n/a) |

## Exact run count

- Total benchmark matches in this report: **24**.
- Per-case mod seeds: [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=1: 20261228, 20261229, 20261230, 20261231, 20261232, 20261233; [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=2: 20261228, 20261229, 20261230, 20261231, 20261232, 20261233.
- Cases included: [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=1; [p3]King of the Middle_spectator_1v1 (2AI).tmx targetTeam=2.

