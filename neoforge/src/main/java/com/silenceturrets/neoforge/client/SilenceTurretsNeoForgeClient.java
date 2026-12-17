package com.silenceturrets.neoforge.client;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.block.entity.CatalystFieldBlockEntity;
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
import com.silenceturrets.client.TurretSubmarineRenderer;
import com.silenceturrets.client.WorkstationTerminalScreen;
import com.silenceturrets.client.hud.TurretTacticalHud;
import com.silenceturrets.client.model.PortedProjectileModels;
import com.silenceturrets.client.model.PortedTurretModels;
import com.silenceturrets.menu.TurretMenu;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import com.silenceturrets.network.OpenTerminalPayload;
import com.silenceturrets.network.SyncTechPayload;
import com.silenceturrets.registry.ModContent;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

@Mod(value = SilenceTurrets.MOD_ID, dist = Dist.CLIENT)
public final class SilenceTurretsNeoForgeClient {
    private static final DependentDeferredRegister.MenuScreen MENU_SCREENS =
            DependentDeferredRegister.createMenuScreens(SilenceTurrets.MOD_ID);
    private static final DependentDeferredRegister.EntityRenderers ENTITY_RENDERERS =
            DependentDeferredRegister.createEntityRenderers(SilenceTurrets.MOD_ID);
    private static final DependentDeferredRegister.BlockEntityRenderers BLOCK_ENTITY_RENDERERS =
            DependentDeferredRegister.createBlockEntityRenderers(SilenceTurrets.MOD_ID);
    private static final MenuScreens.ScreenConstructor<TurretMenu, TurretScreen> TURRET_SCREEN = TurretScreen::new;
    private static final BlockEntityRendererProvider<CatalystFieldBlockEntity, CatalystFieldRenderer.CatalystRenderState> CATALYST_RENDERER =
            CatalystFieldRenderer::new;

    static {
        MENU_SCREENS.register("turret_menu", () -> TURRET_SCREEN);
        BLOCK_ENTITY_RENDERERS.register("catalyst_field", () -> CATALYST_RENDERER);
        registerRenderer("turret", BaseTurretRenderer::new);
        registerRenderer("turret_projectile", TurretProjectileRenderer::new);
        registerRenderer("field_orb", FieldOrbRenderer::new);
        registerRenderer("submarine", TurretSubmarineRenderer::new);
        registerRenderer("amethyst_cage", AmethystCageRenderer::new);
        registerRenderer("jammer_drone", JammerDroneRenderer::new);
        registerRenderer("hijacked_soul", HijackedSoulRenderer::new);
        registerRenderer("clockwork_guard", ClockworkGuardRenderer::new);
        registerRenderer("spike_pile", SpikePileRenderer::new);
        registerRenderer("rolling_log", RollingLogRenderer::new);
    }

    public SilenceTurretsNeoForgeClient(IEventBus modBus) {
        MENU_SCREENS.register(modBus);
        ENTITY_RENDERERS.register(modBus);
        BLOCK_ENTITY_RENDERERS.register(modBus);
        modBus.addListener(this::onRegisterLayerDefinitions);
        modBus.addListener(this::onRegisterGuiLayers);
        modBus.addListener(this::onRegisterClientPayloads);
    }

    private void onRegisterClientPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(SyncTechPayload.TYPE, (payload, ctx) ->
                ctx.enqueueWork(() -> SyncTechPayload.handleClient(payload)));
        event.register(OpenTerminalPayload.TYPE, (payload, ctx) ->
                ctx.enqueueWork(() -> Minecraft.getInstance().gui.setScreen(
                        new WorkstationTerminalScreen(payload.initialTab(), payload.blockPos()))));
    }

    private void onRegisterGuiLayers(RegisterHudLayersEvent event) {
        event.registerAboveAll(SilenceTurrets.id("tactical_hud"),
                (net.neoforged.neoforge.client.gui.HudLayer) graphics ->
                        TurretTacticalHud.render(graphics, Minecraft.getInstance().getDeltaTracker()));
    }

    private static <E extends Entity> void registerRenderer(String name, EntityRendererProvider<E> provider) {
        ENTITY_RENDERERS.register(name, () -> provider);
    }

    private void onRegisterLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        for (PortedTurretModels.ModelEntry entry : PortedTurretModels.all().values()) {
            event.registerLayerDefinition(entry.layer(), entry.supplier());
        }
        for (PortedProjectileModels.ModelEntry entry : PortedProjectileModels.all().values()) {
            event.registerLayerDefinition(entry.layer(), entry.supplier());
        }
    }
}
