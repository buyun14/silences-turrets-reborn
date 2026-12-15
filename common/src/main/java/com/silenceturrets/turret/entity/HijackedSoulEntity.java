package com.silenceturrets.turret.entity;

import net.minecraft.nbt.CompoundTag;

import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.progression.TurretTechSavedData;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.combat.ProjectileStyle;
import java.util.Comparator;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Authentic Hijacked Soul (HijackedSoulEntity) summoned when any Soul Burning victim dies:
 * Floats upward for 20 ticks, then hovers for 10 attack pulses (~15s), firing zero-gravity magic
 * soul bolts at enemies within 10 blocks for max(1.0, victimMaxHP * 0.10 * techDamage)!
 */
public class HijackedSoulEntity extends Entity {
    private float boltDamage = 2.0F;
    private int shotsRemaining = 10;
    private int attackCooldown = 20;
    private boolean splashSoul = false;

    public HijackedSoulEntity(EntityType<? extends HijackedSoulEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static void spawnFromVictim(ServerLevel level, LivingEntity victim) {
        spawnFromVictim(level, victim, false);
    }

    public static void spawnFromVictim(ServerLevel level, LivingEntity victim, boolean swarmSplit) {
        if (ModContent.HIJACKED_SOUL_ENTITY == null) {
            return;
        }
        int count = swarmSplit ? 2 : 1;
        double techMult = TurretTechSavedData.get(level).damageMultiplier() * TurretConfig.globalDamageMultiplier();
        for (int i = 0; i < count; i++) {
            HijackedSoulEntity soul = new HijackedSoulEntity(ModContent.HIJACKED_SOUL_ENTITY.get(), level);
            double ox = swarmSplit ? (i == 0 ? -0.55 : 0.55) : 0.0;
            soul.setPos(victim.getX() + ox, victim.getY() + 0.8, victim.getZ());
            soul.boltDamage = (float) Math.max(1.0, victim.getMaxHealth() * 0.10 * techMult);
            soul.shotsRemaining = swarmSplit ? 12 : 10;
            soul.attackCooldown = 16 + i * 6;
            soul.splashSoul = swarmSplit;
            level.addFreshEntity(soul);
        }
        level.sendParticles(ParticleTypes.SOUL, victim.getX(), victim.getY() + 1.0, victim.getZ(), swarmSplit ? 16 : 10, 0.45, 0.4, 0.45, 0.05);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public void tick() {
        super.tick();
        if (this.tickCount <= 20) {
            this.setPos(this.getX(), this.getY() + 0.045, this.getZ());
        }

        if (this.level().isClientSide()) {
            if (this.tickCount % 3 == 0) {
                this.level().addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                        this.getX() + (this.random.nextDouble() - 0.5) * 0.3,
                        this.getY() + 0.2,
                        this.getZ() + (this.random.nextDouble() - 0.5) * 0.3,
                        0.0, 0.02, 0.0);
            }
            return;
        }

        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        if (this.tickCount > 340 || shotsRemaining <= 0) {
            serverLevel.sendParticles(ParticleTypes.SOUL, this.getX(), this.getY() + 0.3, this.getZ(), 8, 0.25, 0.25, 0.25, 0.04);
            this.discard();
            return;
        }

        if (attackCooldown > 0) {
            attackCooldown--;
            return;
        }
        attackCooldown = 30;
        shotsRemaining--;

        LivingEntity target = serverLevel.getEntitiesOfClass(LivingEntity.class, new AABB(this.position(), this.position()).inflate(10.0))
                .stream()
                .filter(e -> {
                    if (!e.isAlive() || e instanceof Player) return false;
                    if (e instanceof BaseTurretEntity t) {
                        return t.getDefinition().hostile() || t.getDefinition().trainingDummy();
                    }
                    return e instanceof Enemy;
                })
                .min(Comparator.comparingDouble(this::distanceToSqr))
                .orElse(null);

        if (target == null) {
            return;
        }

        Vec3 from = this.position().add(0.0, 0.25, 0.0);
        Vec3 dir = target.getBoundingBox().getCenter().subtract(from);
        TurretProjectileEntity bolt = new TurretProjectileEntity(ModContent.TURRET_PROJECTILE.get(), serverLevel);
        bolt.setPos(from.x, from.y, from.z);
        bolt.setStyle(ProjectileStyle.SOUL_BOLT);
        bolt.setDamageKind(TurretProjectileEntity.DamageKind.MAGIC);
        bolt.setNoGravity(true);
        bolt.setMaxLifeTicks(30);
        bolt.configure(boltDamage, 0, 0, splashSoul ? 0.65F : 0.0F, 0, 0, 0, 0, 0, 0.0);
        bolt.shoot(dir.x, dir.y, dir.z, 1.1F, 0.0F);
        serverLevel.addFreshEntity(bolt);

        if (!TurretConfig.muteTurretSounds()) {
            serverLevel.playSound(null, this.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 0.55F, 1.35F);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(this.level() instanceof ServerLevel level)) {
            return super.hurt(source, amount);
        }
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.boltDamage = tag.contains("BoltDamage") ? tag.getFloat("BoltDamage") : 2.0F;
        this.shotsRemaining = tag.contains("ShotsLeft") ? tag.getInt("ShotsLeft") : 10;
        this.splashSoul = tag.contains("SplashSoul") ? tag.getBoolean("SplashSoul") : false;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("BoltDamage", boltDamage);
        tag.putInt("ShotsLeft", shotsRemaining);
        tag.putBoolean("SplashSoul", splashSoul);
    }
}
