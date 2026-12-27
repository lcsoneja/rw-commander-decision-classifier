package rwcommander.arch;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Layer 1 (cont.): derives geography from the terrain grid only.
 * Detects map domain, land components, narrow passages (chokepoints), resource-pool clusters,
 * critical zones, retreat anchor, rally point and flank corridors.
 */
public final class TacticalMapAnalyzer {
    private static final int MAX_POINTS = 64;

    private static final class Cluster {
        double sx;
        double sy;
        int count;
        int passableSum;

        void add(int tx, int ty, int passable) {
            sx += tx;
            sy += ty;
            count++;
            passableSum += passable;
        }

        float cx() {
            return (float) (sx / Math.max(1, count));
        }

        float cy() {
            return (float) (sy / Math.max(1, count));
        }
    }

    public static TacticalMapState analyze(TerrainGrid terrain) {
        if (terrain == null || !terrain.isAvailable()) return analyze(terrain, 0f, 0f, false);
        return analyze(terrain, terrain.worldWidth() / 2f, terrain.worldHeight() / 2f, false);
    }

    public static TacticalMapState analyze(TerrainGrid terrain, float baseX, float baseY) {
        return analyze(terrain, baseX, baseY, true);
    }

    private static TacticalMapState analyze(TerrainGrid terrain, float baseX, float baseY, boolean hasBase) {
        if (terrain == null || !terrain.isAvailable()) {
            return TacticalMapState.unavailable(terrain == null ? "null terrain" : terrain.error());
        }
        int w = terrain.width();
        int h = terrain.height();
        float passFrac = terrain.passableFraction();
        float waterFrac = (float) (terrain.count(TerrainGrid.WATER) / (double) Math.max(1, w * h));
        int landComponents = terrain.componentCount("LAND");

        String domain;
        if (waterFrac >= 0.70f) domain = TacticalMapState.DOMAIN_NAVAL;
        else if (landComponents >= 2 && waterFrac >= 0.12f) domain = TacticalMapState.DOMAIN_ISLAND;
        else if (waterFrac >= 0.05f) domain = TacticalMapState.DOMAIN_MIXED;
        else domain = TacticalMapState.DOMAIN_LAND;

        // Chokepoint clusters: narrow passages of walkable land.
        List<Cluster> clusters = new ArrayList<>();
        for (int ty = 1; ty < h - 1; ty += 2) {
            for (int tx = 1; tx < w - 1; tx += 2) {
                if (!terrain.isPassable(tx, ty)) continue;
                int passable = 0;
                for (int dy = -2; dy <= 2; dy++) {
                    for (int dx = -2; dx <= 2; dx++) {
                        if (terrain.isPassable(tx + dx, ty + dy)) passable++;
                    }
                }
                if (passable < 4 || passable > 14) continue;
                Cluster match = null;
                for (Cluster c : clusters) {
                    double dx = c.cx() - tx;
                    double dy = c.cy() - ty;
                    if (dx * dx + dy * dy <= 25.0) {
                        match = c;
                        break;
                    }
                }
                if (match == null) {
                    match = new Cluster();
                    clusters.add(match);
                }
                match.add(tx, ty, passable);
            }
        }

        List<TacticalMapState.ChokePoint> chokes = new ArrayList<>();
        for (Cluster c : clusters) {
            float cx = c.cx();
            float cy = c.cy();
            float avgPassable = c.passableSum / (float) Math.max(1, c.count);
            float widthTiles = Math.max(1.0f, avgPassable / 5.0f);
            float openness = (float) Math.min(1.0, avgPassable / 25.0);
            float importance = c.count * (1.0f - openness);
            int cxTile = Math.max(0, Math.min(w - 1, Math.round(cx)));
            int cyTile = Math.max(0, Math.min(h - 1, Math.round(cy)));
            chokes.add(new TacticalMapState.ChokePoint(cxTile, cyTile, terrain.worldX(cxTile),
                    terrain.worldY(cyTile), widthTiles, importance));
        }
        chokes.sort(Comparator
                .comparingDouble((TacticalMapState.ChokePoint c) -> c.importance).reversed()
                .thenComparingDouble(c -> c.worldX)
                .thenComparingDouble(c -> c.worldY));
        if (chokes.size() > MAX_POINTS) chokes = new ArrayList<>(chokes.subList(0, MAX_POINTS));

        // Resource-pool clusters.
        List<float[]> resources = new ArrayList<>();
        List<Cluster> resClusters = new ArrayList<>();
        for (int ty = 0; ty < h; ty++) {
            for (int tx = 0; tx < w; tx++) {
                if (!terrain.isResource(tx, ty)) continue;
                Cluster match = null;
                for (Cluster c : resClusters) {
                    double dx = c.cx() - tx;
                    double dy = c.cy() - ty;
                    if (dx * dx + dy * dy <= 25.0) {
                        match = c;
                        break;
                    }
                }
                if (match == null) {
                    match = new Cluster();
                    resClusters.add(match);
                }
                match.add(tx, ty, 1);
            }
        }
        for (Cluster c : resClusters) {
            int nx = Math.max(0, Math.min(w - 1, Math.round(c.cx())));
            int ny = Math.max(0, Math.min(h - 1, Math.round(c.cy())));
            resources.add(new float[]{terrain.worldX(nx), terrain.worldY(ny)});
            if (resources.size() >= MAX_POINTS) break;
        }

        // Critical zones = resources + chokepoints, ranked by derived score.
        List<TacticalMapState.CriticalZone> zones = new ArrayList<>();
        for (float[] r : resources) zones.add(new TacticalMapState.CriticalZone("resource", r[0], r[1], 1.0f));
        for (TacticalMapState.ChokePoint c : chokes) {
            zones.add(new TacticalMapState.CriticalZone("chokepoint", c.worldX, c.worldY,
                    Math.max(0.1f, Math.min(1.0f, c.importance / 10.0f))));
        }

        String domainMovement = TacticalMapState.DOMAIN_NAVAL.equals(domain) ? "WATER" : "LAND";
        float bx = hasBase ? baseX : terrain.worldX(w / 2);
        float by = hasBase ? baseY : terrain.worldY(h / 2);
        float[] retreat = nearestTraversable(terrain, domainMovement, bx, by);
        float[] rally = rallyPoint(terrain, domainMovement, bx, by, w, h);
        List<float[]> flanks = flankCorridors(terrain, domainMovement, bx, by, w, h);

        return new TacticalMapState(terrain, chokes, resources, passFrac, terrain.source(),
                "terrainGrid " + w + "x" + h, domain, waterFrac, landComponents, retreat, rally, flanks, zones);
    }

    private static float[] nearestTraversable(TerrainGrid terrain, String movement, float wx, float wy) {
        int cx = terrain.tileX(wx);
        int cy = terrain.tileY(wy);
        for (int r = 0; r <= Math.max(terrain.width(), terrain.height()); r++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dx = -r; dx <= r; dx++) {
                    if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
                    int tx = cx + dx;
                    int ty = cy + dy;
                    if (tx < 0 || ty < 0 || tx >= terrain.width() || ty >= terrain.height()) continue;
                    if (terrain.traversable(movement, tx, ty)) {
                        return new float[]{terrain.worldX(tx), terrain.worldY(ty)};
                    }
                }
            }
        }
        return new float[]{wx, wy};
    }

    private static float[] rallyPoint(TerrainGrid terrain, String movement, float bx, float by, int w, int h) {
        float cx = terrain.worldX(w / 2);
        float cy = terrain.worldY(h / 2);
        double dx = cx - bx;
        double dy = cy - by;
        double len = Math.hypot(dx, dy);
        if (len > 1e-3) {
            float rx = bx + (float) (dx / len * Math.min(600.0, len * 0.5));
            float ry = by + (float) (dy / len * Math.min(600.0, len * 0.5));
            return nearestTraversable(terrain, movement, rx, ry);
        }
        return nearestTraversable(terrain, movement, bx, by);
    }

    private static List<float[]> flankCorridors(TerrainGrid terrain, String movement, float bx, float by,
                                                  int w, int h) {
        List<float[]> out = new ArrayList<>();
        float[][] goals = {
                {terrain.worldX(w / 5), terrain.worldY(h / 5)},
                {terrain.worldX(4 * w / 5), terrain.worldY(h / 5)},
                {terrain.worldX(w / 5), terrain.worldY(4 * h / 5)},
                {terrain.worldX(4 * w / 5), terrain.worldY(4 * h / 5)}
        };
        for (float[] g : goals) {
            float fx = bx + 0.65f * (g[0] - bx);
            float fy = by + 0.65f * (g[1] - by);
            int tx = terrain.tileX(fx);
            int ty = terrain.tileY(fy);
            if (!terrain.traversable(movement, tx, ty)) {
                float[] near = nearestTraversable(terrain, movement, fx, fy);
                tx = terrain.tileX(near[0]);
                ty = terrain.tileY(near[1]);
                if (!terrain.traversable(movement, tx, ty)) continue;
                fx = near[0];
                fy = near[1];
            }
            if (Math.hypot(fx - bx, fy - by) < 1.0) continue;
            out.add(new float[]{fx, fy});
        }
        return out;
    }
}
