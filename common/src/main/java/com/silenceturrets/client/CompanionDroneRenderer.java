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
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.RenderType;

import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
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
public class CompanionDroneRenderer extends MobRenderer<CompanionDroneEntity, CompanionDroneRenderer.DynamicDroneModel> {

    private final Map<ResourceLocation, DynamicDroneModel> models = new HashMap<>();
    private final DynamicDroneModel fallbackModel;

    public CompanionDroneRenderer(EntityRendererProvider.Context context) {
        super(context, bakeFallback(context), 0.28F);
        this.fallbackModel = this.model;
        addLayer(new Glow());
        for (DroneModels.ModelEntry entry : DroneModels.all().values()) {
            this.models.put(entry.id(), new DynamicDroneModel(
                    context.bakeLayer(entry.layer()),
                    entry.rotorParts()
            ));
        }
    }

    private static DynamicDroneModel bakeFallback(EntityRendererProvider.Context context) {
        DroneModels.ModelEntry first = DroneModels.all().values().iterator().next();
        return new DynamicDroneModel(context.bakeLayer(first.layer()), first.rotorParts());
    }

    private final CompanionDroneRenderState state = new CompanionDroneRenderState();

    @Override
    public boolean shouldRender(CompanionDroneEntity entity, Frustum frustum, double x, double y, double z) {
        return super.shouldRender(entity, frustum, x, y, z) || entity.getBeamTargetId() >= 0 || entity.shot() != CompanionDroneEntity.Shot.NONE;
    }

    @Override
    public void render(CompanionDroneEntity entity, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int light) {
        state.ageInTicks = entity.tickCount + partialTick;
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
        state.tiltPitchDeg = (float) Mth.clamp(fwdSpeed * 32.0, -18.0, 18.0);
        state.tiltRollDeg = (float) Mth.clamp(-sideSpeed * 28.0, -16.0, 16.0);
        if (Float.isFinite(entity.flightBank())) {
            state.tiltRollDeg = -entity.flightBank();
            state.tiltPitchDeg = -entity.getXRot();
        }

        // Extract active 3D laser / healing beam offset
        state.shot = entity.shot();
        state.shotVector = state.shot == CompanionDroneEntity.Shot.NONE ? null : entity.shotVector();
        // Freeze the muzzle in world space for a short-lived shot. A fast carrier
        // must not drag the entire tracer along after the shot has landed.
        state.shotOffset = state.shotVector == null || state.hideBodyForFirstPersonFpv ? Vec3.ZERO
                : entity.shotOrigin().subtract(entity.getPosition(partialTick));
        state.shotAge = entity.shotAge(partialTick);
        state.swarm = def.swarmCount() > 1;
        state.shotColor = switch (state.shot) {
            case MARK -> 0xFF4840;
            case INTERCEPT -> 0x78BFFF;
            case MISS -> entity.isCryoVariant() ? 0x52E6FF : 0xFF8C2E;
            default -> def.accentRgb();
        };
        state.beamCharge = entity.beamCharge();
        state.distanceToCameraSq = entity.position().distanceToSqr(net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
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
        model = models.getOrDefault(state.modelId, fallbackModel);
        if (!state.hideBodyForFirstPersonFpv) {
            super.render(entity, yaw, partialTick, poseStack, buffers, light);
        }
        DroneWeaponEffects.submit(state, poseStack, buffers);
    }

    @Override
    protected void scale(CompanionDroneEntity entity, PoseStack poseStack, float partialTick) {
        float s = state.modelScale;
        poseStack.scale(s, s, s);
        if (Math.abs(state.tiltPitchDeg) > 0.25F) {
            poseStack.mulPose(Axis.XP.rotationDegrees(state.tiltPitchDeg));
        }
        if (Math.abs(state.tiltRollDeg) > 0.25F) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(state.tiltRollDeg));
        }
    }

    @Override
    public ResourceLocation getTextureLocation(CompanionDroneEntity entity) {
        return entity.getDefinition().textureId();
    }

    public static final class DynamicDroneModel extends EntityModel<CompanionDroneEntity> {
        private final ModelPart root;
        private final List<ModelPart> rotors = new ArrayList<>();

        public DynamicDroneModel(ModelPart root, List<String> rotorNames) {
            this.root = root;
            for (String name : rotorNames) {
                if (root.hasChild(name)) {
                    rotors.add(root.getChild(name));
                }
            }
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer vertices, int light, int overlay, float r, float g, float b, float a) {
            root.render(pose, vertices, light, overlay, r, g, b, a);
        }

        @Override
        public void setupAnim(CompanionDroneEntity entity, float limb, float amount, float age, float yaw, float pitch) {
            float spin = age * 1.45F;
            for (int i = 0; i < rotors.size(); i++) {
                rotors.get(i).yRot = (i % 2 == 0) ? spin : -spin;
            }
        }
    }

    private final class Glow extends RenderLayer<CompanionDroneEntity, DynamicDroneModel> {
        Glow() { super(CompanionDroneRenderer.this); }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, CompanionDroneEntity entity,
                           float limb, float amount, float partial, float age, float yaw, float pitch) {
            if (!entity.isInvisible() && state.glowTexture != null) {
                model.renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(state.glowTexture)), 0xF000F0, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
            }
        }
    }
}
