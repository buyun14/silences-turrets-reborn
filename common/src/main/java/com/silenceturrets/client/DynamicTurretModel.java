package com.silenceturrets.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import org.jetbrains.annotations.Nullable;

/**
 * Generic MC 26.3 EntityModel backed by any ported Blockbench LayerDefinition from PortedTurretModels.
 * Supports smooth turret aiming AND continuous client-side gyroscope animations (e.g. Healing Pylons Lv1-4).
 */
public class DynamicTurretModel extends EntityModel<TurretRenderState> {
    private final List<ModelPart> yawParts;
    private final List<ModelPart> pitchParts;
    @Nullable
    private final ModelPart gyroX;
    @Nullable
    private final ModelPart gyroY;
    @Nullable
    private final ModelPart gyroY2;
    @Nullable
    private final ModelPart gyroZ;
    @Nullable
    private final ModelPart gyroY3;
    private final boolean isHealingGyro;

    public DynamicTurretModel(ModelPart root, List<String> yawNames, List<String> pitchNames) {
        super(root);
        this.yawParts = resolveParts(root, yawNames);
        this.pitchParts = resolveParts(root, pitchNames);
        this.gyroX = root.hasChild("X") ? root.getChild("X") : null;
        this.gyroY = root.hasChild("Y") ? root.getChild("Y") : null;
        this.gyroY2 = root.hasChild("Y2") ? root.getChild("Y2") : null;
        this.gyroZ = root.hasChild("Z") ? root.getChild("Z") : null;
        this.gyroY3 = root.hasChild("Y3") ? root.getChild("Y3") : null;
        this.isHealingGyro = (gyroY != null && (gyroX != null || gyroZ != null));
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
        if (isHealingGyro) {
            float spin = state.ageInTicks / 20.0F;
            if (gyroX != null) {
                gyroX.xRot = spin;
            }
            if (gyroY != null) {
                gyroY.yRot = spin;
            }
            if (gyroY2 != null) {
                gyroY2.yRot = spin;
            }
            if (gyroZ != null) {
                gyroZ.zRot = spin;
            }
            if (gyroY3 != null) {
                gyroY3.zRot = spin;
            }
            return;
        }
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
