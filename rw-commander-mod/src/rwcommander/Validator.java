package rwcommander;

import io.github.rwx.mod.api.UnitRuntimeState;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Final legality vetoes, cooldowns, anti-flip-flop hysteresis and repeat caps. */
public final class Validator {
    private final CommanderConfig cfg;

    public Validator(CommanderConfig cfg) {
        this.cfg = cfg;
    }

    public void validate(ObservationSnapshot snap, List<DecisionOption> options,
                          Map<String, Long> cooldownUntil, long tick,
                          String lastPosture, long lastPostureChangeTick,
                          int consecutiveRepeats, boolean baseUnderAttack) {
        Set<Long> ownIds = new HashSet<>();
        for (UnitRuntimeState u : snap.own) {
            if (u.getRef() != null) ownIds.add(u.getRef().getInstanceId());
        }
        for (DecisionOption o : options) {
            o.vetoReason = null;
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
            } else if ((OptionGenerator.EXPAND.equals(o.id) || OptionGenerator.PRODUCE.equals(o.id)) && snap.credits < o.cost) {
                o.vetoReason = "not enough credits";
                continue;
            }
            if (o.targetX != null && o.targetY != null) {
                if (o.targetX < 0 || o.targetY < 0 || o.targetX > snap.worldWidth() || o.targetY > snap.worldHeight()) {
                    o.vetoReason = "target outside map";
                    continue;
                }
            }
            Long until = cooldownUntil.get(o.id);
            if (until != null && until > tick) {
                o.vetoReason = "cooldown (" + (until - tick) + " ticks left)";
                continue;
            }
            if (lastPosture != null && !lastPosture.equals(o.id)
                    && !OptionGenerator.HOLD.equals(lastPosture)
                    && tick - lastPostureChangeTick < cfg.dwellMinTicks) {
                boolean emergency = OptionGenerator.DEFEND.equals(o.id) && baseUnderAttack;
                if (!emergency) {
                    o.vetoReason = "dwell (" + (cfg.dwellMinTicks - (tick - lastPostureChangeTick)) + " ticks left)";
                    continue;
                }
            }
            if (lastPosture != null && lastPosture.equals(o.id) && consecutiveRepeats >= cfg.maxConsecutiveRepeats) {
                o.vetoReason = "repeat cap (" + consecutiveRepeats + ")";
                continue;
            }
        }
    }
}
