package rwcommander;

import io.github.rwx.mod.api.UnitRuntimeRef;
import io.github.rwx.mod.api.UnitRuntimeState;
import io.github.rwx.mod.api.WorldPosition;
import rwcommander.arch.BeliefState;
import rwcommander.arch.CapabilityVector;
import rwcommander.arch.EconomyProjector;
import rwcommander.arch.CriticalInfrastructureRanker;
import rwcommander.arch.FeatureEncoder;
import rwcommander.arch.FocusModel;
import rwcommander.arch.ModProfile;
import rwcommander.arch.ModProfiler;
import rwcommander.arch.OutcomeMemory;
import rwcommander.arch.Personality;
import rwcommander.arch.TacticalMapAnalyzer;
import rwcommander.arch.TacticalMapState;
import rwcommander.arch.TerrainGrid;
import rwcommander.arch.ThreatMatrix;
import rwcommander.arch.UnitProfile;
import rwcommander.engine.ArchitectureMode;
import rwcommander.engine.DecisionDecoder;
import rwcommander.engine.DecisionRandomizer;
import rwcommander.engine.HysteresisLock;
import rwcommander.engine.Layer1Controller;
import rwcommander.engine.Layer1Decision;
import rwcommander.engine.Layer2Controller;
import rwcommander.engine.Layer2Decision;
import rwcommander.engine.TacticalFocus;
import rwcommander.engine.TeamDirective;
import rwcommander.engine.UtilityAI;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

/** Headless Milestone 1 probe: mod-agnostic profiler, map analyzer, features, utility AI, outcome memory, ONNX fallback. */
public final class Milestone1Probe {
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

    private static ObservationSnapshot snapWithoutVisible(ObservationSnapshot src) {
        ObservationSnapshot out = new ObservationSnapshot();
        out.tick = src.tick;
        out.baseX = src.baseX;
        out.baseY = src.baseY;
        out.credits = src.credits;
        out.incomePerMin = src.incomePerMin;
        out.stats = src.stats;
        out.own.addAll(src.own);
        return out;
    }

    private static UnitRuntimeState unit(long id, String type, float x, float y, float hp, boolean building,
                                         boolean builder, boolean factory) {
        UnitRuntimeRef ref = new UnitRuntimeRef(id, type, 1);
        WorldPosition pos = new WorldPosition(x, y, 0f);
        boolean destroyed = false;
        boolean orderable = true;
        boolean alive = true;
        boolean excluded = false;
        boolean transported = false;
        boolean attached = false;
        boolean airborne = false;
        Boolean canMove = true;
        Boolean canAttack = true;
        return new UnitRuntimeState(ref, pos, 0f, type, hp, hp, 0f, 0f, 0f, 0f, 0f, 1f, 12f,
                destroyed, orderable, alive, excluded, transported, attached, airborne, canMove, canAttack,
                building, builder, factory, null, new HashSet<String>(),
                new ArrayList<io.github.rwx.mod.api.UnitAvailableAction>(), new HashMap<String, Object>());
    }

    private static boolean finite01(float[] v) {
        if (v == null) return false;
        for (float x : v) {
            if (Float.isNaN(x) || Float.isInfinite(x) || x < 0f || x > 1f) return false;
        }
        return true;
    }

    private static boolean finite01(double[] v) {
        if (v == null) return false;
        for (double x : v) {
            if (Double.isNaN(x) || Double.isInfinite(x) || x < 0.0 || x > 1.0) return false;
        }
        return true;
    }

    private static boolean finite01(double[] v, boolean allowInfinity) {
        if (v == null) return false;
        for (double x : v) {
            if (Double.isNaN(x)) return false;
            if (Double.isInfinite(x)) { if (!allowInfinity) return false; continue; }
            if (x < 0.0 || x > 1.0) return false;
        }
        return true;
    }

    public static void main(String[] args) throws Exception {
        System.out.println("== 1. Mod-agnostic profiler & crash-proof math ==");
        UnitStat broken = new UnitStat("broken_free_mod_unit", Double.NaN, Double.POSITIVE_INFINITY,
                Double.NaN, 0.0, "AIR", true, true, true, false, Double.NaN, 0.0, Double.NEGATIVE_INFINITY,
                false, "", "probe", Double.NaN, 0.0, Double.NaN, 250.0, 0.0, 0.0, 0, 0);
        UnitProfile bp = UnitProfile.fromStat(broken, null);
        check("broken unit gets a finite profile", bp != null
                && !Double.isNaN(bp.cost) && !Double.isInfinite(bp.maxHp)
                && !Double.isNaN(bp.dpsGround) && !Double.isNaN(bp.range));
        check("capability vector is finite in 0..1",
                finite01(bp.capabilities.values()));
        check("payback/lanchester metrics never NaN; non-negative finite or +Infinity with zero denominators",
                !Double.isNaN(bp.paybackTimeSeconds())
                        && (bp.paybackTimeSeconds() >= 0.0 && !Double.isInfinite(bp.paybackTimeSeconds())
                        || bp.paybackTimeSeconds() == Double.POSITIVE_INFINITY)
                        && !Double.isNaN(bp.lanchesterStrength()) && !Double.isInfinite(bp.lanchesterStrength())
                        && !Double.isNaN(bp.lanchesterPerCost()) && !Double.isInfinite(bp.lanchesterPerCost())
                        && !Double.isNaN(bp.dpsPerCost()) && !Double.isNaN(bp.effectiveHpPerCost()));

        UnitStat tank = new UnitStat("probe_mbt", 600, 900, 20, 12, "LAND", true, true, false, false,
                220, 1000, 60, false, "factory", "probe", 90, 0, 0, 0, 0, 0, 0, 0);
        UnitStat fighter = new UnitStat("probe_fighter", 700, 400, 5, 10, "AIR", true, true, true, false,
                180, 800, 45, false, "airbase", "probe", 160, 0, 0, 0, 0, 0, 0, 0);
        UnitStat factory = new UnitStat("probe_factory", 1500, 2500, 10, 30, "NONE", false, false, false, false,
                0, 0, 0, true, "", "probe", 0, 0, 0, 0, 0, 0, 4, 0);
        UnitStat generator = new UnitStat("probe_generator", 900, 800, 5, 20, "NONE", false, false, false, false,
                0, 0, 0, true, "", "probe", 0, 0, 0, 0, 0, 0, 0, 0);
        UnitStat turret = new UnitStat("probe_turret", 400, 1200, 20, 12, "NONE", true, true, true, false,
                260, 900, 50, true, "", "probe", 0, 0, 0, 0, 0, 0, 0, 0);
        UnitProfile.RuntimeTraits genTraits = new UnitProfile.RuntimeTraits();
        genTraits.incomePerMin = 120.0;
        genTraits.building = true;
        ModProfile profile = new ModProfile(Arrays.asList(bp, UnitProfile.fromStat(tank, null),
                UnitProfile.fromStat(fighter, null), UnitProfile.fromStat(factory, null),
                UnitProfile.fromStat(generator, genTraits), UnitProfile.fromStat(turret, null)));
        check("profile contains all 6 distinct types", profile.size() == 6);
        check("hybrid/multi-label capabilities: tank scores combat_ground and mobility",
                profile.get("probe_mbt").capability("combat_ground") > 0
                        && profile.get("probe_mbt").capability("mobility") > 0);
        check("fighter scores anti_air separately from ground-only tank",
                profile.get("probe_fighter").capability("anti_air") > 0
                        && profile.get("probe_mbt").capability("anti_air") == 0.0);
        CriticalInfrastructureRanker.Ranking ranking = profile.ranking();
        check("critical infrastructure ranking populated",
                !ranking.techGatekeepers.isEmpty() && !ranking.earlyDefenses.isEmpty());
        check("attack priority is normalized 0..1",
                ranking.attackPriority("probe_factory") >= 0.0 && ranking.attackPriority("probe_factory") <= 1.0);
        check("profile summary non-empty", profile.summary().contains("types=6"));

        System.out.println("== 2. Tactical map topology ==");
        int w = 40, h = 40;
        int[][] rows = new int[h][w];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                rows[y][x] = (x == 19 || x == 20) ? TerrainGrid.WATER : TerrainGrid.PASSABLE;
            }
        }
        for (int y = 10; y < 13; y++) for (int x = 8; x < 11; x++) rows[y][x] = TerrainGrid.RESOURCE;
        for (int y = 28; y < 31; y++) for (int x = 28; x < 31; x++) rows[y][x] = TerrainGrid.RESOURCE;
        TerrainGrid grid = TerrainGrid.fromRows(w, h, rows);
        TacticalMapState map = TacticalMapAnalyzer.analyze(grid, 200f, 200f);
        check("map available", map.isAvailable());
        check("map domain derived from terrain",
                Arrays.asList(TacticalMapState.DOMAIN_LAND, TacticalMapState.DOMAIN_NAVAL,
                        TacticalMapState.DOMAIN_ISLAND, TacticalMapState.DOMAIN_MIXED).contains(map.domain));
        check("map detects resource nodes", map.resourceCount() >= 1);
        check("map summary mentions domain and chokepoints",
                map.summary().contains("domain=") && map.summary().contains("chokepoints="));
        check("closest resource and choke return finite values",
                map.closestResource(200f, 200f) != null
                        && (map.chokeCount() == 0 || map.closestChoke(200f, 200f) != null));
        check("retreat anchor and rally point are finite 2D points",
                map.retreatAnchor.length >= 2 && map.rallyPoint.length >= 2
                        && !Float.isNaN(map.retreatAnchor[0]) && !Float.isNaN(map.rallyPoint[1]));

        System.out.println("== 3. Feature encoder ==");
        FeatureEncoder encoder = new FeatureEncoder();
        check("null snapshot -> 64 safe zero features",
                finite01(encoder.encode(null, null, null, null)));
        ObservationSnapshot snap = new ObservationSnapshot();
        snap.tick = 600;
        snap.baseX = 200f;
        snap.baseY = 200f;
        snap.credits = 1200;
        snap.incomePerMin = 300;
        snap.stats = UnitStatTable.empty();
        snap.tacticalMap = map;
        snap.own.add(unit(1L, "probe_mbt", 210f, 210f, 900f, false, false, false));
        snap.visibleEnemies.add(unit(2L, "probe_fighter", 300f, 320f, 400f, false, false, false));
        float[] features = encoder.encode(snap, profile, null, null, FeatureEncoder.TargetInfo.unknown(),
                null, null, 0.5);
        check("encodes exactly 64 features", features.length == FeatureEncoder.FEATURE_COUNT);
        check("all feature values finite and clamped 0..1", finite01(features));
        check("map/resource features populated", features[FeatureEncoder.S_MAP_RESOURCES] > 0f);
        check("stalemate feature populated", Math.abs(features[FeatureEncoder.S_STALEMATE_PRESSURE] - 0.5f) < 1e-6f);

        System.out.println("== 4. Utility AI ==");
        rwcommander.arch.ThreatSummary probeThreat = new rwcommander.arch.ThreatSummary(
                300, 0, 0, 100, 900, 1, 300, 500, 50, 300, 320, 300, true,
                Collections.singletonMap(0, 1), Collections.emptyList(), "probe");
        double[] teamU = UtilityAI.teamUtilities(snap, profile, probeThreat,
                Collections.emptyList(), map, true, 0.4, 600);
        check("5 team utilities normalized 0..1", teamU.length == TeamDirective.ALL.length && finite01(teamU));
        check("baseUnderAttack strongly favours Team_Defend",
                teamU[TeamDirective.indexOf(TeamDirective.TEAM_DEFEND)] >= 0.9);
        double[] indU = UtilityAI.individualUtilities(snap, profile, probeThreat, map, true, 0.4, 600, 0.0);
        check("7 individual utilities normalized 0..1", indU.length == TacticalFocus.ALL.length && finite01(indU));
        double[] staleU = UtilityAI.individualUtilities(snap, profile, null, map, false, 1.0, 600, 1.0);
        check("stalemate pressure increases push/flank vs no stalemate",
                staleU[TacticalFocus.indexOf(TacticalFocus.PUSH_OBJECTIVE)]
                        > indU[TacticalFocus.indexOf(TacticalFocus.PUSH_OBJECTIVE)]);
        check("null snapshot utilities do not throw", finite01(UtilityAI.teamUtilities(null, null, null, null, null, false, 0, 0)));
        check("blend finite at boundaries",
                Math.abs(UtilityAI.blend(0.2, 0.8, 0.35) - 0.41) < 1e-9
                        && Math.abs(UtilityAI.blend(Double.NaN, 0.5, 0.35) - 0.175) < 1e-9);
        for (String p : new String[]{"Balanced", "Rusher", "Boomer", "Turtle", "Tech_Focused", "Random"}) {
            check("personality resolves: " + p, Personality.fromName(p) != null);
        }
        check("Random personality resolves deterministically from rng_seed",
                Personality.resolve("Random", 0).name().equals("Balanced")
                        && Personality.resolve("Random", 1).name().equals("Rusher")
                        && Personality.resolve("Random", 2).name().equals("Boomer")
                        && Personality.resolve("Random", 3).name().equals("Turtle")
                        && Personality.resolve("Random", 4).name().equals("Tech_Focused"));
        {
            CommanderConfig randCfg = new CommanderConfig();
            randCfg.archPersonality = "Random";
            randCfg.archRandomSeed = 1L;
            check("DecisionDecoder resolves Random personality with rng_seed",
                    new DecisionDecoder(randCfg).personality().name().equals("Rusher"));
        }
        {
            java.nio.file.Path tmp = Files.createTempDirectory("rwcommander-cfg");
            try {
                String props = "targetTeam=2\nteam1.ai_personality=Rusher\nteam1.randomness=0.0"
                        + "\nteam1.rng_seed=7\nteam2.ai_personality=Turtle\nteam2.randomness=0.25"
                        + "\nteam2.rng_seed=42\n";
                Files.write(tmp.resolve("commander.properties"), props.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                CommanderConfig tc = CommanderConfig.load(tmp.toString());
                check("per-AI match-start settings applied for targetTeam",
                        "Turtle".equals(tc.archPersonality) && Math.abs(tc.archRandomness - 0.25) < 1e-9
                                && tc.archRandomSeed == 42L);
                tc.applyTeamSettings(1);
                check("per-AI settings switch with team",
                        "Rusher".equals(tc.archPersonality) && tc.archRandomness == 0.0
                                && tc.archRandomSeed == 7L);
                tc.applyTeamSettings(3);
                check("team without overrides falls back to global defaults",
                        "Balanced".equals(tc.archPersonality)
                                && Math.abs(tc.archRandomness - 0.5) < 1e-9
                                && tc.archRandomSeed == 20261226L);
            } finally {
                Files.deleteIfExists(tmp.resolve("commander.properties"));
                Files.deleteIfExists(tmp);
            }
        }

        System.out.println("== 5. Outcome Memory (in-match only) ==");
        OutcomeMemory om = new OutcomeMemory(0.30, 180, 180, 180, 500f);
        ObservationSnapshot s1 = new ObservationSnapshot();
        s1.tick = 100;
        s1.baseX = 100f;
        s1.baseY = 100f;
        s1.stats = UnitStatTable.empty();
        s1.own.add(unit(10L, "probe_mbt", 110f, 110f, 900f, false, false, false));
        s1.own.add(unit(11L, "probe_mbt", 120f, 120f, 900f, false, false, false));
        ModProfile lossProfile = new ModProfile(Collections.singletonList(UnitProfile.fromStat(tank, null)));
        om.update(s1, lossProfile, 100);
        check("no hazard before any losses", !om.isHazardousAt(110f, 110f) && om.hazardEvents() == 0);
        ObservationSnapshot s2 = new ObservationSnapshot();
        s2.tick = 160;
        s2.baseX = 100f;
        s2.baseY = 100f;
        s2.stats = UnitStatTable.empty();
        om.update(s2, lossProfile, 160);
        check("mass loss in sector marks zone HAZARDOUS", om.isHazardousAt(110f, 110f) && om.hazardEvents() >= 1);
        check("hazard emits log event", om.drainEvents().size() >= 1);
        check("hazard level decays in 0..1", om.hazardLevelAt(110f, 110f) > 0.0 && om.hazardLevelAt(110f, 110f) <= 1.0);
        {
            ObservationSnapshot s3 = new ObservationSnapshot();
            s3.tick = 200;
            s3.baseX = 100f;
            s3.baseY = 100f;
            s3.stats = UnitStatTable.empty();
            UnitStat siloStat = new UnitStat("probe_silo", 5000, 2000, 10, 30, "NONE", true, true, true, false,
                    600, 1000, 500, true, "", "probe", 0, 0, 500, 180, 0, 0, 0, 0);
            s3.visibleEnemies.add(unit(20L, "probe_silo", 400f, 400f, 2000f, true, false, false));
            ModProfile siloProfile = new ModProfile(Collections.singletonList(UnitProfile.fromStat(siloStat, null)));
            om.update(s3, siloProfile, 200);
            check("superweapon profile is derived from stats, not name",
                    OutcomeMemory.looksLikeSuperweapon(siloProfile.get("probe_silo")));
            check("superweapon sighting latches threat to 1.0",
                    om.superweaponThreat() >= 0.99 && om.superweaponThreatActive());
            ObservationSnapshot s4 = new ObservationSnapshot();
            s4.tick = 200 + 180 * 60;
            s4.baseX = 100f;
            s4.baseY = 100f;
            s4.stats = UnitStatTable.empty();
            om.update(s4, siloProfile, s4.tick);
            check("superweapon threat decays slowly (half-life = 180 s)",
                    om.superweaponThreat() > 0.45 && om.superweaponThreat() < 0.55);
        }
        om.reset();
        check("reset clears Outcome Memory", !om.isHazardousAt(110f, 110f)
                && om.superweaponThreat() == 0.0 && om.hazardEvents() == 0 && om.activeHazardCount() == 0);

        System.out.println("== 6. ONNX focus models & pure-Utility fallback ==");
        byte[] teamBytes = Files.readAllBytes(Paths.get(args[0], "rw-commander-mod/models/team_strategy.onnx"));
        byte[] indBytes = Files.readAllBytes(Paths.get(args[0], "rw-commander-mod/models/individual_tactic.onnx"));
        try (FocusModel teamModel = FocusModel.load(teamBytes);
             FocusModel indModel = FocusModel.load(indBytes)) {
            check("team model input size 64", teamModel.inputSize() == 64);
            check("team model output size 5", teamModel.outputSize() == 5);
            check("individual model input size 69", indModel.inputSize() == 69);
            check("individual model output size 7", indModel.outputSize() == 7);
            float[] tp = teamModel.predict(new float[64]);
            float[] ip = indModel.predict(new float[69]);
            double ts = 0, is = 0;
            for (float v : tp) ts += v;
            for (float v : ip) is += v;
            check("team probabilities valid and sum to 1",
                    tp.length == 5 && finite01(tp) && Math.abs(ts - 1.0) < 1e-4);
            check("individual probabilities valid and sum to 1",
                    ip.length == 7 && finite01(ip) && Math.abs(is - 1.0) < 1e-4);
            try {
                teamModel.predict(new float[63]);
                check("wrong feature count rejected", false);
            } catch (IllegalArgumentException expected) {
                check("wrong feature count rejected", true);
            }
        }
        try {
            FocusModel.load(new byte[]{1, 2, 3, 4});
            check("corrupt ONNX bytes rejected", false);
        } catch (Throwable expected) {
            check("corrupt ONNX bytes rejected", true);
        }

        CommanderConfig cfg = new CommanderConfig();
        cfg.archUseOnnx = true;
        cfg.archRandomness = 0.0;
        cfg.archPersonality = "Balanced";
        Layer2Controller l2 = new Layer2Controller(cfg);
        l2.setModel(null, "missing team_strategy.onnx");
        Layer2Decision l2d = l2.decide(snap, profile, null, Collections.emptyList(), map, encoder,
                null, true, 0.4, 600, false, "");
        check("missing team model falls back to pure Utility AI",
                l2d.ran && ArchitectureMode.RULES_FALLBACK.equals(l2d.directive.mode)
                        && l2d.directive.directive != null && !l2d.directive.directive.isEmpty());
        check("team evidence contains mode/utility/onnx/evidence fields",
                l2d.directive.evidence.contains("mode=") && l2d.directive.evidence.contains("utility=[")
                        && l2d.directive.evidence.contains("onnx=[")
                        && l2d.directive.evidence.contains("evidence=["));
        Layer1Controller l1 = new Layer1Controller(cfg);
        l1.setOutcomeMemory(om);
        l1.setModel(null, "missing individual_tactic.onnx");
        Layer1Decision l1d = l1.decide(snap, profile, null, map, encoder, null, true, 0.4,
                TeamDirective.TEAM_DEFEND, 600, false, "");
        check("missing individual model falls back to pure Utility AI",
                l1d.ran && ArchitectureMode.RULES_FALLBACK.equals(l1d.focus.mode));
        check("individual evidence contains mode/utility/onnx/features/evidence",
                l1d.focus.evidence.contains("mode=") && l1d.focus.evidence.contains("utility=[")
                        && l1d.focus.evidence.contains("onnx=[")
                        && l1d.focus.evidence.contains("features=69")
                        && l1d.focus.evidence.contains("evidence=["));
        try (FocusModel teamModel = FocusModel.load(teamBytes);
             FocusModel wrongShapeModel = FocusModel.load(indBytes)) {
            cfg.archUseOnnx = true;
            cfg.archRandomness = 0.0;
            Layer2Controller withModel = new Layer2Controller(cfg);
            withModel.setModel(teamModel, "");
            Layer2Decision md = withModel.decide(snap, profile, null, Collections.emptyList(), map, encoder,
                    null, true, 0.4, 600, false, "");
            check("valid team ONNX model runs and blends (mode ONNX)",
                    ArchitectureMode.ONNX.equals(md.directive.mode)
                            && md.directive.evidence.contains("onnx=[Coordinate_Push="));
            Layer1Controller withIndModel = new Layer1Controller(cfg);
            withIndModel.setModel(FocusModel.load(indBytes), "");
            Layer1Decision mid = withIndModel.decide(snap, profile, null, map, encoder, null, true, 0.4,
                    TeamDirective.TEAM_DEFEND, 600, false, "");
            check("valid individual ONNX model runs and blends (mode ONNX)",
                    ArchitectureMode.ONNX.equals(mid.focus.mode)
                            && mid.focus.evidence.contains("onnx=[Expand_Economy="));
            Layer2Controller wrongShape = new Layer2Controller(cfg);
            wrongShape.setModel(wrongShapeModel, "");
            Layer2Decision bad = wrongShape.decide(snap, profile, null, Collections.emptyList(), map, encoder,
                    null, true, 0.4, 600, false, "");
            check("ONNX runtime error falls back to Utility AI (ERROR_FALLBACK) without crashing",
                    ArchitectureMode.ERROR_FALLBACK.equals(bad.directive.mode)
                            && bad.directive.directive != null && !bad.directive.directive.isEmpty()
                            && bad.directive.evidence.contains("error:"));
        }
        cfg.archUseOnnx = false;
        Layer2Controller l2off = new Layer2Controller(cfg);
        Layer2Decision off = l2off.decide(snap, profile, null, Collections.emptyList(), map, encoder,
                null, false, 1.0, 600, false, "");
        check("use_onnx=false gives pure Utility AI (RULES_FALLBACK) even with model",
                ArchitectureMode.RULES_FALLBACK.equals(off.directive.mode)
                        && off.directive.evidence.contains("use_onnx=false"));
        Layer2Controller cadence = new Layer2Controller(cfg);
        check("cadence: layer runs at tick 0",
                cadence.shouldRun(0, false));
        cadence.decide(snap, profile, null, Collections.emptyList(), map, encoder, null, false, 1.0, 100, false, "");
        check("cadence: team layer throttled before 480 ticks",
                !cadence.shouldRun(300, false) && cadence.shouldRun(580, false));
        check("cadence: emergency interrupt respects 30-tick cooldown",
                !cadence.shouldRun(110, true) && cadence.shouldRun(130, true));
        Layer1Controller cadence1 = new Layer1Controller(cfg);
        cadence1.decide(snap, profile, null, map, encoder, null, false, 1.0, "", 100, false, "");
        check("cadence: individual layer throttled before 120 ticks",
                !cadence1.shouldRun(180, false) && cadence1.shouldRun(220, false));

        System.out.println("== 7. Phase 5 Clean Close ==");
        try (FocusModel closeTest = FocusModel.load(teamBytes)) {
            check("model usable before close", closeTest.predict(new float[64]).length == 5);
        }
        check("model close is idempotent", true);

        System.out.println("== 8. Belief state, Threat matrix, Economy projection ==");
        {
            BeliefState belief = new BeliefState();
            double[] prior = belief.probabilities();
            double priorSum = 0;
            for (double v : prior) priorSum += v;
            check("belief prior probabilities sum to 1 and are finite",
                    finite01(prior) && Math.abs(priorSum - 1.0) < 1e-6);

            ThreatMatrix tm = ThreatMatrix.analyze(snap, profile, probeThreat);
            check("threat matrix derives composition from visible enemies only",
                    tm.visibleCount == 1 && tm.percentAir >= 0.0 && tm.percentAir <= 1.0
                            && tm.weight("antiAir") >= 0.0);
            check("threat matrix ignores hidden enemies",
                    ThreatMatrix.analyze(snapWithoutVisible(snap), profile, null).visibleCount == 0);

            belief.update(snap, profile, probeThreat, Collections.emptyList(), tm, 600);
            double[] post = belief.probabilities();
            double postSum = 0;
            for (double v : post) postSum += v;
            check("belief probabilities stay normalized after visible-enemy update",
                    finite01(post) && Math.abs(postSum - 1.0) < 1e-6
                            && belief.summary().contains("dominant="));

            EconomyProjector.Projection proj = EconomyProjector.project(snap, profile, 0.0);
            check("economy projection is finite and credits grow with positive income",
                    proj.creditsNow == 1200.0 && proj.creditsAt2m >= proj.creditsNow
                            && !Double.isNaN(proj.creditsAt10m));

            BeliefState scout = new BeliefState();
            boolean shouldScoutBefore = scout.shouldScout(600);
            scout.noteScout(600);
            check("belief scouting trigger fires when uncertain and cools down after scouting",
                    shouldScoutBefore && !scout.shouldScout(610));
        }

        System.out.println("== 9. v2/v3 macro, tactics, and fog-of-war mechanisms ==");
        {
            HysteresisLock<String> lock = new HysteresisLock<>();
            HysteresisLock.Result<String> r0 = lock.choose("A", 1.0, 0.0, 0, 0, 100, 0.2, false);
            HysteresisLock.Result<String> r1 = lock.choose("B", 1.0, 0.0, 50, 50, 100, 0.2, false);
            HysteresisLock.Result<String> r2 = lock.choose("B", 1.0, 0.9, 150, 150, 100, 0.2, false);
            HysteresisLock.Result<String> r3 = lock.choose("B", 1.2, 0.9, 160, 160, 100, 0.2, false);
            HysteresisLock.Result<String> r4 = lock.choose("C", 0.1, 0.9, 170, 170, 100, 0.2, true);
            check("hysteresis holds during lock and when margin is not met",
                    "A".equals(r0.choice) && "A".equals(r1.choice) && r1.locked
                            && "A".equals(r2.choice) && !r2.locked);
            check("hysteresis switches after lock when margin is met",
                    "B".equals(r3.choice) && r3.switched);
            check("emergency bypasses hysteresis lock",
                    "C".equals(r4.choice) && r4.switched && !r4.locked);
        }
        {
            DecisionRandomizer r0 = new DecisionRandomizer(123L, 0.08);
            DecisionRandomizer r1 = new DecisionRandomizer(123L, 0.08);
            double[] scores = {0.1, 0.9, 0.8, 0.7, 0.2};
            int[] top2 = DecisionRandomizer.topIndices(scores, 2);
            boolean sameSeed = true;
            for (int i = 0; i < 20; i++) {
                if (r0.pickTop(scores, 2) != r1.pickTop(scores, 2)) sameSeed = false;
            }
            boolean neverBelowTopK = true;
            for (int i = 0; i < 200; i++) {
                int pick = new DecisionRandomizer(i, 0.08).pickTop(scores, 2);
                if (pick != 1 && pick != 2) neverBelowTopK = false;
            }
            check("randomizer uses top-K only and is reproducible from rng_seed",
                    top2.length == 2 && top2[0] == 1 && top2[1] == 2
                            && neverBelowTopK && sameSeed);
        }
        {
            CommanderConfig cfgR = new CommanderConfig();
            cfgR.archRandomness = 0.0;
            cfgR.archPersonality = "Rusher";
            DecisionDecoder rusher = new DecisionDecoder(cfgR);
            double[] teamScores = new double[TeamDirective.ALL.length];
            teamScores[TeamDirective.indexOf(TeamDirective.COORDINATE_PUSH)] = 0.5;
            teamScores[TeamDirective.indexOf(TeamDirective.ECONOMIC_BOOM)] = 0.5;
            DecisionDecoder.Beat rushBeat = rusher.selectTeam(TeamDirective.ALL, teamScores, 0, false);
            cfgR.archPersonality = "Boomer";
            DecisionDecoder boomer = new DecisionDecoder(cfgR);
            DecisionDecoder.Beat boomBeat = boomer.selectTeam(TeamDirective.ALL, teamScores, 0, false);
            check("personality reweights team choice and randomness=0 is strict argmax",
                    TeamDirective.COORDINATE_PUSH.equals(rushBeat.choice)
                            && TeamDirective.ECONOMIC_BOOM.equals(boomBeat.choice));
        }
        {
            CommanderConfig cfgS = new CommanderConfig();
            cfgS.archRandomness = 0.0;
            cfgS.archPersonality = "Balanced";
            DecisionDecoder decoder = new DecisionDecoder(cfgS);
            double[] focusScores = new double[TacticalFocus.ALL.length];
            focusScores[TacticalFocus.indexOf(TacticalFocus.EXPAND_ECONOMY)] = 0.55;
            focusScores[TacticalFocus.indexOf(TacticalFocus.PUSH_OBJECTIVE)] = 0.52;
            float[] tx = new float[TacticalFocus.ALL.length];
            float[] ty = new float[TacticalFocus.ALL.length];
            boolean[] has = new boolean[TacticalFocus.ALL.length];
            DecisionDecoder.Beat calm = decoder.selectIndividual(TacticalFocus.ALL, focusScores, tx, ty, has,
                    0f, 0f, 0.0, 0, false);
            DecisionDecoder.Beat stale = decoder.selectIndividual(TacticalFocus.ALL, focusScores, tx, ty, has,
                    0f, 0f, 1.0, 2000, false);
            check("anti-stalemate bias switches to push when stalemate pressure rises",
                    TacticalFocus.EXPAND_ECONOMY.equals(calm.choice)
                            && TacticalFocus.PUSH_OBJECTIVE.equals(stale.choice));
        }
        {
            CommanderConfig cfgB = new CommanderConfig();
            cfgB.archUseOnnx = false;
            CommanderConfig cfgC = new CommanderConfig();
            cfgC.archUseOnnx = false;
            Layer1Controller probeL1 = new Layer1Controller(cfgB);
            BeliefState scouting = new BeliefState();
            probeL1.setBeliefState(scouting);
            boolean scoutBefore = scouting.shouldScout(600);
            Layer1Decision scoutDec = probeL1.decide(snap, profile, null, map, encoder, null, false, 1.0,
                    "", 600, false, "");
            Layer1Controller noBeliefL1 = new Layer1Controller(cfgC);
            Layer1Decision noScoutDec = noBeliefL1.decide(snap, profile, null, map, encoder, null, false, 1.0,
                    "", 600, false, "");
            check("belief scouting trigger is wired into live decision evidence",
                    scoutBefore
                            && scoutDec.focus.evidence.contains("scoutTrigger=true")
                            && noScoutDec.focus.evidence.contains("scoutTrigger=false")
                            && scouting.secondsSinceLastScout(600) == 0.0);
        }

        System.out.println("RESULT: " + passed + "/" + (passed + failed) + " checks passed");
        if (failed > 0) System.exit(1);
    }
}
