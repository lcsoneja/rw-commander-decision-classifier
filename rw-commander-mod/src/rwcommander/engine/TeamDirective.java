package rwcommander.engine;

import rwcommander.OptionGenerator;

import java.util.Locale;

/** One high-level directive selected by Layer 2 (Team Strategy). */
public final class TeamDirective {
    public static final String COORDINATE_PUSH = "Coordinate_Push";
    public static final String TEAM_DEFEND = "Team_Defend";
    public static final String TECH_RACE = "Tech_Race";
    public static final String MAP_CONTROL = "Map_Control";
    public static final String ECONOMIC_BOOM = "Economic_Boom";
    public static final String NONE = "NO_DIRECTIVE";

    public static final String[] ALL = {
            COORDINATE_PUSH, TEAM_DEFEND, TECH_RACE, MAP_CONTROL, ECONOMIC_BOOM
    };

    public final String directive;
    public final double priority;
    public final double confidence;
    public final String mode;
    public final String evidence;
    public final String suggestedOptionId;
    public final long tick;
    /** Category 1 per-factor scoring breakdown for the chosen directive. */
    public String factorBreakdown = "";
    /** Explicit hard feasibility gate evidence for the suggested option. */
    public String hardFeasibility = "";
    /** Multiplicative momentum applied to an incumbent during the selection comparison. */
    public double momentumMultiplier = 1.0;
    public double momentumBonus = 0.0;
    public double switchMargin = 0.0;

    public TeamDirective(String directive, double priority, double confidence, String mode, String evidence,
                           String suggestedOptionId, long tick) {
        this.directive = directive == null ? NONE : directive;
        this.priority = Math.max(0.0, Math.min(1.0, priority));
        this.confidence = Math.max(0.0, Math.min(1.0, confidence));
        this.mode = mode == null ? ArchitectureMode.RULES_FALLBACK : mode;
        this.evidence = evidence == null ? "" : evidence;
        this.suggestedOptionId = suggestedOptionId == null ? "" : suggestedOptionId;
        this.tick = tick;
    }

    public static TeamDirective none(long tick, String mode) {
        return new TeamDirective(NONE, 0.0, 0.0, mode, "no team directive produced", "", tick);
    }

    public static String suggestedOption(String directive) {
        if (TEAM_DEFEND.equals(directive)) return OptionGenerator.DEFEND;
        if (COORDINATE_PUSH.equals(directive)) return OptionGenerator.ATTACK;
        if (MAP_CONTROL.equals(directive)) return OptionGenerator.SCOUT;
        if (ECONOMIC_BOOM.equals(directive)) return OptionGenerator.EXPAND;
        if (TECH_RACE.equals(directive)) return OptionGenerator.PRODUCE;
        return OptionGenerator.HOLD;
    }

    public static int indexOf(String directive) {
        for (int i = 0; i < ALL.length; i++) if (ALL[i].equals(directive)) return i;
        return 0;
    }

    public String summary() {
        return directive
                + " priority=" + String.format(Locale.ROOT, "%.2f", priority)
                + " confidence=" + String.format(Locale.ROOT, "%.2f", confidence)
                + " mode=" + mode
                + (suggestedOptionId.isEmpty() ? "" : " option=" + suggestedOptionId)
                + " evidence=[" + evidence + "]";
    }
}
