package rwcommander.arch;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ranks critical infrastructure purely from derived profile metrics:
 * tech gatekeepers (producers / builders), money generators (payback time), early-game defenses.
 */
public final class CriticalInfrastructureRanker {
    public static final class Ranking {
        public final List<UnitProfile> techGatekeepers;
        public final List<UnitProfile> moneyGenerators;
        public final List<UnitProfile> earlyDefenses;
        private final Map<String, Double> attackPriorityById;

        Ranking(List<UnitProfile> techGatekeepers, List<UnitProfile> moneyGenerators,
                List<UnitProfile> earlyDefenses, Map<String, Double> attackPriorityById) {
            this.techGatekeepers = Collections.unmodifiableList(techGatekeepers);
            this.moneyGenerators = Collections.unmodifiableList(moneyGenerators);
            this.earlyDefenses = Collections.unmodifiableList(earlyDefenses);
            this.attackPriorityById = attackPriorityById;
        }

        /** Normalized 0..1 priority for attacking a visible enemy of this type. */
        public double attackPriority(String typeId) {
            if (typeId == null) return 0.0;
            Double v = attackPriorityById.get(typeId);
            return v == null ? 0.0 : v;
        }

        public UnitProfile topTechGatekeeper() {
            return techGatekeepers.isEmpty() ? null : techGatekeepers.get(0);
        }

        public UnitProfile topMoneyGenerator() {
            return moneyGenerators.isEmpty() ? null : moneyGenerators.get(0);
        }

        public UnitProfile topEarlyDefense() {
            return earlyDefenses.isEmpty() ? null : earlyDefenses.get(0);
        }
    }

    public static Ranking rank(Collection<UnitProfile> profiles) {
        List<UnitProfile> all = new ArrayList<>(profiles);
        Map<String, UnitProfile> byId = new LinkedHashMap<>();
        for (UnitProfile p : all) byId.put(p.id, p);

        Map<String, Integer> childCount = new LinkedHashMap<>();
        for (UnitProfile p : all) {
            if (p.builtFrom != null && !p.builtFrom.isEmpty()) {
                String parent = resolveId(byId, p.builtFrom);
                childCount.merge(parent, 1, Integer::sum);
            }
        }

        List<UnitProfile> tech = new ArrayList<>();
        for (UnitProfile p : all) {
            int children = childCount.getOrDefault(p.id, 0);
            boolean producer = p.isBuilder || p.isFactory || p.canBuild;
            if ((p.building || p.isBuilder) && (producer || children > 0)) {
                tech.add(p);
            }
        }
        tech.sort(Comparator
                .comparingInt((UnitProfile p) -> childCount.getOrDefault(p.id, 0)).reversed()
                .thenComparingDouble(p -> p.cost).reversed()
                .thenComparing(p -> p.id));

        List<UnitProfile> money = new ArrayList<>();
        for (UnitProfile p : all) {
            if (p.incomePerMin > 0) money.add(p);
        }
        money.sort(Comparator
                .comparingDouble(UnitProfile::paybackTimeSeconds)
                .thenComparing(Comparator.comparingDouble((UnitProfile p) -> p.incomePerMin).reversed())
                .thenComparing(p -> p.id));

        List<UnitProfile> defenses = new ArrayList<>();
        for (UnitProfile p : all) {
            if (p.building && p.canAttack && p.cost > 0) defenses.add(p);
        }
        defenses.sort(Comparator
                .comparingDouble(UnitProfile::lanchesterPerCost).reversed()
                .thenComparingDouble(p -> p.cost)
                .thenComparing(p -> p.id));
        List<UnitProfile> early = new ArrayList<>();
        if (!defenses.isEmpty()) {
            List<Double> costs = new ArrayList<>();
            for (UnitProfile p : defenses) costs.add(p.cost);
            Collections.sort(costs);
            double median = costs.get(costs.size() / 2);
            for (UnitProfile p : defenses) {
                if (p.cost <= median || early.size() < 1) early.add(p);
            }
        }

        Map<String, Double> raw = new LinkedHashMap<>();
        for (UnitProfile p : tech) {
            int children = childCount.getOrDefault(p.id, 0);
            raw.put(p.id, 100.0 + children * 5.0 + Math.min(50.0, p.cost / 100.0)
                    + (p.isBuilder ? 20.0 : 0.0));
        }
        for (UnitProfile p : money) {
            double paybackBonus = p.paybackTimeSeconds() <= 60.0 ? 10.0 : 0.0;
            raw.merge(p.id, 90.0 + paybackBonus + Math.min(20.0, p.incomePerMin / 50.0), Math::max);
        }
        for (UnitProfile p : early) {
            raw.merge(p.id, 60.0 + Math.min(30.0, p.lanchesterPerCost() * 10.0), Math::max);
        }

        double max = 1.0;
        for (double v : raw.values()) max = Math.max(max, v);
        Map<String, Double> normalized = new LinkedHashMap<>();
        for (Map.Entry<String, Double> e : raw.entrySet()) {
            normalized.put(e.getKey(), Math.max(0.0, Math.min(1.0, e.getValue() / max)));
        }
        return new Ranking(tech, money, early, normalized);
    }

    private static String resolveId(Map<String, UnitProfile> byId, String builtFrom) {
        if (byId.containsKey(builtFrom)) return builtFrom;
        for (String id : byId.keySet()) {
            if (id.equalsIgnoreCase(builtFrom)) return id;
        }
        return builtFrom;
    }
}
