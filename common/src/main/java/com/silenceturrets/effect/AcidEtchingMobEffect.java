package com.silenceturrets.effect;

import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.progression.TurretTechSavedData;
import com.silenceturrets.registry.ModContent;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Authentic Acid Etching effect (FanWeiDUMobEffect):
 * - Extinguishes fire on start
 * - Tracks per-target dynamic corrosion multiplier (ramp up to 2.0x base, 3.0x+ with Acid Eater/Mortar/Strong Acidity!)
 * - Every 10 ticks: bypasses i-frames and deals 0.1 * stacks * multiplier * techDamage
 * - Threshold debuffs (faithful f_19613_ = WEAKNESS, NOT Wither!):
 *   scaled >= 10 -> Weakness I (or II at >= 30); scaled >= 10 & ramp >= 0.4 -> Slowness III!
 */
public class AcidEtchingMobEffect extends MobEffect {
    private static final Map<UUID, AcidState> ACID_STATES = new ConcurrentHashMap<>();

    private static final class AcidState {
        double ramp = 0.0;
        double capBonus = 0.0;
    }

    public AcidEtchingMobEffect() {
        super(MobEffectCategory.HARMFUL, 0xFF6CE632);
    }

    public static void applyAcid(LivingEntity target, int durationTicks, int amplifier, double addRamp, double capBonus) {
        if (ModContent.ACID_ETCHING == null || !target.isAlive()) {
            return;
        }
        MobEffectInstance existing = target.getEffect(ModContent.ACID_ETCHING);
        int finalAmp = existing != null ? Math.min(40, Math.max(existing.getAmplifier(), amplifier)) : Math.min(40, Math.max(0, amplifier));
        int finalDur = existing != null ? Math.max(existing.getDuration(), durationTicks) : durationTicks;
        AcidState st = ACID_STATES.computeIfAbsent(target.getUUID(), k -> new AcidState());
        if (addRamp > 0.0) {
            st.ramp = Math.min(4.0, st.ramp + addRamp);
        }
        if (capBonus > st.capBonus) {
            st.capBonus = capBonus;
        }
        target.addEffect(new MobEffectInstance(ModContent.ACID_ETCHING, finalDur, finalAmp));
    }

    @Override
    public void onEffectStarted(LivingEntity entity, int amplifier) {
        entity.clearFire();
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration > 0 && duration % 10 == 0;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return true;
        }
        AcidState st = ACID_STATES.get(entity.getUUID());
        double ramp = st != null ? st.ramp : 0.0;
        double capBonus = st != null ? st.capBonus : 0.0;

        int stacks = amplifier + 1;
        double mult = Math.min(2.0 + capBonus, 1.0 + ramp);
        double scaled = stacks * (1.0 + ramp);

        if (scaled >= 10.0) {
            entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 25, scaled >= 30.0 ? 1 : 0));
            if (ramp >= 0.4) {
                entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 2));
            }
        }

        double techMult = TurretTechSavedData.get(level).damageMultiplier() * TurretConfig.globalDamageMultiplier();
        float damage = (float) (0.1 * stacks * mult * techMult);
        entity.invulnerableTime = 0;
        entity.hurt(level.damageSources().generic(), damage);
        entity.invulnerableTime = 0;
        return true;
    }

    @Override
    public void onMobRemoved(LivingEntity entity, int amplifier, Entity.RemovalReason reason) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        ACID_STATES.remove(entity.getUUID());
    }
}
