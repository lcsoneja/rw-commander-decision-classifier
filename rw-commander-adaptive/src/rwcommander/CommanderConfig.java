/*
 * Decompiled with CFR 0.152.
 */
package rwcommander;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

public final class CommanderConfig {
    private Properties sourceProperties = new Properties();
    private String baseArchPersonality = "Balanced";
    private double baseArchRandomness = 0.5;
    private long baseArchRandomSeed = 20261226L;
    public int targetTeam = 1;
    public String commandedTeams = "";
    public boolean teamStrategyShare = true;
    public int tickIntervalTicks = 480;
    public int eventMonitorTicks = 30;
    public double defenseRadiusPx = 420.0;
    public double retreatHpFraction = 0.35;
    public double attackPowerRatio = 0.75;
    public int maxSummaryWords = 240;
    public int dwellMinTicks = 480;
    public int maxConsecutiveRepeats = 3;
    public int expandCooldownTicks = 900;
    public int defendCooldownTicks = 240;
    public int attackCooldownTicks = 600;
    public int scoutCooldownTicks = 900;
    public int produceCooldownTicks = 480;
    public int retreatCooldownTicks = 300;
    public String logDir = "";
    public int reportCheckpointDecisions = 5;
    public boolean observeOnly = false;
    public boolean verboseLog = true;
    public int testSwitchTeam = -1;
    public long testSwitchTick = 600L;
    public int testNewMatchTick = -1;
    public int maxRecentDecisions = 20;
    public boolean layer1Enabled = true;
    public int archTeamTicks = 480;
    public int archIndividualTicks = 120;
    public int archEmergencyTicks = 30;
    public int archLayer2Ticks = -1;
    public int archLayer1Ticks = -1;
    public boolean archUseOnnx = true;
    public double archEmergencyBaseHpFraction = 0.75;
    public boolean useLegacyTsv = false;
    public int islandGarrisonCap = 4;
    public int idleControlTicks = 30;
    public int idleStallTicks = 180;
    public int idleControlCooldownTicks = 600;
    public String archPersonality = "Balanced";
    public double archRandomness = 0.5;
    public int archRandomTopK = 3;
    public long archRandomSeed = 20261226L;
    public double archModelTemperature = 0.08;
    public double archOnnxWeight = 0.35;
    public int archTeamLockTicks = 3600;
    public int archIndividualLockTicks = 1200;
    public double archSwitchMargin = 0.2;
    public int archStalemateTicks = 18000;
    public double archStalemateBias = 0.25;
    public double archOutcomeLossFraction = 0.3;
    public int archOutcomeWindowTicks = 180;
    public int archOutcomeHazardSeconds = 180;
    public int archOutcomeSuperweaponSeconds = 180;
    public float archOutcomeSectorPx = 500.0f;
    public double archOutcomeHazardPenalty = 0.5;
    public double archOutcomeSuperweaponBias = 0.25;
    public boolean adaptiveEnabled = true;
    public String adaptiveAlgorithm = "thompson";
    public double adaptiveScale = 0.15;
    public double adaptivePriorSd = 0.5;
    public double adaptiveObsSd = 0.5;
    public double adaptiveDiscount = 0.98;
    public int adaptiveMaxConsecutiveFaults = 2;
    public boolean adaptiveResetPerMatch = true;
    public boolean enemyMovementLog = true;
    public int enemyMonitorTicks = 60;
    public boolean enemyHudUpdates = true;
    public int enemyHudTicks = 180;
    public double enemyMovingThreshold = 8.0;
    public boolean inGameAnnounce = true;
    public int inGameAnnounceTicks = 360;
    public boolean inGameHistory = true;
    public boolean inGameTeamSelect = true;
    public boolean hudShowAllTeams = false;

    public static CommanderConfig load(String string) {
        CommanderConfig commanderConfig = new CommanderConfig();
        Properties properties = new Properties();
        File file = new File(string, "commander-logs");
        File[] fileArray = new File[]{new File(string, "commander.properties"), new File(file, "commander.properties")};
        String string2 = System.getProperty("rwcommander.config");
        if (string2 != null && !string2.isEmpty()) {
            fileArray = new File[]{new File(string2)};
        }
        for (File file2 : fileArray) {
            if (!file2.isFile()) continue;
            try (FileInputStream fileInputStream = new FileInputStream(file2);){
                properties.load(new InputStreamReader((InputStream)fileInputStream, StandardCharsets.UTF_8));
                break;
            }
            catch (Throwable throwable) {
                // empty catch block
            }
        }
        commanderConfig.applyProperties(properties);
        commanderConfig.applySystemProperties();
        commanderConfig.sourceProperties = new Properties();
        commanderConfig.sourceProperties.putAll((Map<?, ?>)properties);
        commanderConfig.baseArchPersonality = commanderConfig.archPersonality;
        commanderConfig.baseArchRandomness = commanderConfig.archRandomness;
        commanderConfig.baseArchRandomSeed = commanderConfig.archRandomSeed;
        commanderConfig.applyTeamSettings(commanderConfig.targetTeam);
        if (commanderConfig.logDir.isEmpty()) {
            commanderConfig.logDir = file.getAbsolutePath();
        }
        if (commanderConfig.tickIntervalTicks < 30) {
            commanderConfig.tickIntervalTicks = 30;
        }
        if (commanderConfig.eventMonitorTicks < 5) {
            commanderConfig.eventMonitorTicks = 5;
        }
        if (commanderConfig.dwellMinTicks < 0) {
            commanderConfig.dwellMinTicks = 0;
        }
        if (commanderConfig.maxSummaryWords < 40) {
            commanderConfig.maxSummaryWords = 40;
        }
        if (commanderConfig.maxSummaryWords > 380) {
            commanderConfig.maxSummaryWords = 380;
        }
        if (commanderConfig.reportCheckpointDecisions < 1) {
            commanderConfig.reportCheckpointDecisions = 1;
        }
        if (commanderConfig.maxRecentDecisions < 1) {
            commanderConfig.maxRecentDecisions = 1;
        }
        if (commanderConfig.inGameAnnounceTicks < 60) {
            commanderConfig.inGameAnnounceTicks = 60;
        }
        if (commanderConfig.enemyMonitorTicks < 10) {
            commanderConfig.enemyMonitorTicks = 10;
        }
        if (commanderConfig.enemyHudTicks < 10) {
            commanderConfig.enemyHudTicks = 10;
        }
        if (commanderConfig.enemyMovingThreshold < 0.0) {
            commanderConfig.enemyMovingThreshold = 0.0;
        }
        if (commanderConfig.archLayer2Ticks > 0) {
            commanderConfig.archTeamTicks = commanderConfig.archLayer2Ticks;
        }
        if (commanderConfig.archLayer1Ticks > 0) {
            commanderConfig.archIndividualTicks = commanderConfig.archLayer1Ticks;
        }
        if (commanderConfig.archTeamTicks < 60) {
            commanderConfig.archTeamTicks = 60;
        }
        if (commanderConfig.archIndividualTicks < 30) {
            commanderConfig.archIndividualTicks = 30;
        }
        if (commanderConfig.archEmergencyTicks < 10) {
            commanderConfig.archEmergencyTicks = 10;
        }
        if (commanderConfig.archEmergencyBaseHpFraction < 0.05) {
            commanderConfig.archEmergencyBaseHpFraction = 0.05;
        }
        if (commanderConfig.archEmergencyBaseHpFraction > 1.0) {
            commanderConfig.archEmergencyBaseHpFraction = 1.0;
        }
        commanderConfig.archRandomness = CommanderConfig.clamp(commanderConfig.archRandomness, 0.0, 1.0);
        if (commanderConfig.archRandomTopK < 2) {
            commanderConfig.archRandomTopK = 2;
        }
        if (commanderConfig.archRandomTopK > 3) {
            commanderConfig.archRandomTopK = 3;
        }
        if (commanderConfig.archModelTemperature < 0.01) {
            commanderConfig.archModelTemperature = 0.01;
        }
        commanderConfig.archOnnxWeight = CommanderConfig.clamp(commanderConfig.archOnnxWeight, 0.0, 1.0);
        if (commanderConfig.archTeamLockTicks < 0) {
            commanderConfig.archTeamLockTicks = 0;
        }
        if (commanderConfig.archIndividualLockTicks < 0) {
            commanderConfig.archIndividualLockTicks = 0;
        }
        commanderConfig.archSwitchMargin = CommanderConfig.clamp(commanderConfig.archSwitchMargin, 0.0, 1.0);
        if (commanderConfig.archStalemateTicks < 60) {
            commanderConfig.archStalemateTicks = 60;
        }
        commanderConfig.archStalemateBias = CommanderConfig.clamp(commanderConfig.archStalemateBias, 0.0, 1.0);
        commanderConfig.archOutcomeLossFraction = CommanderConfig.clamp(commanderConfig.archOutcomeLossFraction, 0.01, 1.0);
        if (commanderConfig.archOutcomeWindowTicks < 30) {
            commanderConfig.archOutcomeWindowTicks = 30;
        }
        if (commanderConfig.archOutcomeHazardSeconds < 1) {
            commanderConfig.archOutcomeHazardSeconds = 1;
        }
        if (commanderConfig.archOutcomeSuperweaponSeconds < 1) {
            commanderConfig.archOutcomeSuperweaponSeconds = 1;
        }
        if (!(commanderConfig.archOutcomeSectorPx >= 64.0f) || Float.isInfinite(commanderConfig.archOutcomeSectorPx)) {
            commanderConfig.archOutcomeSectorPx = 500.0f;
        }
        commanderConfig.archOutcomeHazardPenalty = CommanderConfig.clamp(commanderConfig.archOutcomeHazardPenalty, 0.0, 1.0);
        commanderConfig.archOutcomeSuperweaponBias = CommanderConfig.clamp(commanderConfig.archOutcomeSuperweaponBias, 0.0, 1.0);
        return commanderConfig;
    }

    private static double clamp(double d, double d2, double d3) {
        if (Double.isNaN(d) || Double.isInfinite(d)) {
            return d2;
        }
        return Math.max(d2, Math.min(d3, d));
    }

    private void applyProperties(Properties properties) {
        this.targetTeam = CommanderConfig.getInt(properties, "targetTeam", this.targetTeam);
        String string = properties.getProperty("commandedTeams");
        if (string != null) {
            this.commandedTeams = string.trim();
        }
        this.teamStrategyShare = CommanderConfig.getBool(properties, "teamStrategyShare", this.teamStrategyShare);
        this.tickIntervalTicks = CommanderConfig.getInt(properties, "tickIntervalTicks", this.tickIntervalTicks);
        this.eventMonitorTicks = CommanderConfig.getInt(properties, "eventMonitorTicks", this.eventMonitorTicks);
        this.defenseRadiusPx = CommanderConfig.getDouble(properties, "defenseRadiusPx", this.defenseRadiusPx);
        this.retreatHpFraction = CommanderConfig.getDouble(properties, "retreatHpFraction", this.retreatHpFraction);
        this.attackPowerRatio = CommanderConfig.getDouble(properties, "attackPowerRatio", this.attackPowerRatio);
        this.maxSummaryWords = CommanderConfig.getInt(properties, "maxSummaryWords", this.maxSummaryWords);
        this.dwellMinTicks = CommanderConfig.getInt(properties, "dwellMinTicks", this.dwellMinTicks);
        this.maxConsecutiveRepeats = CommanderConfig.getInt(properties, "maxConsecutiveRepeats", this.maxConsecutiveRepeats);
        this.expandCooldownTicks = CommanderConfig.getInt(properties, "expandCooldownTicks", this.expandCooldownTicks);
        this.defendCooldownTicks = CommanderConfig.getInt(properties, "defendCooldownTicks", this.defendCooldownTicks);
        this.attackCooldownTicks = CommanderConfig.getInt(properties, "attackCooldownTicks", this.attackCooldownTicks);
        this.scoutCooldownTicks = CommanderConfig.getInt(properties, "scoutCooldownTicks", this.scoutCooldownTicks);
        this.produceCooldownTicks = CommanderConfig.getInt(properties, "produceCooldownTicks", this.produceCooldownTicks);
        this.retreatCooldownTicks = CommanderConfig.getInt(properties, "retreatCooldownTicks", this.retreatCooldownTicks);
        String string2 = properties.getProperty("logDir");
        if (string2 != null) {
            this.logDir = string2.trim();
        }
        this.reportCheckpointDecisions = CommanderConfig.getInt(properties, "reportCheckpointDecisions", this.reportCheckpointDecisions);
        this.observeOnly = CommanderConfig.getBool(properties, "observeOnly", this.observeOnly);
        this.verboseLog = CommanderConfig.getBool(properties, "verboseLog", this.verboseLog);
        this.maxRecentDecisions = CommanderConfig.getInt(properties, "maxRecentDecisions", this.maxRecentDecisions);
        this.layer1Enabled = CommanderConfig.getBool(properties, "layer1Enabled", this.layer1Enabled);
        this.enemyMovementLog = CommanderConfig.getBool(properties, "enemyMovementLog", this.enemyMovementLog);
        this.enemyMonitorTicks = CommanderConfig.getInt(properties, "enemyMonitorTicks", this.enemyMonitorTicks);
        this.enemyHudUpdates = CommanderConfig.getBool(properties, "enemyHudUpdates", this.enemyHudUpdates);
        this.enemyHudTicks = CommanderConfig.getInt(properties, "enemyHudTicks", this.enemyHudTicks);
        this.enemyMovingThreshold = CommanderConfig.getDouble(properties, "enemyMovingThreshold", this.enemyMovingThreshold);
        this.inGameAnnounce = CommanderConfig.getBool(properties, "inGameAnnounce", this.inGameAnnounce);
        this.inGameAnnounceTicks = CommanderConfig.getInt(properties, "inGameAnnounceTicks", this.inGameAnnounceTicks);
        this.inGameHistory = CommanderConfig.getBool(properties, "inGameHistory", this.inGameHistory);
        this.inGameTeamSelect = CommanderConfig.getBool(properties, "inGameTeamSelect", this.inGameTeamSelect);
        this.hudShowAllTeams = CommanderConfig.getBool(properties, "hudShowAllTeams", this.hudShowAllTeams);
        this.archTeamTicks = CommanderConfig.getInt(properties, "archTeamTicks", CommanderConfig.getInt(properties, "archLayer2Ticks", this.archTeamTicks));
        this.archIndividualTicks = CommanderConfig.getInt(properties, "archIndividualTicks", CommanderConfig.getInt(properties, "archLayer1Ticks", this.archIndividualTicks));
        this.archEmergencyTicks = CommanderConfig.getInt(properties, "archEmergencyTicks", this.archEmergencyTicks);
        this.archUseOnnx = CommanderConfig.getBool(properties, "archUseOnnx", CommanderConfig.getBool(properties, "use_onnx", this.archUseOnnx));
        this.archEmergencyBaseHpFraction = CommanderConfig.getDouble(properties, "archEmergencyBaseHpFraction", this.archEmergencyBaseHpFraction);
        this.useLegacyTsv = CommanderConfig.getBool(properties, "useLegacyTsv", this.useLegacyTsv);
        this.islandGarrisonCap = CommanderConfig.getInt(properties, "islandGarrisonCap", this.islandGarrisonCap);
        this.idleControlTicks = CommanderConfig.getInt(properties, "idleControlTicks", this.idleControlTicks);
        this.idleStallTicks = CommanderConfig.getInt(properties, "idleStallTicks", this.idleStallTicks);
        this.idleControlCooldownTicks = CommanderConfig.getInt(properties, "idleControlCooldownTicks", this.idleControlCooldownTicks);
        this.archPersonality = CommanderConfig.getString(properties, "archPersonality", CommanderConfig.getString(properties, "ai_personality", this.archPersonality));
        this.archRandomness = CommanderConfig.getDouble(properties, "archRandomness", CommanderConfig.getDouble(properties, "randomness", this.archRandomness));
        this.archRandomTopK = CommanderConfig.getInt(properties, "archRandomTopK", this.archRandomTopK);
        this.archRandomSeed = CommanderConfig.getLong(properties, "archRandomSeed", CommanderConfig.getLong(properties, "rng_seed", this.archRandomSeed));
        this.archModelTemperature = CommanderConfig.getDouble(properties, "archModelTemperature", this.archModelTemperature);
        this.archOnnxWeight = CommanderConfig.getDouble(properties, "archOnnxWeight", this.archOnnxWeight);
        this.archTeamLockTicks = CommanderConfig.getInt(properties, "archTeamLockTicks", this.archTeamLockTicks);
        this.archIndividualLockTicks = CommanderConfig.getInt(properties, "archIndividualLockTicks", this.archIndividualLockTicks);
        this.archSwitchMargin = CommanderConfig.getDouble(properties, "archSwitchMargin", this.archSwitchMargin);
        this.archStalemateTicks = CommanderConfig.getInt(properties, "archStalemateTicks", this.archStalemateTicks);
        this.archStalemateBias = CommanderConfig.getDouble(properties, "archStalemateBias", this.archStalemateBias);
        this.archOutcomeLossFraction = CommanderConfig.getDouble(properties, "archOutcomeLossFraction", this.archOutcomeLossFraction);
        this.archOutcomeWindowTicks = CommanderConfig.getInt(properties, "archOutcomeWindowTicks", this.archOutcomeWindowTicks);
        this.archOutcomeHazardSeconds = CommanderConfig.getInt(properties, "archOutcomeHazardSeconds", this.archOutcomeHazardSeconds);
        this.archOutcomeSuperweaponSeconds = CommanderConfig.getInt(properties, "archOutcomeSuperweaponSeconds", this.archOutcomeSuperweaponSeconds);
        this.archOutcomeSectorPx = (float)CommanderConfig.getDouble(properties, "archOutcomeSectorPx", this.archOutcomeSectorPx);
        this.archOutcomeHazardPenalty = CommanderConfig.getDouble(properties, "archOutcomeHazardPenalty", this.archOutcomeHazardPenalty);
        this.archOutcomeSuperweaponBias = CommanderConfig.getDouble(properties, "archOutcomeSuperweaponBias", this.archOutcomeSuperweaponBias);
        this.adaptiveEnabled = CommanderConfig.getBool(properties, "adaptiveEnabled", this.adaptiveEnabled);
        this.adaptiveAlgorithm = CommanderConfig.getString(properties, "adaptiveAlgorithm", this.adaptiveAlgorithm);
        this.adaptiveScale = CommanderConfig.getDouble(properties, "adaptiveScale", this.adaptiveScale);
        this.adaptivePriorSd = CommanderConfig.getDouble(properties, "adaptivePriorSd", this.adaptivePriorSd);
        this.adaptiveObsSd = CommanderConfig.getDouble(properties, "adaptiveObsSd", this.adaptiveObsSd);
        this.adaptiveDiscount = CommanderConfig.getDouble(properties, "adaptiveDiscount", this.adaptiveDiscount);
        this.adaptiveMaxConsecutiveFaults = CommanderConfig.getInt(properties, "adaptiveMaxConsecutiveFaults", this.adaptiveMaxConsecutiveFaults);
        this.adaptiveResetPerMatch = CommanderConfig.getBool(properties, "adaptiveResetPerMatch", this.adaptiveResetPerMatch);
    }

    private void applySystemProperties() {
        this.targetTeam = CommanderConfig.intSys("rwcommander.targetTeam", this.targetTeam);
        String string = System.getProperty("rwcommander.commandedTeams");
        if (string != null) {
            this.commandedTeams = string.trim();
        }
        this.teamStrategyShare = CommanderConfig.boolSys("rwcommander.teamStrategyShare", this.teamStrategyShare);
        this.tickIntervalTicks = CommanderConfig.intSys("rwcommander.tickIntervalTicks", this.tickIntervalTicks);
        if (System.getProperty("rwcommander.tickInterval") != null) {
            this.tickIntervalTicks = CommanderConfig.intSys("rwcommander.tickInterval", this.tickIntervalTicks);
        }
        this.defenseRadiusPx = CommanderConfig.doubleSys("rwcommander.defenseRadiusPx", this.defenseRadiusPx);
        this.observeOnly = CommanderConfig.boolSys("rwcommander.observeOnly", this.observeOnly);
        this.testSwitchTeam = CommanderConfig.intSys("rwcommander.testSwitchTeam", this.testSwitchTeam);
        this.testSwitchTick = CommanderConfig.intSys("rwcommander.testSwitchTick", (int)this.testSwitchTick);
        this.testNewMatchTick = CommanderConfig.intSys("rwcommander.testNewMatchTick", this.testNewMatchTick);
        String string2 = System.getProperty("rwcommander.logDir");
        if (string2 != null && !string2.isEmpty()) {
            this.logDir = string2;
        }
        this.inGameAnnounce = CommanderConfig.boolSys("rwcommander.inGameAnnounce", this.inGameAnnounce);
        this.inGameAnnounceTicks = CommanderConfig.intSys("rwcommander.inGameAnnounceTicks", this.inGameAnnounceTicks);
        this.inGameHistory = CommanderConfig.boolSys("rwcommander.inGameHistory", this.inGameHistory);
        this.inGameTeamSelect = CommanderConfig.boolSys("rwcommander.inGameTeamSelect", this.inGameTeamSelect);
        this.hudShowAllTeams = CommanderConfig.boolSys("rwcommander.hudShowAllTeams", this.hudShowAllTeams);
        this.layer1Enabled = CommanderConfig.boolSys("rwcommander.layer1Enabled", this.layer1Enabled);
        this.enemyMovementLog = CommanderConfig.boolSys("rwcommander.enemyMovementLog", this.enemyMovementLog);
        this.enemyMonitorTicks = CommanderConfig.intSys("rwcommander.enemyMonitorTicks", this.enemyMonitorTicks);
        this.enemyHudUpdates = CommanderConfig.boolSys("rwcommander.enemyHudUpdates", this.enemyHudUpdates);
        this.enemyHudTicks = CommanderConfig.intSys("rwcommander.enemyHudTicks", this.enemyHudTicks);
        this.enemyMovingThreshold = CommanderConfig.doubleSys("rwcommander.enemyMovingThreshold", this.enemyMovingThreshold);
        this.archTeamTicks = CommanderConfig.intSys("rwcommander.archTeamTicks", CommanderConfig.intSys("rwcommander.archLayer2Ticks", this.archTeamTicks));
        this.archIndividualTicks = CommanderConfig.intSys("rwcommander.archIndividualTicks", CommanderConfig.intSys("rwcommander.archLayer1Ticks", this.archIndividualTicks));
        this.archEmergencyTicks = CommanderConfig.intSys("rwcommander.archEmergencyTicks", this.archEmergencyTicks);
        this.archUseOnnx = CommanderConfig.boolSys("rwcommander.archUseOnnx", CommanderConfig.boolSys("rwcommander.use_onnx", this.archUseOnnx));
        this.archEmergencyBaseHpFraction = CommanderConfig.doubleSys("rwcommander.archEmergencyBaseHpFraction", this.archEmergencyBaseHpFraction);
        this.useLegacyTsv = CommanderConfig.boolSys("rwcommander.useLegacyTsv", this.useLegacyTsv);
        this.islandGarrisonCap = CommanderConfig.intSys("rwcommander.islandGarrisonCap", this.islandGarrisonCap);
        this.idleControlTicks = CommanderConfig.intSys("rwcommander.idleControlTicks", this.idleControlTicks);
        this.idleStallTicks = CommanderConfig.intSys("rwcommander.idleStallTicks", this.idleStallTicks);
        this.idleControlCooldownTicks = CommanderConfig.intSys("rwcommander.idleControlCooldownTicks", this.idleControlCooldownTicks);
        this.archPersonality = System.getProperty("rwcommander.ai_personality", System.getProperty("rwcommander.archPersonality", this.archPersonality));
        this.archRandomness = CommanderConfig.doubleSys("rwcommander.archRandomness", CommanderConfig.doubleSys("rwcommander.randomness", this.archRandomness));
        this.archRandomTopK = CommanderConfig.intSys("rwcommander.archRandomTopK", this.archRandomTopK);
        this.archRandomSeed = CommanderConfig.longSys("rwcommander.archRandomSeed", CommanderConfig.longSys("rwcommander.rng_seed", this.archRandomSeed));
        this.archModelTemperature = CommanderConfig.doubleSys("rwcommander.archModelTemperature", this.archModelTemperature);
        this.archOnnxWeight = CommanderConfig.doubleSys("rwcommander.archOnnxWeight", this.archOnnxWeight);
        this.archTeamLockTicks = CommanderConfig.intSys("rwcommander.archTeamLockTicks", this.archTeamLockTicks);
        this.archIndividualLockTicks = CommanderConfig.intSys("rwcommander.archIndividualLockTicks", this.archIndividualLockTicks);
        this.archSwitchMargin = CommanderConfig.doubleSys("rwcommander.archSwitchMargin", this.archSwitchMargin);
        this.archStalemateTicks = CommanderConfig.intSys("rwcommander.archStalemateTicks", this.archStalemateTicks);
        this.archStalemateBias = CommanderConfig.doubleSys("rwcommander.archStalemateBias", this.archStalemateBias);
        this.archOutcomeLossFraction = CommanderConfig.doubleSys("rwcommander.archOutcomeLossFraction", this.archOutcomeLossFraction);
        this.archOutcomeWindowTicks = CommanderConfig.intSys("rwcommander.archOutcomeWindowTicks", this.archOutcomeWindowTicks);
        this.archOutcomeHazardSeconds = CommanderConfig.intSys("rwcommander.archOutcomeHazardSeconds", this.archOutcomeHazardSeconds);
        this.archOutcomeSuperweaponSeconds = CommanderConfig.intSys("rwcommander.archOutcomeSuperweaponSeconds", this.archOutcomeSuperweaponSeconds);
        this.archOutcomeSectorPx = (float)CommanderConfig.doubleSys("rwcommander.archOutcomeSectorPx", this.archOutcomeSectorPx);
        this.archOutcomeHazardPenalty = CommanderConfig.doubleSys("rwcommander.archOutcomeHazardPenalty", this.archOutcomeHazardPenalty);
        this.archOutcomeSuperweaponBias = CommanderConfig.doubleSys("rwcommander.archOutcomeSuperweaponBias", this.archOutcomeSuperweaponBias);
        this.adaptiveEnabled = CommanderConfig.boolSys("rwcommander.adaptiveEnabled", this.adaptiveEnabled);
        if (System.getProperty("rwcommander.adaptiveAlgorithm") != null) {
            this.adaptiveAlgorithm = System.getProperty("rwcommander.adaptiveAlgorithm").trim();
        }
        this.adaptiveScale = CommanderConfig.doubleSys("rwcommander.adaptiveScale", this.adaptiveScale);
        this.adaptivePriorSd = CommanderConfig.doubleSys("rwcommander.adaptivePriorSd", this.adaptivePriorSd);
        this.adaptiveObsSd = CommanderConfig.doubleSys("rwcommander.adaptiveObsSd", this.adaptiveObsSd);
        this.adaptiveDiscount = CommanderConfig.doubleSys("rwcommander.adaptiveDiscount", this.adaptiveDiscount);
        this.adaptiveMaxConsecutiveFaults = CommanderConfig.intSys("rwcommander.adaptiveMaxConsecutiveFaults", this.adaptiveMaxConsecutiveFaults);
        this.adaptiveResetPerMatch = CommanderConfig.boolSys("rwcommander.adaptiveResetPerMatch", this.adaptiveResetPerMatch);
    }

    public static String describeDefaults() {
        CommanderConfig commanderConfig = new CommanderConfig();
        return "# RW Commander Decision Classifier configuration\n# Place at <rwx launch dir>/commander.properties or <commander-logs>/commander.properties\n# System properties named rwcommander.<key> override these values.\ntargetTeam=" + commanderConfig.targetTeam + "\n# commandedTeams: comma-separated AI teams driven by one mod instance (e.g. 1,2 for a 2v2 ally pair)\ncommandedTeams=" + commanderConfig.commandedTeams + "\nteamStrategyShare=" + commanderConfig.teamStrategyShare + "\ntickIntervalTicks=" + commanderConfig.tickIntervalTicks + "\neventMonitorTicks=" + commanderConfig.eventMonitorTicks + "\ndefenseRadiusPx=" + commanderConfig.defenseRadiusPx + "\nretreatHpFraction=" + commanderConfig.retreatHpFraction + "\nattackPowerRatio=" + commanderConfig.attackPowerRatio + "\nmaxSummaryWords=" + commanderConfig.maxSummaryWords + "\ndwellMinTicks=" + commanderConfig.dwellMinTicks + "\nmaxConsecutiveRepeats=" + commanderConfig.maxConsecutiveRepeats + "\nexpandCooldownTicks=" + commanderConfig.expandCooldownTicks + "\ndefendCooldownTicks=" + commanderConfig.defendCooldownTicks + "\nattackCooldownTicks=" + commanderConfig.attackCooldownTicks + "\nscoutCooldownTicks=" + commanderConfig.scoutCooldownTicks + "\nproduceCooldownTicks=" + commanderConfig.produceCooldownTicks + "\nretreatCooldownTicks=" + commanderConfig.retreatCooldownTicks + "\nlogDir=" + commanderConfig.logDir + "\nreportCheckpointDecisions=" + commanderConfig.reportCheckpointDecisions + "\nobserveOnly=" + commanderConfig.observeOnly + "\nverboseLog=" + commanderConfig.verboseLog + "\nmaxRecentDecisions=" + commanderConfig.maxRecentDecisions + "\nlayer1Enabled=" + commanderConfig.layer1Enabled + "\nenemyMovementLog=" + commanderConfig.enemyMovementLog + "\nenemyMonitorTicks=" + commanderConfig.enemyMonitorTicks + "\nenemyHudUpdates=" + commanderConfig.enemyHudUpdates + "\nenemyHudTicks=" + commanderConfig.enemyHudTicks + "\nenemyMovingThreshold=" + commanderConfig.enemyMovingThreshold + "\ninGameAnnounce=" + commanderConfig.inGameAnnounce + "\ninGameAnnounceTicks=" + commanderConfig.inGameAnnounceTicks + "\ninGameHistory=" + commanderConfig.inGameHistory + "\ninGameTeamSelect=" + commanderConfig.inGameTeamSelect + "\n# hudShowAllTeams=true shows the in-game Commander Log overlay to every local team (single-player testing)\nhudShowAllTeams=" + commanderConfig.hudShowAllTeams + "\nadaptiveEnabled=" + commanderConfig.adaptiveEnabled + "\nadaptiveAlgorithm=" + commanderConfig.adaptiveAlgorithm + "\nadaptiveScale=" + commanderConfig.adaptiveScale + "\nadaptivePriorSd=" + commanderConfig.adaptivePriorSd + "\nadaptiveObsSd=" + commanderConfig.adaptiveObsSd + "\nadaptiveDiscount=" + commanderConfig.adaptiveDiscount + "\nadaptiveMaxConsecutiveFaults=" + commanderConfig.adaptiveMaxConsecutiveFaults + "\nadaptiveResetPerMatch=" + commanderConfig.adaptiveResetPerMatch + "\narchTeamTicks=" + commanderConfig.archTeamTicks + "\narchIndividualTicks=" + commanderConfig.archIndividualTicks + "\narchEmergencyTicks=" + commanderConfig.archEmergencyTicks + "\narchUseOnnx=" + commanderConfig.archUseOnnx + "\narchEmergencyBaseHpFraction=" + commanderConfig.archEmergencyBaseHpFraction + "\narchPersonality=" + commanderConfig.archPersonality + "\narchRandomness=" + commanderConfig.archRandomness + "\narchRandomTopK=" + commanderConfig.archRandomTopK + "\narchRandomSeed=" + commanderConfig.archRandomSeed + "\narchModelTemperature=" + commanderConfig.archModelTemperature + "\narchOnnxWeight=" + commanderConfig.archOnnxWeight + "\narchTeamLockTicks=" + commanderConfig.archTeamLockTicks + "\narchIndividualLockTicks=" + commanderConfig.archIndividualLockTicks + "\narchSwitchMargin=" + commanderConfig.archSwitchMargin + "\narchStalemateTicks=" + commanderConfig.archStalemateTicks + "\narchStalemateBias=" + commanderConfig.archStalemateBias + "\narchOutcomeLossFraction=" + commanderConfig.archOutcomeLossFraction + "\narchOutcomeWindowTicks=" + commanderConfig.archOutcomeWindowTicks + "\narchOutcomeHazardSeconds=" + commanderConfig.archOutcomeHazardSeconds + "\narchOutcomeSuperweaponSeconds=" + commanderConfig.archOutcomeSuperweaponSeconds + "\narchOutcomeSectorPx=" + commanderConfig.archOutcomeSectorPx + "\narchOutcomeHazardPenalty=" + commanderConfig.archOutcomeHazardPenalty + "\narchOutcomeSuperweaponBias=" + commanderConfig.archOutcomeSuperweaponBias + "\nuseLegacyTsv=" + commanderConfig.useLegacyTsv + "\nislandGarrisonCap=" + commanderConfig.islandGarrisonCap + "\nidleControlTicks=" + commanderConfig.idleControlTicks + "\nidleStallTicks=" + commanderConfig.idleStallTicks + "\nidleControlCooldownTicks=" + commanderConfig.idleControlCooldownTicks + "\n";
    }

    public void selectTeam(int n) {
        this.targetTeam = n;
        this.applyTeamSettings(n);
    }

    public List<Integer> commandedTeamList() {
        ArrayList<Integer> arrayList = new ArrayList<Integer>();
        if (this.targetTeam >= 0) {
            arrayList.add(this.targetTeam);
        }
        if (this.commandedTeams != null && !this.commandedTeams.trim().isEmpty()) {
            for (String string : this.commandedTeams.split("[,;\\s]+")) {
                if (string == null || string.trim().isEmpty()) continue;
                try {
                    int n = Integer.parseInt(string.trim());
                    if (n < 0 || arrayList.contains(n)) continue;
                    arrayList.add(n);
                }
                catch (NumberFormatException numberFormatException) {
                    // empty catch block
                }
            }
        }
        return arrayList;
    }

    public void applyTeamSettings(int n) {
        this.archPersonality = this.baseArchPersonality;
        this.archRandomness = this.baseArchRandomness;
        this.archRandomSeed = this.baseArchRandomSeed;
        Properties properties = this.sourceProperties == null ? new Properties() : this.sourceProperties;
        String string = "team" + n + ".";
        this.archPersonality = CommanderConfig.getString(properties, string + "ai_personality", CommanderConfig.getString(properties, string + "archPersonality", this.archPersonality));
        this.archRandomness = CommanderConfig.getDouble(properties, string + "randomness", CommanderConfig.getDouble(properties, string + "archRandomness", this.archRandomness));
        this.archRandomSeed = CommanderConfig.getLong(properties, string + "rng_seed", CommanderConfig.getLong(properties, string + "archRandomSeed", this.archRandomSeed));
        String string2 = "rwcommander.team" + n + ".";
        this.archPersonality = System.getProperty(string2 + "ai_personality", System.getProperty(string2 + "archPersonality", this.archPersonality));
        this.archRandomness = CommanderConfig.doubleSys(string2 + "randomness", CommanderConfig.doubleSys(string2 + "archRandomness", this.archRandomness));
        this.archRandomSeed = CommanderConfig.longSys(string2 + "rng_seed", CommanderConfig.longSys(string2 + "archRandomSeed", this.archRandomSeed));
        if (this.archPersonality == null || this.archPersonality.trim().isEmpty()) {
            this.archPersonality = "Balanced";
        }
        this.archRandomness = CommanderConfig.clamp(this.archRandomness, 0.0, 1.0);
    }

    private static String getString(Properties properties, String string, String string2) {
        String string3 = properties.getProperty(string);
        return string3 == null || string3.trim().isEmpty() ? string2 : string3.trim();
    }

    private static long getLong(Properties properties, String string, long l) {
        String string2 = properties.getProperty(string);
        if (string2 == null) {
            return l;
        }
        try {
            return Long.parseLong(string2.trim());
        }
        catch (Throwable throwable) {
            return l;
        }
    }

    private static int getInt(Properties properties, String string, int n) {
        String string2 = properties.getProperty(string);
        if (string2 == null) {
            return n;
        }
        try {
            return Integer.parseInt(string2.trim());
        }
        catch (Throwable throwable) {
            return n;
        }
    }

    private static double getDouble(Properties properties, String string, double d) {
        String string2 = properties.getProperty(string);
        if (string2 == null) {
            return d;
        }
        try {
            return Double.parseDouble(string2.trim());
        }
        catch (Throwable throwable) {
            return d;
        }
    }

    private static boolean getBool(Properties properties, String string, boolean bl) {
        String string2 = properties.getProperty(string);
        if (string2 == null) {
            return bl;
        }
        String string3 = string2.trim().toLowerCase(Locale.ROOT);
        if (string3.equals("true") || string3.equals("1") || string3.equals("yes") || string3.equals("on")) {
            return true;
        }
        if (string3.equals("false") || string3.equals("0") || string3.equals("no") || string3.equals("off")) {
            return false;
        }
        return bl;
    }

    private static int intSys(String string, int n) {
        String string2 = System.getProperty(string);
        if (string2 == null) {
            return n;
        }
        try {
            return Integer.parseInt(string2.trim());
        }
        catch (Throwable throwable) {
            return n;
        }
    }

    private static long longSys(String string, long l) {
        String string2 = System.getProperty(string);
        if (string2 == null) {
            return l;
        }
        try {
            return Long.parseLong(string2.trim());
        }
        catch (Throwable throwable) {
            return l;
        }
    }

    private static double doubleSys(String string, double d) {
        String string2 = System.getProperty(string);
        if (string2 == null) {
            return d;
        }
        try {
            return Double.parseDouble(string2.trim());
        }
        catch (Throwable throwable) {
            return d;
        }
    }

    private static boolean boolSys(String string, boolean bl) {
        String string2 = System.getProperty(string);
        if (string2 == null) {
            return bl;
        }
        String string3 = string2.trim().toLowerCase(Locale.ROOT);
        if (string3.equals("true") || string3.equals("1") || string3.equals("yes") || string3.equals("on")) {
            return true;
        }
        if (string3.equals("false") || string3.equals("0") || string3.equals("no") || string3.equals("off")) {
            return false;
        }
        return bl;
    }

    public static void writeDefaultIfAbsent(File file) {
        try {
            if (file.exists()) {
                return;
            }
            File file2 = file.getParentFile();
            if (file2 != null) {
                file2.mkdirs();
            }
            try (OutputStreamWriter outputStreamWriter = new OutputStreamWriter((OutputStream)new FileOutputStream(file), StandardCharsets.UTF_8);){
                outputStreamWriter.write(CommanderConfig.describeDefaults());
            }
        }
        catch (IOException iOException) {
            // empty catch block
        }
    }
}

