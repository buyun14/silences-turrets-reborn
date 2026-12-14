package com.silenceturrets.fabric.client;

import com.silenceturrets.client.BaseTurretRenderer;
import com.silenceturrets.client.TurretCubeModel;
import com.silenceturrets.client.TurretProjectileRenderer;
import com.silenceturrets.client.TurretScreen;
import com.silenceturrets.registry.ModContent;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.gui.screens.MenuScreens;

public final class SilenceTurretsFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        MenuScreens.register(ModContent.TURRET_MENU.get(), TurretScreen::new);
        EntityModelLayerRegistry.registerModelLayer(TurretCubeModel.LAYER_LOCATION, TurretCubeModel::createBodyLayer);
        EntityRendererRegistry.register(ModContent.TURRET_ENTITY.get(), BaseTurretRenderer::new);
        EntityRendererRegistry.register(ModContent.TURRET_PROJECTILE.get(), TurretProjectileRenderer::new);
    }
}
