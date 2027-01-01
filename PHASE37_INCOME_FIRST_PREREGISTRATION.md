# Phase 3.7 income-first emergency override preregistration

**Date:** 2026-12-30 14:03 TST (review clarifications added 2026-12-30)
**Status:** Reviewed with three conditions; clarifications below are fixed before coding. The Phase 3.7 diagnostic is frozen as the baseline.
**Scope:** Phase 3.7 only. Do not retune `economy.buildReserveFactor` or `economy.minQuality`. Do not start Phase 4. Keep the frozen jar unchanged.

## Review clarifications (fixed rules, 2026-12-30)

These three clarifications are part of the preregistration and take precedence over any ambiguous shorthand below.

1. **"Affordable" against the normal construction reserve — an emergency expand that fails it is NOT accepted.** `economy.buildReserveFactor` stays `1.0`; the normal non-under-attack construction reserve (`1.5 x reference`, 750 at reference 500) remains in force. Under non-under-attack conditions, an income-producing `expand` action is eligible only if it passes the existing `EconomyQuality.canAfford(..., CATEGORY_EXPANSION)` check (construction reserve and minQuality). Under base attack, the emergency is exempt only from the base-under-attack defense reserve (reserve is 0 in the shipped configuration; quality still uses the existing `minQuality`). It must also pass raw `snap.canAfford(cost)`. If no income-producing expand action is eligible, it is not an accepted emergency order: the emergency branch falls back to HOLD (unless base-under-attack DEFEND is legal, see 3) and is logged as `incomeFirstFallbackReason` plus report counters `incomeFirstTriggerDecisions` / `incomeFirstFallbackDecisions`. The fallback is never counted as an accepted emergency order.
2. **Flag-false equivalence is a hard pre-run gate.** Before any A/B match: (a) record the frozen jar SHA-256 and candidate jar SHA-256 and the exact candidate build command; (b) build `dist/rw-commander-income-first.jar` from the same source plus the flag behavior; (c) run the project regression suite (`python dev-tests/run_regression.py --quick` with the candidate jar injected for headless matches) and the new `Phase37IncomeFirstProbe` with flag absent/false; (d) run the deterministic `Phase37EquivalenceProbe` against both jars on identical fixed snapshots/options and require byte-identical decision outputs (see Gate amendment below). Any regression failure or behavior mismatch stops the A/B. The gate result, source file hashes/diff, and build command are recorded in `PHASE37_FLAGFALSE_EQUIVALENCE.txt`.
3. **Emergency score precedence and affordability validator.** When an eligible emergency expand exists, it outranks non-defense options (`produce`, `attack`, `scout`, `retreat`, `hold`) only. `defend` remains the highest-priority option when the base is under attack and `defend` is legal. The emergency never bypasses `snap.canAfford(cost)`, `Validator`, or `ActionExecutor`: the option carries the normal reserve stamp outside base attack, and the final guardrail is that no unaffordable order can be issued or accepted.

## Frozen baseline (Phase 3.7 diagnostic)

Source: `PHASE37_HOLD_DIAGNOSTIC_REPORT.md` and `PHASE37_HOLD_DIAGNOSTIC.json`.

- Frozen control jar: `dist/rw-commander.jar`
- Size: 45,427,268 bytes
- SHA-256: `98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8`
- Existing control arm: 100 active matches, 50 seeds `20270001`-`20270050`, both target teams, map `[p3]King of the Middle_spectator_1v1 (2AI).tmx`, 36,000-tick cap, tick interval 480, Impossible difficulty, headless runner.
- Control baseline results: 73 wins / 26 losses / 1 timeout; decided win rate 73/99 = 73.74% (95% Wilson CI 64.30-81.40%); win share 73.00% (95% Wilson CI 63.57-80.73%).
- Control baseline economy: 243 deferral decisions; 124 HOLD-after-deferral (51.03%); 99 zero-income holds (79.8% of holds; 99/243 = 40.74% of deferral decisions); 15/124 reserve-binding holds (12.1%); 97/124 quality-blocked holds (78.2%); 542 accepted economy orders; 328,450 accepted economy credits; 427 deferred events; 65 lost episodes; L1_HOLD 24.49%; L2 hold 8.38%.
- The Phase 3.6 `buildReserveFactor=0.0` candidate remains **DO NOT ADOPT**. The frozen baseline for this preregistration is the control above.

## Candidate and configuration

- **Frozen jar stays unchanged:** `dist/rw-commander.jar`, expected SHA-256 `98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8`.
- **New configuration flag:** `economy.incomeFirstEmergency`, default `false` (disabled by default).
- **Candidate jar:** a separate jar, `dist/rw-commander-income-first.jar`, built from the same source plus the new flag and its behavior. The frozen jar is not rebuilt or overwritten.
- **Candidate runtime override:** `dev-tests/rwcommander-scoring.income-first.properties` with `economy.incomeFirstEmergency=true` and all existing scoring values unchanged.
- **Unchanged values in both arms:** `economy.baseReserveFactor=0.5`, `economy.buildReserveFactor=1.0`, `economy.defendDrawFactor=1.5`, `economy.healthyFactor=1.0`, `economy.minQuality=0.20`, `economy.defaultReferenceCost=500`, `economy.minScoringFactor=0.35`, `switch.replaceFixedGap=false`, `switch.margin=0.20`.
- The candidate jar must be verified to behave like the frozen jar when the flag is false (regression/probe check), so the treatment is the flag, not an unrelated code change.
- Record both jar paths, sizes, and SHA-256 values before and after the runs.

## Exact behavior rules for the flag

1. **Trigger:** Only when the flag is true, the economy assessment at a decision tick reports `incomeRate <= 0`, **AND** at least one **income-producing expand** action exists. Affordability of that action is decided by the rules in Review clarification 1 and 3: raw `snap.canAfford(cost)` is always required; outside base attack the normal construction reserve and minQuality also apply; under base attack the defense reserve is exempt (as in the shipped config, where it is already 0).
2. **Affordability:** The action must at all times be affordable against the commander's current observable balances (`snap.canAfford(cost)`). Never issue an order the commander cannot afford, even under the emergency override. An emergency expand that fails the normal non-under-attack construction reserve is not eligible and falls back to HOLD as specified in Review clarification 1.
3. **Scope:** `expand` actions only. Do not override `produce` actions. If an income action is available but the corresponding produce action is not affordable, only the eligible expand action may be considered.
4. **Action:** Treat the eligible expand action as an emergency:
   - exempt it from the base-under-attack defense reserve; and
   - score it above non-defense options.
   - If multiple income-producing expand actions are affordable, choose the highest-scoring eligible one.
   - `defend` remains a valid option and may still outrank it when the base is under attack, consistent with "above non-defense options."
5. **Reserve scope:** The exemption is limited to the base-under-attack defense reserve. The normal non-under-attack construction reserve remains in force. Do not change `economy.buildReserveFactor` or `economy.minQuality`.
6. **Fallback:** If no eligible (reserve- and balance-affordable) income-producing expand action exists, fall back to HOLD (unless base-under-attack DEFEND is legal, which outranks it) and log `incomeFirstFallbackReason`. Do not invent a synthetic order or grant credits.
7. **Guardrail:** Never issue an order the commander cannot afford. Existing validator/executor affordability checks remain in force; an emergency override may not bypass them.
8. **Fallback/error handling:** If the flag is disabled, behavior must match the frozen baseline. If an emergency candidate is rejected by the validator, the decision falls back through the existing decision path and any failure is logged.

## A/B design

- **Arms:**
  - Control: frozen `dist/rw-commander.jar`, defaults, flag absent/false, 100 active matches.
  - Candidate: `dist/rw-commander-income-first.jar` with `dev-tests/rwcommander-scoring.income-first.properties` setting `economy.incomeFirstEmergency=true`, 100 active matches.
- **Match matrix:** Same 50 seeds `20270001`-`20270050`, both target teams 1 and 2, map `[p3]King of the Middle_spectator_1v1 (2AI).tmx`, 36,000-tick cap, tick interval 480, Impossible difficulty, same headless runner.
- **Observer/baseline structure:** Same as the prior large benchmark. The observer is the prior 100-match no-order control; it is unaffected by this commander flag and is not rerun.
- **Pairing:** Each candidate match is paired with the control match having the same seed and target team.
- **Stopping:** Run all 100 candidate matches; no early stop based on outcomes. Do not exclude matches. Any failed order or error is reported and blocks adoption.

## Measurements and definitions

- **Deferral decision:** A decision where `expand` or `produce` has `economyDeferred=true`.
- **HOLD-after-deferral / HOLD rate:** Holds among deferral decisions divided by all deferral decisions.
- **Zero-income hold:** A HOLD-after-deferral decision with `incomeRate <= 0` in the economy assessment. Report both the count and the rate `zero-income holds / deferral decisions`; also report zero-income holds as a share of all HOLDs.
- **Income-producing expand action:** An `expand` candidate whose production map has positive total production.
- **Accepted economy orders/credits:** Accepted `expand` and `produce` orders and their total credits, with the same definitions as the Phase 3.6 throughput analysis.
- **Deferred events, recovered/lost episodes:** Same definitions as `analyze_economy_throughput.py` and the Phase 3.6/3.7 reports.
- **L1_HOLD and L2 hold:** Same definitions and denominators as the prior benchmark.
- **Decided:** Win or loss; timeout/UNKNOWN is excluded from decided win rate but included in win share.
- **Decided win rate:** Wins / (wins + losses).
- **Win share:** Wins / 100 matches.
- **CIs:** 95% Wilson for each arm's decided win rate and win share; 95% paired percentile bootstrap (10,000 resamples, fixed seed 20261230) for paired differences.
- **Paired tests:** Exact McNemar on win vs non-win indicators; exact McNemar on win/loss among pairs decided in both arms; Fisher exact on arm 2x2 tables.
- **Additional mechanism outputs:** Number of decisions triggering the emergency path, number of emergency expand orders accepted, and number of fallback-to-HOLD decisions where no affordable income action existed.
- **Guardrail metric:** failed orders and errors per match, and the count of unaffordable orders (must be 0).

## Predefined decision rule

Adopt **only if all** of the following pass:

1. **Material improvement in zero-income holds:** Candidate zero-income holds are at least 20% lower than the matched control (with the control baseline of 99, candidate must be <= 79), **and** the zero-income hold rate (`zero-income holds / deferral decisions`) is at least 5.0 percentage points lower than the matched control (control 40.74%, so candidate must be <= 35.74%).
2. **Material improvement in HOLD rate:** Candidate HOLD-after-deferral rate is at least 5.0 percentage points lower than the matched control (control 51.03%, so candidate must be <= 46.03%).
3. **Mechanism guardrails pass:**
   - L1_HOLD percentage is not higher than the matched control (control 24.49%).
   - L2 hold percentage is not higher than the matched control (control 8.38%).
   - Lost episodes are not higher than the matched control (control 65).
   - Accepted economy orders and accepted economy credits are not lower than the matched control (control 542 orders / 328,450 credits).
   - 0 failed orders and 0 errors in every match; 0 unaffordable emergency orders.
4. **Win-rate non-inferiority:** The lower 95% CI bound of the paired decided win-rate difference (candidate minus control) is not worse than -5.0 percentage points. As a robustness check, the lower 95% CI bound of the paired win-share difference must also be not worse than -5.0 percentage points.
5. **Adoption condition:** If zero-income holds and the HOLD rate improve materially, all mechanism guardrails pass, and the win-rate non-inferiority bounds pass, adopt. Otherwise **DO NOT ADOPT**. Do not retune `buildReserveFactor` or `minQuality` as a follow-up to this test.

## Reporting after the A/B (not yet run)

The result report must include:
- Control and candidate W/L/U, decided win rate, win share, and 95% Wilson CIs.
- Paired decided win-rate and win-share differences with 95% paired bootstrap CIs, exact McNemar p-values, and Fisher exact results.
- Zero-income holds (count, rate per deferral decision, share of holds), HOLD rate, and both predefined material-improvement checks.
- Accepted economy orders/credits, deferred events, recovered/lost episodes, L1_HOLD, L2 hold, average duration, emergency trigger/accepted/fallback counts.
- Failed orders, errors, and unaffordable emergency orders.
- Jar paths and SHA-256 values before and after both arms.
- Explicit adopt / do-not-adopt decision against this preregistration.

## Gate amendment (2026-12-30, before the A/B)

The planned same-seed paired smoke-match comparison in clarification 2(d) is not valid as an exact-equality gate: two runs of the **same frozen jar** with the same seed/team already differ in unit positions (e.g. builder x 611.0525 vs 610.2308 at tick 480), decision counts, and outcomes due to frame-timing nondeterminism in the headless simulation. The hard gate therefore uses:

- the full `--quick` regression suite with the candidate jar injected (116/116 passed);
- `Phase37IncomeFirstProbe` (21/21 passed);
- `Phase37EquivalenceProbe`: the same fixed snapshots/options run first with the frozen jar and then with the candidate jar (flag=false); output must be byte-identical (passed); and
- paired smoke matches as a **health check only** (all processes rc=0, 0 failed orders, 0 errors), with a frozen-vs-frozen control recorded to demonstrate the nondeterminism.

Result and evidence: `PHASE37_FLAGFALSE_EQUIVALENCE.txt` (PASS).

## Current status

Preregistration revised with the three review clarifications and the gate amendment. Flag-false equivalence gate passed; the 50-seed A/B was run against these fixed rules.
