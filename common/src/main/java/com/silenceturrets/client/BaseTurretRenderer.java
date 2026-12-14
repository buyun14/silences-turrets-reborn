package com.silenceturrets.client;

import com.silenceturrets.turret.entity.BaseTurretEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class BaseTurretRenderer extends MobRenderer<BaseTurretEntity, TurretRenderState, TurretCubeModel> {
    public BaseTurretRenderer(EntityRendererProvider.Context context) {
        super(context, new TurretCubeModel(context.bakeLayer(TurretCubeModel.LAYER_LOCATION)), 0.5F);
    }

    @Override
    public TurretRenderState createRenderState() {
        return new TurretRenderState();
    }

    @Override
    public void extractRenderState(BaseTurretEntity entity, TurretRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.texture = entity.getDefinition().textureId();
    }

    @Override
    public Identifier getTextureLocation(TurretRenderState state) {
        return state.texture;
    }
}
