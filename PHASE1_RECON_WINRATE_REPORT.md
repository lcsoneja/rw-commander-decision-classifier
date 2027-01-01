# Phase 1 reconstructed win-rate test

Date: 2026-12-31

## Answer

**Reconstructed Phase 1: 77 wins, 22 losses, 1 unknown = 77.8% decided win rate (95% CI 68.6-84.8%); 77.0% win share (95% CI 67.8-84.2%).**

This is **11-12 percentage points below 0.1.0** (88W/10L/2U = 89.8% decided, 88.0% win share).
Fisher exact:
- decided win vs loss: **p = 0.0325**
- win share (win vs anything else): **p = 0.0617**

Against the current Phase 3.6 jar (73W/26L/1U = 73.7% decided), the reconstructed Phase 1 is **not significantly different** (+4.0 pp, p = 0.619 decided; +4.0 pp win share, p = 0.624).

## Reconstruction caveat

The original Phase 1 jar (`rw-commander.jar`, size 45,374,968, SHA `e8131faa89fbb5044910a70c68cae1486b0112c44bbca16e8ef61970654d0cf0`) is missing. No copy was found under the project.

The tested jar was rebuilt from the preserved 0.1.0 jar (`dist/rw-commander-0.1.0.jar`, SHA `d1e74d75...`) with the documented Phase 1 behavioral changes:
- `Validator`: `DEFEND` is exempt from the repeat cap while `baseUnderAttack=true`.
- `Validator`: dwell is bypassed when the previous posture is absent, infeasible, or on cooldown.
- `UnitAssignmentTracker` / `ActionExecutor`: accepted non-HOLD orders create role-aware bounded assignment leases; the idle sweeper respects them. The Phase 1 `SET_RALLY` staging path is present.

The same 0.1.0 Validator bytecode was used as the base. A direct probe of the reconstructed classes passed 8/8 checks (Validator repeat-cap/dwell behavior and lease registration/expiry).

Because this is a reconstruction, the number is a **best-effort measurement of Phase 1 behavior**, not a rerun of the original missing jar.

## Protocol

Same 100-match active protocol as the 0.1.0 baseline:
- Map: `[p3]King of the Middle_spectator_1v1 (2AI).tmx`
- 50 seeds: 20270001-20270050, both teams 1 and 2 = 100 matches
- 36,000 ticks, decision interval 480
- Impossible AI difficulty
- Command: `python dev-tests/run_phase1_recon.py --workers 4`
- Results: `PHASE1_RECON_RESULTS.json`
- Analysis: `PHASE1_RECON_ANALYSIS.json` (`python dev-tests/analyze_phase1_recon.py`)

## Metrics

| Arm | W/L/U | Decided win % | Win share % | Decisions | L1 HOLD % | L2 HOLD % | Mean ticks | Failed orders | Errors |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| **0.1.0 baseline** | 88/10/2 | **89.80** | **88.00** | 1560 | 18.14 | 9.29 | 7323.5 | 0 | 0 |
| **Phase 1 reconstructed** | 77/22/1 | **77.78** | **77.00** | 1871 | 23.84 | 15.93 | 8682.2 | 0 | 0 |
| Phase 3.6 current | 73/26/1 | 73.74 | 73.00 | 1865 | 23.88 | 11.27 | 9404.4 | 0 | 0 |

## Per-team split

| Arm | Team 1 | Team 2 |
|---|---|---|
| 0.1.0 baseline | 45W/3L/2U (93.75% decided) | 43W/7L (86.0%) |
| Phase 1 reconstructed | 37W/12L/1U (75.51% decided) | 40W/10L (80.0%) |

Single unknown: `bench-kingmiddle-phase1recon-t1-active-s20270019` hit the 36,000-tick limit with no defeat line; teams B and C remained.

## Interpretation

1. **Phase 1 does not look like an improvement.** It is below 0.1.0 on every headline metric, though the win-share comparison is borderline (p = 0.0617) and the decided comparison is significant (p = 0.0325).
2. **Phase 1 does not explain the whole post-0.1.0 regression by itself.** It still scores above Phase 3.6, but the difference is not significant (p = 0.619). The evidence is compatible with Phase 1 being mildly harmful and Phase 3 being more harmful, or with engine/seed noise across arms; it cannot cleanly separate them.
3. **Recommendation: keep 0.1.0 as the production baseline.** Do not adopt Phase 1 as a bundle. If a Phase 1 fix is wanted, test each mechanism separately against 0.1.0; do not use the 3-seed Big Island result as evidence of improvement.

## Evidence files

- `dev-tests/run_phase1_recon.py`
- `dev-tests/run_phase1_recon.py` output: `PHASE1_RECON_RUN.txt`
- `PHASE1_RECON_RESULTS.json`
- `dev-tests/analyze_phase1_recon.py`
- `PHASE1_RECON_ANALYSIS.json`
- Reconstruction sources/jar: `dev-tests/_phase1_rebuild/`
