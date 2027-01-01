# Upgrade Verification Report — 0.1.0 vs Post-0.1.0 Upgrade Line

**Date:** 2026-12-31  
**Status:** Evidence-based verification report (not a new preregistration)  
**Project root:** `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier`

## Question and verdict

**Question:** Verify the upgrades done after 0.1.0. Did they improve the mod, or did the mod become worse? What upgrades should be done?

**Verdict: the post-0.1.0 upgrade line is materially worse than 0.1.0 on the same benchmark.**

- **0.1.0** (historical jar): **88W / 10L / 2U = 89.80% decided** (95% Wilson CI 82.23-94.36%), win share **88.00%** (80.19-93.00%).
- **Current Phase 3.6 jar** (`dist/rw-commander.jar`, `98fc934a...`): **73W / 26L / 1U = 73.74% decided** (64.30-81.40%), win share **73.00%** (63.57-80.73%).
- Difference: **-16.06 percentage points** decided win rate, Fisher exact two-sided **p = 0.0052**; win share **-15.00 pp**, **p = 0.0118**.
- The Phase 3.5 artifact is also significantly worse than 0.1.0: **68.69% decided**, **-21.11 pp**, **p = 0.000365**.
- A Phase 3-neutral approximation (current jar, all 10 Phase 3.5 flags disabled, economy gate neutralized) is still **71.43% decided**, **-18.37 pp** vs 0.1.0, **p = 0.00186**.
- Differences among the three post-0.1.0 variants (Phase 3.5, Phase 3-neutral, current Phase 3.6) are **not statistically significant** (p = 0.53-0.76). The evidence does not identify one single culprit feature; it shows the **entire post-0.1.0 chain** is below 0.1.0.

**Recommendation:** do not adopt the Phase 3/3.5/3.6 behavioral bundle as the default. Restore 0.1.0 behavior as the production/playtest baseline. Keep only diagnostic/observability work if it is proven to leave decisions unchanged. Do **not** start Phase 4. Any future behavioral upgrade must be tested one knob at a time against 0.1.0 on this same 100-match protocol.

The playtest jar is currently **already 0.1.0**:
`C:\Users\Leandro Soneja\Desktop\RW_Commander_Playtest\mods\units\rw-commander.jar`, SHA-256 `d1e74d752e830e86a02b7ff5d0429dac9c22165c15aa1a6337dc7c60798e4920` (same bytes as `dist/rw-commander-0.1.0.jar`). So nothing needs to be changed in the playtest folder to play the better version; the degraded jar is the experimental `dist/rw-commander.jar`.

## Definitions

- **Decided win rate:** wins / (wins + losses). Undecided/timeout matches are excluded.
- **Win share:** wins / all 100 matches (an undecided match is not a win).
- **95% CI:** Wilson score interval for each arm.
- **p-values:** two-sided Fisher exact test, computed independently from the saved per-match JSONs by `dev-tests/analyze_upgrade_verification.py`. Matches are treated as independent; the engine global seed is uncontrolled, only the mod RNG seed label is paired.
- **Active match:** `observeOnly=false`, so the mod actually submits orders.

## Artifacts and jar identity

| Arm | Jar | Size (bytes) | SHA-256 |
|---|---|---:|---|
| 0.1.0 | `dist/rw-commander-0.1.0.jar` (same bytes as playtest jar) | 45,362,563 | `d1e74d752e830e86a02b7ff5d0429dac9c22165c15aa1a6337dc7c60798e4920` |
| Phase 3.5 | `dev-tests/_ablation_tmp/rw-commander-phase35-d21a.jar` | 45,412,658 | `d21a4744cc0d62ee9917d939d445d352b6fab8fe1496384b98df393b6430b287` |
| Phase 3.6 current | `dist/rw-commander.jar` | 45,427,268 | `98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8` |
| Phase 3.7 income-first (rejected) | `dist/rw-commander-income-first.jar` | 45,429,559 | `89f2a73ad22bebc209fbd3eb836e80211526c2ed461491304020e1005e852273` |

Note: all jars still declare `version = "0.1.0"` in `mod.toml`; the version string does not distinguish these builds. Use the SHA-256 above.

## Benchmark protocol

- 50 seeds: `20270001`-`20270050`, both target teams (`targetTeam=1` and `targetTeam=2`) = **100 active matches per arm**.
- Map: `[p3]King of the Middle_spectator_1v1 (2AI).tmx`.
- 36,000-tick cap, decision interval 480 ticks, Impossible difficulty preferences.
- Headless runner: `RWX-windows-x64-1.2.1.jar`, `io.github.rwx.DesktopMain --headless`.
- All four arms had **0 failed orders / 0 errors** on all 100 runs.
- Current Phase 3.6 arm results are the active rows from `PHASE36_ECONOMY_LARGE_BATCH{1,2,3}_RESULTS.json` (the same 100-match baseline recorded as 73.74% in `PHASE36_ECONOMY_LARGE_BENCHMARK_REPORT.md`).

## Results by arm

| Arm | W / L / U | Decided win rate (95% CI) | Win share (95% CI) | Team 1 | Team 2 | Failed / errors |
|---|---:|---:|---:|---:|---:|---:|
| **0.1.0** | **88 / 10 / 2** | **89.80%** (82.23-94.36%) | **88.00%** (80.19-93.00%) | 45W/3L/2U | 43W/7L/0U | 0 / 0 |
| Phase 3.5 (`d21a...`) | 68 / 31 / 1 | 68.69% (59.00-76.98%) | 68.00% (58.34-76.33%) | 29W/21L/0U | 39W/10L/1U | 0 / 0 |
| Phase 3-neutral (`98fc...`, flags off, economy neutralized) | 70 / 28 / 2 | 71.43% (61.81-79.43%) | 70.00% (60.42-78.11%) | 34W/16L/0U | 36W/12L/2U | 0 / 0 |
| Phase 3.6 current (`98fc...`, shipped defaults) | 73 / 26 / 1 | 73.74% (64.30-81.40%) | 73.00% (63.57-80.73%) | 37W/13L/0U | 36W/13L/1U | 0 / 0 |

## Pairwise comparisons

| Comparison | Decided delta | Fisher p (decided) | Win-share delta | Fisher p (win share) |
|---|---:|---:|---:|---:|
| 0.1.0 vs Phase 3.5 | -21.11 pp | **0.000365** | -20.00 pp | **0.00103** |
| 0.1.0 vs Phase 3-neutral | -18.37 pp | **0.00186** | -18.00 pp | **0.00287** |
| 0.1.0 vs current Phase 3.6 | -16.06 pp | **0.00520** | -15.00 pp | **0.0118** |
| Phase 3.5 vs Phase 3-neutral | +2.74 pp | 0.756 | +2.00 pp | 0.879 |
| Phase 3.5 vs current Phase 3.6 | +5.05 pp | 0.530 | +5.00 pp | 0.535 |
| Phase 3-neutral vs current Phase 3.6 | +2.31 pp | 0.751 | +3.00 pp | 0.754 |

Interpretation:

1. **0.1.0 is significantly better than every post-0.1.0 variant tested.**
2. **Turning off all 10 Phase 3.5 FeatureFlags and neutralizing the economy gate did not recover 0.1.0 performance** (71.43% vs 89.80%). The regression is not just the Phase 3.5 scoring/belief/roles switches or the Phase 3.6 economy gate; it also implicates the Phase 3 control/scoring/feature-encoder path or another change carried in the current jar.
3. The post-0.1.0 variants are statistically indistinguishable from each other at this sample size, so there is no evidence that any one of them is the right base.

## Upgrade inventory and verdict

The post-0.1.0 work is not one upgrade; it is a bundle:

| Phase | What was added | Verdict |
|---|---|---|
| 0.1.0 | Two-layer utility commander + two bundled local ONNX focus models (`team_strategy.onnx` 64 inputs / 5 outputs, `individual_tactic.onnx` 69 inputs / 7 outputs), fog-legal observations, decision journal/report, in-game history, fallback handling. No model training. | **Keep. Best measured baseline (89.80% decided).** |
| Phase 3 | Legality-only `Validator` (removed cooldown/dwell/repeat caps), `FeatureEncoder` log-soft-cap saturation fix, `LocalOrderOdds`, `OrderPersistenceTracker`, HOLD-reason classification and HOLD-preference changes, explicit insufficient-contact status. | **Not proven beneficial; package associated with the large drop.** Do not keep as default. |
| Phase 3.5 | `HardFeasibilityGate`, response curves (`ResponseCurve`), multiplicative scoring + compensation (`DecisionScoring`), 1.25x momentum modifier, replace-fixed-switch-gap mode, `BeliefState` vision staleness, deterministic fallback, production roles/queued checks, unit assignment lanes/leases, deterministic tie-break. | **Significantly worse than 0.1.0 as a package (68.69% vs 89.80%).** Disabling all 10 flags also did not recover 0.1.0. Do not adopt. |
| Phase 3.6 | Temporary 10 `FeatureFlags` (all default true), restore fixed 0.20 hysteresis switch gap, `EconomyQuality` reserve/deferral/scoring gate. | **Economy gate not beneficial:** the 50-seed paired `buildReserveFactor 1.0 -> 0.0` test was 73.40% vs 73.74% decided (Fisher p = 1.0). Diagnostics only are potentially useful; behavioral defaults should not be adopted. |
| Phase 3.7 | Income-first emergency override (separate jar `89f2a73a...`). | **Already rejected: negative result** (61.46% vs 73.74% decided). Do not adopt. |

## What upgrades should be done

1. **Rollback / restore 0.1.0 as the production baseline.** This is the only upgrade currently supported by the measurements. The playtest jar is already 0.1.0, so keep it.
2. **Do not chase individual feature toggles on the post-0.1.0 chain.** The all-flags-off approximation was still 18.37 pp below 0.1.0, and the variants were not distinguishable from each other. Tuning a knob inside a broken bundle would not answer the question.
3. **Keep only diagnostics/observability work if it is proven behavior-neutral.** The richer logs/reports are useful for understanding decisions, but they are not a performance upgrade. If ported, verify that decisions are bit-identical or at least outcome-equivalent before shipping.
4. **For any future behavioral upgrade, start from 0.1.0 behavior, change one mechanism per jar, and preregister the hypothesis and success criteria.** Use the same 100-active-match protocol (50 seeds x both teams, spectator map, 36,000 ticks, Impossible) and compare directly against 0.1.0's 88W/10L/2U baseline. Reject if it does not improve or at least match 0.1.0; do not bundle multiple upgrades before measuring.
5. **Do not start Phase 4** and do not retune `EconomyQuality` further; the economy-gate reserve test and the income-first override were both negative.

The 0.1.0 jar already contains the local ONNX decision classifiers, the fog-legal observation path, and the fallback behavior. Restoring 0.1.0 does **not** remove the local decision-classifier capability and does **not** require model training.

## Limitations and evidence quality

- **Exact Phase 3 artifact is unavailable.** The Phase 3 tuning jar (`b13532e...`) was overwritten before Phase 3.5. The "Phase 3-neutral" arm is an approximation using the current Phase 3.6 jar with all 10 Phase 3.5 FeatureFlags disabled and the economy gate neutralized (`rwcommander-scoring.phase3neutral.properties`); it is not a byte-for-byte Phase 3 build.
- **0.1.0 source tree is not in git.** The preserved jar is the authoritative 0.1.0 artifact; there is no exact 0.1.0 source revision to rebuild from. Any future 0.1.0-based source work must be verified against the preserved jar's behavior.
- **Engine global seed is uncontrolled.** Only the mod RNG seed label is paired. Fisher exact tests treat matches as independent and should be read as descriptive evidence, not a randomized controlled trial.
- **One map only.** All results use `[p3]King of the Middle_spectator_1v1 (2AI).tmx`; behavior on other maps and in interactive play may differ.
- **Outcome metrics only across 0.1.0.** 0.1.0 lacks `ScoringConfig`, `EconomyQuality`, `DecisionScoring`, and `FeatureFlags`, so Phase 3.5/3.6/3.7 probes and economy metrics cannot be computed for 0.1.0. Comparisons use outcomes, decisions, duration, failed orders, and errors, which are available for all arms.
- **Not isolated:** the evidence establishes that the post-0.1.0 bundle is worse; it does not isolate which individual Phase 3 change caused the drop.

## Reproduce

```bash
cd "$HOME/Desktop/RW_Commander_DecisionClassifier"
python dev-tests/analyze_upgrade_verification.py
```

This reads the saved result JSONs and writes `UPGRADE_VERIFICATION_ANALYSIS.json`:

- `PHASE36_0_1_0_BASELINE_RESULTS.json`
- `PHASE35_HISTORICAL_RESULTS.json`
- `PHASE3_NEUTRAL_RESULTS.json`
- `PHASE36_ECONOMY_LARGE_BATCH1_RESULTS.json`
- `PHASE36_ECONOMY_LARGE_BATCH2_RESULTS.json`
- `PHASE36_ECONOMY_LARGE_BATCH3_RESULTS.json`

Benchmark runners for the three directly run arms:

```bash
python dev-tests/run_0_1_0_baseline.py --workers 6
python dev-tests/run_phase35_baseline.py --workers 6
python dev-tests/run_phase3neutral_baseline.py --workers 6
```

Jar hashes were verified before and after the runs; the preserved 0.1.0 copy, the Phase 3.5 artifact, the current jar, and the playtest jar remained unchanged.
