package com.silenceturrets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.drone.entity.CompanionDroneEntity.Shot;
import com.silenceturrets.turret.combat.ProjectileStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.world.phys.Vec3;

/** All geometry for one shot shares a draw submission. No entity lookups on the render thread. */
final class DroneWeaponEffects {
    private static final Identifier TEXTURE = SilenceTurrets.id("textures/entity/projectile/inferno_beam.png");
    private final PoseStack.Pose pose;
    private final VertexConsumer buffer;
    private final Vec3 right, up;
    private final float scroll;

    private DroneWeaponEffects(PoseStack.Pose pose, VertexConsumer buffer, Vec3 direction, float time) {
        this.pose = pose;
        this.buffer = buffer;
        Vec3 forward = direction.normalize();
        right = forward.cross(Math.abs(forward.y) > .94 ? new Vec3(1,0,0) : new Vec3(0,1,0)).normalize();
        up = right.cross(forward);
        scroll = -(time % 32) * .25f;
    }

    static void trail(TurretProjectileRenderState state, PoseStack poses, SubmitNodeCollector collector) {
        if (Minecraft.getInstance().options.particles().get() == ParticleStatus.MINIMAL) return;
        Vec3 tail = state.droneTrail;
        int color = state.droneColor;
        double width = state.style == ProjectileStyle.DART ? .036 : .056;
        collector.order(2).submitCustomGeometry(poses, RenderTypes.beaconBeam(TEXTURE, true), (pose, out) -> {
            var fx = new DroneWeaponEffects(pose, out, tail, 0);
            fx.stroke(Vec3.ZERO, tail, width, .002, color, 173);
            fx.stroke(Vec3.ZERO, tail.scale(.72), width * .48, .002, 0xF2FFFF, 230);
        });
    }

    static void submit(CompanionDroneRenderState state, PoseStack poses, SubmitNodeCollector collector) {
        if (state.beamTargetOffset == null && state.shotVector == null) return;
        ParticleStatus particles = Minecraft.getInstance().options.particles().get();
        boolean detailed = particles == ParticleStatus.ALL && state.distanceToCameraSq < 64 * 64;
        boolean fpv = state.hideBodyForFirstPersonFpv;
        poses.pushPose();
        poses.translate(0, .24, 0);
        if (state.beamTargetOffset != null && state.beamTargetOffset.lengthSqr() > .01) {
            Vec3 end = state.beamTargetOffset;
            float time = state.ageInTicks;
            float charge = state.beamCharge;
            int color = state.beamColorRgb;
            collector.order(2).submitCustomGeometry(poses, RenderTypes.beaconBeam(TEXTURE, true), (pose, out) -> {
                var fx = new DroneWeaponEffects(pose, out, end, time);
                double radius = (.063 + charge * .048) * (1 + .07 * Math.sin(time * .9));
                Vec3 start = fx.muzzle(end, fpv);
                fx.beam(start, end, radius, color, 1);
                if (detailed) {
                    double phase = (time % 9) / 9;
                    fx.stroke(start.lerp(end, phase * .83), start.lerp(end, phase * .83 + .17),
                            radius * 1.4, radius * .5, 0xFFFFFF, 148);
                    if (!fpv) fx.ring(start, radius * 2, .022, time * .18, color, 188, 12);
                    fx.ring(end, radius * (2.5 + phase * 2), .021, -time * .12, color, (int)(194 * (1-phase)), 12);
                }
            });
        }
        Vec3 end = state.shotVector;
        if (end != null && end.lengthSqr() > .01) {
            poses.translate(state.shotOffset.x, state.shotOffset.y, state.shotOffset.z);
            Shot kind = state.shot;
            int color = state.shotColor;
            float age = state.shotAge;
            boolean swarm = state.swarm;
            collector.order(2).submitCustomGeometry(poses, RenderTypes.beaconBeam(TEXTURE, true), (pose, out) -> {
                var fx = new DroneWeaponEffects(pose, out, end, age);
                fx.pulse(kind, end, color, age, swarm, fpv, detailed);
            });
        }
        poses.popPose();
    }

    private Vec3 muzzle(Vec3 end, boolean fpv) {
        // Keep the bright centerline below the reticle and outside the near clip plane.
        return fpv ? end.normalize().scale(Math.min(.65, end.length() * .45)).add(up.scale(-.19)) : Vec3.ZERO;
    }

    private void pulse(Shot kind, Vec3 end, int color, float age, boolean swarm, boolean fpv, boolean detailed) {
        Vec3 start = muzzle(end, fpv);
        if (kind == Shot.MIST) {
            for (int i = 0; i < (detailed ? 3 : 1); i++) {
                double t = (age - i * .85) / 5.3;
                if (t <= 0 || t >= 1) continue;
                double radius = .08 + end.length() * t * .25;
                ring(start.lerp(end, t), radius, .035 + .03*t, age*.16 + i,
                        i == 0 ? 0xC7FBFF : color, (int)(185 * (1-t)), 16);
            }
            return;
        }
        double life = swarm ? 3 : kind == Shot.INTERCEPT ? 4 : 5;
        double t = age / life;
        if (t >= 1) return;
        double width = (swarm ? .036 : .072) * (1 + Math.min(1.4, end.length() / 110));
        if (kind == Shot.MARK) width *= .45;
        double fade = 1 - t;
        if (kind == Shot.INTERCEPT && detailed) {
            arc(start, end, width, color, fade, age);
        } else {
            beam(start, end, width, color, fade);
        }
        if (!detailed) return;
        if (kind == Shot.STRIKE) {
            double front = Math.min(1, .22 + t * 1.45);
            double back = Math.max(0, front - Math.min(.28, 6 / end.length()));
            stroke(start.lerp(end, back), start.lerp(end, front), .005, width * 1.6, 0xEDFFFF, (int)(240*fade));
        }
        if (!fpv && t < .55) {
            ring(start, .1 + t * .42, .024, age, color, (int)(210*fade), 10);
            flash(start, width, color, fade);
        }
        if (kind != Shot.MISS) {
            double burst = Math.min(1.35, .25 + end.length() * .009) * (swarm ? .55 : 1);
            flash(end, width * 1.4, color, fade);
            ring(end, burst * (.3 + t), width * .48, age*.23, color, (int)(215 * (1-t)), 12);
            for (int i=0; i<(swarm ? 3 : 6); i++) {
                Vec3 ray = radial(i * 2.4).scale(burst * (i%2 == 0 ? 1.5 : 1));
                stroke(end.add(ray.scale(t)), end.add(ray.scale(t+.36)), width * .56, .001,
                        i%2 == 0 ? color : 0xFFFFFF, (int)(240 * (1-t)));
            }
        }
    }

    private void flash(Vec3 center, double width, int color, double fade) {
        for (int i = 0; i < 4; i++) {
            Vec3 axis = radial(i * Math.PI / 2);
            Vec3 point = center.add(axis.scale(width * fade * (i % 2 == 0 ? 4 : 6)));
            stroke(center, point, width, .002, color, (int)(230 * fade));
            stroke(center, center.lerp(point, .68), width * .42, .001, 0xFFFFFF, (int)(255 * fade));
        }
    }

    private void arc(Vec3 start, Vec3 end, double width, int color, double fade, float age) {
        Vec3 prev = start;
        int segments = Math.clamp((int)(end.length() * 1.8), 5, 20);
        double jitter = Math.min(.22, end.length() * .04);
        for (int i=1; i<=segments; i++) {
            double t = (double)i / segments;
            Vec3 offset = radial(i * 2.4 + age * .84).scale(jitter * Math.sin(Math.PI*t));
            Vec3 next = start.lerp(end, t).add(offset);
            stroke(prev, next, width * 1.32, width, color, (int)(186 * fade));
            stroke(prev, next, width * .52, width * .36, 0xF3FAFF, (int)(255 * fade));
            if (i % 4 == 2 && i < segments) {
                Vec3 tip = next.add(offset.scale(2)).add(end.subtract(start).scale(.44 / segments));
                stroke(next, tip, width * .58, .002, color, (int)(222 * fade));
            }
            prev = next;
        }
    }

    private void beam(Vec3 start, Vec3 end, double width, int color, double fade) {
        stroke(start, end, width * .44, width * .38, 0xFFFFFF, (int)(250 * fade));
        stroke(start, end, width, width * .85, color, (int)(196 * fade));
        stroke(start, end, width * 1.75, width * 1.35, color, (int)(75 * fade));
    }

    private Vec3 radial(double angle) {
        return right.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
    }

    private void ring(Vec3 center, double radius, double thickness, double angle, int color, int alpha, int sides) {
        Vec3 prev = radial(angle);
        for (int i=1; i<=sides; i++) {
            Vec3 next = radial(angle + i * Math.PI * 2 / sides);
            if (i % 4 != 0) {
                ribbon(center.add(prev.scale(radius)), center.add(next.scale(radius)),
                        prev.scale(thickness), next.scale(thickness), color, alpha);
            }
            prev = next;
        }
    }

    private void stroke(Vec3 a, Vec3 b, double w0, double w1, int color, int alpha) {
        if (alpha <= 0) return;
        ribbon(a,b,right.scale(w0),right.scale(w1),color,alpha);
        ribbon(a,b,up.scale(w0),up.scale(w1),color,alpha);
    }

    private void ribbon(Vec3 a, Vec3 b, Vec3 w0, Vec3 w1, int color, int alpha) {
        Vec3 p = a.subtract(w0), q = a.add(w0), r = b.add(w1), s = b.subtract(w1);
        vertex(p,0,0,color,alpha); vertex(q,1,0,color,alpha); vertex(r,1,1,color,alpha); vertex(s,0,1,color,alpha);
        vertex(q,1,0,color,alpha); vertex(p,0,0,color,alpha); vertex(s,0,1,color,alpha); vertex(r,1,1,color,alpha);
    }

    private void vertex(Vec3 point, float u, float v, int color, int alpha) {
        buffer.addVertex(pose, (float)point.x, (float)point.y, (float)point.z)
                .setColor((color >> 16) & 255, (color >> 8) & 255, color & 255, alpha)
                .setUv(u, v + scroll).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0x00F000F0).setNormal(pose, 0, 1, 0);
    }
}