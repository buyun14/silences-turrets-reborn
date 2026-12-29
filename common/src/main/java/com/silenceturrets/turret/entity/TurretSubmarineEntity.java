package com.silenceturrets.turret.entity;

import com.silenceturrets.progression.TurretTechSavedData;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.combat.ProjectileStyle;
import com.silenceturrets.config.TurretConfig;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Rideable underwater defensive submarine (modernized QianTEntity).
 * Grants the pilot Water Breathing & Night Vision underwater, responsive 3D submerged propulsion,
 * and automatic underwater electro-torpedo defense against nearby aquatic hostiles.
 */
public class TurretSubmarineEntity extends MechanicalMob {
    private static final EntityDataAccessor<Float> SPEED =
            SynchedEntityData.defineId(TurretSubmarineEntity.class, EntityDataSerializers.FLOAT);
    private int cooldown;
    private boolean boost;
    private double lift;
    private float shaft, shaftStep;

    public float propellerAngle(float partialTick) {
        return shaft + shaftStep * partialTick;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SPEED, 0.52F);
    }

    // The controlling client simulates vanilla ridden movement. Combat stays server-side.
    public void setHelm(boolean up, boolean down, boolean boost) {
        this.boost = boost;
        lift = up == down ? 0 : up ? (boost ? 1.0 : 0.62) : -0.62;
    }

    public TurretSubmarineEntity(EntityType<? extends TurretSubmarineEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setNoGravity(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 50.0)
                .add(Attributes.ARMOR, 22.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.35);
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().isEmpty() && passenger instanceof Player;
    }

    @Override
    @Nullable
    public LivingEntity getControllingPassenger() {
        Entity first = this.getFirstPassenger();
        return first instanceof Player player ? player : null;
    }

    @Override
    protected void tickRidden(Player pilot, Vec3 travelVector) {
        super.tickRidden(pilot, travelVector);
        this.setYRot(pilot.getYRot());
        this.yRotO = this.getYRot();
        this.setXRot(Mth.clamp(pilot.getXRot() * 0.5F, -45.0F, 45.0F));
        this.setYHeadRot(this.getYRot());
        this.yBodyRot = this.getYRot();
    }

    @Override
    protected Vec3 getRiddenInput(Player pilot, Vec3 travelVector) {
        if (!isInWater()) return Vec3.ZERO;
        double forward = pilot.zza;
        double strafe = pilot.xxa * 0.7;
        double length = Math.max(1, Math.hypot(strafe, forward));
        return new Vec3(strafe / length, lift, forward * (forward < 0 ? 0.55 : 1.0) / length);
    }

    @Override
    public void travel(Vec3 travelVector) {
        setNoGravity(isInWater());
        if (!isInWater() || !isAlive()) {
            super.travel(travelVector);
            return;
        }
        // A level course is independent of weapon elevation. Brake vertically on release.
        Vec3 desired = getControllingPassenger() == null ? Vec3.ZERO : travelVector;
        double speed = entityData.get(SPEED);
        Vec3 thrust = desired.yRot(-getYRot() * Mth.DEG_TO_RAD)
                .scale(speed * (boost ? 1.32 : 1.0));
        Vec3 v = getDeltaMovement();
        double y = desired.y == 0 ? 0 : Mth.lerp(0.35, v.y, desired.y * speed);
        if (y > 0 && !level().getFluidState(blockPosition().above()).is(net.minecraft.tags.FluidTags.WATER)) {
            y = Math.min(y, Math.max(0, blockPosition().getY() + 0.75 - getY()));
        }
        Vec3 velocity = new Vec3(Mth.lerp(0.24, v.x, thrust.x), y, Mth.lerp(0.24, v.z, thrust.z));
        setDeltaMovement(velocity.lengthSqr() < 0.00001 ? Vec3.ZERO : velocity);
        move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            shaft = (shaft + shaftStep) % Mth.TWO_PI;
            shaftStep = isInWater() ? 0.06F + (float) Math.min(1.3, getDeltaMovement().length() * 2) : 0;
        }
        if (!(this.level() instanceof ServerLevel serverLevel) || !this.isAlive()) {
            return;
        }

        // Life support for submerged pilot
        if (getControllingPassenger() instanceof Player pilot && (this.isInWater() || pilot.isInWater())) {
            if (this.tickCount % 20 == 0) {
                pilot.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 80, 0, true, false));
                pilot.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false));
            }
            if (this.tickCount % 4 == 0) {
                serverLevel.sendParticles(ParticleTypes.BUBBLE, this.getX() + Math.sin(Math.toRadians(getYRot())), this.getY() + 0.25, this.getZ() - Math.cos(Math.toRadians(getYRot())), 2, 0.3, 0.2, 0.3, 0.02);
            }
        }

        entityData.set(SPEED, (float) TurretConfig.submarine.speed());
        if (cooldown > 0) cooldown--;
        if (cooldown == 0 && isInWater()) defend(serverLevel);
    }

    private boolean clear(Vec3 from, Vec3 to) {
        return level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
                .getType() == HitResult.Type.MISS;
    }

    private boolean hostile(LivingEntity target) {
        return target.isAlive() && target.isInWater() && !isAlliedTo(target)
                && (target instanceof Enemy || target instanceof BaseTurretEntity turret
                && (turret.getDefinition().hostile() || turret.getDefinition().trainingDummy()));
    }

    private void defend(ServerLevel level) {
        // Stagger empty scans across boats and never scan during reload.
        cooldown = 10 - Math.floorMod(tickCount + getId(), 10);
        TurretTechSavedData tech = TurretTechSavedData.get(level);
        TurretConfig.Submarine tuning = TurretConfig.submarine;
        double range = tuning.range() + tech.rangeBonus();
        double best = range * range;
        LivingEntity target = null;
        LivingEntity pilot = getControllingPassenger();
        Vec3 center = getBoundingBox().getCenter();
        for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range), this::hostile)) {
            double distance = distanceToSqr(candidate);
            if (distance > best || (pilot != null && pilot.isAlliedTo(candidate))) continue;
            if (!clear(center, candidate.getBoundingBox().getCenter())) continue;
            best = distance;
            target = candidate;
        }
        if (target == null) return;

        Vec3 aim = target.getBoundingBox().getCenter();
        Vec3 below = center.add(0, -1.5, 0);
        // Retain the original drop launch only when both legs of the path are clear.
        boolean drop = best > 9 && clear(center, below) && clear(below, aim)
                && level.getFluidState(net.minecraft.core.BlockPos.containing(below)).is(net.minecraft.tags.FluidTags.WATER);
        Vec3 direction = aim.subtract(center).normalize();
        Vec3 muzzle = center.add(drop ? new Vec3(0, -0.5, 0) : direction.scale(Math.min(0.55, center.distanceTo(aim) * 0.5)));
        TurretProjectileEntity torpedo = new TurretProjectileEntity(ModContent.TURRET_PROJECTILE.get(), level);
        torpedo.setOwner(this);
        torpedo.setPos(muzzle.x, muzzle.y, muzzle.z);
        torpedo.setStyle(ProjectileStyle.TORPEDO);
        torpedo.setNoGravity(true);
        double damage = 6 * tuning.damage() * tech.damageMultiplier() * TurretConfig.globalDamageMultiplier();
        torpedo.configure((float) damage, 1, 0, 0, 0, 0, 0, 0, 0, 0);
        torpedo.setFireworkBurst(1.5);
        torpedo.setHoming(drop ? 10 : 1, 3, 8, 0.72, 0, target);
        torpedo.setMaxLifeTicks(90);
        torpedo.setDeltaMovement(drop ? new Vec3(0, -0.10, 0) : direction.scale(0.72));
        if (!level.addFreshEntity(torpedo)) return;
        double rate = Math.max(0.25, tech.attackSpeedMultiplier() * TurretConfig.globalAttackSpeedMultiplier());
        cooldown = Math.max(10, (int) Math.round(40 * tuning.reload() / rate));
        level.sendParticles(ParticleTypes.BUBBLE, muzzle.x, muzzle.y, muzzle.z, 7, 0.15, 0.12, 0.15, 0.05);
        if (!TurretConfig.muteTurretSounds()) {
            level.playSound(null, blockPosition(), SoundEvents.TRIDENT_THROW.value(), getSoundSource(), 0.65F, 1.15F);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(this.level() instanceof ServerLevel level)) return super.hurt(source, amount);
        if (!source.is(DamageTypes.GENERIC_KILL) && !isHostileHit(source)) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player.isShiftKeyDown()) {
            if (isVehicle()) return InteractionResult.FAIL;
            if (this.level() instanceof ServerLevel serverLevel) {
                packToItem(serverLevel, false);
            }
            return InteractionResult.SUCCESS;
        }
        if (!this.level().isClientSide && canAddPassenger(player)) {
            player.startRiding(this);
            player.displayClientMessage(Component.translatable("message.silence_turrets.submarine_boarded"), true);
        }
        return InteractionResult.SUCCESS;
    }

    public void packToItem(ServerLevel level, boolean destroyed) {
        if (ModContent.SUBMARINE_PLACER != null) {
            ItemStack placer = new ItemStack(ModContent.SUBMARINE_PLACER.get());
            if (placer.isDamageableItem()) {
                if (destroyed) {
                    placer.setDamageValue(placer.getMaxDamage() - 1);
                } else {
                    float missingRatio = 1.0F - Mth.clamp(this.getHealth() / Math.max(1.0F, this.getMaxHealth()), 0.0F, 1.0F);
                    placer.setDamageValue(Math.min(placer.getMaxDamage() - 1, Math.round(placer.getMaxDamage() * missingRatio)));
                }
            }
            this.spawnAtLocation(placer);
        }
        this.discard();
    }

    @Override
    public void die(DamageSource source) {
        if (this.level() instanceof ServerLevel serverLevel && !this.isRemoved()) {
            packToItem(serverLevel, true);
            return;
        }
        super.die(source);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("entity.silence_turrets.submarine");
    }
}
