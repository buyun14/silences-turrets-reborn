package com.silenceturrets.client;

import com.silenceturrets.turret.entity.FieldOrbEntity;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

/**
 * Lightweight particle-driven renderer for Black Hole & Ball Lightning orbs.
 */
public class FieldOrbRenderer extends EntityRenderer<FieldOrbEntity, EntityRenderState> {
    public FieldOrbRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }
}
