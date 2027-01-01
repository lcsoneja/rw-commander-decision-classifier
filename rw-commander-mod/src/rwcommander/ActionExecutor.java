package rwcommander;

import io.github.rwx.mod.api.Api;
import io.github.rwx.mod.api.UnitAvailableAction;
import io.github.rwx.mod.api.UnitCommandRequest;
import io.github.rwx.mod.api.UnitCommandResult;
import io.github.rwx.mod.api.UnitCommandTarget;
import io.github.rwx.mod.api.UnitCommandType;
import io.github.rwx.mod.api.UnitRuntimeState;
import io.github.rwx.mod.api.WorldPosition;
import rwcommander.engine.EconomyQuality;

import java.util.HashMap;
import java.util.Map;

/** Re-validates the chosen option against fresh state and submits exactly one engine command. */
public final class ActionExecutor {
    public static final class Result {
        public final boolean accepted;
        public final String order;
        public final String message;

        Result(boolean accepted, String order, String message) {
            this.accepted = accepted;
            this.order = order;
            this.message = message;
        }
    }

    /** Returns null if the option is still legal on fresh state, else a veto reason. */
    public String revalidate(ObservationSnapshot fresh, DecisionOption o) {
        if (o == null) return "no option";
        if (!o.canBeChosen()) return o.vetoReason != null ? o.vetoReason : (o.infeasibleReason != null ? o.infeasibleReason : "infeasible");
        Map<Long, UnitRuntimeState> own = new HashMap<>();
        for (UnitRuntimeState u : fresh.own) {
            if (u.getRef() != null) own.put(u.getRef().getInstanceId(), u);
        }
        if (!"HOLD".equals(o.kind)) {
            if (o.unitIds.isEmpty()) return "no unit listed";
            for (Long id : o.unitIds) {
                if (id == null || !own.containsKey(id)) {
                    return "unit " + id + " no longer available";
                }
            }
        }
        if ("BUILD".equals(o.kind)) {
            UnitRuntimeState builder = own.get(o.unitIds.get(0));
            UnitAvailableAction a = fresh.buildActionFor(builder, o.targetTypeId);
            if (a == null) return "build action for " + o.targetTypeId + " no longer available";
            Map<String, Double> cost = o.resourceCost == null || o.resourceCost.isEmpty() ? fresh.costOf(a) : o.resourceCost;
            if (!fresh.canAfford(cost)) return "not enough resources (" + fresh.shortfall(cost) + ")";
            if (o.reserveCost != null && !o.reserveCost.isEmpty()
                    && !EconomyQuality.canAffordWithReserve(fresh, cost, o.reserveCost)) {
                return "reserved by economy policy ("
                        + EconomyQuality.reserveShortfall(fresh, cost, o.reserveCost) + ")";
            }
            o.action = a;
        } else if ("CUSTOM_ACTION".equals(o.kind)) {
            UnitRuntimeState factory = own.get(o.unitIds.get(0));
            if (o.action == null) return "no action recorded";
            UnitAvailableAction a = findAction(factory, o.action.getActionId(), o.targetTypeId);
            if (a == null) return "action " + o.action.getActionId() + " no longer available";
            if (a.getQueued()) return "action " + o.action.getActionId() + " already queued";
            Map<String, Double> cost = o.resourceCost == null || o.resourceCost.isEmpty() ? fresh.costOf(a) : o.resourceCost;
            if (!fresh.canAfford(cost)) return "not enough resources (" + fresh.shortfall(cost) + ")";
            if (o.reserveCost != null && !o.reserveCost.isEmpty()
                    && !EconomyQuality.canAffordWithReserve(fresh, cost, o.reserveCost)) {
                return "reserved by economy policy ("
                        + EconomyQuality.reserveShortfall(fresh, cost, o.reserveCost) + ")";
            }
            o.action = a;
        }
        if (o.targetX != null && o.targetY != null) {
            if (o.targetX < 0 || o.targetY < 0 || o.targetX > fresh.worldWidth() || o.targetY > fresh.worldHeight()) {
                return "target outside map";
            }
        }
        return null;
    }

    private UnitAvailableAction findAction(UnitRuntimeState u, String actionId, String typeId) {
        if (u == null || u.getAvailableActions() == null) return null;
        for (UnitAvailableAction a : u.getAvailableActions()) {
            if (a == null || !a.getAvailable() || a.getQueued()) continue;
            if (actionId != null && actionId.equals(a.getActionId())) return a;
            if (typeId != null && typeId.equals(a.getUnitTypeId())) return a;
        }
        return null;
    }

    public Result execute(Api api, ObservationSnapshot fresh, DecisionOption o, String matchId, int seq, int targetTeam) {
        if ("HOLD".equals(o.kind)) {
            return new Result(true, "HOLD (no command)", "hold");
        }
        String commandId = matchId + "-" + seq + "-" + o.id;
        UnitCommandType type;
        UnitCommandTarget target = null;
        String actionId = null;
        String buildType = null;
        boolean unitTargetKind = "ATTACK_UNIT".equals(o.kind) || "GUARD_UNIT".equals(o.kind)
                || "REPAIR_UNIT".equals(o.kind) || "RECLAIM_UNIT".equals(o.kind)
                || "LOAD_INTO_UNIT".equals(o.kind) || "LOAD_UP_UNIT".equals(o.kind);
        Long targetUnitId = unitTargetKind
                ? (o.targetUnitId != null ? o.targetUnitId : o.targetEnemyId)
                : o.targetUnitId;
        if ("BUILD".equals(o.kind)) {
            type = UnitCommandType.BUILD;
            target = new UnitCommandTarget.Point(new WorldPosition(o.targetX, o.targetY, 0f));
            buildType = o.targetTypeId;
        } else if ("CUSTOM_ACTION".equals(o.kind)) {
            type = UnitCommandType.CUSTOM_ACTION;
            target = new UnitCommandTarget.Point(new WorldPosition(o.targetX, o.targetY, 0f));
            actionId = o.action.getActionId();
        } else if ("MOVE".equals(o.kind) || "ATTACK_MOVE".equals(o.kind) || "PATROL".equals(o.kind)
                || "ATTACK_UNIT".equals(o.kind) || "GUARD_UNIT".equals(o.kind)
                || "REPAIR_UNIT".equals(o.kind) || "RECLAIM_UNIT".equals(o.kind)
                || "LOAD_INTO_UNIT".equals(o.kind) || "LOAD_UP_UNIT".equals(o.kind)
                || "STOP".equals(o.kind) || "SET_RALLY".equals(o.kind)) {
            type = UnitCommandType.valueOf(o.kind);
            if (unitTargetKind && targetUnitId != null) {
                target = new UnitCommandTarget.Unit(targetUnitId);
            } else if (unitTargetKind) {
                return new Result(false, o.kind, "missing unit target for " + o.kind);
            } else if (!"STOP".equals(o.kind)) {
                if (o.targetX == null || o.targetY == null) {
                    return new Result(false, o.kind, "missing target for " + o.kind);
                }
                target = new UnitCommandTarget.Point(new WorldPosition(o.targetX, o.targetY, 0f));
            }
        } else {
            return new Result(false, o.kind, "unsupported option kind " + o.kind);
        }
        String order = o.id + ": " + type + " units=" + o.unitIds + " target="
                + (targetUnitId != null ? "unit:" + targetUnitId
                : (o.targetX == null ? "none" : (Math.round(o.targetX) + "," + Math.round(o.targetY))))
                + (actionId == null ? "" : " action=" + actionId)
                + (buildType == null ? "" : " build=" + buildType);
        try {
            UnitCommandResult r = api.getCommands().submit(new UnitCommandRequest(
                    commandId, targetTeam, o.unitIds, type, target,
                    false, false, false, actionId, buildType, 1, new HashMap<>()));
            boolean ok = r != null && r.getAccepted();
            String msg = r == null ? "null result" : (r.getMessage() == null ? "accepted" : r.getMessage());
            return new Result(ok, order, msg);
        } catch (Throwable t) {
            return new Result(false, order, "submit failed: " + t);
        }
    }
}
