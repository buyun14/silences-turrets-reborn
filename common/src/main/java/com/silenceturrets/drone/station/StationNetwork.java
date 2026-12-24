package com.silenceturrets.drone.station;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.drone.DroneOrder;
import com.silenceturrets.drone.DronePilotManager;
import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.registry.ModContent;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** One server-thread scheduler for all dimensions. Never mutates vanilla /forceload entries. */
public final class StationNetwork extends SavedData {
    private record Hold(UUID id, UUID owner, GlobalPos at, long lastOnline) {
        static final Codec<Hold> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("id").forGetter(Hold::id),
                UUIDUtil.CODEC.fieldOf("owner").forGetter(Hold::owner),
                GlobalPos.CODEC.fieldOf("at").forGetter(Hold::at),
                Codec.LONG.fieldOf("lastOnline").forGetter(Hold::lastOnline)
        ).apply(i, Hold::new));
    }
    private record Center(ResourceKey<Level> level, ChunkPos chunk) {
        static Center of(GlobalPos p) { return new Center(p.dimension(), ChunkPos.containing(p.pos())); }
    }
    private static final Codec<StationNetwork> CODEC = RecordCodecBuilder.create(i -> i.group(
            SignalStation.CODEC.listOf().fieldOf("stations").forGetter(n -> List.copyOf(n.nodes.values())),
            Hold.CODEC.listOf().fieldOf("holds").forGetter(n -> List.copyOf(n.holds.values()))
    ).apply(i, StationNetwork::new));
    private static final SavedDataType<StationNetwork> TYPE = new SavedDataType<>(
            SilenceTurrets.id("drone_stations_v1"), () -> new StationNetwork(List.of(), List.of()), CODEC, null);

    public static TicketType ticket() {
        return new TicketType(60, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION | TicketType.FLAG_KEEP_DIMENSION_ACTIVE);
    }

    private final Map<GlobalPos,SignalStation> nodes = new LinkedHashMap<>();
    private final Map<UUID,Hold> holds = new LinkedHashMap<>();
    private final Map<UUID,SignalStation> assigned = new HashMap<>();
    private final Map<Center, Integer> tickets = new HashMap<>();
    private final Map<UUID,GlobalPos> pairing = new HashMap<>();
    private StationRules rules;

    private StationNetwork(List<SignalStation> stations, List<Hold> saved) {
        for (var node : stations) {
            nodes.put(node.at, node);
            node.attach(this::setDirty);
        }
        for (var h : saved) holds.put(h.id, h);
    }

    public static StationNetwork get(MinecraftServer server) {
        var data = server.overworld().getDataStorage().computeIfAbsent(TYPE);
        if (data.rules == null) data.rules = StationRules.load(server);
        return data;
    }

    public StationRules rules() { return rules; }
    public SignalStation at(ServerLevel level, BlockPos pos) {
        return nodes.get(GlobalPos.of(level.dimension(), pos));
    }

    SignalStation place(ServerLevel level, BlockPos pos, UUID owner) {
        var key = GlobalPos.of(level.dimension(), pos.immutable());
        var node = new SignalStation(key, owner, 0, false, Optional.empty(), Map.of(), System.currentTimeMillis());
        node.attach(this::setDirty);
        nodes.put(key, node);
        setDirty();
        return node;
    }

    SignalStation remove(ServerLevel level, BlockPos pos) {
        GlobalPos key = GlobalPos.of(level.dimension(), pos);
        var old = nodes.remove(key);
        if (old != null) {
            unlink(old);
            assigned.values().removeIf(n -> n == old);
            pairing.values().removeIf(key::equals);
            releaseUnused(level.getServer(), requested());
            setDirty();
        }
        return old;
    }

    void unlink(SignalStation node) {
        var other = nodes.get(node.peer);
        if (other != null && node.at.equals(other.peer)) {
            other.peer = null;
            other.linked = false;
        }
        node.peer = null;
        node.linked = false;
        setDirty();
    }

    String pair(MinecraftServer server, UUID user, SignalStation node) {
        if (!node.module || !node.allows(server, user, StationAccess.Right.MANAGE)) return "denied";
        var first = nodes.get(pairing.remove(user));
        if (first == null) {
            pairing.put(user, node.at);
            return "selected";
        }
        if (!first.module || first.at.dimension() == node.at.dimension()
                || !first.allows(server, user, StationAccess.Right.MANAGE)) return "denied";
        unlink(first);
        unlink(node);
        first.peer = node.at;
        node.peer = first.at;
        setDirty();
        return "paired";
    }

    boolean covers(SignalStation n, GlobalPos at) {
        return n.at.dimension() == at.dimension() && n.at.pos().distSqr(at.pos()) <= (double)rules.range() * rules.range();
    }

    public boolean route(MinecraftServer server, UUID user, GlobalPos from, GlobalPos to, StationAccess.Right right) {
        for (var node : nodes.values()) {
            if (!node.running || !covers(node, from) || !authorized(server, node, user, right)) continue;
            if (covers(node, to)) return true;
            var peer = nodes.get(node.peer);
            if (node.linked && peer != null && peer.running && peer.linked && covers(peer, to)
                    && authorized(server, peer, user, right)) return true;
        }
        return false;
    }

    private boolean authorized(MinecraftServer server, SignalStation n, UUID id, StationAccess.Right right) {
        return n.allows(server, id, StationAccess.Right.SIGNAL) && n.allows(server, id, right)
                && (right != StationAccess.Right.PILOT || n.allows(server, id, StationAccess.Right.VIEW));
    }

    public void observe(ServerLevel level, CompanionDroneEntity d) {
        if (d.getOwnerUuid() == null || d.getOrder() != DroneOrder.HOLD_POSITION || nodes.isEmpty()) {
            forget(d.getUUID());
            return;
        }
        var previous = holds.get(d.getUUID());
        if (previous != null && previous.at.dimension() == level.dimension()
                && previous.at.pos().equals(d.blockPosition())) return;
        var at = GlobalPos.of(level.dimension(), d.blockPosition());
        if (nodes.values().stream().noneMatch(n -> covers(n, at))) {
            forget(d.getUUID());
            return;
        }
        boolean online = level.getServer().getPlayerList().getPlayer(d.getOwnerUuid()) != null;
        holds.put(d.getUUID(), new Hold(d.getUUID(), d.getOwnerUuid(), at,
                online ? System.currentTimeMillis() : previous == null ? 0 : previous.lastOnline));
        setDirty();
    }

    public void forget(UUID id) {
        assigned.remove(id);
        if (holds.remove(id) != null) setDirty();
    }

    public boolean serving(CompanionDroneEntity d) {
        return d.getOrder() == DroneOrder.HOLD_POSITION && assigned.containsKey(d.getUUID());
    }

    public boolean retain(ServerLevel level, CompanionDroneEntity drone) {
        observe(level, drone);
        var h = holds.get(drone.getUUID());
        return h != null && nodes.values().stream().anyMatch(n -> covers(n, h.at)
                && n.allows(level.getServer(), h.owner, StationAccess.Right.SIGNAL));
    }

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 == 0) get(server).schedule(server, System.currentTimeMillis());
    }

    void schedule(MinecraftServer server, long now) {
        schedule(server, now, rules);
    }

    void schedule(MinecraftServer server, long now, StationRules limits) {
        if (nodes.isEmpty() && tickets.isEmpty() && holds.isEmpty()) return;
        assigned.clear();
        var desired = new HashSet<Center>();
        var moving = new HashSet<Center>();
        var budgets = new HashMap<UUID,Set<Center>>();
        var online = server.getPlayerList();
        for (var n : List.copyOf(nodes.values())) {
            n.running = n.linked = n.limited = false;
            n.cost = n.drones = n.chunks = 0;
            var level = server.getLevel(n.at.dimension());
            if (level == null) continue;
            if (level.hasChunkAt(n.at.pos()) && !level.getBlockState(n.at.pos()).is(ModContent.DRONE_STATION.get())) {
                remove(level, n.at.pos());
                continue;
            }
            boolean present = online.getPlayer(n.owner) != null;
            if (present) n.lastOnline = now;
            if (!rules.awake(n.lastOnline, now, present) || n.energy < rules.idle()) continue;
            n.running = true;
            n.cost = rules.idle();
        }
        for (var n : nodes.values()) {
            var other = nodes.get(n.peer);
            if (!n.running || n.linked || !n.module || other == null || !other.module || !other.running
                    || !n.at.equals(other.peer) || n.energy - n.cost < rules.relay()
                    || other.energy - other.cost < rules.relay()) continue;
            n.linked = other.linked = true;
            n.cost += rules.relay();
            other.cost += rules.relay();
        }
        var iterator = holds.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            Hold h = entry.getValue();
            var level = server.getLevel(h.at.dimension());
            if (level == null) continue;
            if (nodes.isEmpty() || (level.areEntitiesActuallyLoadedAndTicking(ChunkPos.containing(h.at.pos()))
                    && (!(level.getEntity(h.id) instanceof CompanionDroneEntity d)
                    || !h.owner.equals(d.getOwnerUuid()) || d.getOrder() != DroneOrder.HOLD_POSITION))) {
                iterator.remove();
                continue;
            }
            var player = online.getPlayer(h.owner);
            if (player != null) entry.setValue(new Hold(h.id, h.owner, h.at, now));
            if (!rules.awake(h.lastOnline, now, player != null)) continue;
            if (player != null && player.level() == level && player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(h.at.pos())) < 32 * 32) continue;
            for (var n : nodes.values()) {
                if (!n.running || !covers(n, h.at) || !n.allows(server, h.owner, StationAccess.Right.SIGNAL)) continue;
                var ownerBudget = budgets.computeIfAbsent(n.owner, k -> new HashSet<>());
                Set<Center> need = new HashSet<>();
                need.add(Center.of(n.at));
                need.add(Center.of(h.at));
                long extra = need.stream().filter(c -> !desired.contains(c)).count();
                long personal = need.stream().filter(c -> !ownerBudget.contains(c)).count();
                if (desired.size() + extra > limits.global() || ownerBudget.size() + personal > limits.perOwner()) {
                    n.limited = true;
                    continue;
                }
                long price = rules.drone() + extra * rules.chunk();
                if (n.energy - n.cost < price) continue;
                n.cost += (int)price;
                n.drones++;
                n.chunks += (int)extra;
                ownerBudget.addAll(need);
                desired.addAll(need);
                assigned.put(h.id, n);
                if (DronePilotManager.isDronePiloted(h.id)) moving.add(Center.of(h.at));
                break;
            }
        }
        for (var n : nodes.values()) n.energy -= n.cost;
        releaseUnused(server, desired);
        for (var center : desired) {
            var level = server.getLevel(center.level);
            if (level != null) {
                int radius = moving.contains(center) ? 3 : 2;
                var previous = tickets.put(center, radius);
                level.getChunkSource().addTicketWithRadius(ModContent.DRONE_TICKET.get(), center.chunk, radius);
                if (previous != null && previous != radius)
                    level.getChunkSource().removeTicketWithRadius(ModContent.DRONE_TICKET.get(), center.chunk, previous);
            }
        }
        setDirty();
    }

    private Set<Center> requested() {
        Set<Center> desired = new HashSet<>();
        assigned.forEach((id, node) -> {
            desired.add(Center.of(node.at));
            desired.add(Center.of(holds.get(id).at));
        });
        return desired;
    }

    private void releaseUnused(MinecraftServer server, Set<Center> desired) {
        tickets.entrySet().removeIf(entry -> {
            var center = entry.getKey();
            if (desired.contains(center)) return false;
            var level = server.getLevel(center.level);
            if (level != null) level.getChunkSource().removeTicketWithRadius(ModContent.DRONE_TICKET.get(), center.chunk, entry.getValue());
            return true;
        });
    }
}
