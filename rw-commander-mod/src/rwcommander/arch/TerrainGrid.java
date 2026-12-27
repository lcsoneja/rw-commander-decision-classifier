package rwcommander.arch;

import rwcommander.EngineBridge;

import java.util.ArrayDeque;

/** Compact terrain grid: 0 passable, 1 water, 2 blocked/cliff/lava, 3 resource pool. */
public final class TerrainGrid {
    public static final byte PASSABLE = 0;
    public static final byte WATER = 1;
    public static final byte BLOCKED = 2;
    public static final byte RESOURCE = 3;

    private final boolean available;
    private final int width;
    private final int height;
    private final byte[] tiles;
    private final float worldWidth;
    private final float worldHeight;
    private final String source;
    private final String error;

    private TerrainGrid(boolean available, int width, int height, byte[] tiles,
                         float worldWidth, float worldHeight, String source, String error) {
        this.available = available;
        this.width = width;
        this.height = height;
        this.tiles = tiles;
        this.worldWidth = worldWidth;
        this.worldHeight = worldHeight;
        this.source = source;
        this.error = error;
    }

    public static TerrainGrid unavailable(String error) {
        return new TerrainGrid(false, 0, 0, null, 0f, 0f, "unavailable", error == null ? "" : error);
    }

    public static TerrainGrid fromView(EngineBridge.TerrainView view) {
        if (view == null || !view.available || view.tiles == null || view.width <= 0 || view.height <= 0) {
            return unavailable(view == null ? "no terrain view" : view.error);
        }
        return new TerrainGrid(true, view.width, view.height, view.tiles.clone(), view.worldWidth,
                view.worldHeight, view.source, "");
    }

    public static TerrainGrid fromRows(int width, int height, int[][] rows) {
        if (rows == null || rows.length < height || width <= 0 || height <= 0) {
            return unavailable("invalid rows");
        }
        byte[] tiles = new byte[width * height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int v = x < rows[y].length ? rows[y][x] : BLOCKED;
                tiles[y * width + x] = (byte) (v < 0 || v > 3 ? BLOCKED : v);
            }
        }
        return new TerrainGrid(true, width, height, tiles, width * 32f, height * 32f, "test-rows", "");
    }

    public boolean isAvailable() {
        return available;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public float worldWidth() {
        return worldWidth;
    }

    public float worldHeight() {
        return worldHeight;
    }

    public String source() {
        return source;
    }

    public String error() {
        return error;
    }

    public byte codeAt(int tx, int ty) {
        if (!available) return PASSABLE;
        if (tx < 0 || ty < 0 || tx >= width || ty >= height) return BLOCKED;
        return tiles[ty * width + tx];
    }

    public int tileX(float worldX) {
        if (!available || worldWidth <= 0f) return 0;
        int tx = (int) (worldX / worldWidth * width);
        return Math.max(0, Math.min(width - 1, tx));
    }

    public int tileY(float worldY) {
        if (!available || worldHeight <= 0f) return 0;
        int ty = (int) (worldY / worldHeight * height);
        return Math.max(0, Math.min(height - 1, ty));
    }

    public float worldX(int tx) {
        if (!available || width <= 0) return 0f;
        return (tx + 0.5f) * worldWidth / width;
    }

    public float worldY(int ty) {
        if (!available || height <= 0) return 0f;
        return (ty + 0.5f) * worldHeight / height;
    }

    public byte codeAtWorld(float x, float y) {
        if (!available) return PASSABLE;
        return codeAt(tileX(x), tileY(y));
    }

    public boolean isPassable(int tx, int ty) {
        if (!available) return true;
        byte c = codeAt(tx, ty);
        return c == PASSABLE || c == RESOURCE;
    }

    public boolean isWater(int tx, int ty) {
        return available && codeAt(tx, ty) == WATER;
    }

    public boolean isResource(int tx, int ty) {
        return available && codeAt(tx, ty) == RESOURCE;
    }

    public int count(int code) {
        if (!available || tiles == null) return 0;
        int n = 0;
        for (byte b : tiles) {
            if (b == code) n++;
        }
        return n;
    }

    public float passableFraction() {
        if (!available || width <= 0 || height <= 0) return 1.0f;
        double pass = 0;
        for (byte b : tiles) {
            if (b == PASSABLE || b == RESOURCE) pass++;
        }
        return (float) (pass / (width * (double) height));
    }

    public static boolean isAirMovement(String movementType) {
        String m = norm(movementType);
        return m.contains("AIR") || m.contains("FLY");
    }

    public static boolean isWaterMovement(String movementType) {
        String m = norm(movementType);
        return m.contains("WATER") || m.contains("NAVAL") || m.contains("SHIP") || m.contains("SEA");
    }

    public static boolean isHoverOrAmphibiousMovement(String movementType) {
        String m = norm(movementType);
        return m.contains("HOVER") || m.contains("AMPHIB") || m.contains("HOVERAMPHIB");
    }

    /** True only for an explicit land movement keyword; unknown custom types return false. */
    public static boolean isLandOnlyMovement(String movementType) {
        String m = norm(movementType);
        if (m.isEmpty() || isAirMovement(m) || isWaterMovement(m) || isHoverOrAmphibiousMovement(m)) return false;
        return m.contains("LAND") || m.contains("GROUND") || m.contains("WHEEL") || m.contains("TRACK")
                || m.contains("WALK") || m.contains("FOOT") || m.contains("LEG");
    }

    /**
     * Whether a movement type can occupy a terrain tile.
     * AIR can fly anywhere; WATER needs water; HOVER crosses land and water;
     * explicit LAND needs passable/resource tiles; unknown movement types are treated as
     * traversable on any non-blocked tile so custom-mod domains are never falsely blocked.
     */
    public boolean traversable(String movementType, int tx, int ty) {
        if (!available) return true;
        if (tx < 0 || ty < 0 || tx >= width || ty >= height) return false;
        byte c = codeAt(tx, ty);
        if (isAirMovement(movementType)) return true;
        if (isWaterMovement(movementType)) return c == WATER;
        if (isHoverOrAmphibiousMovement(movementType)) return c != BLOCKED;
        if (isLandOnlyMovement(movementType)) return c == PASSABLE || c == RESOURCE;
        // Unknown movement type: never assume land-only; allow any non-blocked tile.
        return c != BLOCKED;
    }

    private static String norm(String movementType) {
        return movementType == null ? "" : movementType.trim().toUpperCase(java.util.Locale.ROOT);
    }

    /**
     * BFS reachability for a movement type. Returns true when terrain data is unavailable
     * (unknown map must never veto a legal order), false when start/target is unreachable.
     */
    public boolean reachable(String movementType, float fromX, float fromY, float toX, float toY) {
        if (!available) return true;
        String m = movementType == null ? "LAND" : movementType;
        if (isAirMovement(m)) return true;
        int sx = tileX(fromX), sy = tileY(fromY), tx = tileX(toX), ty = tileY(toY);
        if (!traversable(m, tx, ty)) return false;
        if (sx == tx && sy == ty) return true;
        if (!traversable(m, sx, sy)) {
            // Unit is standing on a border/water tile: try its 8 neighbours as starts.
            boolean started = false;
            for (int dy = -1; dy <= 1 && !started; dy++) {
                for (int dx = -1; dx <= 1 && !started; dx++) {
                    if (traversable(m, sx + dx, sy + dy)) {
                        sx += dx;
                        sy += dy;
                        started = true;
                    }
                }
            }
            if (!started) return false;
        }
        boolean[] seen = new boolean[width * height];
        ArrayDeque<Integer> q = new ArrayDeque<>();
        int start = sy * width + sx;
        seen[start] = true;
        q.add(start);
        int[] dxs = {1, -1, 0, 0};
        int[] dys = {0, 0, 1, -1};
        while (!q.isEmpty()) {
            int cur = q.poll();
            int cx = cur % width;
            int cy = cur / width;
            if (cx == tx && cy == ty) return true;
            for (int i = 0; i < 4; i++) {
                int nx = cx + dxs[i];
                int ny = cy + dys[i];
                if (nx < 0 || ny < 0 || nx >= width || ny >= height) continue;
                int ni = ny * width + nx;
                if (seen[ni] || !traversable(m, nx, ny)) continue;
                seen[ni] = true;
                q.add(ni);
            }
        }
        return false;
    }

    /** Number of connected traversal components for a movement type (4-neighbour). */
    public int componentCount(String movementType) {
        if (!available) return 1;
        boolean[] seen = new boolean[width * height];
        int comps = 0;
        ArrayDeque<Integer> q = new ArrayDeque<>();
        int[] dxs = {1, -1, 0, 0};
        int[] dys = {0, 0, 1, -1};
        for (int ty = 0; ty < height; ty++) {
            for (int tx = 0; tx < width; tx++) {
                int idx = ty * width + tx;
                if (seen[idx] || !traversable(movementType, tx, ty)) continue;
                comps++;
                seen[idx] = true;
                q.add(idx);
                while (!q.isEmpty()) {
                    int cur = q.poll();
                    int cx = cur % width;
                    int cy = cur / width;
                    for (int i = 0; i < 4; i++) {
                        int nx = cx + dxs[i];
                        int ny = cy + dys[i];
                        if (nx < 0 || ny < 0 || nx >= width || ny >= height) continue;
                        int ni = ny * width + nx;
                        if (seen[ni] || !traversable(movementType, nx, ny)) continue;
                        seen[ni] = true;
                        q.add(ni);
                    }
                }
            }
        }
        return comps;
    }
}
