package com.silenceturrets.turret.entity;

import net.minecraft.nbt.CompoundTag;

import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.combat.ElementalReactionHandler;
import com.silenceturrets.turret.combat.TempZeroGravity;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Unified drifting/stationary energy field entity replacing Black Hole & Ball Lightning PathfinderMob hacks.
 * - BLACK_HOLE (0): safe temporary zero-gravity inward pull every 5t, i-frame-bypassing magic damage every 10t,
 *   and authentic load-accelerated collapse (more pulled enemies drain lifetime faster).
 * - BALL_LIGHTNING (1): slow drifting electric orb (148t life, 2.0 radius) zapping every 8t with Boss-scaled
 *   Paralysis + Weakness I + aggro pull + arc beams.
 * - STATIONARY_LIGHTNING (2): stationary residual ball lightning spawned by Plasma Rail Lv2 on impact (70t).
 */
public class FieldOrbEntity extends Entity {
    public static final int KIND_BLACK_HOLE = 0;
    public static final int KIND_BALL_LIGHTNING = 1;
    public static final int KIND_STATIONARY_LIGHTNING = 2;

    private static final EntityDataAccessor<Integer> DATA_KIND =
            SynchedEntityData.defineId(FieldOrbEntity.class, EntityDataSerializers.INT);

    private Vec3 driftVelocity = Vec3.ZERO;
    private float pulseDamage = 3.0F;
    private double pullRadius = 3.0;
    private double paralysisBonus = 0.0;
    private int lifeConsumed = 0;
    private int maxLifetimeTicks = 148;
    private int lastPulledCount = 0;
    @Nullable
    private UUID shooterUuid;

    public FieldOrbEntity(EntityType<? extends FieldOrbEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static FieldOrbEntity spawn(ServerLevel level, BaseTurretEntity shooter, int kind,
                                       Vec3 origin, Vec3 direction, float damage, double radius, int lifeTicks,
                                       double paralysisBonus) {
        FieldOrbEntity orb = new FieldOrbEntity(ModContent.FIELD_ORB_ENTITY.get(), level);
        orb.setPos(origin.x, origin.y, origin.z);
        orb.setKind(kind);
        if (kind == KIND_STATIONARY_LIGHTNING || direction.lengthSqr() < 1.0E-4) {
            orb.driftVelocity = Vec3.ZERO;
        } else {
            double speed = kind == KIND_BLACK_HOLE ? 0.18 : 0.25;
            orb.driftVelocity = direction.normalize().scale(speed);
        }
        orb.pulseDamage = damage;
        orb.pullRadius = radius;
        orb.maxLifetimeTicks = lifeTicks;
        orb.paralysisBonus = paralysisBonus;
        orb.shooterUuid = shooter.getUUID();
        level.addFreshEntity(orb);
        return orb;
    }

    public static FieldOrbEntity spawn(ServerLevel level, BaseTurretEntity shooter, int kind,
                                       Vec3 origin, Vec3 direction, float damage, double radius, int lifeTicks) {
        return spawn(level, shooter, kind, origin, direction, damage, radius, lifeTicks, 0.0);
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
        if (driftVelocity.lengthSqr() > 0.0) {
            this.setPos(this.getX() + driftVelocity.x, this.getY() + driftVelocity.y, this.getZ() + driftVelocity.z);
        }

        int kind = getKind();
        if (this.level().isClientSide()) {
            // Zero-server-cost rich client particles for Black Hole & Ball Lightning
            if (kind == KIND_BLACK_HOLE) {
                for (int i = 0; i < 3; i++) {
                    double ox = (this.random.nextDouble() - 0.5) * 2.6;
                    double oy = (this.random.nextDouble() - 0.5) * 2.6;
                    double oz = (this.random.nextDouble() - 0.5) * 2.6;
                    this.level().addParticle(ParticleTypes.PORTAL,
                            this.getX() + ox, this.getY() + oy, this.getZ() + oz,
                            -ox * 0.25, -oy * 0.25, -oz * 0.25);
                }
                if (this.tickCount % 2 == 0) {
                    this.level().addParticle(ParticleTypes.SMOKE, this.getX(), this.getY(), this.getZ(), 0.0, 0.02, 0.0);
                }
            } else {
                for (int i = 0; i < 2; i++) {
                    double ox = (this.random.nextDouble() - 0.5) * 0.9;
                    double oy = (this.random.nextDouble() - 0.5) * 0.9;
                    double oz = (this.random.nextDouble() - 0.5) * 0.9;
                    this.level().addParticle(ParticleTypes.ELECTRIC_SPARK,
                            this.getX() + ox, this.getY() + oy, this.getZ() + oz, 0.0, 0.0, 0.0);
                }
                if (this.tickCount % 2 == 0) {
                    this.level().addParticle(ParticleTypes.END_ROD, this.getX(), this.getY(), this.getZ(), 0.0, 0.0, 0.0);
                }
            }
            return;
        }

        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        if (kind == KIND_BLACK_HOLE) {
            // Load-accelerated collapse from HDtzwFFFFFFFFFProcedure: empty lasts full lifetime, crowded drains faster!
            lifeConsumed += 1 + Math.min(12, lastPulledCount * 2);
            if (lifeConsumed >= maxLifetimeTicks) {
                serverLevel.sendParticles(ParticleTypes.REVERSE_PORTAL, this.getX(), this.getY(), this.getZ(), 18, 0.5, 0.5, 0.5, 0.15);
                this.discard();
                return;
            }
            if (this.tickCount % 5 == 0) {
                pulseBlackHole(serverLevel, this.tickCount % 10 == 0);
            }
        } else {
            lifeConsumed++;
            if (lifeConsumed >= maxLifetimeTicks) {
                this.discard();
                return;
            }
            int interval = (kind == KIND_STATIONARY_LIGHTNING) ? 10 : 8;
            if (this.tickCount % interval == 0) {
                pulseBallLightning(serverLevel);
            }
        }
    }

    private void pulseBlackHole(ServerLevel level, boolean dealDamage) {
        BaseTurretEntity shooter = resolveShooter(level);
        int count = 0;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(pullRadius))) {
            if (!isHostileTarget(target)) {
                continue;
            }
            count++;
            TempZeroGravity.apply(level, target, 6);
            Vec3 pull = this.position().subtract(target.position().add(0.0, 0.85, 0.0)).scale(0.30);
            target.setDeltaMovement(pull);
            target.hurtMarked = true;
            if (dealDamage) {
                target.invulnerableTime = 0;
                if (target.hurt(new DamageSource(level.damageSources().magic().typeHolder(), shooter), pulseDamage)) {
                    ElementalReactionHandler.tryReact(level, shooter, target, pulseDamage, ElementalReactionHandler.Element.VOID);
                    if (shooter != null) {
                        if (target instanceof Mob mob) {
                            mob.setTarget(shooter);
                        }
                        shooter.notifyTargetHit(level, target, pulseDamage);
                        if (!target.isAlive()) {
                            shooter.onTurretKill(level, target);
                        }
                    }
                }
                target.invulnerableTime = 0;
            }
        }
        this.lastPulledCount = count;
    }

    private void pulseBallLightning(ServerLevel level) {
        BaseTurretEntity shooter = resolveShooter(level);
        Vec3 orbPos = this.position();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(pullRadius))) {
            if (!isHostileTarget(target)) {
                continue;
            }
            target.invulnerableTime = 0;
            if (target.hurt(new DamageSource(level.damageSources().lightningBolt().typeHolder(), shooter), pulseDamage)) {
                ElementalReactionHandler.tryReact(level, shooter, target, pulseDamage, ElementalReactionHandler.Element.ELECTRIC);
                int paraTicks = (int) Math.round((pulseDamage * 2.4 - target.getMaxHealth() / 20.0) * (1.0 + paralysisBonus));
                if (paraTicks > 0 && ModContent.PARALYSIS != null) {
                    target.addEffect(new MobEffectInstance(ModContent.PARALYSIS, paraTicks, 0));
                }
                int weakTicks = (int) Math.round(15.0 * (1.0 + 2.0 * paralysisBonus));
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, weakTicks, 0));
                if (shooter != null) {
                    if (target instanceof Mob mob) {
                        mob.setTarget(shooter);
                    }
                    shooter.notifyTargetHit(level, target, pulseDamage);
                    if (!target.isAlive()) {
                        shooter.onTurretKill(level, target);
                    }
                }
                Vec3 dst = target.getBoundingBox().getCenter();
                for (int s = 1; s <= 4; s++) {
                    Vec3 p = orbPos.lerp(dst, s / 4.0);
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 1, 0.06, 0.06, 0.06, 0.01);
                }
            }
            target.invulnerableTime = 0;
        }
    }

    private static boolean isHostileTarget(LivingEntity entity) {
        if (!entity.isAlive() || entity instanceof Player) {
            return false;
        }
        if (entity instanceof BaseTurretEntity turret) {
            return turret.getDefinition().hostile() || turret.getDefinition().trainingDummy();
        }
        return entity instanceof Enemy;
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
    public boolean hurt(DamageSource source, float amount) {
        if (!(this.level() instanceof ServerLevel level)) {
            return super.hurt(source, amount);
        }
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setKind(tag.contains("OrbKind") ? tag.getInt("OrbKind") : KIND_BLACK_HOLE);
        this.pulseDamage = tag.contains("PulseDamage") ? tag.getFloat("PulseDamage") : 3.0F;
        this.pullRadius = tag.contains("PullRadius") ? tag.getDouble("PullRadius") : 3.0;
        this.maxLifetimeTicks = tag.contains("MaxLife") ? tag.getInt("MaxLife") : 148;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("OrbKind", getKind());
        tag.putFloat("PulseDamage", pulseDamage);
        tag.putDouble("PullRadius", pullRadius);
        tag.putInt("MaxLife", maxLifetimeTicks);
    }
}
