# RWX map install report (2026-12-30)
- AEA maps found in 1857293239 (and other AEA-named Desktop folders/archives): 0. No .tmx/.rwmap in that mod.
- Raw-qualifying (1000<=width<=2000 and 1000<=height<=2000, raw <map> attrs, tile 20x20): 19 copied initially, 9 remain after load test.
- Pixel-only qualifier (not copied): Test Sandbox.tmx raw 100x100, pixel 2000x2000 (mod 2980240332).
- .rwmap files found under Playtest mods: 0. Total .tmx catalogued: 179.

## Kept (installed and verified loading in RWX headless, rc=0, ticks=30)
- C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier\rwx\assets\maps\skirmish\1000x1000_Biomes.tmx | raw 1000x1000 | pixel 20000x20000 | mod 1988573595 | sha256 match=True | log: Map size: 1000, 1000
- C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier\rwx\assets\maps\skirmish\1000x1000_Borderlands.tmx | raw 1000x1000 | pixel 20000x20000 | mod 1988573595 | sha256 match=True | log: Map size: 1000, 1000
- C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier\rwx\assets\maps\skirmish\1000x1000_Land of Anue.tmx | raw 1000x1000 | pixel 20000x20000 | mod 1988573595 | sha256 match=True | log: Map size: 1000, 1000
- C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier\rwx\assets\maps\skirmish\1000x1000_LostKingdom.tmx | raw 1000x1000 | pixel 20000x20000 | mod 1988573595 | sha256 match=True | log: Map size: 1000, 1000
- C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier\rwx\assets\maps\skirmish\1000x1000_reliquus_map_world.tmx | raw 1000x1000 | pixel 20000x20000 | mod 1988573595 | sha256 match=True | log: Map size: 1000, 1000
- C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier\rwx\assets\maps\skirmish\1150x1150_EmpireConquest.tmx | raw 1150x1150 | pixel 23000x23000 | mod 1988573595 | sha256 match=True | log: Map size: 1150, 1150
- C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier\rwx\assets\maps\skirmish\1200x1200_The Naval War (6p).tmx | raw 1200x1200 | pixel 24000x24000 | mod 1988573595 | sha256 match=True | log: Map size: 1200, 1200
- C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier\rwx\assets\maps\skirmish\1500x1500_WOW3.0.tmx | raw 1500x1500 | pixel 30000x30000 | mod 1988573595 | sha256 match=True | log: Map size: 1500, 1500
- C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier\rwx\assets\maps\skirmish\1700x1700_Rivers.tmx | raw 1700x1700 | pixel 34000x34000 | mod 1988573595 | sha256 match=True | log: Map size: 1700, 1700

## Removed after failed load test (also failed with CE mod 1988573595 active)
- 1000x1000_Wasteland.tmx raw 1000x1000 rc=1 error: com.corrodinggames.rts.game.map.MapLoadException: Could not find unit type of:????? ?????? at x:17680.0, y:7580.0
- 1500x1500_WOW3.1.tmx raw 1500x1500 rc=1 error: com.corrodinggames.rts.game.map.MapLoadException: Unable to load or parse sourced tileset: tilesets/../../CE, Maps [unfinished]/X tilesets/WIH_alt_lava.tsx
- 0750x0750_Ring Segment.tmx raw 1000x1000 rc=1 error: com.corrodinggames.rts.game.map.MapLoadException: Could not find unit type of:???? at x:19400.0, y:19400.0
- 1000x1000_5v5.tmx raw 1000x1000 rc=1 error: com.corrodinggames.rts.game.map.MapLoadException: Could not find unit type of:???? at x:18260.0, y:18360.0
- 1000x1000_Black Shore.tmx raw 1000x1000 rc=1 error: com.corrodinggames.rts.game.map.MapLoadException: Could not find unit:neutralTree1 at: 827,10
- 1000x1000_ulthuan.tmx raw 1000x1000 rc=1 error: com.corrodinggames.rts.game.map.MapLoadException: Could not find unit type of:????? ?????? at x:10620.0, y:10940.0
- 1500x1500_harbour.tmx raw 1500x1500 rc=1 error: com.corrodinggames.rts.game.map.MapLoadException: Could not find unit:????? ?????? at: 908,286
- 1500x1500_WOW 10 adv.tmx raw 1500x1500 rc=1 error: com.corrodinggames.rts.game.map.MapLoadException: Could not find unit type of:???? at x:29460.0, y:29480.0
- 2000x2000_Arctic.tmx raw 2000x2000 rc=1 error: com.corrodinggames.rts.game.map.MapLoadException: Could not find unit type of:???? at x:4000.0, y:35000.0
- 2000x2000_Freespace.tmx raw 2000x2000 rc=1 error: com.corrodinggames.rts.game.map.MapLoadException: Unable to load or parse sourced tileset: tilesets/../../../CE, Maps [unfinished]/X tilesets/exoplanet_small.tsx

## Notes
- XML parse: all 19 dest TMX parsed, <map> width/height/tilewidth/tileheight present.
- Dependencies: many CE tileset PNG/TSX paths (../../CE, Maps [unfinished]/...) do not exist anywhere on Desktop (searched); 9 kept maps load in RWX headless with no MapLoadException. 2 removed failed on missing sourced .tsx tilesets, 8 on unknown unit types.
- Map-list visibility: RWX headless enumerated assets/maps/skirmish and loaded each kept map by path (Prepared map asynchronously); GUI map-list window was not opened (limitation).
- Manifest: dev-tests/map_install_manifest.json; catalog: dev-tests/map_catalog.json; load logs: dev-tests/mapload/*.txt, dev-tests/mapload_results.json
- Frozen jar unchanged: SHA-256 98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8 before and after.
