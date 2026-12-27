# Gap Analysis: RW Commander Decision Classifier

Date: 2026-12-26
Project: `Desktop/RW_Commander_DecisionClassifier`
Scope: read-only analysis of the current jar/source/logs plus one short headless A/B check.
No code changes were made for this analysis.

## Bottom line

1. The mod **does change the game**, but the thing currently issuing orders is **not** the
   Utility-AI + two-layer architecture that was built in Milestone 1. It is an older
   MobileBERT-MNLI path that asks a general NLI model to choose between prompt hypotheses.
2. The new `team_strategy.onnx` / `individual_tactic.onnx` architecture is real, runs, and is
   logged, but in normal ONNX mode its choice is **advisory only**. The executing path ignores
   its focus hint (`DecisionEngine.scoreAndChoose()` never reads `focusHint`).
3. The executing NLI path is too permissive and too passive. In the live 1v1 it chose `hold`
   24 times in 79 decisions, `L1_HOLD` 39 times in 79, and executed only 54 Layer-2 commands.
   At the final tick, with `baseUnderAttack=true`, the new architecture recommended
   `Team_Defend` + emergency `Defend_Choke`, but the executed path chose `produce` + `L1_HOLD`.
4. The mod is **not truly mod-agnostic at the action layer**: `expand` still hardcodes
   `extractorT1` / `extractor`, and generic production hardcodes `c_tank`, `hoverTank`, etc.
5. Therefore the current classifier is **not a big intelligent commander yet**. It is a coarse
   periodic order injector whose most frequent decisions are `hold` and `produce`, layered on
   top of the built-in AI. The Milestone-1 architecture that could be a big commander is
   connected to the HUD/log, not to the orders.

## 1. There are two different systems both called "Decision Classifier"

### A. Executed path (what currently controls orders)

- `DecisionEngine` + `OptionGenerator` + `Layer1Controller` (package `rwcommander`).
- Model: `assets/models/mobilebert_mnli_int8.onnx`, 26,967,165 bytes.
- It scores natural-language hypotheses such as "the commander should hold and keep the current plan".
- It chooses one Layer-2 bundle (`expand`, `defend`, `produce`, `scout`, `attack`, `retreat`,
  `hold`) and one Layer-1 stance (`L1_DEFEND`, `L1_ENGAGE`, `L1_REGROUP`, `L1_SCOUT`,
  `L1_HOLD`) every 480 ticks (8.0 s).
- `ActionExecutor` submits exactly one engine command for the chosen bundle.
- It does **not** use `ai_personality`, `randomness`, `rng_seed`, hysteresis, or the
  Utility-AI blend. Those exist only in the architecture path.

### B. Architecture path (Milestone 1)

- `rwcommander.engine.CommanderArchitecture` with `Layer2Controller` (Team Strategy) and
  `Layer1Controller` (Individual AI), Utility AI plus two small linear ONNX models:
  - `team_strategy.onnx`: 1,688 bytes, input `[1,64]`, output `[1,5]`.
  - `individual_tactic.onnx`: 2,390 bytes, input `[1,69]`, output `[1,7]`.
- Both ONNX graphs are one `Gemm` + `Softmax`; the weights are hand-authored lists in
  `tools/generate_focus_models.py` (36 of 320 and 56 of 483 non-zero weights respectively).
  They are deterministic hand-designed linear advisors, not learned models.
- Cadence: Team Strategy every `archTeamTicks=480` (8 s), Individual every
  `archIndividualTicks=120` (2 s), emergency interrupt every `archEmergencyTicks=30` (0.5 s)
  when base is attacked and HQ hull is below 0.75.
- Its focus is passed to `DecisionEngine.startLayered(..., focusHint, layer1FocusHint)`.
  Those hints are only used by `chooseByRules()` in rules-only/timeout fallback paths.
  In ONNX mode, `DecisionEngine.scoreAndChoose()` has no reference to either hint.

Verified in source:

- `rw-commander-mod/src/rwcommander/CommanderMod.java` lines 442-443 pass the hints.
- `rw-commander-mod/src/rwcommander/DecisionEngine.java` `scoreAndChoose()` has no
  `focusHint` reference; `rulesOutcome()` and timeout paths pass it to `chooseByRules()`.
- `rw-commander-mod/src/rwcommander/OptionGenerator.java` hardcodes `extractorT1`,
  `extractor`, and `GENERIC_PRODUCTION = { c_tank, hoverTank, c_artillery, c_helicopter,
  c_interceptor, megaTank, laserTank, c_laserTank }`.
- `rw-commander-mod/src/rwcommander/CommanderConfig.java` defaults:
  `abstainMinProb=0.05`, `abstainMargin=0.08`, `inferenceTimeoutMs=1000`,
  `tickIntervalTicks=480`, `archOnnxWeight=0.35`.

## 2. Evidence from the live 1v1 (team 2 = AI Impossible + Decision Classifier)

Run: `dev-tests/runs/visible-1v1-far/commander-logs/commander-t2-20261226-174236.jsonl`
(79 journal rows, ticks 10080-47520, report checkpoint at 17:51:10, final journal row 17:51:25.873).

| Measurement | Value |
|---|---:|
| Layer-2 decisions / mode | 75 in checkpoint report, 79 journal rows, 79/79 ONNX (100%) |
| Layer-2 classifier abstentions (report) | 5 / 75 (6.7%) |
| Layer-2 classifier decided (report) | 70 / 75 (93.3%) |
| Layer-2 classifier differed from rules (report) | 41 |
| Layer-2 classifier matched rules (report) | 29 |
| Layer-2 bundle counts (journal) | produce 38, hold 24, scout 8, attack 5, defend 2, expand 1, retreat 1 |
| Layer-1 bundle counts (journal) | L1_HOLD 39, L1_ENGAGE 20, L1_SCOUT 9, L1_REGROUP 7, L1_DEFEND 4 |
| Orders submitted / failed | 86 / 0 |
| Hold outcomes (no command) | 25 journal rows |
| `baseUnderAttack=true` rows | 9 |
| Rows with base under attack + old `L1_HOLD` | 2 (final row 47520 is one) |
| Executed Layer-2 `defend` | 2 / 79 |
| New architecture chose `Team_Defend` | 16 / 79 |
| New architecture chose `Team_Defend` that executed as `defend` | 0 / 16 |
| New architecture reported emergency Layer-1 | 9 / 79 |
| Emergency rows where old Layer-1 was not `L1_DEFEND` | 5 / 9 |

Low-confidence NLI choices:

- Layer-2 classifier decided 74 times in the journal.
- Entailment for the chosen option: min 0.078, median 0.342, max 0.917.
- 28 / 74 decided choices had entailment below 0.20; 42 / 74 below 0.50.
- Example: tick 14880 chose `hold` with `entailment=0.1014`, `neutral=0.8459`,
  `contradiction=0.0528`, `rulesChoice=produce`.
- The report's change log shows repeated `rules=produce -> classifier=hold` between ticks
  11520 and 24000.
- Layer-1 classifier decided 31 times; min entailment 0.057, median 0.350;
  8 / 31 below 0.20.

Final decision at tick 47520 (`baseUnderAttack=true`):

- New architecture: `Layer 2 Team Strategy -> Team_Defend`; `Layer 1 Individual AI ->
  EMERGENCY:base under attack Defend_Choke`.
- Executed: Layer 2 `produce` (queues `u_bomber`), Layer 1 `L1_HOLD`
  (`hold: no command issued`).

This is the clearest proof of the split: the part that looks smart in the HUD was advising
defense, while the part that sends commands held the tactical layer.

## 3. Headless A/B check (active vs observeOnly)

Setup: same map `dev-tests/runs/visible-assets/maps/skirmish/0 Spectator 1v1.tmx`,
same `preferences.toml` from the visible run modified only to set `autosaving = "false"`,
15,000 ticks (247 s), team 2, `aiDifficulty = 3`, headless. Both runs were launched
concurrently. Global seeds differed (active 953317587, observe 736374736), so this is one
illustrative pair, not a statistical proof.

| Metric at tick 14,880 | Active (mod issues orders) | observeOnly (no mod orders) |
|---|---:|---:|
| Own credits | 3,834 | 1,787 |
| Own units | 47 | 46 |
| Own combat power | 12,700 | 14,750 |
| Visible enemy units | 46 | 62 |
| Visible enemy power | 39,050 | 49,850 |
| Bases built / lost | 16 / 1 | 17 / 2 |
| Units produced / lost | 37 / 8 | 36 / 8 |
| Orders submitted | 62 | 0 |

What this shows:

- The active classifier **does change state** (different credits, enemy power, army
  composition).
- It did **not** produce a clear own-army advantage at this point; active had more credits
  and fewer visible enemies but lower own combat power.
- Team 1 was still far ahead in both runs (team 1 visible power 39,050-49,850 vs team 2
  own power 12,700-14,750), so neither run supports a claim that the classifier wins.
- The classifier caused tactical changes in the active run: 15 of 25 decided Layer-2
  decisions differed from rules; 62 orders were issued with 0 failures.
- Layer-1 ONNX differed from rules 0 times in both runs and abstained 59-63% of the time,
  so Layer-1 ONNX contributed no independent choice in this test.
- Under the two parallel JVMs, each run had 1 inference timeout fallback (3.1% of
  decisions; max classifier latency ~1,014 ms against the 1,000 ms limit). The fallback
  worked; this is a latency robustness risk, not a crash.

Limit: this pair ran for 247 s with different global seeds and no match winner. It is useful
as a sanity check, not as evidence that the classifier helps or hurts win rate.

## 4. What is missing / broken (prioritized)

### P0 - The new architecture does not control the game

- `DecisionEngine.startLayered()` receives the architecture hints, but `scoreAndChoose()`
  ignores them while ONNX is active. In the live run, 100% of decisions were ONNX mode, so the
  64/69-feature Utility-AI blend never selected an order.
- Fix direction: make `CommanderArchitecture` the single decision source and feed its chosen
  focus into the option/veto/execution pipeline; remove or demote the old NLI path to a
  diagnostic. Do not keep two independent Layer-1/Layer-2 stacks that can disagree.

### P0 - The executed NLI path has no hard emergency priority

- `abstainMinProb=0.05` and `abstainMargin=0.08` allow very weak entailment to decide.
- In the live run, 28 of 74 Layer-2 choices had entailment < 0.20; `hold` was chosen on
  24 rows and `L1_HOLD` on 39 rows.
- On 9 `baseUnderAttack=true` rows, old Layer-1 was `L1_HOLD` twice and old Layer-2 was not
  `defend`/`retreat`/`produce` twice (`scout` at 35040, `attack` at 42720). At tick 47520
  Layer-1 held during the base attack.
- Fix direction: enforce `Base Under Attack > Catastrophic AoE Threat > Failed Wave Counter >
  Economy/Tech` in the executing path, not only in the advisory architecture; never allow
  `hold` on the tactical layer while the base is under attack unless the defender list is
  empty; raise abstention thresholds or calibrate against logged outcomes.

### P0 - Action layer is not mod-agnostic

- `OptionGenerator.expand()` hardcodes `extractorT1` and `extractor`.
- `OptionGenerator.produce()` falls back to hardcoded vanilla IDs in `GENERIC_PRODUCTION`.
- `ModProfiler` already computes money generators and tech gatekeepers, but the executing
  `OptionGenerator` does not use those rankings.
- Fix direction: derive expandable income buildings and production candidates from
  `ModProfile` / `UnitProfile` capability vectors and cost-normalized metrics; keep the old
  names only as a last-resort compatibility fallback.

### P1 - Layer-1 ONNX has no demonstrated independent value

- In the live run Layer-1 ONNX differed from rules 5 times, all in low-confidence ranges.
- In the 15,000-tick A/B it differed 0 times and abstained 59-63%.
- The small hand-weighted linear models are not learned policies; their outputs are weak
  priors. That is acceptable as a fallback, but not evidence of a strong commander.
- Fix direction: evaluate rule-only vs utility-only vs utility+ONNX on multiple seeds and
  full matches before claiming ONNX adds strength; add a proper outcome metric
  (win rate, units/power at fixed times, bases lost).

### P1 - Command bandwidth is coarse

- One Layer-2 command per 8 s (one unit, one extractor, or up to 8 units attack-move).
- Layer-1 commands at most 8 units (`Math.min(..., 8)`) and often chooses `L1_HOLD`.
- With 54 Layer-2 orders in 79 decisions and 86 total orders in 13 minutes, the mod is an
  occasional order injector; the built-in AI still does most production, pathing, and micro.
- This is partly intentional ("clean split"), but it caps how much "decision classifier"
  influence can exist unless the architecture also coordinates sustained production/build
  queues and army-wide objectives.

### P1 - Post-game finalization is missing on abnormal exit

- The visible match crashed at 17:51:30 in the Intel GPU driver
  (`igxelpicd64.dll+0x5d5ab`, `EXCEPTION_ACCESS_VIOLATION`) immediately after the second
  autosave failed to rename `autosave.rwsave.tmp` over `autosave.rwsave`.
- The mod's report stayed at `written: 2026-12-26 17:51:10 (checkpoint - match still
  running)` and the journal had no `terminal`/`defeated` fields. The mod itself reported
  0 errors and 0 classifier inference errors.
- Fix direction: write a final/abnormal-exit report on shutdown hook or periodic checkpoint
  labeled clearly, and set `autosaving = "false"` in test runs until the Windows autosave
  rename issue is avoided.

### P2 - Only one commanded team at a time

- `targetTeam` is a single team; in-game team selection switches which team is commanded.
  This is fine for the 1v1 spectator test but not for simultaneously commanding multiple
  allied/enemy AIs. If multi-AI control is desired, state the limit in the README or add
  per-team instances.

### P2 - Latency margin under parallel runs

- Default `inferenceTimeoutMs=1000`; in the parallel A/B, one decision per run hit the timeout
  at ~1,014 ms. The fallback worked (0 crashes), but a longer timeout or cached/async scoring
  would reduce fallback decisions on slower machines.

## 5. Is the classifier "not just simple actions" but "something big"?

**Current answer: no, not yet as a commander.**

- It is not cosmetic: it submits real commands (86 orders in the live run, 62 in the A/B
  active run, 0 failed), picks from 7 team bundles and 5 tactical stances, uses live
  observations, and reacts to counter picks and visibility.
- But the executed decisions are coarse single orders, the executed model is a
  general-purpose NLI prompt scorer with very low abstention thresholds, the most frequent
  choices are `hold`/`produce`, and the stronger two-layer architecture never controls the
  orders in ONNX mode.
- The architecture that would deserve the name "big" is currently evidence/logging plus a
  rules-fallback hint. It recommends `Team_Defend` 16 times in the live run and gets
  `defend` executed 0 times.

## 6. Verification performed

- Read the source and cross-checked the two decision stacks:
  `CommanderMod.java`, `DecisionEngine.java`, `Layer1Controller.java`,
  `OptionGenerator.java`, `ActionExecutor.java`, `engine/CommanderArchitecture.java`,
  `engine/Layer1Controller.java`, `engine/Layer2Controller.java`, `CommanderConfig.java`,
  `ARCHITECTURE.md`.
- Parsed the live journal/report and the A/B journals/reports with Python.
- Inspected both ONNX graphs and initializers with the `onnx` Python package.
- Ran one 15,000-tick headless A/B pair (active vs observeOnly) on the spectator map.
- Did not run the full regression suite; no code was changed.
- Did not visually verify the HUD; all findings above are from source, files, and logs.

## 7. Recommended next steps (in order)

1. Remove the split-brain: make the Utility-AI + architecture focus the only decision path
   that produces orders; keep the NLI path as a fallback or delete it from execution.
2. Add a hard, executed emergency override for base-under-attack and catastrophic AoE.
3. Raise/calibrate abstention and confidence thresholds, or train/evaluate a real policy
   model; do not let 0.05-0.10 entailment drive `hold`.
4. Make `OptionGenerator` use `ModProfile` capability vectors instead of hardcoded vanilla
   unit IDs.
5. Add a fast-forward headless mode and run multiple seeds/full matches to compare:
   built-in AI only vs rules-only vs Utility-AI-only vs Utility+ONNX.
6. Investigate the Windows autosave rename failure so test matches can finish cleanly.
