package com.silenceturrets.mixin.client;

import com.silenceturrets.client.drone.ClientDronePilotManager;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Suppresses physical player arm swings and held-item usage while piloting a drone,
 * since attack/use inputs are routed to the drone's weapons and remote interaction.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftPilotInputMixin {
    @Inject(method = "startAttack()Z", at = @At("HEAD"), cancellable = true)
    private void silenceTurrets$blockAttackWhilePiloting(CallbackInfoReturnable<Boolean> cir) {
        if (ClientDronePilotManager.isPiloting()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "continueAttack(Z)V", at = @At("HEAD"), cancellable = true)
    private void silenceTurrets$blockContinueAttackWhilePiloting(boolean leftClick, CallbackInfo ci) {
        if (ClientDronePilotManager.isPiloting()) {
            ci.cancel();
        }
    }

    @Inject(method = "startUseItem()V", at = @At("HEAD"), cancellable = true)
    private void silenceTurrets$blockUseWhilePiloting(CallbackInfo ci) {
        if (ClientDronePilotManager.isPiloting()) {
            ci.cancel();
        }
    }
}
