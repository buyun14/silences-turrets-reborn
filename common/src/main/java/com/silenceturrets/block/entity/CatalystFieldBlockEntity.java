package com.silenceturrets.block.entity;

import com.silenceturrets.block.CatalystFieldManager;
import com.silenceturrets.block.ProjectileCatalystBlock;
import com.silenceturrets.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Lightweight BlockEntity anchoring each Elemental Catalyst Pillar in CatalystFieldManager
 * for both server-side 3D Dome/Curtain projectile intersection and client-side holographic rendering.
 */
public class CatalystFieldBlockEntity extends BlockEntity {
    private int tickCounter = 0;

    public CatalystFieldBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.CATALYST_FIELD_BE.get(), pos, state);
    }

    public ProjectileCatalystBlock.Kind getKind() {
        if (getBlockState().getBlock() instanceof ProjectileCatalystBlock block) {
            return block.kind();
        }
        return ProjectileCatalystBlock.Kind.BLAZE;
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        CatalystFieldManager.register(level, this.worldPosition, getKind());
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        if (this.level != null) {
            CatalystFieldManager.register(this.level, this.worldPosition, getKind());
        }
    }

    @Override
    public void setRemoved() {
        if (this.level != null) {
            CatalystFieldManager.unregister(this.level, this.worldPosition);
        }
        super.setRemoved();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CatalystFieldBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        be.tickCounter++;
        if (be.tickCounter % 20 == 0) {
            CatalystFieldManager.tickFieldDisruption(serverLevel, pos, be.getKind());
        }
    }
}
