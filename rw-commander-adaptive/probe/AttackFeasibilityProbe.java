package rwcommander;

import io.github.rwx.mod.api.UnitRuntimeRef;
import io.github.rwx.mod.api.UnitRuntimeState;
import io.github.rwx.mod.api.WorldPosition;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Focused checks for the 0.1.0-line attack-feasibility input split and journal fields. */
public final class AttackFeasibilityProbe {
    private static int checks = 0;
    private static UnitStatTable table;

    public static void main(String[] args) throws Exception {
        String tsv = args.length > 0 ? args[0] : "rw-commander-mod/assets/mechanics-stats.tsv";
        try (InputStream in = Files.newInputStream(Path.of(tsv))) {
            table = UnitStatTable.load(in);
        }
        check(table.get("40mmMech") != null, "known mobile stat 40mmMech");
        check(table.get("AEAExperimentalFactory") != null, "known building stat AEAExperimentalFactory");
        check(table.get("AEAExperimentalFactory").isBuilding, "factory stat is building");

        testPowerSplit();
        testAttackGateUsesEnemyMobilePower();
        testLayer1EngageGateUsesEnemyMobilePower();
        testJournalIncludesPowerSplitAndThreshold();
        System.out.println("ATTACK_FEASIBILITY_PROBE_OK checks=" + checks);
    }

    private static void testPowerSplit() {
        ObservationSnapshot snap = baseSnapshot();
        snap.own.add(unit(1L, "40mmMech", 0f, 0f, false, false));
        snap.visibleEnemies.add(unit(2L, "AEAExperimentalFactory", 100f, 100f, true, false));
        snap.visibleEnemies.add(unit(3L, "AEAExperimentalFactory", 120f, 120f, true, false));

        check(snap.ownCombatPower() == 6000.0, "own combat power 6000");
        check(snap.visibleEnemyPower() == 22000.0, "total visible enemy power 22000");
        check(snap.visibleEnemyMobilePower() == 0.0, "mobile visible enemy power excludes buildings");
        check(snap.visibleEnemyStaticPower() == 22000.0, "static visible enemy power sums buildings");
    }

    private static void testAttackGateUsesEnemyMobilePower() throws Exception {
        CommanderConfig cfg = new CommanderConfig();
        cfg.attackPowerRatio = 0.75;
        OptionGenerator generator = new OptionGenerator(cfg);
        Method attack = OptionGenerator.class.getDeclaredMethod("attack", ObservationSnapshot.class);
        attack.setAccessible(true);

        ObservationSnapshot buildingsOnly = baseSnapshot();
        buildingsOnly.own.add(unit(1L, "40mmMech", 0f, 0f, false, false));
        buildingsOnly.visibleEnemies.add(unit(2L, "AEAExperimentalFactory", 100f, 100f, true, false));
        buildingsOnly.visibleEnemies.add(unit(3L, "AEAExperimentalFactory", 120f, 120f, true, false));
        DecisionOption o = (DecisionOption) attack.invoke(generator, buildingsOnly);
        check(o.feasible, "enemy buildings alone must not make attack infeasible");
        check(o.summary != null && o.summary.contains("enemy mobile 0")
                && o.summary.contains("static 22000"), "feasible summary exposes mobile/static split");

        ObservationSnapshot withMobile = baseSnapshot();
        withMobile.own.add(unit(1L, "40mmMech", 0f, 0f, false, false));
        withMobile.visibleEnemies.add(unit(2L, "AEAExperimentalFactory", 100f, 100f, true, false));
        withMobile.visibleEnemies.add(unit(3L, "40mmMech", 110f, 110f, false, false));
        o = (DecisionOption) attack.invoke(generator, withMobile);
        check(o.feasible, "own 6000 >= 0.75 * mobile 6000");
        check(o.summary != null && o.summary.contains("enemy mobile 6000")
                && o.summary.contains("static 11000"), "summary exposes matching mobile/static split");

        ObservationSnapshot tooManyMobile = baseSnapshot();
        tooManyMobile.own.add(unit(1L, "40mmMech", 0f, 0f, false, false));
        tooManyMobile.visibleEnemies.add(unit(2L, "AEAExperimentalFactory", 100f, 100f, true, false));
        tooManyMobile.visibleEnemies.add(unit(3L, "40mmMech", 110f, 110f, false, false));
        tooManyMobile.visibleEnemies.add(unit(4L, "40mmMech", 130f, 130f, false, false));
        o = (DecisionOption) attack.invoke(generator, tooManyMobile);
        check(!o.feasible, "own 6000 < 0.75 * mobile 12000");
        check(o.infeasibleReason != null && o.infeasibleReason.contains("enemy mobile 12000")
                && o.infeasibleReason.contains("enemy static 11000"),
                "infeasible reason exposes mobile/static split");
    }

    private static void testLayer1EngageGateUsesEnemyMobilePower() throws Exception {
        CommanderConfig cfg = new CommanderConfig();
        cfg.attackPowerRatio = 0.75;
        Layer1Controller controller = new Layer1Controller(cfg);
        Method engage = Layer1Controller.class.getDeclaredMethod("engage", ObservationSnapshot.class);
        engage.setAccessible(true);

        ObservationSnapshot buildingsOnly = baseSnapshot();
        buildingsOnly.own.add(unit(1L, "40mmMech", 0f, 0f, false, false));
        buildingsOnly.visibleEnemies.add(unit(2L, "AEAExperimentalFactory", 100f, 100f, true, false));
        DecisionOption o = (DecisionOption) engage.invoke(controller, buildingsOnly);
        check(o.feasible, "L1 engage: buildings alone must not block attack");

        ObservationSnapshot tooManyMobile = baseSnapshot();
        tooManyMobile.own.add(unit(1L, "40mmMech", 0f, 0f, false, false));
        tooManyMobile.visibleEnemies.add(unit(3L, "40mmMech", 110f, 110f, false, false));
        tooManyMobile.visibleEnemies.add(unit(4L, "40mmMech", 130f, 130f, false, false));
        o = (DecisionOption) engage.invoke(controller, tooManyMobile);
        check(!o.feasible, "L1 engage: mobile power gate still applies");
        check(o.infeasibleReason != null && o.infeasibleReason.contains("enemy mobile 12000"),
                "L1 engage reason names enemy mobile power");
    }

    private static void testJournalIncludesPowerSplitAndThreshold() throws Exception {
        CommanderConfig cfg = new CommanderConfig();
        cfg.attackPowerRatio = 0.75;
        cfg.targetTeam = 1;

        ObservationSnapshot snap = baseSnapshot();
        snap.tick = 480L;
        snap.matchId = "probe-match";
        snap.targetTeam = 1;
        snap.credits = 1000.0;
        snap.energy = 100.0;
        snap.own.add(unit(1L, "40mmMech", 0f, 0f, false, false));
        snap.visibleEnemies.add(unit(2L, "AEAExperimentalFactory", 100f, 100f, true, false));
        snap.visibleEnemies.add(unit(3L, "40mmMech", 110f, 110f, false, false));

        Path dir = Files.createTempDirectory("rw-commander-attack-probe");
        DecisionJournal journal = new DecisionJournal(dir.toString(), "t1");
        DecisionJournal.Outcome outcome = new DecisionJournal.Outcome();
        outcome.chosenId = OptionGenerator.ATTACK;
        outcome.executedId = OptionGenerator.ATTACK;
        outcome.trigger = "timer";
        List<DecisionOption> options = new ArrayList<>();
        DecisionOption attack = new DecisionOption();
        attack.id = OptionGenerator.ATTACK;
        attack.kind = "ATTACK_MOVE";
        attack.summary = "probe";
        attack.hypothesis = "probe";
        options.add(attack);
        journal.append(snap, options, outcome, options, outcome, cfg);
        journal.close();

        String line = Files.readString(journal.file().toPath(), StandardCharsets.UTF_8).trim();
        check(line.contains("\"ownPower\":6000.0000"), "journal ownPower");
        check(line.contains("\"visibleEnemyPower\":17000.0000"), "journal total visible enemy power");
        check(line.contains("\"visibleEnemyMobilePower\":6000.0000"), "journal mobile enemy power");
        check(line.contains("\"visibleEnemyStaticPower\":11000.0000"), "journal static enemy power");
        check(line.contains("\"attackPowerRatio\":0.7500"), "journal attack ratio");
        check(line.contains("\"attackPowerThreshold\":4500.0000"), "journal threshold");
        check(line.contains("\"ownToEnemyMobilePowerRatio\":1.0000"), "journal effective ratio");
    }

    private static ObservationSnapshot baseSnapshot() {
        ObservationSnapshot snap = new ObservationSnapshot();
        snap.counters = new CounterMatrix(table);
        snap.stats = table;
        snap.tracker = new ContactTracker();
        snap.baseX = 0f;
        snap.baseY = 0f;
        snap.mapWidthTiles = 110;
        snap.mapHeightTiles = 110;
        snap.tileWidth = 20f;
        snap.tileHeight = 20f;
        return snap;
    }

    private static UnitRuntimeState unit(long id, String typeId, float x, float y,
                                         boolean building, boolean builder) {
        UnitRuntimeRef ref = new UnitRuntimeRef(id, typeId, 1);
        WorldPosition pos = new WorldPosition(x, y, 0f);
        return new UnitRuntimeState(
                ref, pos, 0f, typeId,
                2000f, 2000f, 0f, 0f, 0f, 0f, 0f, 1f, 10f,
                false, false, true, false, false, false, false,
                null, null, building, builder, false, null,
                Collections.emptySet(), Collections.emptyList(), Collections.emptyMap());
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
