package com.silenceturrets.fabric;

import com.silenceturrets.supply.SupplyShop;
import com.silenceturrets.drone.DroneFleet;
import com.silenceturrets.menu.TurretMenu;
import com.silenceturrets.network.OpenTerminalPayload;
import com.silenceturrets.network.SyncTechPayload;
import com.silenceturrets.network.*;
import com.silenceturrets.network.WorkstationActionPayload;
import com.silenceturrets.platform.PlatformServices;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

/**
 * Fabric 1.20.1 (Fabric API 0.92.13) platform SPI implementation sharing :common gameplay code.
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
        player.openMenu(new ExtendedScreenHandlerFactory() {
            @Override
            public void writeScreenOpeningData(ServerPlayer sp, FriendlyByteBuf buf) {
                buf.writeVarInt(turret.getId());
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
    public void sendToServer(TurretActionPayload payload) {
        if (FabricLoader.getInstance().getEnvironmentType() != EnvType.CLIENT) {
            return;
        }
        ClientBridge.send(payload);
    }

    public void sendToPlayer(ServerPlayer player, TurretActionPayload payload) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        payload.encode(buf);
        ServerPlayNetworking.send(player, TurretActionPayload.CHANNEL_ID, buf);
    }

    public void sendToAllPlayers(MinecraftServer server, TurretActionPayload payload) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        payload.encode(buf);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ServerPlayNetworking.send(player, TurretActionPayload.CHANNEL_ID, buf);
        }
    }

    @Override
    public void sendWorkstationAction(WorkstationActionPayload payload) {
        if (FabricLoader.getInstance().getEnvironmentType() != EnvType.CLIENT) {
            return;
        }
        ClientBridge.sendWorkstationAction(payload);
    }

    @Override
    public void sendTechSync(ServerPlayer player, SyncTechPayload payload) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        payload.encode(buf);
        ServerPlayNetworking.send(player, SyncTechPayload.CHANNEL_ID, buf);
    }

    @Override
    public void broadcastTechSync(MinecraftServer server, SyncTechPayload payload) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        payload.encode(buf);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ServerPlayNetworking.send(player, SyncTechPayload.CHANNEL_ID, buf);
        }
    }

    @Override
    public void sendOpenTerminal(ServerPlayer player, OpenTerminalPayload payload) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        payload.encode(buf);
        ServerPlayNetworking.send(player, OpenTerminalPayload.CHANNEL_ID, buf);
    }

    @Override
    public <T extends AbstractContainerMenu> MenuType<T> createExtendedMenuType(ExtendedMenuFactory<T> factory) {
        return new ExtendedScreenHandlerType<>(factory::create);
    }

    /** Lazily loaded so dedicated servers never touch client-only Fabric networking classes. */
    private static final class ClientBridge {
        private ClientBridge() {
        }

        static void sendWorkstationAction(WorkstationActionPayload payload) {
            FriendlyByteBuf buf = PacketByteBufs.create();
            payload.encode(buf);
            net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
                    .send(WorkstationActionPayload.CHANNEL_ID, buf);
        }

        static void send(TurretActionPayload payload) {
            FriendlyByteBuf buf = PacketByteBufs.create();
            payload.encode(buf);
            net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
                    .send(TurretActionPayload.CHANNEL_ID, buf);
        }
    }

    @Override
    public void sendToServer(DroneFleet.Request payload) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        payload.encode(buf);
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(DroneFleet.Request.CHANNEL_ID, buf);
    }

    @Override
    public void sendToServer(SupplyShop.Request payload) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        payload.encode(buf);
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(SupplyShop.Request.CHANNEL_ID, buf);
    }

    @Override
    public void sendToServer(DronePilotControlPayload payload) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        payload.encode(buf);
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(DronePilotControlPayload.CHANNEL_ID, buf);
    }

    @Override
    public void sendToServer(DronePilotInputPayload payload) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        payload.encode(buf);
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(DronePilotInputPayload.CHANNEL_ID, buf);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, DroneFleet.Page payload) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        payload.encode(buf);
        ServerPlayNetworking.send(player, DroneFleet.Page.CHANNEL_ID, buf);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, SupplyShop.Page payload) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        payload.encode(buf);
        ServerPlayNetworking.send(player, SupplyShop.Page.CHANNEL_ID, buf);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, DronePilotStatePayload payload) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        payload.encode(buf);
        ServerPlayNetworking.send(player, DronePilotStatePayload.CHANNEL_ID, buf);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, RemoteScenePayload payload) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        payload.encode(buf);
        ServerPlayNetworking.send(player, RemoteScenePayload.CHANNEL_ID, buf);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, DroneSonarPulsePayload payload) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        payload.encode(buf);
        ServerPlayNetworking.send(player, DroneSonarPulsePayload.CHANNEL_ID, buf);
    }
}
