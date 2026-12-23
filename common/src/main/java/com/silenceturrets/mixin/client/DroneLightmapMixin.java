package com.silenceturrets.mixin.client;

import com.silenceturrets.client.drone.ClientDronePilotManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LightTexture.class)
public abstract class DroneLightmapMixin {
    // Vanilla 1.20.1 and 1.21.1 store the final night vision / conduit scale in slot 8.
    @ModifyVariable(method = "updateLightTexture", at = @At("LOAD"), index = 8)
    private float silenceTurrets$applySensor(float vanilla) {
        return ClientDronePilotManager.telemetry().nightVision()
                && ClientDronePilotManager.isPilotingEntity(Minecraft.getInstance().getCameraEntity())
                ? 1.0F : vanilla;
    }
}
