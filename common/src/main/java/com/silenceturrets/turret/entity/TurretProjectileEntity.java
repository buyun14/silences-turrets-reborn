package com.silenceturrets.turret.entity;

import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.combat.ProjectileStyle;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Unified high-performance turret projectile replacing 67 duplicate MCreator arrow classes.
 * Syncs a single compact ProjectileStyle ID for full 3D model switching, spin animation,
 * zero-server-cost client-side particle trails, and distinctive faction impact mechanics.
 */
public class TurretProjectileEntity extends AbstractArrow {
    private static final EntityDataAccessor<Integer> DATA_STYLE =
            SynchedEntityData.defineId(TurretProjectileEntity.class, EntityDataSerializers.INT);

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

    // Signature projectile traits
    private double mortarSplashRadius = 0.0;
    private boolean mortarHypothermia = false;
    private int stickyBombLevel = 0;
    private int soulBurningLevel = 0;
    private int hypothermiaLevel = 0;
    private boolean candyPop = false;
    private boolean cloudLift = false;

    public TurretProjectileEntity(EntityType<? extends TurretProjectileEntity> type, Level level) {
        super(type, level);
        this.pickup = Pickup.DISALLOWED;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STYLE, ProjectileStyle.CANNONBALL.id());
    }

    public static TurretProjectileEntity create(ServerLevel level, BaseTurretEntity shooter,
                                                double x, double y, double z) {
        TurretProjectileEntity proj = new TurretProjectileEntity(ModContent.TURRET_PROJECTILE.get(), level);
        proj.setOwner(shooter);
        proj.setPos(x, y, z);
        proj.setBaseDamage(0.0);
        return proj;
    }

    public ProjectileStyle getStyle() {
        return ProjectileStyle.byId(this.entityData.get(DATA_STYLE));
    }

    public TurretProjectileEntity setStyle(ProjectileStyle style) {
        this.entityData.set(DATA_STYLE, style.id());
        return this;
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

    public TurretProjectileEntity setMortarSplash(double radius, boolean hypothermia) {
        this.mortarSplashRadius = radius;
        this.mortarHypothermia = hypothermia;
        this.maxLifeTicks = 160;
        return this;
    }

    public TurretProjectileEntity setStickyBomb(int level) {
        this.stickyBombLevel = level;
        return this;
    }

    public TurretProjectileEntity setSoulBurning(int level) {
        this.soulBurningLevel = level;
        return this;
    }

    public TurretProjectileEntity setHypothermia(int level) {
        this.hypothermiaLevel = level;
        return this;
    }

    public TurretProjectileEntity setCandyPop(boolean enabled) {
        this.candyPop = enabled;
        return this;
    }

    public TurretProjectileEntity setCloudLift(boolean enabled) {
        this.cloudLift = enabled;
        return this;
    }

    public TurretProjectileEntity setMaxLifeTicks(int ticks) {
        this.maxLifeTicks = ticks;
        return this;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            // Client-only trail particles: rich faction visuals with ZERO server TPS/packet cost!
            ProjectileStyle style = getStyle();
            ParticleOptions trail = style.trailParticle();
            if (trail != null && (this.tickCount % style.trailIntervalTicks() == 0)) {
                Vec3 v = this.getDeltaMovement();
                this.level().addParticle(trail,
                        this.getX() - v.x * 0.25,
                        this.getY() - v.y * 0.25,
                        this.getZ() - v.z * 0.25,
                        0.0, 0.0, 0.0);
            }
            return;
        }
        if (this.tickCount > maxLifeTicks) {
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

        if (mortarSplashRadius > 0.0) {
            detonateMortar(serverLevel, result.getLocation());
            this.discard();
            return;
        }

        boolean damaged = living.hurtServer(serverLevel, serverLevel.damageSources().arrow(this, owner != null ? owner : this), turretDamage);

        if (damaged) {
            applyOnHitEffects(serverLevel, living, owner);
            spawnImpactBurst(serverLevel, living.getX(), living.getY() + living.getBbHeight() * 0.5, living.getZ());
        }

        if (this.pierceRemaining > 0) {
            this.pierceRemaining--;
        } else {
            this.discard();
        }
    }

    private void applyOnHitEffects(ServerLevel serverLevel, LivingEntity living, Entity owner) {
        if (turretKnockback > 0) {
            Vec3 dir = this.getDeltaMovement().multiply(1.0, 0.0, 1.0).normalize();
            if (dir.lengthSqr() > 1.0E-4) {
                living.push(dir.x * turretKnockback * 0.4, 0.15, dir.z * turretKnockback * 0.4);
            }
        }
        if (cloudLift) {
            Vec3 dir = this.getDeltaMovement().multiply(1.0, 0.0, 1.0).normalize();
            living.push(dir.x * 0.55, 0.52, dir.z * 0.55);
        }
        if (fireSeconds > 0) {
            living.igniteForSeconds(fireSeconds);
        }
        if (dryIceLevel > 0) {
            living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, Math.min(3, dryIceLevel - 1)));
        }
        if (hypothermiaLevel > 0 && ModContent.HYPOTHERMIA != null) {
            living.addEffect(new MobEffectInstance(ModContent.HYPOTHERMIA, 80, hypothermiaLevel - 1));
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
        if (soulBurningLevel > 0 && ModContent.SOUL_BURNING != null) {
            living.addEffect(new MobEffectInstance(ModContent.SOUL_BURNING, 140, soulBurningLevel));
        }
        if (stickyBombLevel > 0 && ModContent.STICKY_BOMB != null) {
            MobEffectInstance existing = living.getEffect(ModContent.STICKY_BOMB);
            int nextAmp = existing != null ? Math.min(8, existing.getAmplifier() + stickyBombLevel) : stickyBombLevel;
            living.addEffect(new MobEffectInstance(ModContent.STICKY_BOMB, 50, nextAmp));
        }
        if (candyPop) {
            // Authentic candy turret random flavor burst (frost / burn / frailty)
            int roll = this.random.nextInt(3);
            if (roll == 0 && ModContent.HYPOTHERMIA != null) {
                living.addEffect(new MobEffectInstance(ModContent.HYPOTHERMIA, 60, 0));
            } else if (roll == 1 && ModContent.INCINERATION != null) {
                living.addEffect(new MobEffectInstance(ModContent.INCINERATION, 60, 0));
            } else if (ModContent.FRAILTY != null) {
                living.addEffect(new MobEffectInstance(ModContent.FRAILTY, 80, 19));
            }
        }
        if (explosiveRatio > 0.0F) {
            float splashDmg = turretDamage * explosiveRatio;
            AABB area = living.getBoundingBox().inflate(2.8);
            for (LivingEntity nearby : serverLevel.getEntitiesOfClass(LivingEntity.class, area)) {
                if (nearby != living && canDamageTarget(nearby)) {
                    nearby.hurtServer(serverLevel, serverLevel.damageSources().explosion(this, owner), splashDmg);
                    if (!nearby.isAlive() && owner instanceof BaseTurretEntity turret) {
                        turret.onTurretKill(serverLevel, nearby);
                    }
                }
            }
            if (!TurretConfig.muteTurretSounds()) {
                serverLevel.playSound(null, living.blockPosition(), SoundEvents.FIREWORK_ROCKET_BLAST,
                        SoundSource.BLOCKS, 0.7F, 1.15F);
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

    private void detonateMortar(ServerLevel serverLevel, Vec3 impactPos) {
        Entity owner = this.getOwner();
        AABB blast = new AABB(impactPos, impactPos).inflate(mortarSplashRadius);
        for (LivingEntity mob : serverLevel.getEntitiesOfClass(LivingEntity.class, blast)) {
            if (!mob.isAlive() || !canDamageTarget(mob)) {
                continue;
            }
            mob.hurtServer(serverLevel, serverLevel.damageSources().magic(), turretDamage);
            if (acidStacks > 0 && ModContent.ACID_ETCHING != null) {
                MobEffectInstance existing = mob.getEffect(ModContent.ACID_ETCHING);
                int next = existing != null ? Math.min(40, existing.getAmplifier() + acidStacks) : (acidStacks - 1);
                mob.addEffect(new MobEffectInstance(ModContent.ACID_ETCHING, 140, next));
            }
            if (mortarHypothermia && ModContent.HYPOTHERMIA != null) {
                mob.addEffect(new MobEffectInstance(ModContent.HYPOTHERMIA, 80, 0));
            }
            if (!mob.isAlive() && owner instanceof BaseTurretEntity turret) {
                turret.onTurretKill(serverLevel, mob);
            }
        }
        serverLevel.sendParticles(ParticleTypes.SNEEZE, impactPos.x, impactPos.y + 0.3, impactPos.z,
                16, mortarSplashRadius * 0.35, 0.4, mortarSplashRadius * 0.35, 0.06);
        serverLevel.sendParticles(ParticleTypes.ITEM_SLIME, impactPos.x, impactPos.y + 0.3, impactPos.z,
                10, mortarSplashRadius * 0.3, 0.3, mortarSplashRadius * 0.3, 0.05);
        if (!TurretConfig.muteTurretSounds()) {
            var sound = ModContent.SOUND_ACID_SPLASH != null ? ModContent.SOUND_ACID_SPLASH.get() : SoundEvents.SPLASH_POTION_BREAK;
            serverLevel.playSound(null, this.blockPosition(), sound, SoundSource.BLOCKS, 0.9F, 0.8F);
        }
    }

    private void spawnImpactBurst(ServerLevel serverLevel, double x, double y, double z) {
        ParticleOptions impact = getStyle().impactParticle();
        if (impact != null) {
            serverLevel.sendParticles(impact, x, y, z, 5, 0.25, 0.25, 0.25, 0.06);
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (this.level() instanceof ServerLevel serverLevel) {
            if (mortarSplashRadius > 0.0) {
                detonateMortar(serverLevel, result.getLocation());
            } else {
                Vec3 loc = result.getLocation();
                spawnImpactBurst(serverLevel, loc.x, loc.y, loc.z);
            }
            this.discard();
            return;
        }
        super.onHitBlock(result);
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(Items.ARROW);
    }
}
