package rwcommander.engine;

/**
 * Strict cadence throttling so ONNX never runs every tick.
 * Defaults at 60 ticks/s: Individual AI = 2 s, Team Strategy = 8 s, emergency = 0.5 s.
 */
public final class DecisionCadence {
    public static final int DEFAULT_INDIVIDUAL_TICKS = 120;  // 2 s
    public static final int DEFAULT_TEAM_TICKS = 480;        // 8 s
    public static final int DEFAULT_EMERGENCY_TICKS = 30;    // 0.5 s

    private final int individualTicks;
    private final int teamTicks;
    private final int emergencyTicks;
    private long lastIndividualTick = Long.MIN_VALUE;
    private long lastTeamTick = Long.MIN_VALUE;

    public DecisionCadence(int individualTicks, int teamTicks, int emergencyTicks) {
        this.individualTicks = Math.max(1, individualTicks);
        this.teamTicks = Math.max(1, teamTicks);
        this.emergencyTicks = Math.max(1, emergencyTicks);
    }

    public int individualTicks() {
        return individualTicks;
    }

    public int teamTicks() {
        return teamTicks;
    }

    public int emergencyTicks() {
        return emergencyTicks;
    }

    public void reset() {
        lastIndividualTick = Long.MIN_VALUE;
        lastTeamTick = Long.MIN_VALUE;
    }

    public boolean shouldRunTeam(long tick, boolean emergency) {
        return due(lastTeamTick, tick, emergency ? emergencyTicks : teamTicks);
    }

    public boolean shouldRunIndividual(long tick, boolean emergency) {
        return due(lastIndividualTick, tick, emergency ? emergencyTicks : individualTicks);
    }

    public void markTeamRan(long tick) {
        lastTeamTick = tick;
    }

    public void markIndividualRan(long tick) {
        lastIndividualTick = tick;
    }

    public long lastTeamTick() {
        return lastTeamTick;
    }

    public long lastIndividualTick() {
        return lastIndividualTick;
    }

    private static boolean due(long last, long tick, int interval) {
        if (last == Long.MIN_VALUE) return true;
        if (tick < last) return true;
        return tick - last >= interval;
    }
}
