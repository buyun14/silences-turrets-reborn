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
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Dynamic 3D projectile renderer switching cleanly across all 13 ported Blockbench projectile models
 * and 19 authentic textures with velocity alignment and spin animation.
 */
public class TurretProjectileRenderer extends EntityRenderer<TurretProjectileEntity> {
    private static final ResourceLocation BEAM_TEX = SilenceTurrets.id("textures/entity/projectile/inferno_beam.png");
    private static final ResourceLocation GIANT_DART_2_GLOW =
            SilenceTurrets.id("textures/entity/projectile/giant_dart_2_glow.png");
    private final Map<ResourceLocation, StaticProjectileModel> models = new HashMap<>();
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
    public void render(TurretProjectileEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        if (entity.getShockwaveAge() > 0) {
            renderEagleShockwave(entity, poseStack, buffer, partialTick);
            return;
        }
        ProjectileStyle style = entity.getStyle();
        if (entity.getOwner() instanceof com.silenceturrets.drone.entity.CompanionDroneEntity drone) {
            var velocity = entity.getDeltaMovement();
            double speed = velocity.length();
            // Stop short of the shooter's camera on the first frame.
            double length = Math.min(style == ProjectileStyle.DART ? 1.05 : 1.85,
                    Math.max(0, speed * (entity.tickCount + partialTick) - .65));
            if (speed > .05 && length > .05) {
                var tail = velocity.scale(-length / speed);
                int color = style == ProjectileStyle.ELECTRO_BOLT ? 0xB39BFF : drone.getDefinition().accentRgb();
                DroneWeaponEffects.trail(tail, color, style, poseStack, buffer);
            }
        }
        StaticProjectileModel model = models.getOrDefault(style.modelId(), fallbackModel);
        if (model == null) {
            return;
        }
        float yRot = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());
        float xRot = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        float spinDegrees = style.spinDegreesPerTick() > 0.0F
                ? (entity.tickCount + partialTick) * style.spinDegreesPerTick()
                : 0.0F;

        poseStack.pushPose();
        boolean isHorizontalDisc = (style == ProjectileStyle.GIANT_DART_1 || style == ProjectileStyle.GIANT_DART_2);
        if (isHorizontalDisc) {
            // Horizontal spinning sawblade discs rotate flat around Y without 90 degree arrow flip
            if (spinDegrees != 0.0F) {
                poseStack.mulPose(Axis.YP.rotationDegrees(spinDegrees));
            }
        } else {
            // Match original Blockbench projectile orientation from JNPa2ProjectileRenderer
            poseStack.mulPose(Axis.YP.rotationDegrees(yRot - 90.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(90.0F + xRot));
            if (spinDegrees != 0.0F) {
                poseStack.mulPose(Axis.YP.rotationDegrees(spinDegrees));
            }
        }
        float s = style.scale();
        if (s != 1.0F) {
            poseStack.scale(s, s, s);
        }
        model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutout(style.textureId())),
                packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        if (style == ProjectileStyle.GIANT_DART_2) {
            model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.eyes(GIANT_DART_2_GLOW)),
                    0xF000F0, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        }
        poseStack.popPose();
    }

    /**
     * Renders a dramatic 3D expanding ground shockwave torus ring + vertical sky flash pillar on Eagle impact!
     */
    private void renderEagleShockwave(TurretProjectileEntity entity, PoseStack poseStack, MultiBufferSource buffer,
                                      float partialTick) {
        float progress = Mth.clamp((entity.getShockwaveAge() - 1.0F + partialTick) / 14.0F, 0.0F, 1.0F);
        float eased = 1.0F - (1.0F - progress) * (1.0F - progress);
        float outerR = 0.55F + eased * entity.getShockwaveRadius();
        float ringWidth = 0.55F * (1.0F - progress * 0.45F);
        float innerR = Math.max(0.05F, outerR - ringWidth);
        int alpha = Mth.clamp(Math.round(230.0F * (1.0F - progress)), 0, 255);
        boolean cryo = entity.isShockwaveCryo();
        int r = cryo ? 128 : 255;
        int g = cryo ? 240 : Mth.clamp(Math.round(220 - progress * 120), 80, 255);
        int b = cryo ? 255 : Mth.clamp(Math.round(135 - progress * 100), 20, 255);

        final float fInner = innerR, fOuter = outerR;
        final int fR = r, fG = g, fB = b, fA = alpha;
        final float flashAlpha = Math.max(0.0F, 1.0F - progress * 2.4F);

        VertexConsumer consumer = buffer.getBuffer(RenderType.beaconBeam(BEAM_TEX, true));
        PoseStack.Pose pose = poseStack.last();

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
                    255, cryo ? 250 : 238, cryo ? 255 : 170, Math.round(fA * 0.75F));
        }
        // Brief vertical meteor impact flash pillar
        if (flashAlpha > 0.02F) {
            int pA = Mth.clamp(Math.round(flashAlpha * 220.0F), 0, 255);
            float pW = 0.65F * flashAlpha;
            float pH = 18.0F;
            emitQuad(pose, consumer, -pW, 0.0F, 0.0F, pW, 0.0F, 0.0F, pW, pH, 0.0F, -pW, pH, 0.0F, 255, 250, 230, pA);
            emitQuad(pose, consumer, 0.0F, 0.0F, -pW, 0.0F, 0.0F, pW, 0.0F, pH, pW, 0.0F, pH, -pW, 255, 250, 230, pA);
        }
    }

    private static void emitQuad(PoseStack.Pose pose, VertexConsumer c,
                                 float x0, float y0, float z0, float x1, float y1, float z1,
                                 float x2, float y2, float z2, float x3, float y3, float z3,
                                 int r, int g, int b, int a) {
        vtx(pose, c, x0, y0, z0, 0.0F, 0.0F, r, g, b, a);
        vtx(pose, c, x1, y1, z1, 1.0F, 0.0F, r, g, b, a);
        vtx(pose, c, x2, y2, z2, 1.0F, 1.0F, r, g, b, a);
        vtx(pose, c, x3, y3, z3, 0.0F, 1.0F, r, g, b, a);
        vtx(pose, c, x1, y1, z1, 1.0F, 0.0F, r, g, b, a);
        vtx(pose, c, x0, y0, z0, 0.0F, 0.0F, r, g, b, a);
        vtx(pose, c, x3, y3, z3, 0.0F, 1.0F, r, g, b, a);
        vtx(pose, c, x2, y2, z2, 1.0F, 1.0F, r, g, b, a);
    }

    private static void vtx(PoseStack.Pose pose, VertexConsumer c,
                            float x, float y, float z, float u, float v, int r, int g, int b, int a) {
        c.vertex(pose.pose(), x, y, z)
                .color(r, g, b, a)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(0xF000F0)
                .normal(pose.normal(), 0.0F, 1.0F, 0.0F)
                .endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(TurretProjectileEntity entity) {
        return entity.getStyle().textureId();
    }

    private static final class StaticProjectileModel extends Model {
        private final ModelPart root;

        StaticProjectileModel(ModelPart root) {
            super(RenderType::entityCutoutNoCull);
            this.root = root;
        }

        @Override
        public void renderToBuffer(PoseStack poseStack, VertexConsumer consumer, int packedLight, int packedOverlay, float r, float g, float b, float a) {
            this.root.render(poseStack, consumer, packedLight, packedOverlay, r, g, b, a);
        }
    }
}
