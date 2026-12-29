package com.silenceturrets.config;

/**
 * Loader-agnostic hot-reloadable configuration values synchronized from
 * NeoForge SERVER config (silence_turrets-server.toml) or Fabric config.
 * Replaces all 9 original MCreator GameRules plus modern server tuning controls.
 */
public final class TurretConfig {
    public record Submarine(double speed, double range, double damage, double reload) {
        public Submarine {
            speed = Double.isFinite(speed) ? net.minecraft.util.Mth.clamp(speed, 0.1, 1.0) : 0.52;
            range = Double.isFinite(range) ? net.minecraft.util.Mth.clamp(range, 4, 48) : 18;
            damage = Double.isFinite(damage) ? net.minecraft.util.Mth.clamp(damage, 0.1, 10) : 1;
            reload = Double.isFinite(reload) ? net.minecraft.util.Mth.clamp(reload, 0.25, 5) : 1;
        }
    }

    public static volatile Submarine submarine = new Submarine(0.52, 18, 1, 1);

    private static volatile double globalDamageMultiplier = 1.0;
    private static volatile double globalAttackSpeedMultiplier = 1.0;
    private static volatile double globalHealthMultiplier = 1.0;

    private static volatile int maxTechDamageBonusPercent = 80;    // 100% -> 180%
    private static volatile int maxTechSpeedBonusPercent = 60;     // 100% -> 160%
    private static volatile int maxTechHealthLevels = 20;          // +80 HP
    private static volatile int maxTechHealHundredths = 200;       // 2.00 HP/s
    private static volatile int maxTechRangeBonus = 24;            // +24 blocks

    private static volatile boolean hostileFireworkLauncherSpawn = true;
    private static volatile boolean hostileAmethystCannonSpawn = true;
    private static volatile boolean hostileSentryGunSpawn = true;

    private static volatile boolean muteTurretSounds = false;
    private static volatile boolean droneDimensionFollow = true;
    private static volatile boolean droneShipEscort = true;

    private static volatile double droneEvasionRadius = 3.5;

    public static double droneEvasionRadius() { return droneEvasionRadius; }

    public static void setDroneEvasionRadius(double radius) {
        droneEvasionRadius = Double.isFinite(radius) ? net.minecraft.util.Mth.clamp(radius, 0.0, 6.0) : 3.5;
    }

    public static boolean droneDimensionFollow() { return droneDimensionFollow; }
    public static boolean droneShipEscort() { return droneShipEscort; }

    public static void updateDroneTravel(boolean follow, boolean escort) {
        droneDimensionFollow = follow;
        droneShipEscort = escort;
    }
    private static volatile boolean allowFriendlyFire = false;
    private static volatile boolean enablePassiveOutOfCombatRegen = true;
    private static volatile double techShardDropChance = 0.20;
    private static volatile double soulDropChance = 0.25;
    private static volatile boolean magneticDisarmerStoreEquipment = true;

    private static volatile boolean enableTacticalHud = true;
    private static volatile boolean enableRangeOverlay = true;
    private static volatile boolean enableGuiAnimations = true;

    private static volatile int revision = 0;

    private TurretConfig() {
    }

    public static void update(
            double damageMult,
            double attackSpeedMult,
            double healthMult,
            int maxTechDamageBonus,
            int maxTechSpeedBonus,
            int maxTechHealthLv,
            int maxTechHealHund,
            int maxTechRange,
            boolean spawnFirework,
            boolean spawnAmethyst,
            boolean spawnSentry,
            boolean muteSounds,
            boolean friendlyFire,
            boolean passiveRegen,
            double shardChance,
            double soulChance
    ) {
        globalDamageMultiplier = net.minecraft.util.Mth.clamp(damageMult, 0.1, 10.0);
        globalAttackSpeedMultiplier = net.minecraft.util.Mth.clamp(attackSpeedMult, 0.1, 5.0);
        globalHealthMultiplier = net.minecraft.util.Mth.clamp(healthMult, 0.1, 10.0);

        maxTechDamageBonusPercent = net.minecraft.util.Mth.clamp(maxTechDamageBonus, 0, 500);
        maxTechSpeedBonusPercent = net.minecraft.util.Mth.clamp(maxTechSpeedBonus, 0, 500);
        maxTechHealthLevels = net.minecraft.util.Mth.clamp(maxTechHealthLv, 0, 200);
        maxTechHealHundredths = net.minecraft.util.Mth.clamp(maxTechHealHund, 0, 2000);
        maxTechRangeBonus = net.minecraft.util.Mth.clamp(maxTechRange, 0, 64);

        hostileFireworkLauncherSpawn = spawnFirework;
        hostileAmethystCannonSpawn = spawnAmethyst;
        hostileSentryGunSpawn = spawnSentry;

        muteTurretSounds = muteSounds;
        allowFriendlyFire = friendlyFire;
        enablePassiveOutOfCombatRegen = passiveRegen;
        techShardDropChance = net.minecraft.util.Mth.clamp(shardChance, 0.0, 1.0);
        soulDropChance = net.minecraft.util.Mth.clamp(soulChance, 0.0, 1.0);

        revision++;
    }

    public static double globalDamageMultiplier() {
        return globalDamageMultiplier;
    }

    public static double globalAttackSpeedMultiplier() {
        return globalAttackSpeedMultiplier;
    }

    public static double globalHealthMultiplier() {
        return globalHealthMultiplier;
    }

    public static int maxTechDamageBonusPercent() {
        return maxTechDamageBonusPercent;
    }

    public static int maxTechSpeedBonusPercent() {
        return maxTechSpeedBonusPercent;
    }

    public static int maxTechHealthLevels() {
        return maxTechHealthLevels;
    }

    public static int maxTechHealHundredths() {
        return maxTechHealHundredths;
    }

    public static int maxTechRangeBonus() {
        return maxTechRangeBonus;
    }

    public static boolean hostileFireworkLauncherSpawn() {
        return hostileFireworkLauncherSpawn;
    }

    public static boolean hostileAmethystCannonSpawn() {
        return hostileAmethystCannonSpawn;
    }

    public static boolean hostileSentryGunSpawn() {
        return hostileSentryGunSpawn;
    }

    public static boolean muteTurretSounds() {
        return muteTurretSounds;
    }

    public static boolean allowFriendlyFire() {
        return allowFriendlyFire;
    }

    public static boolean enablePassiveOutOfCombatRegen() {
        return enablePassiveOutOfCombatRegen;
    }

    public static double techShardDropChance() {
        return techShardDropChance;
    }

    public static double soulDropChance() {
        return soulDropChance;
    }

    public static void updateMagneticDisarmerStoreEquipment(boolean storeEquipment) {
        magneticDisarmerStoreEquipment = storeEquipment;
        revision++;
    }

    public static boolean magneticDisarmerStoreEquipment() {
        return magneticDisarmerStoreEquipment;
    }

    public static void updateDisplayPreferences(boolean tacticalHud, boolean rangeOverlay, boolean guiAnimations) {
        enableTacticalHud = tacticalHud;
        enableRangeOverlay = rangeOverlay;
        enableGuiAnimations = guiAnimations;
        revision++;
    }

    private static volatile boolean localHud = true, localRange = true, localAnimations = true;

    public static void localDisplay(boolean hud, boolean range, boolean animations) {
        localHud = hud;
        localRange = range;
        localAnimations = animations;
    }

    public static boolean enableTacticalHud() {
        return enableTacticalHud && localHud;
    }

    public static boolean enableRangeOverlay() {
        return enableRangeOverlay && localRange;
    }

    public static boolean enableGuiAnimations() {
        return enableGuiAnimations && localAnimations;
    }

    public static int revision() {
        return revision;
    }
}
