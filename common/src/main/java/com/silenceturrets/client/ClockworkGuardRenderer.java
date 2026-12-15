package com.silenceturrets.client;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.model.PortedTurretModels;
import com.silenceturrets.turret.entity.ClockworkGuardEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Renders the miniature armored Clockwork Knight spawned by Clockwork Barracks!
 */
public class ClockworkGuardRenderer extends MobRenderer<ClockworkGuardEntity, LivingEntityRenderState, ClockworkGuardRenderer.GuardModel> {
    private static final Identifier TEXTURE = SilenceTurrets.id("textures/entity/turret/clockwork_guard.png");

    public ClockworkGuardRenderer(EntityRendererProvider.Context context) {
        super(context, new GuardModel(context.bakeLayer(PortedTurretModels.getOrDefault(SilenceTurrets.id("clockwork_guard")).layer())), 0.35F);
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }

    public static final class GuardModel extends EntityModel<LivingEntityRenderState> {
        private final ModelPart leftLeg;
        private final ModelPart rightLeg;
        private final ModelPart swordArm;

        public GuardModel(ModelPart root) {
            super(root);
            this.leftLeg = root.hasChild("LLEG") ? root.getChild("LLEG") : null;
            this.rightLeg = root.hasChild("RLEG") ? root.getChild("RLEG") : null;
            this.swordArm = root.hasChild("SWORD_ARM") ? root.getChild("SWORD_ARM") : null;
        }

        @Override
        public void setupAnim(LivingEntityRenderState state) {
            super.setupAnim(state);
            float walk = Mth.sin(state.walkAnimationPos * 0.9F) * 0.7F * state.walkAnimationSpeed;
            if (leftLeg != null) leftLeg.xRot = walk;
            if (rightLeg != null) rightLeg.xRot = -walk;
            if (swordArm != null) {
                swordArm.xRot = -0.35F + Mth.sin(state.ageInTicks * 0.25F) * 0.15F - walk * 0.5F;
            }
        }
    }
}
