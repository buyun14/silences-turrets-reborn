package com.silenceturrets.effect;

import com.silenceturrets.progression.TurretTechSavedData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/**
 * Acid Etching effect: extinguishes fire on start and ticks corrosive DOT every 10 ticks,
 * applying Wither I/II and Slowness III at higher stack thresholds (matching FanWeiDU procedures).
 */
public class AcidEtchingMobEffect extends MobEffect {
    public AcidEtchingMobEffect() {
        super(MobEffectCategory.HARMFUL, 0xFF6CE632);
    }

    @Override
    public void onEffectStarted(LivingEntity entity, int amplifier) {
        entity.clearFire();
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 10 == 0;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        int stacks = amplifier + 1;
        if (stacks >= 10) {
            entity.addEffect(new MobEffectInstance(MobEffects.WITHER, 25, stacks >= 30 ? 1 : 0));
        }
        if (stacks >= 20) {
            entity.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 25, 2));
        }
        double techMult = TurretTechSavedData.get(level).damageMultiplier();
        float damage = (float) (0.15 * stacks * techMult);
        entity.hurtServer(level, level.damageSources().magic(), damage);
        return true;
    }
}
