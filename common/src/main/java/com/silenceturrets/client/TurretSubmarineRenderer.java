package com.silenceturrets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.model.PortedTurretModels;
import com.silenceturrets.turret.entity.TurretSubmarineEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/**
 * Renders the rideable underwater defensive submarine using ported 3D geometry & submarine texture.
 */
public class TurretSubmarineRenderer extends MobRenderer<TurretSubmarineEntity, TurretRenderState, DynamicTurretModel> {
    private static final Identifier SUBMARINE_TEXTURE = SilenceTurrets.id("textures/entity/turret/submarine.png");

    public TurretSubmarineRenderer(EntityRendererProvider.Context context) {
        super(context, bakeModel(context), 0.75F);
    }

    private static DynamicTurretModel bakeModel(EntityRendererProvider.Context context) {
        PortedTurretModels.ModelEntry entry = PortedTurretModels.getOrDefault(SilenceTurrets.id("plasma_turret"));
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
        state.modelId = SilenceTurrets.id("plasma_turret");
    }

    @Override
    public Identifier getTextureLocation(TurretRenderState state) {
        return SUBMARINE_TEXTURE;
    }

    @Override
    protected void scale(TurretRenderState state, PoseStack poseStack) {
        poseStack.scale(1.35F, 1.15F, 1.55F);
    }
}
