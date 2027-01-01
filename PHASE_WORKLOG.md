# Phase 3.5 / Autonomous Continuation Worklog

> Later work: Phase 3.6 regression investigation is in the final section below. The Phase 3.5 artifact/hash recorded here was superseded by the Phase 3.6 jar.

- Date: 2026-12-29
- Repo: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier`
- Phase 3.5 final artifact: `dist/rw-commander.jar` (45,412,658 bytes)
- Phase 3.5 SHA-256: `d21a4744cc0d62ee9917d939d445d352b6fab8fe1496384b98df393b6430b287`
- Build: `bash rw-commander-mod/build.sh` -> rc=0 (`dev-tests/build-phase35e.out`)
- Final Phase 3.5 probe: **66/66 passed** (`dev-tests/probe-phase35-final.out`)
- Final full regression: **121/121 passed**, `ALL CHECKS PASSED` (`dev-tests/regression-phase35-final.out`)
- Scope constraint respected: no RWX edits, no ONNX/model-path changes, no playtest-jar deployment, no `api.commands` bypass, no test expectation weakening.

## Block 0 — Phase 3 closure (recorded before Phase 3.5 work)

- Latest Phase 3 benchmark evidence: `PHASE3_TUNING_BENCHMARK_REPORT.md` and `PHASE3_TUNING_RESULTS.json`, dated 2026-12-29T03:13:20.
- Map scope: only `[p3]King of the Middle_spectator_1v1 (2AI).tmx`.
- Target-team orientation split is present in both JSON and report:
  - targetTeam=1: active 5W/1L/0U; observe 0W/4L/2U.
  - targetTeam=2: active 6W/0L/0U; observe 1W/3L/2U.
- Phase 3 baseline jar SHA-256: `b13532e690cd3a656b9e8076bcf3ed03039f344d8b949a6bf76fca6f38f5b5cf`.
- Phase 3 baseline active: **11W/1L/0U, 91.7%**, L1_HOLD **10.34%** (15/145), L2 hold **4.83%** (7/145), average **5,708.3 ticks**, 0 failed orders / 0 errors.
- Phase 2 baseline active: **10W/2L/0U, 83.3%**, L1_HOLD **11.11%** (19/171), L2 hold **8.19%** (14/171), average **6,720.0 ticks**, 0 failed orders / 0 errors.
- Gates present: full regression, Phase 3.5 probe, zero-failed-orders/errors hard gate, and target-team orientation split in every benchmark report.

## Block 1 — Phase 3.5 decision scoring upgrade (Category 1 only)

What changed:
- Added `engine/HardFeasibilityGate.java`: observable-facts-only hard gate (finite coordinates, map bounds, insufficient visible contact, insufficient local odds, observed attack target, selected units).
- Added named `[0,1]` response-curve support and configuration through `engine/ResponseCurve.java` and `engine/ScoringConfig.java` (`rwcommander-scoring.properties`, `commander.properties` `scoring.*` keys, or defaults).
- Replaced legacy additive scoring with the multiplicative combine and Dave Mark-style compensation in `engine/DecisionScoring.java`, used by `engine/UtilityAI.java`; deterministic tie-breaking is explicit.
- Added multiplicative momentum (`1.25x` default) as a score modifier; `engine/HysteresisLock.java` remains the single posture-stability owner (no additional lock/veto layer).
- Removed the old fixed `+0.20` stale-gap/stacked-lock behavior from the scoring path.
- `DecisionJournal` exposes factor breakdown, hard-gate fields, momentum multiplier/bonus, and switch margin; `DecisionOption` carries the corresponding fields.

Evidence:
- Probe checks cover hard gate, curve shapes/file override, multiplicative compensation, momentum, tie-breaking, and journal breakdown.
- Final benchmark uses only the configured jar above; no failed orders and no errors.

Benchmark result (final jar):
- Run 4 (`PHASE35_RUN4_BENCHMARK_REPORT.md` / `PHASE35_RUN4_RESULTS.json`): active 9W/3L/0U, L1 31/227 (13.66%), L2 2/227 (0.88%), avg 8,776.7 ticks; observer 3W/2L/7U.
- Run 5 confirmation (`PHASE35_RUN5_BENCHMARK_REPORT.md` / `PHASE35_RUN5_RESULTS.json`): active 9W/3L/0U, L1 22/189 (11.64%), L2 10/189 (5.29%), avg 7,368.3 ticks; observer 7W/1L/4U.
- Combined final-jar runs 4+5 active: **18W/6L/0U, 75.0%**, team1 9W/3L, team2 9W/3L, L1_HOLD 53/416 (12.74%), L2 hold 12/416 (2.88%), avg 8,072.5 ticks, 0 failed orders / 0 errors.

Next step / gate finding: functional gates pass, but the final-jar win rate (75.0% over 24 active matches) is below the Phase 3 baseline (91.7%, 12 matches) and Phase 2 (83.3%, 12 matches). The engine global seed is uncontrolled, so this is descriptive, not proof of causality; it still means Phase 4 should not be started without a decision to accept or retune.

## Block 2 — belief, visibility, fallback and runtime data

What changed:
- `ObservationSnapshot`, `ContactTrack`/`ContactTracker`, and `arch/BeliefState` track per-anchor vision staleness by tick timestamp for the base, known expansion pools, and last-known enemy clusters (400-unit grid cells; bounded at 256 anchors).
- Local power ratios and local own/enemy power use fog-legal visible observations only; no unseen unit is treated as absent or as zero threat.
- Added mission-requirement roles (`BUILDER`, `ANTI_AIR`, `COMBAT`, `ARMY`) in `OptionGenerator`; production queue checks inspect `getQueued()`.
- Added deterministic same-tick Top-K fallback candidate ordering in `CommanderMod.fallbackCandidates` (excludes tried, vetoed, infeasible, HOLD; deterministic rule priority).
- `ObservationSnapshot`/`Economy` expose builder, visible air, visible anti-air, savings-goal state, and all runtime-exposed currency balances/costs without collapsing them to a scalar.

Evidence (run 5 journals, final jar):
- Active: 2,268 generated options; hard gate rejected 380 (local power ratio below attackPowerRatio: 300; no observed target: 80).
- Observer: 6,420 generated options; hard gate rejected 1,180 (no observed target: 694; local power ratio: 486).
- No fallback reason triggered in run 5 active or observer (0 failed orders); deterministic fallback is covered by probe check 10.
- Savings-goal flags: 0 decisions (default `savingsGoalCost=0`); behavior is covered by probe.
- Production roles observed in options: active expand ARMY 184; produce ARMY 169, BUILDER 7, COMBAT 3. Observer expand ARMY 535; produce ARMY 487, ANTI_AIR 15, COMBAT 8.
- Multi-currency probe passes: custom balances/costs retain every currency, shortfall in any single currency blocks affordability, and no phantom credits/energy are added.

Next step: no further code needed for doable blocks; staleness is exposed in journals and tested in the probe.

## Block 3 — role requirements, production roles and lane ownership

What changed:
- Production options carry explicit mission roles (`BUILDER`, `ANTI_AIR`, `COMBAT`, `ARMY`) based on observable counts and air threat.
- `UnitAssignmentTracker` now has explicit lanes: `ECONOMY`, `PRODUCTION`, `COMBAT`, `SCOUT`, `CONTROL`; accepted leases record the lane, expose `ownerLane` / `isOwnedByOtherLane`, and the idle sweeper respects live ownership. This shares one lease registry across economy/production, Layer 1 combat/scout, and the idle sweeper.

Evidence (run 5 active, final jar):
- Submitted order lanes: DEFEND 130, PRODUCE 29, SCOUT 7, RETREAT 3, EXPAND 5, ATTACK 5.
- Idle sweeper (run 4+5 active): 193 fires / 3,128 lease skips (94.2% skip share), so leased economy/production/combat units are not stolen by the sweeper.
- Probe check 11 passes: lane mapping for every option family, lease ownership, expiry release, and control sweeper conflict detection.
- All active/observer runs: 0 failed orders, 0 errors.

Next step: none; same lease record is the single ownership source.

## Block 4 — local-order calibration and ONNX runtime dependency

Actual data inspected (run 5 active journals, final jar):
- 189 decisions; 11 chosen attack/engage local-order decisions.
- Attack-like option local-order status: L2 39 `ok` / 150 `insufficient_odds`; L1 39 `ok` / 150 `insufficient_odds`.
- Attack-like option power ratios (n=378 due to L2+L1 mirrored options): min 0.0, median 0.2593, max 9.1.
- Chosen attack power ratios: min 0.875, max 9.1; all chosen attacks are above the configured `attackPowerRatio=0.75`.
- `attackPowerRatio` is already configurable from `CommanderConfig` and is consumed by `LocalOrderOdds.selectBest(...)` and `HardFeasibilityGate`. No threshold change was made because the benchmark journals contain no per-order counterfactual outcome labels to calibrate a different value; changing 0.75 would be a guess, which the task forbids.

ONNX dependency finding:
- The ONNX model path is still active: `CommanderConfig.archUseOnnx` defaults to `true`, and `arch/FocusModel.java`, `engine/Layer1Controller.java`, and `engine/Layer2Controller.java` use it. The dependency was therefore **not** removed, per the instruction to leave it if the model path is still used.
- MobileBERT NLI/model files are already removed from the runtime path (`OnnxNliClassifier.java`, `ModelLoader.java`, `WordPieceTokenizer.java` are deleted; regression check 13 confirms focus ONNX architecture authority without MobileBERT/NLI fields).

Blockers:
- LocalOrderOdds calibration cannot be fit from current logs without labeled per-order counterfactual outcomes; kept 0.75 and documented the observed distribution.
- ONNX runtime removal is blocked by the active focus-model path.
- No RWX API bypass was used.

Next step: if you want further calibration, collect attack outcomes at finer granularity or decide a risk threshold from a labeled run; otherwise keep 0.75.

## Phase 3.6 — regression investigation, ablation and fix (2026-12-29)

**Final classification: no regression proven.** The later 50-seed paired sample is recorded at the end of this section. Phase 4 was not started.

Baseline reproduced before changes:
- `PHASE35_BLOCKA_CONFIRM_RESULTS.json` / `PHASE35_BLOCKA_CONFIRM_REPORT.md`: active 10W/1L/1U (90.9% decided), observe 2W/8L/2U, 24 matches, spectator map only. This did not reproduce the earlier 9W/3L run exactly; run-to-run variance was already visible.
- Temporary feature flags were added in `rwcommander/engine/FeatureFlags.java` (10 flags, default `true`), and journals/config summaries expose the flag set. The Phase 3.5 jar had no per-feature runtime toggles.
- The first flag-enabled build was made from source as `8fea54ee9da93fb7502cb89eab9c2cac9029aa218b40f5912bc136752dcd0e68`; 121/121 regression (including 66/66 Phase 3.5 probe) passed. Earlier ablation attempts that used the d21a jar (which lacked `FeatureFlags.class`) were discarded as invalid ablations; that jar's 11 repeated runs are retained only as default-jar variance evidence (85W/44L/3U = 65.9% decided).

Controlled one-feature-at-a-time ablations (12 active matches each; spectator map only; seeds 20261228-20261233; teams 1 and 2; 36,000 tick cap; 0 failed orders / 0 errors in every run):

| Variant | W-L-U | Decided win rate | Avg ticks | L1_HOLD % | L2 hold % |
|---|---:|---:|---:|---:|---:|
| default (all on), run 1 | 11-1-0 | 91.7% | 7,805.0 | 10.05 | 2.01 |
| no hard feasibility gate | 9-3-0 | 75.0% | 7,678.3 | 25.76 | 2.02 |
| no response curves | 10-2-0 | 83.3% | 6,317.5 | 5.62 | 1.25 |
| no multiplicative scoring | 10-2-0 | 83.3% | 5,495.0 | 11.51 | 1.44 |
| no momentum modifier | 8-3-1 | 72.7% | 9,338.3 | 18.60 | 9.92 |
| no replace-fixed-switch-gap | 11-1-0 | 91.7% | 6,481.7 | 8.43 | 0.00 |
| no belief/visibility | 10-2-0 | 83.3% | 7,880.0 | 12.25 | 8.82 |
| no deterministic fallback | 10-1-1 | 90.9% | 8,423.3 | 24.54 | 14.35 |
| no production roles | 8-2-2 | 80.0% | 11,035.8 | 21.69 | 6.78 |
| no ownership lanes | 9-3-0 | 75.0% | 9,771.7 | 33.46 | 3.15 |
| no deterministic tie-break | 7-4-1 | 63.6% | 8,975.8 | 23.43 | 4.60 |

Replication and controls:
- Default (all Phase 3.5 features on), 4 runs total: **35W/10L/3U = 77.8% decided** (48 active matches); average ticks 8,877.5; L1_HOLD 167/920 = 18.15%; L2 hold 16/920 = 1.74%.\n- No replace-fixed-switch-gap, 4 runs total: **38W/8L/2U = 82.6% decided** (48 active matches); average ticks 9,468.5; L1_HOLD 174/973 = 17.88%; L2 hold 25/973 = 2.57%.
- All-features-off Phase 3 behavior control, 2 runs: **18W/5L/1U = 78.3% decided** (24 active matches); average ticks 8,993.8; L1_HOLD 130/461 = 28.20%; L2 hold 19/461 = 4.12%. It produced 10W/1L/1U once and 8W/4L once, so the old 91.7% baseline was **not** consistently reproducible.
- Orientation split was present and had both wins and losses: default 4 runs T1 20W/4L, T2 15W/6L/3U; no-replace 4 runs T1 17W/6L/1U, T2 21W/2L/1U; all-off 2 runs T1 7W/4L/1U, T2 11W/1L. Single-run orientation differences are small-sample noise.

Evidence that features fired (closing the "silent no-op" risk):
- Response curves: default had `smoothstep` evaluations in factor breakdowns (e.g. 46 in run 1); `no-response-curves` had 0 and used linear only.
- Multiplicative combine: default journal `compFactor=0.5000 compensation=0.0250`; `no-multiplicative-scoring` had `compFactor=0.0000 compensation=0.0000`.
- Momentum: default had `momentum=1.250x`; `no-momentum` had no momentum multiplier/bonus. In default run 1, 146 L2 selections had multiplier 1.25 and 118 had positive momentum bonus; L1 had 138 positive momentum bonuses.
- Hard feasibility gate: default run 1 recorded 402 hard-infeasible options (262 low local power ratio, 140 no observed target) and 131/70 corresponding L1 vetoes; `no-hard-feasibility` had 0 hard infeasibility and no hard-gate vetoes.
- Belief/visibility: default run 1 had 2,089 `scoutTrigger=true` log lines; `no-belief-visibility` had 0 true and 4,477 false.
- Production roles: default run 1 generated 375 role-tagged production options; `no-production-roles` run 1 generated 582. The flag disables the BUILDER/ANTI_AIR/COMBAT priority bonuses in `OptionGenerator`, not the role labels; the probe covers the role choice. Ownership lanes: default run 1 had 1,305 idle-sweeper lease skips; the probe covers lane ownership and conflict blocking.
- Deterministic fallback never triggered in the 24-match samples (0 failed orders), but probe check 10 covers deterministic fallback candidates. Deterministic tie-break only affects exact ties and passed its probe.

Diagnosis:
- No single Phase 3.5 feature caused the reported 91.7% -> 75.0% drop. Every one-feature-off variant was within small-sample noise of default; the all-features-off control was 78.3%, statistically similar to default 77.8%. The dominant cause of the apparent regression was uncontrolled engine-seed variance with only 12 active matches per run (95% Wilson intervals overlap heavily; e.g. 35/45 = 77.8% CI ~63.8-87.5% vs 11/12 = 91.7% CI ~64.6-98.5%).
- L1_HOLD did not rise because of a specific Phase 3.5 gate: default 4-run L1_HOLD was 18.15%, no-replace was 17.88%, and the all-features-off Phase 3 control was 28.20% (dominated by `no_combat_units`, `only_hold_legal`, `local_odds_insufficient`). In default run 1, L1_HOLD was 10.05% (20/199; L2 hold was 4/199) and the combined HoldReason counts were 18 `no_combat_units`, 3 `only_hold_legal`, 2 `collapsed_economy`, 1 `local_odds_insufficient`; higher-L1 runs were mostly `no_combat_units` / `only_hold_legal` after army loss, not a new veto.
- Game length rose mainly with undecided 36,000-tick games and run variance (default average 8,877.5 ticks, no-replace 9,468.5, all-off 8,993.8); no single feature explains the earlier 5,708 -> 8,072 jump.
- The only Phase 3.5 default that removed a Phase 3 stability mechanism was `ScoringConfig.DEFAULT_SWITCH_MARGIN = 0.0` with `replaceFixedSwitchGap = true`, replacing Phase 3's fixed 0.20 hysteresis margin. Keeping 0.20 gave the best combined descriptive result (82.6% over 48 active matches vs 77.8% default), but the difference is not statistically conclusive.

Smallest safe fix applied:
- Kept all Phase 3.5 scoring/feasibility/belief/role/lane features and the `FeatureFlags` toggles.
- Added `rw-commander-mod/assets/rwcommander-scoring.properties` (copied to jar root by `rw-commander-mod/build.sh`) with `switch.replaceFixedGap=false` and `switch.margin=0.20`. At runtime `ScoringConfig.get()` loads this resource and passes Phase 3's configured `archSwitchMargin=0.20` to `HysteresisLock`. The library defaults and Phase 3.5 probe expectations were not rewritten; an explicit scoring override can still opt back into the Phase 3.5 margin behavior.
- `rw-commander-mod/build.sh` line endings were normalized from CRLF to LF to clear the shell linter warning on the edited line.

Final verification:
- Final jar: `dist/rw-commander.jar`, SHA-256 `233884aeeca5c06f0eb8f45b89afa0d09f8b48aa2ef85fa787e9fac54cd4c5f4`.
- Build: rc=0.
- Phase 3.5 probe: 66/66 passed (inside the regression run).
- Full regression: **121/121 passed**, `ALL CHECKS PASSED` (`dev-tests/_ablation_tmp/regression-final.txt`).
- Confirmed in fresh regression journals that non-architecture decisions now record `switchMargin=0.20` (architecture-overridden selections still record 0.0 because they bypass the hysteresis lock).
- Final official benchmark runs (24 matches each = 12 active + 12 observer, spectator map only, same 6 seeds, both target teams):
  - Run 1 (`PHASE36_RUN1_RESULTS.json` / `PHASE36_RUN1_BENCHMARK_REPORT.md`): active **9W/1L/2U** (90.0% decided; T1 5-1-0, T2 4-0-2), observe 3W/6L/3U; active L1_HOLD 6.03%, L2 hold 0.57%, avg 13,421.7 ticks; 0 failed orders / 0 errors.
  - Run 2 (`PHASE36_RUN2_RESULTS.json` / `PHASE36_RUN2_BENCHMARK_REPORT.md`): active **6W/5L/1U** (54.5% decided; T1 4-2-0, T2 2-3-1), observe 2W/4L/6U; active L1_HOLD 17.89%, L2 hold 1.38%, avg 8,259.2 ticks; 0 failed orders / 0 errors.
  - Two official runs combined active: **15W/6L/3U = 71.4% decided**; this does **not** meet the requested recovery gate of 10W/2L per run or >=20W/4L combined. Including the four prior no-replace ablation runs (same runtime behavior), the config is 53W/14L/5U = 79.1% decided over 67 active matches. The 91.7% Phase 3 result was not reproducibly restored.

### Larger paired-seed follow-up (50 seeds, jar frozen)

Jar was frozen and re-hashed before/after all batches: `233884aeeca5c06f0eb8f45b89afa0d09f8b48aa2ef85fa787e9fac54cd4c5f4`. Seeds `20270001`-`20270050`, spectator map only, target teams 1 and 2, 2 arms: **200 matches = 100 active + 100 observer**, 0 failed orders / 0 errors. Batch results:

- `PHASE36_LARGE_BATCH1_RESULTS.json` (seeds 20270001-20270017): active 25W/8L/1U, observer 7W/19L/8U.
- `PHASE36_LARGE_BATCH2_RESULTS.json` (seeds 20270018-20270034): active 25W/7L/2U, observer 10W/14L/10U.
- `PHASE36_LARGE_BATCH3_RESULTS.json` (seeds 20270035-20270050): active 25W/4L/3U, observer 7W/11L/14U.

Combined 50-seed sample:

- Active: **75W/19L/6U = 79.79% decided** (75/94; 95% Wilson CI 70.57-86.66%); win share with UNKNOWN not a win 75.00% (75/100; 95% CI 65.70-82.45%); L1_HOLD 433/1,978 = 21.89%; L2 hold 182/1,978 = 9.20%; avg ticks 9,093.8; 0 failed orders / 0 errors.
- Observer: **24W/44L/32U = 35.29% decided** (24/68; 95% Wilson CI 25.00-47.16%); win share 24.00% (95% CI 16.69-33.23%); L1_HOLD 864/4,067 = 21.24%; L2 hold 292/4,067 = 7.18%; avg ticks 18,160.9; 0 failed orders / 0 errors.
- Active vs observer decided win rate: Fisher exact p = 1.42e-8. Active vs observer win share: p = 4.80e-13.
- Active orientation split: targetTeam 1 39W/10L/1U = 79.59% (95% CI 66.36-88.52%); targetTeam 2 36W/9L/5U = 80.00% (95% CI 66.18-89.10%).
- Phase 3 baseline 11W/1L (91.7%) vs large-sample active 75W/19L (79.79%): Fisher exact p = 0.456. The 91.7% result is compatible with the ~80% large-sample rate and is treated as non-reproducible small-sample variance.
- Combining the two earlier official runs (15W/6L/3U) with this large sample for the frozen final jar: active 90W/25L/9U = 78.26% decided over 124 active matches (95% CI 69.88-84.82%), 0 failed orders / 0 errors.

### Observer-arm validity check (no-classifier control)

Verdict: **valid no-classifier / no-orders control; no structural disadvantage found in code or execution.** The ~80% active baseline is recorded as the new Phase 3.6 baseline.

- Code path: `CommanderMod.java:197` disables order persistence for `observeOnly`; `CommanderMod.java:630` returns from `runIdleControl` before planning/issuing; `CommanderMod.java:778-779` (L1) and `849-850` (L2) record `observeOnly: command not submitted` and never call the executor. Both arms call the same `configurePlayer(... enabled=true, mode=GAME_AI, agentId=...)` at `CommanderMod.java:293-304`; `ApiImpl.kt:820` keeps `team.isTeamControlledByAI=true`. `visibilityRadius=0f` is only consumed by the mod's own observation path (`ApiImpl.kt:1026-1033`).
- Large-sample observer journals: 4,067 decisions = 3,775 `observeOnly: command not submitted` (ATTACK_MOVE 1,710; BUILD 556; CUSTOM_ACTION 1,360; MOVE 149) + 292 hold; 0 accepted orders. Active: 1,978 decisions = 1,796 accepted + 182 hold; 0 failed/errors.
- Observer built-in AI still operated: 41 observer matches reached tick 18,000 with mean 20.2 own units, 11.5 combat-ish units, 4,508.9 credits. Observer undecided share 32/100 = 32.0% vs vanilla 28/80 = 35.0% (Fisher p=0.751).
- No-mod vanilla control (`dev-tests/_ablation_tmp/vanilla_control.py`, 80 matches, raw `dev-tests/vanilla-control-runs/combined_results.json`): Team B 23 wins, Team C 29 wins, 28 undecided; 52/104 = 50.0% team-decided outcomes (B 44.2%, C 55.8%; B vs C p=0.327).
- Observer absolute win rate 24/68 = 35.3% vs vanilla 50.0%: Fisher p=0.0617 (not significant). By target team: observer B 11/38 (28.9%) vs vanilla B 23/52 (44.2%), p=0.187; observer C 13/30 (43.3%) vs vanilla C 29/52 (55.8%), p=0.360. The observer point estimate is 15 pp below vanilla, but the difference is not statistically significant; the observer remains a valid within-benchmark no-orders control because both arms share the same mod configuration and built-in AI. Treat the 44.5 pp active-observer gap as descriptive, not a precision-corrected classifier effect size.

### Follow-up: setup-asymmetry audit and extra observer/vanilla matches

No setup asymmetry found:

- Original 100 paired matches: all `startingTeams=['B','C']`; targetTeam 1/2 = 50/50 in each arm; `aiPlayerName='AI - Impossible'` for all 100; `modControlTeams` only `[1]` or `[2]` matching targetTeam (opponent never configured by the mod).
- Observer vs vanilla `preferences.toml`: only `lastModCount` differs (`"3"` vs `"2"`); `aiDifficulty="3"` and all gameplay settings identical. Same map path `maps/skirmish/[p3]King of the Middle_spectator_1v1 (2AI).tmx`.
- Seed pairing (same mod RNG seed labels, 100 pairs): both win 21, active-only win 31, observer-only win 3, both lose 9, active win/observer undecided 23, active lose/observer undecided 7, observer win/active undecided 0, observer lose/active undecided 4, both undecided 2. Decided discordant pairs: 31 vs 3, exact McNemar p=7.66e-7 (T1 20 vs 1, p=2.10e-5; T2 11 vs 2, p=0.0225). Engine global seed is uncontrolled and differs per launch; only mod RNG seed labels are paired.
- Map side: vanilla 160 matches shows C 58 vs B 42 (Fisher p=0.0336). Observer also favors C: C 32/56=57.1% vs B 21/67=31.3% (p=0.0059). Observer's sample had more decided Team B matches (67 vs 56), partly explaining the lower overall rate.

Extra matches (frozen jar, same map/setup):

- Observer extra 80 (`dev-tests/observer-extra-runs/results.json`, seeds 20290001-20290080, 40 per target team): 29W/26L/25U = 52.73% decided (29/55); 0 accepted orders, 0 failed orders.
- Observer combined 180 (100 original + 80 extra): 53W/70L/57U = 43.09% decided (53/123; binomial vs 50% p=0.1488); undecided 57/180=31.7%.
- Vanilla extra 80 (seeds 20280101-20280180): combined 160 matches = B 42 wins, C 58 wins, 60 undecided; team-decided 100/200=50.0%; undecided 60/160=37.5%. Observer vs vanilla undecided Fisher p=0.816.
- Observer combined vs vanilla combined: 43.09% vs 50.0%, Fisher p=0.2519 (not significant). Side-stratified: observer B 21/67=31.3% vs vanilla B 42/100=42.0% (p=0.1937); observer C 32/56=57.1% vs vanilla C 58/100=58.0% (p=1.0).
- Conclusion: no setup asymmetry explains the initial 35.29% vs 50.0% gap; it was sampling noise (initial Fisher p=0.0617; combined p=0.2519; observer C matches vanilla C almost exactly). Observer remains a valid no-order control; Phase 3.6 active baseline stays 75/94=79.79% decided (95% CI 70.57-86.66%). Jar unchanged: `233884aeeca5c06f0eb8f45b89afa0d09f8b48aa2ef85fa787e9fac54cd4c5f4`.

Next step: do **not** start Phase 4 without an explicit user decision. There is no regression proven, and the expected active win rate should be treated as ~80% (95% CI 70.6-86.7%), not 91.7%. Do not chase individual feature toggles; the one-feature ablations showed no consistent culprit and the all-off Phase 3 control was also ~78%.

## Phase 3.6 Block 3 — economy quality and reserve policy (2026-12-29)

What changed:
- Added `rwcommander/engine/EconomyQuality.java` with a fog-legal `Assessment` (quality, level, balance, reserve currency, reference cost, construction/defense/effective reserve, spendable, income/burn, min quality, base-under-attack), a stateful `Tracker`, and reserve/cost helpers. It reads only the current observation snapshot: current balances, observed live production, and the known cost of the cheapest currently legal build/produce action; it never reads unseen enemies or hidden map data.
- Defaults in `rw-commander-mod/assets/rwcommander-scoring.properties` and `ScoringConfig`: `economy.baseReserveFactor=0.5`, `economy.buildReserveFactor=1.0`, `economy.defendDrawFactor=1.5`, `economy.healthyFactor=1.0`, `economy.minQuality=0.20`, `economy.defaultReferenceCost=500`, `economy.minScoringFactor=0.35`. Construction reserve = `(base+build) * reference` = 750 at the default 500 reference; when the base is under attack or the option is a defense option, the defense exception draws `defendDrawFactor * reference` and leaves 0 reserve at defaults. Quality = `clamp01((balance - effectiveReserve) / (reference * healthyFactor))`.
- `OptionGenerator` evaluates the economy once per decision, stamps every expand/produce option with its quality level/category/reserve map, and defers expansion/production when `quality < 0.20` unless it is a defense option. `DecisionOption` carries `economyQuality`, `economyLevel`, `economyReserveCategory`, `reserveCost`, `economyDeferred`, and `economyDeferReason`.
- `Validators` and `ActionExecutor` re-check the reserve map against a fresh snapshot before accepting or executing an order; a shortfall vetoes with `reserved by economy policy (...)`.
- `UtilityAI` folds economy quality into expand/produce factor scores with the configured `economy.minScoringFactor` floor (`max(0.35, quality)`); `DecisionEngine`, `CommanderMod`, `MatchStats`, `DecisionJournal`, and `PerformanceReport` record and aggregate the assessment, levels, deferral counts, and last reason.
- Journal/report expose: policy line, assessment count, mean/min/max quality, healthy/low/critical decision counts, deferred expansion/production counts, last quality/level/reserve/spendable/income/burn, and last defer reason.
- Kept library defaults in `ScoringConfig` unchanged (`replaceFixedSwitchGap=true`, `switchMargin=0.0`); the shipped resource remains the source of the runtime 0.20 fixed switch gap. Kept `LocalOrderOdds` at 0.75 and the ONNX focus model path. No RWX changes, no `api.commands` bypass, no playtest-jar deployment, no test expectations disabled.

Verification:
- Build: rc=0 (`dev-tests/build-phase36-final.out`).
- Phase 3.5 probe: **66/66 passed** (`dev-tests/probe-phase35-after-economy.out`).
- Phase 3.6 probe: **27/27 passed** (`dev-tests/probe-phase36.out`), covering reserve arithmetic, healthy/low/critical levels, category/defense reserves, affordability with reserve, quality scaling and deferral, config overrides, journal/report fields, and the shipped policy asset.
- Full regression: **123/123 passed**, `ALL CHECKS PASSED` (`dev-tests/regression-phase36-final.out`).
- Official 24-match benchmark (12 active + 12 observer, spectator map only, seeds 20290101-20290106, both target teams): `PHASE36_ECONOMY_BENCHMARK_REPORT.md` / `PHASE36_ECONOMY_RESULTS.json`.
  - Active: **8W/3L/1U** = 72.7% decided (8/11; 66.7% win share); orientation T1 4W/2L, T2 4W/1L/1U; L1_HOLD 31/228 = 13.60%; L2 hold 8/228 = 3.51%; average 8,790.0 ticks; 0 failed orders / 0 errors.
  - Observer: **2W/7L/3U**; L1_HOLD 87/471 = 18.47%; L2 hold 29/471 = 6.16%; 0 failed orders / 0 errors.
  - Two-feature firing evidence across the 12 active runs: 228 assessments = 166 healthy / 8 low / 54 critical; 70 deferred expansions and 69 deferred production decisions. Observer: 471 assessments = 383 healthy / 29 low / 59 critical; 104 deferred expansions and 106 deferred production decisions.
  - Active 8/11 vs the frozen prior 75/94 baseline: Fisher exact p = 0.695 (descriptive; engine global seed is uncontrolled). The sample is small; no regression is proven, but it is not a precision measurement of the new economy gate's effect.
- Final jar: `dist/rw-commander.jar`, size 45,427,268 bytes, SHA-256 `98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8`.

Next step: keep the economy gate enabled; if a bigger effect estimate is wanted, run the same 50-seed paired batch on this jar. Do not start Phase 4 without an explicit user decision.

## Phase 3.6 economy gate — 50-seed large-sample confirmation (2026-12-29)

Ran the same 50-seed paired benchmark (`20270001`-`20270050`, both target teams, active + observer, spectator map only, 36,000-tick cap) on the frozen economy-gate jar. Full report: `PHASE36_ECONOMY_LARGE_BENCHMARK_REPORT.md`; machine-readable analysis: `PHASE36_ECONOMY_LARGE_ANALYSIS.json`.

- Frozen jar: `dist/rw-commander.jar`, SHA-256 `98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8`; all 200 run copies verified identical.
- Active (100 matches): **73W/26L/1U** = **73.74% decided** (73/99; 95% Wilson CI 64.30-81.40%); win share 73.00% (95% CI 63.57-80.73%); T1 37W/13L, T2 36W/13L/1U; L1_HOLD 24.49%; L2 hold 8.38%; avg 9,404.4 ticks; 0 failed orders / 0 errors.
- Observer (100 matches, no orders): **28W/30L/42U** = **48.28% decided** (28/58; 95% CI 35.93-60.84%); win share 28.00%; L1_HOLD 22.56%; L2 hold 4.00%; avg 21,665.6 ticks; 0 failed orders / 0 errors.
- Baseline comparison: previous 50-seed active baseline was 75W/19L/6U = 79.79% decided (75/94; 95% CI 70.57-86.66%) on pre-economy jar `233884ae...`; 79.79% lies inside the new CI, Fisher p = 0.395 (not significant). Observer previous baseline 24/68 = 35.29%, Fisher p = 0.151.
- **New baseline recorded (frozen jar `98fc934a...`): active 73/99 = 73.74% decided (95% CI 64.30-81.40%), win share 73.00%; observer 28/58 = 48.28% decided (95% CI 35.93-60.84%).**
- Deferred actions: 24-match run had 70 deferred expansions + 69 deferred productions; 0 of either were followed by a later accepted same-family order. New 50-seed run had 243 deferred expansions + 184 deferred productions; 23/243 expansions (9.5%) and 18/184 productions (9.8%) were followed by a later accepted same-family order (41/427 = 9.6% overall). Exact deferred action identity is not logged; same-family later acceptance is the available proxy.
- Association with losses (active decided, n=99): any deferral 15/73 wins vs 15/26 losses (Fisher p = 0.00091); mean deferrals 1.86 vs 10.62 (Mann-Whitney p = 0.00119); mean quality 0.971 vs 0.884 (p = 0.00042). Losses were much longer (13,370.8 vs 7,627.4 ticks, p = 8.2e-6) and had more decisions (29.0 vs 16.1, p = 3.3e-6). After adjusting for log(decisions), deferral rate (OR 0.48, p = 0.43), any deferral (OR 0.44, p = 0.24) and mean quality (OR 117.8, p = 0.071) were not statistically significant. Observer arm showed no association (p = 0.669 deferrals; p = 0.938 quality). Interpret as under-pressure/duration confounding, not proof of causation.
- Reporting defect noted (jar left frozen): `economyDeferReason` text always formats `quality X < min Y` even when the actual blocker was reserve affordability at quality >= min.
- Phase 4 was not started; RWX, ONNX paths, and playtest jar were not modified.

Next step: do not start Phase 4 without an explicit user decision. If the misleading defer-reason string is to be fixed, rebuild and re-run probes/regression and update the jar hash/baseline.

### Addendum draft (frozen jar unchanged)

- Added `PHASE36_ECONOMY_THROUGHPUT.json` / `.txt` from `dev-tests/analyze_economy_throughput.py` and appended an addendum to `PHASE36_ECONOMY_LARGE_BENCHMARK_REPORT.md`.
- Measured active throughput: 230 accepted expand orders (159,350 credits) + 312 accepted produce orders (169,100 credits) = 542 orders / 328,450 credits = 5.42 orders and 3,284.5 credits per match.
- Deferral tempo: 427 deferred events; 95 deferral episodes (56 expand, 39 produce), 30 recovered, 65 lost (41 expand, 24 produce). 386/427 = 90.4% of deferred events never followed by same-family accepted order. Lost-episode proxy = 41,414 credits (median-cost variant 40,700); event-level upper-bound proxy = 268,082 credits. Deferral decisions ended in hold 124/243 (51.0%).
- Binding constraint: 267 quality-blocked events all had spendable <= 61.85; 160 reserve-blocked events (quality >= 0.20) had median spendable 145.30; across all 427 deferred events median balance 211.65, median quality 0.128, median spendable 44.80, and 120/427 under base attack (defense reserve already 0). Lowering minQuality alone unlocks 0 in simulation.
- Simulated threshold headroom (using observed referenceCost/baseUnderAttack/balance and assumed candidate costs): at typical accepted costs 700 expand / 500 produce, `buildReserveFactor 0.25` newly unlocks 3 events, `buildReserveFactor 0.0` newly unlocks 5 (3 expand, 2 produce), `minQuality 0.10/0.0` unlocks 0; at 700/700 the counts are 2 and 3; at 350/250 they are 54 and 98. Threshold tuning is therefore a low-yield test; the 51.0% hold-after-deferral and 90.4% never-executed rates are mostly a symptom of low available credits/income.
- Proposed next single-knob paired test (not yet run): `economy.buildReserveFactor 1.0 -> 0.0` (keeps baseReserveFactor 0.5), 50 seeds x both teams = 100 active matches per arm, mechanism + win rate + guardrails; fix defer-reason string only in the next jar.
