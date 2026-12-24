package com.silenceturrets.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.world.phys.Vec3;
import com.silenceturrets.drone.Flight;

public record FlightSnapshot(long session, int step, int ack, Vec3 position, Vec3 velocity,
                             float throttle, float tickMs, int loss, Flight.Pose pose,
                             int mode, boolean recovering, double speed, double accel) {
    static FlightSnapshot read(ByteBuf b) {
        return new FlightSnapshot(b.readLong(), b.readInt(), b.readInt(),
                new Vec3(b.readDouble(), b.readDouble(), b.readDouble()),
                new Vec3(b.readFloat(), b.readFloat(), b.readFloat()), b.readFloat(), b.readFloat(),
                b.readByte(), new Flight.Pose(b.readFloat(), b.readFloat(), b.readFloat()),
                b.readByte(), b.readBoolean(), b.readDouble(), b.readDouble());
    }

    void write(ByteBuf b) {
        b.writeLong(session).writeInt(step).writeInt(ack);
        b.writeDouble(position.x).writeDouble(position.y).writeDouble(position.z);
        b.writeFloat((float) velocity.x).writeFloat((float) velocity.y).writeFloat((float) velocity.z);
        b.writeFloat(throttle).writeFloat(tickMs).writeByte(loss);
        b.writeFloat(pose.yaw()).writeFloat(pose.pitch()).writeFloat(pose.roll());
        b.writeByte(mode).writeBoolean(recovering).writeDouble(speed).writeDouble(accel);
    }
}
