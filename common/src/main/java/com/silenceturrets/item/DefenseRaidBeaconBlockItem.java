package com.silenceturrets.item;

import org.jetbrains.annotations.Nullable;

import net.minecraft.world.level.Level;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/**
 * BlockItem for Defense Raid Beacon with live wave-trial instructions.
 */
public class DefenseRaidBeaconBlockItem extends BlockItem {
    public DefenseRaidBeaconBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.silence_turrets.raid_beacon.1").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.silence_turrets.raid_beacon.2").withStyle(ChatFormatting.AQUA));
    }
}
