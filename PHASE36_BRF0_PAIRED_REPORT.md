# Phase 3.6 — `economy.buildReserveFactor` 1.0 → 0.0 paired test

Date: 2026-12-30T12:35:39

Frozen jar: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier\dist\rw-commander.jar`  
SHA-256: `98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8` (verified before and after; jar unchanged)

Runtime override: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier\dev-tests\rwcommander-scoring.brf0.properties` — only `economy.buildReserveFactor` differs from the shipped resource (1.0 → 0.0).

Control: existing Phase 3.6 50-seed active arm (frozen jar defaults, `buildReserveFactor=1.0`), 100 active matches. Candidate: same jar with runtime override, 100 active matches. Same map, seeds `20270001`–`20270050`, both target teams, 36,000-tick cap, Impossible difficulty. The observer arm is unchanged and was not rerun.

Definitions: decided = win or loss; decided win rate = wins / (wins + losses); win share = wins / 100. 95% CIs are Wilson for each arm and paired percentile bootstrap (10,000 resamples, seed 20261230) for differences. All matched pairs are the same `(seed, targetTeam)`.

## Results

| Metric | Control (1.0) | Candidate (0.0) | Delta |
|---|---:|---:|---:|
| W / L / U | 73/26/1 | 69/25/6 | — |
| Decided win rate | 73.74 | 73.40 | -0.33 |
| Win share | 73.00 | 69.00 | -4.00 |
| L1_HOLD % | 24.49 | 27.20 | 2.71 |
| L2 hold % | 8.38 | 6.18 | -2.20 |
| Mean duration (ticks) | 9404.4 | 10467.0 | 1062.6 |
| Total decisions | 2005 | 2265 | +260 |
| Decided rate 95% Wilson CI | 64.30–81.40% | 63.68–81.29% | — |
| Win share 95% Wilson CI | 63.57–80.73% | 59.37–77.22% | — |
| Failed orders / errors | 0 / 0 | 0 / 0 | — |

Orientation split: control T1 {'loss': 13, 'win': 37}, T2 {'loss': 13, 'win': 36, 'unknown': 1}; candidate T1 {'loss': 11, 'win': 35, 'unknown': 4}, T2 {'win': 34, 'loss': 14, 'unknown': 2}.

## Paired comparisons

- Paired decided win-rate difference (candidate − control): **-0.33 pp**, 95% paired bootstrap CI **-12.85 to 12.40 pp**.
- Paired win-share difference: **-4.00 pp**, 95% paired bootstrap CI **-17.00 to 9.00 pp**.
- Exact McNemar, win vs non-win (all 100 pairs): discordant 23 (control win/candidate not) vs 19 (control not/candidate win), p = **0.644**.
- Exact McNemar, win vs loss among 94 pairs decided in both arms: discordant 19 vs 19, p = **1**.
- Fisher exact, decided wins/losses: OR = 0.983, p = **1**.
- Fisher exact, wins/non-wins: OR = 0.8232, p = **0.6404**.

## Observer baseline (unchanged, not rerun)

- W / L / U: **28/30/42**
- Decided win rate: **48.28%** (28/58), 95% Wilson CI **35.93–60.84%**
- Win share: **28.00%**, 95% Wilson CI **20.14–37.49%**

## Mechanism metrics

| Metric | Control (1.0) | Candidate (0.0) | Delta |
|---|---:|---:|---:|
| Accepted economy orders | 542 | 796 | +254 |
| Accepted economy credits | 328,450 | 639,200 | +310,750 |
| Accepted expand orders | 230 | 340 | +110 |
| Accepted expand credits | 159,350 | 376,800 | +217,450 |
| Accepted produce orders | 312 | 456 | +144 |
| Accepted produce credits | 169,100 | 262,400 | +93,300 |
| Deferred events (all) | 427 | 429 | +2 |
| Deferred expand events | 243 | 241 | -2 |
| Deferred produce events | 184 | 188 | +4 |
| Quality-blocked deferred events | 267 | 188 | -79 |
| Reserve-blocked deferred events | 160 | 241 | +81 |
| Deferred events later same-family accepted | 41 | 33 | -8 |
| Deferred events never later same-family accepted | 386 | 396 | +10 |
| Deferral episodes | 95 | 77 | -18 |
| Recovered episodes | 30 | 27 | -3 |
| Lost episodes | 65 | 50 | -15 |
| Deferral decisions | 243 | 243 | +0 |
| HOLD after deferral | 124 | 71 | -53 |
| HOLD after deferral % | 51.03 | 29.22 | -21.81 |
| Accepted orders per decision | 0.270 | 0.351 | 0.081 |
| Accepted credits per decision | 163.82 | 282.21 | 118.39 |
| Accepted orders per 1,000 ticks | 0.576 | 0.760 | 0.184 |
| Accepted credits per 1,000 ticks | 349.25 | 610.68 | 261.43 |

## Mechanism by outcome

| Outcome | Arm | n | Accepted orders | Accepted credits | Deferred events | Lost episodes | HOLD after deferral % | L1_HOLD % | Mean ticks |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|
| win | Control | 73 | 244 | 131,450 | 136 | 36 | 5.33 | 5.97 | 7627.4 |
| win | Candidate | 69 | 247 | 133,200 | 97 | 32 | 4.55 | 8.02 | 7193.0 |
| loss | Control | 26 | 252 | 169,450 | 276 | 27 | 73.75 | 53.25 | 13370.8 |
| loss | Candidate | 25 | 242 | 303,900 | 320 | 16 | 37.72 | 44.52 | 13375.2 |
| unknown | Control | 1 | 46 | 27,550 | 15 | 2 | 25.00 | 25.32 | 36000.0 |
| unknown | Candidate | 6 | 307 | 202,100 | 12 | 2 | 50.00 | 42.47 | 36000.0 |

## Interpretation limits

- The candidate arm has 6 tick-limit UNDECIDED matches vs 1 in control, 106,260 more total ticks and 1062.6 more mean ticks; raw activity totals are therefore not duration-matched. Per-decision and per-1,000-tick rows above show the direction after this normalization, but the engine global seed is uncontrolled, so mechanism deltas are descriptive, not causal proof.
- The raw credit increase is concentrated in loss and tick-limit matches, not in won matches: see the outcome table. This weakens any claim that the knob improved the economy of matches the commander wins.
- Verification: frozen jar SHA-256 `98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8` matches; 100 candidate reports and 100 deployed candidate jar copies checked with 0 policy mismatches and 0 jar mismatches; 100 control reports checked with 0 policy mismatches.

## Predefined decision rule

- Material activity improvement: **PASS** (orders 46.86%, credits 94.61%; required ≥5% in orders or credits).
- Material deferral improvement: **PASS** (lost episodes -23.08%, deferred events 0.47%; required ≥5% reduction in lost episodes or deferred events).
- Mechanism guardrails (no increase in L1_HOLD/L2 hold, 0 failed/0 errors): **FAIL** (L1_HOLD 24.49% → 27.20%, L2 hold 8.38% → 6.18%, failed/errors 0/0).
- Win-rate non-inferiority (both paired difference lower bounds ≥ −5.0 pp): **FAIL** (decided -12.85 pp; win share -17.00 pp).

**Decision: DO NOT ADOPT** — the predefined adoption rule was not met.
Activity and lost-episode metrics did improve materially, but the mechanism guardrails failed (L1_HOLD increased).
The win-rate non-inferiority check also failed: at least one paired 95% CI lower bound is below −5.0 percentage points.
The total deferred-event count did not improve (427 → 429) and HOLD-after-deferral was still 29.22%; the remaining bottleneck remains the HOLD-after-deferral and credits/income problem, so the next investigation should target those rather than further threshold tuning.

## Evidence files

- `PHASE36_BRF0_PAIRED_ANALYSIS.json` — machine-readable analysis
- `PHASE36_BRF0_CANDIDATE_RESULTS.json` — 100 candidate match results
- `PHASE36_ECONOMY_LARGE_BATCH1_RESULTS.json`, `PHASE36_ECONOMY_LARGE_BATCH2_RESULTS.json`, `PHASE36_ECONOMY_LARGE_BATCH3_RESULTS.json` — control results
- `PHASE36_BRF0_PREREGISTRATION.md` — preregistered decision rule
- `dev-tests/rwcommander-scoring.brf0.properties` — runtime override
- `dev-tests/run_brf0_candidate.py` — candidate runner
- `dev-tests/analyze_brf0_paired.py` — analysis script
- Raw candidate runs: `dev-tests/ab-runs-brf0/`

## Commands

```powershell
cd C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier
python dev-tests/run_brf0_candidate.py
python dev-tests/analyze_brf0_paired.py
```
