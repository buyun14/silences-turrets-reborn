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

    @Override
    public void onMobRemoved(ServerLevel level, LivingEntity entity, int amplifier, Entity.RemovalReason reason) {
        if (reason == Entity.RemovalReason.KILLED) {
            float burstDmg = Math.clamp(entity.getMaxHealth() * 0.25F, 3.0F, 18.0F);
            level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, entity.getX(), entity.getY() + 0.6, entity.getZ(), 14, 1.2, 0.8, 1.2, 0.06);
            for (LivingEntity nearby : level.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(4.5))) {
                if (nearby != entity && nearby.isAlive() && nearby instanceof Enemy
                        && !(nearby instanceof BaseTurretEntity) && !(nearby instanceof Player)) {
                    nearby.hurtServer(level, level.damageSources().magic(), burstDmg);
                    if (ModContent.PLAGUE != null) {
                        nearby.addEffect(new MobEffectInstance(ModContent.PLAGUE, 120, amplifier));
                    }
                    if (ModContent.ACID_ETCHING != null) {
                        nearby.addEffect(new MobEffectInstance(ModContent.ACID_ETCHING, 100, 3));
                    }
                }
            }
        }
    }
}
