package com.silenceturrets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.model.PortedTurretModels;
import com.silenceturrets.turret.entity.TurretSubmarineEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Renders the rideable underwater defensive submarine with its dedicated hull and propulsion model.
 */
public class TurretSubmarineRenderer extends MobRenderer<TurretSubmarineEntity, TurretSubmarineRenderer.SubmarineModel> {
    private static final ResourceLocation SUBMARINE_TEXTURE = SilenceTurrets.id("textures/entity/turret/submarine_mk2.png");
    private static final ResourceLocation SUBMARINE_MODEL_ID = SilenceTurrets.id("submarine");

    public TurretSubmarineRenderer(EntityRendererProvider.Context context) {
        super(context, bakeModel(context), 0.7F);
    }

    private static SubmarineModel bakeModel(EntityRendererProvider.Context context) {
        PortedTurretModels.ModelEntry entry = PortedTurretModels.getOrDefault(SUBMARINE_MODEL_ID);
        return new SubmarineModel(context.bakeLayer(entry.layer()));
    }

    @Override
    public ResourceLocation getTextureLocation(TurretSubmarineEntity entity) {
        return SUBMARINE_TEXTURE;
    }

    public static final class SubmarineModel extends EntityModel<TurretSubmarineEntity> {
        private final ModelPart root;
        private final ModelPart hull, port, starboard, planes, lamp;

        public SubmarineModel(ModelPart root) {
            this.root = root;
        hull = root.getChild("hull");
        port = hull.getChild("port");
        starboard = hull.getChild("starboard");
        planes = hull.getChild("planes");
        lamp = hull.getChild("warning");
        }

        @Override
        public void setupAnim(TurretSubmarineEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
            var velocity = entity.getDeltaMovement().yRot((float) Math.toRadians(entity.getYRot()));
            hull.zRot = (float) net.minecraft.util.Mth.clamp(-velocity.x * 0.45, -0.22, 0.22);
            hull.xRot = (float) net.minecraft.util.Mth.clamp(-velocity.y * 0.55, -0.24, 0.24);
            port.zRot = entity.propellerAngle(ageInTicks - entity.tickCount);
            starboard.zRot = -port.zRot;
            planes.xRot = -hull.xRot * 1.6F;
            lamp.visible = entity.getHealth() < entity.getMaxHealth() * 0.25F && ageInTicks % 20 < 12;
        }

        @Override
        public void renderToBuffer(PoseStack poseStack, VertexConsumer consumer, int packedLight, int packedOverlay, float r, float g, float b, float a) {
            root.render(poseStack, consumer, packedLight, packedOverlay, r, g, b, a);
        }
    }
    // The eight 64 x 32 material panels share a 128 x 128 atlas.
    private static CubeListBuilder material(int index) {
        return CubeListBuilder.create().texOffs(index % 2 * 64, index / 2 * 32);
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition hull = mesh.getRoot().addOrReplaceChild("hull",
                material(0).addBox(-6, -4, -9, 12, 8, 18), PartPose.offset(0, 18, 0));
        hull.addOrReplaceChild("keel", material(1).addBox(-4, 4, -7, 8, 2, 15), PartPose.ZERO);
        hull.addOrReplaceChild("deck", material(1).addBox(-5, -5, -8, 10, 1, 16), PartPose.ZERO);
        hull.addOrReplaceChild("bow", material(0).addBox(-5, -3, -11, 10, 6, 2), PartPose.ZERO);
        hull.addOrReplaceChild("brow", material(2).addBox(-5, -4, -10, 10, 1, 1), PartPose.ZERO);
        hull.addOrReplaceChild("nose", material(1).addBox(-4, -2, -12, 8, 4, 1), PartPose.ZERO);
        hull.addOrReplaceChild("visor", material(3).addBox(-5, -4, -1, 10, 4, 2),
                PartPose.offsetAndRotation(0, -5, -7, -0.32F, 0, 0));
        hull.addOrReplaceChild("rim", material(4).addBox(-5, -9, -7, 10, 1, 2), PartPose.ZERO);
        hull.addOrReplaceChild("seat", material(1).addBox(-4, -9, 4, 8, 4, 2), PartPose.ZERO);
        hull.addOrReplaceChild("mast", material(4).addBox(-1, -12, 6, 2, 7, 2), PartPose.ZERO);
        hull.addOrReplaceChild("scope", material(1).addBox(-1.5F, -13, 4, 3, 2, 4), PartPose.ZERO);
        hull.addOrReplaceChild("warning", material(7).addBox(-1, -14, 5, 2, 1, 2), PartPose.ZERO);
        hull.addOrReplaceChild("rudder", material(0).addBox(-1, -8, 9, 2, 11, 4), PartPose.ZERO);
        hull.addOrReplaceChild("planes", material(4).addBox(-10, 0, -2, 20, 1, 4), PartPose.offset(0, 0, 10));
        for (int side : new int[]{-1, 1}) {
            float x = side * 7;
            hull.addOrReplaceChild("rail" + side, material(0).addBox(x - 1, -4, -7, 2, 3, 14), PartPose.ZERO);
            hull.addOrReplaceChild("tube" + side, material(1).addBox(x - 2, -1, -10, 4, 4, 18), PartPose.ZERO);
            hull.addOrReplaceChild("band" + side, material(2).addBox(x - 2.1F, -1.1F, -8, 4.2F, 4.2F, 2), PartPose.ZERO);
            hull.addOrReplaceChild("bore" + side, material(6).addBox(x - 1, 0, -10.2F, 2, 2, 1), PartPose.ZERO);
            hull.addOrReplaceChild("lamp" + side, material(5).addBox(side * 3 - 1, -1, -12.3F, 2, 2, 1), PartPose.ZERO);
            hull.addOrReplaceChild("stripe" + side, material(4).addBox(x - 0.5F, -4.25F, -6, 1, 1, 11), PartPose.ZERO);
            float shaft = side * 5;
            hull.addOrReplaceChild("motor" + side, material(1).addBox(shaft - 2, -2, 8, 4, 4, 4), PartPose.ZERO);
            hull.addOrReplaceChild(side < 0 ? "port" : "starboard",
                    material(2).addBox(-1, -1, 0, 2, 2, 2)
                            .texOffs(0, 64).addBox(-0.5F, -4, 0, 1, 8, 1)
                            .texOffs(0, 64).addBox(-4, -0.5F, 0, 8, 1, 1), PartPose.offset(shaft, 0, 12));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }
}
