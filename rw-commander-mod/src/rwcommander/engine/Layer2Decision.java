package rwcommander.engine;

/** Result record for one Team Strategy (macro) evaluation. */
public final class Layer2Decision {
    public final boolean ran;
    public final long tick;
    public final TeamDirective directive;
    /** Derived tactical focus (kept for older code that reads focus.focus / suggestedOptionId). */
    public final TacticalFocus focus;
    public final boolean emergency;
    public final String emergencyReason;

    public Layer2Decision(boolean ran, long tick, TeamDirective directive, TacticalFocus focus,
                           boolean emergency, String emergencyReason) {
        this.ran = ran;
        this.tick = tick;
        this.directive = directive == null ? TeamDirective.none(tick, ArchitectureMode.SKIPPED) : directive;
        this.focus = focus == null ? TacticalFocus.none(tick, ArchitectureMode.SKIPPED) : focus;
        this.emergency = emergency;
        this.emergencyReason = emergencyReason == null ? "" : emergencyReason;
    }

    public Layer2Decision(boolean ran, long tick, TacticalFocus focus, boolean emergency,
                           String emergencyReason) {
        this(ran, tick, TeamDirective.none(tick, ArchitectureMode.SKIPPED), focus, emergency, emergencyReason);
    }

    public static Layer2Decision skipped(long tick) {
        return new Layer2Decision(false, tick, TeamDirective.none(tick, ArchitectureMode.SKIPPED),
                TacticalFocus.none(tick, ArchitectureMode.SKIPPED), false, "");
    }

    public String summary() {
        if (!ran) return "Layer 2 Team Strategy: skipped (cadence)";
        return "Layer 2 Team Strategy -> [" + (emergency ? "EMERGENCY:" + emergencyReason + " " : "")
                + directive.summary() + " | focus=" + focus.focus
                + (focus.hasTarget ? " target=" + focus.targetTypeId : "") + "]";
    }
}
