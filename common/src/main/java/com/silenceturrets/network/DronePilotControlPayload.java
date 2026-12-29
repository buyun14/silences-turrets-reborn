package com.silenceturrets.network;

import com.silenceturrets.SilenceTurrets;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import com.silenceturrets.drone.DronePilotManager;
import net.minecraft.server.level.ServerPlayer;

/**
 * C2S discrete control packet for Drone FPV piloting (connect, disconnect, switch channel,
 * laser designation, secondary interaction/ability, and night vision toggle).
 */
public record DronePilotControlPayload(int action, long session) {
    public static final int ACTION_CONNECT = 0;
    public static final int ACTION_DISCONNECT_HOLD = 1;
    public static final int ACTION_DISCONNECT_FOLLOW = 2;
    public static final int ACTION_CYCLE_CHANNEL = 3;
    public static final int ACTION_TOGGLE_NIGHT_VISION = 4;
    public static final int ACTION_DESIGNATE_TARGET = 5;
    public static final int ACTION_SECONDARY_CLICK = 6;
    public static final int ACTION_SPECIAL = 7;

    public static final ResourceLocation CHANNEL_ID = SilenceTurrets.id("drone_pilot_control_v2");

    public static DronePilotControlPayload decode(FriendlyByteBuf buf) {
        return new DronePilotControlPayload(buf.readVarInt(), buf.readLong());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(action);
        buf.writeLong(session);
    }



    public static void handleServer(DronePilotControlPayload payload, ServerPlayer player) {
        DronePilotManager.handleControl(player, payload);
    }
}
