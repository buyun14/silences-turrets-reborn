package com.silenceturrets.item;

import org.jetbrains.annotations.Nullable;

import net.minecraft.world.level.Level;
import com.silenceturrets.block.ProjectileCatalystBlock;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * BlockItem for Elemental Catalyst Pillars with live pass-through mechanics tooltips.
 */
public class CatalystBlockItem extends BlockItem {
    private final ProjectileCatalystBlock.Kind kind;

    public CatalystBlockItem(ProjectileCatalystBlock block, Properties properties) {
        super(block, properties);
        this.kind = block.kind();
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        String key = "tooltip.silence_turrets.catalyst." + kind.name().toLowerCase();
        tooltip.add(Component.translatable(key).withStyle(switch (kind) {
            case BLAZE -> ChatFormatting.GOLD;
            case SOUL -> ChatFormatting.AQUA;
            case VOLT -> ChatFormatting.YELLOW;
            case FROST -> ChatFormatting.BLUE;
        }));
        tooltip.add(Component.translatable("tooltip.silence_turrets.catalyst.hint").withStyle(ChatFormatting.GRAY));
    }
}
