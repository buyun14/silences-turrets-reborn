package com.silenceturrets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.silenceturrets.block.CatalystFieldManager;
import com.silenceturrets.block.ProjectileCatalystBlock;
import com.silenceturrets.block.entity.CatalystFieldBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Shader-friendly 3D holographic renderer for Elemental Catalyst Fields:
 * - Unlinked / DOME_ONLY pillars render a clean 3D Elemental Dome ground ring + translucent rotating
 *   meridian energy arcs (radius 5.5 blocks) without obstructing player sightlines.
 * - Linked same-kind pillars render a dramatic translucent 3D Energy Curtain Wall (height 4.0 blocks)
 *   with glowing top/bottom energy rails and a shimmering scanline band!
 */
public class CatalystFieldRenderer implements BlockEntityRenderer<CatalystFieldBlockEntity, CatalystFieldRenderer.CatalystRenderState> {
    private static final Identifier BEAM_TEX = Identifier.withDefaultNamespace("textures/entity/beacon_beam.png");

    public static final class CatalystRenderState extends BlockEntityRenderState {
        public ProjectileCatalystBlock.Kind kind = ProjectileCatalystBlock.Kind.BLAZE;
        public float timeTicks = 0.0F;
        public boolean domeMode = true;
        public final List<Vec3> curtainOffsets = new ArrayList<>();
    }

    public CatalystFieldRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public CatalystRenderState createRenderState() {
        return new CatalystRenderState();
    }

    @Override
    public void extractRenderState(CatalystFieldBlockEntity be, CatalystRenderState state, float partialTick,
                                   Vec3 cameraPos, @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, cameraPos, crumbling);
        state.kind = be.getKind();
        state.curtainOffsets.clear();
        Level level = be.getLevel();
        if (level != null) {
            state.timeTicks = (level.getGameTime() % 24000L) + partialTick;
            BlockPos pos = be.getBlockPos();
            List<BlockPos> partners = CatalystFieldManager.getLinkedPartners(level, pos, state.kind);
            if (!partners.isEmpty()) {
                state.domeMode = false;
                for (BlockPos partner : partners) {
                    // Render each curtain quad once (from lower pos) to prevent z-fighting
                    if (pos.compareTo(partner) < 0) {
                        state.curtainOffsets.add(new Vec3(
                                partner.getX() - pos.getX(),
                                partner.getY() - pos.getY(),
                                partner.getZ() - pos.getZ()
                        ));
                    }
                }
            } else {
                state.domeMode = true;
            }
        }
    }

    @Override
    public void submit(CatalystRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        int rgb = state.kind.rgbColor();
        int r = (rgb >>> 16) & 0xFF;
        int g = (rgb >>> 8) & 0xFF;
        int b = rgb & 0xFF;
        float t = state.timeTicks;

        poseStack.pushPose();
        poseStack.translate(0.5, 0.0, 0.5);

        collector.order(2).submitCustomGeometry(poseStack, RenderTypes.beaconBeam(BEAM_TEX, true), (pose, consumer) -> {
            // Subtle floating halo ring around the upper emitter core
            float haloY = 0.78F + 0.06F * Mth.sin(t * 0.14F);
            emitRing(pose, consumer, 0.34F, 0.42F, haloY, 20, t * 0.04F, r, g, b, 185);

            if (state.domeMode) {
                float radius = (float) CatalystFieldManager.DOME_RADIUS;
                float pulse = 0.65F + 0.25F * Mth.sin(t * 0.11F);
                int ringAlpha = Math.clamp(Math.round(130.0F * pulse), 60, 175);
                int arcAlpha = Math.clamp(Math.round(72.0F * pulse), 35, 110);

                // 1. Crisp dashed ground perimeter ring (y = 0.08)
                emitDashedRing(pose, consumer, radius - 0.09F, radius + 0.09F, 0.08F, 48, t * 0.008F, r, g, b, ringAlpha);
                // 2. Subtle mid-altitude equatorial energy band (y = 2.0)
                emitDashedRing(pose, consumer, radius * 0.92F - 0.05F, radius * 0.92F + 0.05F, 2.05F, 40, -t * 0.011F, r, g, b, arcAlpha);
                // 3. Two slowly rotating 3D meridian dome ribs framing the hemisphere
                emitMeridianArc(pose, consumer, radius, t * 0.009F, r, g, b, arcAlpha);
                emitMeridianArc(pose, consumer, radius, t * 0.009F + Mth.HALF_PI, r, g, b, arcAlpha);
            } else {
                for (Vec3 off : state.curtainOffsets) {
                    emitEnergyCurtain(pose, consumer, (float) off.x, (float) off.y, (float) off.z,
                            (float) CatalystFieldManager.CURTAIN_HEIGHT, t, r, g, b);
                }
            }
        });

        poseStack.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    private static void emitRing(PoseStack.Pose pose, VertexConsumer consumer,
                                 float rIn, float rOut, float y, int segs, float rot,
                                 int r, int g, int b, int a) {
        for (int i = 0; i < segs; i++) {
            float a0 = rot + (i / (float) segs) * Mth.TWO_PI;
            float a1 = rot + ((i + 1) / (float) segs) * Mth.TWO_PI;
            emitHorizontalQuad(pose, consumer, a0, a1, rIn, rOut, y, r, g, b, a);
        }
    }

    private static void emitDashedRing(PoseStack.Pose pose, VertexConsumer consumer,
                                       float rIn, float rOut, float y, int segs, float rot,
                                       int r, int g, int b, int a) {
        for (int i = 0; i < segs; i++) {
            if (i % 6 == 0) {
                continue;
            }
            float a0 = rot + (i / (float) segs) * Mth.TWO_PI;
            float a1 = rot + ((i + 1) / (float) segs) * Mth.TWO_PI;
            emitHorizontalQuad(pose, consumer, a0, a1, rIn, rOut, y, r, g, b, a);
        }
    }

    private static void emitHorizontalQuad(PoseStack.Pose pose, VertexConsumer consumer,
                                           float a0, float a1, float rIn, float rOut, float y,
                                           int r, int g, int b, int a) {
        float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
        float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
        float x0 = c0 * rIn, z0 = s0 * rIn;
        float x1 = c0 * rOut, z1 = s0 * rOut;
        float x2 = c1 * rOut, z2 = s1 * rOut;
        float x3 = c1 * rIn, z3 = s1 * rIn;
        v(pose, consumer, x0, y, z0, 0.0F, 0.0F, r, g, b, a);
        v(pose, consumer, x1, y, z1, 1.0F, 0.0F, r, g, b, a);
        v(pose, consumer, x2, y, z2, 1.0F, 1.0F, r, g, b, a);
        v(pose, consumer, x3, y, z3, 0.0F, 1.0F, r, g, b, a);
        // Double-sided so visible from below and above
        v(pose, consumer, x1, y, z1, 1.0F, 0.0F, r, g, b, a);
        v(pose, consumer, x0, y, z0, 0.0F, 0.0F, r, g, b, a);
        v(pose, consumer, x3, y, z3, 0.0F, 1.0F, r, g, b, a);
        v(pose, consumer, x2, y, z2, 1.0F, 1.0F, r, g, b, a);
    }

    private static void emitMeridianArc(PoseStack.Pose pose, VertexConsumer consumer,
                                        float radius, float yaw, int r, int g, int b, int a) {
        float dx = Mth.cos(yaw), dz = Mth.sin(yaw);
        float px = -dz * 0.055F, pz = dx * 0.055F;
        int steps = 24;
        for (int i = 0; i < steps; i++) {
            float e0 = (i / (float) steps) * Mth.PI;
            float e1 = ((i + 1) / (float) steps) * Mth.PI;
            float h0 = Mth.cos(e0) * radius;
            float y0 = 0.25F + Mth.sin(e0) * radius;
            float h1 = Mth.cos(e1) * radius;
            float y1 = 0.25F + Mth.sin(e1) * radius;
            float x0 = dx * h0, z0 = dz * h0;
            float x1 = dx * h1, z1 = dz * h1;
            v(pose, consumer, x0 - px, y0, z0 - pz, 0.0F, 0.0F, r, g, b, a);
            v(pose, consumer, x0 + px, y0, z0 + pz, 1.0F, 0.0F, r, g, b, a);
            v(pose, consumer, x1 + px, y1, z1 + pz, 1.0F, 1.0F, r, g, b, a);
            v(pose, consumer, x1 - px, y1, z1 - pz, 0.0F, 1.0F, r, g, b, a);
            v(pose, consumer, x0 + px, y0, z0 + pz, 1.0F, 0.0F, r, g, b, a);
            v(pose, consumer, x0 - px, y0, z0 - pz, 0.0F, 0.0F, r, g, b, a);
            v(pose, consumer, x1 - px, y1, z1 - pz, 0.0F, 1.0F, r, g, b, a);
            v(pose, consumer, x1 + px, y1, z1 + pz, 1.0F, 1.0F, r, g, b, a);
        }
    }

    private static void emitEnergyCurtain(PoseStack.Pose pose, VertexConsumer consumer,
                                          float dx, float dy, float dz, float height, float t,
                                          int r, int g, int b) {
        float y0A = 0.30F;
        float y1A = y0A + height;
        float y0B = dy + 0.30F;
        float y1B = y0B + height;
        float scroll = (t * 0.035F) % 1.0F;
        float pulse = 0.72F + 0.22F * Mth.sin(t * 0.14F);
        int veilAlpha = Math.clamp(Math.round(78.0F * pulse), 42, 112);
        int railAlpha = Math.clamp(Math.round(205.0F * pulse), 130, 235);

        // Main translucent curtain veil (double-sided)
        emitQuadDoubleSided(pose, consumer,
                0.0F, y0A, 0.0F,
                dx, y0B, dz,
                dx, y1B, dz,
                0.0F, y1A, 0.0F,
                scroll, scroll + 1.0F, r, g, b, veilAlpha);

        // Bright bottom energy rail
        emitQuadDoubleSided(pose, consumer,
                0.0F, y0A, 0.0F,
                dx, y0B, dz,
                dx, y0B + 0.16F, dz,
                0.0F, y0A + 0.16F, 0.0F,
                0.0F, 1.0F, Math.min(255, r + 40), Math.min(255, g + 40), Math.min(255, b + 40), railAlpha);

        // Bright top energy rail
        emitQuadDoubleSided(pose, consumer,
                0.0F, y1A - 0.16F, 0.0F,
                dx, y1B - 0.16F, dz,
                dx, y1B, dz,
                0.0F, y1A, 0.0F,
                0.0F, 1.0F, Math.min(255, r + 40), Math.min(255, g + 40), Math.min(255, b + 40), railAlpha);

        // Rising holographic scanline band
        float scanFrac = (t * 0.02F) % 1.0F;
        float scanA = y0A + scanFrac * (height - 0.28F);
        float scanB = y0B + scanFrac * (height - 0.28F);
        emitQuadDoubleSided(pose, consumer,
                0.0F, scanA, 0.0F,
                dx, scanB, dz,
                dx, scanB + 0.24F, dz,
                0.0F, scanA + 0.24F, 0.0F,
                0.0F, 1.0F, 255, 255, 255, 110);
    }

    private static void emitQuadDoubleSided(PoseStack.Pose pose, VertexConsumer consumer,
                                            float x0, float y0, float z0,
                                            float x1, float y1, float z1,
                                            float x2, float y2, float z2,
                                            float x3, float y3, float z3,
                                            float v0, float v1,
                                            int r, int g, int b, int a) {
        v(pose, consumer, x0, y0, z0, 0.0F, v0, r, g, b, a);
        v(pose, consumer, x1, y1, z1, 1.0F, v0, r, g, b, a);
        v(pose, consumer, x2, y2, z2, 1.0F, v1, r, g, b, a);
        v(pose, consumer, x3, y3, z3, 0.0F, v1, r, g, b, a);
        v(pose, consumer, x1, y1, z1, 1.0F, v0, r, g, b, a);
        v(pose, consumer, x0, y0, z0, 0.0F, v0, r, g, b, a);
        v(pose, consumer, x3, y3, z3, 0.0F, v1, r, g, b, a);
        v(pose, consumer, x2, y2, z2, 1.0F, v1, r, g, b, a);
    }

    private static void v(PoseStack.Pose pose, VertexConsumer consumer,
                          float x, float y, float z, float u, float v,
                          int r, int g, int b, int a) {
        consumer.addVertex(pose.pose(), x, y, z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0x00F000F0)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }
}
