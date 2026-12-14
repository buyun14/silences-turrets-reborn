package com.silenceturrets.platform;

import com.silenceturrets.turret.entity.BaseTurretEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

/**
 * Loader-agnostic SPI bridging NeoForge, Fabric, and future MC version branches.
 */
public interface PlatformServices {
    String getPlatformName();

    boolean isModLoaded(String modId);

    boolean isDevelopmentEnvironment();

    void openTurretMenu(ServerPlayer player, BaseTurretEntity turret);

    void sendToServer(CustomPacketPayload payload);

    void sendToPlayer(ServerPlayer player, CustomPacketPayload payload);

    void sendToAllPlayers(MinecraftServer server, CustomPacketPayload payload);

    <T extends AbstractContainerMenu> MenuType<T> createExtendedMenuType(ExtendedMenuFactory<T> factory);

    @FunctionalInterface
    interface ExtendedMenuFactory<T extends AbstractContainerMenu> {
        T create(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData);
    }
}
