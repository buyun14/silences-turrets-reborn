package com.silenceturrets.api;

import com.silenceturrets.turret.entity.BaseTurretEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

/**
 * Interface for turret armors equipped in slot 2, replacing the MCreator enchanted-helmet hack.
 */
public interface ITurretArmor {
    double protectionPercent();

    boolean supportsSocketedModule();

    void applyModifiers(ItemStack stack, TurretStatsBuilder builder);

    default void onTurretDamaged(ServerLevel level, BaseTurretEntity turret, ItemStack stack, DamageSource source, Entity attacker, float amount) {
    }

    default void onTurretTick(ServerLevel level, BaseTurretEntity turret, ItemStack stack) {
    }
}
