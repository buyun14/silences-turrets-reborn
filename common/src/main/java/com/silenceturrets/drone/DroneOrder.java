package com.silenceturrets.drone;

import net.minecraft.network.chat.Component;

/**
 * Runtime tactical stance for a deployed Companion Drone.
 */
public enum DroneOrder {
    FOLLOW_GUARD(0, "order.silence_turrets.drone.follow_guard"),
    HOLD_POSITION(1, "order.silence_turrets.drone.hold_position"),
    PASSIVE_FOLLOW(2, "order.silence_turrets.drone.passive_follow");

    private final int id;
    private final String translationKey;

    DroneOrder(int id, String translationKey) {
        this.id = id;
        this.translationKey = translationKey;
    }

    public int id() {
        return id;
    }

    public Component displayName() {
        return Component.translatable(translationKey);
    }

    public DroneOrder next() {
        DroneOrder[] vals = values();
        return vals[(this.ordinal() + 1) % vals.length];
    }

    public static DroneOrder byId(int id) {
        for (DroneOrder order : values()) {
            if (order.id == id) {
                return order;
            }
        }
        return FOLLOW_GUARD;
    }
}
