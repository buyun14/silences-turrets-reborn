package com.silenceturrets.forge;

import com.silenceturrets.drone.station.StationBlock;
import com.silenceturrets.drone.station.StationNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;

import java.util.function.Supplier;

/** Forge 1.20 exposes block capabilities through a block entity. StationNetwork owns all persisted energy. */
final class EnergyStationBlock extends StationBlock implements EntityBlock {
    static Supplier<BlockEntityType<Port>> type;

    EnergyStationBlock(Properties properties) { super(properties); }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Port(pos, state);
    }

    static final class Port extends BlockEntity implements IEnergyStorage {
        private LazyOptional<IEnergyStorage> energy = LazyOptional.of(() -> this);

        Port(BlockPos pos, BlockState state) {
            super(EnergyStationBlock.type.get(), pos, state);
        }

        @Override public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
            if (cap == ForgeCapabilities.ENERGY && !isRemoved()) return energy.cast();
            return super.getCapability(cap, side);
        }

        @Override public void invalidateCaps() {
            super.invalidateCaps();
            energy.invalidate();
        }

        @Override public void reviveCaps() {
            super.reviveCaps();
            energy = LazyOptional.of(() -> this);
        }

        @Override public int receiveEnergy(int amount, boolean simulate) {
            if (isRemoved() || !(level instanceof ServerLevel world)) return 0;
            var net = StationNetwork.get(world.getServer());
            var node = net.at(world, worldPosition);
            if (node == null) return 0;
            int accepted = Math.max(0, Math.min(amount, net.rules().capacity() - node.energy()));
            if (!simulate && accepted > 0) node.energy(node.energy() + accepted);
            return accepted;
        }

        @Override public int getEnergyStored() {
            if (!(level instanceof ServerLevel world)) return 0;
            var node = StationNetwork.get(world.getServer()).at(world, worldPosition);
            return node == null ? 0 : node.energy();
        }

        @Override public int getMaxEnergyStored() {
            return level instanceof ServerLevel world ? StationNetwork.get(world.getServer()).rules().capacity() : 0;
        }

        @Override public boolean canReceive() { return true; }
        @Override public boolean canExtract() { return false; }
        @Override public int extractEnergy(int amount, boolean simulate) { return 0; }
    }
}
