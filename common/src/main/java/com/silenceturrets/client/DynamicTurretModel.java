package com.silenceturrets.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;

/**
 * Generic MC 26.3 EntityModel backed by any ported Blockbench LayerDefinition from PortedTurretModels.
 */
public class DynamicTurretModel extends EntityModel<TurretRenderState> {
    private final List<ModelPart> yawParts;
    private final List<ModelPart> pitchParts;

    public DynamicTurretModel(ModelPart root, List<String> yawNames, List<String> pitchNames) {
        super(root);
        this.yawParts = resolveParts(root, yawNames);
        this.pitchParts = resolveParts(root, pitchNames);
    }

    private static List<ModelPart> resolveParts(ModelPart root, List<String> names) {
        List<ModelPart> list = new ArrayList<>(names.size());
        for (String name : names) {
            if (root.hasChild(name)) {
                list.add(root.getChild(name));
            }
        }
        return list;
    }

    @Override
    public void setupAnim(TurretRenderState state) {
        super.setupAnim(state);
        float yawRad = state.yRot * ((float) Math.PI / 180.0F);
        float pitchRad = state.xRot * ((float) Math.PI / 180.0F);
        for (ModelPart part : yawParts) {
            part.yRot = yawRad;
        }
        for (ModelPart part : pitchParts) {
            part.xRot = pitchRad;
        }
    }
}
