package com.silenceturrets.client;

import com.silenceturrets.turret.combat.ProjectileStyle;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

public class TurretProjectileRenderState extends EntityRenderState {
    public ProjectileStyle style = ProjectileStyle.CANNONBALL;
    public float yRot;
    public float xRot;
    public float spinDegrees;
}
