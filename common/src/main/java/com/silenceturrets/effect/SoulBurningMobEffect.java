package com.silenceturrets.effect;

import com.silenceturrets.turret.entity.HijackedSoulEntity;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Authentic Soul Burning effect (SoulBurningXiaoGuoChiXu + SoulBurnKillProcedure):
 * - Every 10 ticks: bypasses i-frames and deals (amp + 1) / 8.0 armor-piercing WITHER damage
 * - On death (KILLED): summons a floating Hijacked Soul (ModelSoul2) that attacks nearby hostiles
 *   for 10% of the victim's Max HP per magic bolt! (Doubled & splash-enabled with Swarm Hive Chip!)
 */
public class SoulBurningMobEffect extends MobEffect {
    private static final Set<UUID> SWARM_MARKED = ConcurrentHashMap.newKeySet();

    public SoulBurningMobEffect() {
        super(MobEffectCategory.HARMFUL, 0xFF2DE2E6);
    }

    public static void markSwarmSoul(LivingEntity target) {
        if (SWARM_MARKED.size() > 2048) {
            SWARM_MARKED.clear();
        }
        SWARM_MARKED.add(target.getUUID());
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration > 0 && duration % 10 == 0;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return true;
        }
        float dmg = Math.max(0.25F, (amplifier + 1) / 8.0F);
        entity.invulnerableTime = 0;
        entity.hurt(level.damageSources().wither(), dmg);
        entity.invulnerableTime = 0;
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, entity.getX(), entity.getY() + 0.8, entity.getZ(), 2, 0.2, 0.4, 0.2, 0.02);
        return true;
    }

    @Override
    public void onMobRemoved(LivingEntity entity, int amplifier, Entity.RemovalReason reason) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        boolean swarmSplit = SWARM_MARKED.remove(entity.getUUID());
        if (reason == Entity.RemovalReason.KILLED) {
            HijackedSoulEntity.spawnFromVictim(level, entity, swarmSplit);
        }
    }
}
