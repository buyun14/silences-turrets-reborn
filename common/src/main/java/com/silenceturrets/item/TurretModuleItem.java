package com.silenceturrets.item;

import com.silenceturrets.api.ITurretModule;
import com.silenceturrets.api.TurretStatsBuilder;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Composable turret chip / counter item implementing ITurretModule.
 */
public class TurretModuleItem extends Item implements ITurretModule {
    private final SlotKind slotKind;
    private final Consumer<TurretStatsBuilder> modifier;
    private final boolean rechargeableShield;

    public TurretModuleItem(SlotKind slotKind, Consumer<TurretStatsBuilder> modifier, boolean rechargeableShield, Properties properties) {
        super(rechargeableShield ? properties.stacksTo(1).durability(60) : properties.stacksTo(16));
        this.slotKind = slotKind;
        this.modifier = modifier;
        this.rechargeableShield = rechargeableShield;
    }

    @Override
    public SlotKind slotKind() {
        return slotKind;
    }

    @Override
    public void applyModifiers(ItemStack stack, TurretStatsBuilder builder) {
        modifier.accept(builder);
    }

    @Override
    public void onTurretTick(ServerLevel level, BaseTurretEntity turret, ItemStack stack) {
        if (rechargeableShield && stack.isDamageableItem() && stack.getDamageValue() > 0 && turret.tickCount % 40 == 0) {
            stack.setDamageValue(Math.max(0, stack.getDamageValue() - 1));
        }
    }
}
