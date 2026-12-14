package com.silenceturrets.turret.entity;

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
                .add(Attributes.MAX_HEALTH, 80.0)
                .add(Attributes.ARMOR, 16.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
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

        // Autonomous underwater electro-torpedo defense
        if (torpedoCooldown > 0) {
            torpedoCooldown--;
            return;
        }
        if (this.isInWater() || getControllingPassenger() != null) {
            fireUnderwaterDefense(serverLevel);
        }
    }

    private void fireUnderwaterDefense(ServerLevel level) {
        AABB box = this.getBoundingBox().inflate(20.0);
        List<LivingEntity> hostiles = level.getEntitiesOfClass(LivingEntity.class, box, e ->
                e.isAlive() && e != this && (e instanceof Enemy
                        || (e instanceof BaseTurretEntity t && t.getDefinition().hostile())));
        if (hostiles.isEmpty()) {
            torpedoCooldown = 10;
            return;
        }
        LivingEntity target = hostiles.stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if (target == null) {
            return;
        }

        TurretTechSavedData tech = TurretTechSavedData.get(level);
        double damage = 10.0 * tech.damageMultiplier();
        Vec3 from = this.getEyePosition();
        Vec3 to = target.getBoundingBox().getCenter();
        Vec3 dir = to.subtract(from).normalize();

        TurretProjectileEntity torpedo = new TurretProjectileEntity(ModContent.TURRET_PROJECTILE.get(), level);
        torpedo.setOwner(this);
        torpedo.setPos(from.x, from.y, from.z);
        torpedo.setStyle(ProjectileStyle.TORPEDO);
        torpedo.setNoGravity(true);
        torpedo.configure((float) damage, 1, 0, 0.25F, 0, 0, 0, 0, 20, 0.0);
        torpedo.shoot(dir.x, dir.y, dir.z, 2.8F, 1.0F);
        level.addFreshEntity(torpedo);

        level.sendParticles(ParticleTypes.BUBBLE_POP, from.x, from.y, from.z, 6, 0.2, 0.2, 0.2, 0.05);
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.TRIDENT_THROW.value(),
                this.getSoundSource(), 0.7F, 1.2F);
        torpedoCooldown = 22;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypes.DROWN) || source.is(DamageTypes.FALL) || source.is(DamageTypes.IN_WALL)) {
            return false;
        }
        return super.hurtServer(level, source, amount);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player.isShiftKeyDown()) {
            if (this.level() instanceof ServerLevel serverLevel) {
                packToItem(serverLevel);
            }
            return InteractionResult.SUCCESS;
        }
        if (!this.level().isClientSide() && canAddPassenger(player)) {
            player.startRiding(this);
            player.sendOverlayMessage(Component.translatable("message.silence_turrets.submarine_boarded"));
        }
        return InteractionResult.SUCCESS;
    }

    public void packToItem(ServerLevel level) {
        if (ModContent.SUBMARINE_PLACER != null) {
            this.spawnAtLocation(level, new ItemStack(ModContent.SUBMARINE_PLACER.get()), 0.5F);
        }
        this.discard();
    }

    @Override
    public void die(DamageSource source) {
        if (this.level() instanceof ServerLevel serverLevel && !this.isRemoved()) {
            packToItem(serverLevel);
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
