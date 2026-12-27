import ai.onnxruntime.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;

public class NliProbe {
    static Map<String, Integer> vocab = new HashMap<>();
    public static void main(String[] args) throws Exception {
        Path dir = Paths.get(args[0]);
        int idx = 0;
        for (String line : Files.readAllLines(dir.resolve("vocab.txt"))) vocab.put(line, idx++);
        OrtEnvironment env = OrtEnvironment.getEnvironment();
        OrtSession.SessionOptions opts = new OrtSession.SessionOptions();
        opts.setIntraOpNumThreads(2);
        long t0 = System.nanoTime();
        OrtSession session = env.createSession(Files.readAllBytes(dir.resolve("model_quantized.onnx")), opts);
        System.out.println("loaded in " + (System.nanoTime()-t0)/1_000_000 + " ms; inputs=" + session.getInputNames() + " outputs=" + session.getOutputNames());
        String[][] cases = {
            {"The commander has 700 credits. One builder is alive. An unclaimed resource pool is 120 pixels from the base. A visible enemy tank is 900 pixels away from the base.",
             "the commander should expand by building an extractor at the unclaimed resource pool"},
            {"The commander has 700 credits. One builder is alive. An unclaimed resource pool is 120 pixels from the base. A visible enemy tank is 900 pixels away from the base.",
             "the commander should defend the base from the enemy tank"},
            {"The commander has 700 credits. One builder is alive. An unclaimed resource pool is 120 pixels from the base. A visible enemy tank is 900 pixels away from the base.",
             "the commander should hold and keep the current plan"},
            {"Three visible enemy helicopters are attacking the base. The commander has two tanks and 800 credits.",
             "the commander should produce anti-air units to counter the enemy helicopters"},
            {"Three visible enemy helicopters are attacking the base. The commander has two tanks and 800 credits.",
             "the commander should expand to a resource pool"}
        };
        for (String[] c : cases) {
            long t = System.nanoTime();
            float[] p = infer(env, session, c[0], c[1]);
            long ms = (System.nanoTime()-t)/1_000_000;
            System.out.printf("ent=%.4f neutral=%.4f contra=%.4f (%d ms, %d tokens) | %s%n", p[0], p[1], p[2], ms, tokenCount, c[1]);
            c[1] = c[1];
        }
    }
    static int tokenCount;
    static float[] infer(OrtEnvironment env, OrtSession session, String premise, String hypothesis) throws Exception {
        List<String> p = wordpiece(premise), h = wordpiece(hypothesis);
        int maxLen = 512;
        List<Integer> ids = new ArrayList<>(), types = new ArrayList<>();
        ids.add(101); types.add(0);
        for (String t : p) { ids.add(vocab.getOrDefault(t, 100)); types.add(0); }
        ids.add(102); types.add(0);
        for (String t : h) { ids.add(vocab.getOrDefault(t, 100)); types.add(1); }
        ids.add(102); types.add(1);
        if (ids.size() > maxLen) { ids = new ArrayList<>(ids.subList(0, maxLen-1)); ids.add(102); types = new ArrayList<>(types.subList(0, maxLen)); }
        tokenCount = ids.size();
        long[] in = new long[ids.size()], mask = new long[ids.size()], tt = new long[ids.size()];
        for (int i=0;i<ids.size();i++){in[i]=ids.get(i);mask[i]=1;tt[i]=types.get(i);}
        Map<String, OnnxTensor> inputs = new HashMap<>();
        inputs.put("input_ids", OnnxTensor.createTensor(env, LongBuffer.wrap(in), new long[]{1, ids.size()}));
        inputs.put("attention_mask", OnnxTensor.createTensor(env, LongBuffer.wrap(mask), new long[]{1, ids.size()}));
        inputs.put("token_type_ids", OnnxTensor.createTensor(env, LongBuffer.wrap(tt), new long[]{1, ids.size()}));
        try (OrtSession.Result r = session.run(inputs)) {
            float[][] logits = (float[][]) r.get(0).getValue();
            float[] l = logits[0];
            float max = Math.max(l[0], Math.max(l[1], l[2]));
            float e0 = (float)Math.exp(l[0]-max), e1=(float)Math.exp(l[1]-max), e2=(float)Math.exp(l[2]-max);
            float sum = e0+e1+e2;
            return new float[]{e0/sum, e1/sum, e2/sum};
        } finally { inputs.values().forEach(OnnxTensor::close); }
    }
    static List<String> wordpiece(String text) {
        List<String> out = new ArrayList<>();
        String lower = text.toLowerCase(Locale.ROOT);
        StringBuilder cur = new StringBuilder();
        List<String> basic = new ArrayList<>();
        for (int i=0;i<lower.length();i++) {
            char c = lower.charAt(i);
            if (Character.isWhitespace(c)) { if (cur.length()>0){basic.add(cur.toString());cur.setLength(0);} }
            else if (isPunct(c)) { if (cur.length()>0){basic.add(cur.toString());cur.setLength(0);} basic.add(String.valueOf(c)); }
            else cur.append(c);
        }
        if (cur.length()>0) basic.add(cur.toString());
        for (String w : basic) {
            int start = 0;
            List<String> subs = new ArrayList<>();
            boolean bad = false;
            while (start < w.length()) {
                int end = w.length(); String found = null;
                while (start < end) {
                    String sub = (start>0?"##":"") + w.substring(start, end);
                    if (vocab.containsKey(sub)) { found = sub; break; }
                    end--;
                }
                if (found == null) { bad = true; break; }
                subs.add(found); start = end;
            }
            if (bad) out.add("[UNK]"); else out.addAll(subs);
        }
        return out;
    }
    static boolean isPunct(char c) {
        return (c>=33&&c<=47)||(c>=58&&c<=64)||(c>=91&&c<=96)||(c>=123&&c<=126);
    }
}
