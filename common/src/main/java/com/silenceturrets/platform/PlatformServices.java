package com.silenceturrets.platform;

import com.silenceturrets.supply.SupplyShop;
import com.silenceturrets.drone.DroneFleet;
import com.silenceturrets.network.OpenTerminalPayload;
import com.silenceturrets.network.SyncTechPayload;
import com.silenceturrets.network.TurretActionPayload;
import com.silenceturrets.network.WorkstationActionPayload;
import net.minecraft.server.MinecraftServer;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import com.silenceturrets.network.*;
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

    void sendToServer(DronePilotControlPayload payload);
    void sendToServer(SupplyShop.Request payload);
    void sendToServer(DroneFleet.Request payload);
    void sendToServer(DronePilotInputPayload payload);
    void sendToPlayer(ServerPlayer player, DronePilotStatePayload payload);

    void sendToPlayer(ServerPlayer player, RemoteScenePayload payload);
    void sendToPlayer(ServerPlayer player, SupplyShop.Page payload);
    void sendToPlayer(ServerPlayer player, DroneFleet.Page payload);
    void sendToPlayer(ServerPlayer player, DroneSonarPulsePayload payload);

    void sendWorkstationAction(WorkstationActionPayload payload);

    void sendTechSync(ServerPlayer player, SyncTechPayload payload);

    void broadcastTechSync(MinecraftServer server, SyncTechPayload payload);

    void sendOpenTerminal(ServerPlayer player, OpenTerminalPayload payload);

    <T extends AbstractContainerMenu> MenuType<T> createExtendedMenuType(ExtendedMenuFactory<T> factory);

    @FunctionalInterface
    interface ExtendedMenuFactory<T extends AbstractContainerMenu> {
        T create(int containerId, Inventory playerInventory, FriendlyByteBuf extraData);
    }
}
