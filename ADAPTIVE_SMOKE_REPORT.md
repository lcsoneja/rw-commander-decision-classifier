# Adaptive Commander — Six-Cell Orthogonal Smoke Report

Generated: 2026-12-31T20:35:38Z

This is a **coding/mechanics smoke**, not a win-rate test. All six
cells use seed `20270001`, 9,600 ticks, tick interval 480,
Impossible, `observeOnly=false`, Area Control enabled, and replay
recording enabled.

**Overall: PASS** (6 passed, 0 failed; total wall time 25.316 s).

## Results

| Cell | Jar | Mod | Map / formation | Outcome | Decisions | Adaptive records | Free / forced | Updates | Fallbacks | Replay | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|
| cell1-baseline-0.1.0 | 0.1.0 | no-mod | [p2]Lake (2p).tmx / 1v1 | U | 20 | 0 | 0 / 0 | 0 | 0 | yes (19322 bytes) | PASS |
| cell2-adaptive-disabled-rollback | adaptive | no-mod | [p2]Lake (2p).tmx / 1v1 | U | 20 | 0 | 0 / 0 | 0 | 0 | yes (18283 bytes) | PASS |
| cell3-adaptive-enabled-1v1 | adaptive | no-mod | [p2]Lake (2p).tmx / 1v1 | U | 20 | 20 | 20 / 0 | 19 | 0 | yes (18255 bytes) | PASS |
| cell4-adaptive-2v2-follower | adaptive | no-mod | [p4]Islands (4p).tmx / 2v2 | U | 40 | 40 | 20 / 20 | 19 | 0 | yes (32668 bytes) | PASS |
| cell5-adaptive-ek-1v1 | adaptive | EK | [p2]Volcano Duel (2p).tmx / 1v1 | U | 21 | 20 | 20 / 0 | 19 | 0 | yes (27350 bytes) | PASS |
| cell6-adaptive-ron2-3v3 | adaptive | RoN2 | [p6]Crossing (6p).tmx / 3v3 | U | 60 | 60 | 20 / 40 | 19 | 0 | yes (126348 bytes) | PASS |

## Per-cell adaptive details

### cell1-baseline-0.1.0

- Purpose: 0.1.0 baseline reference; no adaptive layer exists
- Jar: `dist/rw-commander-0.1.0.jar` SHA-256 `d1e74d752e830e86a02b7ff5d0429dac9c22165c15aa1a6337dc7c60798e4920`
- Commands: target team 1, commanded teams [1]
- Active mods observed: ['Area Control', 'RW Commander Decision Classifier']
- Outcome: U — undefined (not all opponent teams defeated / no terminal winner) (terminal tick None, stopped tick 9599)
- Decisions: 20; report errors: 0; failed orders: 0; log error lines: 0
- Replay: `dev-tests/smoke-orthogonal-runs/cell1-baseline-0.1.0/replays/cell1-baseline-0.1.0.replay` (19322 bytes); started log: `cell1-baseline-0.1.0.replay`; stopped log: `cell1-baseline-0.1.0.replay`
- Adaptive records: 0; fallback records: 0; summaries: 0; free reasons: {}

### cell2-adaptive-disabled-rollback

- Purpose: candidate jar with adaptiveEnabled=false is a strict no-op
- Jar: `dist/rw-commander-adaptive.jar` SHA-256 `4823bc3e18d2e6a363718d71c1f21977597ae3015215e24dd0853faae476f448`
- Commands: target team 1, commanded teams [1]
- Active mods observed: ['Area Control', 'RW Commander Decision Classifier']
- Outcome: U — undefined (not all opponent teams defeated / no terminal winner) (terminal tick None, stopped tick 9599)
- Decisions: 20; report errors: 0; failed orders: 0; log error lines: 0
- Replay: `dev-tests/smoke-orthogonal-runs/cell2-adaptive-disabled-rollback/replays/cell2-adaptive-disabled-rollback.replay` (18283 bytes); started log: `cell2-adaptive-disabled-rollback.replay`; stopped log: `cell2-adaptive-disabled-rollback.replay`
- Adaptive records: 0; fallback records: 0; summaries: 0; free reasons: {}

### cell3-adaptive-enabled-1v1

- Purpose: adaptive enabled single commander: free decisions, reward, updates, summary
- Jar: `dist/rw-commander-adaptive.jar` SHA-256 `4823bc3e18d2e6a363718d71c1f21977597ae3015215e24dd0853faae476f448`
- Commands: target team 1, commanded teams [1]
- Active mods observed: ['Area Control', 'RW Commander Decision Classifier']
- Outcome: U — undefined (not all opponent teams defeated / no terminal winner) (terminal tick None, stopped tick 9599)
- Decisions: 20; report errors: 0; failed orders: 0; log error lines: 0
- Replay: `dev-tests/smoke-orthogonal-runs/cell3-adaptive-enabled-1v1/replays/cell3-adaptive-enabled-1v1.replay` (18255 bytes); started log: `cell3-adaptive-enabled-1v1.replay`; stopped log: `cell3-adaptive-enabled-1v1.replay`
- Adaptive records: 20; fallback records: 0; summaries: 1; free reasons: {'free': 20}
  - Team 1: records=20, free=20, forced=0, rewardApplied=19, maxUpdates=19, fallbacks=0, freeReasons={'free': 20}, sharedFollowerWithUpdates=0, sharedFollowerWithRewardApplied=0
  - Summary team 1: outcome=unknown, algorithm=thompson, decideCalls=20, freeDecisions=20, forcedDecisions=0, updates=20, fallbacks=0, skipEmergency=0, skipPivot=0, skipFollower=0, disabledForMatch=False, cumulativeReward=0.49, terminalRewardApplied=True, n=[1, 0, 0, 0, 19]

### cell4-adaptive-2v2-follower

- Purpose: 2v2 team share: leader adapts, follower logs shared_follower without updates
- Jar: `dist/rw-commander-adaptive.jar` SHA-256 `4823bc3e18d2e6a363718d71c1f21977597ae3015215e24dd0853faae476f448`
- Commands: target team 1, commanded teams [1, 3]
- Active mods observed: ['Area Control', 'RW Commander Decision Classifier']
- Outcome: U — undefined (not all opponent teams defeated / no terminal winner) (terminal tick None, stopped tick 9599)
- Decisions: 40; report errors: 0; failed orders: 0; log error lines: 0
- Replay: `dev-tests/smoke-orthogonal-runs/cell4-adaptive-2v2-follower/replays/cell4-adaptive-2v2-follower.replay` (32668 bytes); started log: `cell4-adaptive-2v2-follower.replay`; stopped log: `cell4-adaptive-2v2-follower.replay`
- Adaptive records: 40; fallback records: 0; summaries: 2; free reasons: {'free': 20, 'shared_follower': 20}
  - Team 1: records=20, free=20, forced=0, rewardApplied=19, maxUpdates=19, fallbacks=0, freeReasons={'free': 20}, sharedFollowerWithUpdates=0, sharedFollowerWithRewardApplied=0
  - Team 3: records=20, free=0, forced=20, rewardApplied=0, maxUpdates=0, fallbacks=0, freeReasons={'shared_follower': 20}, sharedFollowerWithUpdates=0, sharedFollowerWithRewardApplied=0
  - Summary team 1: outcome=unknown, algorithm=thompson, decideCalls=20, freeDecisions=20, forcedDecisions=0, updates=20, fallbacks=0, skipEmergency=0, skipPivot=0, skipFollower=0, disabledForMatch=False, cumulativeReward=0.49, terminalRewardApplied=True, n=[1, 0, 0, 0, 19]
  - Summary team 3: outcome=unknown, algorithm=thompson, decideCalls=20, freeDecisions=0, forcedDecisions=20, updates=0, fallbacks=0, skipEmergency=0, skipPivot=0, skipFollower=20, disabledForMatch=False, cumulativeReward=0.0, terminalRewardApplied=False, n=[0, 0, 0, 0, 0]

### cell5-adaptive-ek-1v1

- Purpose: external mod EK compatibility with adaptive layer
- Jar: `dist/rw-commander-adaptive.jar` SHA-256 `4823bc3e18d2e6a363718d71c1f21977597ae3015215e24dd0853faae476f448`
- Commands: target team 1, commanded teams [1]
- Active mods observed: ['Area Control', 'EK_Definitive_Edition_2026h59', 'RW Commander Decision Classifier']
- Outcome: U — undefined (not all opponent teams defeated / no terminal winner) (terminal tick None, stopped tick 9599)
- Decisions: 21; report errors: 0; failed orders: 0; log error lines: 0
- Replay: `dev-tests/smoke-orthogonal-runs/cell5-adaptive-ek-1v1/replays/cell5-adaptive-ek-1v1.replay` (27350 bytes); started log: `cell5-adaptive-ek-1v1.replay`; stopped log: `cell5-adaptive-ek-1v1.replay`
- Adaptive records: 20; fallback records: 0; summaries: 1; free reasons: {'free': 20}
  - Team 1: records=20, free=20, forced=0, rewardApplied=19, maxUpdates=19, fallbacks=0, freeReasons={'free': 20}, sharedFollowerWithUpdates=0, sharedFollowerWithRewardApplied=0
  - Summary team 1: outcome=unknown, algorithm=thompson, decideCalls=20, freeDecisions=20, forcedDecisions=0, updates=20, fallbacks=0, skipEmergency=0, skipPivot=0, skipFollower=0, disabledForMatch=False, cumulativeReward=0.52, terminalRewardApplied=True, n=[0, 0, 0, 0, 20]

### cell6-adaptive-ron2-3v3

- Purpose: RoN2 mod and 3v3 team share: three commanded teams, leader/followers
- Jar: `dist/rw-commander-adaptive.jar` SHA-256 `4823bc3e18d2e6a363718d71c1f21977597ae3015215e24dd0853faae476f448`
- Commands: target team 1, commanded teams [1, 3, 5]
- Active mods observed: ['Area Control', 'Pride of Nations 2', 'RW Commander Decision Classifier']
- Outcome: U — undefined (not all opponent teams defeated / no terminal winner) (terminal tick None, stopped tick 9583)
- Decisions: 60; report errors: 0; failed orders: 0; log error lines: 0
- Replay: `dev-tests/smoke-orthogonal-runs/cell6-adaptive-ron2-3v3/replays/cell6-adaptive-ron2-3v3.replay` (126348 bytes); started log: `cell6-adaptive-ron2-3v3.replay`; stopped log: `cell6-adaptive-ron2-3v3.replay`
- Adaptive records: 60; fallback records: 0; summaries: 3; free reasons: {'free': 20, 'shared_follower': 40}
  - Team 1: records=20, free=20, forced=0, rewardApplied=19, maxUpdates=19, fallbacks=0, freeReasons={'free': 20}, sharedFollowerWithUpdates=0, sharedFollowerWithRewardApplied=0
  - Team 3: records=20, free=0, forced=20, rewardApplied=0, maxUpdates=0, fallbacks=0, freeReasons={'shared_follower': 20}, sharedFollowerWithUpdates=0, sharedFollowerWithRewardApplied=0
  - Team 5: records=20, free=0, forced=20, rewardApplied=0, maxUpdates=0, fallbacks=0, freeReasons={'shared_follower': 20}, sharedFollowerWithUpdates=0, sharedFollowerWithRewardApplied=0
  - Summary team 1: outcome=unknown, algorithm=thompson, decideCalls=20, freeDecisions=20, forcedDecisions=0, updates=20, fallbacks=0, skipEmergency=0, skipPivot=0, skipFollower=0, disabledForMatch=False, cumulativeReward=0.05, terminalRewardApplied=True, n=[20, 0, 0, 0, 0]
  - Summary team 3: outcome=unknown, algorithm=thompson, decideCalls=20, freeDecisions=0, forcedDecisions=20, updates=0, fallbacks=0, skipEmergency=0, skipPivot=0, skipFollower=20, disabledForMatch=False, cumulativeReward=0.0, terminalRewardApplied=False, n=[0, 0, 0, 0, 0]
  - Summary team 5: outcome=unknown, algorithm=thompson, decideCalls=20, freeDecisions=0, forcedDecisions=20, updates=0, fallbacks=0, skipEmergency=0, skipPivot=0, skipFollower=20, disabledForMatch=False, cumulativeReward=0.0, terminalRewardApplied=False, n=[0, 0, 0, 0, 0]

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
