package com.silenceturrets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.model.PortedTurretModels;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/**
 * Unified turret renderer dynamically selecting from all 39 ported Blockbench 3D models,
 * with full-bright emissive glow overlay support for electric, plasma, soul, and healing turrets.
 */
public class BaseTurretRenderer extends MobRenderer<BaseTurretEntity, TurretRenderState, DynamicTurretModel> {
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
            "textures/entity/turret/soul_ballista_level1.png",
            "textures/entity/turret/soul_ballista_level2.png",
            "textures/entity/turret/healing_pylon_level1.png",
            "textures/entity/turret/healing_pylon_level2.png",
            "textures/entity/turret/healing_pylon_level3.png",
            "textures/entity/turret/healing_pylon_level4.png"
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
    public void extractRenderState(BaseTurretEntity entity, TurretRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        Identifier tex = entity.getDefinition().textureId();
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
                || path.contains("rapid_electro") || path.contains("ball_lightning") || path.contains("tyrant")) {
            state.dynamicShadowRadius = 0.72F;
        } else {
            state.dynamicShadowRadius = 0.55F;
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
