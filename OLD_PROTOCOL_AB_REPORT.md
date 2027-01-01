# Fresh old-protocol A/B: 0.1.0 vs current jar

Date: 2026-12-31T16:15:37+00:00

Status: **complete** — 200/200 matches completed (100 per jar), all required fields present, all per-run jar hashes verified.

Sources: `OLD_PROTOCOL_AB_RESULTS.json` (per-match rows) and `OLD_PROTOCOL_AB_ANALYSIS.json` (computed metrics). Historical comparisons use `PHASE36_0_1_0_BASELINE_REPORT.md` and `PHASE36_ECONOMY_LARGE_BENCHMARK_REPORT.md`.

## Protocol

- Map: `[p3]King of the Middle_spectator_1v1 (2AI).tmx` (original `test-assets/maps/skirmish/` map)
- Seeds: `20270001`–`20270050` (all 50); target teams 1 and 2; 100 matches per jar, 200 total
- Classifier jar only; no external mods; no Area Control
- 36,000-tick cap, `tickIntervalTicks=480`, Impossible difficulty prefs (`run_ab.impossible_prefs()`), `observeOnly=false`
- Runner: `io.github.rwx.DesktopMain --headless` with `RWX-windows-x64-1.2.1.jar`; 6 workers
- Per-run jar SHA-256 verified before and after each run (source and run-home copy); all 200 verified.

## Jar identity and verification

| Jar | Path | Expected SHA-256 | Observed SHA-256 | Per-run hash verified |
|---|---|---|---|---|
| 0.1.0 | `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier\dist\rw-commander-0.1.0.jar` | `d1e74d752e830e86a02b7ff5d0429dac9c22165c15aa1a6337dc7c60798e4920` | `d1e74d752e830e86a02b7ff5d0429dac9c22165c15aa1a6337dc7c60798e4920` | 100/100 |
| current | `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier\dist\rw-commander.jar` | `98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8` | `98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8` | 100/100 |

## Fresh results

| Metric | 0.1.0 (fresh, n=100) | Current (fresh, n=100) |
|---|---|---|
| W / L / U | 82 / 16 / 2 | 68 / 26 / 6 |
| Failed runs | 0 | 0 |
| Timed-out runs | 0 | 0 |
| Decided win rate (W/(W+L)) | 83.67% | 72.34% |
| Decided win rate 95% Wilson CI | 75.11–89.69% | 62.56–80.37% |
| Win share (W/100) | 82.00% | 68.00% |
| Win share 95% Wilson CI | 73.33–88.30% | 58.34–76.33% |
| Mean duration, all completed (ticks) | 8054.8 | 10471.9 |
| Mean duration, decided only (ticks) | 7484.5 | 8842.4 |
| Total decisions | 1,720 | 2,267 |
| L1_HOLD | 436 | 606 |
| L1_HOLD % | 25.35% | 26.73% |
| L2 hold | 319 | 187 |
| L2 hold % | 18.55% | 8.25% |
| Failed orders | 0 | 0 |
| Errors | 0 | 0 |

Mean duration is over all 100 completed matches (U counted at the 36,000-tick cap); decided-only means are shown separately.

By target team:

| Target team | 0.1.0 fresh | Current fresh |
|---|---|---|
| Team 1 | 39W/10L/1U | 33W/14L/3U |
| Team 2 | 43W/6L/1U | 35W/12L/3U |

## Fisher exact: 0.1.0 vs current, overall (fresh)

- Decided win rate (W vs L): **p = 0.0801** (0.1.0 83.67% vs current 72.34%)
- Win share (W vs non-W, all 100 per jar): **p = 0.0332** (0.1.0 82.00% vs current 68.00%)
- Mean duration (Mann-Whitney two-sided): **p = 0.0814** (0.1.0 8054.8 vs current 10471.9 ticks)

## Comparison with historical baselines

Historical references: 0.1.0 = **88W / 10L / 2U**, decided win rate **88/98 = 89.80%** (95% CI 82.23–94.36%), win share 88.00%; current jar = **73W / 26L / 1U**, decided win rate **73/99 = 73.74%** (95% CI 64.30–81.40%), win share 73.00%. Both were 100 active matches on the same map and tick cap.

| Comparison | Fresh decided | Historical decided | Delta | Fisher p (decided) | Fresh win share | Historical win share | Delta | Fisher p (win share) |
|---|---|---|---|---|---|---|---|---|
| Fresh 0.1.0 vs historical 0.1.0 | 83.67% | 89.80% | -6.13 pp | 0.2923 | 82.00% | 88.00% | -6.00 pp | 0.3222 |
| Fresh 0.1.0 vs historical current | 83.67% | 73.74% | +9.93 pp | 0.1170 | 82.00% | 73.00% | +9.00 pp | 0.1751 |
| Fresh current vs historical 0.1.0 | 72.34% | 89.80% | -17.46 pp | 0.0028 | 68.00% | 88.00% | -20.00 pp | 0.0010 |
| Fresh current vs historical current | 72.34% | 73.74% | -1.40 pp | 0.8719 | 68.00% | 73.00% | -5.00 pp | 0.5353 |

## Anomalies and failed runs

- None: 0 failed runs, 0 timed-out runs, 0 runs with errors, 0 runs with failed orders, 0 jar hash mismatches.

## Limits

- Same map as the baseline: these results do not generalize to the 12 derived bench maps used in the extended matrix.
- The current jar differs from 0.1.0 by the full Phase 3.5/3.6 changes; this is a behavioral comparison of two artifacts, not causal proof for any individual feature or scoring/economy change.
- The engine global seed is uncontrolled; the two arms are separate 100-match runs, not paired on the same engine global seed.
- Analysis is text-only from `stdout.txt` and `commander-logs/report-t*.txt`; no replay viewing and no screenshots.

## Evidence files

- `OLD_PROTOCOL_AB_RESULTS.json` — 200 per-match rows with all required fields
- `OLD_PROTOCOL_AB_ANALYSIS.json` — computed metrics, Wilson CIs, Fisher exact tests
- `dev-tests/run_old_protocol_ab.py` — runner
- `dev-tests/analyze_old_protocol_ab.py` — analysis and report generator
- `dev-tests/ab-runs-old-protocol-200/` — raw run homes, stdout, reports
