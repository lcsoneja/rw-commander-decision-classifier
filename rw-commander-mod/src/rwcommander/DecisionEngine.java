package rwcommander;

import rwcommander.engine.EconomyQuality;
import rwcommander.engine.FeatureFlags;
import rwcommander.engine.HardFeasibilityGate;
import rwcommander.engine.ScoringConfig;

import java.util.List;
import java.util.Map;

/**
 * Deterministic two-layer order selector:
 * Layer 1 = Single AI Control (unit-level tactical control),
 * Layer 2 = Team Commander (team-level strategy, informed by Layer 1's stance).
 *
 * <p>The local focus ONNX models (team_strategy.onnx / individual_tactic.onnx) and
 * Utility AI produce focus hints in {@code rwcommander.engine}; this class turns those
 * hints into a legal option using deterministic architecture authority, and falls back
 * to the rule priority when no hint exists. No language model or network access is used.</p>
 */
public final class DecisionEngine {
    private static final String[] RULE_PRIORITY = {
            Layer1Controller.DEFEND, Layer1Controller.REGROUP, Layer1Controller.ENGAGE,
            Layer1Controller.SCOUT, Layer1Controller.HOLD,
            OptionGenerator.DEFEND, OptionGenerator.RETREAT, OptionGenerator.EXPAND,
            OptionGenerator.PRODUCE, OptionGenerator.ATTACK, OptionGenerator.SCOUT, OptionGenerator.HOLD
    };

    /** Final order authorities written to the journal. */
    public static final String AUTHORITY_ARCHITECTURE = "architecture";
    public static final String AUTHORITY_EMERGENCY = "architecture-emergency";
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
        /** Optional first-preference option id produced by the modular architecture focus layer. */
        public final String focusHint;
        public final String layer1FocusHint;
        public DecisionJournal.Outcome layer1Outcome;
        public DecisionJournal.Outcome outcome;
        /** Economy quality assessment captured with this job (journal/report evidence). */
        public EconomyQuality.Assessment economyAssessment;

        Job(ObservationSnapshot snap, List<DecisionOption> layer1Options, List<DecisionOption> options,
            boolean baseUnderAttack, long startNanos, String focusHint, String layer1FocusHint) {
            this.snap = snap;
            this.options = options;
            this.layer1Options = layer1Options == null ? new java.util.ArrayList<>() : layer1Options;
            this.baseUnderAttack = baseUnderAttack;
            this.startNanos = startNanos;
            this.focusHint = focusHint == null ? "" : focusHint;
            this.layer1FocusHint = layer1FocusHint == null ? "" : layer1FocusHint;
        }
    }

    public DecisionEngine() {
    }

    public Job startLayered(ObservationSnapshot snap, List<DecisionOption> layer1Options,
                              List<DecisionOption> layer2Options, boolean baseUnderAttack) {
        return startLayered(snap, layer1Options, layer2Options, baseUnderAttack, "", "");
    }

    public Job startLayered(ObservationSnapshot snap, List<DecisionOption> layer1Options,
                              List<DecisionOption> layer2Options, boolean baseUnderAttack, String focusHint) {
        return startLayered(snap, layer1Options, layer2Options, baseUnderAttack, focusHint, "");
    }

    public Job startLayered(ObservationSnapshot snap, List<DecisionOption> layer1Options,
                              List<DecisionOption> layer2Options, boolean baseUnderAttack, String focusHint,
                              String layer1FocusHint) {
        return startLayered(snap, layer1Options, layer2Options, baseUnderAttack, focusHint, layer1FocusHint, null);
    }

    public Job startLayered(ObservationSnapshot snap, List<DecisionOption> layer1Options,
                              List<DecisionOption> layer2Options, boolean baseUnderAttack, String focusHint,
                              String layer1FocusHint, EconomyQuality.Assessment economyAssessment) {
        long start = System.nanoTime();
        Job job = new Job(snap, layer1Options, layer2Options, baseUnderAttack, start,
                focusHint, layer1FocusHint);
        job.economyAssessment = economyAssessment != null
                ? economyAssessment : EconomyQuality.assess(snap, baseUnderAttack);
        job.layer1Outcome = choose(job, job.layer1Options, DecisionJournal.LAYER_1, job.layer1FocusHint);
        job.outcome = choose(job, job.options, DecisionJournal.LAYER_2, job.focusHint);
        return job;
    }

    /** Backward-compatible single-layer entry point. */
    public Job start(ObservationSnapshot snap, List<DecisionOption> options, boolean baseUnderAttack) {
        return startLayered(snap, new java.util.ArrayList<>(), options, baseUnderAttack);
    }

    private DecisionJournal.Outcome choose(Job job, List<DecisionOption> options, String layer, String focusHint) {
        long layerStart = System.nanoTime();
        DecisionJournal.Outcome out = new DecisionJournal.Outcome();
        out.layer = layer;
        out.baseUnderAttack = job != null && job.baseUnderAttack;
        out.architectureHint = focusHint == null ? "" : focusHint;
        applyHardGate(job == null ? null : job.snap, options);
        out.legalOptions = countLegal(options);
        out.rulesChoice = chooseByRules(options);
        String incomeFirst = applyIncomeFirst(job, options, layer, out);
        if (!incomeFirst.isEmpty()) {
            out.chosenId = incomeFirst;
            if (out.incomeFirstEmergency) {
                out.authority = AUTHORITY_EMERGENCY;
                out.authorityReason = "income-first emergency: incomeRate<=0 and an affordable income-producing expand exists";
                out.mode = "emergency";
            } else {
                out.authority = AUTHORITY_RULES;
                out.authorityReason = "income-first fallback: " + out.incomeFirstFallbackReason;
                out.mode = "rules";
            }
        } else {
            AuthorityChoice authority = resolveAuthority(options, out.architectureHint,
                    job != null && job.baseUnderAttack, layer);
            if (authority != null) {
                out.authority = authority.authority;
                out.authorityReason = authority.reason;
                out.chosenId = authority.optionId;
                out.mode = AUTHORITY_EMERGENCY.equals(authority.authority) ? "emergency" : "architecture";
            } else {
                out.authority = AUTHORITY_RULES;
                out.authorityReason = "no architecture focus hint; deterministic rules fallback";
                out.chosenId = out.rulesChoice;
                out.mode = "rules";
            }
        }
        out.evidence = "authority=" + out.authority + " reason=" + out.authorityReason
                + " rules=" + out.rulesChoice + " legal=" + out.legalOptions;
        DecisionOption chosenOpt = findAny(options, out.chosenId);
        if (chosenOpt != null) {
            out.utilityScore = chosenOpt.utilityScore == null ? -1.0 : chosenOpt.utilityScore;
            out.factorBreakdown = chosenOpt.factorBreakdown == null ? "" : chosenOpt.factorBreakdown;
            out.hardFeasible = chosenOpt.hardFeasible;
            out.hardReason = chosenOpt.hardReason == null ? "" : chosenOpt.hardReason;
            out.momentumMultiplier = chosenOpt.momentumMultiplier == null
                    ? 1.0 : chosenOpt.momentumMultiplier;
            out.momentumBonus = chosenOpt.momentumBonus == null ? 0.0 : chosenOpt.momentumBonus;
            out.switchMargin = chosenOpt.switchMargin == null ? 0.0 : chosenOpt.switchMargin;
        }
        out.evidence += " hardFeasible=" + out.hardFeasible
                + (out.hardReason.isEmpty() ? "" : " hardReason=" + out.hardReason)
                + " utility=" + String.format(java.util.Locale.ROOT, "%.4f", out.utilityScore);
        out.causalLine = buildCausalLine(out, chosenOpt, layer);
        out.executedId = out.chosenId;
        out.totalLatencyMs = (System.nanoTime() - layerStart) / 1_000_000.0;
        return out;
    }

    /**
     * Income-first emergency override (Team Commander layer only). When enabled, incomeRate <= 0,
     * and an income-producing expand is legal and affordable without breaching the normal reserve /
     * minQuality, it outranks every non-defense option. Base-under-attack DEFEND still outranks it.
     * If no eligible expand exists, it forces the HOLD fallback and records why. Never bypasses the
     * raw affordability guardrail: the option must already carry its normal reserve stamp and pass
     * snap.canAfford + EconomyQuality affordability.
     */
    private static String applyIncomeFirst(Job job, List<DecisionOption> options, String layer,
                                            DecisionJournal.Outcome out) {
        if (job == null || job.snap == null || !DecisionJournal.LAYER_2.equals(layer)) return "";
        ScoringConfig cfg = ScoringConfig.get();
        if (cfg == null || !cfg.economyIncomeFirstEmergency) return "";
        EconomyQuality.Assessment econ = job.economyAssessment;
        if (econ == null) econ = EconomyQuality.assess(job.snap, job.baseUnderAttack);
        if (econ.incomeRate > 0.0) return "";

        // Base-under-attack DEFEND keeps priority over the income-first expand.
        if (job.baseUnderAttack && findLegal(options, OptionGenerator.DEFEND) != null) {
            out.incomeFirstDefendPriority = true;
            return "";
        }

        DecisionOption eligible = findIncomeFirstExpand(job.snap, options, econ);
        if (eligible != null) {
            eligible.incomeFirstEmergency = true;
            out.incomeFirstEmergency = true;
            out.incomeFirstFallbackReason = "";
            return eligible.id;
        }
        String reason = "incomeRate=" + String.format(java.util.Locale.ROOT, "%.4f", econ.incomeRate)
                + " <= 0 and no eligible income-producing expand (normal reserve/minQuality/affordability)";
        DecisionOption hold = findLegal(options, OptionGenerator.HOLD);
        out.incomeFirstFallbackReason = reason;
        return hold == null ? "" : hold.id;
    }

    private static DecisionOption findIncomeFirstExpand(ObservationSnapshot snap, List<DecisionOption> options,
                                                        EconomyQuality.Assessment econ) {
        if (snap == null || options == null) return null;
        DecisionOption best = null;
        for (DecisionOption o : options) {
            if (o == null || !OptionGenerator.EXPAND.equals(o.id) || !o.canBeChosen()) continue;
            Map<String, Double> cost = EconomyQuality.effectiveCost(o.resourceCost, o.reserveCost, o.cost);
            if (!snap.canAfford(cost)) continue;
            if (!EconomyQuality.canAfford(snap, cost, econ, EconomyQuality.CATEGORY_EXPANSION)) continue;
            if (o.reserveCost != null && !o.reserveCost.isEmpty()
                    && !EconomyQuality.canAffordWithReserve(snap, cost, o.reserveCost)) continue;
            if (best == null || o.cost < best.cost) best = o;
        }
        return best;
    }

    private static String buildCausalLine(DecisionJournal.Outcome out, DecisionOption chosen, String layer) {
        String prefix = DecisionJournal.LAYER_1.equals(layer) ? "L1" : "L2";
        StringBuilder sb = new StringBuilder();
        sb.append(prefix).append(" chose ").append(out.chosenId == null ? "" : out.chosenId);
        sb.append(" because authority=").append(out.authority == null ? "" : out.authority);
        if (out.authorityReason != null && !out.authorityReason.isEmpty()) {
            sb.append(" (").append(out.authorityReason).append(")");
        }
        if (out.fallbackReason != null && !out.fallbackReason.isEmpty()) {
            sb.append("; fallback=").append(out.fallbackReason);
        }
        if (out.holdReason != null && !out.holdReason.isEmpty()) {
            sb.append("; holdReason=").append(out.holdReason);
        }
        sb.append("; utility=").append(String.format(java.util.Locale.ROOT, "%.4f", out.utilityScore));
        if (out.factorBreakdown != null && !out.factorBreakdown.isEmpty()) {
            sb.append("; factors=").append(out.factorBreakdown);
        }
        sb.append("; hardFeasible=").append(out.hardFeasible);
        if (out.hardReason != null && !out.hardReason.isEmpty()) {
            sb.append(" (").append(out.hardReason).append(")");
        }
        if (chosen != null) {
            if (chosen.productionRole != null && !chosen.productionRole.isEmpty()) {
                sb.append("; role=").append(chosen.productionRole);
            }
            if (chosen.hypothesis != null && !chosen.hypothesis.isEmpty()) {
                sb.append("; hypothesis=").append(chosen.hypothesis);
            }
        }
        return sb.toString().replace('\n', ' ').replace('\r', ' ').trim();
    }

    /**
     * Category 1 explicit hard feasibility gate: vetoes options that violate observable facts
     * (insufficient visible contact/odds, missing observed target/unit, out-of-bounds target).
     */
    private static void applyHardGate(ObservationSnapshot snap, List<DecisionOption> options) {
        if (options == null) return;
        for (DecisionOption o : options) {
            if (o == null) continue;
            if (!FeatureFlags.hardFeasibilityGate()) {
                o.hardFeasible = true;
                o.hardReason = "disabled by feature flag";
                continue;
            }
            HardFeasibilityGate.Result r = HardFeasibilityGate.check(snap, o);
            o.hardFeasible = r.allowed;
            o.hardReason = r.reason;
            if (!r.allowed && o.vetoReason == null) {
                o.vetoReason = "hard-feasibility: " + r.reason;
            }
        }
    }

    private static DecisionOption findAny(List<DecisionOption> options, String id) {
        if (options == null || id == null) return null;
        for (DecisionOption o : options) {
            if (o != null && id.equals(o.id)) return o;
        }
        return null;
    }

    /**
     * Resolves the modular architecture's authoritative option for one layer.
     * Base-under-attack emergency has the highest priority and is never overridden by a
     * stale focus hint or personality randomness. When the architecture's exact focus hint
     * is infeasible, the closest legal option for that focus is chosen deterministically.
     * Returns null only when no architecture focus hint exists at all (startup/disabled),
     * in which case deterministic rules is the fallback.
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
            boolean holdHint = OptionGenerator.HOLD.equals(hint) || Layer1Controller.HOLD.equals(hint);
            if (holdHint) {
                String preferred = DecisionJournal.LAYER_1.equals(layer)
                        ? Layer1Controller.SCOUT : OptionGenerator.EXPAND;
                String productive = chooseAlignedFallback(options, preferred, layer);
                if (productive != null && !isHoldOption(productive)) {
                    return new AuthorityChoice(productive, AUTHORITY_ARCHITECTURE,
                            "architecture focus hint " + hint
                                    + " rejected while a legal non-HOLD option exists");
                }
            }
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
                        Layer1Controller.ENGAGE, Layer1Controller.SCOUT, Layer1Controller.HOLD};
            }
            if (Layer1Controller.HOLD.equals(hint)) {
                return new String[]{Layer1Controller.HOLD, Layer1Controller.DEFEND,
                        Layer1Controller.REGROUP, Layer1Controller.ENGAGE, Layer1Controller.SCOUT};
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
                    OptionGenerator.RETREAT, OptionGenerator.SCOUT, OptionGenerator.ATTACK,
                    OptionGenerator.EXPAND, OptionGenerator.HOLD};
        }
        if (OptionGenerator.ATTACK.equals(hint)) {
            return new String[]{OptionGenerator.ATTACK, OptionGenerator.PRODUCE,
                    OptionGenerator.SCOUT, OptionGenerator.DEFEND, OptionGenerator.EXPAND,
                    OptionGenerator.RETREAT, OptionGenerator.HOLD};
        }
        if (OptionGenerator.RETREAT.equals(hint)) {
            return new String[]{OptionGenerator.RETREAT, OptionGenerator.DEFEND,
                    OptionGenerator.PRODUCE, OptionGenerator.SCOUT, OptionGenerator.ATTACK,
                    OptionGenerator.EXPAND, OptionGenerator.HOLD};
        }
        if (OptionGenerator.SCOUT.equals(hint)) {
            return new String[]{OptionGenerator.SCOUT, OptionGenerator.PRODUCE,
                    OptionGenerator.DEFEND, OptionGenerator.ATTACK, OptionGenerator.EXPAND,
                    OptionGenerator.RETREAT, OptionGenerator.HOLD};
        }
        if (OptionGenerator.HOLD.equals(hint)) {
            return new String[]{OptionGenerator.PRODUCE, OptionGenerator.EXPAND,
                    OptionGenerator.DEFEND, OptionGenerator.ATTACK, OptionGenerator.SCOUT,
                    OptionGenerator.RETREAT, OptionGenerator.HOLD};
        }
        return new String[]{hint};
    }

    private static boolean isHoldOption(String id) {
        return OptionGenerator.HOLD.equals(id) || Layer1Controller.HOLD.equals(id);
    }

    private static String chooseAlignedFallback(List<DecisionOption> options, String hint, String layer) {
        boolean nonHoldLegal = false;
        for (DecisionOption o : options) {
            if (o != null && o.canBeChosen() && !"HOLD".equalsIgnoreCase(o.kind)) {
                nonHoldLegal = true;
                break;
            }
        }
        for (String id : architecturePreference(hint, layer)) {
            if (nonHoldLegal && isHoldOption(id)) continue;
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
}
