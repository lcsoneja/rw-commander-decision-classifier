package rwcommander;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Per-match counters used for the journal summary and the post-game performance report. */
public final class MatchStats {
    public final String matchId;
    public long startTick;
    public long lastTick;
    public long startWallMs;
    public int decisions;
    public int onnxDecisions;
    public int rulesOnlyDecisions;
    public int fallbackErrorDecisions;
    public int abstainedDecisions;
    public int classifierDecidedDecisions; // ONNX and not abstained: the classifier's pick was used
    public int classifierChangedRules;     // classifier's pick differed from the deterministic rules pick
    public int classifierMatchedRules;     // classifier's pick matched the deterministic rules pick
    public final List<String> classifierChangeLog = new ArrayList<>();
    public final List<Double> latenciesMs = new ArrayList<>();
    public final List<Double> classifierLatenciesMs = new ArrayList<>();
    public final List<String> recentDecisions = new ArrayList<>();

    // Layer 1: single AI enemy control
    public int layer1Decisions;
    public int layer1OnnxDecisions;
    public int layer1RulesOnlyDecisions;
    public int layer1FallbackErrorDecisions;
    public int layer1AbstainedDecisions;
    public int layer1ClassifierDecidedDecisions;
    public int layer1ClassifierChangedRules;
    public int layer1ClassifierMatchedRules;
    public final List<String> layer1ClassifierChangeLog = new ArrayList<>();
    public final List<Double> layer1LatenciesMs = new ArrayList<>();
    public final List<Double> layer1ClassifierLatenciesMs = new ArrayList<>();
    public final List<String> layer1RecentDecisions = new ArrayList<>();
    public final Map<String, Integer> layer1BundleCounts = new LinkedHashMap<>();
    public int layer1OrdersSubmitted;
    public int layer1OrdersFailed;
    public int layer1OrdersVetoedAtSubmit;
    public String lastLayer1Chosen = "";

    // Enemy movement monitor (fog-legal visible enemies only)
    public int enemySamples;
    public int enemyObserved;
    public int enemyMovingSamples;
    public int enemyContinuesCount;
    public int enemyStoppedCount;
    public int enemyDirectionChanges;
    public int enemyLostCount;
    public String enemyLogPath = "";
    public String lastEnemyLine = "";

    public final Map<String, Integer> vetoReasons = new LinkedHashMap<>();
    public final Map<String, Integer> bundleCounts = new LinkedHashMap<>();
    public int postureChanges;
    public final List<String> postureChangeLog = new ArrayList<>();
    public int maxRawVisibleDrop;
    public int staleTrackDecisions;
    public float lowestConfidenceActed = -1f;
    public int errors;
    public String lastError = "";
    public int ordersSubmitted;
    public int ordersFailed;
    public int ordersVetoedAtSubmit;
    public int basesBuilt;
    public int basesLost;
    public int unitsProduced;
    public int unitsLost;
    public int controlOrdersSubmitted;
    public int controlOrdersFailed;
    public int blockedUnreachableBuilds;
    public int domainRedirectCount;
    public double idleCombatUnitRatio;
    public boolean catastrophicAoeThreat;
    public boolean finished;
    public String lastSummary = "";
    public String lastChosen = "";
    public int lastRawEnemies;
    public int lastVisibleEnemies;
    public int lastRemembered;
    public double lastCredits;
    public double lastEnemyPower;
    public double lastOwnPower;
    public int lastOwnUnits;

    public MatchStats(String matchId) {
        this.matchId = matchId;
    }

    public void recordVeto(String reason) {
        if (reason == null || reason.isEmpty()) return;
        String key = reason;
        int paren = key.indexOf('(');
        if (paren > 0) key = key.substring(0, paren).trim();
        Integer prev = vetoReasons.get(key);
        vetoReasons.put(key, prev == null ? 1 : prev + 1);
    }

    public void recordBundle(String id) {
        Integer prev = bundleCounts.get(id);
        bundleCounts.put(id, prev == null ? 1 : prev + 1);
    }

    public void recordError(String message) {
        errors++;
        lastError = message == null ? "unknown error" : message;
    }

    public void recordRecent(String line, int max) {
        recentDecisions.add(line);
        while (recentDecisions.size() > Math.max(1, max)) recentDecisions.remove(0);
    }

    public void recordLayer1Bundle(String id) {
        Integer prev = layer1BundleCounts.get(id);
        layer1BundleCounts.put(id, prev == null ? 1 : prev + 1);
    }

    public void recordLayer1Recent(String line, int max) {
        layer1RecentDecisions.add(line);
        while (layer1RecentDecisions.size() > Math.max(1, max)) layer1RecentDecisions.remove(0);
    }
}
