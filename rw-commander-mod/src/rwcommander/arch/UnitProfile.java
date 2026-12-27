package rwcommander.arch;

import rwcommander.UnitStat;

/** Normalized profile of one unit/building type, derived from raw stats only (no hardcoded ids). */
public final class UnitProfile {
    /** Optional runtime-supplied raw traits (from live UnitRuntimeState / engine properties). */
    public static final class RuntimeTraits {
        public boolean observed;
        public double maxHealth;
        public double armor;
        public double radius;
        public double incomePerMin;
        public double transportCap;
        public boolean airborne;
        public boolean building;
        public boolean builder;
        public boolean factory;
        public boolean harvester;
        public boolean placeOnlyOnResourcePool;
        // Combat facts exposed by the live engine (mapped from generic properties, never names).
        public boolean canAttackKnown;
        public boolean canAttack;
        public boolean canHitGround;
        public boolean canHitAir;
        public boolean canHitSea;
        public double range;
        public double reloadMs;
        public double damage;
        public String movement = "";
        // Single-currency comparable price; 0 when absent or multi-currency.
        public boolean priceKnown;
        public double price;

        public void merge(RuntimeTraits other) {
            if (other == null) return;
            observed |= other.observed;
            if (other.maxHealth > 0) maxHealth = other.maxHealth;
            armor = other.observed ? other.armor : Math.max(armor, other.armor);
            radius = other.observed ? other.radius : Math.max(radius, other.radius);
            incomePerMin = Math.max(incomePerMin, other.incomePerMin);
            transportCap = Math.max(transportCap, other.transportCap);
            airborne = other.observed ? other.airborne : (airborne || other.airborne);
            building = other.observed ? other.building : (building || other.building);
            builder |= other.builder;
            factory |= other.factory;
            harvester |= other.harvester;
            placeOnlyOnResourcePool |= other.placeOnlyOnResourcePool;
            if (other.canAttackKnown) {
                canAttackKnown = true;
                canAttack = other.canAttack;
            }
            canHitGround |= other.canHitGround;
            canHitAir |= other.canHitAir;
            canHitSea |= other.canHitSea;
            if (other.range > 0) range = other.range;
            if (other.reloadMs > 0) reloadMs = other.reloadMs;
            if (other.damage > 0) damage = other.damage;
            if (other.movement != null && !other.movement.isEmpty()) movement = other.movement;
            if (other.priceKnown) {
                priceKnown = true;
                price = other.price;
            }
        }

        /** Stable text signature used to detect runtime trait changes. */
        public String signature() {
            return String.format(java.util.Locale.ROOT,
                    "%b|%.1f|%.1f|%.1f|%.1f|%.1f|%b|%b|%b|%b|%b|%b|%b|%b|%b|%b|%b|%.1f|%.1f|%.1f|%s|%b|%.1f",
                    observed, maxHealth, armor, radius, incomePerMin, transportCap, airborne, building, builder,
                    factory, harvester, placeOnlyOnResourcePool, canAttackKnown, canAttack, canHitGround,
                    canHitAir, canHitSea, range, reloadMs, damage, movement, priceKnown, price);
        }
    }

    public final String id;
    public final boolean building;
    public final String movementType;
    public final double cost;
    public final double maxHp;
    public final double armor;
    public final double radius;
    public final double range;
    public final double reloadMs;
    public final double speed;
    public final double buildSpeed;
    public final double dpsGround;
    public final double dpsAir;
    public final double dpsSea;
    public final double splashDps;
    public final double splashRadius;
    public final double incomePerMin;
    public final double secondaryUpkeep;
    public final double energyMax;
    public final double transportCapacity;
    public final boolean canAttack;
    public final boolean canBuild;
    public final boolean isHarvester;
    public final boolean isBuilder;
    public final boolean isFactory;
    public final boolean placeOnlyOnResourcePool;
    public final String builtFrom;
    public final String source;
    public final CapabilityVector capabilities;

    private UnitProfile(String id, boolean building, String movementType, double cost, double maxHp, double armor,
                         double radius, double range, double reloadMs, double speed, double buildSpeed,
                         double dpsGround, double dpsAir, double dpsSea, double splashDps, double splashRadius,
                         double incomePerMin, double secondaryUpkeep, double energyMax, double transportCapacity,
                         boolean canAttack, boolean canBuild, boolean isHarvester, boolean isBuilder,
                         boolean isFactory, boolean placeOnlyOnResourcePool, String builtFrom, String source,
                         CapabilityVector capabilities) {
        this.id = id == null ? "" : id;
        this.building = building;
        this.movementType = movementType == null || movementType.isEmpty() ? "LAND" : movementType;
        this.cost = safe(cost);
        this.maxHp = safe(maxHp);
        this.armor = safe(armor);
        this.radius = safe(radius);
        this.range = safe(range);
        this.reloadMs = safe(reloadMs);
        this.speed = safe(speed);
        this.buildSpeed = safe(buildSpeed);
        this.dpsGround = safe(dpsGround);
        this.dpsAir = safe(dpsAir);
        this.dpsSea = safe(dpsSea);
        this.splashDps = safe(splashDps);
        this.splashRadius = safe(splashRadius);
        this.incomePerMin = safe(incomePerMin);
        this.secondaryUpkeep = safe(secondaryUpkeep);
        this.energyMax = safe(energyMax);
        this.transportCapacity = safe(transportCapacity);
        this.canAttack = canAttack;
        this.canBuild = canBuild;
        this.isHarvester = isHarvester;
        this.isBuilder = isBuilder;
        this.isFactory = isFactory;
        this.placeOnlyOnResourcePool = placeOnlyOnResourcePool;
        this.builtFrom = builtFrom == null ? "" : builtFrom;
        this.source = source == null ? "" : source;
        this.capabilities = capabilities == null ? new CapabilityVector() : capabilities;
    }

    /** Clamps NaN/Infinity to 0 and negative values to 0 so broken/free mod stats stay finite. */
    private static double safe(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0.0;
        return Math.max(0.0, v);
    }

    public static double safeDenominator(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v) || v < 1.0) return 1.0;
        return v;
    }

    public static UnitProfile fromStat(UnitStat s, RuntimeTraits rt) {
        if (s == null) return null;
        RuntimeTraits r = rt == null ? new RuntimeTraits() : rt;
        // Runtime truth always wins where the live engine exposed a value.
        boolean building = r.observed ? r.building : (s.isBuilding || r.building);
        String movement = s.movement;
        if (r.movement != null && !r.movement.isEmpty()) movement = r.movement;
        else if (r.observed && r.airborne) movement = "AIR";
        else if (r.observed && r.building) movement = "NONE";
        if (r.airborne && !"AIR".equalsIgnoreCase(movement)) movement = "AIR";
        double hp = r.maxHealth > 0 ? r.maxHealth : s.hp;
        double arm = r.observed ? r.armor : Math.max(s.armor, r.armor);
        double radius = r.observed ? r.radius : Math.max(s.radius, r.radius);
        double cost = (r.priceKnown && r.price > 0) ? r.price : s.price;
        double speed = s.speed > 0 ? s.speed : defaultSpeed(movement);
        boolean canAttack = r.canAttackKnown ? r.canAttack : s.canAttack;
        boolean hitGround = r.canHitGround || s.canHitGround;
        boolean hitAir = r.canHitAir || s.canHitAir;
        boolean hitSea = r.canHitSea || s.canHitSea;
        if (canAttack && !hitGround && !hitAir && !hitSea) {
            hitGround = true;
            hitAir = true;
            hitSea = true;
        }
        double effRange = r.range > 0 ? r.range : s.range;
        double effReload = r.reloadMs > 0 ? r.reloadMs : s.reloadMs;
        double effDamage = r.damage > 0 ? r.damage : s.damage;
        double reloadSec = effReload > 0 ? effReload / 1000.0 : 1.0;
        double dps = (canAttack && effDamage > 0) ? effDamage / reloadSec : 0.0;
        double dpsGround = (canAttack && hitGround) ? dps : 0.0;
        double dpsAir = (canAttack && hitAir) ? dps : 0.0;
        double dpsSea = (canAttack && hitSea) ? dps : 0.0;
        double splashDps = s.canAttack ? s.splashDps() : 0.0;
        boolean canBuild = s.canBuildCount > 0 || r.builder || r.factory;
        boolean harvester = r.harvester;
        double income = r.incomePerMin;
        if (harvester && income <= 0) income = 0.0;
        double transport = Math.max(s.transportCap, r.transportCap);
        CapabilityVector caps = computeCapabilities(canAttack, hitAir, movement, building, hp, arm, radius,
                speed, effRange, dpsGround, dpsAir, splashDps, s.splashRadius, s.canBuildCount,
                r.builder, r.factory, harvester, income, transport, cost);
        return new UnitProfile(s.id, building, movement, cost, hp, arm, radius, effRange, effReload, speed,
                s.buildSpeed, dpsGround, dpsAir, dpsSea, splashDps, s.splashRadius, income, s.energyUsage,
                s.energyMax, transport, canAttack, canBuild, harvester, r.builder, r.factory,
                r.placeOnlyOnResourcePool, s.builtFrom, "runtime-first", caps);
    }

    /** Builds a profile for a type observed at runtime but absent from the mechanics table. */
    public static UnitProfile fromRuntimeOnly(String typeId, RuntimeTraits rt) {
        RuntimeTraits r = rt == null ? new RuntimeTraits() : rt;
        String movement = r.movement != null && !r.movement.isEmpty()
                ? r.movement : (r.airborne ? "AIR" : (r.building ? "NONE" : "LAND"));
        double speed = defaultSpeed(movement);
        double cost = r.priceKnown ? r.price : 0.0;
        double hp = r.maxHealth;
        double arm = r.armor;
        // Unknown types default to "can attack" only when the engine did not say otherwise.
        boolean canAttack = r.canAttackKnown ? r.canAttack : true;
        boolean hitGround = r.canHitGround;
        boolean hitAir = r.canHitAir;
        boolean hitSea = r.canHitSea;
        if (canAttack && !hitGround && !hitAir && !hitSea) {
            hitGround = true;
            hitAir = true;
            hitSea = true;
        }
        double range = r.range > 0 ? r.range : 180.0;
        double reload = r.reloadMs > 0 ? r.reloadMs : 1000.0;
        double damage = r.damage > 0 ? r.damage : 0.0;
        double reloadSec = reload > 0 ? reload / 1000.0 : 1.0;
        double dps = canAttack && damage > 0 ? damage / reloadSec : 0.0;
        double dpsGround = canAttack && hitGround ? dps : 0.0;
        double dpsAir = canAttack && hitAir ? dps : 0.0;
        double dpsSea = canAttack && hitSea ? dps : 0.0;
        CapabilityVector caps = computeCapabilities(canAttack, hitAir, movement, r.building, hp, arm, r.radius, speed,
                range, dpsGround, dpsAir, 0.0, 0.0, 0, r.builder, r.factory, r.harvester, r.incomePerMin,
                r.transportCap, cost);
        return new UnitProfile(typeId, r.building, movement, cost, hp, arm, r.radius, range, reload, speed, 0.0,
                dpsGround, dpsAir, dpsSea, 0.0, 0.0, r.incomePerMin, 0.0, 0.0, r.transportCap, canAttack,
                r.builder || r.factory, r.harvester, r.builder, r.factory, r.placeOnlyOnResourcePool, "",
                "runtime-observed", caps);
    }

    private static double range(UnitStat s) {
        return s.range;
    }

    private static double defaultSpeed(String movement) {
        if (movement == null) return 0.0;
        String m = movement.toUpperCase(java.util.Locale.ROOT);
        if (m.contains("AIR") || m.contains("FLY")) return 2.0;
        if (m.contains("HOVER")) return 1.7;
        if (m.contains("AMPHIB")) return 1.4;
        if (m.contains("WATER") || m.contains("NAVAL") || m.contains("SHIP")) return 1.2;
        if (m.contains("LAND")) return 1.2;
        return 0.0;
    }

    private static CapabilityVector computeCapabilities(boolean canAttack, boolean canHitAir, String movement,
                                                        boolean building, double hp, double armor, double radius,
                                                        double speed, double range, double dpsGround, double dpsAir,
                                                        double splashDps, double splashRadius, int canBuildCount,
                                                        boolean builder, boolean factory, boolean harvester,
                                                        double incomePerMin, double transport, double cost) {
        CapabilityVector c = new CapabilityVector();
        double effHp = hp * (1.0 + Math.max(0.0, armor) / 100.0);
        double mobility = 0.0;
        if (!building) {
            double moveFactor;
            String m = movement == null ? "" : movement.toUpperCase(java.util.Locale.ROOT);
            if (m.contains("AIR") || m.contains("FLY")) moveFactor = 1.0;
            else if (m.contains("HOVER")) moveFactor = 0.85;
            else if (m.contains("AMPHIB")) moveFactor = 0.75;
            else if (m.contains("LAND")) moveFactor = 0.7;
            else if (m.contains("WATER") || m.contains("NAVAL") || m.contains("SHIP")) moveFactor = 0.6;
            else moveFactor = 0.0;
            double speedFactor = CapabilityVector.clamp01(speed / 3.0);
            mobility = CapabilityVector.clamp01(0.6 * moveFactor + 0.4 * speedFactor);
        }
        c.set(CapabilityVector.COMBAT_GROUND, canAttack
                ? CapabilityVector.clamp01((dpsGround + 0.5 * splashDps) / 100.0) : 0.0);
        c.set(CapabilityVector.COMBAT_AIR, canAttack && canHitAir
                ? CapabilityVector.clamp01((dpsAir + 0.5 * splashDps) / 100.0) : 0.0);
        c.set(CapabilityVector.ANTI_AIR, canAttack && canHitAir && dpsAir > 0
                ? CapabilityVector.clamp01(0.35 + 0.65 * (dpsAir / 80.0)) : 0.0);
        double artillery = 0.0;
        if (canAttack) {
            if (range >= 200.0) {
                artillery += 0.45 + 0.55 * CapabilityVector.clamp01((range - 200.0) / 300.0);
            } else {
                artillery += 0.3 * CapabilityVector.clamp01(range / 200.0);
            }
            if (splashDps > 0) artillery += 0.3;
            if (splashRadius > 0) artillery += 0.15;
        }
        c.set(CapabilityVector.ARTILLERY, CapabilityVector.clamp01(artillery));
        c.set(CapabilityVector.MOBILITY, mobility);
        c.set(CapabilityVector.TANKINESS, CapabilityVector.clamp01(effHp / 3000.0));
        double harvest = harvester ? 1.0 : CapabilityVector.clamp01(incomePerMin / 500.0);
        c.set(CapabilityVector.HARVESTER_INCOME, harvest);
        double builderPower = 0.0;
        if (builder) builderPower = 1.0;
        else if (factory) builderPower = 0.5;
        else if (canBuildCount > 0) {
            builderPower = CapabilityVector.clamp01(0.5 + 0.5 * Math.min(1.0, canBuildCount / 3.0));
        }
        c.set(CapabilityVector.BUILDER_POWER, builderPower);
        c.set(CapabilityVector.TRANSPORT_CAP, CapabilityVector.clamp01(transport / 10.0));
        double scout = building ? 0.0 : CapabilityVector.clamp01(0.45 * mobility
                + 0.35 * (1.0 - CapabilityVector.clamp01(cost / 2000.0))
                + 0.20 * (1.0 - CapabilityVector.clamp01(hp / 3000.0)));
        c.set(CapabilityVector.VISION_SCOUT, scout);
        double superweapon = 0.0;
        if (canAttack) {
            double aoe = CapabilityVector.clamp01(splashDps / 100.0);
            double reach = CapabilityVector.clamp01((range - 180.0) / 300.0);
            double blast = CapabilityVector.clamp01(splashRadius / 140.0);
            superweapon = CapabilityVector.clamp01(0.45 * aoe + 0.35 * reach + 0.20 * blast);
            if (building && range >= 280.0 && splashDps > 0.0) superweapon = Math.max(superweapon, 0.65);
        }
        double antiNuke = 0.0;
        if (canAttack && canHitAir) {
            antiNuke = CapabilityVector.clamp01(0.55 * c.get(CapabilityVector.ANTI_AIR)
                    + 0.25 * mobility + 0.20 * CapabilityVector.clamp01(speed / 3.0));
        }
        c.set(CapabilityVector.SUPERWEAPON_ANTI_NUKE, Math.max(superweapon, antiNuke));
        return c;
    }

    public double effectiveHp() {
        return maxHp * (1.0 + Math.max(0.0, armor) / 100.0);
    }

    public double totalDps() {
        return dpsGround + dpsAir + dpsSea;
    }

    public double effectiveHpPerCost() {
        return effectiveHp() / safeDenominator(cost);
    }

    public double dpsPerCost() {
        return totalDps() / safeDenominator(cost);
    }

    public double incomePerCost() {
        return incomePerMin / safeDenominator(cost);
    }

    public double paybackTimeSeconds() {
        if (incomePerMin <= 0.0) return Double.POSITIVE_INFINITY;
        double perSecond = incomePerMin / 60.0;
        if (!(perSecond > 0.0)) return Double.POSITIVE_INFINITY;
        return cost / perSecond;
    }

    public double lanchesterStrength() {
        return effectiveHp() * totalDps();
    }

    public double lanchesterPerCost() {
        return lanchesterStrength() / safeDenominator(cost);
    }

    public double capability(String name) {
        return capabilities.get(name);
    }

    @Override
    public String toString() {
        return "UnitProfile(" + id + ", building=" + building + ", move=" + movementType
                + ", cost=" + String.format(java.util.Locale.ROOT, "%.0f", cost)
                + ", hp=" + String.format(java.util.Locale.ROOT, "%.0f", maxHp)
                + ", dps=" + String.format(java.util.Locale.ROOT, "%.1f", totalDps())
                + ", income=" + String.format(java.util.Locale.ROOT, "%.1f", incomePerMin) + ")";
    }
}
