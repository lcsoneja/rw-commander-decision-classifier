package rwcommander;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Derives counters purely from the mechanics table: a unit counters a target if it can hit the
 * target's movement class and has the highest damage per second adjusted by the target's HP.
 * Changing a stat in mechanics-stats.tsv changes the answer.
 */
public final class CounterMatrix {
    public static final class Pick {
        public final String typeId;
        public final double score;
        public final String reason;

        Pick(String typeId, double score, String reason) {
            this.typeId = typeId;
            this.score = score;
            this.reason = reason;
        }
    }

    private final UnitStatTable table;

    public CounterMatrix(UnitStatTable table) {
        this.table = table;
    }

    public UnitStatTable table() {
        return table;
    }

    /** Ranks every non-building, non-builder unit type that can hit the target. */
    public List<Pick> rankCountersAgainst(UnitStat target) {
        List<Pick> picks = new ArrayList<>();
        if (target == null) return picks;
        for (UnitStat cand : table.allKnown().values()) {
            if (cand.isBuilding) continue;
            if (!cand.canHit(target)) continue;
            if (cand.dps() <= 0) continue;
            double durabilityFactor = 1.0 + Math.min(1.5, 1000.0 / (target.hp + 200.0));
            double score = cand.dps() * durabilityFactor;
            String reason = cand.id + " hits " + (target.isAir() ? "air" : target.isWater() ? "sea" : "ground")
                    + " at " + fmt(cand.dps()) + " dps for price " + fmt(cand.price);
            picks.add(new Pick(cand.id, score, reason));
        }
        Collections.sort(picks, new Comparator<Pick>() {
            @Override
            public int compare(Pick a, Pick b) {
                int c = Double.compare(b.score, a.score);
                if (c != 0) return c;
                UnitStat sa = table.get(a.typeId);
                UnitStat sb = table.get(b.typeId);
                double pa = sa == null ? 0 : sa.price;
                double pb = sb == null ? 0 : sb.price;
                return Double.compare(pa, pb);
            }
        });
        return picks;
    }

    /** Power proxy used only to compare relative army strength (TSV row, then learned runtime stat). */
    public double power(String typeId) {
        UnitStat s = table.resolve(typeId);
        return s == null ? UnitStatTable.UNKNOWN_PRICE : Math.max(50.0, s.price);
    }

    public double powerOfType(UnitStat s) {
        return s == null ? UnitStatTable.UNKNOWN_PRICE : Math.max(50.0, s.price);
    }

    private static String fmt(double v) {
        if (Math.abs(v - Math.rint(v)) < 1e-6) return Long.toString(Math.round(v));
        return String.format(java.util.Locale.ROOT, "%.1f", v);
    }
}
