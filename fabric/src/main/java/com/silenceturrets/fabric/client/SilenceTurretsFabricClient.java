package com.silenceturrets.fabric.client;

import com.silenceturrets.client.AmethystCageRenderer;
import com.silenceturrets.client.BaseTurretRenderer;
import com.silenceturrets.client.FieldOrbRenderer;
import com.silenceturrets.client.TurretProjectileRenderer;
import com.silenceturrets.client.TurretScreen;
import com.silenceturrets.client.TurretSubmarineRenderer;
import com.silenceturrets.client.model.PortedProjectileModels;
import com.silenceturrets.client.model.PortedTurretModels;
import com.silenceturrets.registry.ModContent;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.gui.screens.MenuScreens;

public final class SilenceTurretsFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        MenuScreens.register(ModContent.TURRET_MENU.get(), TurretScreen::new);
        for (PortedTurretModels.ModelEntry entry : PortedTurretModels.all().values()) {
            EntityModelLayerRegistry.registerModelLayer(entry.layer(), entry.supplier()::get);
        }
        for (PortedProjectileModels.ModelEntry entry : PortedProjectileModels.all().values()) {
            EntityModelLayerRegistry.registerModelLayer(entry.layer(), entry.supplier()::get);
        }
        EntityRendererRegistry.register(ModContent.TURRET_ENTITY.get(), BaseTurretRenderer::new);
        EntityRendererRegistry.register(ModContent.TURRET_PROJECTILE.get(), TurretProjectileRenderer::new);
        EntityRendererRegistry.register(ModContent.FIELD_ORB_ENTITY.get(), FieldOrbRenderer::new);
        EntityRendererRegistry.register(ModContent.SUBMARINE_ENTITY.get(), TurretSubmarineRenderer::new);
        EntityRendererRegistry.register(ModContent.AMETHYST_CAGE_ENTITY.get(), AmethystCageRenderer::new);
    }
}
