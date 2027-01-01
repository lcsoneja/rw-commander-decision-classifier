package rwcommander;

import java.util.List;

/**
 * Explicit classification for a selected HOLD decision.
 *
 * HOLD is always legal, so a bare HOLD id hides whether the commander was waiting for
 * contact, had no combat units, was broke, or was forced there by a veto. These categories
 * are written to the journal, in-game log, and performance report.
 */
public final class HoldReason {
    public static final String NO_CONTACT = "no_contact";
    public static final String NO_COMBAT_UNITS = "no_combat_units";
    public static final String LOCAL_ODDS_INSUFFICIENT = "local_odds_insufficient";
    public static final String COLLAPSED_ECONOMY = "collapsed_economy";
    public static final String ONLY_HOLD_LEGAL = "only_hold_legal";
    public static final String DEFENDING = "defending";
    public static final String ARCHITECTURE_HOLD = "architecture_hold";
    public static final String VETO_FALLBACK = "veto_fallback";
    public static final String UNKNOWN = "unknown";

    private HoldReason() {
    }

    /**
     * True when the team has no income and cannot currently afford or perform any build or
     * production action. A live builder/factory alone is not enough if it is broke.
     */
    public static boolean isEconomyCollapsed(ObservationSnapshot snap, List<DecisionOption> options) {
        if (snap == null) return false;
        if (snap.hasIncomeCapability() || snap.incomePerMin > 0.0) return false;
        boolean resourceBlocked = false;
        if (options != null) {
            for (DecisionOption o : options) {
                if (o == null) continue;
                if (!OptionGenerator.EXPAND.equals(o.id) && !OptionGenerator.PRODUCE.equals(o.id)) continue;
                if (o.canBeChosen()) return false;
                if (o.infeasibleReason != null
                        && o.infeasibleReason.contains("not enough resources")) {
                    resourceBlocked = true;
                }
            }
        }
        if (resourceBlocked) return true;
        // No builder/production and no credits is a collapsed economy; a healthy bank with
        // no available action is not (the options themselves would explain a resource shortfall).
        return snap.credits <= 0.0 && !snap.hasBuilderCapability() && !snap.hasProductionCapability();
    }

    public static boolean hasLegalNonHold(List<DecisionOption> options) {
        if (options == null) return false;
        for (DecisionOption o : options) {
            if (o == null || !o.canBeChosen()) continue;
            if (!"HOLD".equalsIgnoreCase(o.kind)) return true;
        }
        return false;
    }

    public static boolean hasInsufficientContact(List<DecisionOption> options) {
        if (options == null) return false;
        for (DecisionOption o : options) {
            if (o == null) continue;
            if (LocalOrderOdds.STATUS_INSUFFICIENT_CONTACT.equals(o.localOrderStatus)) return true;
        }
        return false;
    }

    public static boolean hasInsufficientLocalOdds(ObservationSnapshot snap, List<DecisionOption> options) {
        if (options == null) return false;
        for (DecisionOption o : options) {
            if (o == null || o.canBeChosen()) continue;
            if (o.infeasibleReason != null && o.infeasibleReason.contains("attackPowerRatio")) return true;
            if (o.localOrderStatus != null
                    && LocalOrderOdds.STATUS_INSUFFICIENT_ODDS.equals(o.localOrderStatus)) return true;
        }
        if (snap != null && snap.visibleEnemies != null && !snap.visibleEnemies.isEmpty()) {
            return snap.ownCombatUnits().isEmpty();
        }
        return false;
    }

    /**
     * Classifies a final HOLD after fallback/veto resolution.
     *
     * @param layer1 true for the single-AI tactical layer, false for the team commander layer
     */
    public static String classify(ObservationSnapshot snap, List<DecisionOption> options,
                                   boolean layer1, String fallbackReason) {
        if (fallbackReason != null
                && (fallbackReason.contains("vetoed") || fallbackReason.contains("not legal"))) {
            if (!fallbackReason.contains("fallback to") || fallbackReason.endsWith("HOLD")
                    || fallbackReason.endsWith("L1_HOLD")) {
                return VETO_FALLBACK;
            }
        }
        boolean nonHoldLegal = hasLegalNonHold(options);
        if (!nonHoldLegal) {
            if (isEconomyCollapsed(snap, options)) return COLLAPSED_ECONOMY;
            if (snap == null) return ONLY_HOLD_LEGAL;
            if (snap.ownCombatUnits().isEmpty()) return NO_COMBAT_UNITS;
            if (snap.visibleEnemies == null || snap.visibleEnemies.isEmpty()) return NO_CONTACT;
            if (hasInsufficientLocalOdds(snap, options)) return LOCAL_ODDS_INSUFFICIENT;
            return ONLY_HOLD_LEGAL;
        }
        if (snap == null) return ARCHITECTURE_HOLD;
        if (snap.ownCombatUnits().isEmpty()) return NO_COMBAT_UNITS;
        if (snap.visibleEnemies == null || snap.visibleEnemies.isEmpty()) return NO_CONTACT;
        if (hasInsufficientLocalOdds(snap, options)) return LOCAL_ODDS_INSUFFICIENT;
        if (!layer1 && hasLegalNonHold(options)) {
            DecisionOption defend = null;
            for (DecisionOption o : options) {
                if (o != null && OptionGenerator.DEFEND.equals(o.id) && o.canBeChosen()) {
                    defend = o;
                    break;
                }
            }
            if (defend != null) return DEFENDING;
        }
        return ARCHITECTURE_HOLD;
    }
}
