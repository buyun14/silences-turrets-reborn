package com.silenceturrets.effect;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Parasitism effect (Spooky Amethyst crystal snare):
 * Applies cobweb-grade viscous slowing every tick so trapped enemies (or players breaking
 * out of a hostile cage) are heavily anchored without locking their attack swing.
 */
public class ParasitismMobEffect extends MobEffect {
    private static final Vec3 SNARE_FACTOR = new Vec3(0.25, 0.05, 0.25);

    public ParasitismMobEffect() {
        super(MobEffectCategory.HARMFUL, 0xFF9B4DFF);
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
        entity.makeStuckInBlock(Blocks.AIR.defaultBlockState(), SNARE_FACTOR);
        return true;
    }
}
