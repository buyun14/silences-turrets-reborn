package com.silenceturrets.item;

import com.silenceturrets.api.TargetMode;
import com.silenceturrets.api.TurretFaction;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import com.silenceturrets.util.TacticalNotice;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * Core utility tools:
 * - GLOVES: Right-Click losslessly packs turret (preserving all 4 modules & settings);
 *   Shift+Right-Click applies saved tactical preset (if stored) or cycles TargetMode;
 *   Shift+Right-Click air clears stored preset.
 * - WELDING_TORCH: Heals turrets in-world or repairs a damaged turret placer held in offhand using ingots.
 * - HAMMER: Losslessly disassembles full-HP turrets.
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
                    TurretConfigPreset preset = ModContent.DATA_TURRET_PRESET != null
                            ? stack.get(ModContent.DATA_TURRET_PRESET.get())
                            : null;
                    if (preset != null) {
                        preset.applyTo(turret);
                        TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                                Component.translatable("message.silence_turrets.gloves_preset_applied",
                                        preset.modeEnum().displayName(), preset.priorityEnum().displayName()));
                        serverLevel.playSound(null, turret.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(),
                                SoundSource.PLAYERS, 0.75F, 1.35F);
                    } else {
                        TargetMode next = turret.getTargetMode().next();
                        turret.setTargetMode(next);
                        TacticalNotice.send(player, TacticalNotice.Kind.TACTICAL,
                                Component.translatable("message.silence_turrets.mode_changed", next.displayName()));
                    }
                } else {
                    turret.disassemble(serverLevel, false);
                    TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                            Component.translatable("message.silence_turrets.turret_packed"));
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
                        TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                                Component.translatable("message.silence_turrets.repaired_turret"));
                        yield InteractionResult.SUCCESS;
                    }
                    TacticalNotice.send(player, TacticalNotice.Kind.WARN,
                            Component.translatable("message.silence_turrets.need_repair_ingot",
                                    faction.repairIngot().getName(new ItemStack(faction.repairIngot()))));
                }
                yield InteractionResult.PASS;
            }
            case HAMMER -> {
                if (turret.getHealth() >= turret.getMaxHealth() - 0.1F) {
                    turret.disassemble(serverLevel, false);
                    TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                            Component.translatable("message.silence_turrets.turret_packed"));
                    yield InteractionResult.SUCCESS;
                }
                TacticalNotice.send(player, TacticalNotice.Kind.DENY,
                        Component.translatable("message.silence_turrets.hammer_requires_full_hp"));
                yield InteractionResult.FAIL;
            }
        };
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (kind == Kind.GLOVES && player.isShiftKeyDown() && ModContent.DATA_TURRET_PRESET != null) {
            if (stack.has(ModContent.DATA_TURRET_PRESET.get())) {
                if (!level.isClientSide()) {
                    stack.remove(ModContent.DATA_TURRET_PRESET.get());
                    TacticalNotice.send(player, TacticalNotice.Kind.HINT,
                            Component.translatable("message.silence_turrets.gloves_preset_cleared"));
                }
                return InteractionResult.SUCCESS;
            }
        }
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
                        TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                                Component.translatable("message.silence_turrets.repaired_turret"));
                    } else {
                        TacticalNotice.send(player, TacticalNotice.Kind.WARN,
                                Component.translatable("message.silence_turrets.need_repair_ingot",
                                        faction.repairIngot().getName(new ItemStack(faction.repairIngot()))));
                    }
                }
                return InteractionResult.SUCCESS;
            }
        }
        return super.use(level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        switch (kind) {
            case GLOVES -> {
                tooltip.accept(Component.translatable("tooltip.silence_turrets.tool.gloves.1").withStyle(ChatFormatting.AQUA));
                tooltip.accept(Component.translatable("tooltip.silence_turrets.tool.gloves.2").withStyle(ChatFormatting.GRAY));
                TurretConfigPreset preset = ModContent.DATA_TURRET_PRESET != null
                        ? stack.get(ModContent.DATA_TURRET_PRESET.get())
                        : null;
                if (preset != null) {
                    tooltip.accept(Component.translatable("tooltip.silence_turrets.tool.gloves.preset",
                            preset.modeEnum().displayName(), preset.priorityEnum().displayName())
                            .withStyle(ChatFormatting.GOLD));
                }
            }
            case WELDING_TORCH -> tooltip.accept(Component.translatable("tooltip.silence_turrets.tool.welding_torch").withStyle(ChatFormatting.AQUA));
            case HAMMER -> tooltip.accept(Component.translatable("tooltip.silence_turrets.tool.hammer").withStyle(ChatFormatting.AQUA));
        }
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
