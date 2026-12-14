package com.silenceturrets.effect;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * Incineration: intense armor-piercing fire DOT.
 */
public class IncinerationMobEffect extends MobEffect {
    public IncinerationMobEffect() {
        super(MobEffectCategory.HARMFUL, 0xFFFF8C1A);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 15 == 0;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        entity.hurtServer(level, level.damageSources().onFire(), 1.2F + amplifier * 0.6F);
        level.sendParticles(ParticleTypes.FLAME, entity.getX(), entity.getY() + 0.7, entity.getZ(), 3, 0.2, 0.3, 0.2, 0.02);
        return true;
    }
}
