package com.silenceturrets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.model.PortedTurretModels;
import com.silenceturrets.turret.entity.RollingLogEntity;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Renders Clash Royale's iconic spinning spiked 3D Rolling Timber Log!
 */
public class RollingLogRenderer extends EntityRenderer<RollingLogEntity> {
    private static final ResourceLocation TEXTURE = SilenceTurrets.id("textures/entity/turret/rolling_log.png");
    private final LogModel model;

    public RollingLogRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new LogModel(context.bakeLayer(PortedTurretModels.getOrDefault(SilenceTurrets.id("rolling_log")).layer()));
    }

    @Override
    public ResourceLocation getTextureLocation(RollingLogEntity entity) {
        return TEXTURE;
    }

    @Override
    public void render(RollingLogEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.42F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(entity.getTravelYaw()));
        poseStack.mulPose(Axis.XP.rotationDegrees((entity.tickCount + partialTick) * 26.0F));
        poseStack.scale(-1.0F, -1.0F, 1.0F);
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

    private static final class LogModel extends Model {
        private final ModelPart root;

        LogModel(ModelPart root) {
            super(RenderType::entityCutoutNoCull);
            this.root = root;
        }

        @Override
        public void renderToBuffer(PoseStack poseStack, VertexConsumer consumer, int packedLight, int packedOverlay, float r, float g, float b, float a) {
            root.render(poseStack, consumer, packedLight, packedOverlay, r, g, b, a);
        }
    }
}
