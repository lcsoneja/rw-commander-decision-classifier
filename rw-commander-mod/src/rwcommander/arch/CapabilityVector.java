package rwcommander.arch;

/** Continuous multi-label unit capabilities (0..1). Units are never forced into one rigid role. */
public final class CapabilityVector {
    public static final String[] NAMES = {
            "combat_ground", "combat_air", "anti_air", "artillery", "mobility",
            "tankiness", "harvester_income", "builder_power", "transport_cap", "vision_scout",
            "superweapon_anti_nuke"
    };
    public static final int COMBAT_GROUND = 0;
    public static final int COMBAT_AIR = 1;
    public static final int ANTI_AIR = 2;
    public static final int ARTILLERY = 3;
    public static final int MOBILITY = 4;
    public static final int TANKINESS = 5;
    public static final int HARVESTER_INCOME = 6;
    public static final int BUILDER_POWER = 7;
    public static final int TRANSPORT_CAP = 8;
    public static final int VISION_SCOUT = 9;
    /** Combined score for superweapon (burst AoE / silo) or anti-nuke / interceptor capability. */
    public static final int SUPERWEAPON_ANTI_NUKE = 10;

    private final double[] values = new double[NAMES.length];

    public void set(int index, double value) {
        values[index] = clamp01(value);
    }

    public double get(int index) {
        return (index < 0 || index >= values.length) ? 0.0 : values[index];
    }

    public double get(String name) {
        for (int i = 0; i < NAMES.length; i++) {
            if (NAMES[i].equals(name)) return values[i];
        }
        return 0.0;
    }

    public double[] values() {
        return values.clone();
    }

    public String summary() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < NAMES.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(NAMES[i]).append("=").append(String.format(java.util.Locale.ROOT, "%.2f", values[i]));
        }
        return sb.toString();
    }

    public static double clamp01(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0.0;
        if (v < 0.0) return 0.0;
        if (v > 1.0) return 1.0;
        return v;
    }
}
