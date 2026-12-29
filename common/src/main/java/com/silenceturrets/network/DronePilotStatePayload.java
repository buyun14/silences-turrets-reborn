package com.silenceturrets.network;

import com.silenceturrets.SilenceTurrets;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import com.silenceturrets.client.drone.ClientDronePilotManager;

/**
 * S2C FPV link state and telemetry snapshot keeping client camera & HUD synchronized
 * (including Phase 2 cargo bay, remote mining progress/tier, and special ability cooldown).
 */
public record DronePilotStatePayload(
        boolean active,
        int droneEntityId,
        int channelIndex,
        int channelCount,
        float signalRatio,
        float maxSignalRange,
        int outOfRangeTicks,
        int bodyDangerTicks,
        boolean nightVision,
        float secondaryCooldownRatio,
        int noticeCode,
        int cargoUsedSlots,
        int cargoMaxSlots,
        int cargoItemCount,
        float miningProgress,
        int miningTier,
        float specialCooldownRatio,
        FlightSnapshot flight
) {
    public static final int NOTICE_SHIP_HIT = 7, NOTICE_HELM = 8;
    public static final int NOTICE_NONE = 0;
    public static final int NOTICE_CONNECTED = 1;
    public static final int NOTICE_PARKED = 2;
    public static final int NOTICE_RETURNING = 3;
    public static final int NOTICE_SIGNAL_LOST = 4;
    public static final int NOTICE_BODY_DANGER = 5;
    public static final int NOTICE_DRONE_DAMAGED = 6;

    public static final ResourceLocation CHANNEL_ID = SilenceTurrets.id("drone_pilot_state_v2");

    public static DronePilotStatePayload decode(FriendlyByteBuf buf) {
        boolean active = buf.readBoolean();
        int entityId = buf.readVarInt();
        int chIdx = buf.readVarInt();
        int chCnt = buf.readVarInt();
        float sigRatio = buf.readFloat();
        float maxRange = buf.readFloat();
        int oorTicks = buf.readVarInt();
        int dangerTicks = buf.readVarInt();
        boolean nv = buf.readBoolean();
        float secCd = buf.readFloat();
        int notice = buf.readVarInt();
        int cargoUsed = buf.readVarInt();
        int cargoMax = buf.readVarInt();
        int cargoItems = buf.readVarInt();
        float mineProg = buf.readFloat();
        int mineTier = buf.readVarInt();
        float specCd = buf.readFloat();
        return new DronePilotStatePayload(active, entityId, chIdx, chCnt, sigRatio, maxRange,
                oorTicks, dangerTicks, nv, secCd, notice,
                cargoUsed, cargoMax, cargoItems, mineProg, mineTier, specCd, active ? FlightSnapshot.read(buf) : null);
    }

    public void encode(FriendlyByteBuf buf) {
        var p = this;
        buf.writeBoolean(p.active);
        buf.writeVarInt(p.droneEntityId);
        buf.writeVarInt(p.channelIndex);
        buf.writeVarInt(p.channelCount);
        buf.writeFloat(p.signalRatio);
        buf.writeFloat(p.maxSignalRange);
        buf.writeVarInt(p.outOfRangeTicks);
        buf.writeVarInt(p.bodyDangerTicks);
        buf.writeBoolean(p.nightVision);
        buf.writeFloat(p.secondaryCooldownRatio);
        buf.writeVarInt(p.noticeCode);
        buf.writeVarInt(p.cargoUsedSlots);
        buf.writeVarInt(p.cargoMaxSlots);
        buf.writeVarInt(p.cargoItemCount);
        buf.writeFloat(p.miningProgress);
        buf.writeVarInt(p.miningTier);
        buf.writeFloat(p.specialCooldownRatio);
        if (active) flight.write(buf);
    }


    public static DronePilotStatePayload inactive(int noticeCode) {
        return new DronePilotStatePayload(false, -1, 0, 0, 0.0F, 0.0F, 0, 0, false, 0.0F, noticeCode,
                0, 0, 0, 0.0F, 0, 0.0F, null);
    }


    public static void handleClient(DronePilotStatePayload payload) {
        ClientDronePilotManager.applyServerState(payload);
    }
}
