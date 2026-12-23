package com.silenceturrets.drone;

import net.minecraft.resources.Identifier;

/**
 * Immutable data-driven archetype definition for a Portable Companion Drone.
 */
public record DroneDefinition(
        Identifier id,
        DroneRole role,
        double maxHealth,
        double baseDamage,
        int cooldownTicks,
        double range,
        double orbitRadius,
        double orbitHeight,
        int swarmCount,
        int accentRgb,
        Identifier modelId,
        Identifier textureId
) {
    public String translationKey() {
        return "item." + id.getNamespace() + "." + id.getPath();
    }

    public String descriptionKey() {
        return "tooltip." + id.getNamespace() + ".drone." + id.getPath();
    }

    public Identifier glowTextureId() {
        String path = textureId.getPath();
        return Identifier.fromNamespaceAndPath(textureId.getNamespace(), path.replace(".png", "_glow.png"));
    }
}
