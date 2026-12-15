package com.silenceturrets.fabric;

import com.silenceturrets.menu.TurretMenu;
import com.silenceturrets.platform.PlatformServices;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

/**
 * Fabric 26.3 platform SPI implementation sharing 100% of :common gameplay code.
 */
public final class FabricPlatformServices implements PlatformServices {
    @Override
    public String getPlatformName() {
        return "Fabric";
    }

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    @Override
    public void openTurretMenu(ServerPlayer player, BaseTurretEntity turret) {
        player.openMenu(new ExtendedScreenHandlerFactory<Integer>() {
            @Override
            public Integer getScreenOpeningData(ServerPlayer sp) {
                return turret.getId();
            }

            @Override
            public Component getDisplayName() {
                return turret.getDisplayName();
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player p) {
                return new TurretMenu(containerId, playerInventory, turret);
            }
        });
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        if (FabricLoader.getInstance().getEnvironmentType() != EnvType.CLIENT) {
            return;
        }
        ClientBridge.send(payload);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        ServerPlayNetworking.send(player, payload);
    }

    @Override
    public void sendToAllPlayers(MinecraftServer server, CustomPacketPayload payload) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    @Override
    public <T extends AbstractContainerMenu> MenuType<T> createExtendedMenuType(ExtendedMenuFactory<T> factory) {
        return new ExtendedScreenHandlerType<>((syncId, inv, data) -> {
            RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(
                    io.netty.buffer.Unpooled.buffer(), inv.player.registryAccess());
            buf.writeVarInt(data);
            return factory.create(syncId, inv, buf);
        }, ByteBufCodecs.VAR_INT);
    }

    /** Lazily loaded so dedicated servers never touch client-only Fabric networking classes. */
    private static final class ClientBridge {
        private ClientBridge() {
        }

        static void send(CustomPacketPayload payload) {
            net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(payload);
        }
    }
}
