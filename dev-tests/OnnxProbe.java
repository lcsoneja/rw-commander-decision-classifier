import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;

import java.nio.LongBuffer;
import java.util.HashMap;
import java.util.Map;

public class OnnxProbe {
    public static void main(String[] args) throws Exception {
        String model = args[0];
        OrtEnvironment env = OrtEnvironment.getEnvironment();
        OrtSession.SessionOptions opts = new OrtSession.SessionOptions();
        opts.setIntraOpNumThreads(2);
        long t0 = System.nanoTime();
        OrtSession session = env.createSession(model, opts);
        long t1 = System.nanoTime();
        System.out.println("loaded in " + ((t1 - t0) / 1_000_000) + " ms");
        System.out.println("INPUTS: " + session.getInputInfo());
        System.out.println("OUTPUTS: " + session.getOutputInfo());

        int seq = 8;
        long[] ids = {101, 2054, 2003, 1045, 2026, 4114, 102, 0};
        long[] mask = {1, 1, 1, 1, 1, 1, 1, 0};
        long[] types = {0, 0, 0, 0, 0, 0, 0, 0};
        Map<String, OnnxTensor> inputs = new HashMap<>();
        for (String name : session.getInputNames()) {
            long[] data;
            if (name.equals("input_ids")) data = ids;
            else if (name.equals("attention_mask")) data = mask;
            else if (name.equals("token_type_ids")) data = types;
            else throw new RuntimeException("unknown input " + name);
            inputs.put(name, OnnxTensor.createTensor(env, LongBuffer.wrap(data), new long[]{1, seq}));
        }
        long t2 = System.nanoTime();
        try (OrtSession.Result result = session.run(inputs)) {
            long t3 = System.nanoTime();
            System.out.println("inference ms=" + ((t3 - t2) / 1_000_000));
            for (Map.Entry<String, ai.onnxruntime.OnnxValue> e : result) {
                System.out.println(e.getKey() + " -> " + e.getValue());
                if (e.getValue() instanceof OnnxTensor) {
                    OnnxTensor t = (OnnxTensor) e.getValue();
                    System.out.println("shape=" + java.util.Arrays.toString(t.getInfo().getShape()));
                    Object v = t.getValue();
                    if (v instanceof float[][]) {
                        for (float[] row : (float[][]) v) {
                            System.out.println("values=" + java.util.Arrays.toString(row));
                        }
                    }
                }
            }
        }
        session.close();
    }
}
