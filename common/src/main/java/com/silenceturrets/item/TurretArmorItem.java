package com.silenceturrets.item;

import com.silenceturrets.api.ITurretArmor;
import com.silenceturrets.api.TurretStatsBuilder;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * Turret armor equipped in Slot 2. Replaces MCreator's Protection-enchanted helmet workaround.
 */
public class TurretArmorItem extends Item implements ITurretArmor {
    private final double protectionPercent;
    private final boolean supportsSocket;
    private final Consumer<TurretStatsBuilder> extraModifiers;

    public TurretArmorItem(double protectionPercent, boolean supportsSocket,
                           Consumer<TurretStatsBuilder> extraModifiers, Properties properties) {
        super(properties.stacksTo(1));
        this.protectionPercent = protectionPercent;
        this.supportsSocket = supportsSocket;
        this.extraModifiers = extraModifiers;
    }

    @Override
    public double protectionPercent() {
        return protectionPercent;
    }

    @Override
    public boolean supportsSocketedModule() {
        return supportsSocket;
    }

    @Override
    public void applyModifiers(ItemStack stack, TurretStatsBuilder builder) {
        builder.protectionPercent += protectionPercent;
        extraModifiers.accept(builder);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        TurretStatsBuilder probe = new TurretStatsBuilder();
        applyModifiers(stack, probe);
        tooltip.accept(Component.translatable("tooltip.silence_turrets.slot.armor").withStyle(ChatFormatting.YELLOW));
        for (String line : TurretModuleItem.describeModifiers(probe)) {
            tooltip.accept(Component.literal(line).withStyle(ChatFormatting.AQUA));
        }
    }
}
