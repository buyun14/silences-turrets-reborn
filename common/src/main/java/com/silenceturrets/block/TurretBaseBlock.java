package com.silenceturrets.block;

import com.silenceturrets.block.entity.TurretBaseBlockEntity;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import java.util.List;
import java.util.UUID;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Unified turret pedestal base block replacing 61 duplicate *dzBlock classes.
 * Breaking this block strictly disassembles ONLY the turret mounted on this exact BlockPos,
 * never disturbing adjacent turrets.
 */
public class TurretBaseBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 4.0, 15.0);

    public static final MapCodec<TurretBaseBlock> CODEC = simpleCodec(TurretBaseBlock::new);

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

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
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel && player.getMainHandItem().isEmpty()
                && serverLevel.getBlockEntity(pos) instanceof TurretBaseBlockEntity baseBe) {
            UUID boundUuid = baseBe.getMountedTurretUuid();
            if (boundUuid != null && serverLevel.getEntity(boundUuid) instanceof BaseTurretEntity turret
                    && turret.isAlive()
                    && com.silenceturrets.turret.data.TurretDefinitions.BEHAVIOR_CANDY.equals(turret.getDefinition().attackBehaviorId())
                    && turret.getHealth() > 2.0F) {
                // Authentic Candy Turret easter egg (CandydzYouJianProcedure): spend 1 HP to harvest a sweet snack!
                turret.setHealth(turret.getHealth() - 1.0F);
                turret.spawnAtLocation(new ItemStack(Items.COOKIE));
                serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5,
                        5, 0.25, 0.25, 0.25, 0.04);
                return InteractionResult.SUCCESS;
            }
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (level instanceof ServerLevel serverLevel && serverLevel.getBlockEntity(pos) instanceof TurretBaseBlockEntity baseBe) {
            UUID boundUuid = baseBe.getMountedTurretUuid();
            if (boundUuid != null && serverLevel.getEntity(boundUuid) instanceof BaseTurretEntity turret && turret.isAlive()) {
                return turret.getComparatorSignal();
            }
        }
        return 0;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel serverLevel) {
            disassembleMountedTurret(serverLevel, pos);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel) {
            disassembleMountedTurret(serverLevel, pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    private void disassembleMountedTurret(ServerLevel serverLevel, BlockPos pos) {
        // 1. Primary path: exact UUID bound in TurretBaseBlockEntity
        if (serverLevel.getBlockEntity(pos) instanceof TurretBaseBlockEntity baseBe) {
            UUID boundUuid = baseBe.getMountedTurretUuid();
            if (boundUuid != null) {
                Entity bound = serverLevel.getEntity(boundUuid);
                if (bound instanceof BaseTurretEntity turret && !turret.isRemoved()) {
                    turret.disassemble(serverLevel, false);
                    return;
                }
            }
        }

        // 2. Fallback for legacy/summoned turrets without UUID binding:
        //    strictly match entities whose center blockPosition / basePos equals this exact pos!
        AABB tightBox = new AABB(
                pos.getX() + 0.1, pos.getY(), pos.getZ() + 0.1,
                pos.getX() + 0.9, pos.getY() + 1.0, pos.getZ() + 0.9
        );
        List<BaseTurretEntity> candidates = serverLevel.getEntitiesOfClass(
                BaseTurretEntity.class,
                tightBox,
                turret -> !turret.isRemoved() && pos.equals(turret.getEffectiveBasePos())
        );
        for (BaseTurretEntity turret : candidates) {
            turret.disassemble(serverLevel, false);
        }
    }
}
