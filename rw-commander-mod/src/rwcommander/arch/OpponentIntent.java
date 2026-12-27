package rwcommander.arch;

/**
 * Descriptive intent estimate for one opponent team, derived only from visible contacts.
 * Never claims knowledge beyond line of sight: hidden teams decay in confidence.
 */
public final class OpponentIntent {
    public static final String ATTACK_BASE = "ATTACK_BASE";
    public static final String DEFEND_BASE = "DEFEND_BASE";
    public static final String EXPAND = "EXPAND";
    public static final String HARASS = "HARASS";
    public static final String SCOUT = "SCOUT";
    public static final String RETREAT = "RETREAT";
    public static final String UNKNOWN = "UNKNOWN";

    public final int teamId;
    public final String label;
    public final double confidence;
    public final boolean visible;
    public final long lastSeenTick;
    public final double power;
    public final double visibleCount;
    public final double nearestDistanceToBase;
    public final double centroidX;
    public final double centroidY;
    public final double deltaDistanceToBase;
    public final double retreatingFraction;
    public final double advancingFraction;
    public final String evidence;

    public OpponentIntent(int teamId, String label, double confidence, boolean visible, long lastSeenTick,
                           double power, double visibleCount, double nearestDistanceToBase, double centroidX,
                           double centroidY, double deltaDistanceToBase, double retreatingFraction,
                           double advancingFraction, String evidence) {
        this.teamId = teamId;
        this.label = label == null ? UNKNOWN : label;
        this.confidence = Math.max(0.0, Math.min(1.0, confidence));
        this.visible = visible;
        this.lastSeenTick = lastSeenTick;
        this.power = power;
        this.visibleCount = visibleCount;
        this.nearestDistanceToBase = nearestDistanceToBase;
        this.centroidX = centroidX;
        this.centroidY = centroidY;
        this.deltaDistanceToBase = deltaDistanceToBase;
        this.retreatingFraction = retreatingFraction;
        this.advancingFraction = advancingFraction;
        this.evidence = evidence == null ? "" : evidence;
    }

    public String summary() {
        return "team=" + teamId
                + " intent=" + label
                + " conf=" + String.format(java.util.Locale.ROOT, "%.2f", confidence)
                + " visible=" + visible
                + " power=" + String.format(java.util.Locale.ROOT, "%.0f", power)
                + " nearest=" + String.format(java.util.Locale.ROOT, "%.0f", nearestDistanceToBase)
                + " dNearest=" + String.format(java.util.Locale.ROOT, "%.0f", deltaDistanceToBase)
                + " evidence=[" + evidence + "]";
    }
}
