package rwcommander.arch;

import io.github.rwx.mod.api.UnitRuntimeState;
import rwcommander.ObservationSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Lightweight in-match outcome memory (no ONNX retraining).
 *
 * <p>Tracks the credit value of own units/buildings per map sector. When more than a
 * configurable fraction of a sector's local value disappears within a short window, the
 * sector is marked HAZARDOUS with a decaying timer. A massive burst-AoE loss or a
 * stat-derived superweapon/silo sighting latches an enemy superweapon threat flag with a slow
 * exponential decay. Everything is derived from raw runtime stats; no unit ids or mod names are
 * hardcoded.</p>
 */
public final class OutcomeMemory {
    public static final double DEFAULT_LOSS_FRACTION = 0.30;
    public static final int DEFAULT_WINDOW_TICKS = 180;      // 3 s at 60 ticks/s
    public static final int DEFAULT_HAZARD_SECONDS = 180;    // 2-3 minutes
    public static final int DEFAULT_SUPERWEAPON_SECONDS = 180;
    public static final float DEFAULT_SECTOR_PX = 500f;
    /** Minimum ticks between two defensive pivots (25 s at 60 ticks/s). */
    public static final int PIVOT_COOLDOWN_TICKS = 1500;
    /** Strict pivot priority: base defense first, then catastrophic AoE, failed counter, economy/tech. */
    public static final String[] PIVOT_PRIORITY = {
            "Base Under Attack", "Catastrophic AoE Threat", "Failed Wave Counter", "Economy/Tech"
    };

    public static final class HazardZone {
        public final int sectorX;
        public final int sectorY;
        public final float centerX;
        public final float centerY;
        public final long untilTick;

        HazardZone(int sectorX, int sectorY, float centerX, float centerY, long untilTick) {
            this.sectorX = sectorX;
            this.sectorY = sectorY;
            this.centerX = centerX;
            this.centerY = centerY;
            this.untilTick = untilTick;
        }

        @Override
        public String toString() {
            return String.format(Locale.ROOT, "sector(%d,%d)@%.0f,%.0f untilTick=%d",
                    sectorX, sectorY, centerX, centerY, untilTick);
        }
    }

    private static final class Seen {
        final float x;
        final float y;
        final double value;

        Seen(float x, float y, double value) {
            this.x = x;
            this.y = y;
            this.value = value;
        }
    }

    private static final class Loss {
        final long tick;
        final double value;

        Loss(long tick, double value) {
            this.tick = tick;
            this.value = value;
        }
    }

    private static final class Sector {
        double value;
        final List<Loss> losses = new ArrayList<>();
        long hazardUntilTick = Long.MIN_VALUE;
        long lastHazardStartTick = Long.MIN_VALUE;
    }

    private double lossFraction = DEFAULT_LOSS_FRACTION;
    private int windowTicks = DEFAULT_WINDOW_TICKS;
    private int hazardTicks = DEFAULT_HAZARD_SECONDS * 60;
    private int superweaponTicks = DEFAULT_SUPERWEAPON_SECONDS * 60;
    private float sectorPx = DEFAULT_SECTOR_PX;

    private final Map<Long, Seen> ownSeen = new LinkedHashMap<>();
    private final Map<Long, Sector> sectors = new HashMap<>();
    private long lastUpdateTick = Long.MIN_VALUE;
    private long currentTick = Long.MIN_VALUE;
    private long superweaponSetTick = Long.MIN_VALUE;
    private boolean superweaponLatched = false;
    private double lastSuperweaponThreat = 0.0;
    /** Catastrophic area-loss latch: once set it stays true until the match resets. */
    private boolean catastrophicAoeThreat = false;
    private long lastPivotTick = Long.MIN_VALUE;
    private int hazardEvents = 0;
    private int superweaponEvents = 0;
    private final List<String> pendingEvents = new ArrayList<>();

    public OutcomeMemory() {
    }

    public OutcomeMemory(double lossFraction, int windowTicks, int hazardSeconds, int superweaponSeconds,
                          float sectorPx) {
        this.lossFraction = Math.max(0.01, Math.min(1.0, lossFraction));
        this.windowTicks = Math.max(1, windowTicks);
        this.hazardTicks = Math.max(1, hazardSeconds) * 60;
        this.superweaponTicks = Math.max(1, superweaponSeconds) * 60;
        this.sectorPx = Math.max(1f, sectorPx);
    }

    public void configure(double lossFraction, int windowTicks, int hazardSeconds, int superweaponSeconds,
                           float sectorPx) {
        this.lossFraction = Math.max(0.01, Math.min(1.0, lossFraction));
        this.windowTicks = Math.max(1, windowTicks);
        this.hazardTicks = Math.max(1, hazardSeconds) * 60;
        this.superweaponTicks = Math.max(1, superweaponSeconds) * 60;
        this.sectorPx = Math.max(1f, sectorPx);
    }

    public void reset() {
        ownSeen.clear();
        sectors.clear();
        lastUpdateTick = Long.MIN_VALUE;
        currentTick = Long.MIN_VALUE;
        superweaponSetTick = Long.MIN_VALUE;
        superweaponLatched = false;
        lastSuperweaponThreat = 0.0;
        catastrophicAoeThreat = false;
        lastPivotTick = Long.MIN_VALUE;
        hazardEvents = 0;
        superweaponEvents = 0;
        pendingEvents.clear();
    }

    public void update(ObservationSnapshot snap, ModProfile profile, long tick) {
        if (snap == null) return;
        if (lastUpdateTick != Long.MIN_VALUE && tick < lastUpdateTick) reset();
        currentTick = tick;
        ModProfile prof = profile == null ? ModProfile.empty() : profile;

        Map<Long, Seen> current = new LinkedHashMap<>();
        for (UnitRuntimeState u : snap.own) {
            if (u == null || u.getRef() == null || u.getPosition() == null) continue;
            if (!u.getAlive() || u.getDestroyed()) continue;
            current.put(u.getRef().getInstanceId(),
                    new Seen(u.getPosition().getX(), u.getPosition().getY(), valueOf(u, prof)));
        }

        // Units/buildings seen before and absent (or dead) now are losses in their last sector.
        for (Map.Entry<Long, Seen> e : ownSeen.entrySet()) {
            if (current.containsKey(e.getKey())) continue;
            Seen old = e.getValue();
            Sector s = sector(sectorX(old.x), sectorY(old.y));
            s.losses.add(new Loss(tick, old.value));
        }
        ownSeen.clear();
        ownSeen.putAll(current);

        // Current local values.
        for (Sector s : sectors.values()) s.value = 0.0;
        for (Seen seen : current.values()) {
            Sector s = sector(sectorX(seen.x), sectorY(seen.y));
            s.value += seen.value;
        }

        // Prune old losses and evaluate the 30% local-loss rule per sector.
        long windowStart = tick - windowTicks;
        double totalLoss = 0.0;
        int lossCount = 0;
        for (Map.Entry<Long, Sector> e : sectors.entrySet()) {
            Sector s = e.getValue();
            double sectorLoss = 0.0;
            for (int i = s.losses.size() - 1; i >= 0; i--) {
                Loss l = s.losses.get(i);
                if (l.tick < windowStart) s.losses.remove(i);
            }
            for (Loss l : s.losses) {
                sectorLoss += l.value;
                totalLoss += l.value;
                lossCount++;
            }
            double baseline = s.value + sectorLoss;
            if (sectorLoss > 0.0 && baseline > 0.0 && sectorLoss >= lossFraction * baseline) {
                long until = tick + hazardTicks;
                if (s.hazardUntilTick <= tick) {
                    hazardEvents++;
                    pendingEvents.add("zone HAZARDOUS sector(" + sectorX(e.getKey())
                            + "," + sectorY(e.getKey()) + ") loss=" + Math.round(sectorLoss)
                            + "/" + Math.round(baseline) + " untilTick=" + until);
                }
                s.hazardUntilTick = Math.max(s.hazardUntilTick, until);
                s.lastHazardStartTick = tick;
            }
        }

        // Massive burst-AoE loss -> latch superweapon threat.
        double currentTotal = 0.0;
        for (Seen seen : current.values()) currentTotal += seen.value;
        double priorTotal = currentTotal + totalLoss;
        double burstThreshold = Math.max(500.0, lossFraction * priorTotal);
        if (totalLoss >= burstThreshold
                && (lossCount >= 2 || totalLoss >= 0.5 * Math.max(1.0, priorTotal))) {
            triggerSuperweapon(tick, "massive burst loss=" + Math.round(totalLoss)
                    + " events=" + lossCount + " priorValue=" + Math.round(priorTotal));
            // Explicit catastrophic_aoe_threat latch: no rolling decay; only reset() clears it.
            catastrophicAoeThreat = true;
            pendingEvents.add("catastrophic_aoe_threat latched 1.0: burst loss=" + Math.round(totalLoss)
                    + " priorValue=" + Math.round(priorTotal));
        }

        // Stat-derived superweapon/silo sighting (never by unit name).
        for (UnitRuntimeState e : snap.visibleEnemies) {
            if (e == null) continue;
            UnitProfile p = prof.get(e.getTypeId());
            if (p != null && looksLikeSuperweapon(p)) {
                triggerSuperweapon(tick, "spotted superweapon profile type=" + p.id
                        + " range=" + Math.round(p.range) + " splashRadius=" + Math.round(p.splashRadius)
                        + " splashDps=" + String.format(Locale.ROOT, "%.1f", p.splashDps)
                        + " cost=" + Math.round(p.cost));
                break;
            }
        }

        // Slow exponential decay of the latched threat.
        if (superweaponLatched) {
            long age = Math.max(0L, tick - superweaponSetTick);
            double halfLife = Math.max(1.0, superweaponTicks);
            lastSuperweaponThreat = Math.max(0.0, Math.min(1.0,
                    Math.exp(-Math.log(2.0) * age / halfLife)));
        } else {
            lastSuperweaponThreat = 0.0;
        }
        lastUpdateTick = tick;
    }

    private void triggerSuperweapon(long tick, String reason) {
        boolean wasActive = superweaponLatched && superweaponThreat() >= 0.25;
        superweaponLatched = true;
        superweaponSetTick = tick;
        lastSuperweaponThreat = 1.0;
        if (!wasActive) {
            superweaponEvents++;
            pendingEvents.add("enemy_superweapon_threat latched 1.0: " + reason);
        }
    }

    /** Stat-only superweapon classifier. */
    public static boolean looksLikeSuperweapon(UnitProfile p) {
        if (p == null) return false;
        boolean areaWeapon = p.splashDps > 0.0 || p.splashRadius > 0.0;
        if (areaWeapon && p.splashRadius >= 80.0 && p.range >= 200.0) return true;
        if (p.range >= 350.0 && p.splashRadius >= 40.0 && p.splashDps > 0.0) return true;
        if (p.capability("artillery") >= 0.85 && p.range >= 350.0 && p.splashDps > 0.0) return true;
        if (p.building && p.range >= 400.0 && p.cost >= 3000.0) return true;
        return false;
    }

    private static double valueOf(UnitRuntimeState u, ModProfile profile) {
        UnitProfile p = profile.get(u.getTypeId());
        if (p != null && p.cost > 0) return p.cost;
        double hp = u.getMaxHealth();
        if (u.isBuilding() && hp > 0) return Math.max(800.0, hp);
        return u.isBuilding() ? 800.0 : 300.0;
    }

    private Sector sector(int sx, int sy) {
        long key = key(sx, sy);
        Sector s = sectors.get(key);
        if (s == null) {
            s = new Sector();
            sectors.put(key, s);
        }
        return s;
    }

    private static long key(int sx, int sy) {
        return (((long) sx) << 32) ^ (sy & 0xffffffffL);
    }

    private static int sectorX(long key) {
        return (int) (key >> 32);
    }

    private static int sectorY(long key) {
        return (int) key;
    }

    public int sectorX(float x) {
        return (int) Math.floor(x / sectorPx);
    }

    public int sectorY(float y) {
        return (int) Math.floor(y / sectorPx);
    }

    public boolean isHazardousAt(float x, float y) {
        Sector s = sectors.get(key(sectorX(x), sectorY(y)));
        return s != null && s.hazardUntilTick > currentTick;
    }

    public boolean isHazardous(float x, float y) {
        return isHazardousAt(x, y);
    }

    /** 0..1 hazard severity for a world position (0 when clear). */
    public double hazardLevelAt(float x, float y) {
        Sector s = sectors.get(key(sectorX(x), sectorY(y)));
        if (s == null || s.hazardUntilTick <= currentTick) return 0.0;
        long remaining = s.hazardUntilTick - currentTick;
        return Math.max(0.0, Math.min(1.0, remaining / (double) Math.max(1, hazardTicks)));
    }

    /** Penalty used by the decision decoder: 1.0 inside a hazardous sector, 0.0 otherwise. */
    public double penaltyAt(float x, float y) {
        return isHazardousAt(x, y) ? 1.0 : 0.0;
    }

    public long hazardUntilTick(float x, float y) {
        Sector s = sectors.get(key(sectorX(x), sectorY(y)));
        return s == null ? Long.MIN_VALUE : s.hazardUntilTick;
    }

    public List<HazardZone> activeHazards() {
        List<HazardZone> out = new ArrayList<>();
        for (Map.Entry<Long, Sector> e : sectors.entrySet()) {
            if (e.getValue().hazardUntilTick <= currentTick) continue;
            int sx = sectorX(e.getKey());
            int sy = sectorY(e.getKey());
            out.add(new HazardZone(sx, sy, (sx + 0.5f) * sectorPx, (sy + 0.5f) * sectorPx,
                    e.getValue().hazardUntilTick));
        }
        return out;
    }

    public double superweaponThreat() {
        if (!superweaponLatched) return 0.0;
        long age = currentTick == Long.MIN_VALUE ? 0 : Math.max(0L, currentTick - superweaponSetTick);
        return Math.max(0.0, Math.min(1.0, Math.exp(-Math.log(2.0) * age / Math.max(1.0, superweaponTicks))));
    }

    public boolean superweaponThreatActive() {
        return superweaponThreat() >= 0.25;
    }

    /** Match-persistent catastrophic AoE latch (cleared only by reset()). */
    public boolean catastrophicAoeThreat() {
        return catastrophicAoeThreat;
    }

    public boolean catastrophicAoeThreatActive() {
        return catastrophicAoeThreat;
    }

    public double catastrophicAoeThreatScore() {
        return catastrophicAoeThreat ? 1.0 : 0.0;
    }

    /** Marks a defensive pivot and starts the post-pivot cooldown. */
    public void notePivot(long tick) {
        lastPivotTick = tick;
    }

    public long lastPivotTick() {
        return lastPivotTick;
    }

    public long pivotCooldownRemaining(long tick) {
        if (lastPivotTick == Long.MIN_VALUE) return 0L;
        return Math.max(0L, PIVOT_COOLDOWN_TICKS - (tick - lastPivotTick));
    }

    public boolean pivotAllowed(long tick) {
        return pivotCooldownRemaining(tick) <= 0L;
    }

    /** 0 = highest priority, -1 = unknown reason. */
    public static int pivotPriority(String reason) {
        if (reason == null) return -1;
        for (int i = 0; i < PIVOT_PRIORITY.length; i++) {
            if (PIVOT_PRIORITY[i].equalsIgnoreCase(reason)) return i;
        }
        return -1;
    }

    public double lastSuperweaponThreat() {
        return lastSuperweaponThreat;
    }

    public int hazardEvents() {
        return hazardEvents;
    }

    public int superweaponEvents() {
        return superweaponEvents;
    }

    public int activeHazardCount() {
        return activeHazards().size();
    }

    public List<String> drainEvents() {
        List<String> out = new ArrayList<>(pendingEvents);
        pendingEvents.clear();
        return out;
    }

    public String summary() {
        return "hazards=" + activeHazardCount()
                + " hazardEvents=" + hazardEvents
                + " superweaponThreat=" + String.format(Locale.ROOT, "%.2f", superweaponThreat())
                + " superweaponEvents=" + superweaponEvents
                + " catastrophic_aoe_threat=" + catastrophicAoeThreat
                + " pivotCooldownRemaining=" + pivotCooldownRemaining(currentTick == Long.MIN_VALUE ? 0L : currentTick);
    }
}
