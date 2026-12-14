package com.silenceturrets.api;

import net.minecraft.network.chat.Component;

/**
 * Replaces the original numeric turretAttackMode1 (2.0 / 1.0 / 0.0).
 */
public enum TargetMode {
    HOSTILE_ONLY(0, "gui.silence_turrets.target_mode.hostile"),
    ALL_MOBS(1, "gui.silence_turrets.target_mode.all_mobs"),
    CEASE_FIRE(2, "gui.silence_turrets.target_mode.cease_fire");

    private final int id;
    private final String translationKey;

    TargetMode(int id, String translationKey) {
        this.id = id;
        this.translationKey = translationKey;
    }

    public int id() {
        return id;
    }

    public Component displayName() {
        return Component.translatable(translationKey);
    }

    public TargetMode next() {
        TargetMode[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public static TargetMode byId(int id) {
        for (TargetMode mode : values()) {
            if (mode.id == id) {
                return mode;
            }
        }
        return HOSTILE_ONLY;
    }
}
