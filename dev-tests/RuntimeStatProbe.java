package rwcommander;

import io.github.rwx.mod.api.UnitRuntimeRef;
import io.github.rwx.mod.api.UnitRuntimeState;
import io.github.rwx.mod.api.WorldPosition;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

/**
 * Focused probe for the mod-agnostic stat fixes:
 *  - unknown AIR enemies stay AIR when passed through getOrUnknown
 *  - runtime learning from UnitRuntimeState.properties + typed fields
 *  - TSV rows stay authoritative and mod rows win duplicate ids
 *  - CounterMatrix.power consults the learned cache and uses mod prices
 */
public final class RuntimeStatProbe {
    private static int passed = 0;
    private static int failed = 0;

    private static void check(String name, boolean cond) {
        if (cond) {
            passed++;
            System.out.println("  PASS " + name);
        } else {
            failed++;
            System.out.println("  FAIL " + name);
        }
    }

    private static UnitRuntimeState unit(String type, boolean airborne, boolean building,
                                         float maxHp, float maxShield, float armor, float radius,
                                         Map<String, Object> properties) {
        UnitRuntimeRef ref = new UnitRuntimeRef(7L, type, 1);
        WorldPosition pos = new WorldPosition(100f, 100f, 0f);
        return new UnitRuntimeState(ref, pos, 0f, type, maxHp, maxHp, maxShield, maxShield,
                0f, 0f, armor, 1f, radius,
                false, true, true, false, false, false,
                airborne, true, true, building, false, false, null,
                new HashSet<String>(),
                new ArrayList<io.github.rwx.mod.api.UnitAvailableAction>(),
                properties);
    }

    public static void main(String[] args) throws Exception {
        Path root = Paths.get(args.length > 0 ? args[0] : ".");
        System.out.println("== 1. Unknown air flag ===");
        UnitStatTable empty = UnitStatTable.empty();
        UnitStat unseenAir = empty.getOrUnknown("ProbeUnseenAir", true, false);
        check("unknown AIR enemy keeps movement AIR", unseenAir.isAir());
        check("unknown AIR enemy stays permissive on combat domains (canHitAir=true, canHitGround=true)",
                unseenAir.canHitAir && unseenAir.canHitGround);

        String l1 = Files.readString(root.resolve(
                "rw-commander-mod/src/rwcommander/Layer1Controller.java"), StandardCharsets.UTF_8);
        String og = Files.readString(root.resolve(
                "rw-commander-mod/src/rwcommander/OptionGenerator.java"), StandardCharsets.UTF_8);
        String call = "getOrUnknown(primary.getTypeId(), primary.getAirborne(), primary.isBuilding())";
        check("Layer1Controller passes primary.getAirborne() to getOrUnknown", l1.contains(call));
        check("OptionGenerator passes primary.getAirborne() to getOrUnknown", og.contains(call));
        check("no getOrUnknown(..., false, ...) air call site remains",
                !l1.contains("getOrUnknown(primary.getTypeId(), false")
                        && !og.contains("getOrUnknown(primary.getTypeId(), false"));

        System.out.println("== 2. Mod-aware mechanics table ==");
        UnitStatTable table;
        try (InputStream in = Files.newInputStream(root.resolve(
                "rw-commander-mod/assets/mechanics-stats.tsv"))) {
            table = UnitStatTable.load(in);
        }
        check("table has 400 rows (vanilla + classic + MDA v3.1 + AEA 1.6, mod rows win duplicates)",
                table.size() == 400);
        UnitStat buffalo = table.get("buffaloTank");
        UnitStat sushi = table.get("sushimaki");
        UnitStat cTank = table.get("c_tank");
        check("MDA row buffaloTank loaded from mda-v3.1-ini at price 2500",
                buffalo != null && "mda-v3.1-ini".equals(buffalo.source)
                        && Math.abs(buffalo.price - 2500.0) < 1e-6);
        check("MDA row sushimaki loaded from mda-v3.1-ini at price 200000",
                sushi != null && "mda-v3.1-ini".equals(sushi.source)
                        && Math.abs(sushi.price - 200000.0) < 1e-6);
        check("AEA duplicate id c_tank wins with aea-v1.6-ini price 280",
                cTank != null && "aea-v1.6-ini".equals(cTank.source)
                        && Math.abs(cTank.price - 280.0) < 1e-6);
        boolean modSourcesPresent = false;
        boolean mdaPresent = false;
        boolean aeaPresent = false;
        for (UnitStat s : table.all().values()) {
            if ("mda-v3.1-ini".equals(s.source)) mdaPresent = true;
            if ("aea-v1.6-ini".equals(s.source)) aeaPresent = true;
        }
        modSourcesPresent = mdaPresent && aeaPresent;
        check("table contains both distinct mod sources (mda-v3.1-ini and aea-v1.6-ini)",
                modSourcesPresent);

        CounterMatrix matrix = new CounterMatrix(table);
        check("CounterMatrix uses MDA real price (buffaloTank = 2500)", matrix.power("buffaloTank") == 2500.0);
        check("CounterMatrix uses AEA real price (c_tank = 280)", matrix.power("c_tank") == 280.0);
        check("unseen unknown type still falls back to 300", matrix.power("ProbeUnseenAir") == 300.0);

        System.out.println("== 3. Runtime learning from properties ==");
        Map<String, Object> multi = new HashMap<>();
        multi.put("price.credits", 1200.0);
        multi.put("price.energy", 2.0);
        multi.put("price.resource.uranium", 50.0);
        multi.put("unit.movement", "AIR");
        multi.put("unit.attack", false);
        multi.put("unit.building", false);
        multi.put("unit.mobile", false);
        UnitRuntimeState airUnit = unit("ProbeRuntimeAir", true, false, 800f, 100f, 5f, 14f, multi);
        UnitStatTable.Learning first = table.learn(airUnit);
        check("first sighting learns the type", first != null && first.newlyLearned);
        UnitStat learned = first == null ? null : first.stat;
        Map<String, Double> multiPrices = Economy.priceProperties(multi, "price");
        check("multi-currency price keeps all currencies and is not collapsed into one scalar",
                multiPrices.size() == 3 && Economy.comparableCost(multiPrices) == 0.0
                        && learned != null && learned.price == 0.0);
        check("learned hp/shield/armor/radius come from typed fields",
                learned != null && learned.hp == 800.0 && learned.shield == 100.0
                        && learned.armor == 5.0 && learned.radius == 14.0);
        check("live canAttack/canMove win over stale generic type properties",
                learned != null && learned.isAir() && learned.canAttack && learned.canHitAir
                        && learned.canHitGround && !learned.isBuilding && learned.mobile);
        check("CounterMatrix.power consults the learned cache",
                matrix.power("ProbeRuntimeAir") == 50.0);
        check("getOrUnknown consults the learned cache even with air=false",
                table.getOrUnknown("ProbeRuntimeAir", false, false).isAir());

        UnitStatTable.Learning second = table.learn(airUnit);
        check("second sighting does not relearn or log again",
                second != null && !second.newlyLearned && second.logLine.isEmpty());
        check("learnedCount counts unique types", table.learnedCount() == 1);

        Map<String, Object> single = new HashMap<>();
        single.put("price.credits", 1200.0);
        single.put("unit.movement", "AIR");
        UnitStatTable.Learning singleLearn = table.learn(
                unit("ProbeRuntimeAirSingle", true, false, 800f, 100f, 5f, 14f, single));
        check("single-currency runtime price becomes the comparable price",
                singleLearn != null && singleLearn.stat.price == 1200.0);
        check("learning log line is formatted once with type/price/airborne/source",
                singleLearn != null && singleLearn.logLine.contains("learned runtime stat typeId=ProbeRuntimeAirSingle")
                        && singleLearn.logLine.contains("price=1200")
                        && singleLearn.logLine.contains("airborne=true")
                        && singleLearn.logLine.contains("source=runtime-properties"));
        check("CounterMatrix.power consults the learned cache for a single-currency type",
                matrix.power("ProbeRuntimeAirSingle") == 1200.0);

        Map<String, Object> override = new HashMap<>();
        override.put("price.credits", 99999.0);
        override.put("unit.movement", "LAND");
        UnitRuntimeState known = unit("c_tank", false, false, 1000f, 0f, 0f, 10f, override);
        UnitStatTable.Learning knownLearn = table.learn(known);
        check("runtime observation wins over an optional legacy TSV row with the same id",
                knownLearn != null && table.resolve("c_tank").price == 99999.0
                        && "runtime-learned".equals(table.resolve("c_tank").source));

        Map<String, Object> bad = new HashMap<>();
        bad.put("price.credits", Double.NaN);
        bad.put("price.resource.bad", Double.POSITIVE_INFINITY);
        UnitStatTable.Learning badLearn = table.learn(
                unit("ProbeBadPrice", false, false, 100f, 0f, 0f, 5f, bad));
        check("NaN/Infinity prices are guarded (no crash, finite price)",
                badLearn != null && !Double.isNaN(badLearn.stat.price)
                        && !Double.isInfinite(badLearn.stat.price));
        check("null unit and empty type return null",
                table.learn(null) == null
                        && table.learn(unit("", false, false, 1f, 0f, 0f, 1f, Collections.emptyMap())) == null);

        System.out.println();
        System.out.println("RESULT: " + passed + "/" + (passed + failed) + " checks passed");
        if (failed > 0) System.exit(1);
    }
}
