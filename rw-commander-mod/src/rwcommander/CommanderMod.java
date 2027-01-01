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
import kotlin.Unit;
import rwcommander.engine.CommanderArchitecture;
import rwcommander.engine.EconomyQuality;
import rwcommander.engine.TacticalFocus;
import rwcommander.engine.TeamDirective;
import rwcommander.engine.TeamStrategyBoard;
import rwcommander.engine.UnitAssignmentTracker;

import java.io.ByteArrayInputStream;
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
import java.util.Set;

/**
 * Fog-legal local commander layer.
 * The built-in AI keeps per-tick execution; this mod observes only what the team can see,
 * selects legal commander options with the local focus ONNX architecture and deterministic
 * rules fallback, executes one engine command, and journals every decision.
 */
public class CommanderMod extends JvmMod {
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
    private OrderPersistenceTracker orderPersistence;
    private int controlSeq = 0;
    private Validator validator;
    private rwcommander.engine.FeasibilityGuard feasibilityGuard;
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
    // Shared by the root commander and all multi-team children so the HUD shows every commanded team.
    private List<String> hudLines = new ArrayList<>();
    private CommanderMod root;
    private static final int HUD_MAX_LINES = 18;
    private static final int NO_TEAM_REQUEST = Integer.MIN_VALUE;
    private volatile int requestedTeam = NO_TEAM_REQUEST;
    private boolean testSwitchDone = false;
    private boolean testNewMatchDone = false;
    private boolean firstAnnounceDone = false;
    private final List<CommanderMod> children = new ArrayList<>();
    private TeamStrategyBoard teamBoard;
    private boolean uiOwner = true;
    private boolean multiTeamController = false;

    private String lastPosture;
    private String lastCommandPosture;
    private final Map<Long, Float> lastBuildingHp = new HashMap<>();
    private final Set<Long> knownBuildings = new HashSet<>();
    private final Set<Long> knownUnits = new HashSet<>();
    private final Set<String> warnedMechanics = new HashSet<>();
    private final Set<String> loggedCurrencies = new HashSet<>();
    private boolean baselineCaptured = false;
    private long baseUnderAttackUntilTick = -1;
    private boolean emergencyDecisionActive = false;
    private boolean terminalReported = false;
    private boolean reportWrittenOnExit = false;
    private ObservationSnapshot lastSnap;
    private long lastObservedTick = -1;
    private String lastMapPath = "";
    private long firstTick = -1;

    // economy / fog memory
    private long lastIncomeTick = -1;
    private double lastIncomeCredits = 0;
    private double incomeEma = 0;
    private boolean[][] exploredMemory;
    private int exploredW = 0;
    private int exploredH = 0;

    @Override
    public void init() {
        api = getApi();
        launchDir = System.getProperty("launch.dir", ".");
        cfg = CommanderConfig.load(launchDir);
        File defaultCfg = new File(new File(launchDir, "commander-logs"), "commander.properties");
        CommanderConfig.writeDefaultIfAbsent(defaultCfg);
        List<Integer> commanded = cfg.commandedTeamList();
        boolean multi = commanded.size() > 1;
        TeamStrategyBoard sharedBoard = null;
        if (multi && cfg.teamStrategyShare) {
            sharedBoard = new TeamStrategyBoard(
                    Math.max(TeamStrategyBoard.DEFAULT_TTL_TICKS, cfg.archTeamTicks * 3),
                    TeamStrategyBoard.DEFAULT_CLAIM_TTL_TICKS,
                    TeamStrategyBoard.DEFAULT_CLAIM_RADIUS, true);
        }
        root = this;
        hudLines = new ArrayList<>();
        startRuntime(api, cfg, true, sharedBoard, multi);
        if (multi) {
            for (int i = 1; i < commanded.size(); i++) {
                int team = commanded.get(i);
                CommanderConfig teamCfg = CommanderConfig.load(launchDir);
                teamCfg.selectTeam(team);
                CommanderMod child = new CommanderMod();
                child.launchDir = launchDir;
                child.root = this;
                child.hudLines = this.hudLines;
                child.startRuntime(api, teamCfg, false, sharedBoard, true);
                children.add(child);
            }
            api.getGame().info("[RWCommander] multi-team controller active: commandedTeams=" + commanded
                    + " (one commander per team; teamStrategyShare=" + cfg.teamStrategyShare
                    + "; shared Team-Layer director=" + (sharedBoard != null) + ")");
        }
    }

    private void startRuntime(Api sharedApi, CommanderConfig runtimeCfg, boolean uiOwnerFlag,
                               TeamStrategyBoard board, boolean multiTeam) {
        api = sharedApi;
        cfg = runtimeCfg;
        uiOwner = uiOwnerFlag;
        teamBoard = board;
        multiTeamController = multiTeam;
        matchId = newMatchId(cfg.targetTeam);
        api.getGame().info("[RWCommander] init v" + VERSION + " targetTeam=" + cfg.targetTeam
                + " uiOwner=" + uiOwner + " commandedTeams=" + cfg.commandedTeams
                + " teamStrategyShare=" + cfg.teamStrategyShare
                + " tickInterval=" + cfg.tickIntervalTicks
                + " observeOnly=" + cfg.observeOnly + " launchDir=" + launchDir);

        if (cfg.useLegacyTsv) {
            try (ResourceStream rs = api.getAssets().open("assets/mechanics-stats.tsv")) {
                statsTable = UnitStatTable.load(new ByteArrayInputStream(rs.readBytes()));
                api.getGame().info("[RWCommander] optional legacy mechanics-stats.tsv loaded (runtime-first still wins)");
            } catch (Throwable t) {
                statsTable = UnitStatTable.empty();
                api.getGame().warning("[RWCommander] mechanics-stats.tsv unavailable: " + t, t);
            }
        } else {
            statsTable = UnitStatTable.empty();
            api.getGame().info("[RWCommander] mechanics-stats.tsv disabled (runtime-first stats mode)");
        }
        counterMatrix = new CounterMatrix(statsTable);
        summarizer = new SituationSummarizer(cfg);
        optionGenerator = new OptionGenerator(cfg);
        layer1Controller = new Layer1Controller(cfg);
        assignmentTracker = new UnitAssignmentTracker(cfg);
        orderPersistence = new OrderPersistenceTracker(!cfg.observeOnly);
        validator = new Validator(cfg);
        feasibilityGuard = new rwcommander.engine.FeasibilityGuard(cfg);
        engine = new DecisionEngine();
        architecture = new CommanderArchitecture(cfg, statsTable, engine);
        if (teamBoard != null) {
            architecture.setTeamBoard(teamBoard, cfg.targetTeam, currentAllyGroup(api), cfg.teamStrategyShare);
        }
        architecture.load(api, launchDir);
        api.getGame().info("[RWCommander] architecture models: " + architecture.modelStatus());

        try {
            Map<String, Object> props = new HashMap<>();
            props.put("visibilityRadius", 0f);
            api.getAi().registerAgent(new AiAgentDefinition(
                    AGENT_ID,
                    LocalizedText.Companion.literal("RW Commander Decision Classifier"),
                    new AiAgentDriver.External("in_process", "in_process"),
                    new AiObservationSpec(true, true, true, false, 1),
                    new AiActionSpaceDefinition(new LinkedHashSet<>(Arrays.asList(UnitCommandType.values())), null, null, true),
                    props
            ));
        } catch (Throwable t) {
            api.getGame().error("[RWCommander] agent registration failed", t);
        }

        tracker.reset();
        stats = new MatchStats(matchId);
        stats.startWallMs = System.currentTimeMillis();
        journal = new DecisionJournal(cfg.logDir, matchId);
        if (architecture != null) architecture.setDecisionJournal(journal);
        enemyLogger = new EnemyMovementLogger(cfg.logDir, matchId, stats);
        api.getGame().info("[RWCommander] journal: " + journal.file().getAbsolutePath()
                + " architecture: " + journal.architectureFile().getAbsolutePath()
                + (journal.isEnabled() ? "" : " (DISABLED: " + journal.error() + ")"));

        try {
            api.getGame().repeat(10L, this::onFastTick);
            api.getGame().repeat(cfg.tickIntervalTicks, this::onDecisionTimer);
            api.getGame().schedule(Math.min(60L, cfg.tickIntervalTicks), this::onDecisionTimer);
            // Lightweight architecture/emergency cadence: checks baseUnderAttack every
            // archEmergencyTicks (30 ticks = 0.5 s), lets Layer 1 run every archIndividualTicks
            // (120 ticks = 2 s), and keeps Layer 2 on archTeamTicks (480 ticks = 8 s).
            api.getGame().repeat(cfg.archEmergencyTicks, this::onArchitectureTimer);
            if (cfg.enemyMovementLog || cfg.enemyHudUpdates) {
                api.getGame().repeat(cfg.enemyMonitorTicks, this::onEnemyMonitor);
            }
        } catch (Throwable t) {
            api.getGame().error("[RWCommander] task scheduling failed", t);
        }

        if (uiOwner) registerMenuItems(api);

        hudAvailable = uiOwner && HudBridge.register(api);
        api.getGame().info("[RWCommander] two-layer commander ready for team " + cfg.targetTeam
                + " (L1 single-AI control, L2 team commander; focus ONNX="
                + (architecture.modelsReady() ? "ready" : "fallback") + "); in-game log HUD "
                + (hudAvailable ? "registered (spectator/own team/ally by default; hudShowAllTeams=true shows it to every local team; toggle in the pause menu, drag header, Reset / +/- zoom)" : "unavailable; pause-menu log falls back to war-log history"));
        // Start every game with an empty overlay: the Compose HUD object keeps static lines across games.
        if (uiOwner) clearHudLines();

        if (uiOwner) {
            try {
                Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
                    @Override
                    public void run() {
                        for (CommanderMod child : children) child.writeExitReport("shutdown");
                        writeExitReport("shutdown");
                    }
                }, "rw-commander-report"));
            } catch (Throwable ignored) {
            }
        }
    }

    private int currentAllyGroup(Api api) {
        try {
            if (api != null && api.getGame() != null) {
                TeamState ts = api.getGame().team(cfg.targetTeam);
                if (ts != null) return ts.getAllyGroup();
            }
        } catch (Throwable ignored) {
        }
        return cfg.targetTeam;
    }

    private void refreshTeamContext(Api api) {
        if (architecture != null && teamBoard != null) {
            architecture.setTeamBoard(teamBoard, cfg.targetTeam, currentAllyGroup(api), cfg.teamStrategyShare);
        }
    }

    private static String newMatchId(int team) {
        return "t" + team + "-" + new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(new Date());
    }

    private void ensureConfigured(Api api) {
        if (configured) return;
        try {
            Map<String, Object> props = new HashMap<>();
            props.put("visibilityRadius", 0f);
            AiPlayerState st = api.getAi().configurePlayer(new AiPlayerConfig(
                    cfg.targetTeam, true, AiPlayerMode.GAME_AI, AGENT_ID,
                    new AiControlScope(new LinkedHashSet<>(Collections.singletonList(cfg.targetTeam)),
                            new LinkedHashSet<>(), new LinkedHashSet<>()),
                    props));
            configured = true;
            api.getGame().info("[RWCommander] team " + cfg.targetTeam + " kept on built-in AI (GAME_AI) with commander layer: " + st);
        } catch (Throwable t) {
            configured = true;
            api.getGame().error("[RWCommander] configurePlayer failed; continuing with built-in team settings", t);
        }
    }

    private void onFastTick(Api api) {
        try {
            // The main-menu background battle demo is not a real match; never command it.
            if (EngineBridge.isMenuBackground()) return;
            checkMatchChange(api);
            long tick = api.getGame().getTick();
            if (uiOwner && cfg.testSwitchTeam >= 0 && !testSwitchDone && tick >= cfg.testSwitchTick) {
                testSwitchDone = true;
                requestedTeam = cfg.testSwitchTeam;
            }
            int req = requestedTeam;
            if (req != NO_TEAM_REQUEST) {
                requestedTeam = NO_TEAM_REQUEST;
                switchTargetTeam(api, req);
            }
            ensureConfigured(api);
            if (pendingJob != null) applyPending(api);
            if (!terminalReported) {
                AiPlayerState st = api.getAi().getPlayerState(cfg.targetTeam);
                if (st != null && st.getDefeated()) {
                    handleTerminal(api);
                }
            }
        } catch (Throwable t) {
            try {
                if (stats != null) stats.recordError("fast tick: " + t);
                api.getGame().error("[RWCommander] fast tick failed", t);
            } catch (Throwable ignored) {
            }
        }
    }

    /** Samples only currently visible enemies and logs whether their movement continues, stops or turns. */
    private void onEnemyMonitor(Api api) {
        try {
            if (EngineBridge.isMenuBackground()) return;
            checkMatchChange(api);
            if (terminalReported || enemyLogger == null) return;
            // updateTracker=false: enemy monitoring must not perturb income EMA, contact tracks or
            // base-damage detection used by the decision layer.
            ObservationSnapshot snap = observe(api, false);
            if (snap == null || snap.terminal || snap.defeated) return;
            String hudLine = enemyLogger.update(snap, cfg, "");
            if (hudLine != null && cfg.enemyHudUpdates) appendHudLine(hudLine);
        } catch (Throwable t) {
            try {
                if (stats != null) stats.recordError("enemy monitor: " + t);
                api.getGame().error("[RWCommander] enemy movement monitor failed; continuing", t);
            } catch (Throwable ignored) {
            }
        }
    }

    /**
     * Pure new-match detector used by {@link #checkMatchChange}. A new match is a large tick
     * drop (restart on the same map) or a change of the loaded map path.
     */
    static boolean shouldResetForNewMatch(long lastObservedTick, long tick, String lastMapPath, String mapPath) {
        boolean tickDrop = lastObservedTick > 0 && tick + 60 < lastObservedTick;
        boolean mapChanged = lastMapPath != null && !lastMapPath.isEmpty()
                && mapPath != null && !mapPath.isEmpty() && !lastMapPath.equals(mapPath);
        return tickDrop || mapChanged;
    }

    private boolean checkMatchChange(Api api) {
        try {
            long tick = api.getGame().getTick();
            String map = EngineBridge.currentMapPath();
            if (shouldResetForNewMatch(lastObservedTick, tick, lastMapPath, map)) {
                resetForNewMatch(api);
                if (map != null && !map.isEmpty()) lastMapPath = map;
                return true;
            }
            if ((lastMapPath == null || lastMapPath.isEmpty()) && map != null && !map.isEmpty()) {
                lastMapPath = map;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    /**
     * Privacy rule: commander logs are visible only to a spectator, a player on the
     * commander's own team, or an ally sharing the same ally group. Enemy teams never see
     * them. Pure helper so the rule can be verified headlessly.
     */
    static boolean canViewCommanderLog(boolean localSpectator, int localTeamId, int localAllyGroup,
                                        int commanderTeamId, int commanderAllyGroup) {
        return localSpectator
                || localTeamId == commanderTeamId
                || localAllyGroup == commanderAllyGroup;
    }

    /**
     * Human-readable role of a candidate AI team relative to the local player:
     * your team, ally AI, enemy AI, or plain AI for a spectator/unknown local team.
     */
    static String teamRole(boolean localSpectator, int localTeamId, int localAllyGroup,
                             int targetTeamId, int targetAllyGroup) {
        if (localSpectator) return "AI";
        if (localTeamId == targetTeamId) return "your team";
        if (localAllyGroup == targetAllyGroup) return "ally AI";
        return "enemy AI";
    }

    private String teamRole(Api api, int teamId) {
        try {
            TeamState local = api.getGame().localTeam();
            TeamState target = api.getGame().team(teamId);
            if (local == null || target == null) return "AI";
            return teamRole(local.getSpectator(), local.getTeamId(), local.getAllyGroup(),
                    target.getTeamId(), target.getAllyGroup());
        } catch (Throwable t) {
            return "AI";
        }
    }

    /** True only for a spectator, the commander's own team, or an allied team. */
    private boolean canViewTargetTeam() {
        try {
            if (api == null || api.getGame() == null || cfg == null) return false;
            TeamState local = api.getGame().localTeam();
            if (local == null) return false;
            if (cfg.hudShowAllTeams) return true;
            TeamState target = api.getGame().team(cfg.targetTeam);
            int targetAlly = target == null ? cfg.targetTeam : target.getAllyGroup();
            return canViewCommanderLog(local.getSpectator(), local.getTeamId(), local.getAllyGroup(),
                    cfg.targetTeam, targetAlly);
        } catch (Throwable t) {
            return false;
        }
    }

    private boolean isLocalSpectator() {
        try {
            TeamState local = api == null || api.getGame() == null ? null : api.getGame().localTeam();
            return local != null && local.getSpectator();
        } catch (Throwable t) {
            return false;
        }
    }

    private int localTeamId() {
        try {
            TeamState local = api == null || api.getGame() == null ? null : api.getGame().localTeam();
            return local == null ? Integer.MIN_VALUE : local.getTeamId();
        } catch (Throwable t) {
            return Integer.MIN_VALUE;
        }
    }

    /**
     * Lightweight architecture cadence. Runs every archEmergencyTicks (30 ticks / 0.5 s):
     * detects baseUnderAttack early, refreshes due focus layers (L1 at archIndividualTicks,
     * L2 at archTeamTicks), and immediately interrupts with an emergency decision when an
     * attack starts. onFastTick stays non-blocking; this only performs a cheap observation
     * plus tiny focus ONNX predictions on the game thread.
     */
    private void onArchitectureTimer(Api api) {
        try {
            if (EngineBridge.isMenuBackground()) return;
            checkMatchChange(api);
            if (terminalReported || lastSnap == null) return;
            long tick = api.getGame().getTick();
            ObservationSnapshot snap = observe(api, false);
            if (snap == null) return;
            sampleOrderPersistence(api, snap, tick);
            if (snap.terminal || snap.defeated) return;
            // Track base damage every emergency cadence without perturbing income/contact EMA.
            refreshBaseDamage(snap, tick);
            boolean baseUnderAttack = isBaseUnderAttack(snap, tick);
            double baseHpFraction = baseHpFraction(snap);
            refreshTeamContext(api);
            List<String> archLines = architecture.evaluate(snap, baseUnderAttack, baseHpFraction, tick);
            for (String archLine : archLines) {
                api.getGame().info("[RWCommander] architecture tick " + tick + " " + archLine);
                appendHudLine("[ARCH] " + archLine);
            }
            syncRuntimeStats(api);
            runIdleControl(api, snap, tick, baseUnderAttack);
            if (!baseUnderAttack) {
                emergencyDecisionActive = false;
                return;
            }
            // Interrupt immediately when an attack starts (or after it stopped and restarted).
            // While already in an emergency cycle, focused architecture checks keep running
            // at this cadence and normal onDecisionTimer ticks continue.
            if (!emergencyDecisionActive && pendingJob == null) {
                emergencyDecisionActive = true;
                onDecisionTimer(api);
            }
        } catch (Throwable t) {
            try {
                if (stats != null) stats.recordError("architecture timer: " + t);
                api.getGame().error("[RWCommander] architecture timer failed; continuing", t);
            } catch (Throwable ignored) {
            }
        }
    }

    private void onDecisionTimer(Api api) {
        try {
            if (pendingJob != null) return; // previous decision still classifying
            if (EngineBridge.isMenuBackground()) return;
            // New match detection must run even after a terminal report, otherwise a second
            // match in the same RWX session would stay silent forever.
            checkMatchChange(api);
            if (terminalReported) return;
            long tick = api.getGame().getTick();
            if (cfg.testNewMatchTick >= 0 && !testNewMatchDone && tick >= cfg.testNewMatchTick) {
                testNewMatchDone = true;
                resetForNewMatch(api);
            }
            ObservationSnapshot snap = observe(api, true);
            if (snap == null) return;
            lastSnap = snap;
            sampleOrderPersistence(api, snap, tick);
            if (snap.terminal || snap.defeated) {
                handleTerminal(api);
                return;
            }
            if (!engineLogged) {
                engineLogged = true;
                api.getGame().info("[RWCommander] decision engine ready: local focus ONNX="
                        + (architecture.modelsReady() ? "ready" : "rules fallback")
                        + ", NLI=removed");
            }
            updateOutcomeTracking(snap);
            summarizer.summarize(snap);
            boolean baseUnderAttack = isBaseUnderAttack(snap, tick);
            double baseHpFraction = baseHpFraction(snap);
            architecture.eventRefresh(snap, EngineBridge.currentMapPath(), baseUnderAttack);
            refreshTeamContext(api);
            List<String> archLines = architecture.evaluate(snap, baseUnderAttack, baseHpFraction, tick);
            syncRuntimeStats(api);
            for (String archLine : archLines) {
                api.getGame().info("[RWCommander] architecture tick " + tick + " " + archLine);
                appendHudLine("[ARCH] " + archLine);
            }
            if (!archLines.isEmpty()) {
                api.getGame().info("[RWCommander] architecture-evidence " + architecture.evidenceSummary());
            }
            List<DecisionOption> layer1Options = cfg.layer1Enabled
                    ? layer1Controller.generate(snap, baseUnderAttack)
                    : new ArrayList<>();
            List<DecisionOption> options = optionGenerator.generate(snap, baseUnderAttack);
            if (feasibilityGuard != null && architecture != null) {
                feasibilityGuard.update(architecture.profile(), architecture.tacticalMap(),
                        architecture.outcomeMemory());
                applyFeasibilityGuard(snap, options);
                applyFeasibilityGuard(snap, layer1Options);
            }
            // Legality last: the guard may narrow unitIds; Validator checks only legal resource,
            // unit and target bounds. Posture stability lives in HysteresisLock.
            validator.validate(snap, options);
            validator.validate(snap, layer1Options);
            attachArchitectureScoring(options, architecture.lastTeamDirective());
            attachArchitectureScoring(layer1Options, architecture.lastIndividualFocus());
            emergencyDecisionActive = baseUnderAttack;
            EconomyQuality.Assessment econ = optionGenerator == null ? null : optionGenerator.lastEconomyAssessment();
            pendingJob = engine.startLayered(snap, layer1Options, options, baseUnderAttack,
                    architecture.focusHintOption(), architecture.layer1FocusHintOption(), econ);
            if (pendingJob != null && optionGenerator != null) {
                pendingJob.economyAssessment = econ;
                if (pendingJob.outcome != null && pendingJob.economyAssessment != null) {
                    pendingJob.outcome.economyJson = pendingJob.economyAssessment.toJson();
                }
            }
        } catch (Throwable t) {
            try {
                stats.recordError("decision timer: " + t);
                api.getGame().error("[RWCommander] decision failed; will retry next cycle", t);
            } catch (Throwable ignored) {
            }
        }
    }

    /** Copies per-match architecture/terrain/control counters into the report stats. */
    private void syncRuntimeStats(Api api) {
        if (stats == null) return;
        if (optionGenerator != null) {
            stats.blockedUnreachableBuilds = optionGenerator.totalBlockedUnreachableBuilds();
            stats.domainRedirectCount = optionGenerator.totalDomainRedirectCount();
            List<String> warnings = optionGenerator.drainWarnings();
            for (String w : warnings) {
                api.getGame().warning("[RWCommander] " + w, null);
                appendHudLine("[MAP] " + w);
            }
        }
        if (architecture != null && architecture.outcomeMemory() != null) {
            stats.catastrophicAoeThreat = architecture.outcomeMemory().catastrophicAoeThreat();
        }
        if (assignmentTracker != null) {
            stats.idleCombatUnitRatio = assignmentTracker.idleCombatRatio();
            stats.sweeperFireCount = assignmentTracker.sweeperFireCount();
            stats.leaseSkippedCount = assignmentTracker.leaseSkippedCount();
        }
    }

    private void sampleOrderPersistence(Api api, ObservationSnapshot snap, long tick) {
        if (orderPersistence == null || !orderPersistence.isEnabled() || snap == null) return;
        for (String line : orderPersistence.update(snap, tick)) {
            api.getGame().info(line);
        }
    }

    private void registerAcceptedOrder(DecisionOption option, ObservationSnapshot fresh, long tick) {
        if (option == null || fresh == null) return;
        if ("HOLD".equalsIgnoreCase(option.kind)) return;
        UnitAssignmentTracker.registerLeaseIfAccepted(assignmentTracker, option, true, tick);
        if (orderPersistence != null && orderPersistence.isEnabled()) {
            for (String line : orderPersistence.recordAccepted(option, fresh, tick)) {
                api.getGame().info(line);
            }
        }
    }

    /**
     * Runs every architecture cadence (30 ticks): refreshes the unit assignment tracker and,
     * when stalled mobile combat units exist, issues at most one low-rate control order.
     * This runs even when the commander posture is HOLD.
     */
    private void runIdleControl(Api api, ObservationSnapshot snap, long tick, boolean baseUnderAttack) {
        if (assignmentTracker == null || snap == null) return;
        assignmentTracker.update(snap, tick);
        if (stats != null) stats.idleCombatUnitRatio = assignmentTracker.idleCombatRatio();
        if (cfg.observeOnly) return;
        int leaseSkippedBefore = assignmentTracker.leaseSkippedCount();
        DecisionOption ctrl = assignmentTracker.planControl(snap, tick, baseUnderAttack);
        if (assignmentTracker.leaseSkippedCount() > leaseSkippedBefore) {
            api.getGame().info("[RWCommander] idle sweeper lease-skipped "
                    + (assignmentTracker.leaseSkippedCount() - leaseSkippedBefore)
                    + " unit eval(s) (total=" + assignmentTracker.leaseSkippedCount()
                    + ", activeLeases=" + assignmentTracker.activeLeaseCount(tick)
                    + ", sweeperFires=" + assignmentTracker.sweeperFireCount() + ")");
        }
        if (ctrl == null) return;
        String veto = executor.revalidate(snap, ctrl);
        if (veto != null) {
            if (stats != null) stats.controlOrdersFailed++;
            api.getGame().warning("[RWCommander] control order " + ctrl.id + " vetoed: " + veto, null);
            return;
        }
        ActionExecutor.Result r = executor.execute(api, snap, ctrl, matchId, 1_000_000 + (controlSeq++),
                cfg.targetTeam);
        if (r.accepted) {
            if (stats != null) {
                stats.controlOrdersSubmitted++;
                stats.ordersSubmitted++;
            }
            registerAcceptedOrder(ctrl, snap, tick);
            api.getGame().info("[RWCommander] control order accepted: " + r.order
                    + " (sweeperFires=" + assignmentTracker.sweeperFireCount()
                    + ", leaseSkipped=" + assignmentTracker.leaseSkippedCount() + ")");
            appendHudLine("[CTRL] " + ctrl.summary);
        } else {
            if (stats != null) {
                stats.controlOrdersFailed++;
                stats.ordersFailed++;
                stats.recordError("control order rejected: " + r.message);
            }
            api.getGame().warning("[RWCommander] control order rejected: " + r.order + " (" + r.message + ")", null);
        }
    }

    private static void attachArchitectureScoring(List<DecisionOption> options, TeamDirective directive) {
        if (options == null || directive == null) return;
        attachArchitectureScoring(options, directive.suggestedOptionId, directive.priority,
                directive.factorBreakdown, directive.momentumMultiplier, directive.momentumBonus,
                directive.switchMargin);
    }

    private static void attachArchitectureScoring(List<DecisionOption> options, TacticalFocus focus) {
        if (options == null || focus == null) return;
        attachArchitectureScoring(options, focus.suggestedOptionId, focus.priority,
                focus.factorBreakdown, focus.momentumMultiplier, focus.momentumBonus,
                focus.switchMargin);
    }

    private static void attachArchitectureScoring(List<DecisionOption> options, String optionId,
                                                   double utilityScore, String factorBreakdown,
                                                   double momentumMultiplier, double momentumBonus,
                                                   double switchMargin) {
        if (options == null || optionId == null || optionId.isEmpty()) return;
        for (DecisionOption o : options) {
            if (o != null && optionId.equals(o.id)) {
                o.utilityScore = Math.max(0.0, Math.min(1.0, utilityScore));
                o.factorBreakdown = factorBreakdown == null ? "" : factorBreakdown;
                o.momentumMultiplier = momentumMultiplier;
                o.momentumBonus = momentumBonus;
                o.switchMargin = switchMargin;
                return;
            }
        }
    }

    private void applyFeasibilityGuard(ObservationSnapshot snap, List<DecisionOption> options) {
        if (options == null) return;
        for (DecisionOption o : options) {
            if (!o.feasible || o.vetoReason != null) continue;
            rwcommander.engine.FeasibilityGuard.Result r = feasibilityGuard.check(snap, o);
            if (!r.allowed) o.vetoReason = "feasibility guard: " + r.reason;
        }
    }

    private void applyPending(Api api) {
        DecisionEngine.Job job = pendingJob;
        if (job == null) return;
        DecisionJournal.Outcome out = job.outcome;
        if (out == null) return;
        pendingJob = null;
        try {
            finishDecision(api, job, out);
        } catch (Throwable t) {
            try {
                stats.recordError("finish decision: " + t);
                api.getGame().error("[RWCommander] finishing decision failed; continuing", t);
            } catch (Throwable ignored) {
            }
        }
    }

    private void finishDecision(Api api, DecisionEngine.Job job, DecisionJournal.Outcome out) {
        ObservationSnapshot snap = job.snap;
        long tick = snap.tick;
        int seq = stats.decisions + 1;
        ObservationSnapshot fresh = null;
        try {
            fresh = observe(api, false);
        } catch (Throwable ignored) {
        }
        if (fresh == null) fresh = snap;

        DecisionJournal.Outcome layer1Out = job.layer1Outcome;
        DecisionOption layer1Chosen = null;
        if (layer1Out != null) {
            layer1Chosen = findCanBeChosen(job.layer1Options, layer1Out.chosenId);
            if (layer1Chosen == null) {
                String l1Rules = DecisionEngine.chooseByRules(job.layer1Options);
                DecisionOption rules = findById(job.layer1Options, l1Rules);
                layer1Out.fallbackReason = appendReason(layer1Out.fallbackReason,
                        "layer 1 chosen option " + layer1Out.chosenId + " not legal at decision close; rules fallback to "
                                + (rules == null ? Layer1Controller.HOLD : rules.id));
                layer1Chosen = rules != null ? rules : findById(job.layer1Options, Layer1Controller.HOLD);
            }
            if (layer1Chosen != null) layer1Out.chosenId = layer1Chosen.id;
            String l1Veto = executor.revalidate(fresh, layer1Chosen);
            if (l1Veto != null && !"HOLD".equals(layer1Chosen.kind)) {
                stats.layer1OrdersVetoedAtSubmit++;
                DecisionOption alt = bestAlternative(job.layer1Options, layer1Chosen.id);
                String altVeto = alt == null ? "no alternative" : executor.revalidate(fresh, alt);
                if (alt != null && altVeto == null) {
                    layer1Out.fallbackReason = appendReason(layer1Out.fallbackReason,
                            "layer 1 chosen " + layer1Chosen.id + " vetoed at submit (" + l1Veto + "); fallback to " + alt.id);
                    layer1Chosen = alt;
                } else {
                    layer1Out.fallbackReason = appendReason(layer1Out.fallbackReason,
                            "layer 1 chosen " + layer1Chosen.id + " vetoed at submit (" + l1Veto + "); L1_HOLD");
                    layer1Chosen = findById(job.layer1Options, Layer1Controller.HOLD);
                }
            }
            layer1Out.executedId = layer1Chosen == null ? Layer1Controller.HOLD : layer1Chosen.id;
            if (layer1Chosen == null) layer1Chosen = findById(job.layer1Options, Layer1Controller.HOLD);
            if (layer1Chosen != null) {
                layer1Out.localOrderStatus = layer1Chosen.localOrderStatus == null
                        ? "" : layer1Chosen.localOrderStatus;
                if ("HOLD".equals(layer1Chosen.kind)) {
                    layer1Out.holdReason = HoldReason.classify(snap, job.layer1Options, true,
                            layer1Out.fallbackReason);
                    layer1Chosen.holdReason = layer1Out.holdReason;
                    stats.recordHoldReason(true, layer1Out.holdReason);
                }
                if ("HOLD".equals(layer1Chosen.kind)) {
                    layer1Out.orderResult = "hold: no command issued";
                } else if (cfg.observeOnly) {
                    layer1Out.orderResult = "observeOnly: command not submitted (" + layer1Chosen.kind + ")";
                    layer1Out.ordersSubmitted.add("OBSERVE_ONLY " + layer1Chosen.summary);
                } else {
                    ExecutionResult l1x = executeWithImmediateFallback(api, fresh, job.layer1Options,
                            layer1Chosen, matchId, seq, cfg.targetTeam, layer1Out, true);
                    layer1Chosen = l1x.option;
                    layer1Out.chosenId = layer1Chosen.id;
                    layer1Out.executedId = layer1Chosen.id;
                    ActionExecutor.Result l1r = l1x.result;
                    layer1Out.orderResult = l1r.accepted ? "accepted" : ("rejected: " + l1r.message);
                    if (l1r.accepted) {
                        stats.layer1OrdersSubmitted++;
                        stats.ordersSubmitted++;
                        registerAcceptedOrder(layer1Chosen, fresh, tick);
                    } else {
                        stats.layer1OrdersFailed++;
                        stats.ordersFailed++;
                        stats.recordError("layer 1 order rejected: " + l1r.message);
                    }
                }
            }
            StringBuilder l1VetoSummary = new StringBuilder();
            for (DecisionOption o : job.layer1Options) {
                if (o.vetoReason != null) {
                    if (l1VetoSummary.length() > 0) l1VetoSummary.append("; ");
                    l1VetoSummary.append(o.id).append(": ").append(o.vetoReason);
                }
            }
            layer1Out.vetoSummary = l1VetoSummary.toString();
            stats.recordLocalOrderStatuses(job.layer1Options);
        }

        DecisionOption chosen = findCanBeChosen(job.options, out.chosenId);
        String rulesChoice = out.rulesChoice == null || out.rulesChoice.isEmpty()
                ? DecisionEngine.chooseByRules(job.options) : out.rulesChoice;
        if (chosen == null) {
            DecisionOption rules = findById(job.options, rulesChoice);
            out.fallbackReason = appendReason(out.fallbackReason,
                    "chosen option " + out.chosenId + " not legal at decision close; rules fallback to " + (rules == null ? "hold" : rules.id));
            chosen = rules != null ? rules : findById(job.options, OptionGenerator.HOLD);
        }
        if (chosen != null) out.chosenId = chosen.id;
        String veto = executor.revalidate(fresh, chosen);
        if (veto == null) veto = allyClaimVeto(fresh, chosen);
        if (veto != null && !"HOLD".equals(chosen.kind)) {
            stats.recordVeto("submit-revalidate");
            stats.ordersVetoedAtSubmit++;
            DecisionOption alt = bestAlternative(job.options, chosen.id);
            String altVeto = alt == null ? "no alternative" : executor.revalidate(fresh, alt);
            if (alt != null && altVeto == null) altVeto = allyClaimVeto(fresh, alt);
            if (alt != null && altVeto == null) {
                out.fallbackReason = appendReason(out.fallbackReason,
                        "chosen " + chosen.id + " vetoed at submit (" + veto + "); fallback to " + alt.id);
                chosen = alt;
            } else {
                out.fallbackReason = appendReason(out.fallbackReason,
                        "chosen " + chosen.id + " vetoed at submit (" + veto + "); HOLD");
                chosen = findById(job.options, OptionGenerator.HOLD);
            }
        }
        out.executedId = chosen.id;
        out.localOrderStatus = chosen.localOrderStatus == null ? "" : chosen.localOrderStatus;
        if ("HOLD".equals(chosen.kind)) {
            out.holdReason = HoldReason.classify(snap, job.options, false, out.fallbackReason);
            chosen.holdReason = out.holdReason;
            stats.recordHoldReason(false, out.holdReason);
        }

        if ("HOLD".equals(chosen.kind)) {
            out.orderResult = "hold: no command issued";
        } else if (cfg.observeOnly) {
            out.orderResult = "observeOnly: command not submitted (" + chosen.kind + ")";
            out.ordersSubmitted.add("OBSERVE_ONLY " + chosen.summary);
        } else {
            ExecutionResult x = executeWithImmediateFallback(api, fresh, job.options, chosen,
                    matchId, seq, cfg.targetTeam, out, false);
            chosen = x.option;
            out.chosenId = chosen.id;
            out.executedId = chosen.id;
            ActionExecutor.Result r = x.result;
            out.orderResult = r.accepted ? "accepted" : ("rejected: " + r.message);
            if (r.accepted) {
                stats.ordersSubmitted++;
                registerAcceptedOrder(chosen, fresh, tick);
            } else {
                stats.ordersFailed++;
                stats.recordError("order rejected: " + r.message);
            }
        }
        if (chosen != null && !"HOLD".equals(chosen.kind)
                && (cfg.observeOnly || out.orderResult.startsWith("accepted"))) {
            recordExpansionClaim(chosen, tick);
        }

        out.totalLatencyMs = (System.nanoTime() - job.startNanos) / 1_000_000.0;

        StringBuilder layer1Line = new StringBuilder();
        if (layer1Out != null && layer1Chosen != null) {
            stats.layer1Decisions++;
            countAuthority(stats, layer1Out.authority, true);
            stats.layer1LatenciesMs.add(layer1Out.totalLatencyMs);
            stats.recordLayer1Bundle(layer1Chosen.id);
            stats.lastLayer1Chosen = layer1Chosen.id;

            StringBuilder l1Mode = new StringBuilder(layer1Out.mode);
            if (layer1Out.rulesChoice != null && !layer1Out.rulesChoice.isEmpty()) {
                l1Mode.append(" rules=").append(layer1Out.rulesChoice);
            }
            if (layer1Out.authority != null && !layer1Out.authority.isEmpty()) {
                l1Mode.append(" authority=").append(layer1Out.authority);
            }
            if (layer1Out.architectureHint != null && !layer1Out.architectureHint.isEmpty()) {
                l1Mode.append(" hint=").append(layer1Out.architectureHint);
            }
            if (layer1Out.fallbackReason != null && !layer1Out.fallbackReason.isEmpty()) {
                l1Mode.append(" (").append(shorten(layer1Out.fallbackReason, 60)).append(")");
            }
            layer1Line.append("tick ").append(tick).append(": ").append(layer1Chosen.id).append(" [").append(l1Mode)
                    .append(", ").append(String.format(Locale.ROOT, "%.0f", layer1Out.totalLatencyMs)).append(" ms] -> ")
                    .append(layer1Out.orderResult).append(localOrderLog(layer1Chosen));
            stats.recordLayer1Recent(layer1Line.toString(), cfg.maxRecentDecisions);
            api.getGame().info("[RWCommander] layer1 #" + (stats.decisions + 1) + " " + layer1Line
                    + (layer1Out.fallbackReason == null || layer1Out.fallbackReason.isEmpty() ? "" : " | fallback: " + layer1Out.fallbackReason));
            appendHudLine("L1 #" + (stats.decisions + 1) + " " + layer1Line
                    + (layer1Out.fallbackReason == null || layer1Out.fallbackReason.isEmpty() ? "" : " | fallback: " + shorten(layer1Out.fallbackReason, 50)));
        }

        // ---- statistics ----
        stats.decisions++;
        stats.lastTick = tick;
        stats.recordIncomeFirst(out);
        countAuthority(stats, out.authority, false);
        stats.latenciesMs.add(out.totalLatencyMs);
        for (DecisionOption o : job.options) {
            if (o.vetoReason != null) stats.recordVeto(o.vetoReason);
        }
        stats.recordLocalOrderStatuses(job.options);
        stats.recordBundle(chosen.id);

        lastPosture = chosen.id;
        // HOLD is not a posture: count only switches between real command bundles.
        if (!OptionGenerator.HOLD.equals(chosen.id)) {
            if (lastCommandPosture != null && !lastCommandPosture.equals(chosen.id)) {
                stats.postureChanges++;
                stats.postureChangeLog.add(tick + ":" + lastCommandPosture + "->" + chosen.id);
            }
            lastCommandPosture = chosen.id;
        }

        int drop = Math.max(0, snap.auditRawEnemies - snap.auditVisibleEnemies);
        if (drop > stats.maxRawVisibleDrop) stats.maxRawVisibleDrop = drop;
        boolean hasRemembered = !snap.tracker.remembered().isEmpty();
        if (hasRemembered) stats.staleTrackDecisions++;
        for (ContactTrack t : snap.tracker.all()) {
            if (stats.lowestConfidenceActed < 0 || t.confidence < stats.lowestConfidenceActed) {
                stats.lowestConfidenceActed = t.confidence;
            }
        }

        stats.lastCredits = snap.credits;
        stats.lastOwnUnits = snap.own.size();
        stats.lastOwnPower = snap.ownCombatPower();
        stats.lastVisibleEnemies = snap.visibleEnemies.size();
        stats.lastEnemyPower = snap.visibleEnemyPower();
        stats.lastSummary = snap.summaryText.replace('\n', ' ');
        stats.lastChosen = chosen.id;
        stats.lastRawEnemies = snap.auditRawEnemies;
        stats.lastRemembered = snap.auditRemembered;

        StringBuilder vetoSummary = new StringBuilder();
        for (DecisionOption o : job.options) {
            if (o.vetoReason != null) {
                if (vetoSummary.length() > 0) vetoSummary.append("; ");
                vetoSummary.append(o.id).append(": ").append(o.vetoReason);
            }
        }
        out.vetoSummary = vetoSummary.toString();
        out.architectureSummary = architecture == null ? "" : architecture.architectureSummary();
        if (job.economyAssessment != null) {
            out.economyJson = job.economyAssessment.toJson();
            stats.recordEconomy(job.economyAssessment, job.options);
        }

        journal.append(snap, job.options, out, job.layer1Options, layer1Out, cfg);

        StringBuilder modeText = new StringBuilder(out.mode);
        if (out.rulesChoice != null && !out.rulesChoice.isEmpty()) {
            modeText.append(" rules=").append(out.rulesChoice);
        }
        if (out.authority != null && !out.authority.isEmpty()) {
            modeText.append(" authority=").append(out.authority);
        }
        if (out.architectureHint != null && !out.architectureHint.isEmpty()) {
            modeText.append(" hint=").append(out.architectureHint);
        }
        if (out.fallbackReason != null && !out.fallbackReason.isEmpty()) {
            modeText.append(" (").append(shorten(out.fallbackReason, 70)).append(")");
        }
        String line = "tick " + tick + ": " + chosen.id + " [" + modeText
                + ", " + String.format(Locale.ROOT, "%.0f", out.totalLatencyMs) + " ms] -> " + out.orderResult
                + localOrderLog(chosen);
        stats.recordRecent(line, cfg.maxRecentDecisions);

        api.getGame().info("[RWCommander] decision #" + stats.decisions + " " + line
                + (out.fallbackReason.isEmpty() ? "" : " | fallback: " + out.fallbackReason));

        appendHudLine("L2 #" + stats.decisions + " " + line
                + (out.fallbackReason == null || out.fallbackReason.isEmpty() ? "" : " | fallback: " + shorten(out.fallbackReason, 60)));
        announceInGame(line);

        if (stats.decisions % cfg.reportCheckpointDecisions == 0) {
            PerformanceReport.write(cfg.logDir, matchId, stats, snap, cfg, journal, orderPersistence, true);
        }
    }

    private static String localOrderLog(DecisionOption o) {
        if (o == null) return "";
        StringBuilder sb = new StringBuilder();
        if (o.localOrderStatus != null && !o.localOrderStatus.isEmpty()) {
            sb.append(" | local-order status=").append(o.localOrderStatus);
        }
        if (o.localOrderOdds != null) {
            sb.append(" target=").append(o.localOrderTargetTypeId == null ? "?" : o.localOrderTargetTypeId)
                    .append(" odds=").append(String.format(Locale.ROOT, "%.3f", o.localOrderOdds))
                    .append(" ratio=").append(String.format(Locale.ROOT, "%.2f",
                            o.localPowerRatio == null ? 0.0 : o.localPowerRatio))
                    .append(" own=").append(String.format(Locale.ROOT, "%.0f",
                            o.localOwnPower == null ? 0.0 : o.localOwnPower))
                    .append(" localEnemy=").append(String.format(Locale.ROOT, "%.0f",
                            o.localEnemyPower == null ? 0.0 : o.localEnemyPower));
        }
        if (o.holdReason != null && !o.holdReason.isEmpty()) {
            sb.append(" | holdReason=").append(o.holdReason);
        }
        return sb.toString();
    }

    /**
     * Adds one line to the in-game HUD log (bounded, newest last) and refreshes the overlay.
     * Lines are tagged with the commander team and are visible only to spectators or that team.
     */
    private void appendHudLine(String line) {
        if (line == null) return;
        if (!canViewTargetTeam()) return;
        String prefix = "T" + cfg.targetTeam + " ";
        String tagged = prefix + line;
        synchronized (hudLines) {
            hudLines.add(tagged);
            // Keep the newest HUD_MAX_LINES lines per team so both sides of a 2v2 stay readable.
            int count = 0;
            for (int i = hudLines.size() - 1; i >= 0; i--) {
                if (hudLines.get(i).startsWith(prefix)) {
                    count++;
                    if (count > HUD_MAX_LINES) hudLines.remove(i);
                }
            }
        }
        refreshHud();
    }

    private void clearHudLines() {
        synchronized (hudLines) {
            hudLines.clear();
        }
        if (hudAvailable) {
            // Also clear the Compose object's static state: it survives a mod re-init between games,
            // which would otherwise show the previous game's log lines until the first new decision.
            HudBridge.update("Commander Log", new ArrayList<>());
        }
        refreshHud();
    }

    private void refreshHud() {
        // In multi-team mode every child shares the root HUD; let the root write it once.
        if (root != null && root != this) {
            root.refreshHud();
            return;
        }
        if (!hudAvailable) return;
        boolean allowed = anyTeamViewable();
        HudBridge.setAllowed(allowed);
        if (lastHudAllowed == null || lastHudAllowed.booleanValue() != allowed) {
            lastHudAllowed = allowed;
            api.getGame().info("[RWCommander] HUD visibility=" + (allowed ? "visible" : "hidden")
                    + " (local team " + localTeamId() + (isLocalSpectator() ? " spectator" : "")
                    + ", commander " + hudTeamLabel() + ")");
        }
        if (!allowed) return;
        List<String> copy;
        synchronized (hudLines) {
            copy = new ArrayList<>(hudLines);
        }
        String title = "Commander Log - " + (isLocalSpectator() ? "SPECTATOR - " : "") + hudTeamLabel()
                + " - " + totalDecisions() + " decisions (2 layers)";
        HudBridge.update(title, copy);
    }

    private boolean anyTeamViewable() {
        CommanderMod r = root == null ? this : root;
        if (r.canViewTargetTeam()) return true;
        for (CommanderMod child : r.children) {
            if (child.canViewTargetTeam()) return true;
        }
        return false;
    }

    private int totalDecisions() {
        CommanderMod r = root == null ? this : root;
        int total = r.stats == null ? 0 : r.stats.decisions;
        for (CommanderMod child : r.children) {
            total += child.stats == null ? 0 : child.stats.decisions;
        }
        return total;
    }

    private String hudTeamLabel() {
        CommanderMod r = root == null ? this : root;
        List<Integer> teams = r.cfg == null ? new ArrayList<>() : r.cfg.commandedTeamList();
        if (teams.size() <= 1) return "team " + (r.cfg == null ? cfg.targetTeam : r.cfg.targetTeam);
        StringBuilder sb = new StringBuilder("teams ");
        for (int i = 0; i < teams.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(teams.get(i));
        }
        return sb.toString();
    }

    private void announceInGame(String line) {
        if (!canViewTargetTeam()) return;
        if (!firstAnnounceDone) {
            firstAnnounceDone = true;
            boolean focusReady = architecture != null && architecture.modelsReady();
            String status = focusReady
                    ? "LOCAL AI ACTIVE on team " + cfg.targetTeam + ": local focus ONNX ready (Team Strategy + Individual Tactic)"
                    : "LOCAL AI ACTIVE on team " + cfg.targetTeam + ": rules fallback (focus ONNX unavailable)";
            appendHudLine(status + " | every "
                    + String.format(Locale.ROOT, "%.0f", cfg.tickIntervalTicks / 60.0) + "s");
            if (cfg.inGameAnnounce) {
                try {
                    api.getUi().showGameMessage(LocalizedText.Companion.literal(
                            "[Commander] " + status + " | every "
                                    + String.format(Locale.ROOT, "%.0f", cfg.tickIntervalTicks / 60.0)
                                    + "s | logs: " + cfg.logDir), false, cfg.inGameAnnounceTicks);
                } catch (Throwable ignored) {
                }
            }
        }
        if (!cfg.inGameAnnounce) return;
        try {
            api.getUi().showGameMessage(LocalizedText.Companion.literal("[Commander] " + shorten(line, 150)),
                    false, cfg.inGameAnnounceTicks);
        } catch (Throwable ignored) {
            // In-game display is best-effort; the journal file is still written.
        }
    }

    /** Called from the in-game menu item "Commander log": dumps the recent decision history to the war log. */
    private void showDecisionHistory() {
        try {
            if (!canViewTargetTeam()) {
                api.getUi().showGameMessage(LocalizedText.Companion.literal(
                        "[Commander] log hidden: team " + localTeamId() + " cannot see team " + cfg.targetTeam + " logs"), false, 360);
                return;
            }
            MatchStats s = stats;
            if (s == null) return;
            List<String> lines;
            synchronized (s) {
                lines = new ArrayList<>(s.recentDecisions);
            }
            boolean ready = architecture != null && architecture.modelsReady();
            String header = "[Commander] team " + cfg.targetTeam + " history: " + s.decisions + " decisions | L1="
                    + s.layer1Decisions + " | L2 architecture=" + s.architectureDecisions
                    + " emergency=" + s.emergencyDecisions + " rules=" + s.rulesFallbackDecisions
                    + " | " + (ready ? "focus ONNX ready" : "rules fallback");
            api.getUi().showGameMessage(LocalizedText.Companion.literal(header), false, 1200);
            if (lines.isEmpty()) {
                api.getUi().showGameMessage(LocalizedText.Companion.literal(
                        "[Commander] no decisions yet (the main-menu background battle is ignored)"), false, 1200);
                return;
            }
            int max = Math.min(lines.size(), cfg.maxRecentDecisions);
            for (int i = lines.size() - max; i < lines.size(); i++) {
                api.getUi().showGameMessage(LocalizedText.Companion.literal("[Commander] " + shorten(lines.get(i), 150)),
                        false, 1200);
            }
            api.getUi().showGameMessage(LocalizedText.Companion.literal(
                    "[Commander] full history: " + cfg.logDir + " (commander-*.jsonl, report-*.txt)"), false, 1200);
        } catch (Throwable t) {
            try {
                api.getGame().warning("[RWCommander] in-game history failed: " + t, t);
            } catch (Throwable ignored) {
            }
        }
    }

    private static String shorten(String s, int max) {
        if (s == null) return "";
        String v = s.replace('\n', ' ').replace('\r', ' ').trim();
        if (v.length() <= max) return v;
        return v.substring(0, Math.max(0, max - 3)) + "...";
    }

    /** Veto an expansion whose resource pool was already claimed by an allied commander. */
    private String allyClaimVeto(ObservationSnapshot snap, DecisionOption option) {
        if (teamBoard == null || option == null || snap == null) return null;
        if (!OptionGenerator.EXPAND.equals(option.id)) return null;
        if (option.targetX == null || option.targetY == null) return null;
        TeamStrategyBoard.Claim c = teamBoard.claimByOther(currentAllyGroup(api), cfg.targetTeam,
                option.targetX, option.targetY, snap.tick);
        if (c == null) return null;
        return "resource pool already claimed by ally team " + c.team
                + (c.optionId.isEmpty() ? "" : " (" + c.optionId + ")");
    }

    /** Record the chosen expansion target as a short-lived team claim shared with allies. */
    private void recordExpansionClaim(DecisionOption option, long tick) {
        if (teamBoard == null || option == null) return;
        if (!OptionGenerator.EXPAND.equals(option.id)) return;
        if (option.targetX == null || option.targetY == null) return;
        int group = currentAllyGroup(api);
        TeamStrategyBoard.Claim c = teamBoard.claimExpansion(group, cfg.targetTeam,
                option.targetX, option.targetY, option.id, tick);
        if (c.team == cfg.targetTeam) {
            api.getGame().info("[RWCommander] team " + cfg.targetTeam + " claimed expansion pool at ("
                    + String.format(Locale.ROOT, "%.0f,%.0f", c.x, c.y) + ") for "
                    + (c.tick == tick ? "own expansion" : "existing claim")
                    + "; allyGroup=" + group + " ttl=" + teamBoard.claimTtlTicks() + " ticks");
        } else {
            api.getGame().info("[RWCommander] team " + cfg.targetTeam
                    + " expansion pool already claimed by ally team " + c.team
                    + " at (" + String.format(Locale.ROOT, "%.0f,%.0f", c.x, c.y) + "); claim not duplicated");
        }
    }

    private static DecisionOption findById(List<DecisionOption> options, String id) {
        if (id == null) return null;
        for (DecisionOption o : options) if (id.equals(o.id)) return o;
        return null;
    }

    private static DecisionOption findCanBeChosen(List<DecisionOption> options, String id) {
        DecisionOption o = findById(options, id);
        return o != null && o.canBeChosen() ? o : null;
    }

    private static final class ExecutionResult {
        final DecisionOption option;
        final ActionExecutor.Result result;

        ExecutionResult(DecisionOption option, ActionExecutor.Result result) {
            this.option = option;
            this.result = result;
        }
    }

    /**
     * Deterministic Top-K candidate order for same-tick fallback after an immediate engine rejection.
     * Excludes HOLD, the failed option, and any option already tried in this decision.
     */
    static java.util.List<DecisionOption> fallbackCandidates(List<DecisionOption> options,
                                                              java.util.Set<String> triedIds) {
        List<DecisionOption> remaining = new ArrayList<>();
        if (options == null || !rwcommander.engine.FeatureFlags.deterministicFallback()) return remaining;
        for (DecisionOption o : options) {
            if (o == null || o.id == null) continue;
            if (!o.canBeChosen()) continue;
            if (OptionGenerator.HOLD.equals(o.id) || OptionGenerator.HOLD.equals(o.kind)) continue;
            if (triedIds != null && triedIds.contains(o.id)) continue;
            remaining.add(o);
        }
        List<DecisionOption> ordered = new ArrayList<>();
        while (!remaining.isEmpty()) {
            String nextId = DecisionEngine.chooseByRules(remaining);
            DecisionOption next = findById(remaining, nextId);
            if (next == null) next = remaining.get(0);
            ordered.add(next);
            remaining.remove(next);
        }
        return ordered;
    }

    /**
     * Submits the selected option and, only after the engine's immediate rejection, tries the next
     * legal deterministic alternatives in the same tick. An accepted submission is never retried;
     * asynchronous failure after acceptance is outside this fallback.
     */
    private ExecutionResult executeWithImmediateFallback(Api api, ObservationSnapshot fresh,
                                                           List<DecisionOption> options, DecisionOption chosen,
                                                           String matchId, int seq, int targetTeam,
                                                           DecisionJournal.Outcome out, boolean layer1) {
        ActionExecutor.Result result = executor.execute(api, fresh, chosen, matchId, seq, targetTeam);
        out.ordersSubmitted.add(result.order);
        if (result.accepted) return new ExecutionResult(chosen, result);

        java.util.Set<String> tried = new java.util.LinkedHashSet<>();
        tried.add(chosen.id);
        String firstMessage = result.message;
        for (DecisionOption alt : fallbackCandidates(options, tried)) {
            tried.add(alt.id);
            String veto = executor.revalidate(fresh, alt);
            if (veto == null && !layer1) veto = allyClaimVeto(fresh, alt);
            if (veto != null) continue;
            ActionExecutor.Result altResult = executor.execute(api, fresh, alt, matchId, seq, targetTeam);
            out.ordersSubmitted.add(altResult.order);
            if (altResult.accepted) {
                String label = layer1 ? "layer 1 " : "";
                out.fallbackReason = appendReason(out.fallbackReason,
                        label + "chosen " + chosen.id + " rejected immediately (" + firstMessage
                                + "); same-tick fallback to " + alt.id);
                return new ExecutionResult(alt, altResult);
            }
            result = altResult;
        }
        return new ExecutionResult(chosen, result);
    }

    private static DecisionOption bestAlternative(List<DecisionOption> options, String excludeId) {
        List<DecisionOption> candidates = new ArrayList<>();
        for (DecisionOption o : options) {
            if (!o.canBeChosen() || o.id.equals(excludeId) || OptionGenerator.HOLD.equals(o.id)) continue;
            candidates.add(o);
        }
        if (candidates.isEmpty()) return null;
        return findById(candidates, DecisionEngine.chooseByRules(candidates));
    }

    private static void countAuthority(MatchStats s, String authority, boolean layer1) {
        boolean emergency = DecisionEngine.AUTHORITY_EMERGENCY.equals(authority);
        boolean architecture = DecisionEngine.AUTHORITY_ARCHITECTURE.equals(authority);
        if (layer1) {
            if (emergency) s.layer1EmergencyDecisions++;
            else if (architecture) s.layer1ArchitectureDecisions++;
            else s.layer1RulesFallbackDecisions++;
        } else {
            if (emergency) s.emergencyDecisions++;
            else if (architecture) s.architectureDecisions++;
            else s.rulesFallbackDecisions++;
        }
    }

    private static String appendReason(String a, String b) {
        if (a == null || a.isEmpty()) return b;
        if (b == null || b.isEmpty()) return a;
        return a + "; " + b;
    }

    private boolean isBaseUnderAttack(ObservationSnapshot snap, long tick) {
        if (tick <= baseUnderAttackUntilTick) return true;
        return !snap.visibleEnemiesNearBase(cfg.defenseRadiusPx).isEmpty();
    }

    /** HQ hull fraction; a missing/destroyed HQ counts as 0.0 so Layer 2 emergency still fires. */
    static double baseHpFraction(ObservationSnapshot snap) {
        UnitRuntimeState hq = snap == null ? null : snap.commandCenter();
        if (hq == null || hq.getMaxHealth() <= 0) return 0.0;
        return Math.max(0.0, Math.min(1.0, hq.getHealth() / (double) hq.getMaxHealth()));
    }

    /** Compares own building HP against the last sample to detect base damage between decisions. */
    private void refreshBaseDamage(ObservationSnapshot snap, long tick) {
        boolean damageSeen = false;
        Map<Long, Float> hpNow = new HashMap<>();
        for (UnitRuntimeState u : snap.own) {
            if (!u.isBuilding() || u.getRef() == null) continue;
            long id = u.getRef().getInstanceId();
            hpNow.put(id, u.getHealth());
            Float prev = lastBuildingHp.get(id);
            if (prev != null && u.getHealth() < prev - 0.5f) damageSeen = true;
        }
        if (baselineCaptured) {
            for (Long id : lastBuildingHp.keySet()) {
                if (!hpNow.containsKey(id)) damageSeen = true;
            }
        }
        if (damageSeen) baseUnderAttackUntilTick = Math.max(baseUnderAttackUntilTick, tick + 180);
        lastBuildingHp.clear();
        lastBuildingHp.putAll(hpNow);
    }

    private void updateOutcomeTracking(ObservationSnapshot snap) {
        Set<Long> nowBuildings = new HashSet<>();
        Set<Long> nowUnits = new HashSet<>();
        for (UnitRuntimeState u : snap.own) {
            if (u.getRef() == null) continue;
            if (u.isBuilding()) nowBuildings.add(u.getRef().getInstanceId());
            else nowUnits.add(u.getRef().getInstanceId());
        }
        if (!baselineCaptured) {
            knownBuildings.addAll(nowBuildings);
            knownUnits.addAll(nowUnits);
            baselineCaptured = true;
            return;
        }
        for (Long id : nowBuildings) {
            if (!knownBuildings.contains(id)) {
                stats.basesBuilt++;
                knownBuildings.add(id);
            }
        }
        for (Long id : nowUnits) {
            if (!knownUnits.contains(id)) {
                stats.unitsProduced++;
                knownUnits.add(id);
            }
        }
        Iterator<Long> it = knownBuildings.iterator();
        while (it.hasNext()) {
            Long id = it.next();
            if (!nowBuildings.contains(id)) {
                stats.basesLost++;
                it.remove();
            }
        }
        it = knownUnits.iterator();
        while (it.hasNext()) {
            Long id = it.next();
            if (!nowUnits.contains(id)) {
                stats.unitsLost++;
                it.remove();
            }
        }
    }

    private ObservationSnapshot observe(Api api, boolean updateTracker) {
        AiObservationScope scope = new AiObservationScope(
                new LinkedHashSet<>(Collections.singletonList(cfg.targetTeam)),
                true, true, false, null, null, null);
        AiObservationFrame frame = api.getAi().currentObservation(scope);
        if (frame == null) return null;
        long tick = frame.getTick();
        lastObservedTick = tick;
        if (firstTick < 0) {
            firstTick = tick;
            stats.startTick = tick;
        }
        ObservationSnapshot snap = new ObservationSnapshot();
        snap.tick = tick;
        snap.frameId = frame.getFrameId();
        snap.matchId = matchId;
        snap.targetTeam = cfg.targetTeam;
        snap.stats = statsTable;
        snap.counters = counterMatrix;
        snap.tracker = tracker;

        AiMapObservation map = frame.getMap();
        if (map != null && map.getWidth() > 0 && map.getHeight() > 0) {
            snap.mapWidthTiles = map.getWidth();
            snap.mapHeightTiles = map.getHeight();
            Integer mw = map.getTileWidth();
            Integer mh = map.getTileHeight();
            if (mw != null && mw > 0) snap.tileWidth = mw;
            if (mh != null && mh > 0) snap.tileHeight = mh;
        }
        snap.terminal = frame.getTerminalTeams() != null && frame.getTerminalTeams().contains(cfg.targetTeam);
        double credits = 0;
        double energy = 0;
        AiTeamObservation selfTeam = null;
        for (AiTeamObservation to : frame.getTeams()) {
            if (to.getId() == cfg.targetTeam) {
                credits = to.getCredits();
                energy = to.getEnergy();
                snap.defeated = to.getDefeated();
                selfTeam = to;
            }
        }
        snap.credits = Economy.finite(credits);
        snap.energy = Economy.finite(energy);
        snap.resources = Economy.balances(selfTeam, credits, energy);
        if (updateTracker) {
            snap.incomePerMin = computeIncome(snap.credits, tick);
        }

        EngineBridge.FogView fog = EngineBridge.readFog(cfg.targetTeam);
        Map<Long, Integer> sightMap = null;
        boolean fogGridUsable = fog.fogEnabled && fog.available && fog.data != null;
        boolean fogDisabled = !fog.fogEnabled;
        snap.fogNote = fog.note + (fog.fogEnabled ? "" : " (fog disabled on map)");

        List<UnitRuntimeState> enemies = new ArrayList<>();
        for (UnitRuntimeState u : frame.getUnits()) {
            if (u == null || u.getRef() == null) continue;
            int team = u.getRef().getTeamId();
            if (team == cfg.targetTeam) {
                snap.own.add(u);
            } else if (team >= 0) {
                enemies.add(u);
            }
        }
        for (UnitRuntimeState u : snap.own) {
            Map<String, Double> prod = Economy.production(u);
            for (Map.Entry<String, Double> e : prod.entrySet()) {
                Double prev = snap.production.get(e.getKey());
                snap.production.put(e.getKey(), (prev == null ? 0.0 : prev) + e.getValue());
            }
        }
        logEconomyDiscovery(snap);
        UnitRuntimeState cc = snap.commandCenter();
        if (cc != null && cc.getPosition() != null) {
            snap.baseX = cc.getPosition().getX();
            snap.baseY = cc.getPosition().getY();
        } else {
            snap.baseX = snap.worldWidth() / 2f;
            snap.baseY = snap.worldHeight() / 2f;
        }

        if (!fogGridUsable && !fogDisabled) {
            sightMap = EngineBridge.readSightTiles();
        }

        // Explored memory
        ensureExplored(snap.mapWidthTiles, snap.mapHeightTiles);
        if (fogDisabled) {
            for (int y = 0; y < snap.mapHeightTiles; y++) {
                Arrays.fill(exploredMemory[y], true);
            }
        } else if (fogGridUsable) {
            int tw = Math.min(snap.mapWidthTiles, fog.data.length);
            for (int tx = 0; tx < tw; tx++) {
                byte[] col = fog.data[tx];
                if (col == null) continue;
                int th = Math.min(snap.mapHeightTiles, col.length);
                for (int ty = 0; ty < th; ty++) {
                    if (col[ty] < 5) exploredMemory[ty][tx] = true;
                }
            }
        } else {
            if (sightMap == null) sightMap = EngineBridge.readSightTiles();
            for (UnitRuntimeState u : snap.own) markSightCircle(snap, u, sightMap);
        }
        snap.explored = new boolean[snap.mapHeightTiles][snap.mapWidthTiles];
        for (int y = 0; y < snap.mapHeightTiles; y++) {
            System.arraycopy(exploredMemory[y], 0, snap.explored[y], 0, snap.mapWidthTiles);
        }

        // Fog filter enemies
        for (UnitRuntimeState u : enemies) {
            snap.auditRawEnemies++;
            boolean visible;
            if (fogDisabled) {
                visible = true;
            } else if (fogGridUsable) {
                visible = fog.isVisibleAt(u.getPosition().getX(), u.getPosition().getY());
            } else {
                visible = isWithinOwnSight(snap, u, sightMap);
            }
            if (visible) {
                snap.visibleEnemies.add(u);
                snap.auditVisibleEnemies++;
            }
        }

        // Learn unknown unit types from runtime properties + typed fields on first sighting.
        for (String line : snap.learnRuntimeStats()) {
            try {
                api.getGame().info(line);
            } catch (Throwable ignored) {
            }
        }

        // Tracker
        if (updateTracker) {
            tracker.update(snap.visibleEnemies, tick, statsTable);
        }
        snap.auditRemembered = tracker.remembered().size();

        // Resource pools filtered by explored memory
        for (WorldPosition p : frame.getResourcePools()) {
            if (p == null) continue;
            snap.rawPools.add(p);
            snap.auditRawPools++;
            int tx = (int) (p.getX() / snap.tileWidth);
            int ty = (int) (p.getY() / snap.tileHeight);
            boolean explored = fogDisabled || (tx >= 0 && ty >= 0 && tx < exploredW && ty < exploredH && exploredMemory[ty][tx]);
            if (!explored) continue;
            boolean claimed = false;
            for (UnitRuntimeState o : snap.own) {
                if (!o.isBuilding()) continue;
                if (ContactTracker.dist(o.getPosition().getX(), o.getPosition().getY(), p.getX(), p.getY()) <= 90.0) {
                    claimed = true;
                    break;
                }
            }
            if (!claimed) {
                for (UnitRuntimeState e : snap.visibleEnemies) {
                    if (!e.isBuilding()) continue;
                    if (ContactTracker.dist(e.getPosition().getX(), e.getPosition().getY(), p.getX(), p.getY()) <= 110.0) {
                        claimed = true;
                        break;
                    }
                }
            }
            double d = ContactTracker.dist(p.getX(), p.getY(), snap.baseX, snap.baseY);
            TeamStrategyBoard.Claim allyClaim = teamBoard == null ? null
                    : teamBoard.claimByOther(currentAllyGroup(api), cfg.targetTeam, p.getX(), p.getY(), tick);
            boolean claimedByAlly = allyClaim != null;
            snap.knownPools.add(new ObservationSnapshot.PoolInfo(p.getX(), p.getY(), claimed || claimedByAlly, d,
                    claimedByAlly, allyClaim == null ? -1 : allyClaim.team,
                    allyClaim == null ? "" : allyClaim.optionId));
        }
        snap.auditKnownPools = snap.knownPools.size();

        // Counter picks per visible enemy type (derived from mechanics table in code)
        Map<String, List<CounterMatrix.Pick>> picksByType = new LinkedHashMap<>();
        Map<String, UnitRuntimeState> representative = new LinkedHashMap<>();
        for (UnitRuntimeState e : snap.visibleEnemies) {
            if (!representative.containsKey(e.getTypeId())) representative.put(e.getTypeId(), e);
        }
        for (Map.Entry<String, UnitRuntimeState> entry : representative.entrySet()) {
            String type = entry.getKey();
            UnitRuntimeState rep = entry.getValue();
            UnitStat es = statsTable.resolve(type);
            if (es == null) es = statsTable.getOrUnknown(type, rep.getAirborne(), rep.isBuilding());
            List<CounterMatrix.Pick> ranked = counterMatrix.rankCountersAgainst(es);
            picksByType.put(type, ranked.size() > 5 ? new ArrayList<>(ranked.subList(0, 5)) : ranked);
        }
        snap.counterPicksByEnemyType = picksByType;

        // Base damage detection
        if (updateTracker) {
            refreshBaseDamage(snap, tick);
        }
        return snap;
    }

    private void logEconomyDiscovery(ObservationSnapshot snap) {
        boolean changed = false;
        for (String c : snap.balances().keySet()) changed |= loggedCurrencies.add("balance:" + c);
        for (String c : snap.production.keySet()) changed |= loggedCurrencies.add("production:" + c);
        if (changed) {
            try {
                api.getGame().info("[RWCommander] economy discovered at tick " + snap.tick
                        + ": resources={" + Economy.formatMap(snap.balances()) + "}"
                        + " production={" + Economy.formatMap(snap.production) + "}"
                        + " capabilities: builder=" + snap.hasBuilderCapability()
                        + " production=" + snap.hasProductionCapability()
                        + " income=" + snap.hasIncomeCapability());
            } catch (Throwable ignored) {
            }
        }
        for (UnitRuntimeState u : snap.own) {
            if (u.getAvailableActions() == null) continue;
            for (UnitAvailableAction a : u.getAvailableActions()) {
                if (a == null || !a.getAvailable()) continue;
                Map<String, Double> cost = snap.costOf(a);
                for (String currency : cost.keySet()) {
                    if (!snap.balances().containsKey(currency)) {
                        noteMechanicWarning(snap, "unknown-currency:" + currency,
                                "unknown mechanic: action '" + a.getActionId() + "' requires currency '"
                                        + currency + "' which is not present in team resources (balance treated as 0)");
                    }
                }
            }
        }
    }

    private void noteMechanicWarning(ObservationSnapshot snap, String key, String text) {
        if (!warnedMechanics.add(key)) return;
        snap.warnings.add(text);
        try {
            api.getGame().warning("[RWCommander] " + text, null);
        } catch (Throwable ignored) {
        }
    }

    private double computeIncome(double credits, long tick) {
        double rate = 0;
        if (lastIncomeTick >= 0 && tick > lastIncomeTick) {
            rate = (credits - lastIncomeCredits) * 60.0 / (tick - lastIncomeTick);
            if (Math.abs(rate) > 1e7) rate = 0;
            incomeEma = lastIncomeTick < 0 ? rate : (0.7 * incomeEma + 0.3 * rate);
        }
        lastIncomeTick = tick;
        lastIncomeCredits = credits;
        return incomeEma;
    }

    private void ensureExplored(int w, int h) {
        if (exploredMemory == null || exploredW != w || exploredH != h) {
            exploredMemory = new boolean[h][w];
            exploredW = w;
            exploredH = h;
        }
    }

    private void markSightCircle(ObservationSnapshot snap, UnitRuntimeState u, Map<Long, Integer> sightMap) {
        int st = sightMap.getOrDefault(u.getRef().getInstanceId(), 15);
        if (st <= 0) st = 15;
        double r = st * Math.max(snap.tileWidth, snap.tileHeight);
        double r2 = r * r;
        float ux = u.getPosition().getX();
        float uy = u.getPosition().getY();
        for (int ty = 0; ty < snap.mapHeightTiles; ty++) {
            for (int tx = 0; tx < snap.mapWidthTiles; tx++) {
                float cx = (tx + 0.5f) * snap.tileWidth;
                float cy = (ty + 0.5f) * snap.tileHeight;
                if (ContactTracker.dist2(ux, uy, cx, cy) <= r2) exploredMemory[ty][tx] = true;
            }
        }
    }

    private boolean isWithinOwnSight(ObservationSnapshot snap, UnitRuntimeState enemy, Map<Long, Integer> sightMap) {
        if (snap.own.isEmpty()) return false;
        float ex = enemy.getPosition().getX();
        float ey = enemy.getPosition().getY();
        for (UnitRuntimeState o : snap.own) {
            int st = sightMap.getOrDefault(o.getRef().getInstanceId(), 15);
            if (st <= 0) st = 15;
            double r = st * Math.max(snap.tileWidth, snap.tileHeight);
            if (ContactTracker.dist2(o.getPosition().getX(), o.getPosition().getY(), ex, ey) <= r * r) return true;
        }
        return false;
    }

    private void registerMenuItems(Api api) {
        if (!cfg.inGameHistory && !cfg.inGameTeamSelect) return;
        try {
            if (historyMenuId != null) {
                api.getUi().removeInGameMenuItem(historyMenuId);
                historyMenuId = null;
            }
            if (teamMenuId != null) {
                api.getUi().removeInGameMenuItem(teamMenuId);
                teamMenuId = null;
            }
            if (resetMenuId != null) {
                api.getUi().removeInGameMenuItem(resetMenuId);
                resetMenuId = null;
            }
            if (clearMenuId != null) {
                api.getUi().removeInGameMenuItem(clearMenuId);
                clearMenuId = null;
            }
            if (cfg.inGameHistory) {
                historyMenuId = api.getUi().addInGameMenuItem(null,
                        LocalizedText.Companion.literal("Commander log (show/hide)"),
                        id -> {
                            if (hudAvailable) {
                                HudBridge.toggleVisible();
                            } else {
                                showDecisionHistory();
                            }
                            return Unit.INSTANCE;
                        });
            }
            if (cfg.inGameHistory) {
                resetMenuId = api.getUi().addInGameMenuItem(null,
                        LocalizedText.Companion.literal("Commander log: reset position & zoom"),
                        id -> {
                            HudBridge.resetPosition();
                            return Unit.INSTANCE;
                        });
                clearMenuId = api.getUi().addInGameMenuItem(null,
                        LocalizedText.Companion.literal("Commander log: clear lines"),
                        id -> {
                            clearHudLines();
                            return Unit.INSTANCE;
                        });
            }
            if (cfg.inGameTeamSelect && !multiTeamController) {
                teamMenuId = api.getUi().addInGameMenuItem(null,
                        LocalizedText.Companion.literal("Commander: AI team = " + cfg.targetTeam + " (change)"),
                        id -> {
                            showTeamPicker();
                            return Unit.INSTANCE;
                        });
            }
            api.getGame().info("[RWCommander] in-game menu items registered: log=" + historyMenuId + " team=" + teamMenuId);
        } catch (Throwable t) {
            api.getGame().warning("[RWCommander] in-game menu item registration failed: " + t, t);
        }
    }

    /** In-game menu: choose which AI team runs the Decision Classifier commander. */
    private void showTeamPicker() {
        try {
            StringBuilder avail = new StringBuilder();
            try {
                for (AiPlayerState st : api.getAi().listPlayers()) {
                    if (st == null || st.getDefeated()) continue;
                    if (st.getMode() == AiPlayerMode.HUMAN) continue;
                    if (avail.length() > 0) avail.append("; ");
                    avail.append("team ").append(st.getTeamId())
                            .append(" = ").append(st.getName() == null ? "AI" : st.getName())
                            .append(" (").append(st.getUnitCount()).append(" units, ")
                            .append(teamRole(api, st.getTeamId())).append(")");
                }
            } catch (Throwable ignored) {
            }
            String msg = "Current commander team: " + cfg.targetTeam
                    + " (" + teamRole(api, cfg.targetTeam) + "). Possible AI teams (enemy or ally): "
                    + (avail.isEmpty() ? "(none seen yet)" : avail.toString())
                    + ". Enter the team number that should get the Decision Classifier commander.";
            FormDefinition def = new FormDefinition(
                    LocalizedText.Companion.literal("Choose AI team for the commander (enemy or ally)"),
                    LocalizedText.Companion.literal(msg),
                    Collections.singletonList(new FormField("teamId",
                            LocalizedText.Companion.literal("AI team number"),
                            String.valueOf(cfg.targetTeam),
                            "team number from the list")),
                    LocalizedText.Companion.literal("Use this team"),
                    LocalizedText.Companion.literal("Cancel"));
            api.getUi().showForm(def, values -> {
                if (values != null) {
                    String v = values.get("teamId");
                    if (v != null) {
                        try {
                            requestedTeam = Integer.parseInt(v.trim());
                        } catch (NumberFormatException ignored) {
                        }
                    }
                }
                return Unit.INSTANCE;
            });
        } catch (Throwable t) {
            try {
                api.getGame().warning("[RWCommander] team picker failed: " + t, t);
            } catch (Throwable ignored) {
            }
        }
    }

    /** Runs on the game tick thread: move the commander to another AI team. */
    private void switchTargetTeam(Api api, int newTeam) {
        try {
            AiPlayerState st = api.getAi().getPlayerState(newTeam);
            if (st == null) {
                api.getUi().showGameMessage(LocalizedText.Companion.literal(
                        "[Commander] team " + newTeam + " does not exist; still commanding team " + cfg.targetTeam), false, 360);
                return;
            }
            if (st.getMode() == AiPlayerMode.HUMAN) {
                api.getUi().showGameMessage(LocalizedText.Companion.literal(
                        "[Commander] team " + newTeam + " is a human player; still commanding team " + cfg.targetTeam), false, 360);
                return;
            }
            if (st.getDefeated()) {
                api.getUi().showGameMessage(LocalizedText.Companion.literal(
                        "[Commander] team " + newTeam + " is defeated; still commanding team " + cfg.targetTeam), false, 360);
                return;
            }
            if (newTeam == cfg.targetTeam) {
                api.getUi().showGameMessage(LocalizedText.Companion.literal(
                        "[Commander] already commanding team " + newTeam), false, 360);
                return;
            }
            int oldTeam = cfg.targetTeam;
            if (stats != null && stats.decisions > 0 && !terminalReported) {
                PerformanceReport.write(cfg.logDir, matchId, stats, lastSnap, cfg, journal, orderPersistence, false);
            }
            if (journal != null) journal.close();
            cfg.targetTeam = newTeam;
            cfg.applyTeamSettings(newTeam);
            if (architecture != null) architecture.close();
            architecture = new CommanderArchitecture(cfg, statsTable, engine);
            architecture.load(api, launchDir);
            matchId = newMatchId(newTeam);
            stats = new MatchStats(matchId);
            stats.startWallMs = System.currentTimeMillis();
            resetMatchState();
            clearHudLines();
            journal = new DecisionJournal(cfg.logDir, matchId);
            if (architecture != null) architecture.setDecisionJournal(journal);
            if (enemyLogger != null) enemyLogger.close();
            enemyLogger = new EnemyMovementLogger(cfg.logDir, matchId, stats);
            registerMenuItems(api);
            String name = st.getName() == null ? "AI" : st.getName();
            appendHudLine("--- now commanding team " + newTeam + " (" + name + ") ---");
            api.getGame().info("[RWCommander] target team switched from " + oldTeam + " to " + newTeam
                    + " (" + name + ", " + teamRole(api, newTeam) + "); settings: ai_personality="
                    + cfg.archPersonality + " randomness=" + cfg.archRandomness + " rng_seed=" + cfg.archRandomSeed
                    + "; journal: " + journal.file().getAbsolutePath());
            api.getUi().showGameMessage(LocalizedText.Companion.literal(
                    "[Commander] now commanding team " + newTeam + " (" + name + "). New log: " + journal.file().getName()),
                    false, 480);
        } catch (Throwable t) {
            try {
                api.getGame().error("[RWCommander] team switch failed", t);
            } catch (Throwable ignored) {
            }
        }
    }

    private void resetMatchState() {
        tracker.reset();
        if (optionGenerator != null) optionGenerator.resetMatchCounters();
        if (assignmentTracker != null) assignmentTracker.reset();
        if (orderPersistence != null) orderPersistence.reset();
        controlSeq = 0;
        if (architecture != null) architecture.reset();
        lastPosture = null;
        lastCommandPosture = null;
        knownBuildings.clear();
        knownUnits.clear();
        baselineCaptured = false;
        lastBuildingHp.clear();
        baseUnderAttackUntilTick = -1;
        emergencyDecisionActive = false;
        terminalReported = false;
        pendingJob = null;
        lastSnap = null;
        firstTick = -1;
        lastObservedTick = -1;
        lastIncomeTick = -1;
        lastIncomeCredits = 0;
        incomeEma = 0;
        warnedMechanics.clear();
        loggedCurrencies.clear();
        exploredMemory = null;
        exploredW = 0;
        exploredH = 0;
        configured = false;
        firstAnnounceDone = false;
        reportWrittenOnExit = false;
        lastMapPath = "";
        lastHudAllowed = null;
    }

    private void resetForNewMatch(Api api) {
        try {
            if (stats != null && stats.decisions > 0 && !terminalReported) {
                // Match was abandoned/restarted without a terminal event: still leave a final report.
                PerformanceReport.write(cfg.logDir, matchId, stats, lastSnap, cfg, journal, orderPersistence, false);
            }
            if (journal != null) journal.close();
            matchId = newMatchId(cfg.targetTeam);
            stats = new MatchStats(matchId);
            stats.startWallMs = System.currentTimeMillis();
            resetMatchState();
            clearHudLines();
            journal = new DecisionJournal(cfg.logDir, matchId);
            if (architecture != null) architecture.setDecisionJournal(journal);
            if (enemyLogger != null) enemyLogger.reset(matchId, stats);
            lastMapPath = EngineBridge.currentMapPath();
            api.getGame().info("[RWCommander] new match detected -> " + matchId
                    + " journal: " + journal.file().getAbsolutePath()
                    + " (HUD and enemy monitor reset)");
        } catch (Throwable t) {
            api.getGame().warning("[RWCommander] new-match reset failed: " + t, t);
        }
    }

    private void handleTerminal(Api api) {
        if (terminalReported) return;
        terminalReported = true;
        try {
            ObservationSnapshot snap = lastSnap != null ? lastSnap : observe(api, true);
            File f = PerformanceReport.write(cfg.logDir, matchId, stats, snap, cfg, journal, orderPersistence, false);
            api.getGame().info("[RWCommander] match terminal (tick " + api.getGame().getTick()
                    + "); final report: " + (f == null ? "write failed" : f.getAbsolutePath()));
        } catch (Throwable t) {
            api.getGame().warning("[RWCommander] final report failed: " + t, t);
        }
        try {
            journal.close();
        } catch (Throwable ignored) {
        }
        try {
            if (enemyLogger != null) enemyLogger.close();
        } catch (Throwable ignored) {
        }
        try {
            if (architecture != null) architecture.onMatchEnd();
        } catch (Throwable ignored) {
        }
    }

    private synchronized void writeExitReport(String why) {
        if (reportWrittenOnExit || stats == null || cfg == null) return;
        reportWrittenOnExit = true;
        try {
            if (stats.decisions <= 0) return;
            PerformanceReport.write(cfg.logDir, matchId, stats, lastSnap, cfg, journal, orderPersistence, false);
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void dispose() {
        for (CommanderMod child : children) {
            try {
                child.dispose();
            } catch (Throwable ignored) {
            }
        }
        try {
            if (api != null && uiOwner) {
                if (historyMenuId != null) api.getUi().removeInGameMenuItem(historyMenuId);
                if (teamMenuId != null) api.getUi().removeInGameMenuItem(teamMenuId);
                if (resetMenuId != null) api.getUi().removeInGameMenuItem(resetMenuId);
                if (clearMenuId != null) api.getUi().removeInGameMenuItem(clearMenuId);
                HudBridge.unregister(api);
            }
            historyMenuId = null;
            teamMenuId = null;
            resetMenuId = null;
            clearMenuId = null;
            hudAvailable = false;
        } catch (Throwable ignored) {
        }
        try {
            writeExitReport("dispose");
        } catch (Throwable ignored) {
        }
        try {
            if (journal != null) journal.close();
        } catch (Throwable ignored) {
        }
        try {
            if (enemyLogger != null) enemyLogger.close();
        } catch (Throwable ignored) {
        }
        try {
            if (architecture != null) architecture.close();
        } catch (Throwable ignored) {
        }
    }
}
