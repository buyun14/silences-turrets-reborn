package com.silenceturrets.p1;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.drone.*;
import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.registry.ModContent;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.FileUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@Mod(value = SilenceTurrets.MOD_ID, dist = Dist.CLIENT)
public final class TransitSmoke {
    private final boolean resume = Boolean.getBoolean("turrets.p1.resume");
    private final java.nio.file.Path checkpoint = java.nio.file.Path.of("p1-checkpoint.txt");
    private String world = "turrets-p1-" + UUID.randomUUID();
    private UUID swarm = UUID.randomUUID(), parked = UUID.randomUUID();
    private final UUID[] ids = new UUID[3];
    private boolean requested, reject;
    private volatile boolean done;
    private int step, joins;
    private Entity hull;
    private UUID heldId;
    private Vec3 home;

    public TransitSmoke() {
        NeoForge.EVENT_BUS.addListener(this::client);
        NeoForge.EVENT_BUS.addListener(this::server);
        NeoForge.EVENT_BUS.addListener(this::join);
    }

    private void client(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (done) {
            mc.stop();
            return;
        }
        if (requested || !(mc.gui.screen() instanceof TitleScreen)) return;
        requested = true;
        try {
            if (resume) {
                var lines = java.nio.file.Files.readAllLines(checkpoint);
                world = "turrets-p1-" + UUID.fromString(lines.get(0));
                swarm = UUID.fromString(lines.get(1));
                parked = UUID.fromString(lines.get(2));
                heldId = UUID.fromString(lines.get(3));
                for (int i = 0; i < 3; i++) ids[i] = UUID.fromString(lines.get(4 + i));
                home = new Vec3(Double.parseDouble(lines.get(7)), Double.parseDouble(lines.get(8)),
                        Double.parseDouble(lines.get(9)));
                mc.createWorldOpenFlows().openWorld(world, mc::stop);
                return;
            }
            String folder = FileUtil.findAvailableName(mc.getLevelSource().getBaseDir(), world, "");
            var settings = new LevelSettings(world, GameType.CREATIVE, LevelSettings.DifficultySettings.DEFAULT,
                    true, WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel(folder, settings,
                    new WorldOptions(20261008L, true, false), WorldPresets::createNormalWorldDimensions, mc.gui.screen());
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private void join(EntityJoinLevelEvent event) {
        if (reject && event.getLevel() instanceof ServerLevel level && level.dimension() == Level.NETHER
                && event.getEntity() instanceof CompanionDroneEntity d && swarm.equals(d.getPodId())
                && ++joins % 2 == 0) event.setCanceled(true);
    }

    private static void check(boolean valid, String what) {
        if (!valid) throw new AssertionError("P1 " + what);
    }

    private void verify(ServerPlayer p, ServerLevel here, ServerLevel other, int generation) {
        check(CompanionDroneManager.countActivePods(p.getUUID()) == 2, "pod count");
        for (int i = 0; i < ids.length; i++) {
            var d = (CompanionDroneEntity)here.getEntity(ids[i]);
            check(d != null && other.getEntity(ids[i]) == null, "identity " + i + " at " + step
                    + " dest=" + d + " source=" + other.getEntity(ids[i]) + " joins=" + joins);
            check(d.getSwarmIndex() == i && swarm.equals(d.getPodId()) && p.getUUID().equals(d.getOwnerUuid()), "binding");
            check(d.transitGeneration() == generation, "generation " + d.transitGeneration());
            check(d.getOrder() == DroneOrder.PASSIVE_FOLLOW, "order");
            check(d.getHealth() == 9 + i, "health " + d.getHealth());
            var loadout = d.captureLoadout();
            check(loadout.chips().getFirst().is(ModContent.POWER_CHIP_1.get()), "chip");
            check(loadout.cargoTotalItems() == 12 * 64 && loadout.cargoUsedSlots() == 12, "cargo");
        }
        var held = CompanionDroneManager.findPodEntities(p.level(), p.getUUID(), parked);
        if (p.level().dimension() == Level.OVERWORLD) {
            check(held.size() == 1 && heldId.equals(held.getFirst().getUUID())
                    && held.getFirst().getOrder() == DroneOrder.HOLD_POSITION, "hold after return " + step);
        } else {
            check(held.isEmpty() && p.level().getEntity(heldId) == null, "hold crossed");
        }
    }

    private static TeleportTransition jump(ServerLevel to, Vec3 point) {
        return new TeleportTransition(to, point, Vec3.ZERO, 0, 0, TeleportTransition.DO_NOTHING);
    }

    private void server(ServerTickEvent.Post event) {
        var server = event.getServer();
        if (done || !world.equals(server.getWorldData().getLevelName())) return;
        var players = server.getPlayerList().getPlayers();
        if (players.size() != 1 || players.getFirst().tickCount < 40) return;
        var p = players.getFirst();
        var over = server.overworld();
        var nether = server.getLevel(Level.NETHER);
        Vec3 away = new Vec3(8, 180, 8);
        if (resume) {
            if (++step == 1) {
                check(p.level() == nether, "saved dimension");
                p.teleport(jump(over, home));
            }
            check(step < 300, "restart timeout");
            if (over.getEntity(heldId) == null || CompanionDroneManager.findPodEntities(over, p.getUUID(), swarm).size() != 3)
                return;
            for (UUID id : ids) {
                var drone = (CompanionDroneEntity)over.getEntity(id);
                check(drone != null && drone.getOrder() == DroneOrder.HOLD_POSITION, "restored hold");
                check(!DroneTransit.obsolete(over, drone) && drone.transitGeneration() == 4, "saved generation");
                drone.setOrder(DroneOrder.PASSIVE_FOLLOW);
            }
            verify(p, over, nether, 4);
            done = true;
            System.out.println("P1 PASS restart");
            return;
        }
        if (step == 69) {
            check(p.tickCount < 480, "arrival timeout " + p.level().dimension() + " " + p.position());
            if (p.level() == over || !(p.level() instanceof ServerLevel space) || space.getEntity(ids[0]) == null)
                return;
            hull = DroneFormation.ship(p);
            check(hull != null && space != nether, "ship passenger in space");
        }
        if ((step == 9 && joins < 2) || ((step == 19 || step == 39) && nether.getEntity(ids[0]) == null)
                || ((step == 29 || step == 49) && over.getEntity(ids[0]) == null)) {
            if (p.tickCount % 20 == 0) System.out.println("P1 waiting joins=" + joins
                    + " source=" + CompanionDroneManager.findPodEntities(over, p.getUUID(), swarm).size()
                    + " ticking=" + nether.areEntitiesActuallyLoadedAndTicking(p.chunkPosition())
                    + " target=" + nether.getEntity(ids[0]) + " player=" + p.position());
            check(p.tickCount < 300, "target never ready");
            return;
        }
        switch (++step) {
            case 1 -> {
                home = p.position().add(0, 10, 0);
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
                for (int i = 0; i < p.getInventory().getContainerSize(); i++)
                    p.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
                for (int i = 0; i <= 3; i++) {
                    var d = new CompanionDroneEntity(ModContent.COMPANION_DRONE_ENTITY.get(), over);
                    d.setPos(home.add(i, 1, 0));
                    if (i == 3) {
                        heldId = d.getUUID();
                        d.configure(DroneDefinitions.ASSAULT_HUMMINGBIRD, p.getUUID(), parked, 0, null, 1);
                        d.setOrder(DroneOrder.HOLD_POSITION);
                    } else {
                        ids[i] = d.getUUID();
                        var load = new DroneLoadoutData(List.of(new ItemStack(ModContent.POWER_CHIP_1.get())),
                                DroneOrder.PASSIVE_FOLLOW.id(), Collections.nCopies(12, new ItemStack(Items.DIAMOND, 64)));
                        d.configure(DroneDefinitions.MICRO_SWARM_POD, p.getUUID(), swarm, i, load, 1);
                        d.setHealth(9 + i);
                    }
                    check(over.addFreshEntity(d), "spawn");
                }
            }
            case 5 -> {
                verify(p, over, nether, 0);
                reject = true;
                p.teleport(jump(nether, away));
            }
            case 10 -> {
                check(joins >= 2 && p.level() == nether, "rejection was exercised");
                verify(p, over, nether, 0);
                reject = false;
                System.out.println("P1 rollback OK");
            }
            case 20, 40 -> {
                verify(p, nether, over, step == 20 ? 1 : 3);
                // Without a station the source chunk may be unloaded. Verify its UUID on return.
                p.teleport(jump(over, home));
            }
            case 30 -> {
                verify(p, over, nether, 2);
                p.teleport(jump(nether, away));
            }
            case 50 -> {
                verify(p, over, nether, 4);
                System.out.println("P1 round trips OK");
                var type = BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.fromNamespaceAndPath("unbound", "ship"));
                if (type.isEmpty()) {
                    for (UUID id : ids) ((CompanionDroneEntity)over.getEntity(id)).setOrder(DroneOrder.HOLD_POSITION);
                    try {
                        java.nio.file.Files.write(checkpoint, List.of(world.substring("turrets-p1-".length()),
                                swarm.toString(), parked.toString(), heldId.toString(), ids[0].toString(),
                                ids[1].toString(), ids[2].toString(), "" + home.x, "" + home.y, "" + home.z));
                    } catch (java.io.IOException ex) {
                        throw new IllegalStateException(ex);
                    }
                    p.teleport(jump(nether, away));
                    return;
                }
                hull = type.get().create(over, EntitySpawnReason.COMMAND);
                hull.setPos(home.add(0, 16, 0));
                check(over.addFreshEntity(hull) && p.startRiding(hull, true, false), "board");
            }
            case 52 -> {
                if (hull == null) {
                    check(p.level() == nether, "park before save");
                    System.out.println("P1 PASS standalone");
                    done = true;
                }
            }
            case 53 -> {
                check(DroneFormation.ship(p) == hull, "hull");
                hull.setPos(hull.position().add(35, 0, 0));
                hull.setYRot(90);
            }
            case 56, 70 -> {
                check(DroneFormation.ship(p) == hull, "passenger after travel");
                for (var id : ids) {
                    Entity d = hull.level().getEntity(id);
                    check(d != null && !d.getBoundingBox().intersects(hull.getBoundingBox())
                            && d.distanceTo(hull) < hull.getBbWidth() + 10, "external escort");
                }
                if (step == 56) {
                    // Cross Unbound's actual overworld exit threshold with a passenger.
                    hull.setPos(hull.getX(), 430, hull.getZ());
                    hull.setDeltaMovement(0, 1, 0);
                } else {
                    verify(p, (ServerLevel)p.level(), over, 5);
                    System.out.println("P1 PASS ship turn and passenger jump to " + p.level().dimension());
                    done = true;
                }
            }
        }
    }
}
