package rwcommander;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;

/**
 * Runs the local ONNX NLI classifier on a background daemon thread for two layers:
 * Layer 1 = Single AI Control (unit-level tactical control),
 * Layer 2 = Team Commander (team-level strategy, informed by Layer 1's stance).
 * Abstains when unsure, falls back to deterministic rules, and trips to rules-only after
 * repeated errors. Weights are frozen: only thresholds change.
 */
public final class DecisionEngine {
    private static final String[] RULE_PRIORITY = {
            Layer1Controller.DEFEND, Layer1Controller.REGROUP, Layer1Controller.ENGAGE,
            Layer1Controller.SCOUT, Layer1Controller.HOLD,
            OptionGenerator.DEFEND, OptionGenerator.RETREAT, OptionGenerator.EXPAND,
            OptionGenerator.PRODUCE, OptionGenerator.ATTACK, OptionGenerator.SCOUT, OptionGenerator.HOLD
    };
    private static final int CACHE_LIMIT = 256;

    /** Final order authorities written to the journal. */
    public static final String AUTHORITY_ARCHITECTURE = "architecture";
    public static final String AUTHORITY_EMERGENCY = "architecture-emergency";
    public static final String AUTHORITY_NLI = "nli";
    public static final String AUTHORITY_RULES = "rules";

    /** Result of resolving the modular architecture/emergency authority for one layer. */
    public static final class AuthorityChoice {
        public final String optionId;
        public final String authority;
        public final String reason;

        public AuthorityChoice(String optionId, String authority, String reason) {
            this.optionId = optionId == null ? "" : optionId;
            this.authority = authority == null ? "" : authority;
            this.reason = reason == null ? "" : reason;
        }
    }

    public static final class Job {
        public final ObservationSnapshot snap;
        public final List<DecisionOption> options;       // Layer 2: Team Commander
        public final List<DecisionOption> layer1Options; // Layer 1: Single AI Control
        public final boolean baseUnderAttack;
        public final long startNanos;
        public final long deadlineNanos;
        /** Optional first-preference option id produced by the modular architecture focus layer. */
        public final String focusHint;
        public final String layer1FocusHint;
        public Future<DecisionJournal.Outcome> future;
        public volatile boolean finished;
        public volatile DecisionJournal.Outcome layer1Outcome;

        Job(ObservationSnapshot snap, List<DecisionOption> layer1Options, List<DecisionOption> options,
            boolean baseUnderAttack, long startNanos, long deadlineNanos) {
            this(snap, layer1Options, options, baseUnderAttack, startNanos, deadlineNanos, "", "");
        }

        Job(ObservationSnapshot snap, List<DecisionOption> layer1Options, List<DecisionOption> options,
            boolean baseUnderAttack, long startNanos, long deadlineNanos, String focusHint) {
            this(snap, layer1Options, options, baseUnderAttack, startNanos, deadlineNanos, focusHint, "");
        }

        Job(ObservationSnapshot snap, List<DecisionOption> layer1Options, List<DecisionOption> options,
            boolean baseUnderAttack, long startNanos, long deadlineNanos, String focusHint, String layer1FocusHint) {
            this.snap = snap;
            this.layer1Options = layer1Options == null ? new java.util.ArrayList<>() : layer1Options;
            this.options = options;
            this.baseUnderAttack = baseUnderAttack;
            this.startNanos = startNanos;
            this.deadlineNanos = deadlineNanos;
            this.focusHint = focusHint == null ? "" : focusHint;
            this.layer1FocusHint = layer1FocusHint == null ? "" : layer1FocusHint;
        }
    }

    private final CommanderConfig cfg;
    private final ExecutorService executor;
    private final Map<String, float[]> cache = java.util.Collections.synchronizedMap(new LinkedHashMap<String, float[]>(CACHE_LIMIT, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, float[]> eldest) {
            return size() > CACHE_LIMIT;
        }
    });
    private OnnxNliClassifier classifier;
    private String modelSource = "";
    private long modelBytes = 0;
    private String unavailableReason = "not loaded";
    private volatile boolean rulesOnlyForever;
    private int consecutiveErrors = 0;
    private boolean forcedOnceUsed = false;
    private String lastClassifierError = "";

    public DecisionEngine(CommanderConfig cfg) {
        this.cfg = cfg;
        ThreadFactory tf = new ThreadFactory() {
            @Override
            public Thread newThread(Runnable r) {
                Thread t = new Thread(r, "rw-commander-inference");
                t.setDaemon(true);
                return t;
            }
        };
        this.executor = Executors.newSingleThreadExecutor(tf);
    }

    public void setClassifier(OnnxNliClassifier classifier, String source, long bytes) {
        this.classifier = classifier;
        this.modelSource = source == null ? "" : source;
        this.modelBytes = bytes;
        this.unavailableReason = "";
    }

    public void setUnavailable(String reason) {
        this.classifier = null;
        this.unavailableReason = reason == null ? "unknown" : reason;
    }

    public boolean classifierReady() {
        return classifier != null && cfg.useClassifier && !rulesOnlyForever;
    }

    public boolean rulesOnlyForever() {
        return rulesOnlyForever;
    }

    public String unavailableReason() {
        return unavailableReason;
    }

    public String modelSource() {
        return modelSource;
    }

    public long modelBytes() {
        return modelBytes;
    }

    public int consecutiveErrors() {
        return consecutiveErrors;
    }

    public String lastClassifierError() {
        return lastClassifierError;
    }

    public void shutdown() {
        try { executor.shutdownNow(); } catch (Throwable ignored) { }
        if (classifier != null) classifier.close();
    }

    public Job startLayered(ObservationSnapshot snap, List<DecisionOption> layer1Options,
                              List<DecisionOption> layer2Options, boolean baseUnderAttack) {
        return startLayered(snap, layer1Options, layer2Options, baseUnderAttack, "");
    }

    public Job startLayered(ObservationSnapshot snap, List<DecisionOption> layer1Options,
                              List<DecisionOption> layer2Options, boolean baseUnderAttack, String focusHint) {
        return startLayered(snap, layer1Options, layer2Options, baseUnderAttack, focusHint, "");
    }

    public Job startLayered(ObservationSnapshot snap, List<DecisionOption> layer1Options,
                              List<DecisionOption> layer2Options, boolean baseUnderAttack, String focusHint,
                              String layer1FocusHint) {
        long start = System.nanoTime();
        long deadline = start + Math.max(50, cfg.inferenceTimeoutMs) * 1_000_000L;
        final Job job = new Job(snap, layer1Options, layer2Options, baseUnderAttack, start, deadline,
                focusHint, layer1FocusHint);
        job.future = executor.submit(() -> {
            DecisionJournal.Outcome out = classify(job);
            job.finished = true;
            return out;
        });
        return job;
    }

    /**
     * Synchronous classifier call used by the modular architecture layer for focus scoring.
     * Returns null when the classifier is disabled/unavailable or inference fails.
     */
    public float[] scoreFocus(String premise, String hypothesis) {
        if (classifier == null || !cfg.useClassifier || rulesOnlyForever) return null;
        try {
            String key = cacheKey(premise, hypothesis);
            float[] hit = cache.get(key);
            if (hit != null) return hit;
            float[] probs;
            synchronized (classifier) {
                probs = classifier.score(premise, hypothesis);
            }
            cache.put(key, probs);
            return probs;
        } catch (Throwable t) {
            lastClassifierError = String.valueOf(t);
            return null;
        }
    }

    /** Backward-compatible single-layer entry point. */
    public Job start(ObservationSnapshot snap, List<DecisionOption> options, boolean baseUnderAttack) {
        return startLayered(snap, new java.util.ArrayList<>(), options, baseUnderAttack);
    }

    private DecisionJournal.Outcome classify(Job job) {
        String gate = gateReason();
        if (gate != null) {
            DecisionJournal.Outcome l1 = rulesOutcome(job, job.layer1Options, DecisionJournal.LAYER_1, gate, job.layer1FocusHint);
            job.layer1Outcome = l1;
            DecisionJournal.Outcome l2 = rulesOutcome(job, job.options, DecisionJournal.LAYER_2, gate, job.focusHint);
            l2.baseUnderAttack = job.baseUnderAttack;
            return l2;
        }
        String premise1 = job.snap.summaryText == null ? "" : job.snap.summaryText;
        DecisionJournal.Outcome l1;
        try {
            l1 = scoreAndChoose(job, job.layer1Options, premise1, DecisionJournal.LAYER_1);
        } catch (Throwable t) {
            l1 = errorOutcome(job, job.layer1Options, DecisionJournal.LAYER_1, t, job.startNanos);
            l1.baseUnderAttack = job.baseUnderAttack;
            job.layer1Outcome = l1;
            // Whole cycle counts as one inference failure; Layer 2 falls back to rules.
            DecisionJournal.Outcome l2 = rulesOutcome(job, job.options, DecisionJournal.LAYER_2, "layer 1 failed: " + l1.fallbackReason, job.focusHint);
            l2.baseUnderAttack = job.baseUnderAttack;
            l2.mode = "fallback-error";
            l2.fallbackReason = l1.fallbackReason;
            l2.classifierNote = l1.classifierNote;
            l2.classifierLatencyMs = (System.nanoTime() - job.startNanos) / 1_000_000.0;
            return l2;
        }
        l1.baseUnderAttack = job.baseUnderAttack;
        job.layer1Outcome = l1;

        String premise2 = premise1 + "\nLayer 1 single-AI control stance: " + l1.chosenId + ".";
        try {
            DecisionJournal.Outcome l2 = scoreAndChoose(job, job.options, premise2, DecisionJournal.LAYER_2);
            l2.baseUnderAttack = job.baseUnderAttack;
            return l2;
        } catch (Throwable t) {
            DecisionJournal.Outcome l2 = errorOutcome(job, job.options, DecisionJournal.LAYER_2, t, job.startNanos);
            l2.baseUnderAttack = job.baseUnderAttack;
            return l2;
        }
    }

    private String gateReason() {
        if (!cfg.useClassifier) return "classifier disabled in configuration";
        if (classifier == null) return "classifier unavailable: " + unavailableReason;
        if (rulesOnlyForever) {
            return "rules-only for rest of match after " + cfg.maxConsecutiveInferErrors + " consecutive inference failures";
        }
        return null;
    }

    private DecisionJournal.Outcome rulesOutcome(Job job, List<DecisionOption> options, String layer,
                                                  String reason, String focusHint) {
        DecisionJournal.Outcome out = new DecisionJournal.Outcome();
        out.layer = layer;
        out.mode = "rules-only";
        out.fallbackReason = reason;
        out.architectureHint = focusHint == null ? "" : focusHint;
        out.legalOptions = countLegal(options);
        out.rulesChoice = chooseByRules(options);
        AuthorityChoice authority = resolveAuthority(options, out.architectureHint,
                job != null && job.baseUnderAttack, layer);
        if (authority != null) {
            out.authority = authority.authority;
            out.authorityReason = authority.reason;
            out.chosenId = authority.optionId;
        } else {
            out.authority = AUTHORITY_RULES;
            out.chosenId = chooseByRules(options, focusHint);
        }
        out.executedId = out.chosenId;
        return out;
    }

    private DecisionJournal.Outcome errorOutcome(Job job, List<DecisionOption> options, String layer,
                                                  Throwable t, long layerStartNanos) {
        lastClassifierError = String.valueOf(t);
        consecutiveErrors++;
        String msg = "inference error: " + t;
        if (consecutiveErrors >= cfg.maxConsecutiveInferErrors) {
            rulesOnlyForever = true;
            msg += " (" + consecutiveErrors + " consecutive failures: switching to rules-only for the rest of the match)";
        }
        DecisionJournal.Outcome out = new DecisionJournal.Outcome();
        out.layer = layer;
        out.mode = "fallback-error";
        out.fallbackReason = msg;
        out.classifierNote = msg;
        out.classifierLatencyMs = (System.nanoTime() - layerStartNanos) / 1_000_000.0;
        out.legalOptions = countLegal(options);
        out.rulesChoice = chooseByRules(options);
        String hint = job == null ? ""
                : (DecisionJournal.LAYER_1.equals(layer) ? job.layer1FocusHint : job.focusHint);
        out.architectureHint = hint == null ? "" : hint;
        AuthorityChoice authority = resolveAuthority(options, out.architectureHint,
                job != null && job.baseUnderAttack, layer);
        if (authority != null) {
            out.authority = authority.authority;
            out.authorityReason = authority.reason;
            out.chosenId = authority.optionId;
        } else {
            out.authority = AUTHORITY_RULES;
            out.chosenId = out.rulesChoice;
        }
        out.executedId = out.chosenId;
        return out;
    }

    private DecisionJournal.Outcome scoreAndChoose(Job job, List<DecisionOption> options,
                                                    String premise, String layer) throws Exception {
        DecisionJournal.Outcome out = new DecisionJournal.Outcome();
        out.layer = layer;
        long layerStart = System.nanoTime();
        boolean allCached = true;
        int scored = 0;
        for (DecisionOption o : options) {
            if (!o.canBeChosen()) continue;
            String key = cacheKey(premise, o.hypothesis);
            float[] probs = cache.get(key);
            boolean cacheHit = probs != null;
            long t0 = System.nanoTime();
            if (!cacheHit) {
                maybeThrowForcedError();
                synchronized (classifier) {
                    probs = classifier.score(premise, o.hypothesis);
                }
                cache.put(key, probs);
                allCached = false;
            }
            long t1 = System.nanoTime();
            o.entailment = probs[0];
            o.neutral = probs[1];
            o.contradiction = probs[2];
            o.score = probs[0] - probs[2];
            o.latencyMs = (t1 - t0) / 1_000_000.0;
            o.cacheHit = cacheHit;
            o.classifierNote = cacheHit ? "cache" : "onnx";
            scored++;
        }
        out.mode = "onnx";
        out.cacheHit = allCached && scored > 0;
        out.classifierLatencyMs = (System.nanoTime() - layerStart) / 1_000_000.0;
        out.legalOptions = countLegal(options);
        out.rulesChoice = chooseByRules(options);
        consecutiveErrors = 0;
        lastClassifierError = "";

        DecisionOption best = null;
        DecisionOption second = null;
        for (DecisionOption o : options) {
            if (!o.canBeChosen() || o.entailment < 0) continue;
            if (best == null || o.score > best.score || (o.score == best.score && o.entailment > best.entailment)) {
                second = best;
                best = o;
            } else if (second == null || o.score > second.score
                    || (o.score == second.score && o.entailment > second.entailment)) {
                second = o;
            }
        }
        if (best == null) {
            out.abstained = true;
            out.abstainReason = "no scorable legal option";
            out.fallbackReason = "abstain: no scorable legal option";
            out.nliChoice = "";
            out.chosenId = out.rulesChoice;
        } else {
            out.nliChoice = best.id;
            out.entailProb = best.entailment;
            out.neutralProb = best.neutral;
            out.contraProb = best.contradiction;
            out.margin = second == null ? 1.0f : (float) (best.score - second.score);
            out.evidence = best.id + ": entailment=" + fmt(best.entailment) + " neutral=" + fmt(best.neutral)
                    + " contradiction=" + fmt(best.contradiction) + " score=" + fmt((float) best.score);
            float margin = second == null ? Float.MAX_VALUE : (float) (best.score - second.score);
            if (best.entailment < cfg.abstainMinProb) {
                out.abstained = true;
                out.abstainReason = "best entailment " + fmt(best.entailment) + " < abstainMinProb " + fmt(cfg.abstainMinProb);
                out.fallbackReason = "abstain: " + out.abstainReason;
                out.chosenId = out.rulesChoice;
            } else if (margin < cfg.abstainMargin) {
                out.abstained = true;
                out.abstainReason = "margin " + fmt(margin) + " < abstainMargin " + fmt(cfg.abstainMargin);
                out.fallbackReason = "abstain: " + out.abstainReason;
                out.chosenId = out.rulesChoice;
            } else {
                out.chosenId = best.id;
                out.classifierDecided = true;
            }
        }

        // The modular architecture is authoritative whenever it has a focus for this layer.
        // NLI stays advisory; base-under-attack emergency cannot be overridden.
        String hint = DecisionJournal.LAYER_1.equals(layer) ? job.layer1FocusHint : job.focusHint;
        out.architectureHint = hint == null ? "" : hint;
        AuthorityChoice authority = resolveAuthority(options, out.architectureHint,
                job.baseUnderAttack, layer);
        if (authority != null) {
            String nli = out.nliChoice.isEmpty() ? "none" : out.nliChoice;
            out.authority = authority.authority;
            out.authorityReason = authority.reason
                    + (nli.equals(authority.optionId) ? "" : "; NLI advisory=" + nli);
            out.chosenId = authority.optionId;
            out.evidence = appendEvidence(out.evidence,
                    "authority=" + out.authority + " reason=" + out.authorityReason);
        } else if (out.classifierDecided) {
            out.authority = AUTHORITY_NLI;
            out.authorityReason = "no architecture focus hint; NLI fallback";
        } else {
            out.authority = AUTHORITY_RULES;
            out.authorityReason = "no architecture focus hint; rules fallback";
        }
        return out;
    }

    /** Called by the game thread when a job exceeded the inference timeout. */
    public DecisionJournal.Outcome timeoutOutcome(Job job, String lastChosenId) {
        consecutiveErrors++;
        String msg = "inference timeout (> " + cfg.inferenceTimeoutMs + " ms)";
        if (consecutiveErrors >= cfg.maxConsecutiveInferErrors) {
            rulesOnlyForever = true;
            msg += " (" + consecutiveErrors + " consecutive failures: switching to rules-only for the rest of the match)";
        }
        lastClassifierError = msg;

        DecisionJournal.Outcome l1 = new DecisionJournal.Outcome();
        l1.layer = DecisionJournal.LAYER_1;
        l1.mode = "fallback-error";
        l1.fallbackReason = msg;
        l1.classifierNote = msg;
        l1.architectureHint = job.layer1FocusHint == null ? "" : job.layer1FocusHint;
        l1.rulesChoice = chooseByRules(job.layer1Options);
        l1.legalOptions = countLegal(job.layer1Options);
        AuthorityChoice a1 = resolveAuthority(job.layer1Options, l1.architectureHint,
                job.baseUnderAttack, DecisionJournal.LAYER_1);
        if (a1 != null) {
            l1.authority = a1.authority;
            l1.authorityReason = a1.reason;
            l1.chosenId = a1.optionId;
        } else {
            l1.authority = AUTHORITY_RULES;
            l1.chosenId = l1.rulesChoice;
        }
        l1.executedId = l1.chosenId;
        l1.classifierLatencyMs = (System.nanoTime() - job.startNanos) / 1_000_000.0;
        job.layer1Outcome = l1;

        DecisionJournal.Outcome out = new DecisionJournal.Outcome();
        out.layer = DecisionJournal.LAYER_2;
        out.baseUnderAttack = job.baseUnderAttack;
        out.mode = "fallback-error";
        out.fallbackReason = msg;
        out.classifierNote = msg;
        out.classifierLatencyMs = (System.nanoTime() - job.startNanos) / 1_000_000.0;
        out.architectureHint = job.focusHint == null ? "" : job.focusHint;
        out.legalOptions = countLegal(job.options);
        out.rulesChoice = chooseByRules(job.options);
        AuthorityChoice a2 = resolveAuthority(job.options, out.architectureHint,
                job.baseUnderAttack, DecisionJournal.LAYER_2);
        if (a2 != null) {
            out.authority = a2.authority;
            out.authorityReason = a2.reason;
            out.chosenId = a2.optionId;
            out.fallbackReason = msg + "; architecture authority=" + out.authority + " (" + a2.reason + ")";
        } else {
            String prior = lastChosenId;
            boolean priorLegal = false;
            if (prior != null) {
                for (DecisionOption o : job.options) {
                    if (prior.equals(o.id) && o.canBeChosen()) { priorLegal = true; break; }
                }
            }
            if (priorLegal) {
                out.authority = "repeated-prior";
                out.chosenId = prior;
                out.fallbackReason = msg + "; repeated prior choice " + prior;
            } else {
                out.authority = AUTHORITY_RULES;
                out.chosenId = chooseByRules(job.options);
            }
        }
        return out;
    }

    /**
     * Resolves the modular architecture's authoritative option for one layer.
     * Base-under-attack emergency has the highest priority and is never overridden by NLI,
     * a stale focus hint, or personality randomness. When the architecture's exact focus
     * hint is infeasible, the closest legal option for that focus is chosen deterministically
     * so NLI can never produce an order while the architecture is active. Returns null only
     * when no architecture focus hint exists at all (startup/disabled), in which case
     * NLI/rules is the fallback.
     */
    public static AuthorityChoice resolveAuthority(List<DecisionOption> options, String focusHint,
                                                   boolean baseUnderAttack, String layer) {
        if (options == null) return null;
        String hint = focusHint == null ? "" : focusHint;
        if (baseUnderAttack) {
            String emergency = chooseEmergency(options, layer);
            if (!emergency.isEmpty()) {
                String reason = "base under attack";
                if (!hint.isEmpty() && !hint.equals(emergency)) {
                    reason += " (hint " + hint + " overridden)";
                }
                return new AuthorityChoice(emergency, AUTHORITY_EMERGENCY, reason);
            }
        }
        if (!hint.isEmpty()) {
            if (findLegal(options, hint) != null) {
                return new AuthorityChoice(hint, AUTHORITY_ARCHITECTURE, "architecture focus hint");
            }
            String aligned = chooseAlignedFallback(options, hint, layer);
            if (aligned != null) {
                return new AuthorityChoice(aligned, AUTHORITY_ARCHITECTURE,
                        "architecture focus hint " + hint + " infeasible; deterministic aligned fallback");
            }
        }
        return null;
    }

    /** Preference order used when the architecture's exact focus hint is not feasible right now. */
    private static String[] architecturePreference(String hint, String layer) {
        if (DecisionJournal.LAYER_1.equals(layer)) {
            if (Layer1Controller.DEFEND.equals(hint)) {
                return new String[]{Layer1Controller.DEFEND, Layer1Controller.REGROUP,
                        Layer1Controller.ENGAGE, Layer1Controller.SCOUT, Layer1Controller.HOLD};
            }
            if (Layer1Controller.ENGAGE.equals(hint)) {
                return new String[]{Layer1Controller.ENGAGE, Layer1Controller.SCOUT,
                        Layer1Controller.DEFEND, Layer1Controller.REGROUP, Layer1Controller.HOLD};
            }
            if (Layer1Controller.SCOUT.equals(hint)) {
                return new String[]{Layer1Controller.SCOUT, Layer1Controller.ENGAGE,
                        Layer1Controller.REGROUP, Layer1Controller.DEFEND, Layer1Controller.HOLD};
            }
            if (Layer1Controller.REGROUP.equals(hint)) {
                return new String[]{Layer1Controller.REGROUP, Layer1Controller.DEFEND,
                        Layer1Controller.ENGAGE, Layer1Controller.HOLD, Layer1Controller.SCOUT};
            }
            if (Layer1Controller.HOLD.equals(hint)) {
                return new String[]{Layer1Controller.HOLD, Layer1Controller.REGROUP,
                        Layer1Controller.DEFEND, Layer1Controller.SCOUT, Layer1Controller.ENGAGE};
            }
            return new String[]{hint};
        }
        if (OptionGenerator.EXPAND.equals(hint)) {
            return new String[]{OptionGenerator.EXPAND, OptionGenerator.PRODUCE,
                    OptionGenerator.DEFEND, OptionGenerator.ATTACK, OptionGenerator.SCOUT,
                    OptionGenerator.RETREAT, OptionGenerator.HOLD};
        }
        if (OptionGenerator.PRODUCE.equals(hint)) {
            return new String[]{OptionGenerator.PRODUCE, OptionGenerator.EXPAND,
                    OptionGenerator.DEFEND, OptionGenerator.SCOUT, OptionGenerator.ATTACK,
                    OptionGenerator.RETREAT, OptionGenerator.HOLD};
        }
        if (OptionGenerator.DEFEND.equals(hint)) {
            return new String[]{OptionGenerator.DEFEND, OptionGenerator.PRODUCE,
                    OptionGenerator.RETREAT, OptionGenerator.SCOUT, OptionGenerator.HOLD,
                    OptionGenerator.ATTACK, OptionGenerator.EXPAND};
        }
        if (OptionGenerator.ATTACK.equals(hint)) {
            return new String[]{OptionGenerator.ATTACK, OptionGenerator.PRODUCE,
                    OptionGenerator.SCOUT, OptionGenerator.DEFEND, OptionGenerator.EXPAND,
                    OptionGenerator.HOLD, OptionGenerator.RETREAT};
        }
        if (OptionGenerator.RETREAT.equals(hint)) {
            return new String[]{OptionGenerator.RETREAT, OptionGenerator.DEFEND,
                    OptionGenerator.PRODUCE, OptionGenerator.HOLD, OptionGenerator.SCOUT,
                    OptionGenerator.ATTACK, OptionGenerator.EXPAND};
        }
        if (OptionGenerator.SCOUT.equals(hint)) {
            return new String[]{OptionGenerator.SCOUT, OptionGenerator.PRODUCE,
                    OptionGenerator.DEFEND, OptionGenerator.ATTACK, OptionGenerator.EXPAND,
                    OptionGenerator.RETREAT, OptionGenerator.HOLD};
        }
        if (OptionGenerator.HOLD.equals(hint)) {
            return new String[]{OptionGenerator.HOLD, OptionGenerator.DEFEND,
                    OptionGenerator.PRODUCE, OptionGenerator.SCOUT, OptionGenerator.ATTACK,
                    OptionGenerator.RETREAT, OptionGenerator.EXPAND};
        }
        return new String[]{hint};
    }

    private static String chooseAlignedFallback(List<DecisionOption> options, String hint, String layer) {
        for (String id : architecturePreference(hint, layer)) {
            if (findLegal(options, id) != null) return id;
        }
        return null;
    }

    private static String chooseEmergency(List<DecisionOption> options, String layer) {
        String[] priority = DecisionJournal.LAYER_1.equals(layer)
                ? new String[]{Layer1Controller.DEFEND, Layer1Controller.REGROUP,
                        Layer1Controller.ENGAGE, Layer1Controller.SCOUT, Layer1Controller.HOLD}
                : new String[]{OptionGenerator.DEFEND, OptionGenerator.PRODUCE,
                        OptionGenerator.RETREAT, OptionGenerator.ATTACK, OptionGenerator.SCOUT,
                        OptionGenerator.EXPAND, OptionGenerator.HOLD};
        for (String id : priority) {
            if (findLegal(options, id) != null) return id;
        }
        return "";
    }

    private static DecisionOption findLegal(List<DecisionOption> options, String id) {
        if (id == null || id.isEmpty()) return null;
        for (DecisionOption o : options) {
            if (o != null && o.canBeChosen() && id.equals(o.id)) return o;
        }
        return null;
    }

    private static String appendEvidence(String base, String extra) {
        if (base == null || base.isEmpty()) return extra == null ? "" : extra;
        if (extra == null || extra.isEmpty()) return base;
        return base + " | " + extra;
    }

    private void maybeThrowForcedError() {
        String fe = cfg.forceInferenceError;
        if (fe == null || fe.isEmpty()) return;
        if ("always".equalsIgnoreCase(fe)) {
            throw new IllegalStateException("forced inference error (test hook)");
        }
        if ("once".equalsIgnoreCase(fe) && !forcedOnceUsed) {
            forcedOnceUsed = true;
            throw new IllegalStateException("forced inference error once (test hook)");
        }
    }

    /** Deterministic fallback priority. Always returns an option. */
    public static String chooseByRules(List<DecisionOption> options) {
        return chooseByRules(options, "");
    }

    /** Deterministic fallback with an optional architecture focus preference. */
    public static String chooseByRules(List<DecisionOption> options, String focusHint) {
        if (focusHint != null && !focusHint.isEmpty()) {
            for (String id : RULE_PRIORITY) {
                if (!id.equals(focusHint)) continue;
                for (DecisionOption o : options) {
                    if (id.equals(o.id) && o.canBeChosen()) return o.id;
                }
            }
            for (DecisionOption o : options) {
                if (focusHint.equals(o.id) && o.canBeChosen()) return o.id;
            }
        }
        for (String id : RULE_PRIORITY) {
            for (DecisionOption o : options) {
                if (id.equals(o.id) && o.canBeChosen()) return o.id;
            }
        }
        for (DecisionOption o : options) {
            if (o.canBeChosen()) return o.id;
        }
        return OptionGenerator.HOLD;
    }

    private static int countLegal(List<DecisionOption> options) {
        int n = 0;
        for (DecisionOption o : options) if (o.canBeChosen()) n++;
        return n;
    }

    private static String cacheKey(String premise, String hypothesis) {
        return hash(premise) + "|" + hash(hypothesis);
    }

    private static String hash(String s) {
        long h = 1125899906842597L;
        if (s != null) {
            for (int i = 0; i < s.length(); i++) h = 31L * h + s.charAt(i);
        }
        return Long.toHexString(h) + "-" + (s == null ? 0 : s.length());
    }

    private static String fmt(float v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }
}
