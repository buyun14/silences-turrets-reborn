package com.silenceturrets.forge;

import com.silenceturrets.supply.SupplyShop;
import com.silenceturrets.drone.DroneFleet;
import com.silenceturrets.menu.TurretMenu;
import com.silenceturrets.network.OpenTerminalPayload;
import com.silenceturrets.network.SyncTechPayload;
import com.silenceturrets.network.*;
import com.silenceturrets.network.WorkstationActionPayload;
import com.silenceturrets.platform.PlatformServices;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;

/** Forge 1.20.1 (Forge 47.3.0) platform SPI implementation sharing :common gameplay code. */
public final class ForgePlatformServices implements PlatformServices {
    @Override
    public String getPlatformName() {
        return "Forge";
    }

    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return !FMLEnvironment.production;
    }

    @Override
    public void openTurretMenu(ServerPlayer player, BaseTurretEntity turret) {
        NetworkHooks.openScreen(player, new SimpleMenuProvider(
                (containerId, playerInventory, p) -> new TurretMenu(containerId, playerInventory, turret),
                turret.getDisplayName()),
                buf -> buf.writeVarInt(turret.getId()));
    }

    @Override
    public void sendToServer(TurretActionPayload payload) {
        SilenceTurretsForge.NETWORK.sendToServer(payload);
    }

    public void sendToPlayer(ServerPlayer player, TurretActionPayload payload) {
        SilenceTurretsForge.NETWORK.send(PacketDistributor.PLAYER.with(() -> player), payload);
    }

    public void sendToAllPlayers(MinecraftServer server, TurretActionPayload payload) {
        SilenceTurretsForge.NETWORK.send(PacketDistributor.ALL.noArg(), payload);
    }

    @Override
    public void sendWorkstationAction(WorkstationActionPayload payload) {
        SilenceTurretsForge.NETWORK.sendToServer(payload);
    }

    @Override
    public void sendTechSync(ServerPlayer player, SyncTechPayload payload) {
        SilenceTurretsForge.NETWORK.send(PacketDistributor.PLAYER.with(() -> player), payload);
    }

    @Override
    public void broadcastTechSync(MinecraftServer server, SyncTechPayload payload) {
        SilenceTurretsForge.NETWORK.send(PacketDistributor.ALL.noArg(), payload);
    }

    @Override
    public void sendOpenTerminal(ServerPlayer player, OpenTerminalPayload payload) {
        SilenceTurretsForge.NETWORK.send(PacketDistributor.PLAYER.with(() -> player), payload);
    }

    @Override
    public <T extends AbstractContainerMenu> MenuType<T> createExtendedMenuType(ExtendedMenuFactory<T> factory) {
        return IForgeMenuType.create(factory::create);
    }

    @Override
    public void sendToServer(DroneFleet.Request payload) {
        SilenceTurretsForge.NETWORK.sendToServer(payload);
    }

    @Override
    public void sendToServer(SupplyShop.Request payload) {
        SilenceTurretsForge.NETWORK.sendToServer(payload);
    }

    @Override
    public void sendToServer(DronePilotControlPayload payload) {
        SilenceTurretsForge.NETWORK.sendToServer(payload);
    }

    @Override
    public void sendToServer(DronePilotInputPayload payload) {
        SilenceTurretsForge.NETWORK.sendToServer(payload);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, DroneFleet.Page payload) {
        SilenceTurretsForge.NETWORK.send(PacketDistributor.PLAYER.with(() -> player), payload);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, SupplyShop.Page payload) {
        SilenceTurretsForge.NETWORK.send(PacketDistributor.PLAYER.with(() -> player), payload);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, DronePilotStatePayload payload) {
        SilenceTurretsForge.NETWORK.send(PacketDistributor.PLAYER.with(() -> player), payload);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, RemoteScenePayload payload) {
        SilenceTurretsForge.NETWORK.send(PacketDistributor.PLAYER.with(() -> player), payload);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, DroneSonarPulsePayload payload) {
        SilenceTurretsForge.NETWORK.send(PacketDistributor.PLAYER.with(() -> player), payload);
    }
}
