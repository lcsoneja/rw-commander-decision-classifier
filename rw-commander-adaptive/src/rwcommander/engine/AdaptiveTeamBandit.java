package rwcommander.engine;

import java.util.Locale;
import java.util.Random;
import rwcommander.CommanderConfig;
import rwcommander.DecisionJournal;
import rwcommander.ObservationSnapshot;

/**
 * Local, no-training team-layer bandit for the adaptive commander candidate.
 *
 * It only biases the five utilities already produced by the 0.1.0 team layer:
 *   finalScores[a] = baselineScores[a] + adaptiveScale * clip(sample_a, -1, 1)
 *
 * Does not touch fog, visibility, map logic, or the game engine.
 * When adaptiveEnabled=false, Layer2Controller never calls this class and the
 * 0.1.0 path is unchanged.
 */
public final class AdaptiveTeamBandit {
    public static final int ARM_COUNT = TeamDirective.ALL.length;
    public static final double UCB_C = 0.5;
    private static final long MATCH_SEED_SALT = 0xD1B54A32D192ED03L;
    private static final long ARM_SEED_SALT = 0x9E3779B97F4A7C15L;

    private final CommanderConfig cfg;
    private final String algorithm;
    private final double scale;
    private final double priorSd;
    private final double obsSd;
    private final double discount;
    private final int maxConsecutiveFaults;

    private Random random;
    private double[] mean = new double[ARM_COUNT];
    private double[] variance = new double[ARM_COUNT];
    private int[] n = new int[ARM_COUNT];
    private int totalUpdates = 0;
    private int consecutiveFaults = 0;
    private boolean disabledForMatch = false;
    private String disabledReason = "";
    private boolean initialized = false;

    private int decideCalls = 0;
    private int freeDecisions = 0;
    private int forcedDecisions = 0;
    private int fallbacks = 0;
    private int skipEmergency = 0;
    private int skipPivot = 0;
    private int skipFollower = 0;
    private int skipDisabled = 0;
    private int recordSeq = 0;
    private int rngDraws = 0;
    private double cumulativeReward = 0.0;
    private boolean finished = false;

    private boolean pending = false;
    private int pendingArm = -1;
    private double pendingPhi = Double.NaN;
    private long pendingTick = -1L;
    private String lastChosen = "";
    private double lastPhi = 0.0;

    public AdaptiveTeamBandit(CommanderConfig commanderConfig) {
        this.cfg = commanderConfig == null ? new CommanderConfig() : commanderConfig;
        String alg = this.cfg.adaptiveAlgorithm == null ? "thompson" : this.cfg.adaptiveAlgorithm.trim().toLowerCase(Locale.ROOT);
        if (!"ucb".equals(alg)) {
            alg = "thompson";
        }
        this.algorithm = alg;
        this.scale = clampFinite(this.cfg.adaptiveScale, 0.0, 1.0, 0.15);
        this.priorSd = Math.max(0.01, finiteOr(this.cfg.adaptivePriorSd, 0.5));
        this.obsSd = Math.max(0.01, finiteOr(this.cfg.adaptiveObsSd, 0.5));
        this.discount = clampFinite(this.cfg.adaptiveDiscount, 0.0, 1.0, 0.98);
        this.maxConsecutiveFaults = Math.max(1, this.cfg.adaptiveMaxConsecutiveFaults);
        this.reset();
    }

    private static double finiteOr(double value, double fallback) {
        return Double.isFinite(value) ? value : fallback;
    }

    private static double clampFinite(double value, double lo, double hi, double fallback) {
        if (!Double.isFinite(value)) {
            return fallback;
        }
        return Math.max(lo, Math.min(hi, value));
    }

    public static double clamp01(double value) {
        if (!Double.isFinite(value)) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(1.0, value));
    }

    public boolean isEnabled() {
        return this.cfg != null && this.cfg.adaptiveEnabled;
    }

    public boolean isDisabledForMatch() {
        return this.disabledForMatch;
    }

    public String disabledReason() {
        return this.disabledReason;
    }

    public int updates() {
        return this.totalUpdates;
    }

    public int fallbacks() {
        return this.fallbacks;
    }

    public int consecutiveFaults() {
        return this.consecutiveFaults;
    }

    public int rngDraws() {
        return this.rngDraws;
    }

    public int armN(int arm) {
        return arm >= 0 && arm < ARM_COUNT ? this.n[arm] : 0;
    }

    public double armMean(int arm) {
        return arm >= 0 && arm < ARM_COUNT ? this.mean[arm] : 0.0;
    }

    public double armVariance(int arm) {
        return arm >= 0 && arm < ARM_COUNT ? this.variance[arm] : 0.0;
    }

    public double cumulativeReward() {
        return this.cumulativeReward;
    }

    public String algorithm() {
        return this.algorithm;
    }

    public synchronized void reset() {
        boolean resetPosterior = this.cfg == null || this.cfg.adaptiveResetPerMatch || !this.initialized;
        if (resetPosterior) {
            this.mean = new double[ARM_COUNT];
            this.variance = new double[ARM_COUNT];
            this.n = new int[ARM_COUNT];
            for (int i = 0; i < ARM_COUNT; i++) {
                this.variance[i] = this.priorSd * this.priorSd;
            }
            this.totalUpdates = 0;
        }
        this.consecutiveFaults = 0;
        this.disabledForMatch = false;
        this.disabledReason = "";
        this.decideCalls = 0;
        this.freeDecisions = 0;
        this.forcedDecisions = 0;
        this.fallbacks = 0;
        this.skipEmergency = 0;
        this.skipPivot = 0;
        this.skipFollower = 0;
        this.skipDisabled = 0;
        this.recordSeq = 0;
        this.rngDraws = 0;
        this.cumulativeReward = 0.0;
        this.finished = false;
        this.pending = false;
        this.pendingArm = -1;
        this.pendingPhi = Double.NaN;
        this.pendingTick = -1L;
        this.lastChosen = "";
        this.lastPhi = 0.0;
        long team = this.cfg == null ? 1L : (long) this.cfg.targetTeam;
        long matchSeed = this.cfg == null ? 20261226L : this.cfg.archRandomSeed;
        long seed = matchSeed ^ (team * ARM_SEED_SALT) ^ MATCH_SEED_SALT;
        this.random = new Random(seed);
        this.initialized = true;
    }

    /**
     * Team-level fognote: only uses fields already present in ObservationSnapshot
     * (own units, base HP from observation, explored tiles, own buildings).
     */
    public static double phi(ObservationSnapshot snapshot, double baseHpFraction) {
        if (snapshot == null) {
            return 0.0;
        }
        double power = clamp01(snapshot.ownCombatPower() / 300.0);
        double hp = clamp01(baseHpFraction);
        double explored = exploredFraction(snapshot.explored);
        int buildings = 0;
        try {
            buildings = snapshot.ownBuildings().size();
        } catch (Throwable ignored) {
            buildings = 0;
        }
        double b = clamp01(buildings / 10.0);
        return 0.45 * power + 0.25 * hp + 0.20 * explored + 0.10 * b;
    }

    private static double exploredFraction(boolean[][] explored) {
        if (explored == null || explored.length == 0) {
            return 0.0;
        }
        long total = 0L;
        long seen = 0L;
        for (int i = 0; i < explored.length; i++) {
            boolean[] row = explored[i];
            if (row == null) {
                continue;
            }
            total += row.length;
            for (int j = 0; j < row.length; j++) {
                if (row[j]) {
                    seen++;
                }
            }
        }
        return total <= 0L ? 0.0 : (double) seen / (double) total;
    }

    public synchronized Result prepare(String matchId, double[] baselineScores, long tick, double phi,
                                        boolean emergency, boolean catastrophicPivot,
                                        boolean follower, boolean shareTeamStrategy,
                                        int leaderTeam) {
        this.decideCalls++;
        if (!this.isEnabled()) {
            return this.noOpResult(matchId, baselineScores, tick, phi, leaderTeam, shareTeamStrategy,
                    "disabled");
        }
        if (baselineScores == null || baselineScores.length != ARM_COUNT) {
            return this.exceptionResult(matchId, baselineScores, tick, phi, leaderTeam, shareTeamStrategy,
                    "score_length_mismatch");
        }
        String match = matchId == null ? "" : matchId;
        String inForce = this.lastChosen;
        Result result = new Result();
        result.matchId = match;
        result.tick = tick;
        result.teamId = this.cfg.targetTeam;
        result.leaderTeam = leaderTeam;
        result.shareTeamStrategy = shareTeamStrategy;
        result.inForceArm = inForce;
        result.phi = phi;
        result.baselineScores = baselineScores.clone();
        result.sampledScores = new double[ARM_COUNT];
        result.bonuses = new double[ARM_COUNT];
        result.adaptedScores = baselineScores.clone();

        String freeReason;
        if (this.disabledForMatch) {
            freeReason = "disabled_after_faults";
        } else if (emergency) {
            freeReason = "emergency_override";
        } else if (catastrophicPivot) {
            freeReason = "catastrophic_pivot_override";
        } else if (shareTeamStrategy && follower) {
            freeReason = "shared_follower";
        } else {
            freeReason = "free";
        }
        result.freeReason = freeReason;

        if (!"free".equals(freeReason)) {
            this.forcedDecisions++;
            if ("disabled_after_faults".equals(freeReason)) {
                this.skipDisabled++;
            } else if ("emergency_override".equals(freeReason)) {
                this.skipEmergency++;
            } else if ("catastrophic_pivot_override".equals(freeReason)) {
                this.skipPivot++;
            } else if ("shared_follower".equals(freeReason)) {
                this.skipFollower++;
            }
            result.free = false;
            return result;
        }

        result.free = true;
        this.freeDecisions++;

        double fromPhi = Double.NaN;
        double toPhi = Double.NaN;
        double delta = Double.NaN;
        double terminalBonus = 0.0;
        boolean rewardApplied = false;
        if (this.pending) {
            fromPhi = this.pendingPhi;
            toPhi = phi;
            delta = phi - this.pendingPhi;
            if (!Double.isFinite(phi) || !Double.isFinite(delta)) {
                return this.faultWithReward(result, "reward_nonfinite", fromPhi, toPhi, delta);
            }
            this.updateArm(this.pendingArm, delta);
            this.cumulativeReward += delta;
            rewardApplied = true;
            this.pending = false;
        }

        int[] arms = new int[ARM_COUNT];
        for (int i = 0; i < ARM_COUNT; i++) {
            arms[i] = i;
        }
        for (int i = 0; i < ARM_COUNT; i++) {
            double raw = this.sampleRaw(i);
            if (!Double.isFinite(raw)) {
                return this.faultWithReward(result, "bonus_nonfinite", fromPhi, toPhi, delta);
            }
            double clipped = Math.max(-1.0, Math.min(1.0, raw));
            double bonus = this.scale * clipped;
            this.finalizeBonus(result, i, raw, bonus, baselineScores[i]);
        }
        this.consecutiveFaults = 0;
        this.lastPhi = phi;
        result.rewardApplied = rewardApplied;
        result.reward = rewardApplied ? delta : Double.NaN;
        result.fromPhi = fromPhi;
        result.toPhi = toPhi;
        result.delta = delta;
        result.terminalBonus = terminalBonus;
        return result;
    }

    private Result faultWithReward(Result result, String reason, double fromPhi, double toPhi, double delta) {
        this.pending = false;
        this.registerFault(reason);
        result.free = false;
        result.freeReason = "fault";
        result.fallback = true;
        result.fallbackReason = reason;
        result.bonuses = new double[ARM_COUNT];
        result.sampledScores = new double[ARM_COUNT];
        result.adaptedScores = result.baselineScores == null ? new double[ARM_COUNT]
                : result.baselineScores.clone();
        result.rewardApplied = false;
        result.reward = Double.NaN;
        result.fromPhi = fromPhi;
        result.toPhi = toPhi;
        result.delta = delta;
        result.terminalBonus = 0.0;
        return result;
    }

    private void finalizeBonus(Result result, int i, double raw, double bonus, double baseline) {
        result.sampledScores[i] = raw;
        result.bonuses[i] = bonus;
        result.adaptedScores[i] = baseline + bonus;
    }

    private double sampleRaw(int arm) {
        if ("ucb".equals(this.algorithm)) {
            double mean = this.mean[arm];
            double explore = UCB_C * Math.sqrt(Math.log(this.totalUpdates + 1.0) / (this.n[arm] + 1.0));
            return mean + explore;
        }
        double sd = Math.sqrt(Math.max(1e-12, this.variance[arm]));
        this.rngDraws++;
        return this.mean[arm] + this.random.nextGaussian() * sd;
    }

    private void updateArm(int arm, double reward) {
        if (arm < 0 || arm >= ARM_COUNT) {
            throw new IllegalArgumentException("invalid arm index: " + arm);
        }
        double obsPrecision = 1.0 / (this.obsSd * this.obsSd);
        double oldPrecision = 1.0 / Math.max(1e-12, this.variance[arm]);
        double newPrecision = this.discount * oldPrecision + obsPrecision;
        if (!(newPrecision > 0.0) || !Double.isFinite(newPrecision)) {
            throw new IllegalStateException("non-finite adaptive precision");
        }
        double newMean = (this.discount * oldPrecision * this.mean[arm] + obsPrecision * reward)
                / newPrecision;
        double newVariance = 1.0 / newPrecision;
        if (!Double.isFinite(newMean) || !Double.isFinite(newVariance)) {
            throw new IllegalStateException("non-finite adaptive posterior");
        }
        this.mean[arm] = newMean;
        this.variance[arm] = newVariance;
        this.n[arm] += 1;
        this.totalUpdates += 1;
    }

    private void registerFault(String reason) {
        this.fallbacks++;
        this.consecutiveFaults++;
        if (this.consecutiveFaults >= this.maxConsecutiveFaults && !this.disabledForMatch) {
            this.disabledForMatch = true;
            this.disabledReason = "max_consecutive_faults";
        }
    }

    public synchronized Result exceptionResult(String matchId, double[] baselineScores, long tick, double phi,
                                               int leaderTeam, boolean shareTeamStrategy,
                                               String reason) {
        this.registerFault(reason == null ? "exception" : reason);
        Result result = this.noOpResult(matchId, baselineScores, tick, phi, leaderTeam,
                shareTeamStrategy, "fault");
        result.free = false;
        result.fallback = true;
        result.fallbackReason = reason == null ? "exception" : reason;
        return result;
    }

    private Result noOpResult(String matchId, double[] baselineScores, long tick, double phi,
                               int leaderTeam, boolean shareTeamStrategy, String reason) {
        Result result = new Result();
        result.matchId = matchId == null ? "" : matchId;
        result.tick = tick;
        result.teamId = this.cfg == null ? 1 : this.cfg.targetTeam;
        result.leaderTeam = leaderTeam;
        result.shareTeamStrategy = shareTeamStrategy;
        result.inForceArm = this.lastChosen;
        result.phi = phi;
        result.free = false;
        result.freeReason = reason == null ? "" : reason;
        result.baselineScores = baselineScores == null ? new double[0] : baselineScores.clone();
        result.sampledScores = new double[ARM_COUNT];
        result.bonuses = new double[ARM_COUNT];
        result.adaptedScores = baselineScores == null ? new double[ARM_COUNT] : baselineScores.clone();
        result.reward = Double.NaN;
        return result;
    }

    public synchronized void completeDecision(Result result, DecisionJournal journal,
                                               String chosenBaseline, String chosenAdaptive,
                                               String effectiveDirective) {
        if (result == null) {
            return;
        }
        if (result.free && !result.fallback) {
            int idx = indexOf(TeamDirective.ALL, chosenAdaptive);
            if (idx < 0) {
                idx = indexOf(TeamDirective.ALL, effectiveDirective);
            }
            if (idx < 0) {
                idx = 0;
            }
            this.pending = true;
            this.pendingArm = idx;
            this.pendingPhi = result.phi;
            this.pendingTick = result.tick;
            this.lastChosen = TeamDirective.ALL[idx];
        }
        if (journal != null) {
            String record = result.fallback ? "adaptive_fallback" : "adaptive";
            String line = this.buildDecisionRecord(record, result, chosenBaseline, chosenAdaptive,
                    effectiveDirective);
            journal.appendAdaptiveRecord(line);
        }
    }

    private static int indexOf(String[] values, String needle) {
        if (values == null || needle == null) {
            return -1;
        }
        for (int i = 0; i < values.length; i++) {
            if (needle.equals(values[i])) {
                return i;
            }
        }
        return -1;
    }

    private String buildDecisionRecord(String record, Result result, String chosenBaseline,
                                        String chosenAdaptive, String effectiveDirective) {
        StringBuilder sb = new StringBuilder(2048);
        sb.append("{\"record\":").append(DecisionJournal.str(record));
        sb.append(",\"type\":").append(DecisionJournal.str(record));
        sb.append(",\"seq\":").append(++this.recordSeq);
        sb.append(",\"matchId\":").append(DecisionJournal.str(result.matchId));
        sb.append(",\"tick\":").append(result.tick);
        sb.append(",\"team\":").append(result.teamId);
        sb.append(",\"leaderTeam\":").append(result.leaderTeam);
        sb.append(",\"shareTeamStrategy\":").append(result.shareTeamStrategy);
        sb.append(",\"free\":").append(result.free);
        sb.append(",\"freeReason\":").append(DecisionJournal.str(result.freeReason));
        sb.append(",\"inForceArm\":").append(DecisionJournal.str(result.inForceArm));
        sb.append(",\"algorithm\":").append(DecisionJournal.str(this.algorithm));
        sb.append(",\"scale\":").append(DecisionJournal.num(this.scale));
        sb.append(",\"priorSd\":").append(DecisionJournal.num(this.priorSd));
        sb.append(",\"obsSd\":").append(DecisionJournal.num(this.obsSd));
        sb.append(",\"discount\":").append(DecisionJournal.num(this.discount));
        sb.append(",\"arms\":").append(jsonStrings(TeamDirective.ALL));
        sb.append(",\"baselineScores\":").append(jsonDoubles(result.baselineScores));
        sb.append(",\"sampledScores\":").append(jsonDoubles(result.sampledScores));
        sb.append(",\"bonuses\":").append(jsonDoubles(result.bonuses));
        sb.append(",\"adaptedScores\":").append(jsonDoubles(result.adaptedScores));
        sb.append(",\"chosenBaseline\":").append(DecisionJournal.str(chosenBaseline == null ? "" : chosenBaseline));
        sb.append(",\"chosenAdaptive\":").append(DecisionJournal.str(chosenAdaptive == null ? "" : chosenAdaptive));
        sb.append(",\"effectiveDirective\":").append(DecisionJournal.str(effectiveDirective == null ? "" : effectiveDirective));
        sb.append(",\"fallback\":").append(result.fallback);
        sb.append(",\"fallbackReason\":").append(DecisionJournal.str(result.fallbackReason == null ? "" : result.fallbackReason));
        sb.append(",\"reward\":");
        if (result.rewardApplied && Double.isFinite(result.reward)) {
            sb.append(DecisionJournal.num(result.reward));
        } else {
            sb.append("null");
        }
        sb.append(",\"rewardComponents\":{\"fromPhi\":").append(DecisionJournal.num(result.fromPhi));
        sb.append(",\"toPhi\":").append(DecisionJournal.num(result.toPhi));
        sb.append(",\"delta\":").append(DecisionJournal.num(result.delta));
        sb.append(",\"terminalBonus\":").append(DecisionJournal.num(result.terminalBonus));
        sb.append(",\"applied\":").append(result.rewardApplied).append("}");
        sb.append(",\"updates\":").append(this.totalUpdates);
        sb.append(",\"n\":").append(jsonInts(this.n));
        sb.append(",\"mean\":").append(jsonDoubles(this.mean));
        sb.append(",\"variance\":").append(jsonDoubles(this.variance));
        sb.append(",\"cumulativeReward\":").append(DecisionJournal.num(this.cumulativeReward));
        sb.append(",\"fallbacks\":").append(this.fallbacks);
        sb.append(",\"consecutiveFaults\":").append(this.consecutiveFaults);
        sb.append(",\"disabledForMatch\":").append(this.disabledForMatch);
        sb.append(",\"disabledReason\":").append(DecisionJournal.str(this.disabledReason));
        sb.append("}");
        return sb.toString();
    }

    public synchronized void finishMatch(ObservationSnapshot observationSnapshot, boolean terminal,
                                          boolean defeated, DecisionJournal journal) {
        if (!this.isEnabled() || this.finished) {
            return;
        }
        this.finished = true;
        double terminalFromPhi = Double.NaN;
        double terminalToPhi = Double.NaN;
        double terminalDelta = Double.NaN;
        double terminalBonus = 0.0;
        boolean terminalRewardApplied = false;
        if (this.pending) {
            terminalFromPhi = this.pendingPhi;
            terminalToPhi = observationSnapshot == null ? this.pendingPhi
                    : phi(observationSnapshot, defeated ? 0.0 : 1.0);
            terminalBonus = terminal ? (defeated ? -1.0 : 1.0) : 0.0;
            terminalDelta = terminalToPhi - terminalFromPhi + terminalBonus;
            if (Double.isFinite(terminalDelta)) {
                try {
                    this.updateArm(this.pendingArm, terminalDelta);
                    this.cumulativeReward += terminalDelta;
                    terminalRewardApplied = true;
                } catch (Throwable t) {
                    this.registerFault("terminal_update_failed");
                }
            } else {
                this.registerFault("terminal_reward_nonfinite");
            }
            this.pending = false;
        }
        String outcome;
        if (terminal && defeated) {
            outcome = "loss";
        } else if (terminal && !defeated) {
            outcome = "win";
        } else if (defeated) {
            outcome = "loss";
        } else {
            outcome = "unknown";
        }
        StringBuilder sb = new StringBuilder(2048);
        sb.append("{\"record\":\"adaptive_summary\",\"type\":\"adaptive_summary\"");
        sb.append(",\"matchId\":").append(DecisionJournal.str(observationSnapshot == null ? "" : observationSnapshot.matchId));
        sb.append(",\"team\":").append(this.cfg == null ? 1 : this.cfg.targetTeam);
        sb.append(",\"outcome\":").append(DecisionJournal.str(outcome));
        sb.append(",\"terminal\":").append(terminal);
        sb.append(",\"defeated\":").append(defeated);
        sb.append(",\"algorithm\":").append(DecisionJournal.str(this.algorithm));
        sb.append(",\"arms\":").append(jsonStrings(TeamDirective.ALL));
        sb.append(",\"n\":").append(jsonInts(this.n));
        sb.append(",\"mean\":").append(jsonDoubles(this.mean));
        sb.append(",\"variance\":").append(jsonDoubles(this.variance));
        sb.append(",\"decideCalls\":").append(this.decideCalls);
        sb.append(",\"freeDecisions\":").append(this.freeDecisions);
        sb.append(",\"forcedDecisions\":").append(this.forcedDecisions);
        sb.append(",\"updates\":").append(this.totalUpdates);
        sb.append(",\"fallbacks\":").append(this.fallbacks);
        sb.append(",\"skipEmergency\":").append(this.skipEmergency);
        sb.append(",\"skipPivot\":").append(this.skipPivot);
        sb.append(",\"skipFollower\":").append(this.skipFollower);
        sb.append(",\"skipDisabled\":").append(this.skipDisabled);
        sb.append(",\"disabledForMatch\":").append(this.disabledForMatch);
        sb.append(",\"disabledReason\":").append(DecisionJournal.str(this.disabledReason));
        sb.append(",\"cumulativeReward\":").append(DecisionJournal.num(this.cumulativeReward));
        sb.append(",\"meanReward\":").append(DecisionJournal.num(this.totalUpdates > 0
                ? this.cumulativeReward / this.totalUpdates : 0.0));
        sb.append(",\"lastPhi\":").append(DecisionJournal.num(this.lastPhi));
        sb.append(",\"terminalRewardApplied\":").append(terminalRewardApplied);
        sb.append(",\"terminalFromPhi\":").append(DecisionJournal.num(terminalFromPhi));
        sb.append(",\"terminalToPhi\":").append(DecisionJournal.num(terminalToPhi));
        sb.append(",\"terminalBonus\":").append(DecisionJournal.num(terminalBonus));
        sb.append(",\"terminalReward\":").append(DecisionJournal.num(terminalDelta));
        sb.append("}");
        if (journal != null) {
            journal.appendAdaptiveRecord(sb.toString());
        }
    }

    private static String jsonStrings(String[] values) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(DecisionJournal.str(values[i]));
        }
        return sb.append("]").toString();
    }

    private static String jsonInts(int[] values) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(values[i]);
        }
        return sb.append("]").toString();
    }

    private static String jsonDoubles(double[] values) {
        StringBuilder sb = new StringBuilder("[");
        if (values != null) {
            for (int i = 0; i < values.length; i++) {
                if (i > 0) {
                    sb.append(",");
                }
                sb.append(DecisionJournal.num(values[i]));
            }
        }
        return sb.append("]").toString();
    }

    public static final class Result {
        public String matchId = "";
        public long tick;
        public int teamId = 1;
        public int leaderTeam = -1;
        public boolean shareTeamStrategy;
        public String inForceArm = "";
        public double phi = Double.NaN;
        public boolean free;
        public String freeReason = "";
        public boolean fallback;
        public String fallbackReason = "";
        public double[] baselineScores = new double[0];
        public double[] sampledScores = new double[ARM_COUNT];
        public double[] bonuses = new double[ARM_COUNT];
        public double[] adaptedScores = new double[0];
        public boolean rewardApplied;
        public double reward = Double.NaN;
        public double fromPhi = Double.NaN;
        public double toPhi = Double.NaN;
        public double delta = Double.NaN;
        public double terminalBonus = 0.0;
        public String chosenBaseline = "";
        public String chosenAdaptive = "";
    }
}
