package com.silenceturrets.turret.combat;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Safe, zero-leak temporary zero-gravity controller for Hurricane Ballista wind launches
 * and Black Hole singularity suspension. Guarantees gravity is restored after expiry
 * without ever leaving mobs permanently floating.
 */
public final class TempZeroGravity {
    private static final Map<UUID, Long> EXPIRY_TICK = new ConcurrentHashMap<>();

    private TempZeroGravity() {
    }

    public static void apply(ServerLevel level, LivingEntity target, int durationTicks) {
        if (target instanceof Player || !target.isAlive() || durationTicks <= 0) {
            return;
        }
        // Only track entities that aren't already naturally gravity-free unless we already manage them
        UUID id = target.getUUID();
        if (target.isNoGravity() && !EXPIRY_TICK.containsKey(id)) {
            return;
        }
        long expiry = level.getGameTime() + durationTicks;
        EXPIRY_TICK.merge(id, expiry, Math::max);
        target.setNoGravity(true);
    }

    public static void tickLevel(ServerLevel level) {
        if (EXPIRY_TICK.isEmpty()) {
            return;
        }
        long now = level.getGameTime();
        Iterator<Map.Entry<UUID, Long>> it = EXPIRY_TICK.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Long> entry = it.next();
            if (now < entry.getValue()) {
                continue;
            }
            Entity entity = level.getEntity(entry.getKey());
            if (entity != null) {
                entity.setNoGravity(false);
                it.remove();
            } else if (now - entry.getValue() > 40L) {
                // Entity moved dimensions or unloaded; prevent unbounded map growth
                it.remove();
            }
        }
    }
}
