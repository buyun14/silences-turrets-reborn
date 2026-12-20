package com.silenceturrets.turret.ai;

import com.silenceturrets.api.TargetMode;
import com.silenceturrets.api.TargetPriority;
import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.data.TurretDefinitions;
import com.silenceturrets.turret.entity.AmethystCageEntity;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import com.silenceturrets.turret.entity.ClockworkGuardEntity;
import com.silenceturrets.turret.entity.TurretSubmarineEntity;
import java.util.Comparator;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Native zero-entity raycast targeting system supporting friendly turrets,
 * hostile modified turrets, and training dummies cleanly.
 */
public final class TurretTargeting {
    private TurretTargeting() {
    }

    /**
     * Returns true if the entity is a protected friendly ally (players, tamed pets/mounts,
     * villagers, golems, allays, friendly turrets, companion drones, clockwork guards, or submarines)
     * that friendly turrets, orbital shockwaves, projectiles, and AOE splash must NEVER harm.
     */
    public static boolean isProtectedAlly(@Nullable Entity entity) {
        if (entity == null) {
            return false;
        }
        if (entity instanceof Player
                || entity instanceof CompanionDroneEntity
                || entity instanceof ClockworkGuardEntity
                || entity instanceof TurretSubmarineEntity
                || entity instanceof AmethystCageEntity
                || entity instanceof AbstractVillager
                || entity instanceof IronGolem
                || entity instanceof SnowGolem
                || entity instanceof Allay) {
            return true;
        }
        if (entity instanceof BaseTurretEntity turret) {
            return !turret.getDefinition().hostile() && !turret.getDefinition().trainingDummy();
        }
        if (entity instanceof TamableAnimal tamable && tamable.isTame()) {
            return true;
        }
        if (entity instanceof AbstractHorse horse && horse.isTamed()) {
            return true;
        }
        if (entity instanceof OwnableEntity ownable && ownable.getOwnerReference() != null) {
            return true;
        }
        return false;
    }

    /**
     * Authoritative friendly-fire filter shared by ALL friendly projectiles, Eagle Artillery shockwaves,
     * beams, explosions, chain lightning, sticky bombs, and AOE splashes.
     * Guarantees wolves/pets, villagers, golems, and peaceful/neutral mobs are never collateral-damaged!
     */
    public static boolean canFriendlyProjectileDamage(@Nullable Entity shooter, @Nullable Entity target) {
        if (target == null || target == shooter || !(target instanceof LivingEntity living) || !living.isAlive()) {
            return false;
        }
        if (isProtectedAlly(target)) {
            return false;
        }
        if (target instanceof BaseTurretEntity other) {
            return other.getDefinition().hostile() || other.getDefinition().trainingDummy();
        }
        if (target instanceof Enemy) {
            return true;
        }
        // Allow defending against actively provoked neutral mobs currently targeting a player
        if (target instanceof Mob mob && mob.getTarget() instanceof Player) {
            return true;
        }
        // Only allow hitting non-hostile neutral/passive mobs if the shooter turret is EXPLICITLY set to ALL_MOBS
        return shooter instanceof BaseTurretEntity turret
                && turret.getTargetMode() == TargetMode.ALL_MOBS
                && target instanceof Mob;
    }

    public static boolean isValidTarget(BaseTurretEntity turret, @Nullable LivingEntity candidate, double maxRange) {
        if (candidate == null || !candidate.isAlive() || candidate.isRemoved() || candidate.isSpectator()) {
            return false;
        }
        if (candidate == turret || candidate instanceof AmethystCageEntity) {
            return false;
        }
        if (turret.getDefinition().trainingDummy()) {
            return false;
        }
        if (turret.distanceToSqr(candidate) > maxRange * maxRange) {
            return false;
        }

        boolean turretHostile = turret.getDefinition().hostile();
        if (turretHostile) {
            // Hostile modified turrets attack survival/adventure players and friendly turrets
            if (candidate instanceof Player player) {
                return !player.isCreative() && !player.isSpectator() && hasLineOfSight(turret, candidate);
            }
            if (candidate instanceof BaseTurretEntity otherTurret) {
                return !otherTurret.getDefinition().hostile() && hasLineOfSight(turret, candidate);
            }
            return false;
        }

        // Friendly turret targeting rules
        TargetMode mode = turret.getTargetMode();
        if (mode == TargetMode.CEASE_FIRE) {
            return false;
        }
        if (isProtectedAlly(candidate)) {
            return false;
        }
        if (candidate instanceof BaseTurretEntity otherTurret) {
            // Friendly turrets engage hostile turrets and test robots in both HOSTILE_ONLY and ALL_MOBS modes
            if (otherTurret.getDefinition().hostile() || otherTurret.getDefinition().trainingDummy()) {
                return hasLineOfSight(turret, candidate);
            }
            return false;
        }
        boolean isHostile = candidate instanceof Enemy
                || (candidate instanceof Mob mob && mob.getTarget() instanceof Player);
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
        if (turret.getDefinition().trainingDummy()) {
            return null;
        }
        if (!turret.getDefinition().hostile() && turret.getTargetMode() == TargetMode.CEASE_FIRE) {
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
        Comparator<LivingEntity> baseComparator = switch (priority) {
            case CLOSEST -> Comparator.comparingDouble(turret::distanceToSqr);
            case LOWEST_HP -> Comparator.comparingDouble(LivingEntity::getHealth)
                    .thenComparingDouble(turret::distanceToSqr);
            case HIGHEST_HP -> Comparator.comparingDouble(LivingEntity::getHealth).reversed()
                    .thenComparingDouble(turret::distanceToSqr);
            case BOSS_FIRST -> Comparator.<LivingEntity>comparingDouble(LivingEntity::getMaxHealth).reversed()
                    .thenComparingDouble(turret::distanceToSqr);
        };
        // Amethyst Cannon smart crowd-control: prefer uncaged targets (without PARASITISM) first!
        if (TurretDefinitions.BEHAVIOR_AMETHYST_CANNON.equals(turret.getDefinition().attackBehaviorId())
                && ModContent.PARASITISM != null) {
            baseComparator = Comparator.<LivingEntity>comparingInt(e -> e.hasEffect(ModContent.PARASITISM) ? 1 : 0)
                    .thenComparing(baseComparator);
        }
        // Phase 4 Tactical Laser Target Designator: force friendly turrets within 24 blocks to prioritize marked target!
        if (!turret.getDefinition().hostile()) {
            baseComparator = Comparator.<LivingEntity>comparingInt(e ->
                            (com.silenceturrets.raid.LaserDesignatorTracker.isDesignated(e) && turret.distanceToSqr(e) <= 24.0 * 24.0) ? 0 : 1)
                    .thenComparing(baseComparator);
        }
        return candidates.stream().min(baseComparator).orElse(null);
    }

    /**
     * Returns up to {@code limit} valid targets sorted by the turret's current priority
     * (used by Multi-Target Inferno Tower & secondary split-beam locks).
     */
    public static List<LivingEntity> findBestTargets(BaseTurretEntity turret, double range, int limit) {
        if (limit <= 0 || turret.getDefinition().trainingDummy()) {
            return List.of();
        }
        if (!turret.getDefinition().hostile() && turret.getTargetMode() == TargetMode.CEASE_FIRE) {
            return List.of();
        }
        AABB box = turret.getBoundingBox().inflate(range);
        List<LivingEntity> candidates = turret.level().getEntitiesOfClass(
                LivingEntity.class,
                box,
                entity -> isValidTarget(turret, entity, range)
        );
        if (candidates.isEmpty()) {
            return List.of();
        }
        TargetPriority priority = turret.getTargetPriority();
        Comparator<LivingEntity> baseComparator = switch (priority) {
            case CLOSEST -> Comparator.comparingDouble(turret::distanceToSqr);
            case LOWEST_HP -> Comparator.comparingDouble(LivingEntity::getHealth)
                    .thenComparingDouble(turret::distanceToSqr);
            case HIGHEST_HP -> Comparator.comparingDouble(LivingEntity::getHealth).reversed()
                    .thenComparingDouble(turret::distanceToSqr);
            case BOSS_FIRST -> Comparator.<LivingEntity>comparingDouble(LivingEntity::getMaxHealth).reversed()
                    .thenComparingDouble(turret::distanceToSqr);
        };
        if (!turret.getDefinition().hostile()) {
            baseComparator = Comparator.<LivingEntity>comparingInt(e ->
                            (com.silenceturrets.raid.LaserDesignatorTracker.isDesignated(e) && turret.distanceToSqr(e) <= 24.0 * 24.0) ? 0 : 1)
                    .thenComparing(baseComparator);
        }
        return candidates.stream().sorted(baseComparator).limit(limit).toList();
    }
}
