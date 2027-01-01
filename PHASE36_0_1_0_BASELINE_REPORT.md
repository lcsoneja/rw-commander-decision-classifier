# RW Commander Decision Classifier — 0.1.0 Historical Baseline

Date: 2026-12-30  
Status: **Verified historical baseline (separate from the current Phase 3.6 baseline)**  
Project root: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier`

This report adds the initial 0.1.0 artifact as a separate historical baseline. It does **not** replace the current Phase 3.6 baseline (`dist/rw-commander.jar`, SHA-256 `98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8`).

## 1. Artifact identity and source revision

| Field | Value |
|---|---|
| Mod version | `0.1.0` (`mod.toml` inside the jar) |
| Mod id | `rw-commander-classifier` |
| Entrypoint | `rwcommander.CommanderMod` |
| Original 0.1.0 artifact | `C:\Users\Leandro Soneja\Desktop\RW_Commander_Playtest\mods\units\rw-commander.jar` |
| Preserved baseline copy | `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier\dist\rw-commander-0.1.0.jar` |
| Size | **45,362,563 bytes** (43.3 MiB) |
| SHA-256 | `d1e74d752e830e86a02b7ff5d0429dac9c22165c15aa1a6337dc7c60798e4920` |
| Jar entries | **209** |
| Jar entry timestamp | 2026-12-28 21:42 (local time) |
| Distinct 0.1.0 git commit/tag | **None found** |

### Source revision limitation

- `git log --oneline --all --decorate` shows only `5436cbe` (`phase01-verified-20261227`, 2026-12-27) and `c0db8cc` (`baseline-pre-phase01`). There is no 0.1.0 tag, branch, stash, reflog entry, bundle, tarball, or zip containing the 0.1.0 source tree.
- The 0.1.0 jar was built on 2026-12-28 21:42-21:43 from an uncommitted working tree after `5436cbe`. The current working tree later gained Phase 3.5/3.6 changes, so the exact 0.1.0 source cannot be reconstructed from git. The preserved jar is therefore the authoritative 0.1.0 artifact.
- `ARCHITECTURE_0.1.0.md` (dated 2026-12-28) records the same size (`45,362,563` bytes), entry count (`209`), and SHA-256 (`d1e74d...4920`). At that time it listed the built jar as `dist/rw-commander.jar`; that path was later overwritten by the Phase 3.6 artifact. The playtest jar preserved the original 0.1.0 bytes, which were copied without modification.

Commands used to preserve and verify the artifact:

```bash
cp -p "$HOME/Desktop/RW_Commander_Playtest/mods/units/rw-commander.jar" \
      "$HOME/Desktop/RW_Commander_DecisionClassifier/dist/rw-commander-0.1.0.jar"
sha256sum "$HOME/Desktop/RW_Commander_Playtest/mods/units/rw-commander.jar" \
          "$HOME/Desktop/RW_Commander_DecisionClassifier/dist/rw-commander-0.1.0.jar" \
          "$HOME/Desktop/RW_Commander_DecisionClassifier/dist/rw-commander.jar"
```

The original playtest jar and the current frozen jar remained unchanged after the run:
- playtest jar: `d1e74d752e830e86a02b7ff5d0429dac9c22165c15aa1a6337dc7c60798e4920`
- preserved 0.1.0 copy: `d1e74d752e830e86a02b7ff5d0429dac9c22165c15aa1a6337dc7c60798e4920`
- current Phase 3.6 jar: `98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8`

## 2. Verification that 0.1.0 runs

The 0.1.0 jar was run under the same existing headless runner and settings as the current Phase 3.6 baseline. It did not need to be rebuilt (no distinct 0.1.0 source revision exists to rebuild from).

Runner command (identical settings to the Phase 3.6 baseline command recorded in the batch JSONs, with only the jar path and output directory changed):

```text
tools\jdk-25.0.5.1+2\bin\java.exe -Drwx.headless.turbo=true \
  -Dlaunch.dir="C:/Users/Leandro Soneja/Desktop/RW_Commander_DecisionClassifier/dev-tests/ab-runs-0.1.0/bench-kingmiddle-0.1.0-t1-active-s20270001" \
  -Drwx.assetsDir="C:/Users/Leandro Soneja/Desktop/RW_Commander_DecisionClassifier/test-assets" \
  -Drwcommander.targetTeam=1 -Drwcommander.observeOnly=false \
  -Drwcommander.team1.rng_seed=20270001 -Drwcommander.tickIntervalTicks=480 \
  -cp "C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier\rwx\desktop\build\compose\jars\RWX-windows-x64-1.2.1.jar" \
  io.github.rwx.DesktopMain --headless \
  --map=maps/skirmish/[p3]King of the Middle_spectator_1v1 (2AI).tmx --ticks=36000
```

Verified on all 100 runs:
- exit code `0` on all 100/100 runs;
- journal and report present on all runs;
- `init v0.1.0` in the mod log;
- `models=ready` (both bundled ONNX focus models);
- `error count: 0` and `orders failed: 0` on all runs;
- SHA-256 verified before and after the batch.

### Compatible probes

The probes were compiled against `dist/rw-commander-0.1.0.jar` and run with that jar first on the classpath. Six behavior probes passed **178/178 checks**:

| Probe | Result |
|---|---:|
| `CommandAuthorityProbe` | 13/13 |
| `CommanderLogicProbe` | 33/33 |
| `TargetTeam2ScopeProbe` | 4/4 |
| `TeamShareProbe` | 27/27 |
| `Phase1Probe` | 21/21 |
| `Milestone1Probe` | 80/80 |

Other probes that compile against 0.1.0 (`ArchitectureFixesProbe`, `MemoryProbe`, `OnnxProbe`, `RuntimeStatProbe`) are not counted as 0.1.0 behavior evidence because they inspect the current source tree/TSV or require special model/soak arguments. The six probes below do **not** compile against 0.1.0 because the corresponding classes or method signatures were added later:
- `Phase1FixesProbe`, `Phase3Probe` — `Validator.validate` signature changed;
- `Phase35Probe` — `rwcommander.engine.DecisionScoring` absent;
- `Phase36Probe`, `Phase37EquivalenceProbe`, `Phase37IncomeFirstProbe` — `rwcommander.engine.EconomyQuality` absent.

### Missing metrics / incompatible paths

0.1.0 predates Phase 3.5/3.6. Its jar has no `ScoringConfig`, `EconomyQuality`, `DecisionScoring`, or `FeatureFlags` classes, and the following are consequently unavailable for 0.1.0:
- the `policy:` line and scoring-policy verification used by the Phase 3.6/3.7 candidates;
- the journal `economy` object (economy quality, reserve-blocked/deferred metrics, HOLD-after-deferral analysis);
- the Phase 3.5/3.6/3.7 probe and regression paths.

All metrics reported below (outcome, decisions, L1_HOLD, L2 hold, duration, failed orders, errors) were available and produced normally by 0.1.0.

## 3. Protocol and commands

Exactly the same comparison protocol as the current Phase 3.6 baseline:
- 50 seeds: `20270001`-`20270050`
- both target teams (`targetTeam=1` and `targetTeam=2`)
- 100 active matches (`observeOnly=false`)
- map: `[p3]King of the Middle_spectator_1v1 (2AI).tmx`
- 36,000-tick cap, tick interval 480
- Impossible difficulty preferences (`impossible_prefs()` text from `dev-tests/run_ab.py`, identical to the Phase 3.6 baseline)
- same headless runner and game jar (`RWX-windows-x64-1.2.1.jar`, `DesktopMain --headless`)

Commands:

```bash
cd "$HOME/Desktop/RW_Commander_DecisionClassifier"
python dev-tests/run_0_1_0_baseline.py --workers 6
python dev-tests/analyze_0_1_0_baseline.py
```

## 4. Results and comparison with the current Phase 3.6 baseline

| Metric | 0.1.0 (historical) | Phase 3.6 (current baseline) | Delta (0.1.0 - 3.6) |
|---|---:|---:|---:|
| W / L / U | **88 / 10 / 2** | **73 / 26 / 1** | — |
| Decided win rate | **88/98 = 89.80%** | **73/99 = 73.74%** | **+16.06 pp** |
| Decided win rate 95% Wilson CI | 82.23–94.36% | 64.30–81.40% | — |
| Win share (W/100) | **88.00%** | **73.00%** | **+15.00 pp** |
| Win share 95% Wilson CI | 80.19–93.00% | 63.57–80.73% | — |
| Total decisions | 1,560 | 2,005 | -445 |
| L1_HOLD | 283 / 1,560 = **18.14%** | 491 / 2,005 = **24.49%** | **-6.35 pp** |
| L2 hold | 145 / 1,560 = **9.29%** | 168 / 2,005 = **8.38%** | +0.92 pp |
| Mean duration (ticks) | **7,323.5** | **9,404.4** | -2,080.9 |
| Failed orders / errors | **0 / 0** | **0 / 0** | — |
| By target team | T1 45W/3L/2U; T2 43W/7L/0U | T1 37W/13L/0U; T2 36W/13L/1U | — |

Statistical comparison:
- Decided win rate (88/98 vs 73/99): Fisher exact two-sided **p = 0.0052**
- Win share (88/100 vs 73/100): Fisher exact two-sided **p = 0.0118**
- Mean duration (ticks): Mann-Whitney two-sided **p = 4.67e-10**
- Both arms had **0 failed orders and 0 errors**.

### Interpretation

The preserved 0.1.0 artifact performed better than the current Phase 3.6 baseline on this protocol: higher decided win rate (+16.06 pp), higher win share (+15.00 pp), lower L1_HOLD (-6.35 pp), and shorter mean matches (-2,080.9 ticks). L2 hold was slightly higher (+0.92 pp). This is a descriptive comparison of two distinct artifacts, not causal proof that any individual Phase 3.5/3.6 change caused the difference; the artifacts differ by the entire Phase 3.5 and Phase 3.6 scoring/economy work, and 0.1.0 lacks those features entirely. No model or source file was modified to produce this baseline.

## 5. Evidence files

- `PHASE36_0_1_0_BASELINE_RESULTS.json` — all 100 run summaries, jar hash, seeds, map, and command per run
- `PHASE36_0_1_0_BASELINE_ANALYSIS.json` — computed metrics, Wilson CIs, Fisher/Mann-Whitney comparisons
- `PHASE36_0_1_0_BASELINE_PROBES.txt` — six compatible probe outputs (178/178 checks)
- `PHASE36_0_1_0_PROBE_COMPATIBILITY.txt` — probe compile matrix against 0.1.0
- `dev-tests/ab-runs-0.1.0/` — raw run homes, journals, reports, and console logs
- `dev-tests/ab-runs-0.1.0-run.txt` — batch progress log
- `dev-tests/run_0_1_0_baseline.py`, `dev-tests/analyze_0_1_0_baseline.py` — runner and analysis scripts
- `PHASE36_REGRESSION_REPORT.md` — baseline table updated with the 0.1.0 historical row
