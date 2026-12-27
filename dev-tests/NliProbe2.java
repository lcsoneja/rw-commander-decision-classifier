import ai.onnxruntime.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;

public class NliProbe2 {
    static Map<String, Integer> vocab = new HashMap<>();
    static int tok;
    public static void main(String[] args) throws Exception {
        Path dir = Paths.get(args[0]);
        int idx = 0;
        for (String line : Files.readAllLines(dir.resolve("vocab.txt"))) vocab.put(line, idx++);
        OrtEnvironment env = OrtEnvironment.getEnvironment();
        OrtSession.SessionOptions opts = new OrtSession.SessionOptions();
        opts.setIntraOpNumThreads(2);
        OrtSession session = env.createSession(Files.readAllBytes(dir.resolve("model_quantized.onnx")), opts);
        String sit1 = "The base is under attack: 3 visible enemy helicopters are 200 pixels away. The commander has 2 tanks and 800 credits. An unclaimed resource pool is far away and safe.";
        String sit2 = "No enemy is visible. The commander has 700 credits, one builder, and one command center. An unclaimed resource pool is 120 pixels from the base.";
        String[] opts1 = {"defend the base against the helicopters", "expand to the resource pool", "produce tanks", "hold and keep the current plan"};
        String[] opts2 = {"defend the base", "expand by building an extractor at the resource pool", "produce a tank", "hold and keep the current plan"};
        for (String[] pair : new String[][]{{sit1,"1"},{sit2,"2"}}) {
            String sit = pair[0]; String[] op = pair[1].equals("1")?opts1:opts2;
            System.out.println("\nSITUATION: "+sit);
            for (String tpl : new String[] {"The commander should %s.", "The best next action is to %s.", "The situation requires the commander to %s.", "It is important to %s now."}) {
                System.out.println("TEMPLATE: "+tpl);
                for (String o : op) {
                    String h = String.format(tpl, o);
                    float[] p = infer(env, session, sit, h);
                    System.out.printf("  ent=%.4f neu=%.4f con=%.4f  %s%n", p[0],p[1],p[2], h);
                }
            }
            System.out.println("PAIRWISE 'X is better than Y':");
            for (String a : op) for (String b : op) if (!a.equals(b)) {
                float[] p = infer(env, session, sit + " Option A: " + a + ". Option B: " + b + ".", "Option A is better than Option B.");
                System.out.printf("  ent=%.4f con=%.4f  A=[%s] B=[%s]%n", p[0],p[2],a,b);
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
        tok = ids.size();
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
