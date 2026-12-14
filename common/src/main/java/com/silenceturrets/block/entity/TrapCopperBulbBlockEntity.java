package com.silenceturrets.block.entity;

import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import com.silenceturrets.turret.entity.TurretProjectileEntity;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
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
        if (!(level instanceof ServerLevel serverLevel) || serverLevel.hasNeighborSignal(pos)) {
            return;
        }
        if (be.cooldown > 0) {
            be.cooldown--;
            return;
        }
        be.cooldown = 20;

        Vec3 center = Vec3.atCenterOf(pos);
        LivingEntity nearest = serverLevel.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(12.5))
                .stream()
                .filter(e -> e.isAlive() && e instanceof Enemy && !(e instanceof BaseTurretEntity) && !(e instanceof Player))
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(center)))
                .orElse(null);

        if (nearest == null) {
            return;
        }
        Vec3 dir = nearest.getBoundingBox().getCenter().subtract(center).normalize();
        Vec3 spawnPos = center.add(dir.scale(0.8));
        TurretProjectileEntity bolt = new TurretProjectileEntity(ModContent.TURRET_PROJECTILE.get(), serverLevel);
        bolt.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
        bolt.configure(4.0F, 0, 0, 0.0F, 0, 0, 0, 0, 0, 0.0);
        bolt.shoot(dir.x, dir.y, dir.z, 1.4F, 0.0F);
        serverLevel.addFreshEntity(bolt);
    }
}
