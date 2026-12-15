package com.silenceturrets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.model.PortedTurretModels;
import com.silenceturrets.turret.entity.HijackedSoulEntity;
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
 * Renders the floating luminous Hijacked Soul (ModelSoul2 + hijacked_soul.png) with gentle bobbing and emissive glow.
 */
public class HijackedSoulRenderer extends EntityRenderer<HijackedSoulEntity, HijackedSoulRenderer.SoulRenderState> {
    private static final Identifier TEXTURE = SilenceTurrets.id("textures/entity/turret/hijacked_soul.png");
    private final SoulModel model;

    public HijackedSoulRenderer(EntityRendererProvider.Context context) {
        super(context);
        PortedTurretModels.ModelEntry entry = PortedTurretModels.getOrDefault(SilenceTurrets.id("hijacked_soul"));
        this.model = new SoulModel(context.bakeLayer(entry.layer()));
    }

    @Override
    public SoulRenderState createRenderState() {
        return new SoulRenderState();
    }

    @Override
    public void extractRenderState(HijackedSoulEntity entity, SoulRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.age = entity.tickCount + partialTick;
    }

    @Override
    public void submit(SoulRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        float bob = Mth.sin(state.age * 0.14F) * 0.12F;
        poseStack.translate(0.0F, 1.5F + bob, 0.0F);
        poseStack.scale(-1.2F, -1.2F, 1.2F);
        poseStack.rotateDegrees(Axis.YP, state.age * 3.5F);
        collector.submitModel(
                model,
                state,
                poseStack,
                RenderTypes.eyes(TEXTURE),
                state.lightCoords,
                OverlayTexture.NO_OVERLAY,
                state.outlineColor
        );
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    public static final class SoulRenderState extends EntityRenderState {
        public float age = 0.0F;
    }

    private static final class SoulModel extends Model<SoulRenderState> {
        SoulModel(ModelPart root) {
            super(root, RenderTypes::eyes);
        }
    }
}
