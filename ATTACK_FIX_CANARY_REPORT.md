# Adaptive Commander — Attack-Feasibility Fix Six-Cell 36,000-Tick Canary

Generated: 2027-01-01T02:38:33Z

This is a **coding/mechanics smoke**, not a win-rate test. All six
cells use seed `20270001`, 36,000 ticks, tick interval 480,
Impossible, `observeOnly=false`, Area Control enabled, and replay
recording enabled.

**Overall: PASS** (6 passed, 0 failed; total wall time 221.65 s).

## Results

| Cell | Jar | Mod | Map / formation | Outcome | Decisions | Adaptive records | Free / forced | Updates | Fallbacks | Replay | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|
| cell1-baseline-0.1.0 | 0.1.0 | no-mod | [p2]Lake (2p).tmx / 1v1 | U | 76 | 0 | 0 / 0 | 0 | 0 | yes (126815 bytes) | PASS |
| cell2-adaptive-disabled-rollback | adaptive | no-mod | [p2]Lake (2p).tmx / 1v1 | U | 79 | 0 | 0 / 0 | 0 | 0 | yes (121460 bytes) | PASS |
| cell3-adaptive-enabled-1v1 | adaptive | no-mod | [p2]Lake (2p).tmx / 1v1 | U | 81 | 75 | 75 / 0 | 74 | 0 | yes (118457 bytes) | PASS |
| cell4-adaptive-2v2-follower | adaptive | no-mod | [p4]Islands (4p).tmx / 2v2 | U | 153 | 150 | 74 / 76 | 73 | 0 | yes (180501 bytes) | PASS |
| cell5-adaptive-ek-1v1 | adaptive | EK | [p2]Volcano Duel (2p).tmx / 1v1 | U | 83 | 75 | 75 / 0 | 74 | 0 | yes (118357 bytes) | PASS |
| cell6-adaptive-ron2-3v3 | adaptive | RoN2 | [p6]Crossing (6p).tmx / 3v3 | U | 226 | 225 | 75 / 150 | 74 | 0 | yes (568144 bytes) | PASS |

## Per-cell adaptive details

### cell1-baseline-0.1.0

- Purpose: 0.1.0 baseline reference; no adaptive layer exists
- Jar: `dist/rw-commander-0.1.0-fixed.jar` SHA-256 `d2b727d99ded5fdb2e013ee48c5f1e290bdbda08ea27b3ffa2937c825d280a14`
- Commands: target team 1, commanded teams [1]
- Active mods observed: ['Area Control', 'RW Commander Decision Classifier']
- Outcome: U — undefined (not all opponent teams defeated / no terminal winner) (terminal tick None, stopped tick 35998)
- Decisions: 76; report errors: 0; failed orders: 0; log error lines: 0
- Replay: `dev-tests/smoke-orthogonal-36k-attackfix-runs/cell1-baseline-0.1.0/replays/cell1-baseline-0.1.0.replay` (126815 bytes); started log: `cell1-baseline-0.1.0.replay`; stopped log: `cell1-baseline-0.1.0.replay`
- Attack feasibility: 22 of 76 decisions had a feasible attack option; attacks chosen: 1; zero-enemy-mobile decisions: 10; own-to-enemy-mobile ratio range: 0.3922-1.9186 (mobile > 0 only); max own combat power: 8250.0; max visible enemy mobile: 8200.0; max visible enemy static: 13900.0
- Adaptive records: 0; fallback records: 0; summaries: 0; free reasons: {}

### cell2-adaptive-disabled-rollback

- Purpose: candidate jar with adaptiveEnabled=false is a strict no-op
- Jar: `dist/rw-commander-adaptive.jar` SHA-256 `609652b6ffc4a9e0b88df00d0f3d3e8d0dc8bb5f474006821853ccb94bfd30c7`
- Commands: target team 1, commanded teams [1]
- Active mods observed: ['Area Control', 'RW Commander Decision Classifier']
- Outcome: U — undefined (not all opponent teams defeated / no terminal winner) (terminal tick None, stopped tick 35999)
- Decisions: 79; report errors: 0; failed orders: 0; log error lines: 0
- Replay: `dev-tests/smoke-orthogonal-36k-attackfix-runs/cell2-adaptive-disabled-rollback/replays/cell2-adaptive-disabled-rollback.replay` (121460 bytes); started log: `cell2-adaptive-disabled-rollback.replay`; stopped log: `cell2-adaptive-disabled-rollback.replay`
- Attack feasibility: 31 of 79 decisions had a feasible attack option; attacks chosen: 1; zero-enemy-mobile decisions: 8; own-to-enemy-mobile ratio range: 0.1759-1.2422 (mobile > 0 only); max own combat power: 8200.0; max visible enemy mobile: 7800.0; max visible enemy static: 19300.0
- Adaptive records: 0; fallback records: 0; summaries: 0; free reasons: {}

### cell3-adaptive-enabled-1v1

- Purpose: adaptive enabled single commander: free decisions, reward, updates, summary
- Jar: `dist/rw-commander-adaptive.jar` SHA-256 `609652b6ffc4a9e0b88df00d0f3d3e8d0dc8bb5f474006821853ccb94bfd30c7`
- Commands: target team 1, commanded teams [1]
- Active mods observed: ['Area Control', 'RW Commander Decision Classifier']
- Outcome: U — undefined (not all opponent teams defeated / no terminal winner) (terminal tick None, stopped tick 35999)
- Decisions: 81; report errors: 0; failed orders: 0; log error lines: 0
- Replay: `dev-tests/smoke-orthogonal-36k-attackfix-runs/cell3-adaptive-enabled-1v1/replays/cell3-adaptive-enabled-1v1.replay` (118457 bytes); started log: `cell3-adaptive-enabled-1v1.replay`; stopped log: `cell3-adaptive-enabled-1v1.replay`
- Attack feasibility: 23 of 81 decisions had a feasible attack option; attacks chosen: 9; zero-enemy-mobile decisions: 9; own-to-enemy-mobile ratio range: 0.3303-0.9783 (mobile > 0 only); max own combat power: 8150.0; max visible enemy mobile: 12000.0; max visible enemy static: 19200.0
- Adaptive records: 75; fallback records: 0; summaries: 1; free reasons: {'free': 75}
  - Team 1: records=75, free=75, forced=0, rewardApplied=74, maxUpdates=74, fallbacks=0, freeReasons={'free': 75}, sharedFollowerWithUpdates=0, sharedFollowerWithRewardApplied=0
  - Summary team 1: outcome=unknown, algorithm=thompson, decideCalls=75, freeDecisions=75, forcedDecisions=0, updates=75, fallbacks=0, skipEmergency=0, skipPivot=0, skipFollower=0, disabledForMatch=False, cumulativeReward=0.54, terminalRewardApplied=True, n=[40, 16, 0, 0, 19]

### cell4-adaptive-2v2-follower

- Purpose: 2v2 team share: leader adapts, follower logs shared_follower without updates
- Jar: `dist/rw-commander-adaptive.jar` SHA-256 `609652b6ffc4a9e0b88df00d0f3d3e8d0dc8bb5f474006821853ccb94bfd30c7`
- Commands: target team 1, commanded teams [1, 3]
- Active mods observed: ['Area Control', 'RW Commander Decision Classifier']
- Outcome: U — undefined (not all opponent teams defeated / no terminal winner) (terminal tick None, stopped tick 35999)
- Decisions: 153; report errors: 0; failed orders: 0; log error lines: 0
- Replay: `dev-tests/smoke-orthogonal-36k-attackfix-runs/cell4-adaptive-2v2-follower/replays/cell4-adaptive-2v2-follower.replay` (180501 bytes); started log: `cell4-adaptive-2v2-follower.replay`; stopped log: `cell4-adaptive-2v2-follower.replay`
- Attack feasibility: 0 of 153 decisions had a feasible attack option; attacks chosen: 0; zero-enemy-mobile decisions: 14; own-to-enemy-mobile ratio range: 0.0-0.6905 (mobile > 0 only); max own combat power: 9100.0; max visible enemy mobile: 18450.0; max visible enemy static: 24200.0
- Adaptive records: 150; fallback records: 0; summaries: 2; free reasons: {'free': 74, 'catastrophic_pivot_override': 1, 'shared_follower': 75}
  - Team 1: records=75, free=74, forced=1, rewardApplied=73, maxUpdates=73, fallbacks=0, freeReasons={'free': 74, 'catastrophic_pivot_override': 1}, sharedFollowerWithUpdates=0, sharedFollowerWithRewardApplied=0
  - Team 3: records=75, free=0, forced=75, rewardApplied=0, maxUpdates=0, fallbacks=0, freeReasons={'shared_follower': 75}, sharedFollowerWithUpdates=0, sharedFollowerWithRewardApplied=0
  - Summary team 1: outcome=unknown, algorithm=thompson, decideCalls=75, freeDecisions=74, forcedDecisions=1, updates=74, fallbacks=0, skipEmergency=0, skipPivot=1, skipFollower=0, disabledForMatch=False, cumulativeReward=0.5, terminalRewardApplied=True, n=[26, 2, 0, 0, 46]
  - Summary team 3: outcome=unknown, algorithm=thompson, decideCalls=75, freeDecisions=0, forcedDecisions=75, updates=0, fallbacks=0, skipEmergency=0, skipPivot=0, skipFollower=75, disabledForMatch=False, cumulativeReward=0.0, terminalRewardApplied=False, n=[0, 0, 0, 0, 0]

### cell5-adaptive-ek-1v1

- Purpose: external mod EK compatibility with adaptive layer
- Jar: `dist/rw-commander-adaptive.jar` SHA-256 `609652b6ffc4a9e0b88df00d0f3d3e8d0dc8bb5f474006821853ccb94bfd30c7`
- Commands: target team 1, commanded teams [1]
- Active mods observed: ['Area Control', 'EK_Definitive_Edition_2026h59', 'RW Commander Decision Classifier']
- Outcome: U — undefined (not all opponent teams defeated / no terminal winner) (terminal tick None, stopped tick 35999)
- Decisions: 83; report errors: 0; failed orders: 0; log error lines: 0
- Replay: `dev-tests/smoke-orthogonal-36k-attackfix-runs/cell5-adaptive-ek-1v1/replays/cell5-adaptive-ek-1v1.replay` (118357 bytes); started log: `cell5-adaptive-ek-1v1.replay`; stopped log: `cell5-adaptive-ek-1v1.replay`
- Attack feasibility: 21 of 83 decisions had a feasible attack option; attacks chosen: 1; zero-enemy-mobile decisions: 7; own-to-enemy-mobile ratio range: 0.0-1.3478 (mobile > 0 only); max own combat power: 8250.0; max visible enemy mobile: 10200.0; max visible enemy static: 22500.0
- Adaptive records: 75; fallback records: 0; summaries: 1; free reasons: {'free': 75}
  - Team 1: records=75, free=75, forced=0, rewardApplied=74, maxUpdates=74, fallbacks=0, freeReasons={'free': 75}, sharedFollowerWithUpdates=0, sharedFollowerWithRewardApplied=0
  - Summary team 1: outcome=unknown, algorithm=thompson, decideCalls=75, freeDecisions=75, forcedDecisions=0, updates=75, fallbacks=0, skipEmergency=0, skipPivot=0, skipFollower=0, disabledForMatch=False, cumulativeReward=0.54, terminalRewardApplied=True, n=[8, 18, 30, 0, 19]

### cell6-adaptive-ron2-3v3

- Purpose: RoN2 mod and 3v3 team share: three commanded teams, leader/followers
- Jar: `dist/rw-commander-adaptive.jar` SHA-256 `609652b6ffc4a9e0b88df00d0f3d3e8d0dc8bb5f474006821853ccb94bfd30c7`
- Commands: target team 1, commanded teams [1, 3, 5]
- Active mods observed: ['Area Control', 'Pride of Nations 2', 'RW Commander Decision Classifier']
- Outcome: U — undefined (not all opponent teams defeated / no terminal winner) (terminal tick None, stopped tick 35979)
- Decisions: 226; report errors: 0; failed orders: 0; log error lines: 0
- Replay: `dev-tests/smoke-orthogonal-36k-attackfix-runs/cell6-adaptive-ron2-3v3/replays/cell6-adaptive-ron2-3v3.replay` (568144 bytes); started log: `cell6-adaptive-ron2-3v3.replay`; stopped log: `cell6-adaptive-ron2-3v3.replay`
- Attack feasibility: 98 of 226 decisions had a feasible attack option; attacks chosen: 47; zero-enemy-mobile decisions: 0; own-to-enemy-mobile ratio range: 0.0833-3.4667 (mobile > 0 only); max own combat power: 2600.0; max visible enemy mobile: 2800.0; max visible enemy static: 4450.0
- Adaptive records: 225; fallback records: 0; summaries: 3; free reasons: {'free': 75, 'shared_follower': 141, 'catastrophic_pivot_override': 9}
  - Team 1: records=75, free=75, forced=0, rewardApplied=74, maxUpdates=74, fallbacks=0, freeReasons={'free': 75}, sharedFollowerWithUpdates=0, sharedFollowerWithRewardApplied=0
  - Team 3: records=75, free=0, forced=75, rewardApplied=0, maxUpdates=0, fallbacks=0, freeReasons={'shared_follower': 66, 'catastrophic_pivot_override': 9}, sharedFollowerWithUpdates=0, sharedFollowerWithRewardApplied=0
  - Team 5: records=75, free=0, forced=75, rewardApplied=0, maxUpdates=0, fallbacks=0, freeReasons={'shared_follower': 75}, sharedFollowerWithUpdates=0, sharedFollowerWithRewardApplied=0
  - Summary team 1: outcome=unknown, algorithm=thompson, decideCalls=75, freeDecisions=75, forcedDecisions=0, updates=75, fallbacks=0, skipEmergency=0, skipPivot=0, skipFollower=0, disabledForMatch=False, cumulativeReward=0.09, terminalRewardApplied=True, n=[75, 0, 0, 0, 0]
  - Summary team 3: outcome=unknown, algorithm=thompson, decideCalls=75, freeDecisions=0, forcedDecisions=75, updates=0, fallbacks=0, skipEmergency=0, skipPivot=9, skipFollower=66, disabledForMatch=False, cumulativeReward=0.0, terminalRewardApplied=False, n=[0, 0, 0, 0, 0]
  - Summary team 5: outcome=unknown, algorithm=thompson, decideCalls=75, freeDecisions=0, forcedDecisions=75, updates=0, fallbacks=0, skipEmergency=0, skipPivot=0, skipFollower=75, disabledForMatch=False, cumulativeReward=0.0, terminalRewardApplied=False, n=[0, 0, 0, 0, 0]

## Notes and limits

- Cell 1 uses `dist/rw-commander-0.1.0-fixed.jar` (0.1.0 plus the
  attack-feasibility input/logging fix); the adaptive layer does not exist
  in it, so zero adaptive records is the expected baseline.
- Cells 2-6 use `dist/rw-commander-adaptive.jar` (the same fixed 0.1.0 base
  plus the adaptive bandit).
- The attack gate compares own combat power with visible enemy mobile power;
  enemy buildings are logged separately as `visibleEnemyStaticPower`.
- Cell 2 uses the candidate jar with `-Drwcommander.adaptiveEnabled=false`;
  zero adaptive records proves the layer is a strict no-op.
- The six-cell smoke does not establish a win rate. Cell outcomes are
  recorded only for completeness.
- The unit probe (`rwcommander.engine.AdaptiveBanditProbe`) covers fault
  fallback, circuit breaker, determinism, UCB, and terminal summary; see
  `ADAPTIVE_COMMANDER_PLAN.md`.
- The attack-feasibility probe (`rwcommander.engine.AttackFeasibilityProbe`)
  covers the mobile/static enemy power split, the 0.75 gate, and journal
  field logging.
- The six cells were launched by `run_orthogonal_smoke.py` with
  `--workers 1` (this run: 1). No separate model worker
  is invoked because no model generation is needed for this smoke.
