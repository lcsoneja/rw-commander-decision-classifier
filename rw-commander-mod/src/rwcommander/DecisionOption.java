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
    public String targetTypeId;
    public UnitAvailableAction action;
    public List<Long> unitIds = new ArrayList<>();
    public Float targetX;
    public Float targetY;
    public Long targetEnemyId;
    public Long targetUnitId;

    public boolean feasible = true;
    public String infeasibleReason;
    public String vetoReason;

    // classifier results
    public float entailment = -1f;
    public float neutral = -1f;
    public float contradiction = -1f;
    public double score = -1d;
    public double latencyMs = -1d;
    public boolean cacheHit;
    public String classifierNote;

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
