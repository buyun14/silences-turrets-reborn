package com.silenceturrets.turret.entity;

import net.minecraft.nbt.CompoundTag;

import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.combat.ElementalReactionHandler;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Clash Royale-inspired 3D Spiked Rolling Timber Log!
 * Rolls horizontally for ~12.5 blocks, following slopes & stepping down ledges,
 * bowling over every enemy in a 2.4-block-wide corridor with guaranteed knockback & Shatter combos!
 */
public class RollingLogEntity extends Entity {
    private static final EntityDataAccessor<Float> DATA_TRAVEL_YAW =
            SynchedEntityData.defineId(RollingLogEntity.class, EntityDataSerializers.FLOAT);

    @Nullable
    private UUID ownerTurretUuid;
    private double dirX = 0.0;
    private double dirZ = 1.0;
    private float crushDamage = 9.0F;
    private double knockback = 1.45;
    private int maxTicks = 30;
    private final Set<Integer> hitIds = new HashSet<>();

    public RollingLogEntity(EntityType<? extends RollingLogEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static RollingLogEntity spawn(ServerLevel level, BaseTurretEntity owner, Vec3 origin,
                                         Vec3 horizDir, float damage, int extraKb) {
        RollingLogEntity log = new RollingLogEntity(ModContent.ROLLING_LOG_ENTITY.get(), level);
        log.ownerTurretUuid = owner.getUUID();
        Vec3 norm = new Vec3(horizDir.x, 0.0, horizDir.z);
        if (norm.lengthSqr() < 1.0E-4) {
            norm = new Vec3(0.0, 0.0, 1.0);
        } else {
            norm = norm.normalize();
        }
        log.dirX = norm.x;
        log.dirZ = norm.z;
        log.crushDamage = Math.max(2.0F, damage);
        log.knockback = 1.35 + extraKb * 0.25;
        float yaw = (float) (Mth.atan2(norm.x, norm.z) * (180.0 / Math.PI));
        log.entityData.set(DATA_TRAVEL_YAW, yaw);
        log.setPos(origin.x, origin.y, origin.z);
        level.addFreshEntity(log);
        return log;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_TRAVEL_YAW, 0.0F);
    }

    public float getTravelYaw() {
        return this.entityData.get(DATA_TRAVEL_YAW);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            if (this.tickCount % 2 == 0) {
                this.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_LOG.defaultBlockState()),
                        this.getX(), this.getY() + 0.2, this.getZ(), 0.0, 0.08, 0.0);
            }
            return;
        }
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (this.tickCount > maxTicks) {
            shatterLog(serverLevel);
            return;
        }

        double speed = 0.42;
        double nx = this.getX() + dirX * speed;
        double ny = this.getY();
        double nz = this.getZ() + dirZ * speed;

        // Terrain slope following: step down over air, shatter on full wall (>1 block)
        BlockPos nextPos = BlockPos.containing(nx, ny + 0.15, nz);
        if (!serverLevel.getBlockState(nextPos).getCollisionShape(serverLevel, nextPos).isEmpty()) {
            BlockPos above = nextPos.above();
            if (serverLevel.getBlockState(above).getCollisionShape(serverLevel, above).isEmpty()) {
                ny = nextPos.getY() + 1.02;
            } else {
                shatterLog(serverLevel);
                return;
            }
        } else {
            BlockPos below = BlockPos.containing(nx, ny - 0.15, nz);
            if (serverLevel.getBlockState(below).getCollisionShape(serverLevel, below).isEmpty()) {
                ny -= 0.35;
            } else {
                ny = below.getY() + 1.0;
            }
        }

        this.setPos(nx, ny, nz);

        BaseTurretEntity owner = (ownerTurretUuid != null && serverLevel.getEntity(ownerTurretUuid) instanceof BaseTurretEntity t) ? t : null;
        AABB sweep = new AABB(nx - 1.2, ny - 0.1, nz - 1.2, nx + 1.2, ny + 1.25, nz + 1.2);
        for (LivingEntity mob : serverLevel.getEntitiesOfClass(LivingEntity.class, sweep)) {
            if (!mob.isAlive() || !(mob instanceof Enemy) || mob instanceof BaseTurretEntity || mob instanceof Player) {
                continue;
            }
            if (!hitIds.add(mob.getId())) {
                continue;
            }
            mob.invulnerableTime = 0;
            boolean hit = mob.hurt(serverLevel.damageSources().fallingBlock(this), crushDamage);
            if (mob.isAlive()) {
                mob.invulnerableTime = 0;
                mob.push(dirX * knockback, 0.38, dirZ * knockback);
                mob.hurtMarked = true;
            }
            if (hit) {
                ElementalReactionHandler.tryReact(serverLevel, owner, mob, crushDamage, ElementalReactionHandler.Element.KINETIC_HEAVY);
                if (owner != null) {
                    owner.notifyTargetHit(serverLevel, mob, crushDamage);
                    if (!mob.isAlive()) {
                        owner.onTurretKill(serverLevel, mob);
                    }
                }
            }
        }

        if (this.tickCount % 5 == 0 && !TurretConfig.muteTurretSounds()) {
            serverLevel.playSound(null, this.blockPosition(), SoundEvents.WOOD_STEP, SoundSource.BLOCKS, 0.65F, 0.7F);
        }
    }

    private void shatterLog(ServerLevel level) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_LOG.defaultBlockState()),
                this.getX(), this.getY() + 0.35, this.getZ(), 18, 0.8, 0.3, 0.8, 0.12);
        if (!TurretConfig.muteTurretSounds()) {
            level.playSound(null, this.blockPosition(), SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 0.85F, 0.85F);
        }
        this.discard();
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
        this.dirX = tag.contains("DirX") ? tag.getDouble("DirX") : 0.0;
        this.dirZ = tag.contains("DirZ") ? tag.getDouble("DirZ") : 1.0;
        this.crushDamage = tag.contains("Damage") ? tag.getFloat("Damage") : 9.0F;
        this.entityData.set(DATA_TRAVEL_YAW, tag.contains("Yaw") ? tag.getFloat("Yaw") : 0.0F);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putDouble("DirX", dirX);
        tag.putDouble("DirZ", dirZ);
        tag.putFloat("Damage", crushDamage);
        tag.putFloat("Yaw", getTravelYaw());
    }
}
