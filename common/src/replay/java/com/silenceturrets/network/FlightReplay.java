package com.silenceturrets.network;

import com.silenceturrets.drone.Flight;
import com.silenceturrets.drone.Flight.*;
import io.netty.buffer.Unpooled;
import net.minecraft.world.phys.Vec3;

public final class FlightReplay {
    static void check(boolean ok, String description) {
        if (!ok) throw new AssertionError(description);
    }

    static Motion advance(Motion motion, Mode mode, Pose pose, int forward, boolean hover) {
        return Flight.step(motion, new Input(mode, pose, forward, 0, 0, false, hover, false), .52, .17, false);
    }

    public static void main(String[] args) {
        Pose level = new Pose(0, 0, 0);
        double[] glide = new double[3];
        for (Mode mode : Mode.values()) {
            Motion m = new Motion(Vec3.ZERO, 1);
            Motion checkpoint = m;
            for (int i = 0; i < 40; i++) {
                m = advance(m, mode, level, i < 20 ? 1 : 0, false);
                if (i == 19) checkpoint = m;
                if (i >= 20 && mode != Mode.ACRO) glide[mode.ordinal()] += m.velocity().length();
                check(m.velocity().length() <= .520001, "speed limit");
            }
            for (int i = 20; i < 40; i++) checkpoint = advance(checkpoint, mode, level, 0, false);
            check(checkpoint.equals(m), "replay " + mode);
        }
        check(glide[1] < glide[0] && glide[0] < glide[2], "glide order");
        System.out.println("Glide blocks over 20 ticks (sport, precision, assist) " + java.util.Arrays.toString(glide));
        Pose inverted = level;
        for (int i = 0; i < 15; i++) inverted = inverted.turn(0, 0, 12);
        Motion falling = advance(new Motion(Vec3.ZERO, 1), Mode.ACRO, inverted, 0, false);
        check(falling.velocity().y < -0.15, "inverted thrust");
        for (int i = 0; i < 20; i++) falling = advance(falling, Mode.ACRO, level, 0, true);
        check(falling.throttle() == 1 && falling.velocity().equals(Vec3.ZERO), "hover reset");
        check(Flight.lossStage(149) == 0 && Flight.lossStage(150) == 1 && Flight.lossStage(300) == 2
                && Flight.lossStage(2900) == 2 && Flight.lossStage(3000) == 2 && Flight.lossStage(3001) == 3,
                "timeout boundary");
        double rate = 1;
        for (int i = 0; i < 40; i++) rate = Flight.adapt(rate, 100);
        check(Math.abs(rate - 0.5) < 0.0001, "10 TPS convergence");
        check(Flight.lead(32, rate) == 8 && Flight.lead(2, rate) > Flight.lead(1, rate), "bounded lead");
        for (int i = 0; i < 40; i++) rate = Flight.adapt(rate, 50);
        check(Math.abs(rate - 1) < 0.0001, "20 TPS recovery");
        for (int rtt : new int[] {0, 30, 100, 200}) {
            for (int tps : new int[] {20, 10}) {
                int ticks = rtt / 50 + 1;
                double lead = Flight.lead(ticks, tps / 20.0);
                check(lead <= 8 && lead > 0, "prediction horizon");
                System.out.println("Synthetic RTT=" + rtt + " TPS=" + tps + " lead=" + lead);
            }
        }
        var buf = Unpooled.buffer();
        try {
            var snap = new FlightSnapshot(42, 123, 97, new Vec3(3, 4, 5), new Vec3(.5, 0, 0),
                    1, 100, 0, inverted, 3, true, .52, .17);
            snap.write(buf);
            check(snap.equals(FlightSnapshot.read(buf)) && !buf.isReadable(), "snapshot codec");
        } finally {
            buf.release();
        }
        System.out.println("Flight replay OK");
    }
}
