/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  io.github.rwx.mod.api.UnitRuntimeState
 */
package rwcommander.engine;

import io.github.rwx.mod.api.UnitAvailableAction;
import io.github.rwx.mod.api.UnitRuntimeState;
import java.util.List;
import java.util.Locale;
import rwcommander.CommanderConfig;
import rwcommander.DecisionEngine;
import rwcommander.ObservationSnapshot;
import rwcommander.arch.BeliefState;
import rwcommander.arch.EconomyProjector;
import rwcommander.arch.FeatureEncoder;
import rwcommander.arch.FocusModel;
import rwcommander.arch.ModProfile;
import rwcommander.arch.OpponentIntent;
import rwcommander.arch.OutcomeMemory;
import rwcommander.arch.TacticalMapState;
import rwcommander.arch.ThreatSummary;
import rwcommander.arch.UnitProfile;
import rwcommander.engine.DecisionDecoder;
import rwcommander.engine.Layer2Decision;
import rwcommander.engine.TacticalFocus;
import rwcommander.engine.TeamDirective;
import rwcommander.engine.UtilityAI;

public final class Layer2Controller {
    private final CommanderConfig cfg;
    private final DecisionDecoder decoder;
    private FocusModel model;
    private BeliefState beliefState;
    private EconomyProjector.Projection economy;
    private long lastRunTick = -1L;
    private TacticalFocus lastFocus;
    private TeamDirective lastDirective;
    private String modelError = "";
    private double stalematePressure = 0.0;
    private AdaptiveTeamBandit adaptiveTeamBandit;
    private AdaptiveTeamBandit.Result lastAdaptiveResult;
    private boolean adaptiveShareTeamStrategy = true;
    private boolean adaptiveFollower = false;
    private int adaptiveLeaderTeam = -1;

    public Layer2Controller(CommanderConfig commanderConfig) {
        this.cfg = commanderConfig;
        this.decoder = new DecisionDecoder(commanderConfig);
    }

    public void setModel(FocusModel focusModel, String string) {
        this.model = focusModel;
        this.modelError = string == null ? "" : string;
    }

    public void setBeliefState(BeliefState beliefState) {
        this.beliefState = beliefState;
    }

    public void setEconomyProjection(EconomyProjector.Projection projection) {
        this.economy = projection;
    }

    public void setOutcomeMemory(OutcomeMemory outcomeMemory) {
        this.decoder.setOutcomeMemory(outcomeMemory);
    }

    public void setAdaptiveTeamBandit(AdaptiveTeamBandit adaptiveTeamBandit) {
        this.adaptiveTeamBandit = adaptiveTeamBandit;
    }

    public AdaptiveTeamBandit.Result lastAdaptiveResult() {
        return this.lastAdaptiveResult;
    }

    public void setAdaptiveTeamContext(boolean shareTeamStrategy, boolean follower, int leaderTeam) {
        this.adaptiveShareTeamStrategy = shareTeamStrategy;
        this.adaptiveFollower = follower;
        this.adaptiveLeaderTeam = leaderTeam;
    }

    public DecisionDecoder decoder() {
        return this.decoder;
    }

    public void setStalematePressure(double d) {
        this.stalematePressure = Math.max(0.0, Math.min(1.0, d));
    }

    public void reset() {
        this.lastRunTick = -1L;
        this.lastFocus = null;
        this.lastDirective = null;
        this.lastAdaptiveResult = null;
        this.stalematePressure = 0.0;
        this.decoder.reset();
    }

    public TacticalFocus lastFocus() {
        return this.lastFocus;
    }

    public TeamDirective lastDirective() {
        return this.lastDirective;
    }

    public long lastRunTick() {
        return this.lastRunTick;
    }

    public boolean shouldRun(long l, boolean bl) {
        if (this.lastRunTick < 0L) {
            return true;
        }
        long l2 = l - this.lastRunTick;
        if (l2 < 0L) {
            return true;
        }
        if (bl) {
            return l2 >= (long)Math.max(10, this.cfg.archEmergencyTicks);
        }
        return l2 >= (long)Math.max(60, this.cfg.archTeamTicks);
    }

    public Layer2Decision decide(ObservationSnapshot observationSnapshot, ModProfile modProfile, ThreatSummary threatSummary, List<OpponentIntent> list, TacticalMapState tacticalMapState, FeatureEncoder featureEncoder, DecisionEngine decisionEngine, boolean bl, double d, long l, boolean bl2, String string) {
        String string2;
        boolean bl3;
        int n;
        boolean bl4;
        this.lastRunTick = l;
        this.lastAdaptiveResult = null;
        if (observationSnapshot == null) {
            TeamDirective teamDirective = TeamDirective.none(l, "rules-fallback");
            TacticalFocus tacticalFocus = TacticalFocus.none(l, "rules-fallback");
            this.lastDirective = teamDirective;
            this.lastFocus = tacticalFocus;
            return new Layer2Decision(true, l, teamDirective, tacticalFocus, bl2, string);
        }
        ModProfile modProfile2 = modProfile == null ? ModProfile.empty() : modProfile;
        ThreatSummary threatSummary2 = threatSummary == null ? new ThreatSummary(0.0, 0.0, 0.0, 0.0, 0.0, 0, 0.0, 800.0, 0.0, 0.0, 0.0, 0.0, false, null, null, "no threat summary") : threatSummary;
        OpponentIntent opponentIntent = null;
        if (list != null) {
            for (OpponentIntent object22 : list) {
                if (!object22.visible) continue;
                opponentIntent = object22;
                break;
            }
            if (opponentIntent == null && !list.isEmpty()) {
                opponentIntent = list.get(0);
            }
        }
        double[] utility = UtilityAI.teamUtilities(observationSnapshot, modProfile2, threatSummary2, list, tacticalMapState, bl, d, l);
        OutcomeMemory outcomeMemory = this.decoder.outcomeMemory();
        boolean bl5 = outcomeMemory != null && outcomeMemory.catastrophicAoeThreat();
        boolean bl6 = !bl5 || Layer2Controller.activeModCanCounter(observationSnapshot, modProfile2);
        boolean bl7 = bl5 && outcomeMemory != null && !outcomeMemory.pivotAllowed(l);
        boolean bl8 = bl4 = bl5 && bl6 && !bl7;
        if (bl4) {
            int n2 = TeamDirective.indexOf("Team_Defend");
            utility[n2] = Math.max((double)utility[n2], 0.95);
            n = TeamDirective.indexOf("Economic_Boom");
            int n3 = TeamDirective.indexOf("Tech_Race");
            utility[n] = Math.min((double)utility[n], 0.2);
            utility[n3] = Math.min((double)utility[n3], 0.2);
        }
        boolean bl9 = bl3 = this.beliefState != null && this.beliefState.shouldScout(l);
        if (bl3) {
            n = TeamDirective.indexOf("Map_Control");
            utility[n] = Math.max(0.0, Math.min(1.0, (double)(utility[n] + 0.08)));
        }
        if (this.economy != null) {
            n = TeamDirective.indexOf("Economic_Boom");
            if (this.economy.affordableTypes >= 2) {
                utility[n] = Math.max(0.0, Math.min(1.0, (double)(utility[n] + 0.04)));
            } else if (this.economy.affordableTypes == 0) {
                utility[n] = Math.max(0.0, Math.min(1.0, (double)(utility[n] * 0.92)));
            }
        }
        double[] dArray = null;
        String onnxNote = "not-run";
        double d2 = this.cfg.archOnnxWeight;
        if (!this.cfg.archUseOnnx) {
            string2 = "rules-fallback";
            onnxNote = "disabled (use_onnx=false); pure Utility AI";
        } else if (this.model == null || d2 <= 0.0) {
            string2 = "rules-fallback";
            onnxNote = this.model == null ? "model unavailable" + (String)(this.modelError.isEmpty() ? "" : " (" + this.modelError + ")") : "onnx weight 0; pure Utility AI";
        } else {
            try {
                float[] fArray;
                int dArray2 = 64;
                String beat = bl ? "Team_Defend" : "Coordinate_Push";
                float[] fArray2 = fArray = featureEncoder == null ? new float[dArray2] : FeatureEncoder.sanitize(featureEncoder.encode(observationSnapshot, modProfile2, threatSummary2, opponentIntent, FeatureEncoder.TargetInfo.of(Layer2Controller.targetForTeam(observationSnapshot, modProfile2, beat)), this.beliefState, this.decoder.outcomeMemory(), this.stalematePressure));
                if (fArray.length != dArray2) {
                    fArray = FeatureEncoder.sanitize(fArray);
                }
                float[] modelProbs = this.model.predict(fArray);
                if (modelProbs == null || modelProbs.length != TeamDirective.ALL.length) {
                    throw new IllegalStateException("expected " + TeamDirective.ALL.length + " probabilities, got " + String.valueOf(modelProbs == null ? "null" : Integer.valueOf(modelProbs.length)));
                }
                dArray = Layer2Controller.validateProbabilities(modelProbs);
                string2 = bl2 ? "onnx-emergency" : "onnx";
                onnxNote = Layer2Controller.formatProbs(dArray);
            }
            catch (Throwable throwable) {
                dArray = null;
                string2 = "error-fallback";
                onnxNote = "error: " + String.valueOf(throwable);
            }
        }
        double[] dArray2 = new double[TeamDirective.ALL.length];
        for (int i = 0; i < dArray2.length; ++i) {
            dArray2[i] = dArray == null ? utility[i] : UtilityAI.blend(utility[i], dArray[i], d2);
        }
        String adaptiveBaselineChoice = TeamDirective.ALL[Layer2Controller.argmax(dArray2)];
        AdaptiveTeamBandit.Result adaptiveResult = null;
        if (this.adaptiveTeamBandit != null && this.adaptiveTeamBandit.isEnabled()) {
            try {
                double adaptivePhi = AdaptiveTeamBandit.phi(observationSnapshot, d);
                adaptiveResult = this.adaptiveTeamBandit.prepare(observationSnapshot.matchId, dArray2, l, adaptivePhi, bl2, bl4, this.adaptiveFollower, this.adaptiveShareTeamStrategy, this.adaptiveLeaderTeam);
                if (adaptiveResult != null && adaptiveResult.adaptedScores != null && adaptiveResult.adaptedScores.length == dArray2.length) {
                    dArray2 = adaptiveResult.adaptedScores;
                }
            }
            catch (Throwable throwable) {
                try {
                    adaptiveResult = this.adaptiveTeamBandit.exceptionResult(observationSnapshot.matchId, dArray2, l, AdaptiveTeamBandit.phi(observationSnapshot, d), this.adaptiveLeaderTeam, this.adaptiveShareTeamStrategy, "prepare_exception");
                }
                catch (Throwable ignored) {
                    adaptiveResult = null;
                }
            }
        }
        DecisionDecoder.Beat beat = this.decoder.selectTeam(TeamDirective.ALL, dArray2, l, bl2);
        int n4 = beat.index < 0 ? 0 : beat.index;
        String chosen = TeamDirective.ALL[n4];
        if (bl2) {
            chosen = "Team_Defend";
            n4 = TeamDirective.indexOf(chosen);
        } else if (bl4) {
            chosen = "Team_Defend";
            n4 = TeamDirective.indexOf(chosen);
            outcomeMemory.notePivot(l);
        }
        if (adaptiveResult != null) {
            adaptiveResult.chosenBaseline = adaptiveBaselineChoice;
            adaptiveResult.chosenAdaptive = chosen;
        }
        this.lastAdaptiveResult = adaptiveResult;
        double d3 = dArray2[n4];
        double d4 = Math.max(0.0, Math.min(1.0, d3));
        String string3 = TeamDirective.suggestedOption(chosen);
        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append("chosen=").append(chosen).append(" mode=").append(string2).append(" utility=[").append(Layer2Controller.formatVector(utility)).append("]").append(" onnx=[").append(onnxNote).append("]").append(" blended=[").append(Layer2Controller.formatVector(dArray2)).append("]").append(" weight=").append(Layer2Controller.fmt(d2)).append(" stalemate=").append(Layer2Controller.fmt(this.stalematePressure)).append(" ").append(beat.summary()).append(" evidence=[baseUnderAttack=").append(bl).append(" baseHp=").append(Layer2Controller.fmt(d)).append(" nearBasePower=").append(Layer2Controller.fmt(threatSummary2.nearBasePower)).append(" visibleEnemies=").append(threatSummary2.visibleCount).append(" ownPower=").append(Layer2Controller.fmt(Layer2Controller.ownPower(observationSnapshot, modProfile2))).append(" credits=").append(Layer2Controller.fmt(observationSnapshot.credits)).append(" map=").append(tacticalMapState == null ? "none" : tacticalMapState.domain).append(" belief=").append((String)(this.beliefState == null ? "n/a" : this.beliefState.dominantHypothesis() + "/" + Layer2Controller.fmt(this.beliefState.uncertainty()))).append(" scoutTrigger=").append(bl3).append(" catastrophic_aoe_threat=").append(bl5).append(" pivotFeasible=").append(bl6).append(" pivotCooldown=").append(bl7).append(" pivotPriority=").append(OutcomeMemory.PIVOT_PRIORITY[bl2 ? 0 : (bl5 ? 1 : 3)]).append("]");
        String string4 = stringBuilder.toString();
        TeamDirective teamDirective = new TeamDirective(chosen, d3, d4, string2, string4, string3, l);
        String string5 = Layer2Controller.focusForDirective(chosen);
        UnitRuntimeState unitRuntimeState = Layer2Controller.targetForTeam(observationSnapshot, modProfile2, chosen);
        TacticalFocus tacticalFocus = new TacticalFocus(string5, unitRuntimeState == null ? "" : unitRuntimeState.getTypeId(), unitRuntimeState == null ? observationSnapshot.baseX : unitRuntimeState.getPosition().getX(), unitRuntimeState == null ? observationSnapshot.baseY : unitRuntimeState.getPosition().getY(), unitRuntimeState != null, d3, d4, string2, string4, string3, l);
        this.lastDirective = teamDirective;
        this.lastFocus = tacticalFocus;
        return new Layer2Decision(true, l, teamDirective, tacticalFocus, bl2, string);
    }

    public float[] encodeTeam(ObservationSnapshot observationSnapshot, ModProfile modProfile, ThreatSummary threatSummary, OpponentIntent opponentIntent, FeatureEncoder featureEncoder, String string) {
        ModProfile modProfile2 = modProfile == null ? ModProfile.empty() : modProfile;
        ThreatSummary threatSummary2 = threatSummary == null ? new ThreatSummary(0.0, 0.0, 0.0, 0.0, 0.0, 0, 0.0, 800.0, 0.0, 0.0, 0.0, 0.0, false, null, null, "no threat summary") : threatSummary;
        UnitRuntimeState unitRuntimeState = Layer2Controller.targetForTeam(observationSnapshot, modProfile2, string == null ? "" : string);
        return featureEncoder == null ? new float[64] : FeatureEncoder.sanitize(featureEncoder.encode(observationSnapshot, modProfile2, threatSummary2, opponentIntent, FeatureEncoder.TargetInfo.of(unitRuntimeState), this.beliefState, this.decoder.outcomeMemory(), this.stalematePressure));
    }

    public static String focusForDirective(String string) {
        if ("Team_Defend".equals(string)) {
            return "Defend_Choke";
        }
        if ("Coordinate_Push".equals(string)) {
            return "Push_Objective";
        }
        if ("Economic_Boom".equals(string)) {
            return "Expand_Economy";
        }
        if ("Tech_Race".equals(string)) {
            return "Tech_Up";
        }
        if ("Map_Control".equals(string)) {
            return "Send_Scout";
        }
        return "NO_ACTION";
    }

    private static UnitRuntimeState targetForTeam(ObservationSnapshot observationSnapshot, ModProfile modProfile, String string) {
        if ("Team_Defend".equals(string)) {
            return Layer2Controller.nearestEnemyTo(observationSnapshot, observationSnapshot.baseX, observationSnapshot.baseY);
        }
        if ("Coordinate_Push".equals(string)) {
            return Layer2Controller.priorityEnemy(observationSnapshot, modProfile);
        }
        return null;
    }

    private static double[] validateProbabilities(float[] fArray) {
        double[] dArray = new double[fArray.length];
        for (int i = 0; i < fArray.length; ++i) {
            float f = fArray[i];
            if (Float.isNaN(f) || Float.isInfinite(f) || f < -1.0E-5f || f > 1.00001f) {
                throw new IllegalStateException("invalid ONNX probability at " + i + ": " + f);
            }
            dArray[i] = Math.max(0.0, Math.min(1.0, (double)f));
        }
        return dArray;
    }

    private static String formatProbs(double[] dArray) {
        StringBuilder stringBuilder = new StringBuilder();
        for (int i = 0; i < TeamDirective.ALL.length; ++i) {
            if (i > 0) {
                stringBuilder.append(", ");
            }
            stringBuilder.append(TeamDirective.ALL[i]).append("=").append(Layer2Controller.fmt(dArray[i]));
        }
        return stringBuilder.toString();
    }

    static String formatVector(double[] dArray) {
        if (dArray == null) {
            return "";
        }
        StringBuilder stringBuilder = new StringBuilder();
        for (int i = 0; i < dArray.length; ++i) {
            if (i > 0) {
                stringBuilder.append(", ");
            }
            stringBuilder.append(Layer2Controller.fmt(dArray[i]));
        }
        return stringBuilder.toString();
    }

    static boolean activeModCanCounter(ObservationSnapshot observationSnapshot, ModProfile modProfile) {
        if (observationSnapshot == null) {
            return false;
        }
        ModProfile modProfile2 = modProfile == null ? ModProfile.empty() : modProfile;
        for (UnitRuntimeState unitRuntimeState : observationSnapshot.own) {
            if (unitRuntimeState == null || unitRuntimeState.isBuilding()) continue;
            UnitProfile unitProfile = modProfile2.get(unitRuntimeState.getTypeId());
            Boolean bl = unitRuntimeState.getCanAttack();
            if (unitProfile != null && unitProfile.canAttack) {
                return true;
            }
            if (bl == null || !bl.booleanValue()) continue;
            return true;
        }
        for (UnitRuntimeState unitRuntimeState : observationSnapshot.own) {
            if (unitRuntimeState == null || unitRuntimeState.getAvailableActions() == null) continue;
            for (UnitAvailableAction unitAvailableAction : unitRuntimeState.getAvailableActions()) {
                UnitProfile unitProfile;
                if (unitAvailableAction == null || !unitAvailableAction.getAvailable() || unitAvailableAction.getUnitTypeId() == null || (unitProfile = modProfile2.get(unitAvailableAction.getUnitTypeId())) != null && !unitProfile.canAttack) continue;
                return true;
            }
        }
        return false;
    }

    private static double ownPower(ObservationSnapshot observationSnapshot, ModProfile modProfile) {
        double d = 0.0;
        for (UnitRuntimeState unitRuntimeState : observationSnapshot.own) {
            if (unitRuntimeState == null || unitRuntimeState.isBuilding()) continue;
            UnitProfile unitProfile = modProfile.get(unitRuntimeState.getTypeId());
            d += unitProfile != null && unitProfile.cost > 0.0 ? unitProfile.cost : 300.0;
        }
        if (d <= 0.0 && observationSnapshot.counters != null) {
            return observationSnapshot.ownCombatPower();
        }
        return d;
    }

    private static UnitRuntimeState nearestEnemyTo(ObservationSnapshot observationSnapshot, float f, float f2) {
        UnitRuntimeState unitRuntimeState = null;
        double d = Double.MAX_VALUE;
        for (UnitRuntimeState unitRuntimeState2 : observationSnapshot.visibleEnemies) {
            double d2;
            if (unitRuntimeState2 == null || unitRuntimeState2.getPosition() == null || !((d2 = Math.hypot(unitRuntimeState2.getPosition().getX() - f, unitRuntimeState2.getPosition().getY() - f2)) < d)) continue;
            d = d2;
            unitRuntimeState = unitRuntimeState2;
        }
        return unitRuntimeState;
    }

    private static UnitRuntimeState priorityEnemy(ObservationSnapshot observationSnapshot, ModProfile modProfile) {
        UnitRuntimeState unitRuntimeState = null;
        double d = -1.0;
        for (UnitRuntimeState unitRuntimeState2 : observationSnapshot.visibleEnemies) {
            if (unitRuntimeState2 == null || unitRuntimeState2.getPosition() == null) continue;
            double d2 = modProfile.attackPriority(unitRuntimeState2.getTypeId());
            double d3 = unitRuntimeState2.isBuilding() ? 0.05 : 0.0;
            double d4 = d2 + d3;
            double d5 = Math.hypot(unitRuntimeState2.getPosition().getX() - observationSnapshot.baseX, unitRuntimeState2.getPosition().getY() - observationSnapshot.baseY);
            double d6 = d4 * 1000.0 + Math.max(0.0, 1000.0 - Math.min(1000.0, d5));
            if (!(d6 > d)) continue;
            d = d6;
            unitRuntimeState = unitRuntimeState2;
        }
        return unitRuntimeState;
    }

    private static int argmax(double[] values) {
        int best = 0;
        if (values == null || values.length == 0) {
            return best;
        }
        for (int i = 1; i < values.length; ++i) {
            if (values[i] > values[best]) {
                best = i;
            }
        }
        return best;
    }

    private static String fmt(double d) {
        return String.format(Locale.ROOT, "%.2f", d);
    }
}

