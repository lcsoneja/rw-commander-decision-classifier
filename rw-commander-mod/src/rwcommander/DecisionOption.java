package rwcommander;

import io.github.rwx.mod.api.UnitAvailableAction;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** One legal, priced decision bundle. */
public final class DecisionOption {
    public String id;
    public String kind;
    public String summary;
    public String hypothesis;
    public double cost;
    /** Full per-currency cost of the chosen action (credits, energy, custom resources), when known. */
    public Map<String, Double> resourceCost = new LinkedHashMap<>();
    /** Per-currency reserve that must remain unspent when this option is submitted. */
    public Map<String, Double> reserveCost = new LinkedHashMap<>();
    /** Economy quality at option-generation time (-1 when not applicable). */
    public double economyQuality = -1.0;
    public boolean economyDeferred;
    public String economyDeferReason = "";
    /** True when this option was selected by the income-first emergency override. */
    public boolean incomeFirstEmergency;
    public String targetTypeId;
    public UnitAvailableAction action;
    public List<Long> unitIds = new ArrayList<>();
    public Float targetX;
    public Float targetY;
    public Long targetEnemyId;
    public Long targetUnitId;
    /** Local attack-order diagnostics: 0..1 local win probability, own/enemy ratio and powers. */
    public Double localOrderOdds;
    public Double localPowerRatio;
    public Double localOwnPower;
    public Double localEnemyPower;
    public String localOrderTargetTypeId;
    public Integer localOrderUnits;
    /** LocalOrderOdds.STATUS_OK / STATUS_INSUFFICIENT_CONTACT / STATUS_INSUFFICIENT_ODDS. */
    public String localOrderStatus;
    /** Explicit classification when this option (or the selected option) is HOLD. */
    public String holdReason;
    /** Production role requirement matched by this option (BUILDER / ANTI_AIR / COMBAT / ARMY). */
    public String productionRole = "";
    /** Architecture utility score attached to the architecture's suggested option. */
    public Double utilityScore;
    /** Category 1 factor breakdown attached to the architecture's suggested option. */
    public String factorBreakdown = "";
    /** Explicit observable-facts hard feasibility gate result (decision-scoring phase). */
    public boolean hardFeasible = true;
    public String hardReason = "";
    /** Momentum and switch margin attached to the architecture's suggested option. */
    public Double momentumMultiplier;
    public Double momentumBonus;
    public Double switchMargin;

    public boolean feasible = true;
    public String infeasibleReason;
    public String vetoReason;
    /** Optional diagnostic note attached by feasibility checks. */
    public String note;

    public boolean vetoed() {
        return vetoReason != null;
    }

    public boolean canBeChosen() {
        return feasible && vetoReason == null;
    }

    @Override
    public String toString() {
        return id + (feasible ? "" : "(infeasible:" + infeasibleReason + ")")
                + (vetoReason == null ? "" : "(vetoed:" + vetoReason + ")");
    }
}
