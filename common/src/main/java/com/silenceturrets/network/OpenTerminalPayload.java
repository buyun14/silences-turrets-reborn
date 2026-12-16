package com.silenceturrets.network;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.platform.Services;
import com.silenceturrets.progression.TurretTechSavedData;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * S2C payload instructing the client to open the unified Workstation & Tech Terminal Screen
 * directly focused on the interacted workstation tab.
 */
public record OpenTerminalPayload(int initialTab, BlockPos blockPos) implements CustomPacketPayload {
    public static final int TAB_TECH = 0;
    public static final int TAB_CORE = 1;
    public static final int TAB_RESEARCH = 2;
    public static final int TAB_LABORATORY = 3;
    public static final int TAB_SHOP = 4;
    public static final int TAB_MAINTENANCE = 5;

    public static final Type<OpenTerminalPayload> TYPE = new Type<>(SilenceTurrets.id("open_terminal"));

    public static final StreamCodec<ByteBuf, OpenTerminalPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, OpenTerminalPayload::initialTab,
            BlockPos.STREAM_CODEC, OpenTerminalPayload::blockPos,
            OpenTerminalPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void send(ServerPlayer player, int tab, BlockPos pos) {
        TurretTechSavedData.syncToPlayer(player);
        Services.PLATFORM.sendToPlayer(player, new OpenTerminalPayload(tab, pos));
    }
}
