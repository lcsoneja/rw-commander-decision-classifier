/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  io.github.rwx.mod.JvmMod
 *  io.github.rwx.mod.api.AiActionSpaceDefinition
 *  io.github.rwx.mod.api.AiAgentDefinition
 *  io.github.rwx.mod.api.AiAgentDriver
 *  io.github.rwx.mod.api.AiAgentDriver$External
 *  io.github.rwx.mod.api.AiControlScope
 *  io.github.rwx.mod.api.AiMapObservation
 *  io.github.rwx.mod.api.AiObservationFrame
 *  io.github.rwx.mod.api.AiObservationScope
 *  io.github.rwx.mod.api.AiObservationSpec
 *  io.github.rwx.mod.api.AiPlayerConfig
 *  io.github.rwx.mod.api.AiPlayerMode
 *  io.github.rwx.mod.api.AiPlayerState
 *  io.github.rwx.mod.api.AiTeamObservation
 *  io.github.rwx.mod.api.Api
 *  io.github.rwx.mod.api.FormDefinition
 *  io.github.rwx.mod.api.FormField
 *  io.github.rwx.mod.api.LocalizedText
 *  io.github.rwx.mod.api.TeamState
 *  io.github.rwx.mod.api.UnitAvailableAction
 *  io.github.rwx.mod.api.UnitCommandType
 *  io.github.rwx.mod.api.UnitRuntimeState
 *  io.github.rwx.mod.api.WorldPosition
 *  kotlin.Unit
 */
package rwcommander;

import io.github.rwx.mod.JvmMod;
import io.github.rwx.mod.api.AiActionSpaceDefinition;
import io.github.rwx.mod.api.AiAgentDefinition;
import io.github.rwx.mod.api.AiAgentDriver;
import io.github.rwx.mod.api.AiControlScope;
import io.github.rwx.mod.api.AiMapObservation;
import io.github.rwx.mod.api.AiObservationFrame;
import io.github.rwx.mod.api.AiObservationScope;
import io.github.rwx.mod.api.AiObservationSpec;
import io.github.rwx.mod.api.AiPlayerConfig;
import io.github.rwx.mod.api.AiPlayerMode;
import io.github.rwx.mod.api.AiPlayerState;
import io.github.rwx.mod.api.AiTeamObservation;
import io.github.rwx.mod.api.Api;
import io.github.rwx.mod.api.FormDefinition;
import io.github.rwx.mod.api.FormField;
import io.github.rwx.mod.api.LocalizedText;
import io.github.rwx.mod.api.ResourceStream;
import io.github.rwx.mod.api.TeamState;
import io.github.rwx.mod.api.UnitAvailableAction;
import io.github.rwx.mod.api.UnitCommandType;
import io.github.rwx.mod.api.UnitRuntimeState;
import io.github.rwx.mod.api.WorldPosition;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import kotlin.Unit;
import rwcommander.ActionExecutor;
import rwcommander.CommanderConfig;
import rwcommander.ContactTrack;
import rwcommander.ContactTracker;
import rwcommander.CounterMatrix;
import rwcommander.DecisionEngine;
import rwcommander.DecisionJournal;
import rwcommander.DecisionOption;
import rwcommander.Economy;
import rwcommander.EnemyMovementLogger;
import rwcommander.EngineBridge;
import rwcommander.HudBridge;
import rwcommander.Layer1Controller;
import rwcommander.MatchStats;
import rwcommander.ObservationSnapshot;
import rwcommander.OptionGenerator;
import rwcommander.PerformanceReport;
import rwcommander.SituationSummarizer;
import rwcommander.UnitStat;
import rwcommander.UnitStatTable;
import rwcommander.Validator;
import rwcommander.engine.CommanderArchitecture;
import rwcommander.engine.FeasibilityGuard;
import rwcommander.engine.TeamStrategyBoard;
import rwcommander.engine.UnitAssignmentTracker;

public class CommanderMod
extends JvmMod {
    public static final String AGENT_ID = "rw-commander-classifier";
    public static final String VERSION = "0.1.0";
    private Api api;
    private CommanderConfig cfg;
    private String launchDir = ".";
    private String matchId = "";
    private UnitStatTable statsTable;
    private CounterMatrix counterMatrix;
    private final ContactTracker tracker = new ContactTracker();
    private SituationSummarizer summarizer;
    private OptionGenerator optionGenerator;
    private Layer1Controller layer1Controller;
    private UnitAssignmentTracker assignmentTracker;
    private int controlSeq = 0;
    private Validator validator;
    private FeasibilityGuard feasibilityGuard;
    private final ActionExecutor executor = new ActionExecutor();
    private DecisionEngine engine;
    private CommanderArchitecture architecture;
    private MatchStats stats;
    private DecisionJournal journal;
    private EnemyMovementLogger enemyLogger;
    private DecisionEngine.Job pendingJob;
    private boolean configured = false;
    private boolean engineLogged = false;
    private Integer historyMenuId = null;
    private Integer teamMenuId = null;
    private Integer resetMenuId = null;
    private Integer clearMenuId = null;
    private boolean hudAvailable = false;
    private Boolean lastHudAllowed = null;
    private List<String> hudLines = new ArrayList<String>();
    private CommanderMod root;
    private static final int HUD_MAX_LINES = 18;
    private static final int NO_TEAM_REQUEST = Integer.MIN_VALUE;
    private volatile int requestedTeam = Integer.MIN_VALUE;
    private boolean testSwitchDone = false;
    private boolean testNewMatchDone = false;
    private boolean firstAnnounceDone = false;
    private final List<CommanderMod> children = new ArrayList<CommanderMod>();
    private TeamStrategyBoard teamBoard;
    private boolean uiOwner = true;
    private boolean multiTeamController = false;
    private String lastPosture;
    private String lastCommandPosture;
    private long lastPostureChangeTick = 0L;
    private int consecutiveRepeats = 0;
    private final Map<String, Long> cooldownUntil = new HashMap<String, Long>();
    private final Map<Long, Float> lastBuildingHp = new HashMap<Long, Float>();
    private final Set<Long> knownBuildings = new HashSet<Long>();
    private final Set<Long> knownUnits = new HashSet<Long>();
    private final Set<String> warnedMechanics = new HashSet<String>();
    private final Set<String> loggedCurrencies = new HashSet<String>();
    private boolean baselineCaptured = false;
    private long baseUnderAttackUntilTick = -1L;
    private boolean emergencyDecisionActive = false;
    private boolean terminalReported = false;
    private boolean reportWrittenOnExit = false;
    private ObservationSnapshot lastSnap;
    private long lastObservedTick = -1L;
    private String lastMapPath = "";
    private long firstTick = -1L;
    private long lastIncomeTick = -1L;
    private double lastIncomeCredits = 0.0;
    private double incomeEma = 0.0;
    private boolean[][] exploredMemory;
    private int exploredW = 0;
    private int exploredH = 0;

    public void init() {
        this.api = this.getApi();
        this.launchDir = System.getProperty("launch.dir", ".");
        this.cfg = CommanderConfig.load(this.launchDir);
        File file = new File(new File(this.launchDir, "commander-logs"), "commander.properties");
        CommanderConfig.writeDefaultIfAbsent(file);
        List<Integer> list = this.cfg.commandedTeamList();
        boolean bl = list.size() > 1;
        TeamStrategyBoard teamStrategyBoard = null;
        if (bl && this.cfg.teamStrategyShare) {
            teamStrategyBoard = new TeamStrategyBoard(Math.max(1440, this.cfg.archTeamTicks * 3), Math.max(3600, this.cfg.expandCooldownTicks), 180.0f, true);
        }
        this.root = this;
        this.hudLines = new ArrayList<String>();
        this.startRuntime(this.api, this.cfg, true, teamStrategyBoard, bl);
        if (bl) {
            for (int i = 1; i < list.size(); ++i) {
                int n = list.get(i);
                CommanderConfig commanderConfig = CommanderConfig.load(this.launchDir);
                commanderConfig.selectTeam(n);
                CommanderMod commanderMod = new CommanderMod();
                commanderMod.launchDir = this.launchDir;
                commanderMod.root = this;
                commanderMod.hudLines = this.hudLines;
                commanderMod.startRuntime(this.api, commanderConfig, false, teamStrategyBoard, true);
                this.children.add(commanderMod);
            }
            this.api.getGame().info("[RWCommander] multi-team controller active: commandedTeams=" + String.valueOf(list) + " (one commander per team; teamStrategyShare=" + this.cfg.teamStrategyShare + "; shared Team-Layer director=" + (teamStrategyBoard != null) + ")");
        }
    }

    private void startRuntime(Api api, CommanderConfig commanderConfig, boolean bl, TeamStrategyBoard teamStrategyBoard, boolean bl2) {
        this.api = api;
        this.cfg = commanderConfig;
        this.uiOwner = bl;
        this.teamBoard = teamStrategyBoard;
        this.multiTeamController = bl2;
        this.matchId = CommanderMod.newMatchId(this.cfg.targetTeam);
        this.api.getGame().info("[RWCommander] init v0.1.0 targetTeam=" + this.cfg.targetTeam + " uiOwner=" + this.uiOwner + " commandedTeams=" + this.cfg.commandedTeams + " teamStrategyShare=" + this.cfg.teamStrategyShare + " tickInterval=" + this.cfg.tickIntervalTicks + " observeOnly=" + this.cfg.observeOnly + " launchDir=" + this.launchDir);
        if (this.cfg.useLegacyTsv) {
            try {
                try (ResourceStream inputStream = this.api.getAssets().open("assets/mechanics-stats.tsv")) {
                    this.statsTable = UnitStatTable.load(new ByteArrayInputStream(inputStream.readBytes()));
                    this.api.getGame().info("[RWCommander] optional legacy mechanics-stats.tsv loaded (runtime-first still wins)");
                }
            }
            catch (Throwable throwable) {
                this.statsTable = UnitStatTable.empty();
                this.api.getGame().warning("[RWCommander] mechanics-stats.tsv unavailable: " + String.valueOf(throwable), throwable);
            }
        } else {
            this.statsTable = UnitStatTable.empty();
            this.api.getGame().info("[RWCommander] mechanics-stats.tsv disabled (runtime-first stats mode)");
        }
        this.counterMatrix = new CounterMatrix(this.statsTable);
        this.summarizer = new SituationSummarizer(this.cfg);
        this.optionGenerator = new OptionGenerator(this.cfg);
        this.layer1Controller = new Layer1Controller(this.cfg);
        this.assignmentTracker = new UnitAssignmentTracker(this.cfg);
        this.validator = new Validator(this.cfg);
        this.feasibilityGuard = new FeasibilityGuard(this.cfg);
        this.engine = new DecisionEngine();
        this.architecture = new CommanderArchitecture(this.cfg, this.statsTable, this.engine);
        if (this.teamBoard != null) {
            this.architecture.setTeamBoard(this.teamBoard, this.cfg.targetTeam, this.currentAllyGroup(this.api), this.cfg.teamStrategyShare);
        }
        this.architecture.load(this.api, this.launchDir);
        this.api.getGame().info("[RWCommander] architecture models: " + this.architecture.modelStatus());
        try {
            HashMap<String, Object> agentOptions = new HashMap<String, Object>();
            agentOptions.put("visibilityRadius", Float.valueOf(0.0f));
            this.api.getAi().registerAgent(new AiAgentDefinition(AGENT_ID, LocalizedText.Companion.literal("RW Commander Decision Classifier"), (AiAgentDriver)new AiAgentDriver.External("in_process", "in_process"), new AiObservationSpec(true, true, true, false, 1), new AiActionSpaceDefinition(new LinkedHashSet<UnitCommandType>(Arrays.asList(UnitCommandType.values())), null, null, true), agentOptions));
        }
        catch (Throwable throwable) {
            this.api.getGame().error("[RWCommander] agent registration failed", throwable);
        }
        this.tracker.reset();
        this.stats = new MatchStats(this.matchId);
        this.stats.startWallMs = System.currentTimeMillis();
        this.journal = new DecisionJournal(this.cfg.logDir, this.matchId);
        if (this.architecture != null) {
            this.architecture.setDecisionJournal(this.journal);
        }
        this.enemyLogger = new EnemyMovementLogger(this.cfg.logDir, this.matchId, this.stats);
        this.api.getGame().info("[RWCommander] journal: " + this.journal.file().getAbsolutePath() + " architecture: " + this.journal.architectureFile().getAbsolutePath() + (String)(this.journal.isEnabled() ? "" : " (DISABLED: " + this.journal.error() + ")"));
        try {
            this.api.getGame().repeat(10L, this::onFastTick);
            this.api.getGame().repeat((long)this.cfg.tickIntervalTicks, this::onDecisionTimer);
            this.api.getGame().schedule(Math.min(60L, (long)this.cfg.tickIntervalTicks), this::onDecisionTimer);
            this.api.getGame().repeat((long)this.cfg.archEmergencyTicks, this::onArchitectureTimer);
            if (this.cfg.enemyMovementLog || this.cfg.enemyHudUpdates) {
                this.api.getGame().repeat((long)this.cfg.enemyMonitorTicks, this::onEnemyMonitor);
            }
        }
        catch (Throwable throwable) {
            this.api.getGame().error("[RWCommander] task scheduling failed", throwable);
        }
        if (this.uiOwner) {
            this.registerMenuItems(this.api);
        }
        this.hudAvailable = this.uiOwner && HudBridge.register(this.api);
        this.api.getGame().info("[RWCommander] two-layer commander ready for team " + this.cfg.targetTeam + " (L1 single-AI control, L2 team commander; focus ONNX=" + (this.architecture.modelsReady() ? "ready" : "fallback") + "); in-game log HUD " + (this.hudAvailable ? "registered (spectator/own team/ally by default; hudShowAllTeams=true shows it to every local team; toggle in the pause menu, drag header, Reset / +/- zoom)" : "unavailable; pause-menu log falls back to war-log history"));
        if (this.uiOwner) {
            this.clearHudLines();
        }
        if (this.uiOwner) {
            try {
                Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                    for (CommanderMod child : CommanderMod.this.children) {
                        child.writeExitReport("shutdown");
                    }
                    CommanderMod.this.writeExitReport("shutdown");
                }, "rw-commander-report"));
            }
            catch (Throwable throwable) {
                // empty catch block
            }
        }
    }

    private int currentAllyGroup(Api api) {
        try {
            TeamState teamState;
            if (api != null && api.getGame() != null && (teamState = api.getGame().team(this.cfg.targetTeam)) != null) {
                return teamState.getAllyGroup();
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        return this.cfg.targetTeam;
    }

    private void refreshTeamContext(Api api) {
        if (this.architecture != null && this.teamBoard != null) {
            this.architecture.setTeamBoard(this.teamBoard, this.cfg.targetTeam, this.currentAllyGroup(api), this.cfg.teamStrategyShare);
        }
    }

    private static String newMatchId(int n) {
        return "t" + n + "-" + new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(new Date());
    }

    private void ensureConfigured(Api api) {
        if (this.configured) {
            return;
        }
        try {
            HashMap<String, Object> hashMap = new HashMap<String, Object>();
            hashMap.put("visibilityRadius", Float.valueOf(0.0f));
            AiPlayerState aiPlayerState = api.getAi().configurePlayer(new AiPlayerConfig(this.cfg.targetTeam, true, AiPlayerMode.GAME_AI, AGENT_ID, new AiControlScope(new LinkedHashSet<Integer>(Collections.singletonList(this.cfg.targetTeam)), new LinkedHashSet(), new LinkedHashSet()), hashMap));
            this.configured = true;
            api.getGame().info("[RWCommander] team " + this.cfg.targetTeam + " kept on built-in AI (GAME_AI) with commander layer: " + String.valueOf(aiPlayerState));
        }
        catch (Throwable throwable) {
            this.configured = true;
            api.getGame().error("[RWCommander] configurePlayer failed; continuing with built-in team settings", throwable);
        }
    }

    private void onFastTick(Api api) {
        try {
            AiPlayerState aiPlayerState;
            int n;
            if (EngineBridge.isMenuBackground()) {
                return;
            }
            this.checkMatchChange(api);
            long l = api.getGame().getTick();
            if (this.uiOwner && this.cfg.testSwitchTeam >= 0 && !this.testSwitchDone && l >= this.cfg.testSwitchTick) {
                this.testSwitchDone = true;
                this.requestedTeam = this.cfg.testSwitchTeam;
            }
            if ((n = this.requestedTeam) != Integer.MIN_VALUE) {
                this.requestedTeam = Integer.MIN_VALUE;
                this.switchTargetTeam(api, n);
            }
            this.ensureConfigured(api);
            if (this.pendingJob != null) {
                this.applyPending(api);
            }
            if (!this.terminalReported && (aiPlayerState = api.getAi().getPlayerState(this.cfg.targetTeam)) != null && aiPlayerState.getDefeated()) {
                this.handleTerminal(api);
            }
        }
        catch (Throwable throwable) {
            try {
                if (this.stats != null) {
                    this.stats.recordError("fast tick: " + String.valueOf(throwable));
                }
                api.getGame().error("[RWCommander] fast tick failed", throwable);
            }
            catch (Throwable throwable2) {
                // empty catch block
            }
        }
    }

    private void onEnemyMonitor(Api api) {
        try {
            if (EngineBridge.isMenuBackground()) {
                return;
            }
            this.checkMatchChange(api);
            if (this.terminalReported || this.enemyLogger == null) {
                return;
            }
            ObservationSnapshot observationSnapshot = this.observe(api, false);
            if (observationSnapshot == null || observationSnapshot.terminal || observationSnapshot.defeated) {
                return;
            }
            String string = this.enemyLogger.update(observationSnapshot, this.cfg, "");
            if (string != null && this.cfg.enemyHudUpdates) {
                this.appendHudLine(string);
            }
        }
        catch (Throwable throwable) {
            try {
                if (this.stats != null) {
                    this.stats.recordError("enemy monitor: " + String.valueOf(throwable));
                }
                api.getGame().error("[RWCommander] enemy movement monitor failed; continuing", throwable);
            }
            catch (Throwable throwable2) {
                // empty catch block
            }
        }
    }

    static boolean shouldResetForNewMatch(long l, long l2, String string, String string2) {
        boolean bl = l > 0L && l2 + 60L < l;
        boolean bl2 = string != null && !string.isEmpty() && string2 != null && !string2.isEmpty() && !string.equals(string2);
        return bl || bl2;
    }

    private boolean checkMatchChange(Api api) {
        try {
            long l = api.getGame().getTick();
            String string = EngineBridge.currentMapPath();
            if (CommanderMod.shouldResetForNewMatch(this.lastObservedTick, l, this.lastMapPath, string)) {
                this.resetForNewMatch(api);
                if (string != null && !string.isEmpty()) {
                    this.lastMapPath = string;
                }
                return true;
            }
            if ((this.lastMapPath == null || this.lastMapPath.isEmpty()) && string != null && !string.isEmpty()) {
                this.lastMapPath = string;
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        return false;
    }

    static boolean canViewCommanderLog(boolean bl, int n, int n2, int n3, int n4) {
        return bl || n == n3 || n2 == n4;
    }

    static String teamRole(boolean bl, int n, int n2, int n3, int n4) {
        if (bl) {
            return "AI";
        }
        if (n == n3) {
            return "your team";
        }
        if (n2 == n4) {
            return "ally AI";
        }
        return "enemy AI";
    }

    private String teamRole(Api api, int n) {
        try {
            TeamState teamState = api.getGame().localTeam();
            TeamState teamState2 = api.getGame().team(n);
            if (teamState == null || teamState2 == null) {
                return "AI";
            }
            return CommanderMod.teamRole(teamState.getSpectator(), teamState.getTeamId(), teamState.getAllyGroup(), teamState2.getTeamId(), teamState2.getAllyGroup());
        }
        catch (Throwable throwable) {
            return "AI";
        }
    }

    private boolean canViewTargetTeam() {
        try {
            if (this.api == null || this.api.getGame() == null || this.cfg == null) {
                return false;
            }
            TeamState teamState = this.api.getGame().localTeam();
            if (teamState == null) {
                return false;
            }
            if (this.cfg.hudShowAllTeams) {
                return true;
            }
            TeamState teamState2 = this.api.getGame().team(this.cfg.targetTeam);
            int n = teamState2 == null ? this.cfg.targetTeam : teamState2.getAllyGroup();
            return CommanderMod.canViewCommanderLog(teamState.getSpectator(), teamState.getTeamId(), teamState.getAllyGroup(), this.cfg.targetTeam, n);
        }
        catch (Throwable throwable) {
            return false;
        }
    }

    private boolean isLocalSpectator() {
        try {
            TeamState teamState = this.api == null || this.api.getGame() == null ? null : this.api.getGame().localTeam();
            return teamState != null && teamState.getSpectator();
        }
        catch (Throwable throwable) {
            return false;
        }
    }

    private int localTeamId() {
        try {
            TeamState teamState = this.api == null || this.api.getGame() == null ? null : this.api.getGame().localTeam();
            return teamState == null ? Integer.MIN_VALUE : teamState.getTeamId();
        }
        catch (Throwable throwable) {
            return Integer.MIN_VALUE;
        }
    }

    private void onArchitectureTimer(Api api) {
        try {
            if (EngineBridge.isMenuBackground()) {
                return;
            }
            this.checkMatchChange(api);
            if (this.terminalReported || this.lastSnap == null) {
                return;
            }
            long l = api.getGame().getTick();
            ObservationSnapshot observationSnapshot = this.observe(api, false);
            if (observationSnapshot == null || observationSnapshot.terminal || observationSnapshot.defeated) {
                return;
            }
            this.refreshBaseDamage(observationSnapshot, l);
            boolean bl = this.isBaseUnderAttack(observationSnapshot, l);
            double d = CommanderMod.baseHpFraction(observationSnapshot);
            this.refreshTeamContext(api);
            List<String> list = this.architecture.evaluate(observationSnapshot, bl, d, l);
            for (String string : list) {
                api.getGame().info("[RWCommander] architecture tick " + l + " " + string);
                this.appendHudLine("[ARCH] " + string);
            }
            this.syncRuntimeStats(api);
            this.runIdleControl(api, observationSnapshot, l, bl);
            if (!bl) {
                this.emergencyDecisionActive = false;
                return;
            }
            if (!this.emergencyDecisionActive && this.pendingJob == null) {
                this.emergencyDecisionActive = true;
                this.onDecisionTimer(api);
            }
        }
        catch (Throwable throwable) {
            try {
                if (this.stats != null) {
                    this.stats.recordError("architecture timer: " + String.valueOf(throwable));
                }
                api.getGame().error("[RWCommander] architecture timer failed; continuing", throwable);
            }
            catch (Throwable throwable2) {
                // empty catch block
            }
        }
    }

    private void onDecisionTimer(Api api) {
        try {
            ObservationSnapshot observationSnapshot;
            if (this.pendingJob != null) {
                return;
            }
            if (EngineBridge.isMenuBackground()) {
                return;
            }
            this.checkMatchChange(api);
            if (this.terminalReported) {
                return;
            }
            long l = api.getGame().getTick();
            if (this.cfg.testNewMatchTick >= 0 && !this.testNewMatchDone && l >= (long)this.cfg.testNewMatchTick) {
                this.testNewMatchDone = true;
                this.resetForNewMatch(api);
            }
            if ((observationSnapshot = this.observe(api, true)) == null) {
                return;
            }
            this.lastSnap = observationSnapshot;
            if (observationSnapshot.terminal || observationSnapshot.defeated) {
                this.handleTerminal(api);
                return;
            }
            if (!this.engineLogged) {
                this.engineLogged = true;
                api.getGame().info("[RWCommander] decision engine ready: local focus ONNX=" + (this.architecture.modelsReady() ? "ready" : "rules fallback") + ", NLI=removed");
            }
            this.updateOutcomeTracking(observationSnapshot);
            this.summarizer.summarize(observationSnapshot);
            boolean bl = this.isBaseUnderAttack(observationSnapshot, l);
            double d = CommanderMod.baseHpFraction(observationSnapshot);
            this.architecture.eventRefresh(observationSnapshot, EngineBridge.currentMapPath(), bl);
            this.refreshTeamContext(api);
            List<String> list = this.architecture.evaluate(observationSnapshot, bl, d, l);
            this.syncRuntimeStats(api);
            for (String object2 : list) {
                api.getGame().info("[RWCommander] architecture tick " + l + " " + object2);
                this.appendHudLine("[ARCH] " + object2);
            }
            if (!list.isEmpty()) {
                api.getGame().info("[RWCommander] architecture-evidence " + this.architecture.evidenceSummary());
            }
            List<DecisionOption> list2 = this.cfg.layer1Enabled ? this.layer1Controller.generate(observationSnapshot, bl) : new ArrayList();
            List<DecisionOption> list3 = this.optionGenerator.generate(observationSnapshot, bl);
            this.validator.validate(observationSnapshot, list3, this.cooldownUntil, l, this.lastPosture, this.lastPostureChangeTick, this.consecutiveRepeats, bl);
            if (this.feasibilityGuard != null && this.architecture != null) {
                this.feasibilityGuard.update(this.architecture.profile(), this.architecture.tacticalMap(), this.architecture.outcomeMemory());
                this.applyFeasibilityGuard(observationSnapshot, list3);
                this.applyFeasibilityGuard(observationSnapshot, list2);
            }
            this.emergencyDecisionActive = bl;
            this.pendingJob = this.engine.startLayered(observationSnapshot, list2, list3, bl, this.architecture.focusHintOption(), this.architecture.layer1FocusHintOption());
        }
        catch (Throwable throwable) {
            try {
                this.stats.recordError("decision timer: " + String.valueOf(throwable));
                api.getGame().error("[RWCommander] decision failed; will retry next cycle", throwable);
            }
            catch (Throwable throwable2) {
                // empty catch block
            }
        }
    }

    private void syncRuntimeStats(Api api) {
        if (this.stats == null) {
            return;
        }
        if (this.optionGenerator != null) {
            this.stats.blockedUnreachableBuilds = this.optionGenerator.totalBlockedUnreachableBuilds();
            this.stats.domainRedirectCount = this.optionGenerator.totalDomainRedirectCount();
            List<String> list = this.optionGenerator.drainWarnings();
            for (String string : list) {
                api.getGame().warning("[RWCommander] " + string, null);
                this.appendHudLine("[MAP] " + string);
            }
        }
        if (this.architecture != null && this.architecture.outcomeMemory() != null) {
            this.stats.catastrophicAoeThreat = this.architecture.outcomeMemory().catastrophicAoeThreat();
        }
        if (this.assignmentTracker != null) {
            this.stats.idleCombatUnitRatio = this.assignmentTracker.idleCombatRatio();
        }
    }

    private void runIdleControl(Api api, ObservationSnapshot observationSnapshot, long l, boolean bl) {
        if (this.assignmentTracker == null || observationSnapshot == null) {
            return;
        }
        this.assignmentTracker.update(observationSnapshot, l);
        if (this.stats != null) {
            this.stats.idleCombatUnitRatio = this.assignmentTracker.idleCombatRatio();
        }
        if (this.cfg.observeOnly) {
            return;
        }
        DecisionOption decisionOption = this.assignmentTracker.planControl(observationSnapshot, l, bl);
        if (decisionOption == null) {
            return;
        }
        String string = this.executor.revalidate(observationSnapshot, decisionOption);
        if (string != null) {
            if (this.stats != null) {
                ++this.stats.controlOrdersFailed;
            }
            api.getGame().warning("[RWCommander] control order " + decisionOption.id + " vetoed: " + string, null);
            return;
        }
        ActionExecutor.Result result = this.executor.execute(api, observationSnapshot, decisionOption, this.matchId, 1000000 + this.controlSeq++, this.cfg.targetTeam);
        if (result.accepted) {
            if (this.stats != null) {
                ++this.stats.controlOrdersSubmitted;
                ++this.stats.ordersSubmitted;
            }
            api.getGame().info("[RWCommander] control order accepted: " + result.order);
            this.appendHudLine("[CTRL] " + decisionOption.summary);
        } else {
            if (this.stats != null) {
                ++this.stats.controlOrdersFailed;
                ++this.stats.ordersFailed;
                this.stats.recordError("control order rejected: " + result.message);
            }
            api.getGame().warning("[RWCommander] control order rejected: " + result.order + " (" + result.message + ")", null);
        }
    }

    private void applyFeasibilityGuard(ObservationSnapshot observationSnapshot, List<DecisionOption> list) {
        if (list == null) {
            return;
        }
        for (DecisionOption decisionOption : list) {
            if (!decisionOption.feasible || decisionOption.vetoReason != null) continue;
            FeasibilityGuard.Result result = this.feasibilityGuard.check(observationSnapshot, decisionOption);
            if (result.allowed) continue;
            decisionOption.vetoReason = "feasibility guard: " + result.reason;
        }
    }

    private void applyPending(Api api) {
        DecisionEngine.Job job = this.pendingJob;
        if (job == null) {
            return;
        }
        DecisionJournal.Outcome outcome = job.outcome;
        if (outcome == null) {
            return;
        }
        this.pendingJob = null;
        try {
            this.finishDecision(api, job, outcome);
        }
        catch (Throwable throwable) {
            try {
                this.stats.recordError("finish decision: " + String.valueOf(throwable));
                api.getGame().error("[RWCommander] finishing decision failed; continuing", throwable);
            }
            catch (Throwable throwable2) {
                // empty catch block
            }
        }
    }

    private void finishDecision(Api api, DecisionEngine.Job job, DecisionJournal.Outcome outcome) {
        boolean bl;
        int n;
        boolean bl2;
        Object object3;
        Object object4;
        Object object5;
        Object object6;
        Object object7;
        ObservationSnapshot observationSnapshot = job.snap;
        long l = observationSnapshot.tick;
        int n2 = this.stats.decisions + 1;
        ObservationSnapshot observationSnapshot2 = null;
        try {
            observationSnapshot2 = this.observe(api, false);
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        if (observationSnapshot2 == null) {
            observationSnapshot2 = observationSnapshot;
        }
        DecisionJournal.Outcome outcome2 = job.layer1Outcome;
        Object object8 = null;
        if (outcome2 != null) {
            object8 = CommanderMod.findCanBeChosen(job.layer1Options, outcome2.chosenId);
            if (object8 == null) {
                object7 = DecisionEngine.chooseByRules(job.layer1Options);
                object6 = CommanderMod.findById(job.layer1Options, (String)object7);
                outcome2.fallbackReason = CommanderMod.appendReason(outcome2.fallbackReason, "layer 1 chosen option " + outcome2.chosenId + " not legal at decision close; rules fallback to " + (object6 == null ? "L1_HOLD" : ((DecisionOption)object6).id));
                Object object = object8 = object6 != null ? object6 : CommanderMod.findById(job.layer1Options, "L1_HOLD");
            }
            if (object8 != null) {
                outcome2.chosenId = ((DecisionOption)object8).id;
            }
            if ((object7 = this.executor.revalidate(observationSnapshot2, (DecisionOption)object8)) != null && !"HOLD".equals(((DecisionOption)object8).kind)) {
                ++this.stats.layer1OrdersVetoedAtSubmit;
                object6 = CommanderMod.bestAlternative(job.layer1Options, ((DecisionOption)object8).id);
                Object object = object5 = object6 == null ? "no alternative" : this.executor.revalidate(observationSnapshot2, (DecisionOption)object6);
                if (object6 != null && object5 == null) {
                    outcome2.fallbackReason = CommanderMod.appendReason(outcome2.fallbackReason, "layer 1 chosen " + ((DecisionOption)object8).id + " vetoed at submit (" + object7 + "); fallback to " + ((DecisionOption)object6).id);
                    object8 = object6;
                } else {
                    outcome2.fallbackReason = CommanderMod.appendReason(outcome2.fallbackReason, "layer 1 chosen " + ((DecisionOption)object8).id + " vetoed at submit (" + object7 + "); L1_HOLD");
                    object8 = CommanderMod.findById(job.layer1Options, "L1_HOLD");
                }
            }
            String string = outcome2.executedId = object8 == null ? "L1_HOLD" : ((DecisionOption)object8).id;
            if (object8 == null) {
                object8 = CommanderMod.findById(job.layer1Options, "L1_HOLD");
            }
            if (object8 != null) {
                if ("HOLD".equals(((DecisionOption)object8).kind)) {
                    outcome2.orderResult = "hold: no command issued";
                } else if (this.cfg.observeOnly) {
                    outcome2.orderResult = "observeOnly: command not submitted (" + ((DecisionOption)object8).kind + ")";
                    outcome2.ordersSubmitted.add("OBSERVE_ONLY " + ((DecisionOption)object8).summary);
                } else {
                    object6 = this.executor.execute(api, observationSnapshot2, (DecisionOption)object8, this.matchId, n2, this.cfg.targetTeam);
                    outcome2.ordersSubmitted.add(((ActionExecutor.Result)object6).order);
                    String string2 = outcome2.orderResult = ((ActionExecutor.Result)object6).accepted ? "accepted" : "rejected: " + ((ActionExecutor.Result)object6).message;
                    if (((ActionExecutor.Result)object6).accepted) {
                        ++this.stats.layer1OrdersSubmitted;
                        ++this.stats.ordersSubmitted;
                    } else {
                        ++this.stats.layer1OrdersFailed;
                        ++this.stats.ordersFailed;
                        this.stats.recordError("layer 1 order rejected: " + ((ActionExecutor.Result)object6).message);
                    }
                }
            }
            StringBuilder vetoBuilder = new StringBuilder();
            Iterator<DecisionOption> optionIterator = job.layer1Options.iterator();
            while (optionIterator.hasNext()) {
                DecisionOption decisionOption = optionIterator.next();
                if (decisionOption.vetoReason == null) continue;
                if (vetoBuilder.length() > 0) {
                    vetoBuilder.append("; ");
                }
                vetoBuilder.append(decisionOption.id).append(": ").append(decisionOption.vetoReason);
            }
            outcome2.vetoSummary = vetoBuilder.toString();
        }
        object7 = CommanderMod.findCanBeChosen(job.options, outcome.chosenId);
        Object object = object6 = outcome.rulesChoice == null || outcome.rulesChoice.isEmpty() ? DecisionEngine.chooseByRules(job.options) : outcome.rulesChoice;
        if (object7 == null) {
            object5 = CommanderMod.findById(job.options, (String)object6);
            outcome.fallbackReason = CommanderMod.appendReason(outcome.fallbackReason, "chosen option " + outcome.chosenId + " not legal at decision close; rules fallback to " + (object5 == null ? "hold" : ((DecisionOption)object5).id));
            Object object2 = object7 = object5 != null ? object5 : CommanderMod.findById(job.options, "hold");
        }
        if (object7 != null) {
            outcome.chosenId = ((DecisionOption)object7).id;
        }
        if ((object5 = this.executor.revalidate(observationSnapshot2, (DecisionOption)object7)) == null) {
            object5 = this.allyClaimVeto(observationSnapshot2, (DecisionOption)object7);
        }
        if (object5 != null && !"HOLD".equals(((DecisionOption)object7).kind)) {
            this.stats.recordVeto("submit-revalidate");
            ++this.stats.ordersVetoedAtSubmit;
            object4 = CommanderMod.bestAlternative(job.options, ((DecisionOption)object7).id);
            Object object9 = object3 = object4 == null ? "no alternative" : this.executor.revalidate(observationSnapshot2, (DecisionOption)object4);
            if (object4 != null && object3 == null) {
                object3 = this.allyClaimVeto(observationSnapshot2, (DecisionOption)object4);
            }
            if (object4 != null && object3 == null) {
                outcome.fallbackReason = CommanderMod.appendReason(outcome.fallbackReason, "chosen " + ((DecisionOption)object7).id + " vetoed at submit (" + (String)object5 + "); fallback to " + ((DecisionOption)object4).id);
                object7 = object4;
            } else {
                outcome.fallbackReason = CommanderMod.appendReason(outcome.fallbackReason, "chosen " + ((DecisionOption)object7).id + " vetoed at submit (" + (String)object5 + "); HOLD");
                object7 = CommanderMod.findById(job.options, "hold");
            }
        }
        outcome.executedId = ((DecisionOption)object7).id;
        if ("HOLD".equals(((DecisionOption)object7).kind)) {
            outcome.orderResult = "hold: no command issued";
        } else if (this.cfg.observeOnly) {
            outcome.orderResult = "observeOnly: command not submitted (" + ((DecisionOption)object7).kind + ")";
            outcome.ordersSubmitted.add("OBSERVE_ONLY " + ((DecisionOption)object7).summary);
        } else {
            object4 = this.executor.execute(api, observationSnapshot2, (DecisionOption)object7, this.matchId, n2, this.cfg.targetTeam);
            outcome.ordersSubmitted.add(((ActionExecutor.Result)object4).order);
            String string = outcome.orderResult = ((ActionExecutor.Result)object4).accepted ? "accepted" : "rejected: " + ((ActionExecutor.Result)object4).message;
            if (((ActionExecutor.Result)object4).accepted) {
                ++this.stats.ordersSubmitted;
            } else {
                ++this.stats.ordersFailed;
                this.stats.recordError("order rejected: " + ((ActionExecutor.Result)object4).message);
            }
        }
        if (object7 != null && !"HOLD".equals(((DecisionOption)object7).kind) && (this.cfg.observeOnly || outcome.orderResult.startsWith("accepted"))) {
            this.recordExpansionClaim((DecisionOption)object7, l);
        }
        outcome.totalLatencyMs = (double)(System.nanoTime() - job.startNanos) / 1000000.0;
        object4 = new StringBuilder();
        if (outcome2 != null && object8 != null) {
            ++this.stats.layer1Decisions;
            CommanderMod.countAuthority(this.stats, outcome2.authority, true);
            this.stats.layer1LatenciesMs.add(outcome2.totalLatencyMs);
            this.stats.recordLayer1Bundle(((DecisionOption)object8).id);
            this.stats.lastLayer1Chosen = ((DecisionOption)object8).id;
            object3 = new StringBuilder(outcome2.mode);
            if (outcome2.rulesChoice != null && !outcome2.rulesChoice.isEmpty()) {
                ((StringBuilder)object3).append(" rules=").append(outcome2.rulesChoice);
            }
            if (outcome2.authority != null && !outcome2.authority.isEmpty()) {
                ((StringBuilder)object3).append(" authority=").append(outcome2.authority);
            }
            if (outcome2.architectureHint != null && !outcome2.architectureHint.isEmpty()) {
                ((StringBuilder)object3).append(" hint=").append(outcome2.architectureHint);
            }
            if (outcome2.fallbackReason != null && !outcome2.fallbackReason.isEmpty()) {
                ((StringBuilder)object3).append(" (").append(CommanderMod.shorten(outcome2.fallbackReason, 60)).append(")");
            }
            ((StringBuilder)object4).append("tick ").append(l).append(": ").append(((DecisionOption)object8).id).append(" [").append((CharSequence)object3).append(", ").append(String.format(Locale.ROOT, "%.0f", outcome2.totalLatencyMs)).append(" ms] -> ").append(outcome2.orderResult);
            this.stats.recordLayer1Recent(((StringBuilder)object4).toString(), this.cfg.maxRecentDecisions);
            api.getGame().info("[RWCommander] layer1 #" + (this.stats.decisions + 1) + " " + String.valueOf(object4) + (String)(outcome2.fallbackReason == null || outcome2.fallbackReason.isEmpty() ? "" : " | fallback: " + outcome2.fallbackReason));
            this.appendHudLine("L1 #" + (this.stats.decisions + 1) + " " + String.valueOf(object4) + (String)(outcome2.fallbackReason == null || outcome2.fallbackReason.isEmpty() ? "" : " | fallback: " + CommanderMod.shorten(outcome2.fallbackReason, 50)));
        }
        ++this.stats.decisions;
        this.stats.lastTick = l;
        CommanderMod.countAuthority(this.stats, outcome.authority, false);
        this.stats.latenciesMs.add(outcome.totalLatencyMs);
        for (DecisionOption decisionOption : job.options) {
            if (decisionOption.vetoReason == null) continue;
            this.stats.recordVeto(decisionOption.vetoReason);
        }
        this.stats.recordBundle(((DecisionOption)object7).id);
        boolean bl3 = bl2 = this.lastPosture == null || !this.lastPosture.equals(((DecisionOption)object7).id);
        if (bl2) {
            this.lastPosture = ((DecisionOption)object7).id;
            this.lastPostureChangeTick = l;
            this.consecutiveRepeats = 1;
        } else {
            ++this.consecutiveRepeats;
        }
        if (!"hold".equals(((DecisionOption)object7).id)) {
            if (this.lastCommandPosture != null && !this.lastCommandPosture.equals(((DecisionOption)object7).id)) {
                ++this.stats.postureChanges;
                this.stats.postureChangeLog.add(l + ":" + this.lastCommandPosture + "->" + ((DecisionOption)object7).id);
            }
            this.lastCommandPosture = ((DecisionOption)object7).id;
        }
        if ((n = Math.max(0, observationSnapshot.auditRawEnemies - observationSnapshot.auditVisibleEnemies)) > this.stats.maxRawVisibleDrop) {
            this.stats.maxRawVisibleDrop = n;
        }
        boolean bl4 = bl = !observationSnapshot.tracker.remembered().isEmpty();
        if (bl) {
            ++this.stats.staleTrackDecisions;
        }
        for (ContactTrack object22 : observationSnapshot.tracker.all()) {
            if (!(this.stats.lowestConfidenceActed < 0.0f) && !(object22.confidence < this.stats.lowestConfidenceActed)) continue;
            this.stats.lowestConfidenceActed = object22.confidence;
        }
        this.stats.lastCredits = observationSnapshot.credits;
        this.stats.lastOwnUnits = observationSnapshot.own.size();
        this.stats.lastOwnPower = observationSnapshot.ownCombatPower();
        this.stats.lastVisibleEnemies = observationSnapshot.visibleEnemies.size();
        this.stats.lastEnemyPower = observationSnapshot.visibleEnemyPower();
        this.stats.lastSummary = observationSnapshot.summaryText.replace('\n', ' ');
        this.stats.lastChosen = ((DecisionOption)object7).id;
        this.stats.lastRawEnemies = observationSnapshot.auditRawEnemies;
        this.stats.lastRemembered = observationSnapshot.auditRemembered;
        StringBuilder stringBuilder = new StringBuilder();
        for (DecisionOption decisionOption : job.options) {
            if (decisionOption.vetoReason == null) continue;
            if (stringBuilder.length() > 0) {
                stringBuilder.append("; ");
            }
            stringBuilder.append(decisionOption.id).append(": ").append(decisionOption.vetoReason);
        }
        outcome.vetoSummary = stringBuilder.toString();
        outcome.architectureSummary = this.architecture == null ? "" : this.architecture.architectureSummary();
        this.journal.append(observationSnapshot, job.options, outcome, job.layer1Options, outcome2, this.cfg);
        StringBuilder stringBuilder2 = new StringBuilder(outcome.mode);
        if (outcome.rulesChoice != null && !outcome.rulesChoice.isEmpty()) {
            stringBuilder2.append(" rules=").append(outcome.rulesChoice);
        }
        if (outcome.authority != null && !outcome.authority.isEmpty()) {
            stringBuilder2.append(" authority=").append(outcome.authority);
        }
        if (outcome.architectureHint != null && !outcome.architectureHint.isEmpty()) {
            stringBuilder2.append(" hint=").append(outcome.architectureHint);
        }
        if (outcome.fallbackReason != null && !outcome.fallbackReason.isEmpty()) {
            stringBuilder2.append(" (").append(CommanderMod.shorten(outcome.fallbackReason, 70)).append(")");
        }
        String string = "tick " + l + ": " + ((DecisionOption)object7).id + " [" + String.valueOf(stringBuilder2) + ", " + String.format(Locale.ROOT, "%.0f", outcome.totalLatencyMs) + " ms] -> " + outcome.orderResult;
        this.stats.recordRecent(string, this.cfg.maxRecentDecisions);
        api.getGame().info("[RWCommander] decision #" + this.stats.decisions + " " + string + (String)(outcome.fallbackReason.isEmpty() ? "" : " | fallback: " + outcome.fallbackReason));
        this.appendHudLine("L2 #" + this.stats.decisions + " " + string + (String)(outcome.fallbackReason == null || outcome.fallbackReason.isEmpty() ? "" : " | fallback: " + CommanderMod.shorten(outcome.fallbackReason, 60)));
        this.announceInGame(string);
        if (this.stats.decisions % this.cfg.reportCheckpointDecisions == 0) {
            PerformanceReport.write(this.cfg.logDir, this.matchId, this.stats, observationSnapshot, this.cfg, this.journal, true);
        }
        this.trackOrderCooldown((DecisionOption)object7, l, outcome.orderResult);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void appendHudLine(String string) {
        if (string == null) {
            return;
        }
        if (!this.canViewTargetTeam()) {
            return;
        }
        String string2 = "T" + this.cfg.targetTeam + " ";
        String string3 = string2 + string;
        List<String> list = this.hudLines;
        synchronized (list) {
            this.hudLines.add(string3);
            int n = 0;
            for (int i = this.hudLines.size() - 1; i >= 0; --i) {
                if (!this.hudLines.get(i).startsWith(string2) || ++n <= 18) continue;
                this.hudLines.remove(i);
            }
        }
        this.refreshHud();
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void clearHudLines() {
        List<String> list = this.hudLines;
        synchronized (list) {
            this.hudLines.clear();
        }
        if (this.hudAvailable) {
            HudBridge.update("Commander Log", new ArrayList<String>());
        }
        this.refreshHud();
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void refreshHud() {
        ArrayList<String> arrayList;
        if (this.root != null && this.root != this) {
            this.root.refreshHud();
            return;
        }
        if (!this.hudAvailable) {
            return;
        }
        boolean bl = this.anyTeamViewable();
        HudBridge.setAllowed(bl);
        if (this.lastHudAllowed == null || this.lastHudAllowed != bl) {
            this.lastHudAllowed = bl;
            this.api.getGame().info("[RWCommander] HUD visibility=" + (bl ? "visible" : "hidden") + " (local team " + this.localTeamId() + (this.isLocalSpectator() ? " spectator" : "") + ", commander " + this.hudTeamLabel() + ")");
        }
        if (!bl) {
            return;
        }
        Object object = this.hudLines;
        synchronized (object) {
            arrayList = new ArrayList<String>(this.hudLines);
        }
        object = "Commander Log - " + (this.isLocalSpectator() ? "SPECTATOR - " : "") + this.hudTeamLabel() + " - " + this.totalDecisions() + " decisions (2 layers)";
        HudBridge.update((String)object, arrayList);
    }

    private boolean anyTeamViewable() {
        CommanderMod commanderMod;
        CommanderMod commanderMod2 = commanderMod = this.root == null ? this : this.root;
        if (commanderMod.canViewTargetTeam()) {
            return true;
        }
        for (CommanderMod commanderMod3 : commanderMod.children) {
            if (!commanderMod3.canViewTargetTeam()) continue;
            return true;
        }
        return false;
    }

    private int totalDecisions() {
        CommanderMod commanderMod = this.root == null ? this : this.root;
        int n = commanderMod.stats == null ? 0 : commanderMod.stats.decisions;
        for (CommanderMod commanderMod2 : commanderMod.children) {
            n += commanderMod2.stats == null ? 0 : commanderMod2.stats.decisions;
        }
        return n;
    }

    private String hudTeamLabel() {
        List<Integer> list;
        CommanderMod commanderMod = this.root == null ? this : this.root;
        List<Integer> list2 = list = commanderMod.cfg == null ? new ArrayList<Integer>() : commanderMod.cfg.commandedTeamList();
        if (list.size() <= 1) {
            return "team " + (commanderMod.cfg == null ? this.cfg.targetTeam : commanderMod.cfg.targetTeam);
        }
        StringBuilder stringBuilder = new StringBuilder("teams ");
        for (int i = 0; i < list.size(); ++i) {
            if (i > 0) {
                stringBuilder.append(",");
            }
            stringBuilder.append(list.get(i));
        }
        return stringBuilder.toString();
    }

    private void announceInGame(String string) {
        if (!this.canViewTargetTeam()) {
            return;
        }
        if (!this.firstAnnounceDone) {
            this.firstAnnounceDone = true;
            boolean bl = this.architecture != null && this.architecture.modelsReady();
            String string2 = bl ? "LOCAL AI ACTIVE on team " + this.cfg.targetTeam + ": local focus ONNX ready (Team Strategy + Individual Tactic)" : "LOCAL AI ACTIVE on team " + this.cfg.targetTeam + ": rules fallback (focus ONNX unavailable)";
            this.appendHudLine(string2 + " | every " + String.format(Locale.ROOT, "%.0f", (double)this.cfg.tickIntervalTicks / 60.0) + "s");
            if (this.cfg.inGameAnnounce) {
                try {
                    this.api.getUi().showGameMessage(LocalizedText.Companion.literal("[Commander] " + string2 + " | every " + String.format(Locale.ROOT, "%.0f", (double)this.cfg.tickIntervalTicks / 60.0) + "s | logs: " + this.cfg.logDir), false, this.cfg.inGameAnnounceTicks);
                }
                catch (Throwable throwable) {
                    // empty catch block
                }
            }
        }
        if (!this.cfg.inGameAnnounce) {
            return;
        }
        try {
            this.api.getUi().showGameMessage(LocalizedText.Companion.literal("[Commander] " + CommanderMod.shorten(string, 150)), false, this.cfg.inGameAnnounceTicks);
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void showDecisionHistory() {
        try {
            ArrayList<String> arrayList;
            if (!this.canViewTargetTeam()) {
                this.api.getUi().showGameMessage(LocalizedText.Companion.literal("[Commander] log hidden: team " + this.localTeamId() + " cannot see team " + this.cfg.targetTeam + " logs"), false, 360);
                return;
            }
            MatchStats matchStats = this.stats;
            if (matchStats == null) {
                return;
            }
            MatchStats matchStats2 = matchStats;
            synchronized (matchStats2) {
                arrayList = new ArrayList<String>(matchStats.recentDecisions);
            }
            boolean bl = this.architecture != null && this.architecture.modelsReady();
            String string = "[Commander] team " + this.cfg.targetTeam + " history: " + matchStats.decisions + " decisions | L1=" + matchStats.layer1Decisions + " | L2 architecture=" + matchStats.architectureDecisions + " emergency=" + matchStats.emergencyDecisions + " rules=" + matchStats.rulesFallbackDecisions + " | " + (bl ? "focus ONNX ready" : "rules fallback");
            this.api.getUi().showGameMessage(LocalizedText.Companion.literal(string), false, 1200);
            if (arrayList.isEmpty()) {
                this.api.getUi().showGameMessage(LocalizedText.Companion.literal("[Commander] no decisions yet (the main-menu background battle is ignored)"), false, 1200);
                return;
            }
            int n = Math.min(arrayList.size(), this.cfg.maxRecentDecisions);
            for (int i = arrayList.size() - n; i < arrayList.size(); ++i) {
                this.api.getUi().showGameMessage(LocalizedText.Companion.literal("[Commander] " + CommanderMod.shorten((String)arrayList.get(i), 150)), false, 1200);
            }
            this.api.getUi().showGameMessage(LocalizedText.Companion.literal("[Commander] full history: " + this.cfg.logDir + " (commander-*.jsonl, report-*.txt)"), false, 1200);
        }
        catch (Throwable throwable) {
            try {
                this.api.getGame().warning("[RWCommander] in-game history failed: " + String.valueOf(throwable), throwable);
            }
            catch (Throwable throwable2) {
                // empty catch block
            }
        }
    }

    private static String shorten(String string, int n) {
        if (string == null) {
            return "";
        }
        String string2 = string.replace('\n', ' ').replace('\r', ' ').trim();
        if (string2.length() <= n) {
            return string2;
        }
        return string2.substring(0, Math.max(0, n - 3)) + "...";
    }

    private String allyClaimVeto(ObservationSnapshot observationSnapshot, DecisionOption decisionOption) {
        if (this.teamBoard == null || decisionOption == null || observationSnapshot == null) {
            return null;
        }
        if (!"expand".equals(decisionOption.id)) {
            return null;
        }
        if (decisionOption.targetX == null || decisionOption.targetY == null) {
            return null;
        }
        TeamStrategyBoard.Claim claim = this.teamBoard.claimByOther(this.currentAllyGroup(this.api), this.cfg.targetTeam, decisionOption.targetX.floatValue(), decisionOption.targetY.floatValue(), observationSnapshot.tick);
        if (claim == null) {
            return null;
        }
        return "resource pool already claimed by ally team " + claim.team + (String)(claim.optionId.isEmpty() ? "" : " (" + claim.optionId + ")");
    }

    private void recordExpansionClaim(DecisionOption decisionOption, long l) {
        if (this.teamBoard == null || decisionOption == null) {
            return;
        }
        if (!"expand".equals(decisionOption.id)) {
            return;
        }
        if (decisionOption.targetX == null || decisionOption.targetY == null) {
            return;
        }
        int n = this.currentAllyGroup(this.api);
        TeamStrategyBoard.Claim claim = this.teamBoard.claimExpansion(n, this.cfg.targetTeam, decisionOption.targetX.floatValue(), decisionOption.targetY.floatValue(), decisionOption.id, l);
        if (claim.team == this.cfg.targetTeam) {
            this.api.getGame().info("[RWCommander] team " + this.cfg.targetTeam + " claimed expansion pool at (" + String.format(Locale.ROOT, "%.0f,%.0f", Float.valueOf(claim.x), Float.valueOf(claim.y)) + ") for " + (claim.tick == l ? "own expansion" : "existing claim") + "; allyGroup=" + n + " ttl=" + this.teamBoard.claimTtlTicks() + " ticks");
        } else {
            this.api.getGame().info("[RWCommander] team " + this.cfg.targetTeam + " expansion pool already claimed by ally team " + claim.team + " at (" + String.format(Locale.ROOT, "%.0f,%.0f", Float.valueOf(claim.x), Float.valueOf(claim.y)) + "); claim not duplicated");
        }
    }

    private void trackOrderCooldown(DecisionOption decisionOption, long l, String string) {
        if (decisionOption == null) {
            return;
        }
        if ("hold".equals(decisionOption.id)) {
            return;
        }
        if (string != null && string.startsWith("accepted")) {
            this.cooldownUntil.put(decisionOption.id, l + this.cooldownTicks(decisionOption.id));
        }
    }

    private long cooldownTicks(String string) {
        if ("expand".equals(string)) {
            return this.cfg.expandCooldownTicks;
        }
        if ("defend".equals(string)) {
            return this.cfg.defendCooldownTicks;
        }
        if ("attack".equals(string)) {
            return this.cfg.attackCooldownTicks;
        }
        if ("scout".equals(string)) {
            return this.cfg.scoutCooldownTicks;
        }
        if ("produce".equals(string)) {
            return this.cfg.produceCooldownTicks;
        }
        if ("retreat".equals(string)) {
            return this.cfg.retreatCooldownTicks;
        }
        return this.cfg.dwellMinTicks;
    }

    private static DecisionOption findById(List<DecisionOption> list, String string) {
        if (string == null) {
            return null;
        }
        for (DecisionOption decisionOption : list) {
            if (!string.equals(decisionOption.id)) continue;
            return decisionOption;
        }
        return null;
    }

    private static DecisionOption findCanBeChosen(List<DecisionOption> list, String string) {
        DecisionOption decisionOption = CommanderMod.findById(list, string);
        return decisionOption != null && decisionOption.canBeChosen() ? decisionOption : null;
    }

    private static DecisionOption bestAlternative(List<DecisionOption> list, String string) {
        ArrayList<DecisionOption> arrayList = new ArrayList<DecisionOption>();
        for (DecisionOption decisionOption : list) {
            if (!decisionOption.canBeChosen() || decisionOption.id.equals(string) || "hold".equals(decisionOption.id)) continue;
            arrayList.add(decisionOption);
        }
        if (arrayList.isEmpty()) {
            return null;
        }
        return CommanderMod.findById(arrayList, DecisionEngine.chooseByRules(arrayList));
    }

    private static void countAuthority(MatchStats matchStats, String string, boolean bl) {
        boolean bl2 = "architecture-emergency".equals(string);
        boolean bl3 = "architecture".equals(string);
        if (bl) {
            if (bl2) {
                ++matchStats.layer1EmergencyDecisions;
            } else if (bl3) {
                ++matchStats.layer1ArchitectureDecisions;
            } else {
                ++matchStats.layer1RulesFallbackDecisions;
            }
        } else if (bl2) {
            ++matchStats.emergencyDecisions;
        } else if (bl3) {
            ++matchStats.architectureDecisions;
        } else {
            ++matchStats.rulesFallbackDecisions;
        }
    }

    private static String appendReason(String string, String string2) {
        if (string == null || string.isEmpty()) {
            return string2;
        }
        if (string2 == null || string2.isEmpty()) {
            return string;
        }
        return string + "; " + string2;
    }

    private boolean isBaseUnderAttack(ObservationSnapshot observationSnapshot, long l) {
        if (l <= this.baseUnderAttackUntilTick) {
            return true;
        }
        return !observationSnapshot.visibleEnemiesNearBase(this.cfg.defenseRadiusPx).isEmpty();
    }

    static double baseHpFraction(ObservationSnapshot observationSnapshot) {
        UnitRuntimeState unitRuntimeState;
        UnitRuntimeState unitRuntimeState2 = unitRuntimeState = observationSnapshot == null ? null : observationSnapshot.commandCenter();
        if (unitRuntimeState == null || unitRuntimeState.getMaxHealth() <= 0.0f) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(1.0, (double)unitRuntimeState.getHealth() / (double)unitRuntimeState.getMaxHealth()));
    }

    private void refreshBaseDamage(ObservationSnapshot observationSnapshot, long l) {
        boolean bl = false;
        HashMap<Long, Float> hashMap = new HashMap<Long, Float>();
        for (UnitRuntimeState object : observationSnapshot.own) {
            if (!object.isBuilding() || object.getRef() == null) continue;
            long l2 = object.getRef().getInstanceId();
            hashMap.put(l2, Float.valueOf(object.getHealth()));
            Float f = this.lastBuildingHp.get(l2);
            if (f == null || !(object.getHealth() < f.floatValue() - 0.5f)) continue;
            bl = true;
        }
        if (this.baselineCaptured) {
            for (Long l3 : this.lastBuildingHp.keySet()) {
                if (hashMap.containsKey(l3)) continue;
                bl = true;
            }
        }
        if (bl) {
            this.baseUnderAttackUntilTick = Math.max(this.baseUnderAttackUntilTick, l + 180L);
        }
        this.lastBuildingHp.clear();
        this.lastBuildingHp.putAll(hashMap);
    }

    private void updateOutcomeTracking(ObservationSnapshot observationSnapshot) {
        HashSet<Long> hashSet = new HashSet<Long>();
        HashSet<Long> hashSet2 = new HashSet<Long>();
        for (UnitRuntimeState object2 : observationSnapshot.own) {
            if (object2.getRef() == null) continue;
            if (object2.isBuilding()) {
                hashSet.add(object2.getRef().getInstanceId());
                continue;
            }
            hashSet2.add(object2.getRef().getInstanceId());
        }
        if (!this.baselineCaptured) {
            this.knownBuildings.addAll(hashSet);
            this.knownUnits.addAll(hashSet2);
            this.baselineCaptured = true;
            return;
        }
        for (Long l : hashSet) {
            if (this.knownBuildings.contains(l)) continue;
            ++this.stats.basesBuilt;
            this.knownBuildings.add(l);
        }
        for (Long l : hashSet2) {
            if (this.knownUnits.contains(l)) continue;
            ++this.stats.unitsProduced;
            this.knownUnits.add(l);
        }
        Iterator<Long> iterator = this.knownBuildings.iterator();
        while (iterator.hasNext()) {
            Long l = iterator.next();
            if (hashSet.contains(l)) continue;
            ++this.stats.basesLost;
            iterator.remove();
        }
        iterator = this.knownUnits.iterator();
        while (iterator.hasNext()) {
            Long l = iterator.next();
            if (hashSet2.contains(l)) continue;
            ++this.stats.unitsLost;
            iterator.remove();
        }
    }

    /*
     * WARNING - void declaration
     */
    private ObservationSnapshot observe(Api api, boolean bl) {
        int var20_27 = 0;
        Map<Long, Integer> sightTiles = null;
        long l;
        AiObservationScope aiObservationScope = new AiObservationScope(new LinkedHashSet<Integer>(Collections.singletonList(this.cfg.targetTeam)), true, true, false, null, null, null);
        AiObservationFrame aiObservationFrame = api.getAi().currentObservation(aiObservationScope);
        if (aiObservationFrame == null) {
            return null;
        }
        this.lastObservedTick = l = aiObservationFrame.getTick();
        if (this.firstTick < 0L) {
            this.firstTick = l;
            this.stats.startTick = l;
        }
        ObservationSnapshot observationSnapshot = new ObservationSnapshot();
        observationSnapshot.tick = l;
        observationSnapshot.frameId = aiObservationFrame.getFrameId();
        observationSnapshot.matchId = this.matchId;
        observationSnapshot.targetTeam = this.cfg.targetTeam;
        observationSnapshot.stats = this.statsTable;
        observationSnapshot.counters = this.counterMatrix;
        observationSnapshot.tracker = this.tracker;
        AiMapObservation aiMapObservation = aiObservationFrame.getMap();
        if (aiMapObservation != null && aiMapObservation.getWidth() > 0 && aiMapObservation.getHeight() > 0) {
            observationSnapshot.mapWidthTiles = aiMapObservation.getWidth();
            observationSnapshot.mapHeightTiles = aiMapObservation.getHeight();
            Integer n = aiMapObservation.getTileWidth();
            Integer n2 = aiMapObservation.getTileHeight();
            if (n != null && n > 0) {
                observationSnapshot.tileWidth = n.intValue();
            }
            if (n2 != null && n2 > 0) {
                observationSnapshot.tileHeight = n2.intValue();
            }
        }
        observationSnapshot.terminal = aiObservationFrame.getTerminalTeams() != null && aiObservationFrame.getTerminalTeams().contains(this.cfg.targetTeam);
        double d = 0.0;
        double d2 = 0.0;
        AiTeamObservation aiTeamObservation = null;
        for (AiTeamObservation teamObservation : aiObservationFrame.getTeams()) {
            if (teamObservation.getId() != this.cfg.targetTeam) continue;
            d = teamObservation.getCredits();
            d2 = teamObservation.getEnergy();
            observationSnapshot.defeated = teamObservation.getDefeated();
            aiTeamObservation = teamObservation;
        }
        observationSnapshot.credits = Economy.finite(d);
        observationSnapshot.energy = Economy.finite(d2);
        observationSnapshot.resources = Economy.balances(aiTeamObservation, d, d2);
        if (bl) {
            observationSnapshot.incomePerMin = this.computeIncome(observationSnapshot.credits, l);
        }
        EngineBridge.FogView fogView = EngineBridge.readFog(this.cfg.targetTeam);
        boolean bl2 = fogView.fogEnabled && fogView.available && fogView.data != null;
        boolean bl3 = !fogView.fogEnabled;
        observationSnapshot.fogNote = fogView.note + (fogView.fogEnabled ? "" : " (fog disabled on map)");
        ArrayList<UnitRuntimeState> arrayList = new ArrayList<UnitRuntimeState>();
        for (UnitRuntimeState object3 : aiObservationFrame.getUnits()) {
            if (object3 == null || object3.getRef() == null) continue;
            int n = object3.getRef().getTeamId();
            if (n == this.cfg.targetTeam) {
                observationSnapshot.own.add(object3);
                continue;
            }
            if (n < 0) continue;
            arrayList.add(object3);
        }
        for (UnitRuntimeState n : observationSnapshot.own) {
            Map<String, Double> map = Economy.production(n);
            for (Map.Entry<String, Double> entry : map.entrySet()) {
                Double d3 = observationSnapshot.production.get(entry.getKey());
                observationSnapshot.production.put(entry.getKey(), (d3 == null ? 0.0 : d3) + entry.getValue());
            }
        }
        this.logEconomyDiscovery(observationSnapshot);
        UnitRuntimeState commandCenter = observationSnapshot.commandCenter();
        if (commandCenter != null && commandCenter.getPosition() != null) {
            observationSnapshot.baseX = commandCenter.getPosition().getX();
            observationSnapshot.baseY = commandCenter.getPosition().getY();
        } else {
            observationSnapshot.baseX = observationSnapshot.worldWidth() / 2.0f;
            observationSnapshot.baseY = observationSnapshot.worldHeight() / 2.0f;
        }
        if (!bl2 && !bl3) {
            sightTiles = EngineBridge.readSightTiles();
        }
        this.ensureExplored(observationSnapshot.mapWidthTiles, observationSnapshot.mapHeightTiles);
        if (bl3) {
            for (int y = 0; y < observationSnapshot.mapHeightTiles; ++y) {
                Arrays.fill(this.exploredMemory[y], true);
            }
        } else if (bl2) {
            int n = Math.min(observationSnapshot.mapWidthTiles, fogView.data.length);
            for (int i = 0; i < n; ++i) {
                byte[] column = fogView.data[i];
                if (column == null) continue;
                int n2 = Math.min(observationSnapshot.mapHeightTiles, column.length);
                for (int j = 0; j < n2; ++j) {
                    if (column[j] >= 5) continue;
                    this.exploredMemory[j][i] = true;
                }
            }
        } else {
            if (sightTiles == null) {
                sightTiles = EngineBridge.readSightTiles();
            }
            for (UnitRuntimeState unitRuntimeState : observationSnapshot.own) {
                this.markSightCircle(observationSnapshot, unitRuntimeState, sightTiles);
            }
        }
        observationSnapshot.explored = new boolean[observationSnapshot.mapHeightTiles][observationSnapshot.mapWidthTiles];
        boolean bl4 = false;
        while (var20_27 < observationSnapshot.mapHeightTiles) {
            System.arraycopy(this.exploredMemory[var20_27], 0, observationSnapshot.explored[var20_27], 0, observationSnapshot.mapWidthTiles);
            ++var20_27;
        }
        for (UnitRuntimeState unitRuntimeState : arrayList) {
            ++observationSnapshot.auditRawEnemies;
            boolean bl5 = bl3 ? true : (bl2 ? fogView.isVisibleAt(unitRuntimeState.getPosition().getX(), unitRuntimeState.getPosition().getY()) : this.isWithinOwnSight(observationSnapshot, unitRuntimeState, sightTiles));
            if (!bl5) continue;
            observationSnapshot.visibleEnemies.add(unitRuntimeState);
            ++observationSnapshot.auditVisibleEnemies;
        }
        for (String string : observationSnapshot.learnRuntimeStats()) {
            try {
                api.getGame().info(string);
            }
            catch (Throwable throwable) {}
        }
        if (bl) {
            this.tracker.update(observationSnapshot.visibleEnemies, l, this.statsTable);
        }
        observationSnapshot.auditRemembered = this.tracker.remembered().size();
        for (WorldPosition worldPosition : aiObservationFrame.getResourcePools()) {
            boolean bl6;
            if (worldPosition == null) continue;
            observationSnapshot.rawPools.add(worldPosition);
            ++observationSnapshot.auditRawPools;
            int n = (int)(worldPosition.getX() / observationSnapshot.tileWidth);
            int n3 = (int)(worldPosition.getY() / observationSnapshot.tileHeight);
            boolean bl7 = bl6 = bl3 || n >= 0 && n3 >= 0 && n < this.exploredW && n3 < this.exploredH && this.exploredMemory[n3][n];
            if (!bl6) continue;
            boolean bl8 = false;
            for (UnitRuntimeState unitRuntimeState : observationSnapshot.own) {
                if (!unitRuntimeState.isBuilding() || !(ContactTracker.dist(unitRuntimeState.getPosition().getX(), unitRuntimeState.getPosition().getY(), worldPosition.getX(), worldPosition.getY()) <= 90.0)) continue;
                bl8 = true;
                break;
            }
            if (!bl8) {
                for (UnitRuntimeState unitRuntimeState : observationSnapshot.visibleEnemies) {
                    if (!unitRuntimeState.isBuilding() || !(ContactTracker.dist(unitRuntimeState.getPosition().getX(), unitRuntimeState.getPosition().getY(), worldPosition.getX(), worldPosition.getY()) <= 110.0)) continue;
                    bl8 = true;
                    break;
                }
            }
            double d4 = ContactTracker.dist(worldPosition.getX(), worldPosition.getY(), observationSnapshot.baseX, observationSnapshot.baseY);
            TeamStrategyBoard.Claim claim = this.teamBoard == null ? null : this.teamBoard.claimByOther(this.currentAllyGroup(api), this.cfg.targetTeam, worldPosition.getX(), worldPosition.getY(), l);
            boolean bl9 = claim != null;
            observationSnapshot.knownPools.add(new ObservationSnapshot.PoolInfo(worldPosition.getX(), worldPosition.getY(), bl8 || bl9, d4, bl9, claim == null ? -1 : claim.team, claim == null ? "" : claim.optionId));
        }
        observationSnapshot.auditKnownPools = observationSnapshot.knownPools.size();
        LinkedHashMap<String, List<CounterMatrix.Pick>> linkedHashMap = new LinkedHashMap<String, List<CounterMatrix.Pick>>();
        LinkedHashMap<String, UnitRuntimeState> linkedHashMap2 = new LinkedHashMap<String, UnitRuntimeState>();
        for (UnitRuntimeState unitRuntimeState : observationSnapshot.visibleEnemies) {
            if (linkedHashMap2.containsKey(unitRuntimeState.getTypeId())) continue;
            linkedHashMap2.put(unitRuntimeState.getTypeId(), unitRuntimeState);
        }
        for (Map.Entry<String, UnitRuntimeState> entry : linkedHashMap2.entrySet()) {
            List<CounterMatrix.Pick> arrayList2;
            String string = entry.getKey();
            UnitRuntimeState unitRuntimeState = entry.getValue();
            UnitStat unitStat = this.statsTable.resolve(string);
            if (unitStat == null) {
                unitStat = this.statsTable.getOrUnknown(string, unitRuntimeState.getAirborne(), unitRuntimeState.isBuilding());
            }
            linkedHashMap.put(string, (arrayList2 = this.counterMatrix.rankCountersAgainst(unitStat)).size() > 5 ? new ArrayList<CounterMatrix.Pick>(arrayList2.subList(0, 5)) : arrayList2);
        }
        observationSnapshot.counterPicksByEnemyType = linkedHashMap;
        if (bl) {
            this.refreshBaseDamage(observationSnapshot, l);
        }
        return observationSnapshot;
    }

    private void logEconomyDiscovery(ObservationSnapshot observationSnapshot) {
        boolean bl = false;
        for (String string : observationSnapshot.balances().keySet()) {
            bl |= this.loggedCurrencies.add("balance:" + string);
        }
        for (String string : observationSnapshot.production.keySet()) {
            bl |= this.loggedCurrencies.add("production:" + string);
        }
        if (bl) {
            try {
                this.api.getGame().info("[RWCommander] economy discovered at tick " + observationSnapshot.tick + ": resources={" + Economy.formatMap(observationSnapshot.balances()) + "} production={" + Economy.formatMap(observationSnapshot.production) + "} capabilities: builder=" + observationSnapshot.hasBuilderCapability() + " production=" + observationSnapshot.hasProductionCapability() + " income=" + observationSnapshot.hasIncomeCapability());
            }
            catch (Throwable throwable) {
                // empty catch block
            }
        }
        for (UnitRuntimeState unitRuntimeState : observationSnapshot.own) {
            if (unitRuntimeState.getAvailableActions() == null) continue;
            for (UnitAvailableAction unitAvailableAction : unitRuntimeState.getAvailableActions()) {
                if (unitAvailableAction == null || !unitAvailableAction.getAvailable()) continue;
                Map<String, Double> map = observationSnapshot.costOf(unitAvailableAction);
                for (String string : map.keySet()) {
                    if (observationSnapshot.balances().containsKey(string)) continue;
                    this.noteMechanicWarning(observationSnapshot, "unknown-currency:" + string, "unknown mechanic: action '" + unitAvailableAction.getActionId() + "' requires currency '" + string + "' which is not present in team resources (balance treated as 0)");
                }
            }
        }
    }

    private void noteMechanicWarning(ObservationSnapshot observationSnapshot, String string, String string2) {
        if (!this.warnedMechanics.add(string)) {
            return;
        }
        observationSnapshot.warnings.add(string2);
        try {
            this.api.getGame().warning("[RWCommander] " + string2, null);
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private double computeIncome(double d, long l) {
        double d2 = 0.0;
        if (this.lastIncomeTick >= 0L && l > this.lastIncomeTick) {
            d2 = (d - this.lastIncomeCredits) * 60.0 / (double)(l - this.lastIncomeTick);
            if (Math.abs(d2) > 1.0E7) {
                d2 = 0.0;
            }
            this.incomeEma = this.lastIncomeTick < 0L ? d2 : 0.7 * this.incomeEma + 0.3 * d2;
        }
        this.lastIncomeTick = l;
        this.lastIncomeCredits = d;
        return this.incomeEma;
    }

    private void ensureExplored(int n, int n2) {
        if (this.exploredMemory == null || this.exploredW != n || this.exploredH != n2) {
            this.exploredMemory = new boolean[n2][n];
            this.exploredW = n;
            this.exploredH = n2;
        }
    }

    private void markSightCircle(ObservationSnapshot observationSnapshot, UnitRuntimeState unitRuntimeState, Map<Long, Integer> map) {
        int n = map.getOrDefault(unitRuntimeState.getRef().getInstanceId(), 15);
        if (n <= 0) {
            n = 15;
        }
        double d = (float)n * Math.max(observationSnapshot.tileWidth, observationSnapshot.tileHeight);
        double d2 = d * d;
        float f = unitRuntimeState.getPosition().getX();
        float f2 = unitRuntimeState.getPosition().getY();
        for (int i = 0; i < observationSnapshot.mapHeightTiles; ++i) {
            for (int j = 0; j < observationSnapshot.mapWidthTiles; ++j) {
                float f3 = ((float)j + 0.5f) * observationSnapshot.tileWidth;
                float f4 = ((float)i + 0.5f) * observationSnapshot.tileHeight;
                if (!(ContactTracker.dist2(f, f2, f3, f4) <= d2)) continue;
                this.exploredMemory[i][j] = true;
            }
        }
    }

    private boolean isWithinOwnSight(ObservationSnapshot observationSnapshot, UnitRuntimeState unitRuntimeState, Map<Long, Integer> map) {
        if (observationSnapshot.own.isEmpty()) {
            return false;
        }
        float f = unitRuntimeState.getPosition().getX();
        float f2 = unitRuntimeState.getPosition().getY();
        for (UnitRuntimeState unitRuntimeState2 : observationSnapshot.own) {
            int n = map.getOrDefault(unitRuntimeState2.getRef().getInstanceId(), 15);
            if (n <= 0) {
                n = 15;
            }
            double d = (float)n * Math.max(observationSnapshot.tileWidth, observationSnapshot.tileHeight);
            if (!(ContactTracker.dist2(unitRuntimeState2.getPosition().getX(), unitRuntimeState2.getPosition().getY(), f, f2) <= d * d)) continue;
            return true;
        }
        return false;
    }

    private void registerMenuItems(Api api) {
        if (!this.cfg.inGameHistory && !this.cfg.inGameTeamSelect) {
            return;
        }
        try {
            if (this.historyMenuId != null) {
                api.getUi().removeInGameMenuItem(this.historyMenuId.intValue());
                this.historyMenuId = null;
            }
            if (this.teamMenuId != null) {
                api.getUi().removeInGameMenuItem(this.teamMenuId.intValue());
                this.teamMenuId = null;
            }
            if (this.resetMenuId != null) {
                api.getUi().removeInGameMenuItem(this.resetMenuId.intValue());
                this.resetMenuId = null;
            }
            if (this.clearMenuId != null) {
                api.getUi().removeInGameMenuItem(this.clearMenuId.intValue());
                this.clearMenuId = null;
            }
            if (this.cfg.inGameHistory) {
                this.historyMenuId = api.getUi().addInGameMenuItem(null, LocalizedText.Companion.literal("Commander log (show/hide)"), n -> {
                    if (this.hudAvailable) {
                        HudBridge.toggleVisible();
                    } else {
                        this.showDecisionHistory();
                    }
                    return Unit.INSTANCE;
                });
            }
            if (this.cfg.inGameHistory) {
                this.resetMenuId = api.getUi().addInGameMenuItem(null, LocalizedText.Companion.literal("Commander log: reset position & zoom"), n -> {
                    HudBridge.resetPosition();
                    return Unit.INSTANCE;
                });
                this.clearMenuId = api.getUi().addInGameMenuItem(null, LocalizedText.Companion.literal("Commander log: clear lines"), n -> {
                    this.clearHudLines();
                    return Unit.INSTANCE;
                });
            }
            if (this.cfg.inGameTeamSelect && !this.multiTeamController) {
                this.teamMenuId = api.getUi().addInGameMenuItem(null, LocalizedText.Companion.literal("Commander: AI team = " + this.cfg.targetTeam + " (change)"), n -> {
                    this.showTeamPicker();
                    return Unit.INSTANCE;
                });
            }
            api.getGame().info("[RWCommander] in-game menu items registered: log=" + this.historyMenuId + " team=" + this.teamMenuId);
        }
        catch (Throwable throwable) {
            api.getGame().warning("[RWCommander] in-game menu item registration failed: " + String.valueOf(throwable), throwable);
        }
    }

    private void showTeamPicker() {
        try {
            StringBuilder stringBuilder = new StringBuilder();
            try {
                for (AiPlayerState listedPlayer : this.api.getAi().listPlayers()) {
                    if (listedPlayer == null || listedPlayer.getDefeated() || listedPlayer.getMode() == AiPlayerMode.HUMAN) continue;
                    if (stringBuilder.length() > 0) {
                        stringBuilder.append("; ");
                    }
                    stringBuilder.append("team ").append(listedPlayer.getTeamId()).append(" = ").append(listedPlayer.getName() == null ? "AI" : listedPlayer.getName()).append(" (").append(listedPlayer.getUnitCount()).append(" units, ").append(this.teamRole(this.api, listedPlayer.getTeamId())).append(")");
                }
            }
            catch (Throwable throwable) {
                // empty catch block
            }
            String prompt = "Current commander team: " + this.cfg.targetTeam + " (" + this.teamRole(this.api, this.cfg.targetTeam) + "). Possible AI teams (enemy or ally): " + (stringBuilder.isEmpty() ? "(none seen yet)" : stringBuilder.toString()) + ". Enter the team number that should get the Decision Classifier commander.";
            FormDefinition form = new FormDefinition(LocalizedText.Companion.literal("Choose AI team for the commander (enemy or ally)"), LocalizedText.Companion.literal(prompt), Collections.singletonList(new FormField("teamId", LocalizedText.Companion.literal("AI team number"), String.valueOf(this.cfg.targetTeam), "team number from the list")), LocalizedText.Companion.literal("Use this team"), LocalizedText.Companion.literal("Cancel"));
            this.api.getUi().showForm(form, map -> {
                String teamText;
                if (map != null && (teamText = (String)map.get("teamId")) != null) {
                    try {
                        this.requestedTeam = Integer.parseInt(teamText.trim());
                    }
                    catch (NumberFormatException numberFormatException) {
                        // empty catch block
                    }
                }
                return Unit.INSTANCE;
            });
        }
        catch (Throwable throwable) {
            try {
                this.api.getGame().warning("[RWCommander] team picker failed: " + String.valueOf(throwable), throwable);
            }
            catch (Throwable throwable2) {
                // empty catch block
            }
        }
    }

    private void switchTargetTeam(Api api, int n) {
        try {
            AiPlayerState aiPlayerState = api.getAi().getPlayerState(n);
            if (aiPlayerState == null) {
                api.getUi().showGameMessage(LocalizedText.Companion.literal("[Commander] team " + n + " does not exist; still commanding team " + this.cfg.targetTeam), false, 360);
                return;
            }
            if (aiPlayerState.getMode() == AiPlayerMode.HUMAN) {
                api.getUi().showGameMessage(LocalizedText.Companion.literal("[Commander] team " + n + " is a human player; still commanding team " + this.cfg.targetTeam), false, 360);
                return;
            }
            if (aiPlayerState.getDefeated()) {
                api.getUi().showGameMessage(LocalizedText.Companion.literal("[Commander] team " + n + " is defeated; still commanding team " + this.cfg.targetTeam), false, 360);
                return;
            }
            if (n == this.cfg.targetTeam) {
                api.getUi().showGameMessage(LocalizedText.Companion.literal("[Commander] already commanding team " + n), false, 360);
                return;
            }
            int n2 = this.cfg.targetTeam;
            if (this.stats != null && this.stats.decisions > 0 && !this.terminalReported) {
                PerformanceReport.write(this.cfg.logDir, this.matchId, this.stats, this.lastSnap, this.cfg, this.journal, false);
            }
            if (this.journal != null) {
                this.journal.close();
            }
            this.cfg.targetTeam = n;
            this.cfg.applyTeamSettings(n);
            if (this.architecture != null) {
                this.architecture.close();
            }
            this.architecture = new CommanderArchitecture(this.cfg, this.statsTable, this.engine);
            this.architecture.load(api, this.launchDir);
            this.matchId = CommanderMod.newMatchId(n);
            this.stats = new MatchStats(this.matchId);
            this.stats.startWallMs = System.currentTimeMillis();
            this.resetMatchState();
            this.clearHudLines();
            this.journal = new DecisionJournal(this.cfg.logDir, this.matchId);
            if (this.architecture != null) {
                this.architecture.setDecisionJournal(this.journal);
            }
            if (this.enemyLogger != null) {
                this.enemyLogger.close();
            }
            this.enemyLogger = new EnemyMovementLogger(this.cfg.logDir, this.matchId, this.stats);
            this.registerMenuItems(api);
            String string = aiPlayerState.getName() == null ? "AI" : aiPlayerState.getName();
            this.appendHudLine("--- now commanding team " + n + " (" + string + ") ---");
            api.getGame().info("[RWCommander] target team switched from " + n2 + " to " + n + " (" + string + ", " + this.teamRole(api, n) + "); settings: ai_personality=" + this.cfg.archPersonality + " randomness=" + this.cfg.archRandomness + " rng_seed=" + this.cfg.archRandomSeed + "; journal: " + this.journal.file().getAbsolutePath());
            api.getUi().showGameMessage(LocalizedText.Companion.literal("[Commander] now commanding team " + n + " (" + string + "). New log: " + this.journal.file().getName()), false, 480);
        }
        catch (Throwable throwable) {
            try {
                api.getGame().error("[RWCommander] team switch failed", throwable);
            }
            catch (Throwable throwable2) {
                // empty catch block
            }
        }
    }

    private void resetMatchState() {
        this.tracker.reset();
        if (this.optionGenerator != null) {
            this.optionGenerator.resetMatchCounters();
        }
        if (this.assignmentTracker != null) {
            this.assignmentTracker.reset();
        }
        this.controlSeq = 0;
        if (this.architecture != null) {
            this.architecture.reset();
        }
        this.cooldownUntil.clear();
        this.lastPosture = null;
        this.lastCommandPosture = null;
        this.lastPostureChangeTick = 0L;
        this.consecutiveRepeats = 0;
        this.knownBuildings.clear();
        this.knownUnits.clear();
        this.baselineCaptured = false;
        this.lastBuildingHp.clear();
        this.baseUnderAttackUntilTick = -1L;
        this.emergencyDecisionActive = false;
        this.terminalReported = false;
        this.pendingJob = null;
        this.lastSnap = null;
        this.firstTick = -1L;
        this.lastObservedTick = -1L;
        this.lastIncomeTick = -1L;
        this.lastIncomeCredits = 0.0;
        this.incomeEma = 0.0;
        this.warnedMechanics.clear();
        this.loggedCurrencies.clear();
        this.exploredMemory = null;
        this.exploredW = 0;
        this.exploredH = 0;
        this.configured = false;
        this.firstAnnounceDone = false;
        this.reportWrittenOnExit = false;
        this.lastMapPath = "";
        this.lastHudAllowed = null;
    }

    private void resetForNewMatch(Api api) {
        try {
            if (this.stats != null && this.stats.decisions > 0 && !this.terminalReported) {
                PerformanceReport.write(this.cfg.logDir, this.matchId, this.stats, this.lastSnap, this.cfg, this.journal, false);
            }
            if (this.journal != null) {
                this.journal.close();
            }
            this.matchId = CommanderMod.newMatchId(this.cfg.targetTeam);
            this.stats = new MatchStats(this.matchId);
            this.stats.startWallMs = System.currentTimeMillis();
            this.resetMatchState();
            this.clearHudLines();
            this.journal = new DecisionJournal(this.cfg.logDir, this.matchId);
            if (this.architecture != null) {
                this.architecture.setDecisionJournal(this.journal);
            }
            if (this.enemyLogger != null) {
                this.enemyLogger.reset(this.matchId, this.stats);
            }
            this.lastMapPath = EngineBridge.currentMapPath();
            api.getGame().info("[RWCommander] new match detected -> " + this.matchId + " journal: " + this.journal.file().getAbsolutePath() + " (HUD and enemy monitor reset)");
        }
        catch (Throwable throwable) {
            api.getGame().warning("[RWCommander] new-match reset failed: " + String.valueOf(throwable), throwable);
        }
    }

    private void handleTerminal(Api api) {
        if (this.terminalReported) {
            return;
        }
        this.terminalReported = true;
        try {
            ObservationSnapshot observationSnapshot = this.lastSnap != null ? this.lastSnap : this.observe(api, true);
            boolean defeated = (observationSnapshot != null && observationSnapshot.defeated)
                    || (api != null && api.getAi().getPlayerState(this.cfg.targetTeam) != null
                    && api.getAi().getPlayerState(this.cfg.targetTeam).getDefeated());
            boolean terminal = (observationSnapshot != null && observationSnapshot.terminal) || defeated;
            if (this.architecture != null) {
                this.architecture.finishAdaptiveMatch(observationSnapshot, terminal, defeated);
            }
            File file = PerformanceReport.write(this.cfg.logDir, this.matchId, this.stats, observationSnapshot, this.cfg, this.journal, false);
            api.getGame().info("[RWCommander] match terminal (tick " + api.getGame().getTick() + "); final report: " + (file == null ? "write failed" : file.getAbsolutePath()));
        }
        catch (Throwable throwable) {
            api.getGame().warning("[RWCommander] final report failed: " + String.valueOf(throwable), throwable);
        }
        try {
            this.journal.close();
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        try {
            if (this.enemyLogger != null) {
                this.enemyLogger.close();
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        try {
            if (this.architecture != null) {
                this.architecture.onMatchEnd();
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private synchronized void writeExitReport(String string) {
        if (this.reportWrittenOnExit || this.stats == null || this.cfg == null) {
            return;
        }
        this.reportWrittenOnExit = true;
        try {
            if (this.stats.decisions <= 0) {
                return;
            }
            if (this.architecture != null) {
                this.architecture.finishAdaptiveMatch(this.lastSnap, false, false);
            }
            PerformanceReport.write(this.cfg.logDir, this.matchId, this.stats, this.lastSnap, this.cfg, this.journal, false);
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    public void dispose() {
        for (CommanderMod commanderMod : this.children) {
            try {
                commanderMod.dispose();
            }
            catch (Throwable throwable) {}
        }
        try {
            if (this.api != null && this.uiOwner) {
                if (this.historyMenuId != null) {
                    this.api.getUi().removeInGameMenuItem(this.historyMenuId.intValue());
                }
                if (this.teamMenuId != null) {
                    this.api.getUi().removeInGameMenuItem(this.teamMenuId.intValue());
                }
                if (this.resetMenuId != null) {
                    this.api.getUi().removeInGameMenuItem(this.resetMenuId.intValue());
                }
                if (this.clearMenuId != null) {
                    this.api.getUi().removeInGameMenuItem(this.clearMenuId.intValue());
                }
                HudBridge.unregister(this.api);
            }
            this.historyMenuId = null;
            this.teamMenuId = null;
            this.resetMenuId = null;
            this.clearMenuId = null;
            this.hudAvailable = false;
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        try {
            this.writeExitReport("dispose");
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        try {
            if (this.journal != null) {
                this.journal.close();
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        try {
            if (this.enemyLogger != null) {
                this.enemyLogger.close();
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        try {
            if (this.architecture != null) {
                this.architecture.close();
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }
}

