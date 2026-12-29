package com.silenceturrets.drone.station;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.drone.DroneDefinitions;
import com.silenceturrets.drone.DroneOrder;
import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.registry.ModContent;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.FileUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@Mod(value = SilenceTurrets.MOD_ID, dist = Dist.CLIENT)
public final class SceneSmoke {
    private volatile boolean seen, restored, changed, reconnected, rendered;
    private int frames;
    private String world = "turrets-p3-" + UUID.randomUUID();
    private boolean started;
    private volatile boolean done;
    private int step;
    private BlockPos home;
    private UUID droneId;
    private static final BlockPos AWAY = new BlockPos(8, 180, 8);

    public SceneSmoke() {
        NeoForge.EVENT_BUS.addListener(this::client);
        NeoForge.EVENT_BUS.addListener(this::server);
    }

    private void client(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (done) { mc.stop(); return; }
        var d = com.silenceturrets.client.drone.ClientDronePilotManager.cameraTarget();
        if (d != null && d.level() != mc.level && mc.getCameraEntity() == d) {
            mc.options.keyUp.setDown(++frames <= 24);
            if (mc.levelExtractor.countRenderedSections() > 0 && frames > 35) rendered = true;
            if (d.level().getBlockState(home.east()).is(Blocks.DIAMOND_BLOCK)) changed = true;
            if (restored) reconnected = true;
            check(mc.level.dimension() == Level.NETHER && d.level().dimension() == Level.OVERWORLD, "isolated levels");
            if (d.level().getBlockState(home).is(ModContent.DRONE_STATION.get())) seen = true;
        } else if (seen && mc.player != null && mc.getCameraEntity() == mc.player) restored = true;
        if (started || mc.gui.overlay() != null || !(mc.gui.screen() instanceof TitleScreen)) return;
        started = true;
        try {
            {
                String folder = FileUtil.findAvailableName(mc.getLevelSource().getBaseDir(), world, "");
                var settings = new LevelSettings(world, GameType.CREATIVE, LevelSettings.DifficultySettings.DEFAULT,
                        true, WorldDataConfiguration.DEFAULT);
                mc.createWorldOpenFlows().createFreshLevel(folder, settings, new WorldOptions(20261008L, true, false),
                        WorldPresets::createNormalWorldDimensions, mc.gui.screen());
            }
        } catch (Exception ex) { throw new IllegalStateException(ex); }
    }

    private static void check(boolean condition, String what) {
        if (!condition) throw new AssertionError("P3 " + what);
    }

    private static SignalStation place(ServerLevel level, BlockPos pos, ServerPlayer p) {
        var block = ModContent.DRONE_STATION.get();
        var state = block.defaultBlockState();
        level.setBlockAndUpdate(pos, state);
        block.setPlacedBy(level, pos, state, p, new ItemStack(block));
        var node = StationNetwork.get(level.getServer()).at(level, pos);
        block.useItemOn(new ItemStack(Items.COAL), state, level, pos, p, InteractionHand.MAIN_HAND, null);
        check(node.energy == 8000, "coal tag");
        block.useItemOn(new ItemStack(ModContent.DIMENSION_RELAY.get()), state, level, pos, p, InteractionHand.MAIN_HAND, null);
        check(node.module, "module");
        return node;
    }

    private void server(ServerTickEvent.Post e) {
        var server = e.getServer();
        if (done || !world.equals(server.getWorldData().getLevelName())) return;
        var players = server.getPlayerList().getPlayers();
        if (players.size() != 1 || players.getFirst().tickCount < 60) return;
        ServerPlayer p = players.getFirst();
        ServerLevel level = server.overworld(), nether = server.getLevel(Level.NETHER);
        var net = StationNetwork.get(server);
        long now = System.currentTimeMillis();
        UUID owner = p.getUUID();
        check(++step < 400, "timeout");

        if (step == 1) {
            home = new BlockPos((p.getBlockX() & ~15) + 8, p.getBlockY() + 12, (p.getBlockZ() & ~15) + 15);
            var a = place(level, home, p);
            var d = new CompanionDroneEntity(ModContent.COMPANION_DRONE_ENTITY.get(), level);
            d.setPos(Vec3.atCenterOf(home.above(2)));
            d.configure(DroneDefinitions.ASSAULT_HUMMINGBIRD, owner, UUID.randomUUID(), 0, null, 1);
            d.setOrder(DroneOrder.HOLD_POSITION);
            check(level.addFreshEntity(d), "spawn");
            net.observe(level, d);
            droneId = d.getUUID();
            check(net.pair(server, owner, a).equals("selected"), "select");
            p.getInventory().add(new ItemStack(ModContent.DRONE_CONTROLLER.get()));
            p.teleport(new TeleportTransition(nether, Vec3.atCenterOf(AWAY.above(2)), Vec3.ZERO, 0, 0, TeleportTransition.DO_NOTHING));
        }
        if (step == 3) {
            var b = place(nether, AWAY, p);
            check(net.pair(server, owner, b).equals("paired"), "pair");
            net.schedule(server, now);
        }
        if (step == 60) {
            level.getEntity(droneId).setYRot(0);
            check(com.silenceturrets.drone.DronePilotManager.connectOrCycle(p, false), "connect");
            System.out.println("P3 linked");
        }
        if (step == 100) level.setBlockAndUpdate(home.east(), Blocks.DIAMOND_BLOCK.defaultBlockState());
        if (step == 215) {
            var d = level.getEntity(droneId);
            check(d != null && !d.chunkPosition().equals(ChunkPos.containing(home)), "movement");
            System.out.println("P3 movement="+d.position()+" rendered="+rendered+" updated="+changed);
            check(changed && rendered, "render and refresh");
            var link = com.silenceturrets.drone.DronePilotManager.getSessionForPlayer(owner);
            if (link != null) System.out.println("P3 flight steps="+link.step+" ack="+link.ack);
            check(link != null && link.target == level && link.ack > 110 && link.step > 110 && seen, "live remote feed "+link+" seen="+seen);
            System.out.println("P3 remote camera, terrain and input ack="+link.ack);
            net.at(nether, AWAY).energy = 0;
            net.schedule(server, now);
        }
        if (step == 245) {
            check(restored, "restored");
            net.at(nether, AWAY).energy = 5000;
            net.schedule(server, now);
            check(com.silenceturrets.drone.DronePilotManager.connectOrCycle(p, false), "reconnect");
        }
        if (step == 285) {
            check(reconnected, "second scene");
            com.silenceturrets.drone.DronePilotManager.disconnect(p, true, 0);
        }
        if (step == 310) {
            check(!com.silenceturrets.drone.DronePilotManager.isPlayerPiloting(owner), "disconnected");
            check(p.level() == nether && level.getEntity(droneId) != null, "stationed");
            System.out.println("P3 PASS power loss and restored camera");
            done = true;
        }
    }
}
