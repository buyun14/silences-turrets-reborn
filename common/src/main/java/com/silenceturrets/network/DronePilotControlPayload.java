package com.silenceturrets.network;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.drone.DronePilotManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * C2S discrete control packet for Drone FPV piloting (connect, disconnect, switch channel,
 * laser designation, secondary interaction/ability, and night vision toggle).
 */
public record DronePilotControlPayload(int action, long session) implements CustomPacketPayload {
    public static final int ACTION_CONNECT = 0;
    public static final int ACTION_DISCONNECT_HOLD = 1;
    public static final int ACTION_DISCONNECT_FOLLOW = 2;
    public static final int ACTION_CYCLE_CHANNEL = 3;
    public static final int ACTION_TOGGLE_NIGHT_VISION = 4;
    public static final int ACTION_DESIGNATE_TARGET = 5;
    public static final int ACTION_SECONDARY_CLICK = 6;
    public static final int ACTION_SPECIAL = 7;

    public static final Type<DronePilotControlPayload> TYPE = new Type<>(SilenceTurrets.id("drone_pilot_control_v2"));

    public static final StreamCodec<ByteBuf, DronePilotControlPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DronePilotControlPayload::action,
            ByteBufCodecs.VAR_LONG, DronePilotControlPayload::session,
            DronePilotControlPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleServer(DronePilotControlPayload payload, ServerPlayer player) {
        DronePilotManager.handleControl(player, payload);
    }
}
