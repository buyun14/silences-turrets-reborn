package com.silenceturrets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.model.PortedTurretModels;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Unified turret renderer dynamically selecting from all 39 ported Blockbench 3D models,
 * with full-bright emissive glow overlays AND true 3D double-layer continuous Inferno / Cryo energy beams.
 */
public class BaseTurretRenderer extends MobRenderer<BaseTurretEntity, DynamicTurretModel> {
    private static final ResourceLocation INFERNO_BEAM_TEX = SilenceTurrets.id("textures/entity/projectile/inferno_beam.png");

    private static final Set<String> GLOWING_TEXTURES = Set.of(
            "textures/entity/turret/acid_crossbow_turret_level1.png",
            "textures/entity/turret/acid_crossbow_turret_level2.png",
            "textures/entity/turret/acid_eater_level1.png",
            "textures/entity/turret/acid_eater_level2.png",
            "textures/entity/turret/acid_eater_level3.png",
            "textures/entity/turret/acid_mortar_level1.png",
            "textures/entity/turret/acid_mortar_level2.png",
            "textures/entity/turret/air_sweeper.png",
            "textures/entity/turret/alchemist_brew_tower.png",
            "textures/entity/turret/ball_lightning_generator.png",
            "textures/entity/turret/biological_jamming_device.png",
            "textures/entity/turret/black_hole_generator.png",
            "textures/entity/turret/candy_turret_level1.png",
            "textures/entity/turret/candy_turret_level2.png",
            "textures/entity/turret/cannon_level2.png",
            "textures/entity/turret/cannon_level3.png",
            "textures/entity/turret/cannon_level4.png",
            "textures/entity/turret/clockwork_barracks.png",
            "textures/entity/turret/cloud_cannon.png",
            "textures/entity/turret/crossbow_turret_level4.png",
            "textures/entity/turret/dart_launcher_level2.png",
            "textures/entity/turret/eagle_artillery.png",
            "textures/entity/turret/eagle_artillery_level2.png",
            "textures/entity/turret/firework_launcher.png",
            "textures/entity/turret/giant_dart_launcher_level2.png",
            "textures/entity/turret/glaive_ricochet_turret.png",
            "textures/entity/turret/healing_pylon_level1.png",
            "textures/entity/turret/healing_pylon_level2.png",
            "textures/entity/turret/healing_pylon_level3.png",
            "textures/entity/turret/healing_pylon_level4.png",
            "textures/entity/turret/hellraiser_cryo_level1.png",
            "textures/entity/turret/hellraiser_cryo_level2.png",
            "textures/entity/turret/hellraiser_cryo_level3.png",
            "textures/entity/turret/hellraiser_cryo_level4.png",
            "textures/entity/turret/hellraiser_level1.png",
            "textures/entity/turret/hellraiser_level2.png",
            "textures/entity/turret/hellraiser_level3.png",
            "textures/entity/turret/hellraiser_level4.png",
            "textures/entity/turret/hurricane_ballista_level2.png",
            "textures/entity/turret/ice_cannon_level1.png",
            "textures/entity/turret/ice_cannon_level2.png",
            "textures/entity/turret/ice_cannon_level3.png",
            "textures/entity/turret/log_launcher.png",
            "textures/entity/turret/magnetic_disarmer.png",
            "textures/entity/turret/modified_firework_launcher.png",
            "textures/entity/turret/modified_sentry_gun.png",
            "textures/entity/turret/plasma_rail_turret.png",
            "textures/entity/turret/plasma_rail_turret_2.png",
            "textures/entity/turret/plasma_turret.png",
            "textures/entity/turret/rapid_electro_turret_level1.png",
            "textures/entity/turret/rapid_electro_turret_level2.png",
            "textures/entity/turret/scattershot_turret.png",
            "textures/entity/turret/sentry_gun_level1.png",
            "textures/entity/turret/sentry_gun_level2.png",
            "textures/entity/turret/soul_ballista_level1.png",
            "textures/entity/turret/soul_ballista_level2.png",
            "textures/entity/turret/sparky_cannon.png",
            "textures/entity/turret/spike_factory.png",
            "textures/entity/turret/sticky_bomb_battery.png",
            "textures/entity/turret/super_crossbow_turret.png",
            "textures/entity/turret/tactical_radar_tower.png",
            "textures/entity/turret/test_robot.png",
            "textures/entity/turret/tyrant_cannon_level1.png",
            "textures/entity/turret/tyrant_cannon_level2.png"
    );

    private final Map<ResourceLocation, DynamicTurretModel> models = new HashMap<>();
    private final DynamicTurretModel fallbackModel;

    public BaseTurretRenderer(EntityRendererProvider.Context context) {
        super(context, bakeFallback(context), 0.5F);
        this.fallbackModel = this.model;
        for (PortedTurretModels.ModelEntry entry : PortedTurretModels.all().values()) {
            this.models.put(entry.id(), new DynamicTurretModel(
                    context.bakeLayer(entry.layer()),
                    entry.yawParts(),
                    entry.pitchParts()
            ));
        }
        this.addLayer(new TurretEmissiveLayer(this));
    }

    private static DynamicTurretModel bakeFallback(EntityRendererProvider.Context context) {
        PortedTurretModels.ModelEntry first = PortedTurretModels.all().values().iterator().next();
        return new DynamicTurretModel(context.bakeLayer(first.layer()), first.yawParts(), first.pitchParts());
    }

    @Override
    public boolean shouldRender(BaseTurretEntity entity, Frustum frustum, double camX, double camY, double camZ) {
        if (super.shouldRender(entity, frustum, camX, camY, camZ)) {
            return true;
        }
        return entity.hasActiveInfernoBeams() || entity.hasActiveEagleReticle();
    }

    @Override
    public void render(BaseTurretEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        this.model = models.getOrDefault(entity.getDefinition().modelId(), fallbackModel);
        this.shadowRadius = computeShadowRadius(entity);
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);

        boolean inferno = entity.isInfernoTower();
        boolean eagle = entity.isEagleArtillery();
        boolean cryo = (inferno || eagle) && entity.isInfernoCryo();
        float ageInTicks = entity.tickCount + partialTick;

        if (inferno) {
            List<Vec3> targets = resolveInfernoTargets(entity, partialTick);
            if (!targets.isEmpty()) {
                renderInfernoBeams(entity, poseStack, buffer, targets, cryo, ageInTicks);
            }
        }
        if (shouldShowRangeOverlay(entity)) {
            var def = entity.getDefinition();
            float rangeOuter = (float) Math.max(2.0, entity.getStats().range());
            int outerColor = com.silenceturrets.client.ui.TurretUiTheme.factionAccent(def.faction(), cryo);
            float rangeInner = 0.0F;
            int innerColor = com.silenceturrets.client.ui.TurretUiTheme.ACCENT_GOLD;
            if (eagle) {
                rangeInner = 8.0F;
                innerColor = com.silenceturrets.client.ui.TurretUiTheme.ACCENT_RED;
            } else if (com.silenceturrets.turret.data.TurretDefinitions.BEHAVIOR_ALCHEMIST_BREW.equals(def.attackBehaviorId())) {
                rangeInner = 8.0F;
                innerColor = com.silenceturrets.client.ui.TurretUiTheme.ACCENT_VIOLET;
            } else if (com.silenceturrets.turret.data.TurretDefinitions.BEHAVIOR_TACTICAL_RADAR.equals(def.attackBehaviorId())) {
                rangeInner = 10.0F;
                innerColor = com.silenceturrets.client.ui.TurretUiTheme.ACCENT_CYAN;
            } else if (def.supportPylon()) {
                rangeInner = Math.min(12.0F, rangeOuter);
            }
            submitRangeOverlayRings(poseStack, buffer, ageInTicks, outerColor, rangeOuter, innerColor, rangeInner);
        }
        if (eagle) {
            Vec3 offset = resolveEagleLockOffset(entity, partialTick);
            if (offset != null) {
                renderEagleTargetingReticle(entity, poseStack, buffer, offset, cryo, ageInTicks);
            }
        }
        renderMagnetHeldItem(entity, partialTick, poseStack, buffer);
    }

    /**
     * Renders the Magnetic Disarmer's captured enemy equipment hovering & spinning rapidly above
     * its horseshoe magnet tips, framed by a crackling purple-cyan electromagnetic containment ring!
     */
    private static void renderMagnetHeldItem(BaseTurretEntity entity, float partialTick, PoseStack poseStack,
                                             MultiBufferSource buffer) {
        ItemStack magnetItem = entity.getMagnetHeldItem();
        if (magnetItem.isEmpty()) {
            return;
        }
        float t = entity.tickCount + partialTick;
        float bobY = 1.48F + 0.08F * Mth.sin(t * 0.22F);

        // 1. 3D spinning captured helmet / weapon / crossbow / shield
        poseStack.pushPose();
        poseStack.translate(0.0F, bobY, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(t * 11.5F));
        poseStack.mulPose(Axis.XP.rotationDegrees(18.0F * Mth.sin(t * 0.17F)));
        poseStack.mulPose(Axis.ZP.rotationDegrees(14.0F * Mth.cos(t * 0.13F)));
        poseStack.scale(1.25F, 1.25F, 1.25F);
        Minecraft.getInstance().getItemRenderer().renderStatic(
                magnetItem,
                ItemDisplayContext.GROUND,
                LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY,
                poseStack,
                buffer,
                entity.level(),
                entity.getId()
        );
        poseStack.popPose();

        // 2. Crackling purple-cyan electromagnetic containment halo around the trapped gear
        poseStack.pushPose();
        poseStack.translate(0.0F, bobY, 0.0F);
        VertexConsumer consumer = buffer.getBuffer(RenderType.beaconBeam(INFERNO_BEAM_TEX, true));
        PoseStack.Pose pose = poseStack.last();
        int segs = 24;
        float rot = t * 0.14F;
        for (int i = 0; i < segs; i++) {
            float a0 = rot + (i / (float) segs) * Mth.TWO_PI;
            float a1 = rot + ((i + 1) / (float) segs) * Mth.TWO_PI;
            boolean alt = (i & 1) == 0;
            emitGroundRingQuad(pose, consumer, a0, a1, 0.36F, 0.44F, 0.0F,
                    alt ? 196 : 78, alt ? 108 : 228, 255, 195);
        }
        poseStack.popPose();
    }

    private static float computeShadowRadius(BaseTurretEntity entity) {
        if (entity.isEagleArtillery()) {
            return 1.55F;
        }
        String path = entity.getDefinition().id().getPath();
        if (path.contains("black_hole")) {
            return 1.05F;
        }
        if (path.contains("heavy_crossbow") || path.contains("ice_cannon") || path.contains("plasma")
                || path.contains("rapid_electro") || path.contains("ball_lightning") || path.contains("tyrant")
                || path.contains("hellraiser")) {
            return 0.72F;
        }
        return 0.55F;
    }

    private static List<Vec3> resolveInfernoTargets(BaseTurretEntity entity, float partialTick) {
        List<Vec3> targets = new ArrayList<>();
        String csv = entity.getInfernoTargetsCsv();
        if (csv.isEmpty()) {
            return targets;
        }
        double ex = Mth.lerp(partialTick, entity.xo, entity.getX());
        double ey = Mth.lerp(partialTick, entity.yo, entity.getY()) + entity.getInfernoEyeHeight();
        double ez = Mth.lerp(partialTick, entity.zo, entity.getZ());
        for (String part : csv.split(",")) {
            try {
                int id = Integer.parseInt(part.trim());
                Entity target = entity.level().getEntity(id);
                if (target != null && target.isAlive()) {
                    double tx = Mth.lerp(partialTick, target.xo, target.getX());
                    double ty = Mth.lerp(partialTick, target.yo, target.getY()) + target.getBbHeight() * 0.52;
                    double tz = Mth.lerp(partialTick, target.zo, target.getZ());
                    targets.add(new Vec3(tx - ex, ty - ey, tz - ez));
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return targets;
    }

    @Nullable
    private static Vec3 resolveEagleLockOffset(BaseTurretEntity entity, float partialTick) {
        String lockCsv = entity.getEagleLockPosCsv();
        if (lockCsv.isEmpty()) {
            return null;
        }
        String[] parts = lockCsv.split(",");
        if (parts.length != 3) {
            return null;
        }
        try {
            double lx = Double.parseDouble(parts[0]);
            double ly = Double.parseDouble(parts[1]);
            double lz = Double.parseDouble(parts[2]);
            double ex = Mth.lerp(partialTick, entity.xo, entity.getX());
            double ey = Mth.lerp(partialTick, entity.yo, entity.getY());
            double ez = Mth.lerp(partialTick, entity.zo, entity.getZ());
            return new Vec3(lx - ex, ly - ey, lz - ez);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    /**
     * Renders the iconic CoC Eagle Artillery 3D rotating concentric ground targeting crosshair
     * + vertical orbital sky-lock laser beam at the locked target zone.
     */
    private void renderEagleTargetingReticle(BaseTurretEntity entity, PoseStack poseStack, MultiBufferSource buffer,
                                             Vec3 offset, boolean cryo, float t) {
        boolean lv2 = entity.getDefinition().tier() >= 5;
        boolean firing = entity.getSpecialState() >= 3;

        int outerR, outerG, outerB, innerR, innerG, innerB;
        if (cryo) {
            outerR = 72; outerG = 228; outerB = 255;
            innerR = 232; innerG = 252; innerB = 255;
        } else if (lv2) {
            outerR = 196; outerG = 92; outerB = 255;
            innerR = 255; innerG = 236; innerB = 160;
        } else {
            outerR = 255; outerG = 148; outerB = 28;
            innerR = 255; innerG = 246; innerB = 180;
        }

        float pulse = 1.0F + 0.08F * Mth.sin(t * (firing ? 0.85F : 0.42F));
        float outerRadius = (lv2 ? 2.65F : 2.35F) * pulse;
        float innerRadius = (lv2 ? 1.35F : 1.15F) * (1.0F + 0.06F * Mth.cos(t * 0.55F));
        float rotOuter = t * 0.075F;
        float rotInner = -t * 0.14F;
        float beamRadius = firing ? (0.16F + 0.05F * Mth.sin(t * 0.9F)) : 0.095F;
        int beamAlpha = firing ? 185 : 120;
        float vScroll = -t * 0.16F;

        poseStack.pushPose();
        poseStack.translate(offset.x, offset.y + 0.14, offset.z);
        VertexConsumer consumer = buffer.getBuffer(RenderType.beaconBeam(INFERNO_BEAM_TEX, true));
        PoseStack.Pose pose = poseStack.last();

        // 1. Outer segmented rotating targeting ring (4 glowing arc quadrants)
        int segments = 32;
        float ringThick = 0.16F;
        for (int i = 0; i < segments; i++) {
            if (i % 8 == 0) {
                continue;
            }
            float a0 = rotOuter + (i / (float) segments) * Mth.TWO_PI;
            float a1 = rotOuter + ((i + 1) / (float) segments) * Mth.TWO_PI;
            emitGroundRingQuad(pose, consumer, a0, a1, outerRadius - ringThick, outerRadius + ringThick,
                    0.0F, outerR, outerG, outerB, firing ? 235 : 190);
        }

        // 2. Inner counter-rotating precision lock ring
        int innerSegs = 24;
        float innerThick = 0.10F;
        for (int i = 0; i < innerSegs; i++) {
            float a0 = rotInner + (i / (float) innerSegs) * Mth.TWO_PI;
            float a1 = rotInner + ((i + 1) / (float) innerSegs) * Mth.TWO_PI;
            emitGroundRingQuad(pose, consumer, a0, a1, innerRadius - innerThick, innerRadius + innerThick,
                    0.05F, innerR, innerG, innerB, 235);
        }

        // 3. Four inward cardinal crosshair ticks
        for (int c = 0; c < 4; c++) {
            float ang = rotOuter + c * Mth.HALF_PI;
            float dx = Mth.cos(ang);
            float dz = Mth.sin(ang);
            float px = -dz * 0.09F;
            float pz = dx * 0.09F;
            float rIn = innerRadius * 0.45F;
            float rOut = outerRadius + 0.45F;
            float x0 = dx * rIn - px, z0 = dz * rIn - pz;
            float x1 = dx * rIn + px, z1 = dz * rIn + pz;
            float x2 = dx * rOut + px, z2 = dz * rOut + pz;
            float x3 = dx * rOut - px, z3 = dz * rOut - pz;
            emitBeamVertex(pose, consumer, x0, 0.06F, z0, 0.0F, 0.0F, innerR, innerG, innerB, 240);
            emitBeamVertex(pose, consumer, x1, 0.06F, z1, 1.0F, 0.0F, innerR, innerG, innerB, 240);
            emitBeamVertex(pose, consumer, x2, 0.06F, z2, 1.0F, 1.0F, outerR, outerG, outerB, 240);
            emitBeamVertex(pose, consumer, x3, 0.06F, z3, 0.0F, 1.0F, outerR, outerG, outerB, 240);
            emitBeamVertex(pose, consumer, x1, 0.06F, z1, 1.0F, 0.0F, innerR, innerG, innerB, 240);
            emitBeamVertex(pose, consumer, x0, 0.06F, z0, 0.0F, 0.0F, innerR, innerG, innerB, 240);
            emitBeamVertex(pose, consumer, x3, 0.06F, z3, 0.0F, 1.0F, outerR, outerG, outerB, 240);
            emitBeamVertex(pose, consumer, x2, 0.06F, z2, 1.0F, 1.0F, outerR, outerG, outerB, 240);
        }

        // 4. Vertical shimmering orbital sky-lock beam (+32 blocks up!)
        Vec3 skyDir = new Vec3(0.0, 32.0, 0.0);
        renderCrossedBeam(pose, consumer, skyDir, beamRadius, t * 0.18F, vScroll,
                innerR, innerG, innerB, beamAlpha);
        renderCrossedBeam(pose, consumer, skyDir, beamRadius * 2.1F, -t * 0.11F, vScroll * 0.65F,
                outerR, outerG, outerB, beamAlpha / 2);

        poseStack.popPose();
    }

    private static void emitGroundRingQuad(PoseStack.Pose pose, VertexConsumer consumer,
                                           float a0, float a1, float rIn, float rOut, float y,
                                           int r, int g, int b, int a) {
        float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
        float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
        emitBeamVertex(pose, consumer, c0 * rIn, y, s0 * rIn, 0.0F, 0.0F, r, g, b, a);
        emitBeamVertex(pose, consumer, c0 * rOut, y, s0 * rOut, 1.0F, 0.0F, r, g, b, a);
        emitBeamVertex(pose, consumer, c1 * rOut, y, s1 * rOut, 1.0F, 1.0F, r, g, b, a);
        emitBeamVertex(pose, consumer, c1 * rIn, y, s1 * rIn, 0.0F, 1.0F, r, g, b, a);
        emitBeamVertex(pose, consumer, c0 * rOut, y, s0 * rOut, 1.0F, 0.0F, r, g, b, a);
        emitBeamVertex(pose, consumer, c0 * rIn, y, s0 * rIn, 0.0F, 0.0F, r, g, b, a);
        emitBeamVertex(pose, consumer, c1 * rIn, y, s1 * rIn, 0.0F, 1.0F, r, g, b, a);
        emitBeamVertex(pose, consumer, c1 * rOut, y, s1 * rOut, 1.0F, 1.0F, r, g, b, a);
    }

    private void renderInfernoBeams(BaseTurretEntity entity, PoseStack poseStack, MultiBufferSource buffer,
                                    List<Vec3> targets, boolean cryo, float t) {
        float heat = entity.getInfernoHeat();
        boolean multi = entity.isInfernoMultiMode();
        int tier = entity.getDefinition().tier();

        int coreR, coreG, coreB, haloR, haloG, haloB, haloA;
        if (cryo) {
            if (heat >= 0.96F) {
                coreR = 238; coreG = 255; coreB = 255;
                haloR = 110; haloG = 238; haloB = 255; haloA = 175;
            } else if (heat >= 0.43F) {
                float f = (heat - 0.43F) / 0.53F;
                coreR = lerpInt(110, 224, f); coreG = lerpInt(232, 252, f); coreB = 255;
                haloR = lerpInt(48, 96, f); haloG = lerpInt(185, 228, f); haloB = 255; haloA = 155;
            } else {
                coreR = 54; coreG = 165; coreB = 255;
                haloR = 30; haloG = 118; haloB = 238; haloA = 130;
            }
        } else {
            if (heat >= 0.96F) {
                if (tier >= 4) {
                    coreR = 255; coreG = 252; coreB = 230;
                    haloR = 255; haloG = 186; haloB = 56; haloA = 180;
                } else {
                    coreR = 255; coreG = 238; coreB = 152;
                    haloR = 255; haloG = 128; haloB = 24; haloA = 170;
                }
            } else if (heat >= 0.43F) {
                float f = (heat - 0.43F) / 0.53F;
                coreR = 255; coreG = lerpInt(142, 225, f); coreB = lerpInt(28, 128, f);
                haloR = 255; haloG = lerpInt(74, 148, f); haloB = 16; haloA = 150;
            } else {
                coreR = 228; coreG = 54; coreB = 16;
                haloR = 192; haloG = 32; haloB = 10; haloA = 128;
            }
        }

        float pulse = 1.0F + 0.09F * Mth.sin(t * 0.65F);
        float baseCoreRadius = multi ? 0.055F : (0.042F + heat * 0.095F);
        float coreRadius = baseCoreRadius * pulse;
        float haloRadius = coreRadius * (heat >= 0.96F ? 2.35F : 2.05F);
        float vScroll = -(t * (0.09F + heat * 0.14F));
        float spinAngle = t * (0.14F + heat * 0.24F);

        poseStack.pushPose();
        poseStack.translate(0.0, entity.getInfernoEyeHeight(), 0.0);
        VertexConsumer consumer = buffer.getBuffer(RenderType.beaconBeam(INFERNO_BEAM_TEX, true));
        PoseStack.Pose pose = poseStack.last();

        // Layer 1: High-intensity inner energy beam core
        for (int i = 0; i < targets.size(); i++) {
            float rScale = (!multi && i > 0) ? 0.65F : 1.0F;
            renderCrossedBeam(pose, consumer, targets.get(i), coreRadius * rScale, spinAngle + i * 0.7F, vScroll,
                    coreR, coreG, coreB, 250);
        }
        // Layer 2: Wide translucent spinning plasma / glacial corona halo
        for (int i = 0; i < targets.size(); i++) {
            float rScale = (!multi && i > 0) ? 0.65F : 1.0F;
            renderCrossedBeam(pose, consumer, targets.get(i), haloRadius * rScale, -spinAngle * 0.65F + i * 0.7F, vScroll * 0.75F,
                    haloR, haloG, haloB, haloA);
        }

        poseStack.popPose();
    }

    private static void renderCrossedBeam(PoseStack.Pose pose, VertexConsumer consumer, Vec3 dir,
                                          float radius, float rollRad, float vStart,
                                          int r, int g, int b, int a) {
        double len = dir.length();
        if (len < 0.05) {
            return;
        }
        Vec3 fwd = dir.scale(1.0 / len);
        Vec3 ref = Math.abs(fwd.y) > 0.94 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
        Vec3 right0 = fwd.cross(ref).normalize();
        Vec3 up0 = right0.cross(fwd).normalize();

        float cos = Mth.cos(rollRad);
        float sin = Mth.sin(rollRad);
        Vec3 axisA = right0.scale(cos).add(up0.scale(sin)).scale(radius);
        Vec3 axisB = up0.scale(cos).subtract(right0.scale(sin)).scale(radius);

        float vEnd = vStart + (float) (len * 0.65);
        addDoubleSidedRibbon(pose, consumer, dir, axisA, vStart, vEnd, r, g, b, a);
        addDoubleSidedRibbon(pose, consumer, dir, axisB, vStart, vEnd, r, g, b, a);
    }

    private static void addDoubleSidedRibbon(PoseStack.Pose pose, VertexConsumer consumer, Vec3 end, Vec3 halfWidth,
                                             float v0, float v1, int r, int g, int b, int a) {
        float x0 = (float) -halfWidth.x, y0 = (float) -halfWidth.y, z0 = (float) -halfWidth.z;
        float x1 = (float) halfWidth.x, y1 = (float) halfWidth.y, z1 = (float) halfWidth.z;
        float ex0 = (float) (end.x - halfWidth.x), ey0 = (float) (end.y - halfWidth.y), ez0 = (float) (end.z - halfWidth.z);
        float ex1 = (float) (end.x + halfWidth.x), ey1 = (float) (end.y + halfWidth.y), ez1 = (float) (end.z + halfWidth.z);

        emitBeamVertex(pose, consumer, x0, y0, z0, 0.0F, v0, r, g, b, a);
        emitBeamVertex(pose, consumer, x1, y1, z1, 1.0F, v0, r, g, b, a);
        emitBeamVertex(pose, consumer, ex1, ey1, ez1, 1.0F, v1, r, g, b, a);
        emitBeamVertex(pose, consumer, ex0, ey0, ez0, 0.0F, v1, r, g, b, a);

        emitBeamVertex(pose, consumer, x1, y1, z1, 1.0F, v0, r, g, b, a);
        emitBeamVertex(pose, consumer, x0, y0, z0, 0.0F, v0, r, g, b, a);
        emitBeamVertex(pose, consumer, ex0, ey0, ez0, 0.0F, v1, r, g, b, a);
        emitBeamVertex(pose, consumer, ex1, ey1, ez1, 1.0F, v1, r, g, b, a);
    }

    private static void emitBeamVertex(PoseStack.Pose pose, VertexConsumer consumer,
                                       float x, float y, float z, float u, float v,
                                       int r, int g, int b, int a) {
        consumer.vertex(pose.pose(), x, y, z)
                .color(r, g, b, a)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(0xF000F0)
                .normal(pose.normal(), 0.0F, 1.0F, 0.0F)
                .endVertex();
    }

    private static int lerpInt(int a, int b, float t) {
        return Mth.clamp(Math.round(a + (b - a) * t), 0, 255);
    }

    @Override
    public ResourceLocation getTextureLocation(BaseTurretEntity entity) {
        ResourceLocation tex = entity.getDefinition().textureId();
        boolean inferno = entity.isInfernoTower();
        boolean eagle = entity.isEagleArtillery();
        boolean cryo = (inferno || eagle) && entity.isInfernoCryo();
        if (inferno && cryo && SilenceTurrets.MOD_ID.equals(tex.getNamespace()) && tex.getPath().contains("hellraiser_level")) {
            tex = SilenceTurrets.id(tex.getPath().replace("hellraiser_level", "hellraiser_cryo_level"));
        }
        return tex;
    }

    @Override
    protected boolean isShaking(BaseTurretEntity entity) {
        return entity.isShakingLowHealth() || super.isShaking(entity);
    }

    @Nullable
    private static ResourceLocation glowTextureFor(BaseTurretEntity entity) {
        ResourceLocation tex = entity.getDefinition().textureId();
        if (SilenceTurrets.MOD_ID.equals(tex.getNamespace()) && GLOWING_TEXTURES.contains(tex.getPath())) {
            return SilenceTurrets.id(tex.getPath().replace(".png", "_glow.png"));
        }
        return null;
    }

    private static final class TurretEmissiveLayer extends RenderLayer<BaseTurretEntity, DynamicTurretModel> {
        TurretEmissiveLayer(RenderLayerParent<BaseTurretEntity, DynamicTurretModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, BaseTurretEntity entity,
                           float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                           float netHeadYaw, float headPitch) {
            ResourceLocation glowTex = glowTextureFor(entity);
            if (glowTex == null || entity.isInvisible()) {
                return;
            }
            VertexConsumer consumer = buffer.getBuffer(RenderType.eyes(glowTex));
            this.getParentModel().renderToBuffer(poseStack, consumer, 0xF000F0, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }
    private static boolean shouldShowRangeOverlay(BaseTurretEntity entity) {
        if (!com.silenceturrets.config.TurretConfig.enableRangeOverlay()
                || entity.getDefinition().hostile() || entity.getDefinition().trainingDummy()) {
            return false;
        }
        if (com.silenceturrets.client.ui.ClientTacticalState.isRangePinned(entity.getId())) {
            return true;
        }
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        return mc.player != null && mc.player.isShiftKeyDown();
    }

    private void submitRangeOverlayRings(PoseStack poseStack, MultiBufferSource buffer, float t,
                                         int outerColor, float outerR, int innerColor, float innerR) {
        float pulseAlpha = 0.55F + 0.22F * Mth.sin(t * 0.16F);
        int outerAlpha = Mth.clamp(Math.round(135.0F * pulseAlpha), 50, 190);
        int oR = (outerColor >>> 16) & 0xFF, oG = (outerColor >>> 8) & 0xFF, oB = outerColor & 0xFF;
        int iR = (innerColor >>> 16) & 0xFF, iG = (innerColor >>> 8) & 0xFF, iB = innerColor & 0xFF;
        VertexConsumer consumer = buffer.getBuffer(RenderType.beaconBeam(INFERNO_BEAM_TEX, true));
        poseStack.pushPose();
        PoseStack.Pose pose = poseStack.last();
        int segs = 48;
        float thick = Math.max(0.08F, Math.min(0.20F, outerR * 0.008F));
        float rot = t * 0.012F;
        for (int i = 0; i < segs; i++) {
            if (i % 6 == 0) { continue; }
            float a0 = rot + (i / (float) segs) * Mth.TWO_PI;
            float a1 = rot + ((i + 1) / (float) segs) * Mth.TWO_PI;
            emitGroundRingQuad(pose, consumer, a0, a1, outerR - thick, outerR + thick, 0.06F, oR, oG, oB, outerAlpha);
        }
        for (int c = 0; c < 4; c++) {
            float ang = c * Mth.HALF_PI;
            float dx = Mth.cos(ang), dz = Mth.sin(ang);
            float px = -dz * 0.07F, pz = dx * 0.07F;
            float r0 = Math.max(0.5F, outerR - 0.85F);
            float r1 = outerR + 0.15F;
            emitBeamVertex(pose, consumer, dx * r0 - px, 0.07F, dz * r0 - pz, 0.0F, 0.0F, oR, oG, oB, 210);
            emitBeamVertex(pose, consumer, dx * r0 + px, 0.07F, dz * r0 + pz, 1.0F, 0.0F, oR, oG, oB, 210);
            emitBeamVertex(pose, consumer, dx * r1 + px, 0.07F, dz * r1 + pz, 1.0F, 1.0F, oR, oG, oB, 210);
            emitBeamVertex(pose, consumer, dx * r1 - px, 0.07F, dz * r1 - pz, 0.0F, 1.0F, oR, oG, oB, 210);
        }
        if (innerR > 0.5F) {
            int innerSegs = 36;
            float inThick = 0.08F;
            for (int i = 0; i < innerSegs; i++) {
                float a0 = -rot * 1.4F + (i / (float) innerSegs) * Mth.TWO_PI;
                float a1 = -rot * 1.4F + ((i + 1) / (float) innerSegs) * Mth.TWO_PI;
                emitGroundRingQuad(pose, consumer, a0, a1, innerR - inThick, innerR + inThick, 0.08F, iR, iG, iB, outerAlpha + 25);
            }
        }
        poseStack.popPose();
    }
}
