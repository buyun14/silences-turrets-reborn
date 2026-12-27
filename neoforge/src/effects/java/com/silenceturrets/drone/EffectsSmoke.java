package com.silenceturrets.drone;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.turret.entity.TurretProjectileEntity;
import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.registry.ModContent;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.util.FileUtil;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@Mod(value = SilenceTurrets.MOD_ID, dist = Dist.CLIENT)
public final class EffectsSmoke {
    private final String world = "effects-" + UUID.randomUUID();
    private boolean started;
    private final CompanionDroneEntity[] guns = new CompanionDroneEntity[4];
    private volatile int age;
    private int seen;
    private boolean trail;
    private Vec3 center;
    private int beamTarget;
    private final int[] ids = new int[4];

    public EffectsSmoke() {
        NeoForge.EVENT_BUS.addListener(this::client);
        NeoForge.EVENT_BUS.addListener(this::server);
    }

    private void client(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (age > 0 && mc.level != null && mc.player != null) {
            mc.player.setYRot(0);
            mc.player.setXRot(-21);
            for (int i = 0; i < ids.length; i++) {
                if (mc.level.getEntity(ids[i]) instanceof CompanionDroneEntity d) {
                    if (i==0 && d.getBeamTargetId() >= 0 && d.beamCharge() > .5) seen |= 1;
                    if (i==1 && d.shot()==CompanionDroneEntity.Shot.STRIKE) seen |= 2;
                    if (i==2 && d.shot()==CompanionDroneEntity.Shot.INTERCEPT) seen |= 4;
                    if (i==3 && d.shot()==CompanionDroneEntity.Shot.MIST) seen |= 8;
                    if (age > 155) check(d.shot()==CompanionDroneEntity.Shot.NONE && d.getBeamTargetId()<0,"expired");
                }
            }
            for (var e : mc.level.entitiesForRendering())
                if (e instanceof TurretProjectileEntity bolt && bolt.getOwner() instanceof CompanionDroneEntity) trail = true;
            if (age >= 165) {
                check(seen==15 && trail, "received effects "+seen+" projectile="+trail);
                System.out.println("FX PASS charge, strike, intercept, mist, projectile owner and expiry");
                age = -1;
                mc.stop();
            }
            return;
        }
        if (started || !(mc.gui.screen() instanceof TitleScreen)) return;
        started = true;
        try {
            String folder = FileUtil.findAvailableName(mc.getLevelSource().getBaseDir(), world, "");
            var settings = new LevelSettings(world, GameType.CREATIVE, LevelSettings.DifficultySettings.DEFAULT,
                    true, WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel(folder, settings, new WorldOptions(20261008L, true, false),
                    WorldPresets::createNormalWorldDimensions, mc.gui.screen());
        } catch (Exception ex) { throw new IllegalStateException(ex); }
    }

    private static void check(boolean condition, String what) {
        if (!condition) throw new AssertionError("Effects " + what);
    }

    private void server(ServerTickEvent.Post e) {
        var server = e.getServer();
        if (!world.equals(server.getWorldData().getLevelName())) return;
        var players = server.getPlayerList().getPlayers();
        if (players.size()!=1 || players.getFirst().tickCount<50) return;
        var p = players.getFirst();
        var level = server.overworld();
        if (age<0) return;
        if (age==0) {
            // Keep random spawn trees out of the test sight lines.
            var platform = p.blockPosition().above(40);
            level.setBlockAndUpdate(platform, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            p.teleportTo(platform.getX()+.5, platform.getY()+1, platform.getZ()+.5);
            center = p.getEyePosition().add(0,3.5,9);
            var models = new DroneDefinition[] { DroneDefinitions.PRISM_LASER_DRONE,
                    DroneDefinitions.ASSAULT_HUMMINGBIRD, DroneDefinitions.AEGIS_INTERCEPTOR_DRONE,
                    DroneDefinitions.CRYO_MIST_DRONE };
            for (int i=0; i<guns.length; i++) {
                var d = new CompanionDroneEntity(ModContent.COMPANION_DRONE_ENTITY.get(), level);
                d.setPos(center.add(4.5, 2.8-1.9*i, 0));
                d.configure(models[i],p.getUUID(),UUID.randomUUID(),0,null,1);
                d.setOrder(DroneOrder.HOLD_POSITION);
                check(level.addFreshEntity(d),"spawn");
                guns[i]=d;
                ids[i]=d.getId();
            }
            var target = new CompanionDroneEntity(ModContent.COMPANION_DRONE_ENTITY.get(), level);
            target.setPos(center.add(-4.5,2.8,0));
            target.configure(models[2],p.getUUID(),UUID.randomUUID(),0,null,1);
            target.setOrder(DroneOrder.HOLD_POSITION);
            check(level.addFreshEntity(target),"target");
            beamTarget=target.getId();
        }
        age++;
        if (age==40) System.out.println("FX READY");
        if (age>135 || age%6!=0) return;
        try {
            var lock = CompanionDroneEntity.class.getDeclaredField("laserLockTicks");
            lock.setAccessible(true);
            lock.setInt(guns[0],80);
            var visual = CompanionDroneEntity.class.getDeclaredMethod("setBeamVisual", int.class,int.class,int.class);
            visual.setAccessible(true);
            visual.invoke(guns[0],beamTarget,0xFF8C2E,12);
        } catch (ReflectiveOperationException ex) { throw new AssertionError(ex); }
        guns[1].showShot(CompanionDroneEntity.Shot.STRIKE,center.add(-4.5,1.1,0));
        guns[2].showShot(CompanionDroneEntity.Shot.INTERCEPT,center.add(-4.5,-.8,0));
        guns[3].showShot(CompanionDroneEntity.Shot.MIST,center.add(-4.5,-2.7,0));
        var pos=guns[1].position().add(0,-.4,0);
        var bolt=TurretProjectileEntity.create(level,guns[1],pos.x,pos.y,pos.z)
                .setStyle(com.silenceturrets.turret.combat.ProjectileStyle.BOLT).setMaxLifeTicks(12);
        bolt.shoot(-1,0,0,1.4f,0);
        level.addFreshEntity(bolt);
    }
}
