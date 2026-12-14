package com.silenceturrets.turret.ai;

import com.silenceturrets.api.TargetMode;
import com.silenceturrets.api.TargetPriority;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import java.util.Comparator;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Native zero-entity raycast targeting system.
 * Completely eliminates MCreator's Baton1ProjectileEntity LOS hack and 50-block GC scan.
 */
public final class TurretTargeting {
    private TurretTargeting() {
    }

    public static boolean isValidTarget(BaseTurretEntity turret, @Nullable LivingEntity candidate, double maxRange) {
        if (candidate == null || !candidate.isAlive() || candidate.isRemoved() || candidate.isSpectator()) {
            return false;
        }
        if (candidate == turret || candidate instanceof BaseTurretEntity || candidate instanceof Player) {
            return false;
        }
        TargetMode mode = turret.getTargetMode();
        if (mode == TargetMode.CEASE_FIRE) {
            return false;
        }
        if (turret.distanceToSqr(candidate) > maxRange * maxRange) {
            return false;
        }
        boolean isHostile = candidate instanceof Enemy;
        if (mode == TargetMode.HOSTILE_ONLY && !isHostile) {
            return false;
        }
        if (mode == TargetMode.ALL_MOBS && !(candidate instanceof Mob)) {
            return false;
        }
        return hasLineOfSight(turret, candidate);
    }

    public static boolean hasLineOfSight(BaseTurretEntity turret, LivingEntity target) {
        Level level = turret.level();
        Vec3 from = turret.getEyePosition();
        Vec3 to = target.getBoundingBox().getCenter();
        if (from.distanceToSqr(to) < 4.0) {
            return true;
        }
        HitResult hit = level.clip(new ClipContext(
                from,
                to,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                turret
        ));
        return hit.getType() == HitResult.Type.MISS;
    }

    @Nullable
    public static LivingEntity findBestTarget(BaseTurretEntity turret, double range) {
        if (turret.getTargetMode() == TargetMode.CEASE_FIRE) {
            return null;
        }
        AABB box = turret.getBoundingBox().inflate(range);
        List<LivingEntity> candidates = turret.level().getEntitiesOfClass(
                LivingEntity.class,
                box,
                entity -> isValidTarget(turret, entity, range)
        );
        if (candidates.isEmpty()) {
            return null;
        }

        TargetPriority priority = turret.getTargetPriority();
        Comparator<LivingEntity> comparator = switch (priority) {
            case CLOSEST -> Comparator.comparingDouble(turret::distanceToSqr);
            case LOWEST_HP -> Comparator.comparingDouble(LivingEntity::getHealth)
                    .thenComparingDouble(turret::distanceToSqr);
            case HIGHEST_HP -> Comparator.comparingDouble(LivingEntity::getHealth).reversed()
                    .thenComparingDouble(turret::distanceToSqr);
            case BOSS_FIRST -> Comparator.<LivingEntity>comparingDouble(LivingEntity::getMaxHealth).reversed()
                    .thenComparingDouble(turret::distanceToSqr);
        };
        return candidates.stream().min(comparator).orElse(null);
    }
}
