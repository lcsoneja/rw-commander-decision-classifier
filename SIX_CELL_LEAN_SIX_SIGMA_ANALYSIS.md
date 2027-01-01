# Six-Cell 36,000-Tick Canary — Lean Six Sigma Analysis

Generated: 2027-01-01

## Ground truth / provenance

- Run report: `ATTACK_FIX_CANARY_REPORT.md` (generated `2027-01-01T02:38:33Z`, overall `PASS`: 6 passed, 0 failed, total wall time `221.65 s`).
- Raw run directory: `dev-tests/smoke-orthogonal-36k-attackfix-runs/`
- Runner: `dev-tests/run_orthogonal_smoke.py`
- Per-cell evidence: `commander-logs/report-t*.txt`, `commander-logs/commander-t*.jsonl`, `commander-logs/architecture-t*.jsonl`, `replays/`.
- Protocol: seed `20270001`, `36,000` ticks, tick interval `480`, difficulty `Impossible`, `observeOnly=false`, Area Control enabled, replay recording enabled, `--workers 1`.
- Jars:
  - `dist/rw-commander-0.1.0-fixed.jar` — SHA-256 `d2b727d99ded5fdb2e013ee48c5f1e290bdbda08ea27b3ffa2937c825d280a14`
  - `dist/rw-commander-adaptive.jar` — SHA-256 `609652b6ffc4a9e0b88df00d0f3d3e8d0dc8bb5f474006821853ccb94bfd30c7`
- This is a six-cell mechanism/compatibility canary, one seed per cell, with different maps/mods/formations. It is not a statistical win-rate experiment. Wilson 95% intervals below quantify uncertainty, but cross-cell comparisons are descriptive only.

## Define (CTQ and problem statement)

**CTQ:** a commanded team reaches a terminal win (all opponent teams defeated) within 36,000 ticks, with zero report errors and zero failed orders.

**Observed defect:** 6/6 cells ended `U` (undefined / no terminal winner). Win rate `0/6 = 0.00%` (Wilson 95% CI `0.00–39.03%`); defect rate `6/6 = 100%` (95% CI `60.97–100%`). This is a `1,000,000 DPMO` result for the terminal-win CTQ.

**Mechanism CTQs:** these passed cleanly:

- Report errors: `0` in all 6 cells.
- Failed orders: `0` in all 6 cells.
- Adaptive fallbacks: `0` across all 6 cells.
- Cell 2 (`adaptiveEnabled=false`) produced `0` adaptive records, confirming strict no-op rollback.

## Measure

### Cell scorecard

| Cell | Architecture | Scenario | Outcome | Decisions | Feasible attacks / decisions | Attacks chosen | Final own power / visible enemy total (mobile + static) | Own / enemy total | Bases built / lost | Units produced / lost | Idle combat ratio |
|---|---|---|---:|---:|---:|---:|---|---:|---:|---:|---:|
| cell1-baseline-0.1.0 | 0.1.0 fixed baseline (no adaptive) | Lake 1v1 | U | 76 | 22 / 76 (28.9%) | 1 | 8,250 / 19,200 (4,300 + 13,900) | 0.430 | 28 / 4 | 52 / 26 | 0.538 |
| cell2-adaptive-disabled-rollback | adaptive jar, `adaptiveEnabled=false` | Lake 1v1 | U | 79 | 31 / 79 (39.2%) | 1 | 7,500 / 29,300 (7,800 + 18,000) | 0.256 | 14 / 5 | 60 / 34 | 0.357 |
| cell3-adaptive-enabled-1v1 | adaptive enabled | Lake 1v1 | U | 81 | 23 / 81 (28.4%) | 9 | 8,150 / 33,000 (10,800 + 19,200) | 0.247 | 23 / 3 | 49 / 29 | 0.077 |
| cell4-adaptive-2v2-follower | adaptive enabled, team share | Islands 2v2 | U | 153 | 0 / 153 (0.0%) | 0 | t1 2,550; t3 6,300 / 43,150 (17,250 + 23,900) | t1 0.059; t3 0.146 | t1 5/0; t3 4/0 | t1 51/43; t3 46/30 | t1 0.200; t3 0.000 |
| cell5-adaptive-ek-1v1 | adaptive enabled | EK, Volcano Duel 1v1 | U | 83 | 21 / 83 (25.3%) | 1 | 8,250 / 33,650 (8,550 + 22,100) | 0.245 | 21 / 6 | 42 / 23 | 0.111 |
| cell6-adaptive-ron2-3v3 | adaptive enabled, team share | RoN2, Crossing 3v3 | U | 226 | 98 / 226 (43.4%) | 47 | t1 2,050; t3 2,600; t5 1,600 / 3,800 (750 + 3,050) | t1 0.539; t3 0.684; t5 0.421 | t1 9/0; t3 11/0; t5 10/0 | t1 40/21; t3 50/20; t5 30/10 | t1 1.000; t3 1.000; t5 0.000 |

### Pooled measurements

- Total decisions: `698` (76 + 79 + 81 + 153 + 83 + 226).
- Decisions with a feasible attack option: `195 / 698 = 27.94%` (Wilson 95% CI `24.74–31.38%`).
- Attacks chosen: `59` total; `59 / 698 = 8.45%` of all decisions; `59 / 195 = 30.26%` (95% CI `24.24–37.03%`) of feasible-attack decisions.
- End-state material deficit (`own combat power < visible enemy total`): `9 / 9` commanded team reports across the 6 cells (cell4 contributes 2 teams and cell6 contributes 3).
- Cell 4 zero-feasibility rate: `0 / 153 = 0.00%` feasible (95% CI `0.00–2.45%`), i.e. `100%` of decisions had no legal attack.

### Adaptive-layer measurements

| Cell / leader | Adaptive records | Free / forced | Rewards applied (zeros) | Fallbacks | Chosen arm counts `[Coordinate_Push, Team_Defend, Tech_Race, Map_Control, Economic_Boom]` | Baseline→adaptive directive changes | Cumulative reward | Terminal reward / bonus |
|---|---:|---:|---|---:|---|---:|---:|---:|
| cell3 t1 | 75 | 75 / 0 | 74 (63 zeros) | 0 | `[40, 16, 0, 0, 19]` | 33 / 75 | 0.54 | 0.0 / 0.0 |
| cell4 t1 (leader) | 75 | 74 / 1 | 73 (66 zeros) | 0 | `[26, 2, 0, 0, 46]` | 19 / 75 | 0.50 | 0.0 / 0.0 |
| cell4 t3 (follower) | 75 | 0 / 75 | 0 | 0 | no updates | — | 0.00 | not applied |
| cell5 t1 | 75 | 75 / 0 | 74 (63 zeros) | 0 | `[8, 18, 30, 0, 19]` | 46 / 75 | 0.54 | 0.0 / 0.0 |
| cell6 t1 (leader) | 75 | 75 / 0 | 74 (65 zeros) | 0 | `[75, 0, 0, 0, 0]` | 0 / 75 | 0.09 | 0.0 / 0.0 |
| cell6 t3 (follower) | 75 | 0 / 75 | 0 | 0 | no updates | — | 0.00 | not applied |
| cell6 t5 (follower) | 75 | 0 / 75 | 0 | 0 | no updates | — | 0.00 | not applied |

- Leader adaptive decisions total: `300`; applied live rewards: `295`; zero rewards: `257 / 295 = 87.1%`.
- Cell 2 had adaptive disabled by configuration and correctly produced no adaptive records.

## Analyze

### 1. Primary finding: all six architectures are failing the terminal-win CTQ

There is no architecture in this canary that won. The answer to “which architectures keep losing” is: **all six cells ended unresolved**, and every commanded team ended materially weaker than the visible enemy force. However, the failure modes are not equal.

### 2. Pareto of observed failure modes

1. **End-state material deficit — 9/9 commanded teams (100%).** Final own combat power is lower than visible enemy total power in every team report: ratios range from `0.059` (cell4 t1) to `0.684` (cell6 t3). Even where own mobile power exceeded visible enemy mobile power (cell1 t1 `1.919`; cell6 teams `2.133–3.467`), enemy static building power remained much larger, and no terminal win was achieved.
2. **Attack conversion failure — 4/6 cells had ≤1 attack chosen.** Cells 1, 2 and 5 chose `1` attack each despite `22`, `31` and `21` feasible-attack decisions. Cell 4 chose `0` attacks.
3. **Cell 4 attack lockout — 153/153 decisions had no feasible attack.** `Own combat power / visible enemy mobile power` peaked at `0.6842` (t1) and `0.6905` (t3), never reaching the `0.75` attack threshold.
4. **Adaptive layer is not receiving a useful learning signal.** `257/295` live rewards were zero; terminal reward and terminal bonus were `0.0` in every cell because every match ended `U`. `phi` saturates at `ownCombatPower / 300.0` (`AdaptiveTeamBandit.java:187-205`), so combat power above 300 cannot increase reward; terminal bonus only fires on terminal win/loss (`AdaptiveTeamBandit.java:520-549`), which never happened.
5. **Multi-team follower teams do not adapt.** Cell4 t3 and cell6 t3/t5 logged `shared_follower` (cell6 t3 also `catastrophic_pivot_override`) and had `0` updates. That is 3 teams / 225 decisions with no adaptive learning.
6. **Mechanism failures are not the cause.** Errors, failed orders and adaptive fallbacks are all `0`; the software path is working. The failure is behavioural/strategic, not a crash or exception.

### 3. Cell-by-cell root cause evidence

- **cell1 — 0.1.0 fixed baseline (U, moderate).** Built 28 bases, produced 52 units, but chose only 1 attack; enemy static power remained 13,900 and total enemy power 19,200 vs own 8,250. 4 bases lost. The 0.75 gate was frequently open (22 feasible decisions; final mobile ratio 1.919), so the blocker here is not only the gate: attack is feasible but rarely selected.
- **cell2 — adaptive disabled rollback (U, severe).** Mechanically correct no-op. Only 1 attack chosen; final own power 7,500 vs enemy 29,300; 5 bases lost from 14 built. This is essentially the baseline policy without adaptive influence and it did not convert.
- **cell3 — adaptive enabled 1v1 (U, severe).** Best 1v1 attack count (9, or 39.1% of feasible decisions), but final own power 8,150 vs enemy 33,000. Thompson sampling spread across `[40, 16, 0, 0, 19]` and changed 33/75 baseline directives, yet 63/74 rewards were zero and the cumulative reward was only 0.54. It attacked more but still ended heavily outscaled.
- **cell4 — adaptive 2v2 team share (U, worst / structurally locked).** Zero attacks and zero feasible attacks in 153 decisions because the mobile-power ratio never reached 0.75. Both teams had extreme deficits (t1 2,550 vs 43,150; t3 6,300 vs 43,150). Team 1 lost 43 units after producing 51. The leader mostly picked `Economic_Boom` (46/75), while follower team 3 had no adaptive updates and inherited the leader's directive. This is the clearest “keeps losing” architecture.
- **cell5 — adaptive + EK 1v1 (U, severe).** Only 1 attack chosen; 6 bases lost from 21 built; final own power 8,250 vs enemy 33,650. The bandit spread widely (`Tech_Race` 30, `Economic_Boom` 19, `Team_Defend` 18, `Coordinate_Push` 8) and changed 46/75 directives, including large ±0.45 rewards, but still produced no win; 63/74 rewards were zero.
- **cell6 — adaptive + RoN2 3v3 (U, least material deficit but stalemate/no adaptation).** Most attacks (47) and 0 bases lost on all three teams; final own/enemy total ratios 0.42–0.68, better than other cells. However all three teams were still unresolved, team 1's leader chose `Coordinate_Push` 75/75 times with 0 baseline changes, followers had 0 updates, and 2/3 teams reported idle combat ratio `1.000`.

### 4. Measurement-system / reward finding (why the adaptive layer cannot learn which strategy is losing)

In `rw-commander-adaptive/src/rwcommander/engine/AdaptiveTeamBandit.java`:

- `phi()` uses `clamp01(snapshot.ownCombatPower() / 300.0)` (line 190), so any team with 300+ combat power gets the maximum power term. Observed final powers are 1,600–8,250, far above that cap.
- Terminal reward/penalty only appears in `finishMatch()` when `terminal` is true (`terminalBonus = terminal ? (defeated ? -1.0 : 1.0) : 0.0`, lines 535-536). All six cells are `U`, so `terminal=false`, `terminalBonus=0.0`, and `terminalReward=0.0`.
- Result: the adaptive bandit receives a nearly flat, saturated reward; 87.1% of applied rewards are exactly zero. Its arm choices (e.g. cell6 locking on `Coordinate_Push`, cell4 favouring `Economic_Boom`) are therefore not evidence of learned winning strategies.

### 5. Constraint finding (attack feasibility)

In `rw-commander-adaptive/src/rwcommander/OptionGenerator.java:665-671` and `Layer1Controller.java:113-120`, attack feasibility is:

- `ownPower < visibleEnemyMobilePower * attackPowerRatio` → infeasible; default `attackPowerRatio = 0.75`.
- Enemy buildings are excluded from the gate (logged separately as `visibleEnemyStaticPower`), which allows attacks when mobile power is low, but does not itself ensure the team can defeat static bases.

Observed consequences:

- Cell 4 never reached the 0.75 threshold; `0/153` feasible attacks.
- Cells 1/2/5 often had feasible attacks (`22/31/21` decisions) but selected an attack only once each, so raising feasibility alone is not sufficient; attack scoring/priority and threat response also need to be tested.
- Cells 3 and 6 had the most attacks (`9` and `47`), but still did not reach a terminal win; more attacks alone did not convert under these conditions.

## Improve (recommended next experiments, not yet run)

1. **Fix the adaptive measurement before judging adaptation.** Replace or rescale `phi` so rewards respond to relative combat power / base health / territory / score at the relevant scale, and test with a known terminal outcome or a shaped win-probability signal. Do not interpret the current Thompson-sample distributions as strategy learning.
2. **Run a controlled attack-threshold test on the 0.1.0 line.** Compare `attackPowerRatio` 0.75 (current) vs 0.60 vs 0.50, one knob per jar, on the same protocol; measure feasible-attack rate, attacks chosen, static enemy power destroyed, base losses, and terminal wins. Cell 4 is the forcing case because 0.75 makes attack structurally impossible there.
3. **Separate “gate open” from “attack selected.”** Cells 1/2/5 show the gate open but attack rarely selected; test attack priority/score or defend-vs-attack trade-off separately from the feasibility ratio.
4. **Test team-share fallback.** In 2v2/3v3 only the leader updates; followers never learn. If the leader's arm is wrong, the whole team inherits it. Consider letting followers learn their own directive or define an explicit leader-reward credit assignment.
5. **Do not promote any cell as a winning architecture from this canary.** Re-run the fixed baseline and the best candidate on a larger paired seed set before making win-rate claims.

## Control / limits

- Evidence is 1 match per cell (6 matches total), one seed, mixed maps and mods; no statistical win-rate ranking is possible.
- Modded cells (EK, RoN2) may have different unit power tables and economies; the power comparisons there are supporting evidence, while the `U` outcomes are direct facts from the results JSON.
- All conclusions about attack feasibility and reward saturation are traceable to the exact code lines cited above and the per-cell journals under `dev-tests/smoke-orthogonal-36k-attackfix-runs/`.
- No classifier logic, AI logic, map files, or frozen baselines were changed for this analysis.
