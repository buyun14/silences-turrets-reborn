package com.silenceturrets.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Generic MC 26.3 EntityModel backed by any ported Blockbench LayerDefinition from PortedTurretModels.
 * Supports smooth turret aiming, Healing Pylon gyroscopes, and CoC Inferno Tower hovering Eye + Multi-Target Ring.
 */
public class DynamicTurretModel extends EntityModel<TurretRenderState> {
    private final List<ModelPart> yawParts;
    private final List<ModelPart> pitchParts;
    @Nullable
    private final ModelPart gyroX;
    @Nullable
    private final ModelPart gyroY;
    @Nullable
    private final ModelPart gyroY2;
    @Nullable
    private final ModelPart gyroZ;
    @Nullable
    private final ModelPart gyroY3;
    private final boolean isHealingGyro;
    @Nullable
    private final ModelPart infernoEye;
    @Nullable
    private final ModelPart infernoRing;
    private final boolean isInfernoSpire;
    @Nullable
    private final ModelPart alchemistVials;
    @Nullable
    private final ModelPart radarDish;
    @Nullable
    private final ModelPart rotorPart;
    @Nullable
    private final ModelPart wingsLeft;
    @Nullable
    private final ModelPart wingsRight;
    @Nullable
    private final ModelPart bannerPart;
    @Nullable
    private final ModelPart coilPart;

    public DynamicTurretModel(ModelPart root, List<String> yawNames, List<String> pitchNames) {
        super(root);
        this.yawParts = resolveParts(root, yawNames);
        this.pitchParts = resolveParts(root, pitchNames);
        this.gyroX = root.hasChild("X") ? root.getChild("X") : null;
        this.gyroY = root.hasChild("Y") ? root.getChild("Y") : null;
        this.gyroY2 = root.hasChild("Y2") ? root.getChild("Y2") : null;
        this.gyroZ = root.hasChild("Z") ? root.getChild("Z") : null;
        this.gyroY3 = root.hasChild("Y3") ? root.getChild("Y3") : null;
        this.isHealingGyro = (gyroY != null && (gyroX != null || gyroZ != null));
        this.infernoEye = root.hasChild("EYE") ? root.getChild("EYE") : null;
        this.infernoRing = root.hasChild("RING") ? root.getChild("RING") : null;
        this.isInfernoSpire = (infernoEye != null);
        this.alchemistVials = root.hasChild("VIALS") ? root.getChild("VIALS") : null;
        this.radarDish = root.hasChild("DISH") ? root.getChild("DISH") : null;
        this.rotorPart = root.hasChild("ROTOR") ? root.getChild("ROTOR") : null;
        this.wingsLeft = root.hasChild("WINGS_L") ? root.getChild("WINGS_L") : null;
        this.wingsRight = root.hasChild("WINGS_R") ? root.getChild("WINGS_R") : null;
        this.bannerPart = root.hasChild("BANNER") ? root.getChild("BANNER") : null;
        this.coilPart = root.hasChild("COIL") ? root.getChild("COIL") : null;
    }

    private static List<ModelPart> resolveParts(ModelPart root, List<String> names) {
        List<ModelPart> list = new ArrayList<>(names.size());
        for (String name : names) {
            if (root.hasChild(name)) {
                list.add(root.getChild(name));
            }
        }
        return list;
    }

    @Override
    public void setupAnim(TurretRenderState state) {
        super.setupAnim(state);
        if (isHealingGyro) {
            float spin = state.ageInTicks / 20.0F;
            if (gyroX != null) {
                gyroX.xRot = spin;
            }
            if (gyroY != null) {
                gyroY.yRot = spin;
            }
            if (gyroY2 != null) {
                gyroY2.yRot = spin;
            }
            if (gyroZ != null) {
                gyroZ.zRot = spin;
            }
            if (gyroY3 != null) {
                gyroY3.zRot = spin;
            }
            return;
        }
        if (isInfernoSpire) {
            float t = state.ageInTicks;
            float heat = state.infernoHeat;
            float bob = Mth.sin(t * 0.14F) * 0.45F;

            // Hovering Molten / Cryo Eye accelerates and pulses with beam heat!
            if (infernoEye != null) {
                infernoEye.y += bob;
                float eyeSpinSpeed = 0.055F + heat * 0.28F;
                infernoEye.yRot = t * eyeSpinSpeed;
                infernoEye.xRot = 0.35F + Mth.sin(t * (0.09F + heat * 0.16F)) * 0.28F;
                infernoEye.zRot = Mth.cos(t * (0.08F + heat * 0.14F)) * 0.22F;
                float eyeScale = 1.0F + heat * 0.22F + Mth.sin(t * 0.45F) * (0.04F + heat * 0.06F);
                infernoEye.xScale = eyeScale;
                infernoEye.yScale = eyeScale;
                infernoEye.zScale = eyeScale;
            }

            // Multi-Target orbital crystal ring expands horizontally; Single-Target tucks tightly into an angled lens!
            if (infernoRing != null) {
                infernoRing.y += bob * 0.6F;
                if (state.infernoMulti) {
                    infernoRing.xScale = 1.20F;
                    infernoRing.yScale = 1.20F;
                    infernoRing.zScale = 1.20F;
                    infernoRing.yRot = -t * (0.085F + heat * 0.10F);
                    infernoRing.xRot = Mth.sin(t * 0.07F) * 0.10F;
                    infernoRing.zRot = 0.0F;
                } else {
                    infernoRing.xScale = 0.60F;
                    infernoRing.yScale = 0.60F;
                    infernoRing.zScale = 0.60F;
                    infernoRing.yRot = -t * (0.07F + heat * 0.22F);
                    infernoRing.xRot = 0.55F;
                    infernoRing.zRot = 0.35F;
                }
            }
            return;
        }
        if (alchemistVials != null) {
            float t = state.ageInTicks;
            alchemistVials.yRot = t * 0.075F;
            alchemistVials.y += Mth.sin(t * 0.14F) * 0.65F;
            return;
        }
        if (radarDish != null) {
            float t = state.ageInTicks;
            radarDish.yRot = t * 0.095F;
            radarDish.xRot = -0.22F + Mth.sin(t * 0.06F) * 0.10F;
            return;
        }
        float t = state.ageInTicks;
        if (rotorPart != null) {
            rotorPart.yRot = t * 0.35F;
        }
        if (bannerPart != null) {
            bannerPart.zRot = Mth.sin(t * 0.12F) * 0.16F;
        }
        if (wingsLeft != null && wingsRight != null) {
            boolean awakened = state.specialState > 0;
            float spread = awakened ? 0.55F + Mth.sin(t * 0.18F) * 0.08F : -0.35F;
            wingsLeft.zRot = -spread;
            wingsRight.zRot = spread;
        }
        if (coilPart != null) {
            float charge = state.specialState / 3.0F;
            coilPart.yRot = t * (0.04F + charge * 0.32F);
            float pulse = 1.0F + charge * 0.18F + Mth.sin(t * 0.45F) * 0.04F * charge;
            coilPart.xScale = pulse;
            coilPart.yScale = pulse;
            coilPart.zScale = pulse;
        }
        float yawRad = state.yRot * ((float) Math.PI / 180.0F);
        float pitchRad = state.xRot * ((float) Math.PI / 180.0F);
        for (ModelPart part : yawParts) {
            part.yRot = yawRad;
        }
        for (ModelPart part : pitchParts) {
            part.xRot = pitchRad;
        }
    }
}
