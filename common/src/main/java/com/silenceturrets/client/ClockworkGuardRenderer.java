package com.silenceturrets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.model.PortedTurretModels;
import com.silenceturrets.turret.entity.ClockworkGuardEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Renders the miniature armored Clockwork Knight spawned by Clockwork Barracks!
 */
public class ClockworkGuardRenderer extends MobRenderer<ClockworkGuardEntity, ClockworkGuardRenderer.GuardModel> {
    private static final ResourceLocation TEXTURE = SilenceTurrets.id("textures/entity/turret/clockwork_guard.png");

    public ClockworkGuardRenderer(EntityRendererProvider.Context context) {
        super(context, new GuardModel(context.bakeLayer(PortedTurretModels.getOrDefault(SilenceTurrets.id("clockwork_guard")).layer())), 0.35F);
    }

    @Override
    public ResourceLocation getTextureLocation(ClockworkGuardEntity entity) {
        return TEXTURE;
    }

    public static final class GuardModel extends EntityModel<ClockworkGuardEntity> {
        private final ModelPart root;
        private final ModelPart leftLeg;
        private final ModelPart rightLeg;
        private final ModelPart swordArm;

        public GuardModel(ModelPart root) {
            this.root = root;
            this.leftLeg = root.hasChild("LLEG") ? root.getChild("LLEG") : null;
            this.rightLeg = root.hasChild("RLEG") ? root.getChild("RLEG") : null;
            this.swordArm = root.hasChild("SWORD_ARM") ? root.getChild("SWORD_ARM") : null;
        }

        @Override
        public void setupAnim(ClockworkGuardEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
            float walk = Mth.sin(limbSwing * 0.9F) * 0.7F * limbSwingAmount;
            if (leftLeg != null) leftLeg.xRot = walk;
            if (rightLeg != null) rightLeg.xRot = -walk;
            if (swordArm != null) {
                swordArm.xRot = -0.35F + Mth.sin(ageInTicks * 0.25F) * 0.15F - walk * 0.5F;
            }
        }

        @Override
        public void renderToBuffer(PoseStack poseStack, VertexConsumer consumer, int packedLight, int packedOverlay, float r, float g, float b, float a) {
            root.render(poseStack, consumer, packedLight, packedOverlay, r, g, b, a);
        }
    }
}
