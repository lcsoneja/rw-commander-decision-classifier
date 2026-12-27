package rwcommander;

import io.github.rwx.mod.api.AiTeamObservation;
import io.github.rwx.mod.api.UnitAvailableAction;
import io.github.rwx.mod.api.UnitRuntimeState;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Generic, name-agnostic economy helpers.
 *
 * <p>Currencies are discovered from runtime data only: balances from {@link AiTeamObservation#getResources()},
 * action costs from the engine's exposed cost properties ({@code cost.*}) and production rates from live
 * generation properties ({@code generation.*}). Nothing here knows any mod, faction, resource or unit name.
 */
public final class Economy {
    public static final String CREDITS = "credits";
    public static final String ENERGY = "energy";

    private Economy() {
    }

    public static double finite(double v) {
        return Double.isNaN(v) || Double.isInfinite(v) ? 0.0 : v;
    }

    public static double asDouble(Object value) {
        if (value instanceof Number) return finite(((Number) value).doubleValue());
        if (value instanceof Boolean) return ((Boolean) value) ? 1.0 : 0.0;
        if (value instanceof String) {
            try {
                return finite(Double.parseDouble(((String) value).trim()));
            } catch (Throwable ignored) {
                return 0.0;
            }
        }
        return 0.0;
    }

    public static double asDouble(Map<String, Object> properties, String key) {
        if (properties == null || key == null) return 0.0;
        return asDouble(properties.get(key));
    }

    public static boolean hasProperty(Map<String, Object> properties, String key) {
        return properties != null && key != null && properties.get(key) != null;
    }

    /** All currency balances the engine exposes at runtime (credits, energy and every custom resource). */
    public static Map<String, Double> balances(AiTeamObservation observation, double fallbackCredits, double fallbackEnergy) {
        Map<String, Double> out = new LinkedHashMap<>();
        if (observation != null && observation.getResources() != null) {
            for (Map.Entry<String, Double> e : observation.getResources().entrySet()) {
                if (e == null || e.getKey() == null || e.getKey().trim().isEmpty()) continue;
                double v = e.getValue() == null ? 0.0 : finite(e.getValue());
                out.put(e.getKey(), v);
            }
        }
        // Only synthesize the two historical scalar fallbacks when the engine exposed no resource map at all.
        // A mod with only custom currencies must never see phantom credits/energy.
        if (out.isEmpty()) {
            if (fallbackCredits != 0.0) out.put(CREDITS, finite(fallbackCredits));
            if (fallbackEnergy != 0.0) out.put(ENERGY, finite(fallbackEnergy));
        }
        return out;
    }

    /**
     * Extracts per-currency values from generic property keys such as {@code price.credits},
     * {@code price.energy}, {@code price.resource.<name>}, {@code cost.*}, {@code target.price.*}.
     * HP/shield/ammo and unknown metadata are ignored. Returns an empty map when absent.
     */
    public static Map<String, Double> priceProperties(Map<String, Object> properties, String prefix) {
        Map<String, Double> out = new LinkedHashMap<>();
        if (properties == null || prefix == null || prefix.isEmpty()) return out;
        String p = prefix.endsWith(".") ? prefix : prefix + ".";
        for (Map.Entry<String, Object> e : properties.entrySet()) {
            String key = e.getKey();
            if (key == null || !key.startsWith(p)) continue;
            String suffix = key.substring(p.length());
            if (suffix.startsWith("resource.")) suffix = suffix.substring("resource.".length());
            if (suffix.isEmpty() || "hp".equals(suffix) || "shield".equals(suffix) || "ammo".equals(suffix)) continue;
            if (!"credits".equals(suffix) && !"energy".equals(suffix)
                    && !key.substring(p.length()).startsWith("resource.")) continue;
            double v = asDouble(e.getValue());
            if (v > 0.0 && !Double.isNaN(v) && !Double.isInfinite(v)) {
                Double prev = out.get(suffix);
                out.put(suffix, (prev == null ? 0.0 : prev) + v);
            }
        }
        return out;
    }

    /** A scalar cost is comparable only when the action uses exactly one currency. */
    public static double comparableCost(Map<String, Double> cost) {
        if (cost == null) return 0.0;
        int n = 0;
        double sole = 0.0;
        for (Map.Entry<String, Double> e : cost.entrySet()) {
            double v = e.getValue() == null ? 0.0 : finite(e.getValue());
            if (v <= 0.0) continue;
            n++;
            sole = v;
        }
        return n == 1 ? sole : 0.0;
    }

    /**
     * Balance-aware cost proxy: each currency need is expressed as a fraction of the current balance
     * (missing currency counts as one full unit). Never weights one currency against another.
     */
    public static double normalizedCost(Map<String, Double> cost, Map<String, Double> balances) {
        if (cost == null || cost.isEmpty()) return 0.0;
        double total = 0.0;
        for (Map.Entry<String, Double> e : cost.entrySet()) {
            double need = e.getValue() == null ? 0.0 : finite(e.getValue());
            if (need <= 0.0) continue;
            double have = balance(balances, e.getKey());
            total += have > 1e-9 ? need / have : 1.0;
        }
        return finite(total);
    }

    public static double balance(Map<String, Double> balances, String currency) {
        if (balances == null || currency == null) return 0.0;
        Double v = balances.get(currency);
        return v == null ? 0.0 : finite(v);
    }

    /** Cost of an action, per currency, from its runtime cost properties with a stat price fallback. */
    public static Map<String, Double> cost(UnitAvailableAction action, UnitStat stat) {
        Map<String, Double> out = new LinkedHashMap<>();
        if (action != null && action.getProperties() != null) {
            mergeCost(out, priceProperties(action.getProperties(), "cost"));
            // handle cost.additional.* as the same cost buckets
            String p = "cost.additional.";
            for (Map.Entry<String, Object> e : action.getProperties().entrySet()) {
                String key = e.getKey();
                if (key == null || !key.startsWith(p)) continue;
                String suffix = key.substring(p.length());
                if (suffix.startsWith("resource.")) suffix = suffix.substring("resource.".length());
                if (suffix.isEmpty() || "hp".equals(suffix) || "shield".equals(suffix) || "ammo".equals(suffix)) continue;
                if (!"credits".equals(suffix) && !"energy".equals(suffix)
                        && !key.substring(p.length()).startsWith("resource.")) continue;
                double v = asDouble(e.getValue());
                if (v > 0.0 && !Double.isNaN(v) && !Double.isInfinite(v)) {
                    Double prev = out.get(suffix);
                    out.put(suffix, (prev == null ? 0.0 : prev) + v);
                }
            }
        }
        // If the engine exposes no per-currency cost metadata, return an empty map:
        // affordability stays permissive and the engine remains the final authority.
        return out;
    }

    private static void mergeCost(Map<String, Double> out, Map<String, Double> extra) {
        for (Map.Entry<String, Double> e : extra.entrySet()) {
            Double prev = out.get(e.getKey());
            out.put(e.getKey(), (prev == null ? 0.0 : prev) + e.getValue());
        }
    }

    /** Target price properties exposed by a build/produce action (target.price.*). */
    public static Map<String, Double> targetPrice(UnitAvailableAction action) {
        if (action == null) return new LinkedHashMap<>();
        return priceProperties(action.getProperties(), "target.price");
    }

    /** Per-currency production from a unit's live generation properties. */
    public static Map<String, Double> production(UnitRuntimeState unit) {
        Map<String, Double> out = new LinkedHashMap<>();
        if (unit == null || unit.getProperties() == null) return out;
        for (Map.Entry<String, Object> e : unit.getProperties().entrySet()) {
            String key = e.getKey();
            if (key == null || !key.startsWith("generation.")) continue;
            String suffix = key.substring("generation.".length());
            if (suffix.startsWith("resource.")) suffix = suffix.substring("resource.".length());
            if (suffix.isEmpty() || "hp".equals(suffix) || "shield".equals(suffix) || "ammo".equals(suffix)) continue;
            double v = asDouble(e.getValue());
            if (v > 0.0) {
                Double prev = out.get(suffix);
                out.put(suffix, (prev == null ? 0.0 : prev) + v);
            }
        }
        return out;
    }

    /** Per-currency production an action's target is described (by the engine) as providing. */
    public static Map<String, Double> targetProduction(UnitAvailableAction action) {
        Map<String, Double> out = new LinkedHashMap<>();
        if (action == null || action.getProperties() == null) return out;
        String prefix = "target.generation.";
        for (Map.Entry<String, Object> e : action.getProperties().entrySet()) {
            String key = e.getKey();
            if (key == null || !key.startsWith(prefix)) continue;
            String suffix = key.substring(prefix.length());
            if (suffix.startsWith("resource.")) suffix = suffix.substring("resource.".length());
            if (suffix.isEmpty() || "hp".equals(suffix) || "shield".equals(suffix) || "ammo".equals(suffix)) continue;
            double v = asDouble(e.getValue());
            if (v > 0.0) {
                Double prev = out.get(suffix);
                out.put(suffix, (prev == null ? 0.0 : prev) + v);
            }
        }
        return out;
    }

    public static double total(Map<String, Double> values) {
        double sum = 0.0;
        if (values != null) for (Double v : values.values()) sum += v == null ? 0.0 : finite(v);
        return sum;
    }

    public static boolean canAfford(Map<String, Double> cost, Map<String, Double> balances) {
        if (cost == null || cost.isEmpty()) return true;
        for (Map.Entry<String, Double> e : cost.entrySet()) {
            double need = e.getValue() == null ? 0.0 : finite(e.getValue());
            if (need <= 1e-9) continue;
            if (balance(balances, e.getKey()) + 1e-6 < need) return false;
        }
        return true;
    }

    public static String shortfall(Map<String, Double> cost, Map<String, Double> balances) {
        if (cost == null || cost.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Double> e : cost.entrySet()) {
            double need = e.getValue() == null ? 0.0 : finite(e.getValue());
            double have = balance(balances, e.getKey());
            if (need <= 1e-9 || have + 1e-6 >= need) continue;
            if (sb.length() > 0) sb.append("; ");
            sb.append(e.getKey()).append(" have ").append(fmt(have)).append(" need ").append(fmt(need));
        }
        return sb.toString();
    }

    public static double creditsCost(Map<String, Double> cost) {
        if (cost == null) return 0.0;
        Double v = cost.get(CREDITS);
        return v == null ? 0.0 : finite(v);
    }

    public static String formatMap(Map<String, Double> values) {
        if (values == null || values.isEmpty()) return "none";
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Double> e : values.entrySet()) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(e.getKey()).append("=").append(fmt(e.getValue() == null ? 0.0 : e.getValue()));
        }
        return sb.toString();
    }

    public static String fmt(double v) {
        if (Math.abs(v - Math.rint(v)) < 1e-6) return Long.toString(Math.round(v));
        return String.format(java.util.Locale.ROOT, "%.2f", v);
    }
}
