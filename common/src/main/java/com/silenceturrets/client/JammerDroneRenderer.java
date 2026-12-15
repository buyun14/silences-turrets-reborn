package com.silenceturrets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.model.PortedTurretModels;
import com.silenceturrets.turret.entity.JammerDroneEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Renders the visible spinning-rotor Jammer Drone (Modeljammer3 + jammer_drone.png).
 */
public class JammerDroneRenderer extends MobRenderer<JammerDroneEntity, JammerDroneRenderer.JammerDroneModel> {
    private static final ResourceLocation TEXTURE = SilenceTurrets.id("textures/entity/turret/jammer_drone.png");

    public JammerDroneRenderer(EntityRendererProvider.Context context) {
        super(context, new JammerDroneModel(context.bakeLayer(PortedTurretModels.getOrDefault(SilenceTurrets.id("jammer_drone")).layer())), 0.3F);
    }

    @Override
    public ResourceLocation getTextureLocation(JammerDroneEntity entity) {
        return TEXTURE;
    }

    public static final class JammerDroneModel extends EntityModel<JammerDroneEntity> {
        private final ModelPart root;
        private final ModelPart rotor;

        public JammerDroneModel(ModelPart root) {
            this.root = root;
            this.rotor = root.hasChild("L") ? root.getChild("L") : null;
        }

        @Override
        public void setupAnim(JammerDroneEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
            if (rotor != null) {
                rotor.yRot = ageInTicks;
            }
        }

        @Override
        public void renderToBuffer(PoseStack poseStack, VertexConsumer consumer, int packedLight, int packedOverlay, float r, float g, float b, float a) {
            root.render(poseStack, consumer, packedLight, packedOverlay, r, g, b, a);
        }
    }
}
