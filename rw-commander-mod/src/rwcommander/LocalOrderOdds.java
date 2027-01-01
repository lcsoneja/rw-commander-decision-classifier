package rwcommander;

import io.github.rwx.mod.api.UnitRuntimeState;

import java.util.Locale;

/**
 * Evaluates an attack order locally: instead of comparing the army's total combat power with the
 * total visible enemy power, each visible enemy contact is scored with the own combat units near
 * that contact and the enemy units clustered with it. This prevents one far-away enemy from
 * making every local attack infeasible, and prevents a huge army elsewhere from making a bad
 * local attack look safe.
 */
public final class LocalOrderOdds {
    public static final double DEFAULT_OWN_RADIUS_PX = 1500.0;
    public static final double DEFAULT_ENEMY_CLUSTER_RADIUS_PX = 600.0;
    public static final String STATUS_OK = "ok";
    public static final String STATUS_INSUFFICIENT_CONTACT = "insufficient_contact";
    public static final String STATUS_INSUFFICIENT_ODDS = "insufficient_odds";
    private static final double EPS = 1e-9;

    /** Explicit result status: ok, insufficient_contact, or insufficient_odds. */
    public String status = STATUS_INSUFFICIENT_CONTACT;
    /** True only when a visible enemy contact with a position was evaluated. */
    public boolean contactAvailable;
    public Long targetEnemyId;
    public String targetTypeId = "";
    public float targetX;
    public float targetY;
    public double localOwnPower;
    public double localEnemyPower;
    /** Own / local-enemy power ratio (finite; capped at 999 when local enemy power is zero). */
    public double localPowerRatio;
    /** 0..1 local win probability proxy: own / (own + local enemy). */
    public double winProbability;
    public int localOwnUnits;
    public int localEnemyUnits;
    public double distanceToBase;
    public boolean feasible;
    public double ownRadiusPx;
    public double enemyClusterRadiusPx;

    public static double powerOf(ObservationSnapshot snap, UnitRuntimeState u) {
        if (snap == null || u == null) return 0.0;
        try {
            if (snap.counters != null) return Math.max(0.0, snap.counters.power(u.getTypeId()));
        } catch (Throwable ignored) {
        }
        try {
            if (snap.stats != null) {
                UnitStat s = snap.stats.resolve(u.getTypeId());
                if (s != null) return Math.max(0.0, Math.max(50.0, s.price));
            }
        } catch (Throwable ignored) {
        }
        return UnitStatTable.UNKNOWN_PRICE;
    }

    /**
     * Explicit insufficient-contact result. Never uses unseen enemies as an assumption of safety:
     * contactAvailable=false, feasible=false, and no numeric odds are fabricated.
     */
    public static LocalOrderOdds insufficientContact(String detail) {
        LocalOrderOdds r = new LocalOrderOdds();
        r.status = STATUS_INSUFFICIENT_CONTACT;
        r.contactAvailable = false;
        r.feasible = false;
        r.targetTypeId = detail == null ? "" : detail;
        r.localOwnUnits = 0;
        r.localEnemyUnits = 0;
        r.localOwnPower = 0.0;
        r.localEnemyPower = 0.0;
        r.localPowerRatio = 0.0;
        r.winProbability = 0.0;
        return r;
    }

    /**
     * Selects the visible enemy contact with the best local own/enemy odds.
     * Always returns a non-null result; when no visible contact with a position exists it
     * returns an explicit insufficient-contact result instead of null/silent HOLD.
     */
    public static LocalOrderOdds selectBest(ObservationSnapshot snap, double ownRadiusPx,
                                            double enemyClusterRadiusPx,
                                            double attackPowerRatio) {
        if (snap == null || snap.visibleEnemies == null || snap.visibleEnemies.isEmpty()) {
            return insufficientContact("no visible enemy contact");
        }
        double ownRadius = ownRadiusPx > 0 ? ownRadiusPx : DEFAULT_OWN_RADIUS_PX;
        double clusterRadius = enemyClusterRadiusPx > 0
                ? enemyClusterRadiusPx : DEFAULT_ENEMY_CLUSTER_RADIUS_PX;
        double threshold = Double.isNaN(attackPowerRatio) || attackPowerRatio <= 0
                ? 0.75 : attackPowerRatio;

        LocalOrderOdds best = null;
        for (UnitRuntimeState enemy : snap.visibleEnemies) {
            if (enemy == null || enemy.getPosition() == null) continue;
            LocalOrderOdds c = evaluate(snap, enemy, ownRadius, clusterRadius, threshold);
            if (best == null || better(c, best)) best = c;
        }
        if (best == null) return insufficientContact("visible enemy has no position");
        best.contactAvailable = true;
        best.status = best.feasible ? STATUS_OK : STATUS_INSUFFICIENT_ODDS;
        return best;
    }

    private static LocalOrderOdds evaluate(ObservationSnapshot snap, UnitRuntimeState target,
                                            double ownRadius, double clusterRadius, double threshold) {
        LocalOrderOdds c = new LocalOrderOdds();
        c.ownRadiusPx = ownRadius;
        c.enemyClusterRadiusPx = clusterRadius;
        c.targetEnemyId = target.getRef() == null ? null : target.getRef().getInstanceId();
        c.targetTypeId = target.getTypeId() == null ? "" : target.getTypeId();
        c.targetX = target.getPosition().getX();
        c.targetY = target.getPosition().getY();
        c.distanceToBase = ContactTracker.dist(c.targetX, c.targetY, snap.baseX, snap.baseY);

        // Enemy units close enough to defend the same contact form the local enemy force.
        if (snap.visibleEnemies != null) {
            for (UnitRuntimeState e : snap.visibleEnemies) {
                if (e == null || e.getPosition() == null) continue;
                if (ContactTracker.dist(c.targetX, c.targetY,
                        e.getPosition().getX(), e.getPosition().getY()) <= clusterRadius) {
                    c.localEnemyPower += powerOf(snap, e);
                    c.localEnemyUnits++;
                }
            }
        }
        // Only own combat units near the contact can execute this local order.
        if (snap.own != null) {
            for (UnitRuntimeState u : snap.own) {
                if (u == null || u.isBuilding() || u.isBuilder() || u.getPosition() == null) continue;
                if (ContactTracker.dist(c.targetX, c.targetY,
                        u.getPosition().getX(), u.getPosition().getY()) <= ownRadius) {
                    c.localOwnPower += powerOf(snap, u);
                    c.localOwnUnits++;
                }
            }
        }
        c.localOwnPower = Economy.finite(c.localOwnPower);
        c.localEnemyPower = Economy.finite(c.localEnemyPower);
        c.localPowerRatio = c.localEnemyPower <= EPS
                ? (c.localOwnPower > EPS ? 999.0 : 0.0)
                : c.localOwnPower / c.localEnemyPower;
        double total = c.localOwnPower + c.localEnemyPower;
        c.winProbability = total > EPS ? c.localOwnPower / total : 0.0;
        c.feasible = c.localOwnUnits > 0 && c.localOwnPower >= c.localEnemyPower * threshold;
        return c;
    }

    private static boolean better(LocalOrderOdds a, LocalOrderOdds b) {
        int cmp = Double.compare(a.winProbability, b.winProbability);
        if (cmp != 0) return cmp > 0;
        cmp = Double.compare(b.distanceToBase, a.distanceToBase);
        if (cmp != 0) return cmp > 0;
        long aid = a.targetEnemyId == null ? Long.MAX_VALUE : a.targetEnemyId;
        long bid = b.targetEnemyId == null ? Long.MAX_VALUE : b.targetEnemyId;
        return aid < bid;
    }

    public void applyTo(DecisionOption o) {
        if (o == null) return;
        o.localOrderStatus = status;
        if (!contactAvailable) return;
        o.localOrderOdds = winProbability;
        o.localPowerRatio = localPowerRatio;
        o.localOwnPower = localOwnPower;
        o.localEnemyPower = localEnemyPower;
        o.localOrderTargetTypeId = targetTypeId;
        o.localOrderUnits = localOwnUnits;
    }

    public String summary() {
        if (!contactAvailable) {
            return "status=" + status + (targetTypeId.isEmpty() ? "" : " detail=" + targetTypeId);
        }
        return "target=" + targetTypeId
                + " status=" + status
                + " odds=" + String.format(Locale.ROOT, "%.3f", winProbability)
                + " ratio=" + String.format(Locale.ROOT, "%.2f", localPowerRatio)
                + " own=" + Math.round(localOwnPower)
                + " localEnemy=" + Math.round(localEnemyPower)
                + " localOwnUnits=" + localOwnUnits
                + " localEnemyUnits=" + localEnemyUnits;
    }
}
