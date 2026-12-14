package com.silenceturrets.block.entity;

import com.silenceturrets.block.TrapCopperBulbBlock;
import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.progression.TurretTechSavedData;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.combat.ProjectileStyle;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import com.silenceturrets.turret.entity.TurretProjectileEntity;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class TrapCopperBulbBlockEntity extends BlockEntity {
    private int cooldown = 0;

    public TrapCopperBulbBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.TRAP_COPPER_BULB_BE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TrapCopperBulbBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        boolean powered = serverLevel.hasNeighborSignal(pos);
        boolean shouldBeLit = !powered;
        if (state.hasProperty(TrapCopperBulbBlock.LIT) && state.getValue(TrapCopperBulbBlock.LIT) != shouldBeLit) {
            serverLevel.setBlock(pos, state.setValue(TrapCopperBulbBlock.LIT, shouldBeLit), 3);
            if (!TurretConfig.muteTurretSounds()) {
                serverLevel.playSound(null, pos,
                        shouldBeLit ? SoundEvents.COPPER_BULB_TURN_ON : SoundEvents.COPPER_BULB_TURN_OFF,
                        SoundSource.BLOCKS, 0.7F, 1.0F);
            }
        }
        if (powered) {
            return;
        }
        if (be.cooldown > 0) {
            be.cooldown--;
            return;
        }
        be.cooldown = 45;

        Vec3 center = Vec3.atCenterOf(pos);
        LivingEntity nearest = serverLevel.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(12.5))
                .stream()
                .filter(e -> {
                    if (!e.isAlive() || e instanceof Player) return false;
                    if (e instanceof BaseTurretEntity t) {
                        return t.getDefinition().hostile() || t.getDefinition().trainingDummy();
                    }
                    return e instanceof Enemy;
                })
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(center)))
                .orElse(null);

        if (nearest == null) {
            be.cooldown = 10;
            return;
        }

        TurretTechSavedData tech = TurretTechSavedData.get(serverLevel);
        float damage = (float) (4.0 * tech.damageMultiplier() * TurretConfig.globalDamageMultiplier());
        Vec3 dir = nearest.getBoundingBox().getCenter().subtract(center).normalize();
        Vec3 spawnPos = center.add(dir.scale(0.85));

        TurretProjectileEntity bolt = new TurretProjectileEntity(ModContent.TURRET_PROJECTILE.get(), serverLevel);
        bolt.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
        bolt.setStyle(ProjectileStyle.ELECTRO_BOLT);
        bolt.setDamageKind(TurretProjectileEntity.DamageKind.LIGHTNING);
        bolt.setNoGravity(true);
        bolt.setMaxLifeTicks(25);
        bolt.configure(damage, 0, 0, 0.0F, 0, 0, 0, 0, 6, 0.0);
        bolt.shoot(dir.x, dir.y, dir.z, 1.6F, 0.0F);
        serverLevel.addFreshEntity(bolt);

        serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, spawnPos.x, spawnPos.y, spawnPos.z, 6, 0.15, 0.15, 0.15, 0.05);
        if (!TurretConfig.muteTurretSounds()) {
            serverLevel.playSound(null, pos, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.BLOCKS, 0.35F, 1.9F);
        }
    }
}
