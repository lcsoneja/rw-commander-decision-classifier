package rwcommander.arch;

import io.github.rwx.mod.api.UnitRuntimeState;
import rwcommander.ObservationSnapshot;
import rwcommander.UnitStat;
import rwcommander.UnitStatTable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Layer 1: mod parser & startup profiler.
 * Runs once at startup and refreshes when a new unit type appears (tech unlock / mod change).
 * It never hardcodes unit names, ids or factions.
 */
public final class ModProfiler {
    public static final class RefreshResult {
        public final ModProfile profile;
        public final boolean changed;
        public final String note;

        RefreshResult(ModProfile profile, boolean changed, String note) {
            this.profile = profile;
            this.changed = changed;
            this.note = note;
        }
    }

    private final UnitStatTable table;
    private final Map<String, UnitProfile.RuntimeTraits> runtimeByType = new LinkedHashMap<>();
    private final Map<String, String> runtimeSignature = new LinkedHashMap<>();
    private final Set<String> seenTypes = new TreeSet<>();
    private Set<String> lastObservedTypes = new TreeSet<>();
    private Map<String, String> lastSignature = new LinkedHashMap<>();
    private ModProfile lastProfile;

    public ModProfiler(UnitStatTable table) {
        this.table = table == null ? UnitStatTable.empty() : table;
    }

    public void reset() {
        runtimeByType.clear();
        runtimeSignature.clear();
        seenTypes.clear();
        lastObservedTypes = new TreeSet<>();
        lastSignature = new LinkedHashMap<>();
        lastProfile = null;
    }

    public ModProfile buildInitial() {
        return buildProfile();
    }

    /**
     * Rebuilds only when the set of observed types changed relative to the last refresh,
     * or when called the first time. Observed types come from fog-legal own + visible units.
     */
    public RefreshResult refreshIfNeeded(ObservationSnapshot snap) {
        Set<String> observed = new TreeSet<>();
        if (snap != null) {
            for (UnitRuntimeState u : snap.own) addType(observed, u, true);
            for (UnitRuntimeState u : snap.visibleEnemies) addType(observed, u, false);
        }
        boolean changed = lastProfile == null || !observed.equals(lastObservedTypes)
                || !runtimeSignature.equals(lastSignature);
        if (!changed) {
            return new RefreshResult(lastProfile, false, "");
        }
        boolean traitsChanged = !runtimeSignature.equals(lastSignature);
        lastSignature = new LinkedHashMap<>(runtimeSignature);
        Set<String> added = new TreeSet<>(observed);
        added.removeAll(seenTypes);
        seenTypes.addAll(observed);
        lastObservedTypes = observed;
        ModProfile profile = buildProfile();
        lastProfile = profile;
        StringBuilder note = new StringBuilder();
        note.append("observedTypes=").append(observed.size())
                .append(" profileTypes=").append(profile.size());
        if (!added.isEmpty()) note.append(" newTypes=").append(added);
        if (traitsChanged && added.isEmpty()) note.append(" traitsChanged=true");
        return new RefreshResult(profile, true, note.toString());
    }

    public ModProfile getLastProfile() {
        return lastProfile;
    }

    private void addType(Set<String> observed, UnitRuntimeState u, boolean own) {
        if (u == null) return;
        String typeId = u.getTypeId();
        if (typeId == null || typeId.isEmpty()) return;
        observed.add(typeId);
        UnitProfile.RuntimeTraits rt = runtimeByType.computeIfAbsent(typeId, k -> new UnitProfile.RuntimeTraits());
        mergeRuntime(rt, u);
        seenTypes.add(typeId);
        runtimeSignature.put(typeId, rt.signature());
    }

    public static UnitProfile.RuntimeTraits runtimeTraits(UnitRuntimeState u) {
        UnitProfile.RuntimeTraits rt = new UnitProfile.RuntimeTraits();
        mergeRuntime(rt, u);
        return rt;
    }

    private static void mergeRuntime(UnitProfile.RuntimeTraits rt, UnitRuntimeState u) {
        if (u == null) return;
        rt.observed = true;
        rt.maxHealth = u.getMaxHealth();
        rt.armor = u.getArmor();
        rt.radius = u.getRadius();
        rt.airborne = u.getAirborne();
        rt.building = u.isBuilding();
        rt.builder |= u.isBuilder();
        rt.factory |= u.isFactory();
        if (u.getCanAttack() != null) {
            rt.canAttackKnown = true;
            rt.canAttack = u.getCanAttack();
        }
        Map<String, Object> props = u.getProperties();
        if (props != null) {
            rt.harvester |= boolProp(props, "isHarvester") || boolProp(props, "harvester");
            rt.placeOnlyOnResourcePool |= boolProp(props, "placeOnlyOnResourcePool")
                    || boolProp(props, "onlyPlaceOnResourcePool");
            double inc = numProp(props, "incomePerMin");
            if (inc > 0) rt.incomePerMin = Math.max(rt.incomePerMin, inc);
            double cap = numProp(props, "transportCapacity");
            if (cap > 0) rt.transportCap = Math.max(rt.transportCap, cap);
            // Generic runtime combat facts (engine properties, never unit names/ids).
            if (!rt.canAttackKnown && props.containsKey("unit.attack")) {
                rt.canAttackKnown = true;
                rt.canAttack = boolProp(props, "unit.attack");
            }
            rt.canHitGround |= boolProp(props, "unit.canHitGround") || boolProp(props, "canHitGround");
            rt.canHitAir |= boolProp(props, "unit.canHitAir") || boolProp(props, "canHitAir");
            rt.canHitSea |= boolProp(props, "unit.canHitSea") || boolProp(props, "canHitSea");
            double rng = firstPositive(numProp(props, "unit.range"), numProp(props, "range"));
            if (rng > 0) rt.range = rng;
            double reload = firstPositive(numProp(props, "unit.reloadMs"), numProp(props, "reloadMs"),
                    numProp(props, "reload"), numProp(props, "unit.reload"));
            if (reload > 0) rt.reloadMs = reload;
            double dmg = firstPositive(numProp(props, "unit.damage"), numProp(props, "damage"));
            if (dmg > 0) rt.damage = dmg;
            Object movement = props.get("unit.movement");
            if (movement != null) {
                String m = String.valueOf(movement).trim().toUpperCase(java.util.Locale.ROOT);
                if (!m.isEmpty()) rt.movement = m;
            }
            java.util.Map<String, Double> priceMap = rwcommander.Economy.priceProperties(props, "price");
            if (!priceMap.isEmpty()) {
                rt.priceKnown = true;
                rt.price = rwcommander.Economy.comparableCost(priceMap);
            }
        }
    }

    private static double firstPositive(double... values) {
        for (double v : values) {
            if (v > 0 && !Double.isNaN(v) && !Double.isInfinite(v)) return v;
        }
        return 0.0;
    }

    private static boolean boolProp(Map<String, Object> props, String key) {
        Object v = props.get(key);
        if (v instanceof Boolean) return (Boolean) v;
        return v != null && "true".equalsIgnoreCase(String.valueOf(v));
    }

    private static double numProp(Map<String, Object> props, String key) {
        Object v = props.get(key);
        if (v instanceof Number) return ((Number) v).doubleValue();
        if (v == null) return 0.0;
        try {
            return Double.parseDouble(String.valueOf(v));
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    private ModProfile buildProfile() {
        Map<String, UnitProfile> profiles = new LinkedHashMap<>();
        Map<String, UnitStat> stats = table.allKnown();
        List<String> ids = new ArrayList<>(stats.keySet());
        ids.sort(String::compareTo);
        for (String id : ids) {
            UnitStat s = stats.get(id);
            UnitProfile p = UnitProfile.fromStat(s, runtimeByType.get(id));
            if (p != null) profiles.put(id, p);
        }
        for (String typeId : seenTypes) {
            if (profiles.containsKey(typeId)) continue;
            profiles.put(typeId, UnitProfile.fromRuntimeOnly(typeId, runtimeByType.get(typeId)));
        }
        return new ModProfile(profiles.values());
    }
}
