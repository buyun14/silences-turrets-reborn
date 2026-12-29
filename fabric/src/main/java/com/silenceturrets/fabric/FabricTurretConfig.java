package com.silenceturrets.fabric;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.config.TurretConfig;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Lightweight JSON server config (config/silence_turrets.json) mirroring NeoForgeTurretConfig.
 * All 16 settings are optional; missing entries fall back to the shared defaults and the file is
 * rewritten so operators can discover every key.
 */
public final class FabricTurretConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "silence_turrets.json";

    private FabricTurretConfig() {
    }

    public static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }

    public static void load() {
        Path path = configPath();
        JsonObject json = new JsonObject();
        try {
            if (Files.exists(path)) {
                try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                    JsonElement parsed = GSON.fromJson(reader, JsonElement.class);
                    if (parsed != null && parsed.isJsonObject()) {
                        json = parsed.getAsJsonObject();
                    }
                }
            }
        } catch (IOException | RuntimeException e) {
            SilenceTurrets.LOGGER.warn("Failed to read {}; using defaults.", path, e);
        }

        double globalDamageMultiplier = getDouble(json, "globalDamageMultiplier", 1.0);
        double globalAttackSpeedMultiplier = getDouble(json, "globalAttackSpeedMultiplier", 1.0);
        double globalHealthMultiplier = getDouble(json, "globalHealthMultiplier", 1.0);

        int maxTechDamageBonusPercent = getInt(json, "maxTechDamageBonusPercent", 80);
        int maxTechSpeedBonusPercent = getInt(json, "maxTechSpeedBonusPercent", 60);
        int maxTechHealthLevels = getInt(json, "maxTechHealthLevels", 20);
        int maxTechHealHundredths = getInt(json, "maxTechHealHundredths", 200);
        int maxTechRangeBonus = getInt(json, "maxTechRangeBonus", 24);

        boolean hostileFireworkLauncherSpawn = getBoolean(json, "hostileFireworkLauncherSpawn", true);
        boolean hostileAmethystCannonSpawn = getBoolean(json, "hostileAmethystCannonSpawn", true);
        boolean hostileSentryGunSpawn = getBoolean(json, "hostileSentryGunSpawn", true);

        boolean muteTurretSounds = getBoolean(json, "muteTurretSounds", false);
        boolean droneDimensionFollow = getBoolean(json, "droneDimensionFollow", true);
        double submarineSpeed = getDouble(json, "submarineSpeed", 0.52);
        double submarineRange = getDouble(json, "submarineRange", 18.0);
        double submarineDamage = getDouble(json, "submarineDamage", 1.0);
        double submarineReload = getDouble(json, "submarineReload", 1.0);
        double droneEvasionRadius = getDouble(json, "droneEvasionRadius", 3.5);
        boolean droneShipEscort = getBoolean(json, "droneShipEscort", true);
        boolean allowFriendlyFire = getBoolean(json, "allowFriendlyFire", false);
        boolean enablePassiveOutOfCombatRegen = getBoolean(json, "enablePassiveOutOfCombatRegen", true);
        double techShardDropChance = getDouble(json, "techShardDropChance", 0.20);
        double soulDropChance = getDouble(json, "soulDropChance", 0.25);
        boolean magneticDisarmerStoreEquipment = getBoolean(json, "magneticDisarmerStoreEquipment", true);
        boolean enableTacticalHud = getBoolean(json, "enableTacticalHud", true);
        boolean enableRangeOverlay = getBoolean(json, "enableRangeOverlay", true);
        boolean enableGuiAnimations = getBoolean(json, "enableGuiAnimations", true);

        // Rewrite the file so every supported key is discoverable.
        try {
            Files.createDirectories(path.getParent());
            JsonObject out = new JsonObject();
            out.addProperty("globalDamageMultiplier", globalDamageMultiplier);
            out.addProperty("globalAttackSpeedMultiplier", globalAttackSpeedMultiplier);
            out.addProperty("globalHealthMultiplier", globalHealthMultiplier);
            out.addProperty("maxTechDamageBonusPercent", maxTechDamageBonusPercent);
            out.addProperty("maxTechSpeedBonusPercent", maxTechSpeedBonusPercent);
            out.addProperty("maxTechHealthLevels", maxTechHealthLevels);
            out.addProperty("maxTechHealHundredths", maxTechHealHundredths);
            out.addProperty("maxTechRangeBonus", maxTechRangeBonus);
            out.addProperty("hostileFireworkLauncherSpawn", hostileFireworkLauncherSpawn);
            out.addProperty("hostileAmethystCannonSpawn", hostileAmethystCannonSpawn);
            out.addProperty("hostileSentryGunSpawn", hostileSentryGunSpawn);
            out.addProperty("muteTurretSounds", muteTurretSounds);
            out.addProperty("droneDimensionFollow", droneDimensionFollow);
            out.addProperty("submarineSpeed", submarineSpeed);
            out.addProperty("submarineRange", submarineRange);
            out.addProperty("submarineDamage", submarineDamage);
            out.addProperty("submarineReload", submarineReload);
            out.addProperty("droneEvasionRadius", droneEvasionRadius);
            out.addProperty("droneShipEscort", droneShipEscort);
            out.addProperty("allowFriendlyFire", allowFriendlyFire);
            out.addProperty("enablePassiveOutOfCombatRegen", enablePassiveOutOfCombatRegen);
            out.addProperty("techShardDropChance", techShardDropChance);
            out.addProperty("soulDropChance", soulDropChance);
            out.addProperty("magneticDisarmerStoreEquipment", magneticDisarmerStoreEquipment);
            out.addProperty("enableTacticalHud", enableTacticalHud);
            out.addProperty("enableRangeOverlay", enableRangeOverlay);
            out.addProperty("enableGuiAnimations", enableGuiAnimations);
            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(out, writer);
            }
        } catch (IOException e) {
            SilenceTurrets.LOGGER.warn("Failed to write {}; continuing with in-memory values.", path, e);
        }

        TurretConfig.submarine = new TurretConfig.Submarine(submarineSpeed, submarineRange, submarineDamage, submarineReload);
        TurretConfig.setDroneEvasionRadius(droneEvasionRadius);
        TurretConfig.updateDroneTravel(droneDimensionFollow, droneShipEscort);
        TurretConfig.update(
                globalDamageMultiplier,
                globalAttackSpeedMultiplier,
                globalHealthMultiplier,
                maxTechDamageBonusPercent,
                maxTechSpeedBonusPercent,
                maxTechHealthLevels,
                maxTechHealHundredths,
                maxTechRangeBonus,
                hostileFireworkLauncherSpawn,
                hostileAmethystCannonSpawn,
                hostileSentryGunSpawn,
                muteTurretSounds,
                allowFriendlyFire,
                enablePassiveOutOfCombatRegen,
                techShardDropChance,
                soulDropChance
        );
        TurretConfig.updateMagneticDisarmerStoreEquipment(magneticDisarmerStoreEquipment);
        TurretConfig.updateDisplayPreferences(enableTacticalHud, enableRangeOverlay, enableGuiAnimations);
        SilenceTurrets.LOGGER.debug("Synced Silence's Turrets Fabric config (revision {}).", TurretConfig.revision());
    }

    private static double getDouble(JsonObject json, String key, double fallback) {
        JsonElement element = json.get(key);
        try {
            return element != null && element.isJsonPrimitive() ? element.getAsDouble() : fallback;
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static int getInt(JsonObject json, String key, int fallback) {
        JsonElement element = json.get(key);
        try {
            return element != null && element.isJsonPrimitive() ? element.getAsInt() : fallback;
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static boolean getBoolean(JsonObject json, String key, boolean fallback) {
        JsonElement element = json.get(key);
        try {
            return element != null && element.isJsonPrimitive() ? element.getAsBoolean() : fallback;
        } catch (RuntimeException e) {
            return fallback;
        }
    }
}
