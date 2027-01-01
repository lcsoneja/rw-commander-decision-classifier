# RW Commander Decision Classifier — Runtime API Capability Audit

Date: 2026-12-29
Repo: `C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier`
Runtime API artifact inspected: `rwx/mod-api/build/libs/mod-api-1.2.1.jar` (Rusted Warfare / RWX 1.2.1)
Mod artifact audited: `dist/rw-commander.jar` (SHA-256 recorded in `PHASE35_BLOCK2_REPORT.md` and `PHASE_WORKLOG.md`)

This audit records only what the mod API exposes or what the mod already reads through
`EngineBridge`'s fail-soft read-only bridge. It does not invent capabilities, resources, units,
maps, or pathfinding.

## 1. Confirmed runtime API surface (javap evidence)

| Area | Exact class / method or field | What is available | Limitation / not exposed |
|---|---|---|---|
| Team economy | `io.github.rwx.mod.api.AiTeamObservation.getResources()` → `Map<String, Double>` | Balances for `credits`, `energy`, and any custom resource name returned by the engine | No per-currency income rate or production rate from the API; only balances. `ObservationSnapshot.production` is summed from live `generation.*` properties on owned units. `incomePerMin` is computed only from credits EMA, not per resource. |
| Team economy | `AiTeamObservation.getCredits()`, `getEnergy()`, `getUnitCount()`, `getDefeated()`, `getControlledByAi()` | Legacy scalar balances and team state | Unknown resources are never fabricated as credits or energy. `Economy.balances()` synthesizes scalar fallbacks only when `getResources()` returns no map at all. |
| Action costs | `io.github.rwx.mod.api.UnitAvailableAction.getProperties()` | Per-currency engine properties such as `cost.credits`, `cost.energy`, `cost.resource.<name>`, `cost.additional.*`, `target.price.*`, `generation.*` | Missing cost metadata stays permissive (engine is final authority); the mod never invents a cost. |
| Production queue | `UnitAvailableAction.getQueueSize()`, `getQueued()`, `getActive()`, `getAvailable()`, `getCooldownRemainingTicks()`, `getStockpileCount()` | Inspect whether a production action is queued/active/available and its cooldown | No API command to cancel or clear an existing queue item. `UnitCommandType` has no `CANCEL`; it exposes `STOP` for units, not a factory-queue cancel. The mod therefore inspects and avoids already-queued actions instead of overriding them. |
| Commands | `io.github.rwx.mod.api.UnitCommands.submit(UnitCommandRequest)` → `UnitCommandResult` | One synchronous submission result: `getCommandId()`, `getAccepted()`, `getMessage()` | No completion callback and no asynchronous failure notification after acceptance. Accepted orders are not retried by the mod. |
| Command types | `UnitCommandType` enum: `MOVE`, `ATTACK_MOVE`, `ATTACK_UNIT`, `BUILD`, `REPAIR_UNIT`, `GUARD_UNIT`, `PATROL`, `RECLAIM_UNIT`, `LOAD_INTO_UNIT`, `LOAD_UP_UNIT`, `STOP`, `SET_RALLY`, `CUSTOM_ACTION`, `OTHER` | Moves, attacks, guards, repair, build, custom production actions, stop, rally | No `CANCEL`, no explicit per-unit "release ownership" command, no command-completion event. |
| Unit state | `io.github.rwx.mod.api.UnitRuntimeState`: `getRef()`, `getPosition()`, `getRotationDegrees()`, `getTypeId()`, `getHealth()`, `getMaxHealth()`, `getShield()`, `getMaxShield()`, `getEnergy()`, `getMaxEnergy()`, `getArmor()`, `getConstructionProgress()`, `getRadius()`, `getDestroyed()`, `getOrderable()`, `getAlive()`, `getExcludedFromDefeat()`, `getTransported()`, `getAttached()`, `getAirborne()`, `getCanMove()`, `getCanAttack()`, `isBuilding()`, `isBuilder()`, `isFactory()`, `getCurrentTargetId()`, `getTags()`, `getAvailableActions()`, `getProperties()` | Live state, position, target id, capabilities, available actions, properties | No full order/command state, no queue of pending orders, no per-unit order history. Current order stickiness is only approximated by position plus `getCurrentTargetId()` (`OrderPersistenceTracker`, logged as a proxy). |
| Unit world | `io.github.rwx.mod.api.UnitWorld`: `state(UnitRuntimeRef)`, `query(UnitQuery)`, `presence(UnitQuery)`, `teleport(...)`, `spawn(...)`, `update(...)` | Unit query and presence | The mod uses observations from `AiBehavior`; it does not use `teleport`, `spawn`, or `update` to manipulate the match. |
| Map observation | `io.github.rwx.mod.api.AiMapObservation`: `getWidth()`, `getHeight()`, `getTileWidth()`, `getTileHeight()` | Map and tile dimensions for the current observation | No pathfinding, line-of-sight query, or reachability graph from `AiMapObservation`. |
| Map content API | `io.github.rwx.mod.api.Map`: `info()`, `objects()`, `properties()`, `tileAt(int,int)` → `TerrainTile`, `addOverlay(...)`, `overlayAt(...)`, `overlaysAt(...)` | `TerrainTile.getWater()`, `getLava()`, `getCliff()`, `getBlocksBuildings()` | No pathfinding or cost field. `tileAt` gives terrain flags only. The mod's `TerrainGrid` performs its own BFS (`reachable`, `componentCount`) over terrain data; `EngineBridge.readTerrain()` reads the loaded engine tile grid (read-only reflection to `TileMap.getTileAt`, water/lava/cliff/resource/movement-block fields) so water, cliffs, lava, and resource pools are all distinguished. Unknown/unavailable terrain never vetoes a legal order. |
| Fog / vision | `EngineBridge.readFog(teamId)` (reflection to engine fog grid) and `EngineBridge.isWorldPointVisible(teamId,x,y)` (`TileMap.isWorldPointVisibleForTeam(float,float,PlayerTeam)`); `AiObservationScope` includes visibility flags | Team-visible enemy units from the observation, sight ranges from live units, fog grid values (`< 5` = currently visible) | No API for future vision or enemy plans. Belief state tracks staleness by tick (`BeliefState` anchors: base, expansion pools, last-known enemy clusters) and never treats unseen units as absent. |
| AI state | `io.github.rwx.mod.api.AiBehavior.currentObservation(AiObservationScope)`, `configurePlayer(...)`, `getPlayerState(...)`, `listPlayers()`, `registerAgent(...)` | Read observations for target team and configure commander layer | No direct control over stock AI's internal plan; layer is a commander layer on top of built-in `GAME_AI` behavior. |

## 2. Multi-currency affordability in the mod

- Balances: `ObservationSnapshot.resources` is populated by `Economy.balances(AiTeamObservation, credits, energy)`
  from `AiTeamObservation.getResources()`.
- Costs: `Economy.cost(UnitAvailableAction, UnitStat)` extracts all per-currency `cost.*` /
  `cost.additional.*` properties; `Economy.targetPrice()` and `Economy.production()` read `target.price.*`
  and `generation.*`.
- Affordability: `ObservationSnapshot.canAfford(Map<String,Double>)` → `Economy.canAfford(cost, balances)`
  checks every currency independently; `shortfall()` names the missing currencies.
- Order cost: `DecisionOption.resourceCost` stores the full map; the journal writes the full map
  (`DecisionJournal.currencyMap`) instead of collapsing to one scalar.
- Resource names are data-driven: known names in evidence include `credits` and `energy`; any other
  key exposed by the runtime is carried through (for example `cost.resource.<name>` /
  `generation.resource.<name>` are normalized to `<name>`). The mod has no hard-coded mod/faction
  resource list.

## 3. Map layout, terrain reachability, and pathfinding

- Live terrain is read from the loaded map's actual tiles through `EngineBridge.readTerrain()`
  (`EngineBridge.TerrainView`), backed by `TileMap.getTileAt(int,int)` plus water/water-bridge/lava/cliff/
  movement-block/resource-pool fields. `TacticalMapState` / `TacticalMapAnalyzer` build chokepoints,
  resource nodes, flank corridors, and `TerrainGrid` from it.
- `TerrainGrid.traversable(movementType, tx, ty)` distinguishes air, water/naval, hover/amphibious,
  land-only, and unknown custom movement. `TerrainGrid.reachable(...)` runs a 4-neighbour BFS over
  passable/resource tiles; `componentCount(...)` detects separate land components.
- In production, `OptionGenerator` caps land-only combat production when island-trapped and redirects
  to reachable air/naval/amphibious production when available. `FeasibilityGuard` uses terrain for
  hazard/island checks.
- There is **no engine pathfinding API** in `mod-api-1.2.1`. The mod's BFS is a reachability check,
  not a full engine movement path; the engine remains the authority when the order is submitted.
- On terrain unavailable (`TerrainView.available == false`), `TerrainGrid` is permissive: it never
  vetoes an order because of missing terrain data.

## 4. Factory queue, production roles, and order lifecycle

- Production candidates are enumerated from `UnitRuntimeState.getAvailableActions()`.
  `OptionGenerator.produce()` skips actions where `!getAvailable()` or `getQueued()`.
- `OptionGenerator.classifyProductionRole(...)` derives explicit production-role requirements from
  `UnitStatTable` capabilities plus live counts: `BUILDER` (no owned builders), `ANTI_AIR` (visible
  air enemy and no own anti-air), `COMBAT` (no owned combat units), otherwise `ARMY`. Role only
  triggers when the requirement is currently unmet.
- Factory queue inspection/override limitation: `UnitAvailableAction` exposes queue/active/cooldown
  state, but the command API has no cancel or priority-override command for factory queues. The mod
  can choose not to queue a type (`getQueued()`), and can submit a new `CUSTOM_ACTION`, but cannot
  cancel an in-progress or queued production item. This is recorded as a platform limitation, not
  silently worked around.
- Order lifecycle: `ActionExecutor.revalidate(...)` re-checks unit ownership, available action,
  affordability, and map bounds on a fresh observation before submission. After submission,
  `UnitCommandResult.getAccepted()` is the only synchronous signal; an accepted order may still
  fail asynchronously inside the engine and that is not observable through the API. The mod does
  not claim asynchronous failure fallback. `OrderPersistenceTracker` reports only a position /
  `getCurrentTargetId()` proxy, labeled as such in every report.

## 5. Consequences for the commander design

1. Resource decisions use `Map<String,Double>` balances and cost maps end to end; no single-currency
   assumption remains in `Economy`, `ObservationSnapshot`, `DecisionOption`, `ActionExecutor`, or
   `DecisionJournal`.
2. Terrain checks use actual loaded tile data plus BFS reachability; if data is unavailable, the
   engine is left to accept/reject the order rather than the mod inventing a map.
3. Production cannot cancel a factory queue through this API. The mod inspects queue flags and picks
   among available actions; an explicit queue override would require an engine/API change outside
   this repository's allowed scope.
4. Order completion and asynchronous rejection cannot be observed. Only same-tick immediate
   `UnitCommandResult.getAccepted()==false` can trigger a deterministic fallback; accepted
   submissions are left to the engine.
5. Belief/vision uses only fog-visible observations; base, expansion pools, and last-known enemy
   clusters carry tick-based staleness and are never treated as currently visible units.
