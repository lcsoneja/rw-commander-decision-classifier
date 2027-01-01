/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  io.github.rwx.mod.api.Api
 *  io.github.rwx.mod.api.UnitRuntimeState
 */
package rwcommander.engine;

import io.github.rwx.mod.api.Api;
import io.github.rwx.mod.api.UnitRuntimeState;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import rwcommander.CommanderConfig;
import rwcommander.DecisionEngine;
import rwcommander.DecisionJournal;
import rwcommander.EngineBridge;
import rwcommander.ObservationSnapshot;
import rwcommander.UnitStatTable;
import rwcommander.arch.BeliefState;
import rwcommander.arch.EconomyProjector;
import rwcommander.arch.FeatureEncoder;
import rwcommander.arch.FocusModelLoader;
import rwcommander.arch.ModProfile;
import rwcommander.arch.ModProfiler;
import rwcommander.arch.OpponentIntent;
import rwcommander.arch.OpponentModel;
import rwcommander.arch.OutcomeMemory;
import rwcommander.arch.TacticalMapAnalyzer;
import rwcommander.arch.TacticalMapState;
import rwcommander.arch.TerrainGrid;
import rwcommander.arch.ThreatMatrix;
import rwcommander.arch.ThreatSummary;
import rwcommander.engine.Layer1Controller;
import rwcommander.engine.Layer1Decision;
import rwcommander.engine.Layer2Controller;
import rwcommander.engine.Layer2Decision;
import rwcommander.engine.TacticalFocus;
import rwcommander.engine.TeamDirective;
import rwcommander.engine.TeamStrategyBoard;

public final class CommanderArchitecture {
    private final CommanderConfig cfg;
    private final ModProfiler profiler;
    private final OpponentModel opponentModel;
    private final FeatureEncoder encoder;
    private final DecisionEngine engine;
    private final OutcomeMemory outcomeMemory;
    private final BeliefState beliefState;
    private ThreatMatrix threatMatrix = ThreatMatrix.empty();
    private long lastThreatTick = Long.MIN_VALUE;
    private EconomyProjector.Projection economy;
    private final Layer2Controller layer2Controller;
    private final Layer1Controller layer1Controller;
    private final AdaptiveTeamBandit adaptiveTeamBandit;
    private FocusModelLoader.Loaded loadedModels;
    private boolean loaded = false;
    private boolean closed = false;
    private String modelStatus = "not loaded";
    private ModProfile profile = ModProfile.empty();
    private ThreatSummary threat;
    private List<OpponentIntent> intents = Collections.emptyList();
    private TacticalMapState tacticalMap = TacticalMapState.unavailable("not loaded");
    private String tacticalMapPath = "";
    private long tacticalMapWallMs = Long.MIN_VALUE;
    private Layer2Decision lastLayer2 = Layer2Decision.skipped(0L);
    private Layer1Decision lastLayer1 = Layer1Decision.skipped(0L, "");
    private TeamStrategyBoard teamBoard;
    private DecisionJournal journal;
    private int teamId = 1;
    private int allyGroup = 1;
    private boolean shareTeamStrategy = true;
    private long lastEvaluateTick = 0L;
    private String architectureSummary = "";
    private String lastProfileNote = "";
    private final List<String> pendingLogLines = new ArrayList<String>();
    private long stalemateAnchorTick = Long.MIN_VALUE;
    private double stalematePressure = 0.0;
    private boolean lastBaseUnderAttack = false;
    private Set<String> lastOwnTypeSet = Collections.emptySet();
    private Set<String> lastEnemyTypeSet = Collections.emptySet();

    public CommanderArchitecture(CommanderConfig commanderConfig, UnitStatTable unitStatTable, DecisionEngine decisionEngine) {
        this.cfg = commanderConfig;
        this.engine = decisionEngine;
        this.teamId = commanderConfig == null ? 1 : commanderConfig.targetTeam;
        this.profiler = new ModProfiler(unitStatTable == null ? UnitStatTable.empty() : unitStatTable);
        this.opponentModel = new OpponentModel();
        this.encoder = new FeatureEncoder();
        this.outcomeMemory = new OutcomeMemory();
        this.beliefState = new BeliefState();
        if (commanderConfig != null) {
            this.outcomeMemory.configure(commanderConfig.archOutcomeLossFraction, commanderConfig.archOutcomeWindowTicks, commanderConfig.archOutcomeHazardSeconds, commanderConfig.archOutcomeSuperweaponSeconds, commanderConfig.archOutcomeSectorPx);
        }
        this.layer2Controller = new Layer2Controller(commanderConfig);
        this.layer1Controller = new Layer1Controller(commanderConfig);
        this.adaptiveTeamBandit = new AdaptiveTeamBandit(commanderConfig);
        this.layer2Controller.setAdaptiveTeamBandit(this.adaptiveTeamBandit);
        this.layer2Controller.setOutcomeMemory(this.outcomeMemory);
        this.layer1Controller.setOutcomeMemory(this.outcomeMemory);
        this.layer2Controller.setBeliefState(this.beliefState);
        this.layer1Controller.setBeliefState(this.beliefState);
    }

    public synchronized void load(Api api, String string) {
        if (this.loaded) {
            return;
        }
        this.loaded = true;
        this.closed = false;
        try {
            String string2;
            this.loadedModels = FocusModelLoader.load(api, string);
            String string3 = string2 = this.loadedModels.error == null ? "" : this.loadedModels.error;
            if (this.loadedModels.team != null) {
                this.layer2Controller.setModel(this.loadedModels.team, string2);
            } else {
                this.layer2Controller.setModel(null, string2);
            }
            if (this.loadedModels.individual != null) {
                this.layer1Controller.setModel(this.loadedModels.individual, string2);
            } else {
                this.layer1Controller.setModel(null, string2);
            }
            this.modelStatus = this.loadedModels.ready() ? "ready source=" + this.loadedModels.source + " teamIn=" + this.loadedModels.team.inputSize() + " teamOut=" + this.loadedModels.team.outputSize() + " individualIn=" + this.loadedModels.individual.inputSize() + " individualOut=" + this.loadedModels.individual.outputSize() : "unavailable (" + string2 + "); 100% Utility AI fallback";
        }
        catch (Throwable throwable) {
            this.loadedModels = null;
            this.layer2Controller.setModel(null, String.valueOf(throwable));
            this.layer1Controller.setModel(null, String.valueOf(throwable));
            this.modelStatus = "unavailable (" + String.valueOf(throwable) + "); 100% Utility AI fallback";
        }
        if (this.cfg != null) {
            this.outcomeMemory.configure(this.cfg.archOutcomeLossFraction, this.cfg.archOutcomeWindowTicks, this.cfg.archOutcomeHazardSeconds, this.cfg.archOutcomeSuperweaponSeconds, this.cfg.archOutcomeSectorPx);
        }
    }

    public String modelStatus() {
        return this.modelStatus;
    }

    public boolean modelsReady() {
        return this.loadedModels != null && this.loadedModels.ready();
    }

    public OutcomeMemory outcomeMemory() {
        return this.outcomeMemory;
    }

    public BeliefState beliefState() {
        return this.beliefState;
    }

    public ThreatMatrix threatMatrix() {
        return this.threatMatrix;
    }

    public EconomyProjector.Projection economyProjection() {
        return this.economy;
    }

    public void reset() {
        this.profiler.reset();
        this.opponentModel.reset();
        this.outcomeMemory.reset();
        this.beliefState.reset();
        this.threatMatrix = ThreatMatrix.empty();
        this.lastThreatTick = Long.MIN_VALUE;
        this.economy = null;
        this.layer2Controller.setEconomyProjection(null);
        this.layer1Controller.setEconomyProjection(null);
        this.layer2Controller.reset();
        this.layer1Controller.reset();
        this.adaptiveTeamBandit.reset();
        this.profile = ModProfile.empty();
        this.threat = null;
        this.intents = Collections.emptyList();
        this.tacticalMap = TacticalMapState.unavailable("not loaded");
        this.tacticalMapPath = "";
        this.tacticalMapWallMs = Long.MIN_VALUE;
        this.lastLayer2 = Layer2Decision.skipped(0L);
        this.lastLayer1 = Layer1Decision.skipped(0L, "");
        this.architectureSummary = "";
        this.lastProfileNote = "";
        this.pendingLogLines.clear();
        this.stalemateAnchorTick = Long.MIN_VALUE;
        this.stalematePressure = 0.0;
        this.lastBaseUnderAttack = false;
        this.lastOwnTypeSet = Collections.emptySet();
        this.lastEnemyTypeSet = Collections.emptySet();
    }

    public void onMatchEnd() {
        this.reset();
    }

    public synchronized void close() {
        if (this.closed) {
            return;
        }
        this.closed = true;
        this.loaded = false;
        this.reset();
        if (this.loadedModels != null) {
            try {
                this.loadedModels.close();
            }
            catch (Throwable throwable) {
                // empty catch block
            }
            this.loadedModels = null;
        }
        this.modelStatus = "closed";
    }

    public ModProfile profile() {
        return this.profile;
    }

    public ThreatSummary threat() {
        return this.threat;
    }

    public List<OpponentIntent> intents() {
        return this.intents;
    }

    public TacticalMapState tacticalMap() {
        return this.tacticalMap;
    }

    public Layer2Decision lastLayer2() {
        return this.lastLayer2;
    }

    public Layer1Decision lastLayer1() {
        return this.lastLayer1;
    }

    public String architectureSummary() {
        return this.architectureSummary;
    }

    public String lastProfileNote() {
        return this.lastProfileNote;
    }

    public FeatureEncoder encoder() {
        return this.encoder;
    }

    public AdaptiveTeamBandit adaptiveTeamBandit() {
        return this.adaptiveTeamBandit;
    }

    public void finishAdaptiveMatch(ObservationSnapshot observationSnapshot, boolean terminal, boolean defeated) {
        DecisionJournal journal = this.journal;
        try {
            this.adaptiveTeamBandit.finishMatch(observationSnapshot, terminal, defeated, journal);
        }
        catch (Throwable throwable) {
            this.adaptiveTeamBandit.exceptionResult(observationSnapshot == null ? "" : observationSnapshot.matchId,
                    null, observationSnapshot == null ? 0L : observationSnapshot.tick, 0.0, this.teamId,
                    this.shareTeamStrategy, "finish_adaptive_exception");
        }
    }

    public Layer2Controller layer2Controller() {
        return this.layer2Controller;
    }

    public void setTeamBoard(TeamStrategyBoard teamStrategyBoard, int n, int n2, boolean bl) {
        this.teamBoard = teamStrategyBoard;
        this.teamId = n;
        this.allyGroup = n2;
        this.shareTeamStrategy = bl;
    }

    public TeamStrategyBoard teamBoard() {
        return this.teamBoard;
    }

    public void setDecisionJournal(DecisionJournal decisionJournal) {
        this.journal = decisionJournal;
    }

    public DecisionJournal decisionJournal() {
        return this.journal;
    }

    public int teamId() {
        return this.teamId;
    }

    public int allyGroup() {
        return this.allyGroup;
    }

    public boolean shareTeamStrategy() {
        return this.shareTeamStrategy;
    }

    public Layer1Controller layer1Controller() {
        return this.layer1Controller;
    }

    public double stalematePressure() {
        return this.stalematePressure;
    }

    public double superweaponThreat() {
        return this.outcomeMemory.superweaponThreat();
    }

    public void updatePerception(ObservationSnapshot observationSnapshot, String string) {
        if (observationSnapshot == null) {
            return;
        }
        ModProfiler.RefreshResult refreshResult = this.profiler.refreshIfNeeded(observationSnapshot);
        if (refreshResult != null && refreshResult.profile != null) {
            this.profile = refreshResult.profile;
            if (refreshResult.changed) {
                this.lastProfileNote = refreshResult.note;
            }
        }
        this.refreshMap(string);
        observationSnapshot.tacticalMap = this.tacticalMap;
        this.threat = this.opponentModel.summarize(observationSnapshot, this.profile, observationSnapshot.stats);
        this.intents = this.opponentModel.update(observationSnapshot, this.threat, this.profile, observationSnapshot.stats);
        ThreatMatrix threatMatrix = ThreatMatrix.analyze(observationSnapshot, this.profile, this.threat);
        double d = this.lastThreatTick == Long.MIN_VALUE ? 0.0 : Math.exp((double)(-Math.max(0L, observationSnapshot.tick - this.lastThreatTick)) / 1800.0);
        this.threatMatrix = ThreatMatrix.withDecay(threatMatrix, this.threatMatrix, d);
        this.lastThreatTick = observationSnapshot.tick;
        this.beliefState.update(observationSnapshot, this.profile, this.threat, this.intents, this.threatMatrix, observationSnapshot.tick);
        this.economy = EconomyProjector.project(observationSnapshot, this.profile, EconomyProjector.estimateQueuedSpend(observationSnapshot, this.profile));
        this.layer2Controller.setEconomyProjection(this.economy);
        this.layer1Controller.setEconomyProjection(this.economy);
        this.outcomeMemory.update(observationSnapshot, this.profile, observationSnapshot.tick);
        this.updateStalemate(observationSnapshot, observationSnapshot.tick);
    }

    public boolean eventRefresh(ObservationSnapshot observationSnapshot, String string, boolean bl) {
        if (observationSnapshot == null) {
            return false;
        }
        HashSet<String> hashSet = new HashSet<String>();
        for (UnitRuntimeState object2 : observationSnapshot.own) {
            if (object2 == null || object2.getTypeId() == null) continue;
            hashSet.add(object2.getTypeId());
        }
        HashSet hashSet2 = new HashSet();
        for (UnitRuntimeState unitRuntimeState : observationSnapshot.visibleEnemies) {
            if (unitRuntimeState == null || unitRuntimeState.getTypeId() == null) continue;
            hashSet2.add(unitRuntimeState.getTypeId());
        }
        boolean bl2 = !hashSet.equals(this.lastOwnTypeSet) || !hashSet2.equals(this.lastEnemyTypeSet);
        this.lastOwnTypeSet = hashSet;
        this.lastEnemyTypeSet = hashSet2;
        String string2 = string == null ? "" : string;
        boolean bl3 = !string2.equals(this.tacticalMapPath);
        this.lastBaseUnderAttack = bl;
        this.updatePerception(observationSnapshot, string2);
        return bl2 || bl3;
    }

    private void updateStalemate(ObservationSnapshot observationSnapshot, long l) {
        long l2;
        long l3;
        boolean bl;
        boolean bl2 = bl = this.threat != null && this.threat.hasVisible || !observationSnapshot.visibleEnemies.isEmpty() || this.lastBaseUnderAttack;
        if (this.stalemateAnchorTick == Long.MIN_VALUE || bl) {
            this.stalemateAnchorTick = l;
            this.stalematePressure = 0.0;
            return;
        }
        long l4 = Math.max(0L, l - this.stalemateAnchorTick);
        this.stalematePressure = l4 <= (l3 = (l2 = Math.max(60L, (long)this.cfg.archStalemateTicks)) / 2L) ? 0.0 : Math.max(0.0, Math.min(1.0, (double)(l4 - l3) / (double)Math.max(1L, l2 - l3)));
    }

    private void refreshMap(String string) {
        String string2 = string == null ? "" : string;
        long l = System.currentTimeMillis();
        if (this.tacticalMap != null && this.tacticalMap.isAvailable() && string2.equals(this.tacticalMapPath)) {
            return;
        }
        if (string2.equals(this.tacticalMapPath) && this.tacticalMap != null && !this.tacticalMap.isAvailable() && l - this.tacticalMapWallMs < 5000L) {
            return;
        }
        EngineBridge.TerrainView terrainView = EngineBridge.readTerrain();
        TerrainGrid terrainGrid = TerrainGrid.fromView(terrainView);
        this.tacticalMap = TacticalMapAnalyzer.analyze(terrainGrid);
        this.tacticalMapPath = string2;
        this.tacticalMapWallMs = l;
    }

    /*
     * WARNING - void declaration
     */
    public List<String> evaluate(ObservationSnapshot observationSnapshot, boolean bl, double d, long l) {
        boolean bl2;
        ArrayList<String> arrayList = new ArrayList<String>();
        if (observationSnapshot == null) {
            return arrayList;
        }
        if (this.profile == null || this.profile.size() == 0) {
            this.updatePerception(observationSnapshot, EngineBridge.currentMapPath());
        }
        if (observationSnapshot.tacticalMap == null) {
            observationSnapshot.tacticalMap = this.tacticalMap;
        }
        ThreatSummary threatSummary = this.threat == null ? new ThreatSummary(0.0, 0.0, 0.0, 0.0, 0.0, 0, 0.0, 800.0, 0.0, 0.0, 0.0, 0.0, false, null, null, "no threat summary") : this.threat;
        this.lastBaseUnderAttack = bl;
        boolean bl3 = bl && d < this.cfg.archEmergencyBaseHpFraction;
        String string = bl3 ? "base under attack and HQ hull " + String.format(Locale.ROOT, "%.0f%%", d * 100.0) : "";
        this.layer2Controller.setStalematePressure(this.stalematePressure);
        this.layer1Controller.setStalematePressure(this.stalematePressure);
        this.lastEvaluateTick = l;
        int shareLeader = this.teamBoard != null && this.shareTeamStrategy ? this.teamBoard.leaderTeam(this.allyGroup, l) : -1;
        boolean shareFollower = shareLeader >= 0 && shareLeader != this.teamId;
        this.layer2Controller.setAdaptiveTeamContext(this.shareTeamStrategy, shareFollower, shareLeader);
        if (this.layer2Controller.shouldRun(l, bl3)) {
            Layer2Decision layer2Decision = this.layer2Controller.decide(observationSnapshot, this.profile, threatSummary, this.intents, this.tacticalMap, this.encoder, this.engine, bl, d, l, bl3, string);
            if (layer2Decision.ran && this.teamBoard != null && this.shareTeamStrategy && layer2Decision.directive != null) {
                this.teamBoard.publish(this.allyGroup, this.teamId, layer2Decision.directive, l);
                TeamStrategyBoard.SharedDirective object22 = this.teamBoard.resolve(this.allyGroup, this.teamId, l, layer2Decision.directive);
                if (!layer2Decision.emergency && object22 != null && object22.fromAlly && object22.directive != null && !object22.directive.directive.equals(layer2Decision.directive.directive)) {
                    TeamDirective localDirective = layer2Decision.directive;
                    TacticalFocus tacticalFocus = new TacticalFocus(Layer2Controller.focusForDirective(object22.directive.directive), layer2Decision.focus.targetTypeId, layer2Decision.focus.targetX, layer2Decision.focus.targetY, layer2Decision.focus.hasTarget, object22.directive.priority, object22.directive.confidence, layer2Decision.focus.mode, "team-share leader=T" + object22.leaderTeam + " local=" + localDirective.directive + " | " + object22.directive.evidence, TeamDirective.suggestedOption(object22.directive.directive), l);
                    layer2Decision = new Layer2Decision(layer2Decision.ran, layer2Decision.tick, object22.directive, tacticalFocus, layer2Decision.emergency, layer2Decision.emergencyReason);
                    arrayList.add("[TeamShare] team " + this.teamId + " adopts leader T" + object22.leaderTeam + " directive " + object22.directive.directive + " (local " + localDirective.directive + ")");
                }
            }
            if (layer2Decision.ran) {
                try {
                    AdaptiveTeamBandit.Result adaptiveResult = this.layer2Controller.lastAdaptiveResult();
                    if (adaptiveResult != null && adaptiveResult.tick == l) {
                        String effectiveDirective = layer2Decision.directive == null ? "" : layer2Decision.directive.directive;
                        this.adaptiveTeamBandit.completeDecision(adaptiveResult, this.journal, adaptiveResult.chosenBaseline, adaptiveResult.chosenAdaptive, effectiveDirective);
                    }
                }
                catch (Throwable throwable) {
                    this.adaptiveTeamBandit.exceptionResult(observationSnapshot.matchId, null, l, 0.0, shareLeader, this.shareTeamStrategy, "complete_exception");
                }
            }
            this.lastLayer2 = layer2Decision;
            if (layer2Decision.ran) {
                arrayList.add(layer2Decision.summary());
            }
        }
        if (this.layer1Controller.shouldRun(l, bl3 || bl)) {
            TeamDirective effective = this.effectiveDirective(l);
            String throwable = effective == null ? "" : effective.directive;
            Layer1Decision layer1Decision = this.layer1Controller.decide(observationSnapshot, this.profile, threatSummary, this.tacticalMap, this.encoder, this.engine, bl, d, throwable, l, bl3 || bl, bl3 ? string : (bl ? "base under attack" : ""));
            this.lastLayer1 = layer1Decision;
            if (layer1Decision.ran) {
                arrayList.add(layer1Decision.summary());
            }
        }
        for (String string2 : this.outcomeMemory.drainEvents()) {
            arrayList.add("[OutcomeMemory] " + string2);
        }
        bl2 = this.lastLayer2 != null && this.lastLayer2.ran || this.lastLayer1 != null && this.lastLayer1.ran;
        if (bl2) {
            this.architectureSummary = this.lastLayer2.summary() + " || " + this.lastLayer1.summary() + " || " + this.evidenceSummary();
        }
        if (!arrayList.isEmpty()) {
            this.pendingLogLines.addAll(arrayList);
        }
        if (bl2 && this.journal != null) {
            try {
                String string3 = "";
                if (this.teamBoard != null && this.shareTeamStrategy) {
                    string3 = this.teamBoard.summary(this.allyGroup, this.teamId, l);
                }
                this.journal.appendArchitecture(l, observationSnapshot.matchId, this.teamId, bl, this.lastLayer2, this.lastLayer1, this.stalematePressure, this.modelStatus, this.tacticalMapPath, arrayList, string3);
            }
            catch (Throwable throwable) {
                arrayList.add("[Architecture] journal append failed: " + String.valueOf(throwable));
            }
        }
        return arrayList;
    }

    public TeamDirective effectiveDirective(long l) {
        TeamDirective teamDirective;
        TeamDirective teamDirective2 = teamDirective = this.lastLayer2 == null || this.lastLayer2.directive == null ? TeamDirective.none(l, "skipped") : this.lastLayer2.directive;
        if (this.teamBoard == null || !this.shareTeamStrategy) {
            return teamDirective;
        }
        TeamStrategyBoard.SharedDirective sharedDirective = this.teamBoard.resolve(this.allyGroup, this.teamId, l, teamDirective);
        if (sharedDirective != null && sharedDirective.directive != null) {
            return sharedDirective.directive;
        }
        return teamDirective;
    }

    public String focusHintOption() {
        String string;
        if (this.lastLayer2 == null || !this.lastLayer2.ran) {
            return "";
        }
        TeamDirective teamDirective = this.effectiveDirective(this.lastEvaluateTick);
        if (teamDirective != null && !teamDirective.directive.equals(this.lastLayer2.directive.directive) && !(string = TeamDirective.suggestedOption(teamDirective.directive)).isEmpty()) {
            return string;
        }
        return this.lastLayer2.focus.suggestedOptionId;
    }

    public String layer1FocusHintOption() {
        if (this.lastLayer1 == null || !this.lastLayer1.ran) {
            return "";
        }
        return this.lastLayer1.focus.suggestedOptionId;
    }

    public String evidenceSummary() {
        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append("models=").append(this.modelStatus);
        if (this.lastLayer2 != null && this.lastLayer2.ran && this.lastLayer2.directive != null) {
            stringBuilder.append(" | L2{").append(this.lastLayer2.directive.evidence).append("}");
        }
        if (this.lastLayer1 != null && this.lastLayer1.ran && this.lastLayer1.focus != null) {
            stringBuilder.append(" | L1{").append(this.lastLayer1.focus.evidence).append("}");
        }
        stringBuilder.append(" | outcomeMemory{").append(this.outcomeMemory.summary()).append("}");
        stringBuilder.append(" | belief{").append(this.beliefState.summary()).append("}");
        if (this.economy != null) {
            stringBuilder.append(" | economy{").append(this.economy.summary()).append("}");
        }
        stringBuilder.append(" | threatMatrix{").append(this.threatMatrix.summary()).append("}");
        if (this.teamBoard != null) {
            stringBuilder.append(" | teamShare{").append(this.teamBoard.summary(this.allyGroup, this.teamId, this.lastEvaluateTick)).append("}");
        }
        return stringBuilder.toString();
    }

    public List<String> drainLogLines() {
        ArrayList<String> arrayList = new ArrayList<String>(this.pendingLogLines);
        this.pendingLogLines.clear();
        return arrayList;
    }
}

