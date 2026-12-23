package com.silenceturrets.mixin.client;

import com.silenceturrets.client.drone.ClientDronePilotManager;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hides the player's first-person hand and held item while viewing through a drone FPV camera.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererPilotMixin {
    @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
    private void silenceTurrets$hideHandWhilePiloting(CallbackInfo ci) {
        if (ClientDronePilotManager.isPiloting()) {
            ci.cancel();
        }
    }
}
