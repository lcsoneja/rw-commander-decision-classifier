package rwcommander.arch;

import io.github.rwx.mod.api.UnitRuntimeState;
import rwcommander.ObservationSnapshot;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Composition-based threat matrix for the visible enemy force only.
 * Percentages are value-weighted (profile cost, fallback 300) and normalized 0..1.
 */
public final class ThreatMatrix {
    public final int visibleCount;
    public final double percentAir;
    public final double percentArmored;
    public final double percentSwarm;
    public final double percentLongRange;
    public final double lanchesterThreat;
    public final Map<String, Double> counterWeights;

    private ThreatMatrix(int visibleCount, double percentAir, double percentArmored, double percentSwarm,
                          double percentLongRange, double lanchesterThreat, Map<String, Double> counterWeights) {
        this.visibleCount = visibleCount;
        this.percentAir = clamp(percentAir);
        this.percentArmored = clamp(percentArmored);
        this.percentSwarm = clamp(percentSwarm);
        this.percentLongRange = clamp(percentLongRange);
        this.lanchesterThreat = Math.max(0.0, lanchesterThreat);
        this.counterWeights = counterWeights;
    }

    public static ThreatMatrix empty() {
        Map<String, Double> w = new LinkedHashMap<>();
        w.put("antiAir", 0.0);
        w.put("antiArmor", 0.0);
        w.put("antiSwarm", 0.0);
        w.put("antiLongRange", 0.0);
        return new ThreatMatrix(0, 0, 0, 0, 0, 0, w);
    }

    public static ThreatMatrix analyze(ObservationSnapshot snap, ModProfile profile, ThreatSummary threat) {
        if (snap == null || snap.visibleEnemies == null || snap.visibleEnemies.isEmpty()) return empty();
        ModProfile prof = profile == null ? ModProfile.empty() : profile;
        double total = 0.0, air = 0.0, armored = 0.0, swarm = 0.0, longRange = 0.0, lanchester = 0.0;
        int count = 0;
        for (UnitRuntimeState u : snap.visibleEnemies) {
            if (u == null || u.getPosition() == null) continue;
            UnitProfile p = prof.get(u.getTypeId());
            double value = p != null && p.cost > 0 ? p.cost : 300.0;
            total += value;
            boolean isAir = u.getAirborne() || (p != null && "AIR".equals(p.movementType));
            boolean isArmored = p != null && (p.armor >= 5.0 || p.maxHp >= 1500.0 || u.getArmor() >= 5f);
            boolean isSwarm = (p != null && p.cost > 0 && p.cost <= 600.0) || u.getMaxHealth() <= 350f
                    || u.getRadius() <= 10f;
            boolean isLongRange = p != null && (p.range >= 200.0 || p.capability("artillery") >= 0.6);
            if (isAir) air += value;
            if (isArmored) armored += value;
            if (isSwarm) swarm += value;
            if (isLongRange) longRange += value;
            lanchester += p != null ? p.lanchesterStrength() : value * Math.max(0.0, u.getHealth());
            count++;
        }
        if (total <= 0.0) return empty();
        double swarmFrac = swarm / total;
        if (count >= 8) swarmFrac = Math.max(swarmFrac, Math.min(1.0, count / 16.0));
        Map<String, Double> weights = new LinkedHashMap<>();
        weights.put("antiAir", clamp(air / total));
        weights.put("antiArmor", clamp(armored / total));
        weights.put("antiSwarm", clamp(swarmFrac));
        weights.put("antiLongRange", clamp(longRange / total));
        return new ThreatMatrix(count, air / total, armored / total, swarmFrac, longRange / total,
                lanchester, weights);
    }

    /**
     * Keeps the previous composition memory with a rolling decay instead of instantiating
     * to zero the moment enemies leave line of sight. Fresh observations always dominate.
     */
    public static ThreatMatrix withDecay(ThreatMatrix fresh, ThreatMatrix previous, double decay) {
        if (previous == null) return fresh == null ? empty() : fresh;
        double d = clamp(decay);
        if (fresh == null || fresh.visibleCount == 0) {
            Map<String, Double> w = new LinkedHashMap<>();
            w.put("antiAir", clamp(previous.percentAir * d));
            w.put("antiArmor", clamp(previous.percentArmored * d));
            w.put("antiSwarm", clamp(previous.percentSwarm * d));
            w.put("antiLongRange", clamp(previous.percentLongRange * d));
            return new ThreatMatrix(0, w.get("antiAir"), w.get("antiArmor"), w.get("antiSwarm"),
                    w.get("antiLongRange"), previous.lanchesterThreat * d, w);
        }
        Map<String, Double> w = new LinkedHashMap<>();
        w.put("antiAir", Math.max(fresh.percentAir, clamp(previous.percentAir * d)));
        w.put("antiArmor", Math.max(fresh.percentArmored, clamp(previous.percentArmored * d)));
        w.put("antiSwarm", Math.max(fresh.percentSwarm, clamp(previous.percentSwarm * d)));
        w.put("antiLongRange", Math.max(fresh.percentLongRange, clamp(previous.percentLongRange * d)));
        return new ThreatMatrix(fresh.visibleCount, w.get("antiAir"), w.get("antiArmor"), w.get("antiSwarm"),
                w.get("antiLongRange"), Math.max(fresh.lanchesterThreat, previous.lanchesterThreat * d), w);
    }

    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0.0;
        return Math.max(0.0, Math.min(1.0, v));
    }

    public double weight(String counter) {
        Double v = counterWeights.get(counter);
        return v == null ? 0.0 : v;
    }

    public String summary() {
        return "visible=" + visibleCount
                + " air=" + pct(percentAir)
                + " armored=" + pct(percentArmored)
                + " swarm=" + pct(percentSwarm)
                + " longRange=" + pct(percentLongRange)
                + " lanchester=" + String.format(Locale.ROOT, "%.0f", lanchesterThreat)
                + " counters=" + counterWeights;
    }

    private static String pct(double v) {
        return String.format(Locale.ROOT, "%.0f%%", v * 100.0);
    }
}
