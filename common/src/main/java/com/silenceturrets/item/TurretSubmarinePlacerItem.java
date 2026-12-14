package com.silenceturrets.item;

import com.silenceturrets.progression.TurretTechSavedData;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.entity.TurretSubmarineEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Deploys the rideable underwater defensive submarine while preserving remaining HP via item durability.
 */
public class TurretSubmarinePlacerItem extends Item {
    public TurretSubmarinePlacerItem(Properties properties) {
        super(properties.stacksTo(1).durability(100));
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
        // Apply health tech and restore saved durability ratio
        TurretTechSavedData tech = TurretTechSavedData.get(serverLevel);
        AttributeInstance maxHp = sub.getAttribute(Attributes.MAX_HEALTH);
        if (maxHp != null) {
            double scaledMax = (50.0 + tech.healthBonus()) * com.silenceturrets.config.TurretConfig.globalHealthMultiplier();
            maxHp.setBaseValue(Math.max(10.0, scaledMax));
        }
        ItemStack stack = context.getItemInHand();
        float healthRatio = 1.0F;
        if (stack.isDamageableItem() && stack.getDamageValue() > 0) {
            healthRatio = Mth.clamp(1.0F - (float) stack.getDamageValue() / stack.getMaxDamage(), 0.05F, 1.0F);
        }
        sub.setHealth(Math.max(1.0F, sub.getMaxHealth() * healthRatio));

        serverLevel.addFreshEntity(sub);
        serverLevel.playSound(null, targetPos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 1.0F, 0.85F);

        if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResult.CONSUME;
    }
}
