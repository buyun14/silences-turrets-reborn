package com.silenceturrets.drone;

import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** One simulation step per server tick. No entity mutations or weapon actions during replay. */
public final class Flight {
    private Flight() {}
    public enum Mode { SPORT, PRECISION, ASSIST, ACRO }
    public static final float RAD = (float) (Math.PI / 180);

    public record Pose(float yaw, float pitch, float roll) {
        public Quaternionf rotation() {
            return new Quaternionf().rotationYXZ(-yaw * RAD, pitch * RAD, roll * RAD);
        }

        public Pose turn(float dx, float dy, float bank) {
            Quaternionf q = rotation().rotateYXZ(-dx * RAD, dy * RAD, bank * RAD).normalize();
            Vector3f e = q.getEulerAnglesYXZ(new Vector3f());
            return new Pose(-e.y / RAD, e.x / RAD, e.z / RAD);
        }

        public Pose level() {
            return new Pose(yaw, approachZero(pitch), approachZero(roll));
        }

        private static float approachZero(float v) {
            return Math.abs(v) < 0.5f ? 0 : v * 0.65f;
        }
    }

    public record Input(Mode mode, Pose pose, int forward, int right, int vertical,
                        boolean boost, boolean hover, boolean recovering) {}
    public record Motion(Vec3 velocity, float throttle) {}

    public static Motion step(Motion old, Input in, double speed, double accel, boolean submerged) {
        double scale = (in.boost ? 1.28 : 1) * (submerged ? 0.62 : 1);
        Vec3 v = old.velocity;
        float throttle = 1;
        if (in.hover || in.recovering) {
            v = v.scale(in.hover ? 0.48 : 0.76);
        } else if (in.mode == Mode.ACRO) {
            throttle = net.minecraft.util.Mth.clamp(old.throttle + in.forward * 0.075f, 0f, 2f);
            Vector3f up = in.pose.rotation().transformUnitPositiveY(new Vector3f());
            v = v.scale(0.98).add(new Vec3(up.x * throttle, up.y * throttle - 1, up.z * throttle)
                    .scale(accel * scale * 0.55));
        } else {
            double yaw = Math.toRadians(in.pose.yaw);
            double sin = Math.sin(yaw), cos = Math.cos(yaw);
            Vec3 dir = new Vec3(-sin * in.forward - cos * in.right, in.vertical,
                    cos * in.forward - sin * in.right);
            boolean idle = dir.lengthSqr() < 0.001;
            double drag = switch (in.mode) {
                case PRECISION -> idle ? 0.18 : 0.48;
                case ASSIST -> idle ? 0.91 : 0.94;
                default -> idle ? 0.43 : 0.74;
            };
            if (in.mode == Mode.PRECISION) scale *= 0.44;
            v = v.scale(drag);
            if (in.mode == Mode.ASSIST && in.vertical == 0) v = v.multiply(1, 0.45, 1);
            if (!idle) v = v.add(dir.normalize().scale(accel * scale * (in.mode == Mode.ASSIST ? 0.46 : 1)));
        }
        double limit = speed * scale;
        if (v.lengthSqr() > limit * limit) v = v.normalize().scale(limit);
        return new Motion(v.lengthSqr() < 0.0002 ? Vec3.ZERO : v, throttle);
    }

    /** Fractional server steps prevent every other client tick freezing at 10 TPS. */
    public static double lead(int pending, double rate) {
        return net.minecraft.util.Mth.clamp(pending * rate, 0.0, 8.0);
    }

    public static double adapt(double rate, float tickMs) {
        return rate + (net.minecraft.util.Mth.clamp(50.0 / tickMs, 0.2, 1.0) - rate) * 0.25;
    }

    public static int lossStage(long elapsedMs) {
        if (elapsedMs > 3000) return 3;
        if (elapsedMs >= 300) return 2;
        return elapsedMs >= 150 ? 1 : 0;
    }
}
