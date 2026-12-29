package com.silenceturrets.drone;

import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.network.DronePilotStatePayload;
import com.silenceturrets.registry.ModContent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Lightweight server-side coordinator tracking active Companion Drone pods per player:
 * - Enforces per-player active pod cap (default 3; a 3-unit Swarm Pod counts as 1 pod!).
 * - Assigns evenly spaced orbital formation slots so multiple companion drones never overlap.
 * - Handles lossless pod recall (single drone or full 3-unit swarm pod) on demand, on death,
 *   or on player disconnect. Dimension changes are coordinated by DroneTransit.
 */
public final class CompanionDroneManager {
    public static final int DEFAULT_MAX_PODS_PER_PLAYER = 3;

    // ownerUuid -> (podId -> set of entity UUIDs in that pod)
    private static final Map<UUID, Map<UUID, Set<UUID>>> ACTIVE_PODS = new ConcurrentHashMap<>();
    private static final Map<ServerLevel, Set<UUID>> TRANSFERS = new WeakHashMap<>();

    public static void requestTransfer(ServerLevel source, UUID owner) {
        TRANSFERS.computeIfAbsent(source, ignored -> new HashSet<>()).add(owner);
    }

    public static void clearServer() {
        TRANSFERS.clear();
        ACTIVE_PODS.clear();
        DroneFleet.clear();
    }

    private CompanionDroneManager() {
    }

    public static void registerDrone(UUID ownerUuid, UUID podId, UUID entityUuid) {
        ACTIVE_PODS.computeIfAbsent(ownerUuid, k -> new ConcurrentHashMap<>())
                .computeIfAbsent(podId, k -> ConcurrentHashMap.newKeySet())
                .add(entityUuid);
    }

    public static void unregisterDrone(UUID ownerUuid, UUID podId, UUID entityUuid) {
        Map<UUID, Set<UUID>> pods = ACTIVE_PODS.get(ownerUuid);
        if (pods == null) {
            return;
        }
        Set<UUID> members = pods.get(podId);
        if (members != null) {
            if (members.remove(entityUuid)) DroneFleet.forget(ownerUuid, podId, entityUuid);
            if (members.isEmpty()) {
                pods.remove(podId);
            }
        }
        if (pods.isEmpty()) {
            ACTIVE_PODS.remove(ownerUuid);
        }
    }

    static Map<UUID, Set<UUID>> pods(UUID owner) {
        var snapshot = new java.util.TreeMap<UUID, Set<UUID>>();
        ACTIVE_PODS.getOrDefault(owner, Map.of()).forEach((pod, ids) -> snapshot.put(pod, Set.copyOf(ids)));
        return snapshot;
    }

    public static int countActivePods(UUID ownerUuid) {
        Map<UUID, Set<UUID>> pods = ACTIVE_PODS.get(ownerUuid);
        return pods == null ? 0 : pods.size();
    }

    public static int getPodSlotIndex(UUID ownerUuid, UUID podId) {
        Map<UUID, Set<UUID>> pods = ACTIVE_PODS.get(ownerUuid);
        if (pods == null || pods.isEmpty()) {
            return 0;
        }
        List<UUID> ordered = new ArrayList<>(pods.keySet());
        ordered.sort(UUID::compareTo);
        int idx = ordered.indexOf(podId);
        return Math.max(0, idx);
    }

    public static List<CompanionDroneEntity> findPodEntities(ServerLevel level, UUID ownerUuid, UUID podId) {
        Map<UUID, Set<UUID>> pods = ACTIVE_PODS.get(ownerUuid);
        if (pods == null) {
            return Collections.emptyList();
        }
        Set<UUID> ids = pods.get(podId);
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList();
        }
        List<CompanionDroneEntity> list = new ArrayList<>(ids.size());
        for (UUID id : ids) {
            Entity e = level.getEntity(id);
            if (e instanceof CompanionDroneEntity drone && drone.isAlive()
                    && ownerUuid.equals(drone.getOwnerUuid()) && podId.equals(drone.getPodId())) {
                list.add(drone);
            }
        }
        return list;
    }

    /**
     * Returns one representative lead drone (lowest swarmIndex) per active pod for {@code ownerUuid},
     * ordered deterministically by pod UUID for stable FPV channel switching.
     */
    public static List<CompanionDroneEntity> getOrderedPodLeads(ServerLevel level, UUID ownerUuid) {
        Map<UUID, Set<UUID>> pods = ACTIVE_PODS.get(ownerUuid);
        if (pods == null || pods.isEmpty()) {
            return Collections.emptyList();
        }
        List<UUID> orderedPods = new ArrayList<>(pods.keySet());
        orderedPods.sort(UUID::compareTo);
        List<CompanionDroneEntity> leads = new ArrayList<>(orderedPods.size());
        for (UUID podId : orderedPods) {
            List<CompanionDroneEntity> members = findPodEntities(level, ownerUuid, podId);
            if (members.isEmpty()) {
                continue;
            }
            CompanionDroneEntity best = members.get(0);
            for (CompanionDroneEntity m : members) {
                if (m.getSwarmIndex() < best.getSwarmIndex()) {
                    best = m;
                }
            }
            leads.add(best);
        }
        return leads;
    }

    /**
     * Losslessly recalls an entire drone pod (1 drone, or all 3 micro-drones of a Swarm Pod)
     * into a single CompanionDroneItem preserving chips, order, and durability!
     */
    public static boolean recallPod(ServerLevel level, CompanionDroneEntity representative,
                                    @Nullable ServerPlayer owner, boolean destroyed) {
        return recallPod(level, representative, owner, destroyed, false);
    }

    static boolean recallPod(ServerLevel level, CompanionDroneEntity representative,
                             @Nullable ServerPlayer owner, boolean destroyed, boolean managed) {
        UUID ownerUuid = representative.getOwnerUuid();
        UUID podId = representative.getPodId();
        DroneDefinition def = representative.getDefinition();
        Item droneItem = ModContent.getDroneItemFor(def);
        if (droneItem == null) {
            if (!managed) representative.discard();
            return false;
        }

        // Gather all members of this pod before discarding
        List<CompanionDroneEntity> members = ownerUuid != null && podId != null
                ? new ArrayList<>(findPodEntities(level, ownerUuid, podId))
                : new ArrayList<>();
        if (!members.contains(representative)) {
            members.add(representative);
        }

        // Build lossless ItemStack with chips + order + health-based durability
        // Auto-unload Scavenger cargo into owner inventory / nearby Armory Bench on clean recall
        if (!managed && !destroyed && owner != null && owner.level() == level) {
            int totalUnloaded = 0;
            for (CompanionDroneEntity m : members) {
                totalUnloaded += m.unloadCargo(level, owner, true);
            }
            if (totalUnloaded > 0) {
                com.silenceturrets.util.TacticalNotice.send(owner,
                        com.silenceturrets.util.TacticalNotice.Kind.DONE,
                        net.minecraft.network.chat.Component.translatable("message.silence_turrets.drone_cargo_unloaded", totalUnloaded));
            }
        }
        ItemStack packed = new ItemStack(droneItem);
        if (packed.isDamageableItem()) {
            if (destroyed) {
                packed.setDamageValue(packed.getMaxDamage() - 1);
            } else {
                float avgRatio = 0.0F;
                for (CompanionDroneEntity m : members) {
                    avgRatio += net.minecraft.util.Mth.clamp(m.getHealth() / Math.max(1.0F, m.getMaxHealth()), 0.0F, 1.0F);
                }
                avgRatio /= Math.max(1, members.size());
                int dmg = Math.min(packed.getMaxDamage() - 1, Math.round(packed.getMaxDamage() * (1.0F - avgRatio)));
                packed.setDamageValue(Math.max(0, dmg));
            }
        }
        if (ModContent.DATA_DRONE_LOADOUT != null) {
            DroneLoadoutData loadout = representative.captureLoadout();
            if (loadout.hasAnyData()) {
                packed.set(ModContent.DATA_DRONE_LOADOUT.get(), loadout);
            }
        }

        // Discard all pod members cleanly
        for (CompanionDroneEntity member : members) {
            DronePilotManager.onDroneRecalledOrRemoved(
                    member.getUUID(),
                    owner,
                    destroyed ? DronePilotStatePayload.NOTICE_DRONE_DAMAGED : DronePilotStatePayload.NOTICE_NONE
            );
            level.sendParticles(ParticleTypes.END_ROD, member.getX(), member.getY() + 0.35, member.getZ(),
                    6, 0.2, 0.2, 0.2, 0.03);
            if (ownerUuid != null && podId != null) {
                unregisterDrone(ownerUuid, podId, member.getUUID());
            }
            member.markRecalling();
            member.discard();
        }

        if (podId != null) DroneTransit.retire(level, podId);
        // Deliver packed item safely to owner's inventory (or drop neatly at owner/drone position)
        if (owner != null && owner.isAlive()) {
            if (!owner.getInventory().add(packed) && owner.level() instanceof ServerLevel destination) {
                owner.spawnAtLocation(packed, 0.3F);
            }
            owner.level().playSound(null, owner.blockPosition(),
                    destroyed ? SoundEvents.ITEM_BREAK : SoundEvents.EXPERIENCE_ORB_PICKUP,
                    SoundSource.PLAYERS, 0.7F, destroyed ? 0.85F : 1.35F);
        } else {
            representative.spawnAtLocation(packed, 0.35F);
        }
        return true;
    }

    /**
     * Recalls all active pods owned by {@code owner} (optionally filtered to a specific definition).
     * Returns number of pods recalled.
     */
    public static int recallAllForOwner(ServerPlayer owner, @Nullable ResourceLocation filterDefId) {
        if (!(owner.level() instanceof ServerLevel level)) {
            return 0;
        }
        UUID ownerUuid = owner.getUUID();
        Map<UUID, Set<UUID>> pods = ACTIVE_PODS.get(ownerUuid);
        if (pods == null || pods.isEmpty()) {
            return 0;
        }
        List<UUID> podIds = new ArrayList<>(pods.keySet());
        int recalled = 0;
        for (UUID podId : podIds) {
            List<CompanionDroneEntity> members = findPodEntities(level, ownerUuid, podId);
            if (members.isEmpty()) {
                // A parked or migrating pod can be registered in another world.
                continue;
            }
            CompanionDroneEntity rep = members.get(0);
            if (filterDefId != null && !filterDefId.equals(rep.getDefinition().id())) {
                continue;
            }
            if (recallPod(level, rep, owner, false)) {
                recalled++;
            }
        }
        return recalled;
    }

    /**
     * Server-level leash watchdog run periodically per level:
     * Ensures following drones are NEVER stranded by chunk-border tick throttling, Elytra sprints,
     * Ender Pearls, or /tp commands — warps lagging loaded drones directly to their owner,
     * and transfers complete pods left in a previous dimension.
     */
    public static void tickLevel(ServerLevel level) {
        var requested = TRANSFERS.remove(level);
        boolean periodic = level.getGameTime() % 10L == 0L;
        if (ACTIVE_PODS.isEmpty() || (!periodic && requested == null)) return;
        var playerList = level.getServer().getPlayerList();
        for (Map.Entry<UUID, Map<UUID, Set<UUID>>> ownerEntry : ACTIVE_PODS.entrySet()) {
            ServerPlayer owner = playerList.getPlayer(ownerEntry.getKey());
            if (owner == null || !owner.isAlive()) {
                continue;
            }
            boolean foreign = owner.level() != level;
            if (!periodic && (requested == null || !requested.contains(owner.getUUID()))) continue;
            for (Map.Entry<UUID, Set<UUID>> podEntry : new ArrayList<>(ownerEntry.getValue().entrySet())) {
                if (foreign) {
                    var members = findPodEntities(level, owner.getUUID(), podEntry.getKey());
                    if (members.isEmpty()) continue;
                    if (DronePilotManager.isPodPiloted(podEntry.getKey())) continue;
                    DroneTransit.move(level, owner, members);
                    continue;
                }
                if (DronePilotManager.isPodPiloted(podEntry.getKey())) {
                    continue;
                }
                for (UUID entityId : new ArrayList<>(podEntry.getValue())) {
                    Entity e = level.getEntity(entityId);
                    if (!(e instanceof CompanionDroneEntity drone) || !drone.isAlive()) {
                        continue;
                    }
                    if (drone.getOrder() != DroneOrder.HOLD_POSITION && drone.distanceToSqr(owner) > 22.0 * 22.0
                            && !DroneFormation.escort(level, owner, drone)) {
                        drone.warpSafelyNear(level, owner, drone.getDefinition());
                    }
                }
            }
        }
    }

    /** Keep station-backed holds deployed. Ordinary local drones still pack on logout. */
    public static void onPlayerLeave(ServerPlayer player) {
        DronePilotManager.onPlayerLeaveOrDeath(player);
        if (!(player.level() instanceof ServerLevel level)) return;
        var stations = com.silenceturrets.drone.station.StationNetwork.get(level.getServer());
        for (var lead : getOrderedPodLeads(level, player.getUUID())) {
            var members = findPodEntities(level, player.getUUID(), lead.getPodId());
            if (lead.getOrder() == DroneOrder.HOLD_POSITION && stations.retain(level, lead)) {
                for (var member : members) stations.observe(level, member);
            } else {
                recallPod(level, lead, player, false);
            }
        }
    }
}
