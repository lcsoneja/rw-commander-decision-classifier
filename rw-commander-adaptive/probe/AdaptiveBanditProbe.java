package rwcommander.engine;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import rwcommander.CommanderConfig;
import rwcommander.DecisionJournal;

public final class AdaptiveBanditProbe {
    private static int checks = 0;

    public static void main(String[] args) throws Exception {
        testDisabledIsExactNoOp();
        testEligibilitySkips();
        testFreeDecisionRewardAndStats();
        testFaultFallbackAndCircuitBreaker();
        testDeterminismAndReset();
        testUcbAlgorithm();
        testTerminalSummary();
        System.out.println("ADAPTIVE_PROBE_OK checks=" + checks);
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static CommanderConfig cfg(boolean enabled, String algorithm, long seed) {
        CommanderConfig c = new CommanderConfig();
        c.targetTeam = 1;
        c.adaptiveEnabled = enabled;
        c.adaptiveAlgorithm = algorithm;
        c.adaptiveScale = 0.15;
        c.adaptivePriorSd = 0.5;
        c.adaptiveObsSd = 0.5;
        c.adaptiveDiscount = 0.98;
        c.adaptiveMaxConsecutiveFaults = 2;
        c.adaptiveResetPerMatch = true;
        c.archRandomSeed = seed;
        return c;
    }

    private static double[] baseline() {
        return new double[]{0.52, 0.48, 0.44, 0.31, 0.22};
    }

    private static void testDisabledIsExactNoOp() {
        AdaptiveTeamBandit bandit = new AdaptiveTeamBandit(cfg(false, "thompson", 123L));
        double[] b = baseline();
        AdaptiveTeamBandit.Result r = bandit.prepare("m1", b, 480L, 0.2, false, false, false, true, -1);
        check(!r.free, "disabled must not be free");
        check("disabled".equals(r.freeReason), "disabled reason");
        check(r.bonuses.length == AdaptiveTeamBandit.ARM_COUNT, "bonus length");
        for (double v : r.bonuses) {
            check(v == 0.0, "disabled bonus must be zero");
        }
        for (int i = 0; i < b.length; i++) {
            check(r.adaptedScores[i] == b[i], "disabled adapted must equal baseline");
        }
        check(bandit.updates() == 0, "disabled updates");
        check(bandit.rngDraws() == 0, "disabled rng draws");
    }

    private static void testEligibilitySkips() {
        double[] b = baseline();
        AdaptiveTeamBandit emergency = new AdaptiveTeamBandit(cfg(true, "thompson", 7L));
        AdaptiveTeamBandit.Result r = emergency.prepare("m", b, 480L, 0.2, true, false, false, true, -1);
        check(!r.free && "emergency_override".equals(r.freeReason), "emergency skip");
        for (int i = 0; i < b.length; i++) {
            check(r.adaptedScores[i] == b[i], "emergency baseline unchanged");
        }
        AdaptiveTeamBandit pivot = new AdaptiveTeamBandit(cfg(true, "thompson", 7L));
        r = pivot.prepare("m", b, 480L, 0.2, false, true, false, true, -1);
        check(!r.free && "catastrophic_pivot_override".equals(r.freeReason), "pivot skip");
        check(emergency.rngDraws() == 0 && pivot.rngDraws() == 0, "skips must not consume rng");
        AdaptiveTeamBandit follower = new AdaptiveTeamBandit(cfg(true, "thompson", 7L));
        r = follower.prepare("m", b, 480L, 0.2, false, false, true, true, 1);
        check(!r.free && "shared_follower".equals(r.freeReason), "follower skip");
        check(follower.rngDraws() == 0, "follower must not consume rng");
    }

    private static void testFreeDecisionRewardAndStats() {
        AdaptiveTeamBandit bandit = new AdaptiveTeamBandit(cfg(true, "thompson", 12345L));
        double[] b = baseline();
        bandit.reset();
        AdaptiveTeamBandit.Result r1 = bandit.prepare("m1", b, 480L, 0.2, false, false, false, true, -1);
        check(r1.free && "free".equals(r1.freeReason), "first decision free");
        check(!r1.rewardApplied, "first decision has no reward");
        for (int i = 0; i < b.length; i++) {
            check(Math.abs(r1.bonuses[i]) <= 0.15 + 1e-12, "bonus clipped to scale");
            check(Math.abs(r1.adaptedScores[i] - (b[i] + r1.bonuses[i])) < 1e-12, "adapted=baseline+bonus");
        }
        check(bandit.updates() == 0, "no update before next decision");
        r1.chosenBaseline = "Team_Attack";
        r1.chosenAdaptive = "Team_Attack";
        bandit.completeDecision(r1, null, r1.chosenBaseline, r1.chosenAdaptive, "Team_Attack");
        AdaptiveTeamBandit.Result r2 = bandit.prepare("m1", b, 960L, 0.35, false, false, false, true, -1);
        check(r2.free, "second decision free");
        check(r2.rewardApplied, "second decision receives reward");
        check(Math.abs(r2.reward - 0.15) < 1e-12, "reward is phi delta");
        check(bandit.updates() == 1, "one update after reward");
        int attack = TeamDirective.indexOf("Team_Attack");
        check(bandit.armN(attack) == 1, "chosen arm updated");
        for (int i = 0; i < AdaptiveTeamBandit.ARM_COUNT; i++) {
            if (i != attack) {
                check(bandit.armN(i) == 0, "other arms not updated");
            }
        }
        check(bandit.armMean(attack) > 0.0, "positive reward raises chosen arm mean");
        check(Math.abs(bandit.cumulativeReward() - 0.15) < 1e-12, "cumulative reward");
    }

    private static void testFaultFallbackAndCircuitBreaker() {
        AdaptiveTeamBandit bandit = new AdaptiveTeamBandit(cfg(true, "thompson", 99L));
        double[] b = baseline();
        AdaptiveTeamBandit.Result r1 = bandit.prepare("m", b, 480L, 0.2, false, false, false, true, -1);
        r1.chosenAdaptive = "Team_Attack";
        bandit.completeDecision(r1, null, "Team_Attack", "Team_Attack", "Team_Attack");
        AdaptiveTeamBandit.Result fault = bandit.prepare("m", b, 960L, Double.NaN, false, false, false, true, -1);
        check(fault.fallback, "NaN phi must fall back");
        check(!fault.free, "fallback is not free");
        check(bandit.fallbacks() == 1, "fallback count");
        for (int i = 0; i < b.length; i++) {
            check(fault.adaptedScores[i] == b[i], "fallback uses baseline");
        }
        check(bandit.updates() == 0, "fault must not update");
        AdaptiveTeamBandit.Result recovered = bandit.prepare("m", b, 1440L, 0.25, false, false, false, true, -1);
        check(recovered.free && !recovered.rewardApplied, "recovery decision free without stale reward");
        check(bandit.consecutiveFaults() == 0, "successful free decision resets consecutive faults");
        AdaptiveTeamBandit breaker = new AdaptiveTeamBandit(cfg(true, "thompson", 99L));
        breaker.exceptionResult("m", b, 480L, 0.2, -1, true, "one");
        breaker.exceptionResult("m", b, 960L, 0.2, -1, true, "two");
        check(breaker.fallbacks() == 2, "two faults counted");
        check(breaker.isDisabledForMatch(), "two consecutive faults disable adaptation");
        AdaptiveTeamBandit.Result disabled = breaker.prepare("m", b, 1440L, 0.3, false, false, false, true, -1);
        check(!disabled.free && "disabled_after_faults".equals(disabled.freeReason), "disabled after faults");
        for (int i = 0; i < b.length; i++) {
            check(disabled.adaptedScores[i] == b[i], "disabled uses baseline");
        }
    }

    private static void testDeterminismAndReset() {
        CommanderConfig c = cfg(true, "thompson", 424242L);
        AdaptiveTeamBandit a = new AdaptiveTeamBandit(c);
        AdaptiveTeamBandit b = new AdaptiveTeamBandit(c);
        double[] base = baseline();
        AdaptiveTeamBandit.Result ra = a.prepare("m", base, 480L, 0.2, false, false, false, true, -1);
        AdaptiveTeamBandit.Result rb = b.prepare("m", base, 480L, 0.2, false, false, false, true, -1);
        for (int i = 0; i < AdaptiveTeamBandit.ARM_COUNT; i++) {
            check(Double.compare(ra.sampledScores[i], rb.sampledScores[i]) == 0, "same seed same samples");
        }
        a.reset();
        AdaptiveTeamBandit.Result ra2 = a.prepare("m", base, 480L, 0.2, false, false, false, true, -1);
        for (int i = 0; i < AdaptiveTeamBandit.ARM_COUNT; i++) {
            check(Double.compare(ra2.sampledScores[i], ra.sampledScores[i]) == 0, "reset restores same samples");
        }
        AdaptiveTeamBandit c2 = new AdaptiveTeamBandit(cfg(true, "thompson", 987654L));
        AdaptiveTeamBandit.Result rc = c2.prepare("m", base, 480L, 0.2, false, false, false, true, -1);
        boolean differs = false;
        for (int i = 0; i < AdaptiveTeamBandit.ARM_COUNT; i++) {
            if (Double.compare(rc.sampledScores[i], ra.sampledScores[i]) != 0) {
                differs = true;
            }
        }
        check(differs, "different match seed changes samples");
    }

    private static void testUcbAlgorithm() {
        AdaptiveTeamBandit bandit = new AdaptiveTeamBandit(cfg(true, "ucb", 5L));
        check("ucb".equals(bandit.algorithm()), "ucb selected");
        AdaptiveTeamBandit.Result r = bandit.prepare("m", baseline(), 480L, 0.2, false, false, false, true, -1);
        check(r.free, "ucb free");
        check(bandit.rngDraws() == 0, "ucb uses no rng");
        for (int i = 0; i < AdaptiveTeamBandit.ARM_COUNT; i++) {
            check(Math.abs(r.bonuses[i]) <= 0.15 + 1e-12, "ucb bonus clipped");
        }
    }

    private static void testTerminalSummary() throws Exception {
        Path dir = Path.of("dev-tests", "_adaptive_probe_tmp");
        if (Files.exists(dir)) {
            try (var walk = Files.walk(dir)) {
                walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                    try {
                        Files.delete(p);
                    } catch (Exception ignored) {
                    }
                });
            }
        }
        DecisionJournal journal = new DecisionJournal(dir.toString(), "probe");
        AdaptiveTeamBandit bandit = new AdaptiveTeamBandit(cfg(true, "thompson", 33L));
        double[] b = baseline();
        AdaptiveTeamBandit.Result r = bandit.prepare("probe-match", b, 480L, 0.2, false, false, false, true, -1);
        r.chosenBaseline = "Team_Attack";
        r.chosenAdaptive = "Team_Attack";
        bandit.completeDecision(r, journal, r.chosenBaseline, r.chosenAdaptive, "Team_Attack");
        bandit.finishMatch(null, true, false, journal);
        Path architectureFile = journal.architectureFile().toPath();
        journal.close();
        String content = Files.readString(architectureFile, StandardCharsets.UTF_8);
        check(content.contains("\"record\":\"adaptive\""), "adaptive decision logged");
        check(content.contains("\"record\":\"adaptive_summary\""), "adaptive summary logged");
        check(content.contains("\"terminalRewardApplied\":true"), "terminal reward applied");
        check(content.contains("\"outcome\":\"win\""), "terminal win logged");
        check(content.contains("\"matchId\":\"\""), "null observation summary has empty matchId");
        try (var walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.delete(p);
                } catch (Exception ignored) {
                }
            });
        }
    }
}
