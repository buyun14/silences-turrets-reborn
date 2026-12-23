package com.silenceturrets.drone;

import net.minecraft.resources.ResourceLocation;

/**
 * Immutable data-driven archetype definition for a Portable Companion Drone.
 */
public record DroneDefinition(
        ResourceLocation id,
        DroneRole role,
        double maxHealth,
        double baseDamage,
        int cooldownTicks,
        double range,
        double orbitRadius,
        double orbitHeight,
        int swarmCount,
        int accentRgb,
        ResourceLocation modelId,
        ResourceLocation textureId
) {
    public String translationKey() {
        return "item." + id.getNamespace() + "." + id.getPath();
    }

    public String descriptionKey() {
        return "tooltip." + id.getNamespace() + ".drone." + id.getPath();
    }

    public ResourceLocation glowTextureId() {
        String path = textureId.getPath();
        return ResourceLocation.fromNamespaceAndPath(textureId.getNamespace(), path.replace(".png", "_glow.png"));
    }
}
