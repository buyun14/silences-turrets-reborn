package com.silenceturrets.block;

import com.silenceturrets.network.OpenTerminalPayload;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.util.TacticalNotice;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
 * Laboratory workstation (fixing original "Laborartory" typo):
 * Upgrades standard Iron/Diamond Turret Armor into specialized Thorn, Slime, or Netherite Armor.
 */
public class LaboratoryBlock extends Block {
    public LaboratoryBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack offhand = player.getOffhandItem();
        if (ModContent.IRON_ARMOR_1 != null && stack.is(ModContent.IRON_ARMOR_1.get())) {
            if (offhand.is(Items.DIAMOND) && (player.getAbilities().instabuild || offhand.getCount() >= 2)) {
                return craftArmor(level, player, stack, offhand, 2, new ItemStack(ModContent.THORN_ARMOR_1.get()));
            }
            if (offhand.is(Items.SLIME_BALL) && (player.getAbilities().instabuild || offhand.getCount() >= 8)) {
                return craftArmor(level, player, stack, offhand, 8, new ItemStack(ModContent.SLIME_ARMOR_1.get()));
            }
        }
        if (ModContent.DIAMOND_ARMOR_1 != null && stack.is(ModContent.DIAMOND_ARMOR_1.get())
                && offhand.is(Items.NETHERITE_INGOT)) {
            return craftArmor(level, player, stack, offhand, 1, new ItemStack(ModContent.NETHERITE_ARMOR_1.get()));
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    private InteractionResult craftArmor(Level level, Player player, ItemStack main, ItemStack offhand, int offCost, ItemStack result) {
        if (level instanceof ServerLevel serverLevel) {
            if (!player.getAbilities().instabuild) {
                main.shrink(1);
                offhand.shrink(offCost);
            }
            if (!player.getInventory().add(result)) {
                player.spawnAtLocation(serverLevel, result);
            }
            TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                    Component.translatable("message.silence_turrets.synthesized_item", result.getHoverName()));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp) {
            OpenTerminalPayload.send(sp, OpenTerminalPayload.TAB_LABORATORY, pos);
        }
        return InteractionResult.SUCCESS;
    }
}
