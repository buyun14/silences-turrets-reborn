package com.silenceturrets.fabric.client;

import com.silenceturrets.client.SubmarineControls;
import com.silenceturrets.network.RemoteScenePayload;
import com.silenceturrets.supply.SupplyShop;
import com.silenceturrets.drone.DroneFleet;
import com.silenceturrets.client.AmethystCageRenderer;
import com.silenceturrets.client.BaseTurretRenderer;
import com.silenceturrets.client.CatalystFieldRenderer;
import com.silenceturrets.client.ClockworkGuardRenderer;
import com.silenceturrets.client.CompanionDroneRenderer;
import com.silenceturrets.client.FieldOrbRenderer;
import com.silenceturrets.client.HijackedSoulRenderer;
import com.silenceturrets.client.JammerDroneRenderer;
import com.silenceturrets.client.CompanionDroneRenderer;
import com.silenceturrets.client.model.DroneModels;
import com.silenceturrets.client.drone.*;
import com.silenceturrets.network.*;
import com.silenceturrets.client.RollingLogRenderer;
import com.silenceturrets.client.SpikePileRenderer;
import com.silenceturrets.client.TurretProjectileRenderer;
import com.silenceturrets.client.TurretScreen;
import com.silenceturrets.client.WorkstationTerminalScreen;
import com.silenceturrets.client.drone.ClientDronePilotManager;
import com.silenceturrets.client.drone.DronePilotKeyMappings;
import com.silenceturrets.client.hud.TurretTacticalHud;
import com.silenceturrets.network.OpenTerminalPayload;
import com.silenceturrets.network.SyncTechPayload;
import com.silenceturrets.client.TurretSubmarineRenderer;
import com.silenceturrets.client.model.PortedProjectileModels;
import com.silenceturrets.client.model.PortedTurretModels;
import com.silenceturrets.registry.ModContent;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.gui.screens.MenuScreens;

public final class SilenceTurretsFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        com.silenceturrets.client.ClientOptions.init();
        for (var key : DronePilotKeyMappings.ALL) net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(key);
        for (var key : SubmarineControls.ALL) net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(key);
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(ClientDronePilotManager::onClientTick);
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(SubmarineControls::onClientTick);
        MenuScreens.register(ModContent.TURRET_MENU.get(), TurretScreen::new);

        HudRenderCallback.EVENT.register(TurretTacticalHud::render);

        ClientPlayNetworking.registerGlobalReceiver(DronePilotStatePayload.CHANNEL_ID, (client, handler, buf, response) -> {
            var msg = DronePilotStatePayload.decode(buf);
            client.execute(() -> DronePilotStatePayload.handleClient(msg));
        });

        ClientPlayNetworking.registerGlobalReceiver(RemoteScenePayload.CHANNEL_ID, (client, handler, buf, response) -> {
            var msg = RemoteScenePayload.decode(buf);
            client.execute(() -> RemoteScenePayload.handleClient(msg));
        });
        ClientPlayNetworking.registerGlobalReceiver(SupplyShop.Page.CHANNEL_ID, (client, handler, buf, response) -> {
            var msg = SupplyShop.Page.decode(buf);
            client.execute(() -> com.silenceturrets.client.WorkstationTerminalScreen.receiveSupply(msg));
        });
        ClientPlayNetworking.registerGlobalReceiver(DroneFleet.Page.CHANNEL_ID, (client, handler, buf, response) -> {
            var msg = DroneFleet.Page.decode(buf);
            client.execute(() -> com.silenceturrets.client.drone.DroneFleetScreen.receive(msg));
        });
        ClientPlayNetworking.registerGlobalReceiver(DroneSonarPulsePayload.CHANNEL_ID, (client, handler, buf, response) -> {
            var msg = DroneSonarPulsePayload.decode(buf);
            client.execute(() -> DroneSonarPulsePayload.handleClient(msg));
        });
        ClientPlayNetworking.registerGlobalReceiver(SyncTechPayload.CHANNEL_ID,
                (client, handler, buf, sender) -> {
                    SyncTechPayload msg = SyncTechPayload.decode(buf);
                    client.execute(() -> SyncTechPayload.handleClient(msg));
                });

        ClientPlayNetworking.registerGlobalReceiver(OpenTerminalPayload.CHANNEL_ID,
                (client, handler, buf, sender) -> {
                    OpenTerminalPayload msg = OpenTerminalPayload.decode(buf);
                    client.execute(() -> Minecraft.getInstance()
                            .setScreen(new WorkstationTerminalScreen(msg.initialTab(), msg.blockPos())));
                });

        for (PortedTurretModels.ModelEntry entry : PortedTurretModels.all().values()) {
            EntityModelLayerRegistry.registerModelLayer(entry.layer(), entry.supplier()::get);
        }
        for (PortedProjectileModels.ModelEntry entry : PortedProjectileModels.all().values()) {
            EntityModelLayerRegistry.registerModelLayer(entry.layer(), entry.supplier()::get);
        }
        for (DroneModels.ModelEntry entry : DroneModels.all().values()) {
            EntityModelLayerRegistry.registerModelLayer(entry.layer(), entry.supplier()::get);
        }

        BlockEntityRenderers.register(ModContent.CATALYST_FIELD_BE.get(), CatalystFieldRenderer::new);

        EntityRendererRegistry.register(ModContent.TURRET_ENTITY.get(), BaseTurretRenderer::new);
        EntityRendererRegistry.register(ModContent.TURRET_PROJECTILE.get(), TurretProjectileRenderer::new);
        EntityRendererRegistry.register(ModContent.FIELD_ORB_ENTITY.get(), FieldOrbRenderer::new);
        EntityRendererRegistry.register(ModContent.SUBMARINE_ENTITY.get(), TurretSubmarineRenderer::new);
        EntityRendererRegistry.register(ModContent.AMETHYST_CAGE_ENTITY.get(), AmethystCageRenderer::new);
        EntityRendererRegistry.register(ModContent.JAMMER_DRONE_ENTITY.get(), JammerDroneRenderer::new);
        EntityRendererRegistry.register(ModContent.COMPANION_DRONE_ENTITY.get(), CompanionDroneRenderer::new);
        EntityRendererRegistry.register(ModContent.HIJACKED_SOUL_ENTITY.get(), HijackedSoulRenderer::new);
        EntityRendererRegistry.register(ModContent.CLOCKWORK_GUARD_ENTITY.get(), ClockworkGuardRenderer::new);
        EntityRendererRegistry.register(ModContent.SPIKE_PILE_ENTITY.get(), SpikePileRenderer::new);
        EntityRendererRegistry.register(ModContent.ROLLING_LOG_ENTITY.get(), RollingLogRenderer::new);
    }
}
