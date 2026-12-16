package com.silenceturrets.block;

import com.silenceturrets.progression.TurretTechSavedData;
import com.silenceturrets.registry.ModContent;
import java.util.List;
import java.util.function.Supplier;
import com.silenceturrets.network.OpenTerminalPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Core Upgrade Table supporting all 8 tier upgrades across Driving, Acid, and Nether core lines
 * using exact material & global turret kill-count requirements.
 */
public class CoreUpgradeTableBlock extends Block {
    private record UpgradeRule(Supplier<Item> input, Supplier<Item> output, Item material, int materialCount, int killsRequired) {
    }

    public CoreUpgradeTableBlock(Properties properties) {
        super(properties);
    }

    private static List<UpgradeRule> rules() {
        return List.of(
                new UpgradeRule(ModContent.DRIVING_CORE_1, ModContent.DRIVING_CORE_2, Items.IRON_INGOT, 4, 0),
                new UpgradeRule(ModContent.DRIVING_CORE_2, ModContent.DRIVING_CORE_3, Items.IRON_INGOT, 8, 10),
                new UpgradeRule(ModContent.DRIVING_CORE_3, ModContent.DRIVING_CORE_4, Items.IRON_INGOT, 12, 8),
                new UpgradeRule(ModContent.ACID_CORE_1, ModContent.ACID_CORE_2, Items.COPPER_INGOT, 16, 8),
                new UpgradeRule(ModContent.ACID_CORE_2, ModContent.ACID_CORE_3, Items.COPPER_INGOT, 32, 10),
                new UpgradeRule(ModContent.NETHER_CORE_1, ModContent.NETHER_CORE_2, Items.GOLD_INGOT, 8, 4),
                new UpgradeRule(ModContent.NETHER_CORE_2, ModContent.NETHER_CORE_3, Items.GOLD_INGOT, 12, 6),
                new UpgradeRule(ModContent.NETHER_CORE_3, ModContent.NETHER_CORE_4, Items.GOLD_INGOT, 16, 10)
        );
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.getItemInHand(hand).isEmpty()) {
            if (player instanceof ServerPlayer sp) {
                OpenTerminalPayload.send(sp, OpenTerminalPayload.TAB_CORE, pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty()) {
            return useEmptyHand(state, level, pos, player, hit);
        }
        for (UpgradeRule rule : rules()) {
            if (rule.input() != null && stack.is(rule.input().get())) {
                if (level instanceof ServerLevel serverLevel) {
                    TurretTechSavedData tech = TurretTechSavedData.get(serverLevel);
                    if (!player.getAbilities().instabuild) {
                        if (countItem(player, rule.material()) < rule.materialCount()) {
                            player.displayClientMessage(Component.translatable("message.silence_turrets.core_upgrade_need_materials", rule.materialCount()), true);
                            return InteractionResult.FAIL;
                        }
                        if (tech.killCount() < rule.killsRequired()) {
                            player.displayClientMessage(Component.literal("Requires " + rule.killsRequired() + " turret kills (current: " + tech.killCount() + ")"), true);
                            return InteractionResult.FAIL;
                        }
                        consumeItem(player, rule.material(), rule.materialCount());
                        tech.consumeKills(rule.killsRequired());
                        stack.shrink(1);
                    }
                    ItemStack upgraded = new ItemStack(rule.output().get());
                    if (!player.getInventory().add(upgraded)) {
                        player.spawnAtLocation(upgraded);
                    }
                    player.displayClientMessage(Component.translatable("message.silence_turrets.core_upgraded", upgraded.getHoverName()), true);
                }
                return InteractionResult.SUCCESS;
            }
        }
        return super.use(state, level, pos, player, hand, hit);
    }

    private InteractionResult useEmptyHand(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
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
