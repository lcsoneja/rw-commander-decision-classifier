package rwcommander;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Post-game (and periodic checkpoint) performance report, written to logs/report-<matchId>.txt. */
public final class PerformanceReport {
    public static File write(String logDir, String matchId, MatchStats s, ObservationSnapshot snap,
                              CommanderConfig cfg, DecisionJournal journal, DecisionEngine engine,
                              boolean checkpoint) {
        File dir = new File(logDir);
        dir.mkdirs();
        File file = new File(dir, "report-" + matchId + ".txt");
        StringBuilder sb = new StringBuilder();
        sb.append("RW Commander Decision Classifier - performance report").append("\n");
        sb.append("matchId: ").append(matchId).append("\n");
        sb.append("written: ").append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format(new Date()))
                .append(checkpoint ? " (checkpoint - match still running)" : " (final)").append("\n");
        sb.append("journal: ").append(journal == null ? "n/a" : journal.file().getAbsolutePath()).append("\n");
        sb.append("config: deliver=").append(cfg.tickIntervalTicks).append(" ticks (")
                .append(String.format(Locale.ROOT, "%.1f", cfg.tickIntervalTicks / 60.0)).append(" s), abstainMinProb=")
                .append(cfg.abstainMinProb).append(", abstainMargin=").append(cfg.abstainMargin)
                .append(", useClassifier=").append(cfg.useClassifier)
                .append(", observeOnly=").append(cfg.observeOnly).append("\n");
        if (engine != null) {
            sb.append("classifier: ready=").append(engine.classifierReady())
                    .append(", rulesOnlyForever=").append(engine.rulesOnlyForever())
                    .append(", model=").append(engine.modelSource().isEmpty() ? "none" : engine.modelSource())
                    .append(" (").append(engine.modelBytes()).append(" bytes)")
                    .append(", unavailable=").append(engine.unavailableReason().isEmpty() ? "no" : engine.unavailableReason()).append("\n");
        }
        if (snap != null) {
            sb.append("\n== Discovered economy (runtime data only) ==").append("\n");
            sb.append("resources: ").append(Economy.formatMap(snap.balances())).append("\n");
            sb.append("production: ").append(Economy.formatMap(snap.production)).append("\n");
            sb.append("capabilities: builder=").append(snap.hasBuilderCapability())
                    .append(" production=").append(snap.hasProductionCapability())
                    .append(" income=").append(snap.hasIncomeCapability()).append("\n");
            if (snap.warnings != null && !snap.warnings.isEmpty()) {
                sb.append("warnings: ").append(join(snap.warnings, 20)).append("\n");
            }
        }
        sb.append("\n");
        sb.append("== Decisions ==").append("\n");
        sb.append("decisions: ").append(s.decisions).append("\n");
        sb.append("mode onnx: ").append(s.onnxDecisions).append(share(s.onnxDecisions, s.decisions)).append("\n");
        sb.append("mode rules-only: ").append(s.rulesOnlyDecisions).append(share(s.rulesOnlyDecisions, s.decisions)).append("\n");
        sb.append("mode fallback-error: ").append(s.fallbackErrorDecisions).append(share(s.fallbackErrorDecisions, s.decisions)).append("\n");
        sb.append("abstentions: ").append(s.abstainedDecisions).append(share(s.abstainedDecisions, s.decisions)).append("\n");
        sb.append("classifier decided (ONNX, not abstained): ").append(s.classifierDecidedDecisions).append(share(s.classifierDecidedDecisions, s.decisions)).append("\n");
        sb.append("classifier differed from rules: ").append(s.classifierChangedRules).append("\n");
        sb.append("classifier matched rules: ").append(s.classifierMatchedRules).append("\n");
        sb.append("classifier influence: ")
                .append(s.classifierChangedRules > 0
                        ? "CHANGED decisions from rules (see log below)"
                        : (s.classifierDecidedDecisions > 0
                                ? "none yet - classifier picks matched rules on all " + s.classifierDecidedDecisions + " decided decisions"
                                : "none yet - no decision with 2+ legal options where the classifier did not abstain"))
                .append("\n");
        if (!s.classifierChangeLog.isEmpty()) {
            sb.append("classifier change log: ").append(join(s.classifierChangeLog, 30)).append("\n");
        }
        sb.append("posture changes (command bundle to a different command bundle): ").append(s.postureChanges);
        double minutes = Math.max(1.0, (s.lastTick - s.startTick) / 3600.0);
        sb.append(" (").append(String.format(Locale.ROOT, "%.2f", s.postureChanges / minutes)).append(" per minute)").append("\n");
        if (!s.postureChangeLog.isEmpty()) {
            sb.append("posture change log: ").append(join(s.postureChangeLog, 30)).append("\n");
        }

        appendLatency(sb, "== Decision latency (ms, whole decision: observation + options + classifier) ==", s.latenciesMs);
        appendLatency(sb, "== Classifier latency (ms, local ONNX inference only) ==", s.classifierLatenciesMs);

        sb.append("\n== Two-layer decision classifier ==").append("\n");
        sb.append("Layer 1 (Single AI Control) decisions: ").append(s.layer1Decisions).append("\n");
        sb.append("Layer 1 mode onnx: ").append(s.layer1OnnxDecisions).append(share(s.layer1OnnxDecisions, s.layer1Decisions)).append("\n");
        sb.append("Layer 1 mode rules-only: ").append(s.layer1RulesOnlyDecisions).append(share(s.layer1RulesOnlyDecisions, s.layer1Decisions)).append("\n");
        sb.append("Layer 1 mode fallback-error: ").append(s.layer1FallbackErrorDecisions).append(share(s.layer1FallbackErrorDecisions, s.layer1Decisions)).append("\n");
        sb.append("Layer 1 abstentions: ").append(s.layer1AbstainedDecisions).append(share(s.layer1AbstainedDecisions, s.layer1Decisions)).append("\n");
        sb.append("Layer 1 classifier decided: ").append(s.layer1ClassifierDecidedDecisions).append(share(s.layer1ClassifierDecidedDecisions, s.layer1Decisions)).append("\n");
        sb.append("Layer 1 classifier differed from rules: ").append(s.layer1ClassifierChangedRules).append("\n");
        sb.append("Layer 1 classifier matched rules: ").append(s.layer1ClassifierMatchedRules).append("\n");
        sb.append("Layer 1 orders submitted: ").append(s.layer1OrdersSubmitted).append("\n");
        sb.append("Layer 1 orders failed: ").append(s.layer1OrdersFailed).append("\n");
        sb.append("Layer 1 orders vetoed at submit: ").append(s.layer1OrdersVetoedAtSubmit).append("\n");
        if (!s.layer1ClassifierChangeLog.isEmpty()) {
            sb.append("Layer 1 classifier change log: ").append(join(s.layer1ClassifierChangeLog, 30)).append("\n");
        }
        appendLatency(sb, "== Layer 1 latency (ms, whole layer 1 cycle) ==", s.layer1LatenciesMs);
        appendLatency(sb, "== Layer 1 classifier latency (ms, local ONNX inference only) ==", s.layer1ClassifierLatenciesMs);
        sb.append("Layer 1 bundles:").append("\n");
        if (s.layer1BundleCounts.isEmpty()) sb.append("(none)").append("\n");
        for (Map.Entry<String, Integer> e : s.layer1BundleCounts.entrySet()) {
            sb.append(e.getKey()).append(": ").append(e.getValue()).append("\n");
        }

        sb.append("\n== Enemy movement monitor (fog-legal: visible enemies only) ==").append("\n");
        sb.append("enemy samples logged: ").append(s.enemySamples).append("\n");
        sb.append("enemy observations: ").append(s.enemyObserved).append("\n");
        sb.append("moving observations: ").append(s.enemyMovingSamples).append("\n");
        sb.append("movement continues: ").append(s.enemyContinuesCount).append("\n");
        sb.append("movement stopped: ").append(s.enemyStoppedCount).append("\n");
        sb.append("direction changes: ").append(s.enemyDirectionChanges).append("\n");
        sb.append("lost sight: ").append(s.enemyLostCount).append("\n");
        sb.append("enemy movement log: ").append(s.enemyLogPath.isEmpty() ? "(none written)" : s.enemyLogPath).append("\n");
        sb.append("last enemy line: ").append(s.lastEnemyLine.isEmpty() ? "(none)" : s.lastEnemyLine).append("\n");

        sb.append("\n== Veto counts by reason ==").append("\n");
        if (s.vetoReasons.isEmpty()) sb.append("(none)").append("\n");
        for (Map.Entry<String, Integer> e : s.vetoReasons.entrySet()) {
            sb.append(e.getKey()).append(": ").append(e.getValue()).append("\n");
        }

        sb.append("\n== Decision bundles ==").append("\n");
        String[] order = {OptionGenerator.EXPAND, OptionGenerator.DEFEND, OptionGenerator.PRODUCE,
                OptionGenerator.SCOUT, OptionGenerator.ATTACK, OptionGenerator.RETREAT, OptionGenerator.HOLD};
        for (String id : order) {
            Integer c = s.bundleCounts.get(id);
            sb.append(id).append(": ").append(c == null ? 0 : c).append("\n");
        }
        for (Map.Entry<String, Integer> e : s.bundleCounts.entrySet()) {
            boolean known = false;
            for (String id : order) if (id.equals(e.getKey())) known = true;
            if (!known) sb.append(e.getKey()).append(": ").append(e.getValue()).append("\n");
        }

        sb.append("\n== Fog audit ==").append("\n");
        sb.append("max raw->visible enemy drop in one cycle: ").append(s.maxRawVisibleDrop).append("\n");
        sb.append("decisions with stale (not visible) tracks acted on: ").append(s.staleTrackDecisions).append("\n");
        sb.append("lowest track confidence seen: ")
                .append(s.lowestConfidenceActed < 0 ? "n/a (no enemy contact)" : fmt(s.lowestConfidenceActed)).append("\n");
        if (snap != null) {
            sb.append("last fog note: ").append(snap.fogNote).append("\n");
            sb.append("last audit: rawEnemies=").append(snap.auditRawEnemies)
                    .append(" visibleEnemies=").append(snap.auditVisibleEnemies)
                    .append(" remembered=").append(snap.auditRemembered)
                    .append(" rawPools=").append(snap.auditRawPools)
                    .append(" knownPools=").append(snap.auditKnownPools).append("\n");
        }

        sb.append("\n== Orders ==").append("\n");
        sb.append("orders submitted: ").append(s.ordersSubmitted).append("\n");
        sb.append("orders failed: ").append(s.ordersFailed).append("\n");
        sb.append("orders vetoed at submit: ").append(s.ordersVetoedAtSubmit).append("\n");
        sb.append("control orders submitted: ").append(s.controlOrdersSubmitted).append("\n");
        sb.append("control orders failed: ").append(s.controlOrdersFailed).append("\n");

        sb.append("\n== Terrain, domain and control ==").append("\n");
        sb.append("blocked_unreachable_builds: ").append(s.blockedUnreachableBuilds).append("\n");
        sb.append("domain_redirect_count: ").append(s.domainRedirectCount).append("\n");
        sb.append("idle_combat_unit_ratio: ").append(String.format(Locale.ROOT, "%.3f", s.idleCombatUnitRatio))
                .append(" (").append(String.format(Locale.ROOT, "%.1f", s.idleCombatUnitRatio * 100.0))
                .append("%)").append("\n");
        sb.append("catastrophic_aoe_threat: ").append(s.catastrophicAoeThreat).append("\n");

        sb.append("\n== Match outcome (end / last known) ==").append("\n");
        sb.append("ticks observed: ").append(s.startTick).append(" -> ").append(s.lastTick)
                .append(" (").append(String.format(Locale.ROOT, "%.1f", (s.lastTick - s.startTick) / 60.0)).append(" s)").append("\n");
        sb.append("own credits: ").append(Math.round(s.lastCredits)).append("\n");
        sb.append("own units: ").append(s.lastOwnUnits).append("\n");
        sb.append("own combat power: ").append(Math.round(s.lastOwnPower)).append("\n");
        sb.append("visible enemy units at end: ").append(s.lastVisibleEnemies).append("\n");
        sb.append("visible enemy power at end: ").append(Math.round(s.lastEnemyPower)).append("\n");
        sb.append("enemy credits: not available (fog-legal observation only)").append("\n");
        sb.append("bases built: ").append(s.basesBuilt).append("\n");
        sb.append("bases lost: ").append(s.basesLost).append("\n");
        sb.append("units produced: ").append(s.unitsProduced).append("\n");
        sb.append("units lost: ").append(s.unitsLost).append("\n");
        sb.append("last chosen: ").append(s.lastChosen).append("\n");
        sb.append("last summary: ").append(s.lastSummary).append("\n");

        sb.append("\n== Errors ==").append("\n");
        sb.append("error count: ").append(s.errors).append("\n");
        sb.append("last error: ").append(s.lastError.isEmpty() ? "(none)" : s.lastError).append("\n");
        if (engine != null) {
            sb.append("consecutive inference errors: ").append(engine.consecutiveErrors()).append("\n");
            sb.append("last classifier error: ").append(engine.lastClassifierError().isEmpty() ? "(none)" : engine.lastClassifierError()).append("\n");
        }
        if (journal != null && !journal.isEnabled()) {
            sb.append("journal disabled: ").append(journal.error()).append("\n");
        }
        sb.append("\n== Recent decisions ==").append("\n");
        sb.append(s.recentDecisions.isEmpty() ? "(none)" : join(s.recentDecisions, 20)).append("\n");
        sb.append("\n== Recent Layer 1 decisions ==").append("\n");
        sb.append(s.layer1RecentDecisions.isEmpty() ? "(none)" : join(s.layer1RecentDecisions, 20)).append("\n");

        try (Writer w = new OutputStreamWriter(new FileOutputStream(file, false), StandardCharsets.UTF_8)) {
            w.write(sb.toString());
        } catch (IOException e) {
            return null;
        }
        return file;
    }

    private static String share(int part, int total) {
        if (total <= 0) return " (0.0%)";
        return " (" + String.format(Locale.ROOT, "%.1f", 100.0 * part / total) + "%)";
    }

    private static void appendLatency(StringBuilder sb, String title, List<Double> values) {
        sb.append("\n").append(title).append("\n");
        List<Double> lat = new ArrayList<>(values);
        Collections.sort(lat);
        sb.append("count: ").append(lat.size()).append("\n");
        if (!lat.isEmpty()) {
            double sum = 0;
            for (double v : lat) sum += v;
            sb.append("mean: ").append(fmt(sum / lat.size())).append("\n");
            sb.append("p50: ").append(fmt(percentile(lat, 0.50))).append("\n");
            sb.append("p95: ").append(fmt(percentile(lat, 0.95))).append("\n");
            sb.append("max: ").append(fmt(lat.get(lat.size() - 1))).append("\n");
        }
    }

    private static double percentile(List<Double> sorted, double p) {
        if (sorted.isEmpty()) return 0;
        int idx = (int) Math.ceil(p * sorted.size()) - 1;
        if (idx < 0) idx = 0;
        if (idx >= sorted.size()) idx = sorted.size() - 1;
        return sorted.get(idx);
    }

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }

    private static String join(List<String> items, int max) {
        StringBuilder sb = new StringBuilder();
        int n = Math.min(max, items.size());
        for (int i = 0; i < n; i++) {
            if (i > 0) sb.append(" | ");
            sb.append(items.get(i));
        }
        if (items.size() > max) sb.append(" | ... (").append(items.size() - max).append(" more)");
        return sb.toString();
    }
}
