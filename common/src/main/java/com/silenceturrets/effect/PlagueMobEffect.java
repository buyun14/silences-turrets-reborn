package com.silenceturrets.effect;

import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/**
 * Plague effect: when an infected mob dies, erupts in a contagious spore burst
 * damaging and infecting nearby hostiles (scales with victim maxHP / 15).
 */
public class PlagueMobEffect extends MobEffect {
    public PlagueMobEffect() {
        super(MobEffectCategory.HARMFUL, 0xFF2B6E3F);
    }

    public void onMobRemoved(LivingEntity entity, int amplifier, Entity.RemovalReason reason) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        if (reason == Entity.RemovalReason.KILLED) {
            float burstDmg = net.minecraft.util.Mth.clamp(entity.getMaxHealth() * (0.20F + amplifier * 0.08F), 3.0F, 22.0F);
            int inheritedAcid = 4;
            if (ModContent.ACID_ETCHING != null) {
                MobEffectInstance acid = entity.getEffect(ModContent.ACID_ETCHING.get());
                if (acid != null) {
                    inheritedAcid = Math.min(40, acid.getAmplifier() + 4);
                }
            }
            level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, entity.getX(), entity.getY() + 0.6, entity.getZ(), 16, 1.4, 0.8, 1.4, 0.06);
            for (LivingEntity nearby : level.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(5.0))) {
                if (nearby != entity && nearby.isAlive() && nearby instanceof Enemy
                        && !(nearby instanceof BaseTurretEntity) && !(nearby instanceof Player)) {
                    nearby.invulnerableTime = 0;
                    nearby.hurt(level.damageSources().magic(), burstDmg);
                    nearby.invulnerableTime = 0;
                    if (ModContent.PLAGUE != null) {
                        nearby.addEffect(new MobEffectInstance(ModContent.PLAGUE.get(), 160, amplifier));
                    }
                    AcidEtchingMobEffect.applyAcid(nearby, 120, inheritedAcid, 0.15, 0.4);
                }
            }
        }
    }
}
