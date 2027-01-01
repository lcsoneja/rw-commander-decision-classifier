package rwcommander.arch;

import io.github.rwx.mod.api.UnitRuntimeState;
import rwcommander.ObservationSnapshot;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Explicit belief state over the opponent's broad strategy, updated from visible evidence only.
 * Hypotheses decay toward a prior when nothing is seen, so uncertainty rises and scouting is
 * recommended instead of pretending certainty.
 */
public final class BeliefState {
    public static final String RUSH = "RUSH";
    public static final String AIR = "AIR";
    public static final String BOOM = "BOOM";
    public static final String TURTLE = "TURTLE";
    public static final String TECH = "TECH";
    public static final String[] HYPOTHESES = {RUSH, AIR, BOOM, TURTLE, TECH};
    private static final double[] PRIOR = {0.20, 0.15, 0.25, 0.25, 0.15};

    private final double[] probabilities = PRIOR.clone();
    private long lastUpdateTick = Long.MIN_VALUE;
    private long lastVisibleTick = Long.MIN_VALUE;
    private long lastScoutTick = Long.MIN_VALUE;
    private boolean hasScouted = false;
    private int lastVisibleCount = 0;
    private String lastEvidence = "";
    // Per-anchor vision timestamps (ticks): base, known expansion pools, and last-known enemy clusters.
    private long baseAnchorLastSeenTick = Long.MIN_VALUE;
    private final Map<String, Long> anchorLastSeenTicks = new LinkedHashMap<>();
    private final Map<String, float[]> anchorPositions = new LinkedHashMap<>();
    private static final double BASE_VISION_RADIUS = 800.0;
    private static final double POOL_VISION_RADIUS = 600.0;
    private static final float CLUSTER_CELL = 400.0f;

    public void reset() {
        System.arraycopy(PRIOR, 0, probabilities, 0, PRIOR.length);
        lastUpdateTick = Long.MIN_VALUE;
        lastVisibleTick = Long.MIN_VALUE;
        lastScoutTick = Long.MIN_VALUE;
        hasScouted = false;
        lastVisibleCount = 0;
        lastEvidence = "";
        baseAnchorLastSeenTick = Long.MIN_VALUE;
        anchorLastSeenTicks.clear();
        anchorPositions.clear();
    }

    /**
     * Refreshes per-anchor vision timestamps using tick timestamps only: base, known/unclaimed
     * expansion pools, and last-known enemy clusters (400-unit grid cells). No hidden enemy data is
     * read; anchors are only refreshed while an enemy is actually visible near them.
     */
    public void updateAnchorStaleness(ObservationSnapshot snap, long tick) {
        if (snap == null || !rwcommander.engine.FeatureFlags.beliefVisibility()) return;
        if (snap.knownPools != null) {
            for (ObservationSnapshot.PoolInfo pool : snap.knownPools) {
                if (pool == null) continue;
                String key = poolKey(pool.x, pool.y);
                anchorPositions.putIfAbsent(key, new float[]{pool.x, pool.y});
                anchorLastSeenTicks.putIfAbsent(key, Long.MIN_VALUE);
            }
        }
        boolean baseSeen = false;
        if (snap.visibleEnemies != null) {
            for (UnitRuntimeState u : snap.visibleEnemies) {
                if (u == null || u.getPosition() == null) continue;
                float ex = u.getPosition().getX();
                float ey = u.getPosition().getY();
                if (Math.hypot(ex - snap.baseX, ey - snap.baseY) <= BASE_VISION_RADIUS) baseSeen = true;
                for (Map.Entry<String, float[]> e : anchorPositions.entrySet()) {
                    float[] p = e.getValue();
                    if (Math.hypot(ex - p[0], ey - p[1]) <= POOL_VISION_RADIUS) {
                        anchorLastSeenTicks.put(e.getKey(), tick);
                    }
                }
                int cx = (int) Math.floor(ex / CLUSTER_CELL);
                int cy = (int) Math.floor(ey / CLUSTER_CELL);
                String ckey = "cluster:" + cx + ":" + cy;
                anchorPositions.putIfAbsent(ckey, new float[]{ex, ey});
                anchorLastSeenTicks.put(ckey, tick);
            }
        }
        if (baseSeen) baseAnchorLastSeenTick = tick;
        // Bound cluster anchors so the belief state cannot grow without limit.
        if (anchorLastSeenTicks.size() > 256) {
            String oldestKey = null;
            long oldest = Long.MAX_VALUE;
            for (Map.Entry<String, Long> e : anchorLastSeenTicks.entrySet()) {
                if (e.getKey().startsWith("cluster:") && e.getValue() < oldest) {
                    oldest = e.getValue();
                    oldestKey = e.getKey();
                }
            }
            if (oldestKey != null) {
                anchorLastSeenTicks.remove(oldestKey);
                anchorPositions.remove(oldestKey);
            }
        }
    }

    private static String poolKey(float x, float y) {
        return "pool:" + Math.round(x) + ":" + Math.round(y);
    }

    /** Ticks since the base anchor last had a visible enemy nearby (tick if never). */
    public long baseAnchorStalenessTicks(long tick) {
        return ageTicks(baseAnchorLastSeenTick, tick);
    }

    /** Ticks since a known expansion pool anchor last had a visible enemy nearby (tick if never). */
    public long poolAnchorStalenessTicks(float x, float y, long tick) {
        Long last = anchorLastSeenTicks.get(poolKey(x, y));
        return ageTicks(last == null ? Long.MIN_VALUE : last, tick);
    }

    /** Snapshot of all anchor staleness ages in ticks (pool:*, cluster:*). */
    public Map<String, Long> anchorStalenessTicks(long tick) {
        Map<String, Long> out = new LinkedHashMap<>();
        for (Map.Entry<String, Long> e : anchorLastSeenTicks.entrySet()) {
            out.put(e.getKey(), ageTicks(e.getValue(), tick));
        }
        return out;
    }

    public String stalenessSummary(long tick) {
        return "baseAgeTicks=" + baseAnchorStalenessTicks(tick)
                + " anchors=" + anchorStalenessTicks(tick);
    }

    private static long ageTicks(long lastSeenTick, long tick) {
        if (lastSeenTick == Long.MIN_VALUE) return Math.max(0L, tick);
        return Math.max(0L, tick - lastSeenTick);
    }

    /**
     * Updates beliefs from fog-legal visible observations only.
     */
    public void update(ObservationSnapshot snap, ModProfile profile, ThreatSummary threat,
                        List<OpponentIntent> intents, ThreatMatrix matrix, long tick) {
        if (snap == null) return;
        updateAnchorStaleness(snap, tick);
        ModProfile prof = profile == null ? ModProfile.empty() : profile;
        long dt = lastUpdateTick == Long.MIN_VALUE ? 0 : Math.max(0L, tick - lastUpdateTick);
        lastUpdateTick = tick;

        boolean visible = threat != null && threat.hasVisible;
        if (!visible) {
            // No new evidence: decay toward the prior (uncertainty rises).
            double alpha = dt <= 0 ? 0.95 : Math.exp(-dt / 1200.0);
            for (int i = 0; i < probabilities.length; i++) {
                probabilities[i] = alpha * probabilities[i] + (1.0 - alpha) * PRIOR[i];
            }
            normalize();
            lastEvidence = "no visible enemy; beliefs decayed toward prior";
            return;
        }

        lastVisibleTick = tick;
        lastVisibleCount = threat.visibleCount;

        // Likelihoods from observable behavior and unit profiles only.
        double advancing = 0.0;
        double retreating = 0.0;
        boolean attackIntent = false;
        boolean defendIntent = false;
        boolean expandIntent = false;
        boolean hasBuilderOrFactory = false;
        boolean hasBuilding = false;
        double maxTech = 0.0;
        for (UnitRuntimeState u : snap.visibleEnemies) {
            if (u == null) continue;
            UnitProfile p = prof.get(u.getTypeId());
            if (u.isBuilding()) hasBuilding = true;
            if (u.isBuilder() || u.isFactory() || (p != null && (p.isBuilder || p.isFactory))) {
                hasBuilderOrFactory = true;
            }
            if (p != null) {
                maxTech = Math.max(maxTech, Math.max(p.range / 400.0,
                        Math.max(p.capability("artillery"), Math.min(1.0, p.cost / 3000.0))));
            }
        }
        if (intents != null) {
            for (OpponentIntent i : intents) {
                if (i == null || !i.visible) continue;
                advancing = Math.max(advancing, i.advancingFraction);
                retreating = Math.max(retreating, i.retreatingFraction);
                attackIntent |= OpponentIntent.ATTACK_BASE.equals(i.label);
                defendIntent |= OpponentIntent.DEFEND_BASE.equals(i.label);
                expandIntent |= OpponentIntent.EXPAND.equals(i.label);
            }
        }
        double closeFactor = threat.nearestDistanceToBase <= OpponentModel.BASE_ALERT_RADIUS ? 1.5
                : (threat.nearestDistanceToBase <= OpponentModel.BASE_ALERT_RADIUS * 2 ? 0.6 : 0.0);
        double airLk = matrix != null ? matrix.percentAir : airFraction(snap, prof, threat);
        double[] lk = new double[HYPOTHESES.length];
        lk[index(RUSH)] = 0.7 + 2.0 * advancing + closeFactor + (attackIntent ? 1.2 : 0.0);
        lk[index(AIR)] = 0.6 + 3.0 * airLk;
        lk[index(BOOM)] = 0.7 + (hasBuilderOrFactory ? 1.3 : 0.0) + (expandIntent ? 1.0 : 0.0)
                + (threat.totalVisibleDps <= 0 ? 0.5 : 0.0);
        lk[index(TURTLE)] = 0.7 + (hasBuilding ? 1.4 : 0.0) + (defendIntent ? 1.2 : 0.0)
                + 0.6 * retreating + (closeFactor > 0 ? 0.5 : 0.0);
        lk[index(TECH)] = 0.6 + 2.2 * maxTech + (hasFactoryLike(snap, prof) ? 0.5 : 0.0);

        // Blend a little prior to avoid collapse after a single observation.
        double sum = 0.0;
        for (int i = 0; i < probabilities.length; i++) {
            probabilities[i] = (0.5 * probabilities[i] + 0.5 * PRIOR[i]) * lk[i];
            sum += probabilities[i];
        }
        if (sum <= 0.0 || Double.isNaN(sum)) {
            System.arraycopy(PRIOR, 0, probabilities, 0, PRIOR.length);
        } else {
            for (int i = 0; i < probabilities.length; i++) probabilities[i] /= sum;
        }
        lastEvidence = "visible=" + threat.visibleCount
                + " advancing=" + String.format(Locale.ROOT, "%.2f", advancing)
                + " airFrac=" + String.format(Locale.ROOT, "%.2f", airLk)
                + " attack=" + attackIntent + " defend=" + defendIntent
                + " expand=" + expandIntent + " maxTech=" + String.format(Locale.ROOT, "%.2f", maxTech);
    }

    private static boolean hasFactoryLike(ObservationSnapshot snap, ModProfile prof) {
        for (UnitRuntimeState u : snap.visibleEnemies) {
            if (u == null) continue;
            UnitProfile p = prof.get(u.getTypeId());
            if (u.isFactory() || (p != null && p.isFactory)) return true;
        }
        return false;
    }

    private static double airFraction(ObservationSnapshot snap, ModProfile prof, ThreatSummary threat) {
        if (threat == null || threat.visibleCombatPower <= 0.0) return 0.0;
        return Math.max(0.0, Math.min(1.0, threat.airPower / threat.visibleCombatPower));
    }

    private static int index(String h) {
        for (int i = 0; i < HYPOTHESES.length; i++) if (HYPOTHESES[i].equals(h)) return i;
        return 0;
    }

    private void normalize() {
        double sum = 0.0;
        for (double p : probabilities) sum += Math.max(0.0, p);
        if (sum <= 0.0 || Double.isNaN(sum)) {
            System.arraycopy(PRIOR, 0, probabilities, 0, PRIOR.length);
            return;
        }
        for (int i = 0; i < probabilities.length; i++) probabilities[i] = Math.max(0.0, probabilities[i]) / sum;
    }

    public double probability(String hypothesis) {
        int i = index(hypothesis);
        return probabilities[i];
    }

    public double[] probabilities() {
        return probabilities.clone();
    }

    public String dominantHypothesis() {
        int best = 0;
        for (int i = 1; i < probabilities.length; i++) {
            if (probabilities[i] > probabilities[best]) best = i;
        }
        return HYPOTHESES[best];
    }

    /** 0 = fully certain, 1 = maximally spread out (1 - max probability). */
    public double uncertainty() {
        double max = 0.0;
        for (double p : probabilities) max = Math.max(max, p);
        return Math.max(0.0, Math.min(1.0, 1.0 - max));
    }

    public long lastVisibleTick() {
        return lastVisibleTick;
    }

    public int lastVisibleCount() {
        return lastVisibleCount;
    }

    public double secondsSinceLastSighting(long tick) {
        if (lastVisibleTick == Long.MIN_VALUE) return tick / 60.0;
        return Math.max(0L, tick - lastVisibleTick) / 60.0;
    }

    public void noteScout(long tick) {
        if (!rwcommander.engine.FeatureFlags.beliefVisibility()) return;
        lastScoutTick = tick;
        hasScouted = true;
    }

    public double secondsSinceLastScout(long tick) {
        if (!hasScouted || lastScoutTick == Long.MIN_VALUE) return Double.POSITIVE_INFINITY;
        return Math.max(0L, tick - lastScoutTick) / 60.0;
    }

    /** Scouting trigger: uncertainty is high and the team has not seen the enemy recently. */
    public boolean shouldScout(long tick) {
        if (!rwcommander.engine.FeatureFlags.beliefVisibility()) return false;
        if (lastVisibleTick == Long.MIN_VALUE) {
            return tick >= 300 && uncertainty() >= 0.35 && secondsSinceLastScout(tick) >= 20.0;
        }
        long unseen = Math.max(0L, tick - lastVisibleTick);
        return (unseen >= 1200 && uncertainty() >= 0.30 && secondsSinceLastScout(tick) >= 20.0)
                || (uncertainty() >= 0.60 && secondsSinceLastScout(tick) >= 30.0);
    }

    public String lastEvidence() {
        return lastEvidence;
    }

    public String summary() {
        return "belief dominant=" + dominantHypothesis()
                + " uncertainty=" + String.format(Locale.ROOT, "%.2f", uncertainty())
                + " rush=" + fmt(probability(RUSH))
                + " air=" + fmt(probability(AIR))
                + " boom=" + fmt(probability(BOOM))
                + " turtle=" + fmt(probability(TURTLE))
                + " tech=" + fmt(probability(TECH))
                + " evidence=[" + lastEvidence + "]";
    }

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }
}
