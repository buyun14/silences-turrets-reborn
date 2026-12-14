package com.silenceturrets.turret.entity;

import com.silenceturrets.registry.ModContent;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Unified drifting energy field entity replacing Black Hole & Ball Lightning PathfinderMob hacks.
 * - BLACK_HOLE (0): pulls nearby enemies inward every 5 ticks + deals continuous magic damage.
 * - BALL_LIGHTNING (1): drifts slowly zapping all nearby enemies with electric arcs + Paralysis.
 */
public class FieldOrbEntity extends Entity {
    public static final int KIND_BLACK_HOLE = 0;
    public static final int KIND_BALL_LIGHTNING = 1;

    private static final EntityDataAccessor<Integer> DATA_KIND =
            SynchedEntityData.defineId(FieldOrbEntity.class, EntityDataSerializers.INT);

    private Vec3 driftVelocity = Vec3.ZERO;
    private float pulseDamage = 3.0F;
    private double pullRadius = 4.5;
    private int maxLifetimeTicks = 90;
    @Nullable
    private UUID shooterUuid;

    public FieldOrbEntity(EntityType<? extends FieldOrbEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static FieldOrbEntity spawn(ServerLevel level, BaseTurretEntity shooter, int kind,
                                       Vec3 origin, Vec3 direction, float damage, double radius, int lifeTicks) {
        FieldOrbEntity orb = new FieldOrbEntity(ModContent.FIELD_ORB_ENTITY.get(), level);
        orb.setPos(origin.x, origin.y, origin.z);
        orb.setKind(kind);
        double speed = kind == KIND_BLACK_HOLE ? 0.16 : 0.24;
        orb.driftVelocity = direction.normalize().scale(speed);
        orb.pulseDamage = damage;
        orb.pullRadius = radius;
        orb.maxLifetimeTicks = lifeTicks;
        orb.shooterUuid = shooter.getUUID();
        level.addFreshEntity(orb);
        return orb;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_KIND, KIND_BLACK_HOLE);
    }

    public int getKind() {
        return this.entityData.get(DATA_KIND);
    }

    public void setKind(int kind) {
        this.entityData.set(DATA_KIND, kind);
    }

    @Override
    public void tick() {
        super.tick();
        this.setPos(this.getX() + driftVelocity.x, this.getY() + driftVelocity.y, this.getZ() + driftVelocity.z);

        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (this.tickCount >= maxLifetimeTicks) {
            this.discard();
            return;
        }

        int kind = getKind();
        if (kind == KIND_BLACK_HOLE) {
            serverLevel.sendParticles(ParticleTypes.PORTAL, this.getX(), this.getY(), this.getZ(), 6, 0.8, 0.8, 0.8, 0.2);
            serverLevel.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY(), this.getZ(), 2, 0.2, 0.2, 0.2, 0.01);
            if (this.tickCount % 5 == 0) {
                pulseBlackHole(serverLevel);
            }
        } else {
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY(), this.getZ(), 5, 0.5, 0.5, 0.5, 0.08);
            if (this.tickCount % 8 == 0) {
                pulseBallLightning(serverLevel);
            }
        }
    }

    private void pulseBlackHole(ServerLevel level) {
        BaseTurretEntity shooter = resolveShooter(level);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(pullRadius))) {
            if (!isHostileTarget(target)) {
                continue;
            }
            // Faithful 0.3 * delta inward gravitational vortex pull from HDtzwFFFFFFFFFProcedure
            Vec3 pull = this.position().subtract(target.position().add(0.0, 0.8, 0.0)).scale(0.30);
            target.setDeltaMovement(pull);
            if (target.hurtServer(level, level.damageSources().magic(), pulseDamage)) {
                if (!target.isAlive() && shooter != null) {
                    shooter.onTurretKill(level, target);
                }
            }
        }
    }

    private void pulseBallLightning(ServerLevel level) {
        BaseTurretEntity shooter = resolveShooter(level);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(pullRadius))) {
            if (!isHostileTarget(target)) {
                continue;
            }
            if (target.hurtServer(level, level.damageSources().lightningBolt(), pulseDamage)) {
                if (ModContent.PARALYSIS != null) {
                    target.addEffect(new MobEffectInstance(ModContent.PARALYSIS, 12, 0));
                }
                if (!target.isAlive() && shooter != null) {
                    shooter.onTurretKill(level, target);
                }
            }
        }
    }

    private static boolean isHostileTarget(LivingEntity entity) {
        return entity.isAlive() && !(entity instanceof BaseTurretEntity) && !(entity instanceof Player) && entity instanceof Enemy;
    }

    @Nullable
    private BaseTurretEntity resolveShooter(ServerLevel level) {
        if (shooterUuid == null) {
            return null;
        }
        Entity e = level.getEntity(shooterUuid);
        return e instanceof BaseTurretEntity t ? t : null;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        setKind(input.getIntOr("OrbKind", KIND_BLACK_HOLE));
        this.pulseDamage = input.getFloatOr("PulseDamage", 3.0F);
        this.pullRadius = input.getDoubleOr("PullRadius", 4.5);
        this.maxLifetimeTicks = input.getIntOr("MaxLife", 90);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("OrbKind", getKind());
        output.putFloat("PulseDamage", pulseDamage);
        output.putDouble("PullRadius", pullRadius);
        output.putInt("MaxLife", maxLifetimeTicks);
    }
}
