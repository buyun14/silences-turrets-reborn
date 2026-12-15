package com.silenceturrets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.model.PortedTurretModels;
import com.silenceturrets.turret.entity.HijackedSoulEntity;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Renders the floating luminous Hijacked Soul (ModelSoul2 + hijacked_soul.png) with gentle bobbing and emissive glow.
 */
public class HijackedSoulRenderer extends EntityRenderer<HijackedSoulEntity> {
    private static final ResourceLocation TEXTURE = SilenceTurrets.id("textures/entity/turret/hijacked_soul.png");
    private final SoulModel model;

    public HijackedSoulRenderer(EntityRendererProvider.Context context) {
        super(context);
        PortedTurretModels.ModelEntry entry = PortedTurretModels.getOrDefault(SilenceTurrets.id("hijacked_soul"));
        this.model = new SoulModel(context.bakeLayer(entry.layer()));
    }

    @Override
    public ResourceLocation getTextureLocation(HijackedSoulEntity entity) {
        return TEXTURE;
    }

    @Override
    public void render(HijackedSoulEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        float age = entity.tickCount + partialTick;
        float bob = Mth.sin(age * 0.14F) * 0.12F;
        poseStack.translate(0.0F, 1.5F + bob, 0.0F);
        poseStack.scale(-1.2F, -1.2F, 1.2F);
        poseStack.mulPose(Axis.YP.rotationDegrees(age * 3.5F));
        model.renderToBuffer(
                poseStack,
                buffer.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(entity))),
                packedLight,
                OverlayTexture.NO_OVERLAY,
                1.0F, 1.0F, 1.0F, 1.0F
        );
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private static final class SoulModel extends Model {
        private final ModelPart root;

        SoulModel(ModelPart root) {
            super(RenderType::entityCutoutNoCull);
            this.root = root;
        }

        @Override
        public void renderToBuffer(PoseStack poseStack, VertexConsumer consumer, int packedLight, int packedOverlay, float r, float g, float b, float a) {
            root.render(poseStack, consumer, packedLight, packedOverlay, r, g, b, a);
        }
    }
}
