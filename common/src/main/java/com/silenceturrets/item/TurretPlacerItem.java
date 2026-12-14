package com.silenceturrets.item;

import com.silenceturrets.block.entity.TurretBaseBlockEntity;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.data.TurretDefinition;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
        if (!level.getBlockState(placePos).canBeReplaced()) {
            return InteractionResult.FAIL;
        }

        if (level instanceof ServerLevel serverLevel) {
            if (ModContent.TURRET_BASE_BLOCK != null) {
                serverLevel.setBlockAndUpdate(placePos, ModContent.TURRET_BASE_BLOCK.get().defaultBlockState());
            }
            BaseTurretEntity turret = new BaseTurretEntity(ModContent.TURRET_ENTITY.get(), serverLevel);
            turret.setDefinition(definition);
            turret.setBasePos(placePos);
            turret.setPos(placePos.getX() + 0.5, placePos.getY() + 0.25, placePos.getZ() + 0.5);

            // Restore HP proportional to remaining item durability
            turret.getStats();
            if (stack.isDamageableItem() && stack.getDamageValue() > 0) {
                float healthRatio = 1.0F - (stack.getDamageValue() / (float) stack.getMaxDamage());
                turret.setHealth(Math.max(1.0F, Mth.clamp(healthRatio, 0.05F, 1.0F) * turret.getMaxHealth()));
            } else {
                turret.setHealth(turret.getMaxHealth());
            }

            serverLevel.addFreshEntity(turret);
            if (serverLevel.getBlockEntity(placePos) instanceof TurretBaseBlockEntity baseBe) {
                baseBe.setMountedTurretUuid(turret.getUUID());
            }
            if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
