package com.silenceturrets.item;

import com.silenceturrets.progression.TurretTechSavedData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Consumable global tech upgrade item (Damage +4%, Speed +3%, Health +4, Heal +0.1/s, Range +1).
 */
public class TechUpgradeItem extends Item {
    public enum Stat {
        DAMAGE,
        SPEED,
        HEALTH,
        HEAL,
        RANGE
    }

    private final Stat stat;

    public TechUpgradeItem(Stat stat, Properties properties) {
        super(properties);
        this.stat = stat;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel serverLevel) {
            TurretTechSavedData tech = TurretTechSavedData.get(serverLevel);
            boolean applied = switch (stat) {
                case DAMAGE -> tech.upgradeDamage(4);
                case SPEED -> tech.upgradeSpeed(3);
                case HEALTH -> tech.upgradeHealth(1);
                case HEAL -> tech.upgradeHeal(10);
                case RANGE -> tech.upgradeRange(1);
            };
            if (!applied) {
                player.displayClientMessage(Component.translatable("message.silence_turrets.tech_maxed"), true);
                return InteractionResultHolder.fail(stack);
            }
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            player.displayClientMessage(Component.translatable("message.silence_turrets.tech_upgraded", stack.getHoverName()), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
