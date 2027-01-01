package rwcommander;

import io.github.rwx.mod.api.UnitRuntimeState;
import rwcommander.engine.EconomyQuality;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Final legality vetoes only.
 *
 * <p>Posture stability (minimum lock time, switch margin and emergency override) is owned by
 * {@code rwcommander.engine.HysteresisLock} inside {@code DecisionDecoder}. {@code Validator}
 * deliberately does not implement dwell timers, cooldowns or repeat caps: those gates used to
 * stack on top of the hysteresis lock and could veto a legal, useful order for a different reason.
 */
public final class Validator {

    public Validator() {
    }

    public Validator(CommanderConfig cfg) {
        // Kept for callers that still construct the validator with a config; legality no longer
        // depends on anti-flip-flop tuning values.
    }

    /**
     * Stamps {@code vetoReason} on options that are no longer legal.
     * HOLD and already infeasible options are left untouched.
     */
    public void validate(ObservationSnapshot snap, List<DecisionOption> options) {
        if (snap == null || options == null) return;
        Set<Long> ownIds = new HashSet<>();
        for (UnitRuntimeState u : snap.own) {
            if (u != null && u.getRef() != null) ownIds.add(u.getRef().getInstanceId());
        }
        for (DecisionOption o : options) {
            if (o == null) continue;
            // Preserve an upstream veto (e.g. FeasibilityGuard ran before Validator).
            if (o.vetoReason != null) continue;
            if (!o.feasible) continue;
            if (OptionGenerator.HOLD.equals(o.id)) continue;

            if (!"HOLD".equals(o.kind) && o.unitIds.isEmpty()) {
                o.vetoReason = "no unit available";
                continue;
            }
            boolean missing = false;
            for (Long id : o.unitIds) {
                if (id == null || !ownIds.contains(id)) { missing = true; break; }
            }
            if (missing) {
                o.vetoReason = "unit no longer available";
                continue;
            }
            if (!o.resourceCost.isEmpty()) {
                if (!snap.canAfford(o.resourceCost)) {
                    o.vetoReason = "not enough resources (" + snap.shortfall(o.resourceCost) + ")";
                    continue;
                }
            } else if ((OptionGenerator.EXPAND.equals(o.id) || OptionGenerator.PRODUCE.equals(o.id))
                    && snap.credits < o.cost) {
                o.vetoReason = "not enough credits";
                continue;
            }
            if (o.reserveCost != null && !o.reserveCost.isEmpty()) {
                java.util.Map<String, Double> reserveCost = EconomyQuality.effectiveCost(
                        o.resourceCost, o.reserveCost, o.cost);
                if (!EconomyQuality.canAffordWithReserve(snap, reserveCost, o.reserveCost)) {
                    o.vetoReason = "reserved by economy policy ("
                            + EconomyQuality.reserveShortfall(snap, reserveCost, o.reserveCost) + ")";
                    continue;
                }
            }
            if (o.targetX != null && o.targetY != null) {
                if (o.targetX < 0 || o.targetY < 0
                        || o.targetX > snap.worldWidth() || o.targetY > snap.worldHeight()) {
                    o.vetoReason = "target outside map";
                    continue;
                }
            }
        }
    }

    /**
     * Backward-compatible signature for older probes/callers. The anti-flip-flop arguments are
     * ignored because {@code HysteresisLock} now owns posture stability.
     */
    @Deprecated
    public void validate(ObservationSnapshot snap, List<DecisionOption> options,
                          Map<String, Long> ignoredCooldownUntil, long ignoredTick,
                          String ignoredLastPosture, long ignoredLastPostureChangeTick,
                          int ignoredConsecutiveRepeats, boolean ignoredBaseUnderAttack) {
        validate(snap, options);
    }
}
