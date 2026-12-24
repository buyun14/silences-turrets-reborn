package com.silenceturrets.neoforge;

import com.silenceturrets.drone.station.SignalStation;
import com.silenceturrets.drone.station.StationNetwork;
import com.silenceturrets.registry.ModContent;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** All faces share the same buffer. Rollback restores the amount before insertion. */
final class StationEnergy extends SnapshotJournal<Integer> implements EnergyHandler {
    private final SignalStation node;
    private final int capacity;

    private StationEnergy(SignalStation node, int capacity) {
        this.node = node;
        this.capacity = capacity;
    }

    static void register(RegisterCapabilitiesEvent event) {
        event.registerBlock(Capabilities.Energy.BLOCK, (world, pos, state, be, side) -> {
            if (!(world instanceof ServerLevel level)) return null;
            var net = StationNetwork.get(level.getServer());
            var node = net.at(level, pos);
            return node == null ? null : new StationEnergy(node, net.rules().capacity());
        }, ModContent.DRONE_STATION.get());
    }

    @Override protected Integer createSnapshot() { return node.energy(); }
    @Override protected void revertToSnapshot(Integer value) { node.energy(value); }
    @Override public long getAmountAsLong() { return node.energy(); }
    @Override public long getCapacityAsLong() { return capacity; }
    @Override public int extract(int amount, TransactionContext tx) { return 0; }
    @Override public int insert(int amount, TransactionContext tx) {
        int accepted = Math.max(0, Math.min(amount, capacity - node.energy()));
        if (accepted > 0) {
            updateSnapshots(tx);
            node.energy(node.energy() + accepted);
        }
        return accepted;
    }
}
