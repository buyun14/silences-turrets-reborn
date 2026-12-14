package com.silenceturrets.effect;

import com.silenceturrets.turret.entity.BaseTurretEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Soul Burning effect: periodic soul-fire damage, and on death siphons vitality back to nearby turrets.
 */
public class SoulBurningMobEffect extends MobEffect {
    public SoulBurningMobEffect() {
        super(MobEffectCategory.HARMFUL, 0xFF2DE2E6);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 15 == 0;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        float dmg = Math.max(0.5F, (amplifier + 1) / 4.0F);
        entity.hurtServer(level, level.damageSources().magic(), dmg);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, entity.getX(), entity.getY() + 0.8, entity.getZ(), 2, 0.2, 0.4, 0.2, 0.02);
        return true;
    }

    @Override
    public void onMobRemoved(ServerLevel level, LivingEntity entity, int amplifier, Entity.RemovalReason reason) {
        if (reason == Entity.RemovalReason.KILLED) {
            float healAmount = Math.min(20.0F, entity.getMaxHealth() * 0.35F);
            for (BaseTurretEntity turret : level.getEntitiesOfClass(BaseTurretEntity.class, entity.getBoundingBox().inflate(20.0))) {
                if (turret.isAlive()) {
                    turret.heal(healAmount);
                    turret.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 0, false, false));
                    level.sendParticles(ParticleTypes.SOUL, turret.getX(), turret.getY() + 1.0, turret.getZ(), 4, 0.3, 0.3, 0.3, 0.04);
                    break;
                }
            }
        }
    }
}
