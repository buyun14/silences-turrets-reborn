package com.silenceturrets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.model.PortedTurretModels;
import com.silenceturrets.turret.entity.SpikePileEntity;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Renders BTD6 Spike Factory ground caltrop piles, scaling height dynamically with remaining charges
 * and switching textures by variant (Steel / Explosive / Frost / Acid)!
 */
public class SpikePileRenderer extends EntityRenderer<SpikePileEntity, SpikePileRenderer.SpikeRenderState> {
    private static final Identifier[] TEXTURES = {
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
    public SpikeRenderState createRenderState() {
        return new SpikeRenderState();
    }

    @Override
    public void extractRenderState(SpikePileEntity entity, SpikeRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.charges = entity.getCharges();
        state.variant = Mth.clamp(entity.getVariant(), 0, TEXTURES.length - 1);
    }

    @Override
    public void submit(SpikeRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        float heightScale = 0.45F + 0.65F * Mth.clamp(state.charges / 10.0F, 0.1F, 1.2F);
        poseStack.translate(0.0F, 1.5F * heightScale, 0.0F);
        poseStack.scale(-1.0F, -heightScale, 1.0F);
        Identifier tex = TEXTURES[state.variant];
        collector.submitModel(
                model,
                state,
                poseStack,
                RenderTypes.entityCutout(tex),
                state.lightCoords,
                OverlayTexture.NO_OVERLAY,
                state.outlineColor
        );
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    public static final class SpikeRenderState extends EntityRenderState {
        public int charges = 10;
        public int variant = 0;
    }

    private static final class SpikeModel extends Model<SpikeRenderState> {
        SpikeModel(ModelPart root) {
            super(root, RenderTypes::entityCutout);
        }
    }
}
