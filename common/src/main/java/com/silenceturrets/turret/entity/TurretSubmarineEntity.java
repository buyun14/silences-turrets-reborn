package com.silenceturrets.turret.entity;

import net.minecraft.nbt.CompoundTag;

import com.silenceturrets.progression.TurretTechSavedData;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.combat.ProjectileStyle;
import java.util.Comparator;
import java.util.List;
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
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Rideable underwater defensive submarine (modernized QianTEntity).
 * Grants the pilot Water Breathing & Night Vision underwater, responsive 3D submerged propulsion,
 * and automatic underwater electro-torpedo defense against nearby aquatic hostiles.
 */
public class TurretSubmarineEntity extends PathfinderMob {
    private int torpedoCooldown = 0;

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
        float strafe = pilot.xxa * 0.6F;
        float forward = pilot.zza;
        if (forward < 0.0F) {
            forward *= 0.5F;
        }
        double vertical = 0.0;
        if (this.isInWater()) {
            // Pitch-directed vertical dive/climb when moving forward underwater
            if (Math.abs(forward) > 0.05F) {
                vertical = -Math.sin(Math.toRadians(pilot.getXRot())) * forward * 0.45;
            }
        }
        return new Vec3(strafe, vertical, forward);
    }

    @Override
    public void travel(Vec3 travelVector) {
        LivingEntity pilot = getControllingPassenger();
        if (pilot instanceof Player && this.isAlive()) {
            if (this.isInWater()) {
                this.setNoGravity(true);
                Vec3 move = new Vec3(travelVector.x, travelVector.y, travelVector.z);
                float yawRad = this.getYRot() * ((float) Math.PI / 180.0F);
                double sin = Mth.sin(yawRad);
                double cos = Mth.cos(yawRad);
                double vx = (move.x * cos - move.z * sin) * 0.52;
                double vz = (move.z * cos + move.x * sin) * 0.52;
                double vy = Mth.clamp(move.y * 0.55, -0.35, 0.35);
                this.setDeltaMovement(this.getDeltaMovement().scale(0.65).add(vx * 0.35, vy * 0.45, vz * 0.35));
                this.move(net.minecraft.world.entity.MoverType.SELF, this.getDeltaMovement());
                return;
            }
            this.setNoGravity(false);
        } else {
            this.setNoGravity(this.isInWater());
            if (this.isInWater()) {
                this.setDeltaMovement(this.getDeltaMovement().scale(0.82));
            }
        }
        super.travel(travelVector);
    }

    @Override
    public void tick() {
        super.tick();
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
                serverLevel.sendParticles(ParticleTypes.BUBBLE, this.getX(), this.getY() + 0.4, this.getZ(), 2, 0.3, 0.2, 0.3, 0.02);
            }
        }

        // Autonomous underwater two-stage drop-and-home torpedo defense (authentic QianTEntity)
        if (torpedoCooldown > 0) {
            torpedoCooldown--;
            return;
        }
        if (this.isInWater()) {
            fireUnderwaterDefense(serverLevel);
        }
    }

    private void fireUnderwaterDefense(ServerLevel level) {
        TurretTechSavedData tech = TurretTechSavedData.get(level);
        double range = 18.0 + tech.rangeBonus();
        AABB box = this.getBoundingBox().inflate(range);
        List<LivingEntity> hostiles = level.getEntitiesOfClass(LivingEntity.class, box, e ->
                e.isAlive() && e != this && (e instanceof Enemy
                        || (e instanceof BaseTurretEntity t && (t.getDefinition().hostile() || t.getDefinition().trainingDummy()))));
        if (hostiles.isEmpty()) {
            torpedoCooldown = 10;
            return;
        }
        LivingEntity target = hostiles.stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if (target == null) {
            return;
        }

        double damage = 6.0 * tech.damageMultiplier() * com.silenceturrets.config.TurretConfig.globalDamageMultiplier();
        Vec3 belly = new Vec3(this.getX(), this.getY() - 0.05, this.getZ());

        // Authentic two-stage launch: drop downward from belly for 10 ticks, then ignite homing guidance + 1.5-block blast!
        TurretProjectileEntity torpedo = new TurretProjectileEntity(ModContent.TURRET_PROJECTILE.get(), level);
        torpedo.setOwner(this);
        torpedo.setPos(belly.x, belly.y, belly.z);
        torpedo.setStyle(ProjectileStyle.TORPEDO);
        torpedo.setNoGravity(true);
        torpedo.configure((float) damage, 1, 0, 0.0F, 0, 0, 0, 0, 0, 0.0);
        torpedo.setFireworkBurst(1.5);
        torpedo.setHoming(10, 3, 6, 0.72, 10.0, target);
        torpedo.setMaxLifeTicks(90);
        torpedo.setDeltaMovement(0.0, -0.10, 0.0);
        level.addFreshEntity(torpedo);

        level.sendParticles(ParticleTypes.BUBBLE_POP, belly.x, belly.y, belly.z, 8, 0.25, 0.2, 0.25, 0.05);
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.TRIDENT_THROW.value(),
                this.getSoundSource(), 0.7F, 1.15F);
        double speedMult = Math.max(0.25, tech.attackSpeedMultiplier()
                * com.silenceturrets.config.TurretConfig.globalAttackSpeedMultiplier());
        torpedoCooldown = Math.max(10, (int) Math.round(40.0 / speedMult));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(this.level() instanceof ServerLevel level)) {
            return super.hurt(source, amount);
        }
        if (source.is(DamageTypes.DROWN) || source.is(DamageTypes.FALL) || source.is(DamageTypes.IN_WALL)) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player.isShiftKeyDown()) {
            if (this.level() instanceof ServerLevel serverLevel) {
                packToItem(serverLevel, false);
            }
            return InteractionResult.SUCCESS;
        }
        if (!this.level().isClientSide() && canAddPassenger(player)) {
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
