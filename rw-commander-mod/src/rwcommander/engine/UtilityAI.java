package rwcommander.engine;

import io.github.rwx.mod.api.UnitRuntimeState;
import rwcommander.ObservationSnapshot;
import rwcommander.arch.ModProfile;
import rwcommander.arch.OpponentIntent;
import rwcommander.arch.TacticalMapState;
import rwcommander.arch.ThreatSummary;
import rwcommander.arch.UnitProfile;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Fast deterministic Utility AI. Produces normalized 0..1 utility scores for every Team
 * Directive and every Individual Focus from live, fog-legal game state only.
 *
 * <p>Phase 3.5 (Category 1): every action is now scored through
 * {@link DecisionScoring} using named response curves, a multiplicative combine and Dave
 * Mark-style compensation. Raw additive leftovers (including the old hard-coded +0.20 stale
 * bonus) were replaced by explicit considerations. The public API is unchanged; the new
 * {@link ScoreSet} returns the per-factor breakdown for the journal.</p>
 */
public final class UtilityAI {
    /** Utility scores plus the per-factor breakdown for every action. */
    public static final class ScoreSet {
        public final String[] actions;
        public final double[] scores;
        public final DecisionScoring.Result[] results;

        ScoreSet(String[] actions, double[] scores, DecisionScoring.Result[] results) {
            this.actions = actions == null ? new String[0] : actions;
            this.scores = scores == null ? new double[0] : scores;
            this.results = results == null ? new DecisionScoring.Result[0] : results;
        }

        public DecisionScoring.Result breakdownFor(String action) {
            if (action == null) return null;
            for (DecisionScoring.Result r : results) {
                if (r != null && action.equals(r.action)) return r;
            }
            return null;
        }

        public String summaryFor(String action) {
            DecisionScoring.Result r = breakdownFor(action);
            return r == null ? "n/a" : r.summary();
        }
    }

    /** Full human-readable factor breakdown for every action in a score set. */
    public static String formatBreakdown(ScoreSet set) {
        if (set == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < set.actions.length; i++) {
            if (i > 0) sb.append(" | ");
            DecisionScoring.Result r = set.results != null && i < set.results.length ? set.results[i] : null;
            sb.append(set.actions[i]).append("=");
            sb.append(r == null ? "n/a" : r.summary());
        }
        return sb.toString();
    }

    /** Compact factor breakdown for only the chosen action. */
    public static String chosenBreakdown(ScoreSet set, String chosen) {
        if (set == null) return "";
        return set.summaryFor(chosen);
    }

    private UtilityAI() {
    }

    public static double[] normalize(double[] raw) {
        if (raw == null) return new double[0];
        double[] out = new double[raw.length];
        for (int i = 0; i < raw.length; i++) {
            double v = raw[i];
            if (Double.isNaN(v) || Double.isInfinite(v)) v = 0.0;
            out[i] = Math.max(0.0, Math.min(1.0, v));
        }
        return out;
    }

    public static double[] teamUtilities(ObservationSnapshot snap, ModProfile profile, ThreatSummary threat,
                                          List<OpponentIntent> intents, TacticalMapState map,
                                          boolean baseUnderAttack, double baseHpFraction, long tick) {
        return teamScoreSet(snap, profile, threat, intents, map, baseUnderAttack,
                baseHpFraction, tick).scores;
    }

    /** Team directive scores with the full Category 1 factor breakdown. */
    public static ScoreSet teamScoreSet(ObservationSnapshot snap, ModProfile profile, ThreatSummary threat,
                                         List<OpponentIntent> intents, TacticalMapState map,
                                         boolean baseUnderAttack, double baseHpFraction, long tick) {
        return teamScoreSet(snap, profile, threat, intents, map, baseUnderAttack, baseHpFraction, tick, 0.0);
    }

    public static ScoreSet teamScoreSet(ObservationSnapshot snap, ModProfile profile, ThreatSummary threat,
                                         List<OpponentIntent> intents, TacticalMapState map,
                                         boolean baseUnderAttack, double baseHpFraction, long tick,
                                         double savingsGoalCost) {
        ScoringConfig cfg = ScoringConfig.get();
        double[] scores = new double[TeamDirective.ALL.length];
        DecisionScoring.Result[] results = new DecisionScoring.Result[TeamDirective.ALL.length];
        if (snap == null) {
            for (int i = 0; i < scores.length; i++) scores[i] = 0.0;
            return new ScoreSet(TeamDirective.ALL, scores, results);
        }
        ModProfile prof = profile == null ? ModProfile.empty() : profile;
        double ownPower = ownPower(snap, prof);
        double enemyPower = enemyPower(snap, threat);
        double hp = clamp01(baseHpFraction);
        double nearBase = threat == null ? 0.0 : Math.max(0.0, threat.nearBasePower);
        boolean hasVisible = threat != null ? threat.hasVisible : !snap.visibleEnemies.isEmpty();
        int builders = snap.ownBuilders().size();
        int buildings = snap.ownBuildings().size();
        int factories = snap.ownFactories().size();
        double credits = Math.max(0.0, snap.primaryBalance());
        boolean savingForGoal = snap.savingForGoal(savingsGoalCost);
        double phase = clamp01(tick / 36000.0);
        double ratio = ownPower / Math.max(1.0, enemyPower);
        boolean visibleBuilding = anyVisibleBuilding(snap);
        EconomyQuality.Assessment economy = EconomyQuality.assess(snap, baseUnderAttack, cfg);

        // Coordinate_Push
        LinkedHashMap<String, Double> pushF = new LinkedHashMap<>();
        double pushOdds;
        double pushMod;
        if (hasVisible) {
            if (ownPower >= 0.75 * Math.max(1.0, enemyPower)) {
                pushOdds = 0.60 + 0.30 * clamp01((ratio - 0.75) / 0.75);
            } else {
                pushOdds = 0.15 * clamp01(ratio / 0.75);
            }
            pushMod = visibleBuilding ? 1.0 : 0.92;
        } else {
            pushOdds = ownPower >= 3000.0 ? (tick >= 7200 ? 0.42 : 0.25) : 0.12;
            pushMod = ownPower >= 3000.0 ? (tick >= 7200 ? 1.0 : 0.65) : 0.40;
        }
        pushF.put("push.odds", pushOdds);
        pushF.put("push.mod", pushMod);
        pushF.put("push.economy", Math.max(cfg.economyMinScoringFactor, economy.quality));
        DecisionScoring.Result pushR = DecisionScoring.score(TeamDirective.COORDINATE_PUSH, pushF, cfg);
        setTeam(TeamDirective.COORDINATE_PUSH, pushR, scores, results);

        // Team_Defend
        double defendBase;
        if (baseUnderAttack) defendBase = 0.95;
        else if (nearBase > 0.0) defendBase = 0.82;
        else if (hp < 0.55) defendBase = 0.68;
        else defendBase = 0.08;
        LinkedHashMap<String, Double> defendF = new LinkedHashMap<>();
        defendF.put("defend.threat", defendBase);
        defendF.put("defend.vision", (baseUnderAttack || hasVisible) ? 1.0 : 0.85);
        DecisionScoring.Result defendR = DecisionScoring.score(TeamDirective.TEAM_DEFEND, defendF, cfg);
        setTeam(TeamDirective.TEAM_DEFEND, defendR, scores, results);

        // Tech_Race
        double techBase = factories > 0 ? 0.36 + 0.24 * clamp01(credits / 2000.0) : 0.10;
        techBase = clamp01(techBase + phase * 0.08);
        LinkedHashMap<String, Double> techF = new LinkedHashMap<>();
        techF.put("tech.base", techBase);
        techF.put("tech.phase", factories > 0 ? (0.85 + 0.15 * phase) : 0.75);
        DecisionScoring.Result techR = DecisionScoring.score(TeamDirective.TECH_RACE, techF, cfg);
        setTeam(TeamDirective.TECH_RACE, techR, scores, results);

        // Map_Control
        double mapBase = hasVisible ? 0.18 : (tick < 18000 ? 0.55 : 0.34);
        boolean hasMapResources = map != null && map.isAvailable() && map.resourceCount() > 0;
        if (!hasVisible && hasMapResources) mapBase += 0.08;
        LinkedHashMap<String, Double> mapF = new LinkedHashMap<>();
        mapF.put("map.base", clamp01(mapBase));
        mapF.put("map.resources", hasMapResources ? 1.0 : 0.85);
        DecisionScoring.Result mapR = DecisionScoring.score(TeamDirective.MAP_CONTROL, mapF, cfg);
        setTeam(TeamDirective.MAP_CONTROL, mapR, scores, results);

        // Economic_Boom
        double econBase = credits >= 700.0 ? 0.60 : 0.30;
        if (buildings < 6) econBase += 0.15;
        if (builders <= 0) econBase = 0.05;
        boolean hasPools = !snap.knownUnclaimedPools().isEmpty();
        if (hasPools && builders > 0) econBase += 0.10;
        if (savingForGoal) econBase += 0.08;
        LinkedHashMap<String, Double> econF = new LinkedHashMap<>();
        econF.put("economy.base", clamp01(econBase));
        econF.put("economy.builders", builders > 0 ? 1.0 : 0.20);
        econF.put("economy.quality", Math.max(cfg.economyMinScoringFactor, economy.quality));
        if (savingForGoal) econF.put("economy.savingsGoal", 1.0);
        DecisionScoring.Result econR = DecisionScoring.score(TeamDirective.ECONOMIC_BOOM, econF, cfg);
        setTeam(TeamDirective.ECONOMIC_BOOM, econR, scores, results);

        return new ScoreSet(TeamDirective.ALL, normalize(scores), results);
    }

    public static double[] individualUtilities(ObservationSnapshot snap, ModProfile profile, ThreatSummary threat,
                                                TacticalMapState map, boolean baseUnderAttack,
                                                double baseHpFraction, long tick, double stalematePressure) {
        return individualScoreSet(snap, profile, threat, map, baseUnderAttack,
                baseHpFraction, tick, stalematePressure).scores;
    }

    /** Individual focus scores with the full Category 1 factor breakdown. */
    public static ScoreSet individualScoreSet(ObservationSnapshot snap, ModProfile profile, ThreatSummary threat,
                                               TacticalMapState map, boolean baseUnderAttack,
                                               double baseHpFraction, long tick, double stalematePressure) {
        return individualScoreSet(snap, profile, threat, map, baseUnderAttack, baseHpFraction, tick,
                stalematePressure, 0.0);
    }

    public static ScoreSet individualScoreSet(ObservationSnapshot snap, ModProfile profile, ThreatSummary threat,
                                               TacticalMapState map, boolean baseUnderAttack,
                                               double baseHpFraction, long tick, double stalematePressure,
                                               double savingsGoalCost) {
        ScoringConfig cfg = ScoringConfig.get();
        double[] scores = new double[TacticalFocus.ALL.length];
        DecisionScoring.Result[] results = new DecisionScoring.Result[TacticalFocus.ALL.length];
        if (snap == null) {
            return new ScoreSet(TacticalFocus.ALL, scores, results);
        }
        ModProfile prof = profile == null ? ModProfile.empty() : profile;
        double ownPower = ownPower(snap, prof);
        double enemyPower = enemyPower(snap, threat);
        double hp = clamp01(baseHpFraction);
        double nearBase = threat == null ? 0.0 : Math.max(0.0, threat.nearBasePower);
        boolean hasVisible = threat != null ? threat.hasVisible : !snap.visibleEnemies.isEmpty();
        int builders = snap.ownBuilders().size();
        int buildings = snap.ownBuildings().size();
        int factories = snap.ownFactories().size();
        int combat = snap.ownCombatUnits().size();
        double credits = Math.max(0.0, snap.primaryBalance());
        boolean savingForGoal = snap.savingForGoal(savingsGoalCost);
        double stale = clamp01(stalematePressure);
        EconomyQuality.Assessment economy = EconomyQuality.assess(snap, baseUnderAttack, cfg);

        int weakUnits = 0;
        for (UnitRuntimeState u : snap.own) {
            if (u == null || u.isBuilding() || u.getMaxHealth() <= 0) continue;
            if (u.getHealth() / (double) u.getMaxHealth() < 0.35) weakUnits++;
        }
        double nearEnemyDist = nearestEnemyDistance(snap);

        // Expand_Economy
        double expandBase = credits >= 700.0 ? 0.56 : 0.24;
        if (buildings < 6) expandBase += 0.12;
        if (!snap.knownUnclaimedPools().isEmpty()) expandBase += 0.08;
        if (savingForGoal) expandBase += 0.08;
        if (builders <= 0 || (combat == 0 && buildings > 0 && hasVisible)) expandBase = Math.min(expandBase, 0.15);
        LinkedHashMap<String, Double> expandF = new LinkedHashMap<>();
        expandF.put("expand.base", clamp01(expandBase));
        expandF.put("expand.builders", builders > 0 ? 1.0 : 0.35);
        expandF.put("expand.quality", Math.max(cfg.economyMinScoringFactor, economy.quality));
        if (savingForGoal) expandF.put("expand.savingsGoal", 1.0);
        DecisionScoring.Result expandR = DecisionScoring.score(TacticalFocus.EXPAND_ECONOMY, expandF, cfg);
        setFocus(TacticalFocus.EXPAND_ECONOMY, expandR, scores, results);

        // Defend_Choke
        double defendBase;
        if (baseUnderAttack) defendBase = 0.95;
        else if (nearBase > 0.0) defendBase = 0.82;
        else if (hasVisible && nearEnemyDist <= 420.0) defendBase = 0.78;
        else if (hp < 0.55) defendBase = 0.64;
        else defendBase = 0.08;
        LinkedHashMap<String, Double> defendF = new LinkedHashMap<>();
        defendF.put("defend.threat", defendBase);
        defendF.put("defend.vision", (baseUnderAttack || hasVisible) ? 1.0 : 0.85);
        DecisionScoring.Result defendR = DecisionScoring.score(TacticalFocus.DEFEND_CHOKE, defendF, cfg);
        setFocus(TacticalFocus.DEFEND_CHOKE, defendR, scores, results);

        // Flank_Harass
        double flankBase = hasVisible ? 0.42 : 0.10;
        if (hasVisible && ownPower < 0.75 * Math.max(1.0, enemyPower)) flankBase = 0.58;
        if (hasVisible && combat > 0 && fastUnits(snap, prof) > 0) flankBase += 0.10;
        LinkedHashMap<String, Double> flankF = new LinkedHashMap<>();
        flankF.put("flank.contact", clamp01(flankBase));
        flankF.put("flank.stalemate", 0.82 + 0.18 * stale);
        DecisionScoring.Result flankR = DecisionScoring.score(TacticalFocus.FLANK_HARASS, flankF, cfg);
        setFocus(TacticalFocus.FLANK_HARASS, flankR, scores, results);

        // Retreat_And_Regroup
        double retreatBase = weakUnits >= 2 ? 0.80 : (weakUnits == 1 ? 0.45 : 0.10);
        LinkedHashMap<String, Double> retreatF = new LinkedHashMap<>();
        retreatF.put("retreat.weak", retreatBase);
        retreatF.put("retreat.presence", combat > 0 ? 1.0 : 0.75);
        DecisionScoring.Result retreatR = DecisionScoring.score(TacticalFocus.RETREAT_AND_REGROUP, retreatF, cfg);
        setFocus(TacticalFocus.RETREAT_AND_REGROUP, retreatR, scores, results);

        // Send_Scout
        double scoutBase = hasVisible ? 0.12 : (tick < 24000 ? 0.52 : 0.34);
        if (map == null || !map.isAvailable()) scoutBase += 0.04;
        if (combat == 0) scoutBase = Math.min(scoutBase, 0.20);
        LinkedHashMap<String, Double> scoutF = new LinkedHashMap<>();
        scoutF.put("scout.need", clamp01(scoutBase));
        scoutF.put("scout.map", map != null && map.isAvailable() ? 1.0 : 0.90);
        DecisionScoring.Result scoutR = DecisionScoring.score(TacticalFocus.SEND_SCOUT, scoutF, cfg);
        setFocus(TacticalFocus.SEND_SCOUT, scoutR, scores, results);

        // Tech_Up
        double techBase = factories > 0 && credits >= 500.0
                ? 0.46 + 0.16 * clamp01(credits / 2000.0) : 0.15;
        LinkedHashMap<String, Double> techF = new LinkedHashMap<>();
        techF.put("tech.base", clamp01(techBase));
        techF.put("tech.assets", factories > 0 ? 1.0 : 0.55);
        DecisionScoring.Result techR = DecisionScoring.score(TacticalFocus.TECH_UP, techF, cfg);
        setFocus(TacticalFocus.TECH_UP, techR, scores, results);

        // Push_Objective
        double pushBase = 0.12;
        if (hasVisible) {
            double ratio = ownPower / Math.max(1.0, enemyPower);
            if (ownPower >= 0.75 * Math.max(1.0, enemyPower)) {
                pushBase = 0.62 + 0.20 * clamp01((ratio - 0.75) / 0.75);
            }
        }
        if (hasVisible && anyVisibleBuilding(snap)) pushBase = Math.min(1.0, pushBase + 0.08);
        if (combat == 0) pushBase = 0.05;
        LinkedHashMap<String, Double> pushF = new LinkedHashMap<>();
        pushF.put("push.base", clamp01(pushBase));
        pushF.put("push.stalemate_ind", 0.75 + 0.25 * stale);
        DecisionScoring.Result pushR = DecisionScoring.score(TacticalFocus.PUSH_OBJECTIVE, pushF, cfg);
        setFocus(TacticalFocus.PUSH_OBJECTIVE, pushR, scores, results);

        return new ScoreSet(TacticalFocus.ALL, normalize(scores), results);
    }

    private static void setTeam(String action, DecisionScoring.Result r, double[] scores,
                                 DecisionScoring.Result[] results) {
        int i = TeamDirective.indexOf(action);
        if (i < 0 || i >= scores.length) return;
        scores[i] = r == null ? 0.0 : r.score;
        if (results != null && i < results.length) results[i] = r;
    }

    private static void setFocus(String action, DecisionScoring.Result r, double[] scores,
                                  DecisionScoring.Result[] results) {
        int i = TacticalFocus.indexOf(action);
        if (i < 0 || i >= scores.length) return;
        scores[i] = r == null ? 0.0 : r.score;
        if (results != null && i < results.length) results[i] = r;
    }

    public static double blend(double utility, double onnxProbability, double onnxWeight) {
        double w = clamp01(onnxWeight);
        double u = clamp01(utility);
        double p = clamp01(onnxProbability);
        double v = (1.0 - w) * u + w * p;
        return Double.isNaN(v) || Double.isInfinite(v) ? u : clamp01(v);
    }

    private static double ownPower(ObservationSnapshot snap, ModProfile prof) {
        double sum = 0.0;
        for (UnitRuntimeState u : snap.own) {
            if (u == null || u.isBuilding()) continue;
            UnitProfile p = prof.get(u.getTypeId());
            sum += p != null && p.cost > 0 ? p.cost : 300.0;
        }
        if (sum <= 0.0 && snap.counters != null) {
            double cp = snap.ownCombatPower();
            if (Double.isFinite(cp) && cp > 0) return cp;
        }
        return sum;
    }

    private static double enemyPower(ObservationSnapshot snap, ThreatSummary threat) {
        if (threat != null && threat.visibleCombatPower > 0) return threat.visibleCombatPower;
        double p = snap.visibleEnemyPower();
        return Double.isFinite(p) && p > 0 ? p : 0.0;
    }

    private static boolean anyVisibleBuilding(ObservationSnapshot snap) {
        for (UnitRuntimeState e : snap.visibleEnemies) {
            if (e != null && e.isBuilding()) return true;
        }
        return false;
    }

    private static double nearestEnemyDistance(ObservationSnapshot snap) {
        double best = Double.MAX_VALUE;
        for (UnitRuntimeState e : snap.visibleEnemies) {
            if (e == null || e.getPosition() == null) continue;
            double d = Math.hypot(e.getPosition().getX() - snap.baseX, e.getPosition().getY() - snap.baseY);
            if (d < best) best = d;
        }
        return best;
    }

    private static int fastUnits(ObservationSnapshot snap, ModProfile prof) {
        int n = 0;
        for (UnitRuntimeState u : snap.own) {
            if (u == null || u.isBuilding()) continue;
            UnitProfile p = prof.get(u.getTypeId());
            if (p != null && p.capability("mobility") >= 0.75) n++;
        }
        return n;
    }

    private static double clamp01(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0.0;
        return Math.max(0.0, Math.min(1.0, v));
    }
}
