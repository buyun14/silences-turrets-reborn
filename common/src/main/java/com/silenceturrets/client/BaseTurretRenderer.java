package com.silenceturrets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.model.PortedTurretModels;
import com.silenceturrets.client.ui.ClientTacticalState;
import com.silenceturrets.client.ui.TurretUiTheme;
import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.item.TargetDesignatorItem;
import com.silenceturrets.item.TurretPlacerItem;
import com.silenceturrets.item.TurretToolItem;
import com.silenceturrets.turret.data.TurretDefinitions;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Unified turret renderer dynamically selecting from all 39 ported Blockbench 3D models,
 * with full-bright emissive glow overlays AND true 3D double-layer continuous Inferno / Cryo energy beams.
 */
public class BaseTurretRenderer extends MobRenderer<BaseTurretEntity, TurretRenderState, DynamicTurretModel> {
    private static final Identifier INFERNO_BEAM_TEX = SilenceTurrets.id("textures/entity/projectile/inferno_beam.png");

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

    private final Map<Identifier, DynamicTurretModel> models = new HashMap<>();
    private final DynamicTurretModel fallbackModel;
    private final ItemModelResolver itemModelResolver;

    public BaseTurretRenderer(EntityRendererProvider.Context context) {
        super(context, bakeFallback(context), 0.5F);
        this.fallbackModel = this.model;
        this.itemModelResolver = context.getItemModelResolver();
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
    public TurretRenderState createRenderState() {
        return new TurretRenderState();
    }

    @Override
    public boolean shouldRender(BaseTurretEntity entity, Frustum frustum, double camX, double camY, double camZ, float partialTick) {
        if (super.shouldRender(entity, frustum, camX, camY, camZ, partialTick)) {
            return true;
        }
        return entity.hasActiveInfernoBeams() || entity.hasActiveEagleReticle() || shouldShowRangeOverlay(entity);
    }

    private static boolean shouldShowRangeOverlay(BaseTurretEntity entity) {
        if (!TurretConfig.enableRangeOverlay() || entity.getDefinition().hostile() || entity.getDefinition().trainingDummy()) {
            return false;
        }
        if (ClientTacticalState.isRangePinned(entity.getId())) {
            return true;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.player.isShiftKeyDown()) {
            return false;
        }
        if (entity.distanceToSqr(mc.player) > 20.0 * 20.0) {
            return false;
        }
        var main = mc.player.getMainHandItem().getItem();
        var off = mc.player.getOffhandItem().getItem();
        return main instanceof TurretToolItem || main instanceof TurretPlacerItem || main instanceof TargetDesignatorItem
                || off instanceof TurretToolItem || off instanceof TurretPlacerItem || off instanceof TargetDesignatorItem;
    }

    @Override
    public void extractRenderState(BaseTurretEntity entity, TurretRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        Identifier tex = entity.getDefinition().textureId();
        boolean inferno = entity.isInfernoTower();
        boolean eagle = entity.isEagleArtillery();
        boolean cryo = (inferno || eagle) && entity.isInfernoCryo();
        if (inferno && cryo && SilenceTurrets.MOD_ID.equals(tex.getNamespace()) && tex.getPath().contains("hellraiser_level")) {
            tex = SilenceTurrets.id(tex.getPath().replace("hellraiser_level", "hellraiser_cryo_level"));
        }
        state.texture = tex;
        state.modelId = entity.getDefinition().modelId();
        if (SilenceTurrets.MOD_ID.equals(tex.getNamespace()) && GLOWING_TEXTURES.contains(tex.getPath())) {
            state.glowTexture = SilenceTurrets.id(tex.getPath().replace(".png", "_glow.png"));
        } else {
            state.glowTexture = null;
        }
        state.shakingLowHealth = entity.isShakingLowHealth();
        String path = entity.getDefinition().id().getPath();
        if (eagle) {
            state.dynamicShadowRadius = 1.55F;
        } else if (path.contains("black_hole")) {
            state.dynamicShadowRadius = 1.05F;
        } else if (path.contains("heavy_crossbow") || path.contains("ice_cannon") || path.contains("plasma")
                || path.contains("rapid_electro") || path.contains("ball_lightning") || path.contains("tyrant")
                || path.contains("hellraiser")) {
            state.dynamicShadowRadius = 0.72F;
        } else {
            state.dynamicShadowRadius = 0.55F;
        }

        // Extract Eagle Artillery flagship animation & 3D ground reticle offset
        state.eagleArtillery = eagle;
        state.eagleTier = entity.getDefinition().tier();
        state.eagleRecoilTicksAgo = eagle ? Math.max(0, entity.tickCount - entity.getEagleRecoilTick()) : 999;
        state.eagleLockOffset = null;
        if (eagle) {
            String lockCsv = entity.getEagleLockPosCsv();
            if (!lockCsv.isEmpty()) {
                String[] parts = lockCsv.split(",");
                if (parts.length == 3) {
                    try {
                        double lx = Double.parseDouble(parts[0]);
                        double ly = Double.parseDouble(parts[1]);
                        double lz = Double.parseDouble(parts[2]);
                        double ex = Mth.lerp(partialTick, entity.xo, entity.getX());
                        double ey = Mth.lerp(partialTick, entity.yo, entity.getY());
                        double ez = Mth.lerp(partialTick, entity.zo, entity.getZ());
                        state.eagleLockOffset = new Vec3(lx - ex, ly - ey, lz - ez);
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }

        // Extract continuous 3D Inferno / Cryo beam targets
        state.infernoTower = inferno;
        state.infernoMulti = inferno && entity.isInfernoMultiMode();
        state.infernoCryo = cryo;
        state.infernoHeat = inferno ? entity.getInfernoHeat() : 0.0F;
        state.infernoTier = entity.getDefinition().tier();

        // Extract tactical 3D ground range / support aura / blind-zone ring state
        state.showRangeOverlay = shouldShowRangeOverlay(entity);
        state.overlayOuterRadius = 0.0F;
        state.overlayInnerRadius = 0.0F;
        if (state.showRangeOverlay) {
            var def = entity.getDefinition();
            state.overlayOuterRadius = (float) Math.max(2.0, entity.getStats().range());
            state.overlayOuterColor = TurretUiTheme.factionAccent(def.faction(), cryo);
            if (eagle) {
                state.overlayInnerRadius = 8.0F;
                state.overlayInnerColor = TurretUiTheme.ACCENT_RED;
            } else if (TurretDefinitions.BEHAVIOR_ALCHEMIST_BREW.equals(def.attackBehaviorId())) {
                state.overlayInnerRadius = 8.0F;
                state.overlayInnerColor = TurretUiTheme.ACCENT_VIOLET;
            } else if (TurretDefinitions.BEHAVIOR_TACTICAL_RADAR.equals(def.attackBehaviorId())) {
                state.overlayInnerRadius = 10.0F;
                state.overlayInnerColor = TurretUiTheme.ACCENT_CYAN;
            } else if (def.supportPylon()) {
                state.overlayInnerRadius = (float) Math.min(12.0, state.overlayOuterRadius);
                state.overlayInnerColor = TurretUiTheme.ACCENT_GOLD;
            }
        }
        state.infernoEyeHeight = entity.getInfernoEyeHeight();
        state.specialState = entity.getSpecialState();
        ItemStack magnetItem = entity.getMagnetHeldItem();
        if (!magnetItem.isEmpty()) {
            this.itemModelResolver.updateForLiving(state.magnetHeldItemState, magnetItem, ItemDisplayContext.GROUND, entity);
        } else {
            state.magnetHeldItemState.clear();
        }
        state.infernoBeamTargets.clear();
        if (inferno) {
            String csv = entity.getInfernoTargetsCsv();
            if (!csv.isEmpty()) {
                double ex = Mth.lerp(partialTick, entity.xo, entity.getX());
                double ey = Mth.lerp(partialTick, entity.yo, entity.getY()) + state.infernoEyeHeight;
                double ez = Mth.lerp(partialTick, entity.zo, entity.getZ());
                for (String part : csv.split(",")) {
                    try {
                        int id = Integer.parseInt(part.trim());
                        Entity target = entity.level().getEntity(id);
                        if (target != null && target.isAlive()) {
                            double tx = Mth.lerp(partialTick, target.xo, target.getX());
                            double ty = Mth.lerp(partialTick, target.yo, target.getY()) + target.getBbHeight() * 0.52;
                            double tz = Mth.lerp(partialTick, target.zo, target.getZ());
                            state.infernoBeamTargets.add(new Vec3(tx - ex, ty - ey, tz - ez));
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
    }

    @Override
    protected boolean isShaking(TurretRenderState state) {
        return state.shakingLowHealth || super.isShaking(state);
    }

    @Override
    protected float getShadowRadius(TurretRenderState state) {
        return state.dynamicShadowRadius;
    }

    @Override
    public void submit(TurretRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        this.model = models.getOrDefault(state.modelId, fallbackModel);
        super.submit(state, poseStack, collector, camera);

        if (state.infernoTower && !state.infernoBeamTargets.isEmpty()) {
            submitInfernoBeams(state, poseStack, collector);
        }
        if (state.eagleArtillery && state.eagleLockOffset != null) {
            submitEagleTargetingReticle(state, poseStack, collector);
        }
        if (state.showRangeOverlay && state.overlayOuterRadius > 0.5F) {
            submitRangeOverlayRings(state, poseStack, collector);
        }
        if (!state.magnetHeldItemState.isEmpty()) {
            submitMagnetHeldItem(state, poseStack, collector);
        }
    }

    /**
     * Renders the Magnetic Disarmer's captured enemy equipment hovering & spinning rapidly above
     * its horseshoe magnet tips, framed by a crackling purple-cyan electromagnetic containment ring!
     */
    private void submitMagnetHeldItem(TurretRenderState state, PoseStack poseStack, SubmitNodeCollector collector) {
        float t = state.ageInTicks;
        float bobY = 1.48F + 0.08F * Mth.sin(t * 0.22F);

        // 1. 3D spinning captured helmet / weapon / crossbow / shield
        poseStack.pushPose();
        poseStack.translate(0.0F, bobY, 0.0F);
        poseStack.rotateDegrees(Axis.YP, t * 11.5F);
        poseStack.rotateDegrees(Axis.XP, 18.0F * Mth.sin(t * 0.17F));
        poseStack.rotateDegrees(Axis.ZP, 14.0F * Mth.cos(t * 0.13F));
        poseStack.scale(1.25F, 1.25F, 1.25F);
        state.magnetHeldItemState.submit(poseStack, collector, 0x00F000F0, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();

        // 2. Crackling purple-cyan electromagnetic containment halo around the trapped gear
        poseStack.pushPose();
        poseStack.translate(0.0F, bobY, 0.0F);
        collector.order(2).submitCustomGeometry(poseStack, RenderTypes.beaconBeam(INFERNO_BEAM_TEX, true), (pose, consumer) -> {
            int segs = 24;
            float rot = t * 0.14F;
            for (int i = 0; i < segs; i++) {
                float a0 = rot + (i / (float) segs) * Mth.TWO_PI;
                float a1 = rot + ((i + 1) / (float) segs) * Mth.TWO_PI;
                boolean alt = (i & 1) == 0;
                emitGroundRingQuad(pose, consumer, a0, a1, 0.36F, 0.44F, 0.0F,
                        alt ? 196 : 78, alt ? 108 : 228, 255, 195);
            }
        });
        poseStack.popPose();
    }

    /**
     * Renders shaderpack-safe translucent 3D tactical ground range rings (outer effective range +
     * optional inner aura/blind-zone ring + 4 cardinal ticks).
     */
    private void submitRangeOverlayRings(TurretRenderState state, PoseStack poseStack, SubmitNodeCollector collector) {
        float t = state.ageInTicks;
        float pulseAlpha = 0.55F + 0.22F * Mth.sin(t * 0.16F);
        int outerAlpha = Math.clamp(Math.round(135.0F * pulseAlpha), 50, 190);
        int oR = (state.overlayOuterColor >>> 16) & 0xFF;
        int oG = (state.overlayOuterColor >>> 8) & 0xFF;
        int oB = state.overlayOuterColor & 0xFF;
        float outerR = state.overlayOuterRadius;
        float innerR = state.overlayInnerRadius;
        int iR = (state.overlayInnerColor >>> 16) & 0xFF;
        int iG = (state.overlayInnerColor >>> 8) & 0xFF;
        int iB = state.overlayInnerColor & 0xFF;

        poseStack.pushPose();
        collector.order(2).submitCustomGeometry(poseStack, RenderTypes.beaconBeam(INFERNO_BEAM_TEX, true), (pose, consumer) -> {
            int segs = 48;
            float thick = Math.max(0.08F, Math.min(0.20F, outerR * 0.008F));
            float rot = t * 0.012F;
            for (int i = 0; i < segs; i++) {
                // Crisp dashed cadence (leave subtle gap every 6th segment)
                if (i % 6 == 0) {
                    continue;
                }
                float a0 = rot + (i / (float) segs) * Mth.TWO_PI;
                float a1 = rot + ((i + 1) / (float) segs) * Mth.TWO_PI;
                emitGroundRingQuad(pose, consumer, a0, a1, outerR - thick, outerR + thick, 0.06F, oR, oG, oB, outerAlpha);
            }
            // Cardinal compass ticks pointing inward from outer ring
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
        });
        poseStack.popPose();
    }

    /**
     * Renders the iconic CoC Eagle Artillery 3D rotating concentric ground targeting crosshair
     * + vertical orbital sky-lock laser beam at the locked target zone (Golden-Amber Lv1,
     * Amethyst-Platinum Lv2, Glacial Cyan-White when Cryo-augmented).
     */
    private void submitEagleTargetingReticle(TurretRenderState state, PoseStack poseStack, SubmitNodeCollector collector) {
        Vec3 offset = state.eagleLockOffset;
        if (offset == null) {
            return;
        }
        float t = state.ageInTicks;
        boolean cryo = state.infernoCryo;
        boolean lv2 = state.eagleTier >= 5;
        boolean firing = state.specialState >= 3;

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

        collector.order(2).submitCustomGeometry(poseStack, RenderTypes.beaconBeam(INFERNO_BEAM_TEX, true), (pose, consumer) -> {
            // 1. Outer segmented rotating targeting ring (4 glowing arc quadrants)
            int segments = 32;
            float ringThick = 0.16F;
            for (int i = 0; i < segments; i++) {
                // Leave crisp 1-segment cardinal sight gaps every 8 segments for military crosshair aesthetic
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
                // Underside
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
        });

        poseStack.popPose();
    }

    private static void emitGroundRingQuad(PoseStack.Pose pose, VertexConsumer consumer,
                                           float a0, float a1, float rIn, float rOut, float y,
                                           int r, int g, int b, int a) {
        float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
        float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
        // Top face
        emitBeamVertex(pose, consumer, c0 * rIn, y, s0 * rIn, 0.0F, 0.0F, r, g, b, a);
        emitBeamVertex(pose, consumer, c0 * rOut, y, s0 * rOut, 1.0F, 0.0F, r, g, b, a);
        emitBeamVertex(pose, consumer, c1 * rOut, y, s1 * rOut, 1.0F, 1.0F, r, g, b, a);
        emitBeamVertex(pose, consumer, c1 * rIn, y, s1 * rIn, 0.0F, 1.0F, r, g, b, a);
        // Bottom face (visible from below too)
        emitBeamVertex(pose, consumer, c0 * rOut, y, s0 * rOut, 1.0F, 0.0F, r, g, b, a);
        emitBeamVertex(pose, consumer, c0 * rIn, y, s0 * rIn, 0.0F, 0.0F, r, g, b, a);
        emitBeamVertex(pose, consumer, c1 * rIn, y, s1 * rIn, 0.0F, 1.0F, r, g, b, a);
        emitBeamVertex(pose, consumer, c1 * rOut, y, s1 * rOut, 1.0F, 1.0F, r, g, b, a);
    }

    private void submitInfernoBeams(TurretRenderState state, PoseStack poseStack, SubmitNodeCollector collector) {
        float heat = state.infernoHeat;
        float t = state.ageInTicks;
        boolean cryo = state.infernoCryo;
        boolean multi = state.infernoMulti;
        int tier = state.infernoTier;

        // Compute dynamic double-layer colors (Molten Crimson -> Gold -> Lv4 Platinum-White OR Cryo Blue -> Cyan -> Ice-White)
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
                    // Lv4 signature: incandescent platinum-white lava core + bright gold-lava corona!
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

        final int fCoreR = coreR, fCoreG = coreG, fCoreB = coreB;
        final int fHaloR = haloR, fHaloG = haloG, fHaloB = haloB, fHaloA = haloA;
        final Vec3[] beams = state.infernoBeamTargets.toArray(new Vec3[0]);

        poseStack.pushPose();
        poseStack.translate(0.0, state.infernoEyeHeight, 0.0);

        // Layer 1: High-intensity inner energy beam core
        collector.order(2).submitCustomGeometry(poseStack, RenderTypes.beaconBeam(INFERNO_BEAM_TEX, true), (pose, consumer) -> {
            for (int i = 0; i < beams.length; i++) {
                float rScale = (!multi && i > 0) ? 0.65F : 1.0F;
                renderCrossedBeam(pose, consumer, beams[i], coreRadius * rScale, spinAngle + i * 0.7F, vScroll,
                        fCoreR, fCoreG, fCoreB, 250);
            }
        });

        // Layer 2: Wide translucent spinning plasma / glacial corona halo
        collector.order(3).submitCustomGeometry(poseStack, RenderTypes.beaconBeam(INFERNO_BEAM_TEX, true), (pose, consumer) -> {
            for (int i = 0; i < beams.length; i++) {
                float rScale = (!multi && i > 0) ? 0.65F : 1.0F;
                renderCrossedBeam(pose, consumer, beams[i], haloRadius * rScale, -spinAngle * 0.65F + i * 0.7F, vScroll * 0.75F,
                        fHaloR, fHaloG, fHaloB, fHaloA);
            }
        });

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

        // Front face
        emitBeamVertex(pose, consumer, x0, y0, z0, 0.0F, v0, r, g, b, a);
        emitBeamVertex(pose, consumer, x1, y1, z1, 1.0F, v0, r, g, b, a);
        emitBeamVertex(pose, consumer, ex1, ey1, ez1, 1.0F, v1, r, g, b, a);
        emitBeamVertex(pose, consumer, ex0, ey0, ez0, 0.0F, v1, r, g, b, a);

        // Back face (ensures visibility from every angle regardless of backface culling)
        emitBeamVertex(pose, consumer, x1, y1, z1, 1.0F, v0, r, g, b, a);
        emitBeamVertex(pose, consumer, x0, y0, z0, 0.0F, v0, r, g, b, a);
        emitBeamVertex(pose, consumer, ex0, ey0, ez0, 0.0F, v1, r, g, b, a);
        emitBeamVertex(pose, consumer, ex1, ey1, ez1, 1.0F, v1, r, g, b, a);
    }

    private static void emitBeamVertex(PoseStack.Pose pose, VertexConsumer consumer,
                                       float x, float y, float z, float u, float v,
                                       int r, int g, int b, int a) {
        consumer.addVertex(pose, x, y, z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xF000F0)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    private static int lerpInt(int a, int b, float t) {
        return Math.clamp(Math.round(a + (b - a) * t), 0, 255);
    }

    @Override
    public Identifier getTextureLocation(TurretRenderState state) {
        return state.texture;
    }

    private static final class TurretEmissiveLayer extends RenderLayer<TurretRenderState, DynamicTurretModel> {
        TurretEmissiveLayer(RenderLayerParent<TurretRenderState, DynamicTurretModel> parent) {
            super(parent);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector collector, int packedLight,
                           TurretRenderState state, float yRot, float xRot) {
            if (state.glowTexture == null || state.isInvisible) {
                return;
            }
            collector.order(1).submitModel(
                    this.getParentModel(),
                    state,
                    poseStack,
                    RenderTypes.eyes(state.glowTexture),
                    packedLight,
                    OverlayTexture.NO_OVERLAY,
                    state.outlineColor
            );
        }
    }
}
