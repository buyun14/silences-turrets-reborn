package com.silenceturrets.network;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * Unified C2S turret GUI action packet (replaces 30+ individual Xp*ButtonMessage packets!).
 */
public record TurretActionPayload(int entityId, int actionId) implements CustomPacketPayload {
    public static final int ACTION_CYCLE_TARGET_MODE = 0;
    public static final int ACTION_CYCLE_PRIORITY = 1;
    public static final int ACTION_DISASSEMBLE = 2;
    public static final int ACTION_TOGGLE_INFERNO_MODE = 3;

    public static final Type<TurretActionPayload> TYPE = new Type<>(SilenceTurrets.id("turret_action"));

    public static final StreamCodec<ByteBuf, TurretActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TurretActionPayload::entityId,
            ByteBufCodecs.VAR_INT, TurretActionPayload::actionId,
            TurretActionPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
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
