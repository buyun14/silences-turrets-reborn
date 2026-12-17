package com.silenceturrets.fabric.client;

import com.silenceturrets.SilenceTurrets;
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
import com.silenceturrets.network.OpenTerminalPayload;
import com.silenceturrets.network.SyncTechPayload;
import com.silenceturrets.registry.ModContent;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import com.silenceturrets.block.entity.CatalystFieldBlockEntity;

public final class SilenceTurretsFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Registry.register(BuiltInClientRegistries.MENU_SCREEN,
                BuiltInRegistries.MENU.getKey(ModContent.TURRET_MENU.get()),
                (MenuScreens.ScreenConstructor<?, ?>) (MenuScreens.ScreenConstructor<TurretMenu, TurretScreen>) TurretScreen::new);

        for (PortedTurretModels.ModelEntry entry : PortedTurretModels.all().values()) {
            ModelLayerRegistry.registerModelLayer(entry.layer(), entry.supplier()::get);
        }
        for (PortedProjectileModels.ModelEntry entry : PortedProjectileModels.all().values()) {
            ModelLayerRegistry.registerModelLayer(entry.layer(), entry.supplier()::get);
        }

        registerRenderer(ModContent.TURRET_ENTITY.get(), BaseTurretRenderer::new);
        registerRenderer(ModContent.TURRET_PROJECTILE.get(), TurretProjectileRenderer::new);
        registerRenderer(ModContent.FIELD_ORB_ENTITY.get(), FieldOrbRenderer::new);
        registerRenderer(ModContent.SUBMARINE_ENTITY.get(), TurretSubmarineRenderer::new);
        registerRenderer(ModContent.AMETHYST_CAGE_ENTITY.get(), AmethystCageRenderer::new);
        registerRenderer(ModContent.JAMMER_DRONE_ENTITY.get(), JammerDroneRenderer::new);
        registerRenderer(ModContent.HIJACKED_SOUL_ENTITY.get(), HijackedSoulRenderer::new);
        registerRenderer(ModContent.CLOCKWORK_GUARD_ENTITY.get(), ClockworkGuardRenderer::new);
        registerRenderer(ModContent.SPIKE_PILE_ENTITY.get(), SpikePileRenderer::new);
        registerRenderer(ModContent.ROLLING_LOG_ENTITY.get(), RollingLogRenderer::new);
        Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(ModContent.CATALYST_FIELD_BE.get()),
                (BlockEntityRendererProvider<CatalystFieldBlockEntity, CatalystFieldRenderer.CatalystRenderState>) CatalystFieldRenderer::new);

        HudElementRegistry.addLast(SilenceTurrets.id("tactical_hud"),
                graphics -> TurretTacticalHud.render(graphics, Minecraft.getInstance().getDeltaTracker()));

        ClientPlayNetworking.registerGlobalReceiver(SyncTechPayload.TYPE, (payload, context) ->
                context.client().execute(() -> SyncTechPayload.handleClient(payload)));
        ClientPlayNetworking.registerGlobalReceiver(OpenTerminalPayload.TYPE, (payload, context) ->
                context.client().execute(() -> Minecraft.getInstance().gui.setScreen(
                        new WorkstationTerminalScreen(payload.initialTab(), payload.blockPos()))));
    }

    private static <E extends Entity> void registerRenderer(EntityType<E> type, EntityRendererProvider<E> provider) {
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(type), provider);
    }
}
