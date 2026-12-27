package com.silenceturrets.drone;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.drone.DroneFleetScreen;
import com.silenceturrets.client.ui.TacticalButton;
import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.registry.ModContent;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.FileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.arrow.Arrow;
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
public final class FleetSmoke {
    private final String world = "fleet-" + UUID.randomUUID();
    private boolean started;
    private volatile int step;
    private int ticks, age;
    private CompanionDroneEntity guard;
    private Mob attacker;
    private Vec3 anchor;
    private Arrow arrow;
    private double maxOffset;
    private final UUID foreign = UUID.randomUUID();
    private final UUID remote = new UUID(0, 1);
    private final UUID swarm = new UUID(0, 2);

    public FleetSmoke() {
        NeoForge.EVENT_BUS.addListener(this::client);
        NeoForge.EVENT_BUS.addListener(this::server);
    }

    private void client(ClientTickEvent.Post e) {
        var mc = Minecraft.getInstance();
        if (step == 8) { mc.stop(); return; }
        if (step == 7 || step == 10) {
            step = step == 7 ? 9 : 11;
            mc.player.connection.sendCommand("drone recover");
        } else if (step == 1) {
            step = 2;
            mc.player.connection.sendCommand("drone list");
            mc.player.connection.sendCommand("drone recover");
            mc.player.connection.sendCommand("drone recall 1");
        } else if (step == 3) {
            step = 4;
            mc.player.connection.sendCommand("drone recall 1");
            mc.player.connection.sendCommand("drone recall 1");
            mc.player.connection.sendCommand("drone manage");
        } else if ((step == 5 || step == 12 || step == 14) && mc.gui.screen() instanceof DroneFleetScreen screen) {
            var label = step == 5 ? DroneFleet.msg("order") :
                    step == 12 ? DroneOrder.PASSIVE_FOLLOW.displayName() : DroneFleet.msg("all");
            for (var child : screen.children()) {
                if (child instanceof TacticalButton b && b.getMessage().equals(label)) {
                    step = step == 5 ? 12 : step == 12 ? 13 : 6;
                    b.onPress(null);
                    if (step == 6) b.onPress(null);
                    break;
                }
            }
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
        if (!condition) throw new AssertionError("Fleet " + what);
    }

    private static CompanionDroneEntity spawn(ServerLevel level, BlockPos pos, UUID owner, UUID pod,
                                               DroneDefinition def, int index) {
        var d = new CompanionDroneEntity(ModContent.COMPANION_DRONE_ENTITY.get(), level);
        d.setPos(pos.getX()+.5, pos.getY()+1, pos.getZ()+.5);
        var data = new DroneLoadoutData(java.util.List.of(new ItemStack(ModContent.POWER_CHIP_1.get())), 1);
        d.configure(def, owner, pod, index, data, .6f);
        d.setOrder(DroneOrder.HOLD_POSITION);
        check(level.addFreshEntity(d), "spawn");
        return d;
    }

    private void server(ServerTickEvent.Post e) {
        var server = e.getServer();
        if (step == 8 || !world.equals(server.getWorldData().getLevelName())) return;
        var players = server.getPlayerList().getPlayers();
        if (players.size() != 1 || players.getFirst().tickCount < 60) return;
        var p = players.getFirst();
        var inv = p.getInventory();
        var owner = p.getUUID();
        var target = server.getLevel(Level.NETHER);
        var pos = new BlockPos(8, 140, 8);
        target.getChunkSource().addTicketWithRadius(TicketType.ENDER_PEARL, ChunkPos.containing(pos), 2);
        check(++ticks < 600, "timeout " + step);
        if (!target.areEntitiesActuallyLoadedAndTicking(ChunkPos.containing(pos))) return;
        if (step == 0) {
            var d = spawn(target, pos, owner, remote, DroneDefinitions.SCAVENGER_AURA_DRONE, 0);
            check(d.addToCargo(new ItemStack(Items.DIAMOND, 2)), "cargo");
            for (int i=0; i<3; i++) spawn(server.overworld(), p.blockPosition().offset(3+i,2,0), owner,
                    swarm, DroneDefinitions.MICRO_SWARM_POD, i);
            CompanionDroneManager.registerDrone(owner, new UUID(0,3), UUID.randomUUID());
            CompanionDroneManager.registerDrone(foreign, remote, d.getUUID());
            check(CompanionDroneManager.countActivePods(owner) == 3, "cap");
            for (int i=0; i<36; i++) inv.setItem(i, new ItemStack(Items.STONE,64));
            step = 1;
        } else if (step == 2 && CompanionDroneManager.countActivePods(owner) == 2) {
            check(CompanionDroneManager.findPodEntities(target, owner, remote).size() == 1, "full inventory");
            check(CompanionDroneManager.countActivePods(foreign) == 1, "owner isolation");
            inv.clearContent();
            step = 3;
        } else if (step == 4 && CompanionDroneManager.countActivePods(owner) == 1) {
            check(CompanionDroneManager.findPodEntities(server.overworld(), owner, swarm).size() == 3, "stable ID");
            var stack = inv.getItem(0);
            var data = stack.get(ModContent.DATA_DRONE_LOADOUT.get());
            check(stack.getDamageValue() > 0 && data != null && data.order() == DroneOrder.HOLD_POSITION
                    && data.copyChips().getFirst().is(ModContent.POWER_CHIP_1.get())
                    && data.copyCargo().getFirst().getCount() == 2, "remote loadout");
            System.out.println("FLEET PASS roster, repair, full inventory, cross-world cargo, stale number");
            var first = CompanionDroneManager.findPodEntities(server.overworld(), owner, swarm).getFirst();
            first.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND, Vec3.ZERO);
            check(first.getOrder() == DroneOrder.HOLD_POSITION, "empty click changed order");
            step = 5;
        } else if (step == 13 && CompanionDroneManager.findPodEntities(server.overworld(), owner, swarm)
                .stream().filter(d -> d.getOrder() == DroneOrder.PASSIVE_FOLLOW).count() == 3) {
            System.out.println("FLEET PASS empty click ignored and explicit terminal swarm order");
            step = 14;
        } else if (step == 6 && CompanionDroneManager.countActivePods(owner) == 0) {
            check(inv.countItem(ModContent.getDroneItemFor(DroneDefinitions.MICRO_SWARM_POD)) == 1, "one packed swarm");
            System.out.println("FLEET PASS terminal double click, swarm");
            var missing = new CompanionDroneEntity(ModContent.COMPANION_DRONE_ENTITY.get(), target);
            missing.setPos(1024, 140, 1024);
            missing.configure(DroneDefinitions.MEDIC_REPAIR_DRONE, owner, UUID.randomUUID(), 0, null, 1);
            DroneFleet.track(target, missing);
            check(!target.areEntitiesActuallyLoadedAndTicking(missing.chunkPosition()), "cold chunk");
            step = 7;
        } else if (step == 9 && target.areEntitiesActuallyLoadedAndTicking(ChunkPos.containing(new BlockPos(1024,140,1024)))) {
            check(CompanionDroneManager.countActivePods(owner) == 1, "deferred cleanup");
            step = 10;
        } else if (step == 11 && CompanionDroneManager.countActivePods(owner) == 0) {
            check(inv.countItem(ModContent.getDroneItemFor(DroneDefinitions.MEDIC_REPAIR_DRONE)) == 0, "no refund");
            System.out.println("FLEET PASS deferred cold chunk repair without refund");
            var level = server.overworld();
            guard = spawn(level, p.blockPosition().above(12), owner, UUID.randomUUID(), DroneDefinitions.MEDIC_REPAIR_DRONE, 0);
            anchor = guard.position();
            attacker = (Mob) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse("minecraft:husk"))
                    .create(level, EntitySpawnReason.COMMAND);
            attacker.setNoAi(true);
            attacker.setNoGravity(true);
            attacker.setPos(anchor.add(8,0,0));
            check(level.addFreshEntity(attacker), "attacker");
            arrow = new Arrow(level, attacker, new ItemStack(Items.ARROW), null);
            arrow.setPos(guard.getBoundingBox().getCenter().add(8,0,0));
            arrow.setNoGravity(true);
            arrow.setDeltaMovement(new Vec3(-1.5,0,0));
            check(level.addFreshEntity(arrow), "arrow");
            step = 15;
        } else if (step == 15) {
            age++;
            double offset = guard.position().distanceTo(anchor);
            maxOffset = Math.max(maxOffset, offset);
            if (age == 6) {
                check(Math.abs(guard.getZ()-anchor.z) > .8, "incoming arrow sidestep " + guard.position().subtract(anchor));
                System.out.println("FLEET PASS incoming arrow sidestep " + guard.position().subtract(anchor));
                arrow.discard();
            }
            if (age == 30) {
                check(offset < .5, "return to anchor " + offset);
                attacker.setPos(anchor.add(2,0,0));
            }
            if (age == 38) {
                check(guard.getY() > anchor.y + .4, "melee climb");
                attacker.setPos(anchor.add(8,0,0));
            }
            if (age == 70) {
                check(offset < .5 && maxOffset < 4, "bounded melee escape " + maxOffset);
                guard.hurtServer(server.overworld(), server.overworld().damageSources().mobAttack(attacker), 1f);
            }
            if (age == 74) {
                check(offset > 1, "hit reaction");
                System.out.println("FLEET PASS melee climb, hold return, hit reaction " + offset);
                step = 8;
            }
        }
    }
}
