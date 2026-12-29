package com.silenceturrets.neoforge.client;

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
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = SilenceTurrets.MOD_ID, dist = Dist.CLIENT)
public final class SilenceTurretsNeoForgeClient {
    public SilenceTurretsNeoForgeClient(IEventBus modBus) {
        modBus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) ->
                event.enqueueWork(com.silenceturrets.client.ClientOptions::init));
        modBus.addListener(this::onRegisterScreens);
        modBus.addListener(this::onRegisterRenderers);
        modBus.addListener(this::onRegisterLayerDefinitions);
        modBus.addListener(this::onRegisterGuiLayers);
        modBus.addListener(this::onRegisterClientPayloads);
        modBus.addListener(this::onRegisterKeyMappings);
        NeoForge.EVENT_BUS.addListener(this::onClientTickPost);
    }

    private void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        for (KeyMapping mapping : SubmarineControls.ALL) {
            event.register(mapping);
        }
        for (KeyMapping mapping : DronePilotKeyMappings.ALL) {
            event.register(mapping);
        }
    }

    private void onClientTickPost(ClientTickEvent.Post event) {
        ClientDronePilotManager.onClientTick(Minecraft.getInstance());
        SubmarineControls.onClientTick(Minecraft.getInstance());
    }

    private void onRegisterClientPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(SyncTechPayload.TYPE, (payload, ctx) ->
                ctx.enqueueWork(() -> SyncTechPayload.handleClient(payload)));
        event.register(SupplyShop.Page.TYPE, (payload, ctx) ->
                ctx.enqueueWork(() -> WorkstationTerminalScreen.receiveSupply(payload)));
        event.register(DroneFleet.Page.TYPE, (payload, ctx) ->
                ctx.enqueueWork(() -> DroneFleetScreen.receive(payload)));
        event.register(OpenTerminalPayload.TYPE, (payload, ctx) ->
                ctx.enqueueWork(() -> Minecraft.getInstance().gui.setScreen(
                        new WorkstationTerminalScreen(payload.initialTab(), payload.blockPos()))));
        event.register(DronePilotStatePayload.TYPE, (payload, ctx) ->
                ctx.enqueueWork(() -> DronePilotStatePayload.handleClient(payload)));
        event.register(RemoteScenePayload.TYPE, (payload, ctx) ->
                ctx.enqueueWork(() -> RemoteScenePayload.handleClient(payload)));
        event.register(DroneSonarPulsePayload.TYPE, (payload, ctx) ->
                ctx.enqueueWork(() -> DroneSonarPulsePayload.handleClient(payload)));
    }

    private void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(SilenceTurrets.id("tactical_hud"), TurretTacticalHud::render);
    }

    private void onRegisterScreens(RegisterMenuScreensEvent event) {
        event.register(ModContent.TURRET_MENU.get(), TurretScreen::new);
    }

    private void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModContent.TURRET_ENTITY.get(), BaseTurretRenderer::new);
        event.registerEntityRenderer(ModContent.TURRET_PROJECTILE.get(), TurretProjectileRenderer::new);
        event.registerEntityRenderer(ModContent.FIELD_ORB_ENTITY.get(), FieldOrbRenderer::new);
        event.registerEntityRenderer(ModContent.SUBMARINE_ENTITY.get(), TurretSubmarineRenderer::new);
        event.registerEntityRenderer(ModContent.AMETHYST_CAGE_ENTITY.get(), AmethystCageRenderer::new);
        event.registerEntityRenderer(ModContent.JAMMER_DRONE_ENTITY.get(), JammerDroneRenderer::new);
        event.registerEntityRenderer(ModContent.HIJACKED_SOUL_ENTITY.get(), HijackedSoulRenderer::new);
        event.registerEntityRenderer(ModContent.CLOCKWORK_GUARD_ENTITY.get(), ClockworkGuardRenderer::new);
        event.registerEntityRenderer(ModContent.SPIKE_PILE_ENTITY.get(), SpikePileRenderer::new);
        event.registerEntityRenderer(ModContent.ROLLING_LOG_ENTITY.get(), RollingLogRenderer::new);
        event.registerEntityRenderer(ModContent.COMPANION_DRONE_ENTITY.get(), CompanionDroneRenderer::new);
        event.registerBlockEntityRenderer(ModContent.CATALYST_FIELD_BE.get(), CatalystFieldRenderer::new);
    }

    private void onRegisterLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        for (PortedTurretModels.ModelEntry entry : PortedTurretModels.all().values()) {
            event.registerLayerDefinition(entry.layer(), entry.supplier());
        }
        for (PortedProjectileModels.ModelEntry entry : PortedProjectileModels.all().values()) {
            event.registerLayerDefinition(entry.layer(), entry.supplier());
        }
        for (DroneModels.ModelEntry entry : DroneModels.all().values()) {
            event.registerLayerDefinition(entry.layer(), entry.supplier());
        }
    }
}
