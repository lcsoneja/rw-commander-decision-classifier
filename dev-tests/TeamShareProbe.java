package rwcommander;

import rwcommander.engine.ArchitectureMode;
import rwcommander.engine.CommanderArchitecture;
import rwcommander.engine.TeamDirective;
import rwcommander.engine.TeamStrategyBoard;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Unit probe for multi-team configuration and allied Team-Layer strategy sharing:
 *  - per-team ai_personality / rng_seed with commandedTeams parsing
 *  - leader election, ally directive adoption, timeout takeover and group isolation
 *  - shared expansion claims (first claim wins, radius, expiry, pool filtering)
 *  - architecture integration emits TeamShare evidence and follows the leader directive
 */
public final class TeamShareProbe {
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

    private static TeamDirective directive(String id, long tick) {
        return new TeamDirective(id, 0.8, 0.9, ArchitectureMode.RULES_FALLBACK,
                "probe " + id, TeamDirective.suggestedOption(id), tick);
    }

    public static void main(String[] args) throws Exception {
        System.out.println("== 1. commandedTeams and per-team personality/seed ==");
        Path tmp = Files.createTempDirectory("rw-commander-teamshare-");
        String props = "targetTeam=1\n"
                + "commandedTeams=2, 1, 2, invalid\n"
                + "teamStrategyShare=true\n"
                + "team1.ai_personality=Balanced\n"
                + "team1.rng_seed=111\n"
                + "team2.ai_personality=Rusher\n"
                + "team2.rng_seed=222\n";
        Files.write(tmp.resolve("commander.properties"), props.getBytes(StandardCharsets.UTF_8));
        CommanderConfig c1 = CommanderConfig.load(tmp.toString());
        List<Integer> commanded = c1.commandedTeamList();
        check("commandedTeamList parses 2, 1, 2, invalid -> [1, 2]",
                commanded.size() == 2 && commanded.get(0) == 1 && commanded.get(1) == 2);
        check("primary team uses team1 personality/seed",
                c1.targetTeam == 1 && "Balanced".equals(c1.archPersonality) && c1.archRandomSeed == 111L);
        CommanderConfig c2 = CommanderConfig.load(tmp.toString());
        c2.selectTeam(2);
        check("selectTeam(2) applies team2 personality/seed",
                c2.targetTeam == 2 && "Rusher".equals(c2.archPersonality) && c2.archRandomSeed == 222L);
        CommanderConfig cBlank = new CommanderConfig();
        cBlank.targetTeam = 4;
        check("blank commandedTeams -> only targetTeam", cBlank.commandedTeamList().size() == 1
                && cBlank.commandedTeamList().get(0) == 4);

        System.out.println("== 2. Team-Layer directive sharing ==");
        TeamStrategyBoard board = new TeamStrategyBoard(100, 200, 180f, true);
        board.publish(0, 2, directive(TeamDirective.TECH_RACE, 100), 100);
        board.publish(0, 1, directive(TeamDirective.COORDINATE_PUSH, 100), 100);
        TeamStrategyBoard.SharedDirective r1 = board.resolve(0, 1, 100, directive(TeamDirective.TEAM_DEFEND, 100));
        TeamStrategyBoard.SharedDirective r2 = board.resolve(0, 2, 100, directive(TeamDirective.TEAM_DEFEND, 100));
        check("lowest team id (1) is leader", board.leaderTeam(0, 100) == 1);
        check("leader follows its own Coordinate_Push", TeamDirective.COORDINATE_PUSH.equals(r1.directive.directive)
                && !r1.fromAlly && r1.leaderTeam == 1);
        check("ally team 2 adopts leader Coordinate_Push",
                TeamDirective.COORDINATE_PUSH.equals(r2.directive.directive)
                        && r2.fromAlly && r2.leaderTeam == 1);
        board.publish(0, 1, directive(TeamDirective.TEAM_DEFEND, 110), 110);
        TeamStrategyBoard.SharedDirective r2def = board.resolve(0, 2, 110, directive(TeamDirective.TECH_RACE, 110));
        check("ally team 2 adopts leader Team_Defend",
                TeamDirective.TEAM_DEFEND.equals(r2def.directive.directive) && r2def.fromAlly);
        board.publish(1, 1, directive(TeamDirective.MAP_CONTROL, 100), 100);
        TeamStrategyBoard.SharedDirective isolated = board.resolve(0, 2, 110, directive(TeamDirective.TECH_RACE, 110));
        check("different ally group does not leak directives",
                TeamDirective.TEAM_DEFEND.equals(isolated.directive.directive));
        TeamStrategyBoard.SharedDirective afterTtl = board.resolve(0, 2, 400, directive(TeamDirective.ECONOMIC_BOOM, 400));
        check("stale leader directive expires to local fallback",
                TeamDirective.ECONOMIC_BOOM.equals(afterTtl.directive.directive) && !afterTtl.fromAlly);
        TeamStrategyBoard fallbackBoard = new TeamStrategyBoard(100, 200, 180f, false);
        fallbackBoard.publish(0, 1, directive(TeamDirective.COORDINATE_PUSH, 100), 100);
        TeamStrategyBoard.SharedDirective noShare = fallbackBoard.resolve(0, 2, 100,
                directive(TeamDirective.TECH_RACE, 100));
        check("teamStrategyShare=false disables directive sharing",
                TeamDirective.TECH_RACE.equals(noShare.directive.directive) && !noShare.fromAlly);

        System.out.println("== 3. Shared expansion claims ==");
        TeamStrategyBoard.Claim own = board.claimExpansion(0, 1, 1000f, 1000f, "expand", 500);
        check("team 1 claim at (1000,1000) is recorded", own.team == 1 && own.x == 1000f);
        check("team 1 does not see its own claim as blocking",
                board.claimByOther(0, 1, 1000f, 1000f, 500) == null);
        TeamStrategyBoard.Claim other = board.claimByOther(0, 2, 1000f, 1000f, 500);
        check("team 2 sees team 1's claim in the same pool", other != null && other.team == 1);
        TeamStrategyBoard.Claim nearby = board.claimByOther(0, 2, 1100f, 1000f, 500);
        check("claim radius covers a nearby resource-pool coordinate", nearby != null && nearby.team == 1);
        check("claim outside radius does not block", board.claimByOther(0, 2, 1400f, 1000f, 500) == null);
        check("other ally group does not see claim", board.claimByOther(1, 2, 1000f, 1000f, 500) == null);
        TeamStrategyBoard.Claim blocked = board.claimExpansion(0, 2, 1000f, 1000f, "expand", 501);
        check("first claim wins; team 2 cannot steal the pool",
                blocked.team == 1 && board.claims(0, 501).size() == 1);
        TeamStrategyBoard.Claim second = board.claimExpansion(0, 2, 2000f, 2000f, "expand", 501);
        check("team 2 can claim a different pool", second.team == 2 && board.claims(0, 501).size() == 2);
        check("claim expires after claim TTL",
                board.claimByOther(0, 2, 1000f, 1000f, 500 + 202) == null
                        && board.claims(0, 500 + 202).size() == 0);
        TeamStrategyBoard summaryBoard = new TeamStrategyBoard(100, 200, 180f, true);
        summaryBoard.publish(0, 1, directive(TeamDirective.COORDINATE_PUSH, 500), 500);
        summaryBoard.publish(0, 2, directive(TeamDirective.TECH_RACE, 500), 500);
        summaryBoard.claimExpansion(0, 1, 1000f, 1000f, "expand", 500);
        summaryBoard.claimExpansion(0, 2, 2000f, 2000f, "expand", 500);
        check("board summary exposes leader, teams and claim count",
                summaryBoard.summary(0, 2, 500).contains("leader=T1")
                        && summaryBoard.summary(0, 2, 500).contains("teams=2")
                        && summaryBoard.summary(0, 2, 500).contains("claims=2"));

        System.out.println("== 4. Claimed pool filtering ==");
        ObservationSnapshot snap = new ObservationSnapshot();
        snap.knownPools.add(new ObservationSnapshot.PoolInfo(10f, 10f, true, 10.0,
                true, 1, "expand"));
        snap.knownPools.add(new ObservationSnapshot.PoolInfo(20f, 20f, false, 20.0));
        check("ally-claimed pool is excluded from knownUnclaimedPools",
                snap.knownUnclaimedPools().size() == 1
                        && snap.knownUnclaimedPools().get(0).x == 20f);
        check("ally claim metadata is preserved",
                snap.knownPools.get(0).claimedByAlly
                        && snap.knownPools.get(0).claimedByTeam == 1
                        && "expand".equals(snap.knownPools.get(0).claimedByOption));

        System.out.println("== 5. Architecture integration ==");
        ObservationSnapshot archSnap = new ObservationSnapshot();
        archSnap.tick = 100;
        archSnap.baseX = 100f;
        archSnap.baseY = 100f;
        archSnap.credits = 1000.0;
        archSnap.stats = UnitStatTable.empty();
        CommanderConfig cfg1 = new CommanderConfig();
        cfg1.targetTeam = 1;
        cfg1.archUseOnnx = false;
        CommanderConfig cfg2 = new CommanderConfig();
        cfg2.targetTeam = 2;
        cfg2.archUseOnnx = false;
        CommanderArchitecture arch1 = new CommanderArchitecture(cfg1, UnitStatTable.empty(), null);
        CommanderArchitecture arch2 = new CommanderArchitecture(cfg2, UnitStatTable.empty(), null);
        TeamStrategyBoard archBoard = new TeamStrategyBoard(1000, 3600, 180f, true);
        arch1.setTeamBoard(archBoard, 1, 0, true);
        arch2.setTeamBoard(archBoard, 2, 0, true);
        archBoard.publish(0, 1, directive(TeamDirective.COORDINATE_PUSH, 100), 100);
        check("team 2 architecture follows leader Coordinate_Push",
                TeamDirective.COORDINATE_PUSH.equals(arch2.effectiveDirective(100).directive));
        archSnap.tick = 480;
        arch2.evaluate(archSnap, false, 1.0, 480);
        check("team 2 Layer 2 adopts leader directive on evaluate",
                arch2.lastLayer2() != null && arch2.lastLayer2().ran
                        && TeamDirective.COORDINATE_PUSH.equals(arch2.lastLayer2().directive.directive));
        check("architecture evidence includes teamShare summary",
                arch2.evidenceSummary().contains("teamShare{")
                        && arch2.evidenceSummary().contains("leader=T1"));
        TeamStrategyBoard emptyBoard = new TeamStrategyBoard();
        check("board with no teams reports leader=none",
                emptyBoard.summary(0, 2, 100).contains("leader=none"));

        System.out.println();
        System.out.println("RESULT: " + passed + "/" + (passed + failed) + " checks passed");
        if (failed > 0) System.exit(1);
    }
}
