package com.silenceturrets.api;

import net.minecraft.network.chat.Component;

/**
 * Modern targeting priority extension beyond the original nearest-only scan.
 */
public enum TargetPriority {
    CLOSEST(0, "gui.silence_turrets.priority.closest"),
    LOWEST_HP(1, "gui.silence_turrets.priority.lowest_hp"),
    HIGHEST_HP(2, "gui.silence_turrets.priority.highest_hp"),
    BOSS_FIRST(3, "gui.silence_turrets.priority.boss_first");

    private final int id;
    private final String translationKey;

    TargetPriority(int id, String translationKey) {
        this.id = id;
        this.translationKey = translationKey;
    }

    public int id() {
        return id;
    }

    public Component displayName() {
        return Component.translatable(translationKey);
    }

    public TargetPriority next() {
        TargetPriority[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public static TargetPriority byId(int id) {
        for (TargetPriority priority : values()) {
            if (priority.id == id) {
                return priority;
            }
        }
        return CLOSEST;
    }
}
