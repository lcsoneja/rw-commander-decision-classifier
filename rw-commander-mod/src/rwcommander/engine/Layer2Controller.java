package rwcommander.engine;

import io.github.rwx.mod.api.UnitAvailableAction;
import io.github.rwx.mod.api.UnitRuntimeState;
import rwcommander.CommanderConfig;
import rwcommander.DecisionEngine;
import rwcommander.ObservationSnapshot;
import rwcommander.arch.BeliefState;
import rwcommander.arch.EconomyProjector;
import rwcommander.arch.FeatureEncoder;
import rwcommander.arch.FocusModel;
import rwcommander.arch.ModProfile;
import rwcommander.arch.OpponentIntent;
import rwcommander.arch.OpponentModel;
import rwcommander.arch.OutcomeMemory;
import rwcommander.arch.TacticalMapState;
import rwcommander.arch.ThreatSummary;
import rwcommander.arch.UnitProfile;

import java.util.List;
import java.util.Locale;

/**
 * Team Strategy layer (macro, every ~5-10 s; instant emergency interrupt on critical HQ attack).
 * Pure Utility AI produces normalized scores; if use_onnx is true and team_strategy.onnx loaded,
 * final = (1-w)*utility + w*onnx_prob. Any ONNX failure falls back to 100% Utility AI.
 * Always produces exactly one TeamDirective.
 */
public final class Layer2Controller {
    private final CommanderConfig cfg;
    private final DecisionDecoder decoder;
    private FocusModel model;
    private BeliefState beliefState;
    private EconomyProjector.Projection economy;
    private long lastRunTick = -1;
    private TacticalFocus lastFocus;
    private TeamDirective lastDirective;
    private String modelError = "";
    private double stalematePressure = 0.0;

    public Layer2Controller(CommanderConfig cfg) {
        this.cfg = cfg;
        this.decoder = new DecisionDecoder(cfg);
    }

    public void setModel(FocusModel model, String error) {
        this.model = model;
        this.modelError = error == null ? "" : error;
    }

    public void setBeliefState(BeliefState beliefState) {
        this.beliefState = beliefState;
    }

    public void setEconomyProjection(EconomyProjector.Projection economy) {
        this.economy = economy;
    }

    public void setOutcomeMemory(OutcomeMemory memory) {
        decoder.setOutcomeMemory(memory);
    }

    public DecisionDecoder decoder() {
        return decoder;
    }

    public void setStalematePressure(double pressure) {
        this.stalematePressure = Math.max(0.0, Math.min(1.0, pressure));
    }

    public void reset() {
        lastRunTick = -1;
        lastFocus = null;
        lastDirective = null;
        stalematePressure = 0.0;
        decoder.reset();
    }

    public TacticalFocus lastFocus() {
        return lastFocus;
    }

    public TeamDirective lastDirective() {
        return lastDirective;
    }

    public long lastRunTick() {
        return lastRunTick;
    }

    public boolean shouldRun(long tick, boolean emergency) {
        if (lastRunTick < 0) return true;
        long elapsed = tick - lastRunTick;
        if (elapsed < 0) return true;
        if (emergency) return elapsed >= Math.max(10, cfg.archEmergencyTicks);
        return elapsed >= Math.max(60, cfg.archTeamTicks);
    }

    public Layer2Decision decide(ObservationSnapshot snap, ModProfile profile, ThreatSummary threat,
                                  List<OpponentIntent> intents, TacticalMapState map, FeatureEncoder encoder,
                                  DecisionEngine engine, boolean baseUnderAttack, double baseHpFraction,
                                  long tick, boolean emergency, String emergencyReason) {
        lastRunTick = tick;
        if (snap == null) {
            TeamDirective none = TeamDirective.none(tick, ArchitectureMode.RULES_FALLBACK);
            TacticalFocus noneFocus = TacticalFocus.none(tick, ArchitectureMode.RULES_FALLBACK);
            lastDirective = none;
            lastFocus = noneFocus;
            return new Layer2Decision(true, tick, none, noneFocus, emergency, emergencyReason);
        }
        ModProfile prof = profile == null ? ModProfile.empty() : profile;
        ThreatSummary t = threat == null ? new ThreatSummary(0, 0, 0, 0, 0, 0, 0,
                OpponentModel.BASE_ALERT_RADIUS, 0, 0, 0, 0, false, null, null, "no threat summary") : threat;
        OpponentIntent primary = null;
        if (intents != null) {
            for (OpponentIntent i : intents) {
                if (i.visible) {
                    primary = i;
                    break;
                }
            }
            if (primary == null && !intents.isEmpty()) primary = intents.get(0);
        }

        UtilityAI.ScoreSet directiveScores = UtilityAI.teamScoreSet(snap, prof, t, intents, map, baseUnderAttack,
                baseHpFraction, tick, cfg.savingsGoalCost);
        double[] utility = directiveScores.scores;
        OutcomeMemory memory = decoder.outcomeMemory();
        boolean catastrophic = memory != null && memory.catastrophicAoeThreat();
        boolean pivotFeasible = !catastrophic || activeModCanCounter(snap, prof);
        boolean pivotCooldown = catastrophic && memory != null && !memory.pivotAllowed(tick);
        boolean catastrophicPivot = catastrophic && pivotFeasible && !pivotCooldown;
        if (catastrophicPivot) {
            // Strict pivot priority: Base Under Attack > Catastrophic AoE Threat > Failed Wave Counter > Economy/Tech.
            int di = TeamDirective.indexOf(TeamDirective.TEAM_DEFEND);
            utility[di] = Math.max(utility[di], 0.95);
            int ei = TeamDirective.indexOf(TeamDirective.ECONOMIC_BOOM);
            int ti = TeamDirective.indexOf(TeamDirective.TECH_RACE);
            utility[ei] = Math.min(utility[ei], 0.20);
            utility[ti] = Math.min(utility[ti], 0.20);
        }
        // Belief-state scouting trigger and economy projection nudge only the utility prior;
        // legality and the ONNX blend are unchanged.
        boolean scoutTrigger = FeatureFlags.beliefVisibility() && beliefState != null && beliefState.shouldScout(tick);
        if (scoutTrigger) {
            int mi = TeamDirective.indexOf(TeamDirective.MAP_CONTROL);
            utility[mi] = Math.max(0.0, Math.min(1.0, utility[mi] + 0.08));
        }
        if (economy != null) {
            int ei = TeamDirective.indexOf(TeamDirective.ECONOMIC_BOOM);
            if (economy.affordableTypes >= 2) utility[ei] = Math.max(0.0, Math.min(1.0, utility[ei] + 0.04));
            else if (economy.affordableTypes == 0) utility[ei] = Math.max(0.0, Math.min(1.0, utility[ei] * 0.92));
        }
        double[] onnxProbs = null;
        String mode;
        String onnxNote = "not-run";
        double weight = cfg.archOnnxWeight;

        if (!cfg.archUseOnnx) {
            mode = ArchitectureMode.RULES_FALLBACK;
            onnxNote = "disabled (use_onnx=false); pure Utility AI";
        } else if (model == null || weight <= 0.0) {
            mode = ArchitectureMode.RULES_FALLBACK;
            onnxNote = model == null
                    ? "model unavailable" + (modelError.isEmpty() ? "" : " (" + modelError + ")")
                    : "onnx weight 0; pure Utility AI";
        } else {
            try {
                int needed = FeatureEncoder.FEATURE_COUNT;
                String encodeDirective = baseUnderAttack ? TeamDirective.TEAM_DEFEND : TeamDirective.COORDINATE_PUSH;
                float[] features = encoder == null
                        ? new float[needed]
                        : FeatureEncoder.sanitize(encoder.encode(snap, prof, t, primary,
                        FeatureEncoder.TargetInfo.of(targetForTeam(snap, prof, encodeDirective)),
                        beliefState, decoder.outcomeMemory(), stalematePressure));
                if (features.length != needed) features = FeatureEncoder.sanitize(features);
                float[] probs = model.predict(features);
                if (probs == null || probs.length != TeamDirective.ALL.length) {
                    throw new IllegalStateException("expected " + TeamDirective.ALL.length
                            + " probabilities, got " + (probs == null ? "null" : probs.length));
                }
                onnxProbs = validateProbabilities(probs);
                mode = emergency ? ArchitectureMode.ONNX_EMERGENCY : ArchitectureMode.ONNX;
                onnxNote = formatProbs(onnxProbs);
            } catch (Throwable ex) {
                onnxProbs = null;
                mode = ArchitectureMode.ERROR_FALLBACK;
                onnxNote = "error: " + ex;
            }
        }

        double[] finalScores = new double[TeamDirective.ALL.length];
        for (int i = 0; i < finalScores.length; i++) {
            finalScores[i] = onnxProbs == null ? utility[i] : UtilityAI.blend(utility[i], onnxProbs[i], weight);
        }

        DecisionDecoder.Beat beat = decoder.selectTeam(TeamDirective.ALL, finalScores, tick, emergency);
        int chosenIdx = beat.index < 0 ? 0 : beat.index;
        String chosen = TeamDirective.ALL[chosenIdx];
        // Critical base-under-attack emergency never gets overridden by personality/ONNX noise.
        if (emergency) {
            chosen = TeamDirective.TEAM_DEFEND;
            chosenIdx = TeamDirective.indexOf(chosen);
        } else if (catastrophicPivot) {
            // A latched catastrophic AoE loss pivots to the defensive counter role when the active mod
            // actually has an attack-capable counter and the 1500-tick post-pivot cooldown allows it.
            chosen = TeamDirective.TEAM_DEFEND;
            chosenIdx = TeamDirective.indexOf(chosen);
            memory.notePivot(tick);
        }
        double chosenScore = finalScores[chosenIdx];
        double conf = Math.max(0.0, Math.min(1.0, chosenScore));
        String option = TeamDirective.suggestedOption(chosen);

        StringBuilder ev = new StringBuilder();
        ev.append("chosen=").append(chosen)
                .append(" mode=").append(mode)
                .append(" utility=[").append(formatVector(utility)).append("]")
                .append(" onnx=[").append(onnxNote).append("]")
                .append(" blended=[").append(formatVector(finalScores)).append("]")
                .append(" weight=").append(fmt(weight))
                .append(" stalemate=").append(fmt(stalematePressure))
                .append(" ").append(beat.summary())
                .append(" evidence=[baseUnderAttack=").append(baseUnderAttack)
                .append(" baseHp=").append(fmt(baseHpFraction))
                .append(" nearBasePower=").append(fmt(t.nearBasePower))
                .append(" visibleEnemies=").append(t.visibleCount)
                .append(" ownPower=").append(fmt(ownPower(snap, prof)))
                .append(" credits=").append(fmt(snap.credits))
                .append(" map=").append(map == null ? "none" : map.domain)
                .append(" belief=").append(beliefState == null ? "n/a"
                        : beliefState.dominantHypothesis() + "/" + fmt(beliefState.uncertainty()))
                .append(" scoutTrigger=").append(scoutTrigger)
                .append(" catastrophic_aoe_threat=").append(catastrophic)
                .append(" pivotFeasible=").append(pivotFeasible)
                .append(" pivotCooldown=").append(pivotCooldown)
                .append(" pivotPriority=")
                .append(OutcomeMemory.PIVOT_PRIORITY[emergency ? 0 : (catastrophic ? 1 : 3)])
                .append("]");
        String evidence = ev.toString();

        TeamDirective directive = new TeamDirective(chosen, chosenScore, conf, mode, evidence, option, tick);
        directive.factorBreakdown = UtilityAI.chosenBreakdown(directiveScores, chosen);
        directive.momentumMultiplier = beat.momentumMultiplier;
        directive.momentumBonus = beat.momentumBonus;
        directive.switchMargin = beat.switchMargin;
        String focusName = focusForDirective(chosen);
        UnitRuntimeState target = targetForTeam(snap, prof, chosen);
        TacticalFocus focus = new TacticalFocus(focusName,
                target == null ? "" : target.getTypeId(),
                target == null ? snap.baseX : target.getPosition().getX(),
                target == null ? snap.baseY : target.getPosition().getY(),
                target != null, chosenScore, conf, mode, evidence, option, tick);
        lastDirective = directive;
        lastFocus = focus;
        return new Layer2Decision(true, tick, directive, focus, emergency, emergencyReason);
    }

    /** Builds the 64-float Layer 2 input: target features 20-25 come from the directive's target. */
    public float[] encodeTeam(ObservationSnapshot snap, ModProfile profile, ThreatSummary threat,
                               OpponentIntent primary, FeatureEncoder encoder, String directive) {
        ModProfile prof = profile == null ? ModProfile.empty() : profile;
        ThreatSummary t = threat == null ? new ThreatSummary(0, 0, 0, 0, 0, 0, 0,
                OpponentModel.BASE_ALERT_RADIUS, 0, 0, 0, 0, false, null, null, "no threat summary") : threat;
        UnitRuntimeState target = targetForTeam(snap, prof, directive == null ? "" : directive);
        return encoder == null
                ? new float[FeatureEncoder.FEATURE_COUNT]
                : FeatureEncoder.sanitize(encoder.encode(snap, prof, t, primary,
                FeatureEncoder.TargetInfo.of(target), beliefState, decoder.outcomeMemory(), stalematePressure));
    }

    public static String focusForDirective(String directive) {
        if (TeamDirective.TEAM_DEFEND.equals(directive)) return TacticalFocus.DEFEND_CHOKE;
        if (TeamDirective.COORDINATE_PUSH.equals(directive)) return TacticalFocus.PUSH_OBJECTIVE;
        if (TeamDirective.ECONOMIC_BOOM.equals(directive)) return TacticalFocus.EXPAND_ECONOMY;
        if (TeamDirective.TECH_RACE.equals(directive)) return TacticalFocus.TECH_UP;
        if (TeamDirective.MAP_CONTROL.equals(directive)) return TacticalFocus.SEND_SCOUT;
        return TacticalFocus.NO_ACTION;
    }

    private static UnitRuntimeState targetForTeam(ObservationSnapshot snap, ModProfile prof, String directive) {
        if (TeamDirective.TEAM_DEFEND.equals(directive)) return nearestEnemyTo(snap, snap.baseX, snap.baseY);
        if (TeamDirective.COORDINATE_PUSH.equals(directive)) return priorityEnemy(snap, prof);
        return null;
    }

    private static double[] validateProbabilities(float[] probs) {
        double[] out = new double[probs.length];
        for (int i = 0; i < probs.length; i++) {
            float p = probs[i];
            if (Float.isNaN(p) || Float.isInfinite(p) || p < -1e-5f || p > 1.0f + 1e-5f) {
                throw new IllegalStateException("invalid ONNX probability at " + i + ": " + p);
            }
            out[i] = Math.max(0.0, Math.min(1.0, p));
        }
        return out;
    }

    private static String formatProbs(double[] probs) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < TeamDirective.ALL.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(TeamDirective.ALL[i]).append("=").append(fmt(probs[i]));
        }
        return sb.toString();
    }

    static String formatVector(double[] v) {
        if (v == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < v.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(fmt(v[i]));
        }
        return sb.toString();
    }

    /**
     * Active-mod feasibility check before a counter-role pivot: true when we already own an
     * attack-capable mobile unit, or when at least one available production/build action is
     * attack-capable (or its profile is not known yet, so we do not block blindly).
     */
    static boolean activeModCanCounter(ObservationSnapshot snap, ModProfile prof) {
        if (snap == null) return false;
        ModProfile profile = prof == null ? ModProfile.empty() : prof;
        for (UnitRuntimeState u : snap.own) {
            if (u == null || u.isBuilding()) continue;
            UnitProfile p = profile.get(u.getTypeId());
            Boolean canAttack = u.getCanAttack();
            if (p != null && p.canAttack) return true;
            if (canAttack != null && canAttack) return true;
        }
        for (UnitRuntimeState u : snap.own) {
            if (u == null || u.getAvailableActions() == null) continue;
            for (UnitAvailableAction a : u.getAvailableActions()) {
                if (a == null || !a.getAvailable() || a.getUnitTypeId() == null) continue;
                UnitProfile p = profile.get(a.getUnitTypeId());
                if (p == null || p.canAttack) return true;
            }
        }
        return false;
    }

    private static double ownPower(ObservationSnapshot snap, ModProfile prof) {
        double sum = 0;
        for (UnitRuntimeState u : snap.own) {
            if (u == null || u.isBuilding()) continue;
            UnitProfile p = prof.get(u.getTypeId());
            sum += p != null && p.cost > 0 ? p.cost : 300.0;
        }
        if (sum <= 0 && snap.counters != null) return snap.ownCombatPower();
        return sum;
    }

    private static UnitRuntimeState nearestEnemyTo(ObservationSnapshot snap, float x, float y) {
        UnitRuntimeState best = null;
        double bestD = Double.MAX_VALUE;
        for (UnitRuntimeState e : snap.visibleEnemies) {
            if (e == null || e.getPosition() == null) continue;
            double d = Math.hypot(e.getPosition().getX() - x, e.getPosition().getY() - y);
            if (d < bestD) {
                bestD = d;
                best = e;
            }
        }
        return best;
    }

    private static UnitRuntimeState priorityEnemy(ObservationSnapshot snap, ModProfile prof) {
        UnitRuntimeState best = null;
        double bestScore = -1;
        for (UnitRuntimeState e : snap.visibleEnemies) {
            if (e == null || e.getPosition() == null) continue;
            double priority = prof.attackPriority(e.getTypeId()) + (e.isBuilding() ? 0.05 : 0.0);
            double dist = Math.hypot(e.getPosition().getX() - snap.baseX, e.getPosition().getY() - snap.baseY);
            double score = priority * 1000.0 + Math.max(0.0, 1000.0 - Math.min(1000.0, dist));
            if (score > bestScore) {
                bestScore = score;
                best = e;
            }
        }
        return best;
    }

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }
}
