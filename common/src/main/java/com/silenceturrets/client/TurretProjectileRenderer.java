package com.silenceturrets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.silenceturrets.SilenceTurrets;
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
    private static final Identifier BEAM_TEX = SilenceTurrets.id("textures/entity/projectile/inferno_beam.png");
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
        state.shockwaveAge = entity.getShockwaveAge();
        state.shockwaveRadius = entity.getShockwaveRadius();
        state.shockwaveCryo = entity.isShockwaveCryo();
        state.partialTick = partialTick;
        state.droneTrail = null;
        if (entity.getOwner() instanceof com.silenceturrets.drone.entity.CompanionDroneEntity drone) {
            var velocity = entity.getDeltaMovement();
            double speed = velocity.length();
            // Stop short of the shooter's camera on the first frame.
            double length = Math.min(style == ProjectileStyle.DART ? 1.05 : 1.85,
                    Math.max(0, speed * (entity.tickCount + partialTick) - .65));
            if (speed > .05 && length > .05) {
                state.droneTrail = velocity.scale(-length / speed);
                state.droneColor = style == ProjectileStyle.ELECTRO_BOLT ? 0xB39BFF : drone.getDefinition().accentRgb();
            }
        }
    }

    @Override
    public void submit(TurretProjectileRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.shockwaveAge > 0) {
            submitEagleShockwave(state, poseStack, collector);
            super.submit(state, poseStack, collector, camera);
            return;
        }
        ProjectileStyle style = state.style;
        if (state.droneTrail != null) DroneWeaponEffects.trail(state, poseStack, collector);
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

    /**
     * Renders a dramatic 3D expanding ground shockwave torus ring + vertical sky flash pillar on Eagle impact!
     */
    private void submitEagleShockwave(TurretProjectileRenderState state, PoseStack poseStack, SubmitNodeCollector collector) {
        float progress = Math.clamp((state.shockwaveAge - 1.0F + state.partialTick) / 14.0F, 0.0F, 1.0F);
        float eased = 1.0F - (1.0F - progress) * (1.0F - progress);
        float outerR = 0.55F + eased * state.shockwaveRadius;
        float ringWidth = 0.55F * (1.0F - progress * 0.45F);
        float innerR = Math.max(0.05F, outerR - ringWidth);
        int alpha = Math.clamp(Math.round(230.0F * (1.0F - progress)), 0, 255);
        int r = state.shockwaveCryo ? 128 : 255;
        int g = state.shockwaveCryo ? 240 : Math.clamp(Math.round(220 - progress * 120), 80, 255);
        int b = state.shockwaveCryo ? 255 : Math.clamp(Math.round(135 - progress * 100), 20, 255);

        final float fInner = innerR, fOuter = outerR;
        final int fR = r, fG = g, fB = b, fA = alpha;
        final float flashAlpha = Math.max(0.0F, 1.0F - progress * 2.4F);

        collector.order(2).submitCustomGeometry(poseStack, RenderTypes.beaconBeam(BEAM_TEX, true), (pose, consumer) -> {
            int segs = 32;
            float yFlat = 0.14F;
            float yWave = 0.48F * (1.0F - progress * 0.6F);
            for (int i = 0; i < segs; i++) {
                double a0 = (i / (double) segs) * Math.PI * 2.0;
                double a1 = ((i + 1) / (double) segs) * Math.PI * 2.0;
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                // Flat glowing shockwave ring (double-sided)
                emitQuad(pose, consumer,
                        c0 * fInner, yFlat, s0 * fInner,
                        c0 * fOuter, yFlat + yWave, s0 * fOuter,
                        c1 * fOuter, yFlat + yWave, s1 * fOuter,
                        c1 * fInner, yFlat, s1 * fInner,
                        fR, fG, fB, fA);
                // Vertical shockwave wall lip racing outward
                emitQuad(pose, consumer,
                        c0 * fOuter, yFlat, s0 * fOuter,
                        c0 * fOuter, yFlat + yWave * 1.4F, s0 * fOuter,
                        c1 * fOuter, yFlat + yWave * 1.4F, s1 * fOuter,
                        c1 * fOuter, yFlat, s1 * fOuter,
                        255, state.shockwaveCryo ? 250 : 238, state.shockwaveCryo ? 255 : 170, Math.round(fA * 0.75F));
            }
            // Brief vertical meteor impact flash pillar
            if (flashAlpha > 0.02F) {
                int pA = Math.clamp(Math.round(flashAlpha * 220.0F), 0, 255);
                float pW = 0.65F * flashAlpha;
                float pH = 18.0F;
                emitQuad(pose, consumer, -pW, 0.0F, 0.0F, pW, 0.0F, 0.0F, pW, pH, 0.0F, -pW, pH, 0.0F, 255, 250, 230, pA);
                emitQuad(pose, consumer, 0.0F, 0.0F, -pW, 0.0F, 0.0F, pW, 0.0F, pH, pW, 0.0F, pH, -pW, 255, 250, 230, pA);
            }
        });
    }

    private static void emitQuad(PoseStack.Pose pose, VertexConsumer c,
                                 float x0, float y0, float z0, float x1, float y1, float z1,
                                 float x2, float y2, float z2, float x3, float y3, float z3,
                                 int r, int g, int b, int a) {
        vtx(pose, c, x0, y0, z0, 0.0F, 0.0F, r, g, b, a);
        vtx(pose, c, x1, y1, z1, 1.0F, 0.0F, r, g, b, a);
        vtx(pose, c, x2, y2, z2, 1.0F, 1.0F, r, g, b, a);
        vtx(pose, c, x3, y3, z3, 0.0F, 1.0F, r, g, b, a);
        // Back face
        vtx(pose, c, x1, y1, z1, 1.0F, 0.0F, r, g, b, a);
        vtx(pose, c, x0, y0, z0, 0.0F, 0.0F, r, g, b, a);
        vtx(pose, c, x3, y3, z3, 0.0F, 1.0F, r, g, b, a);
        vtx(pose, c, x2, y2, z2, 1.0F, 1.0F, r, g, b, a);
    }

    private static void vtx(PoseStack.Pose pose, VertexConsumer c,
                            float x, float y, float z, float u, float v, int r, int g, int b, int a) {
        c.addVertex(pose, x, y, z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xF000F0)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    private static final class StaticProjectileModel extends Model<TurretProjectileRenderState> {
        StaticProjectileModel(ModelPart root) {
            super(root, RenderTypes::entityCutout);
        }
    }
}
