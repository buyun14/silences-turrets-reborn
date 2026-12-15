package com.silenceturrets.client;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.model.PortedTurretModels;
import com.silenceturrets.turret.entity.JammerDroneEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

/**
 * Renders the visible spinning-rotor Jammer Drone (Modeljammer3 + jammer_drone.png).
 */
public class JammerDroneRenderer extends MobRenderer<JammerDroneEntity, LivingEntityRenderState, JammerDroneRenderer.JammerDroneModel> {
    private static final Identifier TEXTURE = SilenceTurrets.id("textures/entity/turret/jammer_drone.png");

    public JammerDroneRenderer(EntityRendererProvider.Context context) {
        super(context, new JammerDroneModel(context.bakeLayer(PortedTurretModels.getOrDefault(SilenceTurrets.id("jammer_drone")).layer())), 0.3F);
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }

    public static final class JammerDroneModel extends EntityModel<LivingEntityRenderState> {
        private final ModelPart rotor;

        public JammerDroneModel(ModelPart root) {
            super(root);
            this.rotor = root.hasChild("L") ? root.getChild("L") : null;
        }

        @Override
        public void setupAnim(LivingEntityRenderState state) {
            super.setupAnim(state);
            if (rotor != null) {
                rotor.yRot = state.ageInTicks;
            }
        }
    }
}
