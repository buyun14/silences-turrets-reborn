package com.silenceturrets.effect;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/**
 * Hypothermia (Frostbite): chills target with Slowness and periodic freeze damage.
 */
public class HypothermiaMobEffect extends MobEffect {
    public HypothermiaMobEffect() {
        super(MobEffectCategory.HARMFUL, 0xFF7BE8FF);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 20 == 0;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        entity.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, Math.min(3, amplifier)));
        entity.hurtServer(level, level.damageSources().freeze(), 1.0F + amplifier * 0.5F);
        level.sendParticles(ParticleTypes.SNOWFLAKE, entity.getX(), entity.getY() + 0.8, entity.getZ(), 3, 0.3, 0.4, 0.3, 0.02);
        return true;
    }
}
