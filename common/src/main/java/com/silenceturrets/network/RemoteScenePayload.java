package com.silenceturrets.network;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.drone.ClientDronePilotManager;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record RemoteScenePayload(DronePilotStatePayload state, UUID drone, Identifier dimension,
        Identifier typeId, Identifier model, int sea, int radius, long time, float rain, float thunder,
        DroneSonarPulsePayload radar, byte[] chunk) implements CustomPacketPayload {
    public static final int LIMIT = 900000;
    public static final Type<RemoteScenePayload> TYPE = new Type<>(SilenceTurrets.id("remote_scene"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RemoteScenePayload> STREAM_CODEC = new StreamCodec<>() {
        public RemoteScenePayload decode(RegistryFriendlyByteBuf b) {
            return new RemoteScenePayload(DronePilotStatePayload.STREAM_CODEC.decode(b), b.readUUID(),
                    b.readIdentifier(), b.readIdentifier(), b.readIdentifier(), b.readInt(),
                    b.readUnsignedByte(), b.readLong(), b.readFloat(), b.readFloat(),
                    DroneSonarPulsePayload.STREAM_CODEC.decode(b), b.readByteArray(LIMIT));
        }
        public void encode(RegistryFriendlyByteBuf b, RemoteScenePayload p) {
            DronePilotStatePayload.STREAM_CODEC.encode(b, p.state);
            b.writeUUID(p.drone);
            b.writeIdentifier(p.dimension);
            b.writeIdentifier(p.typeId);
            b.writeIdentifier(p.model);
            b.writeInt(p.sea);
            b.writeByte(p.radius);
            b.writeLong(p.time);
            b.writeFloat(p.rain);
            b.writeFloat(p.thunder);
            DroneSonarPulsePayload.STREAM_CODEC.encode(b, p.radar);
            b.writeByteArray(p.chunk);
        }
    };
    public Type<RemoteScenePayload> type() { return TYPE; }
    public static void handleClient(RemoteScenePayload payload) { ClientDronePilotManager.remote(payload); }
}
