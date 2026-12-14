package com.silenceturrets.item;

import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.entity.TurretSubmarineEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Deploys the rideable underwater defensive submarine.
 */
public class TurretSubmarinePlacerItem extends Item {
    public TurretSubmarinePlacerItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }
        if (ModContent.SUBMARINE_ENTITY == null) {
            return InteractionResult.FAIL;
        }
        BlockPos targetPos = context.getClickedPos().relative(context.getClickedFace());
        TurretSubmarineEntity sub = new TurretSubmarineEntity(ModContent.SUBMARINE_ENTITY.get(), serverLevel);
        sub.setPos(targetPos.getX() + 0.5, targetPos.getY() + 0.1, targetPos.getZ() + 0.5);
        if (context.getPlayer() != null) {
            sub.setYRot(context.getPlayer().getYRot());
        }
        serverLevel.addFreshEntity(sub);
        serverLevel.playSound(null, targetPos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 1.0F, 0.85F);

        ItemStack stack = context.getItemInHand();
        if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResult.CONSUME;
    }
}
