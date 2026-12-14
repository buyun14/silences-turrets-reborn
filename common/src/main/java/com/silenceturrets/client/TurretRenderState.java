package com.silenceturrets.client;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.turret.data.TurretDefinitions;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

public class TurretRenderState extends LivingEntityRenderState {
    public Identifier texture = TurretDefinitions.CANNON_LV1.textureId();
    @Nullable
    public Identifier glowTexture = null;
    public Identifier modelId = SilenceTurrets.id("cannon_level1");
    public boolean shakingLowHealth = false;
    public float dynamicShadowRadius = 0.55F;
}
