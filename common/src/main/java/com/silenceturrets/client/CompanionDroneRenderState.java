package com.silenceturrets.client;

import com.silenceturrets.SilenceTurrets;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Render state snapshot for CompanionDroneEntity powering dynamic 3D model selection,
 * velocity-based quadcopter pitch/roll banking, emissive glowmasks, and 3D laser/heal beams.
 */
public class CompanionDroneRenderState {
    public float ageInTicks;
    public ResourceLocation modelId = SilenceTurrets.id("assault_hummingbird");
    public ResourceLocation texture = SilenceTurrets.id("textures/entity/drone/assault_hummingbird.png");
    public ResourceLocation glowTexture = SilenceTurrets.id("textures/entity/drone/assault_hummingbird_glow.png");
    public float modelScale = 0.88F;
    public float tiltPitchDeg = 0.0F;
    public float tiltRollDeg = 0.0F;
    @Nullable
    public Vec3 beamTargetOffset = null;
    public int beamColorRgb = 0xFF8C2E;
    public boolean hideBodyForFirstPersonFpv = false;
}
