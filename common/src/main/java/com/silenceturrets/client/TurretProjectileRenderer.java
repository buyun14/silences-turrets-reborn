package com.silenceturrets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.silenceturrets.client.model.PortedProjectileModels;
import com.silenceturrets.turret.combat.ProjectileStyle;
import com.silenceturrets.turret.entity.TurretProjectileEntity;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Dynamic 3D projectile renderer switching cleanly across all 13 ported Blockbench projectile models
 * and 19 authentic textures with velocity alignment and spin animation.
 */
public class TurretProjectileRenderer extends EntityRenderer<TurretProjectileEntity, TurretProjectileRenderState> {
    private final Map<Identifier, StaticProjectileModel> models = new HashMap<>();
    private final StaticProjectileModel fallbackModel;

    public TurretProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
        StaticProjectileModel first = null;
        for (PortedProjectileModels.ModelEntry entry : PortedProjectileModels.all().values()) {
            StaticProjectileModel m = new StaticProjectileModel(context.bakeLayer(entry.layer()));
            this.models.put(entry.id(), m);
            if (first == null) {
                first = m;
            }
        }
        this.fallbackModel = first;
    }

    @Override
    public TurretProjectileRenderState createRenderState() {
        return new TurretProjectileRenderState();
    }

    @Override
    public void extractRenderState(TurretProjectileEntity entity, TurretProjectileRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        ProjectileStyle style = entity.getStyle();
        state.style = style;
        state.yRot = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());
        state.xRot = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        state.spinDegrees = style.spinDegreesPerTick() > 0.0F
                ? (entity.tickCount + partialTick) * style.spinDegreesPerTick()
                : 0.0F;
    }

    @Override
    public void submit(TurretProjectileRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        ProjectileStyle style = state.style;
        StaticProjectileModel model = models.getOrDefault(style.modelId(), fallbackModel);
        if (model == null) {
            return;
        }
        poseStack.pushPose();
        boolean isHorizontalDisc = (style == ProjectileStyle.GIANT_DART_1 || style == ProjectileStyle.GIANT_DART_2);
        if (isHorizontalDisc) {
            // Horizontal spinning sawblade discs (ModelGBiaopd / ModelGBiao2pd) rotate flat around Y without 90° arrow flip
            if (state.spinDegrees != 0.0F) {
                poseStack.rotateDegrees(Axis.YP, state.spinDegrees);
            }
        } else {
            // Match original Blockbench projectile orientation from JNPa2ProjectileRenderer
            poseStack.rotateDegrees(Axis.YP, state.yRot - 90.0F);
            poseStack.rotateDegrees(Axis.ZP, 90.0F + state.xRot);
            if (state.spinDegrees != 0.0F) {
                poseStack.rotateDegrees(Axis.YP, state.spinDegrees);
            }
        }
        float s = style.scale();
        if (s != 1.0F) {
            poseStack.scale(s, s, s);
        }
        collector.submitModel(
                model,
                state,
                poseStack,
                RenderTypes.entityCutout(style.textureId()),
                state.lightCoords,
                OverlayTexture.NO_OVERLAY,
                state.outlineColor
        );
        if (style == ProjectileStyle.GIANT_DART_2) {
            collector.order(1).submitModel(
                    model,
                    state,
                    poseStack,
                    RenderTypes.eyes(com.silenceturrets.SilenceTurrets.id("textures/entity/projectile/giant_dart_2_glow.png")),
                    state.lightCoords,
                    OverlayTexture.NO_OVERLAY,
                    state.outlineColor
            );
        }
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    private static final class StaticProjectileModel extends Model<TurretProjectileRenderState> {
        StaticProjectileModel(ModelPart root) {
            super(root, RenderTypes::entityCutout);
        }
    }
}
