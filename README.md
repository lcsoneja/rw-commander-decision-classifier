# RW Commander Decision Classifier

A **fog-legal, fully local** decision-classifier commander layer for Rusted Warfare
(RWX fork), packaged as a JVM mod. The built-in game AI keeps per-tick control of
units; this mod adds a strategic commander that runs every 8 seconds, reasons only
from what the team can see or remembers, builds legal priced options, lets the two-layer
Utility-AI + two-layer ONNX CommanderArchitecture choose the order (with a hard
base-under-attack emergency override). The optional local ONNX NLI model is diagnostic only and
is **disabled by default** (`useClassifier=false`); the tiny focus ONNX models are always bundled
and remain authoritative.

- **Ready-to-play mod jar:** `dist/rw-commander.jar` (45,361,511 bytes = 43.3 MiB)
- **SHA-256:** `7f1451850e1f632718c7db0e44b4ee30084d674ca34044280bd694d54e332460`
- **Source:** `rw-commander-mod/src/rwcommander/` (57 Java files)
- **Build:** `bash rw-commander-mod/build.sh`
- **Regression suite:** `python dev-tests/run_regression.py` (132 checks, 132/132 passing)

## Is the classifier local and under 1 GB?

Yes, with a wide margin.

| Item | Measured value |
| --- | --- |
| Focus models (production) | `assets/models/team_strategy.onnx` + `assets/models/individual_tactic.onnx` (about 1.7 KB + 2.4 KB), frozen weights |
| Optional diagnostic NLI model | MobileBERT-MNLI int8 on disk (`rw-commander-mod/models/mobilebert-mnli/model_quantized.onnx`), **26,967,165 bytes = 25.7 MiB**, NOT bundled in the production jar; enable with `useClassifier=true` plus `modelDir` |
| Total mod jar (ONNX Runtime + mod classes + mechanics table + focus models) | **45,361,511 bytes = 43.3 MiB = 0.045 GB** |
| Where the focus models live | Bundled inside the jar at `assets/models/team_strategy.onnx` and `assets/models/individual_tactic.onnx`; loaded locally |
| Network use | None. No network APIs exist in the mod sources; no API key, no cloud service, no telemetry |
| Training | None, at any point. Weights are frozen; only thresholds in `commander.properties` can change |
| RAM, diagnostic NLI session (only when enabled) | +56 MB working set (71.2 MB bare JVM -> 127.5 MB); the full headless game with classifier measured 255 MB working set |
| RAM, extra diagnostic sessions | ~45 MB working set per additional session (4 sessions 257 MB, 8 sessions 430 MB) |
| Load time, diagnostic NLI | ~1.1 s for the single shared session; focus models load in well under 100 ms |
| Inference latency | Focus ONNX predictions are about 0.01-0.02 ms each. Diagnostic NLI (when enabled): p50 122.8 ms, p95 229.5 ms, max 229.5 ms; whole decision p50 162.8 ms, max 325.0 ms |

When the diagnostic NLI model is explicitly enabled, the mod creates **one shared ONNX
session** and reuses it for every option and every decision, so multiple classifier roles do
not each pay for another copy of the model. If you ever run several independent sessions, each
adds roughly 45-56 MB of working set, not another 1 GB. The two focus ONNX models are tiny and
loaded once per match.

## Install and play in Rusted Warfare (RWX)

> **Important:** this mod requires the **RWX fork** (JVM mod support). The Steam copy of Rusted Warfare at `C:\Program Files (x86)\Steam\steamapps\common\Rusted Warfare` is the vanilla game and cannot load it.

**Ready-to-play folder on this laptop:** `Desktop/RW_Commander_Playtest/` contains the built RWX 1.2.1 desktop jar, the mod already enabled in `preferences.toml`, and `Play RWX.bat`. It also contains the top 20 Steam Workshop Rusted Warfare mods by all-time subscribers (downloaded 26 Dec 2026) installed under `mods/units/` and enabled in `preferences.toml` alongside the classifier (23 mods loaded in total). See `HOW TO PLAY.txt` for the list and for the warning that some total conversions overwrite the same vanilla units and can be toggled in the in-game Mods menu. Double-click `Play RWX.bat`, start a skirmish, and play. Logs appear in `Desktop/RW_Commander_Playtest/commander-logs/`.

Manual install:

1. Close the game completely.
2. Copy `dist/rw-commander.jar` into the game's user mods folder:
   - **Windows:** `<game folder>/mods/units/rw-commander.jar` (the folder containing the RWX game jar/launcher; create `mods/units` if it does not exist)
   - **macOS:** `~/Library/Application Support/rwx/mods/units/rw-commander.jar`
   - **Linux:** `~/.local/share/rwx/mods/units/rw-commander.jar`
3. Start the game, open the Mods menu, enable **RW Commander Decision Classifier**, and apply/restart if asked. New mods are disabled by default.
4. Start a skirmish. The commander targets team 1 (the first AI opponent) by default. Set that AI's difficulty to **Impossible** in the room setup; the mod keeps the game's own AI (`GAME_AI`) and layers its decisions on top.
5. After playing, inspect the files in `<game folder>/commander-logs/` (Windows) — see below.

## What the mod does each decision cycle

1. Observes the world and **drops every enemy/pool the team cannot see** (engine fog grid first, own sight radii as fallback), remembers explored pools and previously seen enemies with decay and confidence.
2. Tracks visible contacts (type, position, velocity/trend, age, confidence).
3. Summarizes the legal situation (bounded to 240 words).
4. Generates the legal, priced option bundles: `expand`, `defend`, `produce`, `scout`, `attack`, `retreat`, `hold`.
5. Runs the two-layer ONNX CommanderArchitecture: Layer 2 (team commander) every 480 ticks / 8 s, Layer 1 (single-AI control) every 120 ticks / 2 s, with emergency checks every 30 ticks / 0.5 s and immediate interrupts under base attack. **The focus hint is the authoritative order source:** if the exact hint is infeasible, the closest legal option for that focus is chosen deterministically. The optional NLI model (default OFF) is only diagnostic/advisory; it never overrides a focus hint. Base-under-attack emergency has the highest priority and overrides all hints.
6. Validates the chosen option (affordability, target legality, cooldowns, anti flip-flop), submits the order, and logs every decision.

The commander ignores the **main-menu background battle demo** (`isMenuBackgroundMap`), so the demo produces no decisions, orders, or logs. It only commands real matches. When a new match starts in the same RWX session (including after a terminal win/loss), the mod detects the tick reset and starts a fresh `matchId`, journal, and report.

### Failure modes (the game always continues)

| Failure | Behavior |
| --- | --- |
| NLI disabled (default: `useClassifier=false`) | Focus ONNX architecture + Utility AI; NLI reported as rules-only |
| NLI model missing/corrupt (only if enabled) | Rules-only NLI (architecture authority still applies if a focus hint exists) |
| Focus ONNX model missing/corrupt (only if enabled) | 100% Utility AI fallback (`RULES_FALLBACK`); match continues |
| Inference timeout (> 1000 ms) | Architecture authority if a focus hint exists; otherwise prior legal choice or rules fallback |
| Inference exception | Architecture authority if a focus hint exists; otherwise rules fallback for that cycle; after 3 consecutive failures, rules-only for the rest of the match |
| Low confidence / tiny margin | Architecture authority if a focus hint exists; otherwise abstain and use deterministic rule priority |
| No legal option | `HOLD` (always legal) |
| Chosen option invalid at submit | Re-validate, try next-best, else `HOLD` |
| Log write fails | Game keeps running, warning recorded |

## Logs and performance report

Written to `<game folder>/commander-logs/` on Windows (on macOS/Linux: `<rwx data dir>/commander-logs/`, i.e. `~/Library/Application Support/rwx/commander-logs/` or `~/.local/share/rwx/commander-logs/`):

- `architecture-<matchId>.jsonl` — one JSON line per architecture evaluation (Layer 2 Team Strategy and/or Layer 1 Individual AI): tick, team, directive/priority/confidence/evidence, focus/weights/evidence, model status, map path, team-share evidence, and compact event lines (layer summaries are stored once in the structured `layer2`/`layer1` objects; non-layer events such as OutcomeMemory/TeamShare are kept verbatim).
- `commander-<matchId>.jsonl` — one JSON line per decision: exact legal input, fog audit (`rawEnemies`, `visibleEnemies`, `remembered`, `rawPools`, `knownPools`), summary text, every option with cost and classifier score, chosen/executed option, architecture focus hint, **order authority** (`authority`, `authorityReason`, `nliChoice`), fallback reason, orders submitted, latency.
- `report-<matchId>.txt` — post-game (and periodic checkpoint) report: decisions, mode shares, abstentions, posture changes, decision latency and classifier latency percentiles, veto counts, bundle distribution, fog audit, orders, match outcome, errors.
- `commander.properties` — generated default configuration (edit values and restart to tune thresholds).

### In-game visibility

The mod prints one war-log message per decision, e.g. `[Commander] tick 480: expand [onnx p=0.127 same-as-rules=expand authority=architecture, 161 ms] -> accepted`. `onnx` = local ONNX model scored the candidates; `onnx abstained` = model was unsure; `authority=architecture` = the CommanderArchitecture focus hint (or its deterministic aligned fallback) chose the order; `authority=architecture-emergency` = base-under-attack override; `authority=nli` / `authority=rules` only appear when no architecture focus hint exists. `rules=...` = what the deterministic rules would pick; `CHANGED-from-rules=X` / `same-as-rules=X` = whether NLI differed from rules. The in-game menu also gets a **Commander log** entry that prints the recent decision history to the war log. The same data is in the journal: `authority`, `authorityReason`, `architectureHint`, `nliChoice`, `classifier.classifierDecided`, `classifier.changedFromRules`, `classifier.rulesChoice`, `classifier.legalOptions`; the report has a `classifier influence` section and a `classifier change log`.

Why the game's Mods menu shows 0.00 MB: the mod has no texture/graphics/audio assets (only classes, ONNX Runtime native libs, and two tiny focus ONNX models), so the asset-size column is 0.00 MB; the jar itself is about 43.2 MiB.

Useful settings (in `commander.properties`, or `-Drwcommander.<key>=<value>`):

| Key | Default | Meaning |
| --- | --- | --- |
| `targetTeam` | `1` | Team commanded by the mod |
| `tickIntervalTicks` | `480` | Decision cadence in game ticks (480 = 8 s at 60 ticks/s) |
| `useClassifier` | `false` | Enable the optional diagnostic NLI model (`true` needs a model via `modelDir` or the model asset); default keeps focus ONNX + Utility AI only |
| `abstainMinProb` | `0.05` | Minimum best entailment to trust the classifier |
| `abstainMargin` | `0.08` | Minimum score margin over the runner-up |
| `inferenceTimeoutMs` | `1000` | Hard timeout for one classifier cycle |
| `maxConsecutiveInferErrors` | `3` | Errors before rules-only for the rest of the match |
| `observeOnly` | `false` | Log decisions without issuing orders |
| `inGameAnnounce` | `true` | Show one line per decision in the in-game war log |
| `inGameAnnounceTicks` | `360` | How long each in-game line stays visible (360 = 6 s) |
| `inGameHistory` | `true` | Add "Commander log" to the in-game menu (shows/hides the HUD overlay, and prints history when no HUD is available) |
| `hudShowAllTeams` | `false` | Show the Commander Log HUD overlay to every local team, including an enemy commander (use `true` for single-player testing when the commander controls the AI opponent); when `false`, only a spectator, the commander's own team, or an ally can view it |
| `modelDir` | empty | Load the diagnostic NLI model (`mobilebert_mnli_int8.onnx` or `model_quantized.onnx`) + `vocab.txt` from a folder; only used when `useClassifier=true` |
| `archTeamTicks` | `480` | Team Strategy (`Layer2Controller`) cadence in ticks (480 = 8 s); legacy alias `archLayer2Ticks` |
| `archIndividualTicks` | `120` | Individual AI (`Layer1Controller`) cadence in ticks (120 = 2 s); legacy alias `archLayer1Ticks` |
| `archEmergencyTicks` | `30` | Minimum spacing between emergency interrupts when the HQ is under attack |
| `archUseOnnx` | `true` | `false` = 100% Utility AI, no ONNX focus models (alias `use_onnx`) |
| `archEmergencyBaseHpFraction` | `0.75` | HQ hull fraction below which an attack triggers the emergency interrupt |
| `ai_personality` (alias `archPersonality`) | `Balanced` | `Balanced`, `Rusher`, `Boomer`, `Turtle`, `Tech_Focused`, or `Random` |
| `randomness` (alias `archRandomness`) | `0.5` | `0.0` = strict argmax; higher values sample among the top 2-3 candidates |
| `rng_seed` (alias `archRandomSeed`) | `20261226` | Seed for reproducible matches and for resolving `Random` personality |
| `archOnnxWeight` | `0.35` | Blend weight: `final = (1-w)*utility + w*onnx_prob` |
| `archTeamLockTicks` | `3600` | Team Strategy hysteresis lock (60 s) |
| `archIndividualLockTicks` | `1200` | Individual AI hysteresis lock (20 s) |
| `archSwitchMargin` | `0.20` | Extra score margin required to switch the locked focus |
| `archStalemateTicks` | `18000` | No-progress ticks before stalemate pressure starts ramping |
| `archStalemateBias` | `0.25` | Maximum aggression bias at full stalemate pressure |
| `archOutcomeLossFraction` | `0.30` | Local credit value lost in the window that marks a sector HAZARDOUS |
| `archOutcomeWindowTicks` | `180` | Loss-detection window (~3 s at 60 ticks/s) |
| `archOutcomeHazardSeconds` | `180` | Decay half-life of a hazardous sector (2-3 minutes) |
| `archOutcomeSuperweaponSeconds` | `180` | Slow decay half-life of the superweapon threat latch |
| `commandedTeams` | empty (only `targetTeam`) | Comma-separated AI teams driven by one mod instance, e.g. `1,2` for a 2v2 ally pair; each team gets its own commander layer while the Team Strategy layer is shared. System property: `rwcommander.commandedTeams` |
| `teamStrategyShare` | `true` | When commanding multiple teams, share the Team Strategy directive and expansion-pool claims inside the same ally group. Leader is the lowest commanded team id; if the leader is eliminated, the next team takes over. System property: `rwcommander.teamStrategyShare` |
| `team<N>.ai_personality`, `team<N>.randomness`, `team<N>.rng_seed` | global fallback | Per-AI match-start settings for team `N` (applied to every commanded team); system-property form is `rwcommander.team<N>.ai_personality` etc. |

### Modular architecture (5-phase lifecycle, ONNX boundary)

The commander uses a Hybrid Utility AI + optional two-layer ONNX design. Regular code handles all mod parsing, math, map analysis, Outcome Memory, safety guards, and unit micro; ONNX only advises on the single highest-level focus at a throttled cadence. The engine's built-in AI keeps executing every tick.

**Naming:** `Layer2Controller` + `team_strategy.onnx` is the **Team Strategy** layer (macro); `Layer1Controller` + `individual_tactic.onnx` is the **Individual AI** layer (tactical). This matches the existing `layers.layer1` / `layers.layer2` log fields.

**Five phases:**
1. **Load (startup, before match):** `CommanderConfig` loads global settings plus the commanded team's per-AI overrides; `CommanderArchitecture.load` attempts to load both ONNX focus models into memory once. Missing/corrupt models set the fallback state and are never fatal.
2. **Init (`onMatchInit` / `reset`):** `ModProfiler` scans the combined active mod pool into `ModProfile` (nothing hardcoded by unit name); `TacticalMapAnalyzer` detects map domain, resource nodes, chokepoints, retreat anchor and rally point; Outcome Memory, belief state, opponent model and RNG seed are initialized fresh. Per-match state is wiped on a new match and on team switch.
3. **Live loop (two speeds):**
   - Fast loop: Outcome Memory update, stalemate timer, enemy-contact tracking and feasibility checks.
   - Throttled architecture: Individual AI every `archIndividualTicks` (2 s) and Team Strategy every `archTeamTicks` (8 s), with an emergency interrupt when the base is under attack and HQ hull is below `archEmergencyBaseHpFraction` (cooldown `archEmergencyTicks`).
4. **Event refresh:** tech unlocks / map changes refresh the profiler; `FeasibilityGuard` supplies reachability and deadlock safety; stale focuses are re-evaluated under the hysteresis lock.
5. **Close/Cleanup (`onMatchEnd`, `close`):** clears per-match state, closes ONNX sessions, resets Outcome Memory and logs/reports.

**Mod-agnostic unit stats (table + runtime discovery):**
- `assets/mechanics-stats.tsv` contains **400 rows**: 116 from the RWX INI tree (`rwx-ini`), 14 documented classic defaults (`classic-default`), 23 from Moo's Defence Agency v3.1 (`mda-v3.1-ini`) and 247 from AEA Mod Pack 1.6 (`aea-v1.6-ini`). Mod rows win on duplicate ids; the source column stays distinct. Regenerate with `python tools/generate_stats.py`; every row comes from INI definitions or classic defaults, with no hand-tuned balance numbers.
- Resolution order for any type id: **declared TSV row first** (keeps the table authoritative), then the **runtime-learned cache**, then the safe unknown fallback (price 300, HP 500, DPS 20). `CounterMatrix.power(typeId)` uses the same resolution, so an unseen mod unit is not valued as a 300-credit tank once it has been observed.
- Runtime discovery: `ObservationSnapshot.learnRuntimeStats()` reads `UnitRuntimeState.properties` plus typed fields for every live own unit and fog-visible enemy on first sighting and caches typeId -> learned stat. Price is `price.credits + price.energy` (1x) `+ 4 * sum(price.resource.*)` (documented 4x weight for any non-credit resource); `unit.movement`, `unit.attack`, `unit.building`, `unit.mobile` and maxHealth/shield/armor/radius/airborne are read from typed fields with property fallbacks. Each newly learned type logs one `[RWCommander] learned runtime stat ...` line; later sightings do not relearn or repeat the log.
- Unknown-type air handling: `Layer1Controller` and `OptionGenerator` pass the unit's actual `getAirborne()` flag into `UnitStatTable.getOrUnknown`, so unknown airborne enemies are classified AIR and filtered by `canHitAir`/`canHitGround` correctly. No DPS/range self-calibration is performed; unknown combat values keep the documented constants.

**Mod-agnostic profiler (Phase 2):**
- Sanitizes broken/free units (`cost=0`, `hp=0`, `build_time=0`, `NaN`, `Infinity`) with safe denominators; returns finite profiles.
- Multi-label capability vector (0..1): `combat_ground`, `combat_air`, `anti_air`, `artillery`, `mobility`, `tankiness`, `harvester_income`, `builder_power`, `transport_cap`, `vision_scout`, plus superweapon detection from stats only.
- Cost-normalized metrics relative to the active pool: `effective_hp_per_cost`, `dps_per_cost`, `income_per_cost`, `payback_time_seconds`, `lanchester_per_cost`, and attack-priority (0..1).
- Critical infrastructure ranking: tech gatekeepers, money generators (buildings and units by ROI/payback), early defenses.

**Tactical map (`rwcommander.arch.TacticalMapAnalyzer`):** derives `land_only`, `naval`, `island`, or `mixed` from terrain, finds resource nodes, chokepoints, high-value attack zones, safe retreat anchors and rally points.

**FeatureEncoder (`rwcommander.arch.FeatureEncoder`):** packs a fixed-order normalized `float32` vector (64 team features; 69 individual features = 64 + 5 team-directive one-hot) with all values finite and clamped to `0..1`. Any null/missing snapshot encodes to a safe zero vector.

**Optional ONNX focus models:**
- `assets/models/team_strategy.onnx` — input `[1,64]`, output `[1,5]` in `TeamDirective.ALL` order (`Coordinate_Push`, `Team_Defend`, `Tech_Race`, `Map_Control`, `Economic_Boom`).
- `assets/models/individual_tactic.onnx` — input `[1,69]`, output `[1,7]` in `TacticalFocus.ALL` order (`Expand_Economy`, `Defend_Choke`, `Flank_Harass`, `Retreat_And_Regroup`, `Send_Scout`, `Tech_Up`, `Push_Objective`).
- Both are tiny local files (about 1.7 KB and 2.4 KB), generated by `tools/generate_focus_models.py`.
- Final score = `(1 - archOnnxWeight) * utility + archOnnxWeight * onnx_probability`. If `archUseOnnx=false`, a model is missing/corrupt, or inference throws, the layer runs as 100% Utility AI (`RULES_FALLBACK` / `ERROR_FALLBACK`) and the match continues.
- Dual-trigger hysteresis (`HysteresisLock`): a locked focus only switches when the new candidate beats it by `archSwitchMargin` after the lock timer, or immediately on an emergency interrupt; `archStalemateTicks`/`archStalemateBias` add pressure when nothing happens for a long time.
- Architecture decisions are logged as `[RWCommander] architecture ...` lines, shown in the HUD as `[ARCH] ...`, and written to each journal entry under `architecture` with mode, utility, ONNX probabilities, blended scores and evidence.
- **Command authority:** the architecture's Layer-2 and Layer-1 focus hints are authoritative for order selection whenever present. If the exact hint is not legal in the current snapshot, `DecisionEngine.resolveAuthority` picks the closest legal option deterministically from the focus preference order; NLI never produces an order while an architecture hint exists. Base-under-attack emergency can override any hint and is never overridden. Every journal entry records `authority`, `authorityReason`, `architectureHint`, and `nliChoice` for both layers.

**Outcome Memory (in-match only, no ONNX retraining):** if more than `archOutcomeLossFraction` of local credit value is lost inside `archOutcomeWindowTicks`, the sector is marked HAZARDOUS with a decaying penalty on rebuilding/rallying/clumping there. Spotting a superweapon (derived from stats) or a burst-AoE catastrophe latches a slowly decaying superweapon threat flag that biases toward spreading out and flank/push play.

## Build and test

Prerequisites are already in this folder: JDK 25 at `tools/jdk-25.0.5.1+2`, `libs/onnxruntime-1.32.0.jar`, and the built mod API jar at `rwx/mod-api/build/libs/mod-api-1.2.1.jar`.

```bash
cd "Desktop/RW_Commander_DecisionClassifier"
bash rw-commander-mod/build.sh          # writes dist/rw-commander.jar
python dev-tests/run_regression.py     # full suite, 132 checks (includes 9000-tick soak)
python dev-tests/run_regression.py --quick   # skip the 9000-tick soak (119 checks)
python tools/generate_stats.py         # regenerate the 400-row mod-aware mechanics-stats.tsv
# Milestone 1 architecture probe (80 checks: profiler, map, FeatureEncoder, Utility AI,
# per-AI settings, Outcome Memory, ONNX focus models, pure-Utility/error fallbacks, clean close)
# Architecture fixes probe (21 checks: NLI default off, cadence defaults, target features,
# stalemate pressure, missing-HQ emergency, comments)
# Runtime stat probe (25 checks: unknown-air flag call sites, MDA/AEA table rows and
# duplicate precedence, CounterMatrix prices, runtime property learning, guards)
# CommandAuthorityProbe 15 checks, CommanderLogicProbe 33 checks, TeamShareProbe 27 checks
# compiled/run with the JDK and the mod + mod-api + onnxruntime + RWX desktop jars on the classpath
```

The regression suite runs real headless matches (`io.github.rwx.DesktopMain --headless --map=... --ticks=...`) and checks:

1. **Baseline fog filter, journal schema, report** — production default (NLI off): hidden enemies/pools dropped, 7 decisions at exact ticks, focus ONNX architecture authority, Layer 1 120-tick cadence, latency, report sections.
2. **Hidden army / hidden resource pool invariance** — a map with 3 extra hidden team-0 buildings and 1 extra hidden pool produces identical classifier inputs (summary, visible enemies, tracks, explored pools, counters, own state) while `rawEnemies`/`rawPools` in the audit counters prove the extra entities existed and were filtered.
3. **Rules-only mode** — explicit `useClassifier=false` still plays and decides, with focus ONNX architecture authority.
4. **NLI diagnostic ON: one inference error** — falls back for that cycle, then recovers to ONNX; focus architecture stays authoritative.
5. **NLI diagnostic ON: repeated inference errors** — after 3 consecutive failures, NLI rules-only for the rest of the match; the match continues.
6. **NLI diagnostic ON: corrupt model** — NLI unavailable, rules-only, focus architecture continues.
7. **Two-layer classifier** — Layer 1 single-AI control and Layer 2 team commander both run and log separately.
8. **Visible enemy and enemy movement log** — visible enemies produce Layer 1 orders; emergency cadence verified at 30-tick spacing; movement events record moving/continues/stopped/changedDirection and lost-sight.
9. **New match in the same session** — the old journal/report are closed and a new matchId, journal, HUD lines, and enemy monitor start fresh.
10. **Log privacy rule** — by default only a spectator, the commander's own team, or an ally in the same ally group can view the log; enemies cannot. For local single-player testing against a commander-controlled AI opponent, set `hudShowAllTeams=true` (already set in `RW_Commander_Playtest/commander-logs/commander.properties`) to show the Commander Log overlay to the local player's team.
11. **Team switch** — the commander can move to another AI team (enemy or ally), resetting the journal for the new team.
12. **1v1 spectator match** — no human team; default AI (team 1) vs classifier AI (team 2) with the commander on team 2. 16 regular decisions (plus any emergency interrupts), NLI off with focus ONNX architecture authority, 0 errors, 0 failed orders; both AIs build and produce units, and the classifier AI destroys the default AI's Command Center while the mod keeps running.
13. **Modded match (MDA + AEA enabled in a temporary run home)** — both third-party mods load, zero `unknown mechanic` warnings, zero runtime-learned stat types (all their ids are in the table); the source mod folders are copied read-only and never modified.
14. **Soak** — 9000 ticks, default cadence, journal integrity, no rejected orders, latency, final report.

### Verified vs not yet verified

Verified by automated headless runs (see `dev-tests/runs/`):

- Mod discovery/registration in the real game runtime, fog filtering with engine fog grid, 9000-tick match continuity, local ONNX scoring, abstention, rules fallback, error fallback, corrupt-model fallback, journal/report generation, latency and memory measurements.
- 1v1 AI-vs-AI spectator-equivalent match with enemy contact: visible enemy tracks, enemy movement log (including lost sight), class-scaled decision latency, and default AI's Command Center destroyed by the classifier AI.
- Same-session new-match reset: fresh journal/report/matchId and HUD overlay clearing; log privacy helper checks for spectator, own team, ally, and enemy.

Verified in the live GUI (RWX 1.2.1 window, archived in `dev-tests/live-run-before-fix/`):

- Historical live run (before the NLI-off production default): the mod loaded into the running game, used the local ONNX NLI model, and ran the full decision loop live: 162 decisions, 161 ONNX (99.4%) + 1 inference-timeout fallback (1067 ms > 1000 ms; repeated prior legal choice), 0 errors counted, 0 failed orders (156 submitted), 8 submit-time vetoes with legal fallbacks, 6 abstentions; classifier p50 445 ms, p95 828 ms; final report written cleanly. That run was the main-menu background demo (before the menu-skip fix); the current jar ignores the demo and only commands real matches.

Not yet verified (requires your live play test):

- A human-vs-AI GUI match on your installation.
- Head-to-head win rate against a plain Impossible AI.
- Manual spectator UI interaction in the GUI (the automated 1v1 uses the headless runner, which has no local human team).

## Planning documents

- `EXECUTION_PLAN.md` — build order and acceptance gates
- `RW_FogLegal_CommanderClassifier_Plan.md` — design rationale (fog legality, decision bundles, anti-cheat invariants)
- `JevLocal_Gaming_Analysis.md` — earlier model comparison for local decision classifiers
