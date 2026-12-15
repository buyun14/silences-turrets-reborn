package com.silenceturrets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.model.PortedProjectileModels;
import com.silenceturrets.turret.entity.FieldOrbEntity;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Renders spinning luminous plasma cores for Ball Lightning and dark void singularities for Black Hole orbs.
 */
public class FieldOrbRenderer extends EntityRenderer<FieldOrbEntity> {
    private static final ResourceLocation PLASMA_CORE = SilenceTurrets.id("textures/entity/projectile/plasma_orb.png");
    private static final ResourceLocation BLACK_HOLE_CORE = SilenceTurrets.id("textures/entity/projectile/black_hole_core.png");

    private final OrbCubeModel orbModel;

    public FieldOrbRenderer(EntityRendererProvider.Context context) {
        super(context);
        PortedProjectileModels.ModelEntry entry = PortedProjectileModels.all().get(SilenceTurrets.id("cannonball"));
        this.orbModel = new OrbCubeModel(context.bakeLayer(entry.layer()));
    }

    @Override
    public ResourceLocation getTextureLocation(FieldOrbEntity entity) {
        return entity.getKind() == FieldOrbEntity.KIND_BLACK_HOLE ? BLACK_HOLE_CORE : PLASMA_CORE;
    }

    @Override
    public void render(FieldOrbEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.25F, 0.0F);
        float spinDeg = (entity.tickCount + partialTick) * 14.0F;
        poseStack.mulPose(Axis.YP.rotationDegrees(spinDeg));
        poseStack.mulPose(Axis.XP.rotationDegrees(spinDeg * 0.65F));
        int kind = entity.getKind();
        boolean isBlackHole = (kind == FieldOrbEntity.KIND_BLACK_HOLE);
        float scale = isBlackHole ? 1.55F : (kind == FieldOrbEntity.KIND_STATIONARY_LIGHTNING ? 1.05F : 1.35F);
        poseStack.scale(scale, scale, scale);
        orbModel.renderToBuffer(
                poseStack,
                buffer.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(entity))),
                packedLight,
                OverlayTexture.NO_OVERLAY,
                1.0F, 1.0F, 1.0F, 1.0F
        );
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private static final class OrbCubeModel extends Model {
        private final ModelPart root;

        OrbCubeModel(ModelPart root) {
            super(RenderType::entityCutoutNoCull);
            this.root = root;
        }

        @Override
        public void renderToBuffer(PoseStack poseStack, VertexConsumer consumer, int packedLight, int packedOverlay, float r, float g, float b, float a) {
            root.render(poseStack, consumer, packedLight, packedOverlay, r, g, b, a);
        }
    }
}
