package com.silenceturrets.forge.client;

import com.silenceturrets.client.AmethystCageRenderer;
import com.silenceturrets.client.BaseTurretRenderer;
import com.silenceturrets.client.CatalystFieldRenderer;
import com.silenceturrets.client.ClockworkGuardRenderer;
import com.silenceturrets.client.FieldOrbRenderer;
import com.silenceturrets.client.HijackedSoulRenderer;
import com.silenceturrets.client.JammerDroneRenderer;
import com.silenceturrets.client.RollingLogRenderer;
import com.silenceturrets.client.SpikePileRenderer;
import com.silenceturrets.client.TurretProjectileRenderer;
import com.silenceturrets.client.TurretScreen;
import com.silenceturrets.client.WorkstationTerminalScreen;
import com.silenceturrets.client.hud.TurretTacticalHud;
import com.silenceturrets.client.TurretSubmarineRenderer;
import com.silenceturrets.client.model.PortedProjectileModels;
import com.silenceturrets.client.model.PortedTurretModels;
import com.silenceturrets.registry.ModContent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.BlockPos;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class SilenceTurretsForgeClient {
    private SilenceTurretsForgeClient() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(SilenceTurretsForgeClient::onClientSetup);
        modBus.addListener(SilenceTurretsForgeClient::onRegisterRenderers);
        modBus.addListener(SilenceTurretsForgeClient::onRegisterLayerDefinitions);
        modBus.addListener(SilenceTurretsForgeClient::onRegisterGuiOverlays);
    }

    public static void openTerminal(int tab, BlockPos pos) {
        Minecraft.getInstance().setScreen(new WorkstationTerminalScreen(tab, pos));
    }

    private static void onRegisterGuiOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("tactical_hud",
                (gui, guiGraphics, partialTick, w, h) -> TurretTacticalHud.render(guiGraphics, partialTick));
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(ModContent.TURRET_MENU.get(), TurretScreen::new));
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModContent.CATALYST_FIELD_BE.get(), CatalystFieldRenderer::new);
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
    }

    private static void onRegisterLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        for (PortedTurretModels.ModelEntry entry : PortedTurretModels.all().values()) {
            event.registerLayerDefinition(entry.layer(), entry.supplier()::get);
        }
        for (PortedProjectileModels.ModelEntry entry : PortedProjectileModels.all().values()) {
            event.registerLayerDefinition(entry.layer(), entry.supplier()::get);
        }
    }
}
