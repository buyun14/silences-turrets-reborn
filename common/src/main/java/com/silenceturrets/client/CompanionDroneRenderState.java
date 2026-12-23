package com.silenceturrets.client;

import com.silenceturrets.SilenceTurrets;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Render state snapshot for CompanionDroneEntity powering dynamic 3D model selection,
 * velocity-based quadcopter pitch/roll banking, emissive glowmasks, and 3D laser/heal beams.
 */
public class CompanionDroneRenderState extends LivingEntityRenderState {
    public Identifier modelId = SilenceTurrets.id("assault_hummingbird");
    public Identifier texture = SilenceTurrets.id("textures/entity/drone/assault_hummingbird.png");
    public Identifier glowTexture = SilenceTurrets.id("textures/entity/drone/assault_hummingbird_glow.png");
    public float modelScale = 0.88F;
    public float tiltPitchDeg = 0.0F;
    public float tiltRollDeg = 0.0F;
    @Nullable
    public Vec3 beamTargetOffset = null;
    public int beamColorRgb = 0xFF8C2E;
    public boolean hideBodyForFirstPersonFpv = false;
}
