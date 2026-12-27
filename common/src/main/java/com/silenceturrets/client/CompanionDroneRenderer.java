package com.silenceturrets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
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
        return super.shouldRender(entity, frustum, camX, camY, camZ, partialTick) || entity.getBeamTargetId() >= 0
                || entity.shot() != CompanionDroneEntity.Shot.NONE;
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
        state.shot = entity.shot();
        state.shotVector = state.shot == CompanionDroneEntity.Shot.NONE ? null : entity.shotVector();
        // Freeze the muzzle in world space for a short-lived shot. A fast carrier
        // must not drag the entire tracer along after the shot has landed.
        state.shotOffset = state.shotVector == null || state.hideBodyForFirstPersonFpv ? Vec3.ZERO
                : entity.shotOrigin().subtract(state.x, state.y, state.z);
        state.shotAge = entity.shotAge(partialTick);
        state.swarm = def.swarmCount() > 1;
        state.shotColor = switch (state.shot) {
            case MARK -> 0xFF4840;
            case INTERCEPT -> 0x78BFFF;
            case MISS -> entity.isCryoVariant() ? 0x52E6FF : 0xFF8C2E;
            default -> def.accentRgb();
        };
        state.beamCharge = entity.beamCharge();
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

        DroneWeaponEffects.submit(state, poseStack, collector);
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
