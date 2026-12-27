package com.silenceturrets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.drone.ClientDronePilotManager;
import com.silenceturrets.client.model.DroneModels;
import com.silenceturrets.drone.DroneDefinition;
import com.silenceturrets.drone.entity.CompanionDroneEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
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
 * Unified 3D renderer for all 8 Phase 1 Portable Companion Drones:
 * - Dynamic sculpted 3D quadcopter/micro-wasp models with counter-rotating high-speed rotors
 * - Realistic velocity-based forward pitch & lateral roll banking tilt
 * - Full-bright emissive _glow.png optical visors, nav lights, and cores
 * - True 3D double-layer translucent laser/heal beams for Prism Laser & Medic Repair drones
 */
public class CompanionDroneRenderer extends MobRenderer<CompanionDroneEntity, CompanionDroneRenderState, CompanionDroneRenderer.DynamicDroneModel> {
    private static final Identifier BEAM_TEX = SilenceTurrets.id("textures/entity/projectile/inferno_beam.png");

    private final Map<Identifier, DynamicDroneModel> models = new HashMap<>();
    private final DynamicDroneModel fallbackModel;

    public CompanionDroneRenderer(EntityRendererProvider.Context context) {
        super(context, bakeFallback(context), 0.28F);
        this.fallbackModel = this.model;
        for (DroneModels.ModelEntry entry : DroneModels.all().values()) {
            this.models.put(entry.id(), new DynamicDroneModel(
                    context.bakeLayer(entry.layer()),
                    entry.rotorParts()
            ));
        }
        this.addLayer(new DroneEmissiveLayer(this));
    }

    private static DynamicDroneModel bakeFallback(EntityRendererProvider.Context context) {
        DroneModels.ModelEntry first = DroneModels.all().values().iterator().next();
        return new DynamicDroneModel(context.bakeLayer(first.layer()), first.rotorParts());
    }

    @Override
    public CompanionDroneRenderState createRenderState() {
        return new CompanionDroneRenderState();
    }

    @Override
    public boolean shouldRender(CompanionDroneEntity entity, Frustum frustum, double camX, double camY, double camZ, float partialTick) {
        return super.shouldRender(entity, frustum, camX, camY, camZ, partialTick) || entity.getBeamTargetId() >= 0;
    }

    @Override
    public void extractRenderState(CompanionDroneEntity entity, CompanionDroneRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        DroneDefinition def = entity.getDefinition();
        state.modelId = def.modelId();
        state.texture = def.textureId();
        state.glowTexture = def.glowTextureId();
        state.modelScale = def.swarmCount() > 1 ? 0.72F : 0.88F;
        state.hideBodyForFirstPersonFpv = ClientDronePilotManager.isPilotingEntity(entity)
                && Minecraft.getInstance().options.getCameraType().isFirstPerson();

        // Compute subtle forward pitch & roll banking relative to drone facing yaw
        Vec3 vel = entity.getDeltaMovement();
        float yawRad = (float) Math.toRadians(Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot));
        double fwdX = -Math.sin(yawRad);
        double fwdZ = Math.cos(yawRad);
        double rightX = Math.cos(yawRad);
        double rightZ = Math.sin(yawRad);
        double fwdSpeed = vel.x * fwdX + vel.z * fwdZ;
        double sideSpeed = vel.x * rightX + vel.z * rightZ;
        state.tiltPitchDeg = (float) Math.clamp(fwdSpeed * 32.0, -18.0, 18.0);
        state.tiltRollDeg = (float) Math.clamp(-sideSpeed * 28.0, -16.0, 16.0);

        if (Float.isFinite(entity.flightBank())) {
            state.tiltRollDeg = -entity.flightBank();
            state.tiltPitchDeg = -entity.getXRot();
        }

        // Extract active 3D laser / healing beam offset
        state.beamTargetOffset = null;
        int beamTargetId = entity.getBeamTargetId();
        if (beamTargetId >= 0) {
            Entity target = entity.level().getEntity(beamTargetId);
            if (target != null && target.isAlive()) {
                double ex = Mth.lerp(partialTick, entity.xo, entity.getX());
                double ey = Mth.lerp(partialTick, entity.yo, entity.getY()) + 0.24;
                double ez = Mth.lerp(partialTick, entity.zo, entity.getZ());
                double tx = Mth.lerp(partialTick, target.xo, target.getX());
                double ty = Mth.lerp(partialTick, target.yo, target.getY()) + target.getBbHeight() * 0.55;
                double tz = Mth.lerp(partialTick, target.zo, target.getZ());
                state.beamTargetOffset = new Vec3(tx - ex, ty - ey, tz - ez);
                state.beamColorRgb = entity.getBeamColor();
            }
        }
    }

    @Override
    protected void scale(CompanionDroneRenderState state, PoseStack poseStack) {
        float s = state.modelScale;
        poseStack.scale(s, s, s);
        if (Math.abs(state.tiltPitchDeg) > 0.25F) {
            poseStack.rotateDegrees(Axis.XP, state.tiltPitchDeg);
        }
        if (Math.abs(state.tiltRollDeg) > 0.25F) {
            poseStack.rotateDegrees(Axis.ZP, state.tiltRollDeg);
        }
    }

    @Override
    protected float getShadowRadius(CompanionDroneRenderState state) {
        return state.modelScale * 0.34F;
    }

    @Override
    public void submit(CompanionDroneRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        this.model = models.getOrDefault(state.modelId, fallbackModel);
        if (!state.hideBodyForFirstPersonFpv) {
            super.submit(state, poseStack, collector, camera);
        }

        if (state.beamTargetOffset != null) {
            submitDroneBeam(state, poseStack, collector);
        }
    }

    private void submitDroneBeam(CompanionDroneRenderState state, PoseStack poseStack, SubmitNodeCollector collector) {
        Vec3 dir = state.beamTargetOffset;
        if (dir == null || dir.lengthSqr() < 0.01) {
            return;
        }
        float t = state.ageInTicks;
        int rgb = state.beamColorRgb;
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int coreR = Math.min(255, r + 90);
        int coreG = Math.min(255, g + 90);
        int coreB = Math.min(255, b + 90);

        float pulse = 1.0F + 0.12F * Mth.sin(t * 0.85F);
        float coreRad = 0.042F * pulse;
        float haloRad = 0.095F * pulse;
        float vScroll = -t * 0.18F;
        float spin = t * 0.24F;

        poseStack.pushPose();
        poseStack.translate(0.0, 0.24, 0.0);

        collector.order(2).submitCustomGeometry(poseStack, RenderTypes.beaconBeam(BEAM_TEX, true), (pose, consumer) -> {
            renderCrossedBeam(pose, consumer, dir, coreRad, spin, vScroll, coreR, coreG, coreB, 245);
            renderCrossedBeam(pose, consumer, dir, haloRad, -spin * 0.65F, vScroll * 0.7F, r, g, b, 155);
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

        float vEnd = vStart + (float) (len * 0.75);
        addDoubleSidedRibbon(pose, consumer, dir, axisA, vStart, vEnd, r, g, b, a);
        addDoubleSidedRibbon(pose, consumer, dir, axisB, vStart, vEnd, r, g, b, a);
    }

    private static void addDoubleSidedRibbon(PoseStack.Pose pose, VertexConsumer consumer, Vec3 end, Vec3 halfWidth,
                                             float v0, float v1, int r, int g, int b, int a) {
        float x0 = (float) -halfWidth.x, y0 = (float) -halfWidth.y, z0 = (float) -halfWidth.z;
        float x1 = (float) halfWidth.x, y1 = (float) halfWidth.y, z1 = (float) halfWidth.z;
        float ex0 = (float) (end.x - halfWidth.x), ey0 = (float) (end.y - halfWidth.y), ez0 = (float) (end.z - halfWidth.z);
        float ex1 = (float) (end.x + halfWidth.x), ey1 = (float) (end.y + halfWidth.y), ez1 = (float) (end.z + halfWidth.z);

        emitVertex(pose, consumer, x0, y0, z0, 0.0F, v0, r, g, b, a);
        emitVertex(pose, consumer, x1, y1, z1, 1.0F, v0, r, g, b, a);
        emitVertex(pose, consumer, ex1, ey1, ez1, 1.0F, v1, r, g, b, a);
        emitVertex(pose, consumer, ex0, ey0, ez0, 0.0F, v1, r, g, b, a);

        emitVertex(pose, consumer, x1, y1, z1, 1.0F, v0, r, g, b, a);
        emitVertex(pose, consumer, x0, y0, z0, 0.0F, v0, r, g, b, a);
        emitVertex(pose, consumer, ex0, ey0, ez0, 0.0F, v1, r, g, b, a);
        emitVertex(pose, consumer, ex1, ey1, ez1, 1.0F, v1, r, g, b, a);
    }

    private static void emitVertex(PoseStack.Pose pose, VertexConsumer consumer,
                                   float x, float y, float z, float u, float v,
                                   int r, int g, int b, int a) {
        consumer.addVertex(pose, x, y, z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0x00F000F0)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    @Override
    public Identifier getTextureLocation(CompanionDroneRenderState state) {
        return state.texture;
    }

    public static final class DynamicDroneModel extends EntityModel<CompanionDroneRenderState> {
        private final List<ModelPart> rotors = new ArrayList<>();

        public DynamicDroneModel(ModelPart root, List<String> rotorNames) {
            super(root);
            for (String name : rotorNames) {
                if (root.hasChild(name)) {
                    rotors.add(root.getChild(name));
                }
            }
        }

        @Override
        public void setupAnim(CompanionDroneRenderState state) {
            super.setupAnim(state);
            float spin = state.ageInTicks * 1.45F;
            for (int i = 0; i < rotors.size(); i++) {
                rotors.get(i).yRot = (i % 2 == 0) ? spin : -spin;
            }
        }
    }

    private static final class DroneEmissiveLayer extends RenderLayer<CompanionDroneRenderState, DynamicDroneModel> {
        DroneEmissiveLayer(RenderLayerParent<CompanionDroneRenderState, DynamicDroneModel> parent) {
            super(parent);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector collector, int packedLight,
                           CompanionDroneRenderState state, float yRot, float xRot) {
            if (state.glowTexture == null || state.isInvisible) {
                return;
            }
            collector.order(1).submitModel(
                    this.getParentModel(),
                    state,
                    poseStack,
                    RenderTypes.eyes(state.glowTexture),
                    0x00F000F0,
                    OverlayTexture.NO_OVERLAY,
                    state.outlineColor
            );
        }
    }
}
