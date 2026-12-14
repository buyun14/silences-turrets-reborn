package com.silenceturrets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.silenceturrets.client.model.PortedTurretModels;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

/**
 * Unified turret renderer dynamically selecting from all 39 ported Blockbench 3D models.
 */
public class BaseTurretRenderer extends MobRenderer<BaseTurretEntity, TurretRenderState, DynamicTurretModel> {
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
        state.texture = entity.getDefinition().textureId();
        state.modelId = entity.getDefinition().modelId();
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
}
