# Phase 3.6 Regression Report

Date: 2026-12-29  
Repo: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier`

> **Artifact note:** this report covers the regression investigation and its 50-seed baseline on jar SHA-256 `233884aeeca5c06f0eb8f45b89afa0d09f8b48aa2ef85fa787e9fac54cd4c5f4`. The later Block 3 economy-quality/reserve change produced a newer artifact, SHA-256 `98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8`; see `PHASE36_ECONOMY_REPORT.md` and the final section of `PHASE_WORKLOG.md` for its verification and 24-match benchmark.

## Conclusion

**Classification: no regression proven.** The reported Phase 3.5 regression (91.7% -> 75.0%) was not reproduced as a single-feature regression. The Phase 3.5 features stayed enabled and configurable; the legacy Phase 3 hysteresis margin (0.20) was restored via configuration.

The larger 50-seed paired sample (200 matches, current jar frozen) measured:

- **Active:** 75W/19L/6U = **79.79% decided** (75/94; 95% Wilson CI 70.57-86.66%), 75.00% win share if UNKNOWN is not a win (95% CI 65.70-82.45%).
- **Observer:** 24W/44L/32U = **35.29% decided** (24/68; 95% Wilson CI 25.00-47.16%), 24.00% win share (95% CI 16.69-33.23%).
- Active vs observer decided win rate, Fisher exact **p = 1.42e-8** (descriptive, not causal).
- Phase 3's 11W/1L (91.7%) vs the large active sample 75W/19L (79.79%), Fisher exact **p = 0.456**: the old 91.7% result is compatible with the ~80% large-sample rate and is treated as **non-reproducible small-sample variance**.

The Phase 4 decision gate is still unmet because 91.7% cannot be reproduced, but **there is no evidence that Phase 3.5 introduced a regression**. Phase 4 was **not started**.

**Observer-arm validity: confirmed as a valid no-classifier / no-orders control with no structural disadvantage found in code or execution.** The ~80% active decided win rate (75/94 = 79.79%, 95% CI 70.57-86.66%) is recorded as the new Phase 3.6 baseline. The initial observer-vs-vanilla gap (35.3% vs 50.0%, Fisher p = 0.0617) disappeared after 80 extra matches per control: combined observer 43.09% vs vanilla 50.0%, Fisher p = 0.252 — consistent with sampling noise.

## What changed

1. Added temporary runtime feature flags in `rwcommander/engine/FeatureFlags.java` (10 flags, default `true`) for controlled ablations only. The Phase 3.5 jar had no per-feature runtime toggles. The journal/config summary exposes the flag set.
2. Restored Phase 3's `0.20` hysteresis switch gap as the shipped default without changing library defaults or test expectations:
   - New resource: `rw-commander-mod/assets/rwcommander-scoring.properties`
     - `switch.replaceFixedGap=false`
     - `switch.margin=0.20`
   - `rw-commander-mod/build.sh` copies it to the jar root.
   - At runtime `ScoringConfig.get()` loads this resource and passes Phase 3's configured `archSwitchMargin=0.20` to `HysteresisLock`.
   - Phase 3.5's adaptive margin remains available by setting `switch.replaceFixedGap=true` (optionally with `switch.margin=<value>`).
   - Verified in fresh regression journals: non-architecture decisions record `switchMargin=0.20`; architecture-overridden selections still record `0.0` because they bypass the hysteresis lock.
3. Normalized `rw-commander-mod/build.sh` line endings from CRLF to LF to clear the shell linter warning on the edited line.
4. No changes to RWX, ONNX/model paths, parallel lanes, or the playtest jar. No use of `api.commands` to bypass `api.ai.submitActions`. No tests or expectations were disabled or rewritten.

## Final jar

- Artifact: `dist/rw-commander.jar`
- SHA-256: `233884aeeca5c06f0eb8f45b89afa0d09f8b48aa2ef85fa787e9fac54cd4c5f4`
- Build: `bash rw-commander-mod/build.sh` -> rc=0
- Phase 3.5 probe: **66/66 passed**
- Full regression: **121/121 passed**, `ALL CHECKS PASSED` (`dev-tests/_ablation_tmp/regression-final.txt`)
- Regression failures: **0 failed orders / 0 errors**

Previous baselines for reference:

| Version | Jar SHA-256 | Benchmark |
|---|---|---|
| Phase 2 | - | active 10W/2L/0U, 83.3% |
| Phase 3 | `b13532e690cd3a656b9e8076bcf3ed03039f344d8b949a6bf76fca6f38f5b5cf` | active 11W/1L/0U, 91.7%; L1_HOLD 10.34%; L2 hold 4.83%; avg 5,708.3 ticks |
| Phase 3.5 (runs 4+5) | `d21a4744cc0d62ee9917d939d445d352b6fab8fe1496384b98df393b6430b287` | active 18W/6L/0U, 75.0%; L1_HOLD 12.74%; L2 hold 2.88%; avg 8,072.5 ticks |
| 0.1.0 (historical baseline) | `d1e74d752e830e86a02b7ff5d0429dac9c22165c15aa1a6337dc7c60798e4920` | active 88W/10L/2U, 89.80% decided (95% CI 82.23-94.36%); win share 88.00% (95% CI 80.19-93.00%); L1_HOLD 18.14%; L2 hold 9.29%; avg 7,323.5 ticks; failed orders/errors 0/0 |

Historical 0.1.0 baseline artifact: `dist/rw-commander-0.1.0.jar`, 45,362,563 bytes, 209 entries (preserved copy of the 0.1.0 playtest jar; see `PHASE36_0_1_0_BASELINE_REPORT.md` for protocol, probe compatibility, and comparison with the current Phase 3.6 baseline). The current Phase 3.6 baseline remains `dist/rw-commander.jar` (`98fc934a...`).

Phase 3.5 was re-run once before editing (`PHASE35_BLOCKA_CONFIRM_RESULTS.json`): active 10W/1L/1U (90.9% decided), observe 2W/8L/2U. That already showed large run-to-run variance.

## Ablation table

All rows: spectator map only, 24 matches = 12 active + 12 observe, seeds `20261228`-`20261233`, targetTeam 1 and 2, 36,000 tick cap. **Every run had 0 failed orders / 0 errors.** The `d21a` jar could not run ablations because it lacked `FeatureFlags.class`; those invalid runs were discarded. The default `d21a` jar was also repeated 11 times: **85W/44L/3U = 65.9% decided**.

| Variant (one feature off unless noted) | Active W-L-U | Decided win rate | Avg ticks | L1_HOLD % | L2 hold % |
|---|---:|---:|---:|---:|---:|
| Default: all Phase 3.5 features on, run 1 | 11-1-0 | 91.7% | 7,805.0 | 10.05 | 2.01 |
| No hard feasibility gate | 9-3-0 | 75.0% | 7,678.3 | 25.76 | 2.02 |
| No response curves | 10-2-0 | 83.3% | 6,317.5 | 5.62 | 1.25 |
| No multiplicative scoring | 10-2-0 | 83.3% | 5,495.0 | 11.51 | 1.44 |
| No momentum modifier | 8-3-1 | 72.7% | 9,338.3 | 18.60 | 9.92 |
| **No replace-fixed-switch-gap** | **11-1-0** | **91.7%** | **6,481.7** | **8.43** | **0.00** |
| No belief/visibility | 10-2-0 | 83.3% | 7,880.0 | 12.25 | 8.82 |
| No deterministic fallback | 10-1-1 | 90.9% | 8,423.3 | 24.54 | 14.35 |
| No production roles | 8-2-2 | 80.0% | 11,035.8 | 21.69 | 6.78 |
| No ownership lanes | 9-3-0 | 75.0% | 9,771.7 | 33.46 | 3.15 |
| No deterministic tie-break | 7-4-1 | 63.6% | 8,975.8 | 23.43 | 4.60 |

Replication and controls:

| Group | Active matches | W-L-U | Decided win rate | Avg ticks | L1_HOLD % | L2 hold % |
|---|---:|---:|---:|---:|---:|---:|
| Default all-on, 4 runs | 48 | 35-10-3 | 77.8% | 8,877.5 | 18.15 | 1.74 |
| No replace-fixed-switch-gap, 4 runs | 48 | 38-8-2 | 82.6% | 9,468.5 | 17.88 | 2.57 |
| All features off (Phase 3 behavior control), 2 runs | 24 | 18-5-1 | 78.3% | 8,993.8 | 28.20 | 4.12 |

The all-off control itself produced 10W/1L/1U once and 8W/4L once. The old 91.7% baseline was therefore not consistently reproducible even with all Phase 3.5 features disabled.

### Feature firing evidence (not silent no-ops)

- Response curves: default journals evaluated `smoothstep` in factor breakdowns (46 in default run 1); `no-response-curves` had 0 and used linear only.
- Multiplicative combine: default journal showed `compFactor=0.5000 compensation=0.0250`; `no-multiplicative-scoring` showed `compFactor=0.0000 compensation=0.0000`.
- Momentum: default journal showed `momentum=1.250x`; `no-momentum` had no momentum multiplier/bonus. Default run 1 had 146 L2 selections at 1.25x and positive momentum bonus in 118 L2 and 138 L1 selections.
- Hard feasibility gate: default run 1 recorded 402 hard-infeasible options (262 low local power ratio, 140 no observed target) and 131/70 corresponding L1 vetoes; `no-hard-feasibility` had 0 hard infeasibility and no hard-gate vetoes.
- Belief/visibility: default run 1 had 2,089 `scoutTrigger=true` log lines; `no-belief-visibility` had 0 true / 4,477 false.
- Production roles: default run 1 generated 375 role-tagged production options; `no-production-roles` generated 582. The flag disables the role priority bonuses in `OptionGenerator`, not the labels. Probe coverage exists.
- Ownership lanes: default run 1 had 1,305 idle-sweeper lease skips; probe coverage exists.
- Deterministic fallback: never triggered in these 24-match samples because failed orders stayed 0; probe check 10 covers it.
- Deterministic tie-break: only affects exact ties; probe coverage exists.

### Orientation split

No run was one-sided; both targetTeam=1 and targetTeam=2 had wins and losses.

| Group | Target team 1 | Target team 2 |
|---|---|---|
| Default all-on, 4 runs | 20W/4L/0U | 15W/6L/3U |
| No replace-fixed-switch-gap, 4 runs | 17W/6L/1U | 21W/2L/1U |
| All features off, 2 runs | 7W/4L/1U | 11W/1L/0U |
| Phase 3.5 official Run 1 | 5W/1L/0U | 4W/0L/2U |
| Phase 3.5 official Run 2 | 4W/2L/0U | 2W/3L/1U |

## Diagnosis

1. **Dominant cause: small-sample variance, not one feature.** With 12 active matches per run, 95% Wilson intervals overlap heavily: 35/45 = 77.8% (approx. 63.8-87.5%) vs 11/12 = 91.7% (approx. 64.6-98.5%). No single-feature-off variant was clearly worse or better than default, and the all-off Phase 3 control (78.3% over 24 matches) was similar to default (77.8% over 48 matches). The engine global seed is uncontrolled; these results are descriptive, not causal proof.
2. **L1_HOLD rise is not a specific new veto.** Default 4-run L1_HOLD was 18.15%, no-replace was 17.88%, and the all-off Phase 3 control was 28.20%. HOLD reasons were dominated by `no_combat_units`, `only_hold_legal`, and `local_odds_insufficient` after army loss, not by a new Phase 3.5 gate. Default run 1 had 10.05% L1_HOLD and HoldReason counts (both layers) of 18 `no_combat_units`, 3 `only_hold_legal`, 2 `collapsed_economy`, 1 `local_odds_insufficient`.
3. **Longer games are explained by undecided 36,000-tick games and run variance.** Default averaged 8,877.5 ticks, no-replace 9,468.5, all-off 8,993.8. No single feature explains the earlier 5,708 -> 8,072 jump.
4. **Only one Phase 3.5 default removed a Phase 3 stability mechanism:** `ScoringConfig.DEFAULT_SWITCH_MARGIN = 0.0` with `replaceFixedSwitchGap = true`, replacing Phase 3's fixed 0.20 hysteresis margin. Restoring 0.20 gave the best combined descriptive result (82.6% over 48 active matches vs 77.8% default), but the difference is not statistically conclusive.

## Phase 3.5 feature status

- **Kept enabled by default:** hard feasibility gate, response curves, multiplicative scoring with Dave Mark compensation, momentum modifier, belief/visibility staleness, deterministic fallback, production roles, ownership lanes, deterministic tie-breaking.
- **Made configurable:** all 10 features via `FeatureFlags`; the switch margin via `rwcommander-scoring.properties` / `scoring.*` overrides.
- **Changed default:** `switch.replaceFixedGap=false` and `switch.margin=0.20`, restoring Phase 3 hysteresis behavior.
- **Removed:** none. No feature was shown to have no effect; deterministic fallback was simply not triggered in these samples.

## Final official benchmark runs

Command used for each run:

```bash
python dev-tests/run_ab.py --benchmark \
  --ticks 36000 \
  --seeds 20261228,20261229,20261230,20261231,20261232,20261233 \
  --cases "[p3]King of the Middle_spectator_1v1 (2AI).tmx@1;[p3]King of the Middle_spectator_1v1 (2AI).tmx@2" \
  --benchmark-report "$PWD/PHASE36_RUN<N>_BENCHMARK_REPORT.md" \
  --benchmark-json "$PWD/PHASE36_RUN<N>_RESULTS.json"
```

| Run | Arm | W-L-U | Decided win rate | L1_HOLD % | L2 hold % | Avg ticks | Failed orders / errors |
|---|---|---:|---:|---:|---:|---:|---:|
| 1 | active | 9-1-2 | 90.0% | 6.03 | 0.57 | 13,421.7 | 0 / 0 |
| 1 | observer | 3-6-3 | 33.3% | 24.80 | 3.27 | 13,587.5 | 0 / 0 |
| 2 | active | 6-5-1 | 54.5% | 17.89 | 1.38 | 8,259.2 | 0 / 0 |
| 2 | observer | 2-4-6 | 33.3% | 21.21 | 1.18 | 21,272.5 | 0 / 0 |

Orientation split:

- Run 1 active: targetTeam=1 5W/1L/0U; targetTeam=2 4W/0L/2U. Run 1 observer: T1 0W/3L/3U; T2 3W/3L/0U.
- Run 2 active: targetTeam=1 4W/2L/0U; targetTeam=2 2W/3L/1U. Run 2 observer: T1 0W/2L/4U; T2 2W/2L/2U.

Combined official active result: **15W/6L/3U = 71.4% decided** (15/21), or 62.5% if all 24 matches are counted as non-wins. This does **not** meet the requested goal of 10W/2L per run or at least 20W/4L combined. Including the four prior no-replace ablation runs (same runtime behavior), the result is **53W/14L/5U = 79.1% decided over 67 active matches**.

## Large paired-seed follow-up (50 seeds, current jar frozen)

The current jar was frozen for the whole run and re-hashed before/after: `233884aeeca5c06f0eb8f45b89afa0d09f8b48aa2ef85fa787e9fac54cd4c5f4`.

- Seeds: `20270001`-`20270050` (50 paired mod-RNG seeds)
- Cases: `[p3]King of the Middle_spectator_1v1 (2AI).tmx@1` and `@2`
- Matrix: 50 seeds x 2 target teams x 2 arms = **200 matches = 100 active + 100 observer**
- Ticks cap: 36,000; spectator map only
- Split across three batch reports: `PHASE36_LARGE_BATCH1_BENCHMARK_REPORT.md` / `_RESULTS.json`, `PHASE36_LARGE_BATCH2_*`, `PHASE36_LARGE_BATCH3_*`
- Combined JSONs: `PHASE36_LARGE_BATCH1_RESULTS.json`, `PHASE36_LARGE_BATCH2_RESULTS.json`, `PHASE36_LARGE_BATCH3_RESULTS.json`
- All 200 matches: **0 failed orders / 0 errors**

Command (one batch; same arguments, different seed range):

```bash
python dev-tests/run_ab.py --benchmark \
  --ticks 36000 \
  --seeds "$(seq -s, 20270001 20270017)" \
  --cases "[p3]King of the Middle_spectator_1v1 (2AI).tmx@1;[p3]King of the Middle_spectator_1v1 (2AI).tmx@2" \
  --benchmark-report "$PWD/PHASE36_LARGE_BATCH1_BENCHMARK_REPORT.md" \
  --benchmark-json "$PWD/PHASE36_LARGE_BATCH1_RESULTS.json"
```

### Active vs observer (reported separately)

| Arm | W-L-U | Decided win rate | 95% Wilson CI (decided) | Win share (UNKNOWN = not win) | 95% Wilson CI (share) | L1_HOLD | L2 hold | Avg ticks | Failed/errors |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Active | 75-19-6 | 75/94 = 79.79% | 70.57-86.66% | 75/100 = 75.00% | 65.70-82.45% | 433/1,978 = 21.89% | 182/1,978 = 9.20% | 9,093.8 | 0/0 |
| Observer | 24-44-32 | 24/68 = 35.29% | 25.00-47.16% | 24/100 = 24.00% | 16.69-33.23% | 864/4,067 = 21.24% | 292/4,067 = 7.18% | 18,160.9 | 0/0 |

Active vs observer for decided win rate: Fisher exact **p = 1.42e-8**. Active vs observer for win share with UNKNOWN counted as not-win: **p = 4.80e-13**.

### Orientation split (large sample)

| Arm | Target team 1 | Target team 2 |
|---|---:|---:|
| Active | 39W/10L/1U = 79.59% decided (95% CI 66.36-88.52%) | 36W/9L/5U = 80.00% decided (95% CI 66.18-89.10%) |
| Observer | 11W/27L/12U = 28.95% decided (95% CI 17.00-44.76%) | 13W/17L/20U = 43.33% decided (95% CI 27.38-60.80%) |

Both orientations show the same active advantage; neither side is responsible for the whole effect.

### Batch consistency

| Batch | Seeds | Active W-L-U | Active decided % | Observer W-L-U | Observer decided % |
|---|---|---:|---:|---:|---:|
| 1 | 20270001-20270017 | 25-8-1 | 75.76% | 7-19-8 | 26.92% |
| 2 | 20270018-20270034 | 25-7-2 | 78.12% | 10-14-10 | 41.67% |
| 3 | 20270035-20270050 | 25-4-3 | 86.21% | 7-11-14 | 38.89% |

No batch reproduced 91.7%; all batches were tightly clustered around ~80% active. Comparing the Phase 3 baseline 11W/1L (91.7%) to the large-sample 75W/19L (79.79%): Fisher exact **p = 0.456**, so the old result is not evidence of a regression, nor is it a reliable expectation.

Combining the two earlier official runs with this large sample for the frozen final jar: active **90W/25L/9U = 78.26% decided** (90/115; 95% Wilson CI 69.88-84.82%) over 124 active matches, 0 failed orders / 0 errors.

## Observer arm validity check (no-classifier control)

**Verdict: valid no-classifier / no-orders control; no structural disadvantage found in code or execution.** The ~80% active baseline is confirmed. The absolute active-vs-observer gap remains descriptive because the observer point estimate is lower than vanilla; see the caveat at the end of this section.

### Code path

- `rw-commander-mod/src/rwcommander/CommanderMod.java:197`: order-persistence tracking is explicitly disabled when `observeOnly=true`.
- `CommanderMod.java:630`: `runIdleControl` returns before planning or issuing control orders when `observeOnly=true`.
- `CommanderMod.java:778-779` (Layer 1) and `849-850` (Layer 2): non-HOLD choices record `observeOnly: command not submitted (...)` and never call `executor.execute` or `executeWithImmediateFallback`.
- `CommanderMod.java:293-304`: both active and observer arms call the same `api.getAi().configurePlayer(new AiPlayerConfig(targetTeam, true, AiPlayerMode.GAME_AI, AGENT_ID, ...))`. `rwx/core/src/main/kotlin/io/github/rwx/mod/impl/ApiImpl.kt:820` therefore sets `team.isTeamControlledByAI = true` in both arms: the commander team stays on the built-in AI.
- The `visibilityRadius=0f` property is read only by the mod's observation path in `ApiImpl.kt:1026-1033`; it does not change the game AI or gameplay.
- Both teams are AI-Impossible (`aiDifficulty = "3"`). The observer arm is the same AI-vs-AI game with the commander's order submission turned off; it is not a frozen or human-less team.

### Runtime evidence from the 50-seed large sample

- **Observer order results:** 4,067 decisions = 3,775 `observeOnly: command not submitted` (ATTACK_MOVE 1,710; BUILD 556; CUSTOM_ACTION 1,360; MOVE 149) + 292 hold; **0 accepted orders**.
- **Active order results:** 1,978 decisions = 1,796 accepted orders + 182 hold; **0 failed orders / 0 errors**.
- **Built-in AI operated on the observer team:** 41 observer matches reached tick 18,000; at that snapshot they averaged 20.2 own units, 11.5 combat-ish units, and 4,508.9 credits. This is not a disabled or frozen team.
- **Stalemate rate matches vanilla:** observer 32/100 undecided (32.0%) vs no-mod vanilla 28/80 undecided (35.0%), Fisher exact p = 0.751.

### No-mod vanilla control

To check whether the observer team was structurally disadvantaged, 80 matches were run on the same spectator map with **no mod jar at all** (`dev-tests/_ablation_tmp/vanilla_control.py`; raw rows in `dev-tests/vanilla-control-runs/combined_results.json`):

- Team B: 23 wins; Team C: 29 wins; undecided: 28 (all at 36,000 ticks).
- Vanilla team-decided outcomes: 52/104 = 50.0% (Team B 23/52 = 44.2%; Team C 29/52 = 55.8%; B vs C Fisher p = 0.327: no strong side bias).
- Observer absolute decided win rate is 24/68 = 35.3% vs vanilla 52/104 = 50.0%: Fisher exact **p = 0.0617** (not significant at 0.05). By target team: observer Team B 11/38 = 28.9% vs vanilla Team B 23/52 = 44.2% (p = 0.187); observer Team C 13/30 = 43.3% vs vanilla Team C 29/52 = 55.8% (p = 0.360).

**Caveat and conclusion:** The observer arm is valid for the within-benchmark comparison because it shares the exact mod configuration and built-in AI with the active arm; the only difference is that no orders are submitted. The initial observer point estimate was 15 pp below no-mod vanilla (p = 0.0617), but the follow-up 80 observer + 80 vanilla matches below show that gap is sampling noise. The active baseline itself is directly measured: **75W/19L/6U = 79.79% decided (95% CI 70.57-86.66%)** across 100 active matches. Treat the 44.5 pp active-observer gap as descriptive, not as a precision-corrected classifier effect size.

### Follow-up: setup-asymmetry audit and extra observer/vanilla matches

Setup audit (no asymmetry found):

- **Team assignment:** In all 100 original paired matches, `startingTeams` was `['B','C']`; targetTeam 1 (Team B) and 2 (Team C) were 50/50 in both active and observer arms; the opponent was the other stock team. Observer/active `commanderTeam` was B 50 / C 50; `aiPlayerName` was `AI - Impossible` in all 100. `modControlTeams` was only `[1]` or `[2]` matching targetTeam; no opponent was configured by the mod.
- **Opponent configuration:** In both mod arms the opponent is the unmodified stock AI-Impossible team. In the vanilla control both B and C are stock AI-Impossible with no mod jar.
- **Preferences/map:** A diff of observer `preferences.toml` vs vanilla `preferences.toml` showed only `lastModCount = "3"` vs `"2"`; `aiDifficulty = "3"` in both and all gameplay settings identical. Both used the same map path `maps/skirmish/[p3]King of the Middle_spectator_1v1 (2AI).tmx`.
- **Seed pairing:** Active and observer used the same mod RNG seed labels in 50 pairs per team (100 pairs total). The engine global seed is uncontrolled and differs per launch, so only the mod RNG seed is paired. Paired outcomes: both win 21; active-only win 31; observer-only win 3; both lose 9; active win/observer undecided 23; active lose/observer undecided 7; observer win/active undecided 0; observer lose/active undecided 4; both undecided 2. For decided pairs, discordant active-only wins 31 vs observer-only wins 3, exact McNemar p = 7.66e-7 (targetTeam 1: 20 vs 1, p = 2.10e-5; targetTeam 2: 11 vs 2, p = 0.0225). The active arm wins the same-seed pairs decisively, in both orientations.
- **Map side:** The vanilla 160-match control now shows a Team C edge: C 58 wins vs B 42 (Fisher p = 0.0336). Observer has the same direction: Team C 32/56 = 57.1% vs Team B 21/67 = 31.3% (C vs B Fisher p = 0.0059). So map side matters; observer's sample had more Team B decided matches (67 vs 56), which partly explains its lower overall rate.

Extra matches (same frozen jar, same map, same setup):

- **Observer extra 80** (`dev-tests/observer-extra-runs/results.json`, 40 targetTeam 1 + 40 targetTeam 2, seeds 20290001-20290080): 29W/26L/25U = **52.73% decided** (29/55). 0 accepted orders, 0 failed orders.
- **Observer combined 180** (original 100 + extra 80): 53W/70L/57U = **43.09% decided** (53/123; binomial vs 50% p = 0.1488). Undecided share 57/180 = 31.7%.
- **Vanilla extra 80** (seeds 20280101-20280180; combined with the original 80): 160 matches = B 42 wins, C 58 wins, 60 undecided; team-decided 100/200 = **50.0%**; undecided 60/160 = 37.5%. Observer vs vanilla undecided share Fisher p = 0.816.
- **Observer combined vs vanilla combined:** 53/123 = 43.09% vs 100/200 = 50.0%; Fisher exact **p = 0.2519** (not significant). Side-stratified: observer B 21/67 = 31.3% vs vanilla B 42/100 = 42.0% (p = 0.1937); observer C 32/56 = 57.1% vs vanilla C 58/100 = 58.0% (p = 1.0).
- **Conclusion:** There is no setup asymmetry between observer and vanilla that explains the initial 35.3% vs 50.0% result. The initial gap (p = 0.0617) was sampling noise; with 80 extra matches per control it shrank to 43.09% vs 50.0% (p = 0.2519), and observer Team C matches vanilla Team C almost exactly. The observer arm remains a valid no-order control; Phase 3.6 active baseline stays **75/94 = 79.79% decided** (95% CI 70.57-86.66%), and the active-observer gap remains descriptive. Jar hash unchanged: `233884aeeca5c06f0eb8f45b89afa0d09f8b48aa2ef85fa787e9fac54cd4c5f4`.

## Is Phase 4 safe to start?

**Phase 4 has not been started, and should not start without an explicit user decision.** There is **no regression proven** from Phase 3.5: the large paired-seed sample is consistent with ~80% active win rate, and the 91.7% Phase 3 number was a small-sample result (p = 0.456 vs the large sample). However, the originally requested recovery target (10W/2L per run or >=20W/4L combined) is not a reproducible benchmark target at this sample size, so the baseline expectation should be updated to ~80% active decided win rate (95% CI 70.6-86.7%) rather than 91.7%.

Recommended next options:

1. Treat 91.7% as non-reproducible, keep the frozen jar (`233884ae...`) and the no-replace default, and decide whether Phase 4 may proceed against the ~80% baseline.
2. Do not chase individual feature toggles further: no single feature showed a consistent effect, and the all-off Phase 3 control was 78.3% over 24 active matches.
