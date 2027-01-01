# Phase 3.7 HOLD-after-Deferral Diagnostic Report

**Date:** 2026-12-30  
**Status:** Diagnostic complete; no new matches run; no jar or source changes  
**Mod:** RW Commander Decision Classifier on RWX 1.2.1  
**Frozen jar:** `dist/rw-commander.jar` — 45,427,268 bytes  
**SHA-256:** `98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8`  
**Evidence JSON:** `PHASE37_HOLD_DIAGNOSTIC.json`  
**Analyzer:** `dev-tests/analyze_phase37_diagnostic.py`  
**Report renderer:** `dev-tests/write_phase37_report.py`

## Evidence sources

- Control (100 active matches): `PHASE36_ECONOMY_LARGE_BATCH1_RESULTS.json`, `PHASE36_ECONOMY_LARGE_BATCH2_RESULTS.json`, `PHASE36_ECONOMY_LARGE_BATCH3_RESULTS.json` (Phase 3.6 active arm, `economy.buildReserveFactor=1.0`).
- Candidate (100 active matches): `PHASE36_BRF0_CANDIDATE_RESULTS.json` (same jar, `economy.buildReserveFactor=0.0` via `dev-tests/rwcommander-scoring.brf0.properties`).
- Both arms: 50 seeds `20270001`-`20270050`, both target teams, map `[p3]King of the Middle_spectator_1v1 (2AI).tmx`, 36,000-tick cap, Impossible difficulty.
- Per-decision evidence comes from the commander JSONL journals referenced by each result; no journal was modified.

## Definitions and done-when

- **Deferral decision:** a decision where the `expand` or `produce` option has `economyDeferred=true`.
- **HOLD-after-deferral:** a deferral decision whose chosen/executed option is `hold`. Hold rate = holds / deferral decisions.
- **Reference cost (`ref`):** cheapest currently legal build/production action cost recorded in the economy assessment (`referenceCost`).
- **Spendable:** `max(0, balance - effectiveReserve)` as recorded in the journal.
- **Quality gate:** `quality < minQuality` with `minQuality=0.20`.
- **Reserve-binding at cheapest cost:** `balance >= ref` and `spendable < ref`; the reserve, not the raw account balance, blocks the cheapest action.
- **Balance below cheapest cost:** `balance < ref`; even with zero reserve the cheapest action is unaffordable.
- **Outcome:** `win` = commander-team win, `loss` = commander-team loss, `timeout` = tick-limit/other (counted separately; excluded from decided win rate in the prior benchmark).
- **Later accepted same-family order:** a later accepted order in the same match whose chosen/executed family is `expand` or `produce` for a family that was deferred at this decision.
- **Spendable buckets:** `<0.2x`, `0.2-0.5x`, `0.5-1x`, `1-2x` of `referenceCost`.
- **Done when:** every hold is classified by cause; loop/timing vs genuine credit shortage is concluded with numbers; one next fix is proposed without changing the jar.

## Conclusions

1. **The dominant problem is genuine credit starvation ending in zero income, not reserve thresholds or decision timing.** In control, 124/243 deferral decisions (51.03%) ended in HOLD; in candidate, 71/243 (29.22%). `incomeRate` was 0 in 99/124 (79.8%) control holds and 45/71 (63.4%) candidate holds.
   In zero-income holds, a later accepted same-family order occurred **0 times** (control 0/99, candidate 0/45). In positive-income holds it occurred 16/25 (64.0%) control and 11/26 (42.3%) candidate. A zero-income hold is effectively an absorbing deadlock.
2. **Reserve/quality thresholds are secondary.** Reserve-binding holds are only 15/124 (12.1%) of control holds and 3/71 (4.2%) of candidate holds; quality-blocked holds are 78.2% and 38.0%. Balance is already below the cheapest action cost in 87.1% / 95.8%, and spendable is below reference in 99.2% / 100.0%.
3. **Repeated holds are real but are a symptom of the zero-income state.** Control has 25 hold streaks, mean length 4.96, max 28; candidate has 29 streaks, mean 2.45, max 9. Lowering the reserve shortened streaks but did not eliminate zero-income holds. Waiting one decision did not fix credits: next-decision balance delta had median 0.0 and increased in only 17/117 control holds and 11/64 candidate holds.

## Table 1 - Headline HOLD-after-deferral by arm

| Metric | Control (buildReserveFactor=1.0) | Candidate (buildReserveFactor=0.0) |
|---|---:|---:|
| Matches | 100 | 100 |
| Deferral decisions | 243 | 243 |
| HOLD-after-deferral | 124 | 71 |
| Hold rate | 51.03% | 29.22% |
| Non-HOLD deferral decisions | 119 | 172 |
| Hold matches (distinct) | 16 | 13 |
| Median balance at hold | 61.85 | 144.35 |
| Median spendable at hold | 0.00 | 69.85 |
| Median reference cost at hold | 350.00 | 250.00 |
| Median income rate at hold | 0.00 | 0.00 |
| Zero income at hold | 99/124 | 45/71 |
| No extractor in own units at hold | 102/124 | 45/71 |
| Balance < reference cost | 108/124 (87.1%) | 68/71 (95.8%) |
| Spendable < reference cost | 123/124 (99.2%) | 71/71 (100.0%) |
| Reserve-binding at cheapest cost | 15/124 (12.1%) | 3/71 (4.2%) |
| Quality-blocked (quality < 0.20) | 97/124 (78.2%) | 27/71 (38.0%) |
| Base under attack at hold | 40/124 (32.3%) | 33/71 (46.5%) |
| Later accepted same-family order | 16/124 (12.9%) | 11/71 (15.5%) |

Fisher exact test for hold rate (control vs candidate): OR = 2.5243, p = 1.34e-06. The lower reserve significantly reduced hold rate, but the preceding Phase 3.6 paired report already found this candidate did not improve win rate and was DO NOT ADOPT.

## Table 2 - HOLD-after-deferral by match outcome

| Arm | Outcome | Deferral decisions | Holds | Hold rate | Median balance | Median income | Median ref | Reserve-binding | Later accepted |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|
| Control | win | 75 | 4 | 5.33% | 457.45 | 92.00 | 250.00 | 2/4 | 3/4 |
| Control | loss | 160 | 118 | 73.75% | 61.85 | 0.00 | 350.00 | 11/118 | 11/118 |
| Control | timeout | 8 | 2 | 25.00% | 554.40 | 56.00 | 300.00 | 2/2 | 2/2 |
| Candidate | win | 66 | 3 | 4.55% | 167.20 | 24.00 | 250.00 | 0/3 | 2/3 |
| Candidate | loss | 167 | 63 | 37.72% | 144.35 | 0.00 | 250.00 | 0/63 | 4/63 |
| Candidate | timeout | 10 | 5 | 50.00% | 462.25 | 48.00 | 500.00 | 3/5 | 5/5 |

Losses dominate: 118/124 control holds (95.2%) and 63/71 candidate holds (88.7%) occur in matches that ended in loss. Wins contain only 4/124 and 3/71 holds.

## Table 3 - Mutually exclusive cause classification of holds

Classes: **A** quality-blocked (`quality < 0.20`); **B** not quality-blocked and reserve-binding at cheapest cost (`balance >= ref`, `spendable < ref`); **C** not quality-blocked and `balance < ref` (cheapest action unaffordable even with zero reserve); **D** `spendable >= ref` but the specific requested order was still unaffordable.

| Class | Control n (%) | Control median balance | Control median income | Control income=0 | Control later accepted | Candidate n (%) | Candidate median balance | Candidate median income | Candidate income=0 | Candidate later accepted |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| A. Quality-blocked | 97 (78.2%) | 61.85 | 0.00 | 87 | 6 | 27 (38.0%) | 61.45 | 0.00 | 25 | 2 |
| B. Reserve-binding only | 13 (10.5%) | 498.40 | 48.00 | 4 | 9 | 3 (4.2%) | 734.25 | 48.00 | 0 | 3 |
| C. Balance < ref | 13 (10.5%) | 211.65 | 0.00 | 8 | 1 | 41 (57.7%) | 194.85 | 16.00 | 20 | 6 |
| D. Affords ref, order cost > spendable | 1 (0.8%) | 651.15 | 120.00 | 0 | 0 | 0 (0.0%) | - | - | 0 | 0 |

Note: reserve-binding at reference cost includes 2 control quality-blocked holds as well; the direct reserve-binding count is 15/124 (12.1%) control and 3/71 (4.2%) candidate. Base-under-attack reserve is zero in both configs (`defendDrawFactor=1.5`), so the defense exception cannot explain the holds; all 40/40 under-attack control holds and 33/33 under-attack candidate holds already had `balance < ref`.

## Table 4 - Holds by spendable/reference-cost bucket

| Bucket (spendable/ref) | Control n | Control median balance | Control median spendable | Control median income | Control later accepted | Candidate n | Candidate median balance | Candidate median spendable | Candidate median income | Candidate later accepted |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| <0.2x | 97 | 61.85 | 0.00 | 0.00 | 6 | 27 | 61.45 | 0.00 | 0.00 | 2 |
| 0.2-0.5x | 12 | 494.85 | 119.85 | 36.00 | 7 | 17 | 194.85 | 69.85 | 16.00 | 1 |
| 0.5-1x | 14 | 283.25 | 274.60 | 8.00 | 3 | 27 | 194.85 | 194.85 | 0.00 | 8 |
| 1-2x | 1 | 651.15 | 276.15 | 120.00 | 0 | 0 | - | - | - | 0 |

The `<0.2x` bucket is the quality-gate floor: it has zero spendable by definition and contains most control holds (97/124). Holds in that bucket have zero median income and rarely recover (6/97 control, 2/27 candidate); recovery is concentrated in the reserve-binding holds above the quality floor (Table 3).

## Table 5 - Hold-loop/streak evidence

| Metric | Control | Candidate |
|---|---:|---:|
| win | 4 streaks / 4 holds / max 1 | 2 streaks / 3 holds / max 2 |
| loss | 20 streaks / 118 holds / max 28 | 23 streaks / 63 holds / max 9 |
| timeout | 1 streaks / 2 holds / max 2 | 4 streaks / 5 holds / max 2 |
| all | 25 streaks / 124 holds / max 28 | 29 streaks / 71 holds / max 9 |

Control hold-streak distribution: {1: 12, 2: 4, 3: 4, 6: 1, 12: 1, 18: 1, 28: 2}. Candidate: {1: 13, 2: 6, 3: 4, 4: 2, 5: 2, 7: 1, 9: 1}. In control, 112/124 holds (90.3%) are in streaks of length >=2 and 74/124 (59.7%) are in streaks of length >=18; in candidate, 58/71 (81.7%) are in streaks >=2 and none are >=10. All streaks of length >=10 occurred in loss matches.

## Hold-reason and category notes

- Control hold reasons: `local_odds_insufficient`=23, `no_combat_units`=99, `only_hold_legal`=2.
- Candidate hold reasons: `local_odds_insufficient`=35, `no_combat_units`=32, `only_hold_legal`=4.
- Every HOLD deferral included `expand`; `produce` was also deferred in 79/124 (63.7%) control holds and 59/71 (83.1%) candidate holds.
- `extractor` count was zero in 102/124 (82.3%) control holds and 45/71 (63.4%) candidate holds, consistent with the `incomeRate=0` findings.

## Proposed next fix (not implemented, not run)

**Behavior fix: income-first emergency override when income is zero.** When the economy assessment reports `incomeRate <= 0` (equivalently, no live income capability) and an affordable income-producing `expand` action exists, treat that action as an emergency: exempt it from the base-under-attack defense reserve (allow it to use the reserve down to the action cost) and score it above non-defense options until income capability is restored. This is a behavior change, not another reserve/minQuality threshold tune.

**Why this one:** zero-income holds never recovered with a later accepted same-family order (0/99 control, 0/45 candidate), while positive-income holds recovered in 16/25 and 11/26; reserve-binding at cheapest cost accounts for only 15/124 and 3/71 holds. A threshold change cannot create credits once `balance < ref`; preventing the zero-income state is the only lever supported by the evidence.

**Next test, if approved:** preregister and run the same 50 seeds x both teams (100 active matches) with this behavior flag off vs on, same jar/map/difficulty/tick cap; measure accepted economy orders and credits, zero-income hold rate, HOLD-after-deferral, L1/L2 holds, win rate with 95% Wilson CIs, paired win-rate difference with a non-inferiority lower bound of -5 pp, and the 0 failed orders / 0 errors guardrail. Do not adopt solely on mechanism metrics.

## Known defer-reason string issue (left untouched)

`EconomyQuality.deferReason()` always formats `deferred by economy quality X < min Y` even when `X >= Y`, e.g., `bench-kingmiddle-t1-active-s20270001` seq 27: quality 0.3699, min 0.200, reason `deferred by economy quality 0.370 < min 0.200 (...)` because the specific action cost exceeded spendable. This diagnostic uses numeric fields, not that string. Per instruction, the string in the frozen jar was not modified.

## Limits

- Observational analysis of existing logs; the engine global seed is uncontrolled and the two arms are not deterministic pairs, so mechanism associations are not causal proof.
- Zero-income is recorded from the economy assessment (`incomeRate`); the diagnostic does not distinguish destroyed extractors from extractors that never existed.
- Small subgroups (wins, timeouts, reserve-binding holds) have limited counts; percentages are descriptive.
- No new benchmark was run for this report; the candidate win-rate result remains DO NOT ADOPT from `PHASE36_BRF0_PAIRED_REPORT.md`.
