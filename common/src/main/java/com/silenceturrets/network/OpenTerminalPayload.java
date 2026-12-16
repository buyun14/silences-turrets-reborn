package com.silenceturrets.network;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.platform.Services;
import com.silenceturrets.progression.TurretTechSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * S2C "open workstation terminal" packet. MC 1.20.1 port: plain record + manual FriendlyByteBuf
 * codec (no CustomPacketPayload).
 */
public record OpenTerminalPayload(int initialTab, BlockPos blockPos) {
    public static final int TAB_TECH = 0;
    public static final int TAB_CORE = 1;
    public static final int TAB_RESEARCH = 2;
    public static final int TAB_LABORATORY = 3;
    public static final int TAB_SHOP = 4;
    public static final int TAB_MAINTENANCE = 5;

    public static final ResourceLocation CHANNEL_ID = SilenceTurrets.id("open_terminal");

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.initialTab);
        buf.writeBlockPos(this.blockPos);
    }

    public static OpenTerminalPayload decode(FriendlyByteBuf buf) {
        int tab = buf.readVarInt();
        BlockPos pos = buf.readBlockPos();
        return new OpenTerminalPayload(tab, pos);
    }

    public static void send(ServerPlayer player, int tab, BlockPos pos) {
        TurretTechSavedData.syncToPlayer(player);
        Services.PLATFORM.sendOpenTerminal(player, new OpenTerminalPayload(tab, pos));
    }
}
