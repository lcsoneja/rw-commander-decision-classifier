package rwcommander;

import io.github.rwx.mod.api.UnitRuntimeRef;
import io.github.rwx.mod.api.UnitRuntimeState;
import io.github.rwx.mod.api.WorldPosition;
import rwcommander.arch.FeatureEncoder;
import rwcommander.arch.ModProfile;
import rwcommander.arch.UnitProfile;
import rwcommander.engine.CommanderArchitecture;
import rwcommander.engine.Layer1Controller;
import rwcommander.engine.Layer2Controller;
import rwcommander.engine.Layer2Decision;
import rwcommander.engine.TeamDirective;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

/**
 * Focused probe for the architecture fixes:
 *  - MobileBERT NLI removed (no useClassifier switch or NLI model classes)
 *  - real stalemate_pressure and target features 20-25 in Layer 2 / Layer 1 encoders
 *  - missing-HQ baseHpFraction == 0.0 so Layer 2 emergency still fires
 *  - removal of archMaxOnnxCandidates
 *  - corrected Layer 1 / Layer 2 comments
 */
public final class ArchitectureFixesProbe {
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

    private static UnitRuntimeState unit(long id, String type, float x, float y, float hp, float maxHp,
                                         boolean building) {
        UnitRuntimeRef ref = new UnitRuntimeRef(id, type, 1);
        WorldPosition pos = new WorldPosition(x, y, 0f);
        return new UnitRuntimeState(ref, pos, 0f, type, hp, maxHp, 0f, 0f, 0f, 0f, 0f, 1f, 12f,
                false, true, true, false, false, false, false, true, true,
                building, false, false, null, new HashSet<String>(),
                new ArrayList<io.github.rwx.mod.api.UnitAvailableAction>(),
                new HashMap<String, Object>());
    }

    private static ObservationSnapshot baseSnap() {
        ObservationSnapshot snap = new ObservationSnapshot();
        snap.tick = 100;
        snap.baseX = 100f;
        snap.baseY = 100f;
        snap.credits = 1000.0;
        snap.stats = UnitStatTable.empty();
        return snap;
    }

    private static boolean near(float a, float b) {
        return Math.abs(a - b) < 1e-4f;
    }

    public static void main(String[] args) throws Exception {
        Path root = Paths.get(args.length > 0 ? args[0] : ".");
        System.out.println("== 1. Config defaults and dead field ===");
        CommanderConfig cfg = new CommanderConfig();
        String configSrc = new String(Files.readAllBytes(root.resolve(
                "rw-commander-mod/src/rwcommander/CommanderConfig.java")), StandardCharsets.UTF_8);
        check("MobileBERT NLI config removed (no useClassifier/abstain/modelDir)",
                !configSrc.contains("useClassifier") && !configSrc.contains("abstainMinProb")
                        && !configSrc.contains("modelDir"));
        check("cadences default 30 / 120 / 480 ticks",
                cfg.archEmergencyTicks == 30 && cfg.archIndividualTicks == 120 && cfg.archTeamTicks == 480);
        check("archMaxOnnxCandidates removed from CommanderConfig.java",
                !configSrc.contains("archMaxOnnxCandidates"));

        System.out.println("== 2. Missing-HQ emergency edge case ==");
        ObservationSnapshot noHq = baseSnap();
        check("missing HQ baseHpFraction == 0.0", CommanderMod.baseHpFraction(noHq) == 0.0);
        ObservationSnapshot halfHq = baseSnap();
        halfHq.own.add(unit(1L, "commandCenter", 100f, 100f, 500f, 1000f, true));
        check("half-HP HQ baseHpFraction == 0.5", Math.abs(CommanderMod.baseHpFraction(halfHq) - 0.5) < 1e-6);

        CommanderConfig fallbackCfg = new CommanderConfig();
        fallbackCfg.archUseOnnx = false;
        CommanderArchitecture arch = new CommanderArchitecture(fallbackCfg, UnitStatTable.empty(), null);
        List<String> emergencyLines = arch.evaluate(noHq, true,
                CommanderMod.baseHpFraction(noHq), 600);
        boolean teamEmergency = false;
        boolean individualEmergency = false;
        for (String line : emergencyLines) {
            if (line.contains("Team_Defend") && line.contains("base under attack")) teamEmergency = true;
            if (line.contains("Defend_Choke")) individualEmergency = true;
        }
        check("Layer 2 emergency fires with missing HQ + baseUnderAttack", teamEmergency);
        check("Layer 1 emergency focus Defend_Choke fires with missing HQ + baseUnderAttack", individualEmergency);

        System.out.println("== 3. Target features 20-25 ===");
        UnitStat tank = new UnitStat("probe_mbt", 600, 900, 20, 12, "LAND", true, true, false, false,
                220, 1000, 60, false, "factory", "probe", 90, 0, 0, 0, 0, 0, 0, 0);
        UnitStat factory = new UnitStat("probe_factory", 1500, 2500, 10, 30, "NONE", false, false, false, false,
                0, 0, 0, true, "", "probe", 0, 0, 0, 0, 0, 0, 4, 0);
        ModProfile profile = new ModProfile(java.util.Arrays.asList(
                UnitProfile.fromStat(tank, null), UnitProfile.fromStat(factory, null)));
        ObservationSnapshot snap = baseSnap();
        snap.visibleEnemies.add(unit(2L, "probe_factory", 700f, 100f, 500f, 1000f, true));
        FeatureEncoder encoder = new FeatureEncoder();
        FeatureEncoder.TargetInfo target = FeatureEncoder.TargetInfo.of(snap.visibleEnemies.get(0));
        float[] raw = encoder.encode(snap, profile, null, target);
        check("FeatureEncoder target known flag (25) = 1", near(raw[FeatureEncoder.S_TARGET_KNOWN], 1f));
        check("FeatureEncoder target HP (20) = 0.5", near(raw[FeatureEncoder.S_TARGET_HP], 0.5f));
        check("FeatureEncoder target distance (21) > 0.8",
                raw[FeatureEncoder.S_TARGET_DIST] > 0.8f);
        check("FeatureEncoder target building flag (22) = 1",
                near(raw[FeatureEncoder.S_TARGET_BUILDING], 1f));
        check("FeatureEncoder target value (24) > 0",
                raw[FeatureEncoder.S_TARGET_VALUE] > 0f);
        float[] unknown = encoder.encode(snap, profile, null, FeatureEncoder.TargetInfo.unknown());
        check("FeatureEncoder unknown target leaves features 20-25 at zero",
                unknown[FeatureEncoder.S_TARGET_HP] == 0f
                        && unknown[FeatureEncoder.S_TARGET_DIST] == 0f
                        && unknown[FeatureEncoder.S_TARGET_BUILDING] == 0f
                        && unknown[FeatureEncoder.S_TARGET_THREAT] == 0f
                        && unknown[FeatureEncoder.S_TARGET_VALUE] == 0f
                        && unknown[FeatureEncoder.S_TARGET_KNOWN] == 0f);

        System.out.println("== 4. Layer 2 stalemate_pressure and target ===");
        Layer2Controller l2 = new Layer2Controller(cfg);
        l2.setStalematePressure(0.75);
        float[] l2Features = l2.encodeTeam(snap, profile, null, null, encoder, TeamDirective.COORDINATE_PUSH);
        check("Layer 2 encodeTeam knows online target (feature 25 = 1)",
                near(l2Features[FeatureEncoder.S_TARGET_KNOWN], 1f));
        check("Layer 2 encodeTeam passes real stalemate_pressure (feature 63 = 0.75)",
                near(l2Features[FeatureEncoder.S_STALEMATE_PRESSURE], 0.75f));
        l2.setStalematePressure(2.0);
        float[] clamped = l2.encodeTeam(snap, profile, null, null, encoder, TeamDirective.COORDINATE_PUSH);
        check("Layer 2 stalemate_pressure clamped to 1.0",
                near(clamped[FeatureEncoder.S_STALEMATE_PRESSURE], 1f));
        Layer2Decision l2Decision = l2.decide(snap, profile, null, Collections.emptyList(), null,
                encoder, null, false, 0.5, 600, false, "");
        check("Layer 2 decision evidence reports stalemate=1.00",
                l2Decision.directive.evidence.contains("stalemate=1.00"));

        System.out.println("== 5. Layer 1 target features ==");
        Layer1Controller l1 = new Layer1Controller(cfg);
        l1.setStalematePressure(0.6);
        float[] l1Features = l1.encodeIndividual(snap, profile, null, encoder,
                TeamDirective.COORDINATE_PUSH, target);
        check("Layer 1 encodeIndividual knows online target (feature 25 = 1)",
                near(l1Features[FeatureEncoder.S_TARGET_KNOWN], 1f));
        check("Layer 1 encodeIndividual preserves stalemate_pressure (feature 63 = 0.6)",
                near(l1Features[FeatureEncoder.S_STALEMATE_PRESSURE], 0.6f));

        System.out.println("== 6. Layer 1 / Layer 2 comments ===");
        String[] files = {
                "rw-commander-mod/src/rwcommander/engine/TeamDirective.java",
                "rw-commander-mod/src/rwcommander/engine/DecisionDecoder.java",
                "rw-commander-mod/src/rwcommander/engine/TacticalFocus.java",
                "rw-commander-mod/src/rwcommander/arch/FocusModel.java",
                "rw-commander-mod/src/rwcommander/arch/FocusModelLoader.java",
                "rw-commander-mod/src/rwcommander/arch/Personality.java"
        };
        boolean swapped = false;
        for (String f : files) {
            String txt = new String(Files.readAllBytes(root.resolve(f)), StandardCharsets.UTF_8);
            if (txt.contains("Layer 1 (Team Strategy)") || txt.contains("Layer 2 (Individual AI)")) swapped = true;
        }
        check("no swapped Layer 1 (Team Strategy) / Layer 2 (Individual AI) comments remain", !swapped);
        String gen = new String(Files.readAllBytes(root.resolve("tools/generate_focus_models.py")),
                StandardCharsets.UTF_8);
        check("generate_focus_models team one-hot comment matches TeamDirective.ALL order",
                gen.contains("# 64 Coordinate_Push, 65 Team_Defend, 66 Tech_Race, 67 Map_Control, 68 Economic_Boom"));

        System.out.println();
        System.out.println("RESULT: " + passed + "/" + (passed + failed) + " checks passed");
        if (failed > 0) System.exit(1);
    }
}
