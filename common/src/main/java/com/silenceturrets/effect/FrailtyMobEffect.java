package com.silenceturrets.effect;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Frailty effect: amplifies incoming damage by (amplifier + 1)%.
 * 1.21.1 has no MobEffect.onMobHurt hook, so the same amplification is reproduced by tracking
 * each tick health delta and applying (amplifier + 1)% of it as extra damage.
 */
public class FrailtyMobEffect extends MobEffect {
    private static final Map<UUID, Float> LAST_HEALTH = new ConcurrentHashMap<>();

    public FrailtyMobEffect() {
        super(MobEffectCategory.HARMFUL, 0xFF9C4DCC);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (!(entity.level() instanceof ServerLevel)) {
            return true;
        }
        float current = entity.getHealth();
        Float last = LAST_HEALTH.put(entity.getUUID(), current);
        if (last == null || !entity.isAlive() || current >= last) {
            return true;
        }
        float taken = last - current;
        float extraDamage = taken * ((amplifier + 1) / 100.0F);
        if (extraDamage > 0.01F) {
            entity.setHealth(Math.max(0.0F, current - extraDamage));
        }
        return true;
    }

    @Override
    public void onMobRemoved(LivingEntity entity, int amplifier, Entity.RemovalReason reason) {
        LAST_HEALTH.remove(entity.getUUID());
    }
}
