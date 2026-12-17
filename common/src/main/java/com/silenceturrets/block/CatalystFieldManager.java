package com.silenceturrets.block;

import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Spatial index & geometry engine for the 3D Elemental Catalyst Dome + Dual-Pillar Energy Curtain system.
 *
 * Dual-mode adaptive behavior (per pillar):
 * - AUTO mode (default, DOME_ONLY=false): automatically links with up to 2 nearest same-kind pillars within
 *   2..12 blocks (|dy| <= 4) to project a 3D vertical Energy Curtain Wall (height 4.0 blocks).
 *   Projectiles slicing through a Curtain receive elemental transformation + x1.10 Curtain Supercharge!
 * - DOME mode (unlinked pillar OR DOME_ONLY=true): projects a 3D spherical Elemental Dome (radius 5.5 blocks).
 *   Friendly turret projectiles fired from inside or piercing the dome surface transform in full 360-degree 3D!
 */
public final class CatalystFieldManager {
    public static final double DOME_RADIUS = 5.5;
    public static final double CURTAIN_MIN_DIST = 2.0;
    public static final double CURTAIN_MAX_DIST = 12.0;
    public static final double CURTAIN_MAX_Y_DIFF = 4.0;
    public static final double CURTAIN_HEIGHT = 4.0;
    public static final double CURTAIN_HALF_THICKNESS = 0.60;

    public record CatalystHit(ProjectileCatalystBlock.Kind kind, Vec3 hitPoint, boolean curtainSupercharge) {
    }

    private static final Map<ResourceKey<Level>, Map<BlockPos, ProjectileCatalystBlock.Kind>> SERVER_FIELDS = new ConcurrentHashMap<>();
    private static final Map<ResourceKey<Level>, Map<BlockPos, ProjectileCatalystBlock.Kind>> CLIENT_FIELDS = new ConcurrentHashMap<>();

    private CatalystFieldManager() {
    }

    private static Map<BlockPos, ProjectileCatalystBlock.Kind> mapFor(Level level) {
        Map<ResourceKey<Level>, Map<BlockPos, ProjectileCatalystBlock.Kind>> root =
                level.isClientSide() ? CLIENT_FIELDS : SERVER_FIELDS;
        return root.computeIfAbsent(level.dimension(), k -> new ConcurrentHashMap<>());
    }

    public static void register(Level level, BlockPos pos, ProjectileCatalystBlock.Kind kind) {
        mapFor(level).put(pos.immutable(), kind);
    }

    public static void unregister(Level level, BlockPos pos) {
        Map<ResourceKey<Level>, Map<BlockPos, ProjectileCatalystBlock.Kind>> root =
                level.isClientSide() ? CLIENT_FIELDS : SERVER_FIELDS;
        Map<BlockPos, ProjectileCatalystBlock.Kind> dim = root.get(level.dimension());
        if (dim != null) {
            dim.remove(pos);
        }
    }

    public static boolean isDomeOnly(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof ProjectileCatalystBlock
                && state.hasProperty(ProjectileCatalystBlock.DOME_ONLY)
                && state.getValue(ProjectileCatalystBlock.DOME_ONLY);
    }

    /**
     * Returns up to 2 nearest linked same-kind pillars within [2, 12] blocks (|dy| <= 4)
     * when neither pillar is locked to DOME_ONLY.
     */
    public static List<BlockPos> getLinkedPartners(Level level, BlockPos pos, ProjectileCatalystBlock.Kind kind) {
        if (isDomeOnly(level, pos)) {
            return Collections.emptyList();
        }
        Map<BlockPos, ProjectileCatalystBlock.Kind> all = mapFor(level);
        if (all.size() <= 1) {
            return Collections.emptyList();
        }
        List<BlockPos> matches = new ArrayList<>(4);
        for (Map.Entry<BlockPos, ProjectileCatalystBlock.Kind> entry : all.entrySet()) {
            BlockPos other = entry.getKey();
            if (other.equals(pos) || entry.getValue() != kind) {
                continue;
            }
            if (!level.isLoaded(other) || isDomeOnly(level, other)) {
                continue;
            }
            double dy = Math.abs(other.getY() - pos.getY());
            if (dy > CURTAIN_MAX_Y_DIFF) {
                continue;
            }
            double distSqr = pos.distSqr(other);
            if (distSqr >= CURTAIN_MIN_DIST * CURTAIN_MIN_DIST && distSqr <= CURTAIN_MAX_DIST * CURTAIN_MAX_DIST) {
                matches.add(other);
            }
        }
        if (matches.isEmpty()) {
            return Collections.emptyList();
        }
        matches.sort(Comparator.comparingDouble(pos::distSqr));
        return matches.size() <= 2 ? matches : matches.subList(0, 2);
    }

    /**
     * Checks whether a projectile traveling along segment {@code prev -> curr} intersects any
     * 3D Energy Curtain or 3D Elemental Dome whose bit is not yet present in {@code existingMask}.
     */
    @Nullable
    public static CatalystHit sampleSegment(ServerLevel level, Vec3 prev, Vec3 curr, int existingMask) {
        Map<BlockPos, ProjectileCatalystBlock.Kind> all = mapFor(level);
        if (all.isEmpty()) {
            return null;
        }
        // Quick bounding box for segment
        double segMinX = Math.min(prev.x, curr.x) - CURTAIN_MAX_DIST;
        double segMaxX = Math.max(prev.x, curr.x) + CURTAIN_MAX_DIST;
        double segMinY = Math.min(prev.y, curr.y) - (DOME_RADIUS + CURTAIN_HEIGHT);
        double segMaxY = Math.max(prev.y, curr.y) + (DOME_RADIUS + CURTAIN_HEIGHT);
        double segMinZ = Math.min(prev.z, curr.z) - CURTAIN_MAX_DIST;
        double segMaxZ = Math.max(prev.z, curr.z) + CURTAIN_MAX_DIST;

        for (Map.Entry<BlockPos, ProjectileCatalystBlock.Kind> entry : all.entrySet()) {
            ProjectileCatalystBlock.Kind kind = entry.getValue();
            if ((existingMask & kind.bitMask()) != 0) {
                continue;
            }
            BlockPos pos = entry.getKey();
            if (pos.getX() < segMinX || pos.getX() > segMaxX
                    || pos.getY() < segMinY || pos.getY() > segMaxY
                    || pos.getZ() < segMinZ || pos.getZ() > segMaxZ) {
                continue;
            }
            if (!level.isLoaded(pos)) {
                continue;
            }
            List<BlockPos> partners = getLinkedPartners(level, pos, kind);
            if (!partners.isEmpty()) {
                for (BlockPos partner : partners) {
                    if (pos.compareTo(partner) > 0) {
                        continue; // Test each curtain pair once
                    }
                    Vec3 hit = intersectCurtain(prev, curr, pos, partner);
                    if (hit != null) {
                        return new CatalystHit(kind, hit, true);
                    }
                }
            } else {
                Vec3 center = Vec3.atCenterOf(pos);
                Vec3 hit = intersectDome(prev, curr, center, DOME_RADIUS);
                if (hit != null) {
                    return new CatalystHit(kind, hit, false);
                }
            }
        }
        return null;
    }

    /**
     * Periodic hostile disruption pulse (called every 20 ticks from CatalystFieldBlockEntity.serverTick)
     * plus ambient energy curtain particles so players clearly read active curtains in 3D space.
     */
    public static void tickFieldDisruption(ServerLevel level, BlockPos pos, ProjectileCatalystBlock.Kind kind) {
        List<BlockPos> partners = getLinkedPartners(level, pos, kind);
        if (!partners.isEmpty()) {
            for (BlockPos partner : partners) {
                if (pos.compareTo(partner) > 0) {
                    continue;
                }
                // Ambient shimmer along the curtain wall
                Vec3 a = Vec3.atBottomCenterOf(pos).add(0.0, 0.5, 0.0);
                Vec3 b = Vec3.atBottomCenterOf(partner).add(0.0, 0.5, 0.0);
                for (int i = 0; i < 3; i++) {
                    double t = level.getRandom().nextDouble();
                    double h = level.getRandom().nextDouble() * CURTAIN_HEIGHT;
                    Vec3 pt = a.lerp(b, t).add(0.0, h, 0.0);
                    level.sendParticles(kind.ambientParticle(), pt.x, pt.y, pt.z, 1, 0.04, 0.08, 0.04, 0.01);
                }
                // Curtain hostile crossing disruption
                AABB box = new AABB(
                        Math.min(pos.getX(), partner.getX()) - 1.0,
                        Math.min(pos.getY(), partner.getY()),
                        Math.min(pos.getZ(), partner.getZ()) - 1.0,
                        Math.max(pos.getX(), partner.getX()) + 2.0,
                        Math.max(pos.getY(), partner.getY()) + CURTAIN_HEIGHT + 1.0,
                        Math.max(pos.getZ(), partner.getZ()) + 2.0
                );
                for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, box,
                        e -> e.isAlive() && e instanceof Enemy && !(e instanceof BaseTurretEntity))) {
                    Vec3 mobCenter = mob.getBoundingBox().getCenter();
                    if (distanceToCurtain(mobCenter, pos, partner) <= 0.90) {
                        applyDisruption(level, mob, kind, true);
                    }
                }
            }
        } else {
            // Dome hostile perimeter disruption
            Vec3 center = Vec3.atCenterOf(pos);
            AABB box = new AABB(center, center).inflate(DOME_RADIUS);
            for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, box,
                    e -> e.isAlive() && e instanceof Enemy && !(e instanceof BaseTurretEntity))) {
                if (mob.position().distanceToSqr(center) <= DOME_RADIUS * DOME_RADIUS) {
                    applyDisruption(level, mob, kind, false);
                }
            }
        }
    }

    private static void applyDisruption(ServerLevel level, LivingEntity mob, ProjectileCatalystBlock.Kind kind, boolean curtain) {
        switch (kind) {
            case BLAZE -> {
                mob.igniteForSeconds(curtain ? 4.0F : 2.0F);
                if (curtain) {
                    mob.hurtServer(level, level.damageSources().onFire(), 1.5F);
                }
                level.sendParticles(ParticleTypes.FLAME, mob.getX(), mob.getY() + 0.8, mob.getZ(), 3, 0.25, 0.25, 0.25, 0.02);
            }
            case FROST -> {
                mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, curtain ? 60 : 40, curtain ? 1 : 0, true, false));
                mob.setTicksFrozen(Math.min(mob.getTicksRequiredToFreeze() + 40, mob.getTicksFrozen() + (curtain ? 35 : 20)));
                level.sendParticles(ParticleTypes.SNOWFLAKE, mob.getX(), mob.getY() + 0.8, mob.getZ(), 3, 0.25, 0.25, 0.25, 0.02);
            }
            case VOLT -> {
                mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, curtain ? 35 : 20, 0, true, false));
                if (curtain) {
                    mob.hurtServer(level, level.damageSources().magic(), 1.5F);
                }
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, mob.getX(), mob.getY() + 0.8, mob.getZ(), 4, 0.25, 0.25, 0.25, 0.03);
            }
            case SOUL -> {
                mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, curtain ? 70 : 45, 0, true, false));
                if (curtain && ModContent.SOUL_BURNING != null) {
                    mob.addEffect(new MobEffectInstance(ModContent.SOUL_BURNING, 50, 0, true, false));
                }
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, mob.getX(), mob.getY() + 0.8, mob.getZ(), 3, 0.25, 0.25, 0.25, 0.02);
            }
        }
    }

    /**
     * Checks if segment {@code prev -> curr} enters, exits, or lies inside sphere {@code (center, radius)}.
     * Returns the exact boundary crossing point (or curr if already inside) for crisp ripple VFX!
     */
    @Nullable
    private static Vec3 intersectDome(Vec3 prev, Vec3 curr, Vec3 center, double radius) {
        double r2 = radius * radius;
        Vec3 d = curr.subtract(prev);
        double len2 = d.lengthSqr();
        if (len2 < 1.0E-7) {
            return curr.distanceToSqr(center) <= r2 ? curr : null;
        }
        // Closest point on segment to sphere center
        double t = Math.clamp(center.subtract(prev).dot(d) / len2, 0.0, 1.0);
        Vec3 closest = prev.add(d.scale(t));
        if (closest.distanceToSqr(center) > r2) {
            return null;
        }
        // Prefer exact sphere surface intersection if projectile crosses boundary
        boolean prevIn = prev.distanceToSqr(center) <= r2;
        boolean currIn = curr.distanceToSqr(center) <= r2;
        if (prevIn != currIn) {
            // Solve |prev + s*d - center|^2 = r^2
            Vec3 m = prev.subtract(center);
            double b = m.dot(d);
            double c = m.dot(m) - r2;
            double disc = b * b - len2 * c;
            if (disc >= 0.0) {
                double sqrt = Math.sqrt(disc);
                double s = prevIn ? (-b + sqrt) / len2 : (-b - sqrt) / len2;
                s = Math.clamp(s, 0.0, 1.0);
                return prev.add(d.scale(s));
            }
        }
        return closest;
    }

    /**
     * Exact 3D segment-vs-vertical-curtain-quad intersection between Pillar A and Pillar B.
     */
    @Nullable
    private static Vec3 intersectCurtain(Vec3 prev, Vec3 curr, BlockPos posA, BlockPos posB) {
        double ax = posA.getX() + 0.5, ay = posA.getY() + 0.25, az = posA.getZ() + 0.5;
        double bx = posB.getX() + 0.5, by = posB.getY() + 0.25, bz = posB.getZ() + 0.5;
        double ux = bx - ax, uz = bz - az;
        double horizLen = Math.hypot(ux, uz);
        if (horizLen < 0.1) {
            return null;
        }
        // Horizontal unit normal to the curtain plane
        double nx = -uz / horizLen;
        double nz = ux / horizLen;

        double distPrev = (prev.x - ax) * nx + (prev.z - az) * nz;
        double distCurr = (curr.x - ax) * nx + (curr.z - az) * nz;

        // Either crosses plane (opposite signs) OR passes within half-thickness of plane
        double t;
        if (distPrev * distCurr <= 0.0) {
            double denom = distPrev - distCurr;
            t = Math.abs(denom) < 1.0E-6 ? 0.5 : Math.clamp(distPrev / denom, 0.0, 1.0);
        } else if (Math.min(Math.abs(distPrev), Math.abs(distCurr)) <= CURTAIN_HALF_THICKNESS) {
            t = Math.abs(distCurr) < Math.abs(distPrev) ? 1.0 : 0.0;
        } else {
            return null;
        }

        Vec3 hit = prev.lerp(curr, t);
        // Project hit point onto horizontal span [0..1]
        double s = ((hit.x - ax) * ux + (hit.z - az) * uz) / (horizLen * horizLen);
        if (s < -0.04 || s > 1.04) {
            return null;
        }
        double clampedS = Math.clamp(s, 0.0, 1.0);
        double floorY = ay + (by - ay) * clampedS;
        if (hit.y < floorY - 0.35 || hit.y > floorY + CURTAIN_HEIGHT + 0.35) {
            return null;
        }
        // Verify perpendicular distance at hit point is within half-thickness
        double perp = Math.abs((hit.x - ax) * nx + (hit.z - az) * nz);
        return perp <= CURTAIN_HALF_THICKNESS ? hit : null;
    }

    private static double distanceToCurtain(Vec3 pt, BlockPos posA, BlockPos posB) {
        double ax = posA.getX() + 0.5, ay = posA.getY() + 0.25, az = posA.getZ() + 0.5;
        double bx = posB.getX() + 0.5, by = posB.getY() + 0.25, bz = posB.getZ() + 0.5;
        double ux = bx - ax, uz = bz - az;
        double horizLen2 = ux * ux + uz * uz;
        if (horizLen2 < 1.0E-4) {
            return Double.MAX_VALUE;
        }
        double s = Math.clamp(((pt.x - ax) * ux + (pt.z - az) * uz) / horizLen2, 0.0, 1.0);
        double cx = ax + ux * s;
        double cz = az + uz * s;
        double floorY = ay + (by - ay) * s;
        double cy = Math.clamp(pt.y, floorY, floorY + CURTAIN_HEIGHT);
        return Math.sqrt((pt.x - cx) * (pt.x - cx) + (pt.y - cy) * (pt.y - cy) + (pt.z - cz) * (pt.z - cz));
    }
}
