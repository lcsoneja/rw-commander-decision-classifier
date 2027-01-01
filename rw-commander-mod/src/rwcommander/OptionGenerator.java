package rwcommander;

import io.github.rwx.mod.api.UnitAvailableAction;
import io.github.rwx.mod.api.UnitRuntimeState;
import rwcommander.arch.Personality;
import rwcommander.arch.TerrainGrid;
import rwcommander.engine.EconomyQuality;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Builds the 7 legal decision bundles from the legal snapshot. Never invents targets. */
public final class OptionGenerator {
    public static final String EXPAND = "expand";
    public static final String DEFEND = "defend";
    public static final String PRODUCE = "produce";
    public static final String SCOUT = "scout";
    public static final String ATTACK = "attack";
    public static final String RETREAT = "retreat";
    public static final String HOLD = "hold";

    private static final double EPS = 1e-9;

    private final CommanderConfig cfg;
    private int totalBlockedUnreachableBuilds;
    private int totalDomainRedirectCount;
    private final List<String> pendingDomainWarnings = new ArrayList<>();
    private String lastDomainWarning = "";
    private long lastDomainWarningTick = Long.MIN_VALUE;
    private boolean islandTrappedThisCall;
    private boolean sawBlockedLandThisCall;
    private boolean sawReachableCombatThisCall;
    private final EconomyQuality.Tracker economyTracker = new EconomyQuality.Tracker();
    private EconomyQuality.Assessment lastEconomyAssessment;
    private boolean lastBaseUnderAttack;

    public OptionGenerator(CommanderConfig cfg) {
        this.cfg = cfg;
    }

    public int totalBlockedUnreachableBuilds() {
        return totalBlockedUnreachableBuilds;
    }

    public int totalDomainRedirectCount() {
        return totalDomainRedirectCount;
    }

    public List<String> drainWarnings() {
        List<String> out = new ArrayList<>(pendingDomainWarnings);
        pendingDomainWarnings.clear();
        return out;
    }

    public EconomyQuality.Assessment lastEconomyAssessment() {
        return lastEconomyAssessment;
    }

    public void resetMatchCounters() {
        totalBlockedUnreachableBuilds = 0;
        totalDomainRedirectCount = 0;
        pendingDomainWarnings.clear();
        lastDomainWarning = "";
        lastDomainWarningTick = Long.MIN_VALUE;
        economyTracker.reset();
        lastEconomyAssessment = null;
        lastBaseUnderAttack = false;
    }

    public List<DecisionOption> generate(ObservationSnapshot snap, boolean baseUnderAttack) {
        lastBaseUnderAttack = baseUnderAttack;
        lastEconomyAssessment = economyTracker.assess(snap, baseUnderAttack);
        List<DecisionOption> options = new ArrayList<>();
        options.add(expand(snap));
        options.add(defend(snap, baseUnderAttack));
        options.add(produce(snap));
        options.add(scout(snap));
        options.add(attack(snap));
        options.add(retreat(snap));
        options.add(hold());
        return options;
    }

    private DecisionOption expand(ObservationSnapshot snap) {
        DecisionOption o = new DecisionOption();
        o.id = EXPAND;
        o.kind = "BUILD";
        o.hypothesis = "Because a productive build or bootstrap action is legal, the commander should expand its economy using the best action found at runtime.";
        List<UnitRuntimeState> builders = snap.ownBuilders();
        List<ObservationSnapshot.PoolInfo> pools = snap.knownUnclaimedPools();
        Collections.sort(pools, new Comparator<ObservationSnapshot.PoolInfo>() {
            @Override
            public int compare(ObservationSnapshot.PoolInfo a, ObservationSnapshot.PoolInfo b) {
                return Double.compare(a.distanceToBase, b.distanceToBase);
            }
        });
        boolean needIncome = !snap.hasIncomeCapability();
        Personality per = personality();

        EconomyQuality.Assessment econ = lastEconomyAssessment != null
                ? lastEconomyAssessment : EconomyQuality.assess(snap, lastBaseUnderAttack);
        o.economyQuality = econ.quality;
        boolean economyDeferred = false;
        Candidate best = null;
        for (UnitRuntimeState builder : builders) {
            if (builder.getAvailableActions() == null) continue;
            for (UnitAvailableAction a : builder.getAvailableActions()) {
                if (a == null || !a.getAvailable() || a.getQueued()) continue;
                if (!"placeBuilding".equals(a.getActionType())) continue;
                if (a.getUnitTypeId() == null) continue;
                Candidate c = buildCandidate(snap, builder, a, pools, needIncome, per, false);
                if (c == null) continue;
                if (!EconomyQuality.canAfford(snap, c.cost, econ, EconomyQuality.CATEGORY_EXPANSION)) {
                    economyDeferred = true;
                    continue;
                }
                if (best == null || c.score > best.score) best = c;
            }
        }
        if (best == null) {
            Candidate boot = bootstrapCandidate(snap, needIncome, per);
            if (boot != null
                    && EconomyQuality.canAfford(snap, boot.cost, econ, EconomyQuality.CATEGORY_EXPANSION)) {
                best = boot;
            } else if (boot != null) {
                economyDeferred = true;
            }
        }
        if (best == null) {
            o.feasible = false;
            if (economyDeferred) {
                o.economyDeferred = true;
                o.economyDeferReason = econ.deferReason(EconomyQuality.CATEGORY_EXPANSION);
                o.infeasibleReason = o.economyDeferReason;
                o.summary = "Expand: deferred (" + o.economyDeferReason + ")";
            } else {
                o.infeasibleReason = "no build or bootstrap action available";
                o.summary = "Expand: unavailable (no build or bootstrap action available)";
            }
            return o;
        }

        o.kind = "placeBuilding".equals(best.action.getActionType()) ? "BUILD" : "CUSTOM_ACTION";
        o.action = best.action;
        o.targetTypeId = best.typeId;
        o.productionRole = best.role;
        o.resourceCost = best.cost;
        o.reserveCost = EconomyQuality.reserveMap(econ, EconomyQuality.CATEGORY_EXPANSION);
        o.cost = displayCost(best.cost, best.stat);
        o.unitIds.add(best.unit.getRef().getInstanceId());
        o.targetX = best.targetX;
        o.targetY = best.targetY;
        boolean affordable = snap.canAfford(best.cost);
        o.summary = (best.bootstrap ? "Bootstrap" : "Expand") + ": "
                + ("BUILD".equals(o.kind) ? "build " : "use action " + best.action.getActionId() + " -> ")
                + (o.targetTypeId == null ? best.action.getActionId() : o.targetTypeId)
                + " on " + best.unit.getTypeId() + " at (" + Math.round(o.targetX) + "," + Math.round(o.targetY)
                + "), cost {" + Economy.formatMap(best.cost) + "}"
                + (best.production.isEmpty() ? "" : ", production {" + Economy.formatMap(best.production) + "}")
                + (best.bootstrap ? " [capability bootstrap]" : "");
        if (!affordable) {
            o.feasible = false;
            o.infeasibleReason = "not enough resources (" + snap.shortfall(best.cost) + ")";
        }
        return o;
    }

    private static final class Candidate {
        UnitRuntimeState unit;
        UnitAvailableAction action;
        String typeId;
        UnitStat stat;
        Map<String, Double> cost = new LinkedHashMap<>();
        Map<String, Double> production = new LinkedHashMap<>();
        double score;
        float targetX;
        float targetY;
        boolean bootstrap;
        String blockedReason;
        boolean combat;
        String movement;
        String role = ROLE_ARMY;
    }

    private Candidate buildCandidate(ObservationSnapshot snap, UnitRuntimeState unit, UnitAvailableAction a,
                                      List<ObservationSnapshot.PoolInfo> pools, boolean needIncome,
                                      Personality per, boolean bootstrap) {
        String typeId = a.getUnitTypeId();
        Map<String, Object> props = a.getProperties() == null ? Collections.<String, Object>emptyMap() : a.getProperties();
        boolean placeOnlyOnPool = Boolean.TRUE.equals(props.get("target.placeOnlyOnResourcePool"));
        Map<String, Double> production = Economy.targetProduction(a);
        double prodTotal = Economy.total(production);
        if (placeOnlyOnPool && pools.isEmpty()) return null;

        Candidate c = new Candidate();
        c.unit = unit;
        c.action = a;
        c.typeId = typeId;
        c.stat = statFor(snap, typeId, a, true);
        c.cost = Economy.cost(a, c.stat);
        c.production = production;
        c.bootstrap = bootstrap;

        if (prodTotal > 0.0 && !pools.isEmpty()) {
            c.targetX = pools.get(0).x;
            c.targetY = pools.get(0).y;
        } else {
            float offset = (float) ((tieBreak(typeId, a.getActionId()) * 6.2831853) + 1.0);
            float radius = 120f;
            c.targetX = clampX(snap, snap.baseX + (float) Math.cos(offset) * radius);
            c.targetY = clampY(snap, snap.baseY + (float) Math.sin(offset) * radius);
        }

        double score = 0.0;
        if (needIncome && prodTotal > 0.0) score += 1000.0 + prodTotal * 20.0;
        if (prodTotal > 0.0) score += prodTotal * per.greed() * 10.0;
        if (Boolean.TRUE.equals(props.get("target.canProduce"))) score += 160.0;
        if (Boolean.TRUE.equals(props.get("target.canBuild"))) score += 120.0;
        if (Boolean.TRUE.equals(props.get("target.attack"))) score += 80.0 * per.aggression();
        if (c.stat != null) {
            score += c.stat.dps() * per.aggression() * 0.5;
            score += c.stat.hp * 0.01 * per.caution();
            score += c.stat.canBuildCount * 10.0 * per.tech();
            score += c.stat.transportCap * 5.0;
            score += c.stat.splashDps() * per.aggression() * 0.3;
        }
        if (!pools.isEmpty() && prodTotal > 0.0) score += 200.0;
        score -= Economy.total(c.cost) * 0.01;
        score += snap.canAfford(c.cost) ? 5000.0 : 0.0;
        score += tieBreak(typeId, a.getActionId());
        c.score = score;
        return c;
    }

    private Candidate bootstrapCandidate(ObservationSnapshot snap, boolean needIncome, Personality per) {
        Candidate best = null;
        for (UnitRuntimeState unit : snap.own) {
            if (unit.getAvailableActions() == null) continue;
            for (UnitAvailableAction a : unit.getAvailableActions()) {
                if (a == null || !a.getAvailable() || a.getQueued()) continue;
                if (!isBootstrapAction(a)) continue;
                Candidate c = buildCandidate(snap, unit, a, snap.knownUnclaimedPools(), needIncome, per, true);
                if (c == null) continue;
                boolean builderNeeded = !snap.hasBuilderCapability()
                        && Boolean.TRUE.equals(a.getProperties() == null ? null : a.getProperties().get("target.canBuild"));
                boolean productionNeeded = !snap.hasProductionCapability();
                if (builderNeeded) c.score += 800.0;
                if (productionNeeded && !"placeBuilding".equals(a.getActionType())) c.score += 500.0;
                if (best == null || c.score > best.score) best = c;
            }
        }
        return best;
    }

    private static boolean isBootstrapAction(UnitAvailableAction a) {
        String type = a.getActionType();
        if ("placeBuilding".equals(type) || "popupQueue".equals(type)) return true;
        if (type != null) {
            switch (type) {
                case "setRally":
                case "reclaimTarget":
                case "repairTarget":
                case "attackMove":
                case "infoOnly":
                case "pingMap":
                case "guardUnit":
                case "patrol":
                    return false;
                default:
                    break;
            }
        }
        if (a.getUnitTypeId() != null) return true;
        if (a.getProperties() != null) {
            for (String key : a.getProperties().keySet()) {
                if (key != null && (key.startsWith("cost.") || key.startsWith("target.generation.")
                        || key.startsWith("target.price.") || key.equals("target.canBuild")
                        || key.equals("target.canProduce"))) return true;
            }
        }
        return false;
    }

    private DecisionOption defend(ObservationSnapshot snap, boolean baseUnderAttack) {
        DecisionOption o = new DecisionOption();
        o.id = DEFEND;
        o.kind = "ATTACK_MOVE";
        o.hypothesis = "Because visible enemy units are close to the base, the commander should defend the base by attacking them.";
        List<UnitRuntimeState> threats = snap.visibleEnemiesNearBase(cfg.defenseRadiusPx);
        if (threats.isEmpty() && baseUnderAttack) {
            threats = new ArrayList<>(snap.visibleEnemies);
        }
        if (threats.isEmpty()) {
            o.feasible = false;
            o.infeasibleReason = "no visible enemy near base";
            o.summary = "Defend: unavailable (no visible enemy near base)";
            return o;
        }
        UnitRuntimeState primary = null;
        double bestDist = Double.MAX_VALUE;
        for (UnitRuntimeState e : threats) {
            double d = ContactTracker.dist(e.getPosition().getX(), e.getPosition().getY(), snap.baseX, snap.baseY);
            if (d < bestDist) { bestDist = d; primary = e; }
        }
        UnitStat enemyStat = snap.stats.resolve(primary.getTypeId());
        if (enemyStat == null) {
            enemyStat = snap.stats.getOrUnknown(primary.getTypeId(), primary.getAirborne(), primary.isBuilding());
        }
        List<UnitRuntimeState> combat = snap.ownCombatUnits();
        List<UnitRuntimeState> hitters = new ArrayList<>();
        for (UnitRuntimeState u : combat) {
            UnitStat us = snap.stats.resolve(u.getTypeId());
            if (us == null || us.canHit(enemyStat)) hitters.add(u);
        }
        if (hitters.isEmpty()) {
            o.feasible = false;
            o.infeasibleReason = combat.isEmpty() ? "no combat units" : "no unit that can hit " + primary.getTypeId();
            o.summary = "Defend: unavailable (" + o.infeasibleReason + ")";
            return o;
        }
        final float tx = primary.getPosition().getX();
        final float ty = primary.getPosition().getY();
        Collections.sort(hitters, new Comparator<UnitRuntimeState>() {
            @Override
            public int compare(UnitRuntimeState a, UnitRuntimeState b) {
                return Double.compare(
                        ContactTracker.dist2(a.getPosition().getX(), a.getPosition().getY(), tx, ty),
                        ContactTracker.dist2(b.getPosition().getX(), b.getPosition().getY(), tx, ty));
            }
        });
        int n = TargetSelector.orderSize(hitters.size());
        for (int i = 0; i < n; i++) o.unitIds.add(hitters.get(i).getRef().getInstanceId());
        o.targetX = clampX(snap, tx);
        o.targetY = clampY(snap, ty);
        o.targetEnemyId = primary.getRef().getInstanceId();
        o.cost = 0;
        o.summary = "Defend: send " + n + " unit(s) to attack-move to ("
                + Math.round(primary.getPosition().getX()) + "," + Math.round(primary.getPosition().getY())
                + ") against " + primary.getTypeId() + " (" + Math.round(bestDist) + " px from base)";
        return o;
    }

    public static final String ROLE_BUILDER = "BUILDER";
    public static final String ROLE_ANTI_AIR = "ANTI_AIR";
    public static final String ROLE_COMBAT = "COMBAT";
    public static final String ROLE_ARMY = "ARMY";

    /**
     * Explicit production role requirement from UnitStatTable capabilities and live counts.
     * A role is returned only when the candidate satisfies the currently unmet requirement.
     */
    public static String classifyProductionRole(ObservationSnapshot snap, UnitAvailableAction a, UnitStat stat) {
        if (snap == null) return ROLE_ARMY;
        boolean builderAction = a != null && a.getProperties() != null
                && Boolean.TRUE.equals(a.getProperties().get("target.canBuild"));
        if (builderAction || (stat != null && stat.canBuildCount > 0)) {
            if (snap.builderCount() == 0) return ROLE_BUILDER;
        }
        if (stat != null && stat.canAttack && stat.canHitAir
                && snap.visibleAirCount(snap.profile) > 0 && snap.ownAntiAirCount(snap.profile) == 0) {
            return ROLE_ANTI_AIR;
        }
        if (stat != null && stat.canAttack && snap.ownCombatUnits().isEmpty()) {
            return ROLE_COMBAT;
        }
        return ROLE_ARMY;
    }

    private DecisionOption produce(ObservationSnapshot snap) {
        DecisionOption o = new DecisionOption();
        o.id = PRODUCE;
        o.kind = "CUSTOM_ACTION";
        o.hypothesis = "Because a production action exists on an owned unit, the commander should produce the best unit the runtime action list offers.";

        Personality per = personality();
        islandTrappedThisCall = isIslandTrapped(snap);
        sawBlockedLandThisCall = false;
        sawReachableCombatThisCall = false;
        EconomyQuality.Assessment econ = lastEconomyAssessment != null
                ? lastEconomyAssessment : EconomyQuality.assess(snap, lastBaseUnderAttack);
        String category = EconomyQuality.categoryForOption(PRODUCE, lastBaseUnderAttack);
        o.economyQuality = econ.quality;
        boolean economyDeferred = false;
        Candidate best = null;
        for (UnitRuntimeState unit : snap.own) {
            if (unit.getAvailableActions() == null) continue;
            for (UnitAvailableAction a : unit.getAvailableActions()) {
                if (a == null || !a.getAvailable() || a.getQueued()) continue;
                String typeId = a.getUnitTypeId();
                if (typeId == null) continue;
                if (a.getUnitTypeIsBuilding() || "placeBuilding".equals(a.getActionType())) continue;
                Candidate c = productionCandidate(snap, unit, a, typeId, per);
                if (c.blockedReason != null) {
                    sawBlockedLandThisCall = true;
                    continue;
                }
                if (!EconomyQuality.canAfford(snap, c.cost, econ, category)) {
                    economyDeferred = true;
                    continue;
                }
                if (c.combat && c.movement != null && !c.movement.isEmpty()
                        && !TerrainGrid.isLandOnlyMovement(c.movement)) {
                    sawReachableCombatThisCall = true;
                }
                if (best == null || c.score > best.score) best = c;
            }
        }
        if (islandTrappedThisCall && sawBlockedLandThisCall && sawReachableCombatThisCall) {
            totalDomainRedirectCount++;
        }
        if (islandTrappedThisCall && sawBlockedLandThisCall && !sawReachableCombatThisCall) {
            issueDomainWarning(snap.tick,
                    "island terrain: land-only combat production capped at garrison; no reachable air/naval/amphibious production action in active mod, holding economy");
        }
        if (best == null) {
            o.feasible = false;
            if (economyDeferred && !sawBlockedLandThisCall) {
                o.economyDeferred = true;
                o.economyDeferReason = econ.deferReason(category);
                o.infeasibleReason = o.economyDeferReason;
                o.summary = "Produce: deferred (" + o.economyDeferReason + ")";
            } else {
                o.infeasibleReason = sawBlockedLandThisCall
                        ? "land-only combat production unreachable on island map; no reachable combat domain in active mod (holding economy)"
                        : "no available production action";
                o.summary = "Produce: unavailable (" + o.infeasibleReason + ")";
            }
            return o;
        }
        o.action = best.action;
        o.targetTypeId = best.typeId;
        o.productionRole = best.role;
        o.resourceCost = best.cost;
        o.reserveCost = EconomyQuality.reserveMap(econ, category);
        o.cost = displayCost(best.cost, best.stat);
        o.unitIds.add(best.unit.getRef().getInstanceId());
        o.targetX = best.unit.getPosition().getX();
        o.targetY = best.unit.getPosition().getY();
        boolean affordable = snap.canAfford(best.cost);
        String enemyType = snap.visibleEnemies.isEmpty() ? null : mostPowerfulVisibleType(snap);
        if (enemyType != null) {
            o.hypothesis = "Because a factory can produce a unit that counters the visible enemy, the commander should produce that unit.";
            o.summary = "Produce: queue " + best.typeId + " at " + best.unit.getTypeId()
                    + " (" + Math.round(o.targetX) + "," + Math.round(o.targetY) + ") to counter " + enemyType
                    + ", cost {" + Economy.formatMap(best.cost) + "}";
        } else {
            o.hypothesis = "Because a factory can produce a combat unit, the commander should produce the best available unit.";
            o.summary = "Produce: queue " + best.typeId + " at " + best.unit.getTypeId()
                    + " (" + Math.round(o.targetX) + "," + Math.round(o.targetY) + "), cost {" + Economy.formatMap(best.cost) + "}";
        }
        if (!affordable) {
            o.feasible = false;
            o.infeasibleReason = "not enough resources (" + snap.shortfall(best.cost) + ")";
        }
        return o;
    }

    private Candidate productionCandidate(ObservationSnapshot snap, UnitRuntimeState unit, UnitAvailableAction a,
                                          String typeId, Personality per) {
        Candidate c = new Candidate();
        c.unit = unit;
        c.action = a;
        c.typeId = typeId;
        c.stat = statFor(snap, typeId, a, false);
        c.cost = Economy.cost(a, c.stat);
        c.production = Economy.targetProduction(a);
        double costTotal = Economy.total(c.cost);
        c.movement = movementOf(a, c.stat);
        c.combat = Boolean.TRUE.equals(a.getProperties() == null ? null : a.getProperties().get("target.attack"))
                || Boolean.TRUE.equals(a.getProperties() == null ? null : a.getProperties().get("target.canAttack"))
                || (c.stat != null && c.stat.canAttack);
        c.role = classifyProductionRole(snap, a, c.stat);

        // Generic domain/island production gate: land-only combat units are capped by a small
        // island garrison; production is redirected to any reachable domain the active mod offers.
        if (islandTrappedThisCall && c.combat && TerrainGrid.isLandOnlyMovement(c.movement)) {
            int ownLandCombat = countOwnMovement(snap, true);
            int cap = Math.max(0, cfg.islandGarrisonCap);
            if (ownLandCombat >= cap) {
                c.blockedReason = "land-only combat unit unreachable across island water (own=" + ownLandCombat
                        + " garrisonCap=" + cap + ")";
                totalBlockedUnreachableBuilds++;
                issueDomainWarning(snap.tick,
                        "island terrain: blocked land-only production of " + typeId + " (own=" + ownLandCombat
                                + " cap=" + cap + "); seeking reachable domain");
                c.score = Double.NEGATIVE_INFINITY;
                return c;
            }
        }
        double score = 0.0;
        if ("popupQueue".equals(a.getActionType())) score += 100.0;
        if (islandTrappedThisCall && c.combat && !TerrainGrid.isLandOnlyMovement(c.movement)) {
            score += 400.0;
        }
        if (snap.visibleEnemies.isEmpty()) {
            if (c.stat == null) {
                score += 10.0;
            } else {
                score += c.stat.dps() * 10.0 * per.aggression();
                score += c.stat.hp * 0.05 * per.caution();
                double efficiency = c.stat.price > 0.0 ? (c.stat.dps() + c.stat.hp * 0.1) / c.stat.price : 0.0;
                score += efficiency * 100.0 * per.greed();
                score += c.stat.canBuildCount * 5.0 * per.tech();
                score += c.stat.splashDps() * 5.0 * per.aggression();
            }
            score -= costTotal * 0.02;
        } else {
            Set<String> seen = new LinkedHashSet<>();
            for (UnitRuntimeState e : snap.visibleEnemies) {
                if (e == null || e.getTypeId() == null || !seen.add(e.getTypeId())) continue;
                List<CounterMatrix.Pick> picks = snap.counterPicksByEnemyType == null ? null : snap.counterPicksByEnemyType.get(e.getTypeId());
                if (picks != null) {
                    for (CounterMatrix.Pick p : picks) {
                        if (typeId.equals(p.typeId)) {
                            score += 50.0 + Economy.finite(p.score) * 0.01;
                            break;
                        }
                    }
                }
                UnitStat enemyStat = statFor(snap, e.getTypeId(), null, e.isBuilding());
                if (c.stat != null && enemyStat != null && c.stat.canHit(enemyStat)) score += 25.0;
            }
            if (c.stat != null) {
                score += c.stat.hp * 0.02 * per.caution();
                score += c.stat.dps() * 2.0 * per.aggression();
            }
            score -= costTotal * 0.005;
        }
        if (rwcommander.engine.FeatureFlags.productionRoles()) {
            if (ROLE_BUILDER.equals(c.role)) score += 900.0;
            else if (ROLE_ANTI_AIR.equals(c.role)) score += 700.0;
            else if (ROLE_COMBAT.equals(c.role)) score += 400.0;
        }
        if (Economy.total(c.production) > 0.0 && !snap.hasIncomeCapability()) score += 300.0;
        score += snap.canAfford(c.cost) ? 5000.0 : 0.0;
        score -= armyThrottlePenalty(snap, c.stat, costTotal);
        score += tieBreak(typeId, a.getActionId());
        c.score = score;
        return c;
    }

    /** Dynamic income-to-army throttle: dampens combat overproduction without any per-currency assumptions. */
    private double armyThrottlePenalty(ObservationSnapshot snap, UnitStat stat, double costTotal) {
        if (stat == null || !stat.canAttack || snap == null) return 0.0;
        double income = Economy.total(snap.production);
        if (income <= 0.0) income = Economy.finite(snap.incomePerMin);
        double support = Math.max(500.0, income * 1.5);
        double ratio = snap.ownCombatPower() / support;
        if (ratio <= 2.0) return 0.0;
        return Math.min(800.0, (ratio - 2.0) * 150.0 + Math.max(0.0, costTotal) * 0.05);
    }

    private static String movementOf(UnitAvailableAction a, UnitStat stat) {
        if (a != null && a.getProperties() != null) {
            Object m = a.getProperties().get("target.movement");
            if (m != null) {
                String ms = String.valueOf(m).trim().toUpperCase(java.util.Locale.ROOT);
                if (!ms.isEmpty()) return ms;
            }
        }
        String m = stat == null ? "" : stat.movement;
        return m == null ? "" : m.trim().toUpperCase(java.util.Locale.ROOT);
    }

    /** Counts own mobile combat units by generic movement domain (land-only vs other). */
    private int countOwnMovement(ObservationSnapshot snap, boolean wantLandOnly) {
        int n = 0;
        for (UnitRuntimeState u : snap.own) {
            if (u == null || u.isBuilding() || u.isBuilder()) continue;
            UnitStat st = snap.stats == null ? null : snap.stats.resolve(u.getTypeId());
            if (st != null && !st.canAttack) continue;
            String move = st != null && st.movement != null && !st.movement.isEmpty()
                    ? st.movement : (u.getAirborne() ? "AIR" : "LAND");
            if (TerrainGrid.isLandOnlyMovement(move) == wantLandOnly) n++;
        }
        return n;
    }

    /**
     * True when the map has several land components separated by water and the base cannot
     * reach any visible enemy by land. Uses only live terrain data, never map or mod names.
     */
    private boolean isIslandTrapped(ObservationSnapshot snap) {
        if (snap == null || snap.tacticalMap == null || !snap.tacticalMap.isAvailable()) return false;
        if (snap.visibleEnemies == null || snap.visibleEnemies.isEmpty()) return false;
        TerrainGrid grid = snap.tacticalMap.terrain;
        if (grid == null || !grid.isAvailable()) return false;
        if (grid.count(TerrainGrid.WATER) <= 0) return false;
        if (grid.componentCount("LAND") <= 1) return false;
        for (UnitRuntimeState e : snap.visibleEnemies) {
            if (e == null || e.getPosition() == null) continue;
            if (grid.reachable("LAND", snap.baseX, snap.baseY,
                    e.getPosition().getX(), e.getPosition().getY())) return false;
        }
        return true;
    }

    private void issueDomainWarning(long tick, String message) {
        if (message == null || message.isEmpty()) return;
        boolean changed = !message.equals(lastDomainWarning);
        boolean cooled = lastDomainWarningTick == Long.MIN_VALUE || tick - lastDomainWarningTick >= 600;
        if (changed || cooled) {
            pendingDomainWarnings.add("tick " + tick + ": " + message);
            lastDomainWarning = message;
            lastDomainWarningTick = tick;
        }
    }

    private double displayCost(Map<String, Double> cost, UnitStat stat) {
        double total = Economy.total(cost);
        if (total > 0.0) return total;
        return stat == null ? 0.0 : Economy.finite(stat.price);
    }

    private Personality personality() {
        return Personality.resolve(cfg.archPersonality, cfg.archRandomSeed);
    }

    private double tieBreak(String typeId, String actionId) {
        String key = (typeId == null ? "" : typeId) + "|" + (actionId == null ? "" : actionId);
        long h = 1469598103934665603L ^ cfg.archRandomSeed;
        for (int i = 0; i < key.length(); i++) {
            h ^= key.charAt(i);
            h *= 1099511628211L;
        }
        return ((h & 0xffffffffL) / (double) 0xffffffffL) * 1e-3;
    }

    private UnitStat statFor(ObservationSnapshot snap, String typeId, UnitAvailableAction action, boolean building) {
        if (snap.stats != null && typeId != null) {
            UnitStat s = snap.stats.resolve(typeId);
            if (s != null) return s;
        }
        if (snap.stats == null) return null;
        Map<String, Object> props = action == null || action.getProperties() == null
                ? Collections.<String, Object>emptyMap() : action.getProperties();
        String id = typeId != null ? typeId : (action == null ? "unknown" : action.getActionId());
        String move = props.get("target.movement") == null ? ""
                : String.valueOf(props.get("target.movement")).trim().toUpperCase(java.util.Locale.ROOT);
        if (move.isEmpty()) move = building ? "NONE" : "LAND";
        boolean isBuilding = building || Boolean.TRUE.equals(props.get("target.building"));
        double price = Economy.comparableCost(Economy.targetPrice(action));
        double hp = Economy.asDouble(props, "target.price.hp");
        boolean attack = Boolean.TRUE.equals(props.get("target.attack"))
                || Boolean.TRUE.equals(props.get("target.canAttack"));
        return new UnitStat(id, price, hp, 0.0, 0.0, move,
                attack, attack, attack, attack, 0.0, 0.0, 0.0, isBuilding, "", "runtime-properties");
    }

    private String mostPowerfulVisibleType(ObservationSnapshot snap) {
        String best = null;
        double bestPower = -1;
        for (UnitRuntimeState e : snap.visibleEnemies) {
            double p = snap.counters.power(e.getTypeId());
            if (p > bestPower) { bestPower = p; best = e.getTypeId(); }
        }
        return best;
    }

    private DecisionOption scout(ObservationSnapshot snap) {
        DecisionOption o = new DecisionOption();
        o.id = SCOUT;
        o.kind = "MOVE";
        List<UnitRuntimeState> candidates = new ArrayList<>();
        for (UnitRuntimeState u : snap.own) {
            if (u.isBuilding() || u.isBuilder()) continue;
            candidates.add(u);
        }
        if (candidates.isEmpty()) {
            o.feasible = false;
            o.infeasibleReason = "no scout or combat unit";
            o.summary = "Scout: unavailable (no scout or combat unit)";
            o.hypothesis = "Because parts of the map are unexplored, the commander should scout with a fast unit.";
            return o;
        }
        final ObservationSnapshot scoutSnap = snap;
        Collections.sort(candidates, new Comparator<UnitRuntimeState>() {
            @Override
            public int compare(UnitRuntimeState a, UnitRuntimeState b) {
                return Double.compare(scoutScore(scoutSnap, a), scoutScore(scoutSnap, b));
            }
        });
        UnitRuntimeState unit = candidates.get(0);
        ContactTrack stale = snap.tracker.nearestStaleTo(snap.baseX, snap.baseY, snap.tick);
        Float tx = null;
        Float ty = null;
        String why;
        if (stale != null) {
            tx = stale.x;
            ty = stale.y;
            why = "last known enemy position";
            o.hypothesis = "Because the enemy was seen nearby but is no longer visible, the commander should scout its last known position.";
        } else {
            float[] unexplored = nearestUnexplored(snap, snap.baseX, snap.baseY);
            if (unexplored != null) {
                tx = unexplored[0];
                ty = unexplored[1];
                why = "unexplored area";
                o.hypothesis = "Because parts of the map are unexplored, the commander should scout with a fast unit.";
            } else {
                tx = snap.worldWidth() / 2f;
                ty = snap.worldHeight() / 2f;
                why = "map centre";
                o.hypothesis = "Because parts of the map are unexplored, the commander should scout with a fast unit.";
            }
        }
        o.unitIds.add(unit.getRef().getInstanceId());
        o.targetX = clampX(snap, tx);
        o.targetY = clampY(snap, ty);
        o.cost = 0;
        o.summary = "Scout: send " + unit.getTypeId() + " to (" + Math.round(o.targetX) + "," + Math.round(o.targetY) + ") toward " + why;
        return o;
    }

    /** Lower is better: cheap, fast, light units scout; pure combat monsters stay home. Stats only. */
    private double scoutScore(ObservationSnapshot snap, UnitRuntimeState u) {
        UnitStat s = snap.stats == null ? null : snap.stats.resolve(u.getTypeId());
        if (s == null && snap.stats != null) {
            s = snap.stats.getOrUnknown(u.getTypeId(), u.getAirborne(), u.isBuilding());
        }
        double price = s == null ? 1000.0 : Economy.finite(s.price);
        double speed = s == null ? 0.0 : Economy.finite(s.speed);
        double hp = s == null ? 100.0 : Economy.finite(s.hp);
        return price * 0.05 - speed * 3.0 - (u.getAirborne() ? 30.0 : 0.0)
                - ((s != null && s.canAttack) ? 10.0 : 50.0) + hp * 0.002;
    }

    private DecisionOption attack(ObservationSnapshot snap) {
        DecisionOption o = new DecisionOption();
        o.id = ATTACK;
        o.kind = "ATTACK_MOVE";
        o.hypothesis = "Because the enemy is visible and the commander has enough combat power, the commander should attack the visible enemy.";
        LocalOrderOdds local = LocalOrderOdds.selectBest(snap, cfg.localOrderRadiusPx,
                cfg.localEnemyClusterRadiusPx, cfg.attackPowerRatio);
        if (!local.contactAvailable) {
            local.applyTo(o);
            o.feasible = false;
            o.infeasibleReason = "insufficient contact (" + local.targetTypeId + ")";
            o.summary = "Attack: unavailable (" + o.infeasibleReason + ")";
            return o;
        }
        List<UnitRuntimeState> combat = snap.ownCombatUnits();
        if (combat.isEmpty()) {
            local.applyTo(o);
            o.feasible = false;
            o.infeasibleReason = "no combat units";
            o.summary = "Attack: unavailable (no combat units)";
            return o;
        }
        local.applyTo(o);
        o.note = "local-order " + local.summary();
        if (!local.feasible) {
            o.feasible = false;
            o.infeasibleReason = "no local order meets attackPowerRatio " + cfg.attackPowerRatio
                    + " (best " + local.summary() + ")";
            o.summary = "Attack: unavailable (" + o.infeasibleReason + ")";
            return o;
        }
        UnitRuntimeState target = null;
        if (local.targetEnemyId != null) {
            for (UnitRuntimeState e : snap.visibleEnemies) {
                if (e != null && e.getRef() != null
                        && e.getRef().getInstanceId() == local.targetEnemyId) {
                    target = e;
                    break;
                }
            }
        }
        if (target == null) target = TargetSelector.selectPrimaryTarget(snap);
        if (target == null) target = snap.visibleEnemies.get(0);
        final float tx = target.getPosition().getX();
        final float ty = target.getPosition().getY();
        Collections.sort(combat, new Comparator<UnitRuntimeState>() {
            @Override
            public int compare(UnitRuntimeState a, UnitRuntimeState b) {
                return Double.compare(
                        ContactTracker.dist2(a.getPosition().getX(), a.getPosition().getY(), tx, ty),
                        ContactTracker.dist2(b.getPosition().getX(), b.getPosition().getY(), tx, ty));
            }
        });
        int n = Math.min(combat.size(), TargetSelector.orderSize(Math.max(1, local.localOwnUnits)));
        for (int i = 0; i < n; i++) o.unitIds.add(combat.get(i).getRef().getInstanceId());
        o.targetX = clampX(snap, tx);
        o.targetY = clampY(snap, ty);
        o.targetEnemyId = target.getRef().getInstanceId();
        o.cost = 0;
        o.summary = "Attack: send " + n + " unit(s) to attack-move to ("
                + Math.round(target.getPosition().getX()) + "," + Math.round(target.getPosition().getY())
                + ") against " + target.getTypeId() + " (local-order " + local.summary() + ")";
        return o;
    }

    private DecisionOption retreat(ObservationSnapshot snap) {
        DecisionOption o = new DecisionOption();
        o.id = RETREAT;
        o.kind = "MOVE";
        o.hypothesis = "Because the commander's units are weakened and the enemy is close, the commander should retreat to the base.";
        List<UnitRuntimeState> weak = new ArrayList<>();
        for (UnitRuntimeState u : snap.own) {
            if (u.isBuilding() || u.isBuilder()) continue;
            if (u.getMaxHealth() <= 0) continue;
            float frac = u.getHealth() / u.getMaxHealth();
            if (frac > cfg.retreatHpFraction) continue;
            boolean nearEnemy = false;
            for (UnitRuntimeState e : snap.visibleEnemies) {
                if (ContactTracker.dist(u.getPosition().getX(), u.getPosition().getY(),
                        e.getPosition().getX(), e.getPosition().getY()) <= 450) {
                    nearEnemy = true;
                    break;
                }
            }
            if (nearEnemy) weak.add(u);
        }
        if (weak.isEmpty()) {
            o.feasible = false;
            o.infeasibleReason = "no weakened unit near a visible enemy";
            o.summary = "Retreat: unavailable (no weakened unit near a visible enemy)";
            return o;
        }
        ContactTrack nearestEnemy = snap.tracker.nearestVisibleTo(snap.baseX, snap.baseY);
        float ex = nearestEnemy == null ? snap.baseX : nearestEnemy.x;
        float ey = nearestEnemy == null ? snap.baseY : nearestEnemy.y;
        double dx = snap.baseX - ex;
        double dy = snap.baseY - ey;
        double len = Math.sqrt(dx * dx + dy * dy);
        if (len < 1e-3) { dx = 1; dy = 0; len = 1; }
        float rx = clampX(snap, (float) (snap.baseX + dx / len * 150.0));
        float ry = clampY(snap, (float) (snap.baseY + dy / len * 150.0));
        int n = TargetSelector.orderSize(weak.size());
        for (int i = 0; i < n; i++) o.unitIds.add(weak.get(i).getRef().getInstanceId());
        o.targetX = rx;
        o.targetY = ry;
        o.cost = 0;
        o.summary = "Retreat: move " + n + " weakened unit(s) to ("
                + Math.round(rx) + "," + Math.round(ry) + ") away from the enemy";
        return o;
    }

    private DecisionOption hold() {
        DecisionOption o = new DecisionOption();
        o.id = HOLD;
        o.kind = "HOLD";
        o.hypothesis = "Because no action is needed, the commander should hold and keep the current plan.";
        o.summary = "Hold: keep the current plan and positions";
        o.cost = 0;
        o.feasible = true;
        o.holdReason = HoldReason.ONLY_HOLD_LEGAL;
        return o;
    }

    private static float clampX(ObservationSnapshot snap, float x) {
        float w = snap.worldWidth();
        return Math.max(snap.tileWidth, Math.min(Math.max(snap.tileWidth, w - snap.tileWidth), x));
    }

    private static float clampY(ObservationSnapshot snap, float y) {
        float h = snap.worldHeight();
        return Math.max(snap.tileHeight, Math.min(Math.max(snap.tileHeight, h - snap.tileHeight), y));
    }

    private static float[] nearestUnexplored(ObservationSnapshot snap, float fromX, float fromY) {
        if (snap.explored == null) return null;
        int h = snap.explored.length;
        int w = h == 0 ? 0 : snap.explored[0].length;
        if (w == 0) return null;
        int bestX = -1, bestY = -1;
        double bestD = Double.MAX_VALUE;
        for (int ty = 0; ty < h; ty++) {
            for (int tx = 0; tx < w; tx++) {
                if (snap.explored[ty][tx]) continue;
                float wx = (tx + 0.5f) * snap.tileWidth;
                float wy = (ty + 0.5f) * snap.tileHeight;
                double d = ContactTracker.dist2(fromX, fromY, wx, wy);
                if (d < bestD) { bestD = d; bestX = tx; bestY = ty; }
            }
        }
        if (bestX < 0) return null;
        return new float[]{(bestX + 0.5f) * snap.tileWidth, (bestY + 0.5f) * snap.tileHeight};
    }
}
