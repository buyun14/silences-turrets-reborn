package com.silenceturrets.drone;

import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.drone.station.StationNetwork;
import com.silenceturrets.drone.entity.CompanionDroneEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Resolve the current hull every tick: a jump may replace the vehicle and its numerical ID. */
public final class DroneFormation {
    private static final ResourceLocation SHIP = ResourceLocation.fromNamespaceAndPath("unbound", "ship");

    private DroneFormation() {}

    public static @Nullable Entity ship(ServerPlayer player) {
        if (!TurretConfig.droneShipEscort() || !player.isPassenger()) return null;
        Entity root = player.getRootVehicle();
        return root.isAlive() && SHIP.equals(BuiltInRegistries.ENTITY_TYPE.getKey(root.getType())) ? root : null;
    }

    private static Vec3 station(CompanionDroneEntity drone, Entity ship, int slot) {
        int index = slot * 3 + drone.getSwarmIndex();
        double side = (index % 2 == 0 ? 1 : -1) * (ship.getBbWidth() * .5 + 1.5);
        double aft = 1 + index / 2 * 1.65;
        Vec3 offset = new Vec3(side, .75, -aft)
                .xRot((float)-Math.toRadians(ship.getXRot()))
                .yRot((float)-Math.toRadians(ship.getYRot()));
        return ship.getBoundingBox().getCenter().add(offset);
    }

    private static boolean clear(ServerLevel level, CompanionDroneEntity drone, Vec3 point, boolean hull) {
        BlockPos pos = BlockPos.containing(point);
        var bounds = drone.getBoundingBox().move(point.subtract(drone.position()));
        // Unbound ships climb beyond build height before changing dimensions.
        return (hull || level.isInWorldBounds(pos)) && level.getWorldBorder().isWithinBounds(bounds)
                && level.hasChunkAt(pos) && level.noCollision(drone, bounds);
    }

    static @Nullable Vec3 arrival(ServerLevel level, ServerPlayer player, CompanionDroneEntity drone) {
        int slot = CompanionDroneManager.getPodSlotIndex(player.getUUID(), drone.getPodId());
        Entity hull = ship(player);
        if (hull != null) {
            Vec3 station = station(drone, hull, slot);
            if (clear(level, drone, station, true)) return station;
        }
        double initial = (slot * 3 + drone.getSwarmIndex()) * (2 * Math.PI / 9);
        for (int i = 0; i < 24; i++) {
            double angle = initial + i * Math.PI / 4;
            double radius = 2 + i / 8;
            Vec3 point = player.position().add(radius * Math.cos(angle), 1.25 + i / 8, radius * Math.sin(angle));
            if (clear(level, drone, point, false)) return point;
        }
        return null;
    }

    public static boolean escort(ServerLevel level, ServerPlayer owner, CompanionDroneEntity drone) {
        Entity hull = ship(owner);
        if (hull == null || drone.getOrder() == DroneOrder.HOLD_POSITION) return false;
        int slot = CompanionDroneManager.getPodSlotIndex(owner.getUUID(), drone.getPodId());
        Vec3 station = station(drone, hull, slot);
        // During space combat bank outwards in staggered arcs. Keep the hull as the
        // reference even when it moves faster than the drone's normal flight speed.
        var role = drone.getDefinition().role();
        double radius = TurretConfig.droneEvasionRadius();
        if (radius > 0 && drone.getOrder() == DroneOrder.FOLLOW_GUARD
                && (role == DroneRole.OFFENSE || role == DroneRole.SWARM)
                && StationNetwork.get(level.getServer()).guard().engaged(hull)) {
            int index = slot * 3 + drone.getSwarmIndex();
            double phase = level.getGameTime() * .13 + index * 2.4;
            double side = index % 2 == 0 ? 1 : -1;
            Vec3 arc = new Vec3(side * (.5 + .5 * Math.cos(phase)), Math.sin(phase), -.4 * Math.sin(phase * 2))
                    .scale(radius * .7).xRot((float)-Math.toRadians(hull.getXRot()))
                    .yRot((float)-Math.toRadians(hull.getYRot()));
            if (clear(level, drone, station.add(arc), true)) station = station.add(arc);
        }
        if (!clear(level, drone, station, true)) return false;
        // Absolute hull-relative setpoint prevents accumulated lag at cruise speed.
        drone.noPhysics = false;
        drone.setDeltaMovement(Vec3.ZERO);
        drone.setPos(station);
        drone.setYRot(hull.getYRot());
        drone.setXRot(hull.getXRot());
        drone.yBodyRot = hull.getYRot();
        return true;
    }
}
