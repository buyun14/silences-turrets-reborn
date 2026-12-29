package com.silenceturrets.client.drone;

import com.silenceturrets.drone.DronePilotProfile;
import com.silenceturrets.drone.Flight;
import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.network.FlightSnapshot;
import java.util.ArrayDeque;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Render-only prediction. Never move a tracked entity or emit gameplay effects during replay. */
public final class FlightPrediction {
    private record Frame(int sequence, Flight.Input input, long sent) {}
    private final ArrayDeque<Frame> pending = new ArrayDeque<>();
    private final CompanionDroneEntity drone;
    private FlightSnapshot base;
    private Vec3 previous, target;
    private long changed;
    private int sequence;
    private long confirmedAt = System.nanoTime();
    private double rate = 1;
    private int traced;
    private static final boolean TRACE = Boolean.getBoolean("turrets.flightTrace");
    private static final System.Logger LOGGER = System.getLogger("turrets.flight");

    FlightPrediction(CompanionDroneEntity drone, FlightSnapshot snapshot) {
        this.drone = drone;
        base = snapshot;
        previous = target = snapshot.position();
        sequence = snapshot.ack();
    }

    public long session() { return base.session(); }

    public Vec3 cameraPosition() {
        if (TRACE && traced != sequence) {
            traced = sequence;
            LOGGER.log(System.Logger.Level.INFO, "render={0} frameDelayUs={1}", traced,
                    (System.nanoTime() - changed) / 1000);
        }
        return position();
    }

    public Vec3 position() {
        double alpha = net.minecraft.util.Mth.clamp((System.nanoTime() - changed) / 50_000_000.0, 0, 1);
        return previous.lerp(target, alpha);
    }

    public void confirm(FlightSnapshot update) {
        if (update.step() <= base.step() || update.ack() < base.ack()) return;
        base = update;
        confirmedAt = System.nanoTime();
        rate = Flight.adapt(rate, update.tickMs());
        long latency = -1;
        while (!pending.isEmpty() && pending.peekFirst().sequence <= update.ack()) {
            latency = (System.nanoTime() - pending.removeFirst().sent) / 1_000_000;
        }
        if (update.loss() >= 2) pending.clear();
        if (TRACE) LOGGER.log(System.Logger.Level.INFO, "ack={0} lagMs={1} tickMs={2} pending={3} loss={4}",
                update.ack(), latency, update.tickMs(), pending.size(), update.loss());
    }

    private Vec3 collide(Vec3 at, Vec3 movement) {
        var box = drone.getBoundingBox().move(at.subtract(drone.position()));
        return Entity.collideBoundingBox(drone, movement, box, drone.level(),
                drone.level().getEntityCollisions(drone, box.expandTowards(movement)));
    }

    public int predict(Flight.Input input) {
        pending.addLast(new Frame(++sequence, input, System.nanoTime()));
        while (pending.size() > 32) pending.removeFirst();
        Vec3 at = base.position();
        Flight.Motion motion = new Flight.Motion(base.velocity(), base.throttle());
        boolean submerged = drone.isInWater() && !DronePilotProfile.forDefinition(drone.getDefinition()).underwaterBoost();
        // Group client ticks into estimated server steps. Never catch up by bursting queued motion.
        double lead = Flight.lead(pending.size(), rate);
        int count = (int) Math.ceil(lead);
        int index = 0, advanced = 0;
        boolean blocked = false;
        for (Frame frame : pending) {
            if (++index * count / pending.size() <= advanced) continue;
            advanced++;
            motion = Flight.step(motion, frame.input, base.speed(), base.accel(), submerged);
            Vec3 v = motion.velocity();
            Vec3 allowed = collide(at, v);
            if (allowed.distanceToSqr(v) > 1e-10) {
                blocked = true;
                motion = new Flight.Motion(new Vec3(allowed.x == v.x ? v.x : 0,
                        allowed.y == v.y ? v.y : 0, allowed.z == v.z ? v.z : 0), motion.throttle());
            }
            at = at.add(allowed.scale(Math.min(1, lead - advanced + 1)));
        }
        Vec3 current = position();
        // Freeze the view on downlink loss instead of extrapolating into unseen terrain.
        if (System.nanoTime() - confirmedAt > 400_000_000L) at = current;
        double error = current.distanceTo(at);
        if (blocked || error > 1.5 || collide(current, at.subtract(current)).distanceToSqr(at.subtract(current)) > 1e-9)
            current = at;
        previous = current;
        target = at;
        changed = System.nanoTime();
        if (TRACE) LOGGER.log(System.Logger.Level.INFO, "input={0} steps={1} displacement={2} mode={3}",
                sequence, count, error, input.mode());
        return sequence;
    }
}
