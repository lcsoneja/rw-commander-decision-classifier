package rwcommander.engine;

import java.util.Locale;

/**
 * Named [0,1] response curve used by the Category 1 decision scorer.
 *
 * <p>Every curve maps an already-observable normalized input in [0,1] to an output in [0,1].
 * Curves never invent information and never return NaN or infinities. The curve name and its
 * optional parameter can be overridden from a properties file (see {@link ScoringConfig}).</p>
 */
public final class ResponseCurve {
    public static final String LINEAR = "linear";
    public static final String POWER = "power";
    public static final String SQRT = "sqrt";
    public static final String SMOOTHSTEP = "smoothstep";
    public static final String INVERSE_LINEAR = "inverse_linear";
    public static final String INVERSE_POWER = "inverse_power";
    public static final String LOGISTIC = "logistic";
    public static final String THRESHOLD = "threshold";

    public static final String[] NAMED = {
            LINEAR, POWER, SQRT, SMOOTHSTEP, INVERSE_LINEAR, INVERSE_POWER, LOGISTIC, THRESHOLD
    };

    public final String name;
    public final double param;

    public ResponseCurve(String name, double param) {
        String n = name == null ? LINEAR : name.trim().toLowerCase(Locale.ROOT);
        this.name = isNamed(n) ? n : LINEAR;
        this.param = Double.isNaN(param) || Double.isInfinite(param) ? defaultParam(this.name) : param;
    }

    public static ResponseCurve of(String spec) {
        if (spec == null || spec.trim().isEmpty()) return new ResponseCurve(LINEAR, 0.0);
        String trimmed = spec.trim();
        String name = trimmed;
        double param = Double.NaN;
        int colon = trimmed.indexOf(':');
        if (colon >= 0) {
            name = trimmed.substring(0, colon).trim();
            String p = trimmed.substring(colon + 1).trim();
            try {
                param = Double.parseDouble(p);
            } catch (Throwable ignored) {
                param = Double.NaN;
            }
        }
        return new ResponseCurve(name, param);
    }

    public static boolean isNamed(String name) {
        if (name == null) return false;
        for (String n : NAMED) if (n.equalsIgnoreCase(name)) return true;
        return false;
    }

    public static double defaultParam(String name) {
        if (POWER.equals(name) || INVERSE_POWER.equals(name)) return 2.0;
        if (LOGISTIC.equals(name)) return 8.0;
        if (THRESHOLD.equals(name)) return 0.5;
        return 0.0;
    }

    /** Evaluates the curve. Input is clamped to [0,1]; NaN becomes 0; output is finite in [0,1]. */
    public double apply(double x) {
        double v = clamp01(x);
        double out;
        if (POWER.equals(name)) {
            out = Math.pow(v, Math.max(0.01, param));
        } else if (SQRT.equals(name)) {
            out = Math.sqrt(v);
        } else if (SMOOTHSTEP.equals(name)) {
            out = v * v * (3.0 - 2.0 * v);
        } else if (INVERSE_LINEAR.equals(name)) {
            out = 1.0 - v;
        } else if (INVERSE_POWER.equals(name)) {
            out = Math.pow(1.0 - v, Math.max(0.01, param));
        } else if (LOGISTIC.equals(name)) {
            double k = Math.max(0.01, Math.abs(param));
            double lo = sigmoid(-k * 0.5, k);
            double hi = sigmoid(k * 0.5, k);
            double raw = sigmoid(k * (v - 0.5), k);
            out = hi - lo <= 1e-12 ? v : (raw - lo) / (hi - lo);
        } else if (THRESHOLD.equals(name)) {
            out = v >= param ? 1.0 : 0.0;
        } else {
            out = v;
        }
        return clamp01(out);
    }

    private static double sigmoid(double x, double k) {
        // numerically stable logistic
        if (x >= 0) {
            double z = Math.exp(-x);
            return 1.0 / (1.0 + z);
        }
        double z = Math.exp(x);
        return z / (1.0 + z);
    }

    public String signature() {
        if (param == defaultParam(name) || LINEAR.equals(name) || SQRT.equals(name)
                || SMOOTHSTEP.equals(name) || INVERSE_LINEAR.equals(name)) {
            return name;
        }
        return name + ":" + String.format(Locale.ROOT, "%.4g", param);
    }

    public static double clamp01(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0.0;
        return Math.max(0.0, Math.min(1.0, v));
    }

    @Override
    public String toString() {
        return signature();
    }
}
