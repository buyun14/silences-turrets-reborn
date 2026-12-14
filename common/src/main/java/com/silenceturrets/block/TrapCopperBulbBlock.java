package com.silenceturrets.block;

import com.silenceturrets.block.entity.TrapCopperBulbBlockEntity;
import com.silenceturrets.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Disguised Copper Bulb Trap: fires bolts at hostiles within 12.5 blocks unless disabled by redstone.
 */
public class TrapCopperBulbBlock extends BaseEntityBlock {
    public TrapCopperBulbBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TrapCopperBulbBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModContent.TRAP_COPPER_BULB_BE.get(), TrapCopperBulbBlockEntity::serverTick);
    }
}
