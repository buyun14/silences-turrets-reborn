package com.silenceturrets.block.entity;

import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.progression.TurretTechSavedData;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Faithful Tesla Electric Tower (TSL2genxinKProcedure) execute zapper:
 * Every 20t (1.0s), zaps all hostiles (and test robots) within 8 + rangeTech blocks
 * for 30 / currentHP * globalDamageTech lightning damage + Paralysis, with arc particle beams.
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
        be.cooldown = 20;

        TurretTechSavedData tech = TurretTechSavedData.get(serverLevel);
        double range = 8.0 + tech.rangeBonus();
        double techDamage = tech.damageMultiplier() * TurretConfig.globalDamageMultiplier();
        AABB area = new AABB(pos).inflate(range);
        Vec3 coilTop = new Vec3(pos.getX() + 0.5, pos.getY() + 1.55, pos.getZ() + 0.5);
        boolean zappedAny = false;

        for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, area)) {
            if (!target.isAlive() || target instanceof Player) {
                continue;
            }
            boolean validTarget;
            if (target instanceof BaseTurretEntity turret) {
                validTarget = turret.getDefinition().hostile() || turret.getDefinition().trainingDummy();
            } else {
                validTarget = target instanceof Enemy;
            }
            if (!validTarget) {
                continue;
            }

            float hp = Math.max(1.0F, target.getHealth());
            float damage = (float) Math.min(60.0 * techDamage, (30.0 / hp) * techDamage);
            int paralysisTicks = (int) Math.clamp(Math.round(300.0 / hp), 4, 80);

            if (ModContent.PARALYSIS != null) {
                target.addEffect(new MobEffectInstance(ModContent.PARALYSIS, paralysisTicks, 0));
            }
            target.setInvulnerableTime(0);
            if (target.hurtServer(serverLevel, serverLevel.damageSources().lightningBolt(), damage)) {
                com.silenceturrets.turret.combat.CombatKillTracker.recordAllyHit(serverLevel, target);
            }
            target.setInvulnerableTime(0);

            Vec3 targetCenter = target.getBoundingBox().getCenter();
            for (int step = 1; step <= 6; step++) {
                Vec3 pt = coilTop.lerp(targetCenter, step / 6.0);
                serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, pt.x, pt.y, pt.z, 1, 0.08, 0.08, 0.08, 0.01);
            }
            zappedAny = true;
        }

        if (zappedAny && !TurretConfig.muteTurretSounds()) {
            serverLevel.playSound(null, pos, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.BLOCKS, 0.35F, 1.85F);
        }
    }
}
