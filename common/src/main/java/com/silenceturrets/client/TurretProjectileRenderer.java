package com.silenceturrets.client;

import com.silenceturrets.turret.entity.TurretProjectileEntity;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.resources.Identifier;

public class TurretProjectileRenderer extends ArrowRenderer<TurretProjectileEntity, ArrowRenderState> {
    private static final Identifier ARROW_TEX = Identifier.withDefaultNamespace("textures/entity/projectiles/arrow.png");

    public TurretProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ArrowRenderState createRenderState() {
        return new ArrowRenderState();
    }

    @Override
    protected Identifier getTextureLocation(ArrowRenderState state) {
        return ARROW_TEX;
    }
}
