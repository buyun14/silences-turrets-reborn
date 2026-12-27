package com.silenceturrets.drone;

import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.network.DronePilotStatePayload;
import com.silenceturrets.registry.ModContent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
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
 *   on dimension change, or on player disconnect so drones are NEVER lost in unloaded chunks!
 */
public final class CompanionDroneManager {
    public static final int DEFAULT_MAX_PODS_PER_PLAYER = 3;

    // ownerUuid -> (podId -> set of entity UUIDs in that pod)
    private static final Map<UUID, Map<UUID, Set<UUID>>> ACTIVE_PODS = new ConcurrentHashMap<>();

    private CompanionDroneManager() {
    }

    public static void clearServer() {
        ACTIVE_PODS.clear();
        DroneFleet.clear();
    }

    static Map<UUID, Set<UUID>> pods(UUID owner) {
        var snapshot = new java.util.TreeMap<UUID, Set<UUID>>();
        ACTIVE_PODS.getOrDefault(owner, Map.of()).forEach((pod, ids) -> snapshot.put(pod, Set.copyOf(ids)));
        return snapshot;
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
            if (e instanceof CompanionDroneEntity drone && drone.isAlive()) {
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
                    avgRatio += Math.clamp(m.getHealth() / Math.max(1.0F, m.getMaxHealth()), 0.0F, 1.0F);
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

        // Deliver packed item safely to owner's inventory (or drop neatly at owner/drone position)
        if (owner != null && owner.isAlive()) {
            if (!owner.getInventory().add(packed)) {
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
                pods.remove(podId);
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
     * and safely recalls drones left in a previous dimension!
     */
    public static void tickLevel(ServerLevel level) {
        if (ACTIVE_PODS.isEmpty() || level.getGameTime() % 10L != 0L) {
            return;
        }
        var playerList = level.getServer().getPlayerList();
        for (Map.Entry<UUID, Map<UUID, Set<UUID>>> ownerEntry : ACTIVE_PODS.entrySet()) {
            ServerPlayer owner = playerList.getPlayer(ownerEntry.getKey());
            if (owner == null || !owner.isAlive()) {
                continue;
            }
            for (Map.Entry<UUID, Set<UUID>> podEntry : new ArrayList<>(ownerEntry.getValue().entrySet())) {
                if (DronePilotManager.isPodPiloted(podEntry.getKey())) {
                    continue;
                }
                for (UUID entityId : new ArrayList<>(podEntry.getValue())) {
                    Entity e = level.getEntity(entityId);
                    if (!(e instanceof CompanionDroneEntity drone) || !drone.isAlive()) {
                        continue;
                    }
                    if (owner.level() != level) {
                        recallPod(level, drone, owner, false);
                        break;
                    }
                    if (drone.getOrder() != DroneOrder.HOLD_POSITION
                            && drone.distanceToSqr(owner) > 22.0 * 22.0) {
                        drone.warpSafelyNear(level, owner, drone.getDefinition());
                    }
                }
            }
        }
    }

    /**
     * Safety hook called on player logout or dimension change so deployed drones return safely
     * to the player's inventory instead of being stranded in unloaded chunks!
     */
    public static void onPlayerLeaveOrDimensionChange(ServerPlayer player) {
        DronePilotManager.onPlayerLeaveOrDeath(player);
        recallAllForOwner(player, null);
    }
}
