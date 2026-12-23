package com.silenceturrets.mixin.client;

import com.silenceturrets.client.drone.ClientDronePilotManager;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Abyss 1.1.0 treats any non-player living camera as a leftover possession
 * on each client tick. Exempt only the drone actually owned by the FPV session.
 */
@Pseudo
@Mixin(targets = "net.yezon.theabyss.possession.client.PossessionClient", remap = false)
public abstract class TheAbyssPilotCompatMixin {
    @Inject(method = "isOurOldMob(Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"),
            cancellable = true, require = 0, remap = false)
    private static void silenceTurrets$keepPilotCamera(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (ClientDronePilotManager.isPilotingEntity(entity)) {
            cir.setReturnValue(false);
        }
    }
}
