package com.silenceturrets.drone.station;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.drone.DroneDefinitions;
import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.data.TurretDefinitions;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import com.silenceturrets.api.TargetMode;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.FileUtil;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@Mod(value = SilenceTurrets.MOD_ID, dist = Dist.CLIENT)
public final class EngagementSmoke {
    private final String world = "turrets-p4b-" + UUID.randomUUID();
    private final int guestPort = Integer.getInteger("turrets.p4b.guest", 0);
    private boolean started, joined;
    private volatile boolean done;
    private ServerPlayer owner;
    private int step;
    private BaseTurretEntity turret;
    private CompanionDroneEntity drone;

    public EngagementSmoke() {
        NeoForge.EVENT_BUS.addListener(this::client);
        NeoForge.EVENT_BUS.addListener(this::server);
    }

    private void client(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.player != null) joined = true;
        if (done || guestPort > 0 && joined && mc.player == null) { mc.stop(); return; }
        if (started || !(mc.gui.screen() instanceof TitleScreen title)) return;
        started = true;
        if (guestPort > 0) {
            String address = "127.0.0.1:" + guestPort;
            ConnectScreen.startConnecting(title, mc, ServerAddress.parseString(address),
                    new ServerData("P4b", address, ServerData.Type.OTHER), false, null);
            return;
        }
        try {
            var folder = FileUtil.findAvailableName(mc.getLevelSource().getBaseDir(), world, "");
            var settings = new LevelSettings(world, GameType.SURVIVAL, LevelSettings.DifficultySettings.DEFAULT,
                    true, WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel(folder, settings, new WorldOptions(20261008L,true,false),
                    WorldPresets::createNormalWorldDimensions, mc.gui.screen());
        } catch (Exception ex) { throw new IllegalStateException(ex); }
    }

    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError("P4b " + label);
    }

    private void server(ServerTickEvent.Post event) {
        var server = event.getServer();
        var players = server.getPlayerList().getPlayers();
        if (done || !server.getWorldData().getLevelName().equals(world) || players.isEmpty()) return;
        if (owner == null) {
            owner = players.getFirst();
            try {
                server.getConnection().startTcpServerListener(java.net.InetAddress.getByName("127.0.0.1"),
                        Integer.getInteger("turrets.p4b.port"));
                server.setUsesAuthentication(false);
                System.out.println("P4b loopback ready");
            } catch (Exception ex) { throw new IllegalStateException(ex); }
        }
        if (players.size()!=2 || players.getLast().tickCount<70) return;
        var guest = players.getLast();
        var level = server.overworld();
        var id = owner.getUUID();
        var hit = level.damageSources().playerAttack(guest);
        switch (++step) {
            case 1 -> {
                server.setUsesAuthentication(true);
                check(guest != owner, "two players");
                level.getGameRules().set(GameRules.PVP,true,server);
                BlockPos base = owner.blockPosition().above(12);
                // Several accepted hits knock both clients away from their starting blocks.
                for (int x=-14;x<=18;x++) for(int z=-7;z<=7;z++)
                    level.setBlockAndUpdate(base.offset(x,-1,z),Blocks.STONE.defaultBlockState());
                owner.teleportTo(base.getX()+.5,base.getY(),base.getZ()+.5);
                guest.teleportTo(base.getX()+4.5,base.getY(),base.getZ()+.5);
                var pos = base.offset(1,0,2);
                level.setBlockAndUpdate(pos,ModContent.TURRET_BASE_BLOCK.get().defaultBlockState());
                turret = new BaseTurretEntity(ModContent.TURRET_ENTITY.get(),level);
                turret.setDefinition(TurretDefinitions.CANNON_LV1);
                turret.bindDefender(id);
                turret.setBasePos(pos);
                turret.setPos(pos.getX()+.5,pos.getY()+.25,pos.getZ()+.5);
                check(level.addFreshEntity(turret),"place");
                drone = new CompanionDroneEntity(ModContent.COMPANION_DRONE_ENTITY.get(),level);
                drone.setPos(owner.position().add(0,2,0));
                drone.configure(DroneDefinitions.ASSAULT_HUMMINGBIRD,id,UUID.randomUUID(),0,null,1);
            }
            case 30 -> {
                check(!Retaliation.fire(level,id,drone,16,3),"neutral");
                check(!turret.hurtServer(level,hit,2) && !drone.hurtServer(level,hit,2),"machine immunity");
                check(owner.hurtServer(level,hit,2),"owner damage");
            }
            case 36 -> {
                check(guest.getHealth()<20 && guest.getHealth()>=16,"turret response "+guest.getHealth());
                check(!Retaliation.fire(level,guest.getUUID(),drone,16,3),"no chain");
                var board = server.getScoreboard();
                var team = board.addPlayerTeam("guards");
                board.addPlayerToTeam(guest.getScoreboardName(),team);
                board.addPlayerToTeam(owner.getScoreboardName(),team);
                check(!Retaliation.fire(level,id,drone,16,3),"team switch");
                board.removePlayerTeam(team);
                turret.setTargetMode(TargetMode.CEASE_FIRE);
                System.out.println("P4b PASS neutral, machine immunity, turret, team, no chain");
            }
            case 65 -> {
                guest.setHealth(20);
                check(!Retaliation.fire(level,id,drone,16,3),"no stale threat");
                check(owner.hurtServer(level,hit,2),"second damage");
                level.getGameRules().set(GameRules.PVP,false,server);
                check(!Retaliation.fire(level,id,drone,16,3),"pvp off");
                level.getGameRules().set(GameRules.PVP,true,server);
                check(level.addFreshEntity(drone),"drone");
            }
            case 95 -> {
                check(guest.getHealth()==20,"pvp revoked");
                check(owner.hurtServer(level,hit,2),"third damage "+owner.position());
            }
            case 115 -> {
                check(guest.getHealth()<20,"drone response");
                drone.setOrder(com.silenceturrets.drone.DroneOrder.PASSIVE_FOLLOW);
                guest.setHealth(20);
            }
            case 305 -> {
                check(guest.getHealth()==20,"passive and cease fire");
                check(!Retaliation.fire(level,id,drone,16,3),"expiry");
                System.out.println("P4b PASS PvP, drone, passive, expiry");
                // Switch only this disposable test world's in-memory configuration.
                var props = new java.util.Properties();
                props.setProperty("machinePvp","true");
                try {
                    var rules = StationNetwork.class.getDeclaredField("rules");
                    rules.setAccessible(true);
                    rules.set(StationNetwork.get(server), StationRules.read(props));
                } catch (ReflectiveOperationException ex) { throw new AssertionError(ex); }
                check(!turret.hurtServer(level,level.damageSources().playerAttack(owner),2), "owner protected");
                check(!drone.hurtServer(level,level.damageSources().playerAttack(owner),2), "owner drone protected");
                level.getGameRules().set(GameRules.PVP,false,server);
                check(!turret.hurtServer(level,hit,2) && !drone.hurtServer(level,hit,2),"machine PvP disabled");
                level.getGameRules().set(GameRules.PVP,true,server);
                check(turret.hurtServer(level,hit,2),"turret hit");
                turret.setTargetMode(TargetMode.HOSTILE_ONLY);
            }
            case 330 -> {
                check(guest.getHealth()<20,"turret retaliation after machine hit");
                turret.setTargetMode(TargetMode.CEASE_FIRE);
                guest.setHealth(20);
                var team = server.getScoreboard().addPlayerTeam("guards2");
                server.getScoreboard().addPlayerToTeam(owner.getScoreboardName(),team);
                server.getScoreboard().addPlayerToTeam(guest.getScoreboardName(),team);
                check(!drone.hurtServer(level,hit,2),"teammate protected");
                check(!Retaliation.fire(level,id,drone,16,3),"team removes turret aggression");
                server.getScoreboard().removePlayerTeam(team);
                check(drone.hurtServer(level,hit,2),"drone hit");
                drone.setOrder(com.silenceturrets.drone.DroneOrder.FOLLOW_GUARD);
            }
            case 365 -> {
                check(guest.getHealth()<20, "drone retaliation after machine hit");
                System.out.println("P4b PASS machine opt-in and friend protection");
                done=true;
            }
        }
    }
}
