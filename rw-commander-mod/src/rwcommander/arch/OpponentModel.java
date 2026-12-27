package rwcommander.arch;

import io.github.rwx.mod.api.UnitRuntimeState;
import rwcommander.CounterMatrix;
import rwcommander.ObservationSnapshot;
import rwcommander.UnitStatTable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Estimates per-team threat and intent from visible contacts only.
 * No global information is used: hidden teams keep their last estimate with decayed confidence.
 */
public final class OpponentModel {
    public static final double BASE_ALERT_RADIUS = 800.0;
    public static final long STALE_MS = 30_000L; // 30 s in game ticks (~60 ticks/s)
    public static final long STALE_TICKS = 1800L;

    private static final class TeamMemory {
        long tick;
        double centroidX;
        double centroidY;
        double nearestDistanceToBase;
        double power;
        int count;
        String lastLabel = OpponentIntent.UNKNOWN;
        String lastEvidence = "";
        double lastConfidence;
        Map<Long, Double> distById = new HashMap<>();
    }

    private final Map<Integer, TeamMemory> memory = new LinkedHashMap<>();

    public void reset() {
        memory.clear();
    }

    public void resetMatch() {
        memory.clear();
    }

    public ThreatSummary summarize(ObservationSnapshot snap, ModProfile profile, UnitStatTable table) {
        if (snap == null) {
            return new ThreatSummary(0, 0, 0, 0, 0, 0, 0, BASE_ALERT_RADIUS, 0, 0, 0, 0, false,
                    new LinkedHashMap<>(), Collections.emptyList(), "no snapshot");
        }
        double power = 0, armored = 0, air = 0, dps = 0, hp = 0, nearBase = 0;
        int count = 0;
        double sx = 0, sy = 0;
        double nearest = Double.MAX_VALUE;
        Map<Integer, Integer> byTeam = new TreeMap<>();
        List<ClusterAcc> clusters = new ArrayList<>();
        for (UnitRuntimeState u : snap.visibleEnemies) {
            if (u == null || u.getPosition() == null) continue;
            float x = u.getPosition().getX();
            float y = u.getPosition().getY();
            int teamId = u.getRef() == null ? -1 : u.getRef().getTeamId();
            byTeam.merge(teamId, 1, Integer::sum);
            UnitProfile p = profile == null ? null : profile.get(u.getTypeId());
            double unitPower = p != null && p.cost > 0 ? p.cost : powerOf(snap.counters, u.getTypeId());
            boolean isAir = u.getAirborne() || (p != null && "AIR".equals(p.movementType));
            boolean isArmored = p != null && (p.armor >= 5.0 || p.maxHp >= 1500.0);
            double unitDps = p != null ? p.totalDps() : 0.0;
            double unitHp = p != null ? p.effectiveHp() : Math.max(0.0, u.getMaxHealth());
            double distBase = Math.hypot(x - snap.baseX, y - snap.baseY);
            power += unitPower;
            if (isArmored) armored += unitPower;
            if (isAir) air += unitPower;
            dps += unitDps;
            hp += unitHp;
            if (distBase <= BASE_ALERT_RADIUS) nearBase += unitPower;
            count++;
            sx += x;
            sy += y;
            if (distBase < nearest) nearest = distBase;
            ClusterAcc match = null;
            for (ClusterAcc c : clusters) {
                if (Math.hypot(c.x / c.count - x, c.y / c.count - y) <= 400.0) {
                    match = c;
                    break;
                }
            }
            if (match == null) {
                match = new ClusterAcc();
                clusters.add(match);
            }
            match.x += x;
            match.y += y;
            match.count++;
            match.power += unitPower;
        }
        if (count == 0) {
            return new ThreatSummary(0, 0, 0, 0, 0, 0, 0, BASE_ALERT_RADIUS, 0, 0, 0, 0, false,
                    byTeam, Collections.emptyList(), "no visible enemy units");
        }
        double cx = sx / count;
        double cy = sy / count;
        List<ThreatSummary.Cluster> outClusters = new ArrayList<>();
        double mainStrength = 0;
        for (ClusterAcc c : clusters) {
            double ccx = c.x / c.count;
            double ccy = c.y / c.count;
            double d = Math.hypot(ccx - snap.baseX, ccy - snap.baseY);
            outClusters.add(new ThreatSummary.Cluster(ccx, ccy, c.count, c.power, d));
            if (c.power > mainStrength) mainStrength = c.power;
        }
        String evidence = "visible units=" + count
                + " teams=" + byTeam
                + " power=" + String.format(java.util.Locale.ROOT, "%.0f", power)
                + " nearestToBase=" + String.format(java.util.Locale.ROOT, "%.0f", nearest)
                + " nearBasePower=" + String.format(java.util.Locale.ROOT, "%.0f", nearBase);
        return new ThreatSummary(power, armored, air, dps, hp, count, nearBase, BASE_ALERT_RADIUS,
                nearest, cx, cy, mainStrength, true, byTeam, outClusters, evidence);
    }

    /**
     * Updates per-team intent estimates. Teams that are no longer visible keep their
     * last estimate with exponentially decayed confidence for up to STALE_TICKS.
     */
    public List<OpponentIntent> update(ObservationSnapshot snap, ThreatSummary threat, ModProfile profile,
                                        UnitStatTable table) {
        List<OpponentIntent> out = new ArrayList<>();
        if (snap == null) return out;
        long tick = snap.tick;
        Map<Integer, List<UnitRuntimeState>> byTeam = new TreeMap<>();
        for (UnitRuntimeState u : snap.visibleEnemies) {
            if (u == null || u.getPosition() == null || u.getRef() == null) continue;
            byTeam.computeIfAbsent(u.getRef().getTeamId(), k -> new ArrayList<>()).add(u);
        }
        for (Map.Entry<Integer, List<UnitRuntimeState>> e : byTeam.entrySet()) {
            int teamId = e.getKey();
            List<UnitRuntimeState> units = e.getValue();
            TeamMemory prev = memory.get(teamId);
            TeamMemory mem = new TeamMemory();
            mem.tick = tick;
            double sx = 0, sy = 0, power = 0, nearest = Double.MAX_VALUE;
            double prevNearest = prev == null ? Double.NaN : prev.nearestDistanceToBase;
            int advancing = 0, retreating = 0, moved = 0;
            for (UnitRuntimeState u : units) {
                float x = u.getPosition().getX();
                float y = u.getPosition().getY();
                UnitProfile p = profile == null ? null : profile.get(u.getTypeId());
                double unitPower = p != null && p.cost > 0 ? p.cost : powerOf(snap.counters, u.getTypeId());
                double d = Math.hypot(x - snap.baseX, y - snap.baseY);
                sx += x;
                sy += y;
                power += unitPower;
                if (d < nearest) nearest = d;
                mem.distById.put(u.getRef().getInstanceId(), d);
                if (prev != null) {
                    Double pd = prev.distById.get(u.getRef().getInstanceId());
                    if (pd != null) {
                        double delta = d - pd;
                        if (Math.abs(delta) >= 10.0) {
                            moved++;
                            if (delta < 0) advancing++;
                            else retreating++;
                        }
                    }
                }
            }
            int n = units.size();
            mem.centroidX = sx / n;
            mem.centroidY = sy / n;
            mem.nearestDistanceToBase = nearest;
            mem.power = power;
            mem.count = n;
            double dNearest = Double.isNaN(prevNearest) ? 0.0 : nearest - prevNearest;
            double retreatFrac = moved == 0 ? 0.0 : retreating / (double) moved;
            double advanceFrac = moved == 0 ? 0.0 : advancing / (double) moved;

            // Visible enemy building centroid (if any) is used for a defend-base estimate.
            double bx = 0, by = 0;
            int bCount = 0;
            double maxScout = 0, avgMobility = 0;
            int combatCount = 0;
            for (UnitRuntimeState u : units) {
                UnitProfile p = profile == null ? null : profile.get(u.getTypeId());
                if (u.isBuilding() && u.getPosition() != null) {
                    bx += u.getPosition().getX();
                    by += u.getPosition().getY();
                    bCount++;
                }
                if (p != null) {
                    maxScout = Math.max(maxScout, p.capability("vision_scout"));
                    if (p.canAttack && !u.isBuilding()) {
                        avgMobility += p.capability("mobility");
                        combatCount++;
                    }
                }
            }
            if (combatCount > 0) avgMobility /= combatCount;
            boolean nearOwnBuildings = bCount > 0
                    && Math.hypot(mem.centroidX - bx / bCount, mem.centroidY - by / bCount) <= 450.0;

            String label;
            StringBuilder why = new StringBuilder();
            why.append("units=").append(n)
                    .append(" power=").append(String.format(java.util.Locale.ROOT, "%.0f", power))
                    .append(" nearest=").append(String.format(java.util.Locale.ROOT, "%.0f", nearest))
                    .append(" dNearest=").append(String.format(java.util.Locale.ROOT, "%.0f", dNearest))
                    .append(" advanceFrac=").append(String.format(java.util.Locale.ROOT, "%.2f", advanceFrac))
                    .append(" retreatFrac=").append(String.format(java.util.Locale.ROOT, "%.2f", retreatFrac));
            if (nearest <= BASE_ALERT_RADIUS || (nearest <= BASE_ALERT_RADIUS * 1.5 && dNearest <= -20.0)) {
                label = OpponentIntent.ATTACK_BASE;
                why.append("; enemy within base alert radius or closing in");
            } else if (nearOwnBuildings && retreatFrac >= 0.5) {
                label = OpponentIntent.DEFEND_BASE;
                why.append("; units pulling back near own buildings");
            } else if (moved >= 3 && retreatFrac >= 0.5) {
                label = OpponentIntent.RETREAT;
                why.append("; majority of moving units increased distance to base");
            } else if (n <= 6 && combatCount > 0 && avgMobility >= 0.5 && dNearest < 0) {
                label = OpponentIntent.HARASS;
                why.append("; small fast group approaching");
            } else if (n <= 3 && maxScout >= 0.55 && avgMobility >= 0.4) {
                label = OpponentIntent.SCOUT;
                why.append("; few highly mobile low-cost units");
            } else if (nearOwnBuildings) {
                label = OpponentIntent.DEFEND_BASE;
                why.append("; combat units near own visible buildings");
            } else if (dNearest <= -20.0 && advanceFrac >= 0.4) {
                label = OpponentIntent.ATTACK_BASE;
                why.append("; majority of moving units closing in on base");
            } else if (hasBuilders(units, profile) || bCount > 0) {
                label = OpponentIntent.EXPAND;
                why.append("; visible builders or buildings");
            } else {
                label = OpponentIntent.UNKNOWN;
                why.append("; insufficient trend evidence");
            }
            double conf = 0.45 + Math.min(0.35, 0.05 * n) + (prev != null ? 0.10 : 0.0)
                    + (nearest <= BASE_ALERT_RADIUS ? 0.10 : 0.0);
            conf = Math.max(0.05, Math.min(0.95, conf));
            mem.lastLabel = label;
            mem.lastEvidence = why.toString();
            mem.lastConfidence = conf;
            memory.put(teamId, mem);
            out.add(new OpponentIntent(teamId, label, conf, true, tick, power, n, nearest,
                    mem.centroidX, mem.centroidY, dNearest, retreatFrac, advanceFrac, why.toString()));
        }

        // Remembered/hidden teams: decay and never invent new intent.
        for (Map.Entry<Integer, TeamMemory> e : memory.entrySet()) {
            int teamId = e.getKey();
            if (byTeam.containsKey(teamId)) continue;
            TeamMemory mem = e.getValue();
            long age = Math.max(0L, tick - mem.tick);
            if (age > STALE_TICKS) continue;
            double decay = Math.exp(-age / 900.0);
            double conf = mem.lastConfidence * decay;
            if (conf < 0.05) continue;
            String evidence = "not visible; last seen " + (age / 60) + "s ago; last evidence: " + mem.lastEvidence;
            out.add(new OpponentIntent(teamId, mem.lastLabel, conf, false, mem.tick, mem.power, mem.count,
                    mem.nearestDistanceToBase, mem.centroidX, mem.centroidY, 0.0, 0.0, 0.0, evidence));
        }
        Collections.sort(out, (a, b) -> Integer.compare(a.teamId, b.teamId));
        return out;
    }

    private static boolean hasBuilders(List<UnitRuntimeState> units, ModProfile profile) {
        for (UnitRuntimeState u : units) {
            if (u.isBuilder()) return true;
            UnitProfile p = profile == null ? null : profile.get(u.getTypeId());
            if (p != null && p.isBuilder) return true;
        }
        return false;
    }

    private static double powerOf(CounterMatrix counters, String typeId) {
        if (counters != null) return counters.power(typeId);
        return 300.0;
    }

    private static final class ClusterAcc {
        double x;
        double y;
        int count;
        double power;
    }

    public static String describe(List<OpponentIntent> intents) {
        if (intents == null || intents.isEmpty()) return "no opponent intent estimates";
        StringBuilder sb = new StringBuilder();
        for (OpponentIntent i : intents) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append(i.summary());
        }
        return sb.toString();
    }
}
