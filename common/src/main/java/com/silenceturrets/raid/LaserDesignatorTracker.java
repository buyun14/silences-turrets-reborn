package com.silenceturrets.raid;

import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * Lightweight world-level tracker for the Tactical Laser Target Designator (Phase 4):
 * - Marks a single focus target for 6 seconds with GLOWING + Frailty II (+20% focus damage)
 *   and a continuous vertical red-gold laser sky-beam so all turrets within 24 blocks focus-fire it.
 * - Also tracks per-player bound Clockwork Barracks for remote rally-point command.
 */
public final class LaserDesignatorTracker {
    private static final Map<UUID, Long> DESIGNATED_UNTIL = new ConcurrentHashMap<>();
    private static final Map<UUID, UUID> BOUND_BARRACKS = new ConcurrentHashMap<>();

    private LaserDesignatorTracker() {
    }

    public static void designate(ServerLevel level, LivingEntity target, int durationTicks) {
        long expiry = level.getGameTime() + Math.max(20, durationTicks);
        DESIGNATED_UNTIL.put(target.getUUID(), expiry);
        target.addEffect(new MobEffectInstance(MobEffects.GLOWING, durationTicks, 0));
        if (ModContent.FRAILTY != null) {
            target.addEffect(new MobEffectInstance(ModContent.FRAILTY.get(), durationTicks, 1)); // +20% focus damage!
        }
        emitLaserColumn(level, target);
        if (!TurretConfig.muteTurretSounds()) {
            level.playSound(null, target.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9F, 1.75F);
        }
    }

    public static boolean isDesignated(@Nullable LivingEntity entity) {
        if (entity == null || DESIGNATED_UNTIL.isEmpty()) {
            return false;
        }
        Long until = DESIGNATED_UNTIL.get(entity.getUUID());
        if (until == null) {
            return false;
        }
        if (entity.level().getGameTime() > until || !entity.isAlive()) {
            DESIGNATED_UNTIL.remove(entity.getUUID());
            return false;
        }
        return true;
    }

    public static void bindBarracks(Player player, BaseTurretEntity barracks) {
        BOUND_BARRACKS.put(player.getUUID(), barracks.getUUID());
    }

    @Nullable
    public static BaseTurretEntity getBoundBarracks(ServerLevel level, Player player) {
        UUID id = BOUND_BARRACKS.get(player.getUUID());
        if (id == null) {
            return null;
        }
        Entity e = level.getEntity(id);
        if (e instanceof BaseTurretEntity turret && turret.isAlive()) {
            return turret;
        }
        BOUND_BARRACKS.remove(player.getUUID());
        return null;
    }

    public static void tickLevel(ServerLevel level) {
        if (DESIGNATED_UNTIL.isEmpty() || level.getGameTime() % 4L != 0L) {
            return;
        }
        long now = level.getGameTime();
        Iterator<Map.Entry<UUID, Long>> it = DESIGNATED_UNTIL.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Long> entry = it.next();
            if (now > entry.getValue()) {
                it.remove();
                continue;
            }
            Entity e = level.getEntity(entry.getKey());
            if (e instanceof LivingEntity living && living.isAlive()) {
                emitLaserColumn(level, living);
            } else if (e != null && !e.isAlive()) {
                it.remove();
            }
        }
    }

    private static void emitLaserColumn(ServerLevel level, LivingEntity target) {
        double x = target.getX();
        double baseY = target.getY() + target.getBbHeight() + 0.35;
        double z = target.getZ();
        for (int i = 0; i < 8; i++) {
            level.sendParticles(i % 2 == 0 ? ParticleTypes.FLAME : ParticleTypes.END_ROD,
                    x, baseY + i * 0.75, z, 1, 0.04, 0.04, 0.04, 0.0);
        }
    }
}
