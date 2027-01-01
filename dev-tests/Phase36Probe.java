package rwcommander;

import io.github.rwx.mod.api.UnitAvailableAction;
import io.github.rwx.mod.api.UnitRuntimeRef;
import io.github.rwx.mod.api.UnitRuntimeState;
import io.github.rwx.mod.api.WorldPosition;
import rwcommander.CommanderConfig;
import rwcommander.DecisionJournal;
import rwcommander.DecisionOption;
import rwcommander.MatchStats;
import rwcommander.ObservationSnapshot;
import rwcommander.OptionGenerator;
import rwcommander.PerformanceReport;
import rwcommander.ContactTracker;
import rwcommander.UnitStatTable;
import rwcommander.engine.EconomyQuality;
import rwcommander.engine.ScoringConfig;
import rwcommander.engine.TacticalFocus;
import rwcommander.engine.TeamDirective;
import rwcommander.engine.UtilityAI;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/**
 * Phase 3.6 regression probe:
 *  - Phase 3 default switch behavior (fixed 0.20 gap),
 *  - economy quality, reserve calculation and score scaling,
 *  - low-quality deferral of expansion/production with defense exception,
 *  - configuration thresholds loaded from a properties file,
 *  - journal and performance-report exposure of economy evidence.
 */
public final class Phase36Probe {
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

    private static UnitAvailableAction action(String typeId, String actionType, double cost) {
        Map<String, Object> props = new HashMap<>();
        props.put("cost.credits", cost);
        return new UnitAvailableAction("act-" + typeId, "Act", actionType, typeId,
                false, 0, true, false, false, null, 0, 0f, props);
    }

    private static UnitRuntimeState unit(long id, String type, boolean builder, boolean factory,
                                          List<UnitAvailableAction> actions) {
        UnitRuntimeRef ref = new UnitRuntimeRef(id, type, 1);
        WorldPosition pos = new WorldPosition(100f, 100f, 0f);
        return new UnitRuntimeState(ref, pos, 0f, type, 1000f, 1000f, 0f, 0f,
                0f, 0f, 0f, 1f, 12f,
                false, true, true, false, false, false,
                false, true, true, false, builder, factory, null,
                new HashSet<String>(), actions, new HashMap<String, Object>());
    }

    private static ObservationSnapshot snapshot(double credits, boolean underAttack) {
        ObservationSnapshot s = new ObservationSnapshot();
        s.tick = 1000;
        s.baseX = 100f;
        s.baseY = 100f;
        s.credits = credits;
        s.mapWidthTiles = 500;
        s.mapHeightTiles = 500;
        s.tileWidth = 20f;
        s.tileHeight = 20f;
        s.stats = UnitStatTable.empty();
        s.tracker = new ContactTracker();
        if (underAttack) {
            s.visibleEnemies.add(unit(99L, "p_raider", false, false,
                    new ArrayList<UnitAvailableAction>()));
        }
        return s;
    }

    private static ObservationSnapshot economySnapshot(double credits, boolean underAttack) {
        ObservationSnapshot s = snapshot(credits, underAttack);
        List<UnitAvailableAction> actions = new ArrayList<>();
        actions.add(action("p_farm", "placeBuilding", 500.0));
        s.own.add(unit(1L, "p_builder", true, false, actions));
        return s;
    }

    private static DecisionOption byId(List<DecisionOption> options, String id) {
        if (options == null) return null;
        for (DecisionOption o : options) {
            if (o != null && id.equals(o.id)) return o;
        }
        return null;
    }

    private static void probeDefaultPolicy() {
        System.out.println("== 1. Shipped default policy and regression guard ==");
        ScoringConfig defaults = new ScoringConfig();
        ScoringConfig.setForTests(defaults);
        check("library defaults keep Phase 3.5 adaptive behavior",
                defaults.replaceFixedSwitchGap && near(defaults.switchMargin, 0.0, 1e-12));
        try {
            File asset = new File("rw-commander-mod/assets/rwcommander-scoring.properties");
            System.setProperty(ScoringConfig.CONFIG_SYS_PROP, asset.getAbsolutePath());
            ScoringConfig shipped = ScoringConfig.reload();
            check("shipped scoring asset preserves Phase 3's fixed 0.20 switch gap",
                    !shipped.replaceFixedSwitchGap && near(shipped.switchMargin, 0.20, 1e-12));
            check("shipped economy thresholds come from the scoring asset",
                    near(shipped.economyBaseReserveFactor, 0.5, 1e-12)
                            && near(shipped.economyBuildReserveFactor, 1.0, 1e-12)
                            && near(shipped.economyDefendDrawFactor, 1.5, 1e-12)
                            && near(shipped.economyMinQuality, 0.20, 1e-12)
                            && near(shipped.economyReferenceCost, 500.0, 1e-12)
                            && near(shipped.economyMinScoringFactor, 0.35, 1e-12));
        } finally {
            System.clearProperty(ScoringConfig.CONFIG_SYS_PROP);
            ScoringConfig.setForTests(new ScoringConfig());
        }
    }

    private static void probeReserveAndQuality() {
        System.out.println("== 2. Reserve calculation and economy quality ===");
        ObservationSnapshot rich = economySnapshot(2000.0, false);
        EconomyQuality.Assessment healthy = EconomyQuality.assess(rich, false);
        check("reference cost = cheapest legal build cost (500)",
                near(healthy.referenceCost, 500.0, 1e-9));
        check("construction reserve = base + build factor x reference = 750",
                near(healthy.constructionReserve, 750.0, 1e-9)
                        && near(healthy.effectiveReserve, 750.0, 1e-9));
        check("healthy economy quality = 1 and spendable = balance - reserve",
                near(healthy.quality, 1.0, 1e-12)
                        && EconomyQuality.LEVEL_HEALTHY.equals(healthy.level)
                        && near(healthy.spendable, 1250.0, 1e-9));

        ObservationSnapshot mid = economySnapshot(1000.0, false);
        EconomyQuality.Assessment half = EconomyQuality.assess(mid, false);
        check("mid balance quality scales linearly with spendable / reference",
                near(half.quality, 0.5, 1e-12) && half.allowRequests());

        ObservationSnapshot low = economySnapshot(500.0, false);
        EconomyQuality.Assessment critical = EconomyQuality.assess(low, false);
        check("balance below reserve gives quality 0 and blocks requests",
                near(critical.quality, 0.0, 1e-12)
                        && !critical.allowRequests()
                        && EconomyQuality.LEVEL_CRITICAL.equals(critical.level));

        ObservationSnapshot belowThreshold = economySnapshot(800.0, false);
        EconomyQuality.Assessment lowLevel = EconomyQuality.assess(belowThreshold, false);
        check("quality below minQuality is classified low and blocks requests",
                near(lowLevel.quality, 0.1, 1e-12)
                        && EconomyQuality.LEVEL_LOW.equals(lowLevel.level)
                        && !lowLevel.allowRequests());

        EconomyQuality.Assessment defense = EconomyQuality.assess(low, true);
        check("base-under-attack defense exception draws reserve to 0 and restores quality",
                near(defense.defenseReserve, 0.0, 1e-9)
                        && near(defense.effectiveReserve, 0.0, 1e-9)
                        && near(defense.quality, 1.0, 1e-12)
                        && defense.allowRequests());

        Map<String, Double> cost = new HashMap<>();
        cost.put("credits", 500.0);
        check("canAfford rejects spending that would cut into reserve",
                !EconomyQuality.canAfford(mid, cost, half, EconomyQuality.CATEGORY_EXPANSION)
                        && EconomyQuality.canAfford(rich, Collections.singletonMap("credits", 1000.0),
                        healthy, EconomyQuality.CATEGORY_EXPANSION));
        check("defense exception allows production at 500 credits when under attack",
                EconomyQuality.canAfford(low, cost, defense, EconomyQuality.CATEGORY_DEFENSE)
                        && EconomyQuality.canAfford(low, cost, defense, EconomyQuality.CATEGORY_EXPANSION));

        ObservationSnapshot noActions = snapshot(900.0, false);
        EconomyQuality.Assessment fallbackRef = EconomyQuality.assess(noActions, false);
        check("no legal action falls back to configured default reference cost",
                near(fallbackRef.referenceCost, 500.0, 1e-9)
                        && near(fallbackRef.quality, 0.3, 1e-12));
    }

    private static void probeScoring() {
        System.out.println("== 3. Economy quality in utility scoring ===");
        ScoringConfig.setForTests(new ScoringConfig());
        ObservationSnapshot rich = economySnapshot(5000.0, false);
        ObservationSnapshot poor = economySnapshot(500.0, false);

        UtilityAI.ScoreSet high = UtilityAI.teamScoreSet(rich, null, null, null, null,
                false, 1.0, 1000, 0.0);
        UtilityAI.ScoreSet low = UtilityAI.teamScoreSet(poor, null, null, null, null,
                false, 1.0, 1000, 0.0);
        double highEcon = high.scores[TeamDirective.indexOf(TeamDirective.ECONOMIC_BOOM)];
        double lowEcon = low.scores[TeamDirective.indexOf(TeamDirective.ECONOMIC_BOOM)];
        check("Economic_Boom carries explicit economy.quality factor",
                high.breakdownFor(TeamDirective.ECONOMIC_BOOM).factor("economy.quality") != null
                        && low.breakdownFor(TeamDirective.ECONOMIC_BOOM).factor("economy.quality") != null);
        check("higher economy quality raises Economic_Boom score",
                highEcon > lowEcon);

        UtilityAI.ScoreSet highInd = UtilityAI.individualScoreSet(rich, null, null, null,
                false, 1.0, 1000, 0.0, 0.0);
        UtilityAI.ScoreSet lowInd = UtilityAI.individualScoreSet(poor, null, null, null,
                false, 1.0, 1000, 0.0, 0.0);
        double highExpand = highInd.scores[TacticalFocus.indexOf(TacticalFocus.EXPAND_ECONOMY)];
        double lowExpand = lowInd.scores[TacticalFocus.indexOf(TacticalFocus.EXPAND_ECONOMY)];
        check("Expand_Economy carries explicit expand.quality factor",
                highInd.breakdownFor(TacticalFocus.EXPAND_ECONOMY).factor("expand.quality") != null
                        && lowInd.breakdownFor(TacticalFocus.EXPAND_ECONOMY).factor("expand.quality") != null);
        check("higher economy quality raises Expand_Economy score", highExpand > lowExpand);
        check("scoring floor prevents a zero multiplier from erasing economic options",
                near(lowInd.breakdownFor(TacticalFocus.EXPAND_ECONOMY).factor("expand.quality").value, 0.35, 1e-12));
    }

    private static void probeGateAndConfig() {
        System.out.println("== 4. Low-quality deferral, defense exception, config overrides ==");
        ScoringConfig.setForTests(new ScoringConfig());
        CommanderConfig cfg = new CommanderConfig();
        OptionGenerator gen = new OptionGenerator(cfg);

        List<DecisionOption> lowOpts = gen.generate(economySnapshot(500.0, false), false);
        DecisionOption lowExpand = byId(lowOpts, OptionGenerator.EXPAND);
        check("low economy defers Expand with explicit reason",
                lowExpand != null && !lowExpand.feasible && lowExpand.economyDeferred
                        && lowExpand.economyDeferReason != null
                        && lowExpand.economyDeferReason.contains("deferred by economy quality")
                        && lowExpand.summary != null && lowExpand.summary.contains("deferred"));

        List<DecisionOption> highOpts = gen.generate(economySnapshot(2000.0, false), false);
        DecisionOption highExpand = byId(highOpts, OptionGenerator.EXPAND);
        check("healthy economy allows Expand and stamps the reserve on the option",
                highExpand != null && highExpand.feasible
                        && highExpand.reserveCost != null
                        && near(highExpand.reserveCost.get("credits"), 750.0, 1e-9));

        List<DecisionOption> defenseOpts = gen.generate(economySnapshot(500.0, true), true);
        DecisionOption defenseExpand = byId(defenseOpts, OptionGenerator.EXPAND);
        check("defense exception allows Expand while base is under attack",
                defenseExpand != null && defenseExpand.feasible);

        // Production gate with a factory action and no builder action.
        ObservationSnapshot prodLow = snapshot(500.0, false);
        List<UnitAvailableAction> prodActions = new ArrayList<>();
        prodActions.add(action("p_tank", "popupQueue", 500.0));
        prodLow.own.add(unit(2L, "p_factory", false, true, prodActions));
        OptionGenerator prodGen = new OptionGenerator(cfg);
        List<DecisionOption> prodLowOpts = prodGen.generate(prodLow, false);
        DecisionOption lowProduce = byId(prodLowOpts, OptionGenerator.PRODUCE);
        check("low economy defers Produce with explicit reason",
                lowProduce != null && !lowProduce.feasible && lowProduce.economyDeferred
                        && lowProduce.economyDeferReason != null
                        && lowProduce.economyDeferReason.contains("deferred by economy quality"));

        // Configurable thresholds from a properties file.
        try {
            File cfgFile = new File("rw-commander-mod/build/phase36-scoring.properties");
            cfgFile.getParentFile().mkdirs();
            String text = "economy.minQuality=0.05\n"
                    + "economy.baseReserveFactor=0.25\n"
                    + "economy.buildReserveFactor=0.25\n"
                    + "economy.defendDrawFactor=0.5\n"
                    + "economy.defaultReferenceCost=400\n"
                    + "economy.minScoringFactor=0.2\n";
            Files.write(cfgFile.toPath(), text.getBytes(StandardCharsets.UTF_8));
            System.setProperty(ScoringConfig.CONFIG_SYS_PROP, cfgFile.getAbsolutePath());
            ScoringConfig custom = ScoringConfig.reload();
            check("scoring properties file overrides economy thresholds",
                    near(custom.economyMinQuality, 0.05, 1e-12)
                            && near(custom.economyBaseReserveFactor, 0.25, 1e-12)
                            && near(custom.economyBuildReserveFactor, 0.25, 1e-12)
                            && near(custom.economyDefendDrawFactor, 0.5, 1e-12)
                            && near(custom.economyReferenceCost, 400.0, 1e-12)
                            && near(custom.economyMinScoringFactor, 0.2, 1e-12));
            EconomyQuality.Assessment customLow = EconomyQuality.assess(economySnapshot(300.0, false), false);
            check("overridden threshold changes reserve and deferral decision",
                    near(customLow.referenceCost, 500.0, 1e-9)
                            && near(customLow.constructionReserve, 250.0, 1e-9)
                            && near(customLow.quality, 0.1, 1e-12)
                            && customLow.allowRequests());
            check("overridden default reference cost is used when no legal action exists",
                    near(EconomyQuality.assess(snapshot(900.0, false), false).referenceCost, 400.0, 1e-9));
        } catch (Exception e) {
            check("scoring properties override test ran: " + e, false);
        } finally {
            System.clearProperty(ScoringConfig.CONFIG_SYS_PROP);
            ScoringConfig.setForTests(new ScoringConfig());
        }
    }

    private static void probeJournalAndReport() throws Exception {
        System.out.println("== 5. Journal and performance report exposure ==");
        ScoringConfig.setForTests(new ScoringConfig());
        CommanderConfig cfg = new CommanderConfig();
        ObservationSnapshot rich = economySnapshot(2000.0, false);
        OptionGenerator gen = new OptionGenerator(cfg);
        List<DecisionOption> options = gen.generate(rich, false);
        EconomyQuality.Assessment healthy = gen.lastEconomyAssessment();

        File logDir = new File("rw-commander-mod/build/phase36-probe-logs");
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
        out.economyJson = healthy.toJson();
        try {
            journal.append(rich, options, out, Collections.<DecisionOption>emptyList(), null, cfg);
            String json = new String(Files.readAllBytes(journal.file().toPath()), StandardCharsets.UTF_8);
            check("journal carries economy assessment evidence",
                    json.contains("\"economy\":{")
                            && json.contains("\"quality\":1.0000")
                            && json.contains("\"referenceCost\":500.0000")
                            && json.contains("\"constructionReserve\":750.0000")
                            && json.contains("\"effectiveReserve\":750.0000")
                            && json.contains("\"balance\":2000.0000"));
        } finally {
            journal.close();
        }

        List<DecisionOption> lowOpts = gen.generate(economySnapshot(500.0, false), false);
        EconomyQuality.Assessment low = gen.lastEconomyAssessment();
        MatchStats stats = new MatchStats("probe");
        stats.recordEconomy(healthy, options);
        stats.recordEconomy(low, lowOpts);
        File report = PerformanceReport.write(logDir.getPath(), "probe", stats, rich, cfg,
                null, null, false);
        String text = new String(Files.readAllBytes(report.toPath()), StandardCharsets.UTF_8);
        check("performance report exposes economy mean/min/max and deferral counts",
                text.contains("== Economy quality and reserve policy ==")
                        && text.contains("assessments: 2")
                        && text.contains("quality mean: 0.5000 min: 0.0000 max: 1.0000")
                        && text.contains("deferred expansions: 1")
                        && text.contains("last quality: 0.0000")
                        && text.contains("last defer reason: deferred by economy quality")
                        && text.contains("policy: version=phase3.6-economy"));
    }

    public static void main(String[] args) throws Exception {
        try {
            probeDefaultPolicy();
            probeReserveAndQuality();
            probeScoring();
            probeGateAndConfig();
            probeJournalAndReport();
        } finally {
            System.clearProperty(ScoringConfig.CONFIG_SYS_PROP);
            ScoringConfig.setForTests(new ScoringConfig());
        }
        System.out.println("RESULT: passed=" + passed + " failed=" + failed);
        if (failed > 0) System.exit(1);
    }
}
