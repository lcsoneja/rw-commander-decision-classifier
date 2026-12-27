package rwcommander.engine;

import rwcommander.CommanderConfig;
import rwcommander.arch.OutcomeMemory;
import rwcommander.arch.Personality;

import java.util.Locale;

/**
 * Layer 4 (Decision Decoder): personality weighting, OutcomeMemory penalties, anti-stalemate
 * bias, randomized tie-breaking among the top candidates, and a hysteresis lock.
 * Never accesses game state and never invents targets.
 */
public final class DecisionDecoder {
    public static final class Beat {
        public final String choice;
        public final int index;
        public final double score;
        public final double rawScore;
        public final double personalityWeight;
        public final double hazardPenalty;
        public final double superweaponBias;
        public final double stalemateBias;
        public final boolean switched;
        public final boolean locked;
        public final long heldTicks;
        public final String note;

        Beat(String choice, int index, double score, double rawScore, double personalityWeight,
             double hazardPenalty, double superweaponBias, double stalemateBias, boolean switched,
             boolean locked, long heldTicks, String note) {
            this.choice = choice == null ? "" : choice;
            this.index = index;
            this.score = score;
            this.rawScore = rawScore;
            this.personalityWeight = personalityWeight;
            this.hazardPenalty = hazardPenalty;
            this.superweaponBias = superweaponBias;
            this.stalemateBias = stalemateBias;
            this.switched = switched;
            this.locked = locked;
            this.heldTicks = heldTicks;
            this.note = note == null ? "" : note;
        }

        public String summary() {
            return "raw=" + String.format(Locale.ROOT, "%.3f", rawScore)
                    + " final=" + String.format(Locale.ROOT, "%.3f", score)
                    + " personality=" + String.format(Locale.ROOT, "%.2f", personalityWeight)
                    + " hazard=" + String.format(Locale.ROOT, "%.2f", hazardPenalty)
                    + " super=" + String.format(Locale.ROOT, "%.2f", superweaponBias)
                    + " stalemate=" + String.format(Locale.ROOT, "%.2f", stalemateBias)
                    + " switched=" + switched
                    + " locked=" + locked
                    + " heldTicks=" + heldTicks
                    + (note.isEmpty() ? "" : " " + note);
        }
    }

    private final CommanderConfig cfg;
    private final Personality personality;
    private final DecisionRandomizer randomizer;
    private final HysteresisLock<String> teamLock = new HysteresisLock<>();
    private final HysteresisLock<String> individualLock = new HysteresisLock<>();
    private OutcomeMemory outcomeMemory;

    public DecisionDecoder(CommanderConfig cfg) {
        this.cfg = cfg == null ? new CommanderConfig() : cfg;
        this.personality = Personality.resolve(this.cfg.archPersonality, this.cfg.archRandomSeed);
        this.randomizer = new DecisionRandomizer(this.cfg.archRandomSeed, this.cfg.archModelTemperature);
        this.outcomeMemory = new OutcomeMemory();
    }

    public void reset() {
        randomizer.reset();
        teamLock.reset();
        individualLock.reset();
    }

    public void setOutcomeMemory(OutcomeMemory memory) {
        if (memory != null) this.outcomeMemory = memory;
    }

    public OutcomeMemory outcomeMemory() {
        return outcomeMemory;
    }

    public Personality personality() {
        return personality;
    }

    public DecisionRandomizer randomizer() {
        return randomizer;
    }

    /**
     * Layer 2 (Team Strategy) selection over TeamDirective.ALL.
     */
    public Beat selectTeam(String[] directives, double[] rawScores, long tick, boolean emergency) {
        if (directives == null || rawScores == null || directives.length == 0) {
            return new Beat("", -1, 0, 0, 1, 0, 0, 0, false, false, 0, "no candidates");
        }
        int n = Math.min(directives.length, rawScores.length);
        double[] adjusted = new double[n];
        for (int i = 0; i < n; i++) {
            adjusted[i] = finite(rawScores[i]) * personality.weightForTeam(directives[i]);
        }
        int topK = topK();
        int candidate = randomizer.pickTop(adjusted, topK);
        String candidateName = directives[candidate];
        String incumbent = teamLock.current();
        double incScore = incumbent == null ? Double.NEGATIVE_INFINITY : scoreOf(directives, adjusted, incumbent);
        HysteresisLock.Result<String> res = teamLock.choose(candidateName, adjusted[candidate], incScore,
                tick, System.currentTimeMillis(), cfg.archTeamLockTicks, cfg.archSwitchMargin, emergency);
        int chosenIdx = indexOf(directives, res.choice);
        if (chosenIdx < 0) chosenIdx = candidate;
        String note = "randomTopK=" + topK + " personality=" + personality.name()
                + (emergency ? " emergency" : "");
        return new Beat(res.choice, chosenIdx, finite(adjusted[chosenIdx]),
                finite(rawScores[chosenIdx]), personality.weightForTeam(res.choice), 0.0, 0.0, 0.0,
                res.switched, res.locked, res.heldTicks, note);
    }

    /**
     * Layer 1 (Individual AI) selection over TacticalFocus.ALL.
     */
    public Beat selectIndividual(String[] focuses, double[] rawScores, float[] targetX, float[] targetY,
                                  boolean[] hasTarget, float baseX, float baseY, double stalematePressure,
                                  long tick, boolean emergency) {
        if (focuses == null || rawScores == null || focuses.length == 0) {
            return new Beat("", -1, 0, 0, 1, 0, 0, 0, false, false, 0, "no candidates");
        }
        int n = Math.min(focuses.length, rawScores.length);
        double[] adjusted = new double[n];
        double[] penalties = new double[n];
        double[] superBias = new double[n];
        double[] staleBias = new double[n];
        double hazardPenalty = 0.0;
        double superThreat = outcomeMemory == null ? 0.0 : outcomeMemory.superweaponThreat();
        double stale = Math.max(0.0, Math.min(1.0, stalematePressure));
        for (int i = 0; i < n; i++) {
            String f = focuses[i];
            double score = finite(rawScores[i]) * personality.weightForFocus(f);
            double px = (hasTarget != null && i < hasTarget.length && hasTarget[i]
                    && targetX != null && i < targetX.length) ? targetX[i] : baseX;
            double py = (hasTarget != null && i < hasTarget.length && hasTarget[i]
                    && targetY != null && i < targetY.length) ? targetY[i] : baseY;
            double hazard = 0.0;
            if (outcomeMemory != null && isPositional(f)) {
                hazard = outcomeMemory.penaltyAt((float) px, (float) py) * cfg.archOutcomeHazardPenalty;
            }
            if (hazard > hazardPenalty) hazardPenalty = hazard;
            penalties[i] = hazard;
            double superTerm = 0.0;
            if (superThreat > 0.0) {
                if (TacticalFocus.FLANK_HARASS.equals(f) || TacticalFocus.PUSH_OBJECTIVE.equals(f)) {
                    superTerm = superThreat * cfg.archOutcomeSuperweaponBias;
                } else if (TacticalFocus.EXPAND_ECONOMY.equals(f)
                        || TacticalFocus.TECH_UP.equals(f)
                        || TacticalFocus.DEFEND_CHOKE.equals(f)) {
                    superTerm = -superThreat * cfg.archOutcomeSuperweaponBias;
                }
            }
            superBias[i] = superTerm;
            double staleTerm = 0.0;
            if (stale > 0.0) {
                if (TacticalFocus.PUSH_OBJECTIVE.equals(f) || TacticalFocus.FLANK_HARASS.equals(f)) {
                    staleTerm = stale * cfg.archStalemateBias;
                } else if (TacticalFocus.EXPAND_ECONOMY.equals(f) || TacticalFocus.TECH_UP.equals(f)) {
                    staleTerm = -stale * cfg.archStalemateBias;
                }
            }
            staleBias[i] = staleTerm;
            adjusted[i] = score - hazard + superTerm + staleTerm;
        }
        int topK = topK();
        int candidate = randomizer.pickTop(adjusted, topK);
        String candidateName = focuses[candidate];
        String incumbent = individualLock.current();
        double incScore = incumbent == null ? Double.NEGATIVE_INFINITY
                : scoreOf(focuses, adjusted, incumbent);
        HysteresisLock.Result<String> res = individualLock.choose(candidateName, adjusted[candidate], incScore,
                tick, System.currentTimeMillis(), cfg.archIndividualLockTicks, cfg.archSwitchMargin, emergency);
        int chosenIdx = indexOf(focuses, res.choice);
        if (chosenIdx < 0) chosenIdx = candidate;
        String note = "randomTopK=" + topK + " personality=" + personality.name()
                + " superThreat=" + String.format(Locale.ROOT, "%.2f", superThreat)
                + " stalemate=" + String.format(Locale.ROOT, "%.2f", stale)
                + (emergency ? " emergency" : "");
        return new Beat(res.choice, chosenIdx, adjusted[chosenIdx], finite(rawScores[chosenIdx]),
                personality.weightForFocus(res.choice), penalties[chosenIdx], superBias[chosenIdx],
                staleBias[chosenIdx], res.switched, res.locked, res.heldTicks, note);
    }

    private static boolean isPositional(String focus) {
        return TacticalFocus.EXPAND_ECONOMY.equals(focus)
                || TacticalFocus.DEFEND_CHOKE.equals(focus)
                || TacticalFocus.RETREAT_AND_REGROUP.equals(focus)
                || TacticalFocus.PUSH_OBJECTIVE.equals(focus)
                || TacticalFocus.FLANK_HARASS.equals(focus)
                || TacticalFocus.TECH_UP.equals(focus)
                || TacticalFocus.SEND_SCOUT.equals(focus);
    }

    private int topK() {
        if (cfg.archRandomness <= 0.0) return 1;
        int k = Math.max(1, Math.min(3, cfg.archRandomTopK));
        return Math.max(2, k);
    }

    private static double scoreOf(String[] names, double[] scores, String name) {
        int idx = indexOf(names, name);
        return idx < 0 ? Double.NEGATIVE_INFINITY : scores[idx];
    }

    private static int indexOf(String[] names, String name) {
        if (names == null || name == null) return -1;
        for (int i = 0; i < names.length; i++) if (name.equals(names[i])) return i;
        return -1;
    }

    private static double finite(double v) {
        return Double.isNaN(v) || Double.isInfinite(v) ? 0.0 : v;
    }
}
