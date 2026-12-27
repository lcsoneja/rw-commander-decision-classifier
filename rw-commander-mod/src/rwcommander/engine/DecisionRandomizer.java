package rwcommander.engine;

import java.util.Random;

/**
 * Reproducible tie-breaking. Picks only among the top-K candidates, weighted by their scores
 * (softmax with a low temperature), so a low-probability choice is never selected.
 */
public final class DecisionRandomizer {
    private final long seed;
    private final double temperature;
    private Random random;

    public DecisionRandomizer(long seed, double temperature) {
        this.seed = seed;
        this.temperature = Math.max(0.01, temperature);
        this.random = new Random(seed);
    }

    public long seed() {
        return seed;
    }

    public void reset() {
        random = new Random(seed);
    }

    public double nextDouble() {
        return random.nextDouble();
    }

    /** Indices of the top-k scoring entries, ordered by descending score (stable on ties). */
    public static int[] topIndices(double[] scores, int k) {
        if (scores == null || scores.length == 0) return new int[0];
        int n = scores.length;
        int want = Math.max(1, Math.min(k, n));
        boolean[] used = new boolean[n];
        int[] out = new int[want];
        for (int i = 0; i < want; i++) {
            int best = -1;
            double bestScore = -Double.MAX_VALUE;
            for (int j = 0; j < n; j++) {
                if (used[j]) continue;
                double s = Double.isNaN(scores[j]) ? -Double.MAX_VALUE : scores[j];
                if (best < 0 || s > bestScore) {
                    best = j;
                    bestScore = s;
                }
            }
            used[best] = true;
            out[i] = best;
        }
        return out;
    }

    /**
     * Weighted choice among the top-k scores. With topK <= 1 this is deterministic argmax.
     * Returns an index in [0, scores.length) or -1 for empty input.
     */
    public int pickTop(double[] scores, int topK) {
        if (scores == null || scores.length == 0) return -1;
        int[] top = topIndices(scores, topK);
        if (top.length == 1) return top[0];
        double max = scores[top[0]];
        double sum = 0.0;
        double[] weights = new double[top.length];
        for (int i = 0; i < top.length; i++) {
            double s = Double.isNaN(scores[top[i]]) ? max : scores[top[i]];
            weights[i] = Math.exp((s - max) / temperature);
            sum += weights[i];
        }
        if (!(sum > 0.0) || !Double.isFinite(sum)) return top[0];
        double r = random.nextDouble() * sum;
        double acc = 0.0;
        for (int i = 0; i < top.length; i++) {
            acc += weights[i];
            if (r <= acc) return top[i];
        }
        return top[top.length - 1];
    }
}
