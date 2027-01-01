# Phase 3.7 — Income-first emergency override A/B report

Date: 2026-12-30T15:40:27

Frozen control jar: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier\dist\rw-commander.jar`  
SHA-256: `98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8` (verified unchanged)

Candidate jar: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier\dist\rw-commander-income-first.jar`  
SHA-256: `89f2a73ad22bebc209fbd3eb836e80211526c2ed461491304020e1005e852273`

Runtime override: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier\dev-tests\rwcommander-scoring.income-first.properties` (`economy.incomeFirstEmergency=true`; all other scoring values unchanged).

Design: 50 seeds `20270001`–`20270050` × both target teams = 100 active matches per arm; map `[p3]King of the Middle_spectator_1v1 (2AI).tmx`; 36,000-tick cap; interval 480; Impossible difficulty. Control is the frozen Phase 3.7 baseline arm (100 active matches, defaults). Candidate is the separate candidate jar with the override. Pairs are matched by `(seed, targetTeam)`.

Definitions: decided = win or loss; decided win rate = wins / (wins + losses); win share = wins / 100. 95% CIs are Wilson per arm and paired percentile bootstrap (10,000 resamples, seed 20261230) for differences. HOLD rate = HOLD-after-deferral / deferral decisions. Zero-income hold = HOLD-after-deferral with `economy.incomeRate <= 0`.

## Primary results

| Metric | Control | Candidate | Delta |
|---|---:|---:|---:|
| W / L / U | 73/26/1 | 59/37/4 | — |
| Decided win rate | 73.74% | 61.46% | -12.28 pp |
| Decided win rate 95% Wilson CI | 64.30–81.40% | 51.46–70.57% | — |
| Win share | 73.00% | 59.00% | -14.00 pp |
| Win share 95% Wilson CI | 63.57–80.73% | 49.20–68.13% | — |
| Zero-income holds | 99 | 192 | +93 |
| Zero-income hold rate (/deferral decisions) | 40.74% | 61.54% | 20.80 pp |
| Zero-income holds / all holds | 79.84% | 79.01% | -0.83 pp |
| HOLD after deferral | 124 | 243 | +119 |
| HOLD rate | 51.03% | 77.88% | 26.86 pp |
| Deferral decisions | 243 | 312 | +69 |
| Failed orders / errors | 0 / 0 | 0 / 0 | — |

Orientation split outcomes: control T1 {'loss': 13, 'win': 37}, T2 {'loss': 13, 'win': 36, 'unknown': 1}; candidate T1 {'win': 28, 'loss': 19, 'unknown': 3}, T2 {'win': 31, 'loss': 18, 'unknown': 1}.

## Paired comparisons

- Paired decided win-rate difference (candidate − control): **-12.28 pp**, 95% paired bootstrap CI **-26.00 to 1.66 pp**.
- Paired win-share difference: **-14.00 pp**, 95% paired bootstrap CI **-27.00 to 0.00 pp**.
- Exact McNemar, win vs non-win (all 100 pairs): discordant 32 (control win/candidate not) vs 18 (control not/candidate win), p = **0.06491**.
- Exact McNemar, win vs loss among 95 pairs decided in both arms: discordant 30 vs 18, p = **0.1114**.
- Fisher exact, decided wins/losses: OR = 0.5679, p = **0.09167**.
- Fisher exact, wins/non-wins: OR = 0.5322, p = **0.05192**.

## Mechanism metrics

| Metric | Control | Candidate | Delta |
|---|---:|---:|---:|
| Accepted economy orders | 542 | 700 | +158 |
| Accepted economy credits | 328,450 | 453,700 | +125,250 |
| Deferred events | 427 | 550 | +123 |
| Deferral episodes | 95 | 93 | -2 |
| Recovered episodes | 30 | 48 | +18 |
| Lost episodes | 65 | 45 | -20 |
| L1_HOLD count | 491 | 601 | +110 |
| L1_HOLD % | 24.49 | 26.78 | 2.29 |
| L2 hold count | 168 | 323 | +155 |
| L2 hold % | 8.38 | 14.39 | 6.01 |
| Total decisions | 2,005 | 2,244 | +239 |
| Mean duration (ticks) | 9404.4 | 10362.9 | 958.5 |
| Accepted orders / decision | 0.270 | 0.312 | 0.042 |
| Accepted credits / decision | 163.82 | 202.18 | 38.37 |
| Accepted orders / 1,000 ticks | 0.576 | 0.675 | 0.099 |
| Accepted credits / 1,000 ticks | 349.25 | 437.81 | 88.56 |
| Accepted expand orders | 230 | 329 | +99 |
| Accepted expand credits | 159,350 | 242,050 | +82,700 |
| Accepted produce orders | 312 | 371 | +59 |
| Accepted produce credits | 169,100 | 211,650 | +42,550 |

## Income-first emergency mechanism

| Metric | Control | Candidate |
|---|---:|---:|
| Trigger decisions | 0 | 402 |
| Emergency expand selected | 0 | 73 |
| Emergency expand accepted | 0 | 73 |
| Defend priority decisions | 0 | 114 |
| Fallback decisions | 0 | 215 |
| Unaffordable emergency accepted | 0 | 0 |
| Matches with emergency selected | 0 | 24 |
| Matches with emergency accepted | 0 | 24 |
| Matches with emergency fallback | 0 | 14 |

Candidate report counters cross-check: triggers=402, emergency=73, defendPriority=114, fallbacks=215 (journal trigger=402, emergency=73, defendPriority=114, fallback=215).

## Predefined decision rule

1. Material zero-income hold improvement (candidate ≤ 79 holds AND zero-income hold rate ≤ 35.74%): **FAIL** (candidate 192 holds, 61.54%).
2. Material HOLD-rate improvement (candidate ≤ 46.03%): **FAIL** (candidate 77.88%).
3. Mechanism guardrails: **FAIL**
   - L1_HOLD not higher: FAIL (24.49% → 26.78%)
   - L2 hold not higher: FAIL (8.38% → 14.39%)
   - Lost episodes not higher: PASS (65 → 45)
   - Accepted economy orders and credits not lower: PASS (542/328,450 → 700/453,700)
   - 0 failed orders, 0 errors, 0 unaffordable emergency orders: PASS (0/0/0)
4. Win-rate non-inferiority (both lower 95% CI bounds ≥ −5.0 pp): **FAIL** (decided lower bound -26.00 pp; win share lower bound -27.00 pp).

**Decision: DO NOT ADOPT**

## Interpretation

- The mechanism triggered in 402 candidate decisions: 73 became accepted emergency expands, 114 were base-under-attack DEFEND priority, and 215 fell back. Fallback forces HOLD when no eligible income-producing expand exists, so the mechanism increased rather than reduced HOLDs: HOLD-after-deferral 124 → 243 and zero-income holds 99 → 192.
- Activity and episode recovery improved: accepted economy orders 542 → 700, accepted credits 328,450 → 453,700, lost episodes 65 → 45. However, L1_HOLD and L2 hold both rose and the win-rate non-inferiority check failed.
- Safety guardrails passed: 0 failed orders, 0 errors, and 0 unaffordable emergency orders accepted.

## Negative result closure and preregistration inconsistency

- **Decision (final): DO NOT ADOPT.** The line is closed as a negative result; the frozen jar is unchanged, `buildReserveFactor` and `minQuality` were not retuned, and Phase 4 has not been started.
- **Trigger timing:** the implemented trigger in `DecisionEngine.applyIncomeFirst` fires whenever `economy.incomeRate <= 0`, before any affordability/reserve or production check. Of 402 triggers, 73 were accepted emergency expands, 114 were base-under-attack defend-priority, and 215 fell back.
- **Fallback counter:** it includes every `findIncomeFirstExpand` rejection, including raw unaffordability, quality floor, construction reserve, and stamped reserve. Empirically all 215 fallbacks were already blocked at `canBeChosen() == false`: 192 `expand` options deferred by `EconomyQuality.canAfford` at option generation (79 with `reserve=375`, 58 with `reserve=525`, 55 with `reserve=0`; 149 with quality below minQuality), 20 vetoed by the hazardous-sector feasibility guard (16 bootstrap, 4 priced income expands), and 3 with no build/bootstrap action. None reached the post-generation affordability/reserve checks on a choosable option.
- **Additional discrepancy:** `findIncomeFirstExpand` does not check the production map. 71/73 accepted emergency summaries contain `production {…}`; 2/73 did not (bootstrap lightGunship; `c_turret_t1`). 4/215 fallback summaries contain a production map (all 4 hazardous-sector-vetoed `extractorT1` options).
- **Next question if income is revisited:** why the AI reaches zero income and cannot create income, not another forced override.
- Full closure record: `PHASE37_INCOME_FIRST_NEGATIVE_RESULT.md`; machine-readable fallback attribution: `PHASE37_FALLBACK_CAUSE_ANALYSIS.json` (generated by `dev-tests/analyze_phase37_fallback_causes.py`).

## Verification

- Frozen jar unchanged: True (`98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8`)
- Candidate jar SHA-256: `89f2a73ad22bebc209fbd3eb836e80211526c2ed461491304020e1005e852273`
- Control reports checked: 100, policy mismatches: 0
- Candidate reports checked: 100, policy mismatches: 0
- Deployed candidate jar copies checked: 100, mismatches: 0

## Evidence files

- `PHASE37_INCOME_FIRST_NEGATIVE_RESULT.md` — negative result closure and preregistration inconsistency record
- `PHASE37_FALLBACK_CAUSE_ANALYSIS.json` — attribution of the 215 fallback decisions
- `dev-tests/analyze_phase37_fallback_causes.py` — reproducible fallback cause analysis
- `PHASE37_INCOME_FIRST_PAIRED_ANALYSIS.json` — machine-readable analysis
- `PHASE37_INCOME_FIRST_CANDIDATE_RESULTS.json` — 100 candidate match results
- `PHASE36_ECONOMY_LARGE_BATCH1_RESULTS.json`, `PHASE36_ECONOMY_LARGE_BATCH2_RESULTS.json`, `PHASE36_ECONOMY_LARGE_BATCH3_RESULTS.json` — control results
- `PHASE37_INCOME_FIRST_PREREGISTRATION.md` — preregistered decision rule
- `PHASE37_FLAGFALSE_EQUIVALENCE.txt` — hard pre-run gate evidence
- `dev-tests/rwcommander-scoring.income-first.properties` — runtime override
- `dev-tests/run_income_first_candidate.py` — candidate runner
- `dev-tests/analyze_income_first_paired.py` — analysis script
- Raw candidate runs: `dev-tests/ab-runs-income-first/`

## Commands

```powershell
cd C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier
python dev-tests/run_income_first_candidate.py --workers 4
python dev-tests/analyze_income_first_paired.py
```
