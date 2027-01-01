package rwcommander;

import io.github.rwx.mod.api.UnitRuntimeRef;
import io.github.rwx.mod.api.UnitRuntimeState;
import io.github.rwx.mod.api.WorldPosition;
import rwcommander.engine.UnitAssignmentTracker;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/**
 * Regression probe for the Phase 1 fixes:
 *  - Validator DEFEND repeat-cap exemption under base attack
 *  - Validator dwell bypass for absent / infeasible / on-cooldown previous posture
 *  - UnitAssignmentTracker accepted-order leases, hard cap and sweeper counters
 *  - OrderPersistenceTracker sampling/report format (logging only)
 */
public final class Phase1FixesProbe {
    private static int passed = 0;
    private static int failed = 0;

    private static void check(String name, boolean cond) {
        if (cond) {
            passed++;
            System.out.println("  PASS " + name);
        } else {
            failed++;
            System.out.println("  FAIL " + name);
        }
    }

    private static UnitRuntimeState unit(long id, String type, float x, float y, boolean building,
                                         boolean destroyed, boolean alive, Long targetId) {
        UnitRuntimeRef ref = new UnitRuntimeRef(id, type, 1);
        WorldPosition pos = new WorldPosition(x, y, 0f);
        return new UnitRuntimeState(ref, pos, 0f, type, building ? 1000f : 500f,
                building ? 1000f : 500f, 0f, 0f, 0f, 0f, 0f, 1f, 12f,
                destroyed, true, alive, false, false, false, false, !building, !building,
                building, false, false, targetId, new HashSet<String>(),
                new ArrayList<io.github.rwx.mod.api.UnitAvailableAction>(),
                new HashMap<String, Object>());
    }

    private static ObservationSnapshot snap(long tick) {
        ObservationSnapshot s = new ObservationSnapshot();
        s.tick = tick;
        s.baseX = 100f;
        s.baseY = 100f;
        s.credits = 10000.0;
        s.stats = UnitStatTable.empty();
        return s;
    }

    private static DecisionOption option(String id, String kind, long unitId, boolean feasible) {
        DecisionOption o = new DecisionOption();
        o.id = id;
        o.kind = kind;
        o.feasible = feasible;
        o.cost = 0.0;
        if (unitId >= 0) o.unitIds.add(unitId);
        return o;
    }

    private static List<DecisionOption> freshDwellOptions(boolean expandPresent, boolean expandFeasible) {
        List<DecisionOption> options = new ArrayList<>();
        if (expandPresent) {
            options.add(option(OptionGenerator.EXPAND, OptionGenerator.EXPAND, 1L, expandFeasible));
        }
        options.add(option(OptionGenerator.PRODUCE, OptionGenerator.PRODUCE, 1L, true));
        options.add(option(OptionGenerator.HOLD, "HOLD", -1L, true));
        return options;
    }

    private static DecisionOption byId(List<DecisionOption> options, String id) {
        for (DecisionOption o : options) if (o != null && id.equals(o.id)) return o;
        return null;
    }

    public static void main(String[] args) {
        CommanderConfig cfg = new CommanderConfig();
        Validator validator = new Validator(cfg);
        ObservationSnapshot base = snap(240);
        base.own.add(unit(1L, "probe_tank", 100f, 100f, false, false, true, null));

        System.out.println("== 1. Validator is legality-only; DEFEND is never blocked by repeat caps ==");
        for (int repeats = 3; repeats <= 6; repeats++) {
            List<DecisionOption> opts = new ArrayList<>();
            opts.add(option(OptionGenerator.DEFEND, OptionGenerator.DEFEND, 1L, true));
            opts.add(option(OptionGenerator.PRODUCE, OptionGenerator.PRODUCE, 1L, true));
            opts.add(option(OptionGenerator.HOLD, "HOLD", -1L, true));
            validator.validate(base, opts, new HashMap<String, Long>(), 1000 + repeats,
                    OptionGenerator.DEFEND, 0, repeats, true);
            DecisionOption defend = byId(opts, OptionGenerator.DEFEND);
            check("sustained siege repeats=" + repeats + ": DEFEND still legal under base attack",
                    defend != null && defend.canBeChosen());
            validator.validate(base, opts, new HashMap<String, Long>(), 1000,
                    OptionGenerator.DEFEND, 0, 3, false);
            check("repeats=" + repeats + ": DEFEND still legal without base attack (HysteresisLock owns repeat stability)",
                    defend != null && defend.canBeChosen());
        }
        List<DecisionOption> illegal = new ArrayList<>();
        illegal.add(option(OptionGenerator.DEFEND, OptionGenerator.DEFEND, 999L, true));
        illegal.add(option(OptionGenerator.PRODUCE, OptionGenerator.PRODUCE, 1L, true));
        illegal.add(option(OptionGenerator.HOLD, "HOLD", -1L, true));
        validator.validate(base, illegal);
        check("legality veto: missing unit is still rejected",
                byId(illegal, OptionGenerator.DEFEND).vetoReason != null
                        && byId(illegal, OptionGenerator.DEFEND).vetoReason.contains("unit no longer available"));
        check("legality veto: legal option in the same list is unaffected",
                byId(illegal, OptionGenerator.PRODUCE).canBeChosen());
        List<DecisionOption> outside = new ArrayList<>();
        DecisionOption outOfMap = option(OptionGenerator.ATTACK, OptionGenerator.ATTACK, 1L, true);
        outOfMap.targetX = base.worldWidth() + 1f;
        outOfMap.targetY = base.worldHeight() + 1f;
        outside.add(outOfMap);
        outside.add(option(OptionGenerator.HOLD, "HOLD", -1L, true));
        validator.validate(base, outside);
        check("legality veto: target outside map is still rejected",
                byId(outside, OptionGenerator.ATTACK).vetoReason != null
                        && byId(outside, OptionGenerator.ATTACK).vetoReason.contains("target outside map"));

        System.out.println("== 2. HysteresisLock is the single posture-stability owner ==");
        List<DecisionOption> ordinary = freshDwellOptions(true, true);
        validator.validate(base, ordinary, new HashMap<String, Long>(), 240,
                OptionGenerator.EXPAND, 0, 0, false);
        check("Validator applies no dwell veto to an ordinary feasible posture switch",
                byId(ordinary, OptionGenerator.PRODUCE).canBeChosen());
        rwcommander.engine.HysteresisLock<String> lock = new rwcommander.engine.HysteresisLock<>();
        rwcommander.engine.HysteresisLock.Result<String> first = lock.choose(
                OptionGenerator.EXPAND, 1.0, 0.0, 100, 0, 480, 0.1, false);
        rwcommander.engine.HysteresisLock.Result<String> held = lock.choose(
                OptionGenerator.PRODUCE, 0.9, 0.1, 300, 200, 480, 0.1, false);
        rwcommander.engine.HysteresisLock.Result<String> after = lock.choose(
                OptionGenerator.PRODUCE, 0.9, 0.1, 700, 600, 480, 0.1, false);
        rwcommander.engine.HysteresisLock.Result<String> emergency = lock.choose(
                OptionGenerator.DEFEND, 0.1, 0.9, 720, 620, 480, 0.1, true);
        check("HysteresisLock holds the incumbent inside minLockTicks",
                OptionGenerator.EXPAND.equals(first.choice) && held.locked
                        && OptionGenerator.EXPAND.equals(held.choice));
        check("HysteresisLock switches after minLockTicks when margin is met",
                after.switched && OptionGenerator.PRODUCE.equals(after.choice));
        check("HysteresisLock emergency bypasses lock and margin",
                emergency.switched && OptionGenerator.DEFEND.equals(emergency.choice));

        System.out.println("== 3. Assignment leases and idle sweeper ==");
        CommanderConfig leaseCfg = new CommanderConfig();
        leaseCfg.idleStallTicks = 180;
        leaseCfg.idleControlTicks = 30;
        leaseCfg.idleControlCooldownTicks = 30;
        UnitAssignmentTracker tracker = new UnitAssignmentTracker(leaseCfg);
        ObservationSnapshot leaseSnap = snap(0);
        leaseSnap.own.add(unit(10L, "probe_tank", 100f, 100f, false, false, true, null));
        tracker.update(leaseSnap, 0);
        DecisionOption defendOrder = option("defend", "DEFEND", 10L, true);
        check("rejected order does not create a lease",
                !UnitAssignmentTracker.registerLeaseIfAccepted(tracker, defendOrder, false, 0)
                        && !tracker.hasActiveLease(10L, 0));
        int defendTtl = UnitAssignmentTracker.DEFEND_GUARD_LEASE_TICKS;
        check("accepted defend order creates a role-aware bounded lease",
                UnitAssignmentTracker.registerLeaseIfAccepted(tracker, defendOrder, true, 0)
                        && tracker.hasActiveLease(10L, 180)
                        && tracker.leaseUntil(10L) == defendTtl
                        && defendTtl > leaseCfg.idleStallTicks);
        tracker.update(leaseSnap, 180);
        DecisionOption sweptAt180 = tracker.planControl(leaseSnap, 180, false);
        check("defending unit standing still beyond 180 ticks within its lease is not swept",
                sweptAt180 == null && tracker.sweeperFireCount() == 0
                        && tracker.leaseSkippedCount() >= 1
                        && tracker.activeLeaseCount(180) == 1);
        tracker.update(leaseSnap, defendTtl + 1);
        DecisionOption sweptAfterExpiry = tracker.planControl(leaseSnap, defendTtl + 1, false);
        check("same unit can be swept once the lease expires",
                sweptAfterExpiry != null && tracker.sweeperFireCount() == 1
                        && sweptAfterExpiry.unitIds.contains(10L));
        check("sweeper summary exposes both counters",
                tracker.summary().contains("sweeperFires=1")
                        && tracker.summary().contains("leaseSkipped="));

        check("lease TTLs are per-role: defend/guard > scout/engage > hold-like/rally > build",
                UnitAssignmentTracker.leaseTicksFor("defend") == UnitAssignmentTracker.DEFEND_GUARD_LEASE_TICKS
                        && UnitAssignmentTracker.leaseTicksFor("guard") == UnitAssignmentTracker.DEFEND_GUARD_LEASE_TICKS
                        && UnitAssignmentTracker.leaseTicksFor("scout") == UnitAssignmentTracker.SCOUT_LEASE_TICKS
                        && UnitAssignmentTracker.leaseTicksFor("engage") == UnitAssignmentTracker.ENGAGE_LEASE_TICKS
                        && UnitAssignmentTracker.leaseTicksFor("L1_HOLD") == UnitAssignmentTracker.MEDIUM_LEASE_TICKS
                        && UnitAssignmentTracker.leaseTicksFor("CTRL_SET_RALLY") == UnitAssignmentTracker.MEDIUM_LEASE_TICKS
                        && UnitAssignmentTracker.leaseTicksFor("expand") == UnitAssignmentTracker.SHORT_LEASE_TICKS
                        && UnitAssignmentTracker.leaseTicksFor("produce") == UnitAssignmentTracker.SHORT_LEASE_TICKS
                        && UnitAssignmentTracker.DEFEND_GUARD_LEASE_TICKS
                                > UnitAssignmentTracker.SCOUT_LEASE_TICKS
                        && UnitAssignmentTracker.SCOUT_LEASE_TICKS
                                > UnitAssignmentTracker.MEDIUM_LEASE_TICKS
                        && UnitAssignmentTracker.MEDIUM_LEASE_TICKS
                                > UnitAssignmentTracker.SHORT_LEASE_TICKS);

        // Staged units use the hold-like/rally lease and are also protected from the sweeper.
        ObservationSnapshot stageSnap = snap(0);
        stageSnap.own.add(unit(30L, "probe_tank", 120f, 120f, false, false, true, null));
        UnitAssignmentTracker stageTracker = new UnitAssignmentTracker(leaseCfg);
        stageTracker.update(stageSnap, 0);
        DecisionOption rallyOrder = option("CTRL_SET_RALLY", "SET_RALLY", 30L, true);
        check("accepted SET_RALLY order creates a hold-like staging lease",
                UnitAssignmentTracker.registerLeaseIfAccepted(stageTracker, rallyOrder, true, 0)
                        && stageTracker.leaseUntil(30L) == UnitAssignmentTracker.MEDIUM_LEASE_TICKS);
        stageTracker.update(stageSnap, 180);
        DecisionOption stagedAt180 = stageTracker.planControl(stageSnap, 180, false);
        check("staged unit standing still beyond 180 ticks within its lease is not swept",
                stagedAt180 == null && stageTracker.sweeperFireCount() == 0
                        && stageTracker.leaseSkippedCount() >= 1);
        stageTracker.update(stageSnap, UnitAssignmentTracker.MEDIUM_LEASE_TICKS + 1);
        DecisionOption stagedAfterExpiry = stageTracker.planControl(
                stageSnap, UnitAssignmentTracker.MEDIUM_LEASE_TICKS + 1, false);
        check("staged unit can be swept after its lease expires",
                stagedAfterExpiry != null && stagedAfterExpiry.unitIds.contains(30L));

        // Hard cap: repeated accepted orders can refresh only up to firstTick + HARD_MAX.
        tracker.registerLease("scout", java.util.Collections.singletonList(20L), 0);
        tracker.registerLease("scout", java.util.Collections.singletonList(20L), 200);
        tracker.registerLease("scout", java.util.Collections.singletonList(20L), 400);
        tracker.registerLease("scout", java.util.Collections.singletonList(20L), 800);
        tracker.registerLease("scout", java.util.Collections.singletonList(20L), 1000);
        check("repeated leases cannot exceed the hard max from first command",
                tracker.leaseUntil(20L) == UnitAssignmentTracker.HARD_MAX_LEASE_TICKS);
        List<Long> many = new ArrayList<>();
        for (long i = 1000; i < 1600; i++) many.add(i);
        tracker.registerLease("defend", many, 0);
        check("lease map is bounded",
                tracker.activeLeaseCount(0) <= UnitAssignmentTracker.MAX_TRACKED_LEASES);

        System.out.println("== 4. Order-persistence sampling (logging only) ==");
        OrderPersistenceTracker persistence = new OrderPersistenceTracker(true);
        ObservationSnapshot s0 = snap(100);
        s0.own.add(unit(1L, "probe_tank", 0f, 0f, false, false, true, null));
        DecisionOption moveOpt = option("defend", "ATTACK_MOVE", 1L, true);
        moveOpt.targetX = 100f;
        moveOpt.targetY = 0f;
        List<String> submitLines = persistence.recordAccepted(moveOpt, s0, 100);
        check("accepted non-HOLD submission logs submit and marks both lags pending",
                submitLines.size() == 1
                        && submitLines.get(0).contains("order-persistence submitted option=defend")
                        && persistence.pendingCount() == 1
                        && persistence.summaryFor("defend").pending30 == 1
                        && persistence.summaryFor("defend").pending120 == 1);
        ObservationSnapshot s30 = snap(130);
        s30.own.add(unit(1L, "probe_tank", 50f, 0f, false, false, true, 77L));
        List<String> lines30 = persistence.update(s30, 130);
        OrderPersistenceTracker.OptionSummary def = persistence.summaryFor("defend");
        check("+30 sample resolves moving-closer proxy and logs",
                lines30.size() == 1 && lines30.get(0).contains("+30")
                        && def.evaluated30 == 1 && def.alivePositional30 == 1
                        && def.movingCloser30 == 1 && def.retainEligible30 == 0
                        && def.pending30 == 0);
        ObservationSnapshot s120 = snap(220);
        s120.own.add(unit(1L, "probe_tank", 90f, 0f, false, false, true, 77L));
        List<String> lines120 = persistence.update(s120, 220);
        check("+120 sample resolves moving-closer proxy and logs",
                lines120.size() == 1 && lines120.get(0).contains("+120")
                        && def.evaluated120 == 1 && def.movingCloser120 == 1
                        && persistence.pendingCount() == 0);

        // Target-id retention + already-at-target persistence.
        OrderPersistenceTracker retention = new OrderPersistenceTracker(true);
        ObservationSnapshot r0 = snap(10);
        r0.own.add(unit(2L, "probe_tank", 100f, 100f, false, false, true, 55L));
        DecisionOption scout = option("scout", "MOVE", 2L, true);
        scout.targetX = 100f;
        scout.targetY = 100f;
        retention.recordAccepted(scout, r0, 10);
        ObservationSnapshot r30 = snap(40);
        r30.own.add(unit(2L, "probe_tank", 105f, 105f, false, false, true, 55L));
        retention.update(r30, 40);
        OrderPersistenceTracker.OptionSummary sc = retention.summaryFor("scout");
        check("already-at-target counts as persistent; retained targetId counted",
                sc.atTarget30 == 1 && sc.movingCloser30 == 1
                        && sc.retainEligible30 == 1 && sc.retained30 == 1);
        ObservationSnapshot r120 = snap(130);
        r120.own.add(unit(2L, "probe_tank", 105f, 105f, false, false, true, 99L));
        retention.update(r120, 130);
        check("targetId change is reported as not retained at +120",
                sc.retainEligible120 == 1 && sc.retained120 == 0);

        // Dead/missing are tracked separately; non-positional actions skip distance.
        OrderPersistenceTracker edge = new OrderPersistenceTracker(true);
        ObservationSnapshot e0 = snap(10);
        e0.own.add(unit(3L, "probe_tank", 0f, 0f, false, false, true, null));
        e0.own.add(unit(4L, "probe_tank", 0f, 0f, false, false, true, null));
        e0.own.add(unit(5L, "probe_tank", 0f, 0f, false, false, true, null));
        DecisionOption attack = option("attack", "ATTACK_MOVE", 3L, true);
        attack.unitIds.add(4L);
        attack.targetX = 200f;
        attack.targetY = 200f;
        DecisionOption build = option("build", "BUILD", 5L, true);
        edge.recordAccepted(attack, e0, 10);
        edge.recordAccepted(build, e0, 10);
        ObservationSnapshot e30 = snap(40);
        e30.own.add(unit(3L, "probe_tank", 0f, 0f, false, true, false, null));
        e30.own.add(unit(5L, "probe_tank", 0f, 0f, false, false, true, null));
        edge.update(e30, 40);
        OrderPersistenceTracker.OptionSummary atk = edge.summaryFor("attack");
        OrderPersistenceTracker.OptionSummary bld = edge.summaryFor("build");
        check("dead and missing units are counted separately from non-persistent units",
                atk.evaluated30 == 2 && atk.dead30 == 1 && atk.missing30 == 1
                        && atk.alivePositional30 == 0 && atk.movingCloser30 == 0);
        check("non-positional action skips the distance proxy",
                bld.evaluated30 == 1 && bld.nonPositional30 == 1
                        && bld.alivePositional30 == 0 && bld.movingCloser30 == 0);

        // Regression: RWX buildings report alive=false (BaseBuilding.updateAliveState), so a live
        // factory producing units must not be counted as dead at +30/+120.
        OrderPersistenceTracker factoryPersistence = new OrderPersistenceTracker(true);
        ObservationSnapshot f0 = snap(10);
        f0.own.add(unit(6L, "landFactory", 40f, 40f, true, false, false, null));
        DecisionOption produceOrder = option("produce", "CUSTOM_ACTION", 6L, true);
        produceOrder.targetX = 40f;
        produceOrder.targetY = 40f;
        factoryPersistence.recordAccepted(produceOrder, f0, 10);
        ObservationSnapshot f30 = snap(40);
        f30.own.add(unit(6L, "landFactory", 40f, 40f, true, false, false, null));
        factoryPersistence.update(f30, 40);
        ObservationSnapshot f120 = snap(130);
        f120.own.add(unit(6L, "landFactory", 40f, 40f, true, false, false, null));
        factoryPersistence.update(f120, 130);
        OrderPersistenceTracker.OptionSummary prod = factoryPersistence.summaryFor("produce");
        check("live factory/builder with building alive=false is not dead at +30/+120",
                prod.evaluated30 == 1 && prod.dead30 == 0 && prod.missing30 == 0
                        && prod.nonPositional30 == 1 && prod.movingCloser30 == 0
                        && prod.evaluated120 == 1 && prod.dead120 == 0 && prod.missing120 == 0
                        && prod.nonPositional120 == 1 && prod.movingCloser120 == 0);
        check("produce persistence is reported as non-positional, not dead/N/A",
                factoryPersistence.reportLines().stream().anyMatch(l ->
                        l.contains("produce +30") && l.contains("dead=0")
                                && l.contains("nonPositional=1"))
                        && factoryPersistence.reportLines().stream().anyMatch(l ->
                        l.contains("produce +120") && l.contains("dead=0")
                                && l.contains("nonPositional=1")));
        OrderPersistenceTracker destroyedFactory = new OrderPersistenceTracker(true);
        ObservationSnapshot df0 = snap(10);
        df0.own.add(unit(7L, "landFactory", 40f, 40f, true, false, false, null));
        DecisionOption destroyedProduce = option("produce", "CUSTOM_ACTION", 7L, true);
        destroyedFactory.recordAccepted(destroyedProduce, df0, 10);
        ObservationSnapshot df30 = snap(40);
        df30.own.add(unit(7L, "landFactory", 40f, 40f, true, true, false, null));
        destroyedFactory.update(df30, 40);
        OrderPersistenceTracker.OptionSummary destroyedProd = destroyedFactory.summaryFor("produce");
        check("destroyed factory is still counted as dead",
                destroyedProd.evaluated30 == 1 && destroyedProd.dead30 == 1
                        && destroyedProd.nonPositional30 == 0);
        List<String> reportLines = persistence.reportLines();
        check("report lines break down by option id and include proxy labels",
                reportLines.stream().anyMatch(l -> l.contains("option=defend"))
                        && reportLines.stream().anyMatch(l -> l.contains("defend +30"))
                        && reportLines.stream().anyMatch(l -> l.contains("movingCloser="))
                        && reportLines.stream().anyMatch(l -> l.contains("retainingTargetId=")));

        OrderPersistenceTracker disabled = new OrderPersistenceTracker(false);
        check("observeOnly=true disables sampling",
                disabled.recordAccepted(moveOpt, s0, 100).isEmpty()
                        && disabled.update(s30, 130).isEmpty()
                        && disabled.reportLines().isEmpty());

        System.out.println();
        System.out.println("RESULT: " + passed + "/" + (passed + failed) + " checks passed");
        if (failed > 0) System.exit(1);
    }
}
