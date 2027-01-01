package rwcommander;

import io.github.rwx.mod.api.UnitRuntimeState;
import rwcommander.engine.Layer1Decision;
import rwcommander.engine.Layer2Decision;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Append-only JSONL decision journal: one line per decision, flushed immediately. */
public final class DecisionJournal {
    public static final String LAYER_1 = "layer1-single-ai";
    public static final String LAYER_2 = "layer2-team-commander";

    public static final class Outcome {
        public String layer = LAYER_2;
        public String trigger = "timer";
        public boolean baseUnderAttack;
        public String mode = "rules"; // architecture | emergency | rules
        public String evidence = "";
        public String chosenId = "";
        public String rulesChoice = "";
        public int legalOptions;
        public String executedId = "";
        /** Which component selected the final option: architecture, architecture-emergency, or rules. */
        public String authority = "";
        public String architectureHint = "";
        public String authorityReason = "";
        public String fallbackReason = "";
        public String vetoSummary = "";
        public String holdReason = "";
        public String localOrderStatus = "";
        /** True when the income-first emergency override selected an expand order. */
        public boolean incomeFirstEmergency;
        /** True when income-first was armed but base-under-attack DEFEND outranked it. */
        public boolean incomeFirstDefendPriority;
        /** Non-empty when income-first was enabled but no eligible expand existed and it fell back. */
        public String incomeFirstFallbackReason = "";
        public double utilityScore = -1.0;
        public String factorBreakdown = "";
        /** One-line causal decision dump: chosen id, authority, utility, factors, hypothesis. */
        public String causalLine = "";
        public boolean hardFeasible = true;
        public String hardReason = "";
        public double momentumMultiplier = 1.0;
        public double momentumBonus = 0.0;
        public double switchMargin = 0.0;
        /** Economy quality object (EconomyQuality.Assessment JSON) at this decision. */
        public String economyJson = "{}";
        public List<String> ordersSubmitted = new ArrayList<>();
        public String orderResult = "";
        public double totalLatencyMs = -1;
        /** Latest modular architecture summary (Layer 2 Team Strategy || Layer 1 Individual AI). */
        public String architectureSummary = "";
    }

    private final File file;
    private final File architectureFile;
    private Writer writer;
    private Writer architectureWriter;
    private boolean architectureOpened = false;
    private boolean enabled = true;
    private boolean opened = false;
    private String error = "";
    private int seq = 0;
    private int architectureSeq = 0;

    public DecisionJournal(String logDir, String matchId) {
        File dir = new File(logDir);
        if (!dir.exists()) dir.mkdirs();
        this.file = new File(dir, "commander-" + matchId + ".jsonl");
        this.architectureFile = new File(dir, "architecture-" + matchId + ".jsonl");
        // The file is created lazily on the first decision, so just opening the game (or
        // sitting in the main menu) does not leave an empty 0-byte journal behind.
    }

    private boolean ensureOpen() {
        if (opened) return enabled;
        opened = true;
        try {
            this.writer = new OutputStreamWriter(new FileOutputStream(file, true), StandardCharsets.UTF_8);
            this.enabled = true;
        } catch (Throwable t) {
            this.enabled = false;
            this.error = String.valueOf(t);
        }
        return enabled;
    }

    public File file() {
        return file;
    }

    public File architectureFile() {
        return architectureFile;
    }

    /**
     * Appends one JSON line per modular-architecture evaluation (Layer 2 Team Strategy and/or
     * Layer 1 Individual AI) to architecture-&lt;matchId&gt;.jsonl: tick, directives, focus,
     * confidence/priority weights, evidence strings, model status and event lines.
     */
    public synchronized void appendArchitecture(long tick, String matchId, int team, boolean baseUnderAttack,
                                                 Layer2Decision l2, Layer1Decision l1,
                                                 double stalematePressure, String modelStatus, String mapPath,
                                                 List<String> events, String teamShareNote) {
        if (!ensureArchitectureOpen()) return;
        architectureSeq++;
        StringBuilder sb = new StringBuilder(1024);
        sb.append("{\"record\":\"architecture\"");
        sb.append(",\"seq\":").append(architectureSeq);
        sb.append(",\"tick\":").append(tick);
        sb.append(",\"matchId\":").append(str(matchId));
        sb.append(",\"team\":").append(team);
        sb.append(",\"ts\":").append(str(new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", Locale.ROOT).format(new Date())));
        sb.append(",\"baseUnderAttack\":").append(baseUnderAttack);
        sb.append(",\"stalematePressure\":").append(num(stalematePressure));
        sb.append(",\"modelStatus\":").append(str(modelStatus == null ? "" : modelStatus));
        sb.append(",\"mapPath\":").append(str(mapPath == null ? "" : mapPath));
        sb.append(",\"layer2\":");
        if (l2 == null) {
            sb.append("null");
        } else {
            sb.append("{");
            sb.append("\"ran\":").append(l2.ran);
            sb.append(",\"tick\":").append(l2.tick);
            sb.append(",\"emergency\":").append(l2.emergency);
            sb.append(",\"emergencyReason\":").append(str(l2.emergencyReason == null ? "" : l2.emergencyReason));
            if (l2.directive != null) {
                sb.append(",\"directive\":").append(str(l2.directive.directive));
                sb.append(",\"priority\":").append(num(l2.directive.priority));
                sb.append(",\"confidence\":").append(num(l2.directive.confidence));
                sb.append(",\"mode\":").append(str(l2.directive.mode));
                sb.append(",\"evidence\":").append(str(l2.directive.evidence));
                sb.append(",\"factorBreakdown\":").append(str(l2.directive.factorBreakdown));
                sb.append(",\"hardFeasibility\":").append(str(l2.directive.hardFeasibility));
                sb.append(",\"momentumMultiplier\":").append(num(l2.directive.momentumMultiplier));
                sb.append(",\"momentumBonus\":").append(num(l2.directive.momentumBonus));
                sb.append(",\"switchMargin\":").append(num(l2.directive.switchMargin));
                sb.append(",\"suggestedOptionId\":").append(str(l2.directive.suggestedOptionId));
            } else {
                sb.append(",\"directive\":null");
            }
            if (l2.focus != null) {
                sb.append(",\"focus\":").append(str(l2.focus.focus));
                sb.append(",\"focusMode\":").append(str(l2.focus.mode));
                sb.append(",\"targetTypeId\":").append(str(l2.focus.targetTypeId));
                sb.append(",\"hasTarget\":").append(l2.focus.hasTarget);
                sb.append(",\"targetX\":").append(num(l2.focus.targetX));
                sb.append(",\"targetY\":").append(num(l2.focus.targetY));
                // Only keep focus evidence when it adds information beyond the directive evidence.
                if (l2.directive == null || l2.focus.evidence == null
                        || !l2.focus.evidence.equals(l2.directive.evidence)) {
                    sb.append(",\"focusEvidence\":").append(str(l2.focus.evidence));
                }
            } else {
                sb.append(",\"focus\":null");
            }
            // Layer 2 evidence is stored once in this structured object; the events list keeps
            // only a compact label (see below) so the same ~650-byte evidence is not duplicated.
            sb.append("}");
        }
        sb.append(",\"layer1\":");
        if (l1 == null) {
            sb.append("null");
        } else {
            sb.append("{");
            sb.append("\"ran\":").append(l1.ran);
            sb.append(",\"tick\":").append(l1.tick);
            sb.append(",\"emergency\":").append(l1.emergency);
            sb.append(",\"emergencyReason\":").append(str(l1.emergencyReason == null ? "" : l1.emergencyReason));
            sb.append(",\"layer2Focus\":").append(str(l1.layer2Focus));
            if (l1.focus != null) {
                sb.append(",\"focus\":").append(str(l1.focus.focus));
                sb.append(",\"priority\":").append(num(l1.focus.priority));
                sb.append(",\"confidence\":").append(num(l1.focus.confidence));
                sb.append(",\"mode\":").append(str(l1.focus.mode));
                sb.append(",\"targetTypeId\":").append(str(l1.focus.targetTypeId));
                sb.append(",\"hasTarget\":").append(l1.focus.hasTarget);
                sb.append(",\"targetX\":").append(num(l1.focus.targetX));
                sb.append(",\"targetY\":").append(num(l1.focus.targetY));
                sb.append(",\"evidence\":").append(str(l1.focus.evidence));
                sb.append(",\"factorBreakdown\":").append(str(l1.focus.factorBreakdown));
                sb.append(",\"hardFeasibility\":").append(str(l1.focus.hardFeasibility));
                sb.append(",\"momentumMultiplier\":").append(num(l1.focus.momentumMultiplier));
                sb.append(",\"momentumBonus\":").append(num(l1.focus.momentumBonus));
                sb.append(",\"switchMargin\":").append(num(l1.focus.switchMargin));
                sb.append(",\"suggestedOptionId\":").append(str(l1.focus.suggestedOptionId));
            } else {
                sb.append(",\"focus\":null");
            }
            // Layer 1 evidence is stored once in this structured object.
            sb.append("}");
        }
        sb.append(",\"teamShare\":").append(str(teamShareNote == null ? "" : teamShareNote));
        sb.append(",\"events\":");
        List<String> compactEvents = new ArrayList<>();
        if (l2 != null && l2.ran) {
            compactEvents.add("Layer 2 Team Strategy -> ["
                    + (l2.emergency ? "EMERGENCY:" + l2.emergencyReason + " " : "")
                    + (l2.directive == null ? "none" : l2.directive.directive)
                    + (l2.focus == null ? "" : " | focus=" + l2.focus.focus) + "]");
        }
        if (l1 != null && l1.ran) {
            compactEvents.add("Layer 1 Individual AI -> ["
                    + (l1.emergency ? "EMERGENCY:" + l1.emergencyReason + " " : "")
                    + (l1.focus == null ? "none" : l1.focus.focus)
                    + (l1.layer2Focus == null || l1.layer2Focus.isEmpty() ? "" : " | Team=" + l1.layer2Focus) + "]");
        }
        if (events != null) {
            for (String event : events) {
                // Full layer summaries duplicate the structured layer2/layer1 objects above.
                if (event != null && !event.startsWith("Layer 2 Team Strategy -> ")
                        && !event.startsWith("Layer 1 Individual AI -> ")) {
                    compactEvents.add(event);
                }
            }
        }
        appendStrings(sb, compactEvents);
        sb.append("}\n");
        try {
            architectureWriter.write(sb.toString());
            architectureWriter.flush();
        } catch (IOException e) {
            error = String.valueOf(e);
            try { architectureWriter.close(); } catch (Throwable ignored) { }
            architectureWriter = null;
        }
    }

    private boolean ensureArchitectureOpen() {
        if (architectureOpened) return architectureWriter != null;
        architectureOpened = true;
        try {
            this.architectureWriter = new OutputStreamWriter(
                    new FileOutputStream(architectureFile, true), StandardCharsets.UTF_8);
            return true;
        } catch (Throwable t) {
            this.error = String.valueOf(t);
            return false;
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    public String error() {
        return error;
    }

    public synchronized void append(ObservationSnapshot snap, List<DecisionOption> options, Outcome out,
                                     List<DecisionOption> layer1Options, Outcome layer1Out, CommanderConfig cfg) {
        if (!ensureOpen()) return;
        seq++;
        StringBuilder sb = new StringBuilder(3072);
        sb.append("{");
        sb.append("\"seq\":").append(seq);
        sb.append(",\"tick\":").append(snap.tick);
        sb.append(",\"matchId\":").append(str(snap.matchId));
        sb.append(",\"team\":").append(snap.targetTeam);
        sb.append(",\"ts\":").append(str(new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", Locale.ROOT).format(new Date())));
        sb.append(",\"trigger\":").append(str(out.trigger));
        sb.append(",\"baseUnderAttack\":").append(out.baseUnderAttack);
        sb.append(",\"economy\":").append(out.economyJson == null || out.economyJson.isEmpty() ? "{}" : out.economyJson);
        sb.append(",\"layers\":[\"").append(LAYER_1).append("\",\"").append(LAYER_2).append("\"]");

        sb.append(",\"input\":{");
        sb.append("\"credits\":").append(num(snap.credits));
        sb.append(",\"energy\":").append(num(snap.energy));
        sb.append(",\"resources\":").append(currencyMap(snap.balances()));
        sb.append(",\"production\":").append(currencyMap(snap.production));
        sb.append(",\"capabilities\":{\"builder\":").append(snap.hasBuilderCapability())
                .append(",\"production\":").append(snap.hasProductionCapability())
                .append(",\"income\":").append(snap.hasIncomeCapability()).append("}");
        sb.append(",\"warnings\":");
        appendStrings(sb, snap.warnings);
        sb.append(",\"incomePerMin\":").append(num(snap.incomePerMin));
        sb.append(",\"base\":").append(point(snap.baseX, snap.baseY));
        sb.append(",\"ownUnits\":");
        sb.append(ownUnits(snap));
        sb.append(",\"ownPower\":").append(num(snap.ownCombatPower()));
        sb.append(",\"visibleEnemyPower\":").append(num(snap.visibleEnemyPower()));
        sb.append(",\"localObservation\":{");
        sb.append("\"ownPower\":").append(num(snap.localOwnPower(snap.profile)));
        sb.append(",\"visibleEnemyPower\":").append(num(snap.localEnemyPower(snap.profile)));
        sb.append(",\"localPowerRatio\":").append(num(snap.localPowerRatio(snap.profile)));
        sb.append(",\"builderCount\":").append(snap.builderCount());
        sb.append(",\"visibleAirCount\":").append(snap.visibleAirCount(snap.profile));
        sb.append(",\"visibleAntiAirCount\":").append(snap.visibleAntiAirCount(snap.profile));
        sb.append(",\"savingsGoalCost\":").append(num(cfg == null ? 0.0 : cfg.savingsGoalCost));
        sb.append(",\"savingForGoal\":").append(snap.savingForGoal(cfg == null ? 0.0 : cfg.savingsGoalCost));
        sb.append("}");
        sb.append(",\"enemiesVisible\":");
        sb.append(visibleEnemies(snap));
        sb.append(",\"tracks\":");
        sb.append(tracks(snap));
        sb.append(",\"exploredPools\":");
        sb.append(pools(snap));
        sb.append(",\"fogAudit\":{");
        sb.append("\"rawEnemies\":").append(snap.auditRawEnemies);
        sb.append(",\"visibleEnemies\":").append(snap.auditVisibleEnemies);
        sb.append(",\"remembered\":").append(snap.auditRemembered);
        sb.append(",\"rawPools\":").append(snap.auditRawPools);
        sb.append(",\"knownPools\":").append(snap.auditKnownPools);
        sb.append(",\"note\":").append(str(snap.fogNote));
        sb.append("}");
        sb.append(",\"summary\":").append(str(snap.summaryText == null ? "" : snap.summaryText));
        sb.append(",\"summaryWords\":").append(snap.summaryWords);
        sb.append(",\"counters\":");
        sb.append(counters(snap));
        sb.append("}");

        // Top-level fields are Layer 2 (Team Commander) for backward compatibility.
        sb.append(",\"options\":");
        appendOptions(sb, options);
        sb.append(",\"selection\":");
        appendSelection(sb, out);
        sb.append(",\"chosen\":").append(str(out.chosenId));
        sb.append(",\"executed\":").append(str(out.executedId.isEmpty() ? out.chosenId : out.executedId));
        sb.append(",\"authority\":").append(str(out.authority));
        sb.append(",\"architectureHint\":").append(str(out.architectureHint));
        sb.append(",\"authorityReason\":").append(str(out.authorityReason));
        sb.append(",\"causalLine\":").append(str(out.causalLine));
        sb.append(",\"fallbackReason\":").append(str(out.fallbackReason));
        sb.append(",\"vetoSummary\":").append(str(out.vetoSummary));
        sb.append(",\"holdReason\":").append(str(out.holdReason));
        sb.append(",\"localOrderStatus\":").append(str(out.localOrderStatus));
        if (out.incomeFirstEmergency || out.incomeFirstDefendPriority || (out.incomeFirstFallbackReason != null
                && !out.incomeFirstFallbackReason.isEmpty())) {
            sb.append(",\"incomeFirstEmergency\":").append(out.incomeFirstEmergency);
            sb.append(",\"incomeFirstDefendPriority\":").append(out.incomeFirstDefendPriority);
            sb.append(",\"incomeFirstFallbackReason\":").append(str(out.incomeFirstFallbackReason));
        }
        sb.append(",\"ordersSubmitted\":[");
        for (int i = 0; i < out.ordersSubmitted.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(str(out.ordersSubmitted.get(i)));
        }
        sb.append("]");
        sb.append(",\"orderResult\":").append(str(out.orderResult));
        sb.append(",\"latencyMs\":").append(num(out.totalLatencyMs));
        sb.append(",\"architecture\":").append(str(out.architectureSummary));

        // Layer 1 (Single AI Control) outcome.
        sb.append(",\"layer1\":{");
        sb.append("\"layer\":").append(str(LAYER_1));
        sb.append(",\"layerName\":\"Single AI Control\"");
        sb.append(",\"options\":");
        appendOptions(sb, layer1Options == null ? new ArrayList<>() : layer1Options);
        sb.append(",\"selection\":");
        appendSelection(sb, layer1Out == null ? new Outcome() : layer1Out);
        if (layer1Out != null) {
            sb.append(",\"chosen\":").append(str(layer1Out.chosenId));
            sb.append(",\"executed\":").append(str(layer1Out.executedId.isEmpty() ? layer1Out.chosenId : layer1Out.executedId));
            sb.append(",\"authority\":").append(str(layer1Out.authority));
            sb.append(",\"causalLine\":").append(str(layer1Out.causalLine));
            sb.append(",\"fallbackReason\":").append(str(layer1Out.fallbackReason));
            sb.append(",\"vetoSummary\":").append(str(layer1Out.vetoSummary));
            sb.append(",\"holdReason\":").append(str(layer1Out.holdReason));
            sb.append(",\"localOrderStatus\":").append(str(layer1Out.localOrderStatus));
            if (layer1Out.incomeFirstEmergency || layer1Out.incomeFirstDefendPriority
                    || (layer1Out.incomeFirstFallbackReason != null
                    && !layer1Out.incomeFirstFallbackReason.isEmpty())) {
                sb.append(",\"incomeFirstEmergency\":").append(layer1Out.incomeFirstEmergency);
                sb.append(",\"incomeFirstDefendPriority\":").append(layer1Out.incomeFirstDefendPriority);
                sb.append(",\"incomeFirstFallbackReason\":").append(str(layer1Out.incomeFirstFallbackReason));
            }
            sb.append(",\"ordersSubmitted\":[");
            for (int i = 0; i < layer1Out.ordersSubmitted.size(); i++) {
                if (i > 0) sb.append(",");
                sb.append(str(layer1Out.ordersSubmitted.get(i)));
            }
            sb.append("]");
            sb.append(",\"orderResult\":").append(str(layer1Out.orderResult));
            sb.append(",\"latencyMs\":").append(num(layer1Out.totalLatencyMs));
        }
        sb.append("}");
        sb.append(",\"layer2\":{");
        sb.append("\"layer\":").append(str(LAYER_2));
        sb.append(",\"layerName\":\"Team Commander\"");
        sb.append(",\"chosen\":").append(str(out.chosenId));
        sb.append(",\"executed\":").append(str(out.executedId.isEmpty() ? out.chosenId : out.executedId));
        sb.append(",\"latencyMs\":").append(num(out.totalLatencyMs));
        sb.append("}");
        sb.append("}\n");
        try {
            writer.write(sb.toString());
            writer.flush();
        } catch (IOException e) {
            enabled = false;
            error = String.valueOf(e);
        }
    }

    private static void appendOptions(StringBuilder sb, List<DecisionOption> options) {
        sb.append("[");
        for (int i = 0; i < options.size(); i++) {
            if (i > 0) sb.append(",");
            curve(sb, options.get(i));
        }
        sb.append("]");
    }

    private static void appendSelection(StringBuilder sb, Outcome out) {
        sb.append("{");
        sb.append("\"mode\":").append(str(out.mode));
        sb.append(",\"evidence\":").append(str(out.evidence));
        sb.append(",\"rulesChoice\":").append(str(out.rulesChoice));
        sb.append(",\"authority\":").append(str(out.authority));
        sb.append(",\"architectureHint\":").append(str(out.architectureHint));
        sb.append(",\"authorityReason\":").append(str(out.authorityReason));
        sb.append(",\"holdReason\":").append(str(out.holdReason));
        sb.append(",\"localOrderStatus\":").append(str(out.localOrderStatus));
        sb.append(",\"utilityScore\":").append(num(out.utilityScore));
        sb.append(",\"factorBreakdown\":").append(str(out.factorBreakdown));
        sb.append(",\"hardFeasible\":").append(out.hardFeasible);
        sb.append(",\"hardReason\":").append(str(out.hardReason));
        sb.append(",\"momentumMultiplier\":").append(num(out.momentumMultiplier));
        sb.append(",\"momentumBonus\":").append(num(out.momentumBonus));
        sb.append(",\"switchMargin\":").append(num(out.switchMargin));
        sb.append(",\"legalOptions\":").append(out.legalOptions);
        sb.append("}");
    }

    public synchronized void close() {
        try {
            if (writer != null) {
                writer.flush();
                writer.close();
            }
        } catch (Throwable ignored) {
        }
        try {
            if (architectureWriter != null) {
                architectureWriter.flush();
                architectureWriter.close();
            }
        } catch (Throwable ignored) {
        }
        writer = null;
        architectureWriter = null;
    }

    private static String ownUnits(ObservationSnapshot snap) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (UnitRuntimeState u : snap.own) {
            String k = u.getTypeId() + (u.isBuilding() ? ":building" : "");
            Integer prev = counts.get(k);
            counts.put(k, prev == null ? 1 : prev + 1);
        }
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            if (!first) sb.append(",");
            first = false;
            String type = e.getKey();
            boolean building = type.endsWith(":building");
            if (building) type = type.substring(0, type.length() - ":building".length());
            sb.append("{\"type\":").append(str(type)).append(",\"building\":").append(building)
                    .append(",\"count\":").append(e.getValue()).append("}");
        }
        return sb.append("]").toString();
    }

    private static String visibleEnemies(ObservationSnapshot snap) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < snap.visibleEnemies.size(); i++) {
            UnitRuntimeState u = snap.visibleEnemies.get(i);
            if (i > 0) sb.append(",");
            ContactTrack t = snap.tracker.tracksGet(u.getRef().getInstanceId());
            sb.append("{\"id\":").append(u.getRef().getInstanceId());
            sb.append(",\"type\":").append(str(u.getTypeId()));
            sb.append(",\"pos\":").append(point(u.getPosition().getX(), u.getPosition().getY()));
            sb.append(",\"hp\":").append(num(u.getHealth()));
            sb.append(",\"maxHp\":").append(num(u.getMaxHealth()));
            sb.append(",\"building\":").append(u.isBuilding());
            sb.append(",\"ageTicks\":0");
            sb.append(",\"confidence\":1.0");
            sb.append(",\"trend\":").append(str(t == null ? "stationary" : t.trend(snap.tick)));
            sb.append("}");
        }
        return sb.append("]").toString();
    }

    private static String tracks(ObservationSnapshot snap) {
        StringBuilder sb = new StringBuilder("[");
        List<ContactTrack> all = snap.tracker.all();
        for (int i = 0; i < all.size(); i++) {
            ContactTrack t = all.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"id\":").append(t.id);
            sb.append(",\"type\":").append(str(t.typeId));
            sb.append(",\"pos\":").append(point(t.x, t.y));
            sb.append(",\"visible\":").append(t.visible);
            sb.append(",\"ageTicks\":").append(t.ageTicks(snap.tick));
            sb.append(",\"confidence\":").append(num(t.confidence));
            sb.append(",\"seenCount\":").append(t.seenCount);
            sb.append(",\"building\":").append(t.isBuilding);
            sb.append(",\"movement\":").append(str(t.movement));
            sb.append(",\"trend\":").append(str(t.trend(snap.tick)));
            sb.append("}");
        }
        return sb.append("]").toString();
    }

    private static String pools(ObservationSnapshot snap) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < snap.knownPools.size(); i++) {
            ObservationSnapshot.PoolInfo p = snap.knownPools.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"pos\":").append(point(p.x, p.y));
            sb.append(",\"claimed\":").append(p.claimed);
            sb.append(",\"distanceToBase\":").append(num(p.distanceToBase));
            sb.append("}");
        }
        return sb.append("]").toString();
    }

    private static String counters(ObservationSnapshot snap) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        if (snap.counterPicksByEnemyType != null) {
            for (Map.Entry<String, List<CounterMatrix.Pick>> e : snap.counterPicksByEnemyType.entrySet()) {
                if (!first) sb.append(",");
                first = false;
                sb.append(str(e.getKey())).append(":[");
                List<CounterMatrix.Pick> picks = e.getValue();
                for (int i = 0; i < picks.size(); i++) {
                    if (i > 0) sb.append(",");
                    CounterMatrix.Pick p = picks.get(i);
                    sb.append("{\"type\":").append(str(p.typeId)).append(",\"score\":").append(num(p.score)).append("}");
                }
                sb.append("]");
            }
        }
        return sb.append("}").toString();
    }

    private static void curve(StringBuilder sb, DecisionOption o) {
        sb.append("{\"id\":").append(str(o.id));
        sb.append(",\"kind\":").append(str(o.kind));
        sb.append(",\"summary\":").append(str(o.summary));
        sb.append(",\"hypothesis\":").append(str(o.hypothesis));
        sb.append(",\"cost\":").append(num(o.cost));
        sb.append(",\"targetTypeId\":").append(o.targetTypeId == null ? "null" : str(o.targetTypeId));
        sb.append(",\"productionRole\":").append(str(o.productionRole == null ? "" : o.productionRole));
        sb.append(",\"localOrderOdds\":").append(o.localOrderOdds == null ? "null" : num(o.localOrderOdds));
        sb.append(",\"localPowerRatio\":").append(o.localPowerRatio == null ? "null" : num(o.localPowerRatio));
        sb.append(",\"localOwnPower\":").append(o.localOwnPower == null ? "null" : num(o.localOwnPower));
        sb.append(",\"localEnemyPower\":").append(o.localEnemyPower == null ? "null" : num(o.localEnemyPower));
        sb.append(",\"localOrderTargetTypeId\":").append(o.localOrderTargetTypeId == null
                ? "null" : str(o.localOrderTargetTypeId));
        sb.append(",\"localOrderUnits\":").append(o.localOrderUnits == null
                ? "null" : String.valueOf(o.localOrderUnits));
        sb.append(",\"localOrderStatus\":").append(o.localOrderStatus == null
                ? "null" : str(o.localOrderStatus));
        sb.append(",\"holdReason\":").append(o.holdReason == null
                ? "null" : str(o.holdReason));
        sb.append(",\"resourceCost\":").append(currencyMap(o.resourceCost));
        sb.append(",\"reserveCost\":").append(currencyMap(o.reserveCost));
        sb.append(",\"economyQuality\":").append(o.economyQuality < 0 ? "null" : num(o.economyQuality));
        sb.append(",\"economyDeferred\":").append(o.economyDeferred);
        sb.append(",\"economyDeferReason\":").append(str(o.economyDeferReason == null ? "" : o.economyDeferReason));
        sb.append(",\"actionId\":").append(o.action == null ? "null" : str(o.action.getActionId()));
        sb.append(",\"actionType\":").append(o.action == null || o.action.getActionType() == null
                ? "null" : str(o.action.getActionType()));
        sb.append(",\"units\":").append(o.unitIds.size());
        if (o.targetX != null && o.targetY != null) {
            sb.append(",\"target\":").append(point(o.targetX, o.targetY));
        } else {
            sb.append(",\"target\":null");
        }
        sb.append(",\"feasible\":").append(o.feasible);
        sb.append(",\"infeasibleReason\":").append(o.infeasibleReason == null ? "null" : str(o.infeasibleReason));
        sb.append(",\"vetoReason\":").append(o.vetoReason == null ? "null" : str(o.vetoReason));
        sb.append(",\"utilityScore\":").append(o.utilityScore == null ? "null" : num(o.utilityScore));
        sb.append(",\"factorBreakdown\":").append(str(o.factorBreakdown == null ? "" : o.factorBreakdown));
        sb.append(",\"hardFeasible\":").append(o.hardFeasible);
        sb.append(",\"hardReason\":").append(str(o.hardReason == null ? "" : o.hardReason));
        sb.append(",\"momentumMultiplier\":").append(o.momentumMultiplier == null
                ? "null" : num(o.momentumMultiplier));
        sb.append(",\"momentumBonus\":").append(o.momentumBonus == null
                ? "null" : num(o.momentumBonus));
        sb.append(",\"switchMargin\":").append(o.switchMargin == null
                ? "null" : num(o.switchMargin));
        if (o.incomeFirstEmergency) sb.append(",\"incomeFirstEmergency\":true");
        sb.append(",\"note\":").append(o.note == null ? "null" : str(o.note));
        sb.append("}");
    }

    public static String str(String s) {
        if (s == null) return "null";
        StringBuilder sb = new StringBuilder(s.length() + 2);
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) sb.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
                    else sb.append(c);
            }
        }
        sb.append('"');
        return sb.toString();
    }

    public static String num(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return "null";
        return String.format(Locale.ROOT, "%.4f", v);
    }

    private static String point(float x, float y) {
        return "{\"x\":" + num(x) + ",\"y\":" + num(y) + "}";
    }

    private static String currencyMap(Map<String, Double> values) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        if (values != null) {
            for (Map.Entry<String, Double> e : values.entrySet()) {
                if (e.getKey() == null) continue;
                if (!first) sb.append(",");
                first = false;
                sb.append(str(e.getKey())).append(":").append(num(e.getValue() == null ? 0.0 : e.getValue()));
            }
        }
        return sb.append("}").toString();
    }

    private static void appendStrings(StringBuilder sb, List<String> values) {
        sb.append("[");
        if (values != null) {
            for (int i = 0; i < values.size(); i++) {
                if (i > 0) sb.append(",");
                sb.append(str(values.get(i)));
            }
        }
        sb.append("]");
    }
}
