package rwcommander.engine;

import io.github.rwx.mod.api.UnitAvailableAction;
import io.github.rwx.mod.api.UnitRuntimeState;
import rwcommander.CommanderConfig;
import rwcommander.DecisionOption;
import rwcommander.ObservationSnapshot;
import rwcommander.TargetSelector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Generic idle/assignment sweeper. Tracks every owned mobile combat unit and classifies it into
 * an explicit role. It never looks at unit names or ids: non-combat units are excluded only through
 * generic runtime flags/properties (builder, factory, harvester, transport, immobile, cannot attack).
 * Stalled or never-ordered near-base combat units are routed to STAGING / SET_RALLY / GUARD / ENGAGE
 * even while the commander posture is HOLD.
 */
public final class UnitAssignmentTracker {
    public static final String NON_COMBAT = "NON_COMBAT";
    public static final String ROLE_BUILDER = "BUILDER";
    public static final String ROLE_HARVESTER = "HARVESTER";
    public static final String ROLE_TRANSPORT = "TRANSPORT";
    public static final String ROLE_INCOME = "INCOME";
    public static final String ROLE_STAGING = "STAGING";
    public static final String ROLE_ATTACK_WAVE = "ATTACK_WAVE";
    public static final String ROLE_BASE_GUARD = "BASE_GUARD";
    public static final String ROLE_FLANK_GUARD = "FLANK_GUARD";
    public static final String ROLE_SCOUT = "SCOUT";
    public static final String ROLE_RETREATING = "RETREATING";

    public static final String CONTROL_IDLE_ENGAGE = "CTRL_IDLE_ENGAGE";
    public static final String CONTROL_IDLE_STAGE = "CTRL_IDLE_STAGE";
    public static final String CONTROL_IDLE_GUARD = "CTRL_IDLE_GUARD";
    public static final String CONTROL_SET_RALLY = "CTRL_SET_RALLY";

    public static final float MOVE_EPSILON_PX = 24f;

    /** Role-aware assignment lease durations; a lease never outlives firstCommand + HARD_MAX. */
    public static final int DEFAULT_LEASE_TICKS = 360; // 6 s general mobile order
    public static final int SHORT_LEASE_TICKS = 240; // 4 s build/repair/expand
    public static final int MEDIUM_LEASE_TICKS = 480; // 8 s rally/stage/hold-like/regroup
    public static final int SCOUT_LEASE_TICKS = 600; // 10 s scouting
    public static final int ENGAGE_LEASE_TICKS = 600; // 10 s attack/engage
    public static final int DEFEND_GUARD_LEASE_TICKS = 720; // 12 s defending/guarding
    public static final int HARD_MAX_LEASE_TICKS = 1200; // 20 s absolute cap from first command
    public static final int MAX_TRACKED_LEASES = 512;

    /** Explicit responsibility lanes sharing one unit-ownership lease registry. */
    public static final String LANE_ECONOMY = "ECONOMY";
    public static final String LANE_PRODUCTION = "PRODUCTION";
    public static final String LANE_COMBAT = "COMBAT";
    public static final String LANE_SCOUT = "SCOUT";
    public static final String LANE_CONTROL = "CONTROL";

    /** Bounded lease for one unit recently commanded by an accepted ActionExecutor submission. */
    public static final class Lease {
        public long unitId;
        public String optionId;
        public String lane = LANE_CONTROL;
        public long firstTick;
        public long untilTick;
        public int refreshCount;

        @Override
        public String toString() {
            return "unit=" + unitId + " option=" + optionId + " lane=" + lane + " until=" + untilTick
                    + " refreshes=" + refreshCount;
        }
    }

    public static final class Assignment {
        public long unitId;
        public String role = NON_COMBAT;
        public int squadId;
        public long firstSeenTick;
        public long lastMoveTick;
        public long lastCommandTick = Long.MIN_VALUE;
        public float lastX;
        public float lastY;
        public float lastTargetX;
        public float lastTargetY;
        public boolean stalled;
        public boolean mobileCombat;

        @Override
        public String toString() {
            return "unit=" + unitId + " role=" + role + " squad=" + squadId
                    + " stalled=" + stalled + " lastCommandTick=" + lastCommandTick;
        }
    }

    private final CommanderConfig cfg;
    private final Map<Long, Assignment> assignments = new LinkedHashMap<>();
    private final Map<Long, Lease> leases = new LinkedHashMap<>();
    private long lastControlTick = Long.MIN_VALUE;
    private double currentIdleCombatRatio = 0.0;
    private int mobileCombatCount = 0;
    private int stalledCombatCount = 0;
    private int sweeperFireCount = 0;
    private int leaseSkippedCount = 0;
    private String lastControlSummary = "";

    public UnitAssignmentTracker(CommanderConfig cfg) {
        this.cfg = cfg == null ? new CommanderConfig() : cfg;
    }

    public void reset() {
        assignments.clear();
        leases.clear();
        lastControlTick = Long.MIN_VALUE;
        currentIdleCombatRatio = 0.0;
        mobileCombatCount = 0;
        stalledCombatCount = 0;
        sweeperFireCount = 0;
        leaseSkippedCount = 0;
        lastControlSummary = "";
    }

    public Map<Long, Assignment> assignments() {
        return assignments;
    }

    public Assignment assignment(long unitId) {
        return assignments.get(unitId);
    }

    public int mobileCombatCount() {
        return mobileCombatCount;
    }

    public int stalledCombatCount() {
        return stalledCombatCount;
    }

    public double idleCombatRatio() {
        return currentIdleCombatRatio;
    }

    public String lastControlSummary() {
        return lastControlSummary;
    }

    public int sweeperFireCount() {
        return sweeperFireCount;
    }

    public int leaseSkippedCount() {
        return leaseSkippedCount;
    }

    public int activeLeaseCount(long tick) {
        int n = 0;
        for (Lease l : leases.values()) {
            if (l != null && tick <= l.untilTick) n++;
        }
        return n;
    }

    public long leaseUntil(long unitId) {
        Lease l = leases.get(unitId);
        return l == null ? Long.MIN_VALUE : l.untilTick;
    }

    public boolean hasActiveLease(long unitId, long tick) {
        Lease l = leases.get(unitId);
        return l != null && tick <= l.untilTick;
    }

    /**
     * Lease duration by option type/role. Every value is clamped to [60, HARD_MAX_LEASE_TICKS].
     * The option id (not movement) selects the bound, so movement/jitter cannot create leases.
     * Defend/guard and scout orders get longer leases than the 180-tick idle sweeper threshold;
     * build/repair/expand orders keep a short lease so idle workers are reclaimed quickly.
     */
    /** Maps a command option to its responsibility lane; used only for ownership accounting. */
    public static String laneForOption(String optionId) {
        String id = optionId == null ? "" : optionId.toUpperCase(Locale.ROOT);
        if (id.contains("SCOUT")) return LANE_SCOUT;
        if (id.contains("BUILD") || id.contains("EXPAND") || id.contains("REPAIR")
                || id.contains("ECONOMY") || id.contains("HARVEST")) return LANE_ECONOMY;
        if (id.contains("PRODUCE") || id.contains("TRAIN")) return LANE_PRODUCTION;
        if (id.contains("DEFEND") || id.contains("ENGAGE") || id.contains("ATTACK")
                || id.contains("GUARD") || id.contains("RETREAT") || id.contains("REGROUP")
                || id.contains("CTRL_IDLE")) return LANE_COMBAT;
        return LANE_CONTROL;
    }

    /**
     * Lane that currently owns this unit at {@code tick}, or null when no live lease exists.
     * Leases are the single ownership record shared by the economy/production orders, Layer 1
     * combat/scout orders, and the idle sweeper.
     */
    public String ownerLane(long unitId, long tick) {
        Lease l = leases.get(unitId);
        if (l == null || tick > l.untilTick) return null;
        return l.lane;
    }

    /** True when another lane holds a live lease on the unit at {@code tick}. */
    public boolean isOwnedByOtherLane(long unitId, long tick, String requestingLane) {
        String owner = ownerLane(unitId, tick);
        if (owner == null) return false;
        return requestingLane == null || !owner.equals(requestingLane);
    }

    public static int leaseTicksFor(String optionId) {
        String id = optionId == null ? "" : optionId.toUpperCase(Locale.ROOT);
        int ttl = DEFAULT_LEASE_TICKS;
        if (id.contains("DEFEND") || id.contains("GUARD")) ttl = DEFEND_GUARD_LEASE_TICKS;
        else if (id.contains("SCOUT")) ttl = SCOUT_LEASE_TICKS;
        else if (id.contains("ENGAGE") || id.contains("ATTACK")) ttl = ENGAGE_LEASE_TICKS;
        else if (id.contains("HOLD") || id.contains("RALLY") || id.contains("STAGE")) ttl = MEDIUM_LEASE_TICKS;
        else if (id.contains("REGROUP") || id.contains("RETREAT")) ttl = MEDIUM_LEASE_TICKS;
        else if (id.contains("EXPAND") || id.contains("PRODUCE")
                || id.contains("BUILD") || id.contains("REPAIR")) ttl = SHORT_LEASE_TICKS;
        else if (id.contains("MOVE")) ttl = DEFAULT_LEASE_TICKS;
        return Math.max(60, Math.min(ttl, HARD_MAX_LEASE_TICKS));
    }

    /**
     * Registers a lease only for an accepted non-HOLD ActionExecutor submission. Repeated calls
     * can extend a lease only up to firstTick + HARD_MAX_LEASE_TICKS; the map itself is bounded to
     * MAX_TRACKED_LEASES entries.
     */
    public static boolean registerLeaseIfAccepted(UnitAssignmentTracker tracker, DecisionOption option,
                                                   boolean accepted, long tick) {
        if (tracker == null || option == null || !accepted) return false;
        if ("HOLD".equalsIgnoreCase(option.kind)) return false;
        tracker.registerLease(option.id, option.unitIds, tick);
        return true;
    }

    public void registerLease(String optionId, List<Long> unitIds, long tick) {
        if (unitIds == null || unitIds.isEmpty()) return;
        int ttl = leaseTicksFor(optionId);
        for (Long unitId : unitIds) {
            if (unitId == null) continue;
            Lease existing = leases.get(unitId);
            boolean active = existing != null && tick <= existing.untilTick;
            Lease lease = active ? existing : new Lease();
            if (!active) {
                lease.unitId = unitId;
                lease.firstTick = tick;
                lease.refreshCount = 0;
            } else {
                lease.refreshCount++;
            }
            lease.optionId = optionId;
            lease.lane = laneForOption(optionId);
            long hardCap = lease.firstTick + HARD_MAX_LEASE_TICKS;
            long requestedUntil = Math.min(tick + ttl, hardCap);
            if (requestedUntil > lease.untilTick) lease.untilTick = requestedUntil;
            leases.put(unitId, lease);
        }
        pruneLeases(tick);
    }

    private void pruneLeases(long tick) {
        leases.entrySet().removeIf(e -> e.getValue() == null || tick > e.getValue().untilTick);
        while (leases.size() > MAX_TRACKED_LEASES) {
            Long oldest = leases.keySet().iterator().next();
            leases.remove(oldest);
        }
    }

    public boolean isMobileCombat(UnitRuntimeState u) {
        if (u == null || u.isBuilding() || u.isBuilder() || u.isFactory()) return false;
        Map<String, Object> props = u.getProperties();
        if (props != null) {
            if (boolProp(props, "builder") || boolProp(props, "isBuilder") || boolProp(props, "canBuild")) return false;
            if (boolProp(props, "isHarvester") || boolProp(props, "harvester") || boolProp(props, "isMiner")) return false;
            if (boolProp(props, "factory") || boolProp(props, "isFactory")) return false;
            if (numberProp(props, "transportCapacity") > 0.0 || numberProp(props, "maxTransport") > 0.0
                    || numberProp(props, "transport.capacity") > 0.0) return false;
        }
        // Live instance flags win over generic type metadata tags.
        if (u.getCanAttack() != null) {
            if (!u.getCanAttack()) return false;
        } else if (props != null && (Boolean.FALSE.equals(props.get("unit.attack"))
                || Boolean.FALSE.equals(props.get("canAttack")))) {
            return false;
        }
        if (u.getCanMove() != null) {
            if (!u.getCanMove()) return false;
        }
        return true;
    }

    private String nonCombatRole(UnitRuntimeState u) {
        if (u.isBuilding()) return NON_COMBAT;
        if (u.isBuilder()) return ROLE_BUILDER;
        Map<String, Object> props = u.getProperties();
        if (props != null) {
            if (boolProp(props, "builder") || boolProp(props, "isBuilder") || boolProp(props, "canBuild")) return ROLE_BUILDER;
            if (boolProp(props, "factory") || boolProp(props, "isFactory")) return ROLE_INCOME;
            if (boolProp(props, "isHarvester") || boolProp(props, "harvester") || boolProp(props, "isMiner")) return ROLE_HARVESTER;
            if (numberProp(props, "transportCapacity") > 0.0 || numberProp(props, "maxTransport") > 0.0
                    || numberProp(props, "transport.capacity") > 0.0) return ROLE_TRANSPORT;
        }
        return NON_COMBAT;
    }

    /** Refreshes roles, movement history and idle ratio from a fog-legal snapshot. */
    public void update(ObservationSnapshot snap, long tick) {
        if (snap == null) return;
        Map<Long, Assignment> next = new LinkedHashMap<>();
        int combat = 0;
        int stalled = 0;
        for (UnitRuntimeState u : snap.own) {
            if (u == null || u.getRef() == null || u.getPosition() == null) continue;
            if (u.isBuilding()) continue;
            long id = u.getRef().getInstanceId();
            float x = u.getPosition().getX();
            float y = u.getPosition().getY();
            Assignment a = assignments.get(id);
            if (a == null) {
                a = new Assignment();
                a.unitId = id;
                a.firstSeenTick = tick;
                a.lastMoveTick = tick;
                a.lastX = x;
                a.lastY = y;
            }
            boolean mobileCombat = isMobileCombat(u);
            a.mobileCombat = mobileCombat;
            if (!mobileCombat) {
                a.role = nonCombatRole(u);
                a.stalled = false;
                next.put(id, a);
                continue;
            }
            double moved = Math.hypot(x - a.lastX, y - a.lastY);
            if (moved >= MOVE_EPSILON_PX) {
                a.lastX = x;
                a.lastY = y;
                a.lastMoveTick = tick;
            } else {
                a.lastX = x;
                a.lastY = y;
            }
            long stillFor = Math.max(0L, tick - a.lastMoveTick);
            int stallTicks = Math.max(30, cfg.idleStallTicks);
            a.stalled = tick >= a.firstSeenTick + Math.min(stallTicks, 30)
                    && stillFor >= stallTicks;
            a.role = classifyRole(snap, u);
            a.squadId = squadFor(a.role);
            next.put(id, a);
            combat++;
            if (a.stalled && !ROLE_RETREATING.equals(a.role)) stalled++;
        }
        assignments.clear();
        assignments.putAll(next);
        mobileCombatCount = combat;
        stalledCombatCount = stalled;
        currentIdleCombatRatio = combat <= 0 ? 0.0 : stalled / (double) combat;
    }

    private String classifyRole(ObservationSnapshot snap, UnitRuntimeState u) {
        float x = u.getPosition().getX();
        float y = u.getPosition().getY();
        double hpFrac = u.getMaxHealth() > 0 ? u.getHealth() / (double) u.getMaxHealth() : 1.0;
        double nearestEnemy = Double.MAX_VALUE;
        boolean enemyNearBase = false;
        for (UnitRuntimeState e : snap.visibleEnemies) {
            if (e == null || e.getPosition() == null) continue;
            double d = Math.hypot(e.getPosition().getX() - x, e.getPosition().getY() - y);
            if (d < nearestEnemy) nearestEnemy = d;
            double eb = Math.hypot(e.getPosition().getX() - snap.baseX, e.getPosition().getY() - snap.baseY);
            if (eb <= cfg.defenseRadiusPx) enemyNearBase = true;
        }
        if (enemyNearBase && hpFrac < 0.35 && nearestEnemy <= 450.0) return ROLE_RETREATING;
        if (snap.visibleEnemies.isEmpty()) {
            double fromBase = Math.hypot(x - snap.baseX, y - snap.baseY);
            return fromBase > cfg.defenseRadiusPx * 1.5 ? ROLE_SCOUT : ROLE_STAGING;
        }
        if (enemyNearBase) return ROLE_BASE_GUARD;
        double fromBase = Math.hypot(x - snap.baseX, y - snap.baseY);
        if (u.getAirborne() || fromBase > cfg.defenseRadiusPx * 0.85) return ROLE_FLANK_GUARD;
        return ROLE_ATTACK_WAVE;
    }

    private static int squadFor(String role) {
        if (ROLE_ATTACK_WAVE.equals(role)) return 1;
        if (ROLE_FLANK_GUARD.equals(role)) return 2;
        if (ROLE_BASE_GUARD.equals(role)) return 3;
        if (ROLE_STAGING.equals(role)) return 4;
        if (ROLE_SCOUT.equals(role)) return 5;
        if (ROLE_RETREATING.equals(role)) return 6;
        return 0;
    }

    /**
     * Builds at most one control order for stalled/unassigned mobile combat units, or null.
     * Uses SET_RALLY when the active mod exposes a setRally action, otherwise GUARD / MOVE.
     * Call after {@link #update(ObservationSnapshot, long)}.
     */
    public DecisionOption planControl(ObservationSnapshot snap, long tick, boolean baseUnderAttack) {
        if (snap == null) return null;
        int cadence = Math.max(10, cfg.idleControlTicks);
        int minGap = Math.max(cadence, cfg.idleControlCooldownTicks);
        if (lastControlTick != Long.MIN_VALUE && tick - lastControlTick < minGap) {
            return null;
        }
        List<UnitRuntimeState> stalled = new ArrayList<>();
        int skippedByLease = 0;
        for (UnitRuntimeState u : snap.own) {
            if (u == null || u.getRef() == null || u.getPosition() == null) continue;
            Assignment a = assignments.get(u.getRef().getInstanceId());
            if (a == null || !a.mobileCombat || !a.stalled) continue;
            if (ROLE_RETREATING.equals(a.role)) continue;
            if (hasActiveLease(u.getRef().getInstanceId(), tick)
                    || (FeatureFlags.ownershipLanes()
                    && isOwnedByOtherLane(u.getRef().getInstanceId(), tick, LANE_CONTROL))) {
                skippedByLease++;
                leaseSkippedCount++;
                continue;
            }
            stalled.add(u);
        }
        if (stalled.isEmpty()) {
            lastControlSummary = skippedByLease > 0
                    ? "all stalled mobile combat units are under active assignment lease (" + skippedByLease + ")"
                    : "no stalled mobile combat units";
            return null;
        }
        Collections.sort(stalled, new Comparator<UnitRuntimeState>() {
            @Override
            public int compare(UnitRuntimeState a, UnitRuntimeState b) {
                long ai = a.getRef() == null ? 0L : a.getRef().getInstanceId();
                long bi = b.getRef() == null ? 0L : b.getRef().getInstanceId();
                return Long.compare(ai, bi);
            }
        });
        int n = TargetSelector.orderSize(stalled.size());
        List<UnitRuntimeState> picked = stalled.subList(0, n);

        // 1) Visible enemy: pull stalled combat units into the active wave / defense.
        UnitRuntimeState target = TargetSelector.selectPrimaryTarget(snap);
        if (target != null && target.getPosition() != null) {
            DecisionOption o = new DecisionOption();
            o.id = CONTROL_IDLE_ENGAGE;
            o.kind = "ATTACK_MOVE";
            o.hypothesis = "Because stalled combat units have no active assignment and an enemy is visible, the control layer should pull them into the attack wave.";
            for (UnitRuntimeState u : picked) o.unitIds.add(u.getRef().getInstanceId());
            o.targetX = clampX(snap, target.getPosition().getX());
            o.targetY = clampY(snap, target.getPosition().getY());
            o.targetEnemyId = target.getRef() == null ? null : target.getRef().getInstanceId();
            o.cost = 0.0;
            o.summary = "Control: pull " + n + " stalled mobile combat unit(s) into "
                    + (baseUnderAttack ? "base defense" : "attack wave") + " at ("
                    + Math.round(o.targetX) + "," + Math.round(o.targetY) + ")";
            markIssued(picked, tick, o.targetX, o.targetY);
            lastControlTick = tick;
            lastControlSummary = o.summary;
            sweeperFireCount++;
            return o;
        }

        // 2) No visible enemy: prefer a production building's SET_RALLY action, only if available.
        float[] staging = stagingPoint(snap);
        List<Long> rallyBuildings = new ArrayList<>();
        for (UnitRuntimeState u : snap.own) {
            if (u == null || u.getRef() == null || u.getAvailableActions() == null) continue;
            for (UnitAvailableAction a : u.getAvailableActions()) {
                if (a == null || !a.getAvailable() || a.getQueued()) continue;
                if (a.getActionType() != null && "setRally".equalsIgnoreCase(a.getActionType())) {
                    rallyBuildings.add(u.getRef().getInstanceId());
                    break;
                }
            }
            if (rallyBuildings.size() >= TargetSelector.MAX_UNITS_PER_ORDER) break;
        }
        if (!rallyBuildings.isEmpty()) {
            DecisionOption o = new DecisionOption();
            o.id = CONTROL_SET_RALLY;
            o.kind = "SET_RALLY";
            o.hypothesis = "Because stalled combat units are waiting near the base and the active mod exposes a legal SET_RALLY action, the control layer should route new production to the staging point.";
            o.unitIds.addAll(rallyBuildings);
            o.targetX = clampX(snap, staging[0]);
            o.targetY = clampY(snap, staging[1]);
            o.cost = 0.0;
            o.summary = "Control: route production rally to staging ("
                    + Math.round(o.targetX) + "," + Math.round(o.targetY) + ") for "
                    + n + " stalled combat unit(s)";
            markIssued(picked, tick, o.targetX, o.targetY);
            lastControlTick = tick;
            lastControlSummary = o.summary;
            sweeperFireCount++;
            return o;
        }

        // 3) Otherwise guard the most important owned building (or fallback to a staging move).
        UnitRuntimeState building = null;
        for (UnitRuntimeState u : snap.own) {
            if (u == null || u.getRef() == null || !u.isBuilding()) continue;
            if (building == null || u.getMaxHealth() > building.getMaxHealth()) building = u;
        }
        DecisionOption o = new DecisionOption();
        if (building != null) {
            o.id = CONTROL_IDLE_GUARD;
            o.kind = "GUARD_UNIT";
            o.targetUnitId = building.getRef().getInstanceId();
            o.hypothesis = "Because stalled combat units are waiting near the base, the control layer should assign them to guard the key owned building while the active mod exposes no SET_RALLY action.";
            o.summary = "Control: assign " + n + " stalled combat unit(s) to guard building "
                    + building.getTypeId();
        } else {
            o.id = CONTROL_IDLE_STAGE;
            o.kind = "MOVE";
            o.hypothesis = "Because stalled combat units are unassigned and no building or rally action exists, the control layer should move them to an active staging point.";
            o.targetX = clampX(snap, staging[0]);
            o.targetY = clampY(snap, staging[1]);
            o.summary = "Control: move " + n + " stalled combat unit(s) to staging ("
                    + Math.round(o.targetX) + "," + Math.round(o.targetY) + ")";
        }
        for (UnitRuntimeState u : picked) o.unitIds.add(u.getRef().getInstanceId());
        o.cost = 0.0;
        markIssued(picked, tick, o.targetX, o.targetY);
        lastControlTick = tick;
        lastControlSummary = o.summary;
        sweeperFireCount++;
        return o;
    }

    private void markIssued(List<UnitRuntimeState> units, long tick, Float tx, Float ty) {
        for (UnitRuntimeState u : units) {
            Assignment a = assignments.get(u.getRef().getInstanceId());
            if (a == null) continue;
            a.lastCommandTick = tick;
            a.stalled = false;
            if (tx != null && ty != null) {
                a.lastTargetX = tx;
                a.lastTargetY = ty;
            }
        }
    }

    private static float[] stagingPoint(ObservationSnapshot snap) {
        if (snap.tacticalMap != null && snap.tacticalMap.isAvailable()
                && snap.tacticalMap.rallyPoint != null && snap.tacticalMap.rallyPoint.length >= 2) {
            float rx = snap.tacticalMap.rallyPoint[0];
            float ry = snap.tacticalMap.rallyPoint[1];
            if (rx != 0f || ry != 0f) return new float[]{rx, ry};
        }
        double cx = snap.worldWidth() / 2.0;
        double cy = snap.worldHeight() / 2.0;
        double dx = cx - snap.baseX;
        double dy = cy - snap.baseY;
        double len = Math.hypot(dx, dy);
        if (len < 1e-3) {
            dx = 1.0;
            dy = 0.0;
            len = 1.0;
        }
        return new float[]{(float) (snap.baseX + dx / len * 200.0),
                (float) (snap.baseY + dy / len * 200.0)};
    }

    private static float clampX(ObservationSnapshot snap, float x) {
        float w = snap.worldWidth();
        return Math.max(snap.tileWidth, Math.min(Math.max(snap.tileWidth, w - snap.tileWidth), x));
    }

    private static float clampY(ObservationSnapshot snap, float y) {
        float h = snap.worldHeight();
        return Math.max(snap.tileHeight, Math.min(Math.max(snap.tileHeight, h - snap.tileHeight), y));
    }

    private static boolean boolProp(Map<String, Object> props, String key) {
        Object v = props.get(key);
        return Boolean.TRUE.equals(v) || "true".equalsIgnoreCase(String.valueOf(v));
    }

    private static double numberProp(Map<String, Object> props, String key) {
        Object v = props.get(key);
        if (v instanceof Number) return ((Number) v).doubleValue();
        if (v == null) return 0.0;
        try {
            return Double.parseDouble(String.valueOf(v));
        } catch (Throwable ignored) {
            return 0.0;
        }
    }

    public String summary() {
        return String.format(Locale.ROOT, "mobileCombat=%d stalled=%d idleRatio=%.2f sweeperFires=%d "
                        + "leaseSkipped=%d activeLeases=%d lastControl=%s",
                mobileCombatCount, stalledCombatCount, currentIdleCombatRatio,
                sweeperFireCount, leaseSkippedCount, leases.size(),
                lastControlSummary.isEmpty() ? "none" : lastControlSummary);
    }
}
