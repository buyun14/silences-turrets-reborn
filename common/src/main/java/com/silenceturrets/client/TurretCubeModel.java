package com.silenceturrets.client;

import com.silenceturrets.SilenceTurrets;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Clean modular turret head + barrel EntityModel for MC 26.3.
 * Ready to be swapped or extended per-definition with the 73 ported Blockbench LayerDefinitions!
 */
public class TurretCubeModel extends EntityModel<TurretRenderState> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(SilenceTurrets.id("turret_default"), "main");

    private final ModelPart head;

    public TurretCubeModel(ModelPart root) {
        super(root);
        this.head = root.getChild("head");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Pedestal neck
        root.addOrReplaceChild("neck",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 4.0F, 8.0F, CubeDeformation.NONE),
                PartPose.offset(0.0F, 24.0F, 0.0F));

        // Rotating turret head + cannon barrel
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create()
                        .texOffs(0, 12).addBox(-5.0F, -8.0F, -5.0F, 10.0F, 8.0F, 10.0F, CubeDeformation.NONE)
                        .texOffs(0, 30).addBox(-2.0F, -6.0F, -12.0F, 4.0F, 4.0F, 8.0F, CubeDeformation.NONE),
                PartPose.offset(0.0F, 20.0F, 0.0F));
        head.getClass();

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(TurretRenderState state) {
        super.setupAnim(state);
        this.head.yRot = state.yRot * ((float) Math.PI / 180.0F);
        this.head.xRot = state.xRot * ((float) Math.PI / 180.0F);
    }
}
