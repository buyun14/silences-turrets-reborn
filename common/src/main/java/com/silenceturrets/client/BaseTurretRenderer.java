package com.silenceturrets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.model.PortedTurretModels;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Unified turret renderer dynamically selecting from all 39 ported Blockbench 3D models,
 * with full-bright emissive glow overlays AND true 3D double-layer continuous Inferno / Cryo energy beams.
 */
public class BaseTurretRenderer extends MobRenderer<BaseTurretEntity, TurretRenderState, DynamicTurretModel> {
    private static final Identifier INFERNO_BEAM_TEX = SilenceTurrets.id("textures/entity/projectile/inferno_beam.png");

    private static final Set<String> GLOWING_TEXTURES = Set.of(
            "textures/entity/turret/ice_cannon_level3.png",
            "textures/entity/turret/giant_dart_launcher_level2.png",
            "textures/entity/turret/rapid_electro_turret_level1.png",
            "textures/entity/turret/rapid_electro_turret_level2.png",
            "textures/entity/turret/ball_lightning_generator.png",
            "textures/entity/turret/plasma_turret.png",
            "textures/entity/turret/plasma_rail_turret.png",
            "textures/entity/turret/plasma_rail_turret_2.png",
            "textures/entity/turret/black_hole_generator.png",
            "textures/entity/turret/hellraiser_level1.png",
            "textures/entity/turret/hellraiser_level2.png",
            "textures/entity/turret/hellraiser_level3.png",
            "textures/entity/turret/hellraiser_level4.png",
            "textures/entity/turret/hellraiser_cryo_level1.png",
            "textures/entity/turret/hellraiser_cryo_level2.png",
            "textures/entity/turret/hellraiser_cryo_level3.png",
            "textures/entity/turret/hellraiser_cryo_level4.png",
            "textures/entity/turret/soul_ballista_level1.png",
            "textures/entity/turret/soul_ballista_level2.png",
            "textures/entity/turret/healing_pylon_level1.png",
            "textures/entity/turret/healing_pylon_level2.png",
            "textures/entity/turret/healing_pylon_level3.png",
            "textures/entity/turret/healing_pylon_level4.png",
            "textures/entity/turret/alchemist_brew_tower.png",
            "textures/entity/turret/tactical_radar_tower.png",
            "textures/entity/turret/eagle_artillery.png",
            "textures/entity/turret/scattershot_turret.png",
            "textures/entity/turret/sparky_cannon.png",
            "textures/entity/turret/glaive_ricochet_turret.png",
            "textures/entity/turret/magnetic_disarmer.png"
    );

    private final Map<Identifier, DynamicTurretModel> models = new HashMap<>();
    private final DynamicTurretModel fallbackModel;

    public BaseTurretRenderer(EntityRendererProvider.Context context) {
        super(context, bakeFallback(context), 0.5F);
        this.fallbackModel = this.model;
        for (PortedTurretModels.ModelEntry entry : PortedTurretModels.all().values()) {
            this.models.put(entry.id(), new DynamicTurretModel(
                    context.bakeLayer(entry.layer()),
                    entry.yawParts(),
                    entry.pitchParts()
            ));
        }
        this.addLayer(new TurretEmissiveLayer(this));
    }

    private static DynamicTurretModel bakeFallback(EntityRendererProvider.Context context) {
        PortedTurretModels.ModelEntry first = PortedTurretModels.all().values().iterator().next();
        return new DynamicTurretModel(context.bakeLayer(first.layer()), first.yawParts(), first.pitchParts());
    }

    @Override
    public TurretRenderState createRenderState() {
        return new TurretRenderState();
    }

    @Override
    public boolean shouldRender(BaseTurretEntity entity, Frustum frustum, double camX, double camY, double camZ, float partialTick) {
        if (super.shouldRender(entity, frustum, camX, camY, camZ, partialTick)) {
            return true;
        }
        return entity.hasActiveInfernoBeams();
    }

    @Override
    public void extractRenderState(BaseTurretEntity entity, TurretRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        Identifier tex = entity.getDefinition().textureId();
        boolean inferno = entity.isInfernoTower();
        boolean cryo = inferno && entity.isInfernoCryo();
        if (cryo && SilenceTurrets.MOD_ID.equals(tex.getNamespace()) && tex.getPath().contains("hellraiser_level")) {
            tex = SilenceTurrets.id(tex.getPath().replace("hellraiser_level", "hellraiser_cryo_level"));
        }
        state.texture = tex;
        state.modelId = entity.getDefinition().modelId();
        if (SilenceTurrets.MOD_ID.equals(tex.getNamespace()) && GLOWING_TEXTURES.contains(tex.getPath())) {
            state.glowTexture = SilenceTurrets.id(tex.getPath().replace(".png", "_glow.png"));
        } else {
            state.glowTexture = null;
        }
        state.shakingLowHealth = entity.isShakingLowHealth();
        String path = entity.getDefinition().id().getPath();
        if (path.contains("black_hole")) {
            state.dynamicShadowRadius = 1.05F;
        } else if (path.contains("heavy_crossbow") || path.contains("ice_cannon") || path.contains("plasma")
                || path.contains("rapid_electro") || path.contains("ball_lightning") || path.contains("tyrant")
                || path.contains("hellraiser")) {
            state.dynamicShadowRadius = 0.72F;
        } else {
            state.dynamicShadowRadius = 0.55F;
        }

        // Extract continuous 3D Inferno / Cryo beam targets
        state.infernoTower = inferno;
        state.infernoMulti = inferno && entity.isInfernoMultiMode();
        state.infernoCryo = cryo;
        state.infernoHeat = inferno ? entity.getInfernoHeat() : 0.0F;
        state.infernoTier = entity.getDefinition().tier();
        state.infernoEyeHeight = entity.getInfernoEyeHeight();
        state.specialState = entity.getSpecialState();
        state.infernoBeamTargets.clear();
        if (inferno) {
            String csv = entity.getInfernoTargetsCsv();
            if (!csv.isEmpty()) {
                double ex = Mth.lerp(partialTick, entity.xo, entity.getX());
                double ey = Mth.lerp(partialTick, entity.yo, entity.getY()) + state.infernoEyeHeight;
                double ez = Mth.lerp(partialTick, entity.zo, entity.getZ());
                for (String part : csv.split(",")) {
                    try {
                        int id = Integer.parseInt(part.trim());
                        Entity target = entity.level().getEntity(id);
                        if (target != null && target.isAlive()) {
                            double tx = Mth.lerp(partialTick, target.xo, target.getX());
                            double ty = Mth.lerp(partialTick, target.yo, target.getY()) + target.getBbHeight() * 0.52;
                            double tz = Mth.lerp(partialTick, target.zo, target.getZ());
                            state.infernoBeamTargets.add(new Vec3(tx - ex, ty - ey, tz - ez));
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
    }

    @Override
    protected boolean isShaking(TurretRenderState state) {
        return state.shakingLowHealth || super.isShaking(state);
    }

    @Override
    protected float getShadowRadius(TurretRenderState state) {
        return state.dynamicShadowRadius;
    }

    @Override
    public void submit(TurretRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        this.model = models.getOrDefault(state.modelId, fallbackModel);
        super.submit(state, poseStack, collector, camera);

        if (state.infernoTower && !state.infernoBeamTargets.isEmpty()) {
            submitInfernoBeams(state, poseStack, collector);
        }
    }

    private void submitInfernoBeams(TurretRenderState state, PoseStack poseStack, SubmitNodeCollector collector) {
        float heat = state.infernoHeat;
        float t = state.ageInTicks;
        boolean cryo = state.infernoCryo;
        boolean multi = state.infernoMulti;
        int tier = state.infernoTier;

        // Compute dynamic double-layer colors (Molten Crimson -> Gold -> Lv4 Platinum-White OR Cryo Blue -> Cyan -> Ice-White)
        int coreR, coreG, coreB, haloR, haloG, haloB, haloA;
        if (cryo) {
            if (heat >= 0.96F) {
                coreR = 238; coreG = 255; coreB = 255;
                haloR = 110; haloG = 238; haloB = 255; haloA = 175;
            } else if (heat >= 0.43F) {
                float f = (heat - 0.43F) / 0.53F;
                coreR = lerpInt(110, 224, f); coreG = lerpInt(232, 252, f); coreB = 255;
                haloR = lerpInt(48, 96, f); haloG = lerpInt(185, 228, f); haloB = 255; haloA = 155;
            } else {
                coreR = 54; coreG = 165; coreB = 255;
                haloR = 30; haloG = 118; haloB = 238; haloA = 130;
            }
        } else {
            if (heat >= 0.96F) {
                if (tier >= 4) {
                    // Lv4 signature: incandescent platinum-white lava core + bright gold-lava corona!
                    coreR = 255; coreG = 252; coreB = 230;
                    haloR = 255; haloG = 186; haloB = 56; haloA = 180;
                } else {
                    coreR = 255; coreG = 238; coreB = 152;
                    haloR = 255; haloG = 128; haloB = 24; haloA = 170;
                }
            } else if (heat >= 0.43F) {
                float f = (heat - 0.43F) / 0.53F;
                coreR = 255; coreG = lerpInt(142, 225, f); coreB = lerpInt(28, 128, f);
                haloR = 255; haloG = lerpInt(74, 148, f); haloB = 16; haloA = 150;
            } else {
                coreR = 228; coreG = 54; coreB = 16;
                haloR = 192; haloG = 32; haloB = 10; haloA = 128;
            }
        }

        float pulse = 1.0F + 0.09F * Mth.sin(t * 0.65F);
        float baseCoreRadius = multi ? 0.055F : (0.042F + heat * 0.095F);
        float coreRadius = baseCoreRadius * pulse;
        float haloRadius = coreRadius * (heat >= 0.96F ? 2.35F : 2.05F);
        float vScroll = -(t * (0.09F + heat * 0.14F));
        float spinAngle = t * (0.14F + heat * 0.24F);

        final int fCoreR = coreR, fCoreG = coreG, fCoreB = coreB;
        final int fHaloR = haloR, fHaloG = haloG, fHaloB = haloB, fHaloA = haloA;
        final Vec3[] beams = state.infernoBeamTargets.toArray(new Vec3[0]);

        poseStack.pushPose();
        poseStack.translate(0.0, state.infernoEyeHeight, 0.0);

        // Layer 1: High-intensity inner energy beam core
        collector.order(2).submitCustomGeometry(poseStack, RenderTypes.beaconBeam(INFERNO_BEAM_TEX, true), (pose, consumer) -> {
            for (int i = 0; i < beams.length; i++) {
                float rScale = (!multi && i > 0) ? 0.65F : 1.0F;
                renderCrossedBeam(pose, consumer, beams[i], coreRadius * rScale, spinAngle + i * 0.7F, vScroll,
                        fCoreR, fCoreG, fCoreB, 250);
            }
        });

        // Layer 2: Wide translucent spinning plasma / glacial corona halo
        collector.order(3).submitCustomGeometry(poseStack, RenderTypes.beaconBeam(INFERNO_BEAM_TEX, true), (pose, consumer) -> {
            for (int i = 0; i < beams.length; i++) {
                float rScale = (!multi && i > 0) ? 0.65F : 1.0F;
                renderCrossedBeam(pose, consumer, beams[i], haloRadius * rScale, -spinAngle * 0.65F + i * 0.7F, vScroll * 0.75F,
                        fHaloR, fHaloG, fHaloB, fHaloA);
            }
        });

        poseStack.popPose();
    }

    private static void renderCrossedBeam(PoseStack.Pose pose, VertexConsumer consumer, Vec3 dir,
                                          float radius, float rollRad, float vStart,
                                          int r, int g, int b, int a) {
        double len = dir.length();
        if (len < 0.05) {
            return;
        }
        Vec3 fwd = dir.scale(1.0 / len);
        Vec3 ref = Math.abs(fwd.y) > 0.94 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
        Vec3 right0 = fwd.cross(ref).normalize();
        Vec3 up0 = right0.cross(fwd).normalize();

        float cos = Mth.cos(rollRad);
        float sin = Mth.sin(rollRad);
        Vec3 axisA = right0.scale(cos).add(up0.scale(sin)).scale(radius);
        Vec3 axisB = up0.scale(cos).subtract(right0.scale(sin)).scale(radius);

        float vEnd = vStart + (float) (len * 0.65);
        addDoubleSidedRibbon(pose, consumer, dir, axisA, vStart, vEnd, r, g, b, a);
        addDoubleSidedRibbon(pose, consumer, dir, axisB, vStart, vEnd, r, g, b, a);
    }

    private static void addDoubleSidedRibbon(PoseStack.Pose pose, VertexConsumer consumer, Vec3 end, Vec3 halfWidth,
                                             float v0, float v1, int r, int g, int b, int a) {
        float x0 = (float) -halfWidth.x, y0 = (float) -halfWidth.y, z0 = (float) -halfWidth.z;
        float x1 = (float) halfWidth.x, y1 = (float) halfWidth.y, z1 = (float) halfWidth.z;
        float ex0 = (float) (end.x - halfWidth.x), ey0 = (float) (end.y - halfWidth.y), ez0 = (float) (end.z - halfWidth.z);
        float ex1 = (float) (end.x + halfWidth.x), ey1 = (float) (end.y + halfWidth.y), ez1 = (float) (end.z + halfWidth.z);

        // Front face
        emitBeamVertex(pose, consumer, x0, y0, z0, 0.0F, v0, r, g, b, a);
        emitBeamVertex(pose, consumer, x1, y1, z1, 1.0F, v0, r, g, b, a);
        emitBeamVertex(pose, consumer, ex1, ey1, ez1, 1.0F, v1, r, g, b, a);
        emitBeamVertex(pose, consumer, ex0, ey0, ez0, 0.0F, v1, r, g, b, a);

        // Back face (ensures visibility from every angle regardless of backface culling)
        emitBeamVertex(pose, consumer, x1, y1, z1, 1.0F, v0, r, g, b, a);
        emitBeamVertex(pose, consumer, x0, y0, z0, 0.0F, v0, r, g, b, a);
        emitBeamVertex(pose, consumer, ex0, ey0, ez0, 0.0F, v1, r, g, b, a);
        emitBeamVertex(pose, consumer, ex1, ey1, ez1, 1.0F, v1, r, g, b, a);
    }

    private static void emitBeamVertex(PoseStack.Pose pose, VertexConsumer consumer,
                                       float x, float y, float z, float u, float v,
                                       int r, int g, int b, int a) {
        consumer.addVertex(pose, x, y, z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xF000F0)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    private static int lerpInt(int a, int b, float t) {
        return Mth.clamp(Math.round(a + (b - a) * t), 0, 255);
    }

    @Override
    public Identifier getTextureLocation(TurretRenderState state) {
        return state.texture;
    }

    private static final class TurretEmissiveLayer extends RenderLayer<TurretRenderState, DynamicTurretModel> {
        TurretEmissiveLayer(RenderLayerParent<TurretRenderState, DynamicTurretModel> parent) {
            super(parent);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector collector, int packedLight,
                           TurretRenderState state, float yRot, float xRot) {
            if (state.glowTexture == null || state.isInvisible) {
                return;
            }
            collector.order(1).submitModel(
                    this.getParentModel(),
                    state,
                    poseStack,
                    RenderTypes.eyes(state.glowTexture),
                    packedLight,
                    OverlayTexture.NO_OVERLAY,
                    state.outlineColor
            );
        }
    }
}
