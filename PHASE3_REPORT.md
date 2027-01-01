# Phase 3 Report — Control-layer simplification, late-game scaling, local-order odds

Date: 2026-12-29
Repo: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier`

Post-implementation benchmark status: **Phase 3 is NOT validated for Phase 4 yet** (see final decision after 48 spectator-map matches).

## Verdict

All four Phase 3 items are complete and verified:

1. **Failure review:** done from the Phase 2 logs. The two observer UNKNOWN matches were benchmark tick-limit stalemates, not failures. The two active losses were close-quarters losses where the old stacked vetoes (cooldown/dwell/hazard) blocked defensive or production options while the base was under attack. No separate bug fix was added beyond the Phase 3 control-layer simplification.
2. **Stacked control-layer conflicts:** `Validator` is now legality-only; `HysteresisLock` in `DecisionDecoder` is the single owner of posture stability; `FeasibilityGuard` remains the safety guard and its vetoes are preserved.
3. **Late-game feature saturation:** scalar features now use log-relative or soft-distance scaling instead of hard clamps; synthetic extreme-value checks pass.
4. **Local-order odds:** `LocalOrderOdds` scores each visible contact using nearby own combat power and clustered enemy power; attack and Layer 1 engage use it, and the result is exposed in `DecisionOption`, the journal, and option summaries/notes.

**Verification evidence:**
- Regression suite: **119/119 checks passed** (`python dev-tests/run_regression.py`).
- New Phase 3 probe: **23/23 checks passed** (also included in the regression run).
- Jar built: `dist/rw-commander.jar`, size `45,378,574` bytes, SHA-256 `55912d4300f809c6dcdd5a1dac39415f2536be421638641573038c1d393922f1`, modified `2026-12-29 01:40:11 +0800`.
- No RWX, ONNX/model-path, parallel-architecture, or playtest-jar changes. The playtest jar remains at its pre-Phase-3 timestamp `2026-12-28 21:43:09 +0800`, SHA-256 `aa9cb29c8339e4390c325f4533c456c18cdc2999fe2291774a75c3dd2d098a96`.

---

## 1. Quick failure review (Phase 2 spectator-map logs)

Source: `dev-tests/ab-runs/` commander journals and reports, summarized in `PHASE2_BENCHMARK_REPORT.md`.

### Active losses

| Match | Commander team | Result | Key evidence |
|---|---|---|---|
| `bench-kingmiddle-t2-active-s20261230` | Team C (teamId=2) | Lost, 6220 ticks, winner Team B | Base under attack from the first decision at tick 60. `ownPower` stayed ~350–2450 while `visibleEnemyPower` was ~3850–7150. At tick 3840 the commander chose `expand` while `baseUnderAttack=true` because `defend` was vetoed with `cooldown (30 ticks left)`; at tick 4320 `hold` because `expand` was on cooldown and `defend`/`scout` were vetoed by `target is inside a hazardous sector (recent mass loss)`. By tick 5760 only a builder and one anti-air turret remained. Orders were accepted (0 failed). |
| `bench-kingmiddle-t1-active-s20261232` | Team B (teamId=1) | Lost, 6260 ticks, winner Team C | Base under attack from tick 60. Commander repeatedly issued accepted `L1_DEFEND`/`defend` orders, but at tick 4320 `produce` was vetoed by `target is inside a hazardous sector (recent mass loss)`, and at ticks 4800–5760 the commander selected `hold` under cooldown/hazard vetoes. Own units fell to one `extractorT2` with `ownPower=0.0` while enemy power rose to ~5100. Orders were accepted (0 failed). |

**Causes:**
- These were not execution failures: the reports show `orders failed: 0` and `orders vetoed at submit: 0`.
- Both were immediate close-quarters games: the enemy Command Center was about 100 px away and the base was under attack from tick 60.
- The old stacked cooldown/dwell/hazard gates caused the commander to choose `expand` or `hold` while under direct attack. This is the control-layer conflict Phase 3 item 2 addresses; it is not claimed as a proved win-rate fix because no new live A/B was run in Phase 3.
- Stock-AI pressure and the map's close starting positions also contributed. The commander had no combat units left late in the second match and no builder left after tick 4800.

### Observer UNKNOWN matches

| Match | Commander team | Result | Key evidence |
|---|---|---|---|
| `bench-kingmiddle-t1-observe-s20261228` | Team B (teamId=1) | UNKNOWN, 36000 ticks | No defeat line; both sides alive and fully developed. At tick 36000 own power ~41,500 vs visible enemy ~28,600; own units included 3 land factories, 2 air factories, 10 anti-air turrets and many combat units. |
| `bench-kingmiddle-t2-observe-s20261230` | Team C (teamId=2) | UNKNOWN, 36000 ticks | No defeat line; both sides alive and fully developed. At tick 36000 own power ~33,650 vs visible enemy ~72,850; own Command Center still alive. |

**Cause:** benchmark tick limit (10 minutes at 60 ticks/s), not a game crash, not a commander failure. In `observeOnly=true` the commander does not issue orders, so these runs show stock-AI-vs-stock-AI stalemates that simply did not finish before the 36000-tick limit.

---

## 2. Control-layer conflict simplification

### What was changed

- **`rw-commander-mod/src/rwcommander/Validator.java`**
  - `validate(...)` now checks **legality only**: option has a unit, every listed unit still exists, resources/credits are available, and target coordinates are inside the map.
  - It no longer implements dwell timers, cooldowns, or repeat caps.
  - It preserves an existing upstream veto (`if (o.vetoReason != null) continue;`), so `FeasibilityGuard` and any other safety veto is not overwritten.
  - The old overload with cooldown/repeat arguments is kept as a deprecated shim that ignores those arguments.
- **`rw-commander-mod/src/rwcommander/CommanderMod.java`**
  - Safety check still runs before legality: `applyFeasibilityGuard(snap, options)` and `applyFeasibilityGuard(snap, layer1Options)`, then `validator.validate(...)` for both layers.
- **`rw-commander-mod/src/rwcommander/engine/DecisionDecoder.java`**
  - `HysteresisLock` remains the single owner of posture stability through `teamLock` and `individualLock` (`.choose(...)` calls).
- **`rw-commander-mod/src/rwcommander/engine/FeasibilityGuard.java`**
  - Unchanged safety responsibilities: unreachable terrain, no live builder, hazardous-sector checks, and emergency defense protection.

### Probe evidence

`dev-tests/Phase3Probe.java` verifies:
- An upstream feasibility veto is preserved by `Validator`.
- A legal `DEFEND` option is not vetoed after 10 repeated validations (no repeat cap or cooldown).
- `FeasibilityGuard` still vetoes a `BUILD` option when no live builder exists.
- `HysteresisLock` still holds inside its minimum lock time and switches after the lock when margin is met.

---

## 3. Late-game feature saturation fix

### What was changed

File: `rw-commander-mod/src/rwcommander/arch/FeatureEncoder.java`

- Added `FeatureEncoder.logSoftCap(value, reference)`:
  - returns `0.0` for non-positive/zero values,
  - returns `0.5` at the reference value,
  - keeps increasing for large values and approaches `1.0` without saturating at the reference,
  - sanitizes infinite/NaN inputs.
- Added `FeatureEncoder.softDistance(distance, reference)`:
  - `0 px -> 1.0`, `reference px -> 0.5`,
  - decays smoothly and stays above zero instead of hard-clamping long distances to a flat value.
- Replaced hard clamp-style normalization for the scalar features used by the model, including:
  - `S_CREDITS`, `S_INCOME`, `S_AFFORDABLE`
  - `S_OWN_UNITS`, `S_OWN_POWER`, `S_OWN_BUILDINGS`, `S_OWN_BUILDERS`, `S_OWN_HARVESTERS`
  - capability counts (`S_COMBAT_GROUND`, `S_COMBAT_AIR`, `S_ANTI_AIR`, `S_ARTILLERY`, `S_MOBILITY`, `S_HARVESTER_CAP`, `S_BUILDER_POWER`, `S_TRANSPORT_CAP`, `S_SCOUT`)
  - `S_ARMY_RATIO`, `S_FACTORIES`
  - target distance `S_TARGET_DIST` and target DPS
  - `S_ENEMIES`, `S_ENEMY_POWER`, `S_THREAT_NEAR_BASE`, `S_NEAREST_ENEMY`, `S_ENEMY_AIR`, `S_ENEMY_ARMORED`
  - map counts and nearest-resource distance.

### Synthetic extreme-value evidence (Phase3Probe)

- `logSoftCap(20000, 20000) == 0.5`.
- `logSoftCap` is strictly ordered for `20k < 1M < 1B` and remains `< 1.0`.
- `logSoftCap(infinity, 20000)` is bounded and `logSoftCap(-10, 20000) == 0`.
- `softDistance(0, 4000) == 1.0`, `softDistance(4000, 4000) == 0.5`, and `softDistance(4,000,000, 4000)` is `> 0` and `< 0.5`.
- Synthetic snapshots at 20k credits / 1 own unit / 1 enemy vs 1M credits / 50 vs 50 vs 1B credits / 200 vs 200:
  - `S_CREDITS`, `S_OWN_UNITS`, `S_OWN_POWER`, `S_ENEMY_POWER`, and `S_ENEMIES` are all strictly increasing across the three states.
- Extreme features are finite and within `[0, 1]`; `Double.MAX_VALUE` credits stays finite/bounded.

---

## 4. Local-order odds

### New file

`rw-commander-mod/src/rwcommander/LocalOrderOdds.java`

- Defaults:
  - `DEFAULT_OWN_RADIUS_PX = 1500.0`
  - `DEFAULT_ENEMY_CLUSTER_RADIUS_PX = 600.0`
- `selectBest(...)` evaluates each visible enemy contact:
  - local enemy power = sum of power of visible enemies within the enemy cluster radius;
  - local own power = sum of power of own non-building, non-builder combat units within the own radius;
  - `winProbability = localOwnPower / (localOwnPower + localEnemyPower)` (0 when both are zero);
  - `feasible = localOwnUnits > 0 && localOwnPower >= localEnemyPower * attackPowerRatio`;
  - picks the contact with highest win probability; ties prefer the contact closer to the base, then lower enemy id.
- `applyTo(DecisionOption)` fills the new option fields.

### Config

File: `rw-commander-mod/src/rwcommander/CommanderConfig.java`

- `attackPowerRatio = 0.75`
- `localOrderRadiusPx = 1500.0`
- `localEnemyClusterRadiusPx = 600.0`
- All three are configurable through the existing properties path and have sane fallback values.

### Integration

- `OptionGenerator.attack(...)` now uses `LocalOrderOdds.selectBest(...)` instead of comparing total own power with total visible enemy power. It targets the selected local contact and logs a `local-order ...` summary/note.
- `Layer1Controller.engage(...)` uses the same local-order selection and target.
- `DecisionOption` gained:
  - `localOrderOdds`
  - `localPowerRatio`
  - `localOwnPower`
  - `localEnemyPower`
  - `localOrderTargetTypeId`
  - `localOrderUnits`
- `DecisionJournal` serializes these as JSONL fields on each option:
  - `"localOrderOdds"`
  - `"localPowerRatio"`
  - `"localOwnPower"`
  - `"localEnemyPower"`
  - `"localOrderTargetTypeId"`
  - `"localOrderUnits"`

### Probe and live-log evidence

`dev-tests/Phase3Probe.java` verifies:
- A setup where total-visible attack is impossible (`own 500 < 75% of visible 50,200`) still selects the weak nearby contact: `localOwnPower=500`, `localEnemyPower=200`, `winProbability=500/700`.
- `OptionGenerator` attack is feasible with the local odds and keeps the stable `attack` option id.
- Layer 1 `L1_ENGAGE` uses the same local-order target and odds.
- Enemy units inside the 600 px cluster radius combine into local enemy power; an enemy outside the radius does not inflate it.
- The journal emits `localOrderOdds`, `localOrderTargetTypeId`, `localPowerRatio`, `localOwnPower`, `localEnemyPower`, and `localOrderUnits` for both Layer 2 attack and Layer 1 engage.

Live regression journals also contain the fields. Example from `dev-tests/runs/visible/commander-logs/commander-t1-20261229-014023.jsonl` at tick 60:

```json
{"id":"attack","localOrderOdds":0.5,"localOwnPower":350.0,"localEnemyPower":350.0,"localOrderTargetTypeId":"c_tank","localOrderUnits":1}
```

(Exact field order in the journal follows the serializer; the values above are from the actual regression run.)

---

## Verification commands and results

```text
cd C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier
bash rw-commander-mod/build.sh
  -> Built dist/rw-commander.jar  (45,378,574 bytes)

python dev-tests/run_regression.py
  -> RESULT: 119/119 checks passed
  -> ALL CHECKS PASSED
  -> phase-3 probe passes: passed=23 failed=0

sha256sum dist/rw-commander.jar
  -> 55912d4300f809c6dcdd5a1dac39415f2536be421638641573038c1d393922f1
```

Regression log saved at `dev-tests/phase3-regression.txt`.

---

## Phase 3 validation benchmark (spectator map only)

Command:

```text
python dev-tests/run_ab.py --benchmark --reuse --seeds 20261228,20261229,20261230,20261231,20261232,20261233 --cases '[p3]King of the Middle_spectator_1v1 (2AI).tmx@1;[p3]King of the Middle_spectator_1v1 (2AI).tmx@2' --benchmark-report PHASE3_VALIDATION_REPORT.md --benchmark-json PHASE3_VALIDATION_RESULTS.json
```

- Result: `RUN_COUNT=24`, exit code 0, no starting-unit failures.
- Scope: only `[p3]King of the Middle_spectator_1v1 (2AI).tmx`; zero `[p2]` matches.
- Arm/orientation matrix: 6 seeds x 2 orientations (`targetTeam=1` -> Team B, `targetTeam=2` -> Team C) x 2 arms (`observeOnly=true/false`).
- Artifact unchanged: `dist/rw-commander.jar`, SHA-256 `55912d4300f809c6dcdd5a1dac39415f2536be421638641573038c1d393922f1`.
- Detailed generated report: `PHASE3_VALIDATION_REPORT.md`; raw aggregates: `PHASE3_VALIDATION_RESULTS.json`.

### Aggregate summary by arm

| Arm | Matches | W/L/U | Win rate W/(W+L) | Win share W/valid | Avg ticks (duration) | L2 hold pooled | L1_HOLD pooled | Sweeper fires/skips | Lease skip share | Fires per 1000 ticks | Failed orders/errors |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 3/1/8 | 75.0% | 25.0% | 26719.2 (445.3s) | 44/728 (6.0%) | 222/728 (30.5%) | 0/0 | n/a | 0.00 | 0/0 |
| observeOnly=false | 12 | 9/2/1 | 81.8% | 75.0% | 10330.8 (172.2s) | 15/266 (5.6%) | 67/266 (25.2%) | 115/1329 | 92.0% | 0.93 | 0/0 |

UNKNOWN is not counted as a win. By orientation (W/L/U, win share):

| targetTeam | Commander team | observeOnly=true | observeOnly=false |
|---:|---|---|---|
| 1 | Team B | 0/1/5 (0.0%) | 5/1/0 (83.3%) |
| 2 | Team C | 3/0/3 (50.0%) | 4/1/1 (66.7%) |

### Per-match results

`c=credits, u=units(combat), p=power`. `@18000` is the nearest snapshot at/before tick 18000; `End` is the final snapshot. Persistence is the position proxy `moveCloser/alivePositional (d=dead, m=missing)` at +30 and +120 ticks; N/A for observeOnly.

| Seed | targetTeam | Cmd team | observeOnly | Winner | Outcome | Ticks (duration) | @18000 | End | L2 hold | L1_HOLD | Failed/errors | Sweeper fires/skips | Persistence |
|---:|---:|---|---:|---|---|---|---|---|---|---|---|---|---|
| 20261228 | 1 | B | true | none | UNKNOWN | 36000 (600.0s) | t17760: 611c/18u(7c)/4550p | t36000: 3242c/100u(38c)/30600p | 2/76 (2.6%) | 16/76 (21.1%) | 0/0 | 0/0 | N/A |
| 20261228 | 1 | B | false | C | LOST | 5480 (91.3s) | t5280: 2169c/1u(0c)/0p | t5280: 2169c/1u(0c)/0p | 4/12 (33.3%) | 4/12 (33.3%) | 0/0 | 2/111 | +30 4/34 (d0,m0); +120 4/34 (d0,m0) |
| 20261228 | 2 | C | true | none | UNKNOWN | 36000 (600.0s) | t17760: 2503c/21u(12c)/7750p | t36000: 249c/10u(5c)/4500p | 1/83 (1.2%) | 18/83 (21.7%) | 0/0 | 0/0 | N/A |
| 20261228 | 2 | C | false | C | WON | 8640 (144.0s) | t8160: 1353c/24u(10c)/6800p | t8160: 1353c/24u(10c)/6800p | 0/18 (0.0%) | 0/18 (0.0%) | 0/0 | 9/139 | +30 40/132 (d0,m0); +120 84/132 (d0,m0) |
| 20261229 | 1 | B | true | none | UNKNOWN | 36000 (600.0s) | t17760: 2937c/21u(12c)/8300p | t36000: 1499c/77u(48c)/32850p | 6/87 (6.9%) | 46/87 (52.9%) | 0/0 | 0/0 | N/A |
| 20261229 | 1 | B | false | B | WON | 29760 (496.0s) | t17760: 722c/6u(0c)/0p | t29280: 12738c/9u(3c)/2200p | 5/63 (7.9%) | 46/63 (73.0%) | 0/0 | 13/93 | +30 16/65 (d0,m0); +120 24/61 (d0,m5) |
| 20261229 | 2 | C | true | none | UNKNOWN | 36000 (600.0s) | t17760: 12979c/20u(14c)/9650p | t36000: 12054c/32u(14c)/12600p | 3/82 (3.7%) | 15/82 (18.3%) | 0/0 | 0/0 | N/A |
| 20261229 | 2 | C | false | none | UNKNOWN | 36000 (600.0s) | t17760: 1707c/38u(10c)/5550p | t36000: 4720c/111u(49c)/31650p | 1/80 (1.2%) | 11/80 (13.8%) | 0/0 | 53/270 | +30 437/679 (d0,m3); +120 582/659 (d0,m13) |
| 20261230 | 1 | B | true | none | UNKNOWN | 36000 (600.0s) | t17760: 1876c/13u(1c)/350p | t36000: 1238c/51u(17c)/11450p | 15/82 (18.3%) | 38/82 (46.3%) | 0/0 | 0/0 | N/A |
| 20261230 | 1 | B | false | B | WON | 3360 (56.0s) | t2880: 4563c/8u(4c)/2450p | t2880: 4563c/8u(4c)/2450p | 0/7 (0.0%) | 0/7 (0.0%) | 0/0 | 3/56 | +30 5/32 (d0,m0); +120 11/32 (d0,m0) |
| 20261230 | 2 | C | true | C | WON | 12480 (208.0s) | t12000: 12767c/4u(1c)/700p | t12000: 12767c/4u(1c)/700p | 5/26 (19.2%) | 5/26 (19.2%) | 0/0 | 0/0 | N/A |
| 20261230 | 2 | C | false | C | WON | 7680 (128.0s) | t7200: 4430c/17u(7c)/4550p | t7200: 4430c/17u(7c)/4550p | 0/16 (0.0%) | 0/16 (0.0%) | 0/0 | 6/87 | +30 40/103 (d0,m0); +120 53/103 (d0,m0) |
| 20261231 | 1 | B | true | none | UNKNOWN | 36000 (600.0s) | t17760: 3939c/18u(7c)/4400p | t36000: 5260c/114u(62c)/49300p | 2/83 (2.4%) | 23/83 (27.7%) | 0/0 | 0/0 | N/A |
| 20261231 | 1 | B | false | B | WON | 4320 (72.0s) | t3840: 907c/7u(2c)/1400p | t3840: 907c/7u(2c)/1400p | 0/9 (0.0%) | 0/9 (0.0%) | 0/0 | 4/60 | +30 5/43 (d0,m0); +120 15/43 (d0,m0) |
| 20261231 | 2 | C | true | none | UNKNOWN | 36000 (600.0s) | t17760: 900c/21u(12c)/7400p | t36000: 82c/21u(13c)/7000p | 3/82 (3.7%) | 18/82 (21.9%) | 0/0 | 0/0 | N/A |
| 20261231 | 2 | C | false | C | WON | 5280 (88.0s) | t4800: 7275c/9u(6c)/3850p | t4800: 7275c/9u(6c)/3850p | 0/11 (0.0%) | 0/11 (0.0%) | 0/0 | 5/160 | +30 21/73 (d0,m0); +120 33/73 (d0,m0) |
| 20261232 | 1 | B | true | none | UNKNOWN | 36000 (600.0s) | t17760: 1845c/25u(15c)/9500p | t36000: 12511c/90u(41c)/37500p | 2/84 (2.4%) | 38/84 (45.2%) | 0/0 | 0/0 | N/A |
| 20261232 | 1 | B | false | B | WON | 4320 (72.0s) | t3840: 6113c/7u(3c)/2100p | t3840: 6113c/7u(3c)/2100p | 0/9 (0.0%) | 0/9 (0.0%) | 0/0 | 4/60 | +30 13/45 (d0,m0); +120 15/45 (d0,m0) |
| 20261232 | 2 | C | true | C | WON | 9120 (152.0s) | t8640: 11c/6u(4c)/3200p | t8640: 11c/6u(4c)/3200p | 4/19 (21.1%) | 3/19 (15.8%) | 0/0 | 0/0 | N/A |
| 20261232 | 2 | C | false | B | LOST | 9050 (150.8s) | t8640: 2245c/1u(0c)/0p | t8640: 2245c/1u(0c)/0p | 5/20 (25.0%) | 6/20 (30.0%) | 0/0 | 8/120 | +30 6/56 (d0,m0); +120 19/52 (d0,m4) |
| 20261233 | 1 | B | true | C | LOST | 4790 (79.8s) | t4320: 2179c/1u(0c)/0p | t4320: 2179c/1u(0c)/0p | 1/10 (10.0%) | 2/10 (20.0%) | 0/0 | 0/0 | N/A |
| 20261233 | 1 | B | false | B | WON | 3840 (64.0s) | t3360: 2047c/7u(4c)/2450p | t3360: 2047c/7u(4c)/2450p | 0/8 (0.0%) | 0/8 (0.0%) | 0/0 | 2/103 | +30 3/36 (d0,m0); +120 15/36 (d0,m0) |
| 20261233 | 2 | C | true | C | WON | 6240 (104.0s) | t5760: 1561c/11u(5c)/3350p | t5760: 1561c/11u(5c)/3350p | 0/14 (0.0%) | 0/14 (0.0%) | 0/0 | 0/0 | N/A |
| 20261233 | 2 | C | false | C | WON | 6240 (104.0s) | t5760: 6824c/13u(8c)/4900p | t5760: 6824c/13u(8c)/4900p | 0/13 (0.0%) | 0/13 (0.0%) | 0/0 | 6/70 | +30 30/84 (d0,m0); +120 38/84 (d0,m0) |

### Comparison with the Phase 2 baseline

| Metric | Phase 2 observeOnly | Phase 3 observeOnly | Phase 2 active | Phase 3 active |
|---|---:|---:|---:|---:|
| W/L/U | 7/3/2 | 3/1/8 | 10/2/0 | 9/2/1 |
| Win rate W/(W+L) | 70.0% | 75.0% | 83.3% | 81.8% |
| Win share W/valid | 58.3% | 25.0% | 83.3% | 75.0% |
| L2 hold pooled | 37/431 (8.6%) | 44/728 (6.0%) | 14/171 (8.2%) | 15/266 (5.6%) |
| L1_HOLD pooled | 144/431 (33.4%) | 222/728 (30.5%) | 19/171 (11.1%) | 67/266 (25.2%) |
| Avg game ticks | 16369.2 | 26719.2 | 6720.0 | 10330.8 |
| Sweeper fires per 1000 ticks | 0.00 | 0.00 | 0.89 | 0.93 |
| Lease skip share | n/a | n/a | 94.7% | 92.0% |
| Failed orders/errors | 0/0 | 0/0 | 0/0 | 0/0 |

### Interim decision after the first 24 matches

**Not fully validated under the strict hold-or-improve rule; Phase 4 is not started.** The specific regression is active-arm `L1_HOLD`: 19/171 (11.1%) in Phase 2 -> 67/266 (25.2%) in Phase 3 (+14.1 percentage points, 2.27x). Active win share also fell from 83.3% to 75.0% because one match became UNKNOWN (9W/2L/1U vs 10W/2L), and active average game length rose from 6720 to 10330.8 ticks; observeOnly win share fell from 58.3% to 25.0% as 8 of 12 runs hit the 36000-tick limit.

Evidence quality and caveats:

- The active L1_HOLD regression is concentrated: 9 of the 12 active matches had 0% L1_HOLD; the largest contributor was seed 20261229 targetTeam=1 (46/63 = 73.0% HOLD, 29760 ticks, WON). Excluding that match, active L1_HOLD is 21/203 (10.3%), slightly better than Phase 2. So the pooled regression may be a long-stalemate outlier rather than systemic passivity, but the measured metric did regress.
- L2 hold improved in both arms (observe 8.6% -> 6.0%, active 8.2% -> 5.6%), observe L1_HOLD improved (33.4% -> 30.5%), and all 24 matches had 0 failed orders and 0 errors.
- RWX's global seed is uncontrolled and differs every match; all A/B differences are descriptive, not causal.
- The spectator map is the only clean map, and it ran all 24 matches successfully. The two `[p2]` maps are still excluded because Team A is the engine Player slot there.

---

## Phase 3 hold-streak diagnostic (seed 20261229, targetTeam=1, active)

Match: `bench-kingmiddle-t1-active-s20261229` (`dev-tests/ab-runs/bench-kingmiddle-t1-active-s20261229`), commander Team B, `observeOnly=false`, 29,760 ticks (496.0s), WON. It had 63 decisions, 46 `L1_HOLD` (73.0%), 5 `hold` at Layer 2 (7.9%), and 13 idle-sweeper fires / 93 lease skips. Raw journal: `commander-logs/commander-t1-20261229-020007.jsonl`; full 46-row dump: `PHASE3_HOLD_DIAGNOSTIC.json`.

| L1_HOLD cause | Count | Evidence |
|---|---:|---|
| No combat units (L1_ENGAGE unavailable; mostly builder only; L1_DEFEND unavailable) | 40 | `L1_ENGAGE`: `no combat units`; `L1_DEFEND`: `no visible enemy near base` (32) or `no combat unit can hit scout` (8) |
| Local odds below required threshold | 3 | `L1_ENGAGE`: `no local order meets attackPowerRatio 0.75` |
| Engage feasible but vetoed by safety guard | 2 | `FeasibilityGuard`: `target is inside a hazardous sector (recent mass loss)` |
| Engage feasible and unvetoed, but architecture focus hint chose HOLD | 1 | seq 62, tick 28800 |

Raw examples for every non-"no combat units" HOLD (plus first HOLDs):

| Seq | Tick | Base attacked | L2 chosen | Own mobile units | Visible enemies | L1_ENGAGE odds/ratio/own/enemy/units/target | L1_ENGAGE status | L1_DEFEND status |
|---:|---:|---|---|---|---|---|---|---|
| 10 | 4320 | true | produce | 2 builder | 3 (CC + 2 scouts near base) | n/a | infeasible: `no combat units` | infeasible: `no combat unit can hit scout` |
| 11 | 4800 | true | expand | none | 3 (CC + 2 scouts near base) | n/a | infeasible: `no combat units` | infeasible: `no combat unit can hit scout` |
| 14 | 6240 | true | expand | 1 c_artillery, 1 scout, 1 builder | 4 scouts at (611,1829), (610,1873), (635,1819), (614,1851) | `0.3636 / 0.5714 / 1600 / 2800 / 2 / scout` | infeasible: below `0.75` | feasible but vetoed: hazardous sector (recent mass loss) |
| 15 | 6720 | true | retreat | 1 scout, 1 hoverTank, 1 builder | 4 scouts at (621,1834), (609,1877), (636,1818), (613,1855) | `0.2911 / 0.4107 / 1150 / 2800 / 2 / scout` | infeasible: below `0.75` | feasible but vetoed: hazardous sector (recent mass loss) |
| 16 | 7200 | false | hold | 1 hoverTank, 1 builder | 3 scouts at (668,1884), (681,1901), (648,1892) | `0.1765 / 0.2143 / 450 / 2100 / 1 / scout` | infeasible: below `0.75` | infeasible: `no visible enemy near base` |
| 61 | 28320 | false | expand | 2 scout, 1 builder | 2 scouts at (2128,1536), (2110,1524) | `0.5000 / 1.0000 / 1400 / 1400 / 2 / scout` | feasible but vetoed: hazardous sector (recent mass loss) | infeasible: `no visible enemy near base` |
| 62 | 28800 | false | expand | 3 scout, 1 dropship, 1 builder | 2 scouts at (1884,1729), (1867,1743) | `0.6744 / 2.0714 / 2900 / 1400 / 4 / scout` | **feasible, no veto** | infeasible: `no visible enemy near base` |
| 63 | 29280 | false | expand | 2 scout, 1 dropship, 2 builder | 1 scout at (1940,1672) | `0.7586 / 3.1429 / 2200 / 700 / 3 / scout` | feasible but vetoed: hazardous sector (recent mass loss) | infeasible: `no visible enemy near base` |

Additional diagnosis facts:

- All 46 HOLD decisions were timer-triggered. Layer 2 still chose: `produce` 19, `expand` 21, `retreat` 1, `hold` 5. So `L1_HOLD` was usually "no tactical combat order", not "whole team idle".
- Visible enemy counts per HOLD: 3 enemies in 41, 4 in 2, 2 in 2, 1 in 1. Across the 46 HOLDs the only visible enemy types were `scout` (134 sightings) and `commandCenter` (2 sightings); visible enemy distance from base ranged from 52.8 px to 1871.0 px.
- Own mobile/combat unit counts at HOLD: 0 combat units in 40 decisions; 1 in 1; 2 in 3; 3 in 1; 4 in 1. The journal records unit type/count, not per-unit own positions; L1 orders submitted during HOLDs were empty (`hold: no command issued`).
- Of the 46 HOLDs, 39 occurred while the match was not flagged `baseUnderAttack`; 10 occurred while `baseUnderAttack=true`.
- The only unvetoed feasible engage during a HOLD was seq 62 (tick 28800): `L1_ENGAGE` was legal with `localOrderOdds=0.6744`, `localPowerRatio=2.0714`, `localOwnPower=2900`, `localEnemyPower=1400`, `localOrderUnits=4`, target `scout`. The Layer 1 selection was `authority=architecture reason=architecture focus hint`, `architectureHint=L1_HOLD`, so the local model chose HOLD over the legal engage. This is not a local-order-odds dead-end: the local-order calculation produced and exposed favorable odds and a feasible option; the HOLD came from the higher-level focus hint. The match was subsequently won at tick 29760.
- **Verdict:** justified / not a local-order-odds bug. 40/46 holds had no combat units; 3/46 had odds below the configured threshold; 2/46 were blocked by the safety hazard guard; 1/46 was an explicit architecture HOLD hint despite a feasible engage. No mod code change was made, so the jar was not rebuilt.

---

## Phase 3 confirmation benchmark (6 new seeds)

Command:

```text
python dev-tests/run_ab.py --benchmark --seeds 20261234,20261235,20261236,20261237,20261238,20261239 --cases '[p3]King of the Middle_spectator_1v1 (2AI).tmx@1;[p3]King of the Middle_spectator_1v1 (2AI).tmx@2' --benchmark-report PHASE3_CONFIRMATION_REPORT.md --benchmark-json PHASE3_CONFIRMATION_RESULTS.json
```

- Result: `RUN_COUNT=24`, exit code 0, 24/24 matches completed, 0 failed orders, 0 errors.
- Map: only `[p3]King of the Middle_spectator_1v1 (2AI).tmx`; zero `[p2]` matches.
- Matrix: 6 new seeds (`20261234`–`20261239`) x 2 orientations x 2 arms.
- Jar unchanged: `dist/rw-commander.jar`, SHA-256 `55912d4300f809c6dcdd5a1dac39415f2536be421638641573038c1d393922f1`.
- Generated report: `PHASE3_CONFIRMATION_REPORT.md`; raw JSON: `PHASE3_CONFIRMATION_RESULTS.json`; console log: `PHASE3_CONFIRMATION_RUN.txt`.
- Post-benchmark regression re-run: `python dev-tests/run_regression.py` -> `RESULT: 119/119 checks passed`, phase-3 probe `23/23`; log `PHASE3_CONFIRMATION_REGRESSION.txt`.

### Aggregate summary by arm (confirmation 24)

| Arm | Matches | W/L/U | Win rate W/(W+L) | Win share W/valid | Avg ticks (duration) | Median ticks | L2 hold pooled | L1_HOLD pooled | Sweeper fires/skips | Lease skip share | Fires per 1000 ticks | Failed orders/errors |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 4/3/5 | 57.1% | 33.3% | 21610.8 (360.2s) | 23725.0 | 50/576 (8.7%) | 217/576 (37.7%) | 0/0 | n/a | 0.00 | 0/0 |
| observeOnly=false | 12 | 9/3/0 | 75.0% | 75.0% | 9480.0 (158.0s) | 6000.0 | 78/241 (32.4%) | 87/241 (36.1%) | 98/1168 | 92.3% | 0.86 | 0/0 |

By orientation (W/L/U, win share):

| targetTeam | Commander team | observeOnly=true | observeOnly=false |
|---:|---|---|---|
| 1 | Team B | 2/2/2 (33.3%) | 6/0/0 (100.0%) |
| 2 | Team C | 2/1/3 (33.3%) | 3/3/0 (50.0%) |

### Per-match results (confirmation 24)

`c=credits, u=units(combat), p=power`. `@18000` is the nearest snapshot at/before tick 18000; `End` is the final snapshot. Persistence is the position proxy `moveCloser/alivePositional (d=dead, m=missing)` at +30 and +120 ticks; N/A for observeOnly.

| Seed | targetTeam | Cmd team | observeOnly | Winner | Outcome | Ticks (duration) | @18000 | End | L2 hold | L1_HOLD | Failed/errors | Sweeper fires/skips | Persistence |
|---:|---:|---|---:|---|---|---|---|---|---|---|---|---|---|
| 20261234 | 1 | B | true | C | LOST | 8270 (137.8s) | t8160: 1411c/1u(1c)/600p | t8160: 1411c/1u(1c)/600p | 5/18 (27.8%) | 8/18 (44.4%) | 0/0 | 0/0 | N/A |
| 20261234 | 1 | B | false | B | WON | 10080 (168.0s) | t9600: 2707c/11u(7c)/2900p | t9600: 2707c/11u(7c)/2900p | 5/21 (23.8%) | 12/21 (57.1%) | 0/0 | 11/118 | +30 16/58 (d0,m0); +120 25/58 (d0,m0) |
| 20261234 | 2 | C | true | none | UNKNOWN | 36000 (600.0s) | t17760: 721c/21u(7c)/4400p | t36000: 2435c/83u(29c)/16950p | 0/81 (0.0%) | 27/81 (33.3%) | 0/0 | 0/0 | N/A |
| 20261234 | 2 | C | false | C | WON | 5760 (96.0s) | t5280: 7375c/10u(7c)/4550p | t5280: 7375c/10u(7c)/4550p | 0/12 (0.0%) | 0/12 (0.0%) | 0/0 | 4/171 | +30 25/87 (d0,m0); +120 45/87 (d0,m0) |
| 20261235 | 1 | B | true | B | WON | 5760 (96.0s) | t5280: 369c/8u(4c)/1200p | t5280: 369c/8u(4c)/1200p | 3/12 (25.0%) | 4/12 (33.3%) | 0/0 | 0/0 | N/A |
| 20261235 | 1 | B | false | B | WON | 3840 (64.0s) | t3360: 5717c/8u(4c)/2450p | t3360: 5717c/8u(4c)/2450p | 0/8 (0.0%) | 0/8 (0.0%) | 0/0 | 3/55 | +30 10/40 (d0,m0); +120 16/40 (d0,m0) |
| 20261235 | 2 | C | true | none | UNKNOWN | 36000 (600.0s) | t17760: 16349c/20u(15c)/10150p | t36000: 10574c/29u(19c)/20550p | 1/80 (1.2%) | 29/80 (36.2%) | 0/0 | 0/0 | N/A |
| 20261235 | 2 | C | false | B | LOST | 26410 (440.2s) | t17760: 12c/5u(1c)/350p | t26400: 12c/0u(0c)/0p | 33/57 (57.9%) | 34/57 (59.6%) | 0/0 | 19/132 | +30 25/96 (d0,m0); +120 42/96 (d0,m0) |
| 20261236 | 1 | B | true | none | UNKNOWN | 36000 (600.0s) | t18000: 6021c/24u(12c)/6450p | t36000: 5153c/85u(36c)/35100p | 6/80 (7.5%) | 45/80 (56.2%) | 0/0 | 0/0 | N/A |
| 20261236 | 1 | B | false | B | WON | 3840 (64.0s) | t3360: 1880c/8u(4c)/2450p | t3360: 1880c/8u(4c)/2450p | 0/8 (0.0%) | 0/8 (0.0%) | 0/0 | 3/58 | +30 18/41 (d0,m0); +120 24/41 (d0,m0) |
| 20261236 | 2 | C | true | none | UNKNOWN | 36000 (600.0s) | t17760: 637c/23u(14c)/9000p | t36000: 1175c/33u(17c)/6450p | 2/81 (2.5%) | 34/81 (42.0%) | 0/0 | 0/0 | N/A |
| 20261236 | 2 | C | false | B | LOST | 26270 (437.8s) | t17760: 145c/6u(2c)/600p | t25920: 145c/2u(0c)/0p | 35/56 (62.5%) | 34/56 (60.7%) | 0/0 | 24/99 | +30 36/107 (d0,m1); +120 58/107 (d0,m1) |
| 20261237 | 1 | B | true | B | WON | 14880 (248.0s) | t14400: 785c/15u(9c)/6400p | t14400: 785c/15u(9c)/6400p | 4/31 (12.9%) | 16/31 (51.6%) | 0/0 | 0/0 | N/A |
| 20261237 | 1 | B | false | B | WON | 4320 (72.0s) | t3840: 1996c/6u(2c)/1400p | t3840: 1996c/6u(2c)/1400p | 0/9 (0.0%) | 0/9 (0.0%) | 0/0 | 4/59 | +30 2/40 (d0,m0); +120 7/39 (d0,m1) |
| 20261237 | 2 | C | true | C | WON | 4800 (80.0s) | t4320: 4476c/10u(6c)/3850p | t4320: 4476c/10u(6c)/3850p | 0/10 (0.0%) | 0/10 (0.0%) | 0/0 | 0/0 | N/A |
| 20261237 | 2 | C | false | C | WON | 11040 (184.0s) | t10560: 791c/11u(3c)/1750p | t10560: 791c/11u(3c)/1750p | 0/23 (0.0%) | 0/23 (0.0%) | 0/0 | 12/115 | +30 39/132 (d0,m0); +120 62/132 (d0,m0) |
| 20261238 | 1 | B | true | none | UNKNOWN | 36000 (600.0s) | t17760: 3037c/24u(15c)/11200p | t36000: 1288c/81u(40c)/25950p | 15/80 (18.8%) | 25/80 (31.2%) | 0/0 | 0/0 | N/A |
| 20261238 | 1 | B | false | B | WON | 6240 (104.0s) | t5760: 1228c/7u(3c)/2100p | t5760: 1228c/7u(3c)/2100p | 0/13 (0.0%) | 1/13 (7.7%) | 0/0 | 7/61 | +30 6/50 (d0,m0); +120 13/48 (d0,m2) |
| 20261238 | 2 | C | true | B | LOST | 32570 (542.8s) | t17760: 853c/14u(6c)/3400p | t32160: 274c/1u(1c)/1200p | 12/75 (16.0%) | 26/75 (34.7%) | 0/0 | 0/0 | N/A |
| 20261238 | 2 | C | false | C | WON | 5760 (96.0s) | t5280: 7375c/10u(7c)/4550p | t5280: 7375c/10u(7c)/4550p | 0/12 (0.0%) | 0/12 (0.0%) | 0/0 | 6/78 | +30 25/92 (d0,m0); +120 36/92 (d0,m0) |
| 20261239 | 1 | B | true | C | LOST | 4890 (81.5s) | t4800: 2729c/1u(0c)/0p | t4800: 2729c/1u(0c)/0p | 2/11 (18.2%) | 3/11 (27.3%) | 0/0 | 0/0 | N/A |
| 20261239 | 1 | B | false | B | WON | 3840 (64.0s) | t3360: 5880c/8u(4c)/2450p | t3360: 5880c/8u(4c)/2450p | 0/8 (0.0%) | 0/8 (0.0%) | 0/0 | 2/134 | +30 4/38 (d0,m0); +120 9/38 (d0,m0) |
| 20261239 | 2 | C | true | C | WON | 8160 (136.0s) | t7680: 778c/14u(7c)/4150p | t7680: 778c/14u(7c)/4150p | 0/17 (0.0%) | 0/17 (0.0%) | 0/0 | 0/0 | N/A |
| 20261239 | 2 | C | false | B | LOST | 6360 (106.0s) | t6240: 1045c/1u(0c)/0p | t6240: 1045c/1u(0c)/0p | 5/14 (35.7%) | 6/14 (42.9%) | 0/0 | 3/88 | +30 4/33 (d0,m0); +120 4/32 (d0,m1) |

### What reproduced in confirmation

- **Active hold spikes reproduced in different matches, mainly in collapsed-economy losses.** The original 29,760-tick active win did not recur exactly, but three active matches had high L1_HOLD: seed 20261234 targetTeam=1 (`12/21 = 57.1%` L1_HOLD, won at 10,080 ticks, mostly hazard vetoes and below-ratio), seed 20261235 targetTeam=2 (`34/57 = 59.6%` L1_HOLD, `33/57 = 57.9%` L2 hold, lost at 26,410 ticks), and seed 20261236 targetTeam=2 (`34/56 = 60.7%` L1_HOLD, `35/56 = 62.5%` L2 hold, lost at 26,270 ticks).
- In the two long losses, the team was already in a collapse: by the end it had no combat units, no income, and about 12–145 credits; L2 options (`produce`, `expand`, `defend`, `attack`, `scout`) were all infeasible (`not enough resources`, `no combat units`, `no available production action`), leaving `hold` as the only legal option. Their holds were therefore mechanically justified, not a local-order-odds dead-end.
- Excluding active matches of at least 20,000 ticks (the two confirmation losses), confirmation active L1_HOLD is `19/128 = 14.8%` and L2 hold is `10/128 = 7.8%`, close to the Phase 2 baseline (11.1% / 8.2%). The pooled 36.1% / 32.4% figures are dominated by those two death-spiral losses.
- **Observer UNKNOWN spike partially reproduced:** confirmation observer had `5/12 = 41.7%` UNKNOWN (first batch `8/12 = 66.7%`; combined `13/24 = 54.2%`, vs Phase 2 `2/12 = 16.7%`). Since `observeOnly=true` submits no orders, this is not a commander-decision effect and is most consistent with uncontrolled RWX global-seed / map-stalemate variance.

---

## Combined Phase 3 summary (48 spectator matches)

Combined = first 24 (`PHASE3_VALIDATION_RESULTS.json`) + confirmation 24 (`PHASE3_CONFIRMATION_RESULTS.json`); machine-readable combined summary and all 48 raw entries: `PHASE3_COMBINED_RESULTS.json`.

| Arm | Matches | W/L/U | Win rate W/(W+L) | Win share W/valid | Avg ticks (duration) | Median ticks | L2 hold pooled | L1_HOLD pooled | L1_HOLD excl. all >=20k ticks | Sweeper fires/skips | Lease skip share | Fires per 1000 ticks | Failed orders/errors |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 24 | 7/4/13 | 63.6% | 29.2% | 24165.0 (402.8s) | 36000.0 | 94/1304 (7.2%) | 439/1304 (33.7%) | 41/168 (24.4%) | 0/0 | n/a | 0.00 | 0/0 |
| observeOnly=false | 24 | 18/5/1 | 78.3% | 75.0% | 9905.4 (165.1s) | 6000.0 | 93/507 (18.3%) | 154/507 (30.4%) | 29/251 (11.5%) | 213/2497 | 92.1% | 0.90 | 0/0 |

Additional combined comparisons:

- Active excluding only the original 29,760-tick outlier (seed 20261229 targetTeam=1): `108/444 = 24.3%` L1_HOLD, `88/444 = 19.8%` L2 hold. The original match was therefore not the only source of the elevated hold rate.
- Excluding all active matches of at least 20,000 ticks (4 matches: 29,760 W, 36,000 U, 26,410 L, 26,270 L): active L1_HOLD `29/251 = 11.5%` and L2 hold `19/251 = 7.6%`, essentially the Phase 2 baseline.
- Phase 2 active baseline: 10W/2L/0U, win rate/share `83.3%`, average 6720 ticks, L2 hold 8.2%, L1_HOLD 11.1%, sweeper 0.89 fires/1000 ticks, lease skip share 94.7%, 0 failed orders/errors.
- Phase 2 observer baseline: 7W/3L/2U, win rate 70.0%, win share 58.3%, average 16,369 ticks.
- Combined by orientation: active targetTeam=1 `11W/1L/0U` (91.7% win share); active targetTeam=2 `7W/4L/1U` (58.3% win share). Phase 2 active was 5W/1L in each orientation. The confirmation losses were all targetTeam=2.
- All 48 matches: 0 failed orders and 0 errors.

---

## Final decision

**Phase 3 is NOT validated for Phase 4 yet; it should be tuned first.** The HOLD streak is justified and is not a local-order-odds bug (no mod code change), but the confirmation benchmark did not keep active win rate and decisiveness at or above Phase 2 levels:

- Active confirmation: 9W/3L/0U, decided win rate 75.0%, average 9480 ticks, median 6000 ticks, L1_HOLD 36.1%, L2 hold 32.4%. Combined 48 matches: 18W/5L/1U, decided win rate 78.3%, win share 75.0%, average 9905.4 ticks, L1_HOLD 30.4%, L2 hold 18.3%. Phase 2 active was 10W/2L, 83.3% win rate/share, average 6720 ticks, L1_HOLD 11.1%, L2 hold 8.2%.
- The active targetTeam=2 losses are now the main problem: two long confirmation losses collapsed the economy, leaving no combat units, no income, no credits, and `hold` as the only legal option; the third loss (seed 20261239 targetTeam=2) was a short loss at 6360 ticks with 35.7% L2 hold / 42.9% L1_HOLD.
- Because the explicit decision gate requires active win rate/decisiveness at or above Phase 2, and it is below (win share 75.0% vs 83.3%; average length 9905 vs 6720 ticks; confirmation L2 hold 32.4% vs 8.2%), Phase 4 should not start until the targetTeam=2 collapse/decisiveness issue is addressed.

Evidence limit: RWX's global seed is uncontrolled and differs every match, and each arm has only 12 matches per batch (24 combined), so the win-rate differences are descriptive, not statistically conclusive. The hold-metric regressions are concentrated in long/collapsed-economy matches rather than being universal across every match.

---

## Guardrails

- **RWX not modified:** `git diff --stat -- rwx` was empty; `rwx/desktop/build/compose/jars/RWX-windows-x64-1.2.1.jar` remains dated `2026-12-27 02:00:40 +0800`.
- **ONNX/models not modified:** model paths and model files were not changed.
- **Not deployed to playtest:** `Desktop/RW_Commander_Playtest/mods/units/rw-commander.jar` remains unchanged at `2026-12-28 21:43:09 +0800`.
- **No parallel architecture or NLI work** was introduced.

---

## Remaining limits

- Phase 3 live A/B is complete: 24 first-batch + 24 confirmation matches on the spectator map. The strict gate is NOT met because active win rate/decisiveness did not stay at or above Phase 2 levels; Phase 4 has not been started.
- In observer UNKNOWN runs, `observeOnly=true` intentionally issues no orders; those runs only measure stock AI and the tick limit. Observer UNKNOWN was 8/12 in the first batch, 5/12 in confirmation, and 13/24 combined (vs 2/12 in Phase 2).
- The confirmation losses at seeds 20261235 and 20261236 (both targetTeam=2) were long collapsed-economy losses where the team had no income, no combat units, and HOLD was the only legal option. The third confirmation loss (seed 20261239 targetTeam=2) was short (6360 ticks).
- RWX's global seed is uncontrolled and differs every match; the A/B is descriptive, not causal.

---

## Phase 3 tuning pass (2026-12-29)

### Scope and changes

- `LocalOrderOdds` now always returns an explicit result: `insufficientContact(...)` with `status=insufficient_contact`, `contactAvailable=false`, `feasible=false` when no visible enemy contact exists. It no longer returns `null` or treats unseen enemies as safe.
- `OptionGenerator` and `Layer1Controller` apply that explicit status to ATTACK / L1_ENGAGE and report `insufficient contact (...)` instead of a silent fallback.
- `HoldReason` classifies every final HOLD as `no_contact`, `no_combat_units`, `local_odds_insufficient`, `collapsed_economy`, `only_hold_legal`, `defending`, `architecture_hold`, `veto_fallback`, or `unknown`.
- `DecisionEngine` never prefers HOLD over a legal non-HOLD option: L2 HOLD hints fall through to a productive option, L1 HOLD hints prefer SCOUT first, fallback order puts HOLD last, and a HOLD hint is rejected whenever a legal non-HOLD option exists. HOLD remains legal when it is the only legal option.
- `HysteresisLock` / `DecisionDecoder` release a HOLD-equivalent Layer 1 focus (Tech_Up / Expand_Economy / NO_ACTION) as soon as a non-HOLD focus is selected; ordinary non-HOLD locks are unchanged.
- `DecisionJournal` and `PerformanceReport` expose `holdReason`, `localOrderStatus`, and per-layer HOLD-reason / insufficient-contact / insufficient-odds counters.

### Verification

- Phase-3 probe: **40/40 passed** (control layers, late-game features, local-order odds, explicit insufficient contact, no-HOLD preference for both layers, hold-lock release, journal/report fields).
- Full regression: **119/119 checks passed**, `ALL CHECKS PASSED`.
- Rebuilt artifact: `dist/rw-commander.jar` (45,383,286 bytes), SHA-256 `b13532e690cd3a656b9e8076bcf3ed03039f344d8b949a6bf76fca6f38f5b5cf`.

### Benchmark

Command:

```text
python dev-tests/run_ab.py --benchmark --cases "[p3]King of the Middle_spectator_1v1 (2AI).tmx@1;[p3]King of the Middle_spectator_1v1 (2AI).tmx@2" --seeds 20261228,20261229,20261230,20261231,20261232,20261233 --benchmark-report "$PWD/PHASE3_TUNING_BENCHMARK_REPORT.md" --benchmark-json "$PWD/PHASE3_TUNING_RESULTS.json"
```

- Result: `RUN_COUNT=24`, exit code 0, 24/24 matches completed, **0 failed orders / 0 errors**.
- Map: only `[p3]King of the Middle_spectator_1v1 (2AI).tmx`; no `[p2]` matches.
- Matrix: 6 seeds (`20261228`–`20261233`) x 2 orientations x 2 arms.
- Generated report: `PHASE3_TUNING_BENCHMARK_REPORT.md`; raw JSON: `PHASE3_TUNING_RESULTS.json`; console log: `PHASE3_TUNING_RUN.txt`.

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

## Summary: win rate by arm

| Arm | Valid matches | WON | LOST | UNKNOWN | Win rate (W/(W+L)) | Win share (W/valid) | N/A (no starting units) |
|---|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 1 | 7 | 4 | 1/8 (12.5%) | 1/12 (8.3%) | 0 |
| observeOnly=false | 12 | 11 | 1 | 0 | 11/12 (91.7%) | 11/12 (91.7%) | 0 |

`Win rate` excludes UNKNOWN from the denominator; `Win share` counts UNKNOWN as not a win. UNKNOWN is never counted as a win.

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

## L1_HOLD and sweeper cadence

| Arm | Valid matches | Decisions | L1_HOLD total | Mean L1_HOLD % | Sweeper fires | Sweeper lease skips | Skip share | Fires per 1000 ticks |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| observeOnly=true | 12 | 515 | 110 | 25.6% | 0 | 0 | n/a | 0.00 |
| observeOnly=false | 12 | 145 | 15 | 9.0% | 63 | 1230 | 95.1% | 0.92 |

| Map | targetTeam | Observer L1_HOLD | Active L1_HOLD | Observer sweeper fires/skips | Active sweeper fires/skips |
|---|---:|---|---|---|---|
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 1 | 3/11 (27.27%); 5/13 (38.46%); 23/80 (28.75%); 10/78 (12.82%); 3/12 (25.0%); 2/10 (20.0%) | 4/13 (30.77%); 1/10 (10.0%); 0/8 (0.0%); 1/11 (9.09%); 8/17 (47.06%); 1/9 (11.11%) | 0/0; 0/0; 0/0; 0/0; 0/0; 0/0 | 6/64; 4/130; 2/115; 5/59; 6/77; 4/59 |
| [p3]King of the Middle_spectator_1v1 (2AI).tmx | 2 | 17/30 (56.67%); 13/80 (16.25%); 11/24 (45.83%); 1/77 (1.3%); 20/79 (25.32%); 2/21 (9.52%) | 0/14 (0.0%); 0/13 (0.0%); 0/13 (0.0%); 0/15 (0.0%); 0/11 (0.0%); 0/11 (0.0%) | 0/0; 0/0; 0/0; 0/0; 0/0; 0/0 | 5/216; 6/78; 7/85; 8/81; 6/84; 4/182 |

### HOLD reason counts (latest 24 journals, `holdReason`)

| Layer | Reason | Active | Observer | All 24 |
|---|---|---:|---:|---:|
| L2 | `collapsed_economy` | 0 | 25 | 25 |
| L2 | `local_odds_insufficient` | 5 | 1 | 6 |
| L2 | `no_combat_units` | 1 | 8 | 9 |
| L2 | `only_hold_legal` | 1 | 1 | 2 |
| L1 | `local_odds_insufficient` | 7 | 32 | 39 |
| L1 | `no_combat_units` | 5 | 65 | 70 |
| L1 | `only_hold_legal` | 3 | 13 | 16 |

`architecture_hold` is 0 in both arms after the DecisionEngine HOLD-hint rejection. Active L1_HOLD (15) splits into 7 `local_odds_insufficient`, 5 `no_combat_units`, 3 `only_hold_legal`; active L2 hold (7) splits into 5 `local_odds_insufficient`, 1 `no_combat_units`, 1 `only_hold_legal`. Observer L2 hold (35) is mostly `collapsed_economy` (25).

### Comparison with Phase 2 baseline (same spectator map and seeds)

| Metric | Phase 2 active | Phase 3 tuning active (latest run) | Change |
|---|---:|---:|---:|
| W/L/U | 10/2/0 | 11/1/0 | improved |
| Win rate (decided) | 83.3% | 91.7% | +8.4 pp |
| Win share | 83.3% | 91.7% | +8.4 pp |
| Avg game ticks | 6720 | 5708.3 | -1011.7 |
| L2 hold pooled | 8.2% | 4.8% | improved |
| L1_HOLD pooled | 11.1% | 10.3% | improved |
| Sweeper fires/1000 ticks | 0.89 | 0.92 | ~flat |
| Lease skip share | 94.7% | 95.1% | ~flat |
| Failed orders / errors | 0/0 | 0/0 | equal |

| Metric | Phase 2 observer | Phase 3 tuning observer (latest run) | Change |
|---|---:|---:|---:|
| W/L/U | 7/3/2 | 1/7/4 | regressed (uncontrolled global seed) |
| Avg game ticks | 16369.2 | 19591.7 | +3222.5 |
| L2 hold pooled | 8.6% | 6.8% | improved |
| L1_HOLD pooled | 33.4% | 21.4% | improved |

### Decision

**Latest run meets the Phase 3 hold-or-improve gate on the active arm:** 11W/1L/0U (91.7%) vs Phase 2's 10W/2L (83.3%), L2 hold 4.8% vs 8.2%, L1_HOLD 10.3% vs 11.1%, and 0 failed orders/errors.

**Caveat that prevents calling it conclusively validated:** an earlier 24-match run of the same benchmark command (jar `0dc142ce8d8557c6e53502080ec3693bcc31169f3fbcb07e0200a7da580cae50`, before the final 2-check L1 HOLD-hint rejection) produced active 8W/3L/1U (72.7%), L1_HOLD 26.9%, observer 1W/6L/5U. RWX's global seed is uncontrolled and differs per match, and the observer arm also swung from Phase 2's 7W/3L/2U to 1W/7L/4U with no order-issuing behavior. The active-arm improvement is therefore descriptive, not statistically conclusive. Phase 4 was not started; the user can decide whether to proceed on this evidence or run a larger repeated-seed sample.

Evidence limit: RWX's global seed is uncontrolled and differs per match; 12 matches per arm is descriptive, not statistically conclusive.
