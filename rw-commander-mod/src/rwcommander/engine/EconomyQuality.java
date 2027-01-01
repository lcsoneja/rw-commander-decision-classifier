package rwcommander.engine;

import io.github.rwx.mod.api.UnitAvailableAction;
import io.github.rwx.mod.api.UnitRuntimeState;
import rwcommander.Economy;
import rwcommander.ObservationSnapshot;
import rwcommander.UnitStat;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Economy quality and build/production reserve policy.
 *
 * <p>Everything here is computed from the fog-legal observation snapshot: current balances,
 * live production rates and the known cost of the cheapest legal build/produce action. No
 * enemy or hidden-map information is read.</p>
 *
 * <p>The reserve is expressed as a multiple of the reference (cheapest legal action) cost,
 * configured in {@link ScoringConfig}. Expansion/production options must leave the reserve
 * untouched. When the base is under attack the reserve is drawn down (defense exception) so
 * defensive production remains possible.</p>
 */
public final class EconomyQuality {
    public static final String LEVEL_CRITICAL = "critical";
    public static final String LEVEL_LOW = "low";
    public static final String LEVEL_HEALTHY = "healthy";

    public static final String CATEGORY_EXPANSION = "expansion";
    public static final String CATEGORY_PRODUCTION = "production";
    public static final String CATEGORY_DEFENSE = "defense";

    private EconomyQuality() {
    }

    /** One economy assessment at a decision tick. */
    public static final class Assessment {
        public final double quality;
        public final String level;
        public final double balance;
        public final String reserveCurrency;
        public final double referenceCost;
        public final double constructionReserve;
        public final double defenseReserve;
        public final double effectiveReserve;
        public final double spendable;
        public final double incomeRate;
        public final double burnRate;
        public final double minQuality;
        public final boolean baseUnderAttack;

        Assessment(double quality, String level, double balance, String reserveCurrency,
                    double referenceCost, double constructionReserve, double defenseReserve,
                    double effectiveReserve, double spendable, double incomeRate, double burnRate,
                    double minQuality, boolean baseUnderAttack) {
            this.quality = quality;
            this.level = level;
            this.balance = balance;
            this.reserveCurrency = reserveCurrency;
            this.referenceCost = referenceCost;
            this.constructionReserve = constructionReserve;
            this.defenseReserve = defenseReserve;
            this.effectiveReserve = effectiveReserve;
            this.spendable = spendable;
            this.incomeRate = incomeRate;
            this.burnRate = burnRate;
            this.minQuality = minQuality;
            this.baseUnderAttack = baseUnderAttack;
        }

        public boolean allowRequests() {
            return quality >= minQuality;
        }

        public double reserveFor(String category) {
            if (CATEGORY_DEFENSE.equals(category) || baseUnderAttack) return defenseReserve;
            return constructionReserve;
        }

        public Assessment withFlow(double income, double burn) {
            return new Assessment(quality, level, balance, reserveCurrency, referenceCost,
                    constructionReserve, defenseReserve, effectiveReserve, spendable,
                    income, burn, minQuality, baseUnderAttack);
        }

        public String deferReason(String category) {
            return "deferred by economy quality " + fmt(quality) + " < min " + fmt(minQuality)
                    + " (" + category + ", reserve=" + fmt(reserveFor(category)) + " "
                    + reserveCurrency + ", spendable=" + fmt(balance - reserveFor(category)) + ")";
        }

        public String summary() {
            return "quality=" + fmt(quality) + " level=" + level + " balance=" + fmt(balance)
                    + " reserve=" + fmt(effectiveReserve) + " spendable=" + fmt(spendable)
                    + " ref=" + fmt(referenceCost) + " income=" + fmt(incomeRate)
                    + " burn=" + fmt(burnRate) + " baseUnderAttack=" + baseUnderAttack;
        }

        public String toJson() {
            StringBuilder sb = new StringBuilder();
            sb.append("{");
            sb.append("\"quality\":").append(num(quality));
            sb.append(",\"level\":\"").append(level).append("\"");
            sb.append(",\"balance\":").append(num(balance));
            sb.append(",\"reserveCurrency\":\"").append(escape(reserveCurrency)).append("\"");
            sb.append(",\"referenceCost\":").append(num(referenceCost));
            sb.append(",\"constructionReserve\":").append(num(constructionReserve));
            sb.append(",\"defenseReserve\":").append(num(defenseReserve));
            sb.append(",\"effectiveReserve\":").append(num(effectiveReserve));
            sb.append(",\"spendable\":").append(num(spendable));
            sb.append(",\"incomeRate\":").append(num(incomeRate));
            sb.append(",\"burnRate\":").append(num(burnRate));
            sb.append(",\"minQuality\":").append(num(minQuality));
            sb.append(",\"baseUnderAttack\":").append(baseUnderAttack);
            sb.append("}");
            return sb.toString();
        }
    }

    /** Stateful helper that tracks observed income and cash burn across decision ticks. */
    public static final class Tracker {
        private long lastTick = -1L;
        private double lastBalance = Double.NaN;
        private double lastBurnRate = 0.0;
        private double lastIncomeRate = 0.0;

        public void reset() {
            lastTick = -1L;
            lastBalance = Double.NaN;
            lastBurnRate = 0.0;
            lastIncomeRate = 0.0;
        }

        public Assessment assess(ObservationSnapshot snap, boolean baseUnderAttack) {
            Assessment a = EconomyQuality.assess(snap, baseUnderAttack);
            if (snap != null) {
                double balance = a.balance;
                if (lastTick >= 0 && snap.tick > lastTick && !Double.isNaN(lastBalance)) {
                    double minutes = (snap.tick - lastTick) / 3600.0;
                    if (minutes > 0.0) {
                        double flowPerMin = (balance - lastBalance) / minutes;
                        lastIncomeRate = Math.max(0.0, flowPerMin);
                        lastBurnRate = Math.max(0.0, -flowPerMin);
                    }
                }
                lastTick = snap.tick;
                lastBalance = balance;
            }
            double income = a.incomeRate > 0.0 ? a.incomeRate : lastIncomeRate;
            return a.withFlow(income, lastBurnRate);
        }
    }

    /** Computes economy quality using the active configuration. */
    public static Assessment assess(ObservationSnapshot snap, boolean baseUnderAttack) {
        return assess(snap, baseUnderAttack, ScoringConfig.get());
    }

    /** Computes economy quality using an explicit configuration (tests and diagnostics). */
    public static Assessment assess(ObservationSnapshot snap, boolean baseUnderAttack, ScoringConfig cfg) {
        ScoringConfig c = cfg == null ? new ScoringConfig() : cfg;
        if (snap == null) {
            return new Assessment(0.0, LEVEL_CRITICAL, 0.0, Economy.CREDITS, c.economyReferenceCost,
                    0.0, 0.0, 0.0, 0.0, 0.0, 0.0, c.economyMinQuality, baseUnderAttack);
        }
        Map<String, Double> balances = snap.balances();
        String reserveCurrency = reserveCurrency(balances);
        double balance = balances.containsKey(reserveCurrency)
                ? Economy.finite(balances.get(reserveCurrency)) : snap.primaryBalance();
        if (balance < 0.0) balance = 0.0;

        double ref = referenceCost(snap, c);
        double construction = ref * (c.economyBaseReserveFactor + c.economyBuildReserveFactor);
        double defense = Math.max(0.0, construction - ref * c.economyDefendDrawFactor);
        double effectiveReserve = baseUnderAttack ? defense : construction;
        double denom = Math.max(1e-9, ref * c.economyHealthyFactor);
        double quality = clamp01((balance - effectiveReserve) / denom);
        double spendable = Math.max(0.0, balance - effectiveReserve);
        String level;
        if (quality <= 1e-9) level = LEVEL_CRITICAL;
        else if (quality < c.economyMinQuality) level = LEVEL_LOW;
        else level = LEVEL_HEALTHY;

        double income = Economy.total(snap.production);
        if (income <= 0.0) income = Math.max(0.0, Economy.finite(snap.incomePerMin));

        return new Assessment(quality, level, balance, reserveCurrency, ref, construction, defense,
                effectiveReserve, spendable, income, 0.0, c.economyMinQuality, baseUnderAttack);
    }

    /** Chooses the currency that carries the reserve: credits when exposed, else the largest pool. */
    public static String reserveCurrency(Map<String, Double> balances) {
        if (balances == null || balances.isEmpty()) return Economy.CREDITS;
        if (balances.containsKey(Economy.CREDITS)) return Economy.CREDITS;
        String best = null;
        double bestValue = -1.0;
        for (Map.Entry<String, Double> e : balances.entrySet()) {
            if (e.getKey() == null) continue;
            double v = e.getValue() == null ? 0.0 : Economy.finite(e.getValue());
            if (v > bestValue) {
                bestValue = v;
                best = e.getKey();
            }
        }
        return best == null ? Economy.CREDITS : best;
    }

    /**
     * Reference cost = cheapest positive cost among currently legal build/produce actions,
     * or the configured default reference cost when no legal action is exposed.
     */
    public static double referenceCost(ObservationSnapshot snap, ScoringConfig cfg) {
        ScoringConfig c = cfg == null ? new ScoringConfig() : cfg;
        double min = Double.MAX_VALUE;
        if (snap != null && snap.own != null) {
            for (UnitRuntimeState unit : snap.own) {
                if (unit == null || unit.getAvailableActions() == null) continue;
                for (UnitAvailableAction a : unit.getAvailableActions()) {
                    if (a == null || !a.getAvailable() || a.getQueued()) continue;
                    String typeId = a.getUnitTypeId();
                    UnitStat stat = snap.stats == null || typeId == null ? null : snap.stats.resolve(typeId);
                    Map<String, Double> cost = Economy.cost(a, stat);
                    double credits = cost.containsKey(Economy.CREDITS)
                            ? Economy.finite(cost.get(Economy.CREDITS)) : Economy.total(cost);
                    if (credits > 0.0) min = Math.min(min, credits);
                }
            }
        }
        return min == Double.MAX_VALUE ? Math.max(1.0, c.economyReferenceCost) : min;
    }

    /** True when the action is affordable while leaving the category's reserve intact. */
    public static boolean canAfford(ObservationSnapshot snap, Map<String, Double> cost,
                                     Assessment a, String category) {
        if (snap == null) return false;
        if (a == null) a = assess(snap, false);
        if (!CATEGORY_DEFENSE.equals(category) && !a.allowRequests()) return false;
        Map<String, Double> spendable = effectiveBalances(snap, a, category);
        return Economy.canAfford(cost, spendable);
    }

    /** Reserve map stamped on an option for Validator/ActionExecutor re-checks. */
    public static Map<String, Double> reserveMap(Assessment a, String category) {
        if (a == null) return new LinkedHashMap<>();
        double reserve = a.reserveFor(category);
        if (reserve <= 0.0) return new LinkedHashMap<>();
        Map<String, Double> out = new LinkedHashMap<>();
        out.put(a.reserveCurrency, reserve);
        return out;
    }

    /** Returns the known per-currency cost, or a fallback single-currency cost when metadata was absent. */
    public static Map<String, Double> effectiveCost(Map<String, Double> cost, Map<String, Double> reserve,
                                                     double fallbackCost) {
        if (cost != null && !cost.isEmpty()) return cost;
        Map<String, Double> out = new LinkedHashMap<>();
        if (fallbackCost > 0.0) {
            String currency = reserve != null && !reserve.isEmpty() && reserve.keySet().iterator().next() != null
                    ? reserve.keySet().iterator().next() : Economy.CREDITS;
            out.put(currency, fallbackCost);
        }
        return out;
    }

    /** Re-checks an option's cost against fresh balances minus the stamped reserve. */
    public static boolean canAffordWithReserve(ObservationSnapshot snap, Map<String, Double> cost,
                                                Map<String, Double> reserve) {
        if (snap == null) return false;
        if (reserve == null || reserve.isEmpty()) return snap.canAfford(cost);
        Map<String, Double> effective = new LinkedHashMap<>(snap.balances());
        for (Map.Entry<String, Double> e : reserve.entrySet()) {
            if (e.getKey() == null) continue;
            double have = effective.containsKey(e.getKey()) ? Economy.finite(effective.get(e.getKey())) : 0.0;
            double keep = e.getValue() == null ? 0.0 : Economy.finite(e.getValue());
            effective.put(e.getKey(), Math.max(0.0, have - keep));
        }
        return Economy.canAfford(cost, effective);
    }

    /** Human-readable shortfall after subtracting reserve (for veto reasons). */
    public static String reserveShortfall(ObservationSnapshot snap, Map<String, Double> cost,
                                           Map<String, Double> reserve) {
        if (snap == null) return "no snapshot";
        Map<String, Double> effective = new LinkedHashMap<>(snap.balances());
        if (reserve != null) {
            for (Map.Entry<String, Double> e : reserve.entrySet()) {
                if (e.getKey() == null) continue;
                double have = effective.containsKey(e.getKey()) ? Economy.finite(effective.get(e.getKey())) : 0.0;
                double keep = e.getValue() == null ? 0.0 : Economy.finite(e.getValue());
                effective.put(e.getKey(), Math.max(0.0, have - keep));
            }
        }
        return Economy.shortfall(cost, effective);
    }

    private static Map<String, Double> effectiveBalances(ObservationSnapshot snap, Assessment a, String category) {
        Map<String, Double> out = new LinkedHashMap<>(snap.balances());
        double reserve = a.reserveFor(category);
        if (reserve > 0.0) {
            double have = out.containsKey(a.reserveCurrency)
                    ? Economy.finite(out.get(a.reserveCurrency)) : 0.0;
            out.put(a.reserveCurrency, Math.max(0.0, have - reserve));
        }
        return out;
    }

    /** Options for the score factors: maps category/option id to its reserve category. */
    public static String categoryForOption(String optionId, boolean baseUnderAttack) {
        if (rwcommander.OptionGenerator.PRODUCE.equals(optionId)) {
            return baseUnderAttack ? CATEGORY_DEFENSE : CATEGORY_PRODUCTION;
        }
        if (rwcommander.OptionGenerator.EXPAND.equals(optionId)) return CATEGORY_EXPANSION;
        return CATEGORY_DEFENSE;
    }

    private static String reserveNote(Assessment a) {
        if (a == null) return "";
        return "reserve=" + fmt(a.effectiveReserve) + " " + a.reserveCurrency
                + " spendable=" + fmt(a.spendable) + " quality=" + fmt(a.quality);
    }

    public static Map<String, Double> emptyReserve() {
        return Collections.emptyMap();
    }

    private static double clamp01(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0.0;
        return Math.max(0.0, Math.min(1.0, v));
    }

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    private static String num(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return "0";
        return String.format(Locale.ROOT, "%.4f", v);
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
