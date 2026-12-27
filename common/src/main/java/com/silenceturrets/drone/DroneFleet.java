package com.silenceturrets.drone;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.platform.Services;
import com.silenceturrets.registry.ModContent;
import io.netty.buffer.ByteBuf;
import java.util.*;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

/** Server-thread only. Never reconstruct an item from a roster entry. */
public final class DroneFleet {
    private DroneFleet() {}
    public static final int OPEN = 0, ALL = -1, RECOVER = -2;
    private record Member(UUID owner, UUID pod, UUID entity) {}
    private record View(long token, List<UUID> ids) {}
    // Only keep locations for active registrations. A missing lookup in a hidden
    // entity section is not evidence of loss. Probe it on explicit requests only.
    private static final Map<Member, GlobalPos> positions = new HashMap<>();
    private static final Map<ServerPlayer, View> menus = new WeakHashMap<>();
    private static final Map<ServerPlayer, List<UUID>> lists = new WeakHashMap<>();
    private static long serial;

    static void clear() {
        positions.clear();
        menus.clear();
        lists.clear();
    }

    public static void track(ServerLevel level, CompanionDroneEntity drone) {
        var key = new Member(drone.getOwnerUuid(), drone.getPodId(), drone.getUUID());
        var last = positions.get(key);
        if (last == null || last.dimension() != level.dimension() || !last.pos().equals(drone.blockPosition()))
            positions.put(key, GlobalPos.of(level.dimension(), drone.blockPosition()));
    }

    static void forget(UUID owner, UUID pod, UUID entity) {
        positions.remove(new Member(owner, pod, entity));
    }

    public record Request(long token, int action, int order) implements CustomPacketPayload {
        public Request(long token, int action) { this(token, action, -1); }
        public static final Type<Request> TYPE = new Type<>(SilenceTurrets.id("fleet_request"));
        public static final StreamCodec<ByteBuf, Request> STREAM = StreamCodec.composite(
                ByteBufCodecs.LONG, Request::token, ByteBufCodecs.VAR_INT, Request::action,
                ByteBufCodecs.VAR_INT, Request::order, Request::new);
        @Override public Type<Request> type() { return TYPE; }
    }

    public record Row(String model, int order, String status, String location) {
        static final StreamCodec<ByteBuf, Row> STREAM = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Row::model, ByteBufCodecs.VAR_INT, Row::order,
                ByteBufCodecs.STRING_UTF8, Row::status, ByteBufCodecs.STRING_UTF8, Row::location, Row::new);
        public Component label(int number) {
            var result = Component.literal("#" + number + " ").append(Component.translatable(model));
            if (order >= 0) result.append(" · ").append(DroneOrder.byId(order).displayName());
            if (!status.isEmpty()) result.append(" · ").append(msg(status));
            return result;
        }
    }

    public record Page(long token, List<Row> rows, String result, int count) implements CustomPacketPayload {
        public static final Type<Page> TYPE = new Type<>(SilenceTurrets.id("fleet_page"));
        public static final StreamCodec<ByteBuf, Page> STREAM = StreamCodec.composite(
                ByteBufCodecs.LONG, Page::token, Row.STREAM.apply(ByteBufCodecs.list()), Page::rows,
                ByteBufCodecs.STRING_UTF8, Page::result, ByteBufCodecs.VAR_INT, Page::count, Page::new);
        @Override public Type<Page> type() { return TYPE; }
    }

    public static Component msg(String key, Object... args) {
        return Component.translatable("fleet.silence_turrets." + key, args);
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("drone")
                .executes(c -> open(c.getSource().getPlayerOrException()))
                .then(Commands.literal("manage").executes(c -> open(c.getSource().getPlayerOrException())))
                .then(Commands.literal("list").executes(c -> list(c.getSource().getPlayerOrException())))
                .then(Commands.literal("recover").executes(c -> command(c.getSource().getPlayerOrException(), RECOVER)))
                .then(Commands.literal("recall")
                        .then(Commands.literal("all").executes(c -> command(c.getSource().getPlayerOrException(), ALL)))
                        .then(Commands.argument("number", IntegerArgumentType.integer(1)).executes(c ->
                                command(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "number"))))));
    }

    private static int open(ServerPlayer player) {
        handle(new Request(0, OPEN), player);
        return 1;
    }

    private static int list(ServerPlayer player) {
        var pods = CompanionDroneManager.pods(player.getUUID());
        lists.put(player, List.copyOf(pods.keySet()));
        player.sendSystemMessage(msg("title", pods.size(), CompanionDroneManager.DEFAULT_MAX_PODS_PER_PLAYER));
        int number = 0;
        for (var entry : pods.entrySet()) {
            var row = inspect(player, entry.getKey(), entry.getValue(), false).row;
            player.sendSystemMessage(Component.empty().append(row.label(++number)).append(" " + row.location));
        }
        return 1;
    }

    private static int command(ServerPlayer player, int action) {
        var result = execute(player, action, lists.getOrDefault(player, List.of()));
        player.sendSystemMessage(msg(result.key, result.count));
        return result.count;
    }

    public static void handle(Request request, ServerPlayer player) {
        var view = menus.remove(player);
        Result result = new Result("hint", 0);
        if (request.order != -1) {
            if (view == null || view.token != request.token) return;
            result = changeOrder(player, view.ids, request.action, request.order);
        } else if (request.action != OPEN) {
            if (view == null || view.token != request.token) return;
            // A delayed "all" or repair click must not affect a newly deployed pod.
            if (request.action < 0 && !view.ids.equals(List.copyOf(CompanionDroneManager.pods(player.getUUID()).keySet())))
                result = new Result("refresh", 0);
            else result = execute(player, request.action, view.ids);
        }
        var pods = CompanionDroneManager.pods(player.getUUID());
        var rows = new ArrayList<Row>();
        pods.forEach((pod, ids) -> rows.add(inspect(player, pod, ids, false).row));
        menus.put(player, new View(++serial, List.copyOf(pods.keySet())));
        Services.PLATFORM.sendToPlayer(player, new Page(serial, rows, result.key, result.count));
    }

    private record Result(String key, int count) {}
    private static Result changeOrder(ServerPlayer p, List<UUID> shown, int number, int orderId) {
        var order = DroneOrder.byId(orderId);
        if (!p.isAlive() || p.isSpectator() || order.id() != orderId || number < 1 || number > shown.size())
            return new Result("denied", 0);
        UUID pod = shown.get(number - 1);
        var ids = CompanionDroneManager.pods(p.getUUID()).get(pod);
        if (ids == null) return new Result("refresh", 0);
        var check = inspect(p, pod, ids, true);
        if (!check.row.status.isEmpty()) return new Result(check.row.status, 0);
        for (var drone : check.members)
            if (drone.getOrder() != order) drone.setOrder(order);
        return new Result("ordered", number);
    }

    private static Result execute(ServerPlayer p, int action, List<UUID> shown) {
        if (!p.isAlive() || p.isSpectator()) return new Result("denied", 0);
        UUID owner = p.getUUID();
        var pods = CompanionDroneManager.pods(owner);
        if (action > 0) {
            if (action > shown.size() || !pods.containsKey(shown.get(action - 1))) return new Result("refresh", 0);
            pods.keySet().retainAll(Set.of(shown.get(action - 1)));
        } else if (action != ALL && action != RECOVER) return new Result("denied", 0);
        int count = 0;
        boolean loading = false;
        String failure = "empty";
        for (var entry : pods.entrySet()) {
            UUID pod = entry.getKey();
            var check = inspect(p, pod, entry.getValue(), true);
            loading |= check.pending;
            if (action == RECOVER) {
                if (!DronePilotManager.isPodPiloted(pod)) {
                    for (UUID id : check.invalid) {
                        CompanionDroneManager.unregisterDrone(owner, pod, id);
                        count++;
                    }
                }
                continue;
            }
            if (!check.row.status.isEmpty()) {
                failure = check.row.status;
                continue;
            }
            if (p.getInventory().getFreeSlot() < 0) {
                failure = "full";
                break;
            }
            var lead = check.members.getFirst();
            if (CompanionDroneManager.recallPod((ServerLevel)lead.level(), lead, p, false, true)) count++;
            else failure = "blocked";
        }
        if (action == RECOVER) return new Result(loading && count == 0 ? "loading" : "fixed", count);
        return new Result(count == 0 ? failure : count == pods.size() ? "done" : "partial", count);
    }

    private record Check(Row row, List<CompanionDroneEntity> members, List<UUID> invalid, boolean pending) {}
    private static Check inspect(ServerPlayer player, UUID pod, Set<UUID> ids, boolean probe) {
        var server = player.level().getServer();
        UUID owner = player.getUUID();
        List<CompanionDroneEntity> members = new ArrayList<>();
        for (var world : server.getAllLevels())
            members.addAll(CompanionDroneManager.findPodEntities(world, owner, pod));
        members.sort(Comparator.comparingInt(CompanionDroneEntity::getSwarmIndex));
        List<UUID> invalid = new ArrayList<>();
        GlobalPos wait = null;
        for (UUID id : ids) {
            if (members.stream().anyMatch(d -> d.getUUID().equals(id))) continue;
            var last = positions.get(new Member(owner, pod, id));
            if (last != null) {
                var world = server.getLevel(last.dimension());
                var chunk = ChunkPos.containing(last.pos());
                if (world == null || !world.areEntitiesActuallyLoadedAndTicking(chunk)) {
                    wait = last;
                    if (probe && world != null)
                        world.getChunkSource().addTicketWithRadius(TicketType.ENDER_PEARL, chunk, 2);
                    continue;
                }
            }
            invalid.add(id);
        }
        var lead = members.isEmpty() ? null : members.getFirst();
        String status = DronePilotManager.isPodPiloted(pod) ? "busy" : wait != null ? "loading"
                : !invalid.isEmpty() ? "stale" : !complete(members, lead) ? "blocked" : "";
        var at = wait != null ? wait : lead == null ? null : GlobalPos.of(lead.level().dimension(), lead.blockPosition());
        String location = at == null ? "" : at.dimension().identifier() + "  " + at.pos().toShortString();
        var row = new Row(lead == null ? "fleet.silence_turrets.unknown" : lead.getDefinition().translationKey(),
                lead == null ? -1 : lead.getOrder().id(), status, location);
        return new Check(row, members, invalid, wait != null);
    }

    private static boolean complete(List<CompanionDroneEntity> members, CompanionDroneEntity lead) {
        if (lead == null || members.size() != lead.getDefinition().swarmCount()
                || ModContent.getDroneItemFor(lead.getDefinition()) == null || ModContent.DATA_DRONE_LOADOUT == null)
            return false;
        for (int i = 0; i < members.size(); i++) {
            var d = members.get(i);
            if (d.level() != lead.level() || d.getDefinition() != lead.getDefinition() || d.getSwarmIndex() != i
                    || d.transitGeneration() != lead.transitGeneration() || d.isPassenger() || d.isVehicle()
                    || DroneTransit.obsolete((ServerLevel)d.level(), d)) return false;
        }
        return true;
    }
}
