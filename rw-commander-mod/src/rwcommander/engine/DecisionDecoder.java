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
        /** Multiplicative momentum factor applied to the incumbent for this comparison. */
        public final double momentumMultiplier;
        /** Score added by incumbent momentum in this comparison (0 for a fresh/non-incumbent choice). */
        public final double momentumBonus;
        /** Margin actually passed to HysteresisLock (0 when the old fixed 0.20 gap is replaced). */
        public final double switchMargin;
        public final boolean switched;
        public final boolean locked;
        public final long heldTicks;
        public final String note;

        Beat(String choice, int index, double score, double rawScore, double personalityWeight,
             double hazardPenalty, double superweaponBias, double stalemateBias,
             double momentumMultiplier, double momentumBonus, double switchMargin, boolean switched,
             boolean locked, long heldTicks, String note) {
            this.choice = choice == null ? "" : choice;
            this.index = index;
            this.score = score;
            this.rawScore = rawScore;
            this.personalityWeight = personalityWeight;
            this.hazardPenalty = hazardPenalty;
            this.superweaponBias = superweaponBias;
            this.stalemateBias = stalemateBias;
            this.momentumMultiplier = momentumMultiplier;
            this.momentumBonus = momentumBonus;
            this.switchMargin = switchMargin;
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
                    + " momentum=" + String.format(Locale.ROOT, "%.2fx(+%.3f)",
                    momentumMultiplier, momentumBonus)
                    + " margin=" + String.format(Locale.ROOT, "%.2f", switchMargin)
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
            return new Beat("", -1, 0, 0, 1, 0, 0, 0, 1.0, 0.0, 0.0,
                    false, false, 0, "no candidates");
        }
        int n = Math.min(directives.length, rawScores.length);
        double[] adjusted = new double[n];
        for (int i = 0; i < n; i++) {
            adjusted[i] = finite(rawScores[i]) * personality.weightForTeam(directives[i]);
        }
        ScoringConfig scoring = ScoringConfig.get();
        double momentum = FeatureFlags.momentumModifier() ? scoring.momentumMultiplier : 1.0;
        double margin = FeatureFlags.replaceFixedSwitchGap()
                ? scoring.effectiveSwitchMargin(cfg.archSwitchMargin) : cfg.archSwitchMargin;
        int topK = topK();
        int candidate = randomizer.pickTop(tieBroken(adjusted, directives), topK);
        String candidateName = directives[candidate];
        String incumbent = teamLock.current();
        double incRaw = incumbent == null ? Double.NEGATIVE_INFINITY
                : scoreOf(directives, adjusted, incumbent);
        double incScore = incumbent == null ? Double.NEGATIVE_INFINITY
                : DecisionScoring.applyMomentum(incRaw, momentum);
        HysteresisLock.Result<String> res = teamLock.choose(candidateName, adjusted[candidate], incScore,
                tick, System.currentTimeMillis(), cfg.archTeamLockTicks, margin, emergency);
        int chosenIdx = indexOf(directives, res.choice);
        if (chosenIdx < 0) chosenIdx = candidate;
        boolean keptIncumbent = incumbent != null && incumbent.equals(res.choice) && !res.switched;
        double momentumBonus = keptIncumbent ? Math.max(0.0, incScore - incRaw) : 0.0;
        String note = "randomTopK=" + topK + " personality=" + personality.name()
                + " momentumFactor=" + String.format(Locale.ROOT, "%.2f", momentum)
                + (keptIncumbent ? " incumbent" : " challenger")
                + (emergency ? " emergency" : "");
        return new Beat(res.choice, chosenIdx, finite(adjusted[chosenIdx]),
                finite(rawScores[chosenIdx]), personality.weightForTeam(res.choice), 0.0, 0.0, 0.0,
                momentum, momentumBonus, margin, res.switched, res.locked, res.heldTicks, note);
    }

    /**
     * Layer 1 (Individual AI) selection over TacticalFocus.ALL.
     */
    public Beat selectIndividual(String[] focuses, double[] rawScores, float[] targetX, float[] targetY,
                                  boolean[] hasTarget, float baseX, float baseY, double stalematePressure,
                                  long tick, boolean emergency) {
        if (focuses == null || rawScores == null || focuses.length == 0) {
            return new Beat("", -1, 0, 0, 1, 0, 0, 0, 1.0, 0.0, 0.0,
                    false, false, 0, "no candidates");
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
        ScoringConfig scoring = ScoringConfig.get();
        double momentum = FeatureFlags.momentumModifier() ? scoring.momentumMultiplier : 1.0;
        double margin = FeatureFlags.replaceFixedSwitchGap()
                ? scoring.effectiveSwitchMargin(cfg.archSwitchMargin) : cfg.archSwitchMargin;
        int topK = topK();
        int candidate = randomizer.pickTop(tieBroken(adjusted, focuses), topK);
        String candidateName = focuses[candidate];
        String incumbent = individualLock.current();
        double incRaw = incumbent == null ? Double.NEGATIVE_INFINITY
                : scoreOf(focuses, adjusted, incumbent);
        double incScore = incumbent == null ? Double.NEGATIVE_INFINITY
                : DecisionScoring.applyMomentum(incRaw, momentum);
        boolean releaseHold = incumbent != null
                && rwcommander.Layer1Controller.HOLD.equals(Layer1Controller.suggestedOption(incumbent))
                && !rwcommander.Layer1Controller.HOLD.equals(Layer1Controller.suggestedOption(candidateName));
        HysteresisLock.Result<String> res = individualLock.choose(candidateName, adjusted[candidate], incScore,
                tick, System.currentTimeMillis(), cfg.archIndividualLockTicks, margin,
                emergency, releaseHold);
        int chosenIdx = indexOf(focuses, res.choice);
        if (chosenIdx < 0) chosenIdx = candidate;
        boolean keptIncumbent = incumbent != null && incumbent.equals(res.choice) && !res.switched;
        double momentumBonus = keptIncumbent ? Math.max(0.0, incScore - incRaw) : 0.0;
        String note = "randomTopK=" + topK + " personality=" + personality.name()
                + " superThreat=" + String.format(Locale.ROOT, "%.2f", superThreat)
                + " stalemate=" + String.format(Locale.ROOT, "%.2f", stale)
                + " momentumFactor=" + String.format(Locale.ROOT, "%.2f", momentum)
                + (keptIncumbent ? " incumbent" : " challenger")
                + (releaseHold ? " holdRelease" : "")
                + (emergency ? " emergency" : "");
        return new Beat(res.choice, chosenIdx, adjusted[chosenIdx], finite(rawScores[chosenIdx]),
                personality.weightForFocus(res.choice), penalties[chosenIdx], superBias[chosenIdx],
                staleBias[chosenIdx], momentum, momentumBonus, margin, res.switched, res.locked,
                res.heldTicks, note);
    }

    /**
     * Deterministic tie-breaking for equal scores: the lexicographically smaller action name
     * wins exact ties (matching {@link DecisionScoring#deterministicWinner}), never hash order.
     */
    private static double[] tieBroken(double[] scores, String[] names) {
        if (scores == null) return null;
        double[] out = scores.clone();
        if (!FeatureFlags.deterministicTieBreak()) return out;
        int n = out.length;
        for (int i = 0; i < n; i++) {
            if (Double.isNaN(out[i]) || Double.isInfinite(out[i])) continue;
            String ni = names != null && i < names.length && names[i] != null ? names[i] : "";
            int rank = 0;
            for (int j = 0; j < n; j++) {
                if (i == j) continue;
                String nj = names != null && j < names.length && names[j] != null ? names[j] : "";
                if (nj.compareTo(ni) < 0) rank++;
            }
            out[i] += (n - rank) * 1e-14;
        }
        return out;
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
