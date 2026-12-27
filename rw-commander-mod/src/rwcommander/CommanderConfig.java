package rwcommander;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Properties;

/** Tunable settings. All calibration happens here; the model weights are never changed. */
public final class CommanderConfig {
    // Team-scoped match-start settings: global values loaded from file/system properties, plus
    // per-team overrides applied for the commanded team (team<N>.ai_personality/randomness/rng_seed).
    private Properties sourceProperties = new Properties();
    private String baseArchPersonality = "Balanced";
    private double baseArchRandomness = 0.5;
    private long baseArchRandomSeed = 20261226L;

    // Team and cadence
    public int targetTeam = 1;
    // Optional comma-separated list of AI teams this one mod instance drives together (e.g. "1,2").
    // Empty = only targetTeam. Each team gets its own team<N>.* settings and log/journal.
    // Teams in the same ally group share Layer 2 directives and expansion claims when
    // teamStrategyShare is true.
    public String commandedTeams = "";
    public boolean teamStrategyShare = true;
    public int tickIntervalTicks = 480;      // commander cycle (8 s at 60 ticks/s)
    public int eventMonitorTicks = 30;       // lightweight event check cadence
    public double defenseRadiusPx = 420.0;   // enemies inside this radius of base trigger base defense
    public double retreatHpFraction = 0.35;
    public double attackPowerRatio = 0.75;   // own combat power must be >= this * visible enemy power to attack

    // Classifier (MobileBERT NLI advisory; diagnostic/legacy opt-in only)
    // Default OFF: architecture focus ONNX models + Utility AI are the production path, and
    // resolveAuthority() ignores the NLI opinion whenever an architecture hint exists.
    public boolean useClassifier = false;
    // MobileBERT-MNLI int8 is conservative on long domain premises (observed entailment 0.05-0.10 on clear cases);
    // options are ranked by score = entailment - contradiction, and the classifier abstains if the best
    // entailment is below abstainMinProb or the top-2 score margin is below abstainMargin.
    public float abstainMinProb = 0.05f;
    public float abstainMargin = 0.08f;
    public int inferenceTimeoutMs = 1000;
    public int maxConsecutiveInferErrors = 3;
    public int classifierThreads = 2;
    public int maxSummaryWords = 240;
    public String modelDir = "";             // external diagnostic NLI dir; production jar bundles no NLI model

    // Anti flip-flop / cooldowns
    public int dwellMinTicks = 480;
    public int maxConsecutiveRepeats = 3;
    public int expandCooldownTicks = 900;
    public int defendCooldownTicks = 240;
    public int attackCooldownTicks = 600;
    public int scoutCooldownTicks = 900;
    public int produceCooldownTicks = 480;
    public int retreatCooldownTicks = 300;

    // Logging / reports
    public String logDir = "";               // empty = <launch.dir>/commander-logs
    public int reportCheckpointDecisions = 5;
    public boolean observeOnly = false;      // log decisions but issue no orders
    public boolean verboseLog = true;
    public String forceInferenceError = "";  // test hook: "" | "once" | "always"
    public int testSwitchTeam = -1;          // test hook: switch to this team at testSwitchTick (-1 = off)
    public long testSwitchTick = 600;        // test hook tick for testSwitchTeam
    public int testNewMatchTick = -1;        // test hook: simulate a new match at this tick (-1 = off)
    public int maxRecentDecisions = 20;

    // Two-layer decision classifier: Layer 1 = single-AI enemy control, Layer 2 = team commander
    public boolean layer1Enabled = true;

    // Modular architecture cadence (ONNX boundary: never every tick)
    public int archTeamTicks = 480;               // Team Strategy every 8 s at 60 ticks/s (5-10 s band)
    public int archIndividualTicks = 120;         // Individual AI every 2 s (1-3 s band)
    public int archEmergencyTicks = 30;           // emergency detection/interrupt cadence (0.5 s)
    public int archLayer2Ticks = -1;              // legacy alias -> archTeamTicks when set > 0
    public int archLayer1Ticks = -1;              // legacy alias -> archIndividualTicks when set > 0
    public boolean archUseOnnx = true;            // false = 100% pure Utility AI (no ONNX models)
    public double archEmergencyBaseHpFraction = 0.75; // HQ hull below this + attack = emergency
    // Optional legacy mechanics-stats.tsv. OFF by default: live runtime properties are the source of truth.
    public boolean useLegacyTsv = false;
    /** Max land-only combat units allowed on an island-trapped map before production redirects. */
    public int islandGarrisonCap = 4;
    /** Idle-unit sweeper cadence (ticks) and minimum stall duration before pulling a unit. */
    public int idleControlTicks = 30;
    public int idleStallTicks = 180;
    public int idleControlCooldownTicks = 600;

    // Hybrid Utility + optional ONNX decoding
    public String archPersonality = "Balanced";   // Balanced | Rusher | Boomer | Turtle | Tech_Focused | Random
    public double archRandomness = 0.5;           // 0.0 = strict argmax; >0 samples top-2/3
    public int archRandomTopK = 3;                // sampling pool size (2-3)
    public long archRandomSeed = 20261226L;       // reproducible matches / debugging
    public double archModelTemperature = 0.08;    // softmax temperature inside top-K sampling
    public double archOnnxWeight = 0.35;          // final = (1-w)*utility + w*onnx_prob
    public int archTeamLockTicks = 3600;          // macro hysteresis lock (60 s; 45-90 s band)
    public int archIndividualLockTicks = 1200;    // tactical hysteresis lock (20 s; 15-25 s band)
    public double archSwitchMargin = 0.20;        // 15-25% switch margin
    public int archStalemateTicks = 18000;        // idle ticks before stalemate pressure ramps up (5 min)
    public double archStalemateBias = 0.25;       // aggression push at full stalemate pressure

    // Lightweight in-match Outcome Memory (no ONNX retraining)
    public double archOutcomeLossFraction = 0.30; // >30% local credit value lost in window => hazardous
    public int archOutcomeWindowTicks = 180;      // ~3 s at 60 ticks/s
    public int archOutcomeHazardSeconds = 180;    // 2-3 minute decaying hazard timer
    public int archOutcomeSuperweaponSeconds = 180; // slow superweapon threat decay
    public float archOutcomeSectorPx = 500.0f;    // map sector size in pixels
    public double archOutcomeHazardPenalty = 0.50; // max score penalty inside a hazardous sector
    public double archOutcomeSuperweaponBias = 0.25; // push/flank bonus under superweapon threat

    // Enemy movement monitor (fog-legal, visible enemies only; never affects what the commander may know)
    public boolean enemyMovementLog = true;
    public int enemyMonitorTicks = 60;        // sample visible enemies every 1 s at 60 ticks/s
    public boolean enemyHudUpdates = true;     // append a short eye line to the in-game commander log
    public int enemyHudTicks = 180;            // at most one eye line every 3 s
    public double enemyMovingThreshold = 8.0; // px/s above which an enemy counts as moving

    // In-game visibility (war log messages + in-game menu history entry)
    public boolean inGameAnnounce = true;     // show one line per decision in the in-game war log
    public int inGameAnnounceTicks = 360;     // how long (ticks) each in-game line stays visible (360 = 6 s)
    public boolean inGameHistory = true;      // add "Commander log" to the in-game menu
    public boolean inGameTeamSelect = true;   // add "Commander: AI team = N (change)" to the in-game menu
    // Show the in-game Commander Log overlay to every local team, including an enemy commander.
    // Off by default to keep the privacy rule (spectator / commander team / ally only); on is useful
    // for single-player testing when the commander is controlling the AI opponent.
    public boolean hudShowAllTeams = false;

    public static CommanderConfig load(String launchDir) {
        CommanderConfig cfg = new CommanderConfig();
        Properties p = new Properties();
        File logDir = new File(launchDir, "commander-logs");
        File[] candidates = new File[]{
                new File(launchDir, "commander.properties"),
                new File(logDir, "commander.properties")
        };
        String explicit = System.getProperty("rwcommander.config");
        if (explicit != null && !explicit.isEmpty()) {
            candidates = new File[]{new File(explicit)};
        }
        for (File f : candidates) {
            if (f.isFile()) {
                try (FileInputStream in = new FileInputStream(f)) {
                    p.load(new java.io.InputStreamReader(in, StandardCharsets.UTF_8));
                    break;
                } catch (Throwable ignored) {
                }
            }
        }
        cfg.applyProperties(p);
        cfg.applySystemProperties();
        cfg.sourceProperties = new Properties();
        cfg.sourceProperties.putAll(p);
        cfg.baseArchPersonality = cfg.archPersonality;
        cfg.baseArchRandomness = cfg.archRandomness;
        cfg.baseArchRandomSeed = cfg.archRandomSeed;
        cfg.applyTeamSettings(cfg.targetTeam);
        if (cfg.logDir.isEmpty()) cfg.logDir = logDir.getAbsolutePath();
        if (cfg.tickIntervalTicks < 30) cfg.tickIntervalTicks = 30;
        if (cfg.eventMonitorTicks < 5) cfg.eventMonitorTicks = 5;
        if (cfg.dwellMinTicks < 0) cfg.dwellMinTicks = 0;
        if (cfg.maxSummaryWords < 40) cfg.maxSummaryWords = 40;
        if (cfg.maxSummaryWords > 380) cfg.maxSummaryWords = 380;
        if (cfg.inferenceTimeoutMs < 50) cfg.inferenceTimeoutMs = 50;
        if (cfg.maxConsecutiveInferErrors < 1) cfg.maxConsecutiveInferErrors = 1;
        if (cfg.classifierThreads < 1) cfg.classifierThreads = 1;
        if (cfg.reportCheckpointDecisions < 1) cfg.reportCheckpointDecisions = 1;
        if (cfg.maxRecentDecisions < 1) cfg.maxRecentDecisions = 1;
        if (cfg.inGameAnnounceTicks < 60) cfg.inGameAnnounceTicks = 60;
        if (cfg.enemyMonitorTicks < 10) cfg.enemyMonitorTicks = 10;
        if (cfg.enemyHudTicks < 10) cfg.enemyHudTicks = 10;
        if (cfg.enemyMovingThreshold < 0) cfg.enemyMovingThreshold = 0;
        if (cfg.archLayer2Ticks > 0) cfg.archTeamTicks = cfg.archLayer2Ticks;
        if (cfg.archLayer1Ticks > 0) cfg.archIndividualTicks = cfg.archLayer1Ticks;
        if (cfg.archTeamTicks < 60) cfg.archTeamTicks = 60;
        if (cfg.archIndividualTicks < 30) cfg.archIndividualTicks = 30;
        if (cfg.archEmergencyTicks < 10) cfg.archEmergencyTicks = 10;
        if (cfg.archEmergencyBaseHpFraction < 0.05) cfg.archEmergencyBaseHpFraction = 0.05;
        if (cfg.archEmergencyBaseHpFraction > 1.0) cfg.archEmergencyBaseHpFraction = 1.0;
        cfg.archRandomness = clamp(cfg.archRandomness, 0.0, 1.0);
        if (cfg.archRandomTopK < 2) cfg.archRandomTopK = 2;
        if (cfg.archRandomTopK > 3) cfg.archRandomTopK = 3;
        if (cfg.archModelTemperature < 0.01) cfg.archModelTemperature = 0.01;
        cfg.archOnnxWeight = clamp(cfg.archOnnxWeight, 0.0, 1.0);
        if (cfg.archTeamLockTicks < 0) cfg.archTeamLockTicks = 0;
        if (cfg.archIndividualLockTicks < 0) cfg.archIndividualLockTicks = 0;
        cfg.archSwitchMargin = clamp(cfg.archSwitchMargin, 0.0, 1.0);
        if (cfg.archStalemateTicks < 60) cfg.archStalemateTicks = 60;
        cfg.archStalemateBias = clamp(cfg.archStalemateBias, 0.0, 1.0);
        cfg.archOutcomeLossFraction = clamp(cfg.archOutcomeLossFraction, 0.01, 1.0);
        if (cfg.archOutcomeWindowTicks < 30) cfg.archOutcomeWindowTicks = 30;
        if (cfg.archOutcomeHazardSeconds < 1) cfg.archOutcomeHazardSeconds = 1;
        if (cfg.archOutcomeSuperweaponSeconds < 1) cfg.archOutcomeSuperweaponSeconds = 1;
        if (!(cfg.archOutcomeSectorPx >= 64.0f) || Float.isInfinite(cfg.archOutcomeSectorPx)) cfg.archOutcomeSectorPx = 500.0f;
        cfg.archOutcomeHazardPenalty = clamp(cfg.archOutcomeHazardPenalty, 0.0, 1.0);
        cfg.archOutcomeSuperweaponBias = clamp(cfg.archOutcomeSuperweaponBias, 0.0, 1.0);
        return cfg;
    }

    private static double clamp(double v, double lo, double hi) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return lo;
        return Math.max(lo, Math.min(hi, v));
    }

    private void applyProperties(Properties p) {
        targetTeam = getInt(p, "targetTeam", targetTeam);
        String ct = p.getProperty("commandedTeams");
        if (ct != null) commandedTeams = ct.trim();
        teamStrategyShare = getBool(p, "teamStrategyShare", teamStrategyShare);
        tickIntervalTicks = getInt(p, "tickIntervalTicks", tickIntervalTicks);
        eventMonitorTicks = getInt(p, "eventMonitorTicks", eventMonitorTicks);
        defenseRadiusPx = getDouble(p, "defenseRadiusPx", defenseRadiusPx);
        retreatHpFraction = getDouble(p, "retreatHpFraction", retreatHpFraction);
        attackPowerRatio = getDouble(p, "attackPowerRatio", attackPowerRatio);
        useClassifier = getBool(p, "useClassifier", useClassifier);
        abstainMinProb = (float) getDouble(p, "abstainMinProb", abstainMinProb);
        abstainMargin = (float) getDouble(p, "abstainMargin", abstainMargin);
        inferenceTimeoutMs = getInt(p, "inferenceTimeoutMs", inferenceTimeoutMs);
        maxConsecutiveInferErrors = getInt(p, "maxConsecutiveInferErrors", maxConsecutiveInferErrors);
        classifierThreads = getInt(p, "classifierThreads", classifierThreads);
        maxSummaryWords = getInt(p, "maxSummaryWords", maxSummaryWords);
        String md = p.getProperty("modelDir");
        if (md != null) modelDir = md.trim();
        dwellMinTicks = getInt(p, "dwellMinTicks", dwellMinTicks);
        maxConsecutiveRepeats = getInt(p, "maxConsecutiveRepeats", maxConsecutiveRepeats);
        expandCooldownTicks = getInt(p, "expandCooldownTicks", expandCooldownTicks);
        defendCooldownTicks = getInt(p, "defendCooldownTicks", defendCooldownTicks);
        attackCooldownTicks = getInt(p, "attackCooldownTicks", attackCooldownTicks);
        scoutCooldownTicks = getInt(p, "scoutCooldownTicks", scoutCooldownTicks);
        produceCooldownTicks = getInt(p, "produceCooldownTicks", produceCooldownTicks);
        retreatCooldownTicks = getInt(p, "retreatCooldownTicks", retreatCooldownTicks);
        String ld = p.getProperty("logDir");
        if (ld != null) logDir = ld.trim();
        reportCheckpointDecisions = getInt(p, "reportCheckpointDecisions", reportCheckpointDecisions);
        observeOnly = getBool(p, "observeOnly", observeOnly);
        verboseLog = getBool(p, "verboseLog", verboseLog);
        String fe = p.getProperty("forceInferenceError");
        if (fe != null) forceInferenceError = fe.trim();
        maxRecentDecisions = getInt(p, "maxRecentDecisions", maxRecentDecisions);
        layer1Enabled = getBool(p, "layer1Enabled", layer1Enabled);
        enemyMovementLog = getBool(p, "enemyMovementLog", enemyMovementLog);
        enemyMonitorTicks = getInt(p, "enemyMonitorTicks", enemyMonitorTicks);
        enemyHudUpdates = getBool(p, "enemyHudUpdates", enemyHudUpdates);
        enemyHudTicks = getInt(p, "enemyHudTicks", enemyHudTicks);
        enemyMovingThreshold = getDouble(p, "enemyMovingThreshold", enemyMovingThreshold);
        inGameAnnounce = getBool(p, "inGameAnnounce", inGameAnnounce);
        inGameAnnounceTicks = getInt(p, "inGameAnnounceTicks", inGameAnnounceTicks);
        inGameHistory = getBool(p, "inGameHistory", inGameHistory);
        inGameTeamSelect = getBool(p, "inGameTeamSelect", inGameTeamSelect);
        hudShowAllTeams = getBool(p, "hudShowAllTeams", hudShowAllTeams);
        archTeamTicks = getInt(p, "archTeamTicks", getInt(p, "archLayer2Ticks", archTeamTicks));
        archIndividualTicks = getInt(p, "archIndividualTicks", getInt(p, "archLayer1Ticks", archIndividualTicks));
        archEmergencyTicks = getInt(p, "archEmergencyTicks", archEmergencyTicks);
        archUseOnnx = getBool(p, "archUseOnnx", getBool(p, "use_onnx", archUseOnnx));
        archEmergencyBaseHpFraction = getDouble(p, "archEmergencyBaseHpFraction", archEmergencyBaseHpFraction);
        useLegacyTsv = getBool(p, "useLegacyTsv", useLegacyTsv);
        islandGarrisonCap = getInt(p, "islandGarrisonCap", islandGarrisonCap);
        idleControlTicks = getInt(p, "idleControlTicks", idleControlTicks);
        idleStallTicks = getInt(p, "idleStallTicks", idleStallTicks);
        idleControlCooldownTicks = getInt(p, "idleControlCooldownTicks", idleControlCooldownTicks);
        archPersonality = getString(p, "archPersonality", getString(p, "ai_personality", archPersonality));
        archRandomness = getDouble(p, "archRandomness", getDouble(p, "randomness", archRandomness));
        archRandomTopK = getInt(p, "archRandomTopK", archRandomTopK);
        archRandomSeed = getLong(p, "archRandomSeed", getLong(p, "rng_seed", archRandomSeed));
        archModelTemperature = getDouble(p, "archModelTemperature", archModelTemperature);
        archOnnxWeight = getDouble(p, "archOnnxWeight", archOnnxWeight);
        archTeamLockTicks = getInt(p, "archTeamLockTicks", archTeamLockTicks);
        archIndividualLockTicks = getInt(p, "archIndividualLockTicks", archIndividualLockTicks);
        archSwitchMargin = getDouble(p, "archSwitchMargin", archSwitchMargin);
        archStalemateTicks = getInt(p, "archStalemateTicks", archStalemateTicks);
        archStalemateBias = getDouble(p, "archStalemateBias", archStalemateBias);
        archOutcomeLossFraction = getDouble(p, "archOutcomeLossFraction", archOutcomeLossFraction);
        archOutcomeWindowTicks = getInt(p, "archOutcomeWindowTicks", archOutcomeWindowTicks);
        archOutcomeHazardSeconds = getInt(p, "archOutcomeHazardSeconds", archOutcomeHazardSeconds);
        archOutcomeSuperweaponSeconds = getInt(p, "archOutcomeSuperweaponSeconds", archOutcomeSuperweaponSeconds);
        archOutcomeSectorPx = (float) getDouble(p, "archOutcomeSectorPx", archOutcomeSectorPx);
        archOutcomeHazardPenalty = getDouble(p, "archOutcomeHazardPenalty", archOutcomeHazardPenalty);
        archOutcomeSuperweaponBias = getDouble(p, "archOutcomeSuperweaponBias", archOutcomeSuperweaponBias);
    }

    private void applySystemProperties() {
        targetTeam = intSys("rwcommander.targetTeam", targetTeam);
        String ct = System.getProperty("rwcommander.commandedTeams");
        if (ct != null) commandedTeams = ct.trim();
        teamStrategyShare = boolSys("rwcommander.teamStrategyShare", teamStrategyShare);
        tickIntervalTicks = intSys("rwcommander.tickIntervalTicks", tickIntervalTicks);
        if (System.getProperty("rwcommander.tickInterval") != null) {
            tickIntervalTicks = intSys("rwcommander.tickInterval", tickIntervalTicks);
        }
        defenseRadiusPx = doubleSys("rwcommander.defenseRadiusPx", defenseRadiusPx);
        useClassifier = boolSys("rwcommander.useClassifier", useClassifier);
        abstainMinProb = (float) doubleSys("rwcommander.abstainMinProb", abstainMinProb);
        abstainMargin = (float) doubleSys("rwcommander.abstainMargin", abstainMargin);
        inferenceTimeoutMs = intSys("rwcommander.inferenceTimeoutMs", inferenceTimeoutMs);
        observeOnly = boolSys("rwcommander.observeOnly", observeOnly);
        forceInferenceError = System.getProperty("rwcommander.forceInferenceError", forceInferenceError);
        testSwitchTeam = intSys("rwcommander.testSwitchTeam", testSwitchTeam);
        testSwitchTick = intSys("rwcommander.testSwitchTick", (int) testSwitchTick);
        testNewMatchTick = intSys("rwcommander.testNewMatchTick", testNewMatchTick);
        String ld = System.getProperty("rwcommander.logDir");
        if (ld != null && !ld.isEmpty()) logDir = ld;
        String md = System.getProperty("rwcommander.modelDir");
        if (md != null) modelDir = md;
        int maxErrs = intSys("rwcommander.maxConsecutiveInferErrors", maxConsecutiveInferErrors);
        maxConsecutiveInferErrors = maxErrs;
        inGameAnnounce = boolSys("rwcommander.inGameAnnounce", inGameAnnounce);
        inGameAnnounceTicks = intSys("rwcommander.inGameAnnounceTicks", inGameAnnounceTicks);
        inGameHistory = boolSys("rwcommander.inGameHistory", inGameHistory);
        inGameTeamSelect = boolSys("rwcommander.inGameTeamSelect", inGameTeamSelect);
        hudShowAllTeams = boolSys("rwcommander.hudShowAllTeams", hudShowAllTeams);
        layer1Enabled = boolSys("rwcommander.layer1Enabled", layer1Enabled);
        enemyMovementLog = boolSys("rwcommander.enemyMovementLog", enemyMovementLog);
        enemyMonitorTicks = intSys("rwcommander.enemyMonitorTicks", enemyMonitorTicks);
        enemyHudUpdates = boolSys("rwcommander.enemyHudUpdates", enemyHudUpdates);
        enemyHudTicks = intSys("rwcommander.enemyHudTicks", enemyHudTicks);
        enemyMovingThreshold = doubleSys("rwcommander.enemyMovingThreshold", enemyMovingThreshold);
        archTeamTicks = intSys("rwcommander.archTeamTicks",
                intSys("rwcommander.archLayer2Ticks", archTeamTicks));
        archIndividualTicks = intSys("rwcommander.archIndividualTicks",
                intSys("rwcommander.archLayer1Ticks", archIndividualTicks));
        archEmergencyTicks = intSys("rwcommander.archEmergencyTicks", archEmergencyTicks);
        archUseOnnx = boolSys("rwcommander.archUseOnnx",
                boolSys("rwcommander.use_onnx", archUseOnnx));
        archEmergencyBaseHpFraction = doubleSys("rwcommander.archEmergencyBaseHpFraction", archEmergencyBaseHpFraction);
        useLegacyTsv = boolSys("rwcommander.useLegacyTsv", useLegacyTsv);
        islandGarrisonCap = intSys("rwcommander.islandGarrisonCap", islandGarrisonCap);
        idleControlTicks = intSys("rwcommander.idleControlTicks", idleControlTicks);
        idleStallTicks = intSys("rwcommander.idleStallTicks", idleStallTicks);
        idleControlCooldownTicks = intSys("rwcommander.idleControlCooldownTicks", idleControlCooldownTicks);
        archPersonality = System.getProperty("rwcommander.ai_personality",
                System.getProperty("rwcommander.archPersonality", archPersonality));
        archRandomness = doubleSys("rwcommander.archRandomness",
                doubleSys("rwcommander.randomness", archRandomness));
        archRandomTopK = intSys("rwcommander.archRandomTopK", archRandomTopK);
        archRandomSeed = longSys("rwcommander.archRandomSeed",
                longSys("rwcommander.rng_seed", archRandomSeed));
        archModelTemperature = doubleSys("rwcommander.archModelTemperature", archModelTemperature);
        archOnnxWeight = doubleSys("rwcommander.archOnnxWeight", archOnnxWeight);
        archTeamLockTicks = intSys("rwcommander.archTeamLockTicks", archTeamLockTicks);
        archIndividualLockTicks = intSys("rwcommander.archIndividualLockTicks", archIndividualLockTicks);
        archSwitchMargin = doubleSys("rwcommander.archSwitchMargin", archSwitchMargin);
        archStalemateTicks = intSys("rwcommander.archStalemateTicks", archStalemateTicks);
        archStalemateBias = doubleSys("rwcommander.archStalemateBias", archStalemateBias);
        archOutcomeLossFraction = doubleSys("rwcommander.archOutcomeLossFraction", archOutcomeLossFraction);
        archOutcomeWindowTicks = intSys("rwcommander.archOutcomeWindowTicks", archOutcomeWindowTicks);
        archOutcomeHazardSeconds = intSys("rwcommander.archOutcomeHazardSeconds", archOutcomeHazardSeconds);
        archOutcomeSuperweaponSeconds = intSys("rwcommander.archOutcomeSuperweaponSeconds", archOutcomeSuperweaponSeconds);
        archOutcomeSectorPx = (float) doubleSys("rwcommander.archOutcomeSectorPx", archOutcomeSectorPx);
        archOutcomeHazardPenalty = doubleSys("rwcommander.archOutcomeHazardPenalty", archOutcomeHazardPenalty);
        archOutcomeSuperweaponBias = doubleSys("rwcommander.archOutcomeSuperweaponBias", archOutcomeSuperweaponBias);
    }

    public static String describeDefaults() {
        CommanderConfig d = new CommanderConfig();
        return "# RW Commander Decision Classifier configuration\n"
                + "# Place at <rwx launch dir>/commander.properties or <commander-logs>/commander.properties\n"
                + "# System properties named rwcommander.<key> override these values.\n"
                + "targetTeam=" + d.targetTeam + "\n"
                + "# commandedTeams: comma-separated AI teams driven by one mod instance (e.g. 1,2 for a 2v2 ally pair)\n"
                + "commandedTeams=" + d.commandedTeams + "\n"
                + "teamStrategyShare=" + d.teamStrategyShare + "\n"
                + "tickIntervalTicks=" + d.tickIntervalTicks + "\n"
                + "eventMonitorTicks=" + d.eventMonitorTicks + "\n"
                + "defenseRadiusPx=" + d.defenseRadiusPx + "\n"
                + "retreatHpFraction=" + d.retreatHpFraction + "\n"
                + "attackPowerRatio=" + d.attackPowerRatio + "\n"
                + "useClassifier=" + d.useClassifier + "\n"
                + "abstainMinProb=" + d.abstainMinProb + "\n"
                + "abstainMargin=" + d.abstainMargin + "\n"
                + "inferenceTimeoutMs=" + d.inferenceTimeoutMs + "\n"
                + "maxConsecutiveInferErrors=" + d.maxConsecutiveInferErrors + "\n"
                + "classifierThreads=" + d.classifierThreads + "\n"
                + "maxSummaryWords=" + d.maxSummaryWords + "\n"
                + "modelDir=" + d.modelDir + "\n"
                + "dwellMinTicks=" + d.dwellMinTicks + "\n"
                + "maxConsecutiveRepeats=" + d.maxConsecutiveRepeats + "\n"
                + "expandCooldownTicks=" + d.expandCooldownTicks + "\n"
                + "defendCooldownTicks=" + d.defendCooldownTicks + "\n"
                + "attackCooldownTicks=" + d.attackCooldownTicks + "\n"
                + "scoutCooldownTicks=" + d.scoutCooldownTicks + "\n"
                + "produceCooldownTicks=" + d.produceCooldownTicks + "\n"
                + "retreatCooldownTicks=" + d.retreatCooldownTicks + "\n"
                + "logDir=" + d.logDir + "\n"
                + "reportCheckpointDecisions=" + d.reportCheckpointDecisions + "\n"
                + "observeOnly=" + d.observeOnly + "\n"
                + "verboseLog=" + d.verboseLog + "\n"
                + "forceInferenceError=" + d.forceInferenceError + "\n"
                + "maxRecentDecisions=" + d.maxRecentDecisions + "\n"
                + "layer1Enabled=" + d.layer1Enabled + "\n"
                + "enemyMovementLog=" + d.enemyMovementLog + "\n"
                + "enemyMonitorTicks=" + d.enemyMonitorTicks + "\n"
                + "enemyHudUpdates=" + d.enemyHudUpdates + "\n"
                + "enemyHudTicks=" + d.enemyHudTicks + "\n"
                + "enemyMovingThreshold=" + d.enemyMovingThreshold + "\n"
                + "inGameAnnounce=" + d.inGameAnnounce + "\n"
                + "inGameAnnounceTicks=" + d.inGameAnnounceTicks + "\n"
                + "inGameHistory=" + d.inGameHistory + "\n"
                + "inGameTeamSelect=" + d.inGameTeamSelect + "\n"
                + "# hudShowAllTeams=true shows the in-game Commander Log overlay to every local team (single-player testing)\n"
                + "hudShowAllTeams=" + d.hudShowAllTeams + "\n"
                + "archTeamTicks=" + d.archTeamTicks + "\n"
                + "archIndividualTicks=" + d.archIndividualTicks + "\n"
                + "archEmergencyTicks=" + d.archEmergencyTicks + "\n"
                + "archUseOnnx=" + d.archUseOnnx + "\n"
                + "archEmergencyBaseHpFraction=" + d.archEmergencyBaseHpFraction + "\n"
                + "archPersonality=" + d.archPersonality + "\n"
                + "archRandomness=" + d.archRandomness + "\n"
                + "archRandomTopK=" + d.archRandomTopK + "\n"
                + "archRandomSeed=" + d.archRandomSeed + "\n"
                + "archModelTemperature=" + d.archModelTemperature + "\n"
                + "archOnnxWeight=" + d.archOnnxWeight + "\n"
                + "archTeamLockTicks=" + d.archTeamLockTicks + "\n"
                + "archIndividualLockTicks=" + d.archIndividualLockTicks + "\n"
                + "archSwitchMargin=" + d.archSwitchMargin + "\n"
                + "archStalemateTicks=" + d.archStalemateTicks + "\n"
                + "archStalemateBias=" + d.archStalemateBias + "\n"
                + "archOutcomeLossFraction=" + d.archOutcomeLossFraction + "\n"
                + "archOutcomeWindowTicks=" + d.archOutcomeWindowTicks + "\n"
                + "archOutcomeHazardSeconds=" + d.archOutcomeHazardSeconds + "\n"
                + "archOutcomeSuperweaponSeconds=" + d.archOutcomeSuperweaponSeconds + "\n"
                + "archOutcomeSectorPx=" + d.archOutcomeSectorPx + "\n"
                + "archOutcomeHazardPenalty=" + d.archOutcomeHazardPenalty + "\n"
                + "archOutcomeSuperweaponBias=" + d.archOutcomeSuperweaponBias + "\n"
                + "useLegacyTsv=" + d.useLegacyTsv + "\n"
                + "islandGarrisonCap=" + d.islandGarrisonCap + "\n"
                + "idleControlTicks=" + d.idleControlTicks + "\n"
                + "idleStallTicks=" + d.idleStallTicks + "\n"
                + "idleControlCooldownTicks=" + d.idleControlCooldownTicks + "\n";
    }

    /**
     * Applies per-AI-player match-start overrides for the commanded team.
     * File keys: {@code team<N>.ai_personality}, {@code team<N>.randomness}, {@code team<N>.rng_seed}
     * (aliases {@code archPersonality}/{@code archRandomness}/{@code archRandomSeed} are also accepted).
     * System properties use the same names with the {@code rwcommander.} prefix.
     * Missing team keys fall back to the global values.
     */
    /** Switches this config instance to a specific commanded team, applying team<N>.* overrides. */
    public void selectTeam(int team) {
        targetTeam = team;
        applyTeamSettings(team);
    }

    /**
     * Parses commandedTeams into a deduplicated, ordered list of non-negative team ids.
     * Always includes targetTeam first so the primary team/UI/log is deterministic.
     */
    public List<Integer> commandedTeamList() {
        List<Integer> out = new ArrayList<>();
        if (targetTeam >= 0) out.add(targetTeam);
        if (commandedTeams != null && !commandedTeams.trim().isEmpty()) {
            for (String part : commandedTeams.split("[,;\\s]+")) {
                if (part == null || part.trim().isEmpty()) continue;
                try {
                    int t = Integer.parseInt(part.trim());
                    if (t >= 0 && !out.contains(t)) out.add(t);
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return out;
    }

    public void applyTeamSettings(int team) {
        archPersonality = baseArchPersonality;
        archRandomness = baseArchRandomness;
        archRandomSeed = baseArchRandomSeed;
        Properties p = sourceProperties == null ? new Properties() : sourceProperties;
        String prefix = "team" + team + ".";
        archPersonality = getString(p, prefix + "ai_personality",
                getString(p, prefix + "archPersonality", archPersonality));
        archRandomness = getDouble(p, prefix + "randomness",
                getDouble(p, prefix + "archRandomness", archRandomness));
        archRandomSeed = getLong(p, prefix + "rng_seed",
                getLong(p, prefix + "archRandomSeed", archRandomSeed));

        String sys = "rwcommander.team" + team + ".";
        archPersonality = System.getProperty(sys + "ai_personality",
                System.getProperty(sys + "archPersonality", archPersonality));
        archRandomness = doubleSys(sys + "randomness",
                doubleSys(sys + "archRandomness", archRandomness));
        archRandomSeed = longSys(sys + "rng_seed",
                longSys(sys + "archRandomSeed", archRandomSeed));

        if (archPersonality == null || archPersonality.trim().isEmpty()) archPersonality = "Balanced";
        archRandomness = clamp(archRandomness, 0.0, 1.0);
    }

    private static String getString(Properties p, String k, String def) {
        String v = p.getProperty(k);
        return v == null || v.trim().isEmpty() ? def : v.trim();
    }

    private static long getLong(Properties p, String k, long def) {
        String v = p.getProperty(k);
        if (v == null) return def;
        try { return Long.parseLong(v.trim()); } catch (Throwable t) { return def; }
    }

    private static int getInt(Properties p, String k, int def) {
        String v = p.getProperty(k);
        if (v == null) return def;
        try { return Integer.parseInt(v.trim()); } catch (Throwable t) { return def; }
    }

    private static double getDouble(Properties p, String k, double def) {
        String v = p.getProperty(k);
        if (v == null) return def;
        try { return Double.parseDouble(v.trim()); } catch (Throwable t) { return def; }
    }

    private static boolean getBool(Properties p, String k, boolean def) {
        String v = p.getProperty(k);
        if (v == null) return def;
        String s = v.trim().toLowerCase(java.util.Locale.ROOT);
        if (s.equals("true") || s.equals("1") || s.equals("yes") || s.equals("on")) return true;
        if (s.equals("false") || s.equals("0") || s.equals("no") || s.equals("off")) return false;
        return def;
    }

    private static int intSys(String key, int def) {
        String v = System.getProperty(key);
        if (v == null) return def;
        try { return Integer.parseInt(v.trim()); } catch (Throwable t) { return def; }
    }

    private static long longSys(String key, long def) {
        String v = System.getProperty(key);
        if (v == null) return def;
        try { return Long.parseLong(v.trim()); } catch (Throwable t) { return def; }
    }

    private static double doubleSys(String key, double def) {
        String v = System.getProperty(key);
        if (v == null) return def;
        try { return Double.parseDouble(v.trim()); } catch (Throwable t) { return def; }
    }

    private static boolean boolSys(String key, boolean def) {
        String v = System.getProperty(key);
        if (v == null) return def;
        String s = v.trim().toLowerCase(java.util.Locale.ROOT);
        if (s.equals("true") || s.equals("1") || s.equals("yes") || s.equals("on")) return true;
        if (s.equals("false") || s.equals("0") || s.equals("no") || s.equals("off")) return false;
        return def;
    }

    public static void writeDefaultIfAbsent(File file) {
        try {
            if (file.exists()) return;
            File parent = file.getParentFile();
            if (parent != null) parent.mkdirs();
            try (Writer w = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
                w.write(describeDefaults());
            }
        } catch (IOException ignored) {
        }
    }
}
