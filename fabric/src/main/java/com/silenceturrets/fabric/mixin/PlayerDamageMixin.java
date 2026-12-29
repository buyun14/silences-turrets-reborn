package com.silenceturrets.fabric.mixin;

import com.silenceturrets.drone.DronePilotManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 1.20.1 Fabric API lacks AFTER_DAMAGE.
@Mixin(ServerPlayer.class)
abstract class PlayerDamageMixin {
    @Inject(method = "hurt", at = @At("RETURN"))
    private void silenceTurrets$afterDamage(DamageSource source, float amount, CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValueZ()) {
             ServerPlayer player = (ServerPlayer) (Object) this;
             com.silenceturrets.drone.station.Retaliation.hit(player.serverLevel(), player.getUUID(), source, amount);
             DronePilotManager.onPlayerDamaged(player, amount);
         }
    }
}
