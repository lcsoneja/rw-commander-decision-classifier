# Adaptive Commander Layer — Approved Plan and Execution Record

Created: 2027-01-01

This document records the approved plan for the local, no-training adaptive
team-layer commander on top of the 0.1.0 baseline, and the implementation up to
the six-cell orthogonal smoke.

## 1. Constraints and definitions

- **Local only, no training.** The adaptive layer is a small Bayesian bandit
  running inside the mod JVM. No model is trained, no GPU is used, and no new
  model file is added. Total mod size stays far below 1 GB.
- **Fog-legal.** It reads only the fields already present in
  `ObservationSnapshot` (own units, own buildings, base HP, explored tiles).
  It never reads enemy hidden state, map files, or engine internals.
- **Baseline.** `dist/rw-commander-0.1.0.jar`
  (SHA-256 `d1e74d752e830e86a02b7ff5d0429dac9c22165c15aa1a6337dc7c60798e4920`)
  is the authoritative 0.1.0 baseline.
  `dist/rw-commander-phase36.jar` preserves the Phase 3.6 jar
  (`98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8`).
  `dist/rw-commander.jar` is restored to 0.1.0.
- **Rollback.** Setting `adaptiveEnabled=false` (properties or
  `-Drwcommander.adaptiveEnabled=false`) must make the adaptive layer a strict
  no-op: zero RNG draws, zero updates, adapted scores exactly equal baseline
  scores, and no adaptive log records. Restoring the 0.1.0 jar is the
  independent rollback path.
- **Utilities only.** The bandit biases the five team-layer utilities already
  produced by 0.1.0; it does not change fog, visibility, map logic, the game
  engine, or the individual-unit layer.
- **Map flexibility.** The classifier does not depend on Area Control or on a
  specific map. Area Control is enabled in the benchmark only because the
  written protocol says so; the eight official maps contain no control zones,
  so it is expected to be inert.

## 2. Adaptive algorithm (implemented)

Source: `rw-commander-adaptive/src/rwcommander/engine/AdaptiveTeamBandit.java`

- **Arms (5):** the `TeamDirective.ALL` team-layer directives.
- **Score:** `finalScores[a] = baselineScores[a] + adaptiveScale * clip(sample_a, -1, 1)`
  with `adaptiveScale = 0.15`.
- **Default algorithm:** Thompson sampling over Gaussian posterior
  (`mean=0`, `variance=priorSd^2=0.25`). Optional `adaptiveAlgorithm=ucb` with
  `UCB_C = 0.5`.
- **Reward:** for two consecutive free decisions,
  `reward = phi(t+1) - phi(t)`; at match end the pending reward adds
  `terminalToPhi - pendingPhi + terminalBonus`, where
  `terminalBonus = +1` on win, `-1` on loss, `0` otherwise.
- **`phi` (bounded 0..1):**
  `0.45 * clamp01(ownCombatPower/300) + 0.25 * clamp01(baseHpFraction) + 0.20 * exploredFraction + 0.10 * clamp01(ownBuildings/10)`.
- **Update:** only for free decisions. Posterior precision update with
  `obsSd = 0.5`, `discount = 0.98`:
  `precision' = discount * precision + 1/obsSd^2`,
  `mean' = (discount*precision*mean + (1/obsSd^2)*reward) / precision'`.
- **Seeding:** per match and team from `archRandomSeed` (default 20261226),
  `targetTeam`, and fixed salts. Reset per match by default
  (`adaptiveResetPerMatch=true`).
- **Free-decision exclusions (no sampling, no RNG, no update):**
  `emergency_override`, `catastrophic_pivot_override`, `shared_follower`
  (2v2/3v3 team-share followers), `disabled_after_faults`, `fault`, and
  `disabled`.
- **Fault handling and circuit breaker:** any exception or non-finite
  score/reward falls back to baseline scores; after
  `adaptiveMaxConsecutiveFaults = 2` consecutive faults the adaptive layer is
  disabled for the rest of the match and the 0.1.0 decision path continues.
- **Logging:** every adaptive decision is written as a JSONL record
  (`record: "adaptive"` or `"adaptive_fallback"`) in the existing architecture
  journal, and a `record: "adaptive_summary"` is written at match end. Fields
  include tick, team, leaderTeam, free/freeReason, inForceArm, baseline/sampled/
  bonus/adapted scores, chosenBaseline/chosenAdaptive/effectiveDirective,
  fallback/reason, reward components, updates, per-arm n/mean/variance,
  cumulativeReward, and skip counts.
- **Unit probes:**
  - `rw-commander-adaptive/probe/AdaptiveBanditProbe.java` covers disabled
    no-op, skip reasons, reward/update correctness, NaN fault fallback,
    circuit breaker, determinism/reset, UCB, and terminal summary.
    Result: `ADAPTIVE_PROBE_OK checks=92`.
  - `rw-commander-adaptive/probe/AttackFeasibilityProbe.java` covers the
    mobile/static enemy power split, the attack and L1 engage gates, and the
    new journal fields. Result: `ATTACK_FEASIBILITY_PROBE_OK checks=23`.

## 3. Candidate artifacts

- **0.1.0 baseline (preserved):** `dist/rw-commander.jar` and
  `dist/rw-commander-0.1.0.jar`, size 45,362,563 bytes, SHA-256
  `d1e74d752e830e86a02b7ff5d0429dac9c22165c15aa1a6337dc7c60798e4920`.
- **0.1.0 attack-feasibility fix:** `dist/rw-commander-0.1.0-fixed.jar`,
  size 45,360,105 bytes, SHA-256
  `d2b727d99ded5fdb2e013ee48c5f1e290bdbda08ea27b3ffa2937c825d280a14`,
  built by `rw-commander-adaptive/build_fixed_baseline_jar.py`. Replaces only
  `DecisionJournal`, `Layer1Controller`, `ObservationSnapshot`,
  `OptionGenerator`, and their inner classes; `mod.toml` is
  `version = "0.1.0-fixed"`.
- **Adaptive candidate:** `dist/rw-commander-adaptive.jar`, size 45,371,911
  bytes, SHA-256
  `609652b6ffc4a9e0b88df00d0f3d3e8d0dc8bb5f474006821853ccb94bfd30c7`,
  built by `rw-commander-adaptive/build_adaptive_jar.py`. Built from the
  0.1.0 jar by replacing the fixed base classes above plus:
  `CommanderConfig`, `CommanderMod`, `PerformanceReport`,
  `engine/CommanderArchitecture`, `engine/Layer2Controller`, and adding
  `engine/AdaptiveTeamBandit` (plus `$Result`).
- `mod.toml` keeps the same mod id and display name; the adaptive jar is
  `version = "0.1.0-adaptive"`. Rebuilding either jar is byte-identical
  (fixed zip timestamps).
- The candidate also writes the adaptive summary on non-terminal exit
  (`writeExitReport` -> `finishAdaptiveMatch(lastSnap, false, false)`), so
  tick-limit / unknown runs still produce a complete summary.
- The play-test jar
  `Desktop/RW_Commander_Playtest/mods/units/rw-commander.jar` is left at
  0.1.0 and is not modified by the smoke or benchmark.
- The pre-fix adaptive jar (SHA-256
  `4823bc3e18d2e6a363718d71c1f21977597ae3015215e24dd0853faae476f448`) is the
  artifact behind the historical smoke/36k evidence in
  `ADAPTIVE_SMOKE_REPORT.md`; it was replaced by the fixed candidate.

## 4. New official benchmark protocol

- **Matrix:** 5 mods × 8 maps × 2 target teams × 3 seeds = **240 matches**.
- **Mods:** `no-mod` (classifier only), `EK`
  (`2749712324`, `EK_Definitive_Edition_2026h59`), `AVP` (`1521492146`,
  `AVP 1.4.1`), `ChaosRust` (`1677062363`,
  `WarRust "Chaos & Order" 1.6.4`), `RoN2` (`3752653849`,
  `Pride of Nations 2`).
- **8 maps:** the four 1v1 and four 2v2 benchmark maps:
  - 1v1: `[p2]Lake (2p).tmx`, `[p2]Small_Island (2p).tmx`,
    `[p2]Volcano Duel (2p).tmx`, `[p2]Hills_(2p)_[By Tstis & KPSS].tmx`
  - 2v2: `[p4]Ice Lake (4p) [by hxyy].tmx`, `[p4]Islands (4p).tmx`,
    `[p4]Lava Vortex (4p).tmx`, `[p4]Circle Control (4p).tmx`
- **Teams and seeds:** target team 1 and 2; seeds `20270001`, `20270002`,
  `20270003`.
- **Settings:** 6 workers, 36,000 ticks, tick interval 480, Impossible,
  `observeOnly=false`, Area Control enabled for every match, classifier active.
- **Replays:** recording is off by default; exactly 5 official sample runs are
  capped to record replays. The six-cell smoke records all six.
- **Map gate (before the 240):** one built-in-AI-only match on each of the 8
  maps, no classifier loaded, 36,000 ticks, seed `20270001`, 6 workers, Area
  Control enabled. If any map cannot finish with a win/loss, stop and report;
  do not silently replace the map.
- **Reporting:** report W/L/U counts and Wilson 95% CIs, not only percentages.
  With `n = 48` matches per mod the power is modest, so the report must state
  that limitation.

## 5. Six-cell orthogonal smoke (not a win-rate test)

Purpose: verify that the adaptive code runs in the real game, logs every
decision and reward, updates only on free decisions, handles followers and
RoN2, and records replays. All six cells use seed `20270001`, 9,600 ticks,
tick interval 480, Impossible, `observeOnly=false`, Area Control enabled, and
record a replay. Outcome is reported but is not used to estimate win rate.

| Cell | Jar | External mod | Map / formation | Target team | What it isolates |
|---|---|---|---|---|---|
| 1 | 0.1.0 baseline | none | `[p2]Lake (2p).tmx` / 1v1 | 1 | Baseline rollback reference; no adaptive layer exists |
| 2 | adaptive candidate | none | `[p2]Lake (2p).tmx` / 1v1 | 1 | Explicit rollback: `adaptiveEnabled=false`, must be a no-op |
| 3 | adaptive candidate | none | `[p2]Lake (2p).tmx` / 1v1 | 1 | Adaptive enabled, single commander: free decisions, reward, updates, summary |
| 4 | adaptive candidate | none | `[p4]Islands (4p).tmx` / 2v2 | 1 | Team-share leader/follower: followers skip adaptive, leader updates |
| 5 | adaptive candidate | EK (`2749712324`) | `[p2]Volcano Duel (2p).tmx` / 1v1 | 1 | External mod + adaptive compatibility |
| 6 | adaptive candidate | RoN2 (`3752653849`) | `[p6]Crossing (6p).tmx` / 3v3 | 1 | RoN2 + three commanded teams (leader/followers) |

### Smoke pass criteria

1. Every run exits cleanly with no log error lines, zero report error count,
   and zero failed orders.
2. Every run has journals and reports for every commanded team.
3. Cell 1 has no adaptive records. Cell 2 has zero adaptive decision records
   (adaptive disabled is a no-op; its journal/architecture files still exist).
4. Cell 3 has adaptive records with `free=true`, at least one
   `rewardApplied=true` record, `updates >= 1`, `fallbacks=0`, and an
   `adaptive_summary` with `disabledForMatch=false`.
5. Cell 4 has both free records (leader) and `freeReason="shared_follower"`
   records (follower), with follower records producing no updates.
6. Cells 5 and 6 have adaptive records and a summary; cell 6 has three
   commanded teams and at least one follower skip.
7. All six replay files exist and are non-empty, and the log shows replay
   recording started and stopped.
8. The adaptive jar is verified by SHA-256 before every launch.

## 6. Execution status

- [x] Restore `dist/rw-commander.jar` to 0.1.0; preserve Phase 3.6 jar.
- [x] Adaptive bandit implementation and 0.1.0-path integration.
- [x] Candidate jar built with deterministic build (see below).
- [x] Unit probe passes after the final rebuild
      (`ADAPTIVE_PROBE_OK checks=92`).
- [x] Six-cell orthogonal smoke with replays: **PASS 6/6**
      (`ADAPTIVE_SMOKE_RESULTS.json`, `ADAPTIVE_SMOKE_REPORT.md`,
      `dev-tests/smoke-orthogonal-runs/`, 25.316 s wall time).
      All six outcomes were `U` (tick limit, not a win-rate test).
      - Cell 1 baseline 0.1.0: 0 adaptive records.
      - Cell 2 candidate `adaptiveEnabled=false`: 0 adaptive records (no-op).
      - Cell 3 adaptive 1v1: 20 adaptive records (20 free), 20 updates,
        0 fallbacks, 1 summary; 19 in-decision rewards plus terminal update
        on exit.
      - Cell 4 adaptive 2v2: team 1 leader 20 free records / 20 updates;
        team 3 follower 20 `shared_follower` records, 0 updates; 0 fallbacks.
      - Cell 5 adaptive + EK 1v1: 21 total decisions, 20 adaptive records
        (20 free), 20 updates, 0 fallbacks; observed active mods include EK.
        The 1 extra decision was a non-Layer2 emergency/L1-only trigger.
      - Cell 6 adaptive + RoN2 3v3: 60 total decisions and 60 adaptive
        records; team 1 leader 20 free records / 20 updates; teams 3 and 5
        followers 20 `shared_follower` each, 0 updates; 3 summaries;
        0 fallbacks.
      - Some cells have extra decisions beyond the adaptive records when the
        emergency timer triggers a decision while Layer 2 `shouldRun` does
        not run; the decision journal records every decision, and adaptive
        records cover every Layer 2 decision on which the adaptive layer was
        consulted.
      - All six replays exist and are non-empty; all runs have 0 report errors,
        0 failed orders, and 0 log error lines.
      - No second model worker was needed for the smoke: it is a deterministic
        harness run driven by one Python process with six concurrent game
        subprocesses.
- [x] Attack-feasibility input fix + journal fields implemented on the
      0.1.0 line; `rw-commander-0.1.0-fixed.jar` and
      `rw-commander-adaptive.jar` rebuilt.
- [x] Unit probes pass after the rebuild:
      `ADAPTIVE_PROBE_OK checks=92` and
      `ATTACK_FEASIBILITY_PROBE_OK checks=23`.
- [ ] Six-cell 36,000-tick canary for the fixed baseline and fixed adaptive
      jar (not run yet; next step).
- [ ] Map gate on the 8 official maps (not run yet).
- [ ] 240-match official benchmark (not run yet).

## 7. Reproduction commands

```
# Recompile the adaptive classes against the 0.1.0 jar
cd "$HOME/Desktop/RW_Commander_DecisionClassifier"
JDK=tools/jdk-25.0.5.1+2
CP="dist/rw-commander-0.1.0.jar;rwx/mod-api/build/libs/mod-api-1.2.1.jar;libs/onnxruntime-1.32.0.jar;rwx/desktop/build/compose/jars/RWX-windows-x64-1.2.1.jar"
"$JDK/bin/javac" -encoding UTF-8 -cp "$CP" -d rw-commander-adaptive/build/classes \
  $(find rw-commander-adaptive/src -name '*.java')

# Run the unit probes
"$JDK/bin/javac" -encoding UTF-8 \
  -cp "rw-commander-adaptive/build/classes;$CP" \
  -d rw-commander-adaptive/build/probe \
  rw-commander-adaptive/probe/AdaptiveBanditProbe.java \
  rw-commander-adaptive/probe/AttackFeasibilityProbe.java
"$JDK/bin/java" -cp "rw-commander-adaptive/build/probe;rw-commander-adaptive/build/classes;$CP" \
  rwcommander.engine.AdaptiveBanditProbe
"$JDK/bin/java" -cp "rw-commander-adaptive/build/probe;rw-commander-adaptive/build/classes;$CP" \
  rwcommander.AttackFeasibilityProbe rw-commander-mod/assets/mechanics-stats.tsv

# Repackage the fixed 0.1.0 baseline and the adaptive candidate
python rw-commander-adaptive/build_fixed_baseline_jar.py
python rw-commander-adaptive/build_adaptive_jar.py

# Run the six-cell smoke
python dev-tests/run_orthogonal_smoke.py
```
