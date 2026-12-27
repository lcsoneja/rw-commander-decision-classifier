package rwcommander;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Headless probe: Utility-AI + CommanderArchitecture is the authoritative order source; emergency priority is hard. */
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
        o.hypothesis = "The commander should choose " + id + ".";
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
        Path root = Paths.get(args.length > 0 ? args[0] : ".");
        Path model = root.resolve("rw-commander-mod/models/mobilebert-mnli/model_quantized.onnx");
        Path vocab = root.resolve("rw-commander-mod/models/mobilebert-mnli/vocab.txt");
        byte[] modelBytes = Files.readAllBytes(model);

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
            check("infeasible architecture hint deterministically aligns to a legal option, never NLI",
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

        System.out.println("== 2. ONNX execution path obeys architecture authority ==");
        OnnxNliClassifier classifier = OnnxNliClassifier.load(modelBytes,
                Files.newInputStream(vocab), 2);
        try {
            CommanderConfig cfg = new CommanderConfig();
            cfg.useClassifier = true;
            cfg.tickIntervalTicks = 480;
            cfg.inferenceTimeoutMs = 5000;
            DecisionEngine engine = new DecisionEngine(cfg);
            engine.setClassifier(classifier, "probe", modelBytes.length);
            try {
                List<DecisionOption> l2 = options(OptionGenerator.ATTACK, OptionGenerator.PRODUCE,
                        OptionGenerator.DEFEND, OptionGenerator.HOLD);
                List<DecisionOption> l1 = options(Layer1Controller.HOLD, Layer1Controller.DEFEND,
                        Layer1Controller.ENGAGE, Layer1Controller.SCOUT);

                DecisionEngine.Job job = engine.startLayered(snapshot(), l1, l2, false,
                        OptionGenerator.PRODUCE, Layer1Controller.ENGAGE);
                DecisionJournal.Outcome l2out = job.future.get();
                DecisionJournal.Outcome l1out = job.layer1Outcome;
                check("ONNX L2 chose the architecture hint",
                        OptionGenerator.PRODUCE.equals(l2out.chosenId)
                                && DecisionEngine.AUTHORITY_ARCHITECTURE.equals(l2out.authority));
                check("ONNX L1 chose the architecture hint",
                        l1out != null && Layer1Controller.ENGAGE.equals(l1out.chosenId)
                                && DecisionEngine.AUTHORITY_ARCHITECTURE.equals(l1out.authority));
                check("ONNX path still records NLI advisory",
                        !l2out.nliChoice.isEmpty() && !l1out.nliChoice.isEmpty());

                DecisionEngine.Job emergency = engine.startLayered(snapshot(), l1, l2, true,
                        OptionGenerator.PRODUCE, Layer1Controller.HOLD);
                DecisionJournal.Outcome el2 = emergency.future.get();
                DecisionJournal.Outcome el1 = emergency.layer1Outcome;
                check("ONNX L2 emergency forces defend",
                        OptionGenerator.DEFEND.equals(el2.chosenId)
                                && DecisionEngine.AUTHORITY_EMERGENCY.equals(el2.authority));
                check("ONNX L1 emergency forces L1_DEFEND",
                        el1 != null && Layer1Controller.DEFEND.equals(el1.chosenId)
                                && DecisionEngine.AUTHORITY_EMERGENCY.equals(el1.authority));

                DecisionJournal.Outcome timeout = engine.timeoutOutcome(
                        engine.startLayered(snapshot(), l1, l2, true,
                                OptionGenerator.HOLD, Layer1Controller.HOLD),
                        OptionGenerator.HOLD);
                check("timeout path still applies emergency priority",
                        OptionGenerator.DEFEND.equals(timeout.chosenId)
                                && DecisionEngine.AUTHORITY_EMERGENCY.equals(timeout.authority)
                                && timeout.fallbackReason.contains("inference timeout"));
            } finally {
                engine.shutdown();
            }
        } finally {
            classifier.close();
        }

        System.out.println("== 3. Rules-only path (NLI disabled) still obeys architecture ==");
        {
            CommanderConfig cfg = new CommanderConfig();
            cfg.useClassifier = false;
            cfg.tickIntervalTicks = 480;
            DecisionEngine engine = new DecisionEngine(cfg);
            try {
                List<DecisionOption> l2 = options(OptionGenerator.ATTACK, OptionGenerator.PRODUCE,
                        OptionGenerator.DEFEND, OptionGenerator.HOLD);
                List<DecisionOption> l1 = options(Layer1Controller.HOLD, Layer1Controller.DEFEND,
                        Layer1Controller.ENGAGE);
                DecisionEngine.Job job = engine.startLayered(snapshot(), l1, l2, false,
                        OptionGenerator.PRODUCE, Layer1Controller.ENGAGE);
                DecisionJournal.Outcome l2out = job.future.get();
                DecisionJournal.Outcome l1out = job.layer1Outcome;
                check("rules-only L2 still chooses the architecture hint",
                        "rules-only".equals(l2out.mode)
                                && OptionGenerator.PRODUCE.equals(l2out.chosenId)
                                && DecisionEngine.AUTHORITY_ARCHITECTURE.equals(l2out.authority));
                check("rules-only L1 still chooses the architecture hint",
                        l1out != null && Layer1Controller.ENGAGE.equals(l1out.chosenId)
                                && DecisionEngine.AUTHORITY_ARCHITECTURE.equals(l1out.authority));

                DecisionEngine.Job noHint = engine.startLayered(snapshot(), l1, l2, false, "", "");
                DecisionJournal.Outcome fallback = noHint.future.get();
                check("missing architecture hint falls back to rules and records it",
                        DecisionEngine.AUTHORITY_RULES.equals(fallback.authority)
                                && OptionGenerator.DEFEND.equals(fallback.chosenId));
            } finally {
                engine.shutdown();
            }
        }

        System.out.println("RESULT: " + passed + "/" + (passed + failed) + " checks passed");
        if (failed > 0) System.exit(1);
    }
}
