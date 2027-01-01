package rwcommander;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

/** Verifies that targetTeam=2 with the default blank commandedTeams yields one commander for team 2 only. */
public final class TargetTeam2ScopeProbe {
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

    public static void main(String[] args) throws Exception {
        Path tmp = Files.createTempDirectory("rw-target2-scope-");
        Files.write(tmp.resolve("commander.properties"), "targetTeam=2\n".getBytes(StandardCharsets.UTF_8));
        CommanderConfig cfg = CommanderConfig.load(tmp.toString());
        List<Integer> commanded = cfg.commandedTeamList();
        check("targetTeam=2 loads from commander.properties", cfg.targetTeam == 2);
        check("default commandedTeams is blank", cfg.commandedTeams.isEmpty());
        check("commandedTeamList is [2] -> multi-team controller inactive (single team)",
                commanded.size() == 1 && commanded.get(0) == 2);
        check("team 2 is the only controlled team; team 1 is not listed",
                !commanded.contains(1));
        System.out.println("RESULT: " + passed + "/" + (passed + failed) + " checks passed");
        if (failed > 0) System.exit(1);
    }
}
