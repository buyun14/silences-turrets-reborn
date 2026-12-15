package com.silenceturrets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.model.PortedProjectileModels;
import com.silenceturrets.turret.entity.FieldOrbEntity;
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
 * Renders spinning luminous plasma cores for Ball Lightning and dark void singularities for Black Hole orbs.
 */
public class FieldOrbRenderer extends EntityRenderer<FieldOrbEntity, FieldOrbRenderer.OrbRenderState> {
    private static final Identifier PLASMA_CORE = SilenceTurrets.id("textures/entity/projectile/plasma_orb.png");
    private static final Identifier BLACK_HOLE_CORE = SilenceTurrets.id("textures/entity/projectile/black_hole_core.png");

    private final OrbCubeModel orbModel;

    public FieldOrbRenderer(EntityRendererProvider.Context context) {
        super(context);
        PortedProjectileModels.ModelEntry entry = PortedProjectileModels.all().get(SilenceTurrets.id("cannonball"));
        this.orbModel = new OrbCubeModel(context.bakeLayer(entry.layer()));
    }

    @Override
    public OrbRenderState createRenderState() {
        return new OrbRenderState();
    }

    @Override
    public void extractRenderState(FieldOrbEntity entity, OrbRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.kind = entity.getKind();
        state.spinDeg = (entity.tickCount + partialTick) * 14.0F;
    }

    @Override
    public void submit(OrbRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.25F, 0.0F);
        poseStack.rotateDegrees(Axis.YP, state.spinDeg);
        poseStack.rotateDegrees(Axis.XP, state.spinDeg * 0.65F);
        boolean isBlackHole = (state.kind == FieldOrbEntity.KIND_BLACK_HOLE);
        float scale = isBlackHole ? 1.55F : (state.kind == FieldOrbEntity.KIND_STATIONARY_LIGHTNING ? 1.05F : 1.35F);
        poseStack.scale(scale, scale, scale);
        collector.submitModel(
                orbModel,
                state,
                poseStack,
                isBlackHole ? RenderTypes.entityCutout(BLACK_HOLE_CORE) : RenderTypes.eyes(PLASMA_CORE),
                state.lightCoords,
                OverlayTexture.NO_OVERLAY,
                state.outlineColor
        );
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    public static final class OrbRenderState extends EntityRenderState {
        public int kind = FieldOrbEntity.KIND_BLACK_HOLE;
        public float spinDeg = 0.0F;
    }

    private static final class OrbCubeModel extends Model<OrbRenderState> {
        OrbCubeModel(ModelPart root) {
            super(root, RenderTypes::entityCutout);
        }
    }
}
