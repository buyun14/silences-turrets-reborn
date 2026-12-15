package com.silenceturrets.effect;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * Authentic Hypothermia (Frostbite) effect from Silence's Turrets:
 * Every 24 ticks, bypasses damage invulnerability frames and deals exponential FREEZE damage
 * equal to 1.6^(amplifier - 1), extinguishes fire, and builds vanilla frost visuals.
 */
public class HypothermiaMobEffect extends MobEffect {
    public HypothermiaMobEffect() {
        super(MobEffectCategory.HARMFUL, 0xFF7BE8FF);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration > 0 && duration % 24 == 0;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return true;
        }
        int clampedAmp = Math.clamp(amplifier, 0, 8);
        float freezeDamage = (float) Math.pow(1.6, clampedAmp - 1);
        entity.extinguishFire();
        entity.setTicksFrozen(Math.max(entity.getTicksFrozen(), Math.min(140, 45 + clampedAmp * 25)));
        entity.invulnerableTime = 0;
        entity.hurt(level.damageSources().freeze(), freezeDamage);
        entity.invulnerableTime = 0;
        level.sendParticles(ParticleTypes.SNOWFLAKE, entity.getX(), entity.getY() + entity.getBbHeight() * 0.55,
                entity.getZ(), 3, 0.3, 0.35, 0.3, 0.02);
        return true;
    }
}
