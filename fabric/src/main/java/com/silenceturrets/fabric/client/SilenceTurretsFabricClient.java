package com.silenceturrets.fabric.client;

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
        MenuScreens.register(ModContent.TURRET_MENU.get(), TurretScreen::new);

        HudRenderCallback.EVENT.register(TurretTacticalHud::render);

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

        BlockEntityRenderers.register(ModContent.CATALYST_FIELD_BE.get(), CatalystFieldRenderer::new);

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
    }
}
