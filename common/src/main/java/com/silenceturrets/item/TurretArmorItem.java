package com.silenceturrets.item;

import com.silenceturrets.api.ITurretArmor;
import com.silenceturrets.api.TurretStatsBuilder;
import java.util.function.Consumer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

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
}
