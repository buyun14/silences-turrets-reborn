package com.silenceturrets.client.ui;

import com.silenceturrets.item.TurretConfigPreset;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.jetbrains.annotations.Nullable;

/**
 * Lightweight client-only tactical state storing pinned 3D range rings and copied turret presets.
 */
public final class ClientTacticalState {
    private static final Set<Integer> PINNED_RANGE_ENTITIES = Collections.newSetFromMap(new ConcurrentHashMap<>());
    @Nullable
    private static volatile TurretConfigPreset copiedPreset = null;

    private ClientTacticalState() {
    }

    public static boolean isRangePinned(int entityId) {
        return PINNED_RANGE_ENTITIES.contains(entityId);
    }

    public static boolean toggleRangePin(int entityId) {
        if (PINNED_RANGE_ENTITIES.remove(entityId)) {
            return false;
        }
        if (PINNED_RANGE_ENTITIES.size() > 32) {
            PINNED_RANGE_ENTITIES.clear();
        }
        PINNED_RANGE_ENTITIES.add(entityId);
        return true;
    }

    public static void clearRangePins() {
        PINNED_RANGE_ENTITIES.clear();
    }

    @Nullable
    public static TurretConfigPreset copiedPreset() {
        return copiedPreset;
    }

    public static void setCopiedPreset(@Nullable TurretConfigPreset preset) {
        copiedPreset = preset;
    }
}
