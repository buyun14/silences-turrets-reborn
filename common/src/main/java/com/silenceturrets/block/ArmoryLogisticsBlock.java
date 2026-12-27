package com.silenceturrets.block;

import com.mojang.serialization.MapCodec;
import com.silenceturrets.api.TurretFaction;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.block.entity.ArmoryLogisticsBlockEntity;
import com.silenceturrets.drone.item.CompanionDroneItem;
import com.silenceturrets.item.TurretPlacerItem;
import com.silenceturrets.item.TurretSubmarinePlacerItem;
import com.silenceturrets.network.OpenTerminalPayload;
import com.silenceturrets.network.WorkstationActionPayload;
import com.silenceturrets.progression.TurretTechSavedData;
import com.silenceturrets.util.TacticalNotice;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Unified Armory & Logistics Bench (MC 1.21.1 port).
 */
public class ArmoryLogisticsBlock extends BaseEntityBlock {
    public static final MapCodec<ArmoryLogisticsBlock> CODEC = simpleCodec(ArmoryLogisticsBlock::new);

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 15.0, 16.0);

    public ArmoryLogisticsBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ArmoryLogisticsBlockEntity(pos, state);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof ArmoryLogisticsBlockEntity be) {
                Containers.dropContents(level, pos, be);
            }
            super.onRemove(state, level, pos, newState, movedByPiston);
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        for (WorkstationActionPayload.CoreRule rule : WorkstationActionPayload.coreRules()) {
            if (rule.input() != null && stack.is(rule.input().get())) {
                if (level instanceof ServerLevel serverLevel) {
                    TurretTechSavedData tech = TurretTechSavedData.get(serverLevel);
                    if (!player.getAbilities().instabuild) {
                        if (countItem(player, rule.material()) < rule.materialCount()) {
                            TacticalNotice.send(player, TacticalNotice.Kind.DENY,
                                    Component.translatable("message.silence_turrets.core_upgrade_need_materials", rule.materialCount()));
                            return ItemInteractionResult.FAIL;
                        }
                        if (tech.killCount() < rule.killsRequired()) {
                            TacticalNotice.send(player, TacticalNotice.Kind.DENY,
                                    Component.translatable("message.silence_turrets.need_turret_kills", rule.killsRequired(), tech.killCount()));
                            return ItemInteractionResult.FAIL;
                        }
                        consumeItem(player, rule.material(), rule.materialCount());
                        tech.consumeKills(rule.killsRequired());
                        stack.shrink(1);
                    }
                    ItemStack upgraded = new ItemStack(rule.output().get());
                    if (!player.getInventory().add(upgraded)) {
                        player.spawnAtLocation(upgraded);
                    }
                    TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                            Component.translatable("message.silence_turrets.core_upgraded", upgraded.getHoverName()));
                    serverLevel.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.55F, 1.25F);
                }
                return ItemInteractionResult.SUCCESS;
            }
        }

        TurretFaction repairFaction = null;
        if (stack.isDamaged() && stack.getItem() instanceof TurretPlacerItem placer) {
            repairFaction = placer.getDefinition().faction();
        } else if (stack.isDamaged() && (stack.getItem() instanceof TurretSubmarinePlacerItem
                || stack.getItem() instanceof CompanionDroneItem)) {
            repairFaction = TurretFaction.DRIVING;
        }
        if (repairFaction != null) {
            if (level instanceof ServerLevel serverLevel) {
                Item repairMat = repairFaction.repairIngot();
                if (stack.getItem() instanceof CompanionDroneItem && countItem(player, ModContent.REPAIR_SUPPLIES.get()) > 0)
                    repairMat = ModContent.REPAIR_SUPPLIES.get();
                if (!player.getAbilities().instabuild && countItem(player, repairMat) < 1) {
                    TacticalNotice.send(player, TacticalNotice.Kind.WARN,
                            Component.translatable("message.silence_turrets.need_repair_ingot",
                                    new ItemStack(repairMat).getHoverName()));
                    return ItemInteractionResult.FAIL;
                }
                if (!player.getAbilities().instabuild) {
                    consumeItem(player, repairMat, 1);
                }
                stack.setDamageValue(Math.max(0, stack.getDamageValue() - repairFaction.repairValue()));
                TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                        Component.translatable("message.silence_turrets.repaired_turret"));
                serverLevel.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.55F, 1.35F);
            }
            return ItemInteractionResult.SUCCESS;
        }

        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer sp) {
            if (player.isShiftKeyDown() && serverLevel.getBlockEntity(pos) instanceof ArmoryLogisticsBlockEntity be) {
                int harvested = ArmoryLogisticsBlockEntity.harvestNearbyTurrets(serverLevel, pos, be, sp);
                int drained = be.drainAllToPlayer(serverLevel, sp);
                int total = drained + (harvested > 0 && drained == 0 ? harvested : 0);
                if (total > 0) {
                    TacticalNotice.send(sp, TacticalNotice.Kind.DONE,
                            Component.translatable("message.silence_turrets.logistics_collected", total));
                } else {
                    TacticalNotice.send(sp, TacticalNotice.Kind.HINT,
                            Component.translatable("message.silence_turrets.logistics_empty"));
                }
                return InteractionResult.SUCCESS;
            }
            OpenTerminalPayload.send(sp, OpenTerminalPayload.TAB_CORE, pos);
        }
        return InteractionResult.SUCCESS;
    }

    private static int countItem(Player player, Item item) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(item)) total += s.getCount();
        }
        return total;
    }

    private static void consumeItem(Player player, Item item, int count) {
        int remaining = count;
        for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(item)) {
                int take = Math.min(remaining, s.getCount());
                s.shrink(take);
                remaining -= take;
            }
        }
    }
}
