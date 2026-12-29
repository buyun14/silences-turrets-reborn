package com.silenceturrets;

import com.silenceturrets.turret.entity.TurretSubmarineEntity;
import com.silenceturrets.client.SubmarineControls;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import com.silenceturrets.registry.ModContent;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

@Mod.EventBusSubscriber(modid = SilenceTurrets.MOD_ID, value = Dist.CLIENT)
public final class SubmarineSmoke {
    private final String world = "submarine-" + UUID.randomUUID();
    private boolean started;
    private volatile int age;
    private TurretSubmarineEntity boat;
    private double initialY;
    private boolean diving, held, surfaced;
    private net.minecraft.world.entity.Mob enemy;
    private volatile boolean hit, launched, longHit;
    private int secondLaunch;

    private static final SubmarineSmoke TEST = new SubmarineSmoke();

    @SubscribeEvent
    public static void clientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) TEST.client();
    }

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) TEST.server(event);
    }

    private void client() {
        var mc = Minecraft.getInstance();
        if (age > 0 && mc.level != null && mc.player != null) {
            if (mc.player.getVehicle() instanceof TurretSubmarineEntity sub) {
                if (!diving) {
                    diving = true;
                    initialY = sub.getY();
                }
                SubmarineControls.DIVE.setDown(age < 45 && sub.getY() > initialY - 1);
                if (age >= 50 && age <= 65 && sub.getY() < initialY - 0.8 && Math.abs(sub.getDeltaMovement().y) < 0.001) held = true;
                mc.options.keyJump.setDown(age >= 70 && age < 90 && sub.getY() < initialY);
                if (age > 90 && sub.getY() >= initialY - 0.1) surfaced = true;
            }
            if (age > 270 && longHit && held && surfaced && launched && hit && !mc.player.isPassenger()) {
                System.out.println("SUB PASS mount, dive, hold, ascend, dismount, wall occlusion, direct and drop torpedo hits");
                age = -1;
                mc.stop();
            }
            check(age < 380, "timeout long=" + longHit + " secondLaunch=" + secondLaunch + " held=" + held + " surfaced=" + surfaced + " launch=" + launched + " hit=" + hit);
            return;
        }
        if (started || mc.getOverlay() != null || !(mc.screen instanceof TitleScreen)) return;
        started = true;
        try {
            String folder = world;
            var settings = new LevelSettings(world, GameType.CREATIVE, false, net.minecraft.world.Difficulty.NORMAL,
                    true, new GameRules(), WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel(folder, settings, new WorldOptions(20261008L, true, false),
                    WorldPresets::createNormalWorldDimensions);
        } catch (Exception ex) { throw new IllegalStateException(ex); }
    }

    private static void check(boolean condition, String what) {
        if (!condition) throw new AssertionError("Submarine " + what);
    }

    private void server(TickEvent.ServerTickEvent e) {
        var server = e.getServer();
        if (!world.equals(server.getWorldData().getLevelName())) return;
        var players = server.getPlayerList().getPlayers();
        if (players.size()!=1 || players.get(0).tickCount<50) return;
        var p = players.get(0);
        var level = server.overworld();
        if (age<0) return;
        if (age == 0) {
            var origin = p.blockPosition().above(40);
            for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-4,-4,-4), origin.offset(4,4,12))) {
                boolean edge = Math.abs(pos.getX()-origin.getX()) == 4 || pos.getZ()-origin.getZ() == -4 || pos.getZ()-origin.getZ() == 12
                        || pos.getY() == origin.getY()-4;
                level.setBlockAndUpdate(pos, (edge ? Blocks.GLASS : Blocks.WATER).defaultBlockState());
            }
            var stationPos = origin.offset(3, 0, 0);
            var station = ModContent.DRONE_STATION.get();
            level.setBlockAndUpdate(stationPos, station.defaultBlockState());
            station.setPlacedBy(level, stationPos, station.defaultBlockState(), p, new net.minecraft.world.item.ItemStack(station));
            var network = com.silenceturrets.drone.station.StationNetwork.get(server);
            var node = network.at(level, stationPos);
            check(node != null, "station placement");
            var port = level.getBlockEntity(stationPos).getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY).orElseThrow(IllegalStateException::new);
            check(port != null, "station energy port");
            int before = node.energy();
            check(port.receiveEnergy(50, true) == 50 && node.energy() == before, "simulated FE");
            check(port.receiveEnergy(50, false) == 50 && node.energy() == before + 50, "insert FE");
            System.out.println("STATION PASS placement and FE");
            var center = Vec3.atCenterOf(origin);
            p.teleportTo(center.x, center.y, center.z);
            boat = new TurretSubmarineEntity(ModContent.SUBMARINE_ENTITY.get(), level);
            boat.setPos(center);
            check(level.addFreshEntity(boat), "spawn");
            p.startRiding(boat);
            check(boat.getControllingPassenger() == p, "mount");
        }
        if (age == 100) {
            p.stopRiding();
            for (int y = -1; y <= 2; y++) {
                level.setBlockAndUpdate(boat.blockPosition().offset(0, y, 1), Blocks.GLASS.defaultBlockState());
            }
            enemy = net.minecraft.world.entity.EntityType.DROWNED.create(level);
            enemy.setNoAi(true);
            enemy.setNoGravity(true);
            enemy.setPos(boat.position().add(0, 0, 2.8));
            check(level.addFreshEntity(enemy), "target");
        }
        if (enemy != null) {
            var projectiles = level.getEntitiesOfClass(com.silenceturrets.turret.entity.TurretProjectileEntity.class,
                    boat.getBoundingBox().inflate(5), shot -> shot.getOwner() == boat);
            if (age <= 130) check(projectiles.isEmpty() && enemy.getHealth() == enemy.getMaxHealth(), "shot through wall");
            if (age == 130) {
                for (int y = -1; y <= 2; y++) {
                    level.setBlockAndUpdate(boat.blockPosition().offset(0, y, 1), Blocks.WATER.defaultBlockState());
                }
            }
            launched |= !projectiles.isEmpty();
            if (age < 175) hit |= enemy.getHealth() < enemy.getMaxHealth();
            if (age == 175) {
                enemy.discard();
                enemy = net.minecraft.world.entity.EntityType.DROWNED.create(level);
                enemy.setNoAi(true);
                enemy.setNoGravity(true);
                enemy.setPos(boat.position().add(0, 0, 10));
                check(level.addFreshEntity(enemy), "far target");
            }
            if (age > 175 && !projectiles.isEmpty() && secondLaunch == 0) {
                check(projectiles.get(0).getDeltaMovement().y < 0, "drop launch");
                secondLaunch = age;
            }
            if (age > 175 && secondLaunch > 0) longHit |= enemy.getHealth() < enemy.getMaxHealth();
            if (age == 255) {
                enemy.discard();
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
                p.teleportTo(boat.getX() + 1.7, boat.getY() - 0.45, boat.getZ() + 1.7);
            }
        }
        age++;
    }
}
