package com.silenceturrets.fabric.client;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.AmethystCageRenderer;
import com.silenceturrets.client.BaseTurretRenderer;
import com.silenceturrets.client.CatalystFieldRenderer;
import com.silenceturrets.client.ClockworkGuardRenderer;
import com.silenceturrets.client.CompanionDroneRenderer;
import com.silenceturrets.client.FieldOrbRenderer;
import com.silenceturrets.client.HijackedSoulRenderer;
import com.silenceturrets.client.JammerDroneRenderer;
import com.silenceturrets.client.RollingLogRenderer;
import com.silenceturrets.client.SpikePileRenderer;
import com.silenceturrets.client.TurretProjectileRenderer;
import com.silenceturrets.client.TurretScreen;
import com.silenceturrets.client.TurretSubmarineRenderer;
import com.silenceturrets.client.WorkstationTerminalScreen;
import com.silenceturrets.client.drone.ClientDronePilotManager;
import com.silenceturrets.client.SubmarineControls;
import com.silenceturrets.client.drone.DronePilotKeyMappings;
import com.silenceturrets.client.hud.TurretTacticalHud;
import com.silenceturrets.client.model.DroneModels;
import com.silenceturrets.client.model.PortedProjectileModels;
import com.silenceturrets.client.model.PortedTurretModels;
import com.silenceturrets.network.DronePilotStatePayload;
import com.silenceturrets.network.RemoteScenePayload;
import com.silenceturrets.network.DroneSonarPulsePayload;
import com.silenceturrets.network.OpenTerminalPayload;
import com.silenceturrets.supply.SupplyShop;
import com.silenceturrets.drone.DroneFleet;
import com.silenceturrets.client.drone.DroneFleetScreen;
import com.silenceturrets.network.SyncTechPayload;
import com.silenceturrets.registry.ModContent;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public final class SilenceTurretsFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        com.silenceturrets.client.ClientOptions.init();
        MenuScreens.register(ModContent.TURRET_MENU.get(), TurretScreen::new);

        for (PortedTurretModels.ModelEntry entry : PortedTurretModels.all().values()) {
            ModelLayerRegistry.registerModelLayer(entry.layer(), entry.supplier()::get);
        }
        for (PortedProjectileModels.ModelEntry entry : PortedProjectileModels.all().values()) {
            ModelLayerRegistry.registerModelLayer(entry.layer(), entry.supplier()::get);
        }
        for (DroneModels.ModelEntry entry : DroneModels.all().values()) {
            ModelLayerRegistry.registerModelLayer(entry.layer(), entry.supplier()::get);
        }

        EntityRendererRegistry.register(ModContent.TURRET_ENTITY.get(), BaseTurretRenderer::new);
        EntityRendererRegistry.register(ModContent.TURRET_PROJECTILE.get(), TurretProjectileRenderer::new);
        EntityRendererRegistry.register(ModContent.FIELD_ORB_ENTITY.get(), FieldOrbRenderer::new);
        EntityRendererRegistry.register(ModContent.SUBMARINE_ENTITY.get(), TurretSubmarineRenderer::new);
        EntityRendererRegistry.register(ModContent.AMETHYST_CAGE_ENTITY.get(), AmethystCageRenderer::new);
        EntityRendererRegistry.register(ModContent.JAMMER_DRONE_ENTITY.get(), JammerDroneRenderer::new);
        EntityRendererRegistry.register(ModContent.HIJACKED_SOUL_ENTITY.get(), HijackedSoulRenderer::new);
        EntityRendererRegistry.register(ModContent.CLOCKWORK_GUARD_ENTITY.get(), ClockworkGuardRenderer::new);
        EntityRendererRegistry.register(ModContent.SPIKE_PILE_ENTITY.get(), SpikePileRenderer::new);
        EntityRendererRegistry.register(ModContent.ROLLING_LOG_ENTITY.get(), RollingLogRenderer::new);
        EntityRendererRegistry.register(ModContent.COMPANION_DRONE_ENTITY.get(), CompanionDroneRenderer::new);
        BlockEntityRenderers.register(ModContent.CATALYST_FIELD_BE.get(), CatalystFieldRenderer::new);

        HudElementRegistry.addLast(SilenceTurrets.id("tactical_hud"), TurretTacticalHud::render);

        for (KeyMapping mapping : SubmarineControls.ALL) {
            KeyMappingHelper.registerKeyMapping(mapping);
        }
        for (KeyMapping mapping : DronePilotKeyMappings.ALL) {
            KeyMappingHelper.registerKeyMapping(mapping);
        }
        ClientTickEvents.END_CLIENT_TICK.register(ClientDronePilotManager::onClientTick);
        ClientTickEvents.END_CLIENT_TICK.register(SubmarineControls::onClientTick);

        ClientPlayNetworking.registerGlobalReceiver(SyncTechPayload.TYPE, (payload, context) ->
                context.client().execute(() -> SyncTechPayload.handleClient(payload)));
        ClientPlayNetworking.registerGlobalReceiver(SupplyShop.Page.TYPE, (payload, context) ->
                context.client().execute(() -> WorkstationTerminalScreen.receiveSupply(payload)));
        ClientPlayNetworking.registerGlobalReceiver(DroneFleet.Page.TYPE, (payload, context) ->
                context.client().execute(() -> DroneFleetScreen.receive(payload)));
        ClientPlayNetworking.registerGlobalReceiver(OpenTerminalPayload.TYPE, (payload, context) ->
                context.client().execute(() -> Minecraft.getInstance().gui.setScreen(
                        new WorkstationTerminalScreen(payload.initialTab(), payload.blockPos()))));
        ClientPlayNetworking.registerGlobalReceiver(DronePilotStatePayload.TYPE, (payload, context) ->
                context.client().execute(() -> DronePilotStatePayload.handleClient(payload)));
        ClientPlayNetworking.registerGlobalReceiver(RemoteScenePayload.TYPE, (payload, context) ->
                context.client().execute(() -> RemoteScenePayload.handleClient(payload)));
        ClientPlayNetworking.registerGlobalReceiver(DroneSonarPulsePayload.TYPE, (payload, context) ->
                context.client().execute(() -> DroneSonarPulsePayload.handleClient(payload)));
    }
}
