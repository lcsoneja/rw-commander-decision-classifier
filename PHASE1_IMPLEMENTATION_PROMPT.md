# Phase 1 Implementation Prompt — RW Commander Decision Classifier

**Repo:** `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier`

## CONCURRENCY

- This repo is being worked on by another session/version.
- Run `git status` and re-read the target files before editing.
- Do not revert or overwrite changes you did not make; adapt if any Phase 1 changes already exist.
- State the build timestamp/commit/summary of what you changed.

## RUN COUNT

- Determinism smoke check: 2 runs.
- A/B sanity pair: 2 runs.
- Total: 4 headless matches (plus the existing regression suite).

## SCOPE / NON-NEGOTIABLE

- Do NOT remove ONNX or change the model path.
- Do NOT refactor into parallel lanes.
- Do NOT modify RWX or the RWX API.
- Use vanilla maps only for the first A/B sanity pair; leave `--mod` support optional/unused.
- Keep changes minimal and focused on Phase 1.

## 1. FIX THE THREE VERIFIED BUGS

### a) `Validator.java` — repeat cap

- Exempt `DEFEND` from `maxConsecutiveRepeats` when `baseUnderAttack` is true, matching the existing dwell exemption.
- Keep repeat cap active for `DEFEND` when not under base attack and for all other options.

### b) `Validator.java` — dwell

- Bypass dwell when the previous posture is:
  - infeasible (`o.feasible == false`), OR
  - on cooldown in `cooldownUntil`, OR
  - absent from the current option list.
- Do not bypass dwell for ordinary feasible posture switches.
- Do not bypass cooldown/resource/legality checks; only dwell.

### c) `UnitAssignmentTracker`

- Add a bounded assignment lease/TTL for unit IDs recently commanded by `ActionExecutor` so the idle sweeper (`idleStallTicks=180`) does not immediately hijack staged, defending, or scouting units.
- Only register leases when `ActionExecutor` returns `accepted` (not rejected orders).
- Bound the lease per option type and enforce a hard maximum; do not allow indefinite refresh from jitter/movement churn.
- Add counters/state for:
  - sweeper fire count
  - lease-skipped count
- Expose both in reports/logs.

## 2. REGRESSION TESTS

Add regression coverage for all three fixes plus two guards:

- Sustained siege (>3 consecutive ticks): `DEFEND` is still legal under `baseUnderAttack` despite repeat cap.
- Non-emergency repeat cap still blocks repeated `DEFEND` after the limit.
- Expand on cooldown: `PRODUCE` is chosen immediately instead of `HOLD` (tick-240 case).
- Ordinary feasible posture switch is still blocked by dwell.
- Unit commanded by `ActionExecutor` and standing still beyond 180 ticks within its lease is not swept; the same unit can be swept once the lease expires.

Dwell tests: cover all three bypasses (cooldown, infeasible, absent) and verify `Validator` unblocks `PRODUCE` so `DecisionEngine`'s aligned fallback picks it.

## 3. ORDER-PERSISTENCE SAMPLING (LOGGING ONLY, NO BEHAVIOR CHANGE)

- For non-`HOLD` `ActionExecutor` submissions, record at submit time and at +30 and +120 ticks:
  - unit position
  - `currentTargetId`
- Report summary ratios in `PerformanceReport` and logs, broken down by option id (`defend`/`attack`/`retreat`/`scout`/`L1_*`):
  - % units moving closer to target at +30 and +120
  - % units retaining `currentTargetId` at +30 and +120
- Treat units already at target as persistent where applicable.
- Track dead/missing units separately from non-persistent units.
- Skip the distance proxy for non-positional actions (build/repair/rally).
- Clearly label these as proxies: the API only exposes position and `currentTargetId`, not full command state.
- N/A for `observeOnly=true` runs.

## 4. PAIRED A/B HARNESS: `dev-tests/run_ab.py`

- First run a 2-match determinism smoke check (same map, same seed, same flags) and report whether outcomes and key metrics match. Report mismatches rather than blocking.
- Paired runs: `observeOnly=true` vs `observeOnly=false` at `aiDifficulty=3` (Impossible), swapping `targetTeam=1` and `targetTeam=2`.
- Vanilla maps:
  - `[p2]Small_Island (2p).tmx`
  - `[p2]Big Island (2p).tmx`
  - `[p3]King of the Middle_spectator_1v1 (2AI).tmx`
- Run only ONE pair (2 matches) as the initial sanity check before scaling.
- Sanity pair (2 matches total): fix map = `[p2]Big Island (2p).tmx` and `targetTeam=1` for `observeOnly=true` vs `observeOnly=false`. Save the `targetTeam=2` flip for the next sweep — still verify/log how `targetTeam=2` disables team 1's controller.
- Include sweeper fire/skip counts in the A/B summary table.
- Summary table columns:
  - map, orientation/`targetTeam`, `observeOnly`, result (win/loss/overtime)
  - duration/ticks
  - own vs enemy economy and army at ticks 18000/36000, or at match end if earlier
  - Layer 2 hold %
  - Layer 1 `L1_HOLD` % reported separately
  - repeat-cap, cooldown, and dwell veto counts
  - +30/+120 persistence rates (N/A for `observeOnly`)
- Verify and log that `targetTeam=2` leaves team 1 on stock Impossible AI only, with no leftover multi-team controller.
- Handle matches that end before the checkpoints.

## 5. EXECUTE AND REPORT

- Rebuild first via `bash rw-commander-mod/build.sh` before running regression or A/B tests.
- Run the full existing regression suite including the new tests.
- Run the determinism smoke check.
- Run the 1-pair A/B sanity run.
- Report:
  - changed files and what changed
  - total test counts (passed/failed)
  - raw summary table from the A/B sanity pair
  - any blockers or deviations
