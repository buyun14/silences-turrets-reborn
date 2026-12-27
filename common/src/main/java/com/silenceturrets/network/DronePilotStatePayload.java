package com.silenceturrets.network;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.drone.ClientDronePilotManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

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
) implements CustomPacketPayload {
    public static final int NOTICE_NONE = 0;
    public static final int NOTICE_CONNECTED = 1;
    public static final int NOTICE_PARKED = 2;
    public static final int NOTICE_RETURNING = 3;
    public static final int NOTICE_SIGNAL_LOST = 4;
    public static final int NOTICE_BODY_DANGER = 5;
    public static final int NOTICE_SHIP_HIT = 7;
    public static final int NOTICE_HELM = 8;
    public static final int NOTICE_DRONE_DAMAGED = 6;

    public static final Type<DronePilotStatePayload> TYPE = new Type<>(SilenceTurrets.id("drone_pilot_state_v2"));

    public static final StreamCodec<ByteBuf, DronePilotStatePayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public DronePilotStatePayload decode(ByteBuf buf) {
            boolean active = buf.readBoolean();
            int entityId = ByteBufCodecs.VAR_INT.decode(buf);
            int chIdx = ByteBufCodecs.VAR_INT.decode(buf);
            int chCnt = ByteBufCodecs.VAR_INT.decode(buf);
            float sigRatio = buf.readFloat();
            float maxRange = buf.readFloat();
            int oorTicks = ByteBufCodecs.VAR_INT.decode(buf);
            int dangerTicks = ByteBufCodecs.VAR_INT.decode(buf);
            boolean nv = buf.readBoolean();
            float secCd = buf.readFloat();
            int notice = ByteBufCodecs.VAR_INT.decode(buf);
            int cargoUsed = ByteBufCodecs.VAR_INT.decode(buf);
            int cargoMax = ByteBufCodecs.VAR_INT.decode(buf);
            int cargoItems = ByteBufCodecs.VAR_INT.decode(buf);
            float mineProg = buf.readFloat();
            int mineTier = ByteBufCodecs.VAR_INT.decode(buf);
            float specCd = buf.readFloat();
            return new DronePilotStatePayload(active, entityId, chIdx, chCnt, sigRatio, maxRange,
                    oorTicks, dangerTicks, nv, secCd, notice,
                    cargoUsed, cargoMax, cargoItems, mineProg, mineTier, specCd, active ? FlightSnapshot.read(buf) : null);
        }

        @Override
        public void encode(ByteBuf buf, DronePilotStatePayload p) {
            buf.writeBoolean(p.active);
            ByteBufCodecs.VAR_INT.encode(buf, p.droneEntityId);
            ByteBufCodecs.VAR_INT.encode(buf, p.channelIndex);
            ByteBufCodecs.VAR_INT.encode(buf, p.channelCount);
            buf.writeFloat(p.signalRatio);
            buf.writeFloat(p.maxSignalRange);
            ByteBufCodecs.VAR_INT.encode(buf, p.outOfRangeTicks);
            ByteBufCodecs.VAR_INT.encode(buf, p.bodyDangerTicks);
            buf.writeBoolean(p.nightVision);
            buf.writeFloat(p.secondaryCooldownRatio);
            ByteBufCodecs.VAR_INT.encode(buf, p.noticeCode);
            ByteBufCodecs.VAR_INT.encode(buf, p.cargoUsedSlots);
            ByteBufCodecs.VAR_INT.encode(buf, p.cargoMaxSlots);
            ByteBufCodecs.VAR_INT.encode(buf, p.cargoItemCount);
            buf.writeFloat(p.miningProgress);
            ByteBufCodecs.VAR_INT.encode(buf, p.miningTier);
            buf.writeFloat(p.specialCooldownRatio);
            if (p.active) p.flight.write(buf);
        }
    };

    public static DronePilotStatePayload inactive(int noticeCode) {
        return new DronePilotStatePayload(false, -1, 0, 0, 0.0F, 0.0F, 0, 0, false, 0.0F, noticeCode,
                0, 0, 0, 0.0F, 0, 0.0F, null);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleClient(DronePilotStatePayload payload) {
        ClientDronePilotManager.applyServerState(payload);
    }
}
