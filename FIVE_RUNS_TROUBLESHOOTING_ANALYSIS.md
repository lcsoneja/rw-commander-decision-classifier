# Five Orthogonal Extended Runs - Troubleshooting Analysis

Date: 2026-12-31
Project: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier`

## 1. Scope, definitions, and done-when

**The 5 runs** are the five orthogonal extended-benchmark runs analysed in `EXTENDED_ANALYSIS.md`, all with the same headless runner and 36,000-tick cap:

1. `official-0.1.0-no-mod-1v1-aerial-lava-separated-t1-s20270001`
2. `official-0.1.0-EK-2v2-aerial-lava-separated-t1-s20270002`
3. `official-0.1.0-ChaosRust-3v3-naval-expansion-t1-s20270003`
4. `official-0.1.0-AVP-1v1-aerial-lava-separated-t1-s20270002`
5. `official-current-no-mod-3v3-aerial-lava-separated-t1-s20270002`

**Definitions**

- **W / L / U**: win / loss / unknown (no terminal winner before the tick cap).
- **Decided win rate**: W / (W + L), ignoring U.
- **Win share**: W / (W + L + U).
- **Power**: the game's combat-power value as reported in `commander-logs/report-t*.txt` (`own combat power`, `visible enemy power`). It is a heuristic sum, not a perfect measure of army strength.
- **Troubleshooting**: find why these 5 runs ended as 4 U and 1 L instead of wins, and give repeatable checks that separate a classifier/runtime fault from a map/protocol or game-state cause.
- **Done when**: every symptom is tied to a concrete log field, file, or command; competing explanations have evidence for and against; and the next discriminating test is stated.

**Evidence basis:** text artefacts only. No replay was viewed and no screenshot was used. Files read: `EXTENDED_BENCHMARK_RESULTS.json`, `EXTENDED_BENCHMARK_MANIFEST.json`, `EXTENDED_ANALYSIS.md`, `OLD_PROTOCOL_AB_RESULTS.json`, `OLD_PROTOCOL_AB_SMOKE_RESULTS.json`, each run's `stdout.txt`, `commander-logs/report-t*.txt`, and decompressed `commander-t*.jsonl.gz` entries.

## 2. Executive diagnosis

**The 5 runs did not crash, and the classifier did run.**

- All 5: `errors=0`, `failedOrders=0`, exit code 0, no timeout.
- All 5: report says `local models: team_strategy.onnx + individual_tactic.onnx (focus ONNX, offline; MobileBERT NLI removed)`.
- All 5: stdout shows `[RWCommander] architecture-evidence models=ready ...` and `selection mode rules fallback: 0 (0.0%)`.
- The 4 U runs ended with no defeat line and `terminalTick=null`; the one L run ended with `AI - Impossible was defeated (Team: B)` at tick 17,760.

**There are two distinct failure shapes, not one.**

1. **Outscaled stalemate (runs 1, 2, 3, 5).** By 6,000 ticks the commanded coalition is already far behind in combat power; by 36,000 ticks enemy power is 3.3x to 8.2x own power. None of these runs was wiped out, and none defeated the opponent.
2. **Sudden loss after a favourable snapshot (run 4, AVP 1v1).** The last report at tick 17,280 shows 108 own units and 46,250 own power versus 2 visible enemies and 750 power, yet team B was defeated 480 ticks later. The exact removal event is not in the text logs.

**The dominant tested variable is the map/protocol bundle, not the jar alone.**

- Extended matrix at stop: 468 official runs, **0 W / 4 L / 464 U**.
- Fresh old-protocol A/B on the original map: 0.1.0 **82 W / 16 L / 2 U = 83.67% decided**; current **68 W / 26 L / 6 U = 72.34% decided** (`OLD_PROTOCOL_AB_RESULTS.json`).
- Historical old-protocol baselines: 0.1.0 **88 W / 10 L / 2 U = 89.80%**; current **73 W / 26 L / 1 U = 73.74%**.
- The same 0.1.0 jar, same map, same seed/team/protocol gave **W at 3,840 ticks** in the 200-match run and **U at 36,000 ticks** in the later smoke run (`OLD_PROTOCOL_AB_RESULTS.json` vs `OLD_PROTOCOL_AB_SMOKE_RESULTS.json`). The engine's global seed is uncontrolled, so a single run or a 5-run sample is not stable evidence.

**Commander behaviour is a contributing signal in some runs, but it is not yet proven as the root cause.**

- Run 3 (ChaosRust, 3v3): `L1_HOLD: 229/232 = 98.7%`; all three teams sit at 4,000 credits; attack bundle count is 0.
- Run 1 and run 2: attack bundle count is 0; final decisions are `produce`/`retreat`; repeated veto: `feasibility guard: target is inside a hazardous sector (recent mass loss)`.
- But run 5 had 13 attack bundles and was still U, and run 4 had attack bundles 6 yet lost. A pure "commander never attacks" explanation is therefore incomplete.
- Old-protocol wins were short emergency-mode games (3,360-5,280 ticks), while extended U runs mostly spent thousands of architecture decisions in a losing attrition race. That points first at the protocol/map and the resulting game state, before model/scoring changes.

**Recommended first action:** do not tune the ONNX models or scoring thresholds from the 4 U runs. First isolate the map/protocol difference (Section 6) and inspect the AVP loss separately. Treat a U as "no terminal result", not as a crash or an order failure.

## 3. Evidence from the 5 runs

### 3.1 Outcome and decision counts

From `EXTENDED_ANALYSIS.md`, each row backed by `commander-logs/report-t*.txt`. For multi-team runs, counts are sums over the commanded teams.

| # | Jar / mod | Formation | Outcome | durationTicks | Decisions | Selection modes (arch / emergency / fallback) | Posture changes | L1 hold | L2 hold |
|---|---|---|---:|---:|---:|---|---:|---:|---:|
| 1 | 0.1.0 / no-mod | 1v1 | U | 36000 | 87 | 59 (67.8%) / 28 (32.2%) / 0 | 36 (truncated) | 44 (50.6%) | 11 (12.6%) |
| 2 | 0.1.0 / EK | 2v2 | U | 36000 | 191 | 101 (52.9%) / 90 (47.1%) / 0 | 87 (truncated) | 88 (46.1%) | 46 (24.1%) |
| 3 | 0.1.0 / ChaosRust | 3v3 | U | 36000 | 232 | 226 (97.4%) / 6 (2.6%) / 0 | 106 (truncated) | 229 (98.7%) | 8 (3.4%) |
| 4 | 0.1.0 / AVP | 1v1 | L | 17760 | 41 | 32 (78.0%) / 9 (22.0%) / 0 | 21 | 15 (36.6%) | 4 (9.8%) |
| 5 | current / no-mod | 3v3 | U | 36000 | 245 | 165 (67.3%) / 80 (32.7%) / 0 | 56 | 151 (61.6%) | 50 (20.4%) |

All 5: `errors=0`, `failedOrders=0`. All U runs: `terminalTick: None`, outcome label `undefined (not all opponent teams defeated / no terminal winner)`.

### 3.2 Final battlefield snapshot

Own values are summed over commanded teams. Visible-enemy values are reported per team and are **not** summed in multi-team matches, because each team reports the same visible enemy force.

| # | Own units | Visible enemy units | Own power | Visible enemy power | Enemy / own power | Credits | Bases built / lost | Units produced / lost |
|---|---:|---:|---:|---:|---:|---|---:|---:|
| 1 | 60 | 86 | 18,800 | 111,150 | 5.9x | 2,187 | 40 / 7 | 167 / 142 |
| 2 | 168 (69 + 99) | 148 | 42,100 | 201,400 | 4.8x | 723 / 2,399 | 91 / 14 | 314 / 227 |
| 3 | 169 (66 + 45 + 58) | 121 | 11,200 | 36,700 | 3.3x | 4,000 / 4,000 / 4,000 | 47 / 1 | 134 / 14 |
| 4 | 108 | 2 | 46,250 | 750 | 0.02x (own ahead) | 4,000 | 34 / 1 | 87 / 13 |
| 5 | 133 (36 + 39 + 58) | 198 | 28,750 | 234,650 | 8.2x | 2,441 / 959 / 519 | 85 / 12 | 390 / 336 |

Reading:

- Runs 1, 2, 3, 5 are not "no units" failures. In runs 1, 2 and 5 the coalition has 60-168 units but far less power than the enemy. Run 3 has 169 units but only 11,200 power versus 36,700, and all three teams are stuck at the 4,000 credit cap.
- Run 4 is the opposite: the last snapshot shows an overwhelming own advantage, yet the claimed loss follows.

### 3.3 Power trajectory (shows when the gap appears)

Each cell is `own power sum / visible enemy power`, using the last decision at or before the tick. For run 4 the last decision is tick 17,280, so later checkpoints repeat it.

| # | ~6,000 | ~12,000 | ~18,000 | ~24,000 | ~30,000 | 36,000 |
|---|---|---|---|---|---|---|
| 1 | 2,700 / 14,400 | 10,850 / 33,400 | 20,100 / 55,350 | 10,750 / 72,350 | 23,650 / 95,600 | 18,800 / 111,150 |
| 2 | 7,500 / 24,700 | 25,750 / 58,350 | 36,350 / 86,850 | 38,750 / 123,100 | 48,200 / 156,800 | 42,100 / 201,400 |
| 3 | 0 / 15,200 | 850 / 19,175 | 5,650 / 23,700 | 8,500 / 31,900 | 10,600 / 30,675 | 11,200 / 36,700 |
| 4 | 450 / 1,900 | 21,000 / 3,350 | 46,250 / 750 | 46,250 / 750 | 46,250 / 750 | 46,250 / 750 |
| 5 | 7,050 / 38,600 | 19,750 / 90,850 | 25,500 / 140,350 | 30,300 / 184,050 | 25,850 / 217,500 | 28,750 / 234,650 |

Reading: in runs 1, 2 and 5 the enemy is already 2x-5x ahead at the first checkpoint around 6,000 ticks; run 3's coalition has 0-850 power through 12,000 ticks and never recovers. Run 4 is the only trajectory where the commanded team is clearly ahead, and it is the only decisive loss.

### 3.4 Last decision of each run (exact log evidence)

These are the last journal entries, not a summary of every decision.

| # | Team / last tick | Selection -> chosen | L1 / L2 | authorityReason | vetoSummary | ordersSubmitted |
|---|---|---|---|---|---|---|
| 1 | t1 / 36000 | architecture -> produce | L1_SCOUT / produce | `architecture focus hint defend infeasible; deterministic aligned fallback` | `expand: feasibility guard: target is inside a hazardous sector (recent mass loss)` | `produce: CUSTOM_ACTION units=[1] target=1990,310 action=u_scout` |
| 2 | t1 / 36000 | architecture -> retreat | L1_HOLD / retreat | `architecture focus hint defend infeasible; deterministic aligned fallback` | `expand`, `produce`, `scout`: `feasibility guard: target is inside a hazardous sector (recent mass loss)` | `retreat: MOVE units=[9558, 12979] target=520,2591` |
| 2 | t3 / 36000 | emergency -> produce | L1_SCOUT / produce | `base under attack (hint defend overridden)` | `expand: cooldown (270 ticks left); defend: feasibility guard: target is inside a hazardous sector (recent mass loss)` | `produce: CUSTOM_ACTION units=[5] target=2670,2330 action=u_scout` |
| 3 | t1 / 36000 | architecture -> produce | L1_HOLD / produce | `architecture focus hint` | (empty) | `produce: CUSTOM_ACTION units=[1810] target=4880,710 action=u_chaosPlane` |
| 3 | t3 / 36000 | architecture -> produce | L1_HOLD / produce | `architecture focus hint` | (empty) | `produce: CUSTOM_ACTION units=[1824] target=5260,530 action=u_chaosSaucer` |
| 3 | t5 / 36000 | architecture -> produce | L1_HOLD / produce | `architecture focus hint` | (empty) | `produce: CUSTOM_ACTION units=[1796] target=5100,1390 action=u_orderWasp` |
| 4 | t1 / 17280 | architecture -> produce | L1_HOLD / produce | `architecture focus hint attack infeasible; deterministic aligned fallback` | `scout` and `attack`: `feasibility guard: target is inside a hazardous sector (recent mass loss)` | `produce: CUSTOM_ACTION units=[1] target=1990,310 action=u_servitor` |
| 5 | t1 / 36000 | architecture -> expand | L1_HOLD / expand | `architecture focus hint` | `defend: hard-feasibility: no observed target for attack-move; scout: feasibility guard: target is inside a hazardous sector (recent mass loss); attack: hard-feasibility: local power ratio below attackPowerRatio` | `expand: BUILD units=[12] target=110,1990 build=extractorT1` |
| 5 | t3 / 36000 | emergency -> hold | L1_HOLD / hold | `base under attack (hint expand overridden)` | `expand`, `defend`, `produce`, `scout`: `feasibility guard: target is inside a hazardous sector (recent mass loss)`; `attack`: `hard-feasibility: local power ratio below attackPowerRatio` | `[]` |
| 5 | t5 / 36000 | architecture -> hold | L1_HOLD / hold | `architecture focus hint expand infeasible; deterministic aligned fallback` | `expand: not enough credits; defend: hard-feasibility: no observed target for attack-move; scout` and `attack`: `feasibility guard: target is inside a hazardous sector (recent mass loss)` | `[]` |

Important interpretation:

- `L1_HOLD` is not necessarily an explicit "do nothing" order. The report's own wording for L1_HOLD is that it can come from early game, architecture focus mapping, or feasibility-guard vetoes.
- In run 3 there is no veto at the final decision and all teams have 4,000 credits; the repeated `produce` orders are still issued. This is not an order-submission failure.
- In run 1, 2, 4 and 5 the phrase `target is inside a hazardous sector (recent mass loss)` appears repeatedly. It is a guard based on recent loss (`archOutcomeHazardSeconds=180`, `archOutcomeSectorPx=500.0` in `commander.properties`), so it can be both a symptom of losing units and a cause of blocked attack/scout options.
- `attack: hard-feasibility: local power ratio below attackPowerRatio` in run 5 is expected once the enemy is 8x stronger; raising that threshold would not create a winning army.

## 4. Symptom-to-check triage map

Start with the run's `commander-logs/report-t*.txt`. Keep `stdout.txt` open only for startup/terminal/error lines. Do not dump the `.jsonl.gz` journal directly; filter it by tick (Section 6).

### Symptom A: "The run says U - did it crash or fail to order?"

1. Check the report section `== Errors ==` and `== Orders ==`.
   - Expected if healthy: `error count: 0`, `orders failed: 0`, `orders vetoed at submit: 0`.
   - All 5 runs have `errors=0` and `failedOrders=0`.
2. Check `== Match outcome (end / last known) ==`.
   - A U run shows `ticks observed: 60 -> 36000` and no defeated team.
   - The engine logs no `was defeated` / `has been wiped out` line for that team.
3. Check `stdout.txt` for `Headless session stopped at tick 36000` and absence of `ERROR` / `Exception`.
4. Conclusion when these are clean: the match reached the tick cap without a winner. This is a game/protocol outcome, not a runtime failure of the classifier.

### Symptom B: "The commander looks passive / holds too often"

Check, in this order:

1. Report `== Two-layer decision classifier ==`: `Layer 1 bundles` (especially `L1_HOLD`), `Layer 1 orders submitted`, `Layer 1 orders failed`.
2. Report `== Decision bundles ==`: is `attack` zero? Are `expand` / `produce` / `scout` / `hold` dominating?
3. Report `== Veto counts by reason ==`.
4. Last journal entry: `authorityReason`, `vetoSummary`, `layer1.chosen`, `layer2.chosen`, `input.baseUnderAttack`.

How to distinguish the causes:

- **Early game**: few or no combat-ish units yet. `L1_HOLD` can be normal; see `EXTENDED_ANALYSIS.md` and the comment in `dev-tests/run_ab.py` around line 735.
- **Architecture focus**: `authorityReason` says `architecture focus hint` and there are no vetoes. Example: run 3, all three teams, 98.7% L1_HOLD, credits pinned at 4,000.
- **Feasibility guard**: `vetoSummary` says `feasibility guard: target is inside a hazardous sector (recent mass loss)` or `target unreachable on terrain`. Examples: runs 1, 2, 4, 5.
- **Cooldown / repeat cap / dwell**: explicit strings `cooldown (...)`, `repeat cap`, `dwell`. Example: run 2, team 3, `expand: cooldown (270 ticks left)`.
- **Weak local force**: `hard-feasibility: local power ratio below attackPowerRatio`. Example: run 5, team 1 and team 3.
- **No valid target**: `hard-feasibility: no observed target for attack-move`. Example: run 5, teams 1 and 3.
- **Base under attack**: `input.baseUnderAttack=true`; `authorityReason` says `base under attack (hint defend overridden)`. Examples: run 2 team 3, run 5 team 3.
- **No credits**: `expand: not enough credits`. Example: run 5 team 5.

### Symptom C: "The enemy gets too strong; the commander cannot win the attrition race"

1. Compare `own power` and `visible enemy power` in the last report snapshot.
2. Check the trajectory at ~6,000 / 12,000 / 18,000 / 24,000 / 30,000 / 36,000 ticks using the journal (Section 6.7) or the table in Section 3.3.
3. Check credits and unit production/losses.
4. Compare map/protocol before changing the classifier. Runs 1, 2 and 5 are already behind at the first checkpoint; run 3 has almost no power until 12,000 ticks and never leaves the 4,000-credit cap.

### Symptom D: "Unexpected loss even though we had lots of units"

Run 4 is the reference case:

1. Confirm the report at the last decision: 108 own units, 46,250 power, 4,000 credits; visible enemy 2 units, 750 power (tick 17,280).
2. Confirm the defeat lines in `stdout.txt` at lines near 690-696: `AI - Impossible was defeated (Team: B)`, then `AI - Impossible has been wiped out (Team: B)`, then `match terminal (tick 17760)`.
3. Check whether a replay was recorded. In `EXTENDED_BENCHMARK_RESULTS.json`, run 4 has `recordReplay: false` and `replay.requested: false`, so the exact removal event cannot be recovered from that run. A rerun with replay recording enabled would be required.
4. Read the AVP mod's relevant config (`Desktop/RW_Commander_Playtest/mods/units/1521492146/`):
   - `starter/beacon.ini` overrides `commandCenter` with `avpBeacon`; `[action_predators] convertTo: predatorMothership`.
   - `predators/mothership.ini` lines 45-48: `nukeOnDeath: true`, `nukeOnDeathRange: 60`, `nukeOnDeathDamage: 2000`, `nukeOnDeathDisableWhenNoNuke: true`.
   - `predators/mothership.ini` lines 56-57: `unitsSpawnedOnDeath:AVPkillToken`, `unitsSpawnedOnDeath_setToTeamOfLastAttacker:true`.
   - `killToken/killToken.ini`: the token is a trophy/host effect (`Treasury=100`, `Trophy=1` or `Host=1`, `hp=-10000`), not an obvious direct defeat action.
5. Conclusion: AVP is a separate failure mode. All 4 extended losses were 0.1.0 AVP 1v1 runs. The text evidence shows the target team had a large army immediately before defeat, but does not prove which on-death / wipe-out event removed the remaining team-B presence. State this as unresolved rather than guessing.

### Symptom E: "Maybe the model or classifier failed to load"

1. Search `stdout.txt` for `[RWCommander] init` and `[RWCommander] architecture-evidence models=ready`.
2. Check the report line `local models: team_strategy.onnx + individual_tactic.onnx (focus ONNX, offline; MobileBERT NLI removed)`.
3. Check `selection mode rules fallback: 0`.
4. All 5 runs pass these checks. The ONNX models were ready; there is no evidence of a model-load fallback in these 5 runs.

## 5. Ranked explanations

| Rank | Explanation | Confidence | Evidence for | Evidence against / limits | How to test next |
|---|---|---|---|---|---|
| 1 | **Map/protocol bundle** (original 2-AI monster map vs 12 derived bench maps) causes the all-U extended result. | High for the contrast; not isolated to one map property. | Extended official: 0 W / 4 L / 464 U. Old protocol: 0.1.0 82 W / 16 L / 2 U; current 68 W / 26 L / 6 U. No-mod extended alone is 180 U (96 at 0.1.0 + 84 current). All 5 have 0 errors / 0 failed orders. | Does not explain why the current jar is lower than 0.1.0 on the old map (83.67% vs 72.34%, Fisher p=0.0801 for decided, p=0.0332 for win share). Map properties are confounded with terrain, start units, `team_info`, team shift, and opponent mix. | Controlled 2x2: old map vs one derived map, 0.1.0 no-mod, same seed/team set, 20+ matches per arm, separate output roots. Then add one start unit or remove `team_info` one variable at a time. |
| 2 | **Opponent/coalition scaling and early economic deficit** drive the 4 U runs. | High for the observed game state; causality is not separated from map/protocol. | Runs 1, 2 and 5 are 2x-5x behind in power by ~6,000 ticks; all four U runs finish 3.3x-8.2x behind. Run 3 has 0-850 own power through 12,000 ticks and 4,000 credits on all three teams. | Combat power is a heuristic; a U can still be a draw rather than a forced loss. No counterfactual run with stronger economy/start was done. | Compare power/credits/production at ticks 480, 1440, 3360, 6000 across old map and derived map with the same jar; if the gap is already present before the commander's first attack decision, the cause is upstream of the AI layer. |
| 3 | **Commander hold/feasibility logic contributes in some runs** (run 3 hold, runs 1/2/4 hazardous-sector vetoes, run 5 local-power veto). | Medium; contributory, not sufficient alone. | Run 3: L1_HOLD 229/232 = 98.7%, attack bundle 0, credits 4,000 each. Runs 1/2/4 repeat `target is inside a hazardous sector (recent mass loss)`. Run 5: attack veto `local power ratio below attackPowerRatio`. | Run 5 had 13 attack bundles and still U; run 4 had attack bundles 6 and lost; old-protocol wins are mostly emergency-mode short games, not long architecture play. | In one derived-map run, log counts of each veto reason and `layer1.chosen` per decision; test whether disabling only the hazardous-sector guard or only architecture-focus hold changes early attack timing without changing the final power gap (one knob at a time, paired by seed). |
| 4 | **AVP-specific mothership/defeat interaction** explains run 4's L. | Medium for run 4; does not explain the U runs. | All 4 extended losses are 0.1.0 AVP 1v1. Run 4's last snapshot is 108 own units / 46,250 power vs 2 enemies / 750 power at 17,280, then team B defeated at 17,760. AVP mothership has `nukeOnDeath` (range 60, damage 2000) and `AVPkillToken` on death. | No replay was recorded (`recordReplay: false`); exact death/wipe-out chain is not in text logs. Other AVP runs were U, not L. | Rerun AVP 1v1 with `recordReplay: true` and inspect ticks 16,800-17,760; log team unit count at terminal tick. |
| 5 | **Engine global seed nondeterminism** makes small samples unstable. | High as a caveat; not a cause of the all-U matrix by itself. | Same 0.1.0 jar, map, seed 20270001, team 1, old protocol: W at 3,840 in the 200-match run vs U at 36,000 in the later smoke run. The same 5 old-protocol picks went 3W/2L in `OLD_PROTOCOL_5_RESULTS.json` and 5W/0L in `OLD_PROTOCOL_AB_RESULTS.json`. | The 468-run extended matrix is large enough that a single-run fluctuation cannot explain all 464 U. | Do not decide from n=5. Repeat any candidate change with >=20 paired matches and report both W/L/U and Wilson CIs. |
| 6 | **Classifier failed to load / orders failed** | Ruled out for these 5. | All 5: `errors=0`, `failedOrders=0`, `models=ready`, fallback 0%. | None in the evidence. | None needed; keep the guardrail (`0 errors / 0 failed orders`) in every future run. |

### What the evidence does NOT support

- It does not support "the ONNX models crashed" - all 5 loaded and produced decisions.
- It does not support "U means the commander lost" - 4 of 5 U runs ended with both sides alive.
- It does not support "all-U is caused only by external mods" - the no-mod extended arms are also all U.
- It does not support "the classifier never attacks" - run 5 issued 13 attack bundles and run 4 issued 6; both were still U/L.
- It does not support "one specific map property is the cause" - the map/protocol bundle has not yet been separated into terrain, start units, `team_info`, team shift, and opponent mix.
- It does not establish that 0.1.0 is still 89.8% - the fresh old-protocol 0.1.0 sample is 83.67% (95% CI 75.11-89.69%), n=100, on one map.

## 6. Step-by-step troubleshooting runbook

All commands below are read-only unless explicitly labelled. Run them from the project folder. Do not edit or delete files under `dev-tests/extended-benchmark-runs/`; they are the raw evidence.

### 6.1 Verify the jars

```bash
cd "$HOME/Desktop/RW_Commander_DecisionClassifier"
sha256sum dist/rw-commander-0.1.0.jar dist/rw-commander.jar
```

Expected:

- 0.1.0: `d1e74d752e830e86a02b7ff5d0429dac9c22165c15aa1a6337dc7c60798e4920`
- current: `98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8`

If a hash differs, stop: you are not comparing the jars described in this report.

### 6.2 Check the aggregate outcome counts

```bash
cd "$HOME/Desktop/RW_Commander_DecisionClassifier"
python - <<'PY'
import collections, json
d = json.load(open("EXTENDED_BENCHMARK_RESULTS.json", encoding="utf-8"))
rows = [r for r in d["results"] if r.get("kind") == "official"]
print("official rows:", len(rows))
print(collections.Counter((r["jarLabel"], r["outcome"]) for r in rows))
PY
```

Expected at the stop point: 468 official rows, `('0.1.0','U'): 380`, `('0.1.0','L'): 4`, `('current','U'): 84`.

To list every decisive extended run (there are only 4):

```bash
cd "$HOME/Desktop/RW_Commander_DecisionClassifier"
python - <<'PY'
import json
d = json.load(open("EXTENDED_BENCHMARK_RESULTS.json", encoding="utf-8"))
for r in d["results"]:
    if r.get("kind") == "official" and r.get("outcome") != "U":
        print(r["run_id"], r["outcome"], r["durationTicks"], r["decisions"], r["errors"], r["failedOrders"])
PY
```

### 6.3 Check one run's key report lines

```bash
cd "$HOME/Desktop/RW_Commander_DecisionClassifier"
run=official-0.1.0-no-mod-1v1-aerial-lava-separated-t1-s20270001
grep -nE "^(decisions:|selection mode|posture changes|L1_HOLD:|Layer 1 orders|orders submitted:|orders failed:|error count:|ticks observed:|own units:|own combat power:|visible enemy units at end:|visible enemy power at end:|bases built:|bases lost:|units produced:|units lost:)" "dev-tests/extended-benchmark-runs/$run"/commander-logs/report-t*.txt
```

Change `run=...` to any of the 5 run IDs to inspect that run. For multi-team runs, the glob prints one report per commanded team.

### 6.4 Check terminal and error lines in stdout

```bash
cd "$HOME/Desktop/RW_Commander_DecisionClassifier"
run=official-0.1.0-AVP-1v1-aerial-lava-separated-t1-s20270002
grep -a -nE "was defeated|has been wiped out|match terminal|Headless session stopped|ERROR|Exception" "dev-tests/extended-benchmark-runs/$run/stdout.txt" | tail -20
```

Expected for run 4: `AI - Impossible was defeated (Team: B)` at line ~690, `AI - Impossible has been wiped out (Team: B)` at line ~694, `match terminal (tick 17760)` at line ~695, and `Headless session stopped at tick 36000` at line ~696. For the 4 U runs, the defeated/wiped-out lines should be absent.

### 6.5 Check that the classifier and ONNX models started

```bash
cd "$HOME/Desktop/RW_Commander_DecisionClassifier"
python - <<'PY'
run = "official-0.1.0-no-mod-1v1-aerial-lava-separated-t1-s20270001"
p = f"dev-tests/extended-benchmark-runs/{run}/stdout.txt"
shown = 0
for i, line in enumerate(open(p, encoding="utf-8", errors="replace"), 1):
    if "[RWCommander] init" in line or "Mod: 'RW Commander Decision Classifier'" in line:
        print(i, line.rstrip()[:300])
    elif "architecture-evidence models=" in line and shown < 2:
        print(i, line.rstrip()[:300])
        shown += 1
PY
```

Expected: an `init v0.1.0 targetTeam=...` line, a `Mod: 'RW Commander Decision Classifier'` line, and `models=ready` with `team_strategy.onnx` / `individual_tactic.onnx`.

### 6.6 Inspect the journal without dumping megabytes

Journals are gzip JSONL and can be several MB decompressed. Filter by tick and print only the fields you need.

```bash
cd "$HOME/Desktop/RW_Commander_DecisionClassifier"
python - <<'PY'
import glob, gzip, json
run = "official-0.1.0-ChaosRust-3v3-naval-expansion-t1-s20270003"
for f in sorted(glob.glob(f"dev-tests/extended-benchmark-runs/{run}/commander-logs/commander-t*.jsonl.gz")):
    print("=== " + f)
    for line in gzip.open(f, "rt", encoding="utf-8"):
        r = json.loads(line)
        if r["tick"] < 30000:
            continue
        inp = r.get("input", {})
        print(r["tick"], "mode=", r.get("selection", {}).get("mode"),
              "chosen=", r.get("chosen"),
              "L1=", r.get("layer1", {}).get("chosen"),
              "L2=", r.get("layer2", {}).get("chosen"),
              "ownPower=", inp.get("ownPower"),
              "enemyPower=", inp.get("visibleEnemyPower"),
              "credits=", inp.get("credits"),
              "veto=", r.get("vetoSummary"))
PY
```

Useful journal fields for deeper checks:

- Top level: `tick`, `baseUnderAttack`, `input`, `selection`, `chosen`, `authority`, `authorityReason`, `fallbackReason`, `vetoSummary`, `ordersSubmitted`, `orderResult`, `layer1`, `layer2`.
- Inside `input`: `credits`, `ownUnits`, `ownPower`, `visibleEnemyPower`, `enemiesVisible`, `base`, `tracks`, `fogAudit`, `counters`.
- Inside `selection`: `mode`, `evidence`, `rulesChoice`, `authority`, `authorityReason`, `legalOptions`.

### 6.7 Check the map/protocol difference

Show the starting units of the old map and of the derived bench maps:

```bash
cd "$HOME/Desktop/RW_Commander_DecisionClassifier"
python - <<'PY'
import json, sys
from pathlib import Path
m = json.load(open("EXTENDED_BENCHMARK_MANIFEST.json", encoding="utf-8"))
for x in m.get("maps", []):
    starts = [(s.get("team"), s.get("unit")) for s in x.get("startsAfter", [])]
    print(x.get("formation"), x.get("file"), starts)
sys.path.insert(0, "dev-tests")
import bench_common as bc
p = Path("test-assets/maps/skirmish/[p3]King of the Middle_spectator_1v1 (2AI).tmx")
starts, *_ = bc.parse_start_units(p.read_text(encoding="utf-8", errors="replace"))
print("OLD MAP:", [(s.get("team"), s.get("unit")) for s in starts])
PY
```

Expected contrast:

- Old map: `commandCenter`, `builder`, `tank` for the active teams.
- 11 of 12 derived maps: `commandCenter`, `builder` only. `[p4]Circle Control (4p).tmx` has `builder`, `commandCenter`, `builder`.

Show which derived maps contain Area Control zones:

```bash
cd "$HOME/Desktop/RW_Commander_DecisionClassifier"
grep -l 'control_zone\|area_control' test-assets/bench-maps/*.tmx
```

Expected: only `test-assets/bench-maps/[p4]Circle Control (4p).tmx`.

### 6.8 Safe old-protocol smoke check (does not overwrite the 200-match results)

```bash
cd "$HOME/Desktop/RW_Commander_DecisionClassifier"
python dev-tests/run_old_protocol_ab.py --workers 2 --smoke
```

This writes only:

- `OLD_PROTOCOL_AB_SMOKE_RESULTS.json`
- `dev-tests/ab-runs-old-protocol-smoke/`

The `--smoke` path was changed for this analysis so it cannot overwrite `OLD_PROTOCOL_AB_RESULTS.json` or `dev-tests/ab-runs-old-protocol-200/`. The outcome may vary between runs because the engine's global seed is uncontrolled. The smoke run performed for this analysis produced: current W at 3,840 ticks; 0.1.0 U at 36,000 ticks; both 0 errors / 0 failed orders. The same 0.1.0 seed/team/protocol in the 200-match run was W at 3,840 ticks - direct evidence of run-to-run variance.

### 6.9 Regenerate the old-protocol analysis

```bash
cd "$HOME/Desktop/RW_Commander_DecisionClassifier"
python dev-tests/analyze_old_protocol_ab.py
```

This reads `OLD_PROTOCOL_AB_RESULTS.json` and rewrites `OLD_PROTOCOL_AB_ANALYSIS.json` and `OLD_PROTOCOL_AB_REPORT.md`. It does not change the raw match folders.

### 6.10 Confirm the AVP loss was not recorded as a replay

```bash
cd "$HOME/Desktop/RW_Commander_DecisionClassifier"
python - <<'PY'
import json
d = json.load(open("EXTENDED_BENCHMARK_RESULTS.json", encoding="utf-8"))
for r in d["results"]:
    if r.get("kind") == "official" and r.get("outcome") == "L":
        print(r["run_id"], r["modLabel"], r["formation"], "targetTeam=", r["targetTeam"], "dur=", r["durationTicks"], "replay=", r.get("replay"))
PY
```

Expected: 4 lines, all `classifier + AVP`, all `1v1`, all `targetTeam= 1`, durations 15,840-21,600, and `replay.requested: false`, `replay.exists: false`.

## 7. Next discriminating tests (do these in order)

Do not change classifier scoring based on the 4 all-U runs yet. The map/protocol contrast is larger than any single jar difference observed so far.

### Test 1 - Isolate the map/protocol (highest priority)

- **Question:** does a derived bench map reproduce the all-U result for 0.1.0 no-mod, while the original map does not?
- **Design:** 0.1.0, classifier-only, no Area Control, same `impossible_prefs()`, same 50 seeds (20270001-20270050) x both target teams = 100 matches on the old map, and 100 matches on one derived map (`test-assets/bench-maps/[p2]Volcano Duel (2p).tmx`, the map used by run 1 and run 4). Use separate output roots and JSON files.
- **Measure:** W/L/U, decided win rate with 95% Wilson CI, mean duration, errors, failed orders.
- **Decision rule:** if the derived map gives 0-20% decided wins and mostly U while the old map remains above 70% decided, the map/protocol is confirmed as the cause of the all-U matrix.

### Test 2 - If Test 1 confirms the map, isolate one property at a time

Change one thing only per arm, 20+ matches per arm:

1. Add one `tank` to a derived map's active-team starts (test starting-unit composition).
2. Remove the added `team_info` objects from a derived map (test explicit team setup).
3. Run the old map with the extended runner's `commandedTeams` / `rng_seed` flags (test flags).

Decision rule: an arm that restores decisive wins identifies a sufficient map property. Do not combine knobs in one arm.

### Test 3 - Explain the AVP loss

- **Question:** what removes team B at tick 17,760 while it has 108 units at tick 17,280?
- **Design:** rerun the four losing AVP 1v1 cases with `recordReplay: true` (currently `recordReplay: false`), 0.1.0 jar, same map/seed/team. Also run the same seed with the opposite target team to test for team/faction asymmetry.
- **Measure:** unit counts per team around ticks 16,800-17,760, mothership HP, death events, replay frames. Check whether the mothership dies, whether `nukeOnDeath` fires, and what removes the remaining units.
- **Decision rule:** if the same event reproduces, it is an AVP failure mode separate from the U problem. If it does not reproduce, run 4's loss is a non-deterministic AVP outcome and must be reported as such, not generalized.

### Test 4 - Only then test commander hold/veto behaviour

If the map/protocol is fixed and the commander still stalls:

- **Candidates, one knob per jar:** architecture focus mapping to `L1_HOLD`; hazardous-sector feasibility guard (`archOutcomeHazardSeconds=180`, `archOutcomeSectorPx=500.0`); attack/power thresholds (`attackPowerRatio=0.75`).
- **Measure:** accepted attack orders, attack timing, L1/L2 hold, lost/recovered episodes, HOLD-after-deferral, win rate with Wilson CIs, paired comparisons.
- **Decision rule:** adopt only if mechanism metrics improve and the lower 95% CI bound for the paired win-rate difference is not worse than -5 percentage points (the rule used in the earlier Phase 3.7 work). Never adopt based only on a lower hold count.

## 8. Limits and evidence index

### Limits

- Only 5 runs were inspected in depth; the "all-U" conclusion about the extended matrix uses the 468 official rows in `EXTENDED_BENCHMARK_RESULTS.json`.
- The extended matrix was stopped early at 468/768 official runs. For the current jar only 84 official rows exist, all in the no-mod arm.
- Analysis is text-only: reports, stdout excerpts, and journals. Replays were not viewed and no screenshots were used.
- Run 4's exact loss event cannot be reconstructed from text logs because `recordReplay` was false. The mothership `nukeOnDeath` / `AVPkillToken` details are config evidence, not a recorded event.
- The engine's global seed is uncontrolled. The same 0.1.0 jar, map, seed 20270001, team 1 and protocol produced W at 3,840 ticks in one run and U at 36,000 ticks in another.
- Combat power is the game's heuristic value; it is useful for direction but is not a formal strength measurement.
- The map/protocol difference is a supported inference, not an isolated causal proof. Terrain, starting units, `team_info`, team shift, and opponent mix remain confounded.
- The fresh old-protocol A/B shows 0.1.0 83.67% vs current 72.34% decided (Fisher p=0.0801) and win share 82.00% vs 68.00% (p=0.0332). This suggests the jar difference is real for win share but the sample is one map and 100 matches per jar.

### Evidence index

- `EXTENDED_BENCHMARK_RESULTS.json` - 468 official + 24 smoke rows; per-run `outcome`, `durationTicks`, `decisions`, `errors`, `failedOrders`, `jarSha256`, `replay`, `reportPaths`.
- `EXTENDED_BENCHMARK_MANIFEST.json` - maps, `startsAfter`, jars, fixed harness mods, replay policy.
- `EXTENDED_ANALYSIS.md` - per-run notes for the same 5 runs, plus the old-protocol comparison.
- `OLD_PROTOCOL_AB_RESULTS.json` - 200 fresh old-protocol matches (100 per jar), including per-match jar SHA-256.
- `OLD_PROTOCOL_AB_REPORT.md` - Wilson CIs, Fisher comparisons, baseline comparisons.
- `OLD_PROTOCOL_AB_ANALYSIS.json` - computed metrics used by the report.
- `OLD_PROTOCOL_AB_SMOKE_RESULTS.json` - 2-match smoke check; separate from the 200-match run.
- `dev-tests/extended-benchmark-runs/<run_id>/stdout.txt` - engine/terminal/mod lines.
- `dev-tests/extended-benchmark-runs/<run_id>/commander-logs/report-t*.txt` - human-readable report per commanded team.
- `dev-tests/extended-benchmark-runs/<run_id>/commander-logs/commander-t*.jsonl.gz` - decision journals.
- `dev-tests/extended-benchmark-runs/<run_id>/commander-logs/commander.properties` - effective config for that run.
- `dev-tests/run_old_protocol_ab.py` - old-protocol runner; `--smoke` now uses separate smoke paths.
- `dev-tests/analyze_old_protocol_ab.py` - old-protocol report generator.
- `dev-tests/bench_common.py` - `parse_start_units`, `build_derived_map`.
- `dev-tests/run_ab.py` - `impossible_prefs()` and the 0.1.0 baseline protocol.
- `Desktop/RW_Commander_Playtest/mods/units/1521492146/starter/beacon.ini` - `avpBeacon` overrides `commandCenter`; `[action_predators] convertTo: predatorMothership`.
- `Desktop/RW_Commander_Playtest/mods/units/1521492146/predators/mothership.ini` - `nukeOnDeath` lines 45-48; `unitsSpawnedOnDeath:AVPkillToken` lines 56-57.
- `Desktop/RW_Commander_Playtest/mods/units/1521492146/killToken/killToken.ini` - `AVPkillToken` trophy/host actions.

