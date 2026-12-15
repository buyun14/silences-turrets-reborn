package com.silenceturrets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.model.PortedProjectileModels;
import com.silenceturrets.turret.entity.AmethystCageEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Renders the 3D Spooky Amethyst crystal prison using the authentic ported ModelZJ1 geometry
 * and zj1.png texture with hit-shake animation feedback.
 */
public class AmethystCageRenderer extends MobRenderer<AmethystCageEntity, AmethystCageRenderer.CageModel> {
    private static final ResourceLocation CAGE_TEXTURE = SilenceTurrets.id("textures/entity/projectile/amethyst_shard.png");

    public AmethystCageRenderer(EntityRendererProvider.Context context) {
        super(context, bakeModel(context), 0.6F);
    }

    private static CageModel bakeModel(EntityRendererProvider.Context context) {
        PortedProjectileModels.ModelEntry entry = PortedProjectileModels.getOrDefault(SilenceTurrets.id("amethyst_cage"));
        return new CageModel(context.bakeLayer(entry.layer()));
    }

    @Override
    public ResourceLocation getTextureLocation(AmethystCageEntity entity) {
        return CAGE_TEXTURE;
    }

    @Override
    protected boolean isShaking(AmethystCageEntity entity) {
        return entity.isShakingCrystal();
    }

    @Override
    protected void scale(AmethystCageEntity entity, PoseStack poseStack, float partialTick) {
        if (entity.isShakingCrystal()) {
            float jitter = (float) Math.sin(entity.tickCount * 2.4F) * 0.04F;
            poseStack.translate(jitter, 0.0F, -jitter);
        }
    }

    public static final class CageModel extends EntityModel<AmethystCageEntity> {
        private final ModelPart root;

        public CageModel(ModelPart root) {
            this.root = root;
        }

        @Override
        public void setupAnim(AmethystCageEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
            // Static crystal cage: no animation parts.
        }

        @Override
        public void renderToBuffer(PoseStack poseStack, VertexConsumer consumer, int packedLight, int packedOverlay, float r, float g, float b, float a) {
            root.render(poseStack, consumer, packedLight, packedOverlay, r, g, b, a);
        }
    }
}
