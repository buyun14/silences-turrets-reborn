package com.silenceturrets.p0;

import com.silenceturrets.SilenceTurrets;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import me.moltea.unbound.addon.TravelHooks;
import me.moltea.unbound.api.travel.TravelEvents;
import me.moltea.unbound.gps.GpsData;
import me.moltea.unbound.registry.ModEntities;
import me.moltea.unbound.space.ShipEntity;
import me.moltea.unbound.space.combat.RaiderEntity;
import me.moltea.unbound.space.combat.Torpedoes;
import me.moltea.unbound.space.ship.ShipUpkeep;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Exercises the installed Unbound build in a newly generated P0 world only. */
@Mod(SilenceTurrets.MOD_ID)
public final class UnboundSmoke {
    private boolean ran;

    public UnboundSmoke() {
        NeoForge.EVENT_BUS.addListener(this::test);
    }

    private void test(ServerTickEvent.Post event) {
        var server = event.getServer();
        if (ran || !server.isSingleplayer() || !RemoteProbe.WORLD.equals(server.getWorldData().getLevelName())) return;
        var players = server.getPlayerList().getPlayers();
        if (players.size() != 1 || players.getFirst().tickCount < 30) return;
        ran = true;
        var player = players.getFirst();
        var level = server.overworld();
        var source = server.getLevel(Level.NETHER);
        var ship = new ShipEntity(ModEntities.SHIP.get(), level);
        ship.setPos(player.position().add(0, 8, 0));
        // Trigger the actual post-arrival hook with a synthetic arrival, no player teleport.
        var received = new AtomicBoolean();
        int shipId = ship.getId();
        TravelEvents.SHIP_TRAVEL.register((entity, pilot, from, to, leg) -> {
            if (entity.getId() == shipId && pilot == null && from.dimension() == Level.NETHER
                    && to.dimension() == Level.OVERWORLD && leg == TravelEvents.ShipLeg.ENTER_WORLD)
                received.set(true);
        });
        TravelHooks.ship(ship, source, TravelEvents.ShipLeg.ENTER_WORLD);
        if (!received.get()) throw new AssertionError("arrival hook");
        UUID id = UUID.randomUUID();
        var sat = new GpsData.Sat(id, "P0", 1, -1, -1, level.getGameTime());
        GpsData.of(level).put(sat);
        var plan = GpsData.find(level).sat(id).plan();
        if (!plan.covers(-1, -1, level.getGameTime())) throw new AssertionError("satellite");
        ship.setHull(1);
        var material = BuiltInRegistries.ITEM.stream().map(ItemStack::new)
                .filter(item -> ShipUpkeep.repairs(ship, item)).findFirst().orElseThrow();
        ShipUpkeep.repair(ship, player, material);
        if (ship.hull() <= 1) throw new AssertionError("repair");
        ship.kit().setWrecked(true);
        var salvage = BuiltInRegistries.ITEM.stream().map(ItemStack::new)
                .filter(item -> ShipUpkeep.repairs(ship, item)).findFirst().orElseThrow();
        ShipUpkeep.repair(ship, player, salvage);
        if (ship.kit().wrecked()) throw new AssertionError("wreck recovery");
        var raider = new RaiderEntity(ModEntities.RAIDER.get(), level);
        String before = Torpedoes.state(level);
        Torpedoes.launch(level, raider, ship, ship.position().add(30, 0, 0), new Vec3(-1, 0, 0), 1);
        if (before.equals(Torpedoes.state(level))) throw new AssertionError("torpedo launch");
        System.out.println("P0 Unbound OK arrival, satellite, repair=" + material + " salvage=" + salvage
                + " torpedo=" + Torpedoes.state(level));
    }
}
