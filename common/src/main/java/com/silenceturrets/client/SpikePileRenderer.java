package com.silenceturrets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.model.PortedTurretModels;
import com.silenceturrets.turret.entity.SpikePileEntity;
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
 * Renders BTD6 Spike Factory ground caltrop piles, scaling height dynamically with remaining charges
 * and switching textures by variant (Steel / Explosive / Frost / Acid)!
 */
public class SpikePileRenderer extends EntityRenderer<SpikePileEntity> {
    private static final ResourceLocation[] TEXTURES = {
            SilenceTurrets.id("textures/entity/turret/spike_pile_steel.png"),
            SilenceTurrets.id("textures/entity/turret/spike_pile_explosive.png"),
            SilenceTurrets.id("textures/entity/turret/spike_pile_frost.png"),
            SilenceTurrets.id("textures/entity/turret/spike_pile_acid.png")
    };
    private final SpikeModel model;

    public SpikePileRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new SpikeModel(context.bakeLayer(PortedTurretModels.getOrDefault(SilenceTurrets.id("spike_pile")).layer()));
    }

    @Override
    public ResourceLocation getTextureLocation(SpikePileEntity entity) {
        return TEXTURES[Mth.clamp(entity.getVariant(), 0, TEXTURES.length - 1)];
    }

    @Override
    public void render(SpikePileEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        float heightScale = 0.45F + 0.65F * Mth.clamp(entity.getCharges() / 10.0F, 0.1F, 1.2F);
        poseStack.translate(0.0F, 1.5F * heightScale, 0.0F);
        poseStack.scale(-1.0F, -heightScale, 1.0F);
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

    private static final class SpikeModel extends Model {
        private final ModelPart root;

        SpikeModel(ModelPart root) {
            super(RenderType::entityCutoutNoCull);
            this.root = root;
        }

        @Override
        public void renderToBuffer(PoseStack poseStack, VertexConsumer consumer, int packedLight, int packedOverlay, float r, float g, float b, float a) {
            root.render(poseStack, consumer, packedLight, packedOverlay, r, g, b, a);
        }
    }
}
