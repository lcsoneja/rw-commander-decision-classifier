package rwcommander.arch;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Aggregate enemy combat strength, armor, air power and positions from visible contacts only. */
public final class ThreatSummary {
    public static final class Cluster {
        public final double x;
        public final double y;
        public final int count;
        public final double power;
        public final double distanceToBase;

        public Cluster(double x, double y, int count, double power, double distanceToBase) {
            this.x = x;
            this.y = y;
            this.count = count;
            this.power = power;
            this.distanceToBase = distanceToBase;
        }
    }

    public final double visibleCombatPower;
    public final double armoredPower;
    public final double airPower;
    public final double totalVisibleDps;
    public final double totalVisibleHp;
    public final int visibleCount;
    public final double nearBasePower;
    public final double nearBaseRadius;
    public final double nearestDistanceToBase;
    public final double armyCentroidX;
    public final double armyCentroidY;
    public final double mainClusterStrength;
    public final boolean hasVisible;
    public final Map<Integer, Integer> countByTeam;
    public final List<Cluster> clusters;
    public final String evidence;

    public ThreatSummary(double visibleCombatPower, double armoredPower, double airPower, double totalVisibleDps,
                          double totalVisibleHp, int visibleCount, double nearBasePower, double nearBaseRadius,
                          double nearestDistanceToBase, double armyCentroidX, double armyCentroidY,
                          double mainClusterStrength, boolean hasVisible, Map<Integer, Integer> countByTeam,
                          List<Cluster> clusters, String evidence) {
        this.visibleCombatPower = visibleCombatPower;
        this.armoredPower = armoredPower;
        this.airPower = airPower;
        this.totalVisibleDps = totalVisibleDps;
        this.totalVisibleHp = totalVisibleHp;
        this.visibleCount = visibleCount;
        this.nearBasePower = nearBasePower;
        this.nearBaseRadius = nearBaseRadius;
        this.nearestDistanceToBase = nearestDistanceToBase;
        this.armyCentroidX = armyCentroidX;
        this.armyCentroidY = armyCentroidY;
        this.mainClusterStrength = mainClusterStrength;
        this.hasVisible = hasVisible;
        this.countByTeam = Collections.unmodifiableMap(countByTeam == null
                ? new LinkedHashMap<>() : new LinkedHashMap<>(countByTeam));
        this.clusters = Collections.unmodifiableList(clusters == null
                ? Collections.emptyList() : clusters);
        this.evidence = evidence == null ? "" : evidence;
    }

    /** Combat power of visible clusters whose centre is within the given world distance of (x,y). */
    public double threatAt(float x, float y, double radius) {
        double sum = 0.0;
        for (Cluster c : clusters) {
            double dx = c.x - x;
            double dy = c.y - y;
            if (Math.sqrt(dx * dx + dy * dy) <= radius) sum += c.power;
        }
        return sum;
    }

    public String summary() {
        return "visible=" + visibleCount
                + " power=" + String.format(java.util.Locale.ROOT, "%.0f", visibleCombatPower)
                + " airPower=" + String.format(java.util.Locale.ROOT, "%.0f", airPower)
                + " armoredPower=" + String.format(java.util.Locale.ROOT, "%.0f", armoredPower)
                + " nearBasePower=" + String.format(java.util.Locale.ROOT, "%.0f", nearBasePower)
                + " nearestDist=" + String.format(java.util.Locale.ROOT, "%.0f", nearestDistanceToBase)
                + " clusters=" + clusters.size()
                + " byTeam=" + countByTeam;
    }
}
