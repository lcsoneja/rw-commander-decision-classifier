/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  io.github.rwx.mod.api.UnitRuntimeState
 */
package rwcommander;

import io.github.rwx.mod.api.UnitRuntimeState;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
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
import rwcommander.CommanderConfig;
import rwcommander.ContactTrack;
import rwcommander.CounterMatrix;
import rwcommander.DecisionOption;
import rwcommander.ObservationSnapshot;
import rwcommander.engine.Layer1Decision;
import rwcommander.engine.Layer2Decision;

public final class DecisionJournal {
    public static final String LAYER_1 = "layer1-single-ai";
    public static final String LAYER_2 = "layer2-team-commander";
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

    public DecisionJournal(String string, String string2) {
        File file = new File(string);
        if (!file.exists()) {
            file.mkdirs();
        }
        this.file = new File(file, "commander-" + string2 + ".jsonl");
        this.architectureFile = new File(file, "architecture-" + string2 + ".jsonl");
    }

    private boolean ensureOpen() {
        if (this.opened) {
            return this.enabled;
        }
        this.opened = true;
        try {
            this.writer = new OutputStreamWriter((OutputStream)new FileOutputStream(this.file, true), StandardCharsets.UTF_8);
            this.enabled = true;
        }
        catch (Throwable throwable) {
            this.enabled = false;
            this.error = String.valueOf(throwable);
        }
        return this.enabled;
    }

    public File file() {
        return this.file;
    }

    public File architectureFile() {
        return this.architectureFile;
    }

    public synchronized void appendArchitecture(long l, String string, int n, boolean bl, Layer2Decision layer2Decision, Layer1Decision layer1Decision, double d, String string2, String string3, List<String> list, String string4) {
        if (!this.ensureArchitectureOpen()) {
            return;
        }
        ++this.architectureSeq;
        StringBuilder stringBuilder = new StringBuilder(1024);
        stringBuilder.append("{\"record\":\"architecture\"");
        stringBuilder.append(",\"seq\":").append(this.architectureSeq);
        stringBuilder.append(",\"tick\":").append(l);
        stringBuilder.append(",\"matchId\":").append(DecisionJournal.str(string));
        stringBuilder.append(",\"team\":").append(n);
        stringBuilder.append(",\"ts\":").append(DecisionJournal.str(new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", Locale.ROOT).format(new Date())));
        stringBuilder.append(",\"baseUnderAttack\":").append(bl);
        stringBuilder.append(",\"stalematePressure\":").append(DecisionJournal.num(d));
        stringBuilder.append(",\"modelStatus\":").append(DecisionJournal.str(string2 == null ? "" : string2));
        stringBuilder.append(",\"mapPath\":").append(DecisionJournal.str(string3 == null ? "" : string3));
        stringBuilder.append(",\"layer2\":");
        if (layer2Decision == null) {
            stringBuilder.append("null");
        } else {
            stringBuilder.append("{");
            stringBuilder.append("\"ran\":").append(layer2Decision.ran);
            stringBuilder.append(",\"tick\":").append(layer2Decision.tick);
            stringBuilder.append(",\"emergency\":").append(layer2Decision.emergency);
            stringBuilder.append(",\"emergencyReason\":").append(DecisionJournal.str(layer2Decision.emergencyReason == null ? "" : layer2Decision.emergencyReason));
            if (layer2Decision.directive != null) {
                stringBuilder.append(",\"directive\":").append(DecisionJournal.str(layer2Decision.directive.directive));
                stringBuilder.append(",\"priority\":").append(DecisionJournal.num(layer2Decision.directive.priority));
                stringBuilder.append(",\"confidence\":").append(DecisionJournal.num(layer2Decision.directive.confidence));
                stringBuilder.append(",\"mode\":").append(DecisionJournal.str(layer2Decision.directive.mode));
                stringBuilder.append(",\"evidence\":").append(DecisionJournal.str(layer2Decision.directive.evidence));
                stringBuilder.append(",\"suggestedOptionId\":").append(DecisionJournal.str(layer2Decision.directive.suggestedOptionId));
            } else {
                stringBuilder.append(",\"directive\":null");
            }
            if (layer2Decision.focus != null) {
                stringBuilder.append(",\"focus\":").append(DecisionJournal.str(layer2Decision.focus.focus));
                stringBuilder.append(",\"focusMode\":").append(DecisionJournal.str(layer2Decision.focus.mode));
                stringBuilder.append(",\"targetTypeId\":").append(DecisionJournal.str(layer2Decision.focus.targetTypeId));
                stringBuilder.append(",\"hasTarget\":").append(layer2Decision.focus.hasTarget);
                stringBuilder.append(",\"targetX\":").append(DecisionJournal.num(layer2Decision.focus.targetX));
                stringBuilder.append(",\"targetY\":").append(DecisionJournal.num(layer2Decision.focus.targetY));
                if (layer2Decision.directive == null || layer2Decision.focus.evidence == null || !layer2Decision.focus.evidence.equals(layer2Decision.directive.evidence)) {
                    stringBuilder.append(",\"focusEvidence\":").append(DecisionJournal.str(layer2Decision.focus.evidence));
                }
            } else {
                stringBuilder.append(",\"focus\":null");
            }
            stringBuilder.append("}");
        }
        stringBuilder.append(",\"layer1\":");
        if (layer1Decision == null) {
            stringBuilder.append("null");
        } else {
            stringBuilder.append("{");
            stringBuilder.append("\"ran\":").append(layer1Decision.ran);
            stringBuilder.append(",\"tick\":").append(layer1Decision.tick);
            stringBuilder.append(",\"emergency\":").append(layer1Decision.emergency);
            stringBuilder.append(",\"emergencyReason\":").append(DecisionJournal.str(layer1Decision.emergencyReason == null ? "" : layer1Decision.emergencyReason));
            stringBuilder.append(",\"layer2Focus\":").append(DecisionJournal.str(layer1Decision.layer2Focus));
            if (layer1Decision.focus != null) {
                stringBuilder.append(",\"focus\":").append(DecisionJournal.str(layer1Decision.focus.focus));
                stringBuilder.append(",\"priority\":").append(DecisionJournal.num(layer1Decision.focus.priority));
                stringBuilder.append(",\"confidence\":").append(DecisionJournal.num(layer1Decision.focus.confidence));
                stringBuilder.append(",\"mode\":").append(DecisionJournal.str(layer1Decision.focus.mode));
                stringBuilder.append(",\"targetTypeId\":").append(DecisionJournal.str(layer1Decision.focus.targetTypeId));
                stringBuilder.append(",\"hasTarget\":").append(layer1Decision.focus.hasTarget);
                stringBuilder.append(",\"targetX\":").append(DecisionJournal.num(layer1Decision.focus.targetX));
                stringBuilder.append(",\"targetY\":").append(DecisionJournal.num(layer1Decision.focus.targetY));
                stringBuilder.append(",\"evidence\":").append(DecisionJournal.str(layer1Decision.focus.evidence));
                stringBuilder.append(",\"suggestedOptionId\":").append(DecisionJournal.str(layer1Decision.focus.suggestedOptionId));
            } else {
                stringBuilder.append(",\"focus\":null");
            }
            stringBuilder.append("}");
        }
        stringBuilder.append(",\"teamShare\":").append(DecisionJournal.str(string4 == null ? "" : string4));
        stringBuilder.append(",\"events\":");
        ArrayList<String> arrayList = new ArrayList<String>();
        if (layer2Decision != null && layer2Decision.ran) {
            arrayList.add("Layer 2 Team Strategy -> [" + (String)(layer2Decision.emergency ? "EMERGENCY:" + layer2Decision.emergencyReason + " " : "") + (layer2Decision.directive == null ? "none" : layer2Decision.directive.directive) + (String)(layer2Decision.focus == null ? "" : " | focus=" + layer2Decision.focus.focus) + "]");
        }
        if (layer1Decision != null && layer1Decision.ran) {
            arrayList.add("Layer 1 Individual AI -> [" + (String)(layer1Decision.emergency ? "EMERGENCY:" + layer1Decision.emergencyReason + " " : "") + (layer1Decision.focus == null ? "none" : layer1Decision.focus.focus) + (String)(layer1Decision.layer2Focus == null || layer1Decision.layer2Focus.isEmpty() ? "" : " | Team=" + layer1Decision.layer2Focus) + "]");
        }
        if (list != null) {
            for (String string5 : list) {
                if (string5 == null || string5.startsWith("Layer 2 Team Strategy -> ") || string5.startsWith("Layer 1 Individual AI -> ")) continue;
                arrayList.add(string5);
            }
        }
        DecisionJournal.appendStrings(stringBuilder, arrayList);
        stringBuilder.append("}\n");
        try {
            this.architectureWriter.write(stringBuilder.toString());
            this.architectureWriter.flush();
        }
        catch (IOException iOException) {
            this.error = String.valueOf(iOException);
            try {
                this.architectureWriter.close();
            }
            catch (Throwable throwable) {
                // empty catch block
            }
            this.architectureWriter = null;
        }
    }

    public synchronized void appendAdaptiveRecord(String string) {
        if (!this.ensureArchitectureOpen()) {
            return;
        }
        try {
            this.architectureWriter.write(string);
            this.architectureWriter.write("\n");
            this.architectureWriter.flush();
        }
        catch (IOException iOException) {
            this.error = String.valueOf(iOException);
            try {
                this.architectureWriter.close();
            }
            catch (Throwable throwable) {
                // empty catch block
            }
            this.architectureWriter = null;
        }
    }

    private boolean ensureArchitectureOpen() {
        if (this.architectureOpened) {
            return this.architectureWriter != null;
        }
        this.architectureOpened = true;
        try {
            this.architectureWriter = new OutputStreamWriter((OutputStream)new FileOutputStream(this.architectureFile, true), StandardCharsets.UTF_8);
            return true;
        }
        catch (Throwable throwable) {
            this.error = String.valueOf(throwable);
            return false;
        }
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public String error() {
        return this.error;
    }

    public synchronized void append(ObservationSnapshot observationSnapshot, List<DecisionOption> list, Outcome outcome, List<DecisionOption> arrayList, Outcome outcome2, CommanderConfig commanderConfig) {
        int n;
        if (!this.ensureOpen()) {
            return;
        }
        ++this.seq;
        StringBuilder stringBuilder = new StringBuilder(3072);
        stringBuilder.append("{");
        stringBuilder.append("\"seq\":").append(this.seq);
        stringBuilder.append(",\"tick\":").append(observationSnapshot.tick);
        stringBuilder.append(",\"matchId\":").append(DecisionJournal.str(observationSnapshot.matchId));
        stringBuilder.append(",\"team\":").append(observationSnapshot.targetTeam);
        stringBuilder.append(",\"ts\":").append(DecisionJournal.str(new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", Locale.ROOT).format(new Date())));
        stringBuilder.append(",\"trigger\":").append(DecisionJournal.str(outcome.trigger));
        stringBuilder.append(",\"baseUnderAttack\":").append(outcome.baseUnderAttack);
        stringBuilder.append(",\"layers\":[\"").append(LAYER_1).append("\",\"").append(LAYER_2).append("\"]");
        stringBuilder.append(",\"input\":{");
        stringBuilder.append("\"credits\":").append(DecisionJournal.num(observationSnapshot.credits));
        stringBuilder.append(",\"energy\":").append(DecisionJournal.num(observationSnapshot.energy));
        stringBuilder.append(",\"resources\":").append(DecisionJournal.currencyMap(observationSnapshot.balances()));
        stringBuilder.append(",\"production\":").append(DecisionJournal.currencyMap(observationSnapshot.production));
        stringBuilder.append(",\"capabilities\":{\"builder\":").append(observationSnapshot.hasBuilderCapability()).append(",\"production\":").append(observationSnapshot.hasProductionCapability()).append(",\"income\":").append(observationSnapshot.hasIncomeCapability()).append("}");
        stringBuilder.append(",\"warnings\":");
        DecisionJournal.appendStrings(stringBuilder, observationSnapshot.warnings);
        stringBuilder.append(",\"incomePerMin\":").append(DecisionJournal.num(observationSnapshot.incomePerMin));
        stringBuilder.append(",\"base\":").append(DecisionJournal.point(observationSnapshot.baseX, observationSnapshot.baseY));
        stringBuilder.append(",\"ownUnits\":");
        stringBuilder.append(DecisionJournal.ownUnits(observationSnapshot));
        double ownPower = observationSnapshot.ownCombatPower();
        double enemyMobilePower = observationSnapshot.visibleEnemyMobilePower();
        double enemyStaticPower = observationSnapshot.visibleEnemyStaticPower();
        double attackPowerRatio = commanderConfig == null ? 0.75 : commanderConfig.attackPowerRatio;
        double ownToEnemyMobileRatio = enemyMobilePower <= 1.0E-9
                ? (ownPower > 1.0E-9 ? 999.0 : 0.0) : ownPower / enemyMobilePower;
        stringBuilder.append(",\"ownPower\":").append(DecisionJournal.num(ownPower));
        stringBuilder.append(",\"visibleEnemyPower\":").append(DecisionJournal.num(observationSnapshot.visibleEnemyPower()));
        stringBuilder.append(",\"visibleEnemyMobilePower\":").append(DecisionJournal.num(enemyMobilePower));
        stringBuilder.append(",\"visibleEnemyStaticPower\":").append(DecisionJournal.num(enemyStaticPower));
        stringBuilder.append(",\"attackPowerRatio\":").append(DecisionJournal.num(attackPowerRatio));
        stringBuilder.append(",\"attackPowerThreshold\":").append(DecisionJournal.num(enemyMobilePower * attackPowerRatio));
        stringBuilder.append(",\"ownToEnemyMobilePowerRatio\":").append(DecisionJournal.num(ownToEnemyMobileRatio));
        stringBuilder.append(",\"enemiesVisible\":");
        stringBuilder.append(DecisionJournal.visibleEnemies(observationSnapshot));
        stringBuilder.append(",\"tracks\":");
        stringBuilder.append(DecisionJournal.tracks(observationSnapshot));
        stringBuilder.append(",\"exploredPools\":");
        stringBuilder.append(DecisionJournal.pools(observationSnapshot));
        stringBuilder.append(",\"fogAudit\":{");
        stringBuilder.append("\"rawEnemies\":").append(observationSnapshot.auditRawEnemies);
        stringBuilder.append(",\"visibleEnemies\":").append(observationSnapshot.auditVisibleEnemies);
        stringBuilder.append(",\"remembered\":").append(observationSnapshot.auditRemembered);
        stringBuilder.append(",\"rawPools\":").append(observationSnapshot.auditRawPools);
        stringBuilder.append(",\"knownPools\":").append(observationSnapshot.auditKnownPools);
        stringBuilder.append(",\"note\":").append(DecisionJournal.str(observationSnapshot.fogNote));
        stringBuilder.append("}");
        stringBuilder.append(",\"summary\":").append(DecisionJournal.str(observationSnapshot.summaryText == null ? "" : observationSnapshot.summaryText));
        stringBuilder.append(",\"summaryWords\":").append(observationSnapshot.summaryWords);
        stringBuilder.append(",\"counters\":");
        stringBuilder.append(DecisionJournal.counters(observationSnapshot));
        stringBuilder.append("}");
        stringBuilder.append(",\"options\":");
        DecisionJournal.appendOptions(stringBuilder, list);
        stringBuilder.append(",\"selection\":");
        DecisionJournal.appendSelection(stringBuilder, outcome);
        stringBuilder.append(",\"chosen\":").append(DecisionJournal.str(outcome.chosenId));
        stringBuilder.append(",\"executed\":").append(DecisionJournal.str(outcome.executedId.isEmpty() ? outcome.chosenId : outcome.executedId));
        stringBuilder.append(",\"authority\":").append(DecisionJournal.str(outcome.authority));
        stringBuilder.append(",\"architectureHint\":").append(DecisionJournal.str(outcome.architectureHint));
        stringBuilder.append(",\"authorityReason\":").append(DecisionJournal.str(outcome.authorityReason));
        stringBuilder.append(",\"fallbackReason\":").append(DecisionJournal.str(outcome.fallbackReason));
        stringBuilder.append(",\"vetoSummary\":").append(DecisionJournal.str(outcome.vetoSummary));
        stringBuilder.append(",\"ordersSubmitted\":[");
        for (n = 0; n < outcome.ordersSubmitted.size(); ++n) {
            if (n > 0) {
                stringBuilder.append(",");
            }
            stringBuilder.append(DecisionJournal.str(outcome.ordersSubmitted.get(n)));
        }
        stringBuilder.append("]");
        stringBuilder.append(",\"orderResult\":").append(DecisionJournal.str(outcome.orderResult));
        stringBuilder.append(",\"latencyMs\":").append(DecisionJournal.num(outcome.totalLatencyMs));
        stringBuilder.append(",\"architecture\":").append(DecisionJournal.str(outcome.architectureSummary));
        stringBuilder.append(",\"layer1\":{");
        stringBuilder.append("\"layer\":").append(DecisionJournal.str(LAYER_1));
        stringBuilder.append(",\"layerName\":\"Single AI Control\"");
        stringBuilder.append(",\"options\":");
        DecisionJournal.appendOptions(stringBuilder, arrayList == null ? new ArrayList() : arrayList);
        stringBuilder.append(",\"selection\":");
        DecisionJournal.appendSelection(stringBuilder, outcome2 == null ? new Outcome() : outcome2);
        if (outcome2 != null) {
            stringBuilder.append(",\"chosen\":").append(DecisionJournal.str(outcome2.chosenId));
            stringBuilder.append(",\"executed\":").append(DecisionJournal.str(outcome2.executedId.isEmpty() ? outcome2.chosenId : outcome2.executedId));
            stringBuilder.append(",\"authority\":").append(DecisionJournal.str(outcome2.authority));
            stringBuilder.append(",\"fallbackReason\":").append(DecisionJournal.str(outcome2.fallbackReason));
            stringBuilder.append(",\"vetoSummary\":").append(DecisionJournal.str(outcome2.vetoSummary));
            stringBuilder.append(",\"ordersSubmitted\":[");
            for (n = 0; n < outcome2.ordersSubmitted.size(); ++n) {
                if (n > 0) {
                    stringBuilder.append(",");
                }
                stringBuilder.append(DecisionJournal.str(outcome2.ordersSubmitted.get(n)));
            }
            stringBuilder.append("]");
            stringBuilder.append(",\"orderResult\":").append(DecisionJournal.str(outcome2.orderResult));
            stringBuilder.append(",\"latencyMs\":").append(DecisionJournal.num(outcome2.totalLatencyMs));
        }
        stringBuilder.append("}");
        stringBuilder.append(",\"layer2\":{");
        stringBuilder.append("\"layer\":").append(DecisionJournal.str(LAYER_2));
        stringBuilder.append(",\"layerName\":\"Team Commander\"");
        stringBuilder.append(",\"chosen\":").append(DecisionJournal.str(outcome.chosenId));
        stringBuilder.append(",\"executed\":").append(DecisionJournal.str(outcome.executedId.isEmpty() ? outcome.chosenId : outcome.executedId));
        stringBuilder.append(",\"latencyMs\":").append(DecisionJournal.num(outcome.totalLatencyMs));
        stringBuilder.append("}");
        stringBuilder.append("}\n");
        try {
            this.writer.write(stringBuilder.toString());
            this.writer.flush();
        }
        catch (IOException iOException) {
            this.enabled = false;
            this.error = String.valueOf(iOException);
        }
    }

    private static void appendOptions(StringBuilder stringBuilder, List<DecisionOption> list) {
        stringBuilder.append("[");
        for (int i = 0; i < list.size(); ++i) {
            if (i > 0) {
                stringBuilder.append(",");
            }
            DecisionJournal.curve(stringBuilder, list.get(i));
        }
        stringBuilder.append("]");
    }

    private static void appendSelection(StringBuilder stringBuilder, Outcome outcome) {
        stringBuilder.append("{");
        stringBuilder.append("\"mode\":").append(DecisionJournal.str(outcome.mode));
        stringBuilder.append(",\"evidence\":").append(DecisionJournal.str(outcome.evidence));
        stringBuilder.append(",\"rulesChoice\":").append(DecisionJournal.str(outcome.rulesChoice));
        stringBuilder.append(",\"authority\":").append(DecisionJournal.str(outcome.authority));
        stringBuilder.append(",\"architectureHint\":").append(DecisionJournal.str(outcome.architectureHint));
        stringBuilder.append(",\"authorityReason\":").append(DecisionJournal.str(outcome.authorityReason));
        stringBuilder.append(",\"legalOptions\":").append(outcome.legalOptions);
        stringBuilder.append("}");
    }

    public synchronized void close() {
        try {
            if (this.writer != null) {
                this.writer.flush();
                this.writer.close();
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        try {
            if (this.architectureWriter != null) {
                this.architectureWriter.flush();
                this.architectureWriter.close();
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        this.writer = null;
        this.architectureWriter = null;
    }

    private static String ownUnits(ObservationSnapshot observationSnapshot) {
        LinkedHashMap<Object, Integer> linkedHashMap = new LinkedHashMap<Object, Integer>();
        for (UnitRuntimeState unitRuntimeState : observationSnapshot.own) {
            String string = unitRuntimeState.getTypeId() + (unitRuntimeState.isBuilding() ? ":building" : "");
            Integer object = (Integer)linkedHashMap.get(string);
            linkedHashMap.put(string, object == null ? 1 : object + 1);
        }
        StringBuilder stringBuilder = new StringBuilder("[");
        boolean bl = true;
        for (Map.Entry entry : linkedHashMap.entrySet()) {
            if (!bl) {
                stringBuilder.append(",");
            }
            bl = false;
            String string = (String)entry.getKey();
            boolean bl2 = string.endsWith(":building");
            if (bl2) {
                string = string.substring(0, string.length() - ":building".length());
            }
            stringBuilder.append("{\"type\":").append(DecisionJournal.str(string)).append(",\"building\":").append(bl2).append(",\"count\":").append(entry.getValue()).append("}");
        }
        return stringBuilder.append("]").toString();
    }

    private static String visibleEnemies(ObservationSnapshot observationSnapshot) {
        StringBuilder stringBuilder = new StringBuilder("[");
        for (int i = 0; i < observationSnapshot.visibleEnemies.size(); ++i) {
            UnitRuntimeState unitRuntimeState = observationSnapshot.visibleEnemies.get(i);
            if (i > 0) {
                stringBuilder.append(",");
            }
            ContactTrack contactTrack = observationSnapshot.tracker.tracksGet(unitRuntimeState.getRef().getInstanceId());
            stringBuilder.append("{\"id\":").append(unitRuntimeState.getRef().getInstanceId());
            stringBuilder.append(",\"type\":").append(DecisionJournal.str(unitRuntimeState.getTypeId()));
            stringBuilder.append(",\"pos\":").append(DecisionJournal.point(unitRuntimeState.getPosition().getX(), unitRuntimeState.getPosition().getY()));
            stringBuilder.append(",\"hp\":").append(DecisionJournal.num(unitRuntimeState.getHealth()));
            stringBuilder.append(",\"maxHp\":").append(DecisionJournal.num(unitRuntimeState.getMaxHealth()));
            stringBuilder.append(",\"building\":").append(unitRuntimeState.isBuilding());
            stringBuilder.append(",\"ageTicks\":0");
            stringBuilder.append(",\"confidence\":1.0");
            stringBuilder.append(",\"trend\":").append(DecisionJournal.str(contactTrack == null ? "stationary" : contactTrack.trend(observationSnapshot.tick)));
            stringBuilder.append("}");
        }
        return stringBuilder.append("]").toString();
    }

    private static String tracks(ObservationSnapshot observationSnapshot) {
        StringBuilder stringBuilder = new StringBuilder("[");
        List<ContactTrack> list = observationSnapshot.tracker.all();
        for (int i = 0; i < list.size(); ++i) {
            ContactTrack contactTrack = list.get(i);
            if (i > 0) {
                stringBuilder.append(",");
            }
            stringBuilder.append("{\"id\":").append(contactTrack.id);
            stringBuilder.append(",\"type\":").append(DecisionJournal.str(contactTrack.typeId));
            stringBuilder.append(",\"pos\":").append(DecisionJournal.point(contactTrack.x, contactTrack.y));
            stringBuilder.append(",\"visible\":").append(contactTrack.visible);
            stringBuilder.append(",\"ageTicks\":").append(contactTrack.ageTicks(observationSnapshot.tick));
            stringBuilder.append(",\"confidence\":").append(DecisionJournal.num(contactTrack.confidence));
            stringBuilder.append(",\"seenCount\":").append(contactTrack.seenCount);
            stringBuilder.append(",\"building\":").append(contactTrack.isBuilding);
            stringBuilder.append(",\"movement\":").append(DecisionJournal.str(contactTrack.movement));
            stringBuilder.append(",\"trend\":").append(DecisionJournal.str(contactTrack.trend(observationSnapshot.tick)));
            stringBuilder.append("}");
        }
        return stringBuilder.append("]").toString();
    }

    private static String pools(ObservationSnapshot observationSnapshot) {
        StringBuilder stringBuilder = new StringBuilder("[");
        for (int i = 0; i < observationSnapshot.knownPools.size(); ++i) {
            ObservationSnapshot.PoolInfo poolInfo = observationSnapshot.knownPools.get(i);
            if (i > 0) {
                stringBuilder.append(",");
            }
            stringBuilder.append("{\"pos\":").append(DecisionJournal.point(poolInfo.x, poolInfo.y));
            stringBuilder.append(",\"claimed\":").append(poolInfo.claimed);
            stringBuilder.append(",\"distanceToBase\":").append(DecisionJournal.num(poolInfo.distanceToBase));
            stringBuilder.append("}");
        }
        return stringBuilder.append("]").toString();
    }

    private static String counters(ObservationSnapshot observationSnapshot) {
        StringBuilder stringBuilder = new StringBuilder("{");
        boolean bl = true;
        if (observationSnapshot.counterPicksByEnemyType != null) {
            for (Map.Entry<String, List<CounterMatrix.Pick>> entry : observationSnapshot.counterPicksByEnemyType.entrySet()) {
                if (!bl) {
                    stringBuilder.append(",");
                }
                bl = false;
                stringBuilder.append(DecisionJournal.str(entry.getKey())).append(":[");
                List<CounterMatrix.Pick> list = entry.getValue();
                for (int i = 0; i < list.size(); ++i) {
                    if (i > 0) {
                        stringBuilder.append(",");
                    }
                    CounterMatrix.Pick pick = list.get(i);
                    stringBuilder.append("{\"type\":").append(DecisionJournal.str(pick.typeId)).append(",\"score\":").append(DecisionJournal.num(pick.score)).append("}");
                }
                stringBuilder.append("]");
            }
        }
        return stringBuilder.append("}").toString();
    }

    private static void curve(StringBuilder stringBuilder, DecisionOption decisionOption) {
        stringBuilder.append("{\"id\":").append(DecisionJournal.str(decisionOption.id));
        stringBuilder.append(",\"kind\":").append(DecisionJournal.str(decisionOption.kind));
        stringBuilder.append(",\"summary\":").append(DecisionJournal.str(decisionOption.summary));
        stringBuilder.append(",\"hypothesis\":").append(DecisionJournal.str(decisionOption.hypothesis));
        stringBuilder.append(",\"cost\":").append(DecisionJournal.num(decisionOption.cost));
        stringBuilder.append(",\"targetTypeId\":").append(decisionOption.targetTypeId == null ? "null" : DecisionJournal.str(decisionOption.targetTypeId));
        stringBuilder.append(",\"resourceCost\":").append(DecisionJournal.currencyMap(decisionOption.resourceCost));
        stringBuilder.append(",\"actionId\":").append(decisionOption.action == null ? "null" : DecisionJournal.str(decisionOption.action.getActionId()));
        stringBuilder.append(",\"actionType\":").append(decisionOption.action == null || decisionOption.action.getActionType() == null ? "null" : DecisionJournal.str(decisionOption.action.getActionType()));
        stringBuilder.append(",\"units\":").append(decisionOption.unitIds.size());
        if (decisionOption.targetX != null && decisionOption.targetY != null) {
            stringBuilder.append(",\"target\":").append(DecisionJournal.point(decisionOption.targetX.floatValue(), decisionOption.targetY.floatValue()));
        } else {
            stringBuilder.append(",\"target\":null");
        }
        stringBuilder.append(",\"feasible\":").append(decisionOption.feasible);
        stringBuilder.append(",\"infeasibleReason\":").append(decisionOption.infeasibleReason == null ? "null" : DecisionJournal.str(decisionOption.infeasibleReason));
        stringBuilder.append(",\"vetoReason\":").append(decisionOption.vetoReason == null ? "null" : DecisionJournal.str(decisionOption.vetoReason));
        stringBuilder.append(",\"note\":").append(decisionOption.note == null ? "null" : DecisionJournal.str(decisionOption.note));
        stringBuilder.append("}");
    }

    public static String str(String string) {
        if (string == null) {
            return "null";
        }
        StringBuilder stringBuilder = new StringBuilder(string.length() + 2);
        stringBuilder.append('\"');
        block7: for (int i = 0; i < string.length(); ++i) {
            char c = string.charAt(i);
            switch (c) {
                case '\"': {
                    stringBuilder.append("\\\"");
                    continue block7;
                }
                case '\\': {
                    stringBuilder.append("\\\\");
                    continue block7;
                }
                case '\n': {
                    stringBuilder.append("\\n");
                    continue block7;
                }
                case '\r': {
                    stringBuilder.append("\\r");
                    continue block7;
                }
                case '\t': {
                    stringBuilder.append("\\t");
                    continue block7;
                }
                default: {
                    if (c < ' ') {
                        stringBuilder.append(String.format(Locale.ROOT, "\\u%04x", (int)c));
                        continue block7;
                    }
                    stringBuilder.append(c);
                }
            }
        }
        stringBuilder.append('\"');
        return stringBuilder.toString();
    }

    public static String num(double d) {
        if (Double.isNaN(d) || Double.isInfinite(d)) {
            return "null";
        }
        return String.format(Locale.ROOT, "%.4f", d);
    }

    private static String point(float f, float f2) {
        return "{\"x\":" + DecisionJournal.num(f) + ",\"y\":" + DecisionJournal.num(f2) + "}";
    }

    private static String currencyMap(Map<String, Double> map) {
        StringBuilder stringBuilder = new StringBuilder("{");
        boolean bl = true;
        if (map != null) {
            for (Map.Entry<String, Double> entry : map.entrySet()) {
                if (entry.getKey() == null) continue;
                if (!bl) {
                    stringBuilder.append(",");
                }
                bl = false;
                stringBuilder.append(DecisionJournal.str(entry.getKey())).append(":").append(DecisionJournal.num(entry.getValue() == null ? 0.0 : entry.getValue()));
            }
        }
        return stringBuilder.append("}").toString();
    }

    private static void appendStrings(StringBuilder stringBuilder, List<String> list) {
        stringBuilder.append("[");
        if (list != null) {
            for (int i = 0; i < list.size(); ++i) {
                if (i > 0) {
                    stringBuilder.append(",");
                }
                stringBuilder.append(DecisionJournal.str(list.get(i)));
            }
        }
        stringBuilder.append("]");
    }

    public static final class Outcome {
        public String layer = "layer2-team-commander";
        public String trigger = "timer";
        public boolean baseUnderAttack;
        public String mode = "rules";
        public String evidence = "";
        public String chosenId = "";
        public String rulesChoice = "";
        public int legalOptions;
        public String executedId = "";
        public String authority = "";
        public String architectureHint = "";
        public String authorityReason = "";
        public String fallbackReason = "";
        public String vetoSummary = "";
        public List<String> ordersSubmitted = new ArrayList<String>();
        public String orderResult = "";
        public double totalLatencyMs = -1.0;
        public String architectureSummary = "";
    }
}

