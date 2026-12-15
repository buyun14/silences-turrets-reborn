package com.silenceturrets.item;

import com.silenceturrets.block.TacticalTrapBlock;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * BlockItem for Tactical Landmine & Spring Trap Pad with live tooltips.
 */
public class TacticalTrapBlockItem extends BlockItem {
    private final TacticalTrapBlock.Kind kind;

    public TacticalTrapBlockItem(TacticalTrapBlock block, Properties properties) {
        super(block, properties);
        this.kind = block.kind();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        boolean mine = kind == TacticalTrapBlock.Kind.LANDMINE;
        tooltip.accept(Component.translatable(mine
                ? "tooltip.silence_turrets.trap.landmine"
                : "tooltip.silence_turrets.trap.spring_pad")
                .withStyle(mine ? ChatFormatting.RED : ChatFormatting.AQUA));
    }
}
