package com.silenceturrets.turret.entity;

import com.silenceturrets.registry.ModContent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

/**
 * Unified turret projectile replacing 67 duplicate MCreator arrow classes.
 * Carries damage, knockback, pierce, elemental/status effects, and explosive ratio cleanly.
 */
public class TurretProjectileEntity extends AbstractArrow {
    private float turretDamage = 4.0F;
    private int turretKnockback = 0;
    private int pierceRemaining = 0;
    private float explosiveRatio = 0.0F;
    private int fireSeconds = 0;
    private int dryIceLevel = 0;
    private int frailtyPercent = 0;
    private int acidStacks = 0;
    private int paralysisTicks = 0;
    private double lifesteal = 0.0;
    private int maxLifeTicks = 120;

    public TurretProjectileEntity(EntityType<? extends TurretProjectileEntity> type, Level level) {
        super(type, level);
        this.pickup = Pickup.DISALLOWED;
    }

    public static TurretProjectileEntity create(ServerLevel level, BaseTurretEntity shooter,
                                                double x, double y, double z) {
        TurretProjectileEntity proj = new TurretProjectileEntity(ModContent.TURRET_PROJECTILE.get(), level);
        proj.setOwner(shooter);
        proj.setPos(x, y, z);
        proj.setBaseDamage(0.0);
        return proj;
    }

    public TurretProjectileEntity configure(float damage, int knockback, int pierce,
                                            float explosiveRatio, int fireSeconds,
                                            int dryIceLevel, int frailtyPercent,
                                            int acidStacks, int paralysisTicks, double lifesteal) {
        this.turretDamage = damage;
        this.turretKnockback = knockback;
        this.pierceRemaining = Math.max(0, pierce);
        this.explosiveRatio = explosiveRatio;
        this.fireSeconds = fireSeconds;
        this.dryIceLevel = dryIceLevel;
        this.frailtyPercent = frailtyPercent;
        this.acidStacks = acidStacks;
        this.paralysisTicks = paralysisTicks;
        this.lifesteal = lifesteal;
        return this;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && this.tickCount > maxLifeTicks) {
            this.discard();
        }
    }

    private boolean isShooterHostile() {
        return this.getOwner() instanceof BaseTurretEntity turret && turret.getDefinition().hostile();
    }

    private boolean canDamageTarget(Entity target) {
        if (target == this.getOwner()) {
            return false;
        }
        boolean hostileShooter = isShooterHostile();
        if (hostileShooter) {
            if (target instanceof BaseTurretEntity other && other.getDefinition().hostile()) {
                return false;
            }
            return target instanceof LivingEntity;
        }
        // Friendly shooter (friendly turret or submarine)
        if (target instanceof Player || target instanceof TurretSubmarineEntity) {
            return false;
        }
        if (target instanceof BaseTurretEntity other) {
            return other.getDefinition().hostile() || other.getDefinition().trainingDummy();
        }
        return target instanceof LivingEntity;
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        if (!canDamageTarget(target)) {
            return false;
        }
        return super.canHitEntity(target);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        Entity hit = result.getEntity();
        Entity owner = this.getOwner();
        if (!(hit instanceof LivingEntity living) || !canDamageTarget(hit)) {
            this.discard();
            return;
        }

        // Apply hit damage cleanly
        boolean damaged = living.hurtServer(serverLevel, serverLevel.damageSources().arrow(this, owner != null ? owner : this), turretDamage);

        if (damaged) {
            if (turretKnockback > 0) {
                var dir = this.getDeltaMovement().multiply(1.0, 0.0, 1.0).normalize();
                if (dir.lengthSqr() > 1.0E-4) {
                    living.push(dir.x * turretKnockback * 0.4, 0.15, dir.z * turretKnockback * 0.4);
                }
            }
            if (fireSeconds > 0) {
                living.igniteForSeconds(fireSeconds);
            }
            if (dryIceLevel > 0) {
                living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, Math.min(3, dryIceLevel - 1)));
            }
            if (frailtyPercent > 0 && ModContent.FRAILTY != null) {
                living.addEffect(new MobEffectInstance(ModContent.FRAILTY, 80, frailtyPercent - 1));
            }
            if (acidStacks > 0 && ModContent.ACID_ETCHING != null) {
                MobEffectInstance existing = living.getEffect(ModContent.ACID_ETCHING);
                int nextAmp = existing != null ? Math.min(40, existing.getAmplifier() + acidStacks) : (acidStacks - 1);
                living.addEffect(new MobEffectInstance(ModContent.ACID_ETCHING, 120, nextAmp));
            }
            if (paralysisTicks > 0 && ModContent.PARALYSIS != null) {
                living.addEffect(new MobEffectInstance(ModContent.PARALYSIS, paralysisTicks, 0));
            }
            if (explosiveRatio > 0.0F) {
                float splashDmg = turretDamage * explosiveRatio;
                var area = living.getBoundingBox().inflate(2.5);
                for (LivingEntity nearby : serverLevel.getEntitiesOfClass(LivingEntity.class, area)) {
                    if (nearby != living && canDamageTarget(nearby)) {
                        nearby.hurtServer(serverLevel, serverLevel.damageSources().explosion(this, owner), splashDmg);
                    }
                }
            }
            if (owner instanceof BaseTurretEntity turret) {
                if (lifesteal > 0.0 && turret.isAlive()) {
                    turret.heal((float) lifesteal);
                }
                turret.notifyTargetHit(serverLevel, living, turretDamage);
                if (!living.isAlive()) {
                    turret.onTurretKill(serverLevel, living);
                }
            }
        }

        if (this.pierceRemaining > 0) {
            this.pierceRemaining--;
        } else {
            this.discard();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!this.level().isClientSide()) {
            this.discard();
        }
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(Items.ARROW);
    }
}
