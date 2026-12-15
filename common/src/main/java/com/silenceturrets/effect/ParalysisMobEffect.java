package com.silenceturrets.effect;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Paralysis effect: locks entity velocity to zero each tick.
 */
public class ParalysisMobEffect extends MobEffect {
    public ParalysisMobEffect() {
        super(MobEffectCategory.HARMFUL, 0xFF33D6FF);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return true;
        }
        entity.setDeltaMovement(Vec3.ZERO);
        return true;
    }
}
