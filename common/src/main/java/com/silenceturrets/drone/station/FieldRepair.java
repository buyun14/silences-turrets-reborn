package com.silenceturrets.drone.station;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.registry.ModContent;
import java.lang.reflect.Method;
import java.util.*;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Server-thread only. Unbound is optional on both loaders. */
public final class FieldRepair {
    private static final TagKey<Item> INPUTS = TagKey.create(Registries.ITEM, SilenceTurrets.id("repair_inputs"));
    private record Bridge(Class<?> ship, Method kit, Method owner, Method wrecked, Method assembling,
                          Method jumping, Method hull, Method max, Method setHull, Method form, Method slots,
                          Method hold, Method raises, Method repair) {
        static Bridge load() {
            try {
                var s = Class.forName("me.moltea.unbound.space.ShipEntity", false, FieldRepair.class.getClassLoader());
                var kit = s.getMethod("kit");
                var k = kit.getReturnType();
                var form = s.getMethod("form");
                var upkeep = Class.forName("me.moltea.unbound.space.ship.ShipUpkeep");
                return new Bridge(s, kit, k.getMethod("owner"), k.getMethod("wrecked"), k.getMethod("assemblyTicks"),
                        s.getMethod("jumping"), s.getMethod("hull"),
                        Class.forName("me.moltea.unbound.api.space.Ships").getMethod("maxHull", Entity.class),
                        s.getMethod("setHull", float.class), form, k.getMethod("openHold", form.getReturnType()),
                        Class.forName("me.moltea.unbound.space.ship.ShipRecords").getMethod("hold", s),
                        upkeep.getMethod("raises", ItemStack.class), upkeep.getMethod("repair", s, Player.class, ItemStack.class));
            } catch (ReflectiveOperationException | LinkageError unavailable) { return null; }
        }
    }

    private static final Bridge API = Bridge.load();
    private final Map<UUID,Long> cooldown = new HashMap<>();
    private final Map<UUID,UUID> rescued = new HashMap<>();
    private boolean warned;

    public static boolean accepts(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.is(ModContent.REPAIR_SUPPLIES.get()) || stack.is(INPUTS)) return true;
        try { return API != null && (boolean)API.raises.invoke(null, stack); }
        catch (ReflectiveOperationException | RuntimeException | LinkageError failed) { return false; }
    }

    public static void tick(ServerLevel level, CompanionDroneEntity drone, ServerPlayer owner) {
        var net = StationNetwork.get(level.getServer());
        if (drone.tickCount % net.rules().repairInterval() != 0) return;
        net.repairs.service(level, drone, owner, net);
    }

    void service(ServerLevel level, CompanionDroneEntity drone, ServerPlayer owner, StationNetwork net) {
        var rules = net.rules();
        int radius = rules.repairRadius();
        if (radius == 0 || !owner.getUUID().equals(drone.getOwnerUuid()) || !drone.isAlive()) return;
        long now = level.getServer().overworld().getGameTime();
        cooldown.values().removeIf(until -> until <= now);
        try {
            if (net.enabled(owner.getUUID(), StationNetwork.FIELD))
                repairAlly(level, drone, owner, net, radius, now);
            if (API == null) return;
            var ship = owner.getRootVehicle();
            if (ship.level() != level || !API.ship.isInstance(ship)) {
                // A wreck can eject the pilot. Search only loaded entities close to the medic.
                ship = null;
                double best = radius * radius;
                for (var candidate : level.getEntities(drone, drone.getBoundingBox().inflate(radius), API.ship::isInstance)) {
                    double distance = drone.distanceToSqr(candidate);
                    if (distance > best) continue;
                    var kit = API.kit.invoke(candidate);
                    if (owner.getUUID().equals(API.owner.invoke(kit)) && ((boolean)API.wrecked.invoke(kit)
                            || candidate.getUUID().equals(rescued.get(owner.getUUID())))) {
                        ship = candidate;
                        best = distance;
                    }
                }
            }
            if (ship == null || !ship.isAlive() || drone.distanceToSqr(ship) > radius * radius
                    || cooldown.containsKey(ship.getUUID()) || (boolean)API.jumping.invoke(ship)) return;
            var kit = API.kit.invoke(ship);
            UUID id = owner.getUUID();
            if (!id.equals(API.owner.invoke(kit)) || (int)API.assembling.invoke(kit) > 0) return;
            boolean wreck = (boolean)API.wrecked.invoke(kit);
            if (wreck && (!rules.rescue() || net.enabled(id, StationNetwork.DISABLE_RESCUE))) return;
            float hp = (float)API.hull.invoke(ship), max = (float)API.max.invoke(null, ship);
            if (!wreck && !(max > hp)) {
                rescued.remove(id, ship.getUUID());
                return;
            }
            boolean free = !wreck && (max - hp) * 100 <= max * rules.freePercent();
            Payment pay = free ? null : find(level, drone, owner, net, ship, wreck);
            if (!free && pay == null) return;
            var op = UUID.randomUUID();
            cooldown.put(ship.getUUID(), now + rules.repairInterval());
            var unit = free ? ItemStack.EMPTY : pay.take();
            if (!free && unit.isEmpty()) return;
            boolean applied = false;
            try {
                if (wreck) API.repair.invoke(null, ship, owner, unit.copy());
                else API.setHull.invoke(ship, Math.min(max, hp + (free ? 1 : rules.repairPoints())));
            } finally {
                // Even a failed notification inside Unbound can occur after a successful hull change.
                applied = wreck ? !(boolean)API.wrecked.invoke(kit) : (float)API.hull.invoke(ship) > hp;
                if (wreck && applied) rescued.put(id, ship.getUUID());
                if (!applied && !free) pay.refund(unit);
                SilenceTurrets.LOGGER.info("Repair {} owner={} ship={} source={} item={} reserve={} wreck={} applied={}",
                        op, id, ship.getUUID(), free ? "free" : pay.source, unit, rules.reserve(), wreck, applied);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failed) {
            if (!warned) SilenceTurrets.LOGGER.warn("Unbound ship maintenance failed", failed);
            warned = true;
        }
    }

    private void repairAlly(ServerLevel level, CompanionDroneEntity drone, ServerPlayer owner,
                            StationNetwork net, int radius, long now) throws ReflectiveOperationException {
        var target = level.getEntitiesOfClass(CompanionDroneEntity.class, drone.getBoundingBox().inflate(radius),
                d -> d.needsFieldRepair() && owner.getUUID().equals(d.getOwnerUuid())
                        && !cooldown.containsKey(d.getUUID()) && d.distanceToSqr(drone) <= radius * radius)
                .stream().min(Comparator.comparingDouble(d -> d.getHealth() / d.getMaxHealth())).orElse(null);
        if (target == null) return;
        var vehicle = owner.getRootVehicle();
        Entity ship = API != null && API.ship.isInstance(vehicle) && vehicle.level() == level
                && drone.distanceToSqr(vehicle) <= radius * radius
                && owner.getUUID().equals(API.owner.invoke(API.kit.invoke(vehicle))) ? vehicle : null;
        var pay = find(level, drone, owner, net, ship, false);
        if (pay == null) return;
        var unit = pay.take();
        if (unit.isEmpty()) return;
        float before = target.getHealth();
        cooldown.put(target.getUUID(), now + net.rules().repairInterval());
        try {
            target.heal(net.rules().repairPoints());
        } finally {
            boolean applied = target.getHealth() > before;
            if (!applied) pay.refund(unit);
            SilenceTurrets.LOGGER.info("Repair {} owner={} drone={} source={} item={} reserve={} applied={}",
                    UUID.randomUUID(), owner.getUUID(), target.getUUID(), pay.source, unit, net.rules().reserve(), applied);
        }
    }

    record Store(Container inventory, int slots, String source, boolean convert) {}
    record Payment(Container inventory, int slot, ItemStack expected, String source) {
        ItemStack take() {
            if (!ItemStack.matches(expected, inventory.getItem(slot))) return ItemStack.EMPTY;
            var unit = inventory.removeItem(slot, 1);
            inventory.setChanged();
            return unit;
        }
        void refund(ItemStack unit) {
            var remaining = inventory.getItem(slot);
            if (remaining.isEmpty()) inventory.setItem(slot, unit);
            else remaining.grow(1);
            inventory.setChanged();
        }
    }

    private Payment find(ServerLevel level, CompanionDroneEntity drone, ServerPlayer owner, StationNetwork net,
                         Entity ship, boolean wreck) throws ReflectiveOperationException {
        UUID id = owner.getUUID();
        boolean convert = net.enabled(id, StationNetwork.CONVERT);
        var stores = new ArrayList<Store>();
        stores.add(new Store(drone.repairCargo(), drone.getCargoCapacity(), "medic", convert));
        int slots = ship == null ? 0 : (int)API.slots.invoke(null, API.form.invoke(ship));
        if (slots > 0) stores.add(new Store((Container)API.hold.invoke(null, ship), slots, "ship", convert));
        if (net.enabled(id, StationNetwork.BACKPACK) && owner.level() == level
                && owner.distanceToSqr(drone) <= Math.pow(net.rules().repairRadius(), 2))
            stores.add(new Store(owner.getInventory(), 36, "player", convert));
        var at = GlobalPos.of(level.dimension(), drone.blockPosition());
        for (var n : net.suppliers(level.getServer(), id, at))
            stores.add(new Store(n.stock, 1, "station " + n.at + " owner=" + n.owner,
                    convert && net.enabled(n.owner, StationNetwork.CONVERT)));
        return select(stores, wreck, net.rules().reserve());
    }

    static Payment select(List<Store> stores, boolean wreck, int reserve) throws ReflectiveOperationException {
        // Prefer finished supplies across all sources before converting any raw material.
        for (int pass = 0; pass < (wreck ? 1 : 2); pass++) {
            for (var store : stores) {
                if (pass == 1 && !store.convert) continue;
                Map<Item,Integer> counts = new HashMap<>();
                var inventory = store.inventory;
                for (int i = 0; i < Math.min(store.slots, inventory.getContainerSize()); i++) {
                    var stack = inventory.getItem(i);
                    if (stack.isEmpty()) continue;
                    boolean usable = wreck ? (boolean)API.raises.invoke(null, stack)
                            : pass == 0 ? stack.is(ModContent.REPAIR_SUPPLIES.get()) : stack.is(INPUTS);
                    if (usable && counts.merge(stack.getItem(), stack.getCount(), Integer::sum) > reserve)
                        return new Payment(inventory, i, stack.copy(), store.source);
                }
            }
        }
        return null;
    }
}
