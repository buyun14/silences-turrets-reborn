package com.silenceturrets.mixin.client;

import com.silenceturrets.client.drone.ClientDronePilotManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightmapRenderStateExtractor.class)
public abstract class DroneLightmapMixin {
    // Apply the server-authorized sensor to the camera only. Short potion effects pulse.
    @Inject(method = "extract", at = @At("TAIL"))
    private void silenceTurrets$applySensor(LightmapRenderState state, float partialTick, CallbackInfo ci) {
        if (ClientDronePilotManager.telemetry().nightVision()
                && ClientDronePilotManager.isPilotingEntity(Minecraft.getInstance().getCameraEntity())) {
            state.nightVisionEffectIntensity = 1.0F;
        }
    }
}
