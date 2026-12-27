package rwcommander;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/**
 * Reflection bridge to the engine's read-only fog-of-war state and unit sight ranges.
 * Every call is fail-soft: on failure the commander falls back to its own sight circles.
 */
public final class EngineBridge {
    public static final class FogView {
        public final boolean available;
        public final boolean fogEnabled;
        /** Engine fog grid indexed [tileX][tileY]; values < 5 mean currently visible. */
        public final byte[][] data;
        public final float tileScaleX;
        public final float tileScaleY;
        public final String note;

        FogView(boolean available, boolean fogEnabled, byte[][] data, float tileScaleX, float tileScaleY, String note) {
            this.available = available;
            this.fogEnabled = fogEnabled;
            this.data = data;
            this.tileScaleX = tileScaleX;
            this.tileScaleY = tileScaleY;
            this.note = note;
        }

        /** Tiles with value < 5 are currently visible to the team (the engine's own definition). */
        public boolean isVisibleAt(float x, float y) {
            if (!fogEnabled) return true;
            if (!available || data == null) return false;
            int tx = (int) (x * tileScaleX);
            int ty = (int) (y * tileScaleY);
            if (tx < 0 || tx >= data.length) return false;
            byte[] row = data[tx];
            if (ty < 0 || row == null || ty >= row.length) return false;
            return row[ty] < 5;
        }

        public boolean isExploredAt(int tx, int ty) {
            if (!fogEnabled) return true;
            if (!available || data == null) return false;
            if (tx < 0 || tx >= data.length) return false;
            byte[] row = data[tx];
            if (ty < 0 || row == null || ty >= row.length) return false;
            return row[ty] < 5;
        }
    }

    private static volatile boolean initTried = false;
    private static volatile String initError = "";
    private static Field tileMapField;
    private static Field menuBackgroundMapField;
    private static Field currentMapPathField;
    private static Method playerTeamK;
    private static Method isVisibleMethod;
    private static Field fogEnabledField;
    private static Field fogOfWarDataField;
    private static Field tileScaleXField;
    private static Field tileScaleYField;
    private static Class<?> baseUnitCls;
    private static Field unitListField;
    private static Method getElementsMethod;
    private static Field objectIdField;
    private static Class<?> orderableUnitCls;
    private static Method getSightMethod;
    private static Field tileCountXField;
    private static Field tileCountYField;
    private static Field tileWorldSizeXField;
    private static Field tileWorldSizeYField;
    private static Method getTileAtMethod;
    private static Class<?> mapTileCls;
    private static Field mapTileIsWaterField;
    private static Field mapTileIsWaterBridgeField;
    private static Field mapTileIsLavaField;
    private static Field mapTileIsCliffField;
    private static Field mapTileIsResourcePoolField;
    private static Field mapTileMovementBlockLevelField;

    public static final class TerrainView {
        public static final byte PASSABLE = 0;
        public static final byte WATER = 1;
        public static final byte BLOCKED = 2;
        public static final byte RESOURCE = 3;
        public final boolean available;
        public final int width;
        public final int height;
        public final byte[] tiles;
        public final float worldWidth;
        public final float worldHeight;
        public final String source;
        public final String error;

        TerrainView(boolean available, int width, int height, byte[] tiles,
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

        public byte codeAt(int x, int y) {
            if (x < 0 || y < 0 || x >= width || y >= height || tiles == null) return BLOCKED;
            return tiles[y * width + x];
        }
    }

    private static synchronized void init() {
        if (initTried) return;
        initTried = true;
        StringBuilder errs = new StringBuilder();
        try {
            Class<?> gameEngineCls = Class.forName("com.corrodinggames.rts.gameFramework.GameEngine");
            tileMapField = gameEngineCls.getField("tileMap");
            menuBackgroundMapField = gameEngineCls.getField("isMenuBackgroundMap");
            currentMapPathField = gameEngineCls.getField("currentMapPath");
        } catch (Throwable t) { errs.append("tileMap:").append(t).append("; "); }
        try {
            Class<?> tileMapCls = Class.forName("com.corrodinggames.rts.game.map.TileMap");
            fogEnabledField = tileMapCls.getField("fogEnabled");
            tileScaleXField = tileMapCls.getField("tileScaleX");
            tileScaleYField = tileMapCls.getField("tileScaleY");
            Class<?> playerTeamCls = Class.forName("com.corrodinggames.rts.game.PlayerTeam");
            isVisibleMethod = tileMapCls.getMethod("isWorldPointVisibleForTeam", float.class, float.class, playerTeamCls);
            playerTeamK = playerTeamCls.getMethod("k", int.class);
            fogOfWarDataField = playerTeamCls.getField("fogOfWarData");
        } catch (Throwable t) { errs.append("fog:").append(t).append("; "); }
        try {
            baseUnitCls = Class.forName("com.corrodinggames.rts.game.units.BaseUnit");
            unitListField = baseUnitCls.getField("bE");
            objectIdField = baseUnitCls.getField("objectId");
            orderableUnitCls = Class.forName("com.corrodinggames.rts.game.units.OrderableUnit");
            getSightMethod = orderableUnitCls.getMethod("getFogOfWarSightRange");
        } catch (Throwable t) { errs.append("sight:").append(t).append("; "); }
        try {
            Class<?> tileMapCls = Class.forName("com.corrodinggames.rts.game.map.TileMap");
            tileCountXField = tileMapCls.getField("tileCountX");
            tileCountYField = tileMapCls.getField("tileCountY");
            tileWorldSizeXField = tileMapCls.getField("tileWorldSizeX");
            tileWorldSizeYField = tileMapCls.getField("tileWorldSizeY");
            getTileAtMethod = tileMapCls.getMethod("getTileAt", int.class, int.class);
            mapTileCls = Class.forName("com.corrodinggames.rts.game.map.MapTile");
            mapTileIsWaterField = mapTileCls.getField("isWater");
            mapTileIsWaterBridgeField = mapTileCls.getField("isWaterBridge");
            mapTileIsLavaField = mapTileCls.getField("isLava");
            mapTileIsCliffField = mapTileCls.getField("isCliff");
            mapTileIsResourcePoolField = mapTileCls.getField("isResourcePool");
            mapTileMovementBlockLevelField = mapTileCls.getField("movementBlockLevel");
        } catch (Throwable t) { errs.append("terrain:").append(t).append("; "); }
        initError = errs.toString();
    }

    public static String initError() {
        init();
        return initError;
    }

    /** True while the main-menu background battle demo is running (not a real match). */
    public static boolean isMenuBackground() {
        init();
        try {
            if (menuBackgroundMapField == null) return false;
            Object engine = menuBackgroundMapField.getDeclaringClass().getMethod("getInstance").invoke(null);
            return engine != null && menuBackgroundMapField.getBoolean(engine);
        } catch (Throwable t) {
            return false;
        }
    }

    /** Path of the map currently loaded by the engine (used to detect a new match). */
    public static String currentMapPath() {
        init();
        try {
            if (currentMapPathField == null) return "";
            Object engine = currentMapPathField.getDeclaringClass().getMethod("getInstance").invoke(null);
            if (engine == null) return "";
            Object v = currentMapPathField.get(engine);
            return v == null ? "" : String.valueOf(v);
        } catch (Throwable t) {
            return "";
        }
    }

    /** Reads the engine fog grid for a team. Returns an unavailable view on any failure. */
    public static FogView readFog(int teamId) {
        init();
        try {
            if (tileMapField == null || playerTeamK == null) {
                return new FogView(false, true, null, 0.05f, 0.05f, "reflection unavailable: " + initError);
            }
            Object engine = tileMapField.getDeclaringClass().getMethod("getInstance").invoke(null);
            if (engine == null) return new FogView(false, true, null, 0.05f, 0.05f, "engine null");
            Object tileMap = tileMapField.get(engine);
            if (tileMap == null) return new FogView(false, true, null, 0.05f, 0.05f, "tileMap null");
            boolean fogEnabled = fogEnabledField == null || fogEnabledField.getBoolean(tileMap);
            float scaleX = tileScaleXField == null ? 0.05f : tileScaleXField.getFloat(tileMap);
            float scaleY = tileScaleYField == null ? 0.05f : tileScaleYField.getFloat(tileMap);
            Object team = playerTeamK.invoke(null, teamId);
            if (team == null) return new FogView(false, fogEnabled, null, scaleX, scaleY, "team " + teamId + " null");
            byte[][] data = fogOfWarDataField == null ? null : (byte[][]) fogOfWarDataField.get(team);
            if (!fogEnabled) return new FogView(true, false, null, scaleX, scaleY, "fog disabled on map");
            if (data == null) return new FogView(false, true, null, scaleX, scaleY, "fog data null");
            return new FogView(true, true, data, scaleX, scaleY, "engine fog grid");
        } catch (Throwable t) {
            return new FogView(false, true, null, 0.05f, 0.05f, "readFog failed: " + t);
        }
    }

    public static boolean isWorldPointVisible(int teamId, float x, float y) {
        init();
        try {
            if (isVisibleMethod == null || tileMapField == null || playerTeamK == null) return true;
            Object engine = tileMapField.getDeclaringClass().getMethod("getInstance").invoke(null);
            if (engine == null) return true;
            Object tileMap = tileMapField.get(engine);
            if (tileMap == null) return true;
            boolean fogEnabled = fogEnabledField == null || fogEnabledField.getBoolean(tileMap);
            if (!fogEnabled) return true;
            Object team = playerTeamK.invoke(null, teamId);
            if (team == null) return true;
            Object r = isVisibleMethod.invoke(tileMap, x, y, team);
            return !(r instanceof Boolean) || (Boolean) r;
        } catch (Throwable t) {
            return true;
        }
    }

    /**
     * Reads the loaded tile map into a compact grid.
     * Codes: 0 passable, 1 water, 2 blocked/cliff/lava, 3 resource pool.
     * Fail-soft: returns an unavailable view when reflection is not ready.
     */
    public static TerrainView readTerrain() {
        init();
        try {
            if (tileMapField == null || getTileAtMethod == null || mapTileCls == null) {
                return new TerrainView(false, 0, 0, null, 0, 0, "unavailable", "reflection unavailable: " + initError);
            }
            Object engine = tileMapField.getDeclaringClass().getMethod("getInstance").invoke(null);
            if (engine == null) return new TerrainView(false, 0, 0, null, 0, 0, "unavailable", "engine null");
            Object tileMap = tileMapField.get(engine);
            if (tileMap == null) return new TerrainView(false, 0, 0, null, 0, 0, "unavailable", "tileMap null");
            int w = tileCountXField.getInt(tileMap);
            int h = tileCountYField.getInt(tileMap);
            float tw = tileWorldSizeXField.getFloat(tileMap);
            float th = tileWorldSizeYField.getFloat(tileMap);
            if (w <= 0 || h <= 0 || w > 1024 || h > 1024) {
                return new TerrainView(false, 0, 0, null, 0, 0, "unavailable", "bad tile size " + w + "x" + h);
            }
            byte[] tiles = new byte[w * h];
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    Object tile = getTileAtMethod.invoke(tileMap, x, y);
                    byte code = TerrainView.PASSABLE;
                    if (tile != null && mapTileCls.isInstance(tile)) {
                        boolean water = mapTileIsWaterField.getBoolean(tile);
                        boolean waterBridge = mapTileIsWaterBridgeField != null && mapTileIsWaterBridgeField.getBoolean(tile);
                        boolean lava = mapTileIsLavaField != null && mapTileIsLavaField.getBoolean(tile);
                        boolean cliff = mapTileIsCliffField != null && mapTileIsCliffField.getBoolean(tile);
                        int block = mapTileMovementBlockLevelField == null ? 0 : mapTileMovementBlockLevelField.getInt(tile);
                        boolean pool = mapTileIsResourcePoolField != null && mapTileIsResourcePoolField.getBoolean(tile);
                        if (water && !waterBridge) code = TerrainView.WATER;
                        else if (lava || cliff || block > 0) code = TerrainView.BLOCKED;
                        else if (pool) code = TerrainView.RESOURCE;
                    }
                    tiles[y * w + x] = code;
                }
            }
            return new TerrainView(true, w, h, tiles, w * tw, h * th, "engine-tile-grid", "");
        } catch (Throwable t) {
            return new TerrainView(false, 0, 0, null, 0, 0, "unavailable", "readTerrain failed: " + t);
        }
    }

    /** Returns instanceId -> fogOfWarSightRange (tiles) for every live unit in the engine list. */
    public static Map<Long, Integer> readSightTiles() {
        init();
        Map<Long, Integer> out = new HashMap<>();
        if (baseUnitCls == null || unitListField == null || objectIdField == null || getSightMethod == null) {
            return out;
        }
        try {
            Object unitList = unitListField.get(null);
            if (unitList == null) return out;
            if (getElementsMethod == null) {
                getElementsMethod = unitList.getClass().getMethod("getElements");
            }
            Object[] elements = (Object[]) getElementsMethod.invoke(unitList);
            if (elements == null) return out;
            for (Object unit : elements) {
                if (unit == null) continue;
                try {
                    if (!orderableUnitCls.isInstance(unit)) continue;
                    long id = objectIdField.getLong(unit);
                    int sight = (Integer) getSightMethod.invoke(unit);
                    out.put(id, sight);
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
        return out;
    }
}
