package rwcommander;

import io.github.rwx.mod.api.UnitRuntimeState;

import java.util.Collections;

/**
 * Shared, generic target selection for every command path (layers 1 and 2).
 * Target choice is deterministic and based only on fog-legal visible units and live stats.
 */
public final class TargetSelector {
    /** Generous JVM safety cap for batched unit ids; no gameplay-sized cap is applied. */
    public static final int MAX_UNITS_PER_ORDER = 128;

    private TargetSelector() {
    }

    /** Primary target: nearest visible enemy to the base (tie-break by type id, then instance id). */
    public static UnitRuntimeState selectPrimaryTarget(ObservationSnapshot snap) {
        if (snap == null || snap.visibleEnemies == null || snap.visibleEnemies.isEmpty()) return null;
        UnitRuntimeState best = null;
        double bestDist = Double.MAX_VALUE;
        for (UnitRuntimeState e : snap.visibleEnemies) {
            if (e == null || e.getPosition() == null || e.getRef() == null) continue;
            double d = ContactTracker.dist(e.getPosition().getX(), e.getPosition().getY(), snap.baseX, snap.baseY);
            if (d < bestDist - 1e-6
                    || (Math.abs(d - bestDist) <= 1e-6 && compareTie(e, best) < 0)) {
                bestDist = d;
                best = e;
            }
        }
        return best;
    }

    /** Shared order-size limiter: only the JVM safety cap, never a small gameplay cap. */
    public static int orderSize(int available) {
        return Math.max(0, Math.min(available, MAX_UNITS_PER_ORDER));
    }

    private static int compareTie(UnitRuntimeState a, UnitRuntimeState b) {
        if (a == null) return 1;
        if (b == null) return -1;
        String at = a.getTypeId() == null ? "" : a.getTypeId();
        String bt = b.getTypeId() == null ? "" : b.getTypeId();
        int c = at.compareTo(bt);
        if (c != 0) return c;
        return Long.compare(a.getRef() == null ? 0L : a.getRef().getInstanceId(),
                b.getRef() == null ? 0L : b.getRef().getInstanceId());
    }
}
