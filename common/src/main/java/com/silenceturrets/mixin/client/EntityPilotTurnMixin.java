package com.silenceturrets.mixin.client;

import com.silenceturrets.client.drone.ClientDronePilotManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Redirects local player mouse turning directly to the piloted Companion Drone
 * for zero-latency 144Hz FPV camera rotation without spinning the player body.
 */
@Mixin(Entity.class)
public abstract class EntityPilotTurnMixin {
    @Inject(method = "turn(DD)V", at = @At("HEAD"), cancellable = true)
    private void silenceTurrets$redirectPilotTurn(double yRot, double xRot, CallbackInfo ci) {
        if (ClientDronePilotManager.isPiloting() && (Object) this == Minecraft.getInstance().player) {
            ClientDronePilotManager.onMouseTurn(yRot, xRot);
            ci.cancel();
        }
    }
}
