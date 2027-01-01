package rwcommander;

import io.github.rwx.mod.api.UnitAvailableAction;
import io.github.rwx.mod.api.UnitRuntimeRef;
import io.github.rwx.mod.api.UnitRuntimeState;
import io.github.rwx.mod.api.WorldPosition;
import rwcommander.engine.EconomyQuality;
import rwcommander.engine.ScoringConfig;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Deterministic frozen-vs-candidate equivalence probe for flag=false.
 *
 * Compiled against the frozen jar and executed twice (once with the frozen jar on the
 * classpath, once with the candidate jar). The same fixed snapshots and option lists are
 * fed to DecisionEngine; the printed outcome lines must be byte-identical.
 */
public final class Phase37EquivalenceProbe {
    private static UnitAvailableAction action(String typeId, String actionType, double cost) {
        Map<String, Object> props = new HashMap<>();
        props.put("cost.credits", cost);
        return new UnitAvailableAction("act-" + typeId, "Act", actionType, typeId,
                false, 0, true, false, false, null, 0, 0f, props);
    }

    private static UnitRuntimeState unit(long id, String type, boolean builder,
                                          List<UnitAvailableAction> actions) {
        UnitRuntimeRef ref = new UnitRuntimeRef(id, type, 1);
        WorldPosition pos = new WorldPosition(100f, 100f, 0f);
        return new UnitRuntimeState(ref, pos, 0f, type, 1000f, 1000f, 0f, 0f,
                0f, 0f, 0f, 1f, 12f,
                false, true, true, false, false, false,
                false, true, true, false, builder, false, null,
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
            s.visibleEnemies.add(unit(99L, "p_raider", false, new ArrayList<UnitAvailableAction>()));
        }
        List<UnitAvailableAction> actions = new ArrayList<>();
        actions.add(action("p_farm", "placeBuilding", 500.0));
        s.own.add(unit(1L, "p_builder", true, actions));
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

    private static List<DecisionOption> options(boolean defend, boolean produce, boolean hold) {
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

    private static void run(String scenario, ObservationSnapshot snap, List<DecisionOption> layer1,
                             List<DecisionOption> layer2, boolean underAttack,
                             String focusHint, String layer1Hint) {
        DecisionEngine engine = new DecisionEngine();
        DecisionEngine.Job job = engine.startLayered(snap, layer1, layer2, underAttack,
                focusHint, layer1Hint);
        DecisionJournal.Outcome o = job.outcome;
        DecisionJournal.Outcome l1 = job.layer1Outcome;
        System.out.println(scenario
                + "|chosen=" + o.chosenId
                + "|executed=" + o.executedId
                + "|authority=" + o.authority
                + "|reason=" + o.authorityReason
                + "|mode=" + o.mode
                + "|fallback=" + o.fallbackReason
                + "|holdReason=" + o.holdReason
                + "|utility=" + String.format(java.util.Locale.ROOT, "%.4f", o.utilityScore)
                + "|legal=" + o.legalOptions
                + "|rules=" + o.rulesChoice
                + "|evidence=" + o.evidence
                + "|l1chosen=" + (l1 == null ? "" : l1.chosenId)
                + "|l1authority=" + (l1 == null ? "" : l1.authority));
    }

    public static void main(String[] args) {
        ScoringConfig.setForTests(null);
        System.clearProperty(ScoringConfig.CONFIG_SYS_PROP);
        ScoringConfig cfg = ScoringConfig.reload();
        System.out.println("policy=" + cfg.summary());

        run("zero-income-reserve-ok", snapshot(1300.0, false),
                new ArrayList<DecisionOption>(), options(false, true, true),
                false, OptionGenerator.PRODUCE, "");
        run("zero-income-reserve-blocked", snapshot(1200.0, false),
                new ArrayList<DecisionOption>(), options(false, true, true),
                false, OptionGenerator.PRODUCE, "");
        run("zero-income-raw-unaffordable", snapshot(300.0, false),
                new ArrayList<DecisionOption>(), options(false, true, true),
                false, OptionGenerator.PRODUCE, "");
        ObservationSnapshot underAttack = snapshot(1300.0, true);
        run("under-attack-with-defend", underAttack,
                new ArrayList<DecisionOption>(), options(true, true, true),
                true, OptionGenerator.PRODUCE, "");
        run("under-attack-no-defend", underAttack,
                new ArrayList<DecisionOption>(), options(false, true, true),
                true, OptionGenerator.PRODUCE, "");

        ObservationSnapshot income = snapshot(1300.0, false);
        income.production.put("credits", 5.0);
        run("positive-income", income,
                new ArrayList<DecisionOption>(), options(false, true, true),
                false, OptionGenerator.PRODUCE, "");

        List<DecisionOption> l1 = new ArrayList<>();
        l1.add(option(OptionGenerator.EXPAND, "BUILD", 500.0));
        l1.add(option(Layer1Controller.HOLD, "HOLD", 0.0));
        run("layer1-present", snapshot(1300.0, false), l1, options(false, true, true),
                false, OptionGenerator.PRODUCE, OptionGenerator.PRODUCE);
    }
}
