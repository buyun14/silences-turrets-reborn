package com.silenceturrets.client.drone;

import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.network.RemoteScenePayload;
import com.silenceturrets.registry.ModContent;
import io.netty.buffer.Unpooled;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.chunk.DataLayer;

// Only redirect terrain extraction and the lens. Vanilla packets and player physics stay in mc.level.
final class RemoteScene {
    final ClientLevel level;
    final CompanionDroneEntity camera;
    final long session;
    final ClientLevel origin;
    private final Set<ChunkPos> loaded = new HashSet<>();
    private long last;
    private long lastRadar;
    private com.silenceturrets.network.DroneSonarPulsePayload radar;

    List<com.silenceturrets.network.DroneSonarPulsePayload.SonarPing> contacts() {
        return radar != null && System.nanoTime() - lastRadar < 600_000_000L ? radar.pings() : List.of();
    }

    RemoteScene(Minecraft mc, RemoteScenePayload p) {
        origin = mc.level;
        session = p.state().flight().session();
        var type = origin.registryAccess().lookupOrThrow(Registries.DIMENSION_TYPE).getOrThrow(
                ResourceKey.create(Registries.DIMENSION_TYPE, p.typeId()));
        level = new ClientLevel(mc.getConnection(), new ClientLevel.ClientLevelData(origin.getDifficulty(), false, false),
                ResourceKey.create(Registries.DIMENSION, p.dimension()), type, p.radius(), p.radius(),
                mc::getProfiler, mc.levelRenderer, false, 0L);
        camera = new CompanionDroneEntity(ModContent.COMPANION_DRONE_ENTITY.get(), level);
        camera.setUUID(p.drone());
        camera.setId(p.state().droneEntityId());
        camera.setRemoteDefinition(p.model().toString());
        mc.levelRenderer.setLevel(level);
    }

    void close(Minecraft mc) {
        loaded.forEach(level.getChunkSource()::drop);
        loaded.clear();
        if (origin == mc.level) {
            mc.levelRenderer.setLevel(origin);
        }
    }

    boolean expired(Minecraft mc) {
        return origin != mc.level || System.nanoTime() - last > 3_000_000_000L;
    }

    void apply(RemoteScenePayload p) {
        last = System.nanoTime();
        if (p.radar().durationTicks() > 0) {
            radar = p.radar();
            lastRadar = last;
        }
        level.setDayTime(p.time());
        level.setRainLevel(p.rain());
        level.setThunderLevel(p.thunder());
        var flight = p.state().flight();
        camera.setPos(flight.position());
        camera.setOldPosAndRot();
        camera.setDeltaMovement(flight.velocity());
        var center = camera.chunkPosition();
        var cache = level.getChunkSource();
        loaded.removeIf(c -> {
            if (c.getChessboardDistance(center) <= p.radius()) return false;
            cache.drop(c);
            level.getLightEngine().setLightEnabled(c, false);
            for (int y = level.getMinSection(); y <= level.getMaxSection() - 1; y++)
                level.getLightEngine().updateSectionStatus(SectionPos.of(c, y), true);
            return true;
        });
        cache.updateViewCenter(center.x, center.z);
        if (p.chunk().length > 0) {
            var buf = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(p.chunk()), level.registryAccess());
            try { install(ClientboundLevelChunkWithLightPacket.STREAM_CODEC.decode(buf)); }
            finally { buf.release(); }
        }
        level.getLightEngine().runLightUpdates();
    }

    private void install(ClientboundLevelChunkWithLightPacket packet) {
        int x = packet.getX(), z = packet.getZ();
        var chunk = level.getChunkSource().replaceWithPacketData(x, z, packet.getChunkData().getReadBuffer(),
                packet.getChunkData().getHeightmaps(), packet.getChunkData().getBlockEntitiesTagsConsumer(x, z));
        if (chunk == null) return;
        loaded.add(chunk.getPos());
        var light = packet.getLightData();
        layer(x, z, LightLayer.SKY, light.getSkyYMask(), light.getEmptySkyYMask(), light.getSkyUpdates());
        layer(x, z, LightLayer.BLOCK, light.getBlockYMask(), light.getEmptyBlockYMask(), light.getBlockUpdates());
        level.getLightEngine().setLightEnabled(chunk.getPos(), true);
        var sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++)
            level.getLightEngine().updateSectionStatus(SectionPos.of(chunk.getPos(), level.getSectionYFromSectionIndex(i)),
                    sections[i].hasOnlyAir());
        for (int y = level.getMinSection(); y < level.getMaxSection(); y++) level.setSectionDirtyWithNeighbors(x, y, z);
    }

    private void layer(int x, int z, LightLayer layer, BitSet full, BitSet empty, List<byte[]> updates) {
        var engine = level.getLightEngine();
        var it = updates.iterator();
        for (int i = 0; i < engine.getLightSectionCount(); i++) {
            if (full.get(i) || empty.get(i)) engine.queueSectionData(layer,
                    SectionPos.of(x, engine.getMinLightSection() + i, z), full.get(i) ? new DataLayer(it.next()) : new DataLayer());
        }
    }
}
