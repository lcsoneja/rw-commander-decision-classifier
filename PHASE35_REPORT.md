# Phase 3.5 Decision Scoring Upgrade — Final Report

Date: 2026-12-29
Repo: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier`

## Verdict

Blocks 0 through 4 that were doable without modifying RWX were implemented and tested.
All functional and stability gates passed, but the final-jar 24-match active win rate is
**75.0% (18W/6L/0U combined across two runs)** versus the Phase 3 baseline **91.7%**
(11W/1L) and Phase 2 baseline **83.3%** (10W/2L). The engine global seed is uncontrolled,
so this is descriptive and not a causal verdict, but Phase 4 should not start without a
decision to accept or retune that win-rate delta.

Two requests were deliberately left blocked instead of guessed or hacked around:
LocalOrderOdds threshold recalibration (no labeled per-order counterfactual outcomes in
the logs; kept the configured 0.75) and ONNX runtime removal (the ONNX focus-model path
is still active).

## Final artifact and gates

- Artifact: `dist/rw-commander.jar`, 45,412,658 bytes
- SHA-256: `d21a4744cc0d62ee9917d939d445d352b6fab8fe1496384b98df393b6430b287`
- Build: `bash rw-commander-mod/build.sh` -> rc=0
- Phase 3.5 probe: **66/66 passed** (`dev-tests/probe-phase35-final.out`)
- Full regression: **121/121 passed**, `ALL CHECKS PASSED` (`dev-tests/regression-phase35-final.out`)
- Benchmark hard gate: **0 failed orders, 0 errors** in all final-jar runs

## Benchmark evidence

Final-jar runs on the spectator map only (`[p3]King of the Middle_spectator_1v1 (2AI).tmx`),
6 seeds per target-team orientation, 24 matches per run:

| Evidence | Active W/L/U | Active win rate | Team 1 active | Team 2 active | Avg ticks | L1_HOLD | L2 hold | Failed/errors |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| Phase 3 baseline (`PHASE3_TUNING_RESULTS.json`) | 11/1/0 | 91.7% | 5/1 | 6/0 | 5,708.3 | 10.34% | 4.83% | 0/0 |
| Run 4 (`PHASE35_RUN4_RESULTS.json`) | 9/3/0 | 75.0% | 4/2 | 5/1 | 8,776.7 | 13.66% | 0.88% | 0/0 |
| Run 5 (`PHASE35_RUN5_RESULTS.json`) | 9/3/0 | 75.0% | 5/1 | 4/2 | 7,368.3 | 11.64% | 5.29% | 0/0 |
| Combined runs 4+5 | 18/6/0 | 75.0% | 9/3 | 9/3 | 8,072.5 | 12.74% | 2.88% | 0/0 |

Observer arm: run 4 = 3W/2L/7U; run 5 = 7W/1L/4U; combined 10W/3L/11U (win share 41.7%).
The final-jar orientation split is balanced (9W/3L for each target team). Every final-jar match
ran only the spectator map; no `[p2]` runs were used as evidence.

## What changed

- **Block 0**: recorded the Phase 3 closure baseline, orientation split, jar hash, and test gates before editing.
- **Block 1 (scoring)**:
  - `engine/HardFeasibilityGate.java`: explicit observable-facts-only feasibility gate.
  - `engine/ResponseCurve.java` + `engine/ScoringConfig.java`: named `[0,1]` response curves, configurable from constants, a properties file, or `commander.properties` `scoring.*` keys.
  - `engine/DecisionScoring.java` + `engine/UtilityAI.java`: multiplicative combine, Dave Mark-style compensation, deterministic tie-breaking.
  - `engine/HysteresisLock.java`: single posture-stability owner; multiplicative `1.25x` momentum is a score modifier only, not a new lock.
  - `DecisionJournal` / `DecisionOption`: factor breakdown, hard-gate fields, momentum multiplier/bonus, switch margin exposed.
- **Block 2 (belief, visibility, fallback, runtime data)**:
  - `arch/BeliefState.java`: per-anchor vision staleness by tick for base, expansion pools, and last-known enemy clusters (400-unit cells, capped at 256 anchors).
  - Local power/odds and role counts use fog-legal visible observations only.
  - `CommanderMod.fallbackCandidates`: deterministic same-tick Top-K fallback excluding tried, vetoed, infeasible, and HOLD options.
  - `OptionGenerator` / `Economy` / `ObservationSnapshot`: production roles, queued-action checks, builder/air/anti-air counts, savings goal, multi-currency balances and costs.
- **Block 3 (roles and ownership)**:
  - `engine/UnitAssignmentTracker.java`: explicit lanes `ECONOMY`, `PRODUCTION`, `COMBAT`, `SCOUT`, `CONTROL`; leases record the lane and the idle sweeper respects live ownership.
- **Block 4 (calibration / dependency)**:
  - Kept `attackPowerRatio=0.75`; run-5 chosen attack ratios were 0.875 to 9.1, and the median attack-candidate ratio was 0.2593.
  - ONNX runtime dependency left in place because `archUseOnnx=true` and `arch/FocusModel.java` is still used by Layer 1/Layer 2.

## Detailed diagnostics

- Active run 5: 2,268 generated options; 380 hard-gate rejections (300 local power ratio below threshold, 80 no observed target).
- Observer run 5: 6,420 generated options; 1,180 hard-gate rejections (694 no observed target, 486 local power ratio).
- Active run 5 submitted lanes: DEFEND 130, PRODUCE 29, SCOUT 7, RETREAT 3, EXPAND 5, ATTACK 5.
- Active runs 4+5 idle sweeper: 193 fires / 3,128 lease skips (94.2% skip share), showing leased units are not stolen.
- Savings-goal decisions in run 5: 0 (default goal is 0); behavior is covered by the probe.
- Full block-by-block worklog: `PHASE_WORKLOG.md`.
- Run 5 machine-readable diagnostics: `PHASE35_RUN5_DIAGNOSTICS.json`.
