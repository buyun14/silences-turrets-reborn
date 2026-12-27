package com.silenceturrets.client;

import com.silenceturrets.turret.combat.ProjectileStyle;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

public class TurretProjectileRenderState extends EntityRenderState {
    public net.minecraft.world.phys.Vec3 droneTrail;
    public int droneColor;
    public ProjectileStyle style = ProjectileStyle.CANNONBALL;
    public float yRot;
    public float xRot;
    public float spinDegrees;
    public int shockwaveAge = 0;
    public float shockwaveRadius = 5.2F;
    public boolean shockwaveCryo = false;
    public float partialTick = 0.0F;
}
