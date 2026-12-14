package com.silenceturrets.turret.data;

import com.silenceturrets.SilenceTurrets;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/**
 * Datapack reload listener loading turret definition overrides & custom turret entries from:
 *   data/<namespace>/turret_definitions/<id>.json
 * Triggered automatically on server start and `/reload`.
 */
public final class TurretDefinitionReloadListener extends SimpleJsonResourceReloadListener<TurretDefinition> {
    public TurretDefinitionReloadListener() {
        super(TurretDefinition.CODEC, FileToIdConverter.json("turret_definitions"));
    }

    @Override
    protected void apply(Map<Identifier, TurretDefinition> loaded, ResourceManager manager, ProfilerFiller profiler) {
        if (loaded.isEmpty()) {
            TurretDefinitions.resetToDefaults();
            return;
        }
        Map<Identifier, TurretDefinition> normalized = new LinkedHashMap<>();
        for (Map.Entry<Identifier, TurretDefinition> entry : loaded.entrySet()) {
            TurretDefinition def = entry.getValue();
            normalized.put(def.id(), def);
        }
        TurretDefinitions.applyDatapackOverrides(normalized);
        SilenceTurrets.LOGGER.info("Loaded {} datapack turret definition override(s) (generation {}).",
                normalized.size(), TurretDefinitions.reloadGeneration());
    }
}
