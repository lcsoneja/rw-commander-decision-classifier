package rwcommander;

import io.github.rwx.mod.api.UnitAvailableAction;
import io.github.rwx.mod.api.UnitRuntimeState;
import io.github.rwx.mod.api.WorldPosition;
import rwcommander.arch.ModProfile;
import rwcommander.arch.TacticalMapState;
import rwcommander.arch.UnitProfile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Immutable-ish snapshot of the legal information available at one decision tick. */
public final class ObservationSnapshot {
    public static final class PoolInfo {
        public final float x;
        public final float y;
        public final boolean claimed;
        public final double distanceToBase;
        /** True when another allied commander has claimed this pool for expansion. */
        public final boolean claimedByAlly;
        /** Team id holding the allied claim, or -1 when none. */
        public final int claimedByTeam;
        /** Option id that created the allied claim (e.g. expand), or empty. */
        public final String claimedByOption;

        public PoolInfo(float x, float y, boolean claimed, double distanceToBase) {
            this(x, y, claimed, distanceToBase, false, -1, "");
        }

        public PoolInfo(float x, float y, boolean claimed, double distanceToBase,
                         boolean claimedByAlly, int claimedByTeam, String claimedByOption) {
            this.x = x;
            this.y = y;
            this.claimed = claimed;
            this.distanceToBase = distanceToBase;
            this.claimedByAlly = claimedByAlly;
            this.claimedByTeam = claimedByTeam;
            this.claimedByOption = claimedByOption == null ? "" : claimedByOption;
        }
    }

    public long tick;
    public long frameId;
    public String matchId = "";
    public int targetTeam;
    public int mapWidthTiles = 110;
    public int mapHeightTiles = 110;
    public float tileWidth = 20f;
    public float tileHeight = 20f;
    public double credits;
    public double energy;
    /** Every currency balance exposed by runtime state at this decision (credits, energy, custom resources). */
    public Map<String, Double> resources = new java.util.LinkedHashMap<>();
    /** Per-currency production rate of all controlled units at this decision. */
    public Map<String, Double> production = new java.util.LinkedHashMap<>();
    /** Non-fatal generic-parser warnings surfaced in the journal/report. */
    public List<String> warnings = new ArrayList<>();
    public double incomePerMin;
    public float baseX;
    public float baseY;
    public boolean terminal;
    public boolean defeated;
    public String fogNote = "";
    public String configNote = "";
    public String summaryText = "";
    public int summaryWords = 0;

    public List<UnitRuntimeState> own = new ArrayList<>();
    public List<UnitRuntimeState> visibleEnemies = new ArrayList<>();
    public List<WorldPosition> rawPools = new ArrayList<>();
    public List<PoolInfo> knownPools = new ArrayList<>();
    public boolean[][] explored;
    public ContactTracker tracker;
    public UnitStatTable stats;
    public CounterMatrix counters;
    public Map<String, List<CounterMatrix.Pick>> counterPicksByEnemyType;
    public TacticalMapState tacticalMap;
    public ModProfile profile;

    public int auditRawEnemies;
    public int auditVisibleEnemies;
    public int auditRemembered;
    public int auditRawPools;
    public int auditKnownPools;

    public float worldWidth() {
        return mapWidthTiles * tileWidth;
    }

    public float worldHeight() {
        return mapHeightTiles * tileHeight;
    }

    public List<UnitRuntimeState> ownBuildings() {
        List<UnitRuntimeState> out = new ArrayList<>();
        for (UnitRuntimeState u : own) if (u.isBuilding()) out.add(u);
        return out;
    }

    public List<UnitRuntimeState> ownCombatUnits() {
        List<UnitRuntimeState> out = new ArrayList<>();
        for (UnitRuntimeState u : own) {
            if (u.isBuilding() || u.isBuilder()) continue;
            out.add(u);
        }
        return out;
    }

    public List<UnitRuntimeState> ownBuilders() {
        List<UnitRuntimeState> out = new ArrayList<>();
        for (UnitRuntimeState u : own) if (u.isBuilder() && !u.isBuilding()) out.add(u);
        return out;
    }

    public List<UnitRuntimeState> ownFactories() {
        List<UnitRuntimeState> out = new ArrayList<>();
        for (UnitRuntimeState u : own) if (u.isFactory()) out.add(u);
        return out;
    }

    /**
     * Reads UnitRuntimeState.properties + typed fields for every live own unit and every
     * fog-visible enemy, populating the UnitStatTable learned cache. Returns one log line per
     * newly learned type id (empty for types already in the TSV or previously learned).
     */
    public List<String> learnRuntimeStats() {
        List<String> lines = new ArrayList<>();
        if (stats == null) return lines;
        for (UnitRuntimeState u : own) {
            UnitStatTable.Learning l = stats.learn(u);
            if (l != null && l.newlyLearned) lines.add(l.logLine);
        }
        for (UnitRuntimeState u : visibleEnemies) {
            UnitStatTable.Learning l = stats.learn(u);
            if (l != null && l.newlyLearned) lines.add(l.logLine);
        }
        return lines;
    }

    public UnitRuntimeState commandCenter() {
        UnitRuntimeState best = null;
        for (UnitRuntimeState u : own) {
            if (!u.isBuilding()) continue;
            if (best == null || u.getMaxHealth() > best.getMaxHealth()) best = u;
        }
        return best;
    }

    public Map<String, Double> balances() {
        if (resources == null) resources = new java.util.LinkedHashMap<>();
        // Scalar legacy fields are only used when no per-currency map was supplied by the engine/probe.
        if (resources.isEmpty()) {
            if (credits != 0.0) resources.put(Economy.CREDITS, Economy.finite(credits));
            if (energy != 0.0) resources.put(Economy.ENERGY, Economy.finite(energy));
        }
        return resources;
    }

    public double balance(String currency) {
        return Economy.balance(balances(), currency);
    }

    /** Largest exposed currency pool; used only as a generic affordability scale. */
    public double primaryBalance() {
        Map<String, Double> b = balances();
        double best = 0.0;
        for (Double v : b.values()) {
            double x = v == null ? 0.0 : Economy.finite(v);
            if (x > best) best = x;
        }
        return best;
    }

    public Map<String, Double> costOf(UnitAvailableAction action) {
        UnitStat stat = action == null || action.getUnitTypeId() == null || stats == null
                ? null : stats.resolve(action.getUnitTypeId());
        return Economy.cost(action, stat);
    }

    public boolean canAfford(Map<String, Double> cost) {
        return Economy.canAfford(cost, balances());
    }

    public boolean canAfford(UnitAvailableAction action) {
        return canAfford(costOf(action));
    }

    public String shortfall(Map<String, Double> cost) {
        return Economy.shortfall(cost, balances());
    }

    /** True when at least one controlled unit has a positive runtime production rate for any currency. */
    public boolean hasIncomeCapability() {
        return Economy.total(production) > 0.0;
    }

    /** True when any live builder action can place a building. */
    public boolean hasBuilderCapability() {
        return !ownBuilders().isEmpty();
    }

    /** True when any live production action (popup queue, spawn, convert) exists on an owned unit. */
    public boolean hasProductionCapability() {
        for (UnitRuntimeState u : own) {
            if (u.getAvailableActions() == null) continue;
            for (UnitAvailableAction a : u.getAvailableActions()) {
                if (a == null || !a.getAvailable()) continue;
                if ("popupQueue".equals(a.getActionType()) && a.getUnitTypeId() != null) return true;
            }
        }
        return false;
    }

    public UnitAvailableAction buildActionFor(UnitRuntimeState builder, String unitTypeId) {
        if (builder == null || unitTypeId == null || builder.getAvailableActions() == null) return null;
        for (UnitAvailableAction a : builder.getAvailableActions()) {
            if (a == null) continue;
            if ("placeBuilding".equals(a.getActionType()) && unitTypeId.equals(a.getUnitTypeId()) && a.getAvailable()) {
                return a;
            }
        }
        return null;
    }

    public UnitAvailableAction popupActionFor(UnitRuntimeState factory, String unitTypeId) {
        if (factory == null || unitTypeId == null || factory.getAvailableActions() == null) return null;
        for (UnitAvailableAction a : factory.getAvailableActions()) {
            if (a == null) continue;
            if (!"popupQueue".equals(a.getActionType())) continue;
            if (!a.getAvailable()) continue;
            if (unitTypeId.equals(a.getUnitTypeId()) || ("u_" + unitTypeId).equals(a.getActionId())) return a;
        }
        return null;
    }

    public List<PoolInfo> knownUnclaimedPools() {
        List<PoolInfo> out = new ArrayList<>();
        for (PoolInfo p : knownPools) if (!p.claimed) out.add(p);
        return out;
    }

    /** Number of live non-building builders currently owned by this team. */
    public int builderCount() {
        return ownBuilders().size();
    }

    /** Fog-legal own power from visible own units and the active mod profile (0 if no profile/costs). */
    public double localOwnPower(ModProfile profile) {
        ModProfile prof = profile == null ? this.profile : profile;
        if (prof == null) return ownCombatPower();
        double sum = 0.0;
        for (UnitRuntimeState u : own) {
            if (u == null || u.isBuilding()) continue;
            UnitProfile p = prof.get(u.getTypeId());
            sum += p != null && p.cost > 0 ? p.cost : 300.0;
        }
        if (sum <= 0.0) {
            double cp = ownCombatPower();
            return Double.isFinite(cp) && cp > 0 ? cp : 0.0;
        }
        return sum;
    }

    /** Fog-legal visible-enemy power from the active mod profile and visible enemies only. */
    public double localEnemyPower(ModProfile profile) {
        ModProfile prof = profile == null ? this.profile : profile;
        if (prof == null || visibleEnemies.isEmpty()) {
            double cp = visibleEnemyPower();
            return Double.isFinite(cp) && cp > 0 ? cp : 0.0;
        }
        double sum = 0.0;
        for (UnitRuntimeState u : visibleEnemies) {
            if (u == null) continue;
            UnitProfile p = prof.get(u.getTypeId());
            sum += p != null && p.cost > 0 ? p.cost : 300.0;
        }
        if (sum <= 0.0) {
            double cp = visibleEnemyPower();
            return Double.isFinite(cp) && cp > 0 ? cp : 0.0;
        }
        return sum;
    }

    /** Local own/visible-enemy power ratio; 0 when no enemy is visible (unseen is never assumed absent). */
    public double localPowerRatio(ModProfile profile) {
        if (visibleEnemies == null || visibleEnemies.isEmpty()) return 0.0;
        return localOwnPower(profile) / Math.max(1.0, localEnemyPower(profile));
    }

    /** Number of fog-visible enemy units classified as air by the profile or API flag. */
    public int visibleAirCount(ModProfile profile) {
        ModProfile prof = profile == null ? this.profile : profile;
        int n = 0;
        for (UnitRuntimeState u : visibleEnemies) {
            if (u == null) continue;
            UnitProfile p = prof == null ? null : prof.get(u.getTypeId());
            if (u.getAirborne() || (p != null && "AIR".equalsIgnoreCase(p.movementType))) n++;
        }
        return n;
    }

    /** Number of fog-visible enemy units able to shoot air targets. */
    public int visibleAntiAirCount(ModProfile profile) {
        ModProfile prof = profile == null ? this.profile : profile;
        int n = 0;
        for (UnitRuntimeState u : visibleEnemies) {
            if (u == null) continue;
            UnitProfile p = prof == null ? null : prof.get(u.getTypeId());
            if (p != null && p.canAttack && p.dpsAir > 0.0) n++;
        }
        return n;
    }

    /** Number of own live units able to shoot air targets (UnitStatTable first, profile fallback). */
    public int ownAntiAirCount(ModProfile profile) {
        ModProfile prof = profile == null ? this.profile : profile;
        int n = 0;
        for (UnitRuntimeState u : own) {
            if (u == null || u.isBuilding()) continue;
            UnitStat st = stats == null ? null : stats.resolve(u.getTypeId());
            if (st != null) {
                if (st.canAttack && st.canHitAir) n++;
                continue;
            }
            UnitProfile p = prof == null ? null : prof.get(u.getTypeId());
            if (p != null && p.canAttack && p.dpsAir > 0.0) n++;
        }
        return n;
    }

    /** True when an explicit savings goal is configured and the primary balance is still below it. */
    public boolean savingForGoal(double savingsGoalCost) {
        return savingsGoalCost > 0.0 && primaryBalance() < savingsGoalCost;
    }

    public double ownCombatPower() {
        if (counters == null) return 0;
        double sum = 0;
        for (UnitRuntimeState u : own) {
            if (u.isBuilding() || u.isBuilder()) continue;
            sum += counters.power(u.getTypeId());
        }
        return sum;
    }

    public double visibleEnemyPower() {
        if (counters == null) return 0;
        double sum = 0;
        for (UnitRuntimeState u : visibleEnemies) sum += counters.power(u.getTypeId());
        return sum;
    }

    public List<UnitRuntimeState> visibleEnemiesNearBase(double radius) {
        List<UnitRuntimeState> out = new ArrayList<>();
        for (UnitRuntimeState u : visibleEnemies) {
            if (u.getPosition() == null) continue;
            double d = ContactTracker.dist(u.getPosition().getX(), u.getPosition().getY(), baseX, baseY);
            if (d <= radius) out.add(u);
        }
        return out;
    }
}
