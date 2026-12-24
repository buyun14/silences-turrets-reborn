package com.silenceturrets.drone;

import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.drone.item.DroneControllerItem;
import com.silenceturrets.drone.station.StationAccess.Right;
import com.silenceturrets.drone.station.StationNetwork;
import com.silenceturrets.network.DronePilotStatePayload;
import com.silenceturrets.network.RemoteScenePayload;
import com.silenceturrets.network.DroneSonarPulsePayload;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import com.silenceturrets.platform.Services;
import io.netty.buffer.Unpooled;
import java.util.*;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;

public final class RemoteFeed {
    private record Stamp(long time, int hash) {}
    private final Map<ChunkPos, Stamp> sent = new HashMap<>();
    private long next, nextRadar;
    private static final DroneSonarPulsePayload NO_SCAN = new DroneSonarPulsePayload(0, List.of());

    private DroneSonarPulsePayload scan(ServerLevel level, ServerPlayer p, CompanionDroneEntity d, int radius) {
        if (level.getGameTime() < nextRadar) return NO_SCAN;
        nextRadar = level.getGameTime() + 4;
        var contacts = new ArrayList<DroneSonarPulsePayload.SonarPing>();
        var targets = level.getEntitiesOfClass(LivingEntity.class, d.getBoundingBox().inflate(radius),
                e -> e != d && e.isAlive() && !e.isSpectator() && !e.isInvisibleTo(p));
        targets.sort(Comparator.comparingDouble(e -> d.distanceToSqr(e)));
        for (int i = 0; i < Math.min(24, targets.size()); i++) {
            var e = targets.get(i);
            if (!d.hasLineOfSight(e)) continue;
            var name = e.getName().getString();
            contacts.add(new DroneSonarPulsePayload.SonarPing(e.getX(), e.getY(.5), e.getZ(),
                    e instanceof Enemy ? DroneSonarPulsePayload.KIND_HOSTILE : DroneSonarPulsePayload.KIND_POI,
                    name.substring(0, Math.min(48, name.length()))));
        }
        return new DroneSonarPulsePayload(8, contacts);
    }
    private static final byte[] EMPTY = new byte[0];

    static boolean required(ServerPlayer p, CompanionDroneEntity d) {
        return p.level() != d.level() || d.getOrder() == DroneOrder.HOLD_POSITION && p.distanceToSqr(d) > 48 * 48;
    }

    static boolean linked(ServerPlayer p, CompanionDroneEntity d) {
        if (d.getOrder() != DroneOrder.HOLD_POSITION) return false;
        var server = ((ServerLevel)d.level()).getServer();
        var net = StationNetwork.get(server);
        var from = GlobalPos.of(p.level().dimension(), p.blockPosition());
        var to = GlobalPos.of(d.level().dimension(), d.blockPosition());
        return net.serving(d) && net.route(server, p.getUUID(), from, to, Right.PILOT);
    }

    static List<CompanionDroneEntity> channels(ServerLevel local, ServerPlayer p) {
        var list = new ArrayList<CompanionDroneEntity>();
        for (var level : local.getServer().getAllLevels()) {
            for (var d : CompanionDroneManager.getOrderedPodLeads(level, p.getUUID())) {
                if (level == local || linked(p, d)) list.add(d);
            }
        }
        list.sort(Comparator.comparing(d -> d.level() != local));
        return list;
    }

    public static CompanionDroneEntity resolve(ServerPlayer p, DronePilotManager.PilotSession s) {
        if (p.level() != s.origin || !p.isAlive() || !p.getUUID().equals(s.playerUuid)
                || !(s.target.getEntity(s.droneUuid) instanceof CompanionDroneEntity d)
                || !d.isAlive() || !p.getUUID().equals(d.getOwnerUuid()) || !s.podUuid.equals(d.getPodId())) return null;
        if (s.feed != null && (!DroneControllerItem.hasControllerInInventory(p) || !linked(p, d))) return null;
        return d;
    }

    void send(ServerPlayer p, CompanionDroneEntity d, ServerLevel level, DronePilotStatePayload state) {
        var rules = StationNetwork.get(level.getServer()).rules();
        var data = EMPTY;
        if (level.getGameTime() >= next) {
            next = level.getGameTime() + rules.sceneInterval();
            data = sample(level, d.chunkPosition(), rules.sceneRadius(), rules.sceneRefresh());
            next = Math.max(next, level.getGameTime() + (long)Math.ceil(20.0 * data.length / (1024 * rules.sceneKiB())));
        }
        Services.PLATFORM.sendToPlayer(p, new RemoteScenePayload(state, d.getUUID(), level.dimension().identifier(),
                level.dimensionTypeRegistration().unwrapKey().orElseThrow().identifier(), d.getDefinition().id(),
                level.getSeaLevel(), rules.sceneRadius(), level.getGameTime(), level.getRainLevel(1),
                level.getThunderLevel(1), scan(level, p, d, rules.sceneRadius() * 16), data));
    }

    // No synchronous generation. Prioritize unseen near chunks and refresh the oldest snapshots afterwards.
    private byte[] sample(ServerLevel level, ChunkPos center, int radius, int refresh) {
        long now = level.getGameTime();
        sent.keySet().removeIf(c -> c.getChessboardDistance(center) > radius);
        ChunkPos best = null;
        long score = Long.MAX_VALUE;
        for (int i = -radius; i <= radius; i++) for (int j = -radius; j <= radius; j++) {
            var c = new ChunkPos(center.x()+i, center.z()+j);
            Stamp old = sent.get(c);
            if (old != null && now - old.time < refresh) continue;
            long priority = old == null ? -100 + i*i+j*j : old.time;
            if (priority < score && level.getChunkSource().getChunkNow(c.x(), c.z()) != null) {
                score = priority;
                best = c;
            }
        }
        if (best == null) return EMPTY;
        var chunk = level.getChunkSource().getChunkNow(best.x(), best.z());
        var packet = new ClientboundLevelChunkWithLightPacket(chunk, level.getLightEngine(), null, null);
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
        try {
            ClientboundLevelChunkWithLightPacket.STREAM_CODEC.encode(buf, packet);
            int hash = buf.hashCode();
            var previous = sent.put(best, new Stamp(now, hash));
            if (buf.readableBytes() > RemoteScenePayload.LIMIT || previous != null && previous.hash == hash) return EMPTY;
            var bytes = new byte[buf.readableBytes()];
            buf.readBytes(bytes);
            return bytes;
        } finally { buf.release(); }
    }
}
