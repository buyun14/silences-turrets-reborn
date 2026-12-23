package com.silenceturrets.drone;

import com.silenceturrets.progression.TurretTechSavedData;

/**
 * Immutable per-archetype FPV piloting parameters (with Phase 2 placeholders
 * for Scavenger mining tier and onboard cargo bay slots).
 */
public record DronePilotProfile(
        double signalRange,
        double maxSpeed,
        double accel,
        boolean underwaterBoost,
        boolean supportsNightVision,
        int secondaryCooldownTicks,
        int miningTier,
        int cargoSlots
) {
    private static final DronePilotProfile EXPLORER = new DronePilotProfile(112.0, 0.62, 0.19, true, true, 12, 0, 0);
    private static final DronePilotProfile ASSAULT = new DronePilotProfile(64.0, 0.52, 0.17, false, false, 45, 0, 0);
    private static final DronePilotProfile SWARM = new DronePilotProfile(64.0, 0.52, 0.17, false, false, 50, 0, 0);
    private static final DronePilotProfile PRISM = new DronePilotProfile(58.0, 0.46, 0.15, false, false, 60, 0, 0);
    private static final DronePilotProfile CRYO = new DronePilotProfile(58.0, 0.46, 0.15, false, false, 55, 0, 0);
    private static final DronePilotProfile MEDIC = new DronePilotProfile(64.0, 0.48, 0.16, false, false, 70, 0, 0);
    private static final DronePilotProfile AEGIS = new DronePilotProfile(64.0, 0.48, 0.16, false, false, 65, 0, 0);
    private static final DronePilotProfile SCAVENGER = new DronePilotProfile(64.0, 0.48, 0.16, false, false, 40, 2, 12);

    public static DronePilotProfile forDefinition(DroneDefinition def) {
        return switch (def.id().getPath()) {
            case "explorer_utility_drone" -> EXPLORER;
            case "assault_hummingbird" -> ASSAULT;
            case "micro_swarm_pod" -> SWARM;
            case "prism_laser_drone" -> PRISM;
            case "cryo_mist_drone" -> CRYO;
            case "medic_repair_drone" -> MEDIC;
            case "aegis_interceptor_drone" -> AEGIS;
            case "scavenger_aura_drone" -> SCAVENGER;
            default -> ASSAULT;
        };
    }

    public double effectiveSignalRange(TurretTechSavedData tech) {
        return signalRange + tech.rangeBonus() * 1.5;
    }
}
