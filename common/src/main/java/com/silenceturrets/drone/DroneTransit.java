package com.silenceturrets.drone;

import com.mojang.serialization.Codec;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.registry.ModContent;
import net.minecraft.world.level.ChunkPos;
import java.util.Comparator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.phys.Vec3;

/** Overworld receipts distinguish old chunk copies from the last committed pod generation. */
public final class DroneTransit extends SavedData {
    private static final Codec<DroneTransit> CODEC = Codec.unboundedMap(Codec.STRING, Codec.LONG)
            .xmap(DroneTransit::new, data -> Map.copyOf(data.generations)).fieldOf("generations").codec();
    private static final TicketType<ChunkPos> TICKET = TicketType.create("silence_turrets:drone_transit_v1",
            Comparator.comparingLong(ChunkPos::toLong), 60);
    private static DroneTransit load(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        return CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
    }

    @Override
    public CompoundTag save(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        return (CompoundTag) CODEC.encodeStart(NbtOps.INSTANCE, this).getOrThrow();
    }

    private final Map<String, Long> generations;

    private DroneTransit(Map<String, Long> generations) {
        this.generations = new HashMap<>(generations);
    }

    private static DroneTransit data(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(() -> new DroneTransit(Map.of()), DroneTransit::load, null), "silence_turrets_drone_transit_v1");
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
        if (members.isEmpty() || !members.get(0).renewTransitLease(source.getServer().getTickCount())) return;
        for (var drone : members)
            source.getChunkSource().addRegionTicket(TICKET, drone.chunkPosition(), 2, drone.chunkPosition());
        target.getChunkSource().addRegionTicket(TICKET, owner.chunkPosition(), 2, owner.chunkPosition());
    }

    // Called at level tick end, never during a drone tick or while a passenger is changing worlds.
    static void move(ServerLevel source, ServerPlayer owner, List<CompanionDroneEntity> members) {
        if (members.isEmpty() || !(owner.level() instanceof ServerLevel target) || source == target) return;
        CompanionDroneEntity lead = members.get(0);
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
        if (!target.isPositionEntityTicking(owner.blockPosition())) return;

        stage(source, target, owner, members, pod, generation, null);
    }

    /** At server tick end a lost sortie may return directly, or pack if no safe formation slot exists. */
    public static boolean recover(ServerLevel source, ServerPlayer owner, CompanionDroneEntity drone) {
        var target = (ServerLevel)owner.level();
        var pod = drone.getPodId();
        if (pod == null || !drone.isAlive() || drone.isPassenger() || drone.isVehicle()
                || !owner.getUUID().equals(drone.getOwnerUuid()) || obsolete(source, drone)) return false;
        if (source == target) {
            drone.setOrder(DroneOrder.FOLLOW_GUARD);
            return true;
        }
        if (target.getEntity(drone.getUUID()) != null) return false;
        if (target.isPositionEntityTicking(owner.blockPosition())
                && DroneFormation.arrival(target, owner, drone) != null) {
            return stage(source, target, owner, List.of(drone), pod, drone.transitGeneration()+1, null);
        }
        // Keep the receipt and retry if the inventory is full. Never drop a scout in space.
        if (owner.getInventory().getFreeSlot() < 0 || ModContent.getDroneItemFor(drone.getDefinition()) == null)
            return false;
        drone.setOrder(DroneOrder.FOLLOW_GUARD);
        return CompanionDroneManager.recallPod(source, drone, owner, false);
    }

    public static boolean dispatch(ServerLevel source, ServerLevel target, ServerPlayer owner,
                                   CompanionDroneEntity drone, Vec3 landing) {
        if (!TurretConfig.droneDimensionFollow() || drone.level() != source || owner.level() != source
                || source == target || !drone.isAlive() || !owner.isAlive() || drone.isPassenger() || drone.isVehicle()
                || drone.getDefinition() != DroneDefinitions.EXPLORER_UTILITY_DRONE
                || drone.getOrder() == DroneOrder.HOLD_POSITION || drone.getPodId() == null
                || DronePilotManager.isPodPiloted(drone.getPodId()) || !owner.getUUID().equals(drone.getOwnerUuid())
                || obsolete(source, drone) || target.getEntity(drone.getUUID()) != null) return false;
        var bounds = drone.getBoundingBox().move(landing.subtract(drone.position()));
        if (!target.getWorldBorder().isWithinBounds(bounds) || !target.noCollision(bounds)) return false;
        return stage(source, target, owner, List.of(drone), drone.getPodId(), drone.transitGeneration()+1, landing);
    }

    private static boolean stage(ServerLevel source, ServerLevel target, ServerPlayer owner,
                                 List<CompanionDroneEntity> members, UUID pod, long generation, Vec3 landing) {
        // Stage the whole pod on the server thread. Unlike vanilla cross-world teleport,
        // addFreshEntity reports a rejected join before we remove any original member.
        List<CompanionDroneEntity> staged = new ArrayList<>(members.size());
        boolean committed = false;
        try {
            for (var original : members) {
                var copy = new CompanionDroneEntity(ModContent.COMPANION_DRONE_ENTITY.get(), target);
                copy.restoreFrom(original);
                if (!copy.getUUID().equals(original.getUUID())) return false;
                Vec3 point = landing != null ? landing : DroneFormation.arrival(target, owner, copy);
                if (point == null) return false;
                copy.setPos(point);
                if (landing != null) copy.setOrder(DroneOrder.HOLD_POSITION);
                else if (copy.getOrder() == DroneOrder.HOLD_POSITION) copy.setOrder(DroneOrder.FOLLOW_GUARD);
                copy.setDeltaMovement(Vec3.ZERO);
                copy.setPortalCooldown();
                copy.transitGeneration(generation);
                staged.add(copy);
                if (!target.addFreshEntity(copy) || target.getEntity(copy.getUUID()) != copy) return false;
            }
            if (owner.level() != (landing == null ? target : source) || !owner.isAlive() || staged.stream().anyMatch(d -> !d.isAlive())) return false;
            DroneTransit data = data(source);
            data.generations.put(pod.toString(), generation);
            data.setDirty();
            committed = true;
            return true;
        } finally {
            for (var old : committed ? members : staged) {
                old.markRecalling();
                old.discard();
            }
            // remove() unregisters by UUID. Both copies share that UUID until this point.
            for (var current : committed ? staged : members) {
                CompanionDroneManager.registerDrone(owner.getUUID(), pod, current.getUUID());
                DroneFleet.track(committed ? target : source, current);
            }
        }
    }
}
