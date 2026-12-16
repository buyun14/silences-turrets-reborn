package com.silenceturrets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Generic MC 1.21.1 EntityModel backed by any ported Blockbench LayerDefinition from PortedTurretModels.
 * Supports smooth turret aiming, Healing Pylon gyroscopes, and CoC Inferno Tower hovering Eye + Multi-Target Ring.
 */
public class DynamicTurretModel extends EntityModel<BaseTurretEntity> {
    private final ModelPart root;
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
    private final ModelPart wingLeftOuter;
    @Nullable
    private final ModelPart wingRightOuter;
    @Nullable
    private final ModelPart eagleHead;
    @Nullable
    private final ModelPart eagleBeakLower;
    @Nullable
    private final ModelPart eagleBarrel;
    @Nullable
    private final ModelPart eagleReactor;
    @Nullable
    private final ModelPart eagleCrownHalo;
    private final boolean isEagleMonument;
    @Nullable
    private final ModelPart bannerPart;
    @Nullable
    private final ModelPart coilPart;
    @Nullable
    private final ModelPart fanPart;
    @Nullable
    private final ModelPart orbitPart;

    public DynamicTurretModel(ModelPart root, List<String> yawNames, List<String> pitchNames) {
        this.root = root;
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
        this.rotorPart = findChildDeep(root, "ROTOR");
        this.wingsLeft = root.hasChild("WINGS_L") ? root.getChild("WINGS_L") : null;
        this.wingsRight = root.hasChild("WINGS_R") ? root.getChild("WINGS_R") : null;
        this.wingLeftOuter = (this.wingsLeft != null && this.wingsLeft.hasChild("WING_L_OUTER"))
                ? this.wingsLeft.getChild("WING_L_OUTER") : null;
        this.wingRightOuter = (this.wingsRight != null && this.wingsRight.hasChild("WING_R_OUTER"))
                ? this.wingsRight.getChild("WING_R_OUTER") : null;
        this.eagleHead = root.hasChild("EAGLE_HEAD") ? root.getChild("EAGLE_HEAD") : null;
        this.eagleBeakLower = (this.eagleHead != null && this.eagleHead.hasChild("BEAK_LOWER"))
                ? this.eagleHead.getChild("BEAK_LOWER") : null;
        this.eagleBarrel = root.hasChild("BARREL") ? root.getChild("BARREL") : null;
        this.eagleReactor = root.hasChild("REACTOR_CORE") ? root.getChild("REACTOR_CORE") : null;
        this.eagleCrownHalo = (this.eagleReactor != null && this.eagleReactor.hasChild("CROWN_HALO"))
                ? this.eagleReactor.getChild("CROWN_HALO") : null;
        this.isEagleMonument = (this.eagleHead != null && this.eagleBarrel != null);
        this.bannerPart = findChildDeep(root, "BANNER");
        this.coilPart = findChildDeep(root, "COIL");
        this.fanPart = findChildDeep(root, "FAN");
        this.orbitPart = findChildDeep(root, "ORBIT");
    }

    @Nullable
    private static ModelPart findChildDeep(ModelPart parent, String name) {
        if (parent.hasChild(name)) {
            return parent.getChild(name);
        }
        for (String common : new String[] { "T", "P", "D", "ALL" }) {
            if (parent.hasChild(common)) {
                ModelPart sub = parent.getChild(common);
                if (sub.hasChild(name)) {
                    return sub.getChild(name);
                }
            }
        }
        return null;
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
    public void renderToBuffer(PoseStack poseStack, VertexConsumer consumer, int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, consumer, packedLight, packedOverlay, color);
    }

    @Override
    public void setupAnim(BaseTurretEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root.getAllParts().forEach(ModelPart::resetPose);

        if (isHealingGyro) {
            float spin = ageInTicks / 20.0F;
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
            float t = ageInTicks;
            float heat = entity.getInfernoHeat();
            boolean multi = entity.isInfernoMultiMode();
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
                if (multi) {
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
            float t = ageInTicks;
            alchemistVials.yRot = t * 0.075F;
            alchemistVials.y += Mth.sin(t * 0.14F) * 0.65F;
            return;
        }
        if (radarDish != null) {
            float t = ageInTicks;
            radarDish.yRot = t * 0.095F;
            radarDish.xRot = -0.22F + Mth.sin(t * 0.06F) * 0.10F;
            return;
        }
        float t = ageInTicks;
        if (fanPart != null) {
            fanPart.zRot = t * 0.28F;
        }
        if (orbitPart != null) {
            orbitPart.yRot = t * 0.09F;
            orbitPart.y += Mth.sin(t * 0.14F) * 0.45F;
        }
        if (rotorPart != null) {
            rotorPart.yRot = t * 0.35F;
        }
        if (bannerPart != null) {
            bannerPart.zRot = Mth.sin(t * 0.12F) * 0.16F;
        }
        if (isEagleMonument) {
            int phase = entity.getSpecialState(); // 0=DORMANT, 1=AWAKENING, 2=LOCKING, 3=FIRING
            int recoilTicksAgo = Math.max(0, entity.tickCount - entity.getEagleRecoilTick());
            float recoil = 0.0F;
            if (recoilTicksAgo >= 0 && recoilTicksAgo < 12) {
                float u = recoilTicksAgo / 12.0F;
                recoil = (1.0F - u) * (1.0F - u);
            }

            // Double-jointed majestic eagle wings
            float innerSpread;
            float outerFold;
            float sweepY;
            if (phase == 0) {
                innerSpread = -0.62F;
                outerFold = -0.58F;
                sweepY = -0.28F;
            } else if (phase == 1) {
                innerSpread = 0.34F + Mth.sin(t * 0.22F) * 0.12F;
                outerFold = 0.16F + Mth.sin(t * 0.22F - 0.5F) * 0.08F;
                sweepY = 0.14F;
            } else if (phase == 2) {
                innerSpread = 0.44F + Mth.sin(t * 0.48F) * 0.05F;
                outerFold = 0.22F + Mth.cos(t * 0.48F) * 0.04F;
                sweepY = 0.18F;
            } else {
                innerSpread = 0.52F + recoil * 0.24F + Mth.sin(t * 0.35F) * 0.04F;
                outerFold = 0.26F + recoil * 0.16F;
                sweepY = 0.22F + recoil * 0.14F;
            }
            if (wingsLeft != null) {
                wingsLeft.zRot = innerSpread;
                wingsLeft.yRot = sweepY;
            }
            if (wingsRight != null) {
                wingsRight.zRot = -innerSpread;
                wingsRight.yRot = -sweepY;
            }
            if (wingLeftOuter != null) {
                wingLeftOuter.zRot = outerFold;
            }
            if (wingRightOuter != null) {
                wingRightOuter.zRot = -outerFold;
            }

            // Sculpted Eagle Head & Articulated Screeching Beak
            if (eagleHead != null) {
                if (phase == 0) {
                    eagleHead.xRot = 0.24F + Mth.sin(t * 0.05F) * 0.03F;
                } else if (phase == 1) {
                    eagleHead.xRot = -0.26F + Mth.sin(t * 0.35F) * 0.06F;
                } else if (phase == 2) {
                    eagleHead.xRot = -0.14F;
                } else {
                    eagleHead.xRot = -0.28F - recoil * 0.18F;
                }
            }
            if (eagleBeakLower != null) {
                float beakOpen = switch (phase) {
                    case 0 -> 0.02F;
                    case 1 -> 0.44F + Mth.sin(t * 0.45F) * 0.08F;
                    case 2 -> 0.22F + Mth.sin(t * 0.35F) * 0.04F;
                    default -> 0.38F + recoil * 0.28F;
                };
                eagleBeakLower.xRot = beakOpen;
            }

            // Vertical Orbital Sky-Mortar Barrel Recoil Kick (+y = downward into cradle!)
            if (eagleBarrel != null) {
                eagleBarrel.y += recoil * 3.8F;
                float chargePulse = (phase >= 2) ? (1.0F + 0.025F * Mth.sin(t * 0.75F)) : 1.0F;
                eagleBarrel.xScale = chargePulse;
                eagleBarrel.zScale = chargePulse;
            }

            // Floating Spinning Orbital Reactor Core + Lv2 Counter-Rotating Halo
            if (eagleReactor != null) {
                float coreRaise = switch (phase) {
                    case 0 -> 3.6F;
                    case 1 -> 0.6F + Mth.sin(t * 0.20F) * 0.6F;
                    case 2 -> -0.8F + Mth.sin(t * 0.35F) * 0.5F;
                    default -> -1.4F + recoil * 2.2F;
                };
                eagleReactor.y += coreRaise;
                float spinSpeed = switch (phase) {
                    case 0 -> 0.03F;
                    case 1 -> 0.16F;
                    case 2 -> 0.28F;
                    default -> 0.38F;
                };
                eagleReactor.yRot = t * spinSpeed;
                eagleReactor.xRot = 0.42F + Mth.sin(t * spinSpeed * 0.7F) * 0.25F;
                float coreScale = (phase == 0) ? 0.65F : (1.0F + (phase >= 2 ? 0.18F : 0.06F) + recoil * 0.32F
                        + Mth.sin(t * 0.55F) * 0.06F);
                eagleReactor.xScale = coreScale;
                eagleReactor.yScale = coreScale;
                eagleReactor.zScale = coreScale;
                if (eagleCrownHalo != null) {
                    eagleCrownHalo.yRot = -t * (spinSpeed * 1.45F);
                    eagleCrownHalo.xRot = -0.35F;
                    eagleCrownHalo.zRot = Mth.sin(t * 0.12F) * 0.22F;
                }
            }
            return;
        }
        if (wingsLeft != null && wingsRight != null) {
            boolean awakened = entity.getSpecialState() > 0;
            float spread = awakened ? 0.55F + Mth.sin(t * 0.18F) * 0.08F : -0.35F;
            wingsLeft.zRot = -spread;
            wingsRight.zRot = spread;
        }
        if (coilPart != null) {
            float charge = entity.getSpecialState() / 3.0F;
            coilPart.yRot = t * (0.04F + charge * 0.32F);
            float pulse = 1.0F + charge * 0.18F + Mth.sin(t * 0.45F) * 0.04F * charge;
            coilPart.xScale = pulse;
            coilPart.yScale = pulse;
            coilPart.zScale = pulse;
        }
        float yawRad = netHeadYaw * ((float) Math.PI / 180.0F);
        float pitchRad = headPitch * ((float) Math.PI / 180.0F);
        for (ModelPart part : yawParts) {
            part.yRot = yawRad;
        }
        for (ModelPart part : pitchParts) {
            part.xRot = pitchRad;
        }
    }
}
