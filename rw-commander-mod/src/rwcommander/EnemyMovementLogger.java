package rwcommander;

import io.github.rwx.mod.api.UnitRuntimeState;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Fog-legal enemy movement monitor.
 * Samples only enemies currently visible to the target team, compares each sample with the
 * previous one, and records whether a movement continues, stops, or changes direction.
 * Writes enemy-movement-<matchId>.jsonl and exposes a short one-line summary for the HUD.
 * It never reveals enemies outside line of sight.
 */
public final class EnemyMovementLogger {
    public static final class Motion {
        public double dx;
        public double dy;
        public double distance;
        public double speed;
        public String heading = "none";
        public boolean moving;
        public boolean continues;
        public boolean stopped;
        public boolean changedDirection;
    }

    private static final class Sample {
        long id;
        String type = "";
        float x;
        float y;
        long tick;
        long since;
        String heading = "none";
        boolean moving;
        double speed;
    }

    private final String logDir;
    private String matchId;
    private final MatchStats stats;
    private final List<String> recentLines = new ArrayList<>();
    private Writer writer;
    private File file;
    private boolean opened = false;
    private String error = "";
    private final Map<Long, Sample> previous = new LinkedHashMap<>();
    private long lastHudTick = Long.MIN_VALUE;
    private long lastSampleTick = -1;

    public EnemyMovementLogger(String logDir, String matchId, MatchStats stats) {
        this.logDir = logDir;
        this.matchId = matchId;
        this.stats = stats;
        File dir = new File(logDir);
        if (!dir.exists()) dir.mkdirs();
        this.file = new File(dir, "enemy-movement-" + matchId + ".jsonl");
    }

    public File file() {
        return file;
    }

    public boolean isEnabled() {
        return opened && writer != null;
    }

    public String error() {
        return error;
    }

    public List<String> recentLines() {
        return recentLines;
    }

    /** Resets for a new match: closes the old file and clears previous samples. */
    public synchronized void reset(String newMatchId, MatchStats newStats) {
        close();
        matchId = newMatchId;
        File dir = new File(logDir);
        if (!dir.exists()) dir.mkdirs();
        file = new File(dir, "enemy-movement-" + matchId + ".jsonl");
        opened = false;
        writer = null;
        error = "";
        previous.clear();
        recentLines.clear();
        lastHudTick = Long.MIN_VALUE;
        lastSampleTick = -1;
    }

    /**
     * Pure motion comparison used by the monitor and by the regression probe.
     * heading is one of none, north, north-east, east, south-east, south, south-west, west, north-west.
     */
    public static Motion classifyMotion(float prevX, float prevY, long prevTick, String prevHeading,
                                         boolean prevMoving, float x, float y, long tick,
                                         double movingThresholdPxPerSec) {
        Motion m = new Motion();
        if (tick <= prevTick) return m;
        double dtSec = (tick - prevTick) / 60.0;
        if (dtSec <= 0) return m;
        m.dx = x - prevX;
        m.dy = y - prevY;
        m.distance = Math.sqrt(m.dx * m.dx + m.dy * m.dy);
        m.speed = m.distance / dtSec;
        m.moving = m.speed >= movingThresholdPxPerSec && m.distance >= 0.5;
        if (m.distance >= 0.5) m.heading = compass(m.dx, m.dy);
        m.continues = prevMoving && m.moving && prevHeading != null && prevHeading.equals(m.heading);
        m.stopped = prevMoving && !m.moving;
        m.changedDirection = prevMoving && m.moving && prevHeading != null && !prevHeading.equals(m.heading);
        return m;
    }

    /** 8-way compass direction for a displacement vector. */
    public static String compass(double dx, double dy) {
        if (Math.abs(dx) < 1e-9 && Math.abs(dy) < 1e-9) return "none";
        double deg = Math.toDegrees(Math.atan2(dy, dx)); // 0 = east, 90 = south (screen y grows downward)
        if (deg < 0) deg += 360.0;
        if (deg >= 337.5 || deg < 22.5) return "east";
        if (deg < 67.5) return "south-east";
        if (deg < 112.5) return "south";
        if (deg < 157.5) return "south-west";
        if (deg < 202.5) return "west";
        if (deg < 247.5) return "north-west";
        if (deg < 292.5) return "north";
        return "north-east";
    }

    /**
     * Takes one fog-legal sample from a snapshot of currently visible enemies.
     * Returns a compact HUD line when something happened (or null when nothing changed / throttled).
     */
    public synchronized String update(ObservationSnapshot snap, CommanderConfig cfg, String teamPrefix) {
        if (snap == null) return null;
        Map<Long, UnitRuntimeState> current = new LinkedHashMap<>();
        for (UnitRuntimeState e : snap.visibleEnemies) {
            if (e == null || e.getRef() == null || e.getPosition() == null) continue;
            current.put(e.getRef().getInstanceId(), e);
        }
        List<String> events = new ArrayList<>();
        List<String> lostEvents = new ArrayList<>();
        int movingCount = 0;
        int newCount = 0;
        Map<Long, Sample> nextPrevious = new LinkedHashMap<>();

        for (Map.Entry<Long, UnitRuntimeState> entry : current.entrySet()) {
            long id = entry.getKey();
            UnitRuntimeState u = entry.getValue();
            float x = u.getPosition().getX();
            float y = u.getPosition().getY();
            Sample prev = previous.get(id);
            Sample now = new Sample();
            now.id = id;
            now.type = u.getTypeId() == null ? "unknown" : u.getTypeId();
            now.x = x;
            now.y = y;
            now.tick = snap.tick;
            now.since = prev == null ? snap.tick : prev.since;
            Motion m = prev == null ? new Motion()
                    : classifyMotion(prev.x, prev.y, prev.tick, prev.heading, prev.moving, x, y, snap.tick, cfg.enemyMovingThreshold);
            now.moving = m.moving;
            now.speed = m.speed;
            now.heading = m.heading;
            String status = prev == null ? "new" : "visible";
            if (prev == null) newCount++;
            if (m.moving) movingCount++;
            stats.enemyObserved++;
            if (m.moving) stats.enemyMovingSamples++;
            if (m.continues) stats.enemyContinuesCount++;
            if (m.stopped) stats.enemyStoppedCount++;
            if (m.changedDirection) stats.enemyDirectionChanges++;

            StringBuilder ev = new StringBuilder(160);
            ev.append("{\"id\":").append(id);
            ev.append(",\"type\":").append(DecisionJournal.str(now.type));
            ev.append(",\"status\":").append(DecisionJournal.str(status));
            ev.append(",\"pos\":{\"x\":").append(DecisionJournal.num(x)).append(",\"y\":").append(DecisionJournal.num(y)).append("}");
            ev.append(",\"dx\":").append(DecisionJournal.num(m.dx));
            ev.append(",\"dy\":").append(DecisionJournal.num(m.dy));
            ev.append(",\"distance\":").append(DecisionJournal.num(m.distance));
            ev.append(",\"speedPxPerSec\":").append(DecisionJournal.num(m.speed));
            ev.append(",\"heading\":").append(DecisionJournal.str(now.heading));
            ev.append(",\"moving\":").append(m.moving);
            ev.append(",\"continues\":").append(m.continues);
            ev.append(",\"stopped\":").append(m.stopped);
            ev.append(",\"changedDirection\":").append(m.changedDirection);
            ev.append(",\"stillVisible\":true}");
            events.add(ev.toString());
            nextPrevious.put(id, now);
        }

        // Previously visible enemies that are no longer visible in this sample.
        for (Iterator<Map.Entry<Long, Sample>> it = previous.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Long, Sample> entry = it.next();
            Sample prev = entry.getValue();
            if (current.containsKey(entry.getKey())) continue;
            stats.enemyLostCount++;
            StringBuilder ev = new StringBuilder(160);
            ev.append("{\"id\":").append(prev.id);
            ev.append(",\"type\":").append(DecisionJournal.str(prev.type));
            ev.append(",\"status\":\"lost-sight\"");
            ev.append(",\"pos\":{\"x\":").append(DecisionJournal.num(prev.x)).append(",\"y\":").append(DecisionJournal.num(prev.y)).append("}");
            ev.append(",\"lastHeading\":").append(DecisionJournal.str(prev.heading));
            ev.append(",\"lastSpeedPxPerSec\":").append(DecisionJournal.num(prev.speed));
            ev.append(",\"wasMoving\":").append(prev.moving);
            ev.append(",\"ticksSinceLastSeen\":").append(Math.max(0, snap.tick - prev.tick));
            ev.append(",\"movingUnknownAfterLoss\":").append(prev.moving);
            ev.append(",\"stillVisible\":false}");
            lostEvents.add(ev.toString());
        }

        previous.clear();
        previous.putAll(nextPrevious);
        lastSampleTick = snap.tick;

        if (events.isEmpty() && lostEvents.isEmpty()) return null;

        stats.enemySamples++;
        writeLine(snap.tick, snap.targetTeam, current.size(), movingCount, newCount, events, lostEvents);

        String hud = buildHudLine(current.size(), movingCount, newCount, events, lostEvents);
        stats.lastEnemyLine = hud;
        recentLines.add(hud);
        while (recentLines.size() > 10) recentLines.remove(0);
        if (lastHudTick != Long.MIN_VALUE && snap.tick - lastHudTick < cfg.enemyHudTicks) return null;
        lastHudTick = snap.tick;
        return teamPrefix + "EYE " + hud;
    }

    private void writeLine(long tick, int team, int visibleCount, int movingCount, int newCount,
                            List<String> events, List<String> lostEvents) {
        if (!opened) {
            opened = true;
            try {
                writer = new OutputStreamWriter(new FileOutputStream(file, true), StandardCharsets.UTF_8);
                stats.enemyLogPath = file.getAbsolutePath();
            } catch (Throwable t) {
                writer = null;
                error = String.valueOf(t);
                return;
            }
        }
        if (writer == null) return;
        StringBuilder sb = new StringBuilder(512);
        sb.append("{\"tick\":").append(tick);
        sb.append(",\"matchId\":").append(DecisionJournal.str(matchId));
        sb.append(",\"ts\":").append(DecisionJournal.str(new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", Locale.ROOT).format(new Date())));
        sb.append(",\"team\":").append(team);
        sb.append(",\"visibleCount\":").append(visibleCount);
        sb.append(",\"movingCount\":").append(movingCount);
        sb.append(",\"newCount\":").append(newCount);
        sb.append(",\"lostCount\":").append(lostEvents.size());
        sb.append(",\"enemies\":[");
        for (int i = 0; i < events.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(events.get(i));
        }
        sb.append("],\"lost\":[");
        for (int i = 0; i < lostEvents.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(lostEvents.get(i));
        }
        sb.append("]}\n");
        try {
            writer.write(sb.toString());
            writer.flush();
        } catch (IOException e) {
            error = String.valueOf(e);
            try { writer.close(); } catch (Throwable ignored) { }
            writer = null;
        }
    }

    private static String buildHudLine(int visibleCount, int movingCount, int newCount,
                                        List<String> events, List<String> lostEvents) {
        StringBuilder sb = new StringBuilder();
        sb.append(visibleCount).append(" visible");
        if (newCount > 0) sb.append(", ").append(newCount).append(" new");
        sb.append(", ").append(movingCount).append(" moving");
        int shown = 0;
        for (String ev : events) {
            if (shown >= 3) { sb.append(" | ..."); break; }
            String type = field(ev, "type");
            String status = field(ev, "status");
            String heading = field(ev, "heading");
            String speed = numField(ev, "speedPxPerSec");
            boolean moving = ev.contains("\"moving\":true");
            boolean continues = ev.contains("\"continues\":true");
            boolean stopped = ev.contains("\"stopped\":true");
            boolean changed = ev.contains("\"changedDirection\":true");
            sb.append(" | ");
            if ("new".equals(status)) sb.append("NEW ");
            sb.append(type);
            if (moving) {
                sb.append(" moving ").append(heading).append(" ").append(Math.round(Double.parseDouble(speed))).append("px/s");
                if (continues) sb.append(" (continues)");
                if (changed) sb.append(" (turned)");
            } else if (stopped) {
                sb.append(" stopped");
            } else {
                sb.append(" stationary");
            }
            shown++;
        }
        for (String ev : lostEvents) {
            if (shown >= 4) { sb.append(" | ..."); break; }
            sb.append(" | LOST ").append(field(ev, "type")).append(" (last ")
                    .append(field(ev, "lastHeading")).append(" ")
                    .append(Math.round(Double.parseDouble(numField(ev, "lastSpeedPxPerSec")))).append("px/s)");
            shown++;
        }
        return sb.toString();
    }

    private static String field(String json, String name) {
        String key = "\"" + name + "\":\"";
        int i = json.indexOf(key);
        if (i < 0) return "?";
        int start = i + key.length();
        int end = json.indexOf('"', start);
        return end < 0 ? "?" : json.substring(start, end);
    }

    private static String numField(String json, String name) {
        String key = "\"" + name + "\":";
        int i = json.indexOf(key);
        if (i < 0) return "0";
        int start = i + key.length();
        int end = start;
        while (end < json.length() && (Character.isDigit(json.charAt(end)) || json.charAt(end) == '.' || json.charAt(end) == '-')) end++;
        return json.substring(start, end);
    }

    public synchronized void close() {
        try {
            if (writer != null) {
                writer.flush();
                writer.close();
            }
        } catch (Throwable ignored) {
        }
        writer = null;
    }
}
