package com.silenceturrets.network;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * Unified C2S turret GUI action packet (replaces 30+ individual Xp*ButtonMessage packets!).
 * MC 1.20.1 port: plain record + manual FriendlyByteBuf encode/decode (no CustomPacketPayload).
 */
public record TurretActionPayload(int entityId, int actionId) {
    public static final int ACTION_CYCLE_TARGET_MODE = 0;
    public static final int ACTION_CYCLE_PRIORITY = 1;
    public static final int ACTION_DISASSEMBLE = 2;
    public static final int ACTION_TOGGLE_INFERNO_MODE = 3;

    public static final ResourceLocation CHANNEL_ID = SilenceTurrets.id("turret_action");

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.entityId);
        buf.writeVarInt(this.actionId);
    }

    public static TurretActionPayload decode(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        int actionId = buf.readVarInt();
        return new TurretActionPayload(entityId, actionId);
    }

    public static void handleServer(TurretActionPayload payload, ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        Entity entity = serverLevel.getEntity(payload.entityId());
        if (!(entity instanceof BaseTurretEntity turret) || turret.distanceToSqr(player) > 64.0) {
            return;
        }
        switch (payload.actionId()) {
            case ACTION_CYCLE_TARGET_MODE -> turret.setTargetMode(turret.getTargetMode().next());
            case ACTION_CYCLE_PRIORITY -> turret.setTargetPriority(turret.getTargetPriority().next());
            case ACTION_DISASSEMBLE -> turret.disassemble(serverLevel, false);
            case ACTION_TOGGLE_INFERNO_MODE -> turret.toggleInfernoMultiMode(player);
            default -> {
            }
        }
    }
}
