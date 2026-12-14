package com.silenceturrets.block;

import com.silenceturrets.block.entity.TurretBaseBlockEntity;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Unified turret pedestal base block replacing 61 duplicate *dzBlock classes.
 * Breaking this block cleanly disassembles the mounted turret above it without item loss.
 */
public class TurretBaseBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 4.0, 15.0);

    public TurretBaseBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TurretBaseBlockEntity(pos, state);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel serverLevel) {
            List<BaseTurretEntity> mounted = serverLevel.getEntitiesOfClass(
                    BaseTurretEntity.class,
                    new AABB(pos).inflate(0.5, 1.0, 0.5)
            );
            for (BaseTurretEntity turret : mounted) {
                turret.disassemble(serverLevel, false);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
}
