package com.silenceturrets.effect;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * Frailty effect: amplifies incoming damage by (amplifier + 1)% via MC 26.3's native MobEffect.onMobHurt hook.
 * Eliminates the original MCreator global LivingHurtEvent + 1-tick delayed setHealth hack.
 */
public class FrailtyMobEffect extends MobEffect {
    public FrailtyMobEffect() {
        super(MobEffectCategory.HARMFUL, 0xFF9C4DCC);
    }

    @Override
    public void onMobHurt(ServerLevel level, LivingEntity entity, int amplifier, DamageSource source, float amount) {
        if (amount <= 0.0F || !entity.isAlive()) {
            return;
        }
        float extraDamage = amount * ((amplifier + 1) / 100.0F);
        if (extraDamage > 0.01F) {
            entity.setHealth(Math.max(0.0F, entity.getHealth() - extraDamage));
        }
    }
}
