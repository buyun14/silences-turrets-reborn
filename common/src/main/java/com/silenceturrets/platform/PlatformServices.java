package com.silenceturrets.platform;

import com.silenceturrets.network.TurretActionPayload;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.server.level.ServerPlayer;

/**
 * Loader-agnostic SPI bridging NeoForge, Fabric, and future MC version branches.
 */
public interface PlatformServices {
    String getPlatformName();

    boolean isModLoaded(String modId);

    boolean isDevelopmentEnvironment();

    void openTurretMenu(ServerPlayer player, BaseTurretEntity turret);

    void sendToServer(TurretActionPayload payload);

    <T extends AbstractContainerMenu> MenuType<T> createExtendedMenuType(ExtendedMenuFactory<T> factory);

    @FunctionalInterface
    interface ExtendedMenuFactory<T extends AbstractContainerMenu> {
        T create(int containerId, Inventory playerInventory, FriendlyByteBuf extraData);
    }
}
