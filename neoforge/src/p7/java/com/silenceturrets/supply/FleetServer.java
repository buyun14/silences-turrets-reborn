package com.silenceturrets.supply;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.drone.*;
import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.drone.station.*;
import com.silenceturrets.registry.ModContent;
import java.io.IOException;
import java.nio.file.*;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import static com.silenceturrets.supply.SupplyShop.*;

@Mod(value = SilenceTurrets.MOD_ID, dist = Dist.DEDICATED_SERVER)
public final class FleetServer {
    private static final BlockPos HOME = new BlockPos(8, 180, 8), AWAY = new BlockPos(8, 180, 8);
    private static final Path EXPECTED = Path.of("p7.expected");
    private final int phase = Integer.getInteger("turrets.p7.phase", 0);
    private UUID droneId;
    private int step, lastAck;
    private boolean stalled, done;

    public FleetServer() { NeoForge.EVENT_BUS.addListener(this::server); }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError("P7 " + what);
    }

    private void profile(String value) throws IOException {
        Files.writeString(Path.of("p7.profile"),value);
        System.out.println("P7 profile " + value);
    }

    private void server(ServerTickEvent.Post e) {
        var server = e.getServer();
        if (done || phase == 0 || !"p7-world".equals(server.getWorldData().getLevelName())
                || !"127.0.0.1".equals(server.getLocalIp())) return;
        if (phase == 3) {
            var catalog = SupplyPool.current();
            boolean unbound = com.silenceturrets.platform.Services.PLATFORM.isModLoaded("unbound");
            check(catalog.keySet().stream().anyMatch(id -> id.toString().equals("turrets_example:engineering")),
                    "example pool");
            check(catalog.containsKey(SilenceTurrets.id("orbit")) == unbound && catalog.size()==(unbound ? 5 : 4),
                    "conditional catalog");
            System.out.println("P7 PASS example and optional pools " + catalog.keySet());
            done=true;
            server.halt(false);
            return;
        }
        var list = server.getPlayerList();
        var pilot = list.getPlayerByName("FleetPilot");
        var guest = list.getPlayerByName("FleetObserver");
        if (pilot == null || guest == null || Math.min(pilot.tickCount,guest.tickCount)<60) return;
        var level = server.overworld();
        var nether = server.getLevel(Level.NETHER);
        var net = StationNetwork.get(server);
        var owner = pilot.getUUID();
        try {
            if (++step == 1) {
                var pos = HOME.east(2);
                guest.teleportTo(8.5,182,10.5);
                if (phase == 1) {
                    pilot.teleportTo(8.5,182,9.5);
                    level.setBlockAndUpdate(pos, ModContent.TACTICAL_TERMINAL_BLOCK.get().defaultBlockState());
                    for (var p : new ServerPlayer[]{pilot,guest}) {
                        p.getInventory().clearContent();
                        p.getInventory().setItem(0,new ItemStack(ModContent.COIN.get(),64));
                    }
                    var a = process(new Request(pos,0,OPEN,0),pilot);
                    var b = process(new Request(pos,0,OPEN,0),guest);
                    check(process(new Request(pos,a.token(),TEN,0),guest)==null,"foreign quote");
                    do {
                        a = process(new Request(pos,a.token(),SINGLE,0),pilot);
                        check(a.rewards().size()==1,"draw");
                    } while (a.misses()==0);
                    b = process(new Request(pos,b.token(),BUY,0),guest);
                    check(b.misses()==0 && guest.getInventory().countItem(ModContent.COIN.get())==62,"guest isolation");
                    Files.writeString(EXPECTED,owner+" "+pilot.getInventory().countItem(ModContent.COIN.get())+" "+a.misses());
                    var first = FleetServerStations.station(level,HOME,pilot,true);
                    var d = new CompanionDroneEntity(ModContent.COMPANION_DRONE_ENTITY.get(),level);
                    d.setPos(Vec3.atCenterOf(HOME.above(2)));
                    d.configure(DroneDefinitions.ASSAULT_HUMMINGBIRD,owner,UUID.randomUUID(),0,null,1);
                    d.setOrder(DroneOrder.HOLD_POSITION);
                    check(level.addFreshEntity(d),"spawn");
                    net.observe(level,d);
                    droneId = d.getUUID();
                    check(FleetServerStations.pair(level,pilot,first).equals("selected"),"selection");
                    pilot.getInventory().setItem(1, new ItemStack(ModContent.DRONE_CONTROLLER.get()));
                    pilot.teleport(new TeleportTransition(nether,Vec3.atCenterOf(AWAY.above(2)),Vec3.ZERO,0,0,TeleportTransition.DO_NOTHING));
                    System.out.println("P7 PASS players and quotes");
                } else {
                    if (pilot.level()!=level) pilot.teleport(new TeleportTransition(level,Vec3.atCenterOf(HOME.above(2)),Vec3.ZERO,0,0,TeleportTransition.DO_NOTHING));
                    var a = process(new Request(pos,0,OPEN,0),pilot);
                    var b = process(new Request(pos,0,OPEN,0),guest);
                    check(Files.readString(EXPECTED).equals(owner+" "+pilot.getInventory().countItem(ModContent.COIN.get())+" "+a.misses())
                            && b.misses()==0 && guest.getInventory().countItem(ModContent.COIN.get())==62,"persistent accounts");
                    FleetServerStations.station(level,HOME,pilot,false);
                    FleetServerStations.station(nether,AWAY,pilot,false);
                    FleetServerStations.verify(level,HOME,pilot,guest);
                    System.out.println("P7 PASS restart, balances, pity, supplies, permissions");
                    done=true;
                    server.halt(false);
                }
            }
            if (phase != 1) return;
            if (step==4) {
                check(FleetServerStations.pair(level,pilot,FleetServerStations.station(nether,AWAY,pilot,true)).equals("paired"),"pair");
                FleetServerStations.verify(level,HOME,pilot,guest);
            }
            if (step==60) {
                level.getEntity(droneId).setYRot(0);
                check(DronePilotManager.connectOrCycle(pilot,false),"connect");
            }
            var link = DronePilotManager.getSessionForPlayer(owner);
            if (step>=100 && step<=335) {
                check(link!=null && link.target==level && !DronePilotManager.isPlayerPiloting(guest.getUUID()),"pilot "+step);
                stalled |= step>=270 && link.loss>=2;
                if (step==120 || step==180 || step==240 || step==330) {
                    System.out.println("P7 sample step="+step+" ack="+link.ack+" tickMs="+link.tickMs+" loss="+link.loss);
                    check(link.ack>lastAck && link.loss<2,"ack "+step);
                    lastAck=link.ack;
                }
            }
            switch(step) {
                case 120 -> profile("latency");
                case 180 -> { server.tickRateManager().setTickRate(10); profile("jitter"); }
                case 240 -> {
                    check(link.tickMs>75,"adaptive tick");
                    server.tickRateManager().setTickRate(20);
                    profile("normal");
                }
                case 270 -> profile("pause");
                case 290 -> profile("normal");
                case 335 -> { check(stalled,"short loss"); profile("pause"); }
                case 415 -> {
                    check(link==null,"long loss");
                    profile("normal");
                }
                case 470 -> {
                    check(level.getEntity(droneId) instanceof CompanionDroneEntity d && d.getOrder()==DroneOrder.HOLD_POSITION
                            && d.position().distanceTo(Vec3.atCenterOf(HOME.above(2)))>1,"movement and park");
                    System.out.println("P7 PASS latency, jitter, slow ticks, pause, recovery, park");
                    done=true;
                    server.halt(false);
                }
            }
        } catch(IOException ex) { throw new IllegalStateException(ex); }
    }
}
