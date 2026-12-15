package com.silenceturrets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.model.PortedTurretModels;
import com.silenceturrets.turret.entity.RollingLogEntity;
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

/**
 * Renders Clash Royale's iconic spinning spiked 3D Rolling Timber Log!
 */
public class RollingLogRenderer extends EntityRenderer<RollingLogEntity, RollingLogRenderer.LogRenderState> {
    private static final Identifier TEXTURE = SilenceTurrets.id("textures/entity/turret/rolling_log.png");
    private final LogModel model;

    public RollingLogRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new LogModel(context.bakeLayer(PortedTurretModels.getOrDefault(SilenceTurrets.id("rolling_log")).layer()));
    }

    @Override
    public LogRenderState createRenderState() {
        return new LogRenderState();
    }

    @Override
    public void extractRenderState(RollingLogEntity entity, LogRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.travelYaw = entity.getTravelYaw();
        state.rollDegrees = (entity.tickCount + partialTick) * 26.0F;
    }

    @Override
    public void submit(LogRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.42F, 0.0F);
        poseStack.rotateDegrees(Axis.YP, state.travelYaw);
        poseStack.rotateDegrees(Axis.XP, state.rollDegrees);
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        collector.submitModel(
                model,
                state,
                poseStack,
                RenderTypes.entityCutout(TEXTURE),
                state.lightCoords,
                OverlayTexture.NO_OVERLAY,
                state.outlineColor
        );
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    public static final class LogRenderState extends EntityRenderState {
        public float travelYaw = 0.0F;
        public float rollDegrees = 0.0F;
    }

    private static final class LogModel extends Model<LogRenderState> {
        LogModel(ModelPart root) {
            super(root, RenderTypes::entityCutout);
        }
    }
}
