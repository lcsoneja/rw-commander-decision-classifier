package rwcommander.engine;

import io.github.rwx.mod.api.UnitRuntimeState;
import rwcommander.CommanderConfig;
import rwcommander.DecisionEngine;
import rwcommander.ObservationSnapshot;
import rwcommander.arch.BeliefState;
import rwcommander.arch.EconomyProjector;
import rwcommander.arch.FeatureEncoder;
import rwcommander.arch.FocusModel;
import rwcommander.arch.ModProfile;
import rwcommander.arch.OpponentModel;
import rwcommander.arch.OutcomeMemory;
import rwcommander.arch.TacticalMapState;
import rwcommander.arch.ThreatSummary;
import rwcommander.arch.UnitProfile;

import java.util.Locale;

/**
 * Individual AI layer (tactical, every ~1-3 s; instant interrupt on critical HQ attack).
 * Chooses exactly one of the seven TacticalFocus states from Utility AI (optional ONNX blend).
 * Fast native option generation/validation/execution does all unit micro afterwards.
 */
public final class Layer1Controller {
    public static final int TEAM_ONE_HOT_OFFSET = FeatureEncoder.FEATURE_COUNT;
    public static final int FEATURE_COUNT = FeatureEncoder.FEATURE_COUNT + TeamDirective.ALL.length;

    private final CommanderConfig cfg;
    private final DecisionDecoder decoder;
    private FocusModel model;
    private BeliefState beliefState;
    private EconomyProjector.Projection economy;
    private long lastRunTick = -1;
    private TacticalFocus lastFocus;
    private String modelError = "";
    private double stalematePressure = 0.0;

    public Layer1Controller(CommanderConfig cfg) {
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

    public void setStalematePressure(double pressure) {
        this.stalematePressure = Math.max(0.0, Math.min(1.0, pressure));
    }

    public DecisionDecoder decoder() {
        return decoder;
    }

    public void reset() {
        lastRunTick = -1;
        lastFocus = null;
        stalematePressure = 0.0;
        decoder.reset();
    }

    public TacticalFocus lastFocus() {
        return lastFocus;
    }

    public long lastRunTick() {
        return lastRunTick;
    }

    public boolean shouldRun(long tick, boolean emergency) {
        if (lastRunTick < 0) return true;
        long elapsed = tick - lastRunTick;
        if (elapsed < 0) return true;
        if (emergency) return elapsed >= Math.max(10, cfg.archEmergencyTicks);
        return elapsed >= Math.max(30, cfg.archIndividualTicks);
    }

    public Layer1Decision decide(ObservationSnapshot snap, ModProfile profile, ThreatSummary threat,
                                  TacticalMapState map, FeatureEncoder encoder, DecisionEngine engine,
                                  boolean baseUnderAttack, double baseHpFraction, String layer2Focus,
                                  long tick, boolean emergency, String emergencyReason) {
        lastRunTick = tick;
        if (snap == null) {
            TacticalFocus none = TacticalFocus.none(tick, ArchitectureMode.RULES_FALLBACK);
            lastFocus = none;
            return new Layer1Decision(true, tick, none, layer2Focus, emergency, emergencyReason);
        }
        ModProfile prof = profile == null ? ModProfile.empty() : profile;
        ThreatSummary t = threat == null ? new ThreatSummary(0, 0, 0, 0, 0, 0, 0,
                OpponentModel.BASE_ALERT_RADIUS, 0, 0, 0, 0, false, null, null, "no threat summary") : threat;
        String teamDirective = normalizeTeamDirective(layer2Focus);

        UtilityAI.ScoreSet focusScores = UtilityAI.individualScoreSet(snap, prof, t, map, baseUnderAttack,
                baseHpFraction, tick, stalematePressure, cfg.savingsGoalCost);
        double[] utility = focusScores.scores;
        // Belief-state scouting trigger and economy projection nudge only the utility prior;
        // legality and the ONNX blend are unchanged.
        boolean scoutTrigger = FeatureFlags.beliefVisibility() && beliefState != null && beliefState.shouldScout(tick);
        if (scoutTrigger) {
            int si = TacticalFocus.indexOf(TacticalFocus.SEND_SCOUT);
            utility[si] = Math.max(0.0, Math.min(1.0, utility[si] + 0.08));
        }
        if (economy != null && economy.affordableTypes >= 2) {
            int ei = TacticalFocus.indexOf(TacticalFocus.EXPAND_ECONOMY);
            utility[ei] = Math.max(0.0, Math.min(1.0, utility[ei] + 0.04));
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
                UnitRuntimeState encodeTarget = primaryTarget(snap, prof, baseUnderAttack);
                float[] features = encodeIndividual(snap, prof, t, encoder, teamDirective,
                        FeatureEncoder.TargetInfo.of(encodeTarget));
                float[] probs = model.predict(features);
                if (probs == null || probs.length != TacticalFocus.ALL.length) {
                    throw new IllegalStateException("expected " + TacticalFocus.ALL.length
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

        double[] finalScores = new double[TacticalFocus.ALL.length];
        for (int i = 0; i < finalScores.length; i++) {
            finalScores[i] = onnxProbs == null ? utility[i] : UtilityAI.blend(utility[i], onnxProbs[i], weight);
        }

        float[] targetX = new float[TacticalFocus.ALL.length];
        float[] targetY = new float[TacticalFocus.ALL.length];
        boolean[] hasTarget = new boolean[TacticalFocus.ALL.length];
        for (int i = 0; i < TacticalFocus.ALL.length; i++) {
            float[] target = targetFor(snap, prof, map, TacticalFocus.ALL[i]);
            if (target != null) {
                targetX[i] = target[0];
                targetY[i] = target[1];
                hasTarget[i] = true;
            }
        }

        DecisionDecoder.Beat beat = decoder.selectIndividual(TacticalFocus.ALL, finalScores,
                targetX, targetY, hasTarget, snap.baseX, snap.baseY, stalematePressure, tick, emergency);
        int chosenIdx = beat.index < 0 ? 0 : beat.index;
        String chosen = TacticalFocus.ALL[chosenIdx];
        // Never let personality/ONNX randomness override a critical base-under-attack emergency.
        if (emergency) {
            chosen = TacticalFocus.DEFEND_CHOKE;
            chosenIdx = TacticalFocus.indexOf(chosen);
        }
        double chosenScore = finalScores[chosenIdx];
        double confidence = Math.max(0.0, Math.min(1.0, chosenScore));
        if (TacticalFocus.SEND_SCOUT.equals(chosen) && beliefState != null) {
            beliefState.noteScout(tick);
        }

        UnitRuntimeState targetUnit = null;
        if (TacticalFocus.DEFEND_CHOKE.equals(chosen)) targetUnit = nearestEnemyTo(snap, snap.baseX, snap.baseY);
        else if (TacticalFocus.PUSH_OBJECTIVE.equals(chosen) || TacticalFocus.FLANK_HARASS.equals(chosen)) {
            targetUnit = priorityEnemy(snap, prof);
        }
        String targetType = "";
        float tx = snap.baseX;
        float ty = snap.baseY;
        boolean hasT = false;
        if (targetUnit != null && targetUnit.getPosition() != null) {
            targetType = targetUnit.getTypeId();
            tx = targetUnit.getPosition().getX();
            ty = targetUnit.getPosition().getY();
            hasT = true;
        } else if (TacticalFocus.EXPAND_ECONOMY.equals(chosen) && map != null && map.isAvailable()) {
            float[] res = map.closestResource(snap.baseX, snap.baseY);
            if (res == null && !snap.knownUnclaimedPools().isEmpty()) {
                ObservationSnapshot.PoolInfo pool = snap.knownUnclaimedPools().get(0);
                res = new float[]{pool.x, pool.y};
            }
            if (res != null) {
                tx = res[0];
                ty = res[1];
                targetType = "resource";
                hasT = true;
            }
        } else if (TacticalFocus.SEND_SCOUT.equals(chosen) && map != null && map.isAvailable()) {
            tx = map.rallyPoint[0];
            ty = map.rallyPoint[1];
            targetType = "scout";
            hasT = true;
        }

        String option = suggestedOption(chosen);
        StringBuilder ev = new StringBuilder();
        ev.append("chosen=").append(chosen)
                .append(" mode=").append(mode)
                .append(" teamDirective=").append(teamDirective)
                .append(" utility=[").append(Layer2Controller.formatVector(utility)).append("]")
                .append(" onnx=[").append(onnxNote).append("]")
                .append(" blended=[").append(Layer2Controller.formatVector(finalScores)).append("]")
                .append(" weight=").append(fmt(weight))
                .append(" features=").append(FEATURE_COUNT)
                .append(" ").append(beat.summary())
                .append(" evidence=[baseUnderAttack=").append(baseUnderAttack)
                .append(" baseHp=").append(fmt(baseHpFraction))
                .append(" weakUnits=").append(weakUnits(snap, cfg.retreatHpFraction))
                .append(" visibleEnemies=").append(t.visibleCount)
                .append(" ownPower=").append(fmt(ownPower(snap, prof)))
                .append(" enemyPower=").append(fmt(t.visibleCombatPower))
                .append(" credits=").append(fmt(snap.credits))
                .append(" stalemate=").append(fmt(stalematePressure))
                .append(" belief=").append(beliefState == null ? "n/a"
                        : beliefState.dominantHypothesis() + "/" + fmt(beliefState.uncertainty()))
                .append(" scoutTrigger=").append(scoutTrigger)
                .append("]");
        String evidence = ev.toString();

        TacticalFocus focus = new TacticalFocus(chosen, targetType, tx, ty, hasT,
                chosenScore, confidence, mode, evidence, option, tick);
        focus.factorBreakdown = UtilityAI.chosenBreakdown(focusScores, chosen);
        focus.momentumMultiplier = beat.momentumMultiplier;
        focus.momentumBonus = beat.momentumBonus;
        focus.switchMargin = beat.switchMargin;
        lastFocus = focus;
        return new Layer1Decision(true, tick, focus, teamDirective, emergency, emergencyReason);
    }

    /** 64 normalized state features + 5 team-directive one-hot = 69 float32 inputs. */
    public float[] encodeIndividual(ObservationSnapshot snap, ModProfile profile, ThreatSummary threat,
                                     FeatureEncoder encoder, String teamDirective) {
        return encodeIndividual(snap, profile, threat, encoder, teamDirective, null);
    }

    /** Same as above with an explicit target for features 20-25 (null/unknown zeroes them). */
    public float[] encodeIndividual(ObservationSnapshot snap, ModProfile profile, ThreatSummary threat,
                                     FeatureEncoder encoder, String teamDirective,
                                     FeatureEncoder.TargetInfo target) {
        FeatureEncoder.TargetInfo targetInfo = target == null
                ? FeatureEncoder.TargetInfo.unknown() : target;
        float[] base = encoder == null
                ? new float[FeatureEncoder.FEATURE_COUNT]
                : FeatureEncoder.sanitize(encoder.encode(snap, profile, threat, null,
                targetInfo, beliefState, decoder.outcomeMemory(), stalematePressure));
        float[] features = new float[FEATURE_COUNT];
        System.arraycopy(base, 0, features, 0, Math.min(base.length, FeatureEncoder.FEATURE_COUNT));
        int idx = TeamDirective.indexOf(teamDirective);
        if (idx >= 0 && idx < TeamDirective.ALL.length) {
            features[TEAM_ONE_HOT_OFFSET + idx] = 1.0f;
        }
        // Final explicit sanitization: no NaN/Infinity can ever reach ONNX.
        for (int i = 0; i < features.length; i++) {
            if (Float.isNaN(features[i]) || Float.isInfinite(features[i])) features[i] = 0f;
        }
        return features;
    }

    private static String normalizeTeamDirective(String raw) {
        if (raw == null || raw.isEmpty()) return "";
        for (String d : TeamDirective.ALL) {
            if (d.equals(raw)) return d;
        }
        // Older logs may hold a focus name (Defend_Choke etc.); map back to a team directive.
        if (TacticalFocus.DEFEND_CHOKE.equals(raw)) return TeamDirective.TEAM_DEFEND;
        if (TacticalFocus.PUSH_OBJECTIVE.equals(raw) || TacticalFocus.FLANK_HARASS.equals(raw)) {
            return TeamDirective.COORDINATE_PUSH;
        }
        if (TacticalFocus.EXPAND_ECONOMY.equals(raw)) return TeamDirective.ECONOMIC_BOOM;
        if (TacticalFocus.TECH_UP.equals(raw)) return TeamDirective.TECH_RACE;
        if (TacticalFocus.SEND_SCOUT.equals(raw)) return TeamDirective.MAP_CONTROL;
        return "";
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
        for (int i = 0; i < TacticalFocus.ALL.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(TacticalFocus.ALL[i]).append("=").append(fmt(probs[i]));
        }
        return sb.toString();
    }

    private static float[] targetFor(ObservationSnapshot snap, ModProfile prof, TacticalMapState map, String focus) {
        if (TacticalFocus.DEFEND_CHOKE.equals(focus)) {
            UnitRuntimeState e = nearestEnemyTo(snap, snap.baseX, snap.baseY);
            if (e != null && e.getPosition() != null) {
                return new float[]{e.getPosition().getX(), e.getPosition().getY()};
            }
            if (map != null && map.isAvailable()) return new float[]{map.retreatAnchor[0], map.retreatAnchor[1]};
            return new float[]{snap.baseX, snap.baseY};
        }
        if (TacticalFocus.PUSH_OBJECTIVE.equals(focus) || TacticalFocus.FLANK_HARASS.equals(focus)) {
            UnitRuntimeState e = priorityEnemy(snap, prof);
            if (e != null && e.getPosition() != null) {
                return new float[]{e.getPosition().getX(), e.getPosition().getY()};
            }
            return null;
        }
        if (TacticalFocus.EXPAND_ECONOMY.equals(focus)) {
            if (map != null && map.isAvailable()) {
                float[] res = map.closestResource(snap.baseX, snap.baseY);
                if (res != null) return res;
            }
            if (!snap.knownUnclaimedPools().isEmpty()) {
                ObservationSnapshot.PoolInfo pool = snap.knownUnclaimedPools().get(0);
                return new float[]{pool.x, pool.y};
            }
            return null;
        }
        if (TacticalFocus.SEND_SCOUT.equals(focus)) {
            if (map != null && map.isAvailable()) return new float[]{map.rallyPoint[0], map.rallyPoint[1]};
            return null;
        }
        if (TacticalFocus.RETREAT_AND_REGROUP.equals(focus)) {
            if (map != null && map.isAvailable()) return new float[]{map.retreatAnchor[0], map.retreatAnchor[1]};
            return new float[]{snap.baseX, snap.baseY};
        }
        if (TacticalFocus.TECH_UP.equals(focus)) {
            return new float[]{snap.baseX, snap.baseY};
        }
        return null;
    }

    private static int weakUnits(ObservationSnapshot snap, double retreatHpFraction) {
        int weak = 0;
        for (UnitRuntimeState u : snap.own) {
            if (u == null || u.isBuilding() || u.getMaxHealth() <= 0) continue;
            if (u.getHealth() / (double) u.getMaxHealth() < retreatHpFraction) weak++;
        }
        return weak;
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

    /** Target used for features 20-25 before the focus is known: near-base threat first, then priority enemy. */
    private static UnitRuntimeState primaryTarget(ObservationSnapshot snap, ModProfile prof, boolean baseUnderAttack) {
        if (baseUnderAttack) {
            UnitRuntimeState near = nearestEnemyTo(snap, snap.baseX, snap.baseY);
            if (near != null) return near;
        }
        UnitRuntimeState priority = priorityEnemy(snap, prof);
        if (priority != null) return priority;
        return nearestEnemyTo(snap, snap.baseX, snap.baseY);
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

    /** Maps the 7 individual focuses onto the native Layer1Controller option ids (defend/regroup/engage/scout/hold). */
    public static String suggestedOption(String focus) {
        if (TacticalFocus.DEFEND_CHOKE.equals(focus)) return rwcommander.Layer1Controller.DEFEND;
        if (TacticalFocus.RETREAT_AND_REGROUP.equals(focus)) return rwcommander.Layer1Controller.REGROUP;
        if (TacticalFocus.PUSH_OBJECTIVE.equals(focus) || TacticalFocus.FLANK_HARASS.equals(focus)) {
            return rwcommander.Layer1Controller.ENGAGE;
        }
        if (TacticalFocus.SEND_SCOUT.equals(focus)) return rwcommander.Layer1Controller.SCOUT;
        return rwcommander.Layer1Controller.HOLD;
    }

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }
}
