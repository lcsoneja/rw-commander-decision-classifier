package rwcommander;

import io.github.rwx.mod.api.UnitRuntimeState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Layer 1 of the decision classifier: Single AI Control (works for enemy or allied AI).
 * Builds tactical unit-control options for the controlled AI from the fog-legal snapshot only.
 * Layer 2 (OptionGenerator) then chooses the team-level commander posture.
 */
public final class Layer1Controller {
    public static final String DEFEND = "L1_DEFEND";
    public static final String ENGAGE = "L1_ENGAGE";
    public static final String REGROUP = "L1_REGROUP";
    public static final String SCOUT = "L1_SCOUT";
    public static final String HOLD = "L1_HOLD";

    private final CommanderConfig cfg;

    public Layer1Controller(CommanderConfig cfg) {
        this.cfg = cfg;
    }

    public List<DecisionOption> generate(ObservationSnapshot snap, boolean baseUnderAttack) {
        List<DecisionOption> options = new ArrayList<>();
        options.add(defend(snap, baseUnderAttack));
        options.add(engage(snap));
        options.add(regroup(snap));
        options.add(scout(snap));
        options.add(hold());
        return options;
    }

    private DecisionOption defend(ObservationSnapshot snap, boolean baseUnderAttack) {
        DecisionOption o = new DecisionOption();
        o.id = DEFEND;
        o.kind = "ATTACK_MOVE";
        o.hypothesis = "Because visible enemy units threaten the base, the single AI should use its combat units to defend the base.";
        List<UnitRuntimeState> threats = snap.visibleEnemiesNearBase(cfg.defenseRadiusPx);
        if (threats.isEmpty() && baseUnderAttack) threats = new ArrayList<>(snap.visibleEnemies);
        if (threats.isEmpty()) {
            o.feasible = false;
            o.infeasibleReason = "no visible enemy near base";
            o.summary = "L1 Defend: unavailable (no visible enemy near base)";
            return o;
        }
        UnitRuntimeState primary = null;
        double bestDist = Double.MAX_VALUE;
        for (UnitRuntimeState e : threats) {
            double d = ContactTracker.dist(e.getPosition().getX(), e.getPosition().getY(), snap.baseX, snap.baseY);
            if (d < bestDist) { bestDist = d; primary = e; }
        }
        UnitStat enemyStat = snap.stats.resolve(primary.getTypeId());
        if (enemyStat == null) {
            enemyStat = snap.stats.getOrUnknown(primary.getTypeId(), primary.getAirborne(), primary.isBuilding());
        }
        List<UnitRuntimeState> hitters = new ArrayList<>();
        for (UnitRuntimeState u : snap.ownCombatUnits()) {
            UnitStat us = snap.stats.resolve(u.getTypeId());
            if (us == null || us.canHit(enemyStat)) hitters.add(u);
        }
        if (hitters.isEmpty()) {
            o.feasible = false;
            o.infeasibleReason = "no combat unit can hit " + primary.getTypeId();
            o.summary = "L1 Defend: unavailable (" + o.infeasibleReason + ")";
            return o;
        }
        final float tx = primary.getPosition().getX();
        final float ty = primary.getPosition().getY();
        Collections.sort(hitters, new Comparator<UnitRuntimeState>() {
            @Override
            public int compare(UnitRuntimeState a, UnitRuntimeState b) {
                return Double.compare(
                        ContactTracker.dist2(a.getPosition().getX(), a.getPosition().getY(), tx, ty),
                        ContactTracker.dist2(b.getPosition().getX(), b.getPosition().getY(), tx, ty));
            }
        });
        int n = TargetSelector.orderSize(hitters.size());
        for (int i = 0; i < n; i++) o.unitIds.add(hitters.get(i).getRef().getInstanceId());
        o.targetX = clampX(snap, tx);
        o.targetY = clampY(snap, ty);
        o.targetEnemyId = primary.getRef().getInstanceId();
        o.cost = 0;
        o.summary = "L1 Defend: " + n + " unit(s) attack-move to ("
                + Math.round(tx) + "," + Math.round(ty) + ") against " + primary.getTypeId()
                + " (" + Math.round(bestDist) + " px from base)";
        return o;
    }

    private DecisionOption engage(ObservationSnapshot snap) {
        DecisionOption o = new DecisionOption();
        o.id = ENGAGE;
        o.kind = "ATTACK_MOVE";
        o.hypothesis = "Because an enemy is visible and the single AI has enough combat power, it should engage the closest visible enemy.";
        LocalOrderOdds local = LocalOrderOdds.selectBest(snap, cfg.localOrderRadiusPx,
                cfg.localEnemyClusterRadiusPx, cfg.attackPowerRatio);
        if (!local.contactAvailable) {
            local.applyTo(o);
            o.feasible = false;
            o.infeasibleReason = "insufficient contact (" + local.targetTypeId + ")";
            o.summary = "L1 Engage: unavailable (" + o.infeasibleReason + ")";
            return o;
        }
        List<UnitRuntimeState> combat = snap.ownCombatUnits();
        if (combat.isEmpty()) {
            local.applyTo(o);
            o.feasible = false;
            o.infeasibleReason = "no combat units";
            o.summary = "L1 Engage: unavailable (no combat units)";
            return o;
        }
        local.applyTo(o);
        o.note = "local-order " + local.summary();
        if (!local.feasible) {
            o.feasible = false;
            o.infeasibleReason = "no local order meets attackPowerRatio " + cfg.attackPowerRatio
                    + " (best " + local.summary() + ")";
            o.summary = "L1 Engage: unavailable (" + o.infeasibleReason + ")";
            return o;
        }
        UnitRuntimeState target = null;
        if (local.targetEnemyId != null) {
            for (UnitRuntimeState e : snap.visibleEnemies) {
                if (e != null && e.getRef() != null
                        && e.getRef().getInstanceId() == local.targetEnemyId) {
                    target = e;
                    break;
                }
            }
        }
        if (target == null) target = TargetSelector.selectPrimaryTarget(snap);
        if (target == null) target = snap.visibleEnemies.get(0);
        final float tx = target.getPosition().getX();
        final float ty = target.getPosition().getY();
        Collections.sort(combat, new Comparator<UnitRuntimeState>() {
            @Override
            public int compare(UnitRuntimeState a, UnitRuntimeState b) {
                return Double.compare(
                        ContactTracker.dist2(a.getPosition().getX(), a.getPosition().getY(), tx, ty),
                        ContactTracker.dist2(b.getPosition().getX(), b.getPosition().getY(), tx, ty));
            }
        });
        int n = Math.min(combat.size(), TargetSelector.orderSize(Math.max(1, local.localOwnUnits)));
        for (int i = 0; i < n; i++) o.unitIds.add(combat.get(i).getRef().getInstanceId());
        o.targetX = clampX(snap, tx);
        o.targetY = clampY(snap, ty);
        o.targetEnemyId = target.getRef().getInstanceId();
        o.cost = 0;
        o.summary = "L1 Engage: " + n + " unit(s) attack-move to ("
                + Math.round(tx) + "," + Math.round(ty) + ") against " + target.getTypeId()
                + " (local-order " + local.summary() + ")";
        return o;
    }

    private DecisionOption regroup(ObservationSnapshot snap) {
        DecisionOption o = new DecisionOption();
        o.id = REGROUP;
        o.kind = "MOVE";
        o.hypothesis = "Because the single AI's units are weakened and near a visible enemy, it should pull them back toward the base.";
        List<UnitRuntimeState> weak = new ArrayList<>();
        for (UnitRuntimeState u : snap.own) {
            if (u.isBuilding() || u.isBuilder()) continue;
            if (u.getMaxHealth() <= 0) continue;
            float frac = u.getHealth() / u.getMaxHealth();
            if (frac > cfg.retreatHpFraction) continue;
            boolean nearEnemy = false;
            for (UnitRuntimeState e : snap.visibleEnemies) {
                if (ContactTracker.dist(u.getPosition().getX(), u.getPosition().getY(),
                        e.getPosition().getX(), e.getPosition().getY()) <= 450) {
                    nearEnemy = true;
                    break;
                }
            }
            if (nearEnemy) weak.add(u);
        }
        if (weak.isEmpty()) {
            o.feasible = false;
            o.infeasibleReason = "no weakened unit near a visible enemy";
            o.summary = "L1 Regroup: unavailable (no weakened unit near a visible enemy)";
            return o;
        }
        float rx = clampX(snap, snap.baseX);
        float ry = clampY(snap, snap.baseY);
        int n = TargetSelector.orderSize(weak.size());
        for (int i = 0; i < n; i++) o.unitIds.add(weak.get(i).getRef().getInstanceId());
        o.targetX = rx;
        o.targetY = ry;
        o.cost = 0;
        o.summary = "L1 Regroup: move " + n + " weakened unit(s) back to base ("
                + Math.round(rx) + "," + Math.round(ry) + ")";
        return o;
    }

    private DecisionOption scout(ObservationSnapshot snap) {
        DecisionOption o = new DecisionOption();
        o.id = SCOUT;
        o.kind = "MOVE";
        o.hypothesis = "Because no enemy is visible, the single AI should scout with a fast unit toward the last known contact or unexplored area.";
        List<UnitRuntimeState> candidates = new ArrayList<>();
        for (UnitRuntimeState u : snap.own) {
            if (u.isBuilding() || u.isBuilder()) continue;
            candidates.add(u);
        }
        if (candidates.isEmpty()) {
            o.feasible = false;
            o.infeasibleReason = "no scout or combat unit";
            o.summary = "L1 Scout: unavailable (no scout or combat unit)";
            return o;
        }
        final ObservationSnapshot scoutSnap = snap;
        Collections.sort(candidates, new Comparator<UnitRuntimeState>() {
            @Override
            public int compare(UnitRuntimeState a, UnitRuntimeState b) {
                return Double.compare(scoutScore(scoutSnap, a), scoutScore(scoutSnap, b));
            }
        });
        UnitRuntimeState unit = candidates.get(0);
        ContactTrack stale = snap.tracker.nearestStaleTo(snap.baseX, snap.baseY, snap.tick);
        float tx;
        float ty;
        String why;
        if (stale != null) {
            tx = stale.x;
            ty = stale.y;
            why = "last known enemy position";
        } else {
            float[] unexplored = nearestUnexplored(snap, snap.baseX, snap.baseY);
            if (unexplored != null) {
                tx = unexplored[0];
                ty = unexplored[1];
                why = "unexplored area";
            } else {
                tx = snap.worldWidth() / 2f;
                ty = snap.worldHeight() / 2f;
                why = "map centre";
            }
        }
        o.unitIds.add(unit.getRef().getInstanceId());
        o.targetX = clampX(snap, tx);
        o.targetY = clampY(snap, ty);
        o.cost = 0;
        o.summary = "L1 Scout: send " + unit.getTypeId() + " to ("
                + Math.round(o.targetX) + "," + Math.round(o.targetY) + ") toward " + why;
        return o;
    }

    private DecisionOption hold() {
        DecisionOption o = new DecisionOption();
        o.id = HOLD;
        o.kind = "HOLD";
        o.hypothesis = "Because the single AI has no better tactical move, it should hold its units in place.";
        o.summary = "L1 Hold: keep unit positions";
        o.cost = 0;
        o.feasible = true;
        o.holdReason = HoldReason.ONLY_HOLD_LEGAL;
        return o;
    }

    /** Lower is better: cheap, fast, lightly-armed units scout. Runtime stats only, no names. */
    private static double scoutScore(ObservationSnapshot snap, UnitRuntimeState u) {
        UnitStat s = snap.stats == null ? null : snap.stats.resolve(u.getTypeId());
        if (s == null && snap.stats != null) {
            s = snap.stats.getOrUnknown(u.getTypeId(), u.getAirborne(), u.isBuilding());
        }
        double price = s == null ? 1000.0 : Economy.finite(s.price);
        double speed = s == null ? 0.0 : Economy.finite(s.speed);
        double hp = s == null ? 100.0 : Economy.finite(s.hp);
        return price * 0.05 - speed * 3.0 - (u.getAirborne() ? 30.0 : 0.0)
                - ((s != null && s.canAttack) ? 10.0 : 50.0) + hp * 0.002;
    }

    private static float clampX(ObservationSnapshot snap, float x) {
        float w = snap.worldWidth();
        return Math.max(snap.tileWidth, Math.min(Math.max(snap.tileWidth, w - snap.tileWidth), x));
    }

    private static float clampY(ObservationSnapshot snap, float y) {
        float h = snap.worldHeight();
        return Math.max(snap.tileHeight, Math.min(Math.max(snap.tileHeight, h - snap.tileHeight), y));
    }

    private static float[] nearestUnexplored(ObservationSnapshot snap, float fromX, float fromY) {
        if (snap.explored == null) return null;
        int h = snap.explored.length;
        int w = h == 0 ? 0 : snap.explored[0].length;
        if (w == 0) return null;
        int bestX = -1, bestY = -1;
        double bestD = Double.MAX_VALUE;
        for (int ty = 0; ty < h; ty++) {
            for (int tx = 0; tx < w; tx++) {
                if (snap.explored[ty][tx]) continue;
                float wx = (tx + 0.5f) * snap.tileWidth;
                float wy = (ty + 0.5f) * snap.tileHeight;
                double d = ContactTracker.dist2(fromX, fromY, wx, wy);
                if (d < bestD) { bestD = d; bestX = tx; bestY = ty; }
            }
        }
        if (bestX < 0) return null;
        return new float[]{(bestX + 0.5f) * snap.tileWidth, (bestY + 0.5f) * snap.tileHeight};
    }
}
