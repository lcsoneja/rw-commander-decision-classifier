package rwcommander.engine;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/**
 * Category 1 scoring configuration: named response curves, multiplicative momentum, and the
 * compensation strength for the multiplicative combine.
 *
 * <p>Defaults live in constants below. They can be overridden by a properties file (system
 * property {@code rwcommander.scoringConfig}, or {@code rwcommander-scoring.properties} in the
 * working directory, or the {@code scoring.*} keys of {@code commander.properties}). The file is
 * optional: without it the constants are used and the source is reported as {@code defaults}.</p>
 */
public final class ScoringConfig {
    public static final String VERSION = "phase3.6-economy";
    public static final String CONFIG_SYS_PROP = "rwcommander.scoringConfig";
    public static final String DEFAULT_FILE_NAME = "rwcommander-scoring.properties";
    public static final String RESOURCE_NAME = "/rwcommander-scoring.properties";
    public static final double DEFAULT_MOMENTUM_MULTIPLIER = 1.25;
    public static final double DEFAULT_COMPENSATION_STRENGTH = 1.0;
    // Library defaults keep Phase 3.5 behavior; the shipped
    // rwcommander-scoring.properties resource restores Phase 3's fixed 0.20 switch gap by default.
    public static final double DEFAULT_SWITCH_MARGIN = 0.0;
    public static final boolean DEFAULT_REPLACE_FIXED_SWITCH_GAP = true;
    // Economy quality / reserve policy defaults (all overrideable with economy.* keys).
    public static final double DEFAULT_ECONOMY_BASE_RESERVE_FACTOR = 0.5;
    public static final double DEFAULT_ECONOMY_BUILD_RESERVE_FACTOR = 1.0;
    public static final double DEFAULT_ECONOMY_DEFEND_DRAW_FACTOR = 1.5;
    public static final double DEFAULT_ECONOMY_HEALTHY_FACTOR = 1.0;
    public static final double DEFAULT_ECONOMY_MIN_QUALITY = 0.20;
    public static final double DEFAULT_ECONOMY_REFERENCE_COST = 500.0;
    public static final double DEFAULT_ECONOMY_MIN_SCORING_FACTOR = 0.35;
    public static final boolean DEFAULT_ECONOMY_INCOME_FIRST_EMERGENCY = false;

    private static final Map<String, String> DEFAULT_FACTOR_CURVES = new LinkedHashMap<>();
    private static volatile ScoringConfig INSTANCE;

    static {
        // Team directive factors
        DEFAULT_FACTOR_CURVES.put("push.odds", "power:1.5");
        DEFAULT_FACTOR_CURVES.put("push.mod", "linear");
        DEFAULT_FACTOR_CURVES.put("defend.threat", "linear");
        DEFAULT_FACTOR_CURVES.put("defend.vision", "linear");
        DEFAULT_FACTOR_CURVES.put("tech.base", "linear");
        DEFAULT_FACTOR_CURVES.put("tech.phase", "linear");
        DEFAULT_FACTOR_CURVES.put("map.base", "linear");
        DEFAULT_FACTOR_CURVES.put("map.resources", "linear");
        DEFAULT_FACTOR_CURVES.put("economy.base", "linear");
        DEFAULT_FACTOR_CURVES.put("economy.builders", "linear");
        DEFAULT_FACTOR_CURVES.put("economy.pools", "linear");
        DEFAULT_FACTOR_CURVES.put("push.economy", "linear");
        DEFAULT_FACTOR_CURVES.put("economy.quality", "linear");
        // Individual focus factors
        DEFAULT_FACTOR_CURVES.put("expand.base", "linear");
        DEFAULT_FACTOR_CURVES.put("expand.builders", "linear");
        DEFAULT_FACTOR_CURVES.put("expand.pools", "linear");
        DEFAULT_FACTOR_CURVES.put("expand.quality", "linear");
        DEFAULT_FACTOR_CURVES.put("flank.contact", "linear");
        DEFAULT_FACTOR_CURVES.put("flank.stalemate", "smoothstep");
        DEFAULT_FACTOR_CURVES.put("flank.mobile", "linear");
        DEFAULT_FACTOR_CURVES.put("retreat.weak", "smoothstep");
        DEFAULT_FACTOR_CURVES.put("retreat.presence", "linear");
        DEFAULT_FACTOR_CURVES.put("scout.need", "smoothstep");
        DEFAULT_FACTOR_CURVES.put("scout.combat", "linear");
        DEFAULT_FACTOR_CURVES.put("scout.map", "linear");
        DEFAULT_FACTOR_CURVES.put("tech.assets", "logistic:5");
        DEFAULT_FACTOR_CURVES.put("push.base", "linear");
        DEFAULT_FACTOR_CURVES.put("push.stalemate_ind", "smoothstep");
    }

    private final Map<String, ResponseCurve> curves = new LinkedHashMap<>();
    private final Map<String, ResponseCurve> overrides = new LinkedHashMap<>();
    public double momentumMultiplier = DEFAULT_MOMENTUM_MULTIPLIER;
    public double compensationStrength = DEFAULT_COMPENSATION_STRENGTH;
    public double switchMargin = DEFAULT_SWITCH_MARGIN;
    public boolean replaceFixedSwitchGap = DEFAULT_REPLACE_FIXED_SWITCH_GAP;
    // Economy quality / reserve policy.
    public double economyBaseReserveFactor = DEFAULT_ECONOMY_BASE_RESERVE_FACTOR;
    public double economyBuildReserveFactor = DEFAULT_ECONOMY_BUILD_RESERVE_FACTOR;
    public double economyDefendDrawFactor = DEFAULT_ECONOMY_DEFEND_DRAW_FACTOR;
    public double economyHealthyFactor = DEFAULT_ECONOMY_HEALTHY_FACTOR;
    public double economyMinQuality = DEFAULT_ECONOMY_MIN_QUALITY;
    public double economyReferenceCost = DEFAULT_ECONOMY_REFERENCE_COST;
    public double economyMinScoringFactor = DEFAULT_ECONOMY_MIN_SCORING_FACTOR;
    public boolean economyIncomeFirstEmergency = DEFAULT_ECONOMY_INCOME_FIRST_EMERGENCY;
    public String source = "defaults";

    public ScoringConfig() {
        for (Map.Entry<String, String> e : DEFAULT_FACTOR_CURVES.entrySet()) {
            curves.put(e.getKey(), ResponseCurve.of(e.getValue()));
        }
    }

    private ScoringConfig copy() {
        ScoringConfig c = new ScoringConfig();
        c.curves.clear();
        c.curves.putAll(this.curves);
        c.overrides.clear();
        c.overrides.putAll(this.overrides);
        c.momentumMultiplier = this.momentumMultiplier;
        c.compensationStrength = this.compensationStrength;
        c.switchMargin = this.switchMargin;
        c.replaceFixedSwitchGap = this.replaceFixedSwitchGap;
        c.economyBaseReserveFactor = this.economyBaseReserveFactor;
        c.economyBuildReserveFactor = this.economyBuildReserveFactor;
        c.economyDefendDrawFactor = this.economyDefendDrawFactor;
        c.economyHealthyFactor = this.economyHealthyFactor;
        c.economyMinQuality = this.economyMinQuality;
        c.economyReferenceCost = this.economyReferenceCost;
        c.economyMinScoringFactor = this.economyMinScoringFactor;
        c.economyIncomeFirstEmergency = this.economyIncomeFirstEmergency;
        c.source = this.source;
        return c;
    }

    /** Returns the active config, loading the optional properties file on first use. */
    public static ScoringConfig get() {
        ScoringConfig cfg = INSTANCE;
        if (cfg == null) {
            synchronized (ScoringConfig.class) {
                if (INSTANCE == null) INSTANCE = load();
                cfg = INSTANCE;
            }
        }
        return cfg;
    }

    /** Resets and reloads the active config from disk/classpath. Useful for tests and /reload. */
    public static synchronized ScoringConfig reload() {
        INSTANCE = load();
        return INSTANCE;
    }

    /** Installs a specific config (tests). Passing null clears the singleton. */
    public static void setForTests(ScoringConfig cfg) {
        INSTANCE = cfg;
    }

    private static ScoringConfig load() {
        ScoringConfig cfg = new ScoringConfig();
        String explicit = System.getProperty(CONFIG_SYS_PROP);
        if (explicit != null && !explicit.trim().isEmpty()) {
            File f = new File(explicit.trim());
            if (f.isFile() && cfg.loadFile(f)) return cfg;
        }
        File cwd = new File(System.getProperty("user.dir", "."), DEFAULT_FILE_NAME);
        if (cwd.isFile() && cfg.loadFile(cwd)) return cfg;
        InputStream in = ScoringConfig.class.getResourceAsStream(RESOURCE_NAME);
        if (in != null) {
            try (InputStream stream = in) {
                Properties p = new Properties();
                p.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
                cfg.applyProperties(p, "classpath:" + RESOURCE_NAME);
            } catch (Throwable ignored) {
            }
        }
        return cfg;
    }

    private boolean loadFile(File f) {
        try (FileInputStream in = new FileInputStream(f)) {
            Properties p = new Properties();
            p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            applyProperties(p, f.getName());
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Applies scoring keys found in commander.properties without discarding standalone overrides. */
    public static synchronized ScoringConfig applyCommanderProperties(Properties p) {
        if (p == null || !containsScoringKey(p)) return get();
        ScoringConfig next = get().copy();
        next.applyProperties(p, "commander.properties");
        INSTANCE = next;
        return INSTANCE;
    }

    public static boolean containsScoringKey(Properties p) {
        if (p == null) return false;
        for (String key : p.stringPropertyNames()) {
            if (normalizeKey(key) != null) return true;
        }
        return false;
    }

    private void applyProperties(Properties p, String sourceName) {
        if (p == null) return;
        for (String key : p.stringPropertyNames()) {
            String k = normalizeKey(key);
            if (k == null) continue;
            String v = p.getProperty(key);
            if (v == null) continue;
            String value = v.trim();
            if (value.isEmpty()) continue;
            try {
                if ("momentum.multiplier".equals(k)) {
                    momentumMultiplier = clamp(Double.parseDouble(value), 0.0, 4.0);
                } else if ("switch.margin".equals(k)) {
                    switchMargin = clamp(Double.parseDouble(value), 0.0, 1.0);
                } else if ("switch.replaceFixedGap".equals(k)) {
                    replaceFixedSwitchGap = parseBoolean(value, DEFAULT_REPLACE_FIXED_SWITCH_GAP);
                } else if ("compensation.strength".equals(k)) {
                    compensationStrength = clamp(Double.parseDouble(value), 0.0, 2.0);
                } else if ("economy.baseReserveFactor".equals(k)) {
                    economyBaseReserveFactor = clamp(Double.parseDouble(value), 0.0, 10.0);
                } else if ("economy.buildReserveFactor".equals(k)) {
                    economyBuildReserveFactor = clamp(Double.parseDouble(value), 0.0, 10.0);
                } else if ("economy.defendDrawFactor".equals(k)) {
                    economyDefendDrawFactor = clamp(Double.parseDouble(value), 0.0, 20.0);
                } else if ("economy.healthyFactor".equals(k)) {
                    economyHealthyFactor = Math.max(1e-6, clamp(Double.parseDouble(value), 1e-6, 100.0));
                } else if ("economy.minQuality".equals(k)) {
                    economyMinQuality = clamp(Double.parseDouble(value), 0.0, 1.0);
                } else if ("economy.defaultReferenceCost".equals(k)) {
                    economyReferenceCost = Math.max(1.0, Double.parseDouble(value));
                } else if ("economy.minScoringFactor".equals(k)) {
                    economyMinScoringFactor = clamp(Double.parseDouble(value), 0.0, 1.0);
                } else if ("economy.incomeFirstEmergency".equals(k)) {
                    economyIncomeFirstEmergency = parseBoolean(value, DEFAULT_ECONOMY_INCOME_FIRST_EMERGENCY);
                } else if (k.startsWith("curve.")) {
                    String factor = k.substring("curve.".length()).trim();
                    if (!factor.isEmpty()) {
                        ResponseCurve curve = ResponseCurve.of(value);
                        curves.put(factor, curve);
                        overrides.put(factor, curve);
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        this.source = sourceName == null ? "defaults" : sourceName;
    }

    private static boolean parseBoolean(String v, boolean def) {
        String s = v.trim().toLowerCase(Locale.ROOT);
        if ("true".equals(s) || "1".equals(s) || "yes".equals(s) || "on".equals(s)) return true;
        if ("false".equals(s) || "0".equals(s) || "no".equals(s) || "off".equals(s)) return false;
        return def;
    }

    /** Maps a property key to a canonical scoring key, or null when it is not a scoring key. */
    private static String normalizeKey(String raw) {
        if (raw == null) return null;
        String k = raw.trim();
        if (k.startsWith("scoring.")) k = k.substring("scoring.".length());
        if (k.startsWith("scoring")) {
            // camelCase aliases used by commander.properties
            String camel = k.substring("scoring".length());
            if ("MomentumMultiplier".equals(camel)) return "momentum.multiplier";
            if ("SwitchMargin".equals(camel)) return "switch.margin";
            if ("ReplaceFixedSwitchGap".equals(camel)) return "switch.replaceFixedGap";
            if ("CompensationStrength".equals(camel)) return "compensation.strength";
            if (camel.startsWith("Curve.")) return "curve." + camel.substring("Curve.".length());
            if (k.length() > "scoring".length() && k.charAt("scoring".length()) == '.') {
                k = k.substring("scoring.".length());
            } else {
                return null;
            }
        }
        if (k.startsWith("curve.") || k.startsWith("momentum.") || k.startsWith("switch.")
                || k.startsWith("compensation.") || k.startsWith("economy.")) {
            return k;
        }
        return null;
    }

    public ResponseCurve curveFor(String factor) {
        String f = factor == null ? "" : factor;
        ResponseCurve c = curves.get(f);
        if (c != null) return c;
        c = overrides.get(f);
        return c != null ? c : new ResponseCurve(ResponseCurve.LINEAR, 0.0);
    }

    public Map<String, ResponseCurve> curves() {
        return new LinkedHashMap<>(curves);
    }

    public Map<String, ResponseCurve> overrides() {
        return new LinkedHashMap<>(overrides);
    }

    /** Margin passed to HysteresisLock. Category 1 replaces the old fixed 0.20 gap by default. */
    public double effectiveSwitchMargin(double configuredLegacyMargin) {
        return replaceFixedSwitchGap ? switchMargin : configuredLegacyMargin;
    }

    public String summary() {
        return "version=" + VERSION
                + " source=" + source
                + " momentumMultiplier=" + fmt(momentumMultiplier)
                + " compensationStrength=" + fmt(compensationStrength)
                + " switchMargin=" + fmt(switchMargin)
                + " replaceFixedSwitchGap=" + replaceFixedSwitchGap
                + " economyBaseReserveFactor=" + fmt(economyBaseReserveFactor)
                + " economyBuildReserveFactor=" + fmt(economyBuildReserveFactor)
                + " economyDefendDrawFactor=" + fmt(economyDefendDrawFactor)
                + " economyHealthyFactor=" + fmt(economyHealthyFactor)
                + " economyMinQuality=" + fmt(economyMinQuality)
                + " economyReferenceCost=" + fmt(economyReferenceCost)
                + " economyMinScoringFactor=" + fmt(economyMinScoringFactor)
                + (economyIncomeFirstEmergency ? " economyIncomeFirstEmergency=true" : "")
                + " curves=" + curves.size()
                + " overrides=" + overrides.size();
    }

    public String toJson() {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"version\":\"").append(VERSION).append("\"");
        sb.append(",\"source\":\"").append(esc(source)).append("\"");
        sb.append(",\"momentumMultiplier\":").append(num(momentumMultiplier));
        sb.append(",\"compensationStrength\":").append(num(compensationStrength));
        sb.append(",\"switchMargin\":").append(num(switchMargin));
        sb.append(",\"replaceFixedSwitchGap\":").append(replaceFixedSwitchGap);
        sb.append(",\"economy\":{");
        sb.append("\"baseReserveFactor\":").append(num(economyBaseReserveFactor));
        sb.append(",\"buildReserveFactor\":").append(num(economyBuildReserveFactor));
        sb.append(",\"defendDrawFactor\":").append(num(economyDefendDrawFactor));
        sb.append(",\"healthyFactor\":").append(num(economyHealthyFactor));
        sb.append(",\"minQuality\":").append(num(economyMinQuality));
        sb.append(",\"defaultReferenceCost\":").append(num(economyReferenceCost));
        sb.append(",\"minScoringFactor\":").append(num(economyMinScoringFactor));
        sb.append(",\"incomeFirstEmergency\":").append(economyIncomeFirstEmergency);
        sb.append("}");
        sb.append(",\"curves\":{");
        boolean first = true;
        for (Map.Entry<String, ResponseCurve> e : curves.entrySet()) {
            if (!first) sb.append(",");
            first = false;
            sb.append("\"").append(esc(e.getKey())).append("\":\"")
                    .append(esc(e.getValue().signature())).append("\"");
        }
        sb.append("}}");
        return sb.toString();
    }

    private static double clamp(double v, double lo, double hi) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return lo;
        return Math.max(lo, Math.min(hi, v));
    }

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    private static String num(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return "0";
        return String.format(Locale.ROOT, "%.4f", v);
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
