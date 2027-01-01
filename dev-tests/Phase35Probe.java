package rwcommander;

import io.github.rwx.mod.api.AiTeamObservation;
import io.github.rwx.mod.api.UnitAvailableAction;
import io.github.rwx.mod.api.UnitRuntimeRef;
import io.github.rwx.mod.api.UnitRuntimeState;
import io.github.rwx.mod.api.WorldPosition;
import rwcommander.arch.BeliefState;
import rwcommander.arch.ModProfile;
import rwcommander.arch.UnitProfile;
import rwcommander.engine.DecisionDecoder;
import rwcommander.engine.DecisionScoring;
import rwcommander.engine.HardFeasibilityGate;
import rwcommander.engine.ResponseCurve;
import rwcommander.engine.ScoringConfig;
import rwcommander.engine.TacticalFocus;
import rwcommander.engine.TeamDirective;
import rwcommander.engine.UnitAssignmentTracker;
import rwcommander.engine.UtilityAI;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Phase 3.5 Category 1 probe:
 *  - hard feasibility gate (observable facts only)
 *  - named [0,1] response curves and file/threshold configuration
 *  - multiplicative combine + Dave Mark compensation + deterministic tie-breaking
 *  - multiplicative momentum modifier inside HysteresisLock (no new lock)
 *  - per-anchor vision staleness, local power ratios, builder/air/anti-air counts, savings goal
 *  - journal exposure of the local observation fields
 */
public final class Phase35Probe {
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

    private static boolean near(double a, double b, double eps) {
        return Math.abs(a - b) <= eps;
    }

    private static UnitRuntimeState unit(long id, String type, float x, float y,
                                         boolean building, boolean airborne) {
        UnitRuntimeRef ref = new UnitRuntimeRef(id, type, 1);
        WorldPosition pos = new WorldPosition(x, y, 0f);
        Map<String, Object> props = new HashMap<>();
        return new UnitRuntimeState(ref, pos, 0f, type, 1000f, 1000f, 0f, 0f,
                0f, 0f, 0f, 1f, 12f,
                false, true, true, false, false, false,
                airborne, true, true, building, "p_builder".equals(type), false, null,
                new HashSet<String>(), new ArrayList<>(), props);
    }

    private static UnitProfile profile(String id, double cost, String movement, boolean canAttack,
                                        boolean hitAir) {
        UnitStat stat = new UnitStat(id, cost, 500, 0, 12, movement,
                canAttack, true, hitAir, false, 180, 1000, 80, false, "factory", "probe");
        return UnitProfile.fromStat(stat, null);
    }

    private static ModProfile modProfile() {
        return new ModProfile(Arrays.asList(
                profile("p_builder", 100, "LAND", false, false),
                profile("p_tank", 500, "LAND", true, false),
                profile("p_air", 300, "AIR", true, false),
                profile("p_aa", 400, "LAND", true, true),
                profile("p_ground", 200, "LAND", true, false)));
    }

    private static ObservationSnapshot snapshot() {
        ObservationSnapshot s = new ObservationSnapshot();
        s.tick = 1000;
        s.baseX = 100f;
        s.baseY = 100f;
        s.credits = 500.0;
        s.mapWidthTiles = 500;
        s.mapHeightTiles = 500;
        s.tileWidth = 20f;
        s.tileHeight = 20f;
        s.stats = UnitStatTable.empty();
        s.tracker = new ContactTracker();
        return s;
    }

    private static DecisionOption option(String id, String kind, float x, float y) {
        DecisionOption o = new DecisionOption();
        o.id = id;
        o.kind = kind;
        o.feasible = true;
        o.targetX = x;
        o.targetY = y;
        return o;
    }

    public static void main(String[] args) throws Exception {
        ScoringConfig defaults = new ScoringConfig();
        ScoringConfig.setForTests(defaults);
        try {
            probeHardGate();
            probeResponseCurves();
            probeScoringMath();
            probeMomentumAndDecoder();
            probeLocalObservationAndJournal();
            probeBeliefStaleness();
            probeSavingsGoal();
            probeProductionRoles();
            probeCausalLine();
            probeFallbackCandidates();
            probeOwnershipLanes();
            probeMultiCurrency();
        } finally {
            System.clearProperty(ScoringConfig.CONFIG_SYS_PROP);
            ScoringConfig.setForTests(new ScoringConfig());
        }
        System.out.println("RESULT: passed=" + passed + " failed=" + failed);
        if (failed > 0) System.exit(1);
    }

    private static void probeHardGate() {
        System.out.println("== 1. Hard feasibility gate ==");
        ObservationSnapshot snap = snapshot();
        check("HOLD is always allowed",
                HardFeasibilityGate.check(snap, option(OptionGenerator.HOLD, "HOLD", 0, 0)).allowed);
        check("null option is vetoed",
                !HardFeasibilityGate.check(snap, null).allowed);
        check("target outside observed map bounds is vetoed",
                !HardFeasibilityGate.check(snap, option("a", "ATTACK_MOVE", 99999f, 10f)).allowed);
        check("non-finite target coordinate is vetoed",
                !HardFeasibilityGate.check(snap, option("b", "ATTACK_MOVE", Float.NaN, 10f)).allowed);

        DecisionOption noContact = option("c", "ATTACK_MOVE", 100f, 100f);
        noContact.localOrderStatus = LocalOrderOdds.STATUS_INSUFFICIENT_CONTACT;
        HardFeasibilityGate.Result r1 = HardFeasibilityGate.check(snap, noContact);
        check("insufficient visible contact is a hard veto",
                !r1.allowed && r1.reason.contains("insufficient visible contact"));

        DecisionOption lowOdds = option("d", "ATTACK_MOVE", 100f, 100f);
        lowOdds.localOrderStatus = LocalOrderOdds.STATUS_INSUFFICIENT_ODDS;
        HardFeasibilityGate.Result r2 = HardFeasibilityGate.check(snap, lowOdds);
        check("local odds below attackPowerRatio is a hard veto",
                !r2.allowed && r2.reason.contains("attackPowerRatio"));

        DecisionOption noTarget = option("e", "ATTACK_MOVE", 100f, 100f);
        noTarget.targetX = null;
        noTarget.targetY = null;
        check("attack-move without an observed target is vetoed",
                !HardFeasibilityGate.check(snap, noTarget).allowed);
        DecisionOption noUnits = option("f", "ATTACK_MOVE", 100f, 100f);
        check("attack-move without a selected unit is vetoed",
                !HardFeasibilityGate.check(snap, noUnits).allowed);
        DecisionOption valid = option("g", "ATTACK_MOVE", 100f, 100f);
        valid.unitIds.add(1L);
        check("valid observable attack-move is allowed",
                HardFeasibilityGate.check(snap, valid).allowed);
    }

    private static void probeResponseCurves() throws Exception {
        System.out.println("== 2. Named response curves and configuration ==");
        boolean finite01 = true;
        boolean deterministic = true;
        for (String name : ResponseCurve.NAMED) {
            ResponseCurve c = new ResponseCurve(name, ResponseCurve.defaultParam(name));
            for (double x : new double[]{-1.0, 0.0, 0.25, 0.5, 0.75, 1.0, 2.0,
                    Double.NaN, Double.POSITIVE_INFINITY}) {
                double v = c.apply(x);
                if (Double.isNaN(v) || Double.isInfinite(v) || v < 0.0 || v > 1.0) finite01 = false;
                if (v != c.apply(x)) deterministic = false;
            }
        }
        check("all 8 named curves map any input to a finite [0,1] value deterministically",
                finite01 && deterministic && ResponseCurve.NAMED.length == 8);
        check("power:2 maps 0.5 -> 0.25",
                near(new ResponseCurve("power", 2.0).apply(0.5), 0.25, 1e-9));
        check("smoothstep maps 0 -> 0, 0.5 -> 0.5, 1 -> 1",
                near(ResponseCurve.of("smoothstep").apply(0.0), 0.0, 1e-9)
                        && near(ResponseCurve.of("smoothstep").apply(0.5), 0.5, 1e-9)
                        && near(ResponseCurve.of("smoothstep").apply(1.0), 1.0, 1e-9));
        check("inverse_linear maps 0.25 -> 0.75",
                near(ResponseCurve.of("inverse_linear").apply(0.25), 0.75, 1e-9));
        ResponseCurve threshold = ResponseCurve.of("threshold:0.8");
        check("threshold:0.8 switches at the configured threshold",
                near(threshold.apply(0.79), 0.0, 1e-12) && near(threshold.apply(0.80), 1.0, 1e-12));

        Properties p = new Properties();
        p.setProperty("scoring.curve.push.odds", "threshold:0.8");
        p.setProperty("scoring.momentum.multiplier", "1.5");
        p.setProperty("scoring.compensation.strength", "0.5");
        ScoringConfig.applyCommanderProperties(p);
        ScoringConfig active = ScoringConfig.get();
        check("commander.properties keys override named curves/thresholds and momentum",
                near(active.momentumMultiplier, 1.5, 1e-9)
                        && near(active.compensationStrength, 0.5, 1e-9)
                        && near(active.curveFor("push.odds").apply(0.8), 1.0, 1e-12)
                        && near(active.curveFor("push.odds").apply(0.7), 0.0, 1e-12));

        File cfgFile = new File("rw-commander-mod/build/phase35-scoring.properties");
        cfgFile.getParentFile().mkdirs();
        try (Writer w = new OutputStreamWriter(new FileOutputStream(cfgFile), StandardCharsets.UTF_8)) {
            w.write("momentum.multiplier=1.4\ncurve.flank.contact=sqrt\n");
        }
        System.setProperty(ScoringConfig.CONFIG_SYS_PROP, cfgFile.getAbsolutePath());
        ScoringConfig reloaded = ScoringConfig.reload();
        check("standalone scoring properties file is loaded and named curves are configurable",
                near(reloaded.momentumMultiplier, 1.4, 1e-9)
                        && "sqrt".equals(reloaded.curveFor("flank.contact").name)
                        && reloaded.source != null && !reloaded.source.isEmpty());
        System.clearProperty(ScoringConfig.CONFIG_SYS_PROP);
        ScoringConfig.setForTests(new ScoringConfig());
    }

    private static void probeScoringMath() {
        System.out.println("== 3. Multiplicative combine, compensation, tie-breaking ==");
        ScoringConfig cfg = new ScoringConfig();
        Map<String, Double> two = new LinkedHashMap<>();
        two.put("a", 0.5);
        two.put("b", 0.5);
        DecisionScoring.Result r2 = DecisionScoring.score("two", two, cfg);
        // P=0.25, compFactor=0.5, comp=(1-0.25)*0.5=0.375, score=P+P*comp*1=0.34375
        check("two-factor product and compensation match Dave Mark formula",
                near(r2.product, 0.25, 1e-9)
                        && near(r2.compensationFactor, 0.5, 1e-9)
                        && near(r2.compensation, 0.375, 1e-9)
                        && near(r2.score, 0.34375, 1e-9));

        Map<String, Double> one = Collections.singletonMap("a", 0.6);
        DecisionScoring.Result r1 = DecisionScoring.score("one", one, cfg);
        check("single consideration is unchanged by compensation",
                near(r1.product, 0.6, 1e-9) && near(r1.score, 0.6, 1e-9)
                        && near(r1.compensationFactor, 0.0, 1e-9));

        Map<String, Double> zero = new LinkedHashMap<>();
        zero.put("a", 0.0);
        zero.put("b", 1.0);
        zero.put("c", 1.0);
        DecisionScoring.Result rz = DecisionScoring.score("zero", zero, cfg);
        check("a zero factor stays exactly zero (never resurrected by compensation)",
                near(rz.score, 0.0, 1e-12) && near(rz.product, 0.0, 1e-12));

        Map<String, Double> add = new LinkedHashMap<>();
        add.put("a", 0.8);
        add.put("b", 0.8);
        add.put("c", 0.8);
        DecisionScoring.Result r3 = DecisionScoring.score("three", add, cfg);
        check("compensation is bounded in [0,1] and strictly compensates product",
                r3.score >= r3.product && r3.score <= 1.0
                        && near(r3.compensationFactor, 2.0 / 3.0, 1e-9));

        String[] names = {"zeta", "alpha", "mid"};
        int win = DecisionScoring.deterministicWinner(new double[]{0.5, 0.5, 0.5}, names);
        check("exact ties break deterministically to the lexicographically smaller name",
                "alpha".equals(names[win])
                        && win == DecisionScoring.deterministicWinner(new double[]{0.5, 0.5, 0.5}, names));
        int higher = DecisionScoring.deterministicWinner(new double[]{0.4, 0.6, 0.5}, names);
        check("higher finite score wins over tie-break", "alpha".equals(names[higher]));
    }

    private static void probeMomentumAndDecoder() {
        System.out.println("== 4. Momentum modifier in HysteresisLock/DecisionDecoder ==");
        ScoringConfig cfg = new ScoringConfig();
        ScoringConfig.setForTests(cfg);
        CommanderConfig cc = new CommanderConfig();
        cc.archRandomness = 0.0;
        cc.archRandomTopK = 2;
        cc.archTeamLockTicks = 100;
        cc.archSwitchMargin = 0.20;
        DecisionDecoder decoder = new DecisionDecoder(cc);
        String[] names = {TeamDirective.COORDINATE_PUSH, TeamDirective.TEAM_DEFEND};

        DecisionDecoder.Beat first = decoder.selectTeam(names, new double[]{0.80, 0.70}, 0, false);
        DecisionDecoder.Beat nearButLower = decoder.selectTeam(names, new double[]{0.60, 0.70}, 500, false);
        DecisionDecoder.Beat strong = decoder.selectTeam(names, new double[]{0.60, 0.80}, 1000, false);
        check("incumbent receives multiplicative momentum x1.25",
                first.momentumMultiplier == 1.25
                        && near(nearButLower.momentumMultiplier, 1.25, 1e-12)
                        && near(nearButLower.momentumBonus, 0.15, 1e-9));
        check("momentum keeps a 0.60 incumbent over a 0.70 challenger (0.60*1.25=0.75)",
                first.choice.equals(TeamDirective.COORDINATE_PUSH)
                        && nearButLower.choice.equals(TeamDirective.COORDINATE_PUSH)
                        && !nearButLower.switched);
        check("a challenger that beats the momentum-adjusted incumbent still switches",
                strong.choice.equals(TeamDirective.TEAM_DEFEND) && strong.switched);
        check("default scoring replaces the fixed 0.20 switch gap with margin 0",
                near(nearButLower.switchMargin, 0.0, 1e-12));

        // Deterministic tie-breaking in DecisionDecoder with equal raw scores and reversed order.
        cc.archRandomness = 0.0;
        DecisionDecoder tieDecoder = new DecisionDecoder(cc);
        String[] tieNames = {"zeta", "alpha"};
        DecisionDecoder.Beat tie = tieDecoder.selectTeam(tieNames, new double[]{0.5, 0.5}, 0, false);
        check("DecisionDecoder equal-score tie picks the lexicographically smaller name",
                "alpha".equals(tie.choice));

        // Explicit deterministic switch margin override is honored when configured.
        Properties p = new Properties();
        p.setProperty("scoring.switch.margin", "0.05");
        ScoringConfig.applyCommanderProperties(p);
        DecisionDecoder marginDecoder = new DecisionDecoder(cc);
        DecisionDecoder.Beat m0 = marginDecoder.selectTeam(names, new double[]{0.80, 0.70}, 0, false);
        DecisionDecoder.Beat m1 = marginDecoder.selectTeam(names, new double[]{0.60, 0.79}, 500, false);
        // 0.79 >= 0.60*1.25 + 0.05 => 0.79 < 0.80, so incumbent stays.
        DecisionDecoder.Beat m2 = marginDecoder.selectTeam(names, new double[]{0.60, 0.81}, 1000, false);
        check("configured switch margin is applied after momentum",
                near(m1.switchMargin, 0.05, 1e-12)
                        && m0.choice.equals(TeamDirective.COORDINATE_PUSH)
                        && m1.choice.equals(TeamDirective.COORDINATE_PUSH)
                        && m2.choice.equals(TeamDirective.TEAM_DEFEND) && m2.switched);
        ScoringConfig.setForTests(new ScoringConfig());
    }

    private static void probeLocalObservationAndJournal() throws Exception {
        System.out.println("== 5. Local observation fields and journal exposure ==");
        ModProfile prof = modProfile();
        ObservationSnapshot snap = snapshot();
        snap.profile = prof;
        snap.credits = 500.0;
        snap.own.add(unit(1L, "p_builder", 100f, 100f, false, false));
        snap.own.add(unit(2L, "p_tank", 120f, 100f, false, false));
        snap.visibleEnemies.add(unit(10L, "p_air", 500f, 100f, false, true));
        snap.visibleEnemies.add(unit(11L, "p_aa", 520f, 100f, false, false));
        snap.visibleEnemies.add(unit(12L, "p_ground", 540f, 100f, false, false));

        check("builderCount counts live non-building builders", snap.builderCount() == 1);
        check("visibleAirCount counts visible air enemies only", snap.visibleAirCount(prof) == 1);
        check("visibleAntiAirCount counts visible air-capable attackers only",
                snap.visibleAntiAirCount(prof) == 1);
        check("localOwnPower and localEnemyPower use visible units and profile costs",
                near(snap.localOwnPower(prof), 600.0, 1e-9)
                        && near(snap.localEnemyPower(prof), 900.0, 1e-9)
                        && near(snap.localPowerRatio(prof), 600.0 / 900.0, 1e-9));
        check("localPowerRatio is 0 when no enemy is visible (no blind confidence)",
                near(snapshot().localPowerRatio(prof), 0.0, 1e-12));

        // Unseen enemies cannot affect any local observation field: clone only visible army.
        ObservationSnapshot empty = snapshot();
        empty.profile = prof;
        empty.own.add(unit(1L, "p_builder", 100f, 100f, false, false));
        empty.own.add(unit(2L, "p_tank", 120f, 100f, false, false));
        check("no visible enemy means air/AA/ratio are zero",
                empty.visibleAirCount(prof) == 0
                        && empty.visibleAntiAirCount(prof) == 0
                        && near(empty.localPowerRatio(prof), 0.0, 1e-12));

        File logDir = new File("rw-commander-mod/build/phase35-probe-logs");
        if (logDir.exists()) {
            File[] old = logDir.listFiles();
            if (old != null) for (File f : old) f.delete();
        }
        DecisionJournal journal = new DecisionJournal(logDir.getPath(), "probe");
        DecisionJournal.Outcome out = new DecisionJournal.Outcome();
        out.chosenId = OptionGenerator.EXPAND;
        out.executedId = OptionGenerator.EXPAND;
        out.mode = "architecture";
        out.authority = "architecture";
        out.authorityReason = "probe";
        out.causalLine = "L2 chose EXPAND because authority=architecture (probe); utility=0.5000";
        DecisionJournal.Outcome l1Out = new DecisionJournal.Outcome();
        l1Out.layer = DecisionJournal.LAYER_1;
        l1Out.chosenId = Layer1Controller.DEFEND;
        l1Out.executedId = Layer1Controller.DEFEND;
        l1Out.mode = "architecture";
        CommanderConfig cfg = new CommanderConfig();
        cfg.savingsGoalCost = 2000.0;
        try {
            journal.append(snap, Collections.singletonList(option(OptionGenerator.EXPAND, "BUILD", 10f, 10f)),
                    out, Collections.singletonList(option(Layer1Controller.DEFEND, "ATTACK_MOVE", 10f, 10f)),
                    l1Out, cfg);
            String json = new String(Files.readAllBytes(journal.file().toPath()), StandardCharsets.UTF_8);
            check("journal exposes localObservation ratio, builder/air/AA counts and savings goal",
                    json.contains("\"localObservation\":")
                            && json.contains("\"localPowerRatio\":0.6667")
                            && json.contains("\"builderCount\":1")
                            && json.contains("\"visibleAirCount\":1")
                            && json.contains("\"visibleAntiAirCount\":1")
                            && json.contains("\"savingsGoalCost\":2000.0000")
                            && json.contains("\"savingForGoal\":true")
                            && json.contains("\"causalLine\":\"L2 chose EXPAND because authority=architecture (probe); utility=0.5000\"")
                            && json.contains("\"productionRole\":\"\""));
        } finally {
            journal.close();
        }
    }

    private static void probeBeliefStaleness() {
        System.out.println("== 6. Per-anchor vision staleness (ticks) ==");
        ObservationSnapshot snap = snapshot();
        snap.baseX = 100f;
        snap.baseY = 100f;
        snap.knownPools.add(new ObservationSnapshot.PoolInfo(1000f, 1000f, false, 1200.0));
        snap.visibleEnemies.add(unit(20L, "p_ground", 1050f, 1050f, false, false));
        BeliefState belief = new BeliefState();
        belief.updateAnchorStaleness(snap, 100);
        check("visible enemy refreshes the pool anchor and creates a cluster anchor",
                belief.poolAnchorStalenessTicks(1000f, 1000f, 100) == 0
                        && belief.anchorStalenessTicks(100).containsKey("cluster:2:2")
                        && belief.anchorStalenessTicks(100).get("cluster:2:2") == 0);
        check("base anchor is not refreshed when no enemy is near base",
                belief.baseAnchorStalenessTicks(100) == 100);

        snap.visibleEnemies.clear();
        belief.updateAnchorStaleness(snap, 300);
        check("anchor ages increase using tick timestamps only when nothing is visible",
                belief.poolAnchorStalenessTicks(1000f, 1000f, 300) == 200
                        && belief.anchorStalenessTicks(300).get("cluster:2:2") == 200
                        && belief.baseAnchorStalenessTicks(300) == 300);

        snap.visibleEnemies.add(unit(21L, "p_ground", 120f, 110f, false, false));
        belief.updateAnchorStaleness(snap, 500);
        check("visible enemy near base refreshes base only; distant pool/cluster keep aging",
                belief.baseAnchorStalenessTicks(500) == 0
                        && belief.poolAnchorStalenessTicks(1000f, 1000f, 500) == 400
                        && belief.anchorStalenessTicks(500).get("cluster:2:2") == 400
                        && belief.anchorStalenessTicks(500).containsKey("cluster:0:0"));
    }

    private static void probeSavingsGoal() {
        System.out.println("== 7. Explicit savings-goal flag and utility behavior ==");
        ModProfile prof = modProfile();
        ObservationSnapshot snap = snapshot();
        snap.profile = prof;
        snap.credits = 500.0;
        snap.own.add(unit(1L, "p_builder", 100f, 100f, false, false));
        snap.own.add(unit(2L, "p_tank", 120f, 100f, false, false));

        UtilityAI.ScoreSet noGoal = UtilityAI.individualScoreSet(snap, prof, null, null,
                false, 1.0, 1000, 0.0, 0.0);
        UtilityAI.ScoreSet withGoal = UtilityAI.individualScoreSet(snap, prof, null, null,
                false, 1.0, 1000, 0.0, 2000.0);
        double baseExpand = noGoal.scores[TacticalFocus.indexOf(TacticalFocus.EXPAND_ECONOMY)];
        double goalExpand = withGoal.scores[TacticalFocus.indexOf(TacticalFocus.EXPAND_ECONOMY)];
        check("default overload equals explicit savingsGoalCost=0",
                near(baseExpand, UtilityAI.individualScoreSet(snap, prof, null, null,
                        false, 1.0, 1000, 0.0).scores[
                        TacticalFocus.indexOf(TacticalFocus.EXPAND_ECONOMY)], 1e-12));
        check("savings goal adds explicit expand.savingsGoal factor and raises Expand score",
                goalExpand > baseExpand
                        && withGoal.breakdownFor(TacticalFocus.EXPAND_ECONOMY)
                        .factor("expand.savingsGoal") != null
                        && noGoal.breakdownFor(TacticalFocus.EXPAND_ECONOMY)
                        .factor("expand.savingsGoal") == null);
        check("savings goal flag is true below goal and false at/above goal",
                snap.savingForGoal(2000.0) && !snap.savingForGoal(500.0)
                        && !snap.savingForGoal(0.0));

        UtilityAI.ScoreSet teamNoGoal = UtilityAI.teamScoreSet(snap, prof, null, null,
                null, false, 1.0, 1000, 0.0);
        UtilityAI.ScoreSet teamGoal = UtilityAI.teamScoreSet(snap, prof, null, null,
                null, false, 1.0, 1000, 2000.0);
        double baseEcon = teamNoGoal.scores[TeamDirective.indexOf(TeamDirective.ECONOMIC_BOOM)];
        double goalEcon = teamGoal.scores[TeamDirective.indexOf(TeamDirective.ECONOMIC_BOOM)];
        check("savings goal adds economy.savingsGoal factor and raises Economic_Boom score",
                goalEcon > baseEcon
                        && teamGoal.breakdownFor(TeamDirective.ECONOMIC_BOOM)
                        .factor("economy.savingsGoal") != null
                        && teamNoGoal.breakdownFor(TeamDirective.ECONOMIC_BOOM)
                        .factor("economy.savingsGoal") == null);
    }

    private static UnitAvailableAction action(String typeId, boolean canBuild) {
        Map<String, Object> props = new HashMap<>();
        if (canBuild) props.put("target.canBuild", Boolean.TRUE);
        return new UnitAvailableAction("act-" + typeId, "Act", "popupQueue", typeId,
                false, 0, true, false, false, null, 0, 0f, props);
    }

    private static void probeProductionRoles() {
        System.out.println("== 8. Role-requirement selection from UnitStatTable/capabilities ==");
        ObservationSnapshot snap = snapshot();
        UnitStat statAA = new UnitStat("u_aa", 100, 100, 0, 10, "LAND", true, true, true, false,
                150, 1000, 20, false, "", "probe");
        UnitStat statGroundOnly = new UnitStat("u_ground", 100, 100, 0, 10, "LAND", true, true, false, false,
                150, 1000, 20, false, "", "probe");
        UnitStat statAAAir = new UnitStat("u_aa_air", 100, 100, 0, 10, "LAND", true, true, true, false,
                150, 1000, 20, false, "", "probe");
        UnitStat statBuilder = new UnitStat("u_builder", 100, 100, 0, 10, "LAND", false, false, false, false,
                0, 1000, 0, false, "", "probe");

        check("missing builder makes a builder-capable production candidate BUILDER",
                OptionGenerator.ROLE_BUILDER.equals(
                        OptionGenerator.classifyProductionRole(snap, action("u_builder", true), statBuilder)));
        snap.own.add(unit(1L, "p_builder", 100f, 100f, false, false));
        snap.visibleEnemies.add(unit(10L, "p_air", 500f, 100f, false, true));
        check("visible air enemy with no own anti-air makes an anti-air candidate ANTI_AIR",
                OptionGenerator.ROLE_ANTI_AIR.equals(
                        OptionGenerator.classifyProductionRole(snap, action("u_aa", false), statAA))
                        && !OptionGenerator.ROLE_ANTI_AIR.equals(
                        OptionGenerator.classifyProductionRole(snap, action("u_ground", false), statGroundOnly)));
        check("own anti-air unit satisfies the anti-air requirement",
                snap.ownAntiAirCount(snap.profile) == 0);
        snap.own.add(unit(2L, "u_aa", 110f, 100f, false, false));
        snap.stats = UnitStatTable.empty();
        snap.stats.learn(unit(2L, "u_aa", 110f, 100f, false, false));
        check("ownAntiAirCount uses UnitStatTable canHitAir capability and satisfies the requirement",
                snap.ownAntiAirCount(snap.profile) == 1
                        && OptionGenerator.ROLE_ARMY.equals(
                        OptionGenerator.classifyProductionRole(snap, action("u_aa", false), statAAAir)));
        ObservationSnapshot noCombat = snapshot();
        noCombat.own.add(unit(1L, "p_builder", 100f, 100f, false, false));
        check("no owned combat unit makes a combat candidate COMBAT",
                OptionGenerator.ROLE_COMBAT.equals(
                        OptionGenerator.classifyProductionRole(noCombat, action("u_ground", false), statGroundOnly)));
        noCombat.own.add(unit(2L, "p_tank", 110f, 100f, false, false));
        check("satisfied requirements leave the candidate as ARMY",
                OptionGenerator.ROLE_ARMY.equals(
                        OptionGenerator.classifyProductionRole(noCombat, action("u_ground", false), statGroundOnly)));
    }

    private static void probeFallbackCandidates() {
        System.out.println("== 10. Deterministic same-tick Top-K fallback candidates ==");
        DecisionOption produce = option(OptionGenerator.PRODUCE, "CUSTOM_ACTION", 0f, 0f);
        DecisionOption defend = option(OptionGenerator.DEFEND, "DEFEND", 0f, 0f);
        DecisionOption expand = option(OptionGenerator.EXPAND, "BUILD", 100f, 100f);
        DecisionOption retreat = option(OptionGenerator.RETREAT, "MOVE", 10f, 10f);
        DecisionOption hold = option(OptionGenerator.HOLD, "HOLD", 0f, 0f);
        DecisionOption vetoed = option(OptionGenerator.ATTACK, "ATTACK_MOVE", 20f, 20f);
        vetoed.vetoReason = "probe veto";
        DecisionOption infeasible = option(OptionGenerator.SCOUT, "MOVE", 30f, 30f);
        infeasible.feasible = false;
        List<DecisionOption> options = new ArrayList<>();
        options.add(produce);
        options.add(hold);
        options.add(vetoed);
        options.add(expand);
        options.add(retreat);
        options.add(infeasible);
        options.add(defend);
        java.util.Set<String> tried = new java.util.HashSet<>();
        tried.add(OptionGenerator.EXPAND);
        List<DecisionOption> ordered = CommanderMod.fallbackCandidates(options, tried);
        List<String> ids = new ArrayList<>();
        for (DecisionOption o : ordered) ids.add(o.id);
        check("fallback candidates exclude tried, vetoed, infeasible and HOLD",
                !ids.contains(OptionGenerator.EXPAND)
                        && !ids.contains(OptionGenerator.ATTACK)
                        && !ids.contains(OptionGenerator.SCOUT)
                        && !ids.contains(OptionGenerator.HOLD));
        check("fallback candidates follow deterministic rule priority (DEFEND, RETREAT, PRODUCE)",
                ids.equals(java.util.Arrays.asList(OptionGenerator.DEFEND,
                        OptionGenerator.RETREAT, OptionGenerator.PRODUCE)));
        check("fallback candidate order is stable across repeated calls",
                ids.equals(idsOf(CommanderMod.fallbackCandidates(options, tried))));
    }

    private static void probeOwnershipLanes() {
        System.out.println("== 11. Explicit lane ownership shared by economy/production/combat/scout/control ==");
        UnitAssignmentTracker tracker = new UnitAssignmentTracker(new CommanderConfig());
        check("ECONOMY BUILD/EXPAND/REPAIR and PRODUCTION options route to their lanes",
                UnitAssignmentTracker.LANE_ECONOMY.equals(UnitAssignmentTracker.laneForOption(OptionGenerator.EXPAND))
                        && UnitAssignmentTracker.LANE_ECONOMY.equals(UnitAssignmentTracker.laneForOption("L1_BUILD"))
                        && UnitAssignmentTracker.LANE_PRODUCTION.equals(UnitAssignmentTracker.laneForOption(OptionGenerator.PRODUCE)));
        check("COMBAT and SCOUT/control options route to their lanes",
                UnitAssignmentTracker.LANE_COMBAT.equals(UnitAssignmentTracker.laneForOption(Layer1Controller.DEFEND))
                        && UnitAssignmentTracker.LANE_COMBAT.equals(UnitAssignmentTracker.laneForOption(Layer1Controller.ENGAGE))
                        && UnitAssignmentTracker.LANE_SCOUT.equals(UnitAssignmentTracker.laneForOption(Layer1Controller.SCOUT))
                        && UnitAssignmentTracker.LANE_COMBAT.equals(UnitAssignmentTracker.laneForOption("CTRL_IDLE_GUARD"))
                        && UnitAssignmentTracker.LANE_CONTROL.equals(UnitAssignmentTracker.laneForOption("HOLD")));
        tracker.registerLease(OptionGenerator.EXPAND, Collections.singletonList(1L), 100);
        check("accepted economy lease records ECONOMY as the unit owner",
                UnitAssignmentTracker.LANE_ECONOMY.equals(tracker.ownerLane(1L, 100))
                        && tracker.isOwnedByOtherLane(1L, 100, UnitAssignmentTracker.LANE_COMBAT)
                        && !tracker.isOwnedByOtherLane(1L, 100, UnitAssignmentTracker.LANE_ECONOMY));
        int until = UnitAssignmentTracker.leaseTicksFor(OptionGenerator.EXPAND);
        check("expired lease releases ownership and allows another lane",
                tracker.ownerLane(1L, 100 + until + 1) == null
                        && !tracker.isOwnedByOtherLane(1L, 100 + until + 1, UnitAssignmentTracker.LANE_COMBAT));
        tracker.registerLease(Layer1Controller.DEFEND, Collections.singletonList(2L), 200);
        check("accepted combat lease is owned by COMBAT and blocks CONTROL sweeper ownership",
                UnitAssignmentTracker.LANE_COMBAT.equals(tracker.ownerLane(2L, 200))
                        && tracker.isOwnedByOtherLane(2L, 200, UnitAssignmentTracker.LANE_CONTROL));
    }

    private static void probeMultiCurrency() {
        System.out.println("== 12. Runtime multi-currency balances and costs ==");
        AiTeamObservation custom = new AiTeamObservation(7, "probe", 999.0, 999.0, 3, false, true,
                new LinkedHashMap<>(Map.of("minerals", 40.0, "gas", 12.0)));
        Map<String, Double> balances = Economy.balances(custom, 999.0, 999.0);
        check("custom resource map keeps every currency and adds no phantom credits/energy",
                balances.size() == 2 && balances.get("minerals") == 40.0 && balances.get("gas") == 12.0
                        && !balances.containsKey("credits") && !balances.containsKey("energy"));
        Map<String, Double> fallback = Economy.balances(null, 100.0, 25.0);
        check("scalar fallback is used only when no resource map exists",
                fallback.equals(Map.of("credits", 100.0, "energy", 25.0)));

        Map<String, Object> props = new LinkedHashMap<>();
        props.put("cost.credits", 50.0);
        props.put("cost.resource.minerals", 20.0);
        props.put("cost.additional.energy", 5.0);
        UnitAvailableAction action = new UnitAvailableAction("a1", "Build", "BUILD", "probe", true, 0,
                true, false, false, null, 0, 0f, props);
        Map<String, Double> cost = Economy.cost(action, null);
        check("action cost keeps credits, custom resource and additional energy separately",
                cost.size() == 3 && cost.get("credits") == 50.0 && cost.get("minerals") == 20.0
                        && cost.get("energy") == 5.0);
        Map<String, Double> have = new LinkedHashMap<>(Map.of("credits", 100.0, "minerals", 10.0, "energy", 100.0));
        check("affordability fails when any single currency is short (minerals)",
                !Economy.canAfford(cost, have));
        have.put("minerals", 25.0);
        check("affordability passes only when all currency buckets suffice",
                Economy.canAfford(cost, have));
        Map<String, Double> costOnlyCustom = new LinkedHashMap<>(Map.of("gas", 3.0));
        check("custom-currency-only cost is accepted against custom-only balances",
                Economy.canAfford(costOnlyCustom, balances));
    }

    private static List<String> idsOf(List<DecisionOption> options) {
        List<String> ids = new ArrayList<>();
        for (DecisionOption o : options) ids.add(o.id);
        return ids;
    }

    private static void probeCausalLine() {
        System.out.println("== 9. One-line causal decision dump ==");
        DecisionOption l2 = option(OptionGenerator.HOLD, "HOLD", 0f, 0f);
        l2.hypothesis = "Because no action is needed, the commander should hold.";
        DecisionOption l1 = option(Layer1Controller.HOLD, "HOLD", 0f, 0f);
        l1.hypothesis = "Because no action is needed, the commander should hold.";
        DecisionEngine engine = new DecisionEngine();
        DecisionEngine.Job job = engine.startLayered(snapshot(),
                Collections.singletonList(l1), Collections.singletonList(l2), false);
        String l2Line = job.outcome.causalLine == null ? "" : job.outcome.causalLine;
        String l1Line = job.layer1Outcome == null ? "" : job.layer1Outcome.causalLine;
        check("Layer 2 causal line names chosen option, authority, utility, feasibility and hypothesis",
                l2Line.startsWith("L2 chose " + OptionGenerator.HOLD)
                        && l2Line.contains("authority=")
                        && l2Line.contains("utility=")
                        && l2Line.contains("hardFeasible=true")
                        && l2Line.contains("hypothesis=Because no action is needed"));
        check("Layer 1 causal line is produced with the L1 prefix",
                l1Line.startsWith("L1 chose " + Layer1Controller.HOLD)
                        && l1Line.contains("utility=") && l1Line.contains("hypothesis="));
        check("causal lines are single-line", !l2Line.contains("\n") && !l1Line.contains("\n"));
    }
}
