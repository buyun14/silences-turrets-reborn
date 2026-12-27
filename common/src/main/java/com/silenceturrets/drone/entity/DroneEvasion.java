package com.silenceturrets.drone.entity;

import com.silenceturrets.turret.entity.TurretProjectileEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Short, collision-checked evasive legs. Never edits the pod's order or its station anchor. */
final class DroneEvasion {
    private Vec3 goal, hitFrom;
    private int until, nextLeg, hitAt, targetId = -1, targetUntil;
    private boolean reverse;

    void hit(Vec3 source, int tick) {
        hitFrom = source;
        hitAt = tick;
    }

    void tracking(LivingEntity enemy, int tick) {
        targetId = enemy.getId();
        targetUntil = tick + 20;
    }

    void reset() {
        goal = hitFrom = null;
        nextLeg = 0;
        targetId = -1;
    }

    @Nullable Vec3 steer(ServerLevel level, CompanionDroneEntity d, Vec3 anchor, double radius) {
        int now = d.tickCount;
        int phase = now + d.getId();
        Vec3 pos = d.position();
        if (radius <= 0 || d.noPhysics || pos.distanceToSqr(anchor) > (radius+2)*(radius+2)) {
            reset();
            return null;
        }
        Vec3 away = null;
        if (hitFrom != null) {
            if (now - hitAt <= 3) away = pos.subtract(hitFrom);
            hitFrom = null;
        }
        if (away == null && phase % 3 == 0 && now >= until - 3) away = incoming(level, d);
        boolean urgent = away != null;
        if (!urgent && goal != null && now < until) return goal;
        goal = null;
        if (!urgent && (now < nextLeg || phase % 5 != 0)) return null;

        boolean close = false;
        if (!urgent) {
            LivingEntity threat = null;
            double nearest = 4.5 * 4.5;
            for (var enemy : level.getEntitiesOfClass(LivingEntity.class, d.getBoundingBox().inflate(4.5), d::isValidEnemy)) {
                double distance = d.distanceToSqr(enemy);
                if (distance < nearest && d.hasLineOfSight(enemy)) {
                    nearest = distance;
                    threat = enemy;
                }
            }
            close = threat != null;
            if (!close && targetId >= 0 && now < targetUntil && level.getEntity(targetId) instanceof LivingEntity e
                    && d.isValidEnemy(e) && d.hasLineOfSight(e)) threat = e;
            if (threat == null) return null;
            away = pos.subtract(threat.position());
        }

        Vec3 back = new Vec3(away.x, 0, away.z).normalize();
        if (back.lengthSqr() < .01) back = new Vec3(1, 0, 0);
        Vec3 side = new Vec3(-back.z, 0, back.x).scale((reverse ^ ((d.getId() & 1) == 0)) ? 1 : -1);
        reverse = !reverse;
        // Break the incoming line first. Against melee, gain altitude and separation.
        // If there is a ceiling, try a level sidestep before falling back to normal flight.
        double lift = close ? 1.6 : (pos.y > anchor.y + 1 ? -.75 : .85);
        Vec3 base = back.scale(close ? 1.4 : .25);
        for (int i = 0; i < 5; i++) {
            Vec3 offset = i == 4 ? new Vec3(0, 1.8, 0)
                    : base.add(side.scale((i % 2 == 0 ? 1 : -1) * (urgent ? 2.5 : 1.8)))
                          .add(0, i < 2 ? lift : 0, 0);
            Vec3 relative = pos.add(offset).subtract(anchor);
            if (relative.lengthSqr() > radius * radius) relative = relative.normalize().scale(radius);
            Vec3 destination = anchor.add(relative);
            Vec3 delta = destination.subtract(pos);
            if (delta.lengthSqr() < .25 || !level.hasChunkAt(BlockPos.containing(destination))) continue;
            var bounds = d.getBoundingBox().expandTowards(delta);
            if (!level.getWorldBorder().isWithinBounds(bounds) || !level.noCollision(d, bounds)) continue;
            goal = destination;
            until = now + 6;
            nextLeg = now + (close ? 7 : 12);
            break;
        }
        return goal;
    }

    private static @Nullable Vec3 incoming(ServerLevel level, CompanionDroneEntity d) {
        Vec3 center = d.getBoundingBox().getCenter();
        double soonest = 6;
        Vec3 direction = null;
        for (var shot : level.getEntitiesOfClass(Projectile.class, d.getBoundingBox().inflate(9))) {
            Vec3 v = shot.getDeltaMovement();
            double speedSq = v.lengthSqr();
            if (speedSq < .01 || !shot.isAlive()) continue;
            Vec3 toDrone = center.subtract(shot.getBoundingBox().getCenter());
            double t = toDrone.dot(v) / speedSq;
            if (t <= 0 || t >= soonest || toDrone.subtract(v.scale(t)).lengthSqr() > 1.44) continue;
            boolean hostile = shot instanceof TurretProjectileEntity bolt ? bolt.isShooterHostile()
                    : shot.getOwner() instanceof LivingEntity shooter && d.isValidEnemy(shooter);
            if (!hostile) continue;
            soonest = t;
            direction = v;
        }
        return direction;
    }
}
