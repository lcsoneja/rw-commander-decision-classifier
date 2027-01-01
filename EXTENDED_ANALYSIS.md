# Extended benchmark analysis and 0.1.0 old-protocol recheck

Date: 2026-12-31

Sources used: text artefacts only — `commander-logs/report-t*.txt`, `stdout.txt` excerpts, and the benchmark result JSON files. No replay was opened and no screenshot was used. The extended matrix was stopped early at 468/768 official runs completed (see `EXTENDED_BENCHMARK_STOPPED.md` and `progress.json` field `stoppedEarly`).

## 1. Five orthogonal extended runs

Selection: spans 1v1 / 2v2 / 3v3, all four mod arms (no-mod, EK, AVP, ChaosRust), both jars, and one of the four recorded losses. For multi-team runs, "decisions", "selection mode split", "posture changes" and "L1/L2 hold" are the sums of the per-commanded-team reports (the report files are named in each item).

| # | Run | Jar / mod | Formation | Outcome | durationTicks | Decisions | Selection modes (architecture / emergency / fallback) | Posture changes | L1 hold | L2 hold |
|---|---|---|---|---:|---:|---|---:|---:|---:|
| 1 | `official-0.1.0-no-mod-1v1-aerial-lava-separated-t1-s20270001` | 0.1.0 / no-mod | 1v1 | U | 36000 | 87 | 59 (67.8%) / 28 (32.2%) / 0 (0.0%) | 36 (truncated) | 44 (50.6%) | 11 (12.6%) |
| 2 | `official-0.1.0-EK-2v2-aerial-lava-separated-t1-s20270002` | 0.1.0 / EK | 2v2 | U | 36000 | 191 | 101 (52.9%) / 90 (47.1%) / 0 (0.0%) | 87 (truncated) | 88 (46.1%) | 46 (24.1%) |
| 3 | `official-0.1.0-ChaosRust-3v3-naval-expansion-t1-s20270003` | 0.1.0 / ChaosRust | 3v3 | U | 36000 | 232 | 226 (97.4%) / 6 (2.6%) / 0 (0.0%) | 106 (truncated) | 229 (98.7%) | 8 (3.4%) |
| 4 | `official-0.1.0-AVP-1v1-aerial-lava-separated-t1-s20270002` | 0.1.0 / AVP | 1v1 | L | 17760 | 41 | 32 (78.0%) / 9 (22.0%) / 0 (0.0%) | 21 (not truncated) | 15 (36.6%) | 4 (9.8%) |
| 5 | `official-current-no-mod-3v3-aerial-lava-separated-t1-s20270002` | current / no-mod | 3v3 | U | 36000 | 245 | 165 (67.3%) / 80 (32.7%) / 0 (0.0%) | 56 (not truncated) | 151 (61.6%) | 50 (20.4%) |

All five runs: 0 errors, 0 failed orders. All U runs ended with `terminalTick: None` and `outcomeLabel: undefined (not all opponent teams defeated / no terminal winner)`.

### Run 1 — 0.1.0, no-mod, 1v1, U

- Map: `[p2]Volcano Duel (2p).tmx`; report `commander-logs/report-t1-20261231-195839.txt`.
- First posture changes: `1440:expand->produce`, `1920:produce->expand`, `2400:expand->produce`, `2880:produce->expand`, `3360:expand->produce`.
- Why U: no team was defeated. Final report snapshot for t1 at tick 36000: own 60 units (34 buildings, 5 builders, 21 combat), 18,800 combat power, 2,187 credits; 86 visible enemy units, 111,150 combat power; bases built 40 / lost 7; units produced 167 / lost 142.

### Run 2 — 0.1.0, EK, 2v2, U

- Map: `[p4]Lava Vortex (4p).tmx`; commanded teams 1 and 3; reports `report-t1-20261231-210121.txt` and `report-t3-20261231-210123.txt`.
- Per-team split: t1 103 decisions (43 architecture / 60 emergency), t3 88 decisions (58 / 30). Posture changes 40 (t1) + 47 (t3) = 87; L1 hold 50 + 38 = 88; L2 hold 32 + 14 = 46.
- First posture changes in t1: `1440:expand->produce`, `1920:produce->expand`, `2400:expand->produce`, `2880:produce->expand`, `3360:expand->produce`. First in t3: `1440:expand->produce`, `1920:produce->expand`, `2400:expand->produce`, `2880:produce->expand`, `3360:expand->produce`.
- Why U: no team was defeated. Final report snapshot for t1 at tick 36000: own 69 units (33 buildings, 8 builders, 28 combat), 18,350 combat power, 723 credits; 148 visible enemy units, 201,400 combat power; bases built 41 / lost 9; units produced 139 / lost 104.

### Run 3 — 0.1.0, ChaosRust, 3v3, U

- Map: `[p6]Shore to Shore (6p).tmx`; commanded teams 1, 3 and 5; reports `report-t1-20261231-224233.txt`, `report-t3-20261231-224234.txt`, `report-t5-20261231-224234.txt`.
- Per-team split: t1 77 decisions (76 architecture / 1 emergency), t3 77 (76 / 1), t5 78 (74 / 4). Posture changes 37 + 36 + 33 = 106; L1 hold 77 + 77 + 75 = 229; L2 hold 1 + 2 + 5 = 8.
- First posture changes in t1: `480:expand->produce`, `1920:produce->expand`, `2400:expand->produce`, `3840:produce->expand`, `4320:expand->produce`. First in t3: `2400:produce->expand`, `2880:expand->produce`, `4320:produce->expand`, `4800:expand->produce`, `6240:produce->expand`. First in t5: `2400:produce->expand`, `2880:expand->produce`, `8160:produce->expand`, `8640:expand->produce`, `10080:produce->expand`.
- Why U: no team was defeated. Final report snapshot for t1 at tick 36000: own 66 units (20 buildings, 24 builders, 22 combat), 2,250 combat power, 4,000 credits; 121 visible enemy units, 36,700 combat power; bases built 19 / lost 0; units produced 49 / lost 3.

### Run 4 — 0.1.0, AVP, 1v1, L

- Map: `[p2]Volcano Duel (2p).tmx`; report `report-t1-20261231-215343.txt`.
- First posture changes: `480:expand->produce`, `1920:produce->expand`, `2400:expand->produce`, `3840:produce->expand`, `4320:expand->produce`.
- Outcome: `commander-alliance loss (all commanded teams defeated)`; terminal tick 17760; `defeatedTeams: ["B"]`.
- Why L: the engine logged `AI - Impossible was defeated (Team: B)` and then `AI - Impossible has been wiped out (Team: B)` before the terminal report at tick 17760. The last report snapshot for t1 at tick 17280 shows own 108 units (34 buildings, 14 builders, 60 combat), 46,250 combat power, 4,000 credits against 2 visible enemy units / 750 combat power, with bases built 34 / lost 1. The text artefacts do not state the exact event that removed the remaining team-B presence; resolving that would require the replay, which was not viewed.
- This was one of four losses recorded in the extended run; all four were AVP 1v1 runs with the 0.1.0 jar.

### Run 5 — current jar, no-mod, 3v3, U

- Map: `[p8]Bridges Over Lava (8p).tmx`; commanded teams 1, 3 and 5; reports `report-t1-20261231-230016.txt`, `report-t3-20261231-230017.txt`, `report-t5-20261231-230017.txt`.
- Per-team split: t1 80 decisions (69 architecture / 11 emergency), t3 86 (27 / 59), t5 79 (69 / 10). Posture changes 21 + 12 + 23 = 56; L1 hold 51 + 68 + 32 = 151; L2 hold 3 + 38 + 9 = 50.
- First posture changes in t1: `10830:expand->defend`, `11520:defend->expand`, `12930:expand->produce`, `13920:produce->expand`, `17280:expand->produce`. First in t3: `4350:expand->produce`, `4800:produce->defend`, `5280:defend->produce`, `6240:produce->expand`, `7980:expand->produce`. First in t5: `480:expand->produce`, `960:produce->expand`, `9600:expand->defend`, `11040:defend->expand`, `11160:expand->produce`.
- Why U: no team was defeated. Final report snapshot for t1 at tick 36000: own 36 units (20 buildings, 3 builders, 13 combat), 9,250 combat power, 2,441 credits; 198 visible enemy units, 234,650 combat power; bases built 21 / lost 2; units produced 111 / lost 96.

## 2. Five random old-protocol runs (0.1.0, 89.8%-protocol)

Protocol reproduced exactly: `dist/rw-commander-0.1.0.jar` (SHA-256 `d1e74d752e830e86a02b7ff5d0429dac9c22165c15aa1a6337dc7c60798e4920`), original map `test-assets/maps/skirmish/[p3]King of the Middle_spectator_1v1 (2AI).tmx`, classifier jar only (no external mods, no Area Control), 36,000-tick cap, `tickIntervalTicks=480`, Impossible preferences (`run_ab.impossible_prefs()`), `observeOnly=false`, same RWX headless runner. Result file: `OLD_PROTOCOL_5_RESULTS.json`; run outputs: `dev-tests/ab-runs-old-protocol-5/`.

Random picks (recorded in the result JSON): `(20270042, team 2)`, `(20270021, team 2)`, `(20270033, team 1)`, `(20270005, team 1)`, `(20270009, team 2)`.

| Seed / target team | Outcome | durationTicks | Decisions | Selection modes (arch / emergency / fallback) | Posture changes | L1 hold | L2 hold |
|---|---|---:|---:|---|---:|---:|---:|
| 20270005 / t1 | W | 3840 | 8 | 0 (0.0%) / 8 (100.0%) / 0 (0.0%) | 3 | 0 (0.0%) | 0 (0.0%) |
| 20270009 / t2 | W | 5280 | 11 | 0 (0.0%) / 11 (100.0%) / 0 (0.0%) | 4 | 0 (0.0%) | 0 (0.0%) |
| 20270021 / t2 | L | 11030 | 25 | 1 (4.0%) / 24 (96.0%) / 0 (0.0%) | 12 | 2 (8.0%) | 4 (16.0%) |
| 20270033 / t1 | W | 3360 | 7 | 0 (0.0%) / 7 (100.0%) / 0 (0.0%) | 2 | 0 (0.0%) | 0 (0.0%) |
| 20270042 / t2 | L | 33260 | 75 | 34 (45.3%) / 41 (54.7%) / 0 (0.0%) | 44 (truncated) | 38 (50.7%) | 14 (18.7%) |

Per-run notes:

- 20270005/t1 (W): opponent team C defeated/eliminated; first posture changes `1440:defend->produce`, `1920:produce->defend`, `3360:defend->produce`; final snapshot at 3360: 7 own units, 1,750 power vs 2 visible enemies, 1,050 power.
- 20270009/t2 (W): opponent team B defeated/eliminated; first posture changes `1440:defend->produce`, `1920:produce->defend`, `3360:defend->produce`, `3840:produce->defend`; final snapshot at 4800: 11 own units, 3,850 power vs 1 visible enemy, 2,100 power.
- 20270021/t2 (L): opponent team C won; first posture changes `1440:defend->produce`, `1920:produce->defend`, `3180:defend->produce`, `3360:produce->defend`, `4800:defend->produce`; final snapshot at 10560: 1 own unit, 0 power vs 11 visible enemies, 12,450 power; bases built 2 / lost 2, units produced 9 / lost 11.
- 20270033/t1 (W): opponent team C defeated/eliminated; first posture changes `1440:defend->produce`, `1920:produce->defend`; final snapshot at 2880: 8 own units, 2,450 power vs 3 visible enemies, 3,850 power (enemy commandCentre at 100 px with 669/4000 hp).
- 20270042/t2 (L): opponent team C won; first posture changes `1440:defend->produce`, `1920:produce->defend`, `3360:defend->produce`, `3840:produce->defend`, `4320:defend->expand`; final snapshot at 33120: 2 own units, 0 power vs 91 visible enemies, 99,400 power; bases built 5 / lost 4, units produced 37 / lost 39.

All five runs: 0 errors, 0 failed orders. Every run's `stdout.txt` shows `Mod: 'Area Control' ... disabled` and `Mod: 'Mega Builders' ... disabled`, with only `Mod: 'RW Commander Decision Classifier'` active.

Aggregate: **3 W / 2 L / 0 U = 3/5 decided wins (60.0%)**; win share 3/5 (60.0%). Historical 0.1.0 baseline: 88 W / 10 L / 2 U = 88/98 decided wins (89.80%, 95% CI 82.23–94.36; win share 88.00%, 95% CI 80.19–93.00).

Interpretation: the win path is clearly alive today on the old protocol for 0.1.0 (3 decisive wins in 5 matches). This n=5 sample cannot confirm or refute 89.8%; 3/5 is lower than 89.8% but the sample is far too small to conclude a change.

### Comparison with the new A/B numbers

Sources: `EXTENDED_BENCHMARK_RESULTS.json` (468 official runs + 24 smoke runs at the stop point), `OLD_PROTOCOL_5_RESULTS.json`, `PHASE36_ECONOMY_LARGE_BENCHMARK_REPORT.md`, and `PHASE36_ECONOMY_LARGE_BATCH{1,2,3}_RESULTS.json`. Current jar SHA-256 is `98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8`; 0.1.0 jar SHA-256 is `d1e74d752e830e86a02b7ff5d0429dac9c22165c15aa1a6337dc7c60798e4920`.

| Protocol / sample | 0.1.0 jar | Current jar (`98fc934a...`) | Notes |
|---|---|---|---|
| Old protocol, fresh 5 random picks (this session) | **3W / 2L / 0U = 60.0% decided** | not run in this session | Same map, classifier only, no Area Control, 36,000-tick cap |
| Old protocol, existing 100-match active benchmark | **88W / 10L / 2U = 89.80% decided** (95% CI 82.23-94.36) | **73W / 26L / 1U = 73.74% decided** (95% CI 64.30-81.40) | Both are seeds 20270001-20270050 x teams 1 and 2, same map, 36,000-tick cap; current-jar benchmark dated 2026-12-29 |
| Old protocol, the same 5 picks as the fresh 0.1.0 run | 3W / 2L (60.0%) | 4W / 1L (80.0%) | Current-jar rows extracted from `PHASE36_ECONOMY_LARGE_BATCH*.json` (same jar SHA, seed and team, historical) |
| Extended A/B matrix, official runs at stop | **0W / 4L / 380U = 0.0% decided** (n=384) | **0W / 0L / 84U = 0.0% decided** (n=84, all no-mod) | 468 official runs, 0 errors / 0 failed orders; all 4 losses were 0.1.0 AVP 1v1 |
| Extended A/B matrix, smoke runs | 12 U (n=12) | 12 U (n=12) | 24 smoke runs, all U, 0 errors / 0 failed orders |

Reading of the A/B comparison: on the original 2-AI map the current jar's existing 100-match active result is 73.74% decided (73/99) versus 0.1.0's 89.80% (88/98); on the 5 fresh 0.1.0 picks the current jar's same-seed historical rows are 4W/1L versus 3W/2L for fresh 0.1.0. Neither jar won a single extended-matrix official match; 0.1.0 lost 4 of 384 and current jar lost 0 of 84, with all remaining matches undecided at the 36,000-tick cap.

## 3. What differs between the old protocol and the extended matrix

Observed differences:
1. **Map set and map preparation.** Old protocol uses the original `test-assets/maps/skirmish/[p3]King of the Middle_spectator_1v1 (2AI).tmx` via `--map=maps/skirmish/...`. Extended uses 12 derived maps under `test-assets/bench-maps/` via `--map=bench-maps/...`. `dev-tests/bench_common.py::build_derived_map` shifts every start `team i -> i+1` (dropping starts 6..7 on `[p8]Bridges Over Lava`), and adds `team_info` objects for teams 1..N with `allyGroup` 0/1 and `credits=4000`; it states it does not change terrain/items/triggers. The old map has no `team_info` objects. Starting units also differ: the old map gives each active team `commandCenter + builder + tank`; 11 of 12 derived maps give each team only `commandCenter + builder` (the exception, `[p4]Circle Control (4p).tmx`, gives `builder + commandCenter + builder`).
2. **Team 0 occupancy.** Not a distinguishing difference in the observed runs: both old and extended logs contain `Player had no starting units (Team: A)`. Derived maps do additionally create explicit `team_info` objects for teams 1..N and shift source starts from 0..N-1 to 1..N, which is a real structural difference, but team A is empty in both.
3. **Area Control.** Old runs have Area Control disabled (all five: `Mod: 'Area Control' - Memory use:0.00 mb - disabled  (disabled)`). Extended runs have it enabled as a fixed harness mod (`Mod: 'Area Control' - Memory use:0.00 mb`). Its effect is map-dependent: `AreaControlMode` requires `Zone` objects and `area_control_score_limit`; among the 12 derived maps only `[p4]Circle Control (4p).tmx` contains `control_zone` objects and those map properties. The other 11 derived maps have no Zone objects or area-control properties, and the selected extended logs contain no `Area Control active` / `wins by area control` messages. Thus Area Control cannot explain the all-U result across the 11 maps without zones; it could only affect Circle Control runs.
4. **`commandedTeams` and `teamStrategyShare` flags.** Old protocol passes neither (`init ... commandedTeams= teamStrategyShare=true`). Extended passes `commandedTeams=[targetTeam]` for 1v1 and `[1,3]` / `[1,3,5]` or `[2,4]` / `[2,4,6]` for 2v2/3v3, plus `teamStrategyShare=true`. In code, `teamStrategyShare` defaults to `true` (`CommanderConfig.java`), so that flag does not change 1v1 behavior; for 1v1, `commandedTeams` reduces to the single target team. These flags are therefore not a plausible explanation for the all-U 1v1 results, though they do change multi-team coordination in 2v2/3v3.
5. **RNG seed properties.** Old protocol sets only `rwcommander.team1.rng_seed=seed`; extended sets `rwcommander.rng_seed=seed` plus `rwcommander.team{t}.rng_seed=seed` for every commanded team. This changes deterministic option draws, especially for target team 2, but there is no evidence that it turns decisive matches into 36,000-tick non-terminations.
6. **External mods and formation.** Extended includes EK/AVP/ChaosRust arms and 2v2/3v3 formations; old protocol is classifier-only 1v1. External mods cannot explain the all-U result because the extended no-mod arms are also all U: 96/96 U for 0.1.0 no-mod and 84/84 U for current no-mod at the stop point.

Best-supported explanation: **the map/protocol difference between the original `[p3]King of the Middle_spectator_1v1 (2AI).tmx` and the 12 derived bench maps**. Evidence:
- Old protocol: 5/5 decided (3 W, 2 L), with wins at 3,360–5,280 ticks and the two losses at 11,030 and 33,260 ticks.
- Extended matrix at stop: 468 official runs, 0 wins, 4 losses (all 0.1.0 AVP 1v1), 464 undecided. For 0.1.0: 380 U + 4 L; for current: 84 U.
- The only behavioral 1v1 changes relative to the old protocol are the map (and the extra seed property); `teamStrategyShare` is already the default, and Area Control is inert on 11 of 12 derived maps. The selected extended 1v1 runs still had both sides alive at 36,000 ticks (e.g., 60 own units / 18,800 power vs 86 enemy units / 111,150 power), consistent with non-terminating map/matchups rather than a crash or failed orders (0 errors / 0 failed orders in every run).
- This is a supported inference, not an isolated causal proof: the data do not separate terrain/layout, starting-unit composition, team shift/`team_info`, and the specific opponent mix. Isolating the cause would require controlled runs on the old map with the extended flags and on derived maps without them.

## 4. Final answers

1. **Is the old-protocol win path alive today for 0.1.0 and for the current jar?**
   - **0.1.0: yes.** The fresh 5-match old-protocol run is **3W / 2L / 0U = 60.0% decided** (wins at 3,360, 3,840 and 5,280 ticks; losses at 11,030 and 33,260 ticks). This is direct evidence that 0.1.0 can still win on the original map. It cannot confirm or refute the historical 89.80% (n=5).
   - **Current jar: yes, based on existing runs, not a fresh run today.** No current-jar match was run in this session. The existing 100-match active old-protocol benchmark on the same jar SHA (`98fc934a...`) is **73W / 26L / 1U = 73.74% decided** (95% CI 64.30-81.40; win share 73.00%), and the same 5 seed/team picks were 4W/1L in those historical batch files. Its win path on the original map is therefore documented and alive; a fresh current-jar 5-match rerun was not performed.

2. **Protocol differences and which best explains the all-U extended result.**
   - Differences: original `[p3]King of the Middle_spectator_1v1 (2AI).tmx` vs 12 derived bench maps (start shift `team i -> i+1`, added `team_info` ally groups/credits); old map gives each active team `commandCenter + builder + tank`, while 11/12 bench maps give `commandCenter + builder` (Circle Control gives `builder + commandCenter + builder`); team 0 is empty in both; Area Control is disabled in old runs and enabled by the extended harness, but only Circle Control contains `control_zone` objects/area-control properties; `commandedTeams` is empty in old runs and set per formation in extended runs, while `teamStrategyShare=true` is the default in both.
   - Best-supported explanation: **the map set/protocol difference**, especially the original 2-AI spectator map versus the derived bench maps. Team 0 emptiness is identical, Area Control is inert on 11/12 bench maps, `teamStrategyShare` is the default, and 1v1 `commandedTeams` reduces to the single target team. The no-mod extended arms alone are 96/96 U for 0.1.0 and 84/84 U for current, so external mods are not required to produce the all-U result. The data cannot isolate which map property (layout/terrain, starting-unit composition, team shift/`team_info`, or opponent mix) is responsible; that would need controlled runs.
   - The 4 extended losses were all 0.1.0 AVP 1v1 runs; the selected 0.1.0 AVP 1v1 loss ended at tick 17760 after the engine logged team B defeated and wiped out.

3. **Limits.**
   - Small samples where applicable: the fresh old-protocol recheck is n=5 (not enough to confirm or refute 89.8%); the extended analysis uses 5 selected runs out of 468 completed official runs; the current jar's 384 official extended rows are incomplete (84 completed, all no-mod; 300 not completed).
   - The extended matrix was stopped early at 468/768 official runs; 294 rows remain pending and 6 stopped mid-flight remain running.
   - Analysis is text-only: reports (`report-t*.txt`), stdout excerpts, existing result JSON files (`EXTENDED_BENCHMARK_RESULTS.json`, `OLD_PROTOCOL_5_RESULTS.json`, `PHASE36_ECONOMY_LARGE_*`). Replays were not viewed and no screenshots were used. The exact event causing the AVP 1v1 loss at tick 17760 cannot be read from these text artefacts alone.
   - The four extended losses were all AVP 1v1 runs with the 0.1.0 jar; there are no extended wins for either jar.
   - Causal attribution between map properties is not established; the comparison identifies a best-supported difference, not a measured single-cause effect.
