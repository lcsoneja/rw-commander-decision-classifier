package rwcommander;

/** Last known state of an enemy unit. Visibility is always explicit; trends are not intent. */
public final class ContactTrack {
    public final long id;
    public final String typeId;
    public float x;
    public float y;
    public long firstSeenTick;
    public long lastSeenTick;
    public int seenCount;
    public boolean visible;
    public float hp;
    public float maxHp;
    public boolean isBuilding;
    public String movement;
    public float confidence;
    public float vx;
    public float vy;

    public ContactTrack(long id, String typeId, long tick, float x, float y) {
        this.id = id;
        this.typeId = typeId == null ? "unknown" : typeId;
        this.firstSeenTick = tick;
        this.lastSeenTick = tick;
        this.x = x;
        this.y = y;
        this.visible = true;
        this.confidence = 1.0f;
        this.movement = "LAND";
    }

    public long ageTicks(long nowTick) {
        return Math.max(0L, nowTick - lastSeenTick);
    }

    public double ageSeconds(long nowTick) {
        return ageTicks(nowTick) / 60.0;
    }

    /** Descriptive motion only; never an inferred intention. */
    public String trend(long nowTick) {
        if (!visible && ageTicks(nowTick) > 5) return "unknown (not currently visible)";
        double speed = Math.sqrt((double) vx * vx + (double) vy * vy);
        if (speed < 0.05) return "stationary";
        String ns = vy < -0.05 ? "north" : vy > 0.05 ? "south" : "";
        String ew = vx < -0.05 ? "west" : vx > 0.05 ? "east" : "";
        String dir = (ns + ew).isEmpty() ? "moving" : ("moving " + (ns + (ns.isEmpty() || ew.isEmpty() ? "" : "-") + ew));
        return dir + " at " + String.format(java.util.Locale.ROOT, "%.1f", speed * 60.0) + " px/s";
    }

    public boolean isStale(long nowTick, long staleTicks) {
        return !visible && ageTicks(nowTick) >= staleTicks;
    }

    public boolean isExpired(long nowTick, long maxAgeTicks) {
        return !visible && ageTicks(nowTick) > maxAgeTicks;
    }

    public void sanitize(long nowTick) {
        if (!isfinite(x) || !isfinite(y)) {
            x = 0f;
            y = 0f;
        }
        if (!isfinite(vx)) vx = 0f;
        if (!isfinite(vy)) vy = 0f;
        if (!isfinite(confidence)) confidence = visible ? 1f : 0.05f;
        if (confidence < 0f) confidence = 0f;
        if (confidence > 1f) confidence = 1f;
        if (lastSeenTick > nowTick) lastSeenTick = nowTick;
        if (firstSeenTick > lastSeenTick) firstSeenTick = lastSeenTick;
    }

    private static boolean isfinite(float v) {
        return !Float.isNaN(v) && !Float.isInfinite(v);
    }
}
