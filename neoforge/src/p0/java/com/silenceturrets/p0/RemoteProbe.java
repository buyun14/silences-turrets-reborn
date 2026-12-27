package com.silenceturrets.p0;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.drone.DroneDefinitions;
import com.silenceturrets.drone.CompanionDroneManager;
import com.silenceturrets.drone.DronePilotManager;
import net.minecraft.world.item.ItemStack;
import com.silenceturrets.drone.Flight;
import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.registry.ModContent;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

// Only included by the isolated P0 run. Never accept coordinates or dimensions from the client.
@Mod(SilenceTurrets.MOD_ID)
public final class RemoteProbe {
    static final String WORLD = "turrets-p0-" + UUID.randomUUID();
    static final int FLOOR = 180, SIZE = 16 * 16 * 8;
    record Control(long session, int sequence, int forward, float yaw) implements CustomPacketPayload {
        static final Type<Control> TYPE = new Type<>(SilenceTurrets.id("p0_control"));
        static final StreamCodec<ByteBuf, Control> CODEC = StreamCodec.of((b, c) ->
                b.writeLong(c.session).writeInt(c.sequence).writeInt(c.forward).writeFloat(c.yaw),
                b -> new Control(b.readLong(), b.readInt(), b.readInt(), b.readFloat()));
        public Type<Control> type() { return TYPE; }
    }

    record Frame(long session, int ack, float x, float y, float z, float yaw, byte[] blocks)
            implements CustomPacketPayload {
        static final Type<Frame> TYPE = new Type<>(SilenceTurrets.id("p0_frame"));
        static final StreamCodec<ByteBuf, Frame> CODEC = StreamCodec.of((b, f) ->
                b.writeLong(f.session).writeInt(f.ack).writeFloat(f.x).writeFloat(f.y).writeFloat(f.z)
                        .writeFloat(f.yaw).writeBytes(f.blocks), b -> {
            Frame f = new Frame(b.readLong(), b.readInt(), b.readFloat(), b.readFloat(),
                    b.readFloat(), b.readFloat(), new byte[SIZE]);
            b.readBytes(f.blocks);
            return f;
        });
        public Type<Frame> type() { return TYPE; }
    }

    private ServerPlayer owner;
    private CompanionDroneEntity drone;
    private Control input;
    private int age, idle, baseline;
    private final int port = Integer.getInteger("turrets.p0.port", 0);
    private ServerPlayer observer;
    private boolean observerReady;
    private boolean started;

    public RemoteProbe(IEventBus bus) {
        bus.addListener(this::register);
        NeoForge.EVENT_BUS.addListener(this::tick);
    }

    private void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("p0");
        registrar.playToClient(Frame.TYPE, Frame.CODEC);
        registrar.playToServer(Control.TYPE, Control.CODEC, (c, ctx) -> ctx.enqueueWork(() -> {
            if (port > 0 && ctx.player() instanceof ServerPlayer guest && guest != owner
                    && guest.getGameProfile().name().equals("P0Observer") && c.sequence == -1) {
                observer = guest;
                observerReady = true;
                return;
            }
            if (started && drone != null && ctx.player() == owner && accepts(input, c)) {
                input = c;
                idle = 0;
            }
        }));
    }

    static boolean accepts(Control last, Control next) {
        return last.session == next.session && next.sequence > last.sequence
                && next.forward >= -1 && next.forward <= 1 && Float.isFinite(next.yaw);
    }

    private void tick(ServerTickEvent.Post event) {
        var server = event.getServer();
        if (!server.isSingleplayer() || !WORLD.equals(server.getWorldData().getLevelName())) return;
        ServerLevel level = server.getLevel(Level.NETHER);
        if (level == null) return;
        if (!started) {
            var players = server.getPlayerList().getPlayers();
            if (baseline < 80) {
                if (players.size() != 1 || players.getFirst().tickCount < 40) return;
                owner = players.getFirst();
                if (!baseline(server.overworld())) return;
                if (port > 0) {
                    try {
                        // Disposable integrated test world only. Never publish or advertise on LAN.
                        server.getConnection().startTcpServerListener(java.net.InetAddress.getByName("127.0.0.1"), port);
                        server.setUsesAuthentication(false);
                        System.out.println("P0 loopback ready");
                    } catch (java.io.IOException ex) {
                        throw new IllegalStateException(ex);
                    }
                }
            }
            if (port > 0 && !observerReady) return;
            if (port > 0) server.setUsesAuthentication(true);
            started = true;
            if (!level.setChunkForced(0, 0, true)) throw new IllegalStateException("P0 chunk already forced");
            buildRoom(level);
            drone = new CompanionDroneEntity(ModContent.COMPANION_DRONE_ENTITY.get(), level) {
                // Isolate the cross-world link from the normal owner-missing recall policy.
                @Override public void tick() { baseTick(); }
            };
            drone.setPos(8.5, FLOOR + 3, 4.5);
            drone.configure(DroneDefinitions.ASSAULT_HUMMINGBIRD, owner.getUUID(), UUID.randomUUID(), 0, null, 1);
            // The level watchdog also recalls foreign pods. This temporary pod belongs to the probe.
            CompanionDroneManager.unregisterDrone(owner.getUUID(), drone.getPodId(), drone.getUUID());
            if (!level.addFreshEntity(drone)) throw new IllegalStateException("P0 spawn failed");
            input = new Control(UUID.randomUUID().getLeastSignificantBits(), 0, 0, 0);
        }
        if (drone == null) return;
        if (port > 0 && (observer.isRemoved() || observer == owner))
            throw new IllegalStateException("P0 observer absent");
        if (owner.isRemoved() || !owner.isAlive() || owner.level() != server.overworld()
                || !drone.isAlive() || ++idle > 100 || ++age > 600 || input.sequence == Integer.MAX_VALUE) {
            drone.markRecalling();
            drone.discard();
            drone = null;
            if (!level.setChunkForced(0, 0, false)) throw new IllegalStateException("P0 ticket missing");
            System.out.println("P0 closed ack=" + input.sequence + " ticket released");
            if (!owner.isRemoved()) PacketDistributor.sendToPlayer(owner, new Frame(input.session, -1, 0,0,0,0,new byte[SIZE]));
            owner = null;
            return;
        }
        Flight.Input cmd = new Flight.Input(Flight.Mode.PRECISION, new Flight.Pose(input.yaw, 0, 0),
                input.forward, 0, 0, false, idle > 5, false);
        var motion = Flight.step(new Flight.Motion(drone.getDeltaMovement(), 1), cmd, .24, .1, false);
        drone.setYRot(input.yaw);
        drone.setDeltaMovement(motion.velocity());
        drone.move(MoverType.SELF, motion.velocity());
        if (age % 2 == 0) {
            byte[] data = new byte[SIZE];
            for (int i = 0; i < SIZE; i++) {
                var state = level.getBlockState(pos(i));
                data[i] = (byte)(state.isAir() ? 0 : state.is(Blocks.GLOWSTONE) ? 2 : state.is(Blocks.BASALT) ? 3 : 1);
            }
            Vec3 p = drone.position();
            PacketDistributor.sendToPlayer(owner, new Frame(input.session, input.sequence,
                    (float)p.x, (float)p.y - FLOOR + .3f, (float)p.z, input.yaw, data));
        }
    }

    private boolean baseline(ServerLevel world) {
        switch (++baseline) {
            case 1 -> {
                owner.getInventory().add(new ItemStack(ModContent.DRONE_CONTROLLER.get()));
                drone = new CompanionDroneEntity(ModContent.COMPANION_DRONE_ENTITY.get(), world);
                drone.setPos(owner.position().add(0, 3, 0));
                drone.configure(DroneDefinitions.ASSAULT_HUMMINGBIRD, owner.getUUID(), UUID.randomUUID(), 0, null, 1);
                if (!world.addFreshEntity(drone)) throw new IllegalStateException("P0 baseline spawn");
            }
            case 31 -> {
                if (!drone.isAlive() || drone.distanceTo(owner) > 12 || !DronePilotManager.connectOrCycle(owner, false))
                    throw new IllegalStateException("P0 local follow or pilot");
            }
            case 61 -> {
                if (!DronePilotManager.isDronePiloted(drone.getUUID())) throw new IllegalStateException("P0 pilot lost");
                DronePilotManager.disconnect(owner, false, 0);
                if (!CompanionDroneManager.recallPod(world, drone, owner, false)
                        || !drone.isRemoved() || CompanionDroneManager.countActivePods(owner.getUUID()) != 0)
                    throw new IllegalStateException("P0 local recall");
                drone = null;
                System.out.println("P0 local follow, pilot and recall OK");
            }
        }
        return baseline >= 80;
    }

    private static BlockPos pos(int i) {
        return new BlockPos(i & 15, FLOOR + (i >> 8), (i >> 4) & 15);
    }

    private static void buildRoom(ServerLevel level) {
        for (int i = 0; i < SIZE; i++) {
            BlockPos p = pos(i);
            int x = p.getX(), z = p.getZ(), y = p.getY() - FLOOR;
            boolean wall = x == 0 || x == 15 || z == 0 || z == 15 || y == 0 || y == 7;
            boolean pillar = (x == 4 || x == 11) && z == 11;
            var block = pillar ? Blocks.BASALT : !wall ? Blocks.AIR :
                    (x + z + y) % 7 == 0 ? Blocks.GLOWSTONE : Blocks.NETHERRACK;
            level.setBlock(pos(i), block.defaultBlockState(), 2);
        }
    }
}
