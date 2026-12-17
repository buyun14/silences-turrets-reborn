package com.silenceturrets.client;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.turret.data.TurretDefinitions;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class TurretRenderState extends LivingEntityRenderState {
    public Identifier texture = TurretDefinitions.CANNON_LV1.textureId();
    @Nullable
    public Identifier glowTexture = null;
    public Identifier modelId = SilenceTurrets.id("cannon_level1");
    public boolean shakingLowHealth = false;
    public float dynamicShadowRadius = 0.55F;

    // Inferno Tower (Molten / Cryo) live client beam & animation state
    public boolean infernoTower = false;
    public boolean infernoMulti = false;
    public boolean infernoCryo = false;
    public float infernoHeat = 0.0F;
    public int infernoTier = 1;
    public double infernoEyeHeight = 1.3125;
    public final List<Vec3> infernoBeamTargets = new ArrayList<>();
    public int specialState = 0;

    // Eagle Artillery flagship 3x3 monument animation & 3D targeting reticle state
    public boolean eagleArtillery = false;
    public int eagleTier = 1;
    public int eagleRecoilTicksAgo = 999;
    @Nullable
    public Vec3 eagleLockOffset = null;

    // Tactical 3D ground range / aura / blind-zone ring projection
    public boolean showRangeOverlay = false;
    public float overlayOuterRadius = 0.0F;
    public float overlayInnerRadius = 0.0F;
    public int overlayOuterColor = 0xFF4EE2EC;
    public int overlayInnerColor = 0xFFFF5C6A;

    // Magnetic Disarmer hovering stripped enemy equipment (3D spin + containment halo)
    public final ItemStackRenderState magnetHeldItemState = new ItemStackRenderState();
}
