package rwcommander.engine;

import io.github.rwx.mod.api.Api;
import io.github.rwx.mod.api.UnitRuntimeState;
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
import rwcommander.arch.UnitProfile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Modular, mod-agnostic two-layer commander architecture with an explicit 5-phase lifecycle:
 * LOAD -> INIT -> LIVE LOOP (two speeds) -> EVENT REFRESH -> CLOSE/CLEANUP.
 *
 * <p>Regular code owns mod profiling, tactical map, Outcome Memory, utility scoring,
 * feasibility and safety. Optional ONNX models act as a probability advisor blended with
 * live Utility scores; any missing/failing model degrades to 100% Utility AI.</p>
 */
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
    private Layer2Decision lastLayer2 = Layer2Decision.skipped(0);
    private Layer1Decision lastLayer1 = Layer1Decision.skipped(0, "");
    private TeamStrategyBoard teamBoard;
    private DecisionJournal journal;
    private int teamId = 1;
    private int allyGroup = 1;
    private boolean shareTeamStrategy = true;
    private long lastEvaluateTick = 0;
    private String architectureSummary = "";
    private String lastProfileNote = "";
    private final List<String> pendingLogLines = new ArrayList<>();

    // Stalemate timer (Phase 3 fast loop; no combat activity for a long time increases pressure).
    private long stalemateAnchorTick = Long.MIN_VALUE;
    private double stalematePressure = 0.0;
    private boolean lastBaseUnderAttack = false;
    private Set<String> lastOwnTypeSet = Collections.emptySet();
    private Set<String> lastEnemyTypeSet = Collections.emptySet();

    public CommanderArchitecture(CommanderConfig cfg, UnitStatTable table, DecisionEngine engine) {
        this.cfg = cfg;
        this.engine = engine;
        this.teamId = cfg == null ? 1 : cfg.targetTeam;
        this.profiler = new ModProfiler(table == null ? UnitStatTable.empty() : table);
        this.opponentModel = new OpponentModel();
        this.encoder = new FeatureEncoder();
        this.outcomeMemory = new OutcomeMemory();
        this.beliefState = new BeliefState();
        if (cfg != null) {
            outcomeMemory.configure(cfg.archOutcomeLossFraction, cfg.archOutcomeWindowTicks,
                    cfg.archOutcomeHazardSeconds, cfg.archOutcomeSuperweaponSeconds, cfg.archOutcomeSectorPx);
        }
        this.layer2Controller = new Layer2Controller(cfg);
        this.layer1Controller = new Layer1Controller(cfg);
        this.layer2Controller.setOutcomeMemory(outcomeMemory);
        this.layer1Controller.setOutcomeMemory(outcomeMemory);
        this.layer2Controller.setBeliefState(beliefState);
        this.layer1Controller.setBeliefState(beliefState);
    }

    // ------------------------------------------------------------------
    // PHASE 1: LOAD (startup, before match)
    // ------------------------------------------------------------------

    /**
     * Loads the optional ONNX focus models once. Failure is non-fatal: controllers keep
     * working on 100% Utility AI.
     */
    public synchronized void load(Api api, String launchDir) {
        if (loaded) return;
        loaded = true;
        closed = false;
        try {
            loadedModels = FocusModelLoader.load(api, launchDir);
            String error = loadedModels.error == null ? "" : loadedModels.error;
            if (loadedModels.team != null) {
                layer2Controller.setModel(loadedModels.team, error);
            } else {
                layer2Controller.setModel(null, error);
            }
            if (loadedModels.individual != null) {
                layer1Controller.setModel(loadedModels.individual, error);
            } else {
                layer1Controller.setModel(null, error);
            }
            modelStatus = loadedModels.ready()
                    ? "ready source=" + loadedModels.source
                    + " teamIn=" + loadedModels.team.inputSize() + " teamOut=" + loadedModels.team.outputSize()
                    + " individualIn=" + loadedModels.individual.inputSize()
                    + " individualOut=" + loadedModels.individual.outputSize()
                    : "unavailable (" + error + "); 100% Utility AI fallback";
        } catch (Throwable t) {
            loadedModels = null;
            layer2Controller.setModel(null, String.valueOf(t));
            layer1Controller.setModel(null, String.valueOf(t));
            modelStatus = "unavailable (" + t + "); 100% Utility AI fallback";
        }
        if (cfg != null) {
            outcomeMemory.configure(cfg.archOutcomeLossFraction, cfg.archOutcomeWindowTicks,
                    cfg.archOutcomeHazardSeconds, cfg.archOutcomeSuperweaponSeconds, cfg.archOutcomeSectorPx);
        }
    }

    public String modelStatus() {
        return modelStatus;
    }

    /** True when both focus ONNX models loaded successfully. */
    public boolean modelsReady() {
        return loadedModels != null && loadedModels.ready();
    }

    public OutcomeMemory outcomeMemory() {
        return outcomeMemory;
    }

    public BeliefState beliefState() {
        return beliefState;
    }

    public ThreatMatrix threatMatrix() {
        return threatMatrix;
    }

    public EconomyProjector.Projection economyProjection() {
        return economy;
    }

    // ------------------------------------------------------------------
    // PHASE 2: INIT + lifecycle reset
    // ------------------------------------------------------------------

    public void reset() {
        profiler.reset();
        opponentModel.reset();
        outcomeMemory.reset();
        beliefState.reset();
        threatMatrix = ThreatMatrix.empty();
        lastThreatTick = Long.MIN_VALUE;
        economy = null;
        layer2Controller.setEconomyProjection(null);
        layer1Controller.setEconomyProjection(null);
        layer2Controller.reset();
        layer1Controller.reset();
        profile = ModProfile.empty();
        threat = null;
        intents = Collections.emptyList();
        tacticalMap = TacticalMapState.unavailable("not loaded");
        tacticalMapPath = "";
        tacticalMapWallMs = Long.MIN_VALUE;
        lastLayer2 = Layer2Decision.skipped(0);
        lastLayer1 = Layer1Decision.skipped(0, "");
        architectureSummary = "";
        lastProfileNote = "";
        pendingLogLines.clear();
        stalemateAnchorTick = Long.MIN_VALUE;
        stalematePressure = 0.0;
        lastBaseUnderAttack = false;
        lastOwnTypeSet = Collections.emptySet();
        lastEnemyTypeSet = Collections.emptySet();
    }

    /** Called when a match ends: clears all per-match state/statics so the next match starts fresh. */
    public void onMatchEnd() {
        reset();
    }

    /** Phase 5: releases ONNX sessions and all per-match memory. Safe to call more than once. */
    public synchronized void close() {
        if (closed) return;
        closed = true;
        loaded = false;
        reset();
        if (loadedModels != null) {
            try {
                loadedModels.close();
            } catch (Throwable ignored) {
            }
            loadedModels = null;
        }
        modelStatus = "closed";
    }

    public ModProfile profile() {
        return profile;
    }

    public ThreatSummary threat() {
        return threat;
    }

    public List<OpponentIntent> intents() {
        return intents;
    }

    public TacticalMapState tacticalMap() {
        return tacticalMap;
    }

    public Layer2Decision lastLayer2() {
        return lastLayer2;
    }

    public Layer1Decision lastLayer1() {
        return lastLayer1;
    }

    public String architectureSummary() {
        return architectureSummary;
    }

    public String lastProfileNote() {
        return lastProfileNote;
    }

    public FeatureEncoder encoder() {
        return encoder;
    }

    public Layer2Controller layer2Controller() {
        return layer2Controller;
    }

    /** Enables shared Team-Layer strategy for this commander instance. */
    public void setTeamBoard(TeamStrategyBoard teamBoard, int teamId, int allyGroup, boolean shareTeamStrategy) {
        this.teamBoard = teamBoard;
        this.teamId = teamId;
        this.allyGroup = allyGroup;
        this.shareTeamStrategy = shareTeamStrategy;
    }

    public TeamStrategyBoard teamBoard() {
        return teamBoard;
    }

    /** Architecture decisions are appended to this journal (architecture-&lt;matchId&gt;.jsonl). */
    public void setDecisionJournal(DecisionJournal journal) {
        this.journal = journal;
    }

    public DecisionJournal decisionJournal() {
        return journal;
    }

    public int teamId() {
        return teamId;
    }

    public int allyGroup() {
        return allyGroup;
    }

    public boolean shareTeamStrategy() {
        return shareTeamStrategy;
    }

    public Layer1Controller layer1Controller() {
        return layer1Controller;
    }

    public double stalematePressure() {
        return stalematePressure;
    }

    public double superweaponThreat() {
        return outcomeMemory.superweaponThreat();
    }

    // ------------------------------------------------------------------
    // PHASE 3/4: perception, fast loop, event refresh
    // ------------------------------------------------------------------

    /**
     * Updates perception and fast-loop state: profiler (re-runs on type/tech changes),
     * tactical map (re-runs on map change), Outcome Memory, stalemate pressure,
     * threat summary, and opponent intents.
     */
    public void updatePerception(ObservationSnapshot snap, String mapPath) {
        if (snap == null) return;
        ModProfiler.RefreshResult rr = profiler.refreshIfNeeded(snap);
        if (rr != null && rr.profile != null) {
            profile = rr.profile;
            if (rr.changed) lastProfileNote = rr.note;
        }
        snap.profile = profile;
        refreshMap(mapPath);
        snap.tacticalMap = tacticalMap;
        threat = opponentModel.summarize(snap, profile, snap.stats);
        intents = opponentModel.update(snap, threat, profile, snap.stats);
        ThreatMatrix freshMatrix = ThreatMatrix.analyze(snap, profile, threat);
        double decay = lastThreatTick == Long.MIN_VALUE ? 0.0
                : Math.exp(-Math.max(0L, snap.tick - lastThreatTick) / 1800.0);
        threatMatrix = ThreatMatrix.withDecay(freshMatrix, threatMatrix, decay);
        lastThreatTick = snap.tick;
        beliefState.update(snap, profile, threat, intents, threatMatrix, snap.tick);
        economy = EconomyProjector.project(snap, profile,
                EconomyProjector.estimateQueuedSpend(snap, profile));
        layer2Controller.setEconomyProjection(economy);
        layer1Controller.setEconomyProjection(economy);
        outcomeMemory.update(snap, profile, snap.tick);
        updateStalemate(snap, snap.tick);
    }

    /**
     * PHASE 4: event-driven refresh. Profiles/map are refreshed on unit/building additions,
     * tech unlocks, and map changes (detected via type sets and map path); changing them
     * mid-match is safe and never throws.
     */
    public boolean eventRefresh(ObservationSnapshot snap, String mapPath, boolean baseUnderAttack) {
        if (snap == null) return false;
        Set<String> ownTypes = new HashSet<>();
        for (UnitRuntimeState u : snap.own) {
            if (u != null && u.getTypeId() != null) ownTypes.add(u.getTypeId());
        }
        Set<String> enemyTypes = new HashSet<>();
        for (UnitRuntimeState e : snap.visibleEnemies) {
            if (e != null && e.getTypeId() != null) enemyTypes.add(e.getTypeId());
        }
        boolean changed = !ownTypes.equals(lastOwnTypeSet) || !enemyTypes.equals(lastEnemyTypeSet);
        lastOwnTypeSet = ownTypes;
        lastEnemyTypeSet = enemyTypes;
        String path = mapPath == null ? "" : mapPath;
        boolean mapChanged = !path.equals(tacticalMapPath);
        lastBaseUnderAttack = baseUnderAttack;
        updatePerception(snap, path);
        return changed || mapChanged;
    }

    private void updateStalemate(ObservationSnapshot snap, long tick) {
        boolean active = (threat != null && threat.hasVisible) || !snap.visibleEnemies.isEmpty()
                || lastBaseUnderAttack;
        if (stalemateAnchorTick == Long.MIN_VALUE || active) {
            stalemateAnchorTick = tick;
            stalematePressure = 0.0;
            return;
        }
        long idle = Math.max(0L, tick - stalemateAnchorTick);
        long fullTicks = Math.max(60L, cfg.archStalemateTicks);
        long rampStart = fullTicks / 2;
        if (idle <= rampStart) {
            stalematePressure = 0.0;
        } else {
            stalematePressure = Math.max(0.0, Math.min(1.0, (idle - rampStart) / (double) Math.max(1L, fullTicks - rampStart)));
        }
    }

    private void refreshMap(String mapPath) {
        String path = mapPath == null ? "" : mapPath;
        long now = System.currentTimeMillis();
        if (tacticalMap != null && tacticalMap.isAvailable() && path.equals(tacticalMapPath)) return;
        if (path.equals(tacticalMapPath) && tacticalMap != null && !tacticalMap.isAvailable()
                && now - tacticalMapWallMs < 5000) return;
        EngineBridge.TerrainView view = EngineBridge.readTerrain();
        TerrainGrid grid = TerrainGrid.fromView(view);
        tacticalMap = TacticalMapAnalyzer.analyze(grid);
        tacticalMapPath = path;
        tacticalMapWallMs = now;
    }

    /**
     * Runs whichever architecture layers are due at this tick.
     * Returns human-readable log lines (one per executed layer plus outcome-memory events).
     */
    public List<String> evaluate(ObservationSnapshot snap, boolean baseUnderAttack, double baseHpFraction,
                                   long tick) {
        List<String> lines = new ArrayList<>();
        if (snap == null) return lines;
        if (profile == null || profile.size() == 0) updatePerception(snap, EngineBridge.currentMapPath());
        if (snap.tacticalMap == null) snap.tacticalMap = tacticalMap;
        ThreatSummary t = threat == null ? new ThreatSummary(0, 0, 0, 0, 0, 0, 0,
                OpponentModel.BASE_ALERT_RADIUS, 0, 0, 0, 0, false, null, null, "no threat summary") : threat;
        lastBaseUnderAttack = baseUnderAttack;
        boolean emergency = baseUnderAttack && baseHpFraction < cfg.archEmergencyBaseHpFraction;
        String emergencyReason = emergency ? "base under attack and HQ hull "
                + String.format(java.util.Locale.ROOT, "%.0f%%", baseHpFraction * 100.0) : "";

        layer2Controller.setStalematePressure(stalematePressure);
        layer1Controller.setStalematePressure(stalematePressure);
        lastEvaluateTick = tick;

        if (layer2Controller.shouldRun(tick, emergency)) {
            Layer2Decision d = layer2Controller.decide(snap, profile, t, intents, tacticalMap, encoder,
                    engine, baseUnderAttack, baseHpFraction, tick, emergency, emergencyReason);
            if (d.ran && teamBoard != null && shareTeamStrategy && d.directive != null) {
                teamBoard.publish(allyGroup, teamId, d.directive, tick);
                TeamStrategyBoard.SharedDirective shared =
                        teamBoard.resolve(allyGroup, teamId, tick, d.directive);
                if (!d.emergency && shared != null && shared.fromAlly && shared.directive != null
                        && !shared.directive.directive.equals(d.directive.directive)) {
                    TeamDirective local = d.directive;
                    TacticalFocus focus = new TacticalFocus(
                            Layer2Controller.focusForDirective(shared.directive.directive),
                            d.focus.targetTypeId, d.focus.targetX, d.focus.targetY, d.focus.hasTarget,
                            shared.directive.priority, shared.directive.confidence, d.focus.mode,
                            "team-share leader=T" + shared.leaderTeam + " local=" + local.directive
                                    + " | " + shared.directive.evidence,
                            TeamDirective.suggestedOption(shared.directive.directive), tick);
                    d = new Layer2Decision(d.ran, d.tick, shared.directive, focus, d.emergency, d.emergencyReason);
                    lines.add("[TeamShare] team " + teamId + " adopts leader T" + shared.leaderTeam
                            + " directive " + shared.directive.directive + " (local " + local.directive + ")");
                }
            }
            lastLayer2 = d;
            if (d.ran) lines.add(d.summary());
        }
        if (layer1Controller.shouldRun(tick, emergency || baseUnderAttack)) {
            TeamDirective effectiveForL1 = effectiveDirective(tick);
            String teamDirective = effectiveForL1 == null ? "" : effectiveForL1.directive;
            Layer1Decision d = layer1Controller.decide(snap, profile, t, tacticalMap, encoder, engine,
                    baseUnderAttack, baseHpFraction, teamDirective, tick, emergency || baseUnderAttack,
                    emergency ? emergencyReason : (baseUnderAttack ? "base under attack" : ""));
            lastLayer1 = d;
            if (d.ran) lines.add(d.summary());
        }
        for (String event : outcomeMemory.drainEvents()) {
            lines.add("[OutcomeMemory] " + event);
        }
        boolean anyLayerRan = (lastLayer2 != null && lastLayer2.ran) || (lastLayer1 != null && lastLayer1.ran);
        if (anyLayerRan) {
            architectureSummary = lastLayer2.summary() + " || " + lastLayer1.summary()
                    + " || " + evidenceSummary();
        }
        if (!lines.isEmpty()) {
            pendingLogLines.addAll(lines);
        }
        if (anyLayerRan && journal != null) {
            try {
                String shareNote = "";
                if (teamBoard != null && shareTeamStrategy) {
                    shareNote = teamBoard.summary(allyGroup, teamId, tick);
                }
                journal.appendArchitecture(tick, snap.matchId, teamId, baseUnderAttack,
                        lastLayer2, lastLayer1, stalematePressure, modelStatus, tacticalMapPath,
                        lines, shareNote);
            } catch (Throwable ex) {
                lines.add("[Architecture] journal append failed: " + ex);
            }
        }
        return lines;
    }

    /**
     * Resolves the directive this team should follow right now: the shared ally-group
     * leader's freshest directive when sharing is enabled, otherwise the local one.
     */
    public TeamDirective effectiveDirective(long tick) {
        TeamDirective local = lastLayer2 == null || lastLayer2.directive == null
                ? TeamDirective.none(tick, ArchitectureMode.SKIPPED) : lastLayer2.directive;
        if (teamBoard == null || !shareTeamStrategy) return local;
        TeamStrategyBoard.SharedDirective shared = teamBoard.resolve(allyGroup, teamId, tick, local);
        if (shared != null && shared.directive != null) return shared.directive;
        return local;
    }

    /** Latest Layer 2 directive (null before the first Layer 2 evaluation). */
    public TeamDirective lastTeamDirective() {
        return lastLayer2 == null ? null : lastLayer2.directive;
    }

    /** Latest Layer 1 focus (null before the first Layer 1 evaluation). */
    public TacticalFocus lastIndividualFocus() {
        return lastLayer1 == null ? null : lastLayer1.focus;
    }

    /** Option id hint from the latest Layer 2 focus (empty when none ran). */
    public String focusHintOption() {
        if (lastLayer2 == null || !lastLayer2.ran) return "";
        TeamDirective effective = effectiveDirective(lastEvaluateTick);
        if (effective != null && !effective.directive.equals(lastLayer2.directive.directive)) {
            String hint = TeamDirective.suggestedOption(effective.directive);
            if (!hint.isEmpty()) return hint;
        }
        return lastLayer2.focus.suggestedOptionId;
    }

    /** Option id hint from the latest Layer 1 focus (empty when none ran). */
    public String layer1FocusHintOption() {
        if (lastLayer1 == null || !lastLayer1.ran) return "";
        return lastLayer1.focus.suggestedOptionId;
    }

    /** Full architecture evidence block for logs (mode, utilities, ONNX probabilities, features, outcome memory). */
    public String evidenceSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append("models=").append(modelStatus);
        if (lastLayer2 != null && lastLayer2.ran && lastLayer2.directive != null) {
            sb.append(" | L2{").append(lastLayer2.directive.evidence).append("}");
        }
        if (lastLayer1 != null && lastLayer1.ran && lastLayer1.focus != null) {
            sb.append(" | L1{").append(lastLayer1.focus.evidence).append("}");
        }
        sb.append(" | outcomeMemory{").append(outcomeMemory.summary()).append("}");
        sb.append(" | belief{").append(beliefState.summary()).append("}");
        if (economy != null) sb.append(" | economy{").append(economy.summary()).append("}");
        sb.append(" | threatMatrix{").append(threatMatrix.summary()).append("}");
        if (teamBoard != null) {
            sb.append(" | teamShare{").append(teamBoard.summary(allyGroup, teamId, lastEvaluateTick)).append("}");
        }
        return sb.toString();
    }

    public List<String> drainLogLines() {
        List<String> out = new ArrayList<>(pendingLogLines);
        pendingLogLines.clear();
        return out;
    }
}
