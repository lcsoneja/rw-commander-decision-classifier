package rwcommander.arch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Parsed, reusable tactical map knowledge derived from the terrain grid. */
public final class TacticalMapState {
    public static final String DOMAIN_LAND = "land_only";
    public static final String DOMAIN_NAVAL = "naval";
    public static final String DOMAIN_ISLAND = "island";
    public static final String DOMAIN_MIXED = "mixed";

    public static final class CriticalZone {
        public final String kind;
        public final float x;
        public final float y;
        public final float score;

        public CriticalZone(String kind, float x, float y, float score) {
            this.kind = kind == null ? "" : kind;
            this.x = x;
            this.y = y;
            this.score = score;
        }

        @Override
        public String toString() {
            return kind + "@" + String.format(java.util.Locale.ROOT, "%.0f,%.0f", x, y);
        }
    }

    public static final class ChokePoint {
        public final int tileX;
        public final int tileY;
        public final float worldX;
        public final float worldY;
        public final float widthTiles;
        public final float importance;

        public ChokePoint(int tileX, int tileY, float worldX, float worldY, float widthTiles, float importance) {
            this.tileX = tileX;
            this.tileY = tileY;
            this.worldX = worldX;
            this.worldY = worldY;
            this.widthTiles = widthTiles;
            this.importance = importance;
        }

        @Override
        public String toString() {
            return String.format(java.util.Locale.ROOT, "choke(%.0f,%.0f w=%.1f imp=%.1f)",
                    worldX, worldY, widthTiles, importance);
        }
    }

    public final TerrainGrid terrain;
    public final List<ChokePoint> chokepoints;
    public final List<float[]> resourceNodes;
    public final float passableFraction;
    public final String source;
    public final String note;
    public final String domain;
    public final float waterFraction;
    public final int landComponents;
    public final float[] retreatAnchor;
    public final float[] rallyPoint;
    public final List<float[]> flankCorridors;
    public final List<CriticalZone> criticalZones;

    public TacticalMapState(TerrainGrid terrain, List<ChokePoint> chokepoints, List<float[]> resourceNodes,
                             float passableFraction, String source, String note) {
        this(terrain, chokepoints, resourceNodes, passableFraction, source, note, DOMAIN_LAND, 0f, 1,
                null, null, Collections.emptyList(), Collections.emptyList());
    }

    public TacticalMapState(TerrainGrid terrain, List<ChokePoint> chokepoints, List<float[]> resourceNodes,
                             float passableFraction, String source, String note, String domain,
                             float waterFraction, int landComponents, float[] retreatAnchor, float[] rallyPoint,
                             List<float[]> flankCorridors, List<CriticalZone> criticalZones) {
        this.terrain = terrain == null ? TerrainGrid.unavailable("null terrain") : terrain;
        this.chokepoints = Collections.unmodifiableList(chokepoints == null
                ? new ArrayList<>() : new ArrayList<>(chokepoints));
        this.resourceNodes = Collections.unmodifiableList(resourceNodes == null
                ? new ArrayList<>() : new ArrayList<>(resourceNodes));
        this.passableFraction = passableFraction;
        this.source = source == null ? "" : source;
        this.note = note == null ? "" : note;
        this.domain = domain == null ? DOMAIN_LAND : domain;
        this.waterFraction = Math.max(0f, Math.min(1f, waterFraction));
        this.landComponents = Math.max(1, landComponents);
        this.retreatAnchor = retreatAnchor == null ? new float[]{0f, 0f} : retreatAnchor.clone();
        this.rallyPoint = rallyPoint == null ? this.retreatAnchor.clone() : rallyPoint.clone();
        this.flankCorridors = Collections.unmodifiableList(flankCorridors == null
                ? new ArrayList<>() : new ArrayList<>(flankCorridors));
        this.criticalZones = Collections.unmodifiableList(criticalZones == null
                ? new ArrayList<>() : new ArrayList<>(criticalZones));
    }

    public static TacticalMapState unavailable(String error) {
        return new TacticalMapState(TerrainGrid.unavailable(error), Collections.emptyList(),
                Collections.emptyList(), 1.0f, "unavailable", error, DOMAIN_LAND, 0f, 1,
                new float[]{0f, 0f}, new float[]{0f, 0f}, Collections.emptyList(), Collections.emptyList());
    }

    public boolean isAvailable() {
        return terrain.isAvailable();
    }

    public int chokeCount() {
        return chokepoints.size();
    }

    public int resourceCount() {
        return resourceNodes.size();
    }

    public ChokePoint closestChoke(float x, float y) {
        ChokePoint best = null;
        float bestD = Float.MAX_VALUE;
        for (ChokePoint c : chokepoints) {
            float dx = c.worldX - x;
            float dy = c.worldY - y;
            float d = (float) Math.sqrt(dx * dx + dy * dy);
            if (d < bestD) {
                bestD = d;
                best = c;
            }
        }
        return best;
    }

    public float[] closestResource(float x, float y) {
        float[] best = null;
        float bestD = Float.MAX_VALUE;
        for (float[] r : resourceNodes) {
            float dx = r[0] - x;
            float dy = r[1] - y;
            float d = (float) Math.sqrt(dx * dx + dy * dy);
            if (d < bestD) {
                bestD = d;
                best = r;
            }
        }
        return best;
    }

    /** Forwarding reachability helper so callers do not need to touch the raw grid. */
    public boolean reachable(String movementType, float fromX, float fromY, float toX, float toY) {
        return terrain.reachable(movementType, fromX, fromY, toX, toY);
    }

    public boolean isNavalDomain() {
        return DOMAIN_NAVAL.equals(domain);
    }

    public boolean isIslandDomain() {
        return DOMAIN_ISLAND.equals(domain);
    }

    public String summary() {
        return "terrain=" + (isAvailable() ? terrain.width() + "x" + terrain.height() : "unavailable")
                + " domain=" + domain
                + " landComponents=" + landComponents
                + " water=" + String.format(java.util.Locale.ROOT, "%.2f", waterFraction)
                + " passable=" + String.format(java.util.Locale.ROOT, "%.2f", passableFraction)
                + " chokepoints=" + chokepoints.size()
                + " resources=" + resourceNodes.size()
                + " retreat=" + fmt(retreatAnchor)
                + " rally=" + fmt(rallyPoint)
                + " flankCorridors=" + flankCorridors.size()
                + " source=" + source;
    }

    private static String fmt(float[] p) {
        if (p == null || p.length < 2) return "n/a";
        return String.format(java.util.Locale.ROOT, "%.0f,%.0f", p[0], p[1]);
    }
}
