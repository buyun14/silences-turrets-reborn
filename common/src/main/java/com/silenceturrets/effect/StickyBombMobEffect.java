package com.silenceturrets.effect;

import com.silenceturrets.turret.entity.BaseTurretEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Sticky Bomb effect: detonates an AOE blast when its countdown reaches 1 tick remaining.
 */
public class StickyBombMobEffect extends MobEffect {
    public StickyBombMobEffect() {
        super(MobEffectCategory.HARMFUL, 0xFFFF6E27);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration == 1;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        float blastDamage = 4.0F + amplifier * 2.4F;
        level.sendParticles(ParticleTypes.EXPLOSION, entity.getX(), entity.getY() + 0.5, entity.getZ(), 3, 0.4, 0.4, 0.4, 0.05);
        level.playSound(null, entity.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 0.8F, 1.1F);
        for (LivingEntity nearby : level.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(3.5))) {
            if (!(nearby instanceof BaseTurretEntity) && !(nearby instanceof Player)) {
                nearby.hurtServer(level, level.damageSources().explosion(null, null), blastDamage);
            }
        }
        return true;
    }
}
