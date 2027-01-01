package rwcommander.engine;

import java.util.Locale;

/**
 * Temporary feature flags for controlled Phase 3.5 ablations.
 *
 * <p>Every flag defaults to {@code true}, so production behavior is unchanged unless a JVM
 * system property explicitly disables one feature. Flags are read at call time so a headless
 * benchmark can run one variant per JVM without rebuilding the jar, e.g.
 * {@code -Drwcommander.feature.momentumModifier=false}.</p>
 */
public final class FeatureFlags {
    public static final String HARD_FEASIBILITY_GATE = "rwcommander.feature.hardFeasibilityGate";
    public static final String RESPONSE_CURVES = "rwcommander.feature.responseCurves";
    public static final String MULTIPLICATIVE_SCORING = "rwcommander.feature.multiplicativeScoring";
    public static final String MOMENTUM_MODIFIER = "rwcommander.feature.momentumModifier";
    public static final String REPLACE_FIXED_SWITCH_GAP = "rwcommander.feature.replaceFixedSwitchGap";
    public static final String BELIEF_VISIBILITY = "rwcommander.feature.beliefVisibility";
    public static final String DETERMINISTIC_FALLBACK = "rwcommander.feature.deterministicFallback";
    public static final String PRODUCTION_ROLES = "rwcommander.feature.productionRoles";
    public static final String OWNERSHIP_LANES = "rwcommander.feature.ownershipLanes";
    public static final String DETERMINISTIC_TIE_BREAK = "rwcommander.feature.deterministicTieBreak";

    /** All ablation flags in reporting order. */
    public static final String[] ALL = {
            HARD_FEASIBILITY_GATE,
            RESPONSE_CURVES,
            MULTIPLICATIVE_SCORING,
            MOMENTUM_MODIFIER,
            REPLACE_FIXED_SWITCH_GAP,
            BELIEF_VISIBILITY,
            DETERMINISTIC_FALLBACK,
            PRODUCTION_ROLES,
            OWNERSHIP_LANES,
            DETERMINISTIC_TIE_BREAK
    };

    private FeatureFlags() {
    }

    /** True unless the flag's system property is explicitly false/0/off/no. Default: true. */
    public static boolean enabled(String key) {
        String value = System.getProperty(key);
        if (value == null) return true;
        String v = value.trim().toLowerCase(Locale.ROOT);
        return !("false".equals(v) || "0".equals(v) || "off".equals(v) || "no".equals(v));
    }

    public static boolean hardFeasibilityGate() {
        return enabled(HARD_FEASIBILITY_GATE);
    }

    public static boolean responseCurves() {
        return enabled(RESPONSE_CURVES);
    }

    public static boolean multiplicativeScoring() {
        return enabled(MULTIPLICATIVE_SCORING);
    }

    public static boolean momentumModifier() {
        return enabled(MOMENTUM_MODIFIER);
    }

    public static boolean replaceFixedSwitchGap() {
        return enabled(REPLACE_FIXED_SWITCH_GAP);
    }

    public static boolean beliefVisibility() {
        return enabled(BELIEF_VISIBILITY);
    }

    public static boolean deterministicFallback() {
        return enabled(DETERMINISTIC_FALLBACK);
    }

    public static boolean productionRoles() {
        return enabled(PRODUCTION_ROLES);
    }

    public static boolean ownershipLanes() {
        return enabled(OWNERSHIP_LANES);
    }

    public static boolean deterministicTieBreak() {
        return enabled(DETERMINISTIC_TIE_BREAK);
    }

    /** Compact key=value summary of every flag for ablation logs. */
    public static String summary() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ALL.length; i++) {
            if (i > 0) sb.append(' ');
            sb.append(ALL[i]).append('=').append(enabled(ALL[i]));
        }
        return sb.toString();
    }
}
