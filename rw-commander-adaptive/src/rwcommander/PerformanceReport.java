/*
 * Decompiled with CFR 0.152.
 */
package rwcommander;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import rwcommander.CommanderConfig;
import rwcommander.DecisionJournal;
import rwcommander.Economy;
import rwcommander.MatchStats;
import rwcommander.ObservationSnapshot;

public final class PerformanceReport {
    public static File write(String string, String string2, MatchStats matchStats, ObservationSnapshot observationSnapshot, CommanderConfig commanderConfig, DecisionJournal decisionJournal, boolean bl) {
        File file = new File(string);
        file.mkdirs();
        File file2 = new File(file, "report-" + string2 + ".txt");
        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append("RW Commander Decision Classifier - performance report").append("\n");
        stringBuilder.append("matchId: ").append(string2).append("\n");
        stringBuilder.append("written: ").append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format(new Date())).append(bl ? " (checkpoint - match still running)" : " (final)").append("\n");
        stringBuilder.append("journal: ").append(decisionJournal == null ? "n/a" : decisionJournal.file().getAbsolutePath()).append("\n");
        stringBuilder.append("config: deliver=").append(commanderConfig.tickIntervalTicks).append(" ticks (").append(String.format(Locale.ROOT, "%.1f", (double)commanderConfig.tickIntervalTicks / 60.0)).append(" s), observeOnly=").append(commanderConfig.observeOnly).append("\n");
        stringBuilder.append("adaptive team bandit: enabled=").append(commanderConfig.adaptiveEnabled).append(" algorithm=").append(commanderConfig.adaptiveAlgorithm).append(" scale=").append(commanderConfig.adaptiveScale).append(" priorSd=").append(commanderConfig.adaptivePriorSd).append(" obsSd=").append(commanderConfig.adaptiveObsSd).append(" discount=").append(commanderConfig.adaptiveDiscount).append(" maxConsecutiveFaults=").append(commanderConfig.adaptiveMaxConsecutiveFaults).append(" resetPerMatch=").append(commanderConfig.adaptiveResetPerMatch).append("\n");
        stringBuilder.append("local models: team_strategy.onnx + individual_tactic.onnx (focus ONNX, offline; MobileBERT NLI removed)\n");
        if (observationSnapshot != null) {
            stringBuilder.append("\n== Discovered economy (runtime data only) ==").append("\n");
            stringBuilder.append("resources: ").append(Economy.formatMap(observationSnapshot.balances())).append("\n");
            stringBuilder.append("production: ").append(Economy.formatMap(observationSnapshot.production)).append("\n");
            stringBuilder.append("capabilities: builder=").append(observationSnapshot.hasBuilderCapability()).append(" production=").append(observationSnapshot.hasProductionCapability()).append(" income=").append(observationSnapshot.hasIncomeCapability()).append("\n");
            if (observationSnapshot.warnings != null && !observationSnapshot.warnings.isEmpty()) {
                stringBuilder.append("warnings: ").append(PerformanceReport.join(observationSnapshot.warnings, 20)).append("\n");
            }
        }
        stringBuilder.append("\n");
        stringBuilder.append("== Decisions ==").append("\n");
        stringBuilder.append("decisions: ").append(matchStats.decisions).append("\n");
        stringBuilder.append("selection mode architecture: ").append(matchStats.architectureDecisions).append(PerformanceReport.share(matchStats.architectureDecisions, matchStats.decisions)).append("\n");
        stringBuilder.append("selection mode architecture-emergency: ").append(matchStats.emergencyDecisions).append(PerformanceReport.share(matchStats.emergencyDecisions, matchStats.decisions)).append("\n");
        stringBuilder.append("selection mode rules fallback: ").append(matchStats.rulesFallbackDecisions).append(PerformanceReport.share(matchStats.rulesFallbackDecisions, matchStats.decisions)).append("\n");
        stringBuilder.append("posture changes (command bundle to a different command bundle): ").append(matchStats.postureChanges);
        double d = Math.max(1.0, (double)(matchStats.lastTick - matchStats.startTick) / 3600.0);
        stringBuilder.append(" (").append(String.format(Locale.ROOT, "%.2f", (double)matchStats.postureChanges / d)).append(" per minute)").append("\n");
        if (!matchStats.postureChangeLog.isEmpty()) {
            stringBuilder.append("posture change log: ").append(PerformanceReport.join(matchStats.postureChangeLog, 30)).append("\n");
        }
        PerformanceReport.appendLatency(stringBuilder, "== Decision latency (ms, whole decision: observation + options + selection) ==", matchStats.latenciesMs);
        stringBuilder.append("\n== Two-layer decision classifier ==").append("\n");
        stringBuilder.append("Layer 1 (Single AI Control) decisions: ").append(matchStats.layer1Decisions).append("\n");
        stringBuilder.append("Layer 1 selection mode architecture: ").append(matchStats.layer1ArchitectureDecisions).append(PerformanceReport.share(matchStats.layer1ArchitectureDecisions, matchStats.layer1Decisions)).append("\n");
        stringBuilder.append("Layer 1 selection mode architecture-emergency: ").append(matchStats.layer1EmergencyDecisions).append(PerformanceReport.share(matchStats.layer1EmergencyDecisions, matchStats.layer1Decisions)).append("\n");
        stringBuilder.append("Layer 1 selection mode rules fallback: ").append(matchStats.layer1RulesFallbackDecisions).append(PerformanceReport.share(matchStats.layer1RulesFallbackDecisions, matchStats.layer1Decisions)).append("\n");
        stringBuilder.append("Layer 1 orders submitted: ").append(matchStats.layer1OrdersSubmitted).append("\n");
        stringBuilder.append("Layer 1 orders failed: ").append(matchStats.layer1OrdersFailed).append("\n");
        stringBuilder.append("Layer 1 orders vetoed at submit: ").append(matchStats.layer1OrdersVetoedAtSubmit).append("\n");
        PerformanceReport.appendLatency(stringBuilder, "== Layer 1 latency (ms, whole layer 1 cycle) ==", matchStats.layer1LatenciesMs);
        stringBuilder.append("Layer 1 bundles:").append("\n");
        if (matchStats.layer1BundleCounts.isEmpty()) {
            stringBuilder.append("(none)").append("\n");
        }
        for (Map.Entry<String, Integer> object : matchStats.layer1BundleCounts.entrySet()) {
            stringBuilder.append(object.getKey()).append(": ").append(object.getValue()).append("\n");
        }
        stringBuilder.append("\n== Enemy movement monitor (fog-legal: visible enemies only) ==").append("\n");
        stringBuilder.append("enemy samples logged: ").append(matchStats.enemySamples).append("\n");
        stringBuilder.append("enemy observations: ").append(matchStats.enemyObserved).append("\n");
        stringBuilder.append("moving observations: ").append(matchStats.enemyMovingSamples).append("\n");
        stringBuilder.append("movement continues: ").append(matchStats.enemyContinuesCount).append("\n");
        stringBuilder.append("movement stopped: ").append(matchStats.enemyStoppedCount).append("\n");
        stringBuilder.append("direction changes: ").append(matchStats.enemyDirectionChanges).append("\n");
        stringBuilder.append("lost sight: ").append(matchStats.enemyLostCount).append("\n");
        stringBuilder.append("enemy movement log: ").append(matchStats.enemyLogPath.isEmpty() ? "(none written)" : matchStats.enemyLogPath).append("\n");
        stringBuilder.append("last enemy line: ").append(matchStats.lastEnemyLine.isEmpty() ? "(none)" : matchStats.lastEnemyLine).append("\n");
        stringBuilder.append("\n== Veto counts by reason ==").append("\n");
        if (matchStats.vetoReasons.isEmpty()) {
            stringBuilder.append("(none)").append("\n");
        }
        Iterator<Map.Entry<String, Integer>> vetoIterator = matchStats.vetoReasons.entrySet().iterator();
        while (vetoIterator.hasNext()) {
            Map.Entry<String, Integer> entry = vetoIterator.next();
            stringBuilder.append(entry.getKey()).append(": ").append(entry.getValue()).append("\n");
        }
        stringBuilder.append("\n== Decision bundles ==").append("\n");
        String[] bundleNames = new String[]{"expand", "defend", "produce", "scout", "attack", "retreat", "hold"};
        for (String bundleName : bundleNames) {
            Integer n = matchStats.bundleCounts.get(bundleName);
            stringBuilder.append(bundleName).append(": ").append(n == null ? 0 : n).append("\n");
        }
        for (Map.Entry<String, Integer> entry : matchStats.bundleCounts.entrySet()) {
            int n = 0;
            for (String bundleName : bundleNames) {
                if (!bundleName.equals(entry.getKey())) continue;
                n = 1;
            }
            if (n != 0) continue;
            stringBuilder.append(entry.getKey()).append(": ").append(entry.getValue()).append("\n");
        }
        stringBuilder.append("\n== Fog audit ==").append("\n");
        stringBuilder.append("max raw->visible enemy drop in one cycle: ").append(matchStats.maxRawVisibleDrop).append("\n");
        stringBuilder.append("decisions with stale (not visible) tracks acted on: ").append(matchStats.staleTrackDecisions).append("\n");
        stringBuilder.append("lowest track confidence seen: ").append(matchStats.lowestConfidenceActed < 0.0f ? "n/a (no enemy contact)" : PerformanceReport.fmt(matchStats.lowestConfidenceActed)).append("\n");
        if (observationSnapshot != null) {
            stringBuilder.append("last fog note: ").append(observationSnapshot.fogNote).append("\n");
            stringBuilder.append("last audit: rawEnemies=").append(observationSnapshot.auditRawEnemies).append(" visibleEnemies=").append(observationSnapshot.auditVisibleEnemies).append(" remembered=").append(observationSnapshot.auditRemembered).append(" rawPools=").append(observationSnapshot.auditRawPools).append(" knownPools=").append(observationSnapshot.auditKnownPools).append("\n");
        }
        stringBuilder.append("\n== Orders ==").append("\n");
        stringBuilder.append("orders submitted: ").append(matchStats.ordersSubmitted).append("\n");
        stringBuilder.append("orders failed: ").append(matchStats.ordersFailed).append("\n");
        stringBuilder.append("orders vetoed at submit: ").append(matchStats.ordersVetoedAtSubmit).append("\n");
        stringBuilder.append("control orders submitted: ").append(matchStats.controlOrdersSubmitted).append("\n");
        stringBuilder.append("control orders failed: ").append(matchStats.controlOrdersFailed).append("\n");
        stringBuilder.append("\n== Terrain, domain and control ==").append("\n");
        stringBuilder.append("blocked_unreachable_builds: ").append(matchStats.blockedUnreachableBuilds).append("\n");
        stringBuilder.append("domain_redirect_count: ").append(matchStats.domainRedirectCount).append("\n");
        stringBuilder.append("idle_combat_unit_ratio: ").append(String.format(Locale.ROOT, "%.3f", matchStats.idleCombatUnitRatio)).append(" (").append(String.format(Locale.ROOT, "%.1f", matchStats.idleCombatUnitRatio * 100.0)).append("%)").append("\n");
        stringBuilder.append("catastrophic_aoe_threat: ").append(matchStats.catastrophicAoeThreat).append("\n");
        stringBuilder.append("\n== Match outcome (end / last known) ==").append("\n");
        stringBuilder.append("ticks observed: ").append(matchStats.startTick).append(" -> ").append(matchStats.lastTick).append(" (").append(String.format(Locale.ROOT, "%.1f", (double)(matchStats.lastTick - matchStats.startTick) / 60.0)).append(" s)").append("\n");
        stringBuilder.append("own credits: ").append(Math.round(matchStats.lastCredits)).append("\n");
        stringBuilder.append("own units: ").append(matchStats.lastOwnUnits).append("\n");
        stringBuilder.append("own combat power: ").append(Math.round(matchStats.lastOwnPower)).append("\n");
        stringBuilder.append("visible enemy units at end: ").append(matchStats.lastVisibleEnemies).append("\n");
        stringBuilder.append("visible enemy power at end: ").append(Math.round(matchStats.lastEnemyPower)).append("\n");
        stringBuilder.append("enemy credits: not available (fog-legal observation only)").append("\n");
        stringBuilder.append("bases built: ").append(matchStats.basesBuilt).append("\n");
        stringBuilder.append("bases lost: ").append(matchStats.basesLost).append("\n");
        stringBuilder.append("units produced: ").append(matchStats.unitsProduced).append("\n");
        stringBuilder.append("units lost: ").append(matchStats.unitsLost).append("\n");
        stringBuilder.append("last chosen: ").append(matchStats.lastChosen).append("\n");
        stringBuilder.append("last summary: ").append(matchStats.lastSummary).append("\n");
        stringBuilder.append("\n== Errors ==").append("\n");
        stringBuilder.append("error count: ").append(matchStats.errors).append("\n");
        stringBuilder.append("last error: ").append(matchStats.lastError.isEmpty() ? "(none)" : matchStats.lastError).append("\n");
        if (decisionJournal != null && !decisionJournal.isEnabled()) {
            stringBuilder.append("journal disabled: ").append(decisionJournal.error()).append("\n");
        }
        stringBuilder.append("\n== Recent decisions ==").append("\n");
        stringBuilder.append(matchStats.recentDecisions.isEmpty() ? "(none)" : PerformanceReport.join(matchStats.recentDecisions, 20)).append("\n");
        stringBuilder.append("\n== Recent Layer 1 decisions ==").append("\n");
        stringBuilder.append(matchStats.layer1RecentDecisions.isEmpty() ? "(none)" : PerformanceReport.join(matchStats.layer1RecentDecisions, 20)).append("\n");
        try (OutputStreamWriter outputStreamWriter = new OutputStreamWriter((OutputStream)new FileOutputStream(file2, false), StandardCharsets.UTF_8);){
            outputStreamWriter.write(stringBuilder.toString());
        }
        catch (IOException iOException) {
            return null;
        }
        return file2;
    }

    private static String share(int n, int n2) {
        if (n2 <= 0) {
            return " (0.0%)";
        }
        return " (" + String.format(Locale.ROOT, "%.1f", 100.0 * (double)n / (double)n2) + "%)";
    }

    private static void appendLatency(StringBuilder stringBuilder, String string, List<Double> list) {
        stringBuilder.append("\n").append(string).append("\n");
        ArrayList<Double> arrayList = new ArrayList<Double>(list);
        Collections.sort(arrayList);
        stringBuilder.append("count: ").append(arrayList.size()).append("\n");
        if (!arrayList.isEmpty()) {
            double d = 0.0;
            Iterator iterator = arrayList.iterator();
            while (iterator.hasNext()) {
                double d2 = (Double)iterator.next();
                d += d2;
            }
            stringBuilder.append("mean: ").append(PerformanceReport.fmt(d / (double)arrayList.size())).append("\n");
            stringBuilder.append("p50: ").append(PerformanceReport.fmt(PerformanceReport.percentile(arrayList, 0.5))).append("\n");
            stringBuilder.append("p95: ").append(PerformanceReport.fmt(PerformanceReport.percentile(arrayList, 0.95))).append("\n");
            stringBuilder.append("max: ").append(PerformanceReport.fmt((Double)arrayList.get(arrayList.size() - 1))).append("\n");
        }
    }

    private static double percentile(List<Double> list, double d) {
        if (list.isEmpty()) {
            return 0.0;
        }
        int n = (int)Math.ceil(d * (double)list.size()) - 1;
        if (n < 0) {
            n = 0;
        }
        if (n >= list.size()) {
            n = list.size() - 1;
        }
        return list.get(n);
    }

    private static String fmt(double d) {
        return String.format(Locale.ROOT, "%.2f", d);
    }

    private static String join(List<String> list, int n) {
        StringBuilder stringBuilder = new StringBuilder();
        int n2 = Math.min(n, list.size());
        for (int i = 0; i < n2; ++i) {
            if (i > 0) {
                stringBuilder.append(" | ");
            }
            stringBuilder.append(list.get(i));
        }
        if (list.size() > n) {
            stringBuilder.append(" | ... (").append(list.size() - n).append(" more)");
        }
        return stringBuilder.toString();
    }
}

