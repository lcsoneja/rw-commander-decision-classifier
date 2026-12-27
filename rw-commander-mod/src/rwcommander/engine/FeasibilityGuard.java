package rwcommander.engine;

import io.github.rwx.mod.api.UnitRuntimeState;
import rwcommander.CommanderConfig;
import rwcommander.DecisionOption;
import rwcommander.ObservationSnapshot;
import rwcommander.arch.ModProfile;
import rwcommander.arch.OutcomeMemory;
import rwcommander.arch.TacticalMapState;
import rwcommander.arch.TerrainGrid;
import rwcommander.arch.UnitProfile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Final deterministic legality guard (never an ML judgement): checks the action still exists,
 * secondary resources are available, the target is reachable on the terrain for at least one
 * selected unit, and the target is not inside an OutcomeMemory hazardous zone.
 */
public final class FeasibilityGuard {
    public static final class Result {
        public final boolean allowed;
        public final String reason;

        private Result(boolean allowed, String reason) {
            this.allowed = allowed;
            this.reason = reason == null ? "" : reason;
        }

        public static Result ok() {
            return new Result(true, "");
        }

        public static Result veto(String reason) {
            return new Result(false, reason == null || reason.isEmpty() ? "infeasible" : reason);
        }
    }

    private final CommanderConfig cfg;
    private ModProfile profile = ModProfile.empty();
    private TacticalMapState map = TacticalMapState.unavailable("not loaded");
    private OutcomeMemory outcomeMemory;

    public FeasibilityGuard() {
        this(new CommanderConfig());
    }

    public FeasibilityGuard(CommanderConfig cfg) {
        this.cfg = cfg == null ? new CommanderConfig() : cfg;
    }

    public void update(ModProfile profile, TacticalMapState map, OutcomeMemory outcomeMemory) {
        if (profile != null) this.profile = profile;
        if (map != null) this.map = map;
        if (outcomeMemory != null) this.outcomeMemory = outcomeMemory;
    }

    public Result check(ObservationSnapshot snap, DecisionOption o) {
        if (o == null) return Result.veto("no option");
        if ("HOLD".equals(o.kind)) return Result.ok();
        if (snap == null) return Result.veto("no observation");
        if ("BUILD".equals(o.kind)) {
            if (snap.ownBuilders().isEmpty()) return Result.veto("no live builder");
            UnitRuntimeState builder = snap.ownBuilders().get(0);
            if (snap.buildActionFor(builder, o.targetTypeId) == null) {
                return Result.veto("build action for " + o.targetTypeId + " unavailable");
            }
        } else if ("CUSTOM_ACTION".equals(o.kind)) {
            if (o.action == null) return Result.veto("no action recorded");
            if (o.unitIds.isEmpty()) return Result.veto("no unit available for action");
            Long unitId = o.unitIds.get(0);
            UnitRuntimeState unit = null;
            for (UnitRuntimeState u : snap.own) {
                if (u != null && u.getRef() != null && unitId != null
                        && u.getRef().getInstanceId() == unitId) {
                    unit = u;
                    break;
                }
            }
            if (unit == null) return Result.veto("unit for action is no longer available");
            boolean found = false;
            if (unit.getAvailableActions() != null) {
                for (io.github.rwx.mod.api.UnitAvailableAction a : unit.getAvailableActions()) {
                    if (a == null || !a.getAvailable()) continue;
                    if (o.action.getActionId() != null && o.action.getActionId().equals(a.getActionId())) {
                        found = true;
                        break;
                    }
                    if (o.action.getUnitTypeId() != null && o.action.getUnitTypeId().equals(a.getUnitTypeId())) {
                        found = true;
                        break;
                    }
                }
            }
            if (!found) return Result.veto("action " + o.action.getActionId() + " unavailable on unit");
        }
        Result resource = checkSecondaryResources(snap, o);
        if (!resource.allowed) return resource;
        Result prodDomain = checkProductionDomain(snap, o);
        if (!prodDomain.allowed) return prodDomain;
        Result reach = checkReachability(snap, o);
        if (!reach.allowed) return reach;
        Result hazard = checkHazard(o);
        if (!hazard.allowed) return hazard;
        return Result.ok();
    }

    private Result checkSecondaryResources(ObservationSnapshot snap, DecisionOption o) {
        Map<String, Double> required = requiredCost(snap, o);
        if (!required.isEmpty() && !snap.canAfford(required)) {
            return Result.veto("not enough resources (" + snap.shortfall(required) + ") for "
                    + (o.targetTypeId == null ? o.kind : o.targetTypeId));
        }
        if (o.targetTypeId == null || o.targetTypeId.isEmpty()) return Result.ok();
        UnitProfile p = profile.get(o.targetTypeId);
        if (p == null) return Result.ok();
        if (p.secondaryUpkeep > 0) {
            if (!required.isEmpty()) {
                for (String currency : required.keySet()) {
                    if (snap.balance(currency) <= 1e-9) {
                        return Result.veto("secondary resource '" + currency + "' unavailable for "
                                + o.targetTypeId);
                    }
                }
            } else {
                boolean anyBalance = false;
                for (Double v : snap.balances().values()) {
                    if (v != null && v > 1e-9) {
                        anyBalance = true;
                        break;
                    }
                }
                if (!anyBalance) {
                    return Result.veto("secondary resource unavailable for " + o.targetTypeId);
                }
            }
        }
        return Result.ok();
    }

    /** Actual currencies needed by this option, discovered from the live action properties. */
    private Map<String, Double> requiredCost(ObservationSnapshot snap, DecisionOption o) {
        if (o.resourceCost != null && !o.resourceCost.isEmpty()) return o.resourceCost;
        if ("CUSTOM_ACTION".equals(o.kind) && o.action != null) return snap.costOf(o.action);
        if ("BUILD".equals(o.kind)) {
            for (UnitRuntimeState builder : snap.ownBuilders()) {
                io.github.rwx.mod.api.UnitAvailableAction a = snap.buildActionFor(builder, o.targetTypeId);
                if (a != null) return snap.costOf(a);
            }
        }
        return java.util.Collections.emptyMap();
    }

    /**
     * Generic domain gate for combat production. Economy/resource-pool buildings are never
     * blocked; land-only combat units are capped on island-trapped maps.
     */
    private Result checkProductionDomain(ObservationSnapshot snap, DecisionOption o) {
        if (!"CUSTOM_ACTION".equals(o.kind) || o.action == null) return Result.ok();
        String producedType = o.action.getUnitTypeId();
        if (producedType == null) return Result.ok();
        UnitProfile p = profile.get(producedType);
        if (p == null || p.building || !p.canAttack) return Result.ok();
        if (!TerrainGrid.isLandOnlyMovement(p.movementType)) return Result.ok();
        if (!isIslandTrapped(snap)) return Result.ok();
        int ownLand = 0;
        for (UnitRuntimeState u : snap.own) {
            if (u == null || u.isBuilding()) continue;
            UnitProfile up = profile.get(u.getTypeId());
            if (up != null && up.canAttack && TerrainGrid.isLandOnlyMovement(up.movementType)) ownLand++;
        }
        int cap = Math.max(0, cfg.islandGarrisonCap);
        if (ownLand >= cap) {
            return Result.veto("land-only combat production unreachable on island map (own=" + ownLand
                    + " garrisonCap=" + cap + ")");
        }
        return Result.ok();
    }

    private boolean isIslandTrapped(ObservationSnapshot snap) {
        if (snap == null || snap.tacticalMap == null || !snap.tacticalMap.isAvailable()) return false;
        if (snap.visibleEnemies == null || snap.visibleEnemies.isEmpty()) return false;
        TerrainGrid grid = snap.tacticalMap.terrain;
        if (grid == null || !grid.isAvailable()) return false;
        if (grid.count(TerrainGrid.WATER) <= 0) return false;
        if (grid.componentCount("LAND") <= 1) return false;
        for (UnitRuntimeState e : snap.visibleEnemies) {
            if (e == null || e.getPosition() == null) continue;
            if (grid.reachable("LAND", snap.baseX, snap.baseY,
                    e.getPosition().getX(), e.getPosition().getY())) return false;
        }
        return true;
    }

    private Result checkReachability(ObservationSnapshot snap, DecisionOption o) {
        if (o.targetX == null || o.targetY == null) return Result.ok();
        if ("BUILD".equals(o.kind) || "CUSTOM_ACTION".equals(o.kind)) return Result.ok();
        if (map == null || !map.isAvailable()) return Result.ok();
        float tx = o.targetX;
        float ty = o.targetY;
        Map<Long, UnitRuntimeState> own = new HashMap<>();
        for (UnitRuntimeState u : snap.own) {
            if (u.getRef() != null) own.put(u.getRef().getInstanceId(), u);
        }
        List<Long> reachable = new ArrayList<>();
        List<Long> dropped = new ArrayList<>();
        for (Long id : o.unitIds) {
            UnitRuntimeState u = id == null ? null : own.get(id);
            if (u == null) continue;
            String movement = movementOf(u);
            if (map.reachable(movement, u.getPosition().getX(), u.getPosition().getY(), tx, ty)) {
                reachable.add(id);
            } else {
                dropped.add(id);
            }
        }
        if (reachable.isEmpty()) {
            return Result.veto("target unreachable on terrain for all selected units");
        }
        if (!dropped.isEmpty()) {
            o.unitIds.clear();
            o.unitIds.addAll(reachable);
            o.classifierNote = (o.classifierNote == null ? "" : o.classifierNote + "; ")
                    + "FeasibilityGuard dropped unreachable units " + dropped;
        }
        return Result.ok();
    }

    public Result checkUnitReachability(ObservationSnapshot snap, UnitRuntimeState u, float tx, float ty) {
        if (u == null || snap == null || map == null || !map.isAvailable()) return Result.ok();
        if (map.reachable(movementOf(u), u.getPosition().getX(), u.getPosition().getY(), tx, ty)) {
            return Result.ok();
        }
        return Result.veto("unit " + (u.getRef() == null ? "?" : u.getRef().getInstanceId())
                + " cannot reach target on terrain");
    }

    private Result checkHazard(DecisionOption o) {
        if (outcomeMemory == null || o.targetX == null || o.targetY == null) return Result.ok();
        if (outcomeMemory.isHazardousAt(o.targetX, o.targetY)) {
            return Result.veto("target is inside a hazardous sector (recent mass loss)");
        }
        return Result.ok();
    }

    private String movementOf(UnitRuntimeState u) {
        UnitProfile p = profile.get(u.getTypeId());
        if (p != null && p.movementType != null && !p.movementType.isEmpty()) return p.movementType;
        return u.getAirborne() ? "AIR" : "LAND";
    }
}
