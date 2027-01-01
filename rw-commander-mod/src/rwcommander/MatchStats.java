package rwcommander;

import rwcommander.engine.EconomyQuality;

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
    public int architectureDecisions;
    public int emergencyDecisions;
    public int rulesFallbackDecisions;
    public final List<Double> latenciesMs = new ArrayList<>();
    public final List<String> recentDecisions = new ArrayList<>();

    // Layer 1: single AI enemy control
    public int layer1Decisions;
    public int layer1ArchitectureDecisions;
    public int layer1EmergencyDecisions;
    public int layer1RulesFallbackDecisions;
    public final List<Double> layer1LatenciesMs = new ArrayList<>();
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
    public final Map<String, Integer> layer2HoldReasons = new LinkedHashMap<>();
    public final Map<String, Integer> layer1HoldReasons = new LinkedHashMap<>();
    public int localOrderInsufficientContact;
    public int localOrderInsufficientOdds;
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
    public int sweeperFireCount;
    public int leaseSkippedCount;
    public boolean catastrophicAoeThreat;
    public boolean finished;
    public String lastSummary = "";
    public String lastChosen = "";
    public int lastRawEnemies;
    public int lastVisibleEnemies;
    public int lastRemembered;
    public double lastCredits;
    // Economy quality / reserve policy
    public double economyQualitySum;
    public int economyQualitySamples;
    public double economyQualityMin = Double.MAX_VALUE;
    public double economyQualityMax = -1.0;
    public int economyHealthyDecisions;
    public int economyLowDecisions;
    public int economyCriticalDecisions;
    public int economyDeferredExpansions;
    public int economyDeferredProduction;
    public int incomeFirstTriggerDecisions;
    public int incomeFirstEmergencyDecisions;
    public int incomeFirstDefendPriorityDecisions;
    public int incomeFirstFallbackDecisions;
    public double lastEconomyQuality;
    public String lastEconomyLevel = "";
    public double lastEconomyReserve;
    public double lastEconomySpendable;
    public double lastEconomyIncomeRate;
    public double lastEconomyBurnRate;
    public String lastEconomyDeferReason = "";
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

    public void recordHoldReason(boolean layer1, String reason) {
        if (reason == null || reason.isEmpty()) reason = HoldReason.UNKNOWN;
        Map<String, Integer> target = layer1 ? layer1HoldReasons : layer2HoldReasons;
        Integer prev = target.get(reason);
        target.put(reason, prev == null ? 1 : prev + 1);
    }

    public void recordLocalOrderStatuses(List<DecisionOption> options) {
        if (options == null) return;
        boolean contact = false;
        boolean odds = false;
        for (DecisionOption o : options) {
            if (o == null || o.localOrderStatus == null) continue;
            if (LocalOrderOdds.STATUS_INSUFFICIENT_CONTACT.equals(o.localOrderStatus)) contact = true;
            if (LocalOrderOdds.STATUS_INSUFFICIENT_ODDS.equals(o.localOrderStatus)) odds = true;
        }
        if (contact) localOrderInsufficientContact++;
        if (odds) localOrderInsufficientOdds++;
    }

    public void recordEconomy(EconomyQuality.Assessment a, List<DecisionOption> options) {
        if (a == null) return;
        economyQualitySamples++;
        economyQualitySum += a.quality;
        if (a.quality < economyQualityMin) economyQualityMin = a.quality;
        if (a.quality > economyQualityMax) economyQualityMax = a.quality;
        if (EconomyQuality.LEVEL_CRITICAL.equals(a.level)) economyCriticalDecisions++;
        else if (EconomyQuality.LEVEL_LOW.equals(a.level)) economyLowDecisions++;
        else economyHealthyDecisions++;
        lastEconomyQuality = a.quality;
        lastEconomyLevel = a.level;
        lastEconomyReserve = a.effectiveReserve;
        lastEconomySpendable = a.spendable;
        lastEconomyIncomeRate = a.incomeRate;
        lastEconomyBurnRate = a.burnRate;
        if (options == null) return;
        for (DecisionOption o : options) {
            if (o == null || !o.economyDeferred) continue;
            if (OptionGenerator.EXPAND.equals(o.id)) economyDeferredExpansions++;
            if (OptionGenerator.PRODUCE.equals(o.id)) economyDeferredProduction++;
            if (o.economyDeferReason != null && !o.economyDeferReason.isEmpty()) {
                lastEconomyDeferReason = o.economyDeferReason;
            }
        }
    }

    public void recordIncomeFirst(DecisionJournal.Outcome out) {
        if (out == null) return;
        boolean fallback = out.incomeFirstFallbackReason != null && !out.incomeFirstFallbackReason.isEmpty();
        if (!out.incomeFirstEmergency && !out.incomeFirstDefendPriority && !fallback) return;
        incomeFirstTriggerDecisions++;
        if (out.incomeFirstEmergency) incomeFirstEmergencyDecisions++;
        else if (out.incomeFirstDefendPriority) incomeFirstDefendPriorityDecisions++;
        else incomeFirstFallbackDecisions++;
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
