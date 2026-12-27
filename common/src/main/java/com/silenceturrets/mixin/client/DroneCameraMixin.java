package com.silenceturrets.mixin.client;

import com.silenceturrets.client.drone.ClientDronePilotManager;
import com.silenceturrets.drone.Flight;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Vanilla exposes yaw/pitch only. Apply bank before Camera computes its basis vectors. */
@Mixin(Camera.class)
abstract class DroneCameraMixin {
    @Shadow public abstract Entity entity();
    @Shadow protected abstract void setPosition(Vec3 position);

    // NeoForge delegates to a three-angle overload. Fabric computes the basis in the vanilla method.
    @ModifyArg(method = {"setRotation(FF)V", "setRotation(FFF)V"}, at = @At(value = "INVOKE",
            target = "Lorg/joml/Quaternionf;rotationYXZ(FFF)Lorg/joml/Quaternionf;"), index = 2)
    private float turrets$bank(float original) {
        return ClientDronePilotManager.isPilotingEntity(entity()) && Minecraft.getInstance().options.getCameraType().isFirstPerson()
                ? -ClientDronePilotManager.controls.pose.roll() * Flight.RAD : original;
    }

    @Inject(method = "alignWithEntity", at = @At("RETURN"))
    private void turrets$position(float partialTick, CallbackInfo ci) {
        if (ClientDronePilotManager.isPilotingEntity(entity()) && Minecraft.getInstance().options.getCameraType().isFirstPerson())
            setPosition(ClientDronePilotManager.prediction.cameraPosition().add(0, 0.34, 0));
    }
}
