package com.silenceturrets.neoforge;

import com.silenceturrets.drone.station.SignalStation;
import com.silenceturrets.drone.station.StationNetwork;
import com.silenceturrets.registry.ModContent;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.IEnergyStorage;

final class StationEnergy implements IEnergyStorage {
    private final SignalStation node;
    private final int capacity;

    private StationEnergy(SignalStation node, int capacity) {
        this.node = node;
        this.capacity = capacity;
    }

    static void register(RegisterCapabilitiesEvent event) {
        event.registerBlock(Capabilities.EnergyStorage.BLOCK, (world, pos, state, be, side) -> {
            if (!(world instanceof ServerLevel level)) return null;
            var net = StationNetwork.get(level.getServer());
            var node = net.at(level, pos);
            return node == null ? null : new StationEnergy(node, net.rules().capacity());
        }, ModContent.DRONE_STATION.get());
    }

    @Override public int getEnergyStored() { return node.energy(); }
    @Override public int getMaxEnergyStored() { return capacity; }
    @Override public boolean canReceive() { return true; }
    @Override public boolean canExtract() { return false; }
    @Override public int extractEnergy(int amount, boolean simulate) { return 0; }
    @Override public int receiveEnergy(int amount, boolean simulate) {
        int accepted = Math.max(0, Math.min(amount, capacity - node.energy()));
        if (!simulate && accepted > 0) node.energy(node.energy() + accepted);
        return accepted;
    }
}
