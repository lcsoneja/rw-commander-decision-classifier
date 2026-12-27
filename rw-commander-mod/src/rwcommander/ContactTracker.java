package rwcommander;

import io.github.rwx.mod.api.UnitRuntimeState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Tracks visible and previously seen enemies with honest decay and staleness. */
public final class ContactTracker {
    private final Map<Long, ContactTrack> tracks = new LinkedHashMap<>();
    public long staleTicks = 300;   // 5 s without sight -> stale
    public long maxAgeTicks = 1800; // 30 s without sight -> forgotten

    public void reset() {
        tracks.clear();
    }

    public void update(List<UnitRuntimeState> visibleEnemies, long tick, UnitStatTable table) {
        for (ContactTrack t : tracks.values()) {
            t.visible = false;
        }
        if (visibleEnemies != null) {
            for (UnitRuntimeState u : visibleEnemies) {
                if (u == null || u.getRef() == null) continue;
                long id = u.getRef().getInstanceId();
                float nx = u.getPosition() == null ? 0f : u.getPosition().getX();
                float ny = u.getPosition() == null ? 0f : u.getPosition().getY();
                ContactTrack t = tracks.get(id);
                if (t == null) {
                    t = new ContactTrack(id, u.getTypeId(), tick, nx, ny);
                    tracks.put(id, t);
                } else {
                    long dt = tick - t.lastSeenTick;
                    if (dt > 0 && dt <= 600) {
                        t.vx = (nx - t.x) / (float) dt;
                        t.vy = (ny - t.y) / (float) dt;
                    } else {
                        t.vx = 0f;
                        t.vy = 0f;
                    }
                    t.x = nx;
                    t.y = ny;
                }
                t.visible = true;
                t.lastSeenTick = tick;
                t.seenCount++;
                t.hp = u.getHealth();
                t.maxHp = u.getMaxHealth();
                t.isBuilding = u.isBuilding();
                t.confidence = 1.0f;
                UnitStat stat = table == null ? null : table.get(u.getTypeId());
                t.movement = stat == null ? (u.isBuilding() ? "NONE" : "LAND") : stat.movement;
                t.sanitize(tick);
            }
        }
        List<Long> toRemove = new ArrayList<>();
        for (ContactTrack t : tracks.values()) {
            if (!t.visible) {
                long age = t.ageTicks(tick);
                if (age > maxAgeTicks) {
                    toRemove.add(t.id);
                    continue;
                }
                float decayed = 1.0f - (float) age / (float) Math.max(1L, maxAgeTicks);
                t.confidence = Math.max(0.05f, Math.min(0.99f, decayed));
                t.vx = 0f;
                t.vy = 0f;
                t.sanitize(tick);
            }
        }
        for (Long id : toRemove) tracks.remove(id);
    }

    public ContactTrack tracksGet(long id) {
        return tracks.get(id);
    }

    public List<ContactTrack> all() {
        return new ArrayList<>(tracks.values());
    }

    public List<ContactTrack> visible() {
        List<ContactTrack> out = new ArrayList<>();
        for (ContactTrack t : tracks.values()) if (t.visible) out.add(t);
        return out;
    }

    public List<ContactTrack> remembered() {
        List<ContactTrack> out = new ArrayList<>();
        for (ContactTrack t : tracks.values()) if (!t.visible) out.add(t);
        return out;
    }

    public List<ContactTrack> stale(long nowTick) {
        List<ContactTrack> out = new ArrayList<>();
        for (ContactTrack t : tracks.values()) if (t.isStale(nowTick, staleTicks)) out.add(t);
        return out;
    }

    public ContactTrack nearestVisibleTo(float x, float y) {
        ContactTrack best = null;
        double bestD = Double.MAX_VALUE;
        for (ContactTrack t : tracks.values()) {
            if (!t.visible) continue;
            double d = dist2(x, y, t.x, t.y);
            if (d < bestD) { bestD = d; best = t; }
        }
        return best;
    }

    public ContactTrack nearestStaleTo(float x, float y, long nowTick) {
        ContactTrack best = null;
        double bestD = Double.MAX_VALUE;
        for (ContactTrack t : tracks.values()) {
            if (t.visible || t.ageTicks(nowTick) < staleTicks) continue;
            double d = dist2(x, y, t.x, t.y);
            if (d < bestD) { bestD = d; best = t; }
        }
        return best;
    }

    public int size() {
        return tracks.size();
    }

    public static double dist2(float ax, float ay, float bx, float by) {
        double dx = ax - bx;
        double dy = ay - by;
        return dx * dx + dy * dy;
    }

    public static double dist(float ax, float ay, float bx, float by) {
        return Math.sqrt(dist2(ax, ay, bx, by));
    }
}
