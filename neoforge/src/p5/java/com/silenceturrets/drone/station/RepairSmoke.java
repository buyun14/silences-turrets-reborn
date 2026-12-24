package com.silenceturrets.drone.station;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.drone.DroneDefinitions;
import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.registry.ModContent;
import java.util.UUID;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.core.registries.BuiltInRegistries;
import me.moltea.unbound.api.space.Ships;
import me.moltea.unbound.registry.ModEntities;
import me.moltea.unbound.space.ShipEntity;
import me.moltea.unbound.space.ship.ShipRecords;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.FileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@Mod(value = SilenceTurrets.MOD_ID, dist = Dist.CLIENT)
public final class RepairSmoke {
    private volatile boolean done;
    private boolean started;
    private final String world = "turrets-p5-" + UUID.randomUUID();

    public RepairSmoke() {
        NeoForge.EVENT_BUS.addListener(this::client);
        NeoForge.EVENT_BUS.addListener(this::server);
    }

    private void client(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (done) { mc.stop(); return; }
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
        if (!condition) throw new AssertionError("P5 " + what);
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
        var ship = new ShipEntity(ModEntities.SHIP.get(), level);
        ship.setPos(p.position().add(0,5,0));
        ship.kit().setOwner(owner, "Dev");
        check(level.addFreshEntity(ship) && p.startRiding(ship,true,false), "mount");
        var d = medic(level, p);
        var other = medic(level, p);
        var hold = ShipRecords.hold(ship);
        var unit = ModContent.REPAIR_SUPPLIES.get();
        float max = Ships.maxHull(ship);
        ship.setHull(max / 2);
        float before = ship.hull();
        d.addToCargo(new ItemStack(unit, 2));
        hold.setItem(0, new ItemStack(unit, 2));
        check(d.getCargoCapacity() == 4, "cargo");
        d.tickCount = net.rules().repairInterval();
        FieldRepair.tick(level, d, p);
        net.repairs.service(level, other, p, net);
        check(ship.hull() > before && d.repairCargo().getItem(0).getCount() == 1
                && hold.getItem(0).getCount() == 2, "medic priority and cooldown " + ship.hull());
        ship.setHull(max - 1);
        new FieldRepair().service(level, d, p, net);
        check(ship.hull() == max && d.repairCargo().getItem(0).getCount() == 1, "free");
        ship.setHull(before);
        new FieldRepair().service(level, other, p, net);
        check(hold.getItem(0).getCount() == 1, "hold");
        hold.setItem(0, ItemStack.EMPTY);
        p.getInventory().setItem(1, new ItemStack(ModContent.COIN.get(), 3));
        ship.setHull(before);
        new FieldRepair().service(level, other, p, net);
        check(ship.hull() == before, "opt in");
        net.option(owner, StationNetwork.CONVERT, true);
        net.option(owner, StationNetwork.BACKPACK, true);
        new FieldRepair().service(level, other, p, net);
        check(p.getInventory().getItem(1).getCount() == 2 && ship.hull() > before, "coin");
        System.out.println("P5 PASS medic, cooldown, free, hold, opt-in conversion");
        var node = net.place(server.getLevel(Level.NETHER), p.blockPosition(), owner);
        var local = net.place(level, p.blockPosition(), owner);
        local.module = node.module = true;
        node.running = local.running = true;
        net.pair(server, owner, local);
        net.pair(server, owner, node);
        local.linked = node.linked = true;
        node.stock.setItem(0, new ItemStack(unit, 2));
        ship.setHull(before);
        new FieldRepair().service(level, other, p, net);
        check(node.stock.getItem(0).getCount() == 1 && p.getInventory().getItem(1).getCount() == 2, "remote priority");
        ship.kit().setWrecked(true);
        p.stopRiding();
        new FieldRepair().service(level, d, p, net);
        check(ship.kit().wrecked() && !d.repairCargo().isEmpty(), "no substitutes");
        var part = BuiltInRegistries.ITEM.stream().map(ItemStack::new)
                .filter(i -> me.moltea.unbound.space.ship.ShipUpkeep.repairs(ship, i)).findFirst().orElseThrow();
        node.stock.setItem(0, part.copyWithCount(2));
        local.linked = false;
        new FieldRepair().service(level, d, p, net);
        check(ship.kit().wrecked(), "offline");
        local.linked = true;
        net.option(owner, StationNetwork.DISABLE_RESCUE, true);
        new FieldRepair().service(level, d, p, net);
        check(ship.kit().wrecked(), "disabled");
        net.option(owner, StationNetwork.DISABLE_RESCUE, false);
        var rescue = new FieldRepair();
        rescue.service(level, d, p, net);
        check(!ship.kit().wrecked() && node.stock.getItem(0).getCount() == 1, "remote rescue");
        System.out.println("P5 PASS paired station, dismount, offline, disabled, original wreck part");
        node.stock.setItem(0, new ItemStack(unit, 2));
        ship.setHull(before);
        ((ServerLevelData)level.getLevelData()).setGameTime(level.getGameTime() + net.rules().repairInterval());
        rescue.service(level, d, p, net);
        check(ship.hull() > before, "after rescue");
        var store = new FieldRepair.Store(node.stock, 1, "test", false);
        try {
            check(FieldRepair.select(java.util.List.of(store), false, 2) == null, "reserve");
            var payment = FieldRepair.select(java.util.List.of(store), false, 1);
            var taken = payment.take();
            check(payment.take().isEmpty(), "stale payment");
            payment.refund(taken);
            check(node.stock.getItem(0).getCount() == 2, "refund");
        } catch (ReflectiveOperationException error) { throw new AssertionError(error); }
        System.out.println("P5 PASS reserve, stale payment, refund");
        done = true;
    }

    private CompanionDroneEntity medic(ServerLevel level, ServerPlayer p) {
        var d = new CompanionDroneEntity(ModContent.COMPANION_DRONE_ENTITY.get(), level);
        d.setPos(p.position().add(1,0,0));
        d.configure(DroneDefinitions.MEDIC_REPAIR_DRONE, p.getUUID(), UUID.randomUUID(), 0, null, 1);
        check(level.addFreshEntity(d), "spawn");
        return d;
    }
}
