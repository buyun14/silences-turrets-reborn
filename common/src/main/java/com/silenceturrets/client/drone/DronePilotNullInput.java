package com.silenceturrets.client.drone;

import net.minecraft.client.player.ClientInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;

/**
 * Frozen empty ClientInput installed on LocalPlayer during Drone FPV piloting
 * so the player's physical body stays safely stationary until exiting FPV.
 */
public final class DronePilotNullInput extends ClientInput {
    @Override
    public void tick() {
        this.keyPresses = Input.EMPTY;
        this.moveVector = Vec2.ZERO;
    }
}
