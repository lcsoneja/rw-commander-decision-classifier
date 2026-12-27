package rwcommander;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;

import java.io.InputStream;
import java.nio.LongBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Local ONNX zero-shot NLI scorer (MobileBERT-MNLI, int8 quantized, ~27 MB).
 * Labels: 0 = entailment, 1 = neutral, 2 = contradiction.
 */
public final class OnnxNliClassifier {
    public static final int ENTAILMENT = 0;
    public static final int NEUTRAL = 1;
    public static final int CONTRADICTION = 2;
    public static final int MAX_LENGTH = 512;

    private final WordPieceTokenizer tokenizer;
    private final OrtEnvironment env;
    private final OrtSession session;
    private final String[] inputNames;

    private OnnxNliClassifier(WordPieceTokenizer tokenizer, OrtEnvironment env, OrtSession session) {
        this.tokenizer = tokenizer;
        this.env = env;
        this.session = session;
        this.inputNames = session.getInputNames().toArray(new String[0]);
    }

    public static OnnxNliClassifier load(byte[] modelBytes, InputStream vocabStream, int threads) throws Exception {
        WordPieceTokenizer tokenizer = WordPieceTokenizer.fromStream(vocabStream);
        OrtEnvironment env = OrtEnvironment.getEnvironment();
        OrtSession.SessionOptions options = new OrtSession.SessionOptions();
        options.setIntraOpNumThreads(Math.max(1, threads));
        options.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT);
        OrtSession session = env.createSession(modelBytes, options);
        return new OnnxNliClassifier(tokenizer, env, session);
    }

    public int maxLength() {
        return MAX_LENGTH;
    }

    /** Returns unnormalized model logits for the three NLI classes. */
    public float[] rawLogits(String premise, String hypothesis) throws Exception {
        List<Integer> p = tokenizer.tokenize(premise);
        List<Integer> h = tokenizer.tokenize(hypothesis);
        int maxPremise = MAX_LENGTH - 3 - h.size();
        if (maxPremise < 1) maxPremise = 1;
        if (p.size() > maxPremise) p = new ArrayList<>(p.subList(0, maxPremise));
        int seq = 1 + p.size() + 1 + h.size() + 1;

        long[] ids = new long[seq];
        long[] types = new long[seq];
        long[] mask = new long[seq];
        int k = 0;
        ids[k] = WordPieceTokenizer.CLS; types[k] = 0; mask[k] = 1; k++;
        for (int id : p) { ids[k] = id; types[k] = 0; mask[k] = 1; k++; }
        ids[k] = WordPieceTokenizer.SEP; types[k] = 0; mask[k] = 1; k++;
        for (int id : h) { ids[k] = id; types[k] = 1; mask[k] = 1; k++; }
        ids[k] = WordPieceTokenizer.SEP; types[k] = 1; mask[k] = 1; k++;

        Map<String, OnnxTensor> inputs = new HashMap<>();
        try {
            long[] shape = new long[]{1, seq};
            for (String name : inputNames) {
                long[] data;
                if ("input_ids".equals(name)) data = ids;
                else if ("attention_mask".equals(name)) data = mask;
                else if ("token_type_ids".equals(name)) data = types;
                else throw new IllegalStateException("Unknown ONNX input: " + name);
                inputs.put(name, OnnxTensor.createTensor(env, LongBuffer.wrap(data), shape));
            }
            try (OrtSession.Result result = session.run(inputs)) {
                Object value = result.get(0).getValue();
                if (value instanceof float[][]) {
                    return ((float[][]) value)[0].clone();
                }
                throw new IllegalStateException("Unexpected ONNX output type: " + (value == null ? "null" : value.getClass().getName()));
            }
        } finally {
            for (OnnxTensor tensor : inputs.values()) {
                try { tensor.close(); } catch (Throwable ignored) { }
            }
        }
    }

    /** Softmax over NLI logits, returned in fixed order [entailment, neutral, contradiction]. */
    public float[] score(String premise, String hypothesis) throws Exception {
        float[] logits = rawLogits(premise, hypothesis);
        if (logits.length != 3) throw new IllegalStateException("Expected 3 NLI labels, got " + logits.length);
        float max = Math.max(logits[0], Math.max(logits[1], logits[2]));
        double e0 = Math.exp(logits[0] - max);
        double e1 = Math.exp(logits[1] - max);
        double e2 = Math.exp(logits[2] - max);
        double sum = e0 + e1 + e2;
        return new float[]{(float) (e0 / sum), (float) (e1 / sum), (float) (e2 / sum)};
    }

    public void close() {
        try { session.close(); } catch (Throwable ignored) { }
    }
}
