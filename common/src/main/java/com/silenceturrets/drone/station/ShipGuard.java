package com.silenceturrets.drone.station;

import com.silenceturrets.drone.DroneFormation;
import com.silenceturrets.drone.DroneDefinitions;
import com.silenceturrets.drone.DroneOrder;
import java.util.List;
import net.minecraft.world.level.Level;
import com.silenceturrets.drone.DroneRole;
import com.silenceturrets.drone.entity.CompanionDroneEntity;
import java.lang.reflect.Method;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Server-only optional Unbound bridge. Hull damage alone never identifies an aggressor. */
public final class ShipGuard {
    private static Method method(String path, String name, Class<?>... args) {
        try {
            var type = Class.forName("me.moltea.unbound." + path, false, ShipGuard.class.getClassLoader());
            var method = type.getDeclaredMethod(name, args);
            return method.trySetAccessible() ? method : null;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) { return null; }
    }

    private static final Method PILOT = method("api.space.Ships", "pilot", Entity.class);
    private static final Method HULL = method("api.space.Ships", "hull", Entity.class);
    private static final Method MAX = method("api.space.Ships", "maxHull", Entity.class);
    private static final Method SPACE = method("space.SpaceMap", "isSpace", Level.class);
    private static final Method AT = method("space.combat.RaiderEntity", "at", double.class);
    private static final Method BRAIN = method("space.combat.RaiderEntity", "brain");
    private static final Method PREY = method("space.combat.RaiderBrain", "prey");
    private static final Method MODE = method("space.combat.RaiderEntity", "mode");
    private static final Method HEALTH = method("space.combat.RaiderEntity", "health");
    private static final Method PARKED = method("space.combat.RaiderEntity", "parked");
    // Raider torpedoes are simulated by Unbound, not Minecraft projectile entities.
    private static final Method SHOOT = method("space.combat.Torpedoes", "shoot", ServerLevel.class, Vec3.class, double.class);

    private static Entity helm(ServerPlayer player) {
        if (PILOT == null || !player.isPassenger()) return null;
        var ship = player.getRootVehicle();
        try { return ship.isAlive() && PILOT.invoke(null, ship) == player ? ship : null; }
        catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) { return null; }
    }

    public static final class Watch {
        private final Entity ship;
        private float last = Float.NaN;
        private int warningUntil;
        private boolean unsafe;

        public Watch(ServerPlayer player) {
            ship = helm(player);
            update(player);
        }

        public boolean update(ServerPlayer player) {
            if (ship == null) return true;
            if (unsafe || helm(player) != ship) return false;
            if (HULL == null || MAX == null) return true;
            try {
                float hp = (float)HULL.invoke(null, ship);
                float max = (float)MAX.invoke(null, ship);
                var level = (ServerLevel)ship.level();
                var rules = StationNetwork.get(level.getServer()).rules();
                if (hp < last) warningUntil = player.tickCount + rules.shipWarningTicks();
                last = hp;
                unsafe = hp <= 0 || max > 0 && hp * 100 <= max * rules.shipCriticalPercent();
                return !unsafe;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) { return false; }
        }

        public boolean warning(ServerPlayer player) { return player.tickCount < warningUntil; }
    }

    private record Focus(UUID hull, UUID raider, long end) {}
    private final Map<UUID, Focus> orders = new HashMap<>();

    // One short-lived broad phase per hull, shared even by multi-pod swarms.
    // Only IDs survive between ticks. Recheck allegiance, posture and aim on every shot.
    private record Sweep(ServerLevel level, Vec3 center, long end, List<Integer> ids) {}
    private final Map<UUID, Sweep> sweeps = new HashMap<>();
    private final Map<UUID, Long> engaged = new HashMap<>();

    void expire(long tick) {
        orders.values().removeIf(f -> tick >= f.end);
        sweeps.values().removeIf(s -> tick >= s.end);
        engaged.values().removeIf(end -> tick >= end);
    }

    public boolean engaged(Entity ship) { return engaged.containsKey(ship.getUUID()); }

    private static boolean space(ServerLevel level) {
        if (SPACE == null) return false;
        try { return (boolean)SPACE.invoke(null, level); }
        catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) { return false; }
    }

    private static Vec3 aim(ServerLevel level, Entity target) {
        // Raider flight legs are interpolated by Unbound. Hitscan needs the current
        // leg position, not a lead from vanilla deltaMovement or a stale bounding box.
        if (AT != null) try { return (Vec3)AT.invoke(target, (double)level.getGameTime()); }
        catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {}
        return target.getBoundingBox().getCenter();
    }

    private static boolean attacking(Entity target, Entity ship, ServerPlayer pilot) {
        if (BRAIN == null || PREY == null) return false;
        try {
            int id = (int)PREY.invoke(BRAIN.invoke(target));
            return id == ship.getId() || id == pilot.getId();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) { return false; }
    }

    private static boolean hostile(Entity e) {
        if (MODE == null || HEALTH == null || PARKED == null || !MODE.getDeclaringClass().isInstance(e) || !e.isAlive())
            return false;
        try {
            int mode = (int)MODE.invoke(e);
            // Only APPROACH and ORBIT. Leave fleeing, surrendered and disabled hulls alone.
            return (mode == 0 || mode == 1) && !(boolean)PARKED.invoke(e) && (float)HEALTH.invoke(e) > 0;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) { return false; }
    }

    private static boolean clear(ServerLevel level, Entity from, Vec3 end) {
        Vec3 start = from.getEyePosition();
        // Do not turn a long sight ray into synchronous chunk generation.
        if (!net.minecraft.world.level.BlockGetter.traverseBlocks(start, end, level,
                (world, pos) -> world.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null
                        ? Boolean.FALSE : null, world -> Boolean.TRUE)) return false;
        return level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, from)).getType() == HitResult.Type.MISS;
    }

    private static double reach(StationRules rules, CompanionDroneEntity drone) {
        var cfg = rules.space();
        var def = drone.getDefinition();
        if (def == DroneDefinitions.PRISM_LASER_DRONE) return cfg.prism();
        if (def == DroneDefinitions.CRYO_MIST_DRONE) return cfg.cryo();
        return def.role() == DroneRole.SWARM ? cfg.swarm() : cfg.assault();
    }

    boolean focus(ServerPlayer player, StationRules rules) {
        var ship = helm(player);
        if (ship == null || DroneFormation.ship(player) != ship || rules.escortRange() == 0 || rules.focusTicks() == 0)
            return false;
        var level = (ServerLevel)player.level();
        boolean orbital = space(level);
        double range = orbital ? rules.space().reach() : rules.escortRange();
        if (range == 0) return false;
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(range));
        var target = level.getEntities(player, player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(4),
                e -> hostile(e) && aimed(level, player, e, eye, end, range, orbital))
                .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);
        if (target == null) return false;
        orders.put(player.getUUID(), new Focus(ship.getUUID(), target.getUUID(),
                level.getServer().getTickCount() + rules.focusTicks()));
        sweeps.remove(ship.getUUID());
        return true;
    }

    private static boolean aimed(ServerLevel level, ServerPlayer player, Entity target, Vec3 eye, Vec3 end,
                                 double range, boolean orbital) {
        Vec3 center = orbital ? aim(level, target) : target.getBoundingBox().getCenter();
        double distance = center.distanceTo(eye);
        double tolerance = orbital ? Math.clamp(distance * .02, .5, 3) : .5;
        var box = target.getBoundingBox().move(center.subtract(target.getBoundingBox().getCenter()));
        return distance <= range && box.inflate(tolerance).clip(eye, end).isPresent() && clear(level, player, center);
    }

    private List<Integer> contacts(ServerLevel level, Entity ship, int range) {
        var cache = sweeps.get(ship.getUUID());
        long tick = level.getServer().getTickCount();
        var center = ship.getBoundingBox().getCenter();
        if (cache == null || cache.level != level || tick >= cache.end || center.distanceToSqr(cache.center) > 64) {
            var ids = level.getEntities(ship, ship.getBoundingBox().inflate(range + 12),
                    e -> MODE != null && MODE.getDeclaringClass().isInstance(e)).stream().map(Entity::getId).toList();
            cache = new Sweep(level, center, tick + 4, ids);
            sweeps.put(ship.getUUID(), cache);
        }
        return cache.ids;
    }

    private record Solution(Entity target, Vec3 point, double distance, double score) {}

    private Solution acquire(ServerLevel level, Entity ship, ServerPlayer owner, CompanionDroneEntity drone,
                             double range, boolean orbital, StationRules rules) {
        var order = orders.get(owner.getUUID());
        long tick = level.getServer().getTickCount();
        Solution best = null;
        for (int id : contacts(level, ship, orbital ? rules.space().reach() : rules.escortRange())) {
            Entity e = level.getEntity(id);
            if (!hostile(e)) continue;
            Vec3 center = orbital ? aim(level, e) : e.getBoundingBox().getCenter();
            double distance = drone.getEyePosition().distanceTo(center);
            if (distance > range) continue;
            boolean focus = order != null && order.hull.equals(ship.getUUID()) && tick < order.end
                    && order.raider.equals(e.getUUID());
            double score = focus ? -1 : center.distanceTo(ship.getBoundingBox().getCenter())
                    * (orbital && attacking(e, ship, owner) ? .5 : 1);
            if ((best == null || score < best.score) && clear(level, drone, center))
                best = new Solution(e, center, distance, score);
            if (best != null && best.score < 0) break;
        }
        return best;
    }

    public boolean defend(ServerLevel level, ServerPlayer owner, CompanionDroneEntity drone, float damage,
                          StationRules rules) {
        var ship = DroneFormation.ship(owner);
        if (ship == null || helm(owner) != ship || ship.level() != level || drone.level() != level
                || drone.getOrder() != DroneOrder.FOLLOW_GUARD || !owner.getUUID().equals(drone.getOwnerUuid())) return false;
        boolean orbital = space(level);
        var def = drone.getDefinition();
        if (def == DroneDefinitions.AEGIS_INTERCEPTOR_DRONE) {
            if (SHOOT == null || rules.torpedoRadius() == 0) return false;
            double radius = orbital ? rules.space().intercept() : rules.torpedoRadius();
            if (radius == 0) return false;
            try {
                return (int)SHOOT.invoke(null, level, ship.getBoundingBox().getCenter(), radius) > 0;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) { return false; }
        }
        if (def.role() != DroneRole.OFFENSE && def.role() != DroneRole.SWARM || rules.escortRange() == 0) return false;
        double range = orbital ? reach(rules, drone) : rules.escortRange();
        if (range <= 0) return false;
        var shot = acquire(level, ship, owner, drone, range, orbital, rules);
        if (shot == null) return false;
        if (orbital) {
            double full = Math.min(rules.escortRange(), range);
            if (shot.distance > full) {
                double fraction = (shot.distance - full) / (range - full);
                damage *= (float)(1 - fraction * (1 - rules.space().edgePercent() / 100.0));
            }
            engaged.put(ship.getUUID(), (long)level.getServer().getTickCount() + def.cooldownTicks() + 10);
        }
        if (!shot.target.hurtServer(level, level.damageSources().playerAttack(owner), damage)) return false;
        var start = drone.getEyePosition();
        var end = shot.point;
        for (int i = 1; i <= 12; i++) {
            var point = start.lerp(end, i / 12.0);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, point.x, point.y, point.z, 1, 0, 0, 0, 0);
        }
        return true;
    }
}
