package com.silenceturrets.block.entity;

import com.silenceturrets.registry.ModContent;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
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
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (mountedTurretUuid != null) {
            output.putString("MountedTurretUuid", mountedTurretUuid.toString());
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        String raw = input.getStringOr("MountedTurretUuid", "");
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
