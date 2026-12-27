package com.silenceturrets.drone.station;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.drone.DroneDefinitions;
import com.silenceturrets.drone.DroneOrder;
import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.registry.ModContent;
import java.util.UUID;
import com.silenceturrets.drone.DronePilotManager;
import com.silenceturrets.client.drone.ClientDronePilotManager;
import com.silenceturrets.network.DronePilotStatePayload;
import me.moltea.unbound.space.combat.*;
import me.moltea.unbound.api.space.Ships;
import me.moltea.unbound.registry.ModEntities;
import me.moltea.unbound.space.ShipEntity;
import me.moltea.unbound.space.SpaceMap;
import me.moltea.unbound.space.ship.ShipRecords;
import net.minecraft.core.GlobalPos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.FileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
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
public final class CombatSmoke {
    private volatile boolean seen, restored, warned, done;
    private int step, connected, frames;
    private volatile boolean isolated;
    private UUID scout;
    private boolean started;
    private final String world = "turrets-p4-" + UUID.randomUUID();

    public CombatSmoke() {
        NeoForge.EVENT_BUS.addListener(this::client);
        NeoForge.EVENT_BUS.addListener(this::server);
    }

    private void client(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (done) { mc.stop(); return; }
        var d = com.silenceturrets.client.drone.ClientDronePilotManager.cameraTarget();
        if (d != null && d.level() != mc.level && mc.getCameraEntity() == d) {
            seen = true;
            mc.options.keyUp.setDown(++frames <= 10);
            if (frames > 2 && frames <= 10) {
                check(!me.moltea.unbound.client.space.ShipControls.input(mc.player).forward(), "ship input");
                isolated = true;
            }
            if (ClientDronePilotManager.telemetry().noticeCode() == DronePilotStatePayload.NOTICE_SHIP_HIT) warned = true;
        } else if (seen && mc.player != null && mc.getCameraEntity() == mc.player) restored = true;
        if (started || !(mc.gui.screen() instanceof TitleScreen)) return;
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
        if (!condition) throw new AssertionError("P4 " + what);
    }

    private void server(ServerTickEvent.Post e) {
        var server = e.getServer();
        if (done || !world.equals(server.getWorldData().getLevelName())) return;
        var players = server.getPlayerList().getPlayers();
        if (players.size() != 1 || players.getFirst().tickCount < 60) return;
        ServerPlayer p = players.getFirst();
        ServerLevel level = server.overworld();
        var net = StationNetwork.get(server);
        UUID owner = p.getUUID();
        check(++step < 620, "timeout");

        var space = server.getLevel(SpaceMap.SOLAR_SYSTEM);
        if (step == 1) {
            p.getInventory().add(new ItemStack(ModContent.DRONE_CONTROLLER.get()));
            var point = SpaceMap.EARTH.center().add(0, SpaceMap.EARTH.entry()+60, 0);
            p.teleport(new TeleportTransition(space, point, Vec3.ZERO, 0, 0, TeleportTransition.DO_NOTHING));
            var ship = new ShipEntity(ModEntities.SHIP.get(), space);
            ship.setPos(point);
            ship.kit().setOwner(owner, "Dev");
            check(space.addFreshEntity(ship) && p.startRiding(ship,true,false), "mount");
            check(UnboundRelay.footprint(p, net.rules()) == null, "no module");
            ShipRecords.hold(ship).setItem(0, new ItemStack(ModContent.DIMENSION_RELAY.get()));
            var fp = UnboundRelay.footprint(p, net.rules());
            check(fp != null && fp.level() == level && fp.covers(GlobalPos.of(level.dimension(), BlockPos.ZERO)), "projection "+fp);
            ship.setPos(point.add(0, 4096, 0));
            check(UnboundRelay.footprint(p, net.rules()) == null, "left orbit");
            ship.setPos(point);
            ship.setHull(Ships.maxHull(ship));

        }
        if (step == 50) {
            var explorer = new CompanionDroneEntity(ModContent.COMPANION_DRONE_ENTITY.get(), space);
            explorer.setPos(p.position().add(3,0,0));
            explorer.configure(DroneDefinitions.EXPLORER_UTILITY_DRONE, owner, UUID.randomUUID(), 0, null, 1);
            check(space.addFreshEntity(explorer), "spawn scout");
            scout = explorer.getUUID();
            check(net.dispatch(p,null), "launch");
        }
        if (scout == null || !(level.getEntity(scout) instanceof CompanionDroneEntity drone)) return;
        var ship = (ShipEntity)p.getRootVehicle();
        if (connected == 0) {
            check(net.readReport(p), "survey");
            check(DronePilotManager.connectOrCycle(p, false), "connect");
            connected = step;
            System.out.println("P4 survey + FPV hull="+ship.hull());
        }
        int elapsed = step - connected;
        if (elapsed == 30) {
            check(seen && isolated && drone.position().distanceTo(Vec3.atCenterOf(BlockPos.containing(0,drone.getY(),0))) > 1, "flight input isolation");
            System.out.println("P4 PASS drone forward, helm neutral");
            ship.setHull(.75f * Ships.maxHull(ship));
        }
        if (elapsed == 55) {
            check(warned && DronePilotManager.isPlayerPiloting(owner), "warning without exit");
            ship.setHull(.25f * Ships.maxHull(ship));
        }
        if (elapsed == 80) {
            check(restored && !DronePilotManager.isPlayerPiloting(owner), "helm");
            check(!DronePilotManager.connectOrCycle(p,false), "critical re-entry");
            check(drone.getOrder()==DroneOrder.HOLD_POSITION, "scout parked");
            System.out.println("P4 PASS warning, helm and parked scout");
            ship.setHull(Ships.maxHull(ship));
            var raider = new RaiderEntity(ModEntities.RAIDER.get(), space);
            raider.setKind(RaiderKind.all().stream().filter(k -> k.shield()==0 && k.hull()>10).findFirst().orElseThrow());
            raider.setPos(p.getEyePosition().add(p.getLookAngle().scale(24)));
            check(space.addFreshEntity(raider), "raider");
            var escort = new CompanionDroneEntity(ModContent.COMPANION_DRONE_ENTITY.get(), space);
            escort.setPos(p.position().add(4,0,0));
            escort.configure(DroneDefinitions.AEGIS_INTERCEPTOR_DRONE, owner, UUID.randomUUID(), 0, null, 1);
            check(!net.guard().defend(space,p,escort,1,net.rules()), "no torpedo");
            Torpedoes.tally(true);
            Torpedoes.launch(space, raider, ship, ship.position().add(6,0,0), new Vec3(-1,0,0),1);
            check(net.guard().defend(space,p,escort,1,net.rules()), "intercept "+Torpedoes.state(space));
            check(Torpedoes.tally(false).contains("shot=1"), "interception count");
            check(net.guard().focus(p,net.rules()), "manual focus");
            escort.configure(DroneDefinitions.ASSAULT_HUMMINGBIRD, owner, UUID.randomUUID(), 0, null, 1);
            float before = raider.hull();
            check(net.guard().defend(space,p,escort,2,net.rules()) && raider.hull()<before,"damage");
            // Move the same contact across multiple firing envelopes while the ship remains in space.
            Vec3 sight = p.getLookAngle();
            Vec3 eye = p.getEyePosition();
            for (int n=0; n<=176; n+=4) space.getChunkAt(BlockPos.containing(eye.add(sight.scale(n))));
            raider.setPos(eye.add(sight.scale(120)).add(0, -raider.lift(), 0));
            check(net.guard().focus(p, net.rules()), "long range designation");
            before = raider.hull();
            check(net.guard().defend(space,p,escort,4,net.rules()), "120 block assault shot");
            float lost = before - raider.hull();
            check(lost > 0 && lost < 4, "range falloff " + lost);
            check(net.guard().engaged(ship), "combat formation");
            escort.setOrder(DroneOrder.PASSIVE_FOLLOW);
            check(!net.guard().defend(space,p,escort,4,net.rules()), "passive order");
            escort.setOrder(DroneOrder.FOLLOW_GUARD);
            var off = new java.util.Properties();
            off.setProperty("escortRange","0");
            check(!net.guard().defend(space,p,escort,4,StationRules.read(off)), "legacy off switch");
            raider.setPos(eye.add(sight.scale(144)).add(0, -raider.lift(), 0));
            check(!net.guard().defend(space,p,escort,2,net.rules()), "assault out of range");
            escort.configure(DroneDefinitions.PRISM_LASER_DRONE, owner, UUID.randomUUID(), 0, null, 1);
            check(net.guard().defend(space,p,escort,2,net.rules()), "prism within range");
            raider.setPos(eye.add(sight.scale(172)).add(0, -raider.lift(), 0));
            check(!net.guard().defend(space,p,escort,2,net.rules()), "prism out of range");
            raider.setPos(eye.add(sight.scale(80)).add(0, -raider.lift(), 0));
            escort.configure(DroneDefinitions.AEGIS_INTERCEPTOR_DRONE, owner, UUID.randomUUID(), 0, null, 1);
            Torpedoes.launch(space, raider, ship, ship.getBoundingBox().getCenter().add(21,0,0), new Vec3(-1,0,0),1);
            check(net.guard().defend(space,p,escort,1,net.rules()), "extended interception");
            escort.configure(DroneDefinitions.ASSAULT_HUMMINGBIRD, owner, UUID.randomUUID(), 0, null, 1);
            System.out.println("P4 PASS space ranges, focus, falloff, passive, interception, disable switch");
            raider.brain().disable(space);
            check(!net.guard().defend(space,p,escort,2,net.rules()), "derelict");
            var other = new ShipEntity(ModEntities.SHIP.get(), space);
            other.setPos(p.position().add(5,0,5));
            check(space.addFreshEntity(other), "neutral ship");
            check(!net.guard().defend(space,p,escort,2,net.rules()), "neutral hull");
            System.out.println("P4 PASS neutral ship");
            System.out.println("P4 PASS interception, focus, damage, cease fire");
            done = true;
        }
    }
}
