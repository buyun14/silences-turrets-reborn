package com.silenceturrets.network;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.drone.ClientDronePilotManager;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record RemoteScenePayload(DronePilotStatePayload state, UUID drone, ResourceLocation dimension,
        ResourceLocation typeId, ResourceLocation model, int sea, int radius, long time, float rain, float thunder,
        DroneSonarPulsePayload radar, byte[] chunk) {
    public static final int LIMIT = 900000;
    public static final ResourceLocation CHANNEL_ID = SilenceTurrets.id("remote_scene");

    public static RemoteScenePayload decode(FriendlyByteBuf b) {
        return new RemoteScenePayload(DronePilotStatePayload.decode(b), b.readUUID(),
                b.readResourceLocation(), b.readResourceLocation(), b.readResourceLocation(), b.readInt(),
                b.readUnsignedByte(), b.readLong(), b.readFloat(), b.readFloat(),
                DroneSonarPulsePayload.decode(b), b.readByteArray(LIMIT));
    }
    public void encode(FriendlyByteBuf b) {
        var p = this;
        p.state.encode(b);
        b.writeUUID(p.drone);
        b.writeResourceLocation(p.dimension);
        b.writeResourceLocation(p.typeId);
        b.writeResourceLocation(p.model);
        b.writeInt(p.sea);
        b.writeByte(p.radius);
        b.writeLong(p.time);
        b.writeFloat(p.rain);
        b.writeFloat(p.thunder);
        p.radar.encode(b);
        b.writeByteArray(p.chunk);
    }
    public static void handleClient(RemoteScenePayload payload) { ClientDronePilotManager.remote(payload); }
}
