package com.silenceturrets.turret.entity;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;

/** Shared environmental immunity for turrets and their mobile machines. */
public abstract class MechanicalMob extends PathfinderMob {
    protected MechanicalMob(EntityType<? extends MechanicalMob> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public void setAirSupply(int supply) {
        // Vacuum mechanics can drain air even outside water.
        super.setAirSupply(getMaxAirSupply());
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public void setTicksFrozen(int ticks) {
        // Some effects apply frozen ticks directly without checking canFreeze().
        super.setTicksFrozen(0);
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    protected static boolean isHostile(Entity attacker) {
        return attacker instanceof BaseTurretEntity turret ? turret.getDefinition().hostile() : attacker instanceof Enemy;
    }

    // Check the actual hit, never the last attacker credited for an environmental death.
    protected static boolean isCombatHit(DamageSource source) {
        Entity attacker = source.getEntity();
        Entity direct = source.getDirectEntity();
        return attacker != null && (direct == attacker || direct instanceof Projectile);
    }

    protected static boolean isHostileHit(DamageSource source) {
        return isCombatHit(source) && isHostile(source.getEntity());
    }
}
