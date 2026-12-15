package com.silenceturrets.item;

import com.silenceturrets.block.entity.TurretBaseBlockEntity;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.data.TurretDefinition;
import com.silenceturrets.turret.data.TurretDefinitions;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Deployable turret placer item with durability representing remaining turret health.
 * At damage == maxDamage - 1, the turret is broken and must be repaired at a Maintenance Station or with a Welding Torch.
 */
public class TurretPlacerItem extends Item {
    private final TurretDefinition definition;

    public TurretPlacerItem(TurretDefinition definition, Properties properties) {
        super(properties.stacksTo(1).durability(100));
        this.definition = definition;
    }

    public TurretDefinition getDefinition() {
        return definition;
    }

    public boolean isBroken(ItemStack stack) {
        return stack.isDamageableItem() && stack.getDamageValue() >= stack.getMaxDamage() - 1;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        TurretDefinition live = TurretDefinitions.getOrDefault(definition.id());
        if (isBroken(stack)) {
            tooltip.accept(Component.translatable("tooltip.silence_turrets.broken_tag").withStyle(ChatFormatting.RED));
        }
        String factionKey = "tooltip.silence_turrets.faction." + live.faction().getSerializedName();
        tooltip.accept(Component.translatable(factionKey)
                .append(Component.literal(" · T" + live.tier()))
                .withStyle(ChatFormatting.GOLD));

        if (live.trainingDummy()) {
            tooltip.accept(Component.translatable("tooltip.silence_turrets.behavior.test_robot").withStyle(ChatFormatting.AQUA));
            return;
        }
        String statsLine;
        if (live.supportPylon() && live.healTransferBase() > 0.0) {
            statsLine = String.format("HP: %.0f | ARM: %.0f | Pool: %.0f (x%.1f) | R: %.0f",
                    live.baseHealth(), live.baseArmor(), live.healTransferBase(), live.healTransferMultiplier(), live.baseRange());
        } else if (live.maxDamage() > live.baseDamage()) {
            statsLine = String.format("HP: %.0f | ARM: %.0f | DMG: %.1f-%.1f | R: %.0f",
                    live.baseHealth(), live.baseArmor(), live.baseDamage(), live.maxDamage(), live.baseRange());
        } else if (live.baseDamage() > 0.0) {
            double rate = 20.0 / Math.max(1, live.baseCooldownTicks());
            statsLine = String.format("HP: %.0f | ARM: %.0f | DMG: %.1f (%.1f/s) | R: %.0f",
                    live.baseHealth(), live.baseArmor(), live.baseDamage(), rate, live.baseRange());
        } else {
            statsLine = String.format("HP: %.0f | ARM: %.0f | R: %.0f",
                    live.baseHealth(), live.baseArmor(), live.baseRange());
        }
        tooltip.accept(Component.literal(statsLine).withStyle(ChatFormatting.AQUA));

        String behaviorKey = "tooltip.silence_turrets.behavior." + live.attackBehaviorId().getPath();
        tooltip.accept(Component.translatable(behaviorKey).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        ItemStack stack = context.getItemInHand();

        if (isBroken(stack)) {
            if (context.getPlayer() != null && !level.isClientSide()) {
                context.getPlayer().sendOverlayMessage(Component.translatable("message.silence_turrets.turret_broken"));
            }
            return InteractionResult.FAIL;
        }

        BlockPos placePos = context.getClickedPos().relative(context.getClickedFace());
        boolean isMonument3x3 = TurretDefinitions.BEHAVIOR_EAGLE_ARTILLERY.equals(definition.attackBehaviorId());
        if (isMonument3x3) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos cell = placePos.offset(dx, 0, dz);
                    if (!level.getBlockState(cell).canBeReplaced()
                            || level.getBlockState(cell.below()).getCollisionShape(level, cell.below()).isEmpty()) {
                        if (context.getPlayer() != null && !level.isClientSide()) {
                            context.getPlayer().sendOverlayMessage(Component.translatable("message.silence_turrets.eagle_needs_3x3"));
                        }
                        return InteractionResult.FAIL;
                    }
                }
            }
        } else if (!level.getBlockState(placePos).canBeReplaced()) {
            return InteractionResult.FAIL;
        }

        if (level instanceof ServerLevel serverLevel) {
            if (ModContent.TURRET_BASE_BLOCK != null) {
                if (isMonument3x3) {
                    for (int dx = -1; dx <= 1; dx++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            serverLevel.setBlockAndUpdate(placePos.offset(dx, 0, dz),
                                    ModContent.TURRET_BASE_BLOCK.get().defaultBlockState());
                        }
                    }
                } else {
                    serverLevel.setBlockAndUpdate(placePos, ModContent.TURRET_BASE_BLOCK.get().defaultBlockState());
                }
            }
            BaseTurretEntity turret = new BaseTurretEntity(ModContent.TURRET_ENTITY.get(), serverLevel);
            turret.setDefinition(definition);
            turret.setBasePos(placePos);
            turret.setPos(placePos.getX() + 0.5, placePos.getY() + 0.25, placePos.getZ() + 0.5);
            if (isMonument3x3) {
                // Orient sculpted Eagle Head outward away from the placing player!
                float facingYaw = context.getHorizontalDirection().toYRot();
                turret.setYRot(facingYaw);
                turret.setYHeadRot(facingYaw);
                turret.yBodyRot = facingYaw;
            }

            // Restore HP proportional to remaining item durability
            turret.getStats();
            if (stack.isDamageableItem() && stack.getDamageValue() > 0) {
                float healthRatio = 1.0F - (stack.getDamageValue() / (float) stack.getMaxDamage());
                turret.setHealth(Math.max(1.0F, Mth.clamp(healthRatio, 0.05F, 1.0F) * turret.getMaxHealth()));
            } else {
                turret.setHealth(turret.getMaxHealth());
            }

            serverLevel.addFreshEntity(turret);
            if (isMonument3x3) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (serverLevel.getBlockEntity(placePos.offset(dx, 0, dz)) instanceof TurretBaseBlockEntity baseBe) {
                            baseBe.setMountedTurretUuid(turret.getUUID());
                        }
                    }
                }
            } else if (serverLevel.getBlockEntity(placePos) instanceof TurretBaseBlockEntity baseBe) {
                baseBe.setMountedTurretUuid(turret.getUUID());
            }
            if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
