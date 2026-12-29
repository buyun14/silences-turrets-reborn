package com.silenceturrets.client;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.model.PortedTurretModels;
import com.silenceturrets.client.model.SubmarineModel;
import com.silenceturrets.turret.entity.TurretSubmarineEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class TurretSubmarineRenderer extends MobRenderer<TurretSubmarineEntity, SubmarineModel.State, SubmarineModel> {
    private static final Identifier SUBMARINE_TEXTURE = SilenceTurrets.id("textures/entity/turret/submarine_mk2.png");
    private static final Identifier SUBMARINE_MODEL_ID = SilenceTurrets.id("submarine");

    public TurretSubmarineRenderer(EntityRendererProvider.Context context) {
        super(context, bakeModel(context), 0.7F);
    }

    private static SubmarineModel bakeModel(EntityRendererProvider.Context context) {
        PortedTurretModels.ModelEntry entry = PortedTurretModels.getOrDefault(SUBMARINE_MODEL_ID);
        return new SubmarineModel(context.bakeLayer(entry.layer()));
    }

    @Override
    public SubmarineModel.State createRenderState() {
        return new SubmarineModel.State();
    }

    @Override
    public void extractRenderState(TurretSubmarineEntity entity, SubmarineModel.State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        var velocity = entity.getDeltaMovement().yRot((float) Math.toRadians(entity.getYRot()));
        state.bank = (float) Math.clamp(-velocity.x * 0.45, -0.22, 0.22);
        state.trim = (float) Math.clamp(-velocity.y * 0.55, -0.24, 0.24);
        state.propeller = entity.propellerAngle(partialTick);
        state.damaged = entity.getHealth() < entity.getMaxHealth() * 0.25F;
    }

    @Override
    public Identifier getTextureLocation(SubmarineModel.State state) {
        return SUBMARINE_TEXTURE;
    }
}
