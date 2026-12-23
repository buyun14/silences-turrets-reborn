package com.silenceturrets.drone;

/**
 * Tactical role classification for Portable Companion Drones.
 */
public enum DroneRole {
    OFFENSE(0xFF42D6FF, "role.silence_turrets.drone.offense"),
    DEFENSE(0xFF4BE38E, "role.silence_turrets.drone.defense"),
    UTILITY(0xFFFFC94A, "role.silence_turrets.drone.utility"),
    SWARM(0xFFFF8838, "role.silence_turrets.drone.swarm");

    private final int accentColor;
    private final String translationKey;

    DroneRole(int accentColor, String translationKey) {
        this.accentColor = accentColor;
        this.translationKey = translationKey;
    }

    public int accentColor() {
        return accentColor;
    }

    public String translationKey() {
        return translationKey;
    }
}
