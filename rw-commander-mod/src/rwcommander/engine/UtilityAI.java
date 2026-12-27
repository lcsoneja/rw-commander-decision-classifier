package rwcommander.engine;

import io.github.rwx.mod.api.UnitRuntimeState;
import rwcommander.CommanderConfig;
import rwcommander.ObservationSnapshot;
import rwcommander.arch.ModProfile;
import rwcommander.arch.OpponentIntent;
import rwcommander.arch.TacticalMapState;
import rwcommander.arch.ThreatSummary;
import rwcommander.arch.UnitProfile;

import java.util.List;

/**
 * Fast deterministic Utility AI. Produces normalized 0..1 utility scores for every
 * Team Directive and every Individual Focus from live, fog-legal game state only.
 * This is both the ONNX-free baseline and the other half of the hybrid blend:
 * final = (1 - w) * utility_norm + w * onnx_prob.
 */
public final class UtilityAI {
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
        double[] raw = new double[TeamDirective.ALL.length];
        if (snap == null) return raw;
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
        double phase = clamp01(tick / 36000.0);

        // Coordinate_Push
        double push = 0.15;
        if (hasVisible) {
            double ratio = ownPower / Math.max(1.0, enemyPower);
            if (ownPower >= 0.75 * Math.max(1.0, enemyPower)) {
                push = 0.60 + 0.25 * clamp01((ratio - 0.75) / 0.75);
            }
        } else if (ownPower >= 3000.0 && tick >= 7200) {
            push = 0.42;
        }
        if (hasVisible && anyVisibleBuilding(snap)) push = Math.min(1.0, push + 0.10);
        raw[TeamDirective.indexOf(TeamDirective.COORDINATE_PUSH)] = push;

        // Team_Defend
        double defend = 0.08;
        if (baseUnderAttack) defend = 0.95;
        else if (nearBase > 0.0) defend = 0.82;
        else if (hp < 0.55) defend = 0.68;
        raw[TeamDirective.indexOf(TeamDirective.TEAM_DEFEND)] = defend;

        // Tech_Race
        double tech = factories > 0 ? 0.36 + 0.24 * clamp01(credits / 2000.0) : 0.10;
        tech += phase * 0.08;
        raw[TeamDirective.indexOf(TeamDirective.TECH_RACE)] = tech;

        // Map_Control
        double mapScore = hasVisible ? 0.18 : (tick < 18000 ? 0.55 : 0.34);
        if (!hasVisible && map != null && map.isAvailable() && map.resourceCount() > 0) mapScore += 0.08;
        raw[TeamDirective.indexOf(TeamDirective.MAP_CONTROL)] = Math.min(1.0, mapScore);

        // Economic_Boom
        double econ = credits >= 700.0 ? 0.60 : 0.30;
        if (buildings < 6) econ += 0.15;
        if (builders <= 0) econ = 0.05;
        if (!snap.knownUnclaimedPools().isEmpty()) econ += 0.10;
        raw[TeamDirective.indexOf(TeamDirective.ECONOMIC_BOOM)] = Math.min(1.0, econ);

        return normalize(raw);
    }

    public static double[] individualUtilities(ObservationSnapshot snap, ModProfile profile, ThreatSummary threat,
                                                TacticalMapState map, boolean baseUnderAttack,
                                                double baseHpFraction, long tick, double stalematePressure) {
        double[] raw = new double[TacticalFocus.ALL.length];
        if (snap == null) return raw;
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
        double stale = clamp01(stalematePressure);

        int weakUnits = 0;
        for (UnitRuntimeState u : snap.own) {
            if (u == null || u.isBuilding() || u.getMaxHealth() <= 0) continue;
            if (u.getHealth() / (double) u.getMaxHealth() < 0.35) weakUnits++;
        }
        double nearEnemyDist = nearestEnemyDistance(snap);

        // Expand_Economy
        double expand = credits >= 700.0 ? 0.56 : 0.24;
        if (buildings < 6) expand += 0.12;
        if (!snap.knownUnclaimedPools().isEmpty()) expand += 0.08;
        if (builders <= 0 || combat == 0 && buildings > 0 && hasVisible) expand = Math.min(expand, 0.15);
        raw[TacticalFocus.indexOf(TacticalFocus.EXPAND_ECONOMY)] = Math.min(1.0, expand);

        // Defend_Choke
        double defend = 0.08;
        if (baseUnderAttack) defend = 0.95;
        else if (nearBase > 0.0) defend = 0.82;
        else if (hasVisible && nearEnemyDist <= 420.0) defend = 0.78;
        else if (hp < 0.55) defend = 0.64;
        raw[TacticalFocus.indexOf(TacticalFocus.DEFEND_CHOKE)] = defend;

        // Flank_Harass
        double flank = hasVisible ? 0.42 : 0.10;
        if (hasVisible && ownPower < 0.75 * Math.max(1.0, enemyPower)) flank = 0.58;
        if (hasVisible && combat > 0 && fastUnits(snap, prof) > 0) flank += 0.10;
        flank += 0.15 * stale;
        raw[TacticalFocus.indexOf(TacticalFocus.FLANK_HARASS)] = Math.min(1.0, flank);

        // Retreat_And_Regroup
        double retreat = weakUnits >= 2 ? 0.80 : (weakUnits == 1 ? 0.45 : 0.10);
        raw[TacticalFocus.indexOf(TacticalFocus.RETREAT_AND_REGROUP)] = retreat;

        // Send_Scout
        double scout = hasVisible ? 0.12 : (tick < 24000 ? 0.52 : 0.34);
        if (map == null || !map.isAvailable()) scout += 0.04;
        if (combat == 0) scout = Math.min(scout, 0.20);
        raw[TacticalFocus.indexOf(TacticalFocus.SEND_SCOUT)] = Math.min(1.0, scout);

        // Tech_Up
        double tech = factories > 0 && credits >= 500.0
                ? 0.46 + 0.16 * clamp01(credits / 2000.0) : 0.15;
        raw[TacticalFocus.indexOf(TacticalFocus.TECH_UP)] = tech;

        // Push_Objective
        double push = 0.12;
        if (hasVisible) {
            double ratio = ownPower / Math.max(1.0, enemyPower);
            if (ownPower >= 0.75 * Math.max(1.0, enemyPower)) {
                push = 0.62 + 0.20 * clamp01((ratio - 0.75) / 0.75);
            }
        }
        if (hasVisible && anyVisibleBuilding(snap)) push = Math.min(1.0, push + 0.08);
        if (combat == 0) push = 0.05;
        push += 0.20 * stale;
        raw[TacticalFocus.indexOf(TacticalFocus.PUSH_OBJECTIVE)] = Math.min(1.0, push);

        return normalize(raw);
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
