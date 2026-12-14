package com.silenceturrets.block;

import com.silenceturrets.progression.TurretTechSavedData;
import com.silenceturrets.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Core Upgrade Table MVP workstation:
 * Right-click with Driving Core Lv1 (and 4 Iron Ingots in inventory) to upgrade to Driving Core Lv2.
 * Right-click empty-handed to inspect global turret kill count & tech levels.
 */
public class CoreUpgradeTableBlock extends Block {
    public CoreUpgradeTableBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        if (ModContent.DRIVING_CORE_1 != null && stack.is(ModContent.DRIVING_CORE_1.get())) {
            if (level instanceof ServerLevel serverLevel) {
                int ironCount = countItem(player, Items.IRON_INGOT);
                if (!player.getAbilities().instabuild && ironCount < 4) {
                    player.sendOverlayMessage(Component.translatable("message.silence_turrets.core_upgrade_need_materials", 4));
                    return InteractionResult.FAIL;
                }
                if (!player.getAbilities().instabuild) {
                    consumeItem(player, Items.IRON_INGOT, 4);
                    stack.shrink(1);
                }
                ItemStack upgraded = new ItemStack(ModContent.DRIVING_CORE_2.get());
                if (!player.getInventory().add(upgraded)) {
                    player.spawnAtLocation(serverLevel, upgraded);
                }
                player.sendOverlayMessage(Component.translatable("message.silence_turrets.core_upgraded", upgraded.getHoverName()));
            }
            return InteractionResult.SUCCESS;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel) {
            TurretTechSavedData tech = TurretTechSavedData.get(serverLevel);
            player.sendSystemMessage(Component.translatable(
                    "message.silence_turrets.tech_summary",
                    tech.killCount(),
                    100 + tech.damageBonusPercent(),
                    100 + tech.speedBonusPercent(),
                    (int) tech.healthBonus(),
                    String.format("%.2f", tech.healPerSecond()),
                    tech.rangeBonus()
            ));
        }
        return InteractionResult.SUCCESS;
    }

    private static int countItem(Player player, net.minecraft.world.item.Item item) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(item)) {
                total += s.getCount();
            }
        }
        return total;
    }

    private static void consumeItem(Player player, net.minecraft.world.item.Item item, int count) {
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
