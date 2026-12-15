package com.silenceturrets.block;

import com.silenceturrets.raid.DefenseRaidManager;
import com.silenceturrets.registry.ModContent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Phase 4 Defense Raid Beacon Block:
 * Feed any Driving / Acid / Nether Core (Lv1-4) to launch a 5-10 wave crater-free Tower Defense trial!
 * Empty-hand right-click checks wave status; Shift + empty-hand right-click safely cancels an active trial.
 */
public class DefenseRaidBeaconBlock extends Block {
    public DefenseRaidBeaconBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        int tier = resolveCoreTier(stack);
        if (tier <= 0) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return ItemInteractionResult.SUCCESS;
        }
        DefenseRaidManager mgr = DefenseRaidManager.get(serverLevel);
        if (mgr.isActive()) {
            player.displayClientMessage(Component.translatable("message.silence_turrets.raid_already_active",
                    mgr.getCurrentWave(), mgr.getTotalWaves(), mgr.getAliveCount()).withStyle(ChatFormatting.YELLOW), true);
            return ItemInteractionResult.FAIL;
        }
        if (mgr.startRaid(serverLevel, pos, tier, player)) {
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            return ItemInteractionResult.SUCCESS;
        }
        return ItemInteractionResult.FAIL;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }
        DefenseRaidManager mgr = DefenseRaidManager.get(serverLevel);
        if (mgr.isActive()) {
            if (player.isShiftKeyDown()) {
                mgr.stopRaid(serverLevel, true);
            } else {
                player.displayClientMessage(Component.translatable("message.silence_turrets.raid_status",
                        mgr.getTier(), mgr.getCurrentWave(), mgr.getTotalWaves(), mgr.getAliveCount())
                        .withStyle(ChatFormatting.AQUA), true);
            }
        } else {
            player.displayClientMessage(Component.translatable("message.silence_turrets.raid_insert_core")
                    .withStyle(ChatFormatting.GOLD), true);
        }
        return InteractionResult.SUCCESS;
    }

    private static int resolveCoreTier(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        if ((ModContent.DRIVING_CORE_1 != null && stack.is(ModContent.DRIVING_CORE_1.get()))
                || (ModContent.ACID_CORE_1 != null && stack.is(ModContent.ACID_CORE_1.get()))
                || (ModContent.NETHER_CORE_1 != null && stack.is(ModContent.NETHER_CORE_1.get()))) {
            return 1;
        }
        if ((ModContent.DRIVING_CORE_2 != null && stack.is(ModContent.DRIVING_CORE_2.get()))
                || (ModContent.ACID_CORE_2 != null && stack.is(ModContent.ACID_CORE_2.get()))
                || (ModContent.NETHER_CORE_2 != null && stack.is(ModContent.NETHER_CORE_2.get()))) {
            return 2;
        }
        if ((ModContent.DRIVING_CORE_3 != null && stack.is(ModContent.DRIVING_CORE_3.get()))
                || (ModContent.ACID_CORE_3 != null && stack.is(ModContent.ACID_CORE_3.get()))
                || (ModContent.NETHER_CORE_3 != null && stack.is(ModContent.NETHER_CORE_3.get()))) {
            return 3;
        }
        if ((ModContent.DRIVING_CORE_4 != null && stack.is(ModContent.DRIVING_CORE_4.get()))
                || (ModContent.NETHER_CORE_4 != null && stack.is(ModContent.NETHER_CORE_4.get()))) {
            return 4;
        }
        return 0;
    }
}
