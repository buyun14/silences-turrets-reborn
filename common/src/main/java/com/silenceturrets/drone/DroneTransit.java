package com.silenceturrets.drone;

import com.mojang.serialization.Codec;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.registry.ModContent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;

/** Overworld receipts distinguish old chunk copies from the last committed pod generation. */
public final class DroneTransit extends SavedData {
    private static final SavedDataType<DroneTransit> TYPE = new SavedDataType<>(
            SilenceTurrets.id("drone_transit_v1"), () -> new DroneTransit(Map.of()),
            Codec.unboundedMap(Codec.STRING, Codec.LONG).xmap(DroneTransit::new, data -> Map.copyOf(data.generations))
                    .fieldOf("generations").codec(), null);
    private final Map<String, Long> generations;

    private DroneTransit(Map<String, Long> generations) {
        this.generations = new HashMap<>(generations);
    }

    private static DroneTransit data(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public static boolean obsolete(ServerLevel level, CompanionDroneEntity drone) {
        UUID pod = drone.getPodId();
        return pod != null && drone.transitGeneration() < data(level).generations.getOrDefault(pod.toString(), 0L);
    }

    static void retire(ServerLevel level, UUID pod) {
        DroneTransit data = data(level);
        if (data.generations.remove(pod.toString()) != null) data.setDirty();
    }

    public static void departing(ServerLevel source, ServerPlayer player) {
        for (var lead : CompanionDroneManager.getOrderedPodLeads(source, player.getUUID())) {
            if (lead.getOrder() == DroneOrder.HOLD_POSITION && TurretConfig.droneDimensionFollow()) continue;
            var members = CompanionDroneManager.findPodEntities(source, player.getUUID(), lead.getPodId());
            if (player.level() instanceof ServerLevel target) bridge(source, target, player, members);
            CompanionDroneManager.requestTransfer(source, player.getUUID());
        }
    }

    private static void bridge(ServerLevel source, ServerLevel target, ServerPlayer owner,
                               List<CompanionDroneEntity> members) {
        // Renew the 40-tick ticket only during a bounded handoff. A heavily modded level
        // can need longer than one ticket to finish its first entity-section load.
        if (members.isEmpty() || !members.getFirst().renewTransitLease(source.getServer().getTickCount())) return;
        for (var drone : members)
            source.getChunkSource().addTicketWithRadius(TicketType.ENDER_PEARL, drone.chunkPosition(), 2);
        target.getChunkSource().addTicketWithRadius(TicketType.ENDER_PEARL, owner.chunkPosition(), 2);
    }

    // Called at level tick end, never during a drone tick or while a passenger is changing worlds.
    static void move(ServerLevel source, ServerPlayer owner, List<CompanionDroneEntity> members) {
        if (members.isEmpty() || !(owner.level() instanceof ServerLevel target) || source == target) return;
        CompanionDroneEntity lead = members.getFirst();
        if (TurretConfig.droneDimensionFollow() && lead.getOrder() == DroneOrder.HOLD_POSITION) return;
        UUID pod = lead.getPodId();
        if (pod == null || members.size() != lead.getDefinition().swarmCount()) return;
        long generation = lead.transitGeneration() + 1;
        boolean[] slots = new boolean[members.size()];
        for (var drone : members) {
            int i = drone.getSwarmIndex();
            if (i < 0 || i >= slots.length || slots[i] || !owner.getUUID().equals(drone.getOwnerUuid())
                    || !pod.equals(drone.getPodId()) || drone.getDefinition() != lead.getDefinition()
                    || drone.transitGeneration() != lead.transitGeneration() || obsolete(source, drone)
                    || drone.isPassenger() || drone.isVehicle() || target.getEntity(drone.getUUID()) != null) return;
            slots[i] = true;
        }
        if (!TurretConfig.droneDimensionFollow()) {
            CompanionDroneManager.recallPod(source, lead, owner, false);
            return;
        }
        if (members.stream().anyMatch(d -> d.getOrder() == DroneOrder.HOLD_POSITION)) return;

        // The player's destination may have blocks but no accessible entity sections yet.
        // A bounded vanilla travel ticket bridges the handoff without changing /forceload.
        bridge(source, target, owner, members);
        if (!target.areEntitiesActuallyLoadedAndTicking(owner.chunkPosition())) return;

        // Stage the whole pod on the server thread. Unlike vanilla cross-world teleport,
        // addFreshEntity reports a rejected join before we remove any original member.
        List<CompanionDroneEntity> staged = new ArrayList<>(members.size());
        boolean committed = false;
        try {
            for (var original : members) {
                var copy = new CompanionDroneEntity(ModContent.COMPANION_DRONE_ENTITY.get(), target);
                copy.restoreFrom(original);
                if (!copy.getUUID().equals(original.getUUID())) return;
                Vec3 point = DroneFormation.arrival(target, owner, copy);
                if (point == null) return;
                copy.setPos(point);
                copy.setDeltaMovement(Vec3.ZERO);
                copy.setPortalCooldown();
                copy.transitGeneration(generation);
                staged.add(copy);
                if (!target.addFreshEntity(copy) || target.getEntity(copy.getUUID()) != copy) return;
            }
            if (owner.level() != target || !owner.isAlive() || staged.stream().anyMatch(d -> !d.isAlive())) return;
            DroneTransit data = data(source);
            data.generations.put(pod.toString(), generation);
            data.setDirty();
            committed = true;
        } finally {
            for (var old : committed ? members : staged) {
                old.markRecalling();
                old.discard();
            }
            // remove() unregisters by UUID. Both copies share that UUID until this point.
            for (var current : committed ? staged : members) {
                CompanionDroneManager.registerDrone(owner.getUUID(), pod, current.getUUID());
            }
        }
    }
}
