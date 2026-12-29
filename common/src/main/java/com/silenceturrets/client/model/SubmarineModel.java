package com.silenceturrets.client.model;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public final class SubmarineModel extends EntityModel<SubmarineModel.State> {
    public static final class State extends LivingEntityRenderState {
        public float bank, trim, propeller;
        public boolean damaged;
    }

    private final ModelPart hull, port, starboard, planes, lamp;

    public SubmarineModel(ModelPart root) {
        super(root);
        hull = root.getChild("hull");
        port = hull.getChild("port");
        starboard = hull.getChild("starboard");
        planes = hull.getChild("planes");
        lamp = hull.getChild("warning");
    }

    @Override
    public void setupAnim(State state) {
        super.setupAnim(state);
        hull.xRot = state.trim;
        hull.zRot = state.bank;
        port.zRot = state.propeller;
        starboard.zRot = -state.propeller;
        planes.xRot = -state.trim * 1.6F;
        lamp.visible = state.damaged && state.ageInTicks % 20 < 12;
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
