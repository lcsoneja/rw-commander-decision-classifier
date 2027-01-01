package rwcommander.engine;

import java.util.Locale;

/** The single high-level individual focus selected by Layer 1 (Individual AI). */
public final class TacticalFocus {
    // Layer 1 (Individual AI) discrete states from the architecture spec.
    public static final String EXPAND_ECONOMY = "Expand_Economy";
    public static final String DEFEND_CHOKE = "Defend_Choke";
    public static final String FLANK_HARASS = "Flank_Harass";
    public static final String RETREAT_AND_REGROUP = "Retreat_And_Regroup";
    public static final String SEND_SCOUT = "Send_Scout";
    public static final String TECH_UP = "Tech_Up";
    public static final String PUSH_OBJECTIVE = "Push_Objective";
    public static final String NO_ACTION = "NO_ACTION";

    public static final String[] ALL = {
            EXPAND_ECONOMY, DEFEND_CHOKE, FLANK_HARASS, RETREAT_AND_REGROUP,
            SEND_SCOUT, TECH_UP, PUSH_OBJECTIVE
    };

    public final String focus;
    public final String targetTypeId;
    public final float targetX;
    public final float targetY;
    public final boolean hasTarget;
    public final double priority;
    public final double confidence;
    public final String mode;
    public final String evidence;
    public final String suggestedOptionId;
    public final long tick;
    /** Category 1 per-factor scoring breakdown for the chosen focus. */
    public String factorBreakdown = "";
    /** Explicit hard feasibility gate evidence for the suggested option. */
    public String hardFeasibility = "";
    /** Multiplicative momentum applied to an incumbent during the selection comparison. */
    public double momentumMultiplier = 1.0;
    public double momentumBonus = 0.0;
    public double switchMargin = 0.0;

    public TacticalFocus(String focus, String targetTypeId, float targetX, float targetY, boolean hasTarget,
                          double priority, double confidence, String mode, String evidence,
                          String suggestedOptionId, long tick) {
        this.focus = focus == null ? NO_ACTION : focus;
        this.targetTypeId = targetTypeId == null ? "" : targetTypeId;
        this.targetX = targetX;
        this.targetY = targetY;
        this.hasTarget = hasTarget;
        this.priority = Math.max(0.0, Math.min(1.0, priority));
        this.confidence = Math.max(0.0, Math.min(1.0, confidence));
        this.mode = mode == null ? ArchitectureMode.RULES_FALLBACK : mode;
        this.evidence = evidence == null ? "" : evidence;
        this.suggestedOptionId = suggestedOptionId == null ? "" : suggestedOptionId;
        this.tick = tick;
    }

    public static TacticalFocus none(long tick, String mode) {
        return new TacticalFocus(NO_ACTION, "", 0f, 0f, false, 0.0, 0.0, mode, "no focus produced", "", tick);
    }

    public static int indexOf(String focus) {
        for (int i = 0; i < ALL.length; i++) if (ALL[i].equals(focus)) return i;
        return 0;
    }

    /** Deterministic NLI hypothesis for an individual focus. */
    public static String hypothesisFor(String focus) {
        if (EXPAND_ECONOMY.equals(focus)) {
            return "The AI should focus on expanding its economy with resource buildings and harvesters.";
        }
        if (DEFEND_CHOKE.equals(focus)) {
            return "The AI should focus on defending the base and nearby chokepoints from visible enemies.";
        }
        if (FLANK_HARASS.equals(focus)) {
            return "The AI should focus on fast flanking harassment of the visible enemy.";
        }
        if (RETREAT_AND_REGROUP.equals(focus)) {
            return "The AI should focus on retreating weak units and regrouping near the base.";
        }
        if (SEND_SCOUT.equals(focus)) {
            return "The AI should focus on sending a fast scout to reduce uncertainty about the enemy.";
        }
        if (TECH_UP.equals(focus)) {
            return "The AI should focus on tech investment and higher-tier production.";
        }
        if (PUSH_OBJECTIVE.equals(focus)) {
            return "The AI should focus on pushing a visible objective with a strong army.";
        }
        return "The AI should hold and preserve its units.";
    }

    /** Backward-compatible alias used by older logs/probes. */
    public static String hypothesisForLayer2(String focus) {
        return hypothesisFor(focus);
    }

    public String summary() {
        return focus
                + " priority=" + String.format(Locale.ROOT, "%.2f", priority)
                + " confidence=" + String.format(Locale.ROOT, "%.2f", confidence)
                + " mode=" + mode
                + (hasTarget ? " target=" + targetTypeId + "@" + String.format(Locale.ROOT, "%.0f,%.0f", targetX, targetY) : "")
                + (suggestedOptionId.isEmpty() ? "" : " option=" + suggestedOptionId)
                + " evidence=[" + evidence + "]";
    }
}
