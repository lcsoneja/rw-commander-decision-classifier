package rwcommander;

import java.util.ArrayList;
import java.util.List;

/** Headless probe: local focus architecture is the authoritative order source; emergency priority is hard. */
public final class CommandAuthorityProbe {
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

    private static DecisionOption option(String id) {
        DecisionOption o = new DecisionOption();
        o.id = id;
        o.kind = "HOLD".equals(id) ? "HOLD" : "CUSTOM_ACTION";
        o.summary = id;
        o.feasible = true;
        return o;
    }

    private static List<DecisionOption> options(String... ids) {
        List<DecisionOption> list = new ArrayList<>();
        for (String id : ids) list.add(option(id));
        return list;
    }

    private static ObservationSnapshot snapshot() {
        ObservationSnapshot snap = new ObservationSnapshot();
        snap.tick = 480;
        snap.matchId = "authority-probe";
        snap.summaryText = "headless probe";
        return snap;
    }

    public static void main(String[] args) throws Exception {
        System.out.println("== 1. Architecture authority resolution ==");
        {
            List<DecisionOption> l2 = options(OptionGenerator.ATTACK, OptionGenerator.PRODUCE,
                    OptionGenerator.DEFEND, OptionGenerator.HOLD);
            DecisionEngine.AuthorityChoice a = DecisionEngine.resolveAuthority(
                    l2, OptionGenerator.PRODUCE, false, DecisionJournal.LAYER_2);
            check("legal architecture hint is authoritative",
                    a != null && DecisionEngine.AUTHORITY_ARCHITECTURE.equals(a.authority)
                            && OptionGenerator.PRODUCE.equals(a.optionId));
            DecisionEngine.AuthorityChoice infeasible = DecisionEngine.resolveAuthority(l2, OptionGenerator.EXPAND,
                    false, DecisionJournal.LAYER_2);
            check("infeasible architecture hint deterministically aligns to a legal option",
                    infeasible != null
                            && DecisionEngine.AUTHORITY_ARCHITECTURE.equals(infeasible.authority)
                            && OptionGenerator.PRODUCE.equals(infeasible.optionId)
                            && infeasible.reason.contains("infeasible"));

            DecisionEngine.AuthorityChoice em = DecisionEngine.resolveAuthority(
                    l2, OptionGenerator.PRODUCE, true, DecisionJournal.LAYER_2);
            check("base-under-attack emergency overrides a legal non-defend hint",
                    em != null && DecisionEngine.AUTHORITY_EMERGENCY.equals(em.authority)
                            && OptionGenerator.DEFEND.equals(em.optionId)
                            && em.reason.contains("overridden"));

            List<DecisionOption> noDefend = options(OptionGenerator.PRODUCE, OptionGenerator.HOLD);
            DecisionEngine.AuthorityChoice em2 = DecisionEngine.resolveAuthority(
                    noDefend, OptionGenerator.HOLD, true, DecisionJournal.LAYER_2);
            check("emergency falls to produce when defend is infeasible, never hold while a command is legal",
                    em2 != null && DecisionEngine.AUTHORITY_EMERGENCY.equals(em2.authority)
                            && OptionGenerator.PRODUCE.equals(em2.optionId));

            List<DecisionOption> l1 = options(Layer1Controller.HOLD, Layer1Controller.DEFEND,
                    Layer1Controller.ENGAGE);
            DecisionEngine.AuthorityChoice em3 = DecisionEngine.resolveAuthority(
                    l1, Layer1Controller.HOLD, true, DecisionJournal.LAYER_1);
            check("Layer-1 emergency forces L1_DEFEND over L1_HOLD",
                    em3 != null && DecisionEngine.AUTHORITY_EMERGENCY.equals(em3.authority)
                            && Layer1Controller.DEFEND.equals(em3.optionId));

            List<DecisionOption> l1NoDefend = options(Layer1Controller.HOLD, Layer1Controller.ENGAGE);
            DecisionEngine.AuthorityChoice em4 = DecisionEngine.resolveAuthority(
                    l1NoDefend, Layer1Controller.HOLD, true, DecisionJournal.LAYER_1);
            check("Layer-1 emergency falls to a non-HOLD action when defend is infeasible",
                    em4 != null && DecisionEngine.AUTHORITY_EMERGENCY.equals(em4.authority)
                            && Layer1Controller.ENGAGE.equals(em4.optionId));
        }

        System.out.println("== 2. Local architecture execution path (synchronous, deterministic) ==");
        {
            DecisionEngine engine = new DecisionEngine();
            List<DecisionOption> l2 = options(OptionGenerator.ATTACK, OptionGenerator.PRODUCE,
                    OptionGenerator.DEFEND, OptionGenerator.HOLD);
            List<DecisionOption> l1 = options(Layer1Controller.HOLD, Layer1Controller.DEFEND,
                    Layer1Controller.ENGAGE, Layer1Controller.SCOUT);

            DecisionEngine.Job job = engine.startLayered(snapshot(), l1, l2, false,
                    OptionGenerator.PRODUCE, Layer1Controller.ENGAGE);
            DecisionJournal.Outcome l2out = job.outcome;
            DecisionJournal.Outcome l1out = job.layer1Outcome;
            check("L2 chose the architecture hint",
                    OptionGenerator.PRODUCE.equals(l2out.chosenId)
                            && DecisionEngine.AUTHORITY_ARCHITECTURE.equals(l2out.authority)
                            && "architecture".equals(l2out.mode));
            check("L1 chose the architecture hint",
                    l1out != null && Layer1Controller.ENGAGE.equals(l1out.chosenId)
                            && DecisionEngine.AUTHORITY_ARCHITECTURE.equals(l1out.authority)
                            && "architecture".equals(l1out.mode));

            DecisionEngine.Job emergency = engine.startLayered(snapshot(), l1, l2, true,
                    OptionGenerator.PRODUCE, Layer1Controller.HOLD);
            DecisionJournal.Outcome el2 = emergency.outcome;
            DecisionJournal.Outcome el1 = emergency.layer1Outcome;
            check("L2 emergency forces defend",
                    OptionGenerator.DEFEND.equals(el2.chosenId)
                            && DecisionEngine.AUTHORITY_EMERGENCY.equals(el2.authority)
                            && "emergency".equals(el2.mode));
            check("L1 emergency forces L1_DEFEND",
                    el1 != null && Layer1Controller.DEFEND.equals(el1.chosenId)
                            && DecisionEngine.AUTHORITY_EMERGENCY.equals(el1.authority)
                            && "emergency".equals(el1.mode));

            check("decision engine exposes no NLI/classifier API",
                    DecisionEngine.class.getDeclaredMethod("startLayered",
                            ObservationSnapshot.class, List.class, List.class, boolean.class,
                            String.class, String.class) != null
                            && hasNoMethod(DecisionEngine.class, "setClassifier")
                            && hasNoMethod(DecisionEngine.class, "timeoutOutcome")
                            && classMissing("rwcommander.OnnxNliClassifier")
                            && classMissing("rwcommander.WordPieceTokenizer")
                            && classMissing("rwcommander.ModelLoader"));
        }

        System.out.println("== 3. Missing architecture hint falls back to deterministic rules ==");
        {
            DecisionEngine engine = new DecisionEngine();
            List<DecisionOption> l2 = options(OptionGenerator.ATTACK, OptionGenerator.PRODUCE,
                    OptionGenerator.DEFEND, OptionGenerator.HOLD);
            List<DecisionOption> l1 = options(Layer1Controller.HOLD, Layer1Controller.DEFEND,
                    Layer1Controller.ENGAGE);
            DecisionEngine.Job noHint = engine.startLayered(snapshot(), l1, l2, false, "", "");
            DecisionJournal.Outcome fallback = noHint.outcome;
            check("missing architecture hint falls back to rules and records it",
                    DecisionEngine.AUTHORITY_RULES.equals(fallback.authority)
                            && "rules".equals(fallback.mode)
                            && OptionGenerator.DEFEND.equals(fallback.chosenId));
            check("Layer 1 without hint also falls back to rules",
                    noHint.layer1Outcome != null
                            && DecisionEngine.AUTHORITY_RULES.equals(noHint.layer1Outcome.authority)
                            && Layer1Controller.DEFEND.equals(noHint.layer1Outcome.chosenId));
        }

        System.out.println("RESULT: " + passed + "/" + (passed + failed) + " checks passed");
        if (failed > 0) System.exit(1);
    }

    private static boolean hasNoMethod(Class<?> type, String name) {
        for (java.lang.reflect.Method m : type.getDeclaredMethods()) {
            if (m.getName().equals(name)) return false;
        }
        return true;
    }

    private static boolean classMissing(String name) {
        try {
            Class.forName(name);
            return false;
        } catch (ClassNotFoundException e) {
            return true;
        }
    }
}
