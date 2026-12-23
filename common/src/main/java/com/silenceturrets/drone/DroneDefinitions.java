package com.silenceturrets.drone;

import com.silenceturrets.SilenceTurrets;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

/**
 * Registry of all 8 Phase 1 Portable Companion Drones across Offense, Defense, Utility, and Swarm roles.
 */
public final class DroneDefinitions {
    private static final Map<ResourceLocation, DroneDefinition> REGISTRY = new LinkedHashMap<>();

    public static final DroneDefinition ASSAULT_HUMMINGBIRD = register(
            "assault_hummingbird", DroneRole.OFFENSE,
            28.0, 4.5, 10, 16.0, 2.95, 1.95, 1, 0x3CE0FF
    );
    public static final DroneDefinition PRISM_LASER_DRONE = register(
            "prism_laser_drone", DroneRole.OFFENSE,
            30.0, 3.8, 8, 15.0, 3.10, 2.15, 1, 0xFF8C2E
    );
    public static final DroneDefinition CRYO_MIST_DRONE = register(
            "cryo_mist_drone", DroneRole.OFFENSE,
            32.0, 3.4, 18, 10.5, 2.85, 1.80, 1, 0x72EAFF
    );
    public static final DroneDefinition MICRO_SWARM_POD = register(
            "micro_swarm_pod", DroneRole.SWARM,
            18.0, 2.8, 14, 18.0, 3.25, 2.10, 3, 0xFFB833
    );
    public static final DroneDefinition MEDIC_REPAIR_DRONE = register(
            "medic_repair_drone", DroneRole.DEFENSE,
            34.0, 2.2, 24, 12.0, 2.75, 1.90, 1, 0x45F096
    );
    public static final DroneDefinition AEGIS_INTERCEPTOR_DRONE = register(
            "aegis_interceptor_drone", DroneRole.DEFENSE,
            38.0, 3.0, 5, 8.0, 2.65, 1.85, 1, 0x4E8BFF
    );
    public static final DroneDefinition EXPLORER_UTILITY_DRONE = register(
            "explorer_utility_drone", DroneRole.UTILITY,
            30.0, 0.0, 20, 6.0, 2.85, 2.20, 1, 0xFFD84D
    );
    public static final DroneDefinition SCAVENGER_AURA_DRONE = register(
            "scavenger_aura_drone", DroneRole.UTILITY,
            32.0, 0.0, 8, 9.0, 3.00, 1.65, 1, 0x38E8C8
    );

    private DroneDefinitions() {
    }

    private static DroneDefinition register(String path, DroneRole role, double maxHp, double dmg, int cd,
                                            double range, double orbitRadius, double orbitHeight,
                                            int swarmCount, int accentRgb) {
        ResourceLocation id = SilenceTurrets.id(path);
        DroneDefinition def = new DroneDefinition(
                id, role, maxHp, dmg, cd, range, orbitRadius, orbitHeight, swarmCount, accentRgb,
                id, SilenceTurrets.id("textures/entity/drone/" + path + ".png")
        );
        REGISTRY.put(id, def);
        return def;
    }

    public static Collection<DroneDefinition> all() {
        return Collections.unmodifiableCollection(REGISTRY.values());
    }

    public static DroneDefinition getOrDefault(ResourceLocation id) {
        return REGISTRY.getOrDefault(id, ASSAULT_HUMMINGBIRD);
    }
}
