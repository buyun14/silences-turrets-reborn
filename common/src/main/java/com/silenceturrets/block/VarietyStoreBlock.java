package com.silenceturrets.block;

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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Variety Store workstation: trades Nether Wart Sauce (x4) for Nether/Soul specialty modules.
 */
public class VarietyStoreBlock extends Block {
    public VarietyStoreBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        if (ModContent.NETHER_WART_SAUCE != null && stack.is(ModContent.NETHER_WART_SAUCE.get())
                && (player.getAbilities().instabuild || stack.getCount() >= 4)) {
            if (level instanceof ServerLevel serverLevel) {
                if (!player.getAbilities().instabuild) stack.shrink(4);
                List<Supplier<Item>> pool = List.of(
                        ModContent.SOUL_CONTAINER_1,
                        ModContent.BLOOD_MAGIC_1,
                        ModContent.PLAGUE_CHIP_1,
                        ModContent.FURY_CHIP_1,
                        ModContent.CRYO_PRISM
                );
                Item rolled = pool.get(serverLevel.getRandom().nextInt(pool.size())).get();
                ItemStack reward = new ItemStack(rolled);
                if (!player.getInventory().add(reward)) player.spawnAtLocation(serverLevel, reward);
                TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                        Component.translatable("message.silence_turrets.purchased_item", reward.getHoverName()));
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
