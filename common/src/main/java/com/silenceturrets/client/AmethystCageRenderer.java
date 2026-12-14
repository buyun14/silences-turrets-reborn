package com.silenceturrets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.model.PortedProjectileModels;
import com.silenceturrets.turret.entity.AmethystCageEntity;
import java.util.List;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/**
 * Renders the 3D Spooky Amethyst crystal prison using the authentic ported ModelZJ1 geometry
 * and zj1.png texture with hit-shake animation feedback.
 */
public class AmethystCageRenderer extends MobRenderer<AmethystCageEntity, TurretRenderState, DynamicTurretModel> {
    private static final Identifier CAGE_TEXTURE = SilenceTurrets.id("textures/entity/projectile/amethyst_shard.png");

    public AmethystCageRenderer(EntityRendererProvider.Context context) {
        super(context, bakeModel(context), 0.6F);
    }

    private static DynamicTurretModel bakeModel(EntityRendererProvider.Context context) {
        PortedProjectileModels.ModelEntry entry = PortedProjectileModels.getOrDefault(SilenceTurrets.id("amethyst_cage"));
        return new DynamicTurretModel(context.bakeLayer(entry.layer()), List.of(), List.of());
    }

    @Override
    public TurretRenderState createRenderState() {
        return new TurretRenderState();
    }

    @Override
    public void extractRenderState(AmethystCageEntity entity, TurretRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.texture = CAGE_TEXTURE;
        state.isFullyFrozen = entity.isShakingCrystal();
    }

    @Override
    public Identifier getTextureLocation(TurretRenderState state) {
        return CAGE_TEXTURE;
    }

    @Override
    protected void scale(TurretRenderState state, PoseStack poseStack) {
        if (state.isFullyFrozen) {
            float jitter = (float) Math.sin(state.ageInTicks * 2.4F) * 0.04F;
            poseStack.translate(jitter, 0.0F, -jitter);
        }
    }
}
