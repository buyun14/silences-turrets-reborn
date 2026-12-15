package com.silenceturrets.item;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

/**
 * BlockItem for Defense Raid Beacon with live wave-trial instructions.
 */
public class DefenseRaidBeaconBlockItem extends BlockItem {
    public DefenseRaidBeaconBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        tooltip.accept(Component.translatable("tooltip.silence_turrets.raid_beacon.1").withStyle(ChatFormatting.GOLD));
        tooltip.accept(Component.translatable("tooltip.silence_turrets.raid_beacon.2").withStyle(ChatFormatting.AQUA));
    }
}
