package rwcommander;

import io.github.rwx.mod.api.UnitRuntimeState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Builds the bounded (<= ~512 token) natural-language situation summary given to the classifier. */
public final class SituationSummarizer {
    private final CommanderConfig cfg;

    public SituationSummarizer(CommanderConfig cfg) {
        this.cfg = cfg;
    }

    public String summarize(ObservationSnapshot snap) {
        List<String> lines = new ArrayList<>();
        lines.add("Situation at tick " + snap.tick + " (" + String.format(java.util.Locale.ROOT, "%.1f", snap.tick / 60.0) + " s).");

        // Economy
        int knownPools = snap.knownPools.size();
        int unclaimed = 0;
        for (ObservationSnapshot.PoolInfo p : snap.knownPools) if (!p.claimed) unclaimed++;
        lines.add("Economy: " + Math.round(snap.credits) + " credits, " + Math.round(snap.incomePerMin)
                + " net credits change per minute, " + knownPools + " known resource pools (" + unclaimed + " unclaimed).");

        // Own forces
        Map<String, Integer> ownCounts = new LinkedHashMap<>();
        int buildings = 0;
        int builders = 0;
        for (UnitRuntimeState u : snap.own) {
            if (u.isBuilding()) buildings++;
            if (u.isBuilder() && !u.isBuilding()) builders++;
            String key = u.getTypeId();
            Integer prev = ownCounts.get(key);
            ownCounts.put(key, prev == null ? 1 : prev + 1);
        }
        lines.add("Own forces: " + buildings + " buildings, " + builders + " builders, " + snap.ownCombatUnits().size()
                + " combat units, total combat power " + Math.round(snap.ownCombatPower()) + ". Types: " + counts(ownCounts) + ".");

        // Visible enemies
        if (snap.visibleEnemies.isEmpty()) {
            lines.add("Visible enemies: none in line of sight.");
        } else {
            lines.add("Visible enemies (" + snap.visibleEnemies.size() + ", total power " + Math.round(snap.visibleEnemyPower()) + "):");
            int shown = 0;
            for (UnitRuntimeState e : snap.visibleEnemies) {
                if (shown++ >= 8) { lines.add("- ... and " + (snap.visibleEnemies.size() - 8) + " more."); break; }
                double d = ContactTracker.dist(e.getPosition().getX(), e.getPosition().getY(), snap.baseX, snap.baseY);
                ContactTrack t = snap.tracker.tracksGet(e.getRef().getInstanceId());
                lines.add("- " + e.getTypeId() + " hp " + Math.round(e.getHealth()) + "/" + Math.round(e.getMaxHealth())
                        + " at " + Math.round(d) + " px from base, " + (t == null ? "stationary" : t.trend(snap.tick)) + ".");
            }
        }

        // Counters (computed by mechanics code, never by the classifier)
        if (!snap.visibleEnemies.isEmpty() && snap.counterPicksByEnemyType != null) {
            for (Map.Entry<String, List<CounterMatrix.Pick>> e : snap.counterPicksByEnemyType.entrySet()) {
                List<CounterMatrix.Pick> picks = e.getValue();
                if (picks == null || picks.isEmpty()) {
                    lines.add("No known counter in library for " + e.getKey() + ".");
                    continue;
                }
                StringBuilder sb = new StringBuilder("Counters for " + e.getKey() + ": ");
                int n = Math.min(3, picks.size());
                for (int i = 0; i < n; i++) {
                    if (i > 0) sb.append(", ");
                    sb.append(picks.get(i).typeId).append(" (score ")
                            .append(String.format(java.util.Locale.ROOT, "%.2f", picks.get(i).score)).append(")");
                }
                lines.add(sb.append(".").toString());
            }
        }

        // Remembered tracks (not visible now)
        List<ContactTrack> remembered = snap.tracker.remembered();
        if (!remembered.isEmpty()) {
            lines.add("Not visible now (remembered, could be outdated):");
            int shown = 0;
            for (ContactTrack t : remembered) {
                if (shown++ >= 5) { lines.add("- ... and " + (remembered.size() - 5) + " more."); break; }
                lines.add("- " + t.typeId + " last seen " + String.format(java.util.Locale.ROOT, "%.1f", t.ageSeconds(snap.tick))
                        + " s ago, confidence " + String.format(java.util.Locale.ROOT, "%.2f", t.confidence)
                        + ", " + Math.round(ContactTracker.dist(t.x, t.y, snap.baseX, snap.baseY)) + " px from base.");
            }
        }

        // Constraints reminder
        String fogText = (snap.fogNote != null && snap.fogNote.contains("fog disabled"))
                ? "the fog of war is disabled on this map, but only currently observed facts are listed"
                : "the fog of war limits sight, so only what the team can see or remembers is listed";
        lines.add("Rules: " + fogText + "; only legal and priced options are supplied; commander decisions happen every "
                + String.format(java.util.Locale.ROOT, "%.1f", cfg.tickIntervalTicks / 60.0) + " s.");

        // Word cap
        StringBuilder out = new StringBuilder();
        int words = 0;
        boolean truncated = false;
        for (String line : lines) {
            String[] w = line.trim().split("\\s+");
            if (words + w.length > cfg.maxSummaryWords) {
                int room = cfg.maxSummaryWords - words;
                if (room > 0) {
                    for (int i = 0; i < w.length && i < room; i++) {
                        if (out.length() > 0) out.append(' ');
                        out.append(w[i]);
                        words++;
                    }
                }
                truncated = true;
                break;
            }
            if (out.length() > 0) out.append('\n');
            out.append(line);
            words += w.length;
        }
        if (truncated) out.append(" [truncated]");
        snap.summaryText = out.toString();
        snap.summaryWords = words;
        return snap.summaryText;
    }

    private static String counts(Map<String, Integer> m) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Integer> e : m.entrySet()) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(e.getValue()).append("x ").append(e.getKey());
        }
        return sb.toString();
    }
}
