package com.silenceturrets.api;

import com.silenceturrets.turret.entity.BaseTurretEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Interface for turret modules (counters, chips, props, and armor sub-parts).
 */
public interface ITurretModule {
    enum SlotKind {
        COUNTER,
        CHIP
    }

    SlotKind slotKind();

    void applyModifiers(ItemStack stack, TurretStatsBuilder builder);

    default void onTurretTick(ServerLevel level, BaseTurretEntity turret, ItemStack stack) {
    }

    default void onTargetHit(ServerLevel level, BaseTurretEntity turret, LivingEntity target, ItemStack stack, double dealtDamage) {
    }
}
