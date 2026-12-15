package com.silenceturrets.turret.data;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import com.silenceturrets.SilenceTurrets;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/**
 * Datapack reload listener loading turret definition overrides and custom turret entries from:
 *   data/<namespace>/turret_definitions/<id>.json
 * Triggered automatically on server start and datapack reload.
 */
public final class TurretDefinitionReloadListener extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new Gson();

    public TurretDefinitionReloadListener() {
        super(GSON, "turret_definitions");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> objects, ResourceManager manager, ProfilerFiller profiler) {
        if (objects.isEmpty()) {
            TurretDefinitions.resetToDefaults();
            return;
        }
        Map<ResourceLocation, TurretDefinition> normalized = new LinkedHashMap<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : objects.entrySet()) {
            TurretDefinition.CODEC.parse(JsonOps.INSTANCE, entry.getValue())
                    .resultOrPartial(error -> SilenceTurrets.LOGGER.error(
                            "Failed to parse turret definition {}: {}", entry.getKey(), error))
                    .ifPresent(def -> normalized.put(def.id(), def));
        }
        TurretDefinitions.applyDatapackOverrides(normalized);
        SilenceTurrets.LOGGER.info("Loaded {} datapack turret definition override(s) (generation {}).",
                normalized.size(), TurretDefinitions.reloadGeneration());
    }
}
