package com.silenceturrets.block;

import com.silenceturrets.api.ITurretModule;
import com.silenceturrets.network.OpenTerminalPayload;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.util.TacticalNotice;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
 * Vending Machine workstation:
 * - Deposit Diamonds (6 coins), Gold Ingots (2 coins), or spare Chips (1 coin) for Turret Coins.
 * - Spend 4 Turret Coins to dispense a random Mechanical / Electric / Acid chip module.
 */
public class VendingMachineBlock extends Block {
    public VendingMachineBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        if (ModContent.COIN == null) return InteractionResult.PASS;

        // Exchange currency into coins (matching original Configuration1 values: diamond=6, gold=2, prop=1)
        int coinYield = 0;
        if (stack.is(Items.DIAMOND)) {
            coinYield = 6;
        } else if (stack.is(Items.GOLD_INGOT)) {
            coinYield = 2;
        } else if (stack.getItem() instanceof ITurretModule m && m.slotKind() == ITurretModule.SlotKind.CHIP) {
            coinYield = 1;
        }

        if (coinYield > 0) {
            if (level instanceof ServerLevel serverLevel) {
                if (!player.getAbilities().instabuild) stack.shrink(1);
                ItemStack coins = new ItemStack(ModContent.COIN.get(), coinYield);
                if (!player.getInventory().add(coins)) player.spawnAtLocation(serverLevel, coins);
                TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                        Component.translatable("message.silence_turrets.coins_gained", coinYield, coins.getHoverName()));
            }
            return InteractionResult.SUCCESS;
        }

        // Spend 4 Coins to roll a turret module
        if (stack.is(ModContent.COIN.get()) && (player.getAbilities().instabuild || stack.getCount() >= 4)) {
            if (level instanceof ServerLevel serverLevel) {
                if (!player.getAbilities().instabuild) stack.shrink(4);
                List<Supplier<Item>> pool = List.of(
                        ModContent.POWER_CHIP_1, ModContent.POWER_CHIP_2, ModContent.QUICK_LOADING_1,
                        ModContent.SPEED_FORCE_1, ModContent.FURY_CHIP_1, ModContent.TACTICAL_CHIP_1,
                        ModContent.MULTISHOT_1, ModContent.BURSTS_1, ModContent.STRAFING_1,
                        ModContent.RUBBER_BAND_1, ModContent.DRY_ICE_1, ModContent.EXPLOSIVES_1,
                        ModContent.ENERGY_SHIELD, ModContent.PIERCING_1, ModContent.LIGHTNING_CHAIN_1,
                        ModContent.OVERLOAD_1, ModContent.STRONG_ACIDITY_1,
                        ModContent.LARGE_FIREWORKS_1, ModContent.LARGE_FIREWORKS_2
                );
                Item rolled = pool.get(serverLevel.getRandom().nextInt(pool.size())).get();
                ItemStack reward = new ItemStack(rolled);
                if (!player.getInventory().add(reward)) player.spawnAtLocation(serverLevel, reward);
                TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                        Component.translatable("message.silence_turrets.dispensed_item", reward.getHoverName()));
            }
            return InteractionResult.SUCCESS;
        }

        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp) {
            OpenTerminalPayload.send(sp, OpenTerminalPayload.TAB_SHOP, pos);
        }
        return InteractionResult.SUCCESS;
    }
}
