package rwcommander;

/** One unit type's mechanics, loaded from assets/mechanics-stats.tsv (generated from the RWX repo INIs). */
public final class UnitStat {
    public final String id;
    public final double price;
    public final double hp;
    public final double armor;
    public final double radius;
    public final String movement;       // LAND / AIR / WATER / HOVER / NONE
    public final boolean canAttack;
    public final boolean canHitGround;
    public final boolean canHitAir;
    public final boolean canHitSea;
    public final double range;
    public final double reloadMs;
    public final double damage;
    public final boolean isBuilding;
    public final String builtFrom;
    public final String source;

    // Optional raw columns (columns 16+ in mechanics-stats.tsv). 0 means "not supplied".
    public final double speed;
    public final double buildSpeed;
    public final double areaDamage;
    public final double splashRadius;
    public final double energyMax;
    public final double energyUsage;
    public final int canBuildCount;
    public final int transportCap;

    // Extra runtime facts used by the learned-stat cache (0/false when not supplied by TSV rows).
    public final double shield;
    public final boolean mobile;

    public UnitStat(String id, double price, double hp, double armor, double radius, String movement,
                      boolean canAttack, boolean canHitGround, boolean canHitAir, boolean canHitSea,
                      double range, double reloadMs, double damage, boolean isBuilding, String builtFrom, String source) {
        this(id, price, hp, armor, radius, movement, canAttack, canHitGround, canHitAir, canHitSea,
                range, reloadMs, damage, isBuilding, builtFrom, source,
                0, 0, 0, 0, 0, 0, 0, 0);
    }

    public UnitStat(String id, double price, double hp, double armor, double radius, String movement,
                      boolean canAttack, boolean canHitGround, boolean canHitAir, boolean canHitSea,
                      double range, double reloadMs, double damage, boolean isBuilding, String builtFrom, String source,
                      double speed, double buildSpeed, double areaDamage, double splashRadius,
                      double energyMax, double energyUsage, int canBuildCount, int transportCap) {
        this(id, price, hp, armor, radius, movement, canAttack, canHitGround, canHitAir, canHitSea,
                range, reloadMs, damage, isBuilding, builtFrom, source,
                speed, buildSpeed, areaDamage, splashRadius, energyMax, energyUsage, canBuildCount, transportCap,
                0.0, !isBuilding);
    }

    public UnitStat(String id, double price, double hp, double armor, double radius, String movement,
                      boolean canAttack, boolean canHitGround, boolean canHitAir, boolean canHitSea,
                      double range, double reloadMs, double damage, boolean isBuilding, String builtFrom, String source,
                      double speed, double buildSpeed, double areaDamage, double splashRadius,
                      double energyMax, double energyUsage, int canBuildCount, int transportCap,
                      double shield, boolean mobile) {
        this.id = id;
        this.price = price;
        this.hp = hp;
        this.armor = armor;
        this.radius = radius;
        this.movement = movement == null || movement.isEmpty() ? "LAND" : movement;
        this.canAttack = canAttack;
        this.canHitGround = canHitGround;
        this.canHitAir = canHitAir;
        this.canHitSea = canHitSea;
        this.range = range;
        this.reloadMs = reloadMs;
        this.damage = damage;
        this.isBuilding = isBuilding;
        this.builtFrom = builtFrom == null ? "" : builtFrom;
        this.source = source == null ? "" : source;
        this.speed = speed;
        this.buildSpeed = buildSpeed;
        this.areaDamage = areaDamage;
        this.splashRadius = splashRadius;
        this.energyMax = energyMax;
        this.energyUsage = energyUsage;
        this.canBuildCount = canBuildCount;
        this.transportCap = transportCap;
        this.shield = shield;
        this.mobile = mobile;
    }

    public double splashDps() {
        double dmg = areaDamage > 0 ? areaDamage : damage;
        if (!canAttack || areaDamage <= 0 || dmg <= 0) return 0.0;
        double reloadSec = reloadMs > 0 ? reloadMs / 1000.0 : 1.0;
        return dmg / reloadSec;
    }

    public double dps() {
        if (!canAttack || damage <= 0) return 0.0;
        double reloadSec = reloadMs > 0 ? reloadMs / 1000.0 : 1.0;
        return damage / reloadSec;
    }

    public boolean isAir() {
        return "AIR".equalsIgnoreCase(movement);
    }

    public boolean isWater() {
        return "WATER".equalsIgnoreCase(movement);
    }

    public boolean canHit(UnitStat target) {
        if (!canAttack) return false;
        if (target == null) return true;
        if (target.isAir()) return canHitAir;
        if (target.isWater()) return canHitSea;
        return canHitGround;
    }

    @Override
    public String toString() {
        return id + "(price=" + fmt(price) + ", hp=" + fmt(hp) + ", dps=" + fmt(dps())
                + ", move=" + movement + ", range=" + fmt(range) + ", building=" + isBuilding + ")";
    }


    private static String fmt(double v) {
        if (Math.abs(v - Math.rint(v)) < 1e-6) return Long.toString(Math.round(v));
        return String.format(java.util.Locale.ROOT, "%.1f", v);
    }
}
