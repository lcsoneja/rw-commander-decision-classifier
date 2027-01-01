package rwcommander;

import io.github.rwx.mod.api.UnitRuntimeState;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Logging-only order persistence sampler. It never changes decisions or commands.
 *
 * <p>For every accepted non-HOLD ActionExecutor submission it records, at submit time and at +30
 * and +120 ticks, each unit's position and {@code currentTargetId}. Because the mod API exposes
 * only those fields (not the full engine command state), all ratios here are explicitly proxies:
 * "moving closer" means the Euclidean distance to the option target decreased by more than
 * {@link #CLOSER_EPSILON_PX}; "retaining target" means {@code currentTargetId} stayed equal to the
 * submit-time value when that value was non-null.</p>
 */
public final class OrderPersistenceTracker {
    public static final int SAMPLE_30_TICKS = 30;
    public static final int SAMPLE_120_TICKS = 120;
    public static final float AT_TARGET_EPSILON_PX = 40f;
    public static final float CLOSER_EPSILON_PX = 0.5f;

    public static final class OptionSummary {
        public final String optionId;
        public int orders;
        public int unitsSubmitted;
        public int pending30;
        public int pending120;
        public int evaluated30;
        public int alivePositional30;
        public int movingCloser30;
        public int atTarget30;
        public int nonPositional30;
        public int dead30;
        public int missing30;
        public int retainEligible30;
        public int retained30;
        public int evaluated120;
        public int alivePositional120;
        public int movingCloser120;
        public int atTarget120;
        public int nonPositional120;
        public int dead120;
        public int missing120;
        public int retainEligible120;
        public int retained120;

        OptionSummary(String optionId) {
            this.optionId = optionId;
        }
    }

    private static final class Sample {
        String optionId;
        String kind;
        long submitTick;
        long unitId;
        boolean positional;
        boolean foundAtSubmit;
        float startX;
        float startY;
        Float targetX;
        Float targetY;
        Long initialTargetId;
        double initialDistance;
        boolean initiallyAtTarget;
        boolean resolved30;
        boolean resolved120;
    }

    private static final class Outcome {
        boolean missing;
        boolean dead;
        boolean nonPositional;
        boolean atTarget;
        boolean movingCloser;
        boolean retainEligible;
        boolean retained;
    }

    private static final class Delta {
        final String optionId;
        final int lag;
        int evaluated;
        int alivePositional;
        int movingCloser;
        int atTarget;
        int nonPositional;
        int dead;
        int missing;
        int retainEligible;
        int retained;

        Delta(String optionId, int lag) {
            this.optionId = optionId;
            this.lag = lag;
        }
    }

    private final boolean enabled;
    private final List<Sample> samples = new ArrayList<>();
    private final Map<String, OptionSummary> summaries = new LinkedHashMap<>();

    public OrderPersistenceTracker(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void reset() {
        samples.clear();
        summaries.clear();
    }

    public Map<String, OptionSummary> summaries() {
        return summaries;
    }

    public OptionSummary summaryFor(String optionId) {
        return summaries.get(optionId);
    }

    public int pendingCount() {
        return samples.size();
    }

    /** True for actions whose target is a world position. */
    public static boolean isPositional(String kind) {
        if (kind == null) return false;
        String k = kind.toUpperCase(Locale.ROOT);
        return k.equals("MOVE") || k.equals("ATTACK_MOVE") || k.equals("ATTACK")
                || k.equals("GUARD") || k.equals("GUARD_UNIT") || k.equals("PATROL")
                || k.equals("SCOUT") || k.equals("RETREAT");
    }

    /**
     * Records an accepted non-HOLD ActionExecutor submission. Safe to call for every accepted
     * order: HOLD orders and disabled runs are ignored.
     */
    public List<String> recordAccepted(DecisionOption option, ObservationSnapshot snap, long tick) {
        List<String> out = new ArrayList<>();
        if (!enabled || option == null) return out;
        if (OptionGenerator.HOLD.equals(option.id) || "HOLD".equalsIgnoreCase(option.kind)) return out;

        String optionId = option.id == null ? "unknown" : option.id;
        String kind = option.kind == null ? "" : option.kind;
        OptionSummary summary = summaries.get(optionId);
        if (summary == null) {
            summary = new OptionSummary(optionId);
            summaries.put(optionId, summary);
        }
        summary.orders++;

        Set<Long> uniqueUnits = new LinkedHashSet<>();
        if (option.unitIds != null) {
            for (Long id : option.unitIds) {
                if (id != null) uniqueUnits.add(id);
            }
        }
        Map<Long, UnitRuntimeState> own = indexOwn(snap);
        if (snap == null) own.clear();

        boolean positional = isPositional(kind);
        for (Long unitId : uniqueUnits) {
            UnitRuntimeState u = own.get(unitId);
            Sample s = new Sample();
            s.optionId = optionId;
            s.kind = kind;
            s.submitTick = tick;
            s.unitId = unitId;
            s.positional = positional;
            s.targetX = option.targetX;
            s.targetY = option.targetY;
            if (u != null && u.getPosition() != null) {
                s.foundAtSubmit = true;
                s.startX = u.getPosition().getX();
                s.startY = u.getPosition().getY();
                s.initialTargetId = u.getCurrentTargetId();
                if (s.initialTargetId == null) s.initialTargetId = -1L;
                if (s.initialTargetId != null && s.initialTargetId < 0L) s.initialTargetId = null;
            }
            if (s.foundAtSubmit && positional && s.targetX != null && s.targetY != null) {
                s.initialDistance = Math.hypot((double) s.targetX - s.startX,
                        (double) s.targetY - s.startY);
                s.initiallyAtTarget = s.initialDistance <= AT_TARGET_EPSILON_PX;
            }
            samples.add(s);
            summary.unitsSubmitted++;
            summary.pending30++;
            summary.pending120++;
        }

        out.add("[RWCommander] order-persistence submitted option=" + optionId
                + " kind=" + kind + " units=" + uniqueUnits.size()
                + " positional=" + positional
                + " target=" + (option.targetX == null || option.targetY == null ? "n/a"
                        : "(" + Math.round(option.targetX) + "," + Math.round(option.targetY) + ")")
                + " tick=" + tick);
        return out;
    }

    /**
     * Resolves due +30/+120 samples from a fresh fog-legal snapshot. Returns one aggregate log
     * line per option/lag resolved in this call.
     */
    public List<String> update(ObservationSnapshot snap, long tick) {
        List<String> out = new ArrayList<>();
        if (!enabled || snap == null || samples.isEmpty()) return out;
        Map<Long, UnitRuntimeState> own = indexOwn(snap);
        Map<String, Delta> deltas = new LinkedHashMap<>();
        Iterator<Sample> it = samples.iterator();
        while (it.hasNext()) {
            Sample s = it.next();
            if (!s.resolved30 && tick >= s.submitTick + SAMPLE_30_TICKS) {
                Outcome o = evaluate(s, own);
                apply(summaries.get(s.optionId), 30, o);
                Delta d = deltas.get(s.optionId + "|30");
                if (d == null) {
                    d = new Delta(s.optionId, 30);
                    deltas.put(s.optionId + "|30", d);
                }
                accumulate(d, o);
                s.resolved30 = true;
            }
            if (!s.resolved120 && tick >= s.submitTick + SAMPLE_120_TICKS) {
                Outcome o = evaluate(s, own);
                apply(summaries.get(s.optionId), 120, o);
                Delta d = deltas.get(s.optionId + "|120");
                if (d == null) {
                    d = new Delta(s.optionId, 120);
                    deltas.put(s.optionId + "|120", d);
                }
                accumulate(d, o);
                s.resolved120 = true;
            }
            if (s.resolved30 && s.resolved120) it.remove();
        }
        for (Delta d : deltas.values()) {
            out.add(logDelta(d));
        }
        return out;
    }

    /** Formats all cumulative per-option summaries for PerformanceReport/logs. */
    public List<String> reportLines() {
        List<String> lines = new ArrayList<>();
        for (OptionSummary s : summaries.values()) {
            lines.add(String.format(Locale.ROOT,
                    "[RWCommander] order-persistence option=%s orders=%d unitsSubmitted=%d pending30=%d pending120=%d",
                    s.optionId, s.orders, s.unitsSubmitted, s.pending30, s.pending120));
            lines.add(String.format(Locale.ROOT,
                    "[RWCommander] order-persistence %s +30: evaluated=%d alivePositional=%d "
                            + "movingCloser=%d/%d (%s) atTarget=%d nonPositional=%d dead=%d missing=%d "
                            + "retainEligible=%d retainingTargetId=%d/%d (%s)",
                    s.optionId, s.evaluated30, s.alivePositional30, s.movingCloser30, s.alivePositional30,
                    pct(s.movingCloser30, s.alivePositional30), s.atTarget30, s.nonPositional30,
                    s.dead30, s.missing30, s.retainEligible30, s.retained30, s.retainEligible30,
                    pct(s.retained30, s.retainEligible30)));
            lines.add(String.format(Locale.ROOT,
                    "[RWCommander] order-persistence %s +120: evaluated=%d alivePositional=%d "
                            + "movingCloser=%d/%d (%s) atTarget=%d nonPositional=%d dead=%d missing=%d "
                            + "retainEligible=%d retainingTargetId=%d/%d (%s)",
                    s.optionId, s.evaluated120, s.alivePositional120, s.movingCloser120, s.alivePositional120,
                    pct(s.movingCloser120, s.alivePositional120), s.atTarget120, s.nonPositional120,
                    s.dead120, s.missing120, s.retainEligible120, s.retained120, s.retainEligible120,
                    pct(s.retained120, s.retainEligible120)));
        }
        return lines;
    }

    private static Map<Long, UnitRuntimeState> indexOwn(ObservationSnapshot snap) {
        Map<Long, UnitRuntimeState> own = new LinkedHashMap<>();
        if (snap == null || snap.own == null) return own;
        for (UnitRuntimeState u : snap.own) {
            if (u != null && u.getRef() != null) own.put(u.getRef().getInstanceId(), u);
        }
        return own;
    }

    private static Outcome evaluate(Sample s, Map<Long, UnitRuntimeState> own) {
        Outcome o = new Outcome();
        UnitRuntimeState u = own.get(s.unitId);
        if (u == null) {
            o.missing = true;
            return o;
        }
        // RWX's BaseBuilding.updateAliveState() forces isAlive=false for every building, so
        // UnitRuntimeState.alive is only meaningful for mobile units. Buildings/factories are
        // dead only when destroyed; treating alive=false as death misclassified every live
        // produce order (factory/command center) at +30/+120 ticks.
        if (u.getDestroyed() || (!u.isBuilding() && !u.getAlive())) {
            o.dead = true;
            return o;
        }
        if (s.initialTargetId != null) {
            o.retainEligible = true;
            o.retained = s.initialTargetId.equals(u.getCurrentTargetId());
        }
        if (!s.positional || s.targetX == null || s.targetY == null || u.getPosition() == null
                || !s.foundAtSubmit) {
            o.nonPositional = true;
            return o;
        }
        if (s.initiallyAtTarget) {
            o.atTarget = true;
            o.movingCloser = true;
            return o;
        }
        double distance = Math.hypot((double) s.targetX - u.getPosition().getX(),
                (double) s.targetY - u.getPosition().getY());
        o.movingCloser = distance < s.initialDistance - CLOSER_EPSILON_PX;
        return o;
    }

    private static void apply(OptionSummary s, int lag, Outcome o) {
        if (s == null) return;
        if (lag == SAMPLE_30_TICKS) {
            s.pending30 = Math.max(0, s.pending30 - 1);
            s.evaluated30++;
            if (o.dead) s.dead30++;
            if (o.missing) s.missing30++;
            if (o.nonPositional) s.nonPositional30++;
            if (o.atTarget) s.atTarget30++;
            if (o.movingCloser) s.movingCloser30++;
            if (!o.dead && !o.missing && !o.nonPositional) s.alivePositional30++;
            if (o.retainEligible) {
                s.retainEligible30++;
                if (o.retained) s.retained30++;
            }
        } else {
            s.pending120 = Math.max(0, s.pending120 - 1);
            s.evaluated120++;
            if (o.dead) s.dead120++;
            if (o.missing) s.missing120++;
            if (o.nonPositional) s.nonPositional120++;
            if (o.atTarget) s.atTarget120++;
            if (o.movingCloser) s.movingCloser120++;
            if (!o.dead && !o.missing && !o.nonPositional) s.alivePositional120++;
            if (o.retainEligible) {
                s.retainEligible120++;
                if (o.retained) s.retained120++;
            }
        }
    }

    private static void accumulate(Delta d, Outcome o) {
        d.evaluated++;
        if (o.dead) d.dead++;
        if (o.missing) d.missing++;
        if (o.nonPositional) d.nonPositional++;
        if (o.atTarget) d.atTarget++;
        if (o.movingCloser) d.movingCloser++;
        if (!o.dead && !o.missing && !o.nonPositional) d.alivePositional++;
        if (o.retainEligible) {
            d.retainEligible++;
            if (o.retained) d.retained++;
        }
    }

    private static String logDelta(Delta d) {
        return String.format(Locale.ROOT,
                "[RWCommander] order-persistence sample %s +%d: evaluated=%d alivePositional=%d "
                        + "movingCloser=%d/%d (%s) atTarget=%d nonPositional=%d dead=%d missing=%d "
                        + "retainEligible=%d retainingTargetId=%d/%d (%s)",
                d.optionId, d.lag, d.evaluated, d.alivePositional, d.movingCloser, d.alivePositional,
                pct(d.movingCloser, d.alivePositional), d.atTarget, d.nonPositional, d.dead, d.missing,
                d.retainEligible, d.retained, d.retainEligible, pct(d.retained, d.retainEligible));
    }

    private static String pct(int num, int den) {
        if (den <= 0) return "n/a";
        return String.format(Locale.ROOT, "%.1f%%", 100.0 * num / den);
    }
}
