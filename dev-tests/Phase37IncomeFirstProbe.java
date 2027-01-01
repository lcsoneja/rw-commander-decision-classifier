package rwcommander;

import io.github.rwx.mod.api.UnitAvailableAction;
import io.github.rwx.mod.api.UnitRuntimeRef;
import io.github.rwx.mod.api.UnitRuntimeState;
import io.github.rwx.mod.api.WorldPosition;
import rwcommander.engine.EconomyQuality;
import rwcommander.engine.ScoringConfig;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Phase 3.7 income-first emergency override probe.
 *
 * Verifies:
 *  - the flag is disabled by default (constant, shipped asset, summary/toJson);
 *  - flag=true + incomeRate<=0 + eligible income-producing EXPAND beats non-defense architecture hints;
 *  - an EXPAND that fails the normal construction reserve is NOT accepted and falls back to HOLD with a logged reason;
 *  - raw affordability is never bypassed;
 *  - base-under-attack DEFEND still outranks the emergency;
 *  - incomeRate > 0 does not trigger;
 *  - Layer 1 (Single AI Control) never runs the Layer 2 emergency;
 *  - journal/report/stats expose the new fields only when the feature is active.
 */
public final class Phase37IncomeFirstProbe {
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
        List<UnitAvailableAction> actions = new ArrayList<>();
        actions.add(action("p_farm", "placeBuilding", 500.0));
        s.own.add(unit(1L, "p_builder", true, false, actions));
        return s;
    }

    private static DecisionOption option(String id, String kind, double cost) {
        DecisionOption o = new DecisionOption();
        o.id = id;
        o.kind = kind;
        o.summary = id;
        o.cost = cost;
        Map<String, Double> c = new LinkedHashMap<>();
        c.put("credits", cost);
        o.resourceCost = c;
        return o;
    }

    private static List<DecisionOption> baseOptions(boolean defend, boolean produce, boolean hold) {
        List<DecisionOption> out = new ArrayList<>();
        DecisionOption expand = option(OptionGenerator.EXPAND, "BUILD", 500.0);
        Map<String, Double> reserve = new LinkedHashMap<>();
        reserve.put("credits", 750.0);
        expand.reserveCost = reserve;
        out.add(expand);
        if (defend) out.add(option(OptionGenerator.DEFEND, "DEFEND", 0.0));
        if (produce) out.add(option(OptionGenerator.PRODUCE, "CUSTOM_ACTION", 100.0));
        if (hold) out.add(option(OptionGenerator.HOLD, "HOLD", 0.0));
        return out;
    }

    private static DecisionEngine.Job run(ObservationSnapshot snap, List<DecisionOption> layer1,
                                           List<DecisionOption> layer2, boolean underAttack,
                                           String focusHint, String layer1Hint) {
        DecisionEngine engine = new DecisionEngine();
        EconomyQuality.Assessment econ = EconomyQuality.assess(snap, underAttack);
        return engine.startLayered(snap, layer1, layer2, underAttack, focusHint, layer1Hint, econ);
    }

    private static ScoringConfig enabledConfig() {
        ScoringConfig c = new ScoringConfig();
        c.economyIncomeFirstEmergency = true;
        return c;
    }

    private static void probeDefaults() {
        System.out.println("== 1. Flag defaults and configuration parsing ==");
        ScoringConfig defaults = new ScoringConfig();
        check("library default incomeFirstEmergency is false", !defaults.economyIncomeFirstEmergency);
        check("default summary omits the enabled marker and toJson reports false",
                !defaults.summary().contains("economyIncomeFirstEmergency=true")
                        && defaults.toJson().contains("\"incomeFirstEmergency\":false"));
        try {
            File asset = new File("rw-commander-mod/assets/rwcommander-scoring.properties");
            System.setProperty(ScoringConfig.CONFIG_SYS_PROP, asset.getAbsolutePath());
            ScoringConfig shipped = ScoringConfig.reload();
            check("shipped scoring asset keeps economy.incomeFirstEmergency=false",
                    !shipped.economyIncomeFirstEmergency
                            && near(shipped.economyBuildReserveFactor, 1.0, 1e-12)
                            && near(shipped.economyMinQuality, 0.20, 1e-12));
            File on = new File("rw-commander-mod/build/phase37-on.properties");
            on.getParentFile().mkdirs();
            Files.write(on.toPath(), ("economy.incomeFirstEmergency=true\n").getBytes(StandardCharsets.UTF_8));
            System.setProperty(ScoringConfig.CONFIG_SYS_PROP, on.getAbsolutePath());
            ScoringConfig enabled = ScoringConfig.reload();
            check("scoring properties file enables economy.incomeFirstEmergency",
                    enabled.economyIncomeFirstEmergency
                            && enabled.summary().contains("economyIncomeFirstEmergency=true")
                            && enabled.toJson().contains("\"incomeFirstEmergency\":true"));
            File off = new File("rw-commander-mod/build/phase37-off.properties");
            Files.write(off.toPath(), ("economy.incomeFirstEmergency=false\n").getBytes(StandardCharsets.UTF_8));
            System.setProperty(ScoringConfig.CONFIG_SYS_PROP, off.getAbsolutePath());
            ScoringConfig disabled = ScoringConfig.reload();
            check("scoring properties file disables economy.incomeFirstEmergency",
                    !disabled.economyIncomeFirstEmergency
                            && !disabled.summary().contains("economyIncomeFirstEmergency=true"));
        } catch (Exception e) {
            check("scoring config test ran: " + e, false);
        } finally {
            System.clearProperty(ScoringConfig.CONFIG_SYS_PROP);
            ScoringConfig.setForTests(new ScoringConfig());
        }
    }

    private static void probeTriggerAndPrecedence() {
        System.out.println("== 2. Trigger, precedence and guardrails ==");
        try {
            ScoringConfig.setForTests(enabledConfig());
            ObservationSnapshot healthy = snapshot(1300.0, false);
            EconomyQuality.Assessment econ = EconomyQuality.assess(healthy, false);
            check("fixture: incomeRate=0, quality=1, spendable 550 covers cost 500 under reserve 750",
                    near(econ.incomeRate, 0.0, 1e-12) && econ.allowRequests()
                            && near(econ.constructionReserve, 750.0, 1e-9)
                            && near(econ.spendable, 550.0, 1e-9));

            DecisionEngine.Job on = run(healthy, new ArrayList<DecisionOption>(),
                    baseOptions(false, true, true), false, OptionGenerator.PRODUCE, "");
            check("flag=true zero income + eligible EXPAND overrides non-defense PRODUCE hint",
                    OptionGenerator.EXPAND.equals(on.outcome.chosenId)
                            && on.outcome.incomeFirstEmergency
                            && DecisionEngine.AUTHORITY_EMERGENCY.equals(on.outcome.authority)
                            && "emergency".equals(on.outcome.mode)
                            && on.outcome.incomeFirstFallbackReason.isEmpty());

            ScoringConfig.setForTests(new ScoringConfig());
            DecisionEngine.Job off = run(healthy, new ArrayList<DecisionOption>(),
                    baseOptions(false, true, true), false, OptionGenerator.PRODUCE, "");
            check("flag=false keeps prior authority (PRODUCE hint) and emits no income-first evidence",
                    OptionGenerator.PRODUCE.equals(off.outcome.chosenId)
                            && !off.outcome.incomeFirstEmergency
                            && off.outcome.incomeFirstFallbackReason.isEmpty());

            ScoringConfig.setForTests(enabledConfig());
            ObservationSnapshot reserveBlocked = snapshot(1200.0, false);
            DecisionEngine.Job blocked = run(reserveBlocked, new ArrayList<DecisionOption>(),
                    baseOptions(false, true, true), false, OptionGenerator.PRODUCE, "");
            check("EXPAND failing the normal construction reserve is NOT accepted; falls back to HOLD with reason",
                    OptionGenerator.HOLD.equals(blocked.outcome.chosenId)
                            && !blocked.outcome.incomeFirstEmergency
                            && blocked.outcome.incomeFirstFallbackReason.contains("no eligible income-producing expand")
                            && !DecisionEngine.AUTHORITY_EMERGENCY.equals(blocked.outcome.authority));

            ObservationSnapshot poor = snapshot(300.0, false);
            DecisionEngine.Job unaffordable = run(poor, new ArrayList<DecisionOption>(),
                    baseOptions(false, true, true), false, OptionGenerator.PRODUCE, "");
            check("raw affordability guardrail: no order chosen when the commander cannot afford it",
                    OptionGenerator.HOLD.equals(unaffordable.outcome.chosenId)
                            && !unaffordable.outcome.incomeFirstEmergency
                            && unaffordable.outcome.incomeFirstFallbackReason.contains("no eligible"));

            ObservationSnapshot underAttack = snapshot(1300.0, true);
            DecisionEngine.Job defend = run(underAttack, new ArrayList<DecisionOption>(),
                    baseOptions(true, true, true), true, OptionGenerator.PRODUCE, "");
            check("base-under-attack DEFEND still outranks the income-first emergency",
                    OptionGenerator.DEFEND.equals(defend.outcome.chosenId)
                            && !defend.outcome.incomeFirstEmergency
                            && defend.outcome.incomeFirstDefendPriority
                            && DecisionEngine.AUTHORITY_EMERGENCY.equals(defend.outcome.authority));

            DecisionEngine.Job noDefend = run(underAttack, new ArrayList<DecisionOption>(),
                    baseOptions(false, true, true), true, OptionGenerator.PRODUCE, "");
            check("under attack without legal DEFEND, eligible income-first EXPAND is accepted",
                    OptionGenerator.EXPAND.equals(noDefend.outcome.chosenId)
                            && noDefend.outcome.incomeFirstEmergency);

            ObservationSnapshot income = snapshot(1300.0, false);
            income.production.put("credits", 5.0);
            DecisionEngine.Job hasIncome = run(income, new ArrayList<DecisionOption>(),
                    baseOptions(false, true, true), false, OptionGenerator.PRODUCE, "");
            check("incomeRate > 0 does not trigger the emergency",
                    OptionGenerator.PRODUCE.equals(hasIncome.outcome.chosenId)
                            && !hasIncome.outcome.incomeFirstEmergency
                            && hasIncome.outcome.incomeFirstFallbackReason.isEmpty());

            // Layer 1 never uses the Layer 2 income-first emergency even if an EXPAND option is present.
            List<DecisionOption> l1 = new ArrayList<>();
            l1.add(option(OptionGenerator.EXPAND, "BUILD", 500.0));
            l1.add(option(Layer1Controller.HOLD, "HOLD", 0.0));
            DecisionEngine.Job layered = run(healthy, l1,
                    baseOptions(false, true, true), false, OptionGenerator.PRODUCE, OptionGenerator.PRODUCE);
            check("Layer 1 (Single AI Control) outcome is not changed by the Layer 2 emergency",
                    !layered.layer1Outcome.incomeFirstEmergency
                            && layered.layer1Outcome.incomeFirstFallbackReason.isEmpty());
        } finally {
            System.clearProperty(ScoringConfig.CONFIG_SYS_PROP);
            ScoringConfig.setForTests(new ScoringConfig());
        }
    }

    private static void probeJournalReportAndStats() throws Exception {
        System.out.println("== 3. Journal, report and stats exposure ==");
        try {
            ScoringConfig.setForTests(enabledConfig());
            ObservationSnapshot healthy = snapshot(1300.0, false);
            List<DecisionOption> options = baseOptions(false, true, true);
            DecisionEngine.Job job = run(healthy, new ArrayList<DecisionOption>(), options,
                    false, OptionGenerator.PRODUCE, "");
            DecisionJournal.Outcome out = job.outcome;
            MatchStats stats = new MatchStats("probe37");
            stats.recordIncomeFirst(out);
            check("stats count an accepted emergency",
                    stats.incomeFirstTriggerDecisions == 1 && stats.incomeFirstEmergencyDecisions == 1
                            && stats.incomeFirstFallbackDecisions == 0
                            && stats.incomeFirstDefendPriorityDecisions == 0);

            File logDir = new File("rw-commander-mod/build/phase37-probe-logs");
            if (logDir.exists()) {
                File[] old = logDir.listFiles();
                if (old != null) for (File f : old) f.delete();
            }
            DecisionJournal journal = new DecisionJournal(logDir.getPath(), "probe37");
            out.economyJson = EconomyQuality.assess(healthy, false).toJson();
            try {
                journal.append(healthy, options, out, Collections.<DecisionOption>emptyList(), null,
                        new CommanderConfig());
                String json = new String(Files.readAllBytes(journal.file().toPath()), StandardCharsets.UTF_8);
                check("journal records incomeFirstEmergency=true and the option flag",
                        json.contains("\"incomeFirstEmergency\":true")
                                && json.contains("\"incomeFirstFallbackReason\":\"\""));
            } finally {
                journal.close();
            }

            // Fallback outcome: reported and counted as fallback, never as accepted emergency.
            ObservationSnapshot blockedSnap = snapshot(1200.0, false);
            DecisionEngine.Job blocked = run(blockedSnap, new ArrayList<DecisionOption>(),
                    baseOptions(false, true, true), false, OptionGenerator.PRODUCE, "");
            stats.recordIncomeFirst(blocked.outcome);
            check("stats count a fallback separately from accepted emergencies",
                    stats.incomeFirstTriggerDecisions == 2 && stats.incomeFirstEmergencyDecisions == 1
                            && stats.incomeFirstFallbackDecisions == 1);

            // Defend priority count.
            ObservationSnapshot underAttack = snapshot(1300.0, true);
            DecisionEngine.Job defend = run(underAttack, new ArrayList<DecisionOption>(),
                    baseOptions(true, true, true), true, OptionGenerator.PRODUCE, "");
            stats.recordIncomeFirst(defend.outcome);
            check("stats count a defend-priority outcome",
                    stats.incomeFirstTriggerDecisions == 3
                            && stats.incomeFirstDefendPriorityDecisions == 1
                            && stats.incomeFirstEmergencyDecisions == 1);

            MatchStats reportStats = new MatchStats("probe37report");
            reportStats.recordEconomy(EconomyQuality.assess(healthy, false), options);
            reportStats.recordIncomeFirst(out);
            reportStats.recordIncomeFirst(blocked.outcome);
            File report = PerformanceReport.write(logDir.getPath(), "probe37report", reportStats,
                    healthy, new CommanderConfig(), null, null, false);
            String text = new String(Files.readAllBytes(report.toPath()), StandardCharsets.UTF_8);
            check("performance report exposes income-first counters and policy flag when enabled",
                    text.contains("income-first emergency triggers: 2")
                            && text.contains("income-first emergency accepted: 1")
                            && text.contains("income-first fallbacks: 1")
                            && text.contains("economyIncomeFirstEmergency=true"));

            // Flag off: no income-first lines in journal/report (baseline equivalence).
            ScoringConfig.setForTests(new ScoringConfig());
            ObservationSnapshot offSnap = snapshot(1300.0, false);
            DecisionEngine.Job offJob = run(offSnap, new ArrayList<DecisionOption>(),
                    baseOptions(false, true, true), false, OptionGenerator.PRODUCE, "");
            DecisionJournal offJournal = new DecisionJournal(logDir.getPath(), "probe37off");
            try {
                offJournal.append(offSnap, baseOptions(false, true, true), offJob.outcome,
                        Collections.<DecisionOption>emptyList(), null, new CommanderConfig());
                String offJson = new String(Files.readAllBytes(offJournal.file().toPath()),
                        StandardCharsets.UTF_8);
                check("flag=false journal contains no income-first fields",
                        !offJson.contains("incomeFirst"));
            } finally {
                offJournal.close();
            }
            MatchStats offStats = new MatchStats("probe37offreport");
            offStats.recordEconomy(EconomyQuality.assess(offSnap, false), options);
            offStats.recordIncomeFirst(offJob.outcome);
            File offReport = PerformanceReport.write(logDir.getPath(), "probe37offreport", offStats,
                    offSnap, new CommanderConfig(), null, null, false);
            String offText = new String(Files.readAllBytes(offReport.toPath()), StandardCharsets.UTF_8);
            check("flag=false report contains no income-first counters or policy marker",
                    !offText.contains("income-first") && !offText.contains("economyIncomeFirstEmergency="));
        } finally {
            System.clearProperty(ScoringConfig.CONFIG_SYS_PROP);
            ScoringConfig.setForTests(new ScoringConfig());
        }
    }

    public static void main(String[] args) throws Exception {
        try {
            probeDefaults();
            probeTriggerAndPrecedence();
            probeJournalReportAndStats();
        } finally {
            System.clearProperty(ScoringConfig.CONFIG_SYS_PROP);
            ScoringConfig.setForTests(new ScoringConfig());
        }
        System.out.println("RESULT: passed=" + passed + " failed=" + failed);
        if (failed > 0) System.exit(1);
    }
}
