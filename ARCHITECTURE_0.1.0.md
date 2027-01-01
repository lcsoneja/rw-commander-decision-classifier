# RW Commander Decision Classifier — Architecture

> **Document status: Authoritative / Canonical**
>
> This document is the canonical architecture description for the RW Commander Decision Classifier. Every statement below is based on the current source tree and the current built artifact, not on older notes or earlier architecture drafts.

## Header Block

| Field | Value |
| --- | --- |
| Document status | **Authoritative / Canonical** |
| Date | **2027-01-01** |
| Mod name | **RW Commander Decision Classifier** |
| Mod id | `rw-commander-classifier` |
| Version | **0.1.0** (from `rw-commander-mod/mod.toml`) |
| Author | Drewboy |
| Minimum game version | `1.15` (RWX JVM mod fork) |
| Entrypoint | `rwcommander.CommanderMod` |
| Project root | `<project-root>` |
| Built jar path | `<project-root>\dist\rw-commander.jar` |
| Deployed playtest jar | `<playtest-root>\mods\units\rw-commander.jar` |
| Jar size | **45,359,438 bytes** (43.3 MiB / 0.045 GB) |
| SHA-256 | `0a2ffbc63c591ab0b0d31ef5e86996536345fa42aac518d35e7dde87c24a7e71` |
| Jar entry count | **209** entries |
| Runtime | Java 25 (`tools/jdk-25.0.5.1+2`), ONNX Runtime 1.32.0 bundled, Compose HUD |

### Exact build and deploy commands

Run from the project root:

```bash
# Build (compiles core Java, compiles the Compose HUD, bundles ONNX Runtime + models + TSV,
# writes rw-commander-mod/dist/rw-commander.jar and copies it to dist/rw-commander.jar)
bash rw-commander-mod/build.sh

# Verify artifact identity
sha256sum dist/rw-commander.jar
stat -c '%s %n' dist/rw-commander.jar

# Deploy into the playtest game folder
cp "$HOME/Desktop/RW_Commander_DecisionClassifier/dist/rw-commander.jar" \
   "$HOME/Desktop/RW_Commander_Playtest/mods/units/rw-commander.jar"
```

`rw-commander-mod/build.sh` performs these concrete steps:

1. Compiles `rw-commander-mod/src/rwcommander/*.java`, `arch/*.java`, and `engine/*.java` with `tools/jdk-25.0.5.1+2/bin/javac` against `rwx/mod-api/build/libs/mod-api-1.2.1.jar`, `libs/onnxruntime-1.32.0.jar`, and the RWX game jar.
2. Compiles the Kotlin/Compose HUD with `rwx/gradlew --offline -p rw-commander-mod/hud compileKotlin`.
3. Copies `mod.toml`, unpacks ONNX Runtime into the staged jar, strips macOS `.dSYM` bundles and `META-INF`, and copies exactly these assets:
   - `assets/mechanics-stats.tsv`
   - `assets/models/team_strategy.onnx`
   - `assets/models/individual_tactic.onnx`
4. Builds `rw-commander-mod/dist/rw-commander.jar` and copies it to `dist/rw-commander.jar`.

### Artifact contents of note (verified against current jar)

The current jar contains the two focus ONNX models and the optional mechanics table, and contains **no MobileBERT/NLI model, vocabulary, or NLI classes**:

```text
assets/
assets/mechanics-stats.tsv
assets/models/
assets/models/individual_tactic.onnx
assets/models/team_strategy.onnx
mod.toml
rwcommander/arch/FocusModel.class
rwcommander/arch/FocusModelLoader.class
... (209 entries total)
```

Model sizes and hashes:

| Asset | Bytes | SHA-256 |
| --- | ---: | --- |
| `assets/models/team_strategy.onnx` | 1,688 | `2e76788d9939ab5f68d1e32682504367c07532e0eac0beae1b94dad111c19211` |
| `assets/models/individual_tactic.onnx` | 2,390 | `9f22c83337064d82a81186ffae4065bf2f63d7998603a060b1d625e91aae6650` |

---

## 1. Purpose and Scope

RW Commander Decision Classifier is a local, offline **commander layer** for an AI-controlled team in Rusted Warfare (on the RWX fork with JVM mod support). It does not replace the game's AI or control units every tick. Instead it:

- observes only information the commanded team is legally allowed to know (fog-legal);
- tracks visible contacts and remembered/explored information;
- generates legal, priced command options for two command layers;
- runs two small frozen ONNX focus classifiers plus a deterministic Utility-AI blend to choose each layer's high-level focus;
- turns the focus into a legal order through a deterministic authority/fallback path;
- submits the resulting command through the RW mod API and records every decision in JSONL journals and a post-game report.

The built-in game AI remains the controller of individual units on every tick (`AiPlayerMode.GAME_AI`); this mod adds the strategic/tactical commander on top. The mod uses **no network, no cloud service, no API key, no telemetry, and no online or offline training** at runtime. Model weights are frozen and are not updated during play.

The MobileBERT NLI classifier is removed from the production code and jar. The only ONNX models are the two focus classifiers (`team_strategy.onnx` and `individual_tactic.onnx`).

### What “done” means for a decision

A commander cycle is complete when, for each configured team:

1. a fog-legal `ObservationSnapshot` has been built;
2. both option layers have been generated and veto-validated;
3. the architecture/Utility blend has produced a focus hint for the due layers;
4. the deterministic authority resolver has selected a legal option (or a documented fallback);
5. the chosen order has been revalidated at submit time, executed (unless `observeOnly`), and recorded in both the game log and the journals;
6. a checkpoint report is written every `reportCheckpointDecisions` decisions (default 5), and a final report is written when the match ends.

---

## 2. High-Level Architecture

The mod is a single JVM mod jar with three cooperating subsystems inside one process:

1. **Game/engine bridge (`CommanderMod`, `EngineBridge`, `HudBridge`, `EnemyMovementLogger`, `ActionExecutor`)** — hooks RW mod API schedulers, observes game state, submits commands, writes the HUD/menu/log output.
2. **Commander (two-layer architecture)** — `CommanderArchitecture` owns perception, the two focus models, Utility AI, and the decision journal; `Layer2Controller` = Team Strategy; `Layer1Controller` = Individual AI.
3. **Deterministic command selection and execution** — `OptionGenerator` (team commander legal bundles), `rwcommander.Layer1Controller` (single-AI unit-control bundles), `Validator`, `FeasibilityGuard`, `DecisionEngine`, `ActionExecutor`, `CommanderConfig`.

```mermaid
flowchart TD
    G[RWX game / mod API] --> CM[CommanderMod<br/>schedulers, lifecycle, HUD]
    CM --> EB[EngineBridge<br/>observation API, fog grid]
    EB --> OS[ObservationSnapshot<br/>own units, visible enemies, pools, resources]
    OS --> TR[ContactTracker + ContactTracker tracks]
    OS --> US[UnitStatTable<br/>runtime-first learning]
    US --> MP[ModProfiler -> ModProfile<br/>UnitProfile / CapabilityVector]
    OS --> TM[TacticalMapAnalyzer -> TacticalMapState]
    OS --> PM[BeliefState / ThreatMatrix / EconomyProjector / OutcomeMemory]

    subgraph ARCH[CommanderArchitecture]
      L2[Layer 2: Team Strategy<br/>team_strategy.onnx, 64 -> 5]
      L1[Layer 1: Individual AI<br/>individual_tactic.onnx, 69 -> 7]
      UA[UtilityAI + DecisionDecoder<br/>blend, personality, hysteresis]
      L2 --> UA
      L1 --> UA
      L2 --> L1
    end

    OS --> ARCH
    MP --> ARCH
    TM --> ARCH
    PM --> ARCH

    ARCH -->|TeamDirective -> hint expand/defend/.../hold| DE[DecisionEngine]
    ARCH -->|TacticalFocus -> hint L1_DEFEND/.../L1_HOLD| DE
    OS --> OG[OptionGenerator<br/>Team Commander options]
    OS --> L1O[rwcommander.Layer1Controller<br/>Single AI Control options]
    OG --> V[Validator + FeasibilityGuard]
    L1O --> V
    V --> DE
    DE --> AE[ActionExecutor]
    AE --> G
    DE --> J[DecisionJournal<br/>commander-*.jsonl, architecture-*.jsonl]
    J --> PR[PerformanceReport<br/>report-*.txt]
    CM --> HUD[HudBridge -> Compose HUD / in-game menu]
```

### Component inventory

| Component | Class / file | Responsibility |
| --- | --- | --- |
| Mod entrypoint | `rwcommander.CommanderMod` (`src/rwcommander/CommanderMod.java`) | Lifecycle, registration, schedulers, observation orchestration, validation, execution, logging, multi-team children, HUD/menu, new-match reset |
| Engine bridge | `rwcommander.EngineBridge` | Wraps RW mod API queries (units, buildings, terrain, map path, fog grid, team state) into plain data |
| Stats table | `rwcommander.UnitStatTable`, `UnitStat` | Runtime-first unit/building learning; optional legacy TSV fill-in |
| Mod profiler | `rwcommander.arch.ModProfiler`, `UnitProfile`, `ModProfile` | Builds per-type capability vectors, cost, DPS, payback, Lanchester, attack priority |
| Tactical map | `rwcommander.arch.TacticalMapAnalyzer`, `TacticalMapState`, `TerrainGrid` | Terrain passability, domain, chokepoints, resource nodes, retreat anchor, rally point |
| State models | `arch.BeliefState`, `arch.ThreatMatrix`, `arch.ThreatSummary`, `arch.OpponentModel`, `arch.EconomyProjector`, `arch.OutcomeMemory` | Opponent hypothesis probabilities, threat summary, economy projection, short-window outcome/hazard memory |
| Feature encoder | `rwcommander.arch.FeatureEncoder` | Deterministic 64-float normalized input for both focus models |
| Focus models | `rwcommander.arch.FocusModel`, `FocusModelLoader` | Local ONNX Runtime sessions; validates input length, handles softmax, never returns NaN |
| Layer 2 | `rwcommander.engine.Layer2Controller`, `TeamDirective` | Team Strategy focus (`Coordinate_Push`, `Team_Defend`, `Tech_Race`, `Map_Control`, `Economic_Boom`) |
| Layer 1 | `rwcommander.engine.Layer1Controller`, `TacticalFocus` | Individual AI focus (`Expand_Economy`, `Defend_Choke`, `Flank_Harass`, `Retreat_And_Regroup`, `Send_Scout`, `Tech_Up`, `Push_Objective`) |
| Utility + decoder | `engine.UtilityAI`, `engine.DecisionDecoder`, `arch.Personality`, `engine.DecisionRandomizer`, `engine.HysteresisLock` | Deterministic utility vectors, ONNX blending, personality/randomness, hysteresis locking, outcome-memory penalties |
| Team sharing | `engine.TeamStrategyBoard`, `engine.UnitAssignmentTracker` | Allied-group shared directives and expansion claims; idle-unit sweeper |
| Team-commander options | `rwcommander.OptionGenerator`, `DecisionOption` | Legal priced bundles: `expand`, `defend`, `produce`, `scout`, `attack`, `retreat`, `hold` |
| Single-AI options | `rwcommander.Layer1Controller` | Legal tactical bundles: `L1_DEFEND`, `L1_ENGAGE`, `L1_REGROUP`, `L1_SCOUT`, `L1_HOLD` |
| Legality | `rwcommander.Validator`, `engine.FeasibilityGuard` | Veto checks (resources, units, map bounds, cooldowns, dwell, repeat cap) and architectural feasibility/guard constraints |
| Order selection | `rwcommander.DecisionEngine` | Authority resolution, deterministic aligned fallbacks, emergency override, final rules fallback |
| Execution | `rwcommander.ActionExecutor` | Revalidates at submit time, builds `UnitCommandType` commands, submits via RW API, returns order summary/result |
| Journals | `rwcommander.DecisionJournal` | Append-only JSONL: one line per decision, one line per architecture evaluation |
| Report | `rwcommander.PerformanceReport` | Human-readable performance report written every 5 decisions (checkpoint) and at match end |
| HUD/menu | `rwcommander.HudBridge`, `hud/src/main/kotlin/rwcommander/CommanderHud.kt` | In-game commander log overlay and pause-menu history/team selector, privacy-gated by team |
| Enemy monitor | `rwcommander.EnemyMovementLogger`, `ContactTrack` | Fog-legal enemy movement log (visible enemies only) |

---

## 3. Decision Pipeline End to End

### 3.1 Registration and lifecycle

At `CommanderMod.init()`:

1. `launchDir = System.getProperty("launch.dir", ".")`.
2. `CommanderConfig.load(launchDir)` reads configuration (see §7).
3. If `<launch.dir>/commander-logs/commander.properties` does not exist, `CommanderConfig.writeDefaultIfAbsent(...)` creates it with every default key.
4. If `commandedTeams` contains multiple teams and `teamStrategyShare=true`, a shared `TeamStrategyBoard` is created; the primary `CommanderMod` owns the UI and one child `CommanderMod` is started for each additional team, each with its own config (`team<N>.*` overrides), match id, journal, and report.
5. `startRuntime(...)` initializes `UnitStatTable` (empty in runtime-first mode unless `useLegacyTsv=true`), `CounterMatrix`, `SituationSummarizer`, `OptionGenerator`, `rwcommander.Layer1Controller`, `UnitAssignmentTracker`, `Validator`, `FeasibilityGuard`, `DecisionEngine`, and `CommanderArchitecture`.
6. The mod registers an external AI agent definition (`AGENT_ID`) and configures the target team with `AiPlayerMode.GAME_AI` and an `AiControlScope` covering that team, so the built-in AI remains in control and the commander layer sits above it.
7. Schedulers are registered:
   - `onFastTick` every **10 ticks** — lifecycle, new-match detection, pending job completion, team switching, defeat detection.
   - `onDecisionTimer` every **`tickIntervalTicks`** (default 480 ticks = 8 s) — full commander decision; also scheduled once after `min(60, tickIntervalTicks)` ticks so the first decision occurs near tick 60.
   - `onArchitectureTimer` every **`archEmergencyTicks`** (default 30 ticks = 0.5 s) — lightweight observation, focus-layer refresh when due, base-attack emergency interrupt, idle-unit sweeper.
   - `onEnemyMonitor` every **`enemyMonitorTicks`** (default 60 ticks = 1 s) when `enemyMovementLog` or `enemyHudUpdates` is on.
8. Logging: the default journal directory is `<launch.dir>/commander-logs` (or `logDir` if set). Files are created lazily on first write.

Menu background battles (`EngineBridge.isMenuBackground()`) are explicitly ignored on every hook, so the main-menu demo produces no decisions, orders, or logs.

### 3.2 Decision cycle (`onDecisionTimer`)

1. Skip if a previous `pendingJob` is still classifying, or if the menu background is active.
2. `checkMatchChange(api)`: a large tick drop (`tick + 60 < lastObservedTick`) or a changed map path calls `resetForNewMatch(api)`, producing a fresh `matchId` (`t<team>-yyyyMMdd-HHmmss`), new journals and new stats. Test hook `testNewMatchTick` can force a reset at a configured tick.
3. `observe(api, true)` builds the fog-legal `ObservationSnapshot`; terminal/defeated snapshots go to `handleTerminal(api)` and a final report.
4. `updateOutcomeTracking(snap)` and `summarizer.summarize(snap)` (summary capped at `maxSummaryWords`, default 240).
5. Detect `baseUnderAttack`, compute `baseHpFraction`, call `architecture.eventRefresh(...)`, refresh team sharing context.
6. `architecture.evaluate(snap, baseUnderAttack, baseHpFraction, tick)` runs whichever focus layers are due and appends an architecture journal record if any layer ran.
7. Generate `layer1Options` via `rwcommander.Layer1Controller` (Single AI Control: `L1_DEFEND`, `L1_ENGAGE`, `L1_REGROUP`, `L1_SCOUT`, `L1_HOLD`) when `layer1Enabled=true`.
8. Generate team-commander `options` via `OptionGenerator` (`expand`, `defend`, `produce`, `scout`, `attack`, `retreat`, `hold`).
9. `Validator.validate(...)` applies resource/unit/map/cooldown/dwell/repeat-cap vetoes to both option lists; `FeasibilityGuard` applies architecture-driven feasibility constraints.
10. `DecisionEngine.startLayered(...)` resolves the final option for both layers using the architecture hints and deterministic authority rules.
11. On `onFastTick`, `applyPending(api)` hands the job to `finishDecision(...)` which revalidates, executes, records, and reports.

### 3.3 Observation and fog legality (`observe`)

`ObservationSnapshot` is the single input object passed to the option generators, profiler, feature encoder, and journal. It contains:

- `tick`, `frameId`, `matchId`, `targetTeam`, map geometry (`mapWidthTiles`, `mapHeightTiles`, `tileWidth`, `tileHeight`, world width/height);
- economy: `credits`, `energy`, `resources`, `production`, `incomePerMin`, `warnings`;
- `own` units/buildings (`List<UnitRuntimeState>`), `visibleEnemies`, raw `rawPools` and fog-filtered `knownPools` (including allied claim metadata);
- `explored` boolean grid, `tracker` (`ContactTracker`), `stats` (`UnitStatTable`), `counters` (`CounterMatrix`), `counterPicksByEnemyType`, `tacticalMap`;
- `baseX`, `baseY`, `terminal`, `defeated`, `fogNote`, `summaryText`, `summaryWords`;
- fog audit counters: `auditRawEnemies`, `auditVisibleEnemies`, `auditRemembered`, `auditRawPools`, `auditKnownPools`;
- helper views: `ownBuildings()`, `ownCombatUnits()`, `ownBuilders()`, `ownFactories()`, `visibleEnemiesNearBase(radius)`, `ownCombatPower()`, `visibleEnemyPower()`.

Fog legality is enforced before any option is generated:

1. Engine fog grid is used first (`EngineBridge` reads the map's fog state and tile scaling, default 0.05); own sight radii are the fallback when the grid is unavailable.
2. Hidden enemies and hidden resource pools are dropped from the snapshot; `auditRawEnemies`/`auditRawPools` keep the pre-filter totals only for audit. They are never used as commander knowledge.
3. Previously seen contacts live in `ContactTracker` with decaying confidence and age; pools once explored are remembered in `knownPools`.
4. Hidden-map regression check (§9) verifies that adding hidden enemies/pools leaves classifier input and the first chosen option unchanged.

### 3.4 Option generation and legality

**Team Commander options (`OptionGenerator`)** use `DecisionOption` and carry `id`, `kind`, `summary`, `hypothesis`, `cost`, `resourceCost`, `targetTypeId`, `action`, `unitIds`, target coordinates/ids, `feasible`, `infeasibleReason`, `vetoReason`, `note`. Option ids are:

| Option id | Typical kind | Purpose |
| --- | --- | --- |
| `expand` | `BUILD` or `CUSTOM_ACTION` | Build/produce economic structures or claim a resource pool |
| `defend` | `ATTACK_MOVE` | Defend base against visible threats |
| `produce` | `CUSTOM_ACTION` | Queue production on available factories |
| `scout` | `MOVE` | Move/adapt fast units to scout |
| `attack` | `ATTACK_MOVE` | Attack a visible/enemy target |
| `retreat` | `MOVE` | Pull damaged units back |
| `hold` | `HOLD` | Deliberate no-op |

**Single AI Control options (`rwcommander.Layer1Controller`)** use the same `DecisionOption` shape with ids `L1_DEFEND`, `L1_ENGAGE`, `L1_REGROUP`, `L1_SCOUT`, `L1_HOLD` and kinds `ATTACK_MOVE`, `MOVE`, `HOLD`.

`ActionExecutor` supports these option kinds when executing: `BUILD`, `CUSTOM_ACTION`, `MOVE`, `ATTACK_MOVE`, `PATROL`, `ATTACK_UNIT`, `GUARD_UNIT`, `REPAIR_UNIT`, `RECLAIM_UNIT`, `LOAD_INTO_UNIT`, `LOAD_UP_UNIT`, `STOP`, `SET_RALLY`, and `HOLD` (no command).

**`Validator.validate(...)` veto rules** (applied to every feasible non-HOLD option):

| Check | Veto reason string |
| --- | --- |
| Non-HOLD option has no units | `no unit available` |
| Any assigned unit id is missing from current snapshot | `unit no longer available` |
| `resourceCost` not affordable | `not enough resources (<shortfall>)` |
| `expand`/`produce` with empty `resourceCost` and `credits < cost` | `not enough credits` |
| Target outside map bounds | `target outside map` |
| Cooldown active for this option id | `cooldown (<n> ticks left)` |
| Posture change during `dwellMinTicks` (except emergency `defend` when base under attack) | `dwell (<n> ticks left)` |
| Same posture repeated `maxConsecutiveRepeats` times | `repeat cap (<n>)` |

`FeasibilityGuard` additionally updates from `ModProfile`, `TacticalMapState`, and `OutcomeMemory` and can mark options infeasible according to architecture constraints (terrain/domain/hazard).

### 3.5 Architecture evaluation (two focus layers)

`CommanderArchitecture.evaluate(...)` runs inside the decision timer and also inside the 30-tick architecture timer. Each layer has its own cadence and lock:

| Layer | Journal role | Model file | Input → output | Default cadence | Default lock | Output |
| --- | --- | --- | --- | ---: | ---: | --- |
| Team Strategy | `layer2` / `layer2-team-commander` | `team_strategy.onnx` | 64 → 5 | `archTeamTicks` = 480 ticks (8 s) | `archTeamLockTicks` = 3600 ticks (60 s) | `TeamDirective` |
| Individual AI | `layer1` / `layer1-single-ai` | `individual_tactic.onnx` | 69 → 7 | `archIndividualTicks` = 120 ticks (2 s) | `archIndividualLockTicks` = 1200 ticks (20 s) | `TacticalFocus` |
| Emergency check | both | n/a | n/a | `archEmergencyTicks` = 30 ticks (0.5 s) | n/a | Immediate interrupt when base is under attack and HQ hull fraction `< archEmergencyBaseHpFraction` (0.75) |

Ordering in `evaluate(...)`: Team Strategy is evaluated first when due; its directive is published to/read from `TeamStrategyBoard` (if sharing is enabled); Individual AI is evaluated afterwards when due and receives the effective team directive (`effectiveDirective(tick)`), which may come from the ally-group leader. If Team Strategy is not due on a given tick, Individual AI still runs using the last effective directive.

Both layers use the same pipeline:

1. `FeatureEncoder.encode(...)` builds the 64-slot normalized feature vector (§5.2). All values are clamped to `[0,1]`; NaN/Infinity become 0.
2. Team Strategy uses the 64 base features. Individual AI appends a 5-slot one-hot of the effective Team Strategy directive (`Layer1Controller.TEAM_ONE_HOT_OFFSET = 64`), giving 69 inputs.
3. Utility AI produces a deterministic utility vector: `UtilityAI.teamUtilities(...)` for the 5 team directives, `UtilityAI.individualUtilities(...)` for the 7 tactical focuses.
4. If `archUseOnnx=true` and the ONNX session is loaded, the model predicts probabilities. The blended score is `final = (1 - archOnnxWeight) * utility + archOnnxWeight * onnxProb`, with `archOnnxWeight` default 0.35.
5. `DecisionDecoder` applies personality, top-K/randomness (`archRandomness` default 0.5, `archRandomTopK` 3, temperature `archModelTemperature` 0.08, seed `archRandomSeed` 20261226), outcome-memory hazard penalties/superweapon bias, stalemate pressure (`archStalemateTicks` 18000, `archStalemateBias` 0.25), and hysteresis locking (`archSwitchMargin` 0.20, lock ticks above).
6. A strict pivot priority is applied when conditions require it: Base Under Attack > Catastrophic AoE Threat > Failed Wave Counter > Economy/Tech.
7. The chosen focus is stored in `TacticalFocus` / `TeamDirective` with `priority`, `confidence`, `mode`, `evidence`, `suggestedOptionId`, and tick.

If the model fails to load or predict, the layer records a rules fallback mode (`rules-fallback` / `error-fallback`) and continues with deterministic Utility AI. Missing/corrupt models never stop the match. `DecisionJournal.Outcome.mode` values include `architecture`, `emergency`, and `rules`; `ArchitectureMode` constants are `onnx`, `onnx-emergency`, `abstain-fallback`, `rules-fallback`, `error-fallback`, `skipped`.

### 3.6 Authority resolution and order selection (`DecisionEngine`)

For each option layer, `DecisionEngine.resolveAuthority(options, focusHint, baseUnderAttack, layer)` resolves the final order in this exact priority order:

1. **Emergency override** — if `baseUnderAttack` is true, choose the first legal option from the emergency priority list. Authority = `architecture-emergency`; mode = `emergency`; reason = `base under attack` (plus `(hint <hint> overridden)` if the hint differed).
   - Team Commander emergency priority: `defend`, `produce`, `retreat`, `attack`, `scout`, `expand`, `hold`.
   - Single AI Control emergency priority: `L1_DEFEND`, `L1_REGROUP`, `L1_ENGAGE`, `L1_SCOUT`, `L1_HOLD`.
2. **Architecture focus hint, exact legal match** — if the hint option exists and `canBeChosen()`, choose it. Authority = `architecture`; mode = `architecture`; reason = `architecture focus hint`.
3. **Architecture focus hint, aligned legal fallback** — if the exact hint is infeasible, walk that hint's deterministic preference list (e.g. `expand` → `expand, produce, defend, attack, scout, retreat, hold`; `defend` → `defend, produce, retreat, scout, hold, attack, expand`; `attack` → `attack, produce, scout, defend, expand, hold, retreat`; `retreat` → `retreat, defend, produce, hold, scout, attack, expand`; `scout` → `scout, produce, defend, attack, expand, retreat, hold`; `hold` → `hold, defend, produce, scout, attack, retreat, expand`). Authority stays `architecture`; reason = `architecture focus hint <hint> infeasible; deterministic aligned fallback`.
4. **Rules fallback** — if no hint exists at all (startup, models disabled/unavailable, or architecture layer did not run), authority = `rules`; mode = `rules`; reason = `no architecture focus hint; deterministic rules fallback`; the deterministic rule priority is used (`L1_DEFEND`, `L1_REGROUP`, `L1_ENGAGE`, `L1_SCOUT`, `L1_HOLD`, `defend`, `retreat`, `expand`, `produce`, `attack`, `scout`, `hold`), skipping illegal options.

The team hint is the option id returned by `TeamDirective.suggestedOption(...)`; the individual hint is returned by `Layer1Controller.suggestedOption(...)`. Hints are therefore exact `DecisionOption.id` values, not free text.

### 3.7 Validation at submit, execution, and fallback

In `finishDecision(...)`:

1. A fresh observation is taken (`observe(api, false)`); on failure the decision snapshot is reused.
2. For the Single AI Control layer: if the chosen option is no longer legal, the deterministic rules option is substituted and `fallbackReason` records the substitution. The choice is revalidated against the fresh snapshot; if vetoed, `bestAlternative(...)` is tried, otherwise `L1_HOLD`. The layer then executes or records `hold: no command issued` / `observeOnly: ...`.
3. For the Team Commander layer: the same re-check is done, plus `allyClaimVeto(fresh, chosen)` to prevent duplicate ally expansion claims. If vetoed, the best alternative is tried; otherwise `hold`.
4. Non-HOLD options go through `ActionExecutor.execute(...)`, which revalidates the action against fresh state and submits a `UnitCommandType` command (or build/custom action). The result is recorded as `accepted` or `rejected: <message>`.
5. `recordExpansionClaim(...)` records successful non-HOLD expansion/production claims into `TeamStrategyBoard` for allied teams.
6. `stats` are updated, journals appended, in-game war-log and HUD lines emitted, and a checkpoint report written when `stats.decisions % reportCheckpointDecisions == 0`.
7. On any exception in a timer, the error is recorded in stats and the game log with `continuing` / `will retry next cycle`; the match is not aborted.

---

## 4. Architecture Decision Selection (Exact Contract)

### 4.1 The two classifiers and their option spaces

| Architecture layer | Model (classes) | Suggested option mapping |
| --- | --- | --- |
| Team Strategy (`layer2`) | 5 classes: `Coordinate_Push`, `Team_Defend`, `Tech_Race`, `Map_Control`, `Economic_Boom` | `TeamDirective.suggestedOption()`: `Team_Defend`→`defend`; `Coordinate_Push`→`attack`; `Map_Control`→`scout`; `Economic_Boom`→`expand`; `Tech_Race`→`produce`; none→`hold` |
| Individual AI (`layer1`) | 7 classes: `Expand_Economy`, `Defend_Choke`, `Flank_Harass`, `Retreat_And_Regroup`, `Send_Scout`, `Tech_Up`, `Push_Objective` | `Layer1Controller.suggestedOption()` maps each focus to a Single AI Control option (`L1_DEFEND`, `L1_ENGAGE`, `L1_REGROUP`, `L1_SCOUT`, `L1_HOLD`) as implemented in `rwcommander/engine/Layer1Controller.java` |

> Naming note: the codebase has two “Layer 1” names. `rwcommander.Layer1Controller` generates the **Single AI Control** option bundles (`L1_*`). `rwcommander.engine.Layer1Controller` is the **Individual AI** focus classifier that feeds that bundle layer. The Team Commander option bundles are generated by `rwcommander.OptionGenerator` and are fed by `rwcommander.engine.Layer2Controller` (Team Strategy). In the journals, `layer1` = Single AI Control outcome, `layer2` = Team Commander outcome.

### 4.2 Exact selection object recorded

In both `commander-<matchId>.jsonl` (top level for Team Commander, nested under `layer1` for Single AI Control) and in `DecisionJournal.Outcome`, the `selection` object is written by `DecisionJournal.appendSelection(...)` with exactly these fields:

```json
{
  "mode": "architecture",
  "evidence": "authority=architecture reason=architecture focus hint rules=expand legal=3",
  "rulesChoice": "expand",
  "authority": "architecture",
  "architectureHint": "expand",
  "authorityReason": "architecture focus hint",
  "legalOptions": 3
}
```

Field meanings:

- `mode`: `architecture` when an architecture hint was used (exact or aligned fallback), `emergency` when the base-under-attack override fired, or `rules` when no hint existed and the deterministic rule fallback chose the option.
- `evidence`: the one-line human-readable summary produced by `DecisionEngine`: `authority=<authority> reason=<authorityReason> rules=<rulesChoice> legal=<legalOptions>`.
- `rulesChoice`: what the plain deterministic rule priority would have chosen, computed before authority resolution.
- `authority`: `architecture`, `architecture-emergency`, or `rules`.
- `architectureHint`: the exact option id requested by the focus layer (empty string when none existed).
- `authorityReason`: exact reason string from `resolveAuthority(...)` (e.g. `architecture focus hint`, `base under attack`, or the aligned-fallback reason).
- `legalOptions`: count of options with `feasible && vetoReason == null` at selection time.

Alongside `selection`, each decision record also writes `chosen`, `executed`, `authority`, `architectureHint`, `authorityReason`, `fallbackReason`, `vetoSummary`, `ordersSubmitted`, `orderResult`, `latencyMs`, `architecture` summary, and the full option list.

### 4.3 Observed example from a current regression run

From a `dev-tests/run_regression.py` baseline run (match `t1-20261228-223159`):

```text
[RWCommander] layer1 #1 tick 60: L1_HOLD [architecture rules=L1_HOLD authority=architecture hint=L1_HOLD, 2 ms] -> hold: no command issued
[RWCommander] decision #1 tick 60: expand [architecture rules=expand authority=architecture hint=expand, 12 ms] -> accepted
[RWCommander] decision #2 tick 240: hold [architecture rules=hold authority=architecture hint=expand, 3 ms] -> hold: no command issued
```

For decision #1 the Team Commander selection was `mode=architecture`, `authority=architecture`, `architectureHint=expand`, `rulesChoice=expand`, `legalOptions=3`, `orderResult=accepted`. For the Individual AI layer in the same tick, `layer1.chosen=L1_HOLD`, `layer1.authority=architecture`, `layer1.selection.legalOptions=1`.

The corresponding architecture journal record (abridged) shows both focus models and their evidence:

```json
{
  "record": "architecture",
  "seq": 1,
  "tick": 60,
  "team": 1,
  "baseUnderAttack": false,
  "stalematePressure": 0.0,
  "modelStatus": "ready source=bundled-asset:assets/models/team_strategy.onnx,assets/models/individual_tactic.onnx teamIn=64 teamOut=5 individualIn=69 individualOut=7",
  "layer2": {
    "ran": true, "emergency": false,
    "directive": "Economic_Boom", "priority": 0.616, "confidence": 0.616,
    "mode": "onnx", "suggestedOptionId": "expand"
  },
  "layer1": {
    "ran": true, "emergency": false, "layer2Focus": "Economic_Boom",
    "focus": "Expand_Economy", "priority": 0.622, "confidence": 0.622,
    "mode": "onnx", "suggestedOptionId": "L1_HOLD"
  },
  "events": [
    "Layer 2 Team Strategy -> [Economic_Boom | focus=Expand_Economy]",
    "Layer 1 Individual AI -> [Expand_Economy | Team=Economic_Boom]"
  ]
}
```

### 4.4 Observed architecture-run mix (soak evidence)

In the 9000-tick regression soak run, the architecture ran on all regular decision ticks. Recorded selection mix: 41 architecture records total, of which Team Commander used `onnx` 25 times and `rules-fallback` 16 times; Individual AI used `onnx` 30 times and `rules-fallback` 31 times. The soak summary reported 19/19 architecture decisions, zero errors and zero failed orders. Whole-decision latency p50 was 2.29 ms and p95 26.96 ms.

---

## 5. Layers, Agents, and Data Model

### 5.1 The four decision-authority layers in one table

| Concept | Code owner | Option ids | Chosen by | Journal location |
| --- | --- | --- | --- | --- |
| Team Strategy focus classifier | `engine.Layer2Controller` | 5 directives | `team_strategy.onnx` + `UtilityAI.teamUtilities` + `DecisionDecoder` | `architecture-*.jsonl` → `layer2.directive` |
| Team Commander executable layer | `rwcommander.OptionGenerator` + `DecisionEngine` | `expand`, `defend`, `produce`, `scout`, `attack`, `retreat`, `hold` | Team Strategy hint → `DecisionEngine` authority → `ActionExecutor` | `commander-*.jsonl` top level / `layer2` |
| Individual AI focus classifier | `engine.Layer1Controller` | 7 focuses | `individual_tactic.onnx` + `UtilityAI.individualUtilities` + `DecisionDecoder` | `architecture-*.jsonl` → `layer1.focus` |
| Single AI Control executable layer | `rwcommander.Layer1Controller` + `DecisionEngine` | `L1_DEFEND`, `L1_ENGAGE`, `L1_REGROUP`, `L1_SCOUT`, `L1_HOLD` | Individual AI hint → `DecisionEngine` authority → `ActionExecutor` | `commander-*.jsonl` → `layer1` |

### 5.2 Units, buildings, and runtime-first stat learning

`UnitStatTable` is the single mechanics source. By default `useLegacyTsv=false`, so `UnitStatTable.empty()` starts with no rows; every type is learned from live `UnitRuntimeState` the first time it is observed.

Learning rules (`UnitStatTable.learn(...)`):

- Key: `unit.getTypeId()` (trimmed, non-empty).
- Runtime source: `unit.getProperties()` and typed live getters. Live instance flags are authoritative: `getCanAttack()` and `getCanMove()` win over stale generic properties; `unit.airborne` / `unit.air` properties are used only as fallback when live airborne is unavailable. Movement defaults to `AIR` if airborne, `NONE` if building, otherwise `LAND`; `unit.movement` property overrides if present.
- Price: `Economy.priceProperties(props, "price")` keeps every currency in `Map<String, Double>`; comparable cost is `Economy.comparableCost(priceMap)`. Unknown price fallback is `UNKNOWN_PRICE = 300.0`.
- HP, shield, armor, radius come from `getMaxHealth()`, `getMaxShield()`/`getShield()`, `getArmor()`, `getRadius()`, with unknown fallbacks `500.0`, `0.0`, `0.0`, `12.0`.
- Unknown range/reload/damage fallbacks are `150.0`, `1000.0`, `20.0` when attacking; `canHitGround`, `canHitAir`, `canHitSea` are permissive for unknown domains so unseen air/ground/sea targets are not silently excluded.
- First sighting logs one line: `[RWCommander] learned runtime stat typeId=<id> price=<...> hp=<...> ... source=runtime-properties`. Subsequent sightings update only if a tracked field changed; they do not re-log.
- `resolve(typeId)` returns runtime-learned stats first (exact id, then case-insensitive), then optional legacy TSV rows. `getOrUnknown(typeId, airborne, building)` returns a synthetic stat when the type has never been seen.

If `useLegacyTsv=true`, `assets/mechanics-stats.tsv` (38,091 bytes, 400 rows in the shipped table: vanilla + classic + MDA v3.1 + AEA 1.6, with mod rows winning duplicate ids) is loaded only to fill types never observed at runtime. Runtime observations still win even when a TSV row has the same id.

Buildings are modeled through the same `UnitStat`/`UnitProfile` path, with `isBuilding=true`, movement `NONE`, and `mobile=false` when building. Unit composition helpers distinguish buildings, builders, factories, harvesters, combat units, air/ground capability, etc.

### 5.3 Scaling, normalization, and composition

All numeric model inputs are scaled deterministically in `FeatureEncoder` (64 slots, all clamped to `[0,1]`, non-finite → 0). The exact slot indices are constants `S_CREDITS` (0) through `S_STALEMATE_PRESSURE` (63):

| Block | Slots | Scaling / meaning |
| --- | --- | --- |
| Economy | 0–7 | `log1p(primaryBalance)/log1p(20000)`, `incomePerMin/1000`, affordable type count `32`, own unit count `40`, own power `20000`, buildings `16`, builders `8`, harvesters `16` |
| Own force capabilities | 8–19 | Capability counts (`CapabilityVector.NAMES`: `combat_ground`, `combat_air`, `anti_air`, `artillery`, `mobility`, `harvester_income`, `builder_power`, `transport_cap`, `vision_scout`, plus `tankiness` and `superweapon_anti_nuke`), army near base, army ratio, factories |
| Target under evaluation | 20–25 | Target HP ratio, distance to base, is-building flag, threat, value priority, known flag |
| Enemy / threat | 26–34 | Visible enemy count/power, threat near base, nearest enemy distance, air/armored power, advancing/retreating fractions, visible flag |
| Opponent intent | 35–44 | Belief probabilities for attack/defend/expand/harass/scout/retreat/unknown, confidence, distance to nearest intent, intent visibility |
| Tactical map | 45–50 | Passable fraction, resource node count, chokepoint count, near-choke flag, nearest-resource distance, base-near-water flag |
| Time | 51–54 | Phase ratio, early/mid/late flags |
| Bearings / pressure | 55–63 | Threat bearing cos/sin, threat concentration, own bearing cos/sin, belief uncertainty, superweapon threat, zone hazard at base, stalemate pressure |

Map scaling: terrain tile coordinates are converted to world pixels with `tileWidth`/`tileHeight` (defaults 20 px; engine fog grid reports its own tile scale, default 0.05). `TacticalMapState` derives `DOMAIN_LAND`, `DOMAIN_NAVAL`, `DOMAIN_ISLAND`, or `DOMAIN_MIXED`, chokepoints, resource nodes, critical zones, retreat anchor, and rally point.

`ModProfiler` builds one `UnitProfile` per observed type, with a continuous 0..1 `CapabilityVector` (11 named capabilities: `combat_ground`, `combat_air`, `anti_air`, `artillery`, `mobility`, `tankiness`, `harvester_income`, `builder_power`, `transport_cap`, `vision_scout`, `superweapon_anti_nuke`), cost, DPS, payback, Lanchester metrics, and `attackPriority` normalized 0..1. A unit is never forced into one rigid role; a tank can score `combat_ground` and `mobility`, and a fighter scores `anti_air` separately from a ground-only tank. Payback/Lanchester metrics are finite non-negative (or `+Infinity` with zero denominators) and never NaN.

Enemy composition: `ThreatMatrix.analyze(snapshot, profile, threat)` derives enemy composition percentages from visible units, and `CounterMatrix` scores counter picks per enemy type from the same runtime-first stats. `DecisionJournal.input.counters` records the resulting `type -> [{type, score}]` picks.

### 5.4 State objects

| State | File / class | What it holds |
| --- | --- | --- |
| Observation snapshot | `ObservationSnapshot` | One decision's legal world view: economy, own units/buildings, visible enemies, known pools, explored grid, tracks, counters, tactical map, summary, audit counts |
| Contact tracker | `ContactTracker`, `ContactTrack` | Visible and recently seen enemy tracks: id, type, position, visible flag, age ticks, confidence, seen count, building flag, movement kind, trend (`stationary`/moving direction) |
| Opponent belief | `arch.BeliefState` | 5 hypothesis probabilities (`RUSH`, `AIR`, `BOOM`, `TURTLE`, `TECH`), uncertainty, last sighting/scout timing |
| Threat | `arch.ThreatMatrix`, `arch.ThreatSummary` | Enemy threat score, composition, base alert radius, nearby threat, superweapon hints |
| Economy projection | `arch.EconomyProjector` | Linear credits projection `max(0, credits + incomePerMin * minutes/60 - queuedSpend)` and queued spend estimate |
| Outcome memory | `arch.OutcomeMemory` | Short-window local loss detection (default 30% of local credit value in 180 ticks), decaying hazard sectors (default 500 px, 180 s), superweapon threat decay (180 s), catastrophic AoE latch, defensive pivot cooldown (1500 ticks) |
| Tactical map | `arch.TacticalMapState`, `TerrainGrid` | Passability grid, domain, chokepoints, resource nodes, critical zones, retreat/rally points, availability/error |
| Team board | `engine.TeamStrategyBoard` | Cross-team shared directives and expansion claims inside one ally group; leader = lowest team id; directive TTL defaults to `max(1440, archTeamTicks*3)` ticks, claim TTL to `max(3600, expandCooldownTicks)` ticks, claim radius `DEFAULT_CLAIM_RADIUS = 180.0f` px |
| Assignment tracker | `engine.UnitAssignmentTracker` | Idle-unit detection and sweeping every `idleControlTicks` (30), stall threshold `idleStallTicks` (180), cooldown `idleControlCooldownTicks` (600); island garrison cap `islandGarrisonCap` (4) |
| Hysteresis | `engine.HysteresisLock` | Prevents focus flip-flop by requiring `archSwitchMargin` (0.20) and lock durations (`archTeamLockTicks`/`archIndividualLockTicks`); reset per match |
| Config | `CommanderConfig` | All tunables (see §7); frozen model weights are never changed |
| Stats | `MatchStats` | Counters, latency lists, veto counts, bundle counts, recent decisions, fog audit, errors, report state |

All per-match state is reset on new a match (`resetForNewMatch`) or match end (`onMatchEnd`), including HUD lines, trackers, belief, outcome memory, team board claims, and journals. ONNX sessions are closed on `dispose()` and recreated on reload.

### 5.5 Options and decisions

`DecisionOption` fields are the common contract for both layers:

```java
public String id;
public String kind;
public String summary;
public String hypothesis;
public double cost;
public Map<String, Double> resourceCost;
public String targetTypeId;
public UnitAvailableAction action;
public List<Long> unitIds;
public Float targetX, targetY;
public Long targetEnemyId, targetUnitId;
public boolean feasible;
public String infeasibleReason;
public String vetoReason;
public String note;
```

`canBeChosen()` is exactly `feasible && vetoReason == null`. Every decision journal entry records all options with `id`, `kind`, `summary`, `hypothesis`, `cost`, `targetTypeId`, `resourceCost`, `actionId`, `actionType`, `units` count, `target`, `feasible`, `infeasibleReason`, `vetoReason`, and `note`.

### 5.6 Journals (JSONL)

Two append-only JSONL files are written per match under `logDir` (default `<launch.dir>/commander-logs`):

1. `commander-<matchId>.jsonl` — one line per full commander decision. Top-level keys:
   `seq`, `tick`, `matchId`, `team`, `ts`, `trigger`, `baseUnderAttack`, `layers`, `input`, `options`, `selection`, `chosen`, `executed`, `authority`, `architectureHint`, `authorityReason`, `fallbackReason`, `vetoSummary`, `ordersSubmitted`, `orderResult`, `latencyMs`, `architecture`, `layer1`, `layer2`.
   - `input` contains `credits`, `energy`, `resources`, `production`, `capabilities`, `warnings`, `incomePerMin`, `base`, `ownUnits`, `ownPower`, `visibleEnemyPower`, `enemiesVisible`, `tracks`, `exploredPools`, `fogAudit`, `summary`, `summaryWords`, `counters`.
   - `layer1` contains its own `options`, `selection`, `chosen`, `executed`, `authority`, `fallbackReason`, `vetoSummary`, `ordersSubmitted`, `orderResult`, `latencyMs`.
   - `layer2` contains `layer`, `layerName`, `chosen`, `executed`, `latencyMs`.
2. `architecture-<matchId>.jsonl` — one line per tick where at least one architecture layer ran. Keys: `record` (`architecture`), `seq`, `tick`, `matchId`, `team`, `ts`, `baseUnderAttack`, `stalematePressure`, `modelStatus`, `mapPath`, `layer2`, `layer1`, `teamShare`, `events`.
   - `layer2` contains `ran`, `tick`, `emergency`, `emergencyReason`, `directive`, `priority`, `confidence`, `mode`, `evidence`, `suggestedOptionId`, plus `focus`, `focusMode`, `targetTypeId`, `hasTarget`, `targetX`, `targetY`.
   - `layer1` contains `ran`, `tick`, `emergency`, `emergencyReason`, `layer2Focus`, `focus`, `priority`, `confidence`, `mode`, `targetTypeId`, `hasTarget`, `targetX`, `targetY`, `evidence`, `suggestedOptionId`.

Additional logs:

- `enemy-movement-<matchId>.jsonl` — visible-enemy movement samples and lost-sight events (`EnemyMovementLogger`).
- `report-<matchId>.txt` — performance report (see §6).
- `commander.properties` — default configuration file auto-created on first launch if absent.

### 5.7 Reports

`PerformanceReport.write(...)` writes `report-<matchId>.txt` at every `reportCheckpointDecisions` (default 5) decisions with `(checkpoint - match still running)`, and at match end with `(final)`. The report has these sections:

1. `== Discovered economy (runtime data only) ==` — resources, production, capability booleans, warnings.
2. `== Decisions ==` — decision count, selection-mode architecture/emergency/rules shares, posture changes and change log.
3. `== Decision latency (ms, whole decision: observation + options + selection) ==` — count, mean, p50, p95, max.
4. `== Two-layer decision classifier ==` — Layer 1 decisions, selection modes, orders submitted/failed/vetoed, Layer 1 latency, Layer 1 bundle counts.
5. `== Enemy movement monitor (fog-legal: visible enemies only) ==` — enemy samples/observations, moving, continues, stopped, direction changes, lost sight, log path, last line.
6. `== Veto counts by reason ==`.
7. `== Decision bundles ==` — counts for `expand`, `defend`, `produce`, `scout`, `attack`, `retreat`, `hold`.
8. `== Fog audit ==` — max raw→visible drop, stale-track decisions, lowest confidence, last fog note and audit counts.
9. `== Orders ==` — submitted, failed, vetoed at submit, control orders submitted/failed.
10. `== Terrain, domain and control ==` — `blocked_unreachable_builds`, `domain_redirect_count`, `idle_combat_unit_ratio`, `catastrophic_aoe_threat`.
11. `== Match outcome (end / last known) ==` — ticks/duration, credits, units, combat power, visible enemies/power, bases built/lost, units produced/lost, last chosen, last summary. Enemy credits are explicitly `not available (fog-legal observation only)`.
12. `== Errors ==` — error count, last error, journal-disabled reason if any.
13. `== Recent decisions ==` and `== Recent Layer 1 decisions ==` (bounded to `maxRecentDecisions`, default 20).

---

## 6. Integration Surface

### 6.1 Mod metadata

`rw-commander-mod/mod.toml`:

```toml
id = "rw-commander-classifier"
name = "RW Commander Decision Classifier"
description = "Fog-legal local decision-classifier commander layer for an AI team. Two-layer Utility AI + tiny local ONNX focus models under 1 GB total; MobileBERT NLI removed; no training."
version = "0.1.0"
author = "Drewboy"
minGameVersion = "1.15"
entrypoint = "rwcommander.CommanderMod"
```

### 6.2 How the jar hooks into Rusted Warfare / RWX

- The jar is placed in the game's user mod folder under `mods/units/rw-commander.jar` and must be enabled in the in-game Mods menu.
- The game instantiates the entrypoint `rwcommander.CommanderMod`. On `init()` the mod registers an `AiAgentDefinition` (`AGENT_ID`) and calls `api.getAi().configurePlayer(new AiPlayerConfig(cfg.targetTeam, true, AiPlayerMode.GAME_AI, AGENT_ID, new AiControlScope(...), props))`. This keeps the built-in `GAME_AI` in control while the mod supplies the commander layer. The agent registration sets `visibilityRadius=0` and declares an external in-process driver.
- The mod uses the RWX mod API (`io.github.rwx.mod.api.*`): `Api`, `UnitRuntimeState`, `UnitAvailableAction`, `UnitCommandType`, `AiPlayerConfig`, `AiPlayerState`, `AiControlScope`, `TeamState`, `WorldPosition`, `ResourceStream`, plus game scheduling via `api.getGame().repeat(...)`, `schedule(...)`, and `info/error/warning`.
- The HUD is registered through `HudBridge` and a Compose overlay (`CommanderHud.kt`) in the game's UI. By default the log is visible only to a spectator, the commander's own team, or an ally in the same ally group (`canViewCommanderLog`); `hudShowAllTeams=true` shows it to every local team for single-player testing. The pause-menu history and team-selector entries are registered when `inGameHistory` / `inGameTeamSelect` are true.
- Commands are submitted through `ActionExecutor` using `UnitCommandType` (`BUILD`, `CUSTOM_ACTION`, `MOVE`, `ATTACK_MOVE`, `PATROL`, `ATTACK_UNIT`, `GUARD_UNIT`, `REPAIR_UNIT`, `RECLAIM_UNIT`, `LOAD_INTO_UNIT`, `LOAD_UP_UNIT`, `STOP`, `SET_RALLY`). Each command has a bounded revalidation immediately before submission.
- No networking APIs exist in the mod sources; the regression suite explicitly fails if a network API is found in `rw-commander-mod/src`.
- `EngineBridge.isMenuBackground()` suppresses all activity in the main-menu background battle demo.

### 6.3 Model loading surface

`FocusModelLoader.load(api, launchDir)` looks for models in this order:

1. External directory `<launch.dir>/rw-commander-model/` — accepts `team_strategy.onnx` (or legacy `layer1_team_focus.onnx`) and `individual_tactic.onnx` (or legacy `layer2_individual_focus.onnx`). If both files exist there, source is `external:<absolute path>`.
2. Bundled mod assets via `api.getAssets()` — `assets/models/team_strategy.onnx` and `assets/models/individual_tactic.onnx` (legacy asset names `assets/models/layer1_team_focus.onnx` and `assets/models/layer2_individual_focus.onnx` are also checked). Source string is `bundled-asset:assets/models/team_strategy.onnx,assets/models/individual_tactic.onnx`.
3. Otherwise source `none` or `unavailable`, with an error string; the architecture falls back to deterministic Utility AI/rules and keeps running.

`FocusModel` runs with `setIntraOpNumThreads(1)` and `OptLevel.ALL_OPT`. It accepts the first model input and first output, validates the expected feature length, replaces NaN/Infinity inputs with 0, and if the output is not already a probability distribution (`all >= 0` and sum within 0.02 of 1) applies a numerically stable softmax. Non-finite model output raises an error, which triggers the layer's error fallback.

### 6.4 Deprecated / ignored / legacy names

| Key or item | Status |
| --- | --- |
| `useClassifier`, `abstainMinProb`, `abstainMargin`, `inferenceTimeoutMs`, `maxConsecutiveInferErrors`, `classifierThreads`, `modelDir`, `forceInferenceError`, `archMaxOnnxCandidates` | **Removed / ignored.** No such fields or handling exist in the current source; legacy properties have no effect. |
| MobileBERT NLI classes (`OnnxNliClassifier`, `WordPieceTokenizer`, `ModelLoader`) and `models/nli` packaging | **Removed** from source and jar. |
| `archLayer2Ticks` | Legacy alias for `archTeamTicks` when `> 0` (applied after file load). |
| `archLayer1Ticks` | Legacy alias for `archIndividualTicks` when `> 0`. |
| `use_onnx` | Legacy alias for `archUseOnnx` (file and `rwcommander.use_onnx` system property). |
| `ai_personality` | Legacy alias for `archPersonality` (file key and `rwcommander.ai_personality`; also `team<N>.ai_personality`). |
| `randomness` | Legacy alias for `archRandomness` (file key and `rwcommander.randomness`; also `team<N>.randomness`). |
| `rng_seed` | Legacy alias for `archRandomSeed` (file key and `rwcommander.rng_seed`; also `team<N>.rng_seed`). |
| `rwcommander.tickInterval` | Legacy system-property alias for `rwcommander.tickIntervalTicks`. |
| `assets/mechanics-stats.tsv` | Bundled but **disabled by default**; loaded only when `useLegacyTsv=true`. Runtime observations always win over TSV rows. |
| `eventMonitorTicks`, `verboseLog` | Parsed and stored in `CommanderConfig`, but no other class currently reads them; they are accepted no-ops in this version. |
| Stale NLI-oriented names/comments | `ArchitectureMode.ABSTAIN_FALLBACK` constant and `TacticalFocus.hypothesisFor` Javadoc mentioning “NLI” remain in source as naming/documentation leftovers only; no NLI inference, session, model, or config path exists. |

---

## 7. Configuration: Every Key, Default, Meaning, Read Location

`CommanderConfig.load(launchDir)` is the single reader. Source precedence:

1. File: `System.getProperty("rwcommander.config")` if set; otherwise `<launch.dir>/commander.properties`; if that does not exist, `<launch.dir>/commander-logs/commander.properties`. Only the first readable file is used (`Properties.load`, UTF-8).
2. System properties named `rwcommander.<key>` override file values.
3. Per-team overrides for personality/randomness/seed are applied via `applyTeamSettings(team)` after global loading (and per child team in multi-team mode).
4. Clamping/default correction rules run at the end of `load(...)` and are noted below where they change values.

Boolean parsing accepts `true/1/yes/on` and `false/0/no/off` (case-insensitive). Invalid numbers fall back to the previous/default value.

### 7.1 Core, cadence, strategy, and logging keys

| Key | Default | Meaning | Read/consumed by |
| --- | --- | --- | --- |
| `targetTeam` | `1` | AI team id commanded by this instance (primary team/UI/log) | `CommanderMod`, multi-team setup |
| `commandedTeams` | `""` | Optional comma/semicolon/space-separated extra AI teams driven by one mod instance; empty = only `targetTeam`. Primary team is always included first. | `CommanderMod.init()` → children |
| `teamStrategyShare` | `true` | Share Team Strategy directives and expansion claims among commanded teams in the same ally group | `CommanderMod`, `CommanderArchitecture`, `TeamStrategyBoard` |
| `tickIntervalTicks` | `480` | Full decision cadence in ticks (8 s at 60 ticks/s); minimum clamped to 30 | `CommanderMod.startRuntime` |
| `eventMonitorTicks` | `30` | Parsed only; minimum likely intended for event monitoring, but no other code reads it in this version (accepted no-op) | `CommanderConfig` only |
| `defenseRadiusPx` | `420.0` | Radius around base in world px where enemies trigger defense consideration | `CommanderMod`, `OptionGenerator`, `rwcommander.Layer1Controller`, `UnitAssignmentTracker` |
| `retreatHpFraction` | `0.35` | HP fraction below which retreat consideration applies | `OptionGenerator`, `rwcommander.Layer1Controller`, `engine.Layer1Controller` weak-unit evidence |
| `attackPowerRatio` | `0.75` | Own combat power must be ≥ this × visible enemy power for attack consideration | `OptionGenerator`, `rwcommander.Layer1Controller` |
| `maxSummaryWords` | `240` | Max words in `SituationSummarizer` summary; clamped to 40..380 | `SituationSummarizer` |
| `dwellMinTicks` | `480` | Minimum ticks staying on a posture before switching (emergency defend exempt) | `Validator`, `DecisionDecoder` |
| `maxConsecutiveRepeats` | `3` | Max consecutive identical posture selections before repeat-cap veto | `Validator` |
| `expandCooldownTicks` | `900` | Cooldown after choosing `expand` | `CommanderMod` cooldown map / `Validator` |
| `defendCooldownTicks` | `240` | Cooldown after choosing `defend` | same |
| `attackCooldownTicks` | `600` | Cooldown after choosing `attack` | same |
| `scoutCooldownTicks` | `900` | Cooldown after choosing `scout` | same |
| `produceCooldownTicks` | `480` | Cooldown after choosing `produce` | same |
| `retreatCooldownTicks` | `300` | Cooldown after choosing `retreat` | same |
| `logDir` | `""` | Empty = `<launch.dir>/commander-logs`; directory for journals, reports, enemy log, default config | `DecisionJournal`, `PerformanceReport`, `EnemyMovementLogger` |
| `reportCheckpointDecisions` | `5` | Write a checkpoint report every N decisions; min 1 | `CommanderMod.finishDecision` → `PerformanceReport` |
| `observeOnly` | `false` | If true, choose/log options but submit no commands | `CommanderMod.finishDecision` |
| `verboseLog` | `true` | Parsed only; no other code reads it in this version (accepted no-op) | `CommanderConfig` only |
| `maxRecentDecisions` | `20` | Number of recent decision lines kept in report/HUD history; min 1 | `MatchStats`, `PerformanceReport`, `CommanderMod` |
| `layer1Enabled` | `true` | Enable Single AI Control option generation/execution (`L1_*`) | `CommanderMod.onDecisionTimer` |
| `enemyMovementLog` | `true` | Write `enemy-movement-<matchId>.jsonl` | `CommanderMod` → `EnemyMovementLogger` |
| `enemyMonitorTicks` | `60` | Enemy monitor cadence in ticks (1 s at 60 ticks/s); min 10 | `CommanderMod.startRuntime` |
| `enemyHudUpdates` | `true` | Append a short “eye” line to the commander HUD for enemy movement | `CommanderMod.onEnemyMonitor` |
| `enemyHudTicks` | `180` | Minimum ticks between enemy HUD updates (3 s); min 10 | `EnemyMovementLogger` / `CommanderMod` |
| `enemyMovingThreshold` | `8.0` | px/s above which an enemy counts as moving | `EnemyMovementLogger` |
| `inGameAnnounce` | `true` | Show one decision line per decision in the in-game war log | `CommanderMod.announceInGame` |
| `inGameAnnounceTicks` | `360` | How long (ticks) each in-game announcement stays visible (6 s); min 60 | `CommanderMod.announceInGame` |
| `inGameHistory` | `true` | Add “Commander log” to the in-game pause menu | `CommanderMod.registerMenuItems` |
| `inGameTeamSelect` | `true` | Add “Commander: AI team = N (change)” to the in-game menu | `CommanderMod.registerMenuItems` |
| `hudShowAllTeams` | `false` | Show the Commander Log overlay to every local team, including an enemy commander (useful for single-player testing); default keeps privacy rule | `CommanderMod.canViewTargetTeam`, `HudBridge` |

### 7.2 Two-layer architecture, model, and arbitration keys

| Key | Default | Meaning | Read/consumed by |
| --- | --- | --- | --- |
| `archTeamTicks` | `480` | Team Strategy (Layer 2) cadence in ticks (8 s); min clamped to 60 | `Layer2Controller.shouldRun` |
| `archLayer2Ticks` | `-1` | Legacy alias: if `> 0`, overrides `archTeamTicks` | `CommanderConfig.load` |
| `archIndividualTicks` | `120` | Individual AI (Layer 1) cadence in ticks (2 s); min clamped to 30 | `Layer1Controller.shouldRun` |
| `archLayer1Ticks` | `-1` | Legacy alias: if `> 0`, overrides `archIndividualTicks` | `CommanderConfig.load` |
| `archEmergencyTicks` | `30` | Architecture/emergency detection cadence (0.5 s); min clamped to 10 | `CommanderMod.onArchitectureTimer` |
| `archUseOnnx` | `true` | If false, 100% pure Utility AI (no ONNX models); legacy alias `use_onnx` | `CommanderArchitecture.load/evaluate` |
| `archEmergencyBaseHpFraction` | `0.75` | HQ hull fraction below which `baseUnderAttack` becomes a focus-layer emergency; clamped 0.05..1.0 | `CommanderArchitecture.evaluate`, `CommanderMod` |
| `archPersonality` | `"Balanced"` | Team personality: `Balanced`, `Rusher`, `Boomer`, `Turtle`, `Tech_Focused`, `Random`; legacy alias `ai_personality` | `Personality.fromName`, `DecisionDecoder` |
| `archRandomness` | `0.5` | 0.0 = strict argmax; > 0 samples from top-K; clamped 0..1; legacy alias `randomness` | `DecisionRandomizer` |
| `archRandomTopK` | `3` | Sampling pool size; clamped 2..3 | `DecisionRandomizer` |
| `archRandomSeed` | `20261226` | RNG seed for reproducible runs/debugging; legacy alias `rng_seed` | `DecisionRandomizer` |
| `archModelTemperature` | `0.08` | Softmax temperature inside top-K sampling; min 0.01 | `DecisionRandomizer` |
| `archOnnxWeight` | `0.35` | Blend weight `final = (1-w)*utility + w*onnxProb`; clamped 0..1 | `Layer1Controller`, `Layer2Controller`, `UtilityAI.blend` |
| `archTeamLockTicks` | `3600` | Team Strategy macro hysteresis lock (60 s; recommended 45–90 s band); min 0 | `HysteresisLock` |
| `archIndividualLockTicks` | `1200` | Individual AI tactical hysteresis lock (20 s; recommended 15–25 s band); min 0 | `HysteresisLock` |
| `archSwitchMargin` | `0.20` | Score margin required to switch focus; clamped 0..1 | `DecisionDecoder` / `HysteresisLock` |
| `archStalemateTicks` | `18000` | Idle ticks before stalemate pressure ramps (5 min); min 60 | `CommanderArchitecture` |
| `archStalemateBias` | `0.25` | Aggression/push bias at full stalemate pressure; clamped 0..1 | `DecisionDecoder` |
| `archOutcomeLossFraction` | `0.30` | >30% local credit value lost in the outcome window marks the sector hazardous; clamped 0.01..1.0 | `OutcomeMemory` |
| `archOutcomeWindowTicks` | `180` | Outcome-memory loss window (~3 s at 60 ticks/s); min 30 | `OutcomeMemory` |
| `archOutcomeHazardSeconds` | `180` | Hazard/sector penalty decay time in seconds (~2–3 min); min 1 | `OutcomeMemory` |
| `archOutcomeSuperweaponSeconds` | `180` | Slow superweapon-threat decay in seconds; min 1 | `OutcomeMemory` |
| `archOutcomeSectorPx` | `500.0` | Map sector size in px for outcome memory; must be finite and ≥ 64 | `OutcomeMemory` |
| `archOutcomeHazardPenalty` | `0.50` | Max score penalty inside a hazardous sector; clamped 0..1 | `DecisionDecoder` / `OutcomeMemory` |
| `archOutcomeSuperweaponBias` | `0.25` | Push/flank bonus under superweapon threat; clamped 0..1 | `DecisionDecoder` |

### 7.3 Terrain, island, idle control, and test-hook keys

| Key | Default | Meaning | Where read |
| --- | --- | --- | --- |
| `useLegacyTsv` | `false` | Load bundled `assets/mechanics-stats.tsv` for unseen types only; runtime observations always win | `CommanderMod.startRuntime` → `UnitStatTable.load` |
| `islandGarrisonCap` | `4` | Max land-only combat units allowed on an island-trapped map before production redirects | `FeasibilityGuard` / option generation |
| `idleControlTicks` | `30` | Idle-unit sweeper cadence in ticks | `CommanderMod.runIdleControl` → `UnitAssignmentTracker` |
| `idleStallTicks` | `180` | Minimum stalled ticks before pulling an idle combat unit | `UnitAssignmentTracker` |
| `idleControlCooldownTicks` | `600` | Cooldown after an idle-unit intervention | `UnitAssignmentTracker` |
| `rwcommander.testSwitchTeam` | `-1` (system only) | Test hook: switch commander to this team at `testSwitchTick`; -1 = off | `CommanderMod.onFastTick` |
| `rwcommander.testSwitchTick` | `600` (system only) | Test hook tick for team switch | `CommanderMod.onFastTick` |
| `rwcommander.testNewMatchTick` | `-1` (system only) | Test hook: simulate a new match at this tick; -1 = off | `CommanderMod.onDecisionTimer` |

### 7.4 Per-team and system-property overrides

- Per-team file keys for team `<N>` (applied by `CommanderConfig.applyTeamSettings(N)`): `team<N>.ai_personality` or `team<N>.archPersonality`; `team<N>.randomness` or `team<N>.archRandomness`; `team<N>.rng_seed` or `team<N>.archRandomSeed`. Missing team keys inherit the global values.
- System properties use the same names prefixed with `rwcommander.`, e.g. `-Drwcommander.targetTeam=2`, `-Drwcommander.observeOnly=true`, `-Drwcommander.team2.ai_personality=Rusher`, `-Drwcommander.archUseOnnx=false`.
- `rwcommander.config=/path/to/commander.properties` selects an explicit config file instead of the two default paths.
- `-Dlaunch.dir=<dir>` sets the launch directory used for config, `commander-logs`, and the optional `rw-commander-model/` folder.

---

## 8. Logging, Journal, Status Text, and Report Formats

### 8.1 Game log (`rwx.log`) lines

Every decision emits two layers of log lines through `api.getGame().info(...)`:

```text
[RWCommander] layer1 #1 tick 60: L1_HOLD [architecture rules=L1_HOLD authority=architecture hint=L1_HOLD, 2 ms] -> hold: no command issued
[RWCommander] decision #1 tick 60: expand [architecture rules=expand authority=architecture hint=expand, 12 ms] -> accepted
[RWCommander] decision #2 tick 240: hold [architecture rules=hold authority=architecture hint=expand, 3 ms] -> hold: no command issued
```

The bracketed mode text is built from `out.mode`, optional `rules=<rulesChoice>`, `authority=<authority>`, `hint=<architectureHint>`, and a shortened `fallbackReason`; it ends with latency and order result (`accepted`, `rejected: ...`, `hold: no command issued`, `observeOnly: command not submitted (...)`).

With `verboseLog` currently unused, these info lines are always emitted. Architecture-timer lines use the prefix `[RWCommander] architecture tick <tick> ...` and `[RWCommander] architecture-evidence ...`.

### 8.2 In-game HUD and war-log lines


- HUD lines are prefixed `L1 #<n> ...`, `L2 #<n> ...`, and `[ARCH] ...`; they are appended through `appendHudLine` and bounded by the HUD/recent buffer.
- `announceInGame` emits one line per decision in the in-game war log for `inGameAnnounceTicks` (default 360 ticks = 6 s).
- HUD visibility follows `canViewCommanderLog`: spectator, own team, or same ally group; `hudShowAllTeams=true` bypasses this for local testing.
- In-game pause menu offers “Commander log” (`inGameHistory`) and a team selector (`inGameTeamSelect`).

### 8.3 Enemy movement log

`enemy-movement-<matchId>.jsonl` contains only visible-enemy samples. Every sample records the enemy id/type/position, `stillVisible`, `moving`, `continues`, `stopped`, `changedDirection`, and lost-sight events keep the last motion but mark visibility false. It is explicitly fog-legal and must never be used to widen the commander's knowledge.

### 8.4 Decision journal example (abridged)

```json
{
  "seq": 1,
  "tick": 60,
  "matchId": "t1-20261228-223159",
  "team": 1,
  "trigger": "timer",
  "baseUnderAttack": false,
  "selection": {
    "mode": "architecture",
    "evidence": "authority=architecture reason=architecture focus hint rules=expand legal=3",
    "rulesChoice": "expand",
    "authority": "architecture",
    "architectureHint": "expand",
    "authorityReason": "architecture focus hint",
    "legalOptions": 3
  },
  "chosen": "expand",
  "executed": "expand",
  "orderResult": "accepted",
  "latencyMs": 12.2768,
  "layer1": {
    "layer": "layer1-single-ai",
    "layerName": "Single AI Control",
    "chosen": "L1_HOLD",
    "executed": "L1_HOLD",
    "authority": "architecture",
    "orderResult": "hold: no command issued",
    "latencyMs": 2.15
  },
  "layer2": {
    "layer": "layer2-team-commander",
    "layerName": "Team Commander",
    "chosen": "expand",
    "executed": "expand",
    "latencyMs": 12.2768
  }
}
```

### 8.5 Architecture journal example

See §4.3 for the full abridged example. Key invariant: `architecture-<matchId>.jsonl` is a separate file from `commander-<matchId>.jsonl`; one architecture record is appended per tick where either layer ran, and it includes both layers' directives/focus, priorities, confidence, mode, evidence strings, model status, map path, team-share note, and compact event lines.

---

## 9. Probes and Regression Suite

### 9.1 Current pass counts

| Suite / probe | Current result | What it verifies |
| --- | --- | --- |
| `python dev-tests/run_regression.py` | **114/114 checks passed** | End-to-end regression + static checks + probes + soak |
| `dev-tests/ArchitectureFixesProbe.java` | **21/21 checks passed** | Architecture contract fixes (NLI config removal, cadences, HQ fraction, 64-feature target encoding, Layer 1/2 focus wiring, stalemate feature) |
| `dev-tests/CommandAuthorityProbe.java` | **13/13 checks passed** | Deterministic architecture authority, aligned fallback, emergency override, no NLI API, missing-hint rules fallback |

The 9000-tick soak inside `run_regression.py` finished with zero errors, zero failed orders, and whole-decision latency p50 2.29 ms / p95 26.96 ms. For the 41 architecture records, the recorded selection mix was Team Commander `onnx` 25 / `rules-fallback` 16, Individual AI `onnx` 30 / `rules-fallback` 31.

### 9.2 Regression groups in `dev-tests/run_regression.py`

| Group | What it verifies |
| --- | --- |
| Static checks | Jar < 1 GB; production jar omits the MobileBERT NLI model and vocab; production jar bundles both focus ONNX models; MobileBERT NLI model directories are removed; MobileBERT NLI source classes are removed; `CommanderConfig` has no NLI switch/model settings and no `archMaxOnnxCandidates`; no network APIs in mod sources |
| 1. Baseline fog filter, journal, report | Headless baseline match exits 0; journal/report exist; 7 decisions at ticks 60..1440 step 240; required schema keys; seq 1..7; engine fog-grid note; hidden enemies/pools dropped; summary does not leak hidden enemies; summary word cap; architecture authoritative for all baseline decisions; report has 7 architecture decisions and 0 errors plus latency and both-layer sections; focus ONNX ready and NLI removed in log; Layer 1 runs at 120-tick cadence |
| 2. Hidden army / hidden pool invariance | Hidden-map run exits 0; 7 decisions; raw counts include hidden objects but visible enemies/pools unchanged; every decision with identical own state has identical classifier input (excluding raw audit fields); first chosen option identical |
| 3. MobileBERT NLI removal | Journal selection exposes only architecture authority fields; no classifier/NLI scores/notes in options; production jar contains no MobileBERT/NLI classes; report states NLI removed; legacy NLI system properties are ignored/absent |
| 7. Two-layer classifier | Every baseline entry declares both layers; `layer1`/`layer2` objects with selection and latency; Layer 1 offers all 5 tactical options and chooses legal ids; Layer 1 focus ONNX runs with architecture authority; separate latency fields and bounded decision latency; report has Layer 1 and enemy movement sections |
| 8. Visible enemy: Layer 1 orders and enemy movement log | Visible-enemy run exits 0; emergency cadence every 30 ticks while base under attack; 7 decisions; Layer 1 makes at least one non-HOLD choice; accepted orders (none rejected); one enemy movement log with valid JSON; only visible enemies; moving/continues/stopped/changedDirection events; lost-sight marked invisible; report includes enemy movement counts |
| 9. New match in the same session | Two journals and two reports across the reset; old journal has ticks 60, 240, 480; new journal starts at seq 1, tick 720, different matchId; log mentions HUD/enemy-monitor reset; architecture journal also resets and restarts seq at 1 |
| 10. Log privacy rule (unit probe) | `CommanderLogicProbe`: new-match detection, compass/motion classification, HUD clear between games, spectator/own-team visibility, enemy-team denial, ally-group visibility, team role labels |
| 10b. Multi-team config + shared Team-Layer directives/claims | `TeamShareProbe`: `commandedTeams` parsing, per-team personality/seed, lowest-id leader, ally adoption, no leak across ally groups, stale directive expiry, sharing off, claim ownership/expiry/TTL, claim-aware known pools, architecture evidence team-share summary |
| 10c. Phase 1 probe: runtime stat enrichment, architecture journal, enemy HUD | `Phase1Probe`: runtime attack/range/reload/damage enrichment, runtime-over-TSV precedence, ModProfiler refresh on trait change, architecture journal separate file and record fields, enemy HUD/last-line behavior |
| 11. Commander can move to another AI team | Switching target team at a configured tick produces two journals; entries target the new team with seq restarting; log records team 1 → team 2; switching works for enemy or ally |
| 12. 1v1 spectator match | Default AI (team 1) vs classifier AI (team 2); no human local team; only team 2 has commander layer; all regular decisions for team 2; focus ONNX authoritative with no errors/failed/rejected orders; classifier AI damages and destroys default AI's Command Center; both AIs build/act; enemy movement log tracks default AI and records lost sight; report final summary and both layers; architecture journal covers whole match and includes emergency/outcome-memory events |
| 12b. 2v2 multi-team | One journal per commanded team; multi-team controller log; per-team personalities; team 2 adopts leader team 1's directive while keeping local personality; leader expansion claim recorded; both teams ≥ 10 decisions; teamShare evidence true while both alive; shared directives match at every common tick; Layer 1 may differ per AI; if leader is eliminated, last shared directive persists until TTL then team 2 becomes leader; team 2 sees ally claim flag; no rejected orders/errors |
| 12c. Mod-aware stats + runtime discovery | `RuntimeStatProbe`: unknown AIR enemy stays AIR and permissive across domains; call sites pass live airborne; shipped TSV has 400 rows with MDA/AEA sources and duplicate precedence; CounterMatrix uses MDA/AEA prices; runtime learning first/second sighting, multi-currency price preservation, typed fields, live attack/move flags, learned-cache lookup, legacy-override precedence, NaN/Infinity guards, null handling |
| 12c. Modded match | MDA + AEA match exits 0, loads both mods, logs zero “unknown mechanic” warnings, every loaded MDA/AEA type is learned from live properties |
| 12c. Soak | 9000-tick soak exits 0; all regular decisions plus emergency interrupts; strictly increasing seq/ticks; no rejected orders; decision latency ≤ 1000 ms for all calls; report 0 errors, 0 failed orders, final report; focus ONNX authoritative without NLI fields |

### 9.3 Standalone diagnostic probes not part of the regression suite

| Probe | Purpose |
| --- | --- |
| `dev-tests/Milestone1Probe.java` | Unit-level architecture checks: malformed/broken unit profiles stay finite, capability vector 0..1, payback/Lanchester finite, profile coverage, tactical map domain/resources/chokes, 64-feature encoding and clamping, UtilityAI normalization and stalemate effect, personality/seed determinism, per-team config override/fallback, OutcomeMemory hazards |
| `dev-tests/MemoryProbe.java` | Loads N ONNX sessions and holds them so OS working set can be measured externally; diagnostic utility, not a pass/fail product check |
| `dev-tests/OnnxProbe.java` | Generic ONNX model load/inference shape/value diagnostic utility (expects transformer-style `input_ids`/`attention_mask`/`token_type_ids` inputs); not the focus-model production probe and not part of regression |

---

## 10. Build and Release Procedure

1. Ensure the project root is `Desktop/RW_Commander_DecisionClassifier` and the RWX dependencies exist at `rwx/mod-api/build/libs/mod-api-1.2.1.jar`, `rwx/desktop/build/compose/jars/RWX-windows-x64-1.2.1.jar` (or `../RW_Commander_Playtest/RWX-windows-x64-1.2.1.jar`), and `libs/onnxruntime-1.32.0.jar`.
2. Run `bash rw-commander-mod/build.sh`. It cleans and recompiles all mod Java sources, compiles the Compose HUD, stages `mod.toml`, ONNX Runtime, `mechanics-stats.tsv`, and the two focus ONNX models, then writes `rw-commander-mod/dist/rw-commander.jar` and `dist/rw-commander.jar`.
3. Verify the packaged jar contains no NLI/MobileBERT assets/classes and does contain both focus models. A quick check (using the bundled JDK jar tool):

   ```bash
   JDK="tools/jdk-25.0.5.1+2"
   "$JDK/bin/jar" tf dist/rw-commander.jar | grep -i -E 'mobilebert|wordpiece|onnxnli|nli|distilbert' || echo '(none)'
   "$JDK/bin/jar" tf dist/rw-commander.jar | grep -E '^assets/models/'
   "$JDK/bin/jar" tf dist/rw-commander.jar | wc -l
   ```

   (The string `FocusModelLoader` contains `ModelLoader` but is not an NLI entry; the current jar has no MobileBERT/NLI model, vocabulary, or NLI classes.)
4. Record identity:

   ```bash
   sha256sum dist/rw-commander.jar
   stat -c '%s %n' dist/rw-commander.jar
   ```

   Current expected values: size `45359438`, SHA-256 `0a2ffbc63c591ab0b0d31ef5e86996536345fa42aac518d35e7dde87c24a7e71`.
5. Deploy to the playtest game folder: copy `dist/rw-commander.jar` to `Desktop/RW_Commander_Playtest/mods/units/rw-commander.jar`. Close the game before replacing the jar. Launch the playtest game (`Play RWX.bat`), enable the mod if needed, and start a skirmish; set the target AI difficulty to **Impossible** for the intended test setup.
6. Optional verification: `python dev-tests/run_regression.py`. Current recorded result: **114/114 checks passed**.

---

## 11. Current Known Limitations, Leftovers, and Notes

### 11.1 Functional limits

- The ONNX focus models are tiny frozen classifiers (1,688 and 2,390 bytes) that choose only a high-level focus. They do **not** control individual units per tick; the built-in game AI performs unit micro and movement. The mod adds two coarse command layers (Team Commander and Single AI Control) plus validation/fallbacks.
- There is **no runtime training or learning of model weights**. “Learning” in this mod means runtime-first stat discovery (`UnitStatTable.learn`) and in-match memory (`ContactTracker`, `BeliefState`, `OutcomeMemory`, `TeamStrategyBoard`), not gradient updates.
- The two focus models are deterministic ONNX inference; randomness comes only from `DecisionRandomizer` using `archRandomSeed`/`archRandomness`/`archRandomTopK`/`archModelTemperature`.
- The jar is 43.3 MiB, dominated by the bundled ONNX Runtime native libraries and Java bindings; the ONNX model files themselves are only ~4 KB combined.
- Reports are overwritten at each checkpoint under the same `report-<matchId>.txt` filename; there is no separate per-checkpoint history file. Journals are append-only and retain all decisions.
- `eventMonitorTicks` and `verboseLog` are accepted in config but currently unused by other classes.
- Multi-team mode shares directives/claims only for teams in the same ally group and only when `teamStrategyShare=true`; each team otherwise keeps its own journal/report and local strategy. Per-team config overrides exist only for personality/randomness/seed (not every key).
- The HUD privacy rule hides commander lines from enemy local teams by default; `hudShowAllTeams=true` is intended for single-player testing only.
- The playtest jar requires the RWX fork with JVM mod support; the Steam vanilla Rusted Warfare cannot load it.

### 11.2 Leftovers outside the jar

- `models/nli/distilbert-mnli/` (65 MB: `model_quantized.onnx` 67,581,975 bytes, `config.json`, `tokenizer_config.json`, `vocab.txt`) still exists on disk in the project directory. It is **not** MobileBERT, is not referenced by the current source, and is not packaged in the jar. It can be deleted if desired; it is not loaded by the mod.
- Other local model/feasibility artifacts under `models/` (e.g. `Qwen2.5-3B-Instruct-Q4_K_M.gguf`, `Qwen3-4B-Q2_K.gguf`, `Modelfile.*`) are also outside the mod jar and are not loaded by the mod.
- Stale naming/documentation leftovers in source: `ArchitectureMode.ABSTAIN_FALLBACK` (constant only), and `TacticalFocus.hypothesisFor` Javadoc saying “Deterministic NLI hypothesis” plus the backward-compatible alias `hypothesisForLayer2`. These do not perform or configure NLI inference.
- `dev-tests/OnnxProbe.java` and `dev-tests/MemoryProbe.java` are generic diagnostic utilities (the former expects transformer input names), not production focus-model probes; the production regression uses `run_regression.py` plus the focused probes listed in §9.

### 11.3 Evidence notes

- All counts and behavior statements in this document were verified against the current source files in `rw-commander-mod/src/rwcommander/` and `rw-commander-mod/hud/`, and against the current jar `dist/rw-commander.jar` (209 entries, 45,359,438 bytes, SHA-256 above).
- The 114/114 regression result, 21/21 `ArchitectureFixesProbe` result, and 13/13 `CommandAuthorityProbe` result are the current recorded pass counts from the validation runs on 2026-12-28; they were not re-executed solely to write this document.


