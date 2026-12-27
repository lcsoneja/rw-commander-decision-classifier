package rwcommander;

import io.github.rwx.mod.api.UnitRuntimeState;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Unit mechanics lookup. Runtime observations from live {@link UnitRuntimeState} are authoritative.
 *
 * <p>An optional legacy TSV (mechanics-stats.tsv) may be loaded when explicitly enabled; it is an
 * empty table by default so a mod that reuses a classic id can never inherit stale stats. When
 * present, it is used only for types never observed at runtime. No unit, faction, resource or mod
 * name is ever hardcoded.
 */
public final class UnitStatTable {
    public static final double UNKNOWN_PRICE = 300.0;
    public static final double UNKNOWN_HP = 500.0;
    public static final double UNKNOWN_ARMOR = 0.0;
    public static final double UNKNOWN_RADIUS = 12.0;
    public static final double UNKNOWN_RANGE = 150.0;
    public static final double UNKNOWN_RELOAD_MS = 1000.0;
    public static final double UNKNOWN_DAMAGE = 20.0;

    /** Result of one learn attempt; logLine is non-empty only on the first sighting. */
    public static final class Learning {
        public final UnitStat stat;
        public final boolean newlyLearned;
        public final String logLine;

        Learning(UnitStat stat, boolean newlyLearned, String logLine) {
            this.stat = stat;
            this.newlyLearned = newlyLearned;
            this.logLine = logLine == null ? "" : logLine;
        }
    }

    private final Map<String, UnitStat> legacyStats;
    private final Map<String, UnitStat> learned = new LinkedHashMap<>();

    private UnitStatTable(Map<String, UnitStat> legacyStats) {
        this.legacyStats = legacyStats == null ? new LinkedHashMap<>() : legacyStats;
    }

    public static UnitStatTable empty() {
        return new UnitStatTable(new LinkedHashMap<>());
    }

    public static UnitStatTable load(InputStream in) throws IOException {
        Map<String, UnitStat> stats = new LinkedHashMap<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String header = reader.readLine();
            if (header == null) throw new IOException("empty mechanics-stats.tsv");
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] c = line.split("\t", -1);
                if (c.length < 16) continue;
                try {
                    UnitStat s = new UnitStat(
                            c[0].trim(),
                            parse(c[1]), parse(c[2]), parse(c[3]), parse(c[4]),
                            c[5].trim().toUpperCase(Locale.ROOT),
                            parseBool(c[6]), parseBool(c[7]), parseBool(c[8]), parseBool(c[9]),
                            parse(c[10]), parse(c[11]), parse(c[12]),
                            parseBool(c[13]),
                            c[14].trim(), c[15].trim(),
                            opt(c, 16), opt(c, 17), opt(c, 18), opt(c, 19),
                            opt(c, 20), opt(c, 21), (int) opt(c, 22), (int) opt(c, 23));
                    stats.put(s.id, s);
                } catch (Throwable ignored) {
                }
            }
        }
        return new UnitStatTable(stats);
    }

    /** Number of optional legacy rows loaded (0 in the default runtime-first mode). */
    public int size() {
        return legacyStats.size();
    }

    /** Optional legacy table view only (never includes runtime observations). */
    public Map<String, UnitStat> all() {
        return Collections.unmodifiableMap(legacyStats);
    }

    /** All known stats: runtime observations win, optional legacy rows fill unseen types. */
    public Map<String, UnitStat> allKnown() {
        Map<String, UnitStat> out = new LinkedHashMap<>(legacyStats);
        for (Map.Entry<String, UnitStat> e : learned.entrySet()) out.put(e.getKey(), e.getValue());
        return out;
    }

    /** Optional legacy lookup only (exact id, then case-insensitive). No alias guessing. */
    public UnitStat get(String typeId) {
        if (typeId == null) return null;
        UnitStat s = legacyStats.get(typeId);
        if (s != null) return s;
        for (Map.Entry<String, UnitStat> e : legacyStats.entrySet()) {
            if (e.getKey().equalsIgnoreCase(typeId)) return e.getValue();
        }
        return null;
    }

    /** Runtime-observed stat first, then optional legacy fallback. Never returns the unknown fallback. */
    public UnitStat resolve(String typeId) {
        if (typeId == null) return null;
        UnitStat s = learned.get(typeId);
        if (s != null) return s;
        for (Map.Entry<String, UnitStat> e : learned.entrySet()) {
            if (e.getKey().equalsIgnoreCase(typeId)) return e.getValue();
        }
        return get(typeId);
    }

    /**
     * Learns (or refreshes) a type from live UnitRuntimeState. Runtime values are authoritative even
     * when a legacy TSV row shares the same id. Returns null when there is nothing to learn.
     */
    public Learning learn(UnitRuntimeState unit) {
        if (unit == null) return null;
        String typeId = unit.getTypeId();
        if (typeId == null || typeId.trim().isEmpty()) return null;
        UnitStat s = fromRuntime(unit, typeId);
        UnitStat existing = learned.get(typeId);
        if (existing != null) {
            boolean changed = existing.price != s.price || existing.hp != s.hp
                    || existing.shield != s.shield || existing.armor != s.armor
                    || existing.radius != s.radius
                    || !existing.movement.equals(s.movement)
                    || existing.canAttack != s.canAttack
                    || existing.canHitGround != s.canHitGround
                    || existing.canHitAir != s.canHitAir
                    || existing.canHitSea != s.canHitSea
                    || existing.isBuilding != s.isBuilding
                    || existing.mobile != s.mobile;
            if (changed) learned.put(typeId, s);
            return new Learning(changed ? s : existing, false, "");
        }
        learned.put(typeId, s);
        String line = "[RWCommander] learned runtime stat typeId=" + typeId
                + " price=" + fmt(s.price) + " hp=" + fmt(s.hp)
                + " shield=" + fmt(s.shield) + " armor=" + fmt(s.armor)
                + " movement=" + s.movement + " attack=" + s.canAttack
                + " building=" + s.isBuilding + " mobile=" + s.mobile
                + " airborne=" + s.isAir() + " source=runtime-properties";
        return new Learning(s, true, line);
    }

    /** Number of runtime-observed types (diagnostics/tests). */
    public int learnedCount() {
        return learned.size();
    }

    /** Runtime-observed cache view (diagnostics/tests). */
    public Map<String, UnitStat> learned() {
        return Collections.unmodifiableMap(learned);
    }

    private static UnitStat fromRuntime(UnitRuntimeState u, String typeId) {
        Map<String, Object> props = u.getProperties();
        if (props == null) props = Collections.emptyMap();
        boolean airborne = u.getAirborne() || propBool(props, "unit.airborne", false);
        String movement = propString(props, "unit.movement");
        movement = movement == null ? "" : movement.trim().toUpperCase(Locale.ROOT);
        if (movement.isEmpty()) {
            movement = airborne ? "AIR" : (u.isBuilding() ? "NONE" : "LAND");
        }
        if ("AIR".equals(movement)) airborne = true;
        boolean building = u.isBuilding() || propBool(props, "unit.building", false);
        // Live instance flags are authoritative; generic type properties are only fallback hints.
        Boolean liveAttack = u.getCanAttack();
        Boolean liveMove = u.getCanMove();
        boolean attack = liveAttack != null ? liveAttack : propBool(props, "unit.attack", false);
        boolean mobile = liveMove != null ? liveMove : propBool(props, "unit.mobile", !building);
        if ("NONE".equals(movement) && building) mobile = false;
        Map<String, Double> priceMap = Economy.priceProperties(props, "price");
        double price = Economy.comparableCost(priceMap);
        double hp = nonNegative(u.getMaxHealth(), UNKNOWN_HP);
        double shield = Math.max(nonNegative(u.getMaxShield(), 0.0), nonNegative(u.getShield(), 0.0));
        double armor = nonNegative(u.getArmor(), UNKNOWN_ARMOR);
        double radius = nonNegative(u.getRadius(), UNKNOWN_RADIUS);
        boolean canAttack = attack;
        // Unknown combat domains must not silently exclude AIR/WATER/NONE targets.
        boolean canHitGround = canAttack;
        boolean canHitAir = canAttack;
        boolean canHitSea = canAttack;
        double damage = canAttack ? UNKNOWN_DAMAGE : 0.0;
        return new UnitStat(typeId, price, hp, armor, radius, movement,
                canAttack, canHitGround, canHitAir, canHitSea,
                UNKNOWN_RANGE, UNKNOWN_RELOAD_MS, damage, building, "", "runtime-learned",
                0, 0, 0, 0, 0, 0, 0, 0, shield, mobile);
    }

    private static String propString(Map<String, Object> props, String key) {
        Object v = props.get(key);
        if (v == null) return null;
        String s = String.valueOf(v).trim();
        return s.isEmpty() ? null : s;
    }

    private static boolean propBool(Map<String, Object> props, String key, boolean fallback) {
        Object v = props.get(key);
        if (v == null) return fallback;
        if (v instanceof Boolean) return (Boolean) v;
        if (v instanceof Number) return ((Number) v).doubleValue() != 0.0;
        String s = String.valueOf(v).trim().toLowerCase(Locale.ROOT);
        if ("true".equals(s) || "1".equals(s) || "yes".equals(s)) return true;
        if ("false".equals(s) || "0".equals(s) || "no".equals(s)) return false;
        return fallback;
    }

    private static double nonNegative(double v, double fallback) {
        if (Double.isNaN(v) || Double.isInfinite(v) || v < 0.0) return fallback;
        return v;
    }

    /** Fail-soft fallback for unknown type ids: learned runtime stats first, then defaults. */
    public UnitStat getOrUnknown(String typeId, boolean air, boolean building) {
        UnitStat s = resolve(typeId);
        if (s != null) return s;
        return new UnitStat(typeId == null ? "unknown" : typeId, UNKNOWN_PRICE, UNKNOWN_HP, UNKNOWN_ARMOR,
                UNKNOWN_RADIUS, air ? "AIR" : (building ? "NONE" : "LAND"), !building, true, true, true,
                UNKNOWN_RANGE, UNKNOWN_RELOAD_MS, UNKNOWN_DAMAGE, building, "", "unknown",
                0, 0, 0, 0, 0, 0, 0, 0, 0.0, !building);
    }

    private static String fmt(double v) {
        if (Math.abs(v - Math.rint(v)) < 1e-6) return Long.toString(Math.round(v));
        return String.format(Locale.ROOT, "%.1f", v);
    }

    private static double parse(String s) {
        try { return Double.parseDouble(s.trim()); } catch (Throwable t) { return 0.0; }
    }

    private static double opt(String[] c, int idx) {
        if (c.length <= idx) return 0.0;
        return parse(c[idx]);
    }

    private static boolean parseBool(String s) {
        return "1".equals(s.trim()) || "true".equalsIgnoreCase(s.trim());
    }
}
