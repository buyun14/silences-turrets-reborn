package com.silenceturrets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.model.PortedTurretModels;
import com.silenceturrets.turret.entity.TurretSubmarineEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Renders the rideable underwater defensive submarine using the authentic ported ModelQTt (128x128).
 */
public class TurretSubmarineRenderer extends MobRenderer<TurretSubmarineEntity, TurretSubmarineRenderer.SubmarineModel> {
    private static final ResourceLocation SUBMARINE_TEXTURE = SilenceTurrets.id("textures/entity/turret/submarine.png");
    private static final ResourceLocation SUBMARINE_MODEL_ID = SilenceTurrets.id("submarine");

    public TurretSubmarineRenderer(EntityRendererProvider.Context context) {
        super(context, bakeModel(context), 0.7F);
    }

    private static SubmarineModel bakeModel(EntityRendererProvider.Context context) {
        PortedTurretModels.ModelEntry entry = PortedTurretModels.getOrDefault(SUBMARINE_MODEL_ID);
        return new SubmarineModel(context.bakeLayer(entry.layer()));
    }

    @Override
    public ResourceLocation getTextureLocation(TurretSubmarineEntity entity) {
        return SUBMARINE_TEXTURE;
    }

    public static final class SubmarineModel extends EntityModel<TurretSubmarineEntity> {
        private final ModelPart root;

        public SubmarineModel(ModelPart root) {
            this.root = root;
        }

        @Override
        public void setupAnim(TurretSubmarineEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
            // Static hull: no animation parts.
        }

        @Override
        public void renderToBuffer(PoseStack poseStack, VertexConsumer consumer, int packedLight, int packedOverlay, float r, float g, float b, float a) {
            root.render(poseStack, consumer, packedLight, packedOverlay, r, g, b, a);
        }
    }
}
