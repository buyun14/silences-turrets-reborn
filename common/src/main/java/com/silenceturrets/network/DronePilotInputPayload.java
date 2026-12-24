package com.silenceturrets.network;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.drone.DronePilotManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * C2S 20Hz continuous flight & aim telemetry packet while piloting a Companion Drone.
 */
public record DronePilotInputPayload(
        int droneEntityId,
        byte forward,
        byte strafe,
        byte vertical,
        float yaw,
        float pitch,
        byte flags, long session, int sequence, byte mode, float roll, long receivedNs
) implements CustomPacketPayload {
    public static final byte HOVER = 8, RECOVERING = 16;
    public static final byte FLAG_PRIMARY = 1;
    public static final byte FLAG_SECONDARY_HOLD = 1 << 1;
    public static final byte FLAG_BOOST = 1 << 2;

    public static final Type<DronePilotInputPayload> TYPE = new Type<>(SilenceTurrets.id("drone_pilot_input_v2"));

    public static final StreamCodec<ByteBuf, DronePilotInputPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public DronePilotInputPayload decode(ByteBuf buf) {
            int entityId = ByteBufCodecs.VAR_INT.decode(buf);
            byte fwd = buf.readByte();
            byte strafe = buf.readByte();
            byte vert = buf.readByte();
            float yaw = buf.readFloat();
            float pitch = buf.readFloat();
            byte flags = buf.readByte();
            return new DronePilotInputPayload(entityId, fwd, strafe, vert, yaw, pitch, flags,
                    buf.readLong(), buf.readInt(), buf.readByte(), buf.readFloat(), System.nanoTime());
        }

        @Override
        public void encode(ByteBuf buf, DronePilotInputPayload p) {
            ByteBufCodecs.VAR_INT.encode(buf, p.droneEntityId);
            buf.writeByte(p.forward);
            buf.writeByte(p.strafe);
            buf.writeByte(p.vertical);
            buf.writeFloat(p.yaw);
            buf.writeFloat(p.pitch);
            buf.writeByte(p.flags).writeLong(p.session).writeInt(p.sequence).writeByte(p.mode).writeFloat(p.roll);
        }
    };

    public boolean primaryFire() {
        return (flags & FLAG_PRIMARY) != 0;
    }

    public boolean secondaryHold() {
        return (flags & FLAG_SECONDARY_HOLD) != 0;
    }

    public boolean boost() {
        return (flags & FLAG_BOOST) != 0;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleServer(DronePilotInputPayload payload, ServerPlayer player) {
        DronePilotManager.handleInput(player, payload);
    }
}
