package com.silenceturrets.mixin.client;

import com.silenceturrets.client.drone.ClientDronePilotManager;
import com.silenceturrets.drone.Flight;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Vanilla exposes yaw/pitch only. Apply bank before Camera computes its basis vectors. */
@Mixin(Camera.class)
abstract class DroneCameraMixin {
    @ModifyArg(method = "setRotation(FF)V", at = @At(value = "INVOKE",
            target = "Lorg/joml/Quaternionf;rotationYXZ(FFF)Lorg/joml/Quaternionf;"), index = 2)
    private float turrets$bank(float original) {
        return ClientDronePilotManager.isPilotingEntity(((Camera) (Object) this).getEntity()) && Minecraft.getInstance().options.getCameraType().isFirstPerson()
                ? -ClientDronePilotManager.controls.pose.roll() * Flight.RAD : original;
    }

    @ModifyVariable(method = "setPosition(Lnet/minecraft/world/phys/Vec3;)V", at = @At("HEAD"), argsOnly = true)
    private Vec3 turrets$position(Vec3 position) {
        return ClientDronePilotManager.isPilotingEntity(((Camera) (Object) this).getEntity())
                && Minecraft.getInstance().options.getCameraType().isFirstPerson()
                ? ClientDronePilotManager.prediction.cameraPosition().add(0, 0.34, 0) : position;
    }
}
