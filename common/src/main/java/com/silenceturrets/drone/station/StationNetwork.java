package com.silenceturrets.drone.station;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.drone.DroneOrder;
import com.silenceturrets.drone.CompanionDroneManager;
import com.silenceturrets.drone.DroneDefinitions;
import com.silenceturrets.drone.DroneTransit;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;

/** One server-thread scheduler for all dimensions. Never mutates vanilla /forceload entries. */
public final class StationNetwork extends SavedData {
    private record Hold(UUID id, UUID owner, GlobalPos at, long lastOnline, boolean sortie) {
        static final Codec<Hold> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("id").forGetter(Hold::id),
                UUIDUtil.CODEC.fieldOf("owner").forGetter(Hold::owner),
                GlobalPos.CODEC.fieldOf("at").forGetter(Hold::at),
                Codec.LONG.fieldOf("lastOnline").forGetter(Hold::lastOnline),
                Codec.BOOL.optionalFieldOf("sortie", false).forGetter(Hold::sortie)
        ).apply(i, Hold::new));
    }
    private record Center(ResourceKey<Level> level, ChunkPos chunk) {
        static Center of(GlobalPos p) { return new Center(p.dimension(), new ChunkPos(p.pos())); }
    }
    private static final Codec<StationNetwork> CODEC = RecordCodecBuilder.create(i -> i.group(
            SignalStation.CODEC.listOf().fieldOf("stations").forGetter(n -> List.copyOf(n.nodes.values())),
            Hold.CODEC.listOf().fieldOf("holds").forGetter(n -> List.copyOf(n.holds.values())),
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.INT).optionalFieldOf("maintenance", Map.of())
                    .forGetter(n -> Map.copyOf(n.maintenance))
    ).apply(i, StationNetwork::new));
    private static final TicketType<ChunkPos> TICKET = TicketType.create("silence_turrets:drone_stations_v1",
            Comparator.comparingLong(ChunkPos::toLong), 60);
    private static StationNetwork load(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        return CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
    }

    @Override
    public CompoundTag save(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        return (CompoundTag) CODEC.encodeStart(NbtOps.INSTANCE, this).getOrThrow();
    }

    private final Map<GlobalPos,SignalStation> nodes = new LinkedHashMap<>();
    private final Map<UUID,Hold> holds = new LinkedHashMap<>();
    private final Map<UUID,SignalStation> assigned = new HashMap<>();
    private final Set<UUID> relayed = new HashSet<>();
    private final Map<Center, Integer> tickets = new HashMap<>();
    private final Map<UUID,GlobalPos> pairing = new HashMap<>();
    private StationRules rules;
    private final Retaliation retaliation = new Retaliation();
    public Retaliation retaliation() { return retaliation; }

    private final ShipGuard guard = new ShipGuard();

    public ShipGuard guard() { return guard; }

    private final Map<UUID,Integer> maintenance;
    static final int BACKPACK = 1, CONVERT = 2, DISABLE_RESCUE = 4, FIELD = 8;

    boolean enabled(UUID owner, int flag) { return (maintenance.getOrDefault(owner, 0) & flag) != 0; }

    void option(UUID owner, int flag, boolean on) {
        int mask = maintenance.getOrDefault(owner, 0);
        maintenance.put(owner, on ? mask | flag : mask & ~flag);
        setDirty();
    }

    private StationNetwork(List<SignalStation> stations, List<Hold> saved, Map<UUID,Integer> preferences) {
        maintenance = new HashMap<>(preferences);
        for (var node : stations) {
            nodes.put(node.at, node);
            node.attach(this::setDirty);
        }
        for (var h : saved) holds.put(h.id, h);
    }

    public static StationNetwork get(MinecraftServer server) {
        var data = server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(() -> new StationNetwork(List.of(), List.of(), Map.of()), StationNetwork::load, null), "silence_turrets_drone_stations_v1");
        if (data.rules == null) data.rules = StationRules.load(server);
        return data;
    }

    public StationRules rules() { return rules; }
    public SignalStation at(ServerLevel level, BlockPos pos) {
        return nodes.get(GlobalPos.of(level.dimension(), pos));
    }

    SignalStation place(ServerLevel level, BlockPos pos, UUID owner) {
        var key = GlobalPos.of(level.dimension(), pos.immutable());
        var node = new SignalStation(key, owner, 0, false, Optional.empty(), Map.of(), System.currentTimeMillis(), net.minecraft.world.item.ItemStack.EMPTY);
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

    final FieldRepair repairs = new FieldRepair();

    List<SignalStation> suppliers(MinecraftServer server, UUID owner, GlobalPos at) {
        var result = new ArrayList<SignalStation>();
        boolean gps = satellite(server, owner, at);
        for (var n : nodes.values()) {
            if (!n.running || n.stock.isEmpty() || !authorized(server, n, owner, StationAccess.Right.SUPPLY)) continue;
            var peer = nodes.get(n.peer);
            if (covers(n, at) || gps && n.module || n.linked && peer != null && peer.linked
                    && peer.running && covers(peer, at) && authorized(server, peer, owner, StationAccess.Right.SUPPLY))
                result.add(n);
        }
        return result;
    }

    private boolean authorized(MinecraftServer server, SignalStation n, UUID id, StationAccess.Right right) {
        return n.allows(server, id, StationAccess.Right.SIGNAL) && n.allows(server, id, right)
                && (right != StationAccess.Right.PILOT || n.allows(server, id, StationAccess.Right.VIEW));
    }

    private boolean satellite(MinecraftServer server, UUID user, GlobalPos at) {
        return rules.satelliteLimit() > 0 && UnboundRelay.satellite(server.getLevel(at.dimension()), user, at);
    }

    private boolean terminal(MinecraftServer server, UUID user, GlobalPos at) {
        return nodes.values().stream().anyMatch(n -> n.running && n.module && covers(n, at)
                && authorized(server, n, user, StationAccess.Right.PILOT));
    }

    private boolean orbit(ServerPlayer p, GlobalPos at) {
        var footprint = UnboundRelay.footprint(p, rules);
        return footprint != null && footprint.covers(at);
    }

    public boolean pilotRoute(ServerPlayer p, CompanionDroneEntity drone) {
        if (!serving(drone) || !p.getUUID().equals(drone.getOwnerUuid())) return false;
        var server = ((ServerLevel)drone.level()).getServer();
        var from = GlobalPos.of(p.level().dimension(), p.blockPosition());
        var to = GlobalPos.of(drone.level().dimension(), drone.blockPosition());
        var id = p.getUUID();
        if (route(server, id, from, to, StationAccess.Right.PILOT) || orbit(p, to)) return true;
        boolean down = satellite(server, id, to);
        if (!down && !terminal(server, id, to)) return false;
        // Two ordinary stations must still be explicitly paired.
        return satellite(server, id, from) || (down && terminal(server, id, from))
                || rules.orbitRadius() > 0 && UnboundRelay.terminal(p);
    }

    public void observe(ServerLevel level, CompanionDroneEntity d) {
        if (d.getOwnerUuid() == null || d.getOrder() != DroneOrder.HOLD_POSITION) {
            forget(d.getUUID());
            return;
        }
        var previous = holds.get(d.getUUID());
        if (previous != null && previous.at.dimension() == level.dimension()
                && previous.at.pos().equals(d.blockPosition())) return;
        var at = GlobalPos.of(level.dimension(), d.blockPosition());
        if ((previous == null || !previous.sortie) && nodes.values().stream().noneMatch(n -> covers(n, at))
                && !satellite(level.getServer(), d.getOwnerUuid(), at)
                && !orbit(level.getServer().getPlayerList().getPlayer(d.getOwnerUuid()), at)) {
            forget(d.getUUID());
            return;
        }
        boolean online = level.getServer().getPlayerList().getPlayer(d.getOwnerUuid()) != null;
        holds.put(d.getUUID(), new Hold(d.getUUID(), d.getOwnerUuid(), at,
                online ? System.currentTimeMillis() : previous == null ? 0 : previous.lastOnline, previous != null && previous.sortie));
        setDirty();
    }

    public void forget(UUID id) {
        reports.remove(id);
        assigned.remove(id);
        relayed.remove(id);
        if (holds.remove(id) != null) setDirty();
    }

    public boolean serving(CompanionDroneEntity d) {
        return d.getOrder() == DroneOrder.HOLD_POSITION && (assigned.containsKey(d.getUUID()) || relayed.contains(d.getUUID()));
    }

    public boolean retain(ServerLevel level, CompanionDroneEntity drone) {
        observe(level, drone);
        var h = holds.get(drone.getUUID());
        return h != null && (satellite(level.getServer(), h.owner, h.at) || nodes.values().stream().anyMatch(n -> covers(n, h.at)
                && n.allows(level.getServer(), h.owner, StationAccess.Right.SIGNAL)));
    }

    private record Report(long tick, int count, Component text) {}
    private final Map<UUID, Report> reports = new HashMap<>();

    // Poll only deployed, authorized scouts. Never load additional chunks for a radar contact.
    private void survey(MinecraftServer server, Hold h) {
        if (!h.sortie || rules.scoutRadius() == 0) return;
        var previous = reports.get(h.id);
        long now = server.getTickCount();
        if (previous != null && now - previous.tick < rules.scoutInterval()) return;
        var level = server.getLevel(h.at.dimension());
        var player = server.getPlayerList().getPlayer(h.owner);
        if (player == null || level == null || !(level.getEntity(h.id) instanceof CompanionDroneEntity drone)
                || !pilotRoute(player, drone)) return;
        double radius = rules.scoutRadius();
        var enemies = level.getEntitiesOfClass(LivingEntity.class, drone.getBoundingBox().inflate(radius),
                e -> e instanceof Enemy && e.isAlive() && !e.isInvisibleTo(player)
                        && drone.distanceToSqr(e) <= radius * radius && drone.hasLineOfSight(e));
        var nearest = enemies.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(drone))).orElse(null);
        Component message = nearest == null ? Component.translatable("station.silence_turrets.clear_sky", (int)radius)
                : Component.translatable("station.silence_turrets.contacts", enemies.size(), nearest.getName(),
                        nearest.getBlockX(), nearest.getBlockY(), nearest.getBlockZ());
        reports.put(h.id, new Report(now, enemies.size(), message));
        if (previous == null || (previous.count == 0) != enemies.isEmpty()) player.sendSystemMessage(message);
    }

    boolean readReport(ServerPlayer player) {
        for (var h : holds.values()) {
            if (!h.sortie || !h.owner.equals(player.getUUID())) continue;
            var report = reports.get(h.id);
            var server = ((ServerLevel)player.level()).getServer();
            var level = server.getLevel(h.at.dimension());
            if (report == null || server.getTickCount() - report.tick > rules.scoutInterval() + 20
                    || level == null || !(level.getEntity(h.id) instanceof CompanionDroneEntity drone)
                    || !pilotRoute(player, drone)) return false;
            player.sendSystemMessage(report.text);
            return true;
        }
        return false;
    }

    private record Launch(UUID drone, UUID ship, GlobalPos point, int expires) {}
    private final Map<UUID, Launch> pending = new HashMap<>();

    public boolean dispatch(ServerPlayer player, BlockPos waypoint) {
        var fp = UnboundRelay.footprint(player, rules);
        UUID user = player.getUUID();
        if (fp == null || !player.isAlive() || pending.containsKey(user)
                || holds.values().stream().anyMatch(h -> h.sortie && user.equals(h.owner))) return false;
        var ground = waypoint == null ? BlockPos.containing(fp.x(), 0, fp.z()) : waypoint;
        if (!fp.covers(GlobalPos.of(fp.level().dimension(), ground))) return false;
        if (!fp.level().getWorldBorder().isWithinBounds(ground)) return false;
        var source = (ServerLevel)player.level();
        for (var d : CompanionDroneManager.getOrderedPodLeads(source, user)) {
            if (d.getDefinition() != DroneDefinitions.EXPLORER_UTILITY_DRONE
                    || d.getOrder() == DroneOrder.HOLD_POSITION || DronePilotManager.isPodPiloted(d.getPodId())) continue;
            pending.put(user, new Launch(d.getUUID(), player.getRootVehicle().getUUID(),
                    GlobalPos.of(fp.level().dimension(), ground), source.getServer().getTickCount() + 200));
            return true;
        }
        return false;
    }

    private static boolean reserve(Center center, UUID owner, Set<Center> desired,
                                   Map<UUID,Set<Center>> budgets, StationRules limits) {
        var personal = budgets.computeIfAbsent(owner, k -> new HashSet<>());
        if (!desired.contains(center) && desired.size() >= limits.global()
                || !personal.contains(center) && personal.size() >= limits.perOwner()) return false;
        desired.add(center);
        personal.add(center);
        return true;
    }

    // Revalidate after the async chunk request. Keep the original drone in formation until commit.
    private boolean launch(ServerPlayer p, Launch request, Set<Center> desired,
                           Map<UUID,Set<Center>> budgets, StationRules limits) {
        var fp = UnboundRelay.footprint(p, limits);
        var source = (ServerLevel)p.level();
        if (fp == null || !fp.covers(request.point) || !request.ship.equals(p.getRootVehicle().getUUID())
                || source.getServer().getTickCount() > request.expires
                || !(source.getEntity(request.drone) instanceof CompanionDroneEntity d)) return false;
        var center = Center.of(request.point);
        if (!reserve(center, p.getUUID(), desired, budgets, limits)) return false;
        var target = fp.level();
        if (!target.isPositionEntityTicking(center.chunk.getMiddleBlockPosition(0))) return true;
        var pos = request.point.pos();
        int y = target.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
        var arrival = new BlockPos(pos.getX(), y + 5, pos.getZ());
        if (y <= target.getMinBuildHeight() || !target.isInWorldBounds(arrival)
                || !DroneTransit.dispatch(source, target, p, d, Vec3.atCenterOf(arrival))) return false;
        holds.put(request.drone, new Hold(request.drone, p.getUUID(), GlobalPos.of(target.dimension(), arrival),
                System.currentTimeMillis(), true));
        relayed.add(request.drone);
        p.sendSystemMessage(Component.translatable("station.silence_turrets.scout_arrived",
                target.dimension().location().toString(), pos.getX(), y, pos.getZ(),
                target.getBiome(arrival).unwrapKey().map(k -> k.location().toString()).orElse("?"),
                target.getBlockState(new BlockPos(pos.getX(), y - 1, pos.getZ())).getBlock().getName()));
        pending.remove(p.getUUID());
        return true;
    }

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 == 0) get(server).schedule(server, System.currentTimeMillis());
    }

    void schedule(MinecraftServer server, long now) {
        schedule(server, now, rules);
    }

    void schedule(MinecraftServer server, long now, StationRules limits) {
        retaliation.expire(server);
        guard.expire(server.getTickCount());
        if (pending.isEmpty() && nodes.isEmpty() && tickets.isEmpty() && holds.isEmpty()) return;
        assigned.clear();
        relayed.clear();
        var satelliteCounts = new HashMap<UUID, Integer>();
        var recover = new ArrayList<Hold>();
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
            if (level.isPositionEntityTicking(h.at.pos())
                    && (!(level.getEntity(h.id) instanceof CompanionDroneEntity d)
                    || !h.owner.equals(d.getOwnerUuid()) || d.getOrder() != DroneOrder.HOLD_POSITION)) {
                iterator.remove();
                continue;
            }
            var player = online.getPlayer(h.owner);
            if (player != null) entry.setValue(new Hold(h.id, h.owner, h.at, now, h.sortie));
            if (!rules.awake(h.lastOnline, now, player != null)) continue;
            if (!h.sortie && player != null && player.level() == level && player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(h.at.pos())) < 32 * 32) continue;
            boolean gps = satellite(server, h.owner, h.at);
            boolean orbital = h.sortie && orbit(player, h.at);
            if (h.sortie && player != null && player.isAlive() && !gps && !orbital
                    && nodes.values().stream().noneMatch(n -> n.running && covers(n, h.at)
                        && n.allows(server, h.owner, StationAccess.Right.SIGNAL))) {
                if (reserve(Center.of(h.at), h.owner, desired, budgets, limits)) recover.add(h);
                continue;
            }
            if (orbital || gps && satelliteCounts.getOrDefault(h.owner, 0) < limits.satelliteLimit()) {
                var center = Center.of(h.at);
                if (reserve(center, h.owner, desired, budgets, limits)) {
                    if (gps && !orbital) satelliteCounts.merge(h.owner, 1, Integer::sum);
                    relayed.add(h.id);
                    if (DronePilotManager.isDronePiloted(h.id)) moving.add(center);
                    continue;
                }
            }
            if (!h.sortie && !gps && !orbital && nodes.values().stream().noneMatch(n -> covers(n, h.at))) {
                iterator.remove();
                continue;
            }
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
        for (var h : recover) {
            var level = server.getLevel(h.at.dimension());
            var player = online.getPlayer(h.owner);
            if (player == null || level == null || !(level.getEntity(h.id) instanceof CompanionDroneEntity d)
                    || !h.owner.equals(d.getOwnerUuid()) || d.getDefinition() != DroneDefinitions.EXPLORER_UTILITY_DRONE) continue;
            if (DronePilotManager.isDronePiloted(h.id)) DronePilotManager.disconnect(player, true, 0);
            if (DroneTransit.recover(level, player, d)) {
                forget(h.id);
                player.sendSystemMessage(Component.translatable("station.silence_turrets.scout_return"));
            } else holds.put(h.id, h);
        }
        for (var id : List.copyOf(pending.keySet())) {
            var player = online.getPlayer(id);
            if (player == null || !launch(player, pending.get(id), desired, budgets, limits)) {
                pending.remove(id);
                if (player != null) player.sendSystemMessage(Component.translatable("station.silence_turrets.scout_denied"));
            }
        }
        reports.keySet().retainAll(holds.keySet());
        for (var h : holds.values()) survey(server, h);
        for (var n : nodes.values()) n.energy -= n.cost;
        releaseUnused(server, desired);
        for (var center : desired) {
            var level = server.getLevel(center.level);
            if (level != null) {
                int radius = moving.contains(center) ? 3 : 2;
                var previous = tickets.put(center, radius);
                level.getChunkSource().addRegionTicket(TICKET, center.chunk, radius, center.chunk);
                if (previous != null && previous != radius)
                    level.getChunkSource().removeRegionTicket(TICKET, center.chunk, previous, center.chunk);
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
        for (var id : relayed) desired.add(Center.of(holds.get(id).at));
        return desired;
    }

    private void releaseUnused(MinecraftServer server, Set<Center> desired) {
        tickets.entrySet().removeIf(entry -> {
            var center = entry.getKey();
            if (desired.contains(center)) return false;
            var level = server.getLevel(center.level);
            if (level != null) level.getChunkSource().removeRegionTicket(TICKET, center.chunk, entry.getValue(), center.chunk);
            return true;
        });
    }
}
