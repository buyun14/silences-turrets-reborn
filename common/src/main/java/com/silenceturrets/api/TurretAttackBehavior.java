package com.silenceturrets.api;

import com.silenceturrets.turret.entity.BaseTurretEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

/**
 * Strategy interface defining how a turret archetype executes an attack or support pulse.
 */
@FunctionalInterface
public interface TurretAttackBehavior {
    /**
     * @return true if the attack/pulse executed and should reset cooldown.
     */
    boolean perform(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats);
}
