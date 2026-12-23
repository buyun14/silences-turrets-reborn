package com.silenceturrets.network;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.drone.ClientDronePilotManager;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C Explorer Drone sonar / radar scan pulse carrying AR markers for nearby
 * hostile entities, rare/common ore veins, and tactical POIs.
 */
public record DroneSonarPulsePayload(int durationTicks, List<SonarPing> pings) implements CustomPacketPayload {
    public static final byte KIND_HOSTILE = 0;
    public static final byte KIND_ORE_RARE = 1;
    public static final byte KIND_ORE_COMMON = 2;
    public static final byte KIND_POI = 3;

    public static final int MAX_PINGS = 64;

    public record SonarPing(double x, double y, double z, byte kind, String label) {
    }

    public static final Type<DroneSonarPulsePayload> TYPE = new Type<>(SilenceTurrets.id("drone_sonar_pulse"));

    public static final StreamCodec<ByteBuf, DroneSonarPulsePayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public DroneSonarPulsePayload decode(ByteBuf buf) {
            int duration = ByteBufCodecs.VAR_INT.decode(buf);
            int count = Math.min(MAX_PINGS, Math.max(0, ByteBufCodecs.VAR_INT.decode(buf)));
            List<SonarPing> list = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                double x = buf.readDouble();
                double y = buf.readDouble();
                double z = buf.readDouble();
                byte kind = buf.readByte();
                String label = ByteBufCodecs.STRING_UTF8.decode(buf);
                list.add(new SonarPing(x, y, z, kind, label));
            }
            return new DroneSonarPulsePayload(duration, list);
        }

        @Override
        public void encode(ByteBuf buf, DroneSonarPulsePayload p) {
            ByteBufCodecs.VAR_INT.encode(buf, p.durationTicks);
            int count = Math.min(MAX_PINGS, p.pings.size());
            ByteBufCodecs.VAR_INT.encode(buf, count);
            for (int i = 0; i < count; i++) {
                SonarPing ping = p.pings.get(i);
                buf.writeDouble(ping.x);
                buf.writeDouble(ping.y);
                buf.writeDouble(ping.z);
                buf.writeByte(ping.kind);
                ByteBufCodecs.STRING_UTF8.encode(buf, ping.label == null ? "" : ping.label);
            }
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleClient(DroneSonarPulsePayload payload) {
        ClientDronePilotManager.applySonarPulse(payload);
    }
}
