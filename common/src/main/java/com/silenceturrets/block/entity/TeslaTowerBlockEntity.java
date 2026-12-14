package com.silenceturrets.block.entity;

import com.silenceturrets.progression.TurretTechSavedData;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Faithful Tesla Electric Tower (TSL2genxinKProcedure) execute zapper:
 * Damage = 1.5 * (20 / currentHP) * globalDamageTech; Paralysis = clamp(300 / currentHP, 4, 80) ticks.
 */
public class TeslaTowerBlockEntity extends BlockEntity {
    private int cooldown = 0;

    public TeslaTowerBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.TESLA_TOWER_BE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TeslaTowerBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (be.cooldown > 0) {
            be.cooldown--;
            return;
        }
        be.cooldown = 15;

        TurretTechSavedData tech = TurretTechSavedData.get(serverLevel);
        double range = 8.0 + tech.rangeBonus();
        double techDamage = tech.damageMultiplier();
        AABB area = new AABB(pos).inflate(range);

        for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, area)) {
            if (!target.isAlive() || target instanceof BaseTurretEntity || target instanceof Player || !(target instanceof Enemy)) {
                continue;
            }
            float hp = Math.max(1.0F, target.getHealth());
            float damage = (float) Math.min(30.0, 1.5 * (20.0 / hp) * techDamage);
            int paralysisTicks = (int) Math.clamp(Math.round(300.0 / hp), 4, 80);

            if (ModContent.PARALYSIS != null) {
                target.addEffect(new MobEffectInstance(ModContent.PARALYSIS, paralysisTicks, 0));
            }
            target.hurtServer(serverLevel, serverLevel.damageSources().lightningBolt(), damage);
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + 0.8, target.getZ(), 5, 0.3, 0.4, 0.3, 0.05);
        }
    }
}
