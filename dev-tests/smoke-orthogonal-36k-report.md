# Adaptive Commander — Six-Cell Orthogonal Smoke Report

Generated: 2027-01-01T01:28:39Z

This is a **coding/mechanics smoke**, not a win-rate test. All six
cells use seed `20270001`, 36,000 ticks, tick interval 480,
Impossible, `observeOnly=false`, Area Control enabled, and replay
recording enabled.

**Overall: PASS** (6 passed, 0 failed; total wall time 62.088 s).

## Results

| Cell | Jar | Mod | Map / formation | Outcome | Decisions | Adaptive records | Free / forced | Updates | Fallbacks | Replay | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|
| cell1-baseline-0.1.0 | 0.1.0 | no-mod | [p2]Lake (2p).tmx / 1v1 | U | 75 | 0 | 0 / 0 | 0 | 0 | yes (119514 bytes) | PASS |
| cell2-adaptive-disabled-rollback | adaptive | no-mod | [p2]Lake (2p).tmx / 1v1 | U | 75 | 0 | 0 / 0 | 0 | 0 | yes (101039 bytes) | PASS |
| cell3-adaptive-enabled-1v1 | adaptive | no-mod | [p2]Lake (2p).tmx / 1v1 | U | 77 | 75 | 75 / 0 | 74 | 0 | yes (118360 bytes) | PASS |
| cell4-adaptive-2v2-follower | adaptive | no-mod | [p4]Islands (4p).tmx / 2v2 | U | 151 | 150 | 75 / 75 | 74 | 0 | yes (184075 bytes) | PASS |
| cell5-adaptive-ek-1v1 | adaptive | EK | [p2]Volcano Duel (2p).tmx / 1v1 | U | 78 | 75 | 75 / 0 | 74 | 0 | yes (106654 bytes) | PASS |
| cell6-adaptive-ron2-3v3 | adaptive | RoN2 | [p6]Crossing (6p).tmx / 3v3 | U | 230 | 225 | 73 / 152 | 72 | 0 | yes (514953 bytes) | PASS |

## Per-cell adaptive details

### cell1-baseline-0.1.0

- Purpose: 0.1.0 baseline reference; no adaptive layer exists
- Jar: `dist/rw-commander-0.1.0.jar` SHA-256 `d1e74d752e830e86a02b7ff5d0429dac9c22165c15aa1a6337dc7c60798e4920`
- Commands: target team 1, commanded teams [1]
- Active mods observed: ['Area Control', 'RW Commander Decision Classifier']
- Outcome: U — undefined (not all opponent teams defeated / no terminal winner) (terminal tick None, stopped tick 35999)
- Decisions: 75; report errors: 0; failed orders: 0; log error lines: 0
- Replay: `dev-tests/smoke-orthogonal-36k-runs/cell1-baseline-0.1.0/replays/cell1-baseline-0.1.0.replay` (119514 bytes); started log: `cell1-baseline-0.1.0.replay`; stopped log: `cell1-baseline-0.1.0.replay`
- Adaptive records: 0; fallback records: 0; summaries: 0; free reasons: {}

### cell2-adaptive-disabled-rollback

- Purpose: candidate jar with adaptiveEnabled=false is a strict no-op
- Jar: `dist/rw-commander-adaptive.jar` SHA-256 `4823bc3e18d2e6a363718d71c1f21977597ae3015215e24dd0853faae476f448`
- Commands: target team 1, commanded teams [1]
- Active mods observed: ['Area Control', 'RW Commander Decision Classifier']
- Outcome: U — undefined (not all opponent teams defeated / no terminal winner) (terminal tick None, stopped tick 35999)
- Decisions: 75; report errors: 0; failed orders: 0; log error lines: 0
- Replay: `dev-tests/smoke-orthogonal-36k-runs/cell2-adaptive-disabled-rollback/replays/cell2-adaptive-disabled-rollback.replay` (101039 bytes); started log: `cell2-adaptive-disabled-rollback.replay`; stopped log: `cell2-adaptive-disabled-rollback.replay`
- Adaptive records: 0; fallback records: 0; summaries: 0; free reasons: {}

### cell3-adaptive-enabled-1v1

- Purpose: adaptive enabled single commander: free decisions, reward, updates, summary
- Jar: `dist/rw-commander-adaptive.jar` SHA-256 `4823bc3e18d2e6a363718d71c1f21977597ae3015215e24dd0853faae476f448`
- Commands: target team 1, commanded teams [1]
- Active mods observed: ['Area Control', 'RW Commander Decision Classifier']
- Outcome: U — undefined (not all opponent teams defeated / no terminal winner) (terminal tick None, stopped tick 35999)
- Decisions: 77; report errors: 0; failed orders: 0; log error lines: 0
- Replay: `dev-tests/smoke-orthogonal-36k-runs/cell3-adaptive-enabled-1v1/replays/cell3-adaptive-enabled-1v1.replay` (118360 bytes); started log: `cell3-adaptive-enabled-1v1.replay`; stopped log: `cell3-adaptive-enabled-1v1.replay`
- Adaptive records: 75; fallback records: 0; summaries: 1; free reasons: {'free': 75}
  - Team 1: records=75, free=75, forced=0, rewardApplied=74, maxUpdates=74, fallbacks=0, freeReasons={'free': 75}, sharedFollowerWithUpdates=0, sharedFollowerWithRewardApplied=0
  - Summary team 1: outcome=unknown, algorithm=thompson, decideCalls=75, freeDecisions=75, forcedDecisions=0, updates=75, fallbacks=0, skipEmergency=0, skipPivot=0, skipFollower=0, disabledForMatch=False, cumulativeReward=0.54, terminalRewardApplied=True, n=[11, 25, 19, 0, 20]

### cell4-adaptive-2v2-follower

- Purpose: 2v2 team share: leader adapts, follower logs shared_follower without updates
- Jar: `dist/rw-commander-adaptive.jar` SHA-256 `4823bc3e18d2e6a363718d71c1f21977597ae3015215e24dd0853faae476f448`
- Commands: target team 1, commanded teams [1, 3]
- Active mods observed: ['Area Control', 'RW Commander Decision Classifier']
- Outcome: U — undefined (not all opponent teams defeated / no terminal winner) (terminal tick None, stopped tick 35999)
- Decisions: 151; report errors: 0; failed orders: 0; log error lines: 0
- Replay: `dev-tests/smoke-orthogonal-36k-runs/cell4-adaptive-2v2-follower/replays/cell4-adaptive-2v2-follower.replay` (184075 bytes); started log: `cell4-adaptive-2v2-follower.replay`; stopped log: `cell4-adaptive-2v2-follower.replay`
- Adaptive records: 150; fallback records: 0; summaries: 2; free reasons: {'free': 75, 'shared_follower': 75}
  - Team 1: records=75, free=75, forced=0, rewardApplied=74, maxUpdates=74, fallbacks=0, freeReasons={'free': 75}, sharedFollowerWithUpdates=0, sharedFollowerWithRewardApplied=0
  - Team 3: records=75, free=0, forced=75, rewardApplied=0, maxUpdates=0, fallbacks=0, freeReasons={'shared_follower': 75}, sharedFollowerWithUpdates=0, sharedFollowerWithRewardApplied=0
  - Summary team 1: outcome=unknown, algorithm=thompson, decideCalls=75, freeDecisions=75, forcedDecisions=0, updates=75, fallbacks=0, skipEmergency=0, skipPivot=0, skipFollower=0, disabledForMatch=False, cumulativeReward=0.5, terminalRewardApplied=True, n=[16, 8, 0, 0, 51]
  - Summary team 3: outcome=unknown, algorithm=thompson, decideCalls=75, freeDecisions=0, forcedDecisions=75, updates=0, fallbacks=0, skipEmergency=0, skipPivot=0, skipFollower=75, disabledForMatch=False, cumulativeReward=0.0, terminalRewardApplied=False, n=[0, 0, 0, 0, 0]

### cell5-adaptive-ek-1v1

- Purpose: external mod EK compatibility with adaptive layer
- Jar: `dist/rw-commander-adaptive.jar` SHA-256 `4823bc3e18d2e6a363718d71c1f21977597ae3015215e24dd0853faae476f448`
- Commands: target team 1, commanded teams [1]
- Active mods observed: ['Area Control', 'EK_Definitive_Edition_2026h59', 'RW Commander Decision Classifier']
- Outcome: U — undefined (not all opponent teams defeated / no terminal winner) (terminal tick None, stopped tick 35999)
- Decisions: 78; report errors: 0; failed orders: 0; log error lines: 0
- Replay: `dev-tests/smoke-orthogonal-36k-runs/cell5-adaptive-ek-1v1/replays/cell5-adaptive-ek-1v1.replay` (106654 bytes); started log: `cell5-adaptive-ek-1v1.replay`; stopped log: `cell5-adaptive-ek-1v1.replay`
- Adaptive records: 75; fallback records: 0; summaries: 1; free reasons: {'free': 75}
  - Team 1: records=75, free=75, forced=0, rewardApplied=74, maxUpdates=74, fallbacks=0, freeReasons={'free': 75}, sharedFollowerWithUpdates=0, sharedFollowerWithRewardApplied=0
  - Summary team 1: outcome=unknown, algorithm=thompson, decideCalls=75, freeDecisions=75, forcedDecisions=0, updates=75, fallbacks=0, skipEmergency=0, skipPivot=0, skipFollower=0, disabledForMatch=False, cumulativeReward=0.53, terminalRewardApplied=True, n=[25, 14, 11, 0, 25]

### cell6-adaptive-ron2-3v3

- Purpose: RoN2 mod and 3v3 team share: three commanded teams, leader/followers
- Jar: `dist/rw-commander-adaptive.jar` SHA-256 `4823bc3e18d2e6a363718d71c1f21977597ae3015215e24dd0853faae476f448`
- Commands: target team 1, commanded teams [1, 3, 5]
- Active mods observed: ['Area Control', 'Pride of Nations 2', 'RW Commander Decision Classifier']
- Outcome: U — undefined (not all opponent teams defeated / no terminal winner) (terminal tick None, stopped tick 35999)
- Decisions: 230; report errors: 0; failed orders: 0; log error lines: 0
- Replay: `dev-tests/smoke-orthogonal-36k-runs/cell6-adaptive-ron2-3v3/replays/cell6-adaptive-ron2-3v3.replay` (514953 bytes); started log: `cell6-adaptive-ron2-3v3.replay`; stopped log: `cell6-adaptive-ron2-3v3.replay`
- Adaptive records: 225; fallback records: 0; summaries: 3; free reasons: {'free': 73, 'catastrophic_pivot_override': 11, 'shared_follower': 141}
  - Team 1: records=75, free=73, forced=2, rewardApplied=72, maxUpdates=72, fallbacks=0, freeReasons={'free': 73, 'catastrophic_pivot_override': 2}, sharedFollowerWithUpdates=0, sharedFollowerWithRewardApplied=0
  - Team 3: records=75, free=0, forced=75, rewardApplied=0, maxUpdates=0, fallbacks=0, freeReasons={'shared_follower': 75}, sharedFollowerWithUpdates=0, sharedFollowerWithRewardApplied=0
  - Team 5: records=75, free=0, forced=75, rewardApplied=0, maxUpdates=0, fallbacks=0, freeReasons={'shared_follower': 66, 'catastrophic_pivot_override': 9}, sharedFollowerWithUpdates=0, sharedFollowerWithRewardApplied=0
  - Summary team 1: outcome=unknown, algorithm=thompson, decideCalls=75, freeDecisions=73, forcedDecisions=2, updates=73, fallbacks=0, skipEmergency=0, skipPivot=2, skipFollower=0, disabledForMatch=False, cumulativeReward=-0.22, terminalRewardApplied=True, n=[32, 11, 30, 0, 0]
  - Summary team 3: outcome=unknown, algorithm=thompson, decideCalls=75, freeDecisions=0, forcedDecisions=75, updates=0, fallbacks=0, skipEmergency=0, skipPivot=0, skipFollower=75, disabledForMatch=False, cumulativeReward=0.0, terminalRewardApplied=False, n=[0, 0, 0, 0, 0]
  - Summary team 5: outcome=unknown, algorithm=thompson, decideCalls=75, freeDecisions=0, forcedDecisions=75, updates=0, fallbacks=0, skipEmergency=0, skipPivot=9, skipFollower=66, disabledForMatch=False, cumulativeReward=0.0, terminalRewardApplied=False, n=[0, 0, 0, 0, 0]

## Notes and limits

- Cell 1 uses the authoritative 0.1.0 jar; the adaptive layer does not
  exist in it, so zero adaptive records is the expected baseline.
- Cell 2 uses the candidate jar with `-Drwcommander.adaptiveEnabled=false`;
  zero adaptive records proves the layer is a strict no-op.
- The six-cell smoke does not establish a win rate. Cell outcomes are
  recorded only for completeness.
- The unit probe (`rwcommander.engine.AdaptiveBanditProbe`) covers fault
  fallback, circuit breaker, determinism, UCB, and terminal summary; see
  `ADAPTIVE_COMMANDER_PLAN.md`.
- The six cells are run in one Python process with six concurrent
  subprocesses. No separate model worker is invoked because no model
  generation is needed for this smoke.
