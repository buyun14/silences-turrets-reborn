package com.silenceturrets.drone.station;

import com.silenceturrets.drone.DroneFormation;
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

    void expire(long tick) { orders.values().removeIf(f -> tick >= f.end); }

    private static boolean hostile(Entity e) {
        if (MODE == null || HEALTH == null || PARKED == null || !MODE.getDeclaringClass().isInstance(e) || !e.isAlive())
            return false;
        try {
            int mode = (int)MODE.invoke(e);
            // Only APPROACH and ORBIT. Leave fleeing, surrendered and disabled hulls alone.
            return (mode == 0 || mode == 1) && !(boolean)PARKED.invoke(e) && (float)HEALTH.invoke(e) > 0;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) { return false; }
    }

    private static boolean clear(ServerLevel level, Entity from, Entity target) {
        return level.clip(new ClipContext(from.getEyePosition(), target.getBoundingBox().getCenter(),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, from)).getType() == HitResult.Type.MISS;
    }

    boolean focus(ServerPlayer player, StationRules rules) {
        var ship = helm(player);
        if (ship == null || rules.escortRange() == 0 || rules.focusTicks() == 0) return false;
        var level = (ServerLevel)player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(rules.escortRange()));
        var target = level.getEntities(player, player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1),
                e -> hostile(e) && e.getBoundingBox().inflate(.5).clip(eye, end).isPresent() && clear(level, player, e))
                .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);
        if (target == null) return false;
        orders.put(player.getUUID(), new Focus(ship.getUUID(), target.getUUID(),
                level.getServer().getTickCount() + rules.focusTicks()));
        return true;
    }

    public boolean defend(ServerLevel level, ServerPlayer owner, CompanionDroneEntity drone, float damage,
                          StationRules rules) {
        var ship = DroneFormation.ship(owner);
        if (ship == null || helm(owner) != ship || ship.level() != level) return false;
        var def = drone.getDefinition();
        if (def == com.silenceturrets.drone.DroneDefinitions.AEGIS_INTERCEPTOR_DRONE) {
            if (SHOOT == null || rules.torpedoRadius() == 0) return false;
            try {
                return (int)SHOOT.invoke(null, level, ship.getBoundingBox().getCenter(), (double)rules.torpedoRadius()) > 0;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) { return false; }
        }
        if (def.role() != DroneRole.OFFENSE && def.role() != DroneRole.SWARM || rules.escortRange() == 0) return false;
        double range = rules.escortRange();
        var order = orders.get(owner.getUUID());
        var target = level.getEntities(drone, drone.getBoundingBox().inflate(range),
                e -> hostile(e) && e.distanceToSqr(drone) <= range * range && clear(level, drone, e))
                .stream().min(Comparator.comparingDouble(e -> order != null && order.hull.equals(ship.getUUID())
                        && order.end > level.getServer().getTickCount() && order.raider.equals(e.getUUID())
                        ? -1 : e.distanceToSqr(ship))).orElse(null);
        if (target == null || !target.hurtServer(level, level.damageSources().playerAttack(owner), damage)) return false;
        var start = drone.getEyePosition();
        var end = target.getBoundingBox().getCenter();
        for (int i = 1; i <= 12; i++) {
            var point = start.lerp(end, i / 12.0);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, point.x, point.y, point.z, 1, 0, 0, 0, 0);
        }
        return true;
    }
}
