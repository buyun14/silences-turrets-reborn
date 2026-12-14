package com.silenceturrets.client;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.model.PortedTurretModels;
import com.silenceturrets.turret.entity.TurretSubmarineEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/**
 * Renders the rideable underwater defensive submarine using the authentic ported ModelQTt (128x128).
 */
public class TurretSubmarineRenderer extends MobRenderer<TurretSubmarineEntity, TurretRenderState, DynamicTurretModel> {
    private static final Identifier SUBMARINE_TEXTURE = SilenceTurrets.id("textures/entity/turret/submarine.png");
    private static final Identifier SUBMARINE_MODEL_ID = SilenceTurrets.id("submarine");

    public TurretSubmarineRenderer(EntityRendererProvider.Context context) {
        super(context, bakeModel(context), 0.7F);
    }

    private static DynamicTurretModel bakeModel(EntityRendererProvider.Context context) {
        PortedTurretModels.ModelEntry entry = PortedTurretModels.getOrDefault(SUBMARINE_MODEL_ID);
        return new DynamicTurretModel(context.bakeLayer(entry.layer()), entry.yawParts(), entry.pitchParts());
    }

    @Override
    public TurretRenderState createRenderState() {
        return new TurretRenderState();
    }

    @Override
    public void extractRenderState(TurretSubmarineEntity entity, TurretRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.texture = SUBMARINE_TEXTURE;
        state.modelId = SUBMARINE_MODEL_ID;
    }

    @Override
    public Identifier getTextureLocation(TurretRenderState state) {
        return SUBMARINE_TEXTURE;
    }
}
