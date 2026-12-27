import ai.onnxruntime.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;

public class NliProbe3 {
    static Map<String, Integer> vocab = new HashMap<>();
    public static void main(String[] args) throws Exception {
        Path dir = Paths.get(args[0]);
        int idx = 0;
        for (String line : Files.readAllLines(dir.resolve("vocab.txt"))) vocab.put(line, idx++);
        OrtEnvironment env = OrtEnvironment.getEnvironment();
        OrtSession.SessionOptions opts = new OrtSession.SessionOptions();
        opts.setIntraOpNumThreads(2);
        OrtSession session = env.createSession(Files.readAllBytes(dir.resolve("model_quantized.onnx")), opts);

        String sit1 = "The base is under attack: 3 visible enemy helicopters are 200 pixels away. The commander has 2 tanks and 800 credits. An unclaimed resource pool is far away and safe.";
        String[] h1 = {
            "Because visible enemy helicopters are close to the base, the commander should defend the base.",
            "Because an unclaimed resource pool is available and the economy is safe, the commander should expand to the resource pool.",
            "Because the commander has credits and a factory, the commander should produce units that counter the enemy.",
            "Because no action is needed, the commander should hold and keep the current plan."
        };
        String sit2 = "No enemy is visible. The commander has 700 credits, one builder, and one command center. An unclaimed resource pool is 120 pixels away.";
        String[] h2 = {
            "Because visible enemy helicopters are close to the base, the commander should defend the base.",
            "Because no enemy is visible and the commander has a builder and 700 credits, the commander should expand by building an extractor at the resource pool.",
            "Because the commander has credits and a factory, the commander should produce units that counter the enemy.",
            "Because no action is needed, the commander should hold and keep the current plan."
        };
        String sit3 = "No enemy is visible. The commander has 50 credits, one builder, and one command center. An unclaimed resource pool is 120 pixels away.";
        String sit4 = "No enemy is visible. A stale enemy track was last seen 60 seconds ago at 900,1600 with 4 units. The commander has 900 credits and one tank.";
        String[] h4 = {
            "Because a stale enemy track exists, the commander should scout the last known enemy position.",
            "Because no enemy is visible, the commander should expand to a resource pool.",
            "Because the commander has credits and a factory, the commander should produce units.",
            "Because no action is needed, the commander should hold and keep the current plan."
        };
        for (Object[] c : new Object[][] {{"SIT1",sit1,h1},{"SIT2",sit2,h2},{"SIT3",sit3,h2},{"SIT4",sit4,h4}}) {
            System.out.println("\n"+c[0]+": "+c[1]);
            for (String h : (String[]) c[2]) {
                float[] p = infer(env, session, (String)c[1], h);
                System.out.printf("  ent=%.4f neu=%.4f con=%.4f | %s%n", p[0],p[1],p[2],h);
            }
        }
    }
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
