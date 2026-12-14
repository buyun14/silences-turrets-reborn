package com.silenceturrets.block.entity;

import com.silenceturrets.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Minimal anchor BlockEntity for turret pedestals; extensible for future FE energy / hopper automation.
 */
public class TurretBaseBlockEntity extends BlockEntity {
    public TurretBaseBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.TURRET_BASE_BE.get(), pos, state);
    }
}
