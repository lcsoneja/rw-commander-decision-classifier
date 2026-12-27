package rwcommander.arch;

import io.github.rwx.mod.api.UnitRuntimeState;
import rwcommander.ObservationSnapshot;

import java.util.Locale;

/**
 * Linear economy projection over 2, 5 and 10 minutes, minus queued spending.
 * Uses only the team's own credits/income and the derived mod profile.
 */
public final class EconomyProjector {
    public static final class Projection {
        public final double creditsNow;
        public final double incomePerMin;
        public final double queuedSpendEstimate;
        public final double creditsAt2m;
        public final double creditsAt5m;
        public final double creditsAt10m;
        public final double bestPaybackSeconds;
        public final int affordableTypes;

        Projection(double creditsNow, double incomePerMin, double queuedSpendEstimate,
                    double creditsAt2m, double creditsAt5m, double creditsAt10m,
                    double bestPaybackSeconds, int affordableTypes) {
            this.creditsNow = creditsNow;
            this.incomePerMin = incomePerMin;
            this.queuedSpendEstimate = queuedSpendEstimate;
            this.creditsAt2m = creditsAt2m;
            this.creditsAt5m = creditsAt5m;
            this.creditsAt10m = creditsAt10m;
            this.bestPaybackSeconds = bestPaybackSeconds;
            this.affordableTypes = affordableTypes;
        }

        public String summary() {
            return "credits=" + Math.round(creditsNow)
                    + " income/min=" + String.format(Locale.ROOT, "%.0f", incomePerMin)
                    + " queuedSpend=" + Math.round(queuedSpendEstimate)
                    + " +2m=" + Math.round(creditsAt2m)
                    + " +5m=" + Math.round(creditsAt5m)
                    + " +10m=" + Math.round(creditsAt10m)
                    + " bestPaybackSec=" + (Double.isInfinite(bestPaybackSeconds) ? "n/a"
                    : String.format(Locale.ROOT, "%.0f", bestPaybackSeconds))
                    + " affordableTypes=" + affordableTypes;
        }
    }

    public static Projection project(ObservationSnapshot snap, ModProfile profile, double queuedSpendEstimate) {
        if (snap == null) return new Projection(0, 0, 0, 0, 0, 0, Double.POSITIVE_INFINITY, 0);
        ModProfile prof = profile == null ? ModProfile.empty() : profile;
        double credits = Math.max(0.0, snap.primaryBalance());
        double income = Math.max(0.0, snap.incomePerMin);
        double queued = Math.max(0.0, queuedSpendEstimate);
        double bestPayback = Double.POSITIVE_INFINITY;
        int affordable = 0;
        for (UnitProfile p : prof.all()) {
            if (p.cost > 0 && p.cost <= credits) affordable++;
            if (p.incomePerMin > 0) bestPayback = Math.min(bestPayback, p.paybackTimeSeconds());
        }
        return new Projection(credits, income, queued,
                projectedCredits(credits, income, 2.0, queued),
                projectedCredits(credits, income, 5.0, queued),
                projectedCredits(credits, income, 10.0, queued),
                bestPayback, affordable);
    }

    /** Linear projection: max(0, credits + incomePerMin * minutes / 60 - queuedSpend). */
    public static double projectedCredits(double credits, double incomePerMin, double minutes,
                                           double queuedSpendEstimate) {
        return Math.max(0.0, credits + incomePerMin * (minutes / 60.0) - queuedSpendEstimate);
    }

    /**
     * Conservative estimate of money already committed to queues: for factory-type buildings
     * currently constructing, a small fraction of the cheapest production cost.
     */
    public static double estimateQueuedSpend(ObservationSnapshot snap, ModProfile profile) {
        if (snap == null) return 0.0;
        ModProfile prof = profile == null ? ModProfile.empty() : profile;
        double cheapest = Double.MAX_VALUE;
        for (UnitProfile p : prof.all()) {
            if (!p.building && p.cost > 0) cheapest = Math.min(cheapest, p.cost);
        }
        if (cheapest == Double.MAX_VALUE) return 0.0;
        double estimate = 0.0;
        for (UnitRuntimeState u : snap.own) {
            if (u == null) continue;
            if (u.isFactory() && u.getConstructionProgress() > 0f && u.getConstructionProgress() < 1f) {
                estimate += cheapest;
            }
        }
        return estimate;
    }
}
