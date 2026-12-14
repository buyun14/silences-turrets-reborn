package com.silenceturrets.client;

import com.silenceturrets.turret.data.TurretDefinitions;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class TurretRenderState extends LivingEntityRenderState {
    public Identifier texture = TurretDefinitions.CANNON_LV1.textureId();
}
