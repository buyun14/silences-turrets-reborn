package com.silenceturrets.effect;

import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.progression.TurretTechSavedData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * Authentic Incineration effect: only burns targets that are currently on fire,
 * dealing ((amp + 1) / 4.0) * techMult fire damage every 15 ticks and extinguishing itself when fire goes out!
 */
public class IncinerationMobEffect extends MobEffect {
    public IncinerationMobEffect() {
        super(MobEffectCategory.HARMFUL, 0xFFFF8C1A);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration > 0 && duration % 15 == 0;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return true;
        }
        if (!entity.isOnFire()) {
            return false; // Automatically remove effect when fire is extinguished
        }
        double techMult = TurretTechSavedData.get(level).damageMultiplier() * TurretConfig.globalDamageMultiplier();
        float dmg = (float) (((amplifier + 1) / 4.0) * techMult);
        entity.invulnerableTime = 0;
        entity.hurt(level.damageSources().onFire(), Math.max(0.5F, dmg));
        entity.invulnerableTime = 0;
        level.sendParticles(ParticleTypes.FLAME, entity.getX(), entity.getY() + 0.7, entity.getZ(), 3, 0.2, 0.3, 0.2, 0.02);
        return true;
    }
}
