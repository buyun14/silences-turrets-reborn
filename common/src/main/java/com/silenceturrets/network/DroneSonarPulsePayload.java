package com.silenceturrets.network;

import com.silenceturrets.SilenceTurrets;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import com.silenceturrets.client.drone.ClientDronePilotManager;
import java.util.ArrayList;
import java.util.List;

/**
 * S2C Explorer Drone sonar / radar scan pulse carrying AR markers for nearby
 * hostile entities, rare/common ore veins, and tactical POIs.
 */
public record DroneSonarPulsePayload(int durationTicks, List<SonarPing> pings) {
    public static final byte KIND_HOSTILE = 0;
    public static final byte KIND_ORE_RARE = 1;
    public static final byte KIND_ORE_COMMON = 2;
    public static final byte KIND_POI = 3;

    public static final int MAX_PINGS = 64;

    public record SonarPing(double x, double y, double z, byte kind, String label) {
    }

    public static final ResourceLocation CHANNEL_ID = SilenceTurrets.id("drone_sonar_pulse");

    public static DroneSonarPulsePayload decode(FriendlyByteBuf buf) {
        int duration = buf.readVarInt();
        int count = Math.min(MAX_PINGS, Math.max(0, buf.readVarInt()));
        List<SonarPing> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            double x = buf.readDouble();
            double y = buf.readDouble();
            double z = buf.readDouble();
            byte kind = buf.readByte();
            String label = buf.readUtf();
            list.add(new SonarPing(x, y, z, kind, label));
        }
        return new DroneSonarPulsePayload(duration, list);
    }

    public void encode(FriendlyByteBuf buf) {
        var p = this;
        buf.writeVarInt(p.durationTicks);
        int count = Math.min(MAX_PINGS, p.pings.size());
        buf.writeVarInt(count);
        for (int i = 0; i < count; i++) {
            SonarPing ping = p.pings.get(i);
            buf.writeDouble(ping.x);
            buf.writeDouble(ping.y);
            buf.writeDouble(ping.z);
            buf.writeByte(ping.kind);
            buf.writeUtf(ping.label == null ? "" : ping.label);
        }
    }



    public static void handleClient(DroneSonarPulsePayload payload) {
        ClientDronePilotManager.applySonarPulse(payload);
    }
}
