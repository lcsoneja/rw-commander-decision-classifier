package rwcommander.engine;

import rwcommander.DecisionOption;
import rwcommander.LocalOrderOdds;
import rwcommander.ObservationSnapshot;

import java.util.Locale;

/**
 * Explicit hard feasibility gate for Category 1 scoring. It checks only observable facts already
 * present in the current fog-legal snapshot and option:
 * <ul>
 *   <li>the option exists and has finite coordinates;</li>
 *   <li>a local-order attack/engage does not carry an explicit insufficient-contact or
 *       insufficient-odds status (unseen enemies are never assumed absent);</li>
 *   <li>a movement/attack option has a real observed target and at least one selected unit;</li>
 *   <li>a target with coordinates lies inside the known map bounds.</li>
 * </ul>
 * It never reads hidden units, hidden resource pools, or any global enemy information.
 * Resource, action, reachability and hazard checks remain in {@link FeasibilityGuard}.
 */
public final class HardFeasibilityGate {
    public static final class Result {
        public final boolean allowed;
        public final String reason;

        private Result(boolean allowed, String reason) {
            this.allowed = allowed;
            this.reason = reason == null ? "" : reason;
        }

        public static Result ok() {
            return new Result(true, "");
        }

        public static Result veto(String reason) {
            return new Result(false, reason == null || reason.isEmpty() ? "infeasible" : reason);
        }
    }

    private HardFeasibilityGate() {
    }

    public static Result check(ObservationSnapshot snap, DecisionOption o) {
        if (o == null) return Result.veto("no option");
        if ("HOLD".equals(o.kind)) return Result.ok();
        if (snap == null) return Result.veto("no observation");

        boolean hasTarget = o.targetX != null && o.targetY != null;
        if ((o.targetX != null && !finite(o.targetX))
                || (o.targetY != null && !finite(o.targetY))) {
            return Result.veto("non-finite target coordinates");
        }
        if (hasTarget) {
            double w = snap.worldWidth();
            double h = snap.worldHeight();
            if (w > 0 && h > 0) {
                double eps = 1.0;
                if (o.targetX < -eps || o.targetY < -eps
                        || o.targetX > w + eps || o.targetY > h + eps) {
                    return Result.veto("target outside observed map bounds ("
                            + fmt(o.targetX) + "," + fmt(o.targetY) + ")");
                }
            }
        }

        String los = o.localOrderStatus == null ? "" : o.localOrderStatus;
        if (LocalOrderOdds.STATUS_INSUFFICIENT_CONTACT.equals(los)) {
            return Result.veto("insufficient visible contact for local order");
        }
        if (LocalOrderOdds.STATUS_INSUFFICIENT_ODDS.equals(los)) {
            return Result.veto("local power ratio below attackPowerRatio");
        }

        if ("ATTACK_MOVE".equals(o.kind)) {
            if (!hasTarget) return Result.veto("no observed target for attack-move");
            if (o.unitIds == null || o.unitIds.isEmpty()) {
                return Result.veto("no selected unit for attack-move");
            }
        }
        return Result.ok();
    }

    private static boolean finite(float v) {
        return !Float.isNaN(v) && !Float.isInfinite(v);
    }

    private static String fmt(float v) {
        return String.format(Locale.ROOT, "%.1f", v);
    }
}
