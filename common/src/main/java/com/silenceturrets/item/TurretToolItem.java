package com.silenceturrets.item;

import com.silenceturrets.api.TargetMode;
import com.silenceturrets.api.TurretFaction;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Core utility tools:
 * - GLOVES: Sneak+Right-Click cycles turret TargetMode; Right-Click packs turret cleanly into inventory.
 * - WELDING_TORCH: Heals turrets in-world or repairs a damaged turret placer held in offhand using ingots.
 * - HAMMER: Disassembles full-HP turrets cleanly.
 */
public class TurretToolItem extends Item {
    public enum Kind {
        GLOVES,
        WELDING_TORCH,
        HAMMER
    }

    private final Kind kind;

    public TurretToolItem(Kind kind, Properties properties) {
        super(properties.stacksTo(1));
        this.kind = kind;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof BaseTurretEntity turret)) {
            return InteractionResult.PASS;
        }
        if (turret.getDefinition().hostile() && !player.getAbilities().instabuild) {
            return InteractionResult.PASS;
        }
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }

        return switch (kind) {
            case GLOVES -> {
                if (player.isShiftKeyDown()) {
                    TargetMode next = turret.getTargetMode().next();
                    turret.setTargetMode(next);
                    player.displayClientMessage(Component.translatable("message.silence_turrets.mode_changed", next.displayName()), true);
                } else {
                    turret.disassemble(serverLevel, false);
                }
                yield InteractionResult.SUCCESS;
            }
            case WELDING_TORCH -> {
                if (turret.getHealth() < turret.getMaxHealth()) {
                    TurretFaction faction = turret.getDefinition().faction();
                    ItemStack offhand = player.getOffhandItem();
                    if (player.getAbilities().instabuild || offhand.is(faction.repairIngot())) {
                        if (!player.getAbilities().instabuild) {
                            offhand.shrink(1);
                        }
                        turret.heal(faction.repairValue());
                        player.displayClientMessage(Component.translatable("message.silence_turrets.repaired_turret"), true);
                        yield InteractionResult.SUCCESS;
                    }
                    player.displayClientMessage(Component.translatable("message.silence_turrets.need_repair_ingot", faction.repairIngot().getName(new ItemStack(faction.repairIngot()))), true);
                }
                yield InteractionResult.PASS;
            }
            case HAMMER -> {
                if (turret.getHealth() >= turret.getMaxHealth() - 0.1F) {
                    turret.disassemble(serverLevel, false);
                    yield InteractionResult.SUCCESS;
                }
                player.displayClientMessage(Component.translatable("message.silence_turrets.hammer_requires_full_hp"), true);
                yield InteractionResult.FAIL;
            }
        };
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (kind == Kind.WELDING_TORCH && hand == InteractionHand.MAIN_HAND) {
            ItemStack offhand = player.getOffhandItem();
            if (offhand.getItem() instanceof TurretPlacerItem placer && offhand.isDamaged()) {
                if (!level.isClientSide()) {
                    TurretFaction faction = placer.getDefinition().faction();
                    int slot = findIngotSlot(player, faction.repairIngot());
                    if (player.getAbilities().instabuild || slot >= 0) {
                        if (!player.getAbilities().instabuild) {
                            player.getInventory().getItem(slot).shrink(1);
                        }
                        offhand.setDamageValue(Math.max(0, offhand.getDamageValue() - faction.repairValue()));
                        player.displayClientMessage(Component.translatable("message.silence_turrets.repaired_turret"), true);
                    }
                }
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
            }
        }
        return super.use(level, player, hand);
    }

    private int findIngotSlot(Player player, Item ingot) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(ingot)) {
                return i;
            }
        }
        return -1;
    }
}
