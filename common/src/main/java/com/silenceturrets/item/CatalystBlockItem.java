package com.silenceturrets.item;

import com.silenceturrets.block.ProjectileCatalystBlock;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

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
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        String key = "tooltip.silence_turrets.catalyst." + kind.name().toLowerCase();
        tooltip.accept(Component.translatable(key).withStyle(switch (kind) {
            case BLAZE -> ChatFormatting.GOLD;
            case SOUL -> ChatFormatting.AQUA;
            case VOLT -> ChatFormatting.YELLOW;
            case FROST -> ChatFormatting.BLUE;
        }));
        tooltip.accept(Component.translatable("tooltip.silence_turrets.catalyst.hint").withStyle(ChatFormatting.GRAY));
    }
}
