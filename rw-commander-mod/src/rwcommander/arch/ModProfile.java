package rwcommander.arch;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Normalized registry of every known unit/building type in the loaded mod (or mod set). */
public final class ModProfile {
    private final Map<String, UnitProfile> byId;
    private final List<UnitProfile> all;
    private final CriticalInfrastructureRanker.Ranking ranking;
    private final String signature;

    public ModProfile(Collection<UnitProfile> profiles) {
        Map<String, UnitProfile> map = new TreeMap<>();
        if (profiles != null) {
            for (UnitProfile p : profiles) {
                if (p != null && p.id != null && !p.id.isEmpty()) map.put(p.id, p);
            }
        }
        this.byId = Collections.unmodifiableMap(map);
        this.all = Collections.unmodifiableList(new ArrayList<>(map.values()));
        this.ranking = CriticalInfrastructureRanker.rank(this.all);
        StringBuilder sb = new StringBuilder();
        for (UnitProfile p : this.all) {
            sb.append(p.id).append(':').append(p.source).append(';');
        }
        this.signature = Integer.toHexString(sb.toString().hashCode());
    }

    public static ModProfile empty() {
        return new ModProfile(Collections.emptyList());
    }

    public int size() {
        return all.size();
    }

    public List<UnitProfile> all() {
        return all;
    }

    public UnitProfile get(String typeId) {
        if (typeId == null) return null;
        UnitProfile p = byId.get(typeId);
        if (p != null) return p;
        for (Map.Entry<String, UnitProfile> e : byId.entrySet()) {
            if (e.getKey().equalsIgnoreCase(typeId)) return e.getValue();
        }
        return null;
    }

    public CriticalInfrastructureRanker.Ranking ranking() {
        return ranking;
    }

    public String signature() {
        return signature;
    }

    public double attackPriority(String typeId) {
        return ranking.attackPriority(typeId);
    }

    public String summary() {
        UnitProfile topTech = ranking.topTechGatekeeper();
        UnitProfile topMoney = ranking.topMoneyGenerator();
        UnitProfile topDef = ranking.topEarlyDefense();
        return "types=" + all.size()
                + " techGatekeepers=" + ranking.techGatekeepers.size()
                + " moneyGenerators=" + ranking.moneyGenerators.size()
                + " earlyDefenses=" + ranking.earlyDefenses.size()
                + " topTech=" + (topTech == null ? "(none)" : topTech.id)
                + " topMoney=" + (topMoney == null ? "(none)" : topMoney.id)
                + " topDefense=" + (topDef == null ? "(none)" : topDef.id);
    }
}
