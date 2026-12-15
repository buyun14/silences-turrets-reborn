package com.silenceturrets.block.entity;

import net.minecraft.nbt.CompoundTag;

import com.silenceturrets.registry.ModContent;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Anchor BlockEntity for turret pedestals.
 * Stores the exact UUID of the mounted turret so breaking a pedestal only ever disassembles
 * its own turret and never affects adjacent pedestals.
 */
public class TurretBaseBlockEntity extends BlockEntity {
    @Nullable
    private UUID mountedTurretUuid;

    public TurretBaseBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.TURRET_BASE_BE.get(), pos, state);
    }

    @Nullable
    public UUID getMountedTurretUuid() {
        return mountedTurretUuid;
    }

    public void setMountedTurretUuid(@Nullable UUID uuid) {
        this.mountedTurretUuid = uuid;
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (mountedTurretUuid != null) {
            tag.putString("MountedTurretUuid", mountedTurretUuid.toString());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        String raw = tag.contains("MountedTurretUuid") ? tag.getString("MountedTurretUuid") : "";
        if (!raw.isEmpty()) {
            try {
                mountedTurretUuid = UUID.fromString(raw);
            } catch (IllegalArgumentException ignored) {
                mountedTurretUuid = null;
            }
        } else {
            mountedTurretUuid = null;
        }
    }
}
