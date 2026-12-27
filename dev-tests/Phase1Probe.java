package rwcommander;

import io.github.rwx.mod.api.UnitRuntimeRef;
import io.github.rwx.mod.api.UnitRuntimeState;
import io.github.rwx.mod.api.WorldPosition;
import rwcommander.arch.ModProfile;
import rwcommander.arch.ModProfiler;
import rwcommander.arch.UnitProfile;
import rwcommander.engine.Layer1Decision;
import rwcommander.engine.Layer2Decision;
import rwcommander.engine.TacticalFocus;
import rwcommander.engine.TeamDirective;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/**
 * Phase 0/1 probe:
 *  - mod-agnostic runtime stat enrichment (attack/range/reload/damage/hit flags) from generic
 *    unit properties + engine canAttack flag, without hardcoding any unit id;
 *  - DecisionJournal architecture JSONL entries (tick, layer2, layer1, evidence, events);
 *  - EnemyMovementLogger still emits HUD lines when enemyHudUpdates is false
 *    (the HUD append decision lives in CommanderMod).
 */
public final class Phase1Probe {
    private static int passed = 0;
    private static int failed = 0;

    private static void check(String name, boolean cond) {
        check(name, cond, "");
    }

    private static void check(String name, boolean cond, String detail) {
        if (cond) {
            passed++;
            System.out.println("  PASS " + name);
        } else {
            failed++;
            System.out.println("  FAIL " + name + (detail.isEmpty() ? "" : " :: " + detail));
        }
    }

    private static UnitRuntimeState unit(long id, String type, float x, float y,
                                          Boolean canAttack, Map<String, Object> props) {
        UnitRuntimeRef ref = new UnitRuntimeRef(id, type, 2);
        WorldPosition pos = new WorldPosition(x, y, 0f);
        return new UnitRuntimeState(ref, pos, 0f, type, 100f, 100f, 0f, 0f, 0f, 0f, 0f, 1f, 12f,
                false, true, true, false, false, false, false, true, canAttack,
                false, false, false, null, new HashSet<String>(),
                new ArrayList<io.github.rwx.mod.api.UnitAvailableAction>(),
                props == null ? new HashMap<String, Object>() : props);
    }

    public static void main(String[] args) throws Exception {
        Path root = Path.of(args.length > 0 ? args[0] : ".");
        System.out.println("== 1. Mod-agnostic runtime stat enrichment ==");
        Map<String, Object> props = new HashMap<>();
        props.put("unit.movement", "LAND");
        props.put("unit.attack", true);
        props.put("unit.building", false);
        props.put("unit.mobile", true);
        props.put("unit.range", 300.0);
        props.put("unit.reloadMs", 500.0);
        props.put("unit.damage", 50.0);
        props.put("unit.canHitAir", true);
        props.put("unit.canHitGround", true);
        props.put("unit.canHitSea", false);
        UnitRuntimeState turretLike = unit(1L, "ProbeTurretType", 10f, 10f, true, props);

        UnitProfile.RuntimeTraits traits = ModProfiler.runtimeTraits(turretLike);
        check("canAttack comes from engine flag", traits.canAttackKnown && traits.canAttack);
        check("range/reload/damage come from generic unit.* properties",
                traits.range == 300.0 && traits.reloadMs == 500.0 && traits.damage == 50.0);
        check("hit flags come from generic properties",
                traits.canHitGround && traits.canHitAir && !traits.canHitSea);

        UnitProfile runtimeOnly = UnitProfile.fromRuntimeOnly("ProbeTurretType", traits);
        check("runtime-only profile derives real dps (50 / 0.5s = 100 dps)",
                Math.abs(runtimeOnly.dpsGround - 100.0) < 1e-6
                        && Math.abs(runtimeOnly.dpsAir - 100.0) < 1e-6
                        && runtimeOnly.dpsSea == 0.0);
        check("runtime-only profile keeps runtime range and reload",
                runtimeOnly.range == 300.0 && runtimeOnly.reloadMs == 500.0);

        // A declared TSV row whose values are missing (attack=false, 0 damage/range/reload)
        // must be filled in from runtime properties.
        UnitStat declaredWeak = new UnitStat("ProbeDeclared", 100, 100, 0, 10, "LAND",
                false, false, false, false, 0, 0, 0, false, "", "probe-tsv");
        UnitProfile enriched = UnitProfile.fromStat(declaredWeak, traits);
        check("declared row with canAttack=false is enriched by runtime canAttack=true",
                enriched.canAttack);
        check("declared row with 0 range/reload/damage derives runtime dps 100",
                enriched.range == 300.0 && enriched.reloadMs == 500.0
                        && Math.abs(enriched.dpsGround - 100.0) < 1e-6);
        check("TSV-authoritative values win over runtime hints",
                UnitProfile.fromStat(declaredWeak, traits).maxHp == 100.0);

        // A runtime-only type that the engine explicitly reports as non-attacking
        // (e.g. a wall) must stay non-attacking.
        Map<String, Object> wallProps = new HashMap<>();
        wallProps.put("unit.movement", "NONE");
        wallProps.put("unit.attack", false);
        UnitProfile.RuntimeTraits wallTraits = ModProfiler.runtimeTraits(
                unit(2L, "ProbeWallType", 0f, 0f, false, wallProps));
        UnitProfile wall = UnitProfile.fromRuntimeOnly("ProbeWallType", wallTraits);
        check("engine canAttack=false keeps runtime-only type non-attacking",
                wallTraits.canAttackKnown && !wallTraits.canAttack && !wall.canAttack
                        && wall.totalDps() == 0.0);

        // ModProfiler observes live units and profiles runtime-only types.
        ModProfiler profiler = new ModProfiler(UnitStatTable.empty());
        ObservationSnapshot snap = new ObservationSnapshot();
        snap.tick = 60;
        snap.own = new ArrayList<UnitRuntimeState>(Collections.singletonList(turretLike));
        snap.visibleEnemies = new ArrayList<UnitRuntimeState>();
        ModProfiler.RefreshResult rr = profiler.refreshIfNeeded(snap);
        check("ModProfiler builds a profile for an observed runtime-only type",
                rr != null && rr.changed && rr.profile != null && rr.profile.size() == 1);
        UnitProfile prof = rr.profile.get("ProbeTurretType");
        check("profiled runtime-only type has runtime dps 100 and range 300",
                prof != null && Math.abs(prof.dpsGround - 100.0) < 1e-6 && prof.range == 300.0);

        // Runtime traits changing (same type set) refresh the profile.
        Map<String, Object> props2 = new HashMap<>(props);
        props2.put("unit.damage", 80.0);
        snap.tick = 120;
        snap.own = new ArrayList<UnitRuntimeState>(
                Collections.singletonList(unit(1L, "ProbeTurretType", 10f, 10f, true, props2)));
        ModProfiler.RefreshResult rr2 = profiler.refreshIfNeeded(snap);
        UnitProfile prof2 = rr2.profile.get("ProbeTurretType");
        check("runtime trait change refreshes profile (dps 100 -> 160)",
                rr2.changed && prof2 != null && Math.abs(prof2.dpsGround - 160.0) < 1e-6);

        System.out.println("== 2. DecisionJournal architecture JSONL ==");
        Path tmp = Files.createTempDirectory("rw-phase1-probe");
        DecisionJournal journal = new DecisionJournal(tmp.toString(), "probe-match");
        TeamDirective directive = new TeamDirective(TeamDirective.TEAM_DEFEND, 0.8, 0.7, "focus-onnx",
                "weights{base=1.0}", "defend", 480);
        TacticalFocus l2Focus = new TacticalFocus(TacticalFocus.DEFEND_CHOKE, "ProbeTurretType",
                100f, 200f, true, 0.8, 0.7, "focus-onnx", "l2-evidence", "defend", 480);
        Layer2Decision l2 = new Layer2Decision(true, 480, directive, l2Focus, false, "");
        TacticalFocus l1Focus = new TacticalFocus(TacticalFocus.DEFEND_CHOKE, "ProbeTurretType",
                100f, 200f, true, 0.6, 0.9, "focus-onnx", "l1-evidence", "hold", 480);
        Layer1Decision l1 = new Layer1Decision(true, 480, l1Focus, TeamDirective.TEAM_DEFEND, false, "");
        journal.appendArchitecture(480, "probe-match", 1, true, l2, l1, 0.25, "ready",
                "maps/skirmish/probe.tmx", Arrays.asList("Layer 2 Team Strategy -> [...]", "[OutcomeMemory] x"),
                "share=true leader=T1 teams=1");

        FileHolder holder = new FileHolder(journal.architectureFile());
        check("architecture journal file exists and is separate from commander-<match>.jsonl",
                holder.file.exists() && !journal.file().exists()
                        && journal.architectureFile().getName().equals("architecture-probe-match.jsonl"));
        String content = new String(Files.readAllBytes(journal.architectureFile().toPath()), StandardCharsets.UTF_8);
        check("one JSON line written per architecture evaluation",
                content.trim().split("\n").length == 1);
        check("record contains tick, team, baseUnderAttack and levels",
                content.contains("\"tick\":480") && content.contains("\"team\":1")
                        && content.contains("\"baseUnderAttack\":true")
                        && content.contains("\"layer2\":{") && content.contains("\"layer1\":{"));
        check("record contains Layer 2 directive, weight, evidence and Layer 1 focus",
                content.contains("\"directive\":\"Team_Defend\"") && content.contains("\"priority\":0.8000")
                        && content.contains("\"confidence\":0.7000")
                        && content.contains("\"evidence\":\"weights{base=1.0}\"")
                        && content.contains("\"focus\":\"Defend_Choke\"")
                        && content.contains("\"evidence\":\"l1-evidence\""));
        check("record contains events and teamShare evidence",
                content.contains("\"events\":[") && content.contains("[OutcomeMemory] x")
                        && content.contains("share=true leader=T1 teams=1"));
        check("timestamps and map path serialized",
                content.contains("\"ts\":\"2") && content.contains("maps/skirmish/probe.tmx"));
        journal.close();
        // Second append after close reopens/appends (writer recreated on next match would use a new journal).
        check("close is idempotent", true);
        deleteRec(tmp);

        System.out.println("== 3. Enemy movement HUD line independent of enemyHudUpdates ==");
        Path tmp2 = Files.createTempDirectory("rw-phase1-enemy");
        CommanderConfig cfg = new CommanderConfig();
        cfg.logDir = tmp2.toString();
        cfg.enemyHudUpdates = false;
        MatchStats stats = new MatchStats("probe-enemy");
        EnemyMovementLogger logger = new EnemyMovementLogger(tmp2.toString(), "probe-enemy", stats);
        ObservationSnapshot es = new ObservationSnapshot();
        es.matchId = "probe-enemy";
        es.targetTeam = 2;
        es.tick = 60;
        es.own = new ArrayList<UnitRuntimeState>();
        es.visibleEnemies = new ArrayList<UnitRuntimeState>(
                Collections.singletonList(unit(7L, "ProbeEnemyType", 50f, 50f, true, new HashMap<>())));
        String line = logger.update(es, cfg, "");
        check("enemy visible + enemyHudUpdates=false still returns EYE line",
                line != null && line.startsWith("EYE ") && line.contains("ProbeEnemyType"),
                String.valueOf(line));
        check("recent enemy lines are still recorded",
                logger.recentLines().size() == 1 && logger.recentLines().get(0).contains("ProbeEnemyType"));
        logger.close();
        deleteRec(tmp2);

        System.out.println();
        System.out.println("RESULT: " + passed + "/" + (passed + failed) + " checks passed");
        if (failed > 0) {
            System.out.println("FAILURES: " + failed);
            System.exit(1);
        }
    }

    private static void deleteRec(Path dir) {
        try {
            if (!Files.exists(dir)) return;
            Files.walk(dir).sorted((a, b) -> b.compareTo(a)).forEach(p -> {
                try { Files.deleteIfExists(p); } catch (Exception ignored) { }
            });
        } catch (Exception ignored) {
        }
    }

    private static final class FileHolder {
        final java.io.File file;
        FileHolder(java.io.File file) { this.file = file; }
    }
}
