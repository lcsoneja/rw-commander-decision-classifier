package rwcommander.engine;

/** Result record for one Individual AI (tactical) evaluation. */
public final class Layer1Decision {
    public final boolean ran;
    public final long tick;
    public final TacticalFocus focus;
    /** Team directive (or legacy focus name) that framed this individual decision. */
    public final String layer2Focus;
    public final boolean emergency;
    public final String emergencyReason;

    public Layer1Decision(boolean ran, long tick, TacticalFocus focus, String layer2Focus,
                           boolean emergency, String emergencyReason) {
        this.ran = ran;
        this.tick = tick;
        this.focus = focus == null ? TacticalFocus.none(tick, ArchitectureMode.SKIPPED) : focus;
        this.layer2Focus = layer2Focus == null ? "" : layer2Focus;
        this.emergency = emergency;
        this.emergencyReason = emergencyReason == null ? "" : emergencyReason;
    }

    public static Layer1Decision skipped(long tick, String layer2Focus) {
        return new Layer1Decision(false, tick, TacticalFocus.none(tick, ArchitectureMode.SKIPPED), layer2Focus,
                false, "");
    }

    public String summary() {
        if (!ran) return "Layer 1 Individual AI: skipped (cadence)";
        return "Layer 1 Individual AI -> [" + (emergency ? "EMERGENCY:" + emergencyReason + " " : "")
                + focus.summary() + (layer2Focus.isEmpty() ? "" : " | Team=" + layer2Focus) + "]";
    }
}
