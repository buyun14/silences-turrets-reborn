package com.silenceturrets.drone.station;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.drone.DroneDefinitions;
import com.silenceturrets.drone.DroneOrder;
import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.registry.ModContent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.FileUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.transfer.transaction.Transaction;

@Mod(value = SilenceTurrets.MOD_ID, dist = Dist.CLIENT)
public final class StationSmoke {
    private final boolean resume = Boolean.getBoolean("turrets.p2.resume");
    private final Path checkpoint = Path.of("p2-checkpoint.txt");
    private String world = "turrets-p2-" + UUID.randomUUID();
    private boolean started;
    private volatile boolean done;
    private int step;
    private BlockPos home;
    private UUID droneId;
    private static final BlockPos AWAY = new BlockPos(8, 180, 8);

    public StationSmoke() {
        NeoForge.EVENT_BUS.addListener(this::client);
        NeoForge.EVENT_BUS.addListener(this::server);
    }

    private void client(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (done) { mc.stop(); return; }
        if (started || !(mc.gui.screen() instanceof TitleScreen)) return;
        started = true;
        try {
            if (resume) {
                var lines = Files.readAllLines(checkpoint);
                world = "turrets-p2-" + UUID.fromString(lines.get(0));
                home = BlockPos.of(Long.parseLong(lines.get(1)));
                droneId = UUID.fromString(lines.get(2));
                mc.createWorldOpenFlows().openWorld(world, mc::stop);
            } else {
                String folder = FileUtil.findAvailableName(mc.getLevelSource().getBaseDir(), world, "");
                var settings = new LevelSettings(world, GameType.CREATIVE, LevelSettings.DifficultySettings.DEFAULT,
                        true, WorldDataConfiguration.DEFAULT);
                mc.createWorldOpenFlows().createFreshLevel(folder, settings, new WorldOptions(20261008L, true, false),
                        WorldPresets::createNormalWorldDimensions, mc.gui.screen());
            }
        } catch (Exception ex) { throw new IllegalStateException(ex); }
    }

    private static void check(boolean condition, String what) {
        if (!condition) throw new AssertionError("P2 " + what);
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

    private static boolean ticket(ServerLevel level, BlockPos pos) {
        return level.getDataStorage().computeIfAbsent(TicketStorage.TYPE)
                .getTickets(ChunkPos.containing(pos).pack()).stream().anyMatch(t -> t.getType() == ModContent.DRONE_TICKET.get());
    }

    private static void verifyCargo(CompanionDroneEntity drone) {
        var cargo = drone.captureLoadout().cargo();
        System.out.println("P2 cargo " + cargo + " ticks=" + drone.tickCount);
        check(cargo.stream().filter(s -> s.is(Items.DIAMOND)).mapToInt(ItemStack::getCount).sum() == 7,
                "scavenger stores seven diamonds");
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
        if (resume) {
            var a = net.at(level, home);
            check(a != null && a.module && a.peer != null && a.energy > 0 && a.energy < 9000, "restored station");
            if (!(level.getEntity(droneId) instanceof CompanionDroneEntity drone) || !net.serving(drone)) return;
            check(ticket(level, home), "restored ticket");
            verifyCargo(drone);
            level.removeBlock(home, false);
            check(net.at(level, home) == null && !ticket(level, home) && !net.serving(drone), "break releases ticket");
            check(net.at(nether, AWAY).peer == null, "break unlinks endpoint");
            System.out.println("P2 PASS restart and break");
            done = true;
            return;
        }
        if (step == 1) {
            home = new BlockPos((p.getBlockX() & ~15) + 8, p.getBlockY() + 5, (p.getBlockZ() & ~15) + 8);
            var a = place(level, home, p);
            var energy = level.getCapability(Capabilities.Energy.BLOCK, home, Direction.UP);
            try (var tx = Transaction.openRoot()) {
                check(energy.insert(1000, tx) == 1000 && energy.extract(1, tx) == 0, "FE input only");
            }
            check(a.energy == 8000, "abort FE");
            try (var tx = Transaction.openRoot()) {
                energy.insert(1000, tx);
                tx.commit();
            }
            check(a.energy == 9000, "commit FE");
            var visitor = UUID.randomUUID();
            check(!a.allows(server, visitor, StationAccess.Right.SIGNAL), "private");
            a.grant(visitor.toString(), StationAccess.Right.SIGNAL, "allow");
            check(a.allows(server, visitor, StationAccess.Right.SIGNAL) && !a.allows(server, visitor, StationAccess.Right.PILOT), "limited grant");
            a.grant(visitor.toString(), StationAccess.Right.SIGNAL, "deny");
            check(!a.allows(server, visitor, StationAccess.Right.SIGNAL), "deny");
            for (int i = 0; i < 2; i++) {
                var d = new CompanionDroneEntity(ModContent.COMPANION_DRONE_ENTITY.get(), level);
                d.setPos(Vec3.atCenterOf(home.above(2)).add(i, 0, 0));
                d.configure(i == 0 ? DroneDefinitions.ASSAULT_HUMMINGBIRD : DroneDefinitions.SCAVENGER_AURA_DRONE,
                        owner, UUID.randomUUID(), 0, null, 1);
                d.setOrder(DroneOrder.HOLD_POSITION);
                check(level.addFreshEntity(d), "spawn");
                net.observe(level, d);
                droneId = d.getUUID();
            }
            check(net.pair(server, owner, a).equals("selected"), "select");
            p.teleport(new TeleportTransition(nether, Vec3.atCenterOf(AWAY.above(2)), Vec3.ZERO, 0, 0, TeleportTransition.DO_NOTHING));
            System.out.println("P2 fuel, FE rollback, ACL OK");
        }
        if (step == 3) {
            var a = net.at(level, home);
            var b = place(nether, AWAY, p);
            check(net.pair(server, owner, b).equals("paired"), "pair");
            var other = place(level, home.east(), p);
            net.schedule(server, now);
            check(net.route(server, owner, a.at, b.at, StationAccess.Right.SIGNAL), "route");
            check(a.drones == 2 && other.drones == 0 && a.chunks == 1 && a.cost == 27, "overlap " + a.cost);
            check(ticket(level, home), "ticket");
            int saved = a.energy;
            a.energy(0);
            net.schedule(server, now);
            check(!a.linked && !b.linked && other.drones == 2, "failover");
            other.energy(0);
            net.schedule(server, now);
            check(!ticket(level, home), "power loss");
            level.removeBlock(home.east(), false);
            a.energy(saved);
            net.schedule(server, now);
            check(net.rules().awake(now, now + 1799999, false) && !net.rules().awake(now, now + 1800000, false), "offline deadline");
            var limits = new java.util.Properties();
            limits.setProperty("ownerChunks", "0");
            net.schedule(server, now, StationRules.read(limits));
            check(!ticket(level, home) && a.limited && a.cost == 9, "owner quota");
            limits.setProperty("ownerChunks", "1");
            limits.setProperty("serverChunks", "0");
            net.schedule(server, now, StationRules.read(limits));
            check(!ticket(level, home) && a.limited, "global quota");
            a.energy(0);
            // A different, offline owner supplies this player's hold through an explicit grant.
            level.setBlockAndUpdate(home.east(), ModContent.DRONE_STATION.get().defaultBlockState());
            var backup = net.place(level, home.east(), UUID.randomUUID());
            backup.energy(5000);
            backup.grant(owner.toString(), StationAccess.Right.SIGNAL, "allow");
            long seen = backup.lastOnline;
            net.schedule(server, seen + 1799999);
            check(ticket(level, home) && backup.drones == 2, "offline before expiry");
            net.schedule(server, seen + 1800000);
            check(!ticket(level, home) && !backup.running, "offline expired");
            net.schedule(server, seen);
            backup.grant(owner.toString(), StationAccess.Right.SIGNAL, "deny");
            net.schedule(server, seen + 1);
            check(!ticket(level, home) && backup.drones == 0, "station grant revoked");
            level.removeBlock(home.east(), false);
            a.energy(saved);
            net.schedule(server, now);
            System.out.println("P2 owner and global quota, offline expiry, revocation OK");
            System.out.println("P2 pair, overlap, power loss OK");
            var drop = new net.minecraft.world.entity.item.ItemEntity(level, home.getX() + .5, home.getY() + 2,
                    home.getZ() + .5, new ItemStack(Items.DIAMOND, 7));
            drop.setNoGravity(true);
            drop.setDeltaMovement(Vec3.ZERO);
            drop.setNoPickUpDelay();
            check(level.addFreshEntity(drop), "spawn cargo");
        }
        if (step == 70) {
            check(level.getEntity(droneId) instanceof CompanionDroneEntity d && net.serving(d), "remote duty");
            verifyCargo((CompanionDroneEntity)level.getEntity(droneId));
            try { Files.writeString(checkpoint, world.substring(11) + "\n" + home.asLong() + "\n" + droneId); }
            catch (Exception ex) { throw new IllegalStateException(ex); }
            System.out.println("P2 PASS remote duty");
            done = true;
        }
    }
}
