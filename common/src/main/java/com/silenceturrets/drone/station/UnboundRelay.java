package com.silenceturrets.drone.station;

import com.silenceturrets.registry.ModContent;
import java.lang.reflect.Method;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Optional Unbound 0.18.2 bridge. No external types in signatures or persistent data. */
public final class UnboundRelay {
    private UnboundRelay() {}

    private static Class<?> type(String name) throws ClassNotFoundException {
        return Class.forName("me.moltea.unbound." + name, false, UnboundRelay.class.getClassLoader());
    }

    private record GPS(Method find, Method sat, Method plan, Method span, Method covers) {
        static GPS load() {
            try {
                var data = type("gps.GpsData");
                var plan = type("gps.SatPlan");
                return new GPS(data.getMethod("find", ServerLevel.class), data.getMethod("sat", UUID.class),
                        type("gps.GpsData$Sat").getMethod("plan"), plan.getMethod("span"),
                        plan.getMethod("covers", int.class, int.class, long.class));
            } catch (ReflectiveOperationException | LinkageError missing) { return null; }
        }
    }

    private static final GPS GPS_API = GPS.load();

    static boolean satellite(ServerLevel level, UUID owner, GlobalPos at) {
        var api = GPS_API;
        if (api == null || level == null || at.dimension() != level.dimension()) return false;
        try {
            Object data = api.find.invoke(null, level);
            Object sat = data == null ? null : api.sat.invoke(data, owner);
            if (sat == null) return false;
            Object plan = api.plan.invoke(sat);
            int span = (int)api.span.invoke(plan);
            return span > 0 && (boolean)api.covers.invoke(plan, Math.floorDiv(at.pos().getX(), span),
                    Math.floorDiv(at.pos().getZ(), span), level.getGameTime());
        } catch (ReflectiveOperationException | RuntimeException | LinkageError missing) { return false; }
    }

    private record Space(Class<?> ship, Method pilot, Method kit, Method wrecked, Method hold,
                         Method nearest, Method center, Method entry, Method landable, Method world,
                         Method dimension, Method span, Method project, Method worldX) {
        static Space load() {
            try {
                var ship = type("space.ShipEntity");
                var map = type("space.SpaceMap");
                var body = type("space.SpaceMap$Body");
                var orbit = type("space.Orbit");
                var world = body.getMethod("world");
                return new Space(ship, ship.getMethod("pilot"), ship.getMethod("kit"),
                        type("space.ship.ShipKit").getMethod("wrecked"),
                        type("space.ship.ShipRecords").getMethod("hold", ship),
                        map.getMethod("nearest", ResourceKey.class, Vec3.class), body.getMethod("center"),
                        body.getMethod("entry"), map.getMethod("landable", body, Player.class), world,
                        world.getReturnType().getMethod("dimension"), orbit.getMethod("span", body),
                        orbit.getMethod("world", Vec3.class, double.class),
                        type("space.small.Wanderer").getMethod("worldX", body, double.class));
            } catch (ReflectiveOperationException | LinkageError missing) { return null; }
        }
    }
    private static final Space SPACE = Space.load();

    public record Footprint(ServerLevel level, double x, double z, int radius) {
        boolean covers(GlobalPos at) {
            double dx = at.pos().getX() + .5 - x, dz = at.pos().getZ() + .5 - z;
            return at.dimension() == level.dimension() && dx * dx + dz * dz <= (double)radius * radius;
        }
    }

    private static boolean equipped(ServerPlayer player) throws ReflectiveOperationException {
        var ship = player.getRootVehicle();
        if (!ship.isAlive() || !SPACE.ship.isInstance(ship) || SPACE.pilot.invoke(ship) != player
                || (boolean)SPACE.wrecked.invoke(SPACE.kit.invoke(ship))) return false;
        var hold = (Container)SPACE.hold.invoke(null, ship);
        for (int i = 0; i < hold.getContainerSize(); i++)
            if (hold.getItem(i).is(ModContent.DIMENSION_RELAY.get())) return true;
        return false;
    }

    static boolean terminal(ServerPlayer player) {
        try { return SPACE != null && player != null && player.isPassenger() && equipped(player); }
        catch (ReflectiveOperationException | RuntimeException | LinkageError missing) { return false; }
    }

    public static Footprint footprint(ServerPlayer player, StationRules rules) {
        if (rules.orbitRadius() == 0 || !terminal(player)) return null;
        try {
            var ship = player.getRootVehicle();
            Object body = SPACE.nearest.invoke(null, ship.level().dimension(), ship.position());
            if (body == null || !(boolean)SPACE.landable.invoke(null, body, player)) return null;
            var offset = ship.position().subtract((Vec3)SPACE.center.invoke(body));
            double height = offset.length() - (double)SPACE.entry.invoke(body);
            if (height < 0 || height > rules.orbitAltitude()) return null;
            Object dimension = SPACE.dimension.invoke(SPACE.world.invoke(body));
            var server = ((ServerLevel)player.level()).getServer();
            for (var level : server.getAllLevels()) {
                if (!level.dimension().equals(dimension)) continue;
                double[] pos = (double[])SPACE.project.invoke(null, offset, SPACE.span.invoke(null, body));
                double x = (double)SPACE.worldX.invoke(null, body, pos[0]);
                if (Double.isFinite(x) && Double.isFinite(pos[1]))
                    return new Footprint(level, x, pos[1], rules.orbitRadius());
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError missing) { return null; }
        return null;
    }
}
