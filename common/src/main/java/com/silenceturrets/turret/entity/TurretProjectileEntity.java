package com.silenceturrets.turret.entity;

import com.silenceturrets.block.CatalystFieldManager;
import com.silenceturrets.block.ProjectileCatalystBlock;
import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.combat.ElementalReactionHandler;
import com.silenceturrets.turret.combat.ProjectileStyle;
import com.silenceturrets.turret.combat.TempZeroGravity;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Unified high-performance turret projectile replacing 67 duplicate MCreator arrow classes.
 * Supports dynamic 3D model styles, zero-server-cost client particle trails, configurable
 * delayed/agile homing guidance, zero-destruction firework AOE bursts, and parabolic mortars.
 */
public class TurretProjectileEntity extends AbstractArrow {
    private static final EntityDataAccessor<Integer> DATA_STYLE =
            SynchedEntityData.defineId(TurretProjectileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_CATALYST_MASK =
            SynchedEntityData.defineId(TurretProjectileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SHOCKWAVE_AGE =
            SynchedEntityData.defineId(TurretProjectileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SHOCKWAVE_RADIUS =
            SynchedEntityData.defineId(TurretProjectileEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_SHOCKWAVE_CRYO =
            SynchedEntityData.defineId(TurretProjectileEntity.class, EntityDataSerializers.BOOLEAN);
    private static final int CATALYST_STEAM_BIT = 16;

    public enum DamageKind {
        ARROW,
        LIGHTNING,
        MAGIC,
        TRIDENT,
        EXPLOSION,
        FREEZE
    }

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
    private boolean bypassInvulnerableFrames = true;
    private int noGravityUntilTick = -1;
    private DamageKind damageKind = DamageKind.ARROW;

    // Signature projectile traits
    private double mortarSplashRadius = 0.0;
    private boolean mortarHypothermia = false;
    private double fireworkBurstRadius = 0.0;
    private int amethystCageMode = 0; // 1 = friendly cage, 2 = hostile cage
    private float amethystCageDamage = 2.0F;
    private int stickyBombLevel = 0;
    private double stickyBombFixedDmg = 0.0;
    private double stickyBombPctDmg = 0.0;
    private int soulBurningLevel = 0;
    private int soulBurningCap = 36;
    private int soulSlowAmp = -1;
    private int hellraiserHatredStep = 0;
    private double hellraiserMaxDamage = 15.0;
    private double hellraiserSelfHeal = 0.0;
    private int hypothermiaLevel = 0;
    private int iceFrostTier = 0; // 1 = Lv1 frost splash + progressive slowness, 2 = Lv2/3 dual-zone heavy frost + AoE knockback
    private double iceSplashMultiplier = 1.0;
    private int hurricaneFloatTicks = 0; // >0 = Hurricane Ballista quadratic flight-time scaling + safe zero-gravity wind launch
    private int hoverSawMode = 0; // 1 = Giant Dart Lv1 (6x Slowness II), 2 = Giant Dart Lv2 (7x Electric Paralysis + Weakness)
    private boolean hoverSawActive = false;
    private int hoverSawCutsLeft = 0;
    private int hoverSawTickCounter = 0;
    private double sentryBlastRadius = 0.0;
    private float sentryBlastDamage = 0.0F;
    private int sentryAirburstTick = -1;
    private boolean sentryHostileShieldBlock = false;
    private double plasmaBlastRadius = 0.0;
    private double electricParaBonus = 0.0;
    private int lightningChainCount = 0;
    private double electricMaxHpDivisor = 15.0;
    private int electricWeakTicks = 0;
    private int electricWeakAmp = 0;
    private int plagueLevel = 0;
    private double acidRampAdd = 0.0;
    private double acidCapBonus = 0.0;
    private int acidDurationTicks = 100;
    private int acidSlowAmp = -1;
    private int acidWeakAmp = -1;
    private boolean acidRequiresExistingForRamp = false;
    private boolean candyPop = false;
    private boolean cloudLift = false;
    private boolean catalystBlazeSplash = false;
    private boolean catalystSteam = false;
    private boolean alchemyConcoction = false;
    // Phase 2 iconic projectile traits
    private int ricochetBouncesLeft = 0;
    private final Set<Integer> ricochetHitIds = new HashSet<>();
    private int scattershotConeCount = 0;
    @Nullable
    private Vec3 eagleOrbitalTarget = null;
    @Nullable
    private Vec3 eagleArcStart = null;
    @Nullable
    private Vec3 eagleArcApex = null;
    private int eagleArcTick = 0;
    private double eagleShockRadius = 5.2;
    private boolean eagleCryo = false;
    private boolean eagleDescending = false;
    private double sparkyBlastRadius = 0.0;
    // Phase 3 Transformation Chip flags
    private boolean arcanePrism = false;
    private boolean thermalSteam = false;
    private boolean napalmZone = false;
    private boolean swarmSoulSplit = false;

    // Lightweight server-side homing missile guidance
    private int homingStartTick = -1;
    private int homingIntervalTicks = 4;
    private int homingMaxUpdates = -1; // -1 = unlimited
    private int homingUpdatesDone = 0;
    private double homingSpeed = 0.9;
    private double homingRetargetRadius = 0.0;
    private int homingTargetId = -1;

    public TurretProjectileEntity(EntityType<? extends TurretProjectileEntity> type, Level level) {
        super(type, level);
        this.pickup = Pickup.DISALLOWED;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STYLE, ProjectileStyle.CANNONBALL.id());
        builder.define(DATA_CATALYST_MASK, 0);
        builder.define(DATA_SHOCKWAVE_AGE, 0);
        builder.define(DATA_SHOCKWAVE_RADIUS, 5.2F);
        builder.define(DATA_SHOCKWAVE_CRYO, false);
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

    public TurretProjectileEntity setAlchemyConcoction(boolean enabled) {
        this.alchemyConcoction = enabled;
        return this;
    }

    public TurretProjectileEntity setRicochetBounces(int bounces) {
        this.ricochetBouncesLeft = Math.max(0, bounces);
        return this;
    }

    public TurretProjectileEntity setScattershotCone(int shrapnelCount) {
        this.scattershotConeCount = Math.max(0, shrapnelCount);
        return this;
    }

    public TurretProjectileEntity setEagleOrbital(Vec3 targetPos) {
        return setEagleArc(this.position(), targetPos, 5.2, false);
    }

    public TurretProjectileEntity setEagleArc(Vec3 origin, Vec3 targetPos, double shockRadius, boolean cryo) {
        this.eagleArcStart = origin;
        this.eagleOrbitalTarget = targetPos;
        double apexY = Math.max(origin.y, targetPos.y) + 32.0;
        this.eagleArcApex = new Vec3((origin.x + targetPos.x) * 0.5, apexY, (origin.z + targetPos.z) * 0.5);
        this.eagleArcTick = 0;
        this.eagleShockRadius = Math.max(3.5, shockRadius);
        this.eagleCryo = cryo;
        this.entityData.set(DATA_SHOCKWAVE_RADIUS, (float) this.eagleShockRadius);
        this.entityData.set(DATA_SHOCKWAVE_CRYO, cryo);
        this.setNoGravity(true);
        this.noPhysics = true;
        this.maxLifeTicks = 90;
        return this;
    }

    public int getShockwaveAge() {
        return this.entityData.get(DATA_SHOCKWAVE_AGE);
    }

    public float getShockwaveRadius() {
        return this.entityData.get(DATA_SHOCKWAVE_RADIUS);
    }

    public boolean isShockwaveCryo() {
        return this.entityData.get(DATA_SHOCKWAVE_CRYO);
    }

    public TurretProjectileEntity setSparkyBlast(double radius) {
        this.sparkyBlastRadius = Math.max(0.0, radius);
        this.setNoGravity(true);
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

    public TurretProjectileEntity setHoming(int startTick, int intervalTicks, int maxUpdates,
                                            double speed, double retargetRadius, @Nullable LivingEntity target) {
        this.homingStartTick = startTick;
        this.homingIntervalTicks = Math.max(1, intervalTicks);
        this.homingMaxUpdates = maxUpdates;
        this.homingSpeed = speed;
        this.homingRetargetRadius = Math.max(0.0, retargetRadius);
        this.homingTargetId = target != null ? target.getId() : -1;
        this.setNoGravity(true);
        return this;
    }

    public TurretProjectileEntity setFireworkBurst(double radius) {
        this.fireworkBurstRadius = radius;
        return this;
    }

    public TurretProjectileEntity setAmethystCage(boolean hostile, float cageTickDamage) {
        this.amethystCageMode = hostile ? 2 : 1;
        this.amethystCageDamage = Math.max(0.5F, cageTickDamage);
        return this;
    }

    public TurretProjectileEntity setArcanePrism(boolean enabled) {
        this.arcanePrism = enabled;
        return this;
    }

    public TurretProjectileEntity setThermalSteam(boolean enabled) {
        this.thermalSteam = enabled;
        return this;
    }

    public TurretProjectileEntity setNapalmZone(boolean enabled) {
        this.napalmZone = enabled;
        return this;
    }

    public TurretProjectileEntity setSwarmSoulSplit(boolean enabled) {
        this.swarmSoulSplit = enabled;
        return this;
    }

    public TurretProjectileEntity setMortarSplash(double radius, boolean hypothermia) {
        this.mortarSplashRadius = radius;
        this.mortarHypothermia = hypothermia;
        this.maxLifeTicks = 160;
        return this;
    }

    public TurretProjectileEntity setAcidProfile(int acidAmp, int durationTicks, double addRamp, double capBonus,
                                                 boolean rampRequiresExisting, int slowAmp, int weakAmp, int plagueLvl) {
        this.acidStacks = acidAmp;
        this.acidDurationTicks = durationTicks;
        this.acidRampAdd = addRamp;
        this.acidCapBonus = capBonus;
        this.acidRequiresExistingForRamp = rampRequiresExisting;
        this.acidSlowAmp = slowAmp;
        this.acidWeakAmp = weakAmp;
        this.plagueLevel = plagueLvl;
        return this;
    }

    public TurretProjectileEntity setPlagueLevel(int level) {
        this.plagueLevel = level;
        return this;
    }

    public TurretProjectileEntity setStickyBomb(int level) {
        this.stickyBombLevel = level;
        return this;
    }

    public TurretProjectileEntity setStickyBombPayload(double fixedDmg, double pctDmg) {
        this.stickyBombLevel = 1;
        this.stickyBombFixedDmg = fixedDmg;
        this.stickyBombPctDmg = pctDmg;
        this.setNoGravity(true);
        return this;
    }

    public TurretProjectileEntity setSoulBurning(int addStacks, int maxStacks, int slowAmp) {
        this.soulBurningLevel = addStacks;
        this.soulBurningCap = maxStacks;
        this.soulSlowAmp = slowAmp;
        return this;
    }

    public TurretProjectileEntity setHellraiserOrb(int hatredStep, double maxDamage, double builtInSelfHeal) {
        this.hellraiserHatredStep = hatredStep;
        this.hellraiserMaxDamage = maxDamage;
        this.hellraiserSelfHeal = builtInSelfHeal;
        this.damageKind = DamageKind.MAGIC;
        this.setNoGravity(true);
        return this;
    }

    public TurretProjectileEntity setHypothermia(int level) {
        this.hypothermiaLevel = level;
        return this;
    }

    public TurretProjectileEntity setIceFrostBurst(int tier, double damageMultiplier) {
        this.iceFrostTier = tier;
        this.iceSplashMultiplier = Math.max(0.5, damageMultiplier);
        this.setNoGravity(true);
        return this;
    }

    public TurretProjectileEntity setHurricaneWind(int floatTicks) {
        this.hurricaneFloatTicks = floatTicks;
        this.setNoGravity(true);
        return this;
    }

    public TurretProjectileEntity setHoverSaw(int mode, int cuts) {
        this.hoverSawMode = mode;
        this.hoverSawCutsLeft = Math.max(1, cuts);
        this.setNoGravity(true);
        return this;
    }

    public TurretProjectileEntity setSentryExplosive(double blastRadius, float blastDamage, int airburstTick, boolean shieldBlockable) {
        this.sentryBlastRadius = blastRadius;
        this.sentryBlastDamage = blastDamage;
        this.sentryAirburstTick = airburstTick;
        this.sentryHostileShieldBlock = shieldBlockable;
        this.setNoGravity(true);
        return this;
    }

    public TurretProjectileEntity setElectricProfile(double paraBonus, int chainCount, double maxHpDivisor,
                                                     int weakTicks, int weakAmp) {
        this.electricParaBonus = paraBonus;
        this.lightningChainCount = Math.max(0, chainCount);
        this.electricMaxHpDivisor = Math.max(1.0, maxHpDivisor);
        this.electricWeakTicks = weakTicks;
        this.electricWeakAmp = weakAmp;
        this.damageKind = DamageKind.LIGHTNING;
        this.setNoGravity(true);
        return this;
    }

    public TurretProjectileEntity setPlasmaBlast(double radius, double paraBonus, int chainCount) {
        this.plasmaBlastRadius = radius;
        this.electricParaBonus = paraBonus;
        this.lightningChainCount = Math.max(0, chainCount);
        this.damageKind = DamageKind.LIGHTNING;
        this.setNoGravity(true);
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

    public TurretProjectileEntity setBypassInvulnerableFrames(boolean bypass) {
        this.bypassInvulnerableFrames = bypass;
        return this;
    }

    public TurretProjectileEntity setNoGravityUntilTick(int ticks) {
        this.noGravityUntilTick = ticks;
        if (ticks > 0) {
            this.setNoGravity(true);
        }
        return this;
    }

    public TurretProjectileEntity setDamageKind(DamageKind kind) {
        this.damageKind = kind;
        return this;
    }

    // Vanilla elemental sources have no attacker and otherwise look like ambient damage.
    private DamageSource projectileDamage(DamageSource elemental) {
        return new DamageSource(elemental.typeHolder(), this, getOwner());
    }

    private DamageSource buildDamageSource(ServerLevel serverLevel, @Nullable Entity owner) {
        Entity attacker = owner != null ? owner : this;
        return switch (this.damageKind) {
            case LIGHTNING -> projectileDamage(serverLevel.damageSources().lightningBolt());
            case MAGIC -> serverLevel.damageSources().indirectMagic(this, attacker);
            case TRIDENT -> serverLevel.damageSources().trident(this, attacker);
            case EXPLOSION -> serverLevel.damageSources().explosion(this, attacker);
            case FREEZE -> projectileDamage(serverLevel.damageSources().freeze());
            default -> serverLevel.damageSources().arrow(this, attacker);
        };
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            if (getShockwaveAge() > 0) {
                return; // Post-impact 3D expanding shockwave ring rendering phase
            }
            // Client-only trail particles: rich faction visuals + live Catalyst Gate transformation trails!
            ProjectileStyle style = getStyle();
            int catMask = this.entityData.get(DATA_CATALYST_MASK);
            ParticleOptions trail;
            int interval;
            if (style == ProjectileStyle.EAGLE_SHELL && isShockwaveCryo()) {
                trail = ParticleTypes.SNOWFLAKE;
                interval = 1;
            } else if ((catMask & CATALYST_STEAM_BIT) != 0) {
                trail = ParticleTypes.CLOUD;
                interval = 1;
            } else if ((catMask & ProjectileCatalystBlock.Kind.SOUL.bitMask()) != 0) {
                trail = ParticleTypes.SOUL_FIRE_FLAME;
                interval = 1;
            } else if ((catMask & ProjectileCatalystBlock.Kind.VOLT.bitMask()) != 0) {
                trail = ParticleTypes.ELECTRIC_SPARK;
                interval = 1;
            } else if ((catMask & ProjectileCatalystBlock.Kind.FROST.bitMask()) != 0) {
                trail = ParticleTypes.SNOWFLAKE;
                interval = 1;
            } else if ((catMask & ProjectileCatalystBlock.Kind.BLAZE.bitMask()) != 0) {
                trail = ParticleTypes.FLAME;
                interval = 1;
            } else {
                trail = style.trailParticle();
                interval = style.trailIntervalTicks();
            }
            if (trail != null && (this.tickCount % interval == 0)) {
                Vec3 v = this.getDeltaMovement();
                this.level().addParticle(trail,
                        this.getX() - v.x * 0.25,
                        this.getY() - v.y * 0.25,
                        this.getZ() - v.z * 0.25,
                        0.0, 0.0, 0.0);
            }
            return;
        }

        if (this.level() instanceof ServerLevel serverLevel) {
            // Post-impact 14-tick 3D expanding shockwave ring phase
            int swAge = getShockwaveAge();
            if (swAge > 0) {
                if (swAge >= 14) {
                    this.discard();
                } else {
                    this.entityData.set(DATA_SHOCKWAVE_AGE, swAge + 1);
                }
                return;
            }
            // True curved quadratic Bezier high-altitude meteor arc for Eagle Artillery!
            if (eagleOrbitalTarget != null && eagleArcStart != null && eagleArcApex != null) {
                eagleArcTick++;
                int totalTicks = 34;
                double t = Math.min(1.0, eagleArcTick / (double) totalTicks);
                double inv = 1.0 - t;
                double x = inv * inv * eagleArcStart.x + 2.0 * inv * t * eagleArcApex.x + t * t * eagleOrbitalTarget.x;
                double y = inv * inv * eagleArcStart.y + 2.0 * inv * t * eagleArcApex.y + t * t * eagleOrbitalTarget.y;
                double z = inv * inv * eagleArcStart.z + 2.0 * inv * t * eagleArcApex.z + t * t * eagleOrbitalTarget.z;
                // Analytical tangent for nose-aligned meteor flight
                double vx = 2.0 * inv * (eagleArcApex.x - eagleArcStart.x) + 2.0 * t * (eagleOrbitalTarget.x - eagleArcApex.x);
                double vy = 2.0 * inv * (eagleArcApex.y - eagleArcStart.y) + 2.0 * t * (eagleOrbitalTarget.y - eagleArcApex.y);
                double vz = 2.0 * inv * (eagleArcApex.z - eagleArcStart.z) + 2.0 * t * (eagleOrbitalTarget.z - eagleArcApex.z);
                this.setPos(x, y, z);
                this.setDeltaMovement(vx / totalTicks, vy / totalTicks, vz / totalTicks);
                double horiz = Math.sqrt(vx * vx + vz * vz);
                this.setYRot((float) (Mth.atan2(vx, vz) * (180.0 / Math.PI)));
                this.setXRot((float) (Mth.atan2(vy, horiz) * (180.0 / Math.PI)));
                this.needsSync = true;

                if (eagleArcTick >= totalTicks) {
                    detonateEagleOrbital(serverLevel, eagleOrbitalTarget);
                    this.setPos(eagleOrbitalTarget.x, eagleOrbitalTarget.y + 0.08, eagleOrbitalTarget.z);
                    this.setDeltaMovement(Vec3.ZERO);
                    this.entityData.set(DATA_SHOCKWAVE_AGE, 1);
                }
                return;
            }
            if (!isShooterHostile()) {
                checkCatalystPassThrough(serverLevel);
            }
            if (noGravityUntilTick > 0 && this.tickCount == noGravityUntilTick) {
                this.setNoGravity(false);
            }
            if (sentryAirburstTick > 0 && this.tickCount >= sentryAirburstTick) {
                detonateSentryShell(serverLevel, this.position(), null);
                this.discard();
                return;
            }
            if (hoverSawMode > 0) {
                tickHoverSaw(serverLevel);
                return;
            }
            if (this.tickCount > maxLifeTicks) {
                if (fireworkBurstRadius > 0.0) {
                    detonateFirework(serverLevel, this.position());
                }
                this.discard();
                return;
            }
            if (homingStartTick >= 0
                    && this.tickCount >= homingStartTick
                    && (this.tickCount - homingStartTick) % homingIntervalTicks == 0
                    && (homingMaxUpdates < 0 || homingUpdatesDone < homingMaxUpdates)) {
                steerTowardTarget(serverLevel);
            }
        }
    }

    private void checkCatalystPassThrough(ServerLevel serverLevel) {
        int mask = this.entityData.get(DATA_CATALYST_MASK);
        Vec3 curr = this.position();
        Vec3 prev = curr.subtract(this.getDeltaMovement());
        CatalystFieldManager.CatalystHit hit = CatalystFieldManager.sampleSegment(serverLevel, prev, curr, mask);
        if (hit == null) {
            // Direct block fallback if somehow unregistered
            BlockPos pos = this.blockPosition();
            if (serverLevel.getBlockState(pos).getBlock() instanceof ProjectileCatalystBlock c) {
                hit = new CatalystFieldManager.CatalystHit(c.kind(), curr, false);
            } else if (serverLevel.getBlockState(pos.below()).getBlock() instanceof ProjectileCatalystBlock c) {
                hit = new CatalystFieldManager.CatalystHit(c.kind(), curr, false);
            }
        }
        if (hit == null) {
            return;
        }
        ProjectileCatalystBlock.Kind kind = hit.kind();
        if ((mask & kind.bitMask()) != 0) {
            return;
        }
        int nextMask = mask | kind.bitMask();
        Vec3 fxPos = hit.hitPoint();
        BlockPos soundPos = BlockPos.containing(fxPos);
        float curtainBonus = hit.curtainSupercharge() ? 1.10F : 1.0F;
        boolean isFrostShot = this.dryIceLevel > 0 || this.iceFrostTier > 0 || this.damageKind == DamageKind.FREEZE;

        switch (kind) {
            case BLAZE -> {
                if (isFrostShot) {
                    // Ice shot passing through Blaze field converts into scalding Steam Bolt!
                    this.turretDamage *= 1.35F * curtainBonus;
                    this.turretKnockback += 2;
                    this.catalystSteam = true;
                    nextMask |= CATALYST_STEAM_BIT;
                    spawnCatalystRipple(serverLevel, fxPos, ParticleTypes.CLOUD, hit.curtainSupercharge() ? 0.65 : 0.45);
                    if (!TurretConfig.muteTurretSounds()) {
                        serverLevel.playSound(null, soundPos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.55F, 1.3F);
                    }
                } else {
                    this.turretDamage *= 1.45F * curtainBonus;
                    this.fireSeconds = Math.max(this.fireSeconds, hit.curtainSupercharge() ? 7 : 5);
                    this.catalystBlazeSplash = true;
                    spawnCatalystRipple(serverLevel, fxPos, ParticleTypes.FLAME, hit.curtainSupercharge() ? 0.65 : 0.45);
                    if (!TurretConfig.muteTurretSounds()) {
                        serverLevel.playSound(null, soundPos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.45F, 1.35F);
                    }
                }
            }
            case SOUL -> {
                this.turretDamage *= 1.75F * curtainBonus;
                this.soulBurningLevel = Math.max(this.soulBurningLevel, hit.curtainSupercharge() ? 8 : 6);
                this.damageKind = DamageKind.MAGIC;
                spawnCatalystRipple(serverLevel, fxPos, ParticleTypes.SOUL_FIRE_FLAME, hit.curtainSupercharge() ? 0.68 : 0.48);
                if (!TurretConfig.muteTurretSounds()) {
                    serverLevel.playSound(null, soundPos, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 0.65F, 1.35F);
                }
            }
            case VOLT -> {
                this.turretDamage *= 1.25F * curtainBonus;
                this.lightningChainCount += hit.curtainSupercharge() ? 3 : 2;
                this.paralysisTicks = Math.max(this.paralysisTicks, hit.curtainSupercharge() ? 45 : 35);
                this.damageKind = DamageKind.LIGHTNING;
                spawnCatalystRipple(serverLevel, fxPos, ParticleTypes.ELECTRIC_SPARK, hit.curtainSupercharge() ? 0.68 : 0.48);
                if (!TurretConfig.muteTurretSounds()) {
                    serverLevel.playSound(null, soundPos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.55F, 1.65F);
                }
            }
            case FROST -> {
                this.turretDamage *= 1.20F * curtainBonus;
                this.dryIceLevel = Math.max(this.dryIceLevel, hit.curtainSupercharge() ? 3 : 2);
                this.hypothermiaLevel = Math.max(this.hypothermiaLevel, 1);
                spawnCatalystRipple(serverLevel, fxPos, ParticleTypes.SNOWFLAKE, hit.curtainSupercharge() ? 0.65 : 0.45);
                if (!TurretConfig.muteTurretSounds()) {
                    serverLevel.playSound(null, soundPos, SoundEvents.POWDER_SNOW_PLACE, SoundSource.BLOCKS, 0.6F, 1.45F);
                }
            }
        }
        this.entityData.set(DATA_CATALYST_MASK, nextMask);
    }

    /**
     * Emits a crisp 3D circular ripple ring perpendicular to the projectile's flight vector
     * right at the Dome/Curtain entry point so players see the exact moment a shot energizes!
     */
    private void spawnCatalystRipple(ServerLevel level, Vec3 center, net.minecraft.core.particles.ParticleOptions particle, double radius) {
        Vec3 dir = this.getDeltaMovement();
        if (dir.lengthSqr() < 1.0E-5) {
            dir = new Vec3(0.0, 0.0, 1.0);
        } else {
            dir = dir.normalize();
        }
        Vec3 ref = Math.abs(dir.y) > 0.9 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
        Vec3 u = dir.cross(ref).normalize();
        Vec3 v = dir.cross(u).normalize();
        int points = 12;
        for (int i = 0; i < points; i++) {
            double ang = (i / (double) points) * Math.PI * 2.0;
            Vec3 offset = u.scale(Math.cos(ang) * radius).add(v.scale(Math.sin(ang) * radius));
            level.sendParticles(particle, center.x + offset.x, center.y + offset.y, center.z + offset.z,
                    1, 0.02, 0.02, 0.02, 0.015);
        }
    }

    private void steerTowardTarget(ServerLevel serverLevel) {
        LivingEntity target = resolveHomingTarget(serverLevel);
        if (target == null) {
            return;
        }
        Vec3 aimPoint = new Vec3(target.getX(), target.getY() + target.getBbHeight() * 0.7, target.getZ());
        Vec3 delta = aimPoint.subtract(this.position());
        double lenSqr = delta.lengthSqr();
        if (lenSqr < 1.0E-4) {
            return;
        }
        Vec3 vel = delta.scale(homingSpeed / Math.sqrt(lenSqr));
        this.setDeltaMovement(vel);
        double horiz = Math.sqrt(vel.x * vel.x + vel.z * vel.z);
        this.setYRot((float) (Mth.atan2(vel.x, vel.z) * (180.0 / Math.PI)));
        this.setXRot((float) (Mth.atan2(vel.y, horiz) * (180.0 / Math.PI)));
        this.needsSync = true;
        this.homingUpdatesDone++;
    }

    @Nullable
    private LivingEntity resolveHomingTarget(ServerLevel serverLevel) {
        if (homingTargetId >= 0) {
            Entity existing = serverLevel.getEntity(homingTargetId);
            if (existing instanceof LivingEntity living && living.isAlive() && !living.isRemoved() && canDamageTarget(living)) {
                return living;
            }
        }
        if (homingRetargetRadius <= 0.0) {
            return null;
        }
        AABB search = this.getBoundingBox().inflate(homingRetargetRadius);
        List<LivingEntity> nearby = serverLevel.getEntitiesOfClass(LivingEntity.class, search,
                e -> e.isAlive() && !e.isRemoved() && canDamageTarget(e));
        LivingEntity best = nearby.stream()
                .min(Comparator.comparingDouble(this::distanceToSqr))
                .orElse(null);
        this.homingTargetId = best != null ? best.getId() : -1;
        return best;
    }

    private boolean isShooterHostile() {
        return this.getOwner() instanceof BaseTurretEntity turret && turret.getDefinition().hostile();
    }

    private boolean canDamageTarget(Entity target) {
        if (target == this.getOwner()) {
            return false;
        }
        boolean hostileShooter = isShooterHostile();
        if (target instanceof AmethystCageEntity cage) {
            return cage.isHostileCage() != hostileShooter;
        }
        if (hostileShooter) {
            if (target instanceof BaseTurretEntity other && other.getDefinition().hostile()) {
                return false;
            }
            if (target instanceof Player player && (player.isCreative() || player.isSpectator())) {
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

        if (amethystCageMode > 0) {
            boolean hostileCage = (amethystCageMode == 2);
            BaseTurretEntity ownerTurret = owner instanceof BaseTurretEntity t ? t : null;
            if (hostileCage && living.isBlocking()) {
                // Shield counterplay: crystal forms empty at the block impact point instead of trapping player!
                AmethystCageEntity.spawnCage(serverLevel, ownerTurret, null, result.getLocation(), true, amethystCageDamage, 0.0);
            } else {
                living.hurtServer(serverLevel, projectileDamage(serverLevel.damageSources().magic()), 1.0F);
                AmethystCageEntity.spawnCage(serverLevel, ownerTurret, living, living.position(), hostileCage, amethystCageDamage, lifesteal, arcanePrism);
            }
            spawnImpactBurst(serverLevel, living.getX(), living.getY() + living.getBbHeight() * 0.5, living.getZ());
            this.discard();
            return;
        }

        if (hoverSawMode > 0) {
            if (!hoverSawActive) {
                hoverSawActive = true;
                hoverSawTickCounter = 10; // Trigger first slice immediately
                this.setDeltaMovement(Vec3.ZERO);
                this.needsSync = true;
            }
            return;
        }

        if (plasmaBlastRadius > 0.0) {
            detonatePlasmaBlast(serverLevel, result.getLocation(), living);
            if (this.pierceRemaining > 0) {
                this.pierceRemaining--;
            } else {
                this.discard();
            }
            return;
        }

        if (sentryBlastRadius > 0.0) {
            detonateSentryShell(serverLevel, result.getLocation(), living);
            if (this.pierceRemaining > 0) {
                this.pierceRemaining--;
            } else {
                this.discard();
            }
            return;
        }

        if (fireworkBurstRadius > 0.0) {
            detonateFirework(serverLevel, result.getLocation());
            if (this.pierceRemaining > 0) {
                this.pierceRemaining--;
            } else {
                this.discard();
            }
            return;
        }

        if (iceFrostTier > 0) {
            if (thermalSteam) {
                detonateThermalSteam(serverLevel, result.getLocation());
            } else if (iceFrostTier == 1) {
                if (bypassInvulnerableFrames) {
                    living.setInvulnerableTime(0);
                }
                boolean damaged = living.hurtServer(serverLevel, buildDamageSource(serverLevel, owner), turretDamage);
                if (bypassInvulnerableFrames && living.isAlive()) {
                    living.setInvulnerableTime(0);
                }
                if (damaged) {
                    applyOnHitEffects(serverLevel, living, owner);
                }
                detonateIceLevel1(serverLevel, result.getLocation());
            } else {
                detonateIceHeavy(serverLevel, result.getLocation());
            }
            if (this.pierceRemaining > 0) {
                this.pierceRemaining--;
            } else {
                this.discard();
            }
            return;
        }

        if (stickyBombLevel > 0 && stickyBombFixedDmg > 0.0) {
            BaseTurretEntity ownerTurret = owner instanceof BaseTurretEntity t ? t : null;
            com.silenceturrets.effect.StickyBombMobEffect.attachBomb(living, ownerTurret, stickyBombFixedDmg, stickyBombPctDmg);
            if (ownerTurret != null && lifesteal > 0.0 && ownerTurret.isAlive()) {
                ownerTurret.heal((float) lifesteal);
            }
            spawnImpactBurst(serverLevel, living.getX(), living.getY() + living.getBbHeight() * 0.5, living.getZ());
            this.discard();
            return;
        }

        if (hellraiserHatredStep > 0) {
            int existingHatred = 0;
            if (ModContent.HATRED != null) {
                MobEffectInstance cur = living.getEffect(ModContent.HATRED);
                if (cur != null) existingHatred = cur.getAmplifier();
            }
            float ramped = (float) Math.min(hellraiserMaxDamage, turretDamage + (existingHatred / 2.0));
            living.setInvulnerableTime(0);
            boolean damaged = living.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(this, owner != null ? owner : this), ramped);
            living.setInvulnerableTime(0);
            if (damaged) {
                living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
                if (ModContent.HATRED != null) {
                    living.addEffect(new MobEffectInstance(ModContent.HATRED, 200, Math.min(100, existingHatred + hellraiserHatredStep)));
                }
                if (owner instanceof BaseTurretEntity turret) {
                    if (living instanceof net.minecraft.world.entity.Mob m) {
                        m.setTarget(turret);
                    }
                    double totalHeal = hellraiserSelfHeal + lifesteal;
                    if (totalHeal > 0.0 && turret.isAlive()) {
                        turret.heal((float) totalHeal);
                    }
                    turret.notifyTargetHit(serverLevel, living, ramped);
                    if (!living.isAlive()) {
                        turret.onTurretKill(serverLevel, living);
                    }
                }
                serverLevel.sendParticles(ParticleTypes.LAVA, living.getX(), living.getY() + living.getBbHeight() * 0.5,
                        living.getZ(), 8, 0.25, 0.3, 0.25, 0.06);
            }
            this.discard();
            return;
        }

        if (cloudLift) {
            detonateCloudBurst(serverLevel, result.getLocation(), living);
            this.discard();
            return;
        }

        if (eagleOrbitalTarget != null) {
            detonateEagleOrbital(serverLevel, result.getLocation());
            this.discard();
            return;
        }

        if (sparkyBlastRadius > 0.0) {
            detonateSparkyBlast(serverLevel, result.getLocation());
            this.discard();
            return;
        }

        if (scattershotConeCount > 0) {
            living.setInvulnerableTime(0);
            if (living.hurtServer(serverLevel, buildDamageSource(serverLevel, owner), turretDamage)) {
                applyOnHitEffects(serverLevel, living, owner);
            }
            if (living.isAlive()) {
                living.setInvulnerableTime(0);
            }
            detonateScattershotCone(serverLevel, result.getLocation(), this.getDeltaMovement(), living);
            this.discard();
            return;
        }

        if (ricochetBouncesLeft > 0) {
            ricochetHitIds.add(living.getId());
            living.setInvulnerableTime(0);
            if (living.hurtServer(serverLevel, buildDamageSource(serverLevel, owner), turretDamage)) {
                applyOnHitEffects(serverLevel, living, owner);
            }
            if (living.isAlive()) {
                living.setInvulnerableTime(0);
            }
            if (tryRicochetToNext(serverLevel, living)) {
                return;
            }
            this.discard();
            return;
        }

        if (mortarSplashRadius > 0.0) {
            detonateMortar(serverLevel, result.getLocation());
            this.discard();
            return;
        }

        if (hurricaneFloatTicks > 0) {
            double flightMult = Math.min(4.0, 0.5 * Math.pow(1.4 + 0.08 * this.tickCount, 2.0));
            float scaledDmg = (float) (turretDamage * flightMult);
            if (bypassInvulnerableFrames) {
                living.setInvulnerableTime(0);
            }
            boolean damaged = living.hurtServer(serverLevel, buildDamageSource(serverLevel, owner), scaledDmg);
            if (bypassInvulnerableFrames && living.isAlive()) {
                living.setInvulnerableTime(0);
            }
            if (damaged) {
                if (!(living instanceof Player)) {
                    TempZeroGravity.apply(serverLevel, living, hurricaneFloatTicks);
                    Vec3 vel = this.getDeltaMovement();
                    double hpScale = Math.max(0.25, 1.0 - (living.getMaxHealth() / 70.0) * 0.25);
                    double kbScale = 1.0 + turretKnockback * 0.5;
                    double mult = hpScale * kbScale;
                    living.setDeltaMovement(vel.x * mult, Math.max(0.18, vel.y * mult + 0.12), vel.z * mult);
                    living.needsSync = true;
                }
                // Apply secondary chip effects (fire/dryIce/frailty/lifesteal) without double-pushing
                int savedKb = this.turretKnockback;
                this.turretKnockback = 0;
                applyOnHitEffects(serverLevel, living, owner);
                this.turretKnockback = savedKb;
                serverLevel.sendParticles(ParticleTypes.CRIT, living.getX(), living.getY() + living.getBbHeight() * 0.5,
                        living.getZ(), 6, 0.2, 0.2, 0.2, 0.25);
                if (flightMult >= 2.5) {
                    serverLevel.sendParticles(ParticleTypes.GUST, living.getX(), living.getY() + living.getBbHeight() * 0.5,
                            living.getZ(), 2, 0.25, 0.25, 0.25, 0.05);
                }
                if (!TurretConfig.muteTurretSounds()) {
                    serverLevel.playSound(null, living.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG,
                            SoundSource.BLOCKS, 0.75F, (float) (0.9 + flightMult * 0.1));
                }
            }
            if (this.pierceRemaining > 0) {
                this.pierceRemaining--;
                this.homingMaxUpdates = this.homingUpdatesDone; // Stop homing once pierced
            } else {
                this.discard();
            }
            return;
        }

        if (bypassInvulnerableFrames) {
            living.setInvulnerableTime(0);
        }
        boolean damaged = living.hurtServer(serverLevel, buildDamageSource(serverLevel, owner), turretDamage);
        if (bypassInvulnerableFrames && living.isAlive()) {
            living.setInvulnerableTime(0);
        }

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

    /**
     * Faithful zero-block-destruction Firework Launcher detonation:
     * - Triggers vanilla NONE explosion VFX/SFX at impact point
     * - Deals i-frame-bypassing explosion damage across 1.75-block radius (so triple salvos never lose hits)
     * - Propagates Dry Ice, Fire/Incineration, and Frailty chip effects across all affected enemies
     */
    private void tickHoverSaw(ServerLevel serverLevel) {
        if (!hoverSawActive) {
            if (this.tickCount > maxLifeTicks) {
                this.discard();
                return;
            }
            AABB detect = this.getBoundingBox().inflate(hoverSawMode == 2 ? 2.0 : 2.1);
            List<LivingEntity> found = serverLevel.getEntitiesOfClass(LivingEntity.class, detect,
                    e -> e.isAlive() && canDamageTarget(e));
            if (!found.isEmpty()) {
                hoverSawActive = true;
                hoverSawTickCounter = 10;
                this.setDeltaMovement(Vec3.ZERO);
                this.needsSync = true;
            }
            return;
        }

        this.setDeltaMovement(Vec3.ZERO);
        hoverSawTickCounter++;
        if (hoverSawTickCounter < 10) {
            return;
        }
        hoverSawTickCounter = 0;

        Entity owner = this.getOwner();
        double sliceRadius = hoverSawMode == 2 ? 1.65 : 1.85;
        AABB sliceBox = this.getBoundingBox().inflate(sliceRadius);
        for (LivingEntity mob : serverLevel.getEntitiesOfClass(LivingEntity.class, sliceBox)) {
            if (!mob.isAlive() || !canDamageTarget(mob)) {
                continue;
            }
            mob.setInvulnerableTime(0);
            DamageSource src = hoverSawMode == 2
                    ? projectileDamage(serverLevel.damageSources().lightningBolt())
                    : projectileDamage(serverLevel.damageSources().generic());
            if (mob.hurtServer(serverLevel, src, turretDamage)) {
                if (hoverSawMode == 1) {
                    mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 24, 1));
                } else {
                    int paraTicks = (int) Math.max(0.0, 7.0 - mob.getMaxHealth() / 20.0);
                    if (paraTicks > 0 && ModContent.PARALYSIS != null) {
                        mob.addEffect(new MobEffectInstance(ModContent.PARALYSIS, paraTicks, 0));
                    }
                    mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20, 0));
                }
                if (dryIceLevel > 0) {
                    mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, Math.min(3, dryIceLevel - 1)));
                }
                if (fireSeconds > 0) {
                    mob.igniteForSeconds(fireSeconds);
                }
                if (frailtyPercent > 0 && ModContent.FRAILTY != null) {
                    mob.addEffect(new MobEffectInstance(ModContent.FRAILTY, 80, frailtyPercent - 1));
                }
                if (owner instanceof BaseTurretEntity turret) {
                    if (lifesteal > 0.0 && turret.isAlive()) {
                        turret.heal((float) lifesteal);
                    }
                    turret.notifyTargetHit(serverLevel, mob, turretDamage);
                    if (!mob.isAlive()) {
                        turret.onTurretKill(serverLevel, mob);
                    }
                }
            }
            mob.setInvulnerableTime(0);
        }

        ParticleOptions slash = hoverSawMode == 2 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.SWEEP_ATTACK;
        serverLevel.sendParticles(slash, this.getX(), this.getY() + 0.1, this.getZ(),
                hoverSawMode == 2 ? 8 : 2, 0.7, 0.2, 0.7, 0.06);

        hoverSawCutsLeft--;
        if (hoverSawCutsLeft <= 0) {
            if (hoverSawMode == 1 && explosiveRatio > 0.0F) {
                float finishDmg = turretDamage * 3.0F * explosiveRatio;
                AABB blast = this.getBoundingBox().inflate(2.5);
                for (LivingEntity mob : serverLevel.getEntitiesOfClass(LivingEntity.class, blast)) {
                    if (mob.isAlive() && canDamageTarget(mob)) {
                        mob.setInvulnerableTime(0);
                        mob.hurtServer(serverLevel, serverLevel.damageSources().explosion(this, owner != null ? owner : this), finishDmg);
                    }
                }
                if (!TurretConfig.muteTurretSounds()) {
                    serverLevel.explode(this, this.getX(), this.getY(), this.getZ(), 0.0F, false, Level.ExplosionInteraction.NONE);
                }
            }
            this.discard();
        }
    }

    private void detonatePlasmaBlast(ServerLevel serverLevel, Vec3 impactPos, @Nullable LivingEntity directTarget) {
        Entity owner = this.getOwner();
        AABB area = new AABB(impactPos, impactPos).inflate(plasmaBlastRadius);
        for (LivingEntity mob : serverLevel.getEntitiesOfClass(LivingEntity.class, area)) {
            if (!mob.isAlive() || !canDamageTarget(mob)) {
                continue;
            }
            boolean isDirect = (mob == directTarget);
            mob.setInvulnerableTime(0);
            if (mob.hurtServer(serverLevel, projectileDamage(serverLevel.damageSources().lightningBolt()), turretDamage)) {
                double paraBase = turretDamage * (isDirect ? 2.7 : 2.0) - mob.getMaxHealth() / 6.0;
                int paraTicks = (int) Math.round(paraBase * (1.0 + electricParaBonus));
                if (paraTicks > 0 && ModContent.PARALYSIS != null) {
                    mob.addEffect(new MobEffectInstance(ModContent.PARALYSIS, paraTicks, 5));
                }
                int weakTicks = (int) Math.round((isDirect ? 32.0 : 20.0) * (1.0 + (isDirect ? 1.0 : 2.0) * electricParaBonus));
                mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, weakTicks, isDirect ? 1 : 0));
                if (owner instanceof BaseTurretEntity turret) {
                    if (mob instanceof net.minecraft.world.entity.Mob m) {
                        m.setTarget(turret);
                    }
                    if (isDirect && lifesteal > 0.0 && turret.isAlive()) {
                        turret.heal((float) lifesteal);
                    }
                    turret.notifyTargetHit(serverLevel, mob, turretDamage);
                    if (!mob.isAlive()) {
                        turret.onTurretKill(serverLevel, mob);
                    }
                }
            }
            mob.setInvulnerableTime(0);
        }
        if (lightningChainCount > 0 && directTarget != null) {
            triggerLightningChain(serverLevel, directTarget, owner, lightningChainCount, turretDamage * 0.5F, electricParaBonus);
        }
        serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, impactPos.x, impactPos.y + 0.25, impactPos.z,
                22, plasmaBlastRadius * 0.45, 0.5, plasmaBlastRadius * 0.45, 0.14);
        serverLevel.sendParticles(ParticleTypes.END_ROD, impactPos.x, impactPos.y + 0.25, impactPos.z,
                8, plasmaBlastRadius * 0.3, 0.35, plasmaBlastRadius * 0.3, 0.08);
        if (!TurretConfig.muteTurretSounds()) {
            serverLevel.playSound(null, this.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.BLOCKS, 0.55F, 1.35F);
        }
    }

    private void triggerLightningChain(ServerLevel serverLevel, LivingEntity originTarget, @Nullable Entity owner,
                                       int maxChains, float chainDmg, double paraBonus) {
        Vec3 from = originTarget.getBoundingBox().getCenter();
        List<LivingEntity> nearby = serverLevel.getEntitiesOfClass(LivingEntity.class,
                        originTarget.getBoundingBox().inflate(4.5),
                        e -> e != originTarget && e.isAlive() && canDamageTarget(e))
                .stream()
                .sorted(Comparator.comparingDouble(originTarget::distanceToSqr))
                .limit(maxChains)
                .toList();
        for (LivingEntity next : nearby) {
            next.setInvulnerableTime(0);
            if (next.hurtServer(serverLevel, projectileDamage(serverLevel.damageSources().lightningBolt()), chainDmg)) {
                int paraTicks = (int) Math.round((chainDmg * 2.5 - next.getMaxHealth() / 15.0) * (1.0 + paraBonus));
                if (paraTicks > 0 && ModContent.PARALYSIS != null) {
                    next.addEffect(new MobEffectInstance(ModContent.PARALYSIS, paraTicks, 5));
                }
                next.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, (int) Math.round(12.0 * (1.0 + 2.0 * paraBonus)), 0));
                if (owner instanceof BaseTurretEntity turret) {
                    turret.notifyTargetHit(serverLevel, next, chainDmg);
                    if (!next.isAlive()) {
                        turret.onTurretKill(serverLevel, next);
                    }
                }
            }
            next.setInvulnerableTime(0);
            Vec3 to = next.getBoundingBox().getCenter();
            for (int step = 1; step <= 5; step++) {
                Vec3 pt = from.lerp(to, step / 5.0);
                serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, pt.x, pt.y, pt.z, 1, 0.05, 0.05, 0.05, 0.01);
            }
        }
    }

    private void detonateSentryShell(ServerLevel serverLevel, Vec3 impactPos, @Nullable LivingEntity directTarget) {
        Entity owner = this.getOwner();
        if (directTarget != null && turretDamage > 0.0F) {
            boolean blocked = sentryHostileShieldBlock && directTarget.isBlocking();
            if (!blocked) {
                directTarget.setInvulnerableTime(0);
                if (directTarget.hurtServer(serverLevel, serverLevel.damageSources().arrow(this, owner != null ? owner : this), turretDamage)) {
                    applyOnHitEffects(serverLevel, directTarget, owner);
                }
                directTarget.setInvulnerableTime(0);
            }
        }
        if (!TurretConfig.muteTurretSounds()) {
            serverLevel.explode(this, impactPos.x, impactPos.y, impactPos.z, 0.0F, false, Level.ExplosionInteraction.NONE);
        }
        serverLevel.sendParticles(ParticleTypes.EXPLOSION, impactPos.x, impactPos.y + 0.15, impactPos.z, 2, 0.3, 0.3, 0.3, 0.02);

        AABB blast = new AABB(impactPos, impactPos).inflate(sentryBlastRadius);
        for (LivingEntity mob : serverLevel.getEntitiesOfClass(LivingEntity.class, blast)) {
            if (!mob.isAlive() || !canDamageTarget(mob)) {
                continue;
            }
            if (sentryHostileShieldBlock && mob.isBlocking()) {
                continue;
            }
            mob.setInvulnerableTime(0);
            if (mob.hurtServer(serverLevel, serverLevel.damageSources().explosion(this, owner != null ? owner : this), sentryBlastDamage)) {
                if (owner instanceof BaseTurretEntity turret) {
                    turret.notifyTargetHit(serverLevel, mob, sentryBlastDamage);
                    if (!mob.isAlive()) {
                        turret.onTurretKill(serverLevel, mob);
                    }
                }
            }
            mob.setInvulnerableTime(0);
        }
    }

    private void detonateFirework(ServerLevel serverLevel, Vec3 impactPos) {
        Entity owner = this.getOwner();
        if (!TurretConfig.muteTurretSounds()) {
            serverLevel.explode(this, impactPos.x, impactPos.y, impactPos.z, 0.0F, false, Level.ExplosionInteraction.NONE);
        }
        ParticleOptions burstParticle = getStyle() == ProjectileStyle.TORPEDO ? ParticleTypes.BUBBLE_POP : ParticleTypes.FIREWORK;
        int sparkCount = getStyle() == ProjectileStyle.LARGE_FIREWORK ? 12 : (getStyle() == ProjectileStyle.TORPEDO ? 14 : 7);
        serverLevel.sendParticles(burstParticle, impactPos.x, impactPos.y + 0.1, impactPos.z,
                sparkCount, 0.35, 0.35, 0.35, 0.14);

        AABB blast = new AABB(impactPos, impactPos).inflate(fireworkBurstRadius);
        for (LivingEntity mob : serverLevel.getEntitiesOfClass(LivingEntity.class, blast)) {
            if (!mob.isAlive() || !canDamageTarget(mob)) {
                continue;
            }
            // Bypass 10-tick damage invulnerability so multi-rocket firework salvos deal full damage
            mob.setInvulnerableTime(0);
            boolean hit = mob.hurtServer(serverLevel, serverLevel.damageSources().explosion(this, owner != null ? owner : this), turretDamage);
            if (!hit) {
                continue;
            }
            if (turretKnockback > 0) {
                Vec3 push = mob.position().subtract(impactPos).multiply(1.0, 0.0, 1.0);
                if (push.lengthSqr() > 1.0E-4) {
                    push = push.normalize();
                    mob.push(push.x * turretKnockback * 0.3, 0.18, push.z * turretKnockback * 0.3);
                }
            }
            if (dryIceLevel > 0) {
                if (ModContent.HYPOTHERMIA != null) {
                    mob.addEffect(new MobEffectInstance(ModContent.HYPOTHERMIA, 200, Math.min(2, dryIceLevel - 1)));
                }
                mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, Math.min(3, dryIceLevel - 1)));
                mob.extinguishFire();
            } else if (fireSeconds > 0) {
                mob.igniteForSeconds(fireSeconds);
                if (ModContent.INCINERATION != null) {
                    mob.addEffect(new MobEffectInstance(ModContent.INCINERATION, 200, 0));
                }
            }
            if (frailtyPercent > 0 && ModContent.FRAILTY != null) {
                mob.addEffect(new MobEffectInstance(ModContent.FRAILTY, 100, frailtyPercent - 1));
            }
            if (owner instanceof BaseTurretEntity turret) {
                if (lifesteal > 0.0 && turret.isAlive()) {
                    turret.heal((float) lifesteal);
                }
                turret.notifyTargetHit(serverLevel, mob, turretDamage);
                if (!mob.isAlive()) {
                    turret.onTurretKill(serverLevel, mob);
                }
            }
        }
        // Phase 3 Thermal Core synergy: Firework rockets leave a 4-pulse Cluster Napalm Fire Zone!
        if (napalmZone && owner instanceof BaseTurretEntity turret) {
            float napalmTickDmg = Math.max(2.0F, turretDamage * 0.24F);
            Vec3 center = impactPos;
            for (int pulse = 1; pulse <= 4; pulse++) {
                turret.scheduleDelayedAction(pulse * 18, () -> {
                    serverLevel.sendParticles(ParticleTypes.FLAME, center.x, center.y + 0.15, center.z, 14, 1.6, 0.25, 1.6, 0.03);
                    serverLevel.sendParticles(ParticleTypes.LAVA, center.x, center.y + 0.2, center.z, 5, 1.4, 0.2, 1.4, 0.04);
                    AABB zone = new AABB(center, center).inflate(3.2, 1.6, 3.2);
                    for (LivingEntity victim : serverLevel.getEntitiesOfClass(LivingEntity.class, zone)) {
                        if (!victim.isAlive() || victim instanceof Player) {
                            continue;
                        }
                        if (victim instanceof BaseTurretEntity t && !t.getDefinition().hostile() && !t.getDefinition().trainingDummy()) {
                            continue;
                        }
                        if (!(victim instanceof net.minecraft.world.entity.monster.Enemy) && !(victim instanceof BaseTurretEntity)) {
                            continue;
                        }
                        victim.igniteForSeconds(3);
                        if (ModContent.INCINERATION != null) {
                            victim.addEffect(new MobEffectInstance(ModContent.INCINERATION, 80, 0));
                        }
                        victim.setInvulnerableTime(0);
                        if (victim.hurtServer(serverLevel, serverLevel.damageSources().onFire(), napalmTickDmg)) {
                            ElementalReactionHandler.tryReact(serverLevel, turret, victim, napalmTickDmg, ElementalReactionHandler.Element.FIRE);
                            turret.notifyTargetHit(serverLevel, victim, napalmTickDmg);
                            if (!victim.isAlive()) {
                                turret.onTurretKill(serverLevel, victim);
                            }
                        }
                    }
                });
            }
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
            boolean hasExisting = living.hasEffect(ModContent.ACID_ETCHING);
            double ramp = (!acidRequiresExistingForRamp || hasExisting) ? acidRampAdd : 0.0;
            com.silenceturrets.effect.AcidEtchingMobEffect.applyAcid(living, acidDurationTicks, acidStacks, ramp, acidCapBonus);
            if (acidSlowAmp >= 0) {
                living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, acidDurationTicks, acidSlowAmp));
            }
            if (acidWeakAmp >= 0) {
                living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, acidDurationTicks, acidWeakAmp));
            }
        }
        if (plagueLevel > 0 && ModContent.PLAGUE != null) {
            living.addEffect(new MobEffectInstance(ModContent.PLAGUE, 200, Math.max(0, plagueLevel - 1)));
        }
        if (paralysisTicks > 0 && ModContent.PARALYSIS != null) {
            living.addEffect(new MobEffectInstance(ModContent.PARALYSIS, paralysisTicks, 0));
        }
        if (this.damageKind == DamageKind.LIGHTNING && (electricWeakTicks > 0 || electricMaxHpDivisor > 0.0)) {
            int dynPara = (int) Math.round((turretDamage * 3.5 - living.getMaxHealth() / electricMaxHpDivisor) * (1.0 + electricParaBonus));
            if (dynPara > 0 && ModContent.PARALYSIS != null) {
                living.addEffect(new MobEffectInstance(ModContent.PARALYSIS, dynPara, 5));
            }
            if (electricWeakTicks > 0) {
                int wTicks = (int) Math.round(electricWeakTicks * (1.0 + 2.0 * electricParaBonus));
                living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, wTicks, electricWeakAmp));
            }
        }
        if (lightningChainCount > 0) {
            triggerLightningChain(serverLevel, living, owner, lightningChainCount, turretDamage * 0.5F, electricParaBonus);
        }
        if (soulBurningLevel > 0 && ModContent.SOUL_BURNING != null) {
            MobEffectInstance cur = living.getEffect(ModContent.SOUL_BURNING);
            int nextAmp = cur != null ? Math.min(soulBurningCap, cur.getAmplifier() + soulBurningLevel) : Math.min(soulBurningCap, soulBurningLevel - 1);
            living.addEffect(new MobEffectInstance(ModContent.SOUL_BURNING, 120, Math.max(0, nextAmp)));
            if (swarmSoulSplit) {
                com.silenceturrets.effect.SoulBurningMobEffect.markSwarmSoul(living);
            }
            if (soulSlowAmp >= 0) {
                living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 120, soulSlowAmp));
            }
        }
        // Phase 3 Arcane Prism universal synergy: 12% mini spatial recall warp on non-Amethyst turrets!
        if (arcanePrism && amethystCageMode == 0 && living.getMaxHealth() < 80.0F && !(living instanceof Player)
                && serverLevel.getRandom().nextDouble() < 0.12) {
            Vec3 away = owner != null
                    ? living.position().subtract(owner.position()).multiply(1.0, 0.0, 1.0)
                    : this.getDeltaMovement().multiply(1.0, 0.0, 1.0);
            if (away.lengthSqr() > 1.0E-4) {
                away = away.normalize();
                double nx = living.getX() + away.x * 2.8;
                double nz = living.getZ() + away.z * 2.8;
                serverLevel.sendParticles(ParticleTypes.PORTAL, living.getX(), living.getY() + 0.8, living.getZ(), 10, 0.3, 0.4, 0.3, 0.1);
                living.teleportTo(nx, living.getY(), nz);
                serverLevel.sendParticles(ParticleTypes.PORTAL, nx, living.getY() + 0.8, nz, 10, 0.3, 0.4, 0.3, 0.1);
            }
        }
        if (stickyBombLevel > 0 && ModContent.STICKY_BOMB != null) {
            BaseTurretEntity ownerTurret = owner instanceof BaseTurretEntity t ? t : null;
            com.silenceturrets.effect.StickyBombMobEffect.attachBomb(living, ownerTurret, 2.4, 0.008);
        }
        if (candyPop) {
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
        if (catalystBlazeSplash) {
            float flameSplash = turretDamage * 0.30F;
            for (LivingEntity nearby : serverLevel.getEntitiesOfClass(LivingEntity.class, living.getBoundingBox().inflate(1.6))) {
                if (nearby != living && nearby.isAlive() && canDamageTarget(nearby)) {
                    nearby.setInvulnerableTime(0);
                    nearby.hurtServer(serverLevel, serverLevel.damageSources().onFire(), flameSplash);
                    nearby.igniteForSeconds(3);
                    if (!nearby.isAlive() && owner instanceof BaseTurretEntity turret) {
                        turret.onTurretKill(serverLevel, nearby);
                    }
                }
            }
            serverLevel.sendParticles(ParticleTypes.FLAME, living.getX(), living.getY() + 0.5, living.getZ(), 8, 0.45, 0.35, 0.45, 0.05);
        }
        if (catalystSteam) {
            living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
            serverLevel.sendParticles(ParticleTypes.CLOUD, living.getX(), living.getY() + 0.5, living.getZ(), 10, 0.5, 0.4, 0.5, 0.08);
        }
        if (alchemyConcoction && ModContent.STICKY_BOMB != null) {
            BaseTurretEntity ownerTurret = owner instanceof BaseTurretEntity t ? t : null;
            living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 0));
            if (ModContent.FRAILTY != null) {
                living.addEffect(new MobEffectInstance(ModContent.FRAILTY, 120, 2));
            }
            com.silenceturrets.effect.StickyBombMobEffect.attachBomb(living, ownerTurret, Math.max(4.0, turretDamage * 0.5), 0.12);
            serverLevel.sendParticles(ParticleTypes.WITCH, living.getX(), living.getY() + 0.6, living.getZ(), 12, 0.45, 0.4, 0.45, 0.06);
        }
        // Trigger Cross-Faction Elemental Reactions!
        BaseTurretEntity ownerTurretForReact = owner instanceof BaseTurretEntity t ? t : null;
        ElementalReactionHandler.Element reactElem = resolveReactionElement();
        if (reactElem != null) {
            ElementalReactionHandler.tryReact(serverLevel, ownerTurretForReact, living, turretDamage, reactElem);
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

    /**
     * Authentic Lv1 Ice Cannon impact (BXJNPaJZProcedure):
     * - 2.5-block i-frame-bypassing FREEZE splash
     * - Progressive Slowness escalation: no Slowness -> Slowness I (60t), already Slowed -> Slowness II (100t)
     * - Extinguishes fire + 16 snowflake burst particles
     */
    /**
     * Phase 3 Thermal Core Transformation: Ice Cannon -> High-Pressure Steam Mortar!
     * Detonates a 3.8-4.4 block scalding steam wave dealing 1.35x magic steam damage,
     * Blinding + applying Frailty II, and detonating Thermal Shock on chilled foes!
     */
    private void detonateThermalSteam(ServerLevel serverLevel, Vec3 impactPos) {
        Entity owner = this.getOwner();
        BaseTurretEntity ownerTurret = owner instanceof BaseTurretEntity t ? t : null;
        double radius = iceFrostTier >= 2 ? 4.4 : 3.8;
        float steamDmg = turretDamage * 1.35F;

        serverLevel.sendParticles(ParticleTypes.CLOUD, impactPos.x, impactPos.y + 0.4, impactPos.z, 26, radius * 0.45, 0.55, radius * 0.45, 0.08);
        serverLevel.sendParticles(ParticleTypes.FLAME, impactPos.x, impactPos.y + 0.3, impactPos.z, 16, radius * 0.35, 0.35, radius * 0.35, 0.06);
        if (!TurretConfig.muteTurretSounds()) {
            serverLevel.playSound(null, BlockPos.containing(impactPos), SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 1.35F, 1.15F);
        }

        AABB area = new AABB(impactPos, impactPos).inflate(radius);
        for (LivingEntity mob : serverLevel.getEntitiesOfClass(LivingEntity.class, area)) {
            if (!mob.isAlive() || !canDamageTarget(mob)) {
                continue;
            }
            mob.setInvulnerableTime(0);
            boolean hit = mob.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(this, owner != null ? owner : this), steamDmg);
            mob.setInvulnerableTime(0);
            if (hit) {
                mob.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 70, 0));
                if (ModContent.FRAILTY != null) {
                    mob.addEffect(new MobEffectInstance(ModContent.FRAILTY, 80, 1));
                }
                mob.igniteForSeconds(Math.max(3, fireSeconds));
                ElementalReactionHandler.tryReact(serverLevel, ownerTurret, mob, steamDmg, ElementalReactionHandler.Element.FIRE);
                if (ownerTurret != null) {
                    if (lifesteal > 0.0 && ownerTurret.isAlive()) {
                        ownerTurret.heal((float) lifesteal);
                    }
                    ownerTurret.notifyTargetHit(serverLevel, mob, steamDmg);
                    if (!mob.isAlive()) {
                        ownerTurret.onTurretKill(serverLevel, mob);
                    }
                }
            }
        }
    }

    private void detonateIceLevel1(ServerLevel serverLevel, Vec3 impactPos) {
        Entity owner = this.getOwner();
        float splashDmg = (float) Math.max(1.0, iceSplashMultiplier);
        AABB splash = new AABB(impactPos, impactPos).inflate(2.5);
        for (LivingEntity mob : serverLevel.getEntitiesOfClass(LivingEntity.class, splash)) {
            if (!mob.isAlive() || !canDamageTarget(mob)) {
                continue;
            }
            mob.setInvulnerableTime(0);
            mob.hurtServer(serverLevel, projectileDamage(serverLevel.damageSources().freeze()), splashDmg);
            mob.setInvulnerableTime(0);
            if (mob.hasEffect(MobEffects.SLOWNESS)) {
                mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 1));
            } else {
                mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 0));
            }
            if (dryIceLevel > 0 && ModContent.HYPOTHERMIA != null) {
                mob.addEffect(new MobEffectInstance(ModContent.HYPOTHERMIA, 200, Math.min(3, dryIceLevel - 1)));
            }
            mob.extinguishFire();
            mob.setTicksFrozen(Math.max(mob.getTicksFrozen(), 40));
            if (owner instanceof BaseTurretEntity turret) {
                turret.notifyTargetHit(serverLevel, mob, splashDmg);
                if (!mob.isAlive()) {
                    turret.onTurretKill(serverLevel, mob);
                }
            }
        }
        serverLevel.sendParticles(ParticleTypes.SNOWFLAKE, impactPos.x, impactPos.y + 0.15, impactPos.z,
                16, 1.5, 0.5, 1.5, 0.05);
    }

    /**
     * Authentic Lv2 / Lv3 Ice Cannon dual-zone heavy frost detonation (BXJNP2aJZProcedure):
     * - Optional Explosives chip 1.75-block i-frame-bypassing bonus blast
     * - Inner core (1.5-block radius): full direct damage + strong directional AoE knockback + Slowness II+ (120t)
     * - Outer shockwave (1.5..2.5-block radius): FREEZE damage (1 + dryIce/2)*mult + Slowness II+ (120t)
     * - Full 2.5-block zone: Hypothermia (200t), extinguish fire, frost visual ticks, 16 snowflakes, crisp ice shatter SFX
     */
    private void detonateIceHeavy(ServerLevel serverLevel, Vec3 impactPos) {
        Entity owner = this.getOwner();

        if (explosiveRatio > 0.0F) {
            float blastDmg = turretDamage * explosiveRatio;
            AABB expArea = new AABB(impactPos, impactPos).inflate(1.75);
            for (LivingEntity mob : serverLevel.getEntitiesOfClass(LivingEntity.class, expArea)) {
                if (!mob.isAlive() || !canDamageTarget(mob)) {
                    continue;
                }
                mob.setInvulnerableTime(0);
                mob.hurtServer(serverLevel, serverLevel.damageSources().explosion(this, owner != null ? owner : this), blastDmg);
            }
            if (!TurretConfig.muteTurretSounds()) {
                serverLevel.explode(this, impactPos.x, impactPos.y, impactPos.z, 0.0F, false, Level.ExplosionInteraction.NONE);
            }
        }

        // 1. Inner core (1.5 blocks): mark core victims, apply signature AoE directional knockback & heavy slowness
        Set<Integer> coreIds = new HashSet<>();
        Vec3 flight = this.getDeltaMovement();
        Vec3 horizFlight = new Vec3(flight.x, 0.0, flight.z);
        double horizLen = horizFlight.length();
        Vec3 pushDir = horizLen > 1.0E-4 ? horizFlight.scale(1.0 / horizLen) : Vec3.ZERO;

        AABB coreBox = new AABB(impactPos, impactPos).inflate(1.5);
        for (LivingEntity mob : serverLevel.getEntitiesOfClass(LivingEntity.class, coreBox)) {
            if (!mob.isAlive() || !canDamageTarget(mob)) {
                continue;
            }
            coreIds.add(mob.getId());
            int coreSlowAmp = Math.min(4, 1 + (int) Math.ceil(dryIceLevel / 2.0));
            mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 120, coreSlowAmp));
            if (frailtyPercent > 0 && ModContent.FRAILTY != null) {
                mob.addEffect(new MobEffectInstance(ModContent.FRAILTY, 100, frailtyPercent - 1));
            }
            double kbResist = mob.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
            double kbScale = Math.min(1.85, 0.48 * (2.0 + turretKnockback) * Math.max(0.0, 1.0 - kbResist));
            if (kbScale > 0.02) {
                Vec3 dir = pushDir;
                if (dir.lengthSqr() < 1.0E-4) {
                    Vec3 radial = mob.position().subtract(impactPos).multiply(1.0, 0.0, 1.0);
                    dir = radial.lengthSqr() > 1.0E-4 ? radial.normalize() : Vec3.ZERO;
                }
                mob.push(dir.x * kbScale, Math.min(0.42, 0.22 + turretKnockback * 0.05), dir.z * kbScale);
                mob.needsSync = true;
            }
        }

        // 2. Full frost zone (2.5 blocks): core gets full damage, outer ring gets FREEZE splash; all get Hypothermia
        float outerFreezeDmg = (float) ((1.0 + dryIceLevel * 0.5) * iceSplashMultiplier);
        AABB outerBox = new AABB(impactPos, impactPos).inflate(2.5);
        for (LivingEntity mob : serverLevel.getEntitiesOfClass(LivingEntity.class, outerBox)) {
            if (!mob.isAlive() || !canDamageTarget(mob)) {
                continue;
            }
            boolean inCore = coreIds.contains(mob.getId());
            mob.setInvulnerableTime(0);
            float dealt;
            if (inCore) {
                dealt = turretDamage;
                mob.hurtServer(serverLevel, serverLevel.damageSources().arrow(this, owner != null ? owner : this), turretDamage);
            } else {
                dealt = outerFreezeDmg;
                mob.hurtServer(serverLevel, projectileDamage(serverLevel.damageSources().freeze()), outerFreezeDmg);
                int outerSlowAmp = Math.min(3, 1 + (int) Math.ceil(dryIceLevel / 3.0));
                mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 120, outerSlowAmp));
            }
            if (ModContent.HYPOTHERMIA != null) {
                int hypoAmp = inCore && dryIceLevel > 0
                        ? Math.min(3, dryIceLevel)
                        : Math.max(1, dryIceLevel - 1);
                mob.addEffect(new MobEffectInstance(ModContent.HYPOTHERMIA, 200, hypoAmp));
            }
            mob.extinguishFire();
            mob.setTicksFrozen(Math.max(mob.getTicksFrozen(), inCore ? 85 : 55));
            mob.setInvulnerableTime(0);
            if (owner instanceof BaseTurretEntity turret) {
                if (inCore && lifesteal > 0.0 && turret.isAlive()) {
                    turret.heal((float) lifesteal);
                }
                turret.notifyTargetHit(serverLevel, mob, dealt);
                if (!mob.isAlive()) {
                    turret.onTurretKill(serverLevel, mob);
                }
            }
        }

        serverLevel.sendParticles(ParticleTypes.SNOWFLAKE, impactPos.x, impactPos.y + 0.2, impactPos.z,
                16, 1.5, 0.5, 1.5, 0.05);
        if (!TurretConfig.muteTurretSounds()) {
            serverLevel.playSound(null, this.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.45F, 0.75F);
        }
    }

    /**
     * Authentic Cloud Cannon 3.5-block magic cloud burst (Cloud1aJZProcedure):
     * - Primary target takes full magic damage (7.5 * mult)
     * - All enemies within 3.5 blocks take 0.3x magic splash + LEVITATION I (100t / 5s) + differential cloud knock-up!
     */
    private void detonateCloudBurst(ServerLevel serverLevel, Vec3 impactPos, @Nullable LivingEntity primary) {
        Entity owner = this.getOwner();
        if (primary != null && primary.isAlive()) {
            primary.setInvulnerableTime(0);
            if (primary.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(this, owner != null ? owner : this), turretDamage)) {
                if (owner instanceof BaseTurretEntity turret) {
                    if (lifesteal > 0.0 && turret.isAlive()) {
                        turret.heal((float) lifesteal);
                    }
                    turret.notifyTargetHit(serverLevel, primary, turretDamage);
                    if (!primary.isAlive()) {
                        turret.onTurretKill(serverLevel, primary);
                    }
                }
            }
            primary.setInvulnerableTime(0);
        }
        float splashDmg = turretDamage * 0.3F;
        AABB area = new AABB(impactPos, impactPos).inflate(3.5);
        for (LivingEntity mob : serverLevel.getEntitiesOfClass(LivingEntity.class, area)) {
            if (!mob.isAlive() || !canDamageTarget(mob)) {
                continue;
            }
            boolean alreadyFloating = mob.hasEffect(MobEffects.LEVITATION);
            mob.setInvulnerableTime(0);
            if (mob.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(this, owner != null ? owner : this), splashDmg)) {
                mob.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 100, 0));
                Vec3 away = mob.position().subtract(impactPos);
                Vec3 horiz = new Vec3(away.x, 0.0, away.z);
                if (horiz.lengthSqr() > 1.0E-4) {
                    horiz = horiz.normalize().scale(0.45);
                }
                mob.push(horiz.x, alreadyFloating ? 0.14 : 0.45, horiz.z);
                mob.needsSync = true;
                if (owner instanceof BaseTurretEntity turret) {
                    turret.notifyTargetHit(serverLevel, mob, splashDmg);
                    if (!mob.isAlive()) {
                        turret.onTurretKill(serverLevel, mob);
                    }
                }
            }
            mob.setInvulnerableTime(0);
        }
        serverLevel.sendParticles(ParticleTypes.CLOUD, impactPos.x, impactPos.y + 0.3, impactPos.z, 16, 1.8, 0.6, 1.8, 0.08);
        if (!TurretConfig.muteTurretSounds()) {
            serverLevel.playSound(null, this.blockPosition(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.BLOCKS, 0.75F, 1.05F);
        }
    }

    private void detonateMortar(ServerLevel serverLevel, Vec3 impactPos) {
        Entity owner = this.getOwner();
        AABB blast = new AABB(impactPos, impactPos).inflate(mortarSplashRadius);
        for (LivingEntity mob : serverLevel.getEntitiesOfClass(LivingEntity.class, blast)) {
            if (!mob.isAlive() || !canDamageTarget(mob)) {
                continue;
            }
            mob.setInvulnerableTime(0);
            mob.hurtServer(serverLevel, projectileDamage(serverLevel.damageSources().magic()), turretDamage);
            mob.setInvulnerableTime(0);
            if (acidStacks > 0 && ModContent.ACID_ETCHING != null) {
                com.silenceturrets.effect.AcidEtchingMobEffect.applyAcid(mob, acidDurationTicks, acidStacks, acidRampAdd, acidCapBonus);
            }
            if (acidSlowAmp >= 0) {
                mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, acidSlowAmp));
            }
            if (acidWeakAmp >= 0) {
                mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, acidWeakAmp));
            }
            if (plagueLevel > 0 && ModContent.PLAGUE != null) {
                mob.addEffect(new MobEffectInstance(ModContent.PLAGUE, 200, Math.max(0, plagueLevel - 1)));
            }
            if ((mortarHypothermia || dryIceLevel > 0) && ModContent.HYPOTHERMIA != null) {
                mob.addEffect(new MobEffectInstance(ModContent.HYPOTHERMIA, 120, Math.max(0, dryIceLevel - 1)));
            }
            if (owner instanceof BaseTurretEntity turret) {
                if (mob instanceof net.minecraft.world.entity.Mob m) {
                    m.setTarget(turret);
                }
                turret.notifyTargetHit(serverLevel, mob, turretDamage);
                if (!mob.isAlive()) {
                    turret.onTurretKill(serverLevel, mob);
                }
            }
        }
        serverLevel.sendParticles(ParticleTypes.SNEEZE, impactPos.x, impactPos.y + 0.3, impactPos.z,
                18, mortarSplashRadius * 0.38, 0.45, mortarSplashRadius * 0.38, 0.06);
        serverLevel.sendParticles(ParticleTypes.ITEM_SLIME, impactPos.x, impactPos.y + 0.3, impactPos.z,
                12, mortarSplashRadius * 0.32, 0.35, mortarSplashRadius * 0.32, 0.05);
        if (!TurretConfig.muteTurretSounds()) {
            var sound = ModContent.SOUND_ACID_SPLASH != null ? ModContent.SOUND_ACID_SPLASH.get() : SoundEvents.SPLASH_POTION_BREAK;
            serverLevel.playSound(null, this.blockPosition(), sound, SoundSource.BLOCKS, 0.9F, 0.8F);
        }
    }

    @Nullable
    private ElementalReactionHandler.Element resolveReactionElement() {
        if (this.damageKind == DamageKind.LIGHTNING || this.paralysisTicks > 0 || this.lightningChainCount > 0) {
            return ElementalReactionHandler.Element.ELECTRIC;
        }
        if (this.acidStacks > 0) {
            return ElementalReactionHandler.Element.ACID;
        }
        if (this.fireSeconds > 0 || this.catalystBlazeSplash) {
            return ElementalReactionHandler.Element.FIRE;
        }
        if (this.dryIceLevel > 0 || this.hypothermiaLevel > 0 || this.iceFrostTier > 0 || this.damageKind == DamageKind.FREEZE) {
            return ElementalReactionHandler.Element.CRYO;
        }
        if (this.soulBurningLevel > 0) {
            return ElementalReactionHandler.Element.SOUL;
        }
        ProjectileStyle s = getStyle();
        if (s == ProjectileStyle.CANNONBALL || s == ProjectileStyle.HEAVY_BOLT
                || s == ProjectileStyle.SENTRY_SHELL || s == ProjectileStyle.TYRANT_SHELL
                || s == ProjectileStyle.GIANT_DART_1 || s == ProjectileStyle.FIREWORK
                || s == ProjectileStyle.LARGE_FIREWORK) {
            return ElementalReactionHandler.Element.KINETIC_HEAVY;
        }
        return null;
    }

    private boolean tryRicochetToNext(ServerLevel serverLevel, LivingEntity justHit) {
        if (ricochetBouncesLeft <= 0) {
            return false;
        }
        Vec3 from = justHit.getBoundingBox().getCenter();
        LivingEntity next = serverLevel.getEntitiesOfClass(LivingEntity.class,
                        justHit.getBoundingBox().inflate(7.0),
                        e -> e.isAlive() && !ricochetHitIds.contains(e.getId()) && canDamageTarget(e))
                .stream()
                .min(Comparator.comparingDouble(justHit::distanceToSqr))
                .orElse(null);
        if (next == null) {
            return false;
        }
        ricochetBouncesLeft--;
        Vec3 to = next.getBoundingBox().getCenter();
        Vec3 dir = to.subtract(from);
        double len = dir.length();
        if (len < 1.0E-4) {
            return false;
        }
        double spd = Math.max(1.5, this.getDeltaMovement().length());
        Vec3 vel = dir.scale(spd / len);
        this.setPos(from.x, from.y, from.z);
        this.setDeltaMovement(vel);
        this.needsSync = true;
        for (int s = 1; s <= 5; s++) {
            Vec3 p = from.lerp(to, s / 5.0);
            serverLevel.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.04, 0.04, 0.04, 0.0);
        }
        if (!TurretConfig.muteTurretSounds()) {
            serverLevel.playSound(null, justHit.blockPosition(), SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.3F, 1.85F);
        }
        return true;
    }

    private void detonateScattershotCone(ServerLevel serverLevel, Vec3 impactPos, Vec3 incomingVel, @Nullable LivingEntity primary) {
        Entity owner = this.getOwner();
        BaseTurretEntity ownerTurret = owner instanceof BaseTurretEntity t ? t : null;
        Vec3 horiz = new Vec3(incomingVel.x, 0.0, incomingVel.z);
        if (horiz.lengthSqr() < 1.0E-4) {
            horiz = new Vec3(0.0, 0.0, 1.0);
        } else {
            horiz = horiz.normalize();
        }
        float shrapnelDmg = turretDamage * 0.58F;
        double baseYaw = Math.atan2(horiz.z, horiz.x);
        int count = Math.max(3, scattershotConeCount);
        for (int i = 0; i < count; i++) {
            double frac = (count == 1) ? 0.0 : ((i / (double) (count - 1)) - 0.5);
            double angle = baseYaw + frac * Math.toRadians(55.0);
            Vec3 coneDir = new Vec3(Math.cos(angle), 0.14, Math.sin(angle)).normalize();
            if (ownerTurret != null) {
                TurretProjectileEntity shard = TurretProjectileEntity.create(serverLevel, ownerTurret,
                                impactPos.x + coneDir.x * 0.6, impactPos.y + 0.25, impactPos.z + coneDir.z * 0.6)
                        .setStyle(ProjectileStyle.STICKY_BOMB)
                        .configure(shrapnelDmg, 1, 0, 0.0F, 4, dryIceLevel, frailtyPercent, 0, 0, 0.0)
                        .setMaxLifeTicks(16);
                shard.shoot(coneDir.x, coneDir.y, coneDir.z, 1.55F, 2.0F);
                serverLevel.addFreshEntity(shard);
            }
        }
        serverLevel.sendParticles(ParticleTypes.LAVA, impactPos.x, impactPos.y + 0.3, impactPos.z, 14, 0.6, 0.35, 0.6, 0.08);
        serverLevel.sendParticles(ParticleTypes.FLAME, impactPos.x, impactPos.y + 0.3, impactPos.z, 16, 0.7, 0.35, 0.7, 0.08);
        if (!TurretConfig.muteTurretSounds()) {
            serverLevel.playSound(null, BlockPos.containing(impactPos), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 0.75F, 1.2F);
        }
    }

    private void detonateEagleOrbital(ServerLevel serverLevel, Vec3 impactPos) {
        Entity owner = this.getOwner();
        BaseTurretEntity ownerTurret = owner instanceof BaseTurretEntity t ? t : null;
        double outerRadius = Math.max(4.0, eagleShockRadius);
        double innerRadius = 2.2;
        AABB blast = new AABB(impactPos, impactPos).inflate(outerRadius);
        for (LivingEntity mob : serverLevel.getEntitiesOfClass(LivingEntity.class, blast)) {
            if (!mob.isAlive() || !canDamageTarget(mob)) {
                continue;
            }
            double dist = Math.sqrt(mob.distanceToSqr(impactPos));
            if (dist > outerRadius) {
                continue;
            }
            boolean directCore = dist <= innerRadius;
            float dmg = directCore ? turretDamage : (turretDamage * 0.48F);
            mob.setInvulnerableTime(0);
            DamageSource src = eagleCryo
                    ? projectileDamage(serverLevel.damageSources().freeze())
                    : serverLevel.damageSources().explosion(this, owner != null ? owner : this);
            boolean hit = mob.hurtServer(serverLevel, src, dmg);
            if (!hit && eagleCryo && mob.isAlive()) {
                mob.setInvulnerableTime(0);
                hit = mob.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(this, owner != null ? owner : this), dmg * 0.75F);
            }
            if (hit) {
                Vec3 push = mob.position().subtract(impactPos).multiply(1.0, 0.0, 1.0);
                if (push.lengthSqr() > 1.0E-4) {
                    push = push.normalize();
                    double kb = directCore ? 1.1 : 0.75;
                    TempZeroGravity.apply(serverLevel, mob, 6);
                    mob.push(push.x * kb, directCore ? 0.58 : 0.38, push.z * kb);
                    mob.needsSync = true;
                }
                if (eagleCryo) {
                    mob.extinguishFire();
                    mob.setTicksFrozen(Math.min(mob.getTicksRequiredToFreeze() + 140, mob.getTicksFrozen() + 70));
                    mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, directCore ? 2 : 1));
                    if (ModContent.HYPOTHERMIA != null) {
                        mob.addEffect(new MobEffectInstance(ModContent.HYPOTHERMIA, 140, directCore ? 2 : 1));
                    }
                    ElementalReactionHandler.tryReact(serverLevel, ownerTurret, mob, dmg, ElementalReactionHandler.Element.CRYO);
                } else {
                    if (directCore) {
                        mob.igniteForSeconds(4);
                    }
                    mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0));
                    ElementalReactionHandler.tryReact(serverLevel, ownerTurret, mob, dmg, ElementalReactionHandler.Element.KINETIC_HEAVY);
                }
                if (ownerTurret != null) {
                    if (directCore && lifesteal > 0.0 && ownerTurret.isAlive()) {
                        ownerTurret.heal((float) lifesteal);
                    }
                    ownerTurret.notifyTargetHit(serverLevel, mob, dmg);
                    if (!mob.isAlive()) {
                        ownerTurret.onTurretKill(serverLevel, mob);
                    }
                }
            }
            if (mob.isAlive()) {
                mob.setInvulnerableTime(0);
            }
        }
        serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, impactPos.x, impactPos.y + 0.5, impactPos.z, 1, 0.0, 0.0, 0.0, 0.0);
        serverLevel.sendParticles(eagleCryo ? ParticleTypes.SNOWFLAKE : ParticleTypes.FLAME,
                impactPos.x, impactPos.y + 0.35, impactPos.z, 36, outerRadius * 0.5, 0.55, outerRadius * 0.5, 0.14);
        if (!TurretConfig.muteTurretSounds()) {
            serverLevel.playSound(null, BlockPos.containing(impactPos), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1.4F, 0.72F);
            serverLevel.playSound(null, BlockPos.containing(impactPos), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.BLOCKS, 0.75F, 0.65F);
        }
    }

    private void detonateSparkyBlast(ServerLevel serverLevel, Vec3 impactPos) {
        Entity owner = this.getOwner();
        BaseTurretEntity ownerTurret = owner instanceof BaseTurretEntity t ? t : null;
        AABB blast = new AABB(impactPos, impactPos).inflate(sparkyBlastRadius);
        for (LivingEntity mob : serverLevel.getEntitiesOfClass(LivingEntity.class, blast)) {
            if (!mob.isAlive() || !canDamageTarget(mob)) {
                continue;
            }
            mob.setInvulnerableTime(0);
            if (mob.hurtServer(serverLevel, projectileDamage(serverLevel.damageSources().lightningBolt()), turretDamage)) {
                if (ModContent.PARALYSIS != null) {
                    mob.addEffect(new MobEffectInstance(ModContent.PARALYSIS, 70, 5));
                }
                mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1));
                ElementalReactionHandler.tryReact(serverLevel, ownerTurret, mob, turretDamage, ElementalReactionHandler.Element.ELECTRIC);
                if (ownerTurret != null) {
                    if (lifesteal > 0.0 && ownerTurret.isAlive()) {
                        ownerTurret.heal((float) lifesteal);
                    }
                    ownerTurret.notifyTargetHit(serverLevel, mob, turretDamage);
                    if (!mob.isAlive()) {
                        ownerTurret.onTurretKill(serverLevel, mob);
                    }
                }
            }
            if (mob.isAlive()) {
                mob.setInvulnerableTime(0);
            }
        }
        serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, impactPos.x, impactPos.y + 0.4, impactPos.z, 40, 2.4, 0.8, 2.4, 0.22);
        serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, impactPos.x, impactPos.y + 0.5, impactPos.z, 1, 0.0, 0.0, 0.0, 0.0);
        if (!TurretConfig.muteTurretSounds()) {
            serverLevel.playSound(null, BlockPos.containing(impactPos), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.BLOCKS, 1.0F, 0.85F);
            serverLevel.playSound(null, BlockPos.containing(impactPos), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1.1F, 1.05F);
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
            if (hoverSawMode > 0) {
                if (!hoverSawActive) {
                    hoverSawActive = true;
                    hoverSawTickCounter = 10;
                    this.setDeltaMovement(Vec3.ZERO);
                    this.needsSync = true;
                }
                return;
            }
            if (plasmaBlastRadius > 0.0) {
                detonatePlasmaBlast(serverLevel, result.getLocation(), null);
                this.discard();
                return;
            }
            if (sentryBlastRadius > 0.0) {
                detonateSentryShell(serverLevel, result.getLocation(), null);
                this.discard();
                return;
            }
            if (cloudLift) {
                detonateCloudBurst(serverLevel, result.getLocation(), null);
                this.discard();
                return;
            }
            if (eagleOrbitalTarget != null) {
                detonateEagleOrbital(serverLevel, result.getLocation());
                this.discard();
                return;
            }
            if (sparkyBlastRadius > 0.0) {
                detonateSparkyBlast(serverLevel, result.getLocation());
                this.discard();
                return;
            }
            if (scattershotConeCount > 0) {
                detonateScattershotCone(serverLevel, result.getLocation(), this.getDeltaMovement(), null);
                this.discard();
                return;
            }
            if (fireworkBurstRadius > 0.0) {
                detonateFirework(serverLevel, result.getLocation());
            } else if (iceFrostTier == 1) {
                detonateIceLevel1(serverLevel, result.getLocation());
            } else if (iceFrostTier >= 2) {
                detonateIceHeavy(serverLevel, result.getLocation());
            } else if (mortarSplashRadius > 0.0) {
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
