package rwcommander.arch;

import io.github.rwx.mod.api.UnitRuntimeState;
import rwcommander.ObservationSnapshot;
import rwcommander.UnitStatTable;

import java.util.List;

/**
 * Packs the current game state into a fixed-length (64) float32 array with deterministic slot order.
 * Every slot is clamped to 0..1; NaN/Infinity become 0.
 */
public final class FeatureEncoder {
    public static final int FEATURE_COUNT = 64;

    public static final int S_CREDITS = 0;
    public static final int S_INCOME = 1;
    public static final int S_AFFORDABLE = 2;
    public static final int S_OWN_UNITS = 3;
    public static final int S_OWN_POWER = 4;
    public static final int S_OWN_BUILDINGS = 5;
    public static final int S_OWN_BUILDERS = 6;
    public static final int S_OWN_HARVESTERS = 7;
    public static final int S_COMBAT_GROUND = 8;
    public static final int S_COMBAT_AIR = 9;
    public static final int S_ANTI_AIR = 10;
    public static final int S_ARTILLERY = 11;
    public static final int S_MOBILITY = 12;
    public static final int S_HARVESTER_CAP = 13;
    public static final int S_BUILDER_POWER = 14;
    public static final int S_TRANSPORT_CAP = 15;
    public static final int S_SCOUT = 16;
    public static final int S_ARMY_NEAR_BASE = 17;
    public static final int S_ARMY_RATIO = 18;
    public static final int S_FACTORIES = 19;
    public static final int S_TARGET_HP = 20;
    public static final int S_TARGET_DIST = 21;
    public static final int S_TARGET_BUILDING = 22;
    public static final int S_TARGET_THREAT = 23;
    public static final int S_TARGET_VALUE = 24;
    public static final int S_TARGET_KNOWN = 25;
    public static final int S_ENEMIES = 26;
    public static final int S_ENEMY_POWER = 27;
    public static final int S_THREAT_NEAR_BASE = 28;
    public static final int S_NEAREST_ENEMY = 29;
    public static final int S_ENEMY_AIR = 30;
    public static final int S_ENEMY_ARMORED = 31;
    public static final int S_ENEMY_ADVANCING = 32;
    public static final int S_ENEMY_RETREATING = 33;
    public static final int S_ENEMY_VISIBLE = 34;
    public static final int S_INTENT_ATTACK = 35;
    public static final int S_INTENT_DEFEND = 36;
    public static final int S_INTENT_EXPAND = 37;
    public static final int S_INTENT_HARASS = 38;
    public static final int S_INTENT_SCOUT = 39;
    public static final int S_INTENT_RETREAT = 40;
    public static final int S_INTENT_UNKNOWN = 41;
    public static final int S_INTENT_CONF = 42;
    public static final int S_INTENT_D_NEAREST = 43;
    public static final int S_INTENT_VISIBLE = 44;
    public static final int S_MAP_PASSABLE = 45;
    public static final int S_MAP_RESOURCES = 46;
    public static final int S_MAP_CHOKES = 47;
    public static final int S_MAP_NEAR_CHOKE = 48;
    public static final int S_MAP_NEAREST_RESOURCE = 49;
    public static final int S_MAP_BASE_NEAR_WATER = 50;
    public static final int S_TIME_PHASE = 51;
    public static final int S_TIME_EARLY = 52;
    public static final int S_TIME_MID = 53;
    public static final int S_TIME_LATE = 54;
    public static final int S_THREAT_BEARING_COS = 55;
    public static final int S_THREAT_BEARING_SIN = 56;
    public static final int S_THREAT_CONCENTRATION = 57;
    public static final int S_OWN_BEARING_COS = 58;
    public static final int S_OWN_BEARING_SIN = 59;
    public static final int S_BELIEF_UNCERTAINTY = 60;
    public static final int S_ENEMY_SUPERWEAPON_THREAT = 61;
    public static final int S_ZONE_HAZARD_AT_BASE = 62;
    public static final int S_STALEMATE_PRESSURE = 63;

    public static final String[] NAMES = {
            "credits_norm", "income_norm", "affordable_types", "own_unit_count", "own_power",
            "own_buildings", "own_builders", "own_harvesters",
            "cap_combat_ground", "cap_combat_air", "cap_anti_air", "cap_artillery", "cap_mobility",
            "cap_harvester_income", "cap_builder_power", "cap_transport_cap", "cap_vision_scout",
            "own_army_near_base", "own_army_ratio", "own_factories",
            "target_hp_ratio", "target_distance_to_base", "target_is_building", "target_threat",
            "target_value_priority", "target_known",
            "visible_enemies", "enemy_power", "threat_near_base", "nearest_enemy_distance",
            "enemy_air_power", "enemy_armored_power", "enemy_advancing_fraction", "enemy_retreating_fraction",
            "enemy_intent_visible",
            "intent_attack_base", "intent_defend_base", "intent_expand", "intent_harass", "intent_scout",
            "intent_retreat", "intent_unknown", "intent_confidence", "intent_delta_nearest",
            "intent_visible_flag",
            "map_passable_fraction", "map_resource_nodes", "map_chokepoints", "map_near_chokepoint",
            "map_nearest_resource_distance", "map_base_near_water",
            "time_phase_ratio", "time_early", "time_mid", "time_late",
            "threat_bearing_cos", "threat_bearing_sin", "threat_concentration",
            "own_bearing_cos", "own_bearing_sin",
            "belief_uncertainty", "enemy_superweapon_threat", "zone_hazard_at_base", "stalemate_pressure"
    };

    /** Target under evaluation for the ONNX focus decision. */
    public static final class TargetInfo {
        public final String typeId;
        public final float x;
        public final float y;
        public final double hp;
        public final double maxHp;
        public final boolean building;
        public final boolean known;

        public TargetInfo(String typeId, float x, float y, double hp, double maxHp, boolean building, boolean known) {
            this.typeId = typeId == null ? "" : typeId;
            this.x = x;
            this.y = y;
            this.hp = hp;
            this.maxHp = maxHp;
            this.building = building;
            this.known = known;
        }

        public static TargetInfo unknown() {
            return new TargetInfo("", 0f, 0f, 0, 0, false, false);
        }

        public static TargetInfo of(UnitRuntimeState u) {
            if (u == null || u.getPosition() == null) return unknown();
            return new TargetInfo(u.getTypeId(), u.getPosition().getX(), u.getPosition().getY(),
                    u.getHealth(), u.getMaxHealth(), u.isBuilding(), true);
        }

        public double hpRatio() {
            if (!known) return 0.0;
            if (maxHp > 0) return Math.max(0.0, Math.min(1.0, hp / maxHp));
            return hp > 0 ? 1.0 : 0.0;
        }
    }

    private static final int MAX_MATCH_TICKS = 36000; // 10 min at 60 ticks/s

    // Reference scales: each value is the mid-point (0.5) of its soft normalization curve.
    // logSoftCap grows monotonically without ever hard-clamping at the reference, so a modded
    // late-game state (millions of credits, huge armies) remains distinguishable from the
    // old fixed caps while staying bounded in 0..1.
    private static final double REF_CREDITS = 20000.0;
    private static final double REF_INCOME = 1000.0;
    private static final double REF_AFFORDABLE = 32.0;
    private static final double REF_OWN_UNITS = 40.0;
    private static final double REF_OWN_POWER = 20000.0;
    private static final double REF_BUILDINGS = 16.0;
    private static final double REF_BUILDERS = 8.0;
    private static final double REF_HARVESTERS = 16.0;
    private static final double REF_CAPABILITY = 12.0;
    private static final double REF_FACTORIES = 8.0;
    private static final double REF_DISTANCE = 4000.0;
    private static final double REF_TARGET_DPS = 200.0;
    private static final double REF_ENEMIES = 20.0;
    private static final double REF_MOBILE_UNITS = 20.0;
    private static final double REF_ENEMY_POWER = 20000.0;
    private static final double REF_THREAT_NEAR_BASE = 10000.0;
    private static final double REF_ENEMY_SPECIAL = 10000.0;
    private static final double REF_MAP_COUNTS = 32.0;

    /**
     * Log-relative normalization into [0, 1): {@code log1p(x) / (log1p(x) + log1p(reference))}.
     * The reference maps to 0.5, and no finite value hard-clamps to 1. Non-finite or negative
     * values are sanitized to a bounded value so additive scales never become NaN/Inf.
     */
    public static double logSoftCap(double value, double reference) {
        if (Double.isNaN(value) || value <= 0.0) return 0.0;
        double ref = Double.isNaN(reference) || reference <= 0.0 ? 1.0 : reference;
        if (Double.isInfinite(value)) return 0.999999;
        double x = Math.log1p(value);
        double k = Math.log1p(ref);
        double out = x / (x + k);
        if (!Double.isFinite(out)) return 0.999999;
        return Math.max(0.0, Math.min(0.999999, out));
    }

    /**
     * Monotonic soft distance in (0, 1]: {@code reference / (reference + distance)}.
     * Distance 0 maps to 1, the reference distance maps to 0.5, and distant targets stay
     * distinguishable instead of collapsing to 0.
     */
    public static double softDistance(double distance, double reference) {
        if (Double.isNaN(distance) || distance < 0.0 || Double.isInfinite(distance)) return 0.0;
        double ref = Double.isNaN(reference) || reference <= 0.0 ? 1.0 : reference;
        double out = ref / (ref + distance);
        if (!Double.isFinite(out)) return 0.0;
        return Math.max(0.0, Math.min(1.0, out));
    }

    public float[] encode(ObservationSnapshot snap, ModProfile profile, OpponentIntent intent, TargetInfo target) {
        return encode(snap, profile, null, intent, target);
    }

    public float[] encode(ObservationSnapshot snap, ModProfile profile, ThreatSummary threat,
                           OpponentIntent intent, TargetInfo target) {
        return encode(snap, profile, threat, intent, target, null, null, 0.0);
    }

    public float[] encode(ObservationSnapshot snap, ModProfile profile, ThreatSummary threat,
                           OpponentIntent intent, TargetInfo target, BeliefState belief,
                           OutcomeMemory outcome, double stalematePressure) {
        float[] f = new float[FEATURE_COUNT];
        if (snap == null) return f;
        TargetInfo t = target == null ? TargetInfo.unknown() : target;
        OpponentIntent in = intent;
        ModProfile prof = profile == null ? ModProfile.empty() : profile;

        // 1-8 economy (raw snapshot + catalog affordability)
        set(f, S_CREDITS, logSoftCap(snap.primaryBalance(), REF_CREDITS));
        set(f, S_INCOME, logSoftCap(snap.incomePerMin, REF_INCOME));
        int affordable = 0;
        for (UnitProfile p : prof.all()) {
            if (p.cost > 0 && p.cost <= snap.primaryBalance()) affordable++;
        }
        set(f, S_AFFORDABLE, logSoftCap(affordable, REF_AFFORDABLE));
        set(f, S_OWN_UNITS, logSoftCap(snap.own.size(), REF_OWN_UNITS));
        set(f, S_OWN_POWER, logSoftCap(ownPower(snap, prof), REF_OWN_POWER));
        int buildings = 0, builders = 0, harvesters = 0, factories = 0;
        for (UnitRuntimeState u : snap.own) {
            if (u == null) continue;
            UnitProfile p = prof.get(u.getTypeId());
            if (u.isBuilding()) buildings++;
            if (u.isBuilder() && !u.isBuilding()) builders++;
            if (u.isFactory()) factories++;
            if (p != null && p.capability("harvester_income") >= 0.5) harvesters++;
        }
        set(f, S_OWN_BUILDINGS, logSoftCap(buildings, REF_BUILDINGS));
        set(f, S_OWN_BUILDERS, logSoftCap(builders, REF_BUILDERS));
        set(f, S_OWN_HARVESTERS, logSoftCap(harvesters, REF_HARVESTERS));

        // 9-20 own force capability counts
        double[] capCounts = new double[CapabilityVector.NAMES.length];
        double sx = 0, sy = 0;
        int mobileUnits = 0;
        int nearBase = 0;
        for (UnitRuntimeState u : snap.own) {
            if (u == null || u.isBuilding()) continue;
            UnitProfile p = prof.get(u.getTypeId());
            if (p == null) continue;
            for (int i = 0; i < CapabilityVector.NAMES.length; i++) {
                if (p.capabilities.get(i) >= 0.5) capCounts[i]++;
            }
            if (u.getPosition() != null) {
                sx += u.getPosition().getX();
                sy += u.getPosition().getY();
                mobileUnits++;
                if (Math.hypot(u.getPosition().getX() - snap.baseX,
                        u.getPosition().getY() - snap.baseY) <= 600.0) nearBase++;
            }
        }
        set(f, S_COMBAT_GROUND, logSoftCap(capCounts[CapabilityVector.COMBAT_GROUND], REF_CAPABILITY));
        set(f, S_COMBAT_AIR, logSoftCap(capCounts[CapabilityVector.COMBAT_AIR], REF_CAPABILITY));
        set(f, S_ANTI_AIR, logSoftCap(capCounts[CapabilityVector.ANTI_AIR], REF_CAPABILITY));
        set(f, S_ARTILLERY, logSoftCap(capCounts[CapabilityVector.ARTILLERY], REF_CAPABILITY));
        set(f, S_MOBILITY, logSoftCap(capCounts[CapabilityVector.MOBILITY], REF_CAPABILITY));
        set(f, S_HARVESTER_CAP, logSoftCap(capCounts[CapabilityVector.HARVESTER_INCOME], REF_CAPABILITY));
        set(f, S_BUILDER_POWER, logSoftCap(capCounts[CapabilityVector.BUILDER_POWER], REF_CAPABILITY));
        set(f, S_TRANSPORT_CAP, logSoftCap(capCounts[CapabilityVector.TRANSPORT_CAP], REF_CAPABILITY));
        set(f, S_SCOUT, logSoftCap(capCounts[CapabilityVector.VISION_SCOUT], REF_CAPABILITY));
        set(f, S_ARMY_NEAR_BASE, mobileUnits > 0 ? nearBase / (double) mobileUnits : 0.0);
        set(f, S_ARMY_RATIO, logSoftCap(mobileUnits, REF_MOBILE_UNITS));
        set(f, S_FACTORIES, logSoftCap(factories, REF_FACTORIES));

        // 21-26 target (1-based); all six stay 0.0 when the target is unknown
        double targetDist = t.known ? Math.hypot(t.x - snap.baseX, t.y - snap.baseY) : 0.0;
        UnitProfile targetProfile = t.known ? prof.get(t.typeId) : null;
        set(f, S_TARGET_HP, t.hpRatio());
        set(f, S_TARGET_DIST, t.known ? softDistance(targetDist, REF_DISTANCE) : 0.0);
        set(f, S_TARGET_BUILDING, t.building ? 1.0 : 0.0);
        set(f, S_TARGET_THREAT, targetProfile != null
                ? logSoftCap(targetProfile.totalDps(), REF_TARGET_DPS) : 0.0);
        set(f, S_TARGET_VALUE, t.known ? prof.attackPriority(t.typeId) : 0.0);
        set(f, S_TARGET_KNOWN, t.known ? 1.0 : 0.0);

        // 27-35 enemy aggregates
        double enemyPower = 0, airPower = 0, armoredPower = 0, nearBasePower = 0;
        double nearest = Double.MAX_VALUE;
        int enemyCount = 0;
        for (UnitRuntimeState u : snap.visibleEnemies) {
            if (u == null || u.getPosition() == null) continue;
            UnitProfile p = prof.get(u.getTypeId());
            double up = ownUnitPower(u, p);
            enemyPower += up;
            if (u.getAirborne() || (p != null && "AIR".equals(p.movementType))) airPower += up;
            if (p != null && (p.armor >= 5.0 || p.maxHp >= 1500.0)) armoredPower += up;
            double d = Math.hypot(u.getPosition().getX() - snap.baseX, u.getPosition().getY() - snap.baseY);
            if (d <= OpponentModel.BASE_ALERT_RADIUS) nearBasePower += up;
            if (d < nearest) nearest = d;
            enemyCount++;
        }
        if (threat != null) {
            enemyPower = threat.visibleCombatPower;
            airPower = threat.airPower;
            armoredPower = threat.armoredPower;
            nearBasePower = threat.nearBasePower;
            nearest = threat.nearestDistanceToBase;
            enemyCount = threat.visibleCount;
        }
        set(f, S_ENEMIES, logSoftCap(enemyCount, REF_ENEMIES));
        set(f, S_ENEMY_POWER, logSoftCap(enemyPower, REF_ENEMY_POWER));
        set(f, S_THREAT_NEAR_BASE, logSoftCap(nearBasePower, REF_THREAT_NEAR_BASE));
        set(f, S_NEAREST_ENEMY, Double.isFinite(nearest) ? softDistance(nearest, REF_DISTANCE) : 0.0);
        set(f, S_ENEMY_AIR, logSoftCap(airPower, REF_ENEMY_SPECIAL));
        set(f, S_ENEMY_ARMORED, logSoftCap(armoredPower, REF_ENEMY_SPECIAL));
        set(f, S_ENEMY_ADVANCING, in == null ? 0.0 : in.advancingFraction);
        set(f, S_ENEMY_RETREATING, in == null ? 0.0 : in.retreatingFraction);
        set(f, S_ENEMY_VISIBLE, in == null ? 0.0 : (in.visible ? 1.0 : 0.0));

        // 36-45 opponent intent one-hot + confidence
        set(f, S_INTENT_ATTACK, in != null && OpponentIntent.ATTACK_BASE.equals(in.label) ? 1.0 : 0.0);
        set(f, S_INTENT_DEFEND, in != null && OpponentIntent.DEFEND_BASE.equals(in.label) ? 1.0 : 0.0);
        set(f, S_INTENT_EXPAND, in != null && OpponentIntent.EXPAND.equals(in.label) ? 1.0 : 0.0);
        set(f, S_INTENT_HARASS, in != null && OpponentIntent.HARASS.equals(in.label) ? 1.0 : 0.0);
        set(f, S_INTENT_SCOUT, in != null && OpponentIntent.SCOUT.equals(in.label) ? 1.0 : 0.0);
        set(f, S_INTENT_RETREAT, in != null && OpponentIntent.RETREAT.equals(in.label) ? 1.0 : 0.0);
        set(f, S_INTENT_UNKNOWN, in == null || OpponentIntent.UNKNOWN.equals(in.label) ? 1.0 : 0.0);
        set(f, S_INTENT_CONF, in == null ? 0.0 : in.confidence);
        set(f, S_INTENT_D_NEAREST, in == null ? 0.0 : in.deltaDistanceToBase / 500.0);
        set(f, S_INTENT_VISIBLE, in == null ? 0.0 : (in.visible ? 1.0 : 0.0));

        // 46-51 map
        TacticalMapState map = snap.tacticalMap;
        if (map != null && map.isAvailable()) {
            set(f, S_MAP_PASSABLE, map.passableFraction);
            set(f, S_MAP_RESOURCES, logSoftCap(map.resourceCount(), REF_MAP_COUNTS));
            set(f, S_MAP_CHOKES, logSoftCap(map.chokeCount(), REF_MAP_COUNTS));
            TacticalMapState.ChokePoint near = map.closestChoke(snap.baseX, snap.baseY);
            set(f, S_MAP_NEAR_CHOKE, near != null && Math.hypot(near.worldX - snap.baseX,
                    near.worldY - snap.baseY) <= 1500.0 ? 1.0 : 0.0);
            float[] res = map.closestResource(snap.baseX, snap.baseY);
            double resD = res == null ? Double.MAX_VALUE
                    : Math.hypot(res[0] - snap.baseX, res[1] - snap.baseY);
            set(f, S_MAP_NEAREST_RESOURCE, res == null ? 0.0 : softDistance(resD, REF_DISTANCE));
            set(f, S_MAP_BASE_NEAR_WATER, map.terrain.codeAtWorld(snap.baseX, snap.baseY) == TerrainGrid.WATER
                    ? 1.0 : 0.0);
        } else {
            set(f, S_MAP_PASSABLE, 1.0);
        }

        // 52-55 time
        double phase = Math.max(0.0, Math.min(1.0, snap.tick / (double) MAX_MATCH_TICKS));
        set(f, S_TIME_PHASE, phase);
        set(f, S_TIME_EARLY, phase < 1.0 / 3.0 ? 1.0 : 0.0);
        set(f, S_TIME_MID, phase >= 1.0 / 3.0 && phase < 2.0 / 3.0 ? 1.0 : 0.0);
        set(f, S_TIME_LATE, phase >= 2.0 / 3.0 ? 1.0 : 0.0);

        // 56-60 bearings and concentration
        double bx = 0, by = 0, bp = 0;
        if (threat != null && threat.hasVisible) {
            bx = threat.armyCentroidX - snap.baseX;
            by = threat.armyCentroidY - snap.baseY;
            bp = threat.visibleCombatPower;
            double len = Math.hypot(bx, by);
            if (len > 1e-3) {
                set(f, S_THREAT_BEARING_COS, bx / len);
                set(f, S_THREAT_BEARING_SIN, by / len);
            }
            set(f, S_THREAT_CONCENTRATION, bp > 0 ? Math.min(1.0, threat.mainClusterStrength / bp) : 0.0);
        }
        if (mobileUnits > 0) {
            double ox = sx / mobileUnits - snap.baseX;
            double oy = sy / mobileUnits - snap.baseY;
            double len = Math.hypot(ox, oy);
            if (len > 1e-3) {
                set(f, S_OWN_BEARING_COS, ox / len);
                set(f, S_OWN_BEARING_SIN, oy / len);
            }
        }

        // 61-64 belief / outcome memory / anti-stalemate (all clamped 0..1)
        set(f, S_BELIEF_UNCERTAINTY, belief == null ? 0.0 : belief.uncertainty());
        set(f, S_ENEMY_SUPERWEAPON_THREAT, outcome == null ? 0.0 : outcome.superweaponThreat());
        set(f, S_ZONE_HAZARD_AT_BASE, outcome == null ? 0.0 : outcome.penaltyAt(snap.baseX, snap.baseY));
        set(f, S_STALEMATE_PRESSURE, stalematePressure);
        return f;
    }

    private static double ownPower(ObservationSnapshot snap, ModProfile prof) {
        double sum = 0;
        for (UnitRuntimeState u : snap.own) {
            if (u == null || u.isBuilding()) continue;
            UnitProfile p = prof.get(u.getTypeId());
            sum += ownUnitPower(u, p);
        }
        if (sum <= 0 && snap.counters != null) return snap.ownCombatPower();
        return sum;
    }

    private static double ownUnitPower(UnitRuntimeState u, UnitProfile p) {
        if (p != null && p.cost > 0) return p.cost;
        return 300.0;
    }

    /** Returns the feature vector with every non-finite value sanitized (never NaN). */
    public static float[] sanitize(float[] f) {
        if (f == null) return new float[FEATURE_COUNT];
        float[] out = new float[FEATURE_COUNT];
        for (int i = 0; i < FEATURE_COUNT; i++) {
            float v = i < f.length ? f[i] : 0f;
            if (Float.isNaN(v) || Float.isInfinite(v)) v = 0f;
            out[i] = Math.max(0f, Math.min(1f, v));
        }
        return out;
    }

    private static void set(float[] f, int index, double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) value = 0.0;
        value = Math.max(0.0, Math.min(1.0, value));
        f[index] = (float) value;
    }

    public static String nameAt(int index) {
        if (index < 0 || index >= NAMES.length) return "unknown_" + index;
        return NAMES[index];
    }

    public static boolean hasNaN(float[] f) {
        if (f == null) return true;
        for (float v : f) {
            if (Float.isNaN(v) || Float.isInfinite(v)) return true;
        }
        return false;
    }

    public static String describe(float[] f) {
        if (f == null) return "features=null";
        StringBuilder sb = new StringBuilder();
        sb.append("len=").append(f.length).append(" [");
        for (int i = 0; i < f.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(NAMES[i]).append("=").append(String.format(java.util.Locale.ROOT, "%.3f", f[i]));
        }
        return sb.append("]").toString();
    }

    public static String names() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < NAMES.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(i).append(":").append(NAMES[i]);
        }
        return sb.toString();
    }
}
