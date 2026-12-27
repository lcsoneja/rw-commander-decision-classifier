package rwcommander;

/** Headless logic probe for new-match reset detection and enemy motion classification. */
public final class CommanderLogicProbe {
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

    public static void main(String[] args) {
        String mapA = "maps/skirmish/A.tmx";
        String mapB = "maps/skirmish/B.tmx";

        // New-match detection: large tick drop or map change.
        check("tick drop 1440 -> 60 restarts match",
                CommanderMod.shouldResetForNewMatch(1440, 60, mapA, mapA));
        check("small backwards jitter does not restart",
                !CommanderMod.shouldResetForNewMatch(1440, 1380, mapA, mapA));
        check("same tick does not restart",
                !CommanderMod.shouldResetForNewMatch(1440, 1440, mapA, mapA));
        check("advancing tick does not restart",
                !CommanderMod.shouldResetForNewMatch(1440, 2000, mapA, mapA));
        check("map change restarts",
                CommanderMod.shouldResetForNewMatch(1440, 1500, mapA, mapB));
        check("no first observation -> no restart",
                !CommanderMod.shouldResetForNewMatch(-1, 60, "", mapA));
        check("empty map paths do not trigger map change",
                !CommanderMod.shouldResetForNewMatch(1440, 1500, "", mapA)
                        && !CommanderMod.shouldResetForNewMatch(1440, 1500, mapA, ""));

        // Compass headings (screen y grows downward).
        check("compass east", "east".equals(EnemyMovementLogger.compass(10, 0)));
        check("compass south", "south".equals(EnemyMovementLogger.compass(0, 10)));
        check("compass south-east", "south-east".equals(EnemyMovementLogger.compass(10, 10)));
        check("compass zero -> none", "none".equals(EnemyMovementLogger.compass(0, 0)));

        // Motion classification at 60 ticks/s.
        // 10 px in 60 ticks = 10 px/s, above 8 px/s threshold.
        EnemyMovementLogger.Motion cont = EnemyMovementLogger.classifyMotion(
                100f, 100f, 0, "east", true, 110f, 100f, 60, 8.0);
        check("east movement classified moving", cont.moving);
        check("same heading classified continues", cont.continues);
        check("same heading not stopped", !cont.stopped);
        check("same heading not changed direction", !cont.changedDirection);

        EnemyMovementLogger.Motion turned = EnemyMovementLogger.classifyMotion(
                100f, 100f, 0, "east", true, 100f, 110f, 60, 8.0);
        check("new heading classified changedDirection", turned.changedDirection);
        check("new heading not continues", !turned.continues);

        EnemyMovementLogger.Motion stopped = EnemyMovementLogger.classifyMotion(
                100f, 100f, 0, "east", true, 100f, 100f, 60, 8.0);
        check("no displacement after moving classified stopped", stopped.stopped);
        check("stopped not moving", !stopped.moving);
        check("stopped not continues", !stopped.continues);

        EnemyMovementLogger.Motion slow = EnemyMovementLogger.classifyMotion(
                100f, 100f, 0, "east", false, 101f, 100f, 60, 8.0);
        check("below threshold is not moving", !slow.moving);

        EnemyMovementLogger.Motion first = EnemyMovementLogger.classifyMotion(
                100f, 100f, 60, "east", false, 110f, 100f, 60, 8.0);
        check("zero dt returns default motion", !first.moving && !first.continues);

        // HUD state is static across games: clearing it via HudBridge must empty the Compose lines.
        try {
            Class<?> hud = Class.forName("rwcommander.CommanderHud");
            Object inst = hud.getField("INSTANCE").get(null);
            java.lang.reflect.Method update = hud.getMethod("updateLines", String.class, java.util.List.class);
            java.lang.reflect.Method getLines = hud.getMethod("getLines");
            java.lang.reflect.Method getTitle = hud.getMethod("getTitle");
            update.invoke(null, "Commander Log",
                    java.util.Arrays.asList("old game line 1", "old game line 2"));
            boolean hadOld = !((java.util.List<?>) getLines.invoke(inst)).isEmpty();
            HudBridge.update("Commander Log", new java.util.ArrayList<>());
            boolean cleared = ((java.util.List<?>) getLines.invoke(inst)).isEmpty()
                    && "Commander Log".equals(getTitle.invoke(inst));
            check("HUD overlay lines are cleared between games", hadOld && cleared);
        } catch (Throwable t) {
            check("HUD overlay lines are cleared between games", false);
            System.out.println("    HUD probe error: " + t);
        }

        // Privacy rule: spectator, commander's own team, or an ally in the same ally group.
        check("spectator can view commander log",
                CommanderMod.canViewCommanderLog(true, -1, -1, 1, 1));
        check("commander's own team can view its log",
                CommanderMod.canViewCommanderLog(false, 1, 1, 1, 1));
        check("enemy team 0 cannot view team 1 commander log",
                !CommanderMod.canViewCommanderLog(false, 0, 0, 1, 1));
        check("enemy team 2 cannot view team 1 commander log",
                !CommanderMod.canViewCommanderLog(false, 2, 2, 1, 1));
        check("allied team 3 (same ally group 0) can view team 0 commander log",
                CommanderMod.canViewCommanderLog(false, 3, 0, 0, 0));
        check("unknown local team cannot view team 1 commander log",
                !CommanderMod.canViewCommanderLog(false, Integer.MIN_VALUE, Integer.MIN_VALUE, 1, 1));

        // Role labels shown in the in-game team picker.
        check("role spectator", "AI".equals(CommanderMod.teamRole(true, -1, -1, 1, 1)));
        check("role own team", "your team".equals(CommanderMod.teamRole(false, 1, 1, 1, 1)));
        check("role ally AI", "ally AI".equals(CommanderMod.teamRole(false, 0, 0, 3, 0)));
        check("role enemy AI", "enemy AI".equals(CommanderMod.teamRole(false, 0, 0, 1, 1)));

        System.out.println("RESULT: " + passed + "/" + (passed + failed) + " checks passed");
        if (failed > 0) System.exit(1);
    }
}
