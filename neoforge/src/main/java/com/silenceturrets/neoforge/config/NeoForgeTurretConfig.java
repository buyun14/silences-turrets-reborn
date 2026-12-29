package com.silenceturrets.neoforge.config;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.config.TurretConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * NeoForge SERVER configuration specification (config/silence_turrets-server.toml).
 * Automatically synced into loader-agnostic TurretConfig on load and reload.
 */
public final class NeoForgeTurretConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.DoubleValue GLOBAL_DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue GLOBAL_ATTACK_SPEED_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue GLOBAL_HEALTH_MULTIPLIER;

    public static final ModConfigSpec.IntValue MAX_TECH_DAMAGE_BONUS_PERCENT;
    public static final ModConfigSpec.IntValue MAX_TECH_SPEED_BONUS_PERCENT;
    public static final ModConfigSpec.IntValue MAX_TECH_HEALTH_LEVELS;
    public static final ModConfigSpec.IntValue MAX_TECH_HEAL_HUNDREDTHS;
    public static final ModConfigSpec.IntValue MAX_TECH_RANGE_BONUS;

    public static final ModConfigSpec.BooleanValue HOSTILE_FIREWORK_LAUNCHER_SPAWN;
    public static final ModConfigSpec.BooleanValue HOSTILE_AMETHYST_CANNON_SPAWN;
    public static final ModConfigSpec.BooleanValue HOSTILE_SENTRY_GUN_SPAWN;

    public static final ModConfigSpec.BooleanValue MUTE_TURRET_SOUNDS;
    public static final ModConfigSpec.BooleanValue DRONE_DIMENSION_FOLLOW;
    public static final ModConfigSpec.BooleanValue DRONE_SHIP_ESCORT;
    public static final ModConfigSpec.DoubleValue SUB_SPEED;
    public static final ModConfigSpec.DoubleValue SUB_RANGE;
    public static final ModConfigSpec.DoubleValue SUB_DAMAGE;
    public static final ModConfigSpec.DoubleValue SUB_RELOAD;
    public static final ModConfigSpec.DoubleValue DRONE_EVASION_RADIUS;
    public static final ModConfigSpec.BooleanValue ALLOW_FRIENDLY_FIRE;
    public static final ModConfigSpec.BooleanValue ENABLE_PASSIVE_REGEN;
    public static final ModConfigSpec.DoubleValue TECH_SHARD_DROP_CHANCE;
    public static final ModConfigSpec.DoubleValue SOUL_DROP_CHANCE;
    public static final ModConfigSpec.BooleanValue MAGNETIC_DISARMER_STORE_EQUIPMENT;

    public static final ModConfigSpec.BooleanValue ENABLE_TACTICAL_HUD;
    public static final ModConfigSpec.BooleanValue ENABLE_RANGE_OVERLAY;
    public static final ModConfigSpec.BooleanValue ENABLE_GUI_ANIMATIONS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.comment("Global balance multipliers applied to all turrets").push("balance");
        GLOBAL_DAMAGE_MULTIPLIER = b.comment("Global damage multiplier (default 1.0)")
                .defineInRange("globalDamageMultiplier", 1.0, 0.1, 10.0);
        GLOBAL_ATTACK_SPEED_MULTIPLIER = b.comment("Global attack speed multiplier (default 1.0)")
                .defineInRange("globalAttackSpeedMultiplier", 1.0, 0.1, 5.0);
        GLOBAL_HEALTH_MULTIPLIER = b.comment("Global max health multiplier (default 1.0)")
                .defineInRange("globalHealthMultiplier", 1.0, 0.1, 10.0);
        b.pop();

        b.comment("Global tech tree upgrade caps (replaces original packed GameRules)").push("tech_caps");
        MAX_TECH_DAMAGE_BONUS_PERCENT = b.comment("Max global damage tech bonus percent (default 80 => 180% total)")
                .defineInRange("maxTechDamageBonusPercent", 80, 0, 500);
        MAX_TECH_SPEED_BONUS_PERCENT = b.comment("Max global attack speed tech bonus percent (default 60 => 160% total)")
                .defineInRange("maxTechSpeedBonusPercent", 60, 0, 500);
        MAX_TECH_HEALTH_LEVELS = b.comment("Max global health tech steps (+4 HP per step; default 20 => +80 HP)")
                .defineInRange("maxTechHealthLevels", 20, 0, 200);
        MAX_TECH_HEAL_HUNDREDTHS = b.comment("Max global passive regen in 0.01 HP/s units (default 200 => 2.00 HP/s)")
                .defineInRange("maxTechHealHundredths", 200, 0, 2000);
        MAX_TECH_RANGE_BONUS = b.comment("Max global range tech bonus in blocks (default 24)")
                .defineInRange("maxTechRangeBonus", 24, 0, 64);
        b.pop();

        b.comment("Wild hostile modified turret spawn controls").push("hostile_turrets");
        HOSTILE_FIREWORK_LAUNCHER_SPAWN = b.comment("Allow Modified Firework Launcher spawns")
                .define("hostileFireworkLauncherSpawn", true);
        HOSTILE_AMETHYST_CANNON_SPAWN = b.comment("Allow Modified Amethyst Cannon spawns")
                .define("hostileAmethystCannonSpawn", true);
        HOSTILE_SENTRY_GUN_SPAWN = b.comment("Allow Modified Sentry Gun spawns")
                .define("hostileSentryGunSpawn", true);
        b.pop();

        b.comment("Gameplay & quality-of-life rules").push("gameplay");
        DRONE_DIMENSION_FOLLOW = b.comment("Follow the owner across dimensions. Hold Position stays behind. Disable to recall instead.")
                .define("droneDimensionFollow", true);
        DRONE_SHIP_ESCORT = b.comment("Use exterior formation slots when riding an Unbound ship.")
                .define("droneShipEscort", true);
        SUB_SPEED = b.comment("Cruise speed in blocks per tick").defineInRange("submarineSpeed", 0.52, 0.1, 1.0);
        SUB_RANGE = b.comment("Base underwater lock range in blocks").defineInRange("submarineRange", 18.0, 4.0, 48.0);
        SUB_DAMAGE = b.comment("Weapon damage multiplier").defineInRange("submarineDamage", 1.0, 0.1, 10.0);
        SUB_RELOAD = b.comment("Reload duration multiplier").defineInRange("submarineReload", 1.0, 0.25, 5.0);
        DRONE_EVASION_RADIUS = b.comment("Autonomous drone combat maneuver radius in blocks. Zero disables evasion.")
                .defineInRange("droneEvasionRadius", 3.5, 0.0, 6.0);
        MUTE_TURRET_SOUNDS = b.comment("Mute turret firing sound effects globally")
                .define("muteTurretSounds", false);
        ALLOW_FRIENDLY_FIRE = b.comment("Allow friendly turrets to damage other friendly turrets")
                .define("allowFriendlyFire", false);
        ENABLE_PASSIVE_REGEN = b.comment("Allow turrets to passively regenerate health from global Heal tech while idle")
                .define("enablePassiveOutOfCombatRegen", true);
        TECH_SHARD_DROP_CHANCE = b.comment("Base probability for turret kills to drop a Tech Shard (default 0.20)")
                .defineInRange("techShardDropChance", 0.20, 0.0, 1.0);
        SOUL_DROP_CHANCE = b.comment("Base probability for Nether/Soul turret kills to drop a Soul (default 0.25)")
                .defineInRange("soulDropChance", 0.25, 0.0, 1.0);
        MAGNETIC_DISARMER_STORE_EQUIPMENT = b.comment("Store stripped enemy equipment (with battle-wear durability) in Turret Loot Buffer / Logistics Bench after Magnetic Disarmer shrapnel blast (false = vaporize into nuggets)")
                .define("magneticDisarmerStoreEquipment", true);
        b.pop();

        b.comment("Tactical UI, HUD, and 3D overlay display controls").push("display");
        ENABLE_TACTICAL_HUD = b.comment("Show compact crosshair tactical HUD card when aiming at turrets or workstations")
                .define("enableTacticalHud", true);
        ENABLE_RANGE_OVERLAY = b.comment("Render 3D ground range / support aura / blind-zone rings when pinned or sneaking with tools")
                .define("enableRangeOverlay", true);
        ENABLE_GUI_ANIMATIONS = b.comment("Enable smooth opening/fade transitions on tactical UI panels and HUD")
                .define("enableGuiAnimations", true);
        b.pop();

        SPEC = b.build();
    }

    private NeoForgeTurretConfig() {
    }

    public static void bake() {
        TurretConfig.submarine = new TurretConfig.Submarine(SUB_SPEED.get(), SUB_RANGE.get(), SUB_DAMAGE.get(), SUB_RELOAD.get());
        TurretConfig.setDroneEvasionRadius(DRONE_EVASION_RADIUS.get());
        TurretConfig.updateDroneTravel(DRONE_DIMENSION_FOLLOW.get(), DRONE_SHIP_ESCORT.get());
        TurretConfig.update(
                GLOBAL_DAMAGE_MULTIPLIER.get(),
                GLOBAL_ATTACK_SPEED_MULTIPLIER.get(),
                GLOBAL_HEALTH_MULTIPLIER.get(),
                MAX_TECH_DAMAGE_BONUS_PERCENT.get(),
                MAX_TECH_SPEED_BONUS_PERCENT.get(),
                MAX_TECH_HEALTH_LEVELS.get(),
                MAX_TECH_HEAL_HUNDREDTHS.get(),
                MAX_TECH_RANGE_BONUS.get(),
                HOSTILE_FIREWORK_LAUNCHER_SPAWN.get(),
                HOSTILE_AMETHYST_CANNON_SPAWN.get(),
                HOSTILE_SENTRY_GUN_SPAWN.get(),
                MUTE_TURRET_SOUNDS.get(),
                ALLOW_FRIENDLY_FIRE.get(),
                ENABLE_PASSIVE_REGEN.get(),
                TECH_SHARD_DROP_CHANCE.get(),
                SOUL_DROP_CHANCE.get()
        );
        TurretConfig.updateMagneticDisarmerStoreEquipment(MAGNETIC_DISARMER_STORE_EQUIPMENT.get());
        TurretConfig.updateDisplayPreferences(
                ENABLE_TACTICAL_HUD.get(),
                ENABLE_RANGE_OVERLAY.get(),
                ENABLE_GUI_ANIMATIONS.get()
        );
        SilenceTurrets.LOGGER.debug("Synced Silence's Turrets server config (revision {}).", TurretConfig.revision());
    }
}
