package rwcommander.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Category 1 decision scorer: named [0,1] response curves, multiplicative combine, and a
 * Dave Mark-style compensation factor for the number of considerations.
 *
 * <p>For considerations c1..cn, the raw product is P = product(ci). The compensation term is
 * (1 - P) * (1 - 1/n), and the compensated score is P + P * compensation * strength. A zero
 * consideration therefore stays exactly zero (a hard veto is never resurrected by compensation),
 * a single consideration is unchanged, and adding considerations no longer monotonically
 * suppresses an otherwise strong action.</p>
 *
 * <p>Scores are clamped to [0,1]. Momentum is applied separately as a multiplicative modifier
 * (about x1.25 in the default config) when comparing an incumbent with a challenger; it is a
 * score modifier inside HysteresisLock, never another lock or veto layer.</p>
 */
public final class DecisionScoring {
    public static final String VERSION = ScoringConfig.VERSION;

    public static final class Factor {
        public final String name;
        public final double raw;
        public final String curve;
        public final double curveParam;
        public final double value;

        Factor(String name, double raw, ResponseCurve curve, double value) {
            this.name = name == null ? "" : name;
            this.raw = raw;
            this.curve = curve == null ? ResponseCurve.LINEAR : curve.name;
            this.curveParam = curve == null ? 0.0 : curve.param;
            this.value = value;
        }

        public String summary() {
            return name + "{" + String.format(Locale.ROOT, "raw=%.4f", raw)
                    + "," + curve + (curveParam == 0.0 ? "" :
                    String.format(Locale.ROOT, ":%.4g", curveParam))
                    + ",out=" + String.format(Locale.ROOT, "%.4f", value) + "}";
        }
    }

    public static final class Result {
        public final String action;
        public final List<Factor> factors;
        public final double product;
        public final double compensationFactor;
        public final double compensation;
        public final double score;
        public final double momentumMultiplier;

        Result(String action, List<Factor> factors, double product, double compensationFactor,
               double compensation, double score, double momentumMultiplier) {
            this.action = action == null ? "" : action;
            this.factors = Collections.unmodifiableList(factors);
            this.product = product;
            this.compensationFactor = compensationFactor;
            this.compensation = compensation;
            this.score = score;
            this.momentumMultiplier = momentumMultiplier;
        }

        public Factor factor(String name) {
            if (name == null) return null;
            for (Factor f : factors) if (name.equals(f.name)) return f;
            return null;
        }

        public double effectiveScore() {
            return applyMomentum(score, momentumMultiplier);
        }

        public String summary() {
            StringBuilder sb = new StringBuilder();
            sb.append("action=").append(action)
                    .append(" product=").append(fmt(product))
                    .append(" n=").append(factors.size())
                    .append(" compFactor=").append(fmt(compensationFactor))
                    .append(" compensation=").append(fmt(compensation))
                    .append(" score=").append(fmt(score))
                    .append(" momentum=").append(String.format(Locale.ROOT, "%.3fx", momentumMultiplier))
                    .append(" factors=[");
            for (int i = 0; i < factors.size(); i++) {
                if (i > 0) sb.append("; ");
                sb.append(factors.get(i).summary());
            }
            sb.append("]");
            return sb.toString();
        }

        /** Compact JSON object for the architecture journal. */
        public String toJson() {
            StringBuilder sb = new StringBuilder();
            sb.append("{\"action\":\"").append(esc(action)).append("\"");
            sb.append(",\"factors\":[");
            for (int i = 0; i < factors.size(); i++) {
                if (i > 0) sb.append(",");
                Factor f = factors.get(i);
                sb.append("{\"name\":\"").append(esc(f.name)).append("\"");
                sb.append(",\"raw\":").append(num(f.raw));
                sb.append(",\"curve\":\"").append(esc(f.curve)).append("\"");
                sb.append(",\"curveParam\":").append(num(f.curveParam));
                sb.append(",\"value\":").append(num(f.value)).append("}");
            }
            sb.append("]");
            sb.append(",\"product\":").append(num(product));
            sb.append(",\"compensationFactor\":").append(num(compensationFactor));
            sb.append(",\"compensation\":").append(num(compensation));
            sb.append(",\"score\":").append(num(score));
            sb.append(",\"momentumMultiplier\":").append(num(momentumMultiplier));
            sb.append("}");
            return sb.toString();
        }

        private static String fmt(double v) {
            return String.format(Locale.ROOT, "%.4f", v);
        }

        private static String num(double v) {
            return String.format(Locale.ROOT, "%.4f", v);
        }

        private static String esc(String s) {
            if (s == null) return "";
            return s.replace("\\", "\\\\").replace("\"", "\\\"");
        }
    }

    private DecisionScoring() {
    }

    /** Scores one action from its named considerations using the active configuration. */
    public static Result score(String action, Map<String, Double> inputs) {
        return score(action, inputs, ScoringConfig.get());
    }

    /** Scores one action from its named considerations using an explicit configuration. */
    public static Result score(String action, Map<String, Double> inputs, ScoringConfig cfg) {
        ScoringConfig config = cfg == null ? ScoringConfig.get() : cfg;
        LinkedHashMap<String, Double> ordered = new LinkedHashMap<>();
        if (inputs != null) {
            for (Map.Entry<String, Double> e : inputs.entrySet()) {
                if (e.getKey() == null || e.getKey().trim().isEmpty()) continue;
                ordered.put(e.getKey(), e.getValue() == null ? Double.NaN : e.getValue());
            }
        }
        List<Factor> factors = new ArrayList<>(ordered.size());
        double product = 1.0;
        for (Map.Entry<String, Double> e : ordered.entrySet()) {
            double raw = e.getValue();
            if (Double.isNaN(raw) || Double.isInfinite(raw)) raw = 0.0;
            raw = ResponseCurve.clamp01(raw);
            ResponseCurve curve = FeatureFlags.responseCurves()
                    ? config.curveFor(e.getKey()) : new ResponseCurve(ResponseCurve.LINEAR, 0.0);
            double value = curve.apply(raw);
            factors.add(new Factor(e.getKey(), raw, curve, value));
            product *= value;
        }
        if (factors.isEmpty()) product = 0.0;
        int n = factors.size();
        boolean multiplicative = FeatureFlags.multiplicativeScoring();
        double compensationFactor = multiplicative && n > 1 ? (1.0 - 1.0 / n) : 0.0;
        double compensation = multiplicative ? (1.0 - product) * compensationFactor : 0.0;
        double score;
        if (multiplicative) {
            score = product + product * compensation * config.compensationStrength;
        } else {
            // Isolated ablation: keep the same factor values, but combine additively (mean)
            // instead of multiplying and compensating.
            double sum = 0.0;
            for (Factor f : factors) sum += f.value;
            score = n == 0 ? 0.0 : sum / n;
        }
        score = ResponseCurve.clamp01(score);
        double momentum = FeatureFlags.momentumModifier() ? config.momentumMultiplier : 1.0;
        return new Result(action, factors, product, compensationFactor, compensation, score,
                momentum);
    }

    /** Multiplicative momentum modifier. Never negative; may exceed 1 for incumbent comparison. */
    public static double applyMomentum(double score, double multiplier) {
        double s = Double.isNaN(score) || Double.isInfinite(score) ? 0.0 : Math.max(0.0, score);
        double m = Double.isNaN(multiplier) || Double.isInfinite(multiplier) ? 1.0 : Math.max(0.0, multiplier);
        return s * m;
    }

    /**
     * Deterministic tie-break among equal scores: higher score wins, exact ties go to the
     * lexicographically smaller name (and then the lower index), independent of hash order.
     */
    public static int deterministicWinner(double[] scores, String[] names) {
        if (scores == null || scores.length == 0) return -1;
        int best = 0;
        double bestScore = finiteScore(scores[0]);
        String bestName = names != null && names.length > 0 && names[0] != null ? names[0] : "";
        for (int i = 1; i < scores.length; i++) {
            double s = finiteScore(scores[i]);
            String n = names != null && i < names.length && names[i] != null ? names[i] : "";
            if (s > bestScore + 1e-12) {
                best = i;
                bestScore = s;
                bestName = n;
            } else if (Math.abs(s - bestScore) <= 1e-12 && n.compareTo(bestName) < 0) {
                best = i;
                bestScore = s;
                bestName = n;
            }
        }
        return best;
    }

    private static double finiteScore(double v) {
        return Double.isNaN(v) || Double.isInfinite(v) ? -Double.MAX_VALUE : v;
    }
}
