package com.silenceturrets.turret.entity;

import net.minecraft.nbt.CompoundTag;

import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.registry.ModContent;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Lightweight unified Spooky Amethyst crystal prison replacing 3 heavy PathfinderMob classes
 * (ZiJEntity / ZiJ2Entity / ZiJ3Entity) with zero pathfinding overhead and O(1) UUID tracking.
 *
 * - Friendly cage (30 HP): anchors target with Paralysis + Parasitism, taunts target to smash the cage,
 *   siphons periodic magic damage back as healing to the owner turret, and triggers a 4x shatter burst
 *   if damaged below 15 HP!
 * - Hostile cage (10 HP): snares players/turrets with Parasitism + Slowness II (NO hard paralysis so
 *   players can slash the 10 HP crystal to break free!), healing & fortifying the hostile cannon while active.
 */
public class AmethystCageEntity extends Mob {
    private static final int PULSE_INTERVAL_TICKS = 11;
    private static final int MAX_PULSES = 18; // ~10 seconds max duration

    private static final EntityDataAccessor<Boolean> DATA_HOSTILE =
            SynchedEntityData.defineId(AmethystCageEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_SHAKING =
            SynchedEntityData.defineId(AmethystCageEntity.class, EntityDataSerializers.BOOLEAN);

    @Nullable
    private UUID trappedUuid;
    @Nullable
    private UUID ownerTurretUuid;
    private float tickDamage = 2.0F;
    private double lifestealBonus = 0.0;
    private int pulseTimer = 0;
    private int pulsesDone = 0;
    private int shakeTicks = 0;
    private boolean arcanePrism = false;
    private boolean arcaneTriggered = false;

    public AmethystCageEntity(EntityType<? extends AmethystCageEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setNoAi(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_HOSTILE, false);
        builder.define(DATA_SHAKING, false);
    }

    public static void spawnCage(ServerLevel level, @Nullable BaseTurretEntity owner,
                                 @Nullable LivingEntity target, Vec3 pos,
                                 boolean hostile, float damage, double lifestealBonus) {
        spawnCage(level, owner, target, pos, hostile, damage, lifestealBonus, false);
    }

    public static void spawnCage(ServerLevel level, @Nullable BaseTurretEntity owner,
                                 @Nullable LivingEntity target, Vec3 pos,
                                 boolean hostile, float damage, double lifestealBonus, boolean arcanePrism) {
        if (ModContent.AMETHYST_CAGE_ENTITY == null) {
            return;
        }
        // Replace any existing cage already trapping this exact target
        if (target != null) {
            for (AmethystCageEntity existing : level.getEntitiesOfClass(AmethystCageEntity.class,
                    target.getBoundingBox().inflate(2.0))) {
                if (target.getUUID().equals(existing.trappedUuid)) {
                    existing.discard();
                }
            }
        }

        AmethystCageEntity cage = new AmethystCageEntity(ModContent.AMETHYST_CAGE_ENTITY.get(), level);
        cage.setPos(pos.x, pos.y, pos.z);
        cage.setYRot(level.getRandom().nextFloat() * 360.0F);
        cage.yBodyRot = cage.getYRot();
        cage.yHeadRot = cage.getYRot();
        cage.configure(owner, target, hostile, damage, lifestealBonus);
        cage.arcanePrism = arcanePrism && !hostile;
        level.addFreshEntity(cage);

        if (target != null) {
            target.setDeltaMovement(0.0, -0.3, 0.0);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, hostile ? 1 : 5));
        }
        if (!TurretConfig.muteTurretSounds()) {
            level.playSound(null, cage.blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 1.2F, 0.85F);
        }
    }

    public void configure(@Nullable BaseTurretEntity owner, @Nullable LivingEntity target,
                          boolean hostile, float damage, double lifestealBonus) {
        this.entityData.set(DATA_HOSTILE, hostile);
        this.ownerTurretUuid = owner != null ? owner.getUUID() : null;
        this.trappedUuid = target != null ? target.getUUID() : null;
        this.tickDamage = Math.max(0.5F, damage);
        this.lifestealBonus = Math.max(0.0, lifestealBonus);

        double hp = hostile ? 10.0 : 30.0;
        double armor = hostile ? 4.0 : 10.0;
        AttributeInstance maxHp = this.getAttribute(Attributes.MAX_HEALTH);
        if (maxHp != null) {
            maxHp.setBaseValue(hp);
        }
        AttributeInstance armorAttr = this.getAttribute(Attributes.ARMOR);
        if (armorAttr != null) {
            armorAttr.setBaseValue(armor);
        }
        this.setHealth((float) hp);
    }

    public boolean isHostileCage() {
        return this.entityData.get(DATA_HOSTILE);
    }

    public boolean isShakingCrystal() {
        return this.entityData.get(DATA_SHAKING);
    }

    @Override
    public void tick() {
        super.tick();
        this.setDeltaMovement(0.0, Math.min(0.0, this.getDeltaMovement().y), 0.0);

        if (this.level().isClientSide()) {
            // Client-side ambient crystal glints (zero server packet overhead)
            if (this.tickCount % 5 == 0) {
                double ox = (this.random.nextDouble() - 0.5) * 1.4;
                double oy = 0.2 + this.random.nextDouble() * 1.1;
                double oz = (this.random.nextDouble() - 0.5) * 1.4;
                this.level().addParticle(ParticleTypes.WITCH, this.getX() + ox, this.getY() + oy, this.getZ() + oz, 0.0, 0.02, 0.0);
            }
            return;
        }

        if (!(this.level() instanceof ServerLevel serverLevel) || !this.isAlive()) {
            return;
        }

        if (shakeTicks > 0) {
            shakeTicks--;
            if (shakeTicks == 0) {
                this.entityData.set(DATA_SHAKING, false);
            }
        }

        pulseTimer++;
        if (pulseTimer < PULSE_INTERVAL_TICKS) {
            return;
        }
        pulseTimer = 0;
        pulsesDone++;

        if (pulsesDone > MAX_PULSES) {
            shatter(serverLevel, false);
            return;
        }

        LivingEntity trapped = resolveTrapped(serverLevel);
        BaseTurretEntity owner = resolveOwner(serverLevel);

        // Shield-deflected empty hostile crystal stays briefly as an obstacle then fades
        if (trappedUuid == null) {
            if (pulsesDone >= 6) {
                shatter(serverLevel, false);
            }
            return;
        }

        if (trapped == null || !trapped.isAlive() || trapped.distanceToSqr(this) > 9.0) {
            shatter(serverLevel, false);
            return;
        }

        if (isHostileCage()) {
            tickHostileCage(serverLevel, trapped, owner);
        } else {
            tickFriendlyCage(serverLevel, trapped, owner);
        }
    }

    private void tickFriendlyCage(ServerLevel level, LivingEntity trapped, @Nullable BaseTurretEntity owner) {
        // Anchor target inside crystal & force them to smash the cage!
        trapped.setPos(this.getX(), this.getY(), this.getZ());
        if (trapped instanceof Mob mob) {
            mob.setTarget(this);
        }
        if (ModContent.PARALYSIS != null) {
            trapped.addEffect(new MobEffectInstance(ModContent.PARALYSIS, PULSE_INTERVAL_TICKS + 3, 0, false, false));
        }
        if (ModContent.PARASITISM != null) {
            trapped.addEffect(new MobEffectInstance(ModContent.PARASITISM, PULSE_INTERVAL_TICKS + 4, 0, false, false));
        }

        // Check mid-HP shatter threshold (<15 HP => 4x shatter burst!)
        if (this.getHealth() < 15.0F) {
            shatter(level, true);
            return;
        }

        // Periodic i-frame-bypassing siphon damage + 50% heal back to owner turret
        trapped.invulnerableTime = 0;
        boolean hurt = trapped.hurt(level.damageSources().magic(), tickDamage);
        if (hurt && owner != null && owner.isAlive()) {
            float heal = (float) (tickDamage * 0.5 + lifestealBonus * 0.5);
            owner.heal(heal);
            owner.notifyTargetHit(level, trapped, tickDamage);
            if (!trapped.isAlive()) {
                owner.onTurretKill(level, trapped);
                shatter(level, false);
            } else if (arcanePrism && !arcaneTriggered && trapped.getHealth() <= trapped.getMaxHealth() * 0.45F) {
                arcaneTriggered = true;
                triggerArcaneAnomaly(level, trapped, owner);
            }
        }
    }

    private void tickHostileCage(ServerLevel level, LivingEntity trapped, @Nullable BaseTurretEntity owner) {
        // Snare without hard paralysis so players can swing weapons to shatter the 10 HP crystal!
        if (ModContent.PARASITISM != null) {
            trapped.addEffect(new MobEffectInstance(ModContent.PARASITISM, PULSE_INTERVAL_TICKS + 4, 0, false, false));
        }
        trapped.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, PULSE_INTERVAL_TICKS + 4, 1, false, true));

        if (owner != null && owner.isAlive()) {
            owner.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, PULSE_INTERVAL_TICKS + 4, 1, false, false));
        }

        // Every 2nd pulse (22 ticks): siphon HP from trapped player/turret to hostile cannon
        if (pulsesDone % 2 == 0) {
            trapped.invulnerableTime = 0;
            boolean hurt = trapped.hurt(level.damageSources().magic(), tickDamage);
            if (hurt && owner != null && owner.isAlive()) {
                owner.heal(tickDamage);
            }
        }
    }

    private void shatter(ServerLevel level, boolean triggerBurst) {
        if (this.isRemoved()) {
            return;
        }
        if (triggerBurst && !isHostileCage()) {
            LivingEntity trapped = resolveTrapped(level);
            BaseTurretEntity owner = resolveOwner(level);
            if (trapped != null && trapped.isAlive()) {
                float burstDmg = tickDamage * 4.0F;
                trapped.invulnerableTime = 0;
                boolean hit = trapped.hurt(level.damageSources().magic(), burstDmg);
                if (hit && owner != null && owner.isAlive()) {
                    owner.heal((float) (burstDmg * 0.5 + lifestealBonus));
                    owner.notifyTargetHit(level, trapped, burstDmg);
                    if (!trapped.isAlive()) {
                        owner.onTurretKill(level, trapped);
                    }
                }
                if (trapped instanceof Mob mob && owner != null && owner.isAlive()) {
                    mob.setTarget(owner);
                }
                if (arcanePrism && trapped.isAlive() && !arcaneTriggered) {
                    arcaneTriggered = true;
                    triggerArcaneAnomaly(level, trapped, owner);
                }
            }
        }

        level.sendParticles(ParticleTypes.WITCH, this.getX(), this.getY() + 0.7, this.getZ(), 10, 0.4, 0.5, 0.4, 0.08);
        if (!TurretConfig.muteTurretSounds()) {
            level.playSound(null, this.blockPosition(), SoundEvents.LARGE_AMETHYST_BUD_BREAK, SoundSource.BLOCKS, 1.3F, 1.0F);
        }
        this.discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(this.level() instanceof ServerLevel level)) {
            return super.hurt(source, amount);
        }
        if (source.is(DamageTypes.FALL) || source.is(DamageTypes.DROWN)
                || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.CACTUS)
                || source.is(DamageTypes.MAGIC) || source.is(DamageTypes.IN_FIRE)
                || source.is(DamageTypes.ON_FIRE)) {
            return false;
        }
        Entity attacker = source.getEntity();
        // Same-side turrets do not break their own crystal cages
        if (attacker instanceof BaseTurretEntity t && t.getDefinition().hostile() == isHostileCage()) {
            return false;
        }

        boolean damaged = super.hurt(source, amount);
        if (damaged) {
            this.shakeTicks = 12;
            this.entityData.set(DATA_SHAKING, true);
            if (!isHostileCage() && this.getHealth() < 15.0F) {
                shatter(level, true);
            }
        }
        return damaged;
    }

    @Override
    public void die(DamageSource source) {
        if (this.level() instanceof ServerLevel serverLevel && !this.isRemoved()) {
            shatter(serverLevel, !isHostileCage());
            return;
        }
        super.die(source);
    }

    /**
     * Phase 3 Arcane Prism Transformation (KR Arcane Wizard Polymorph / Recall):
     * - Non-Boss mob: 50% Arcane Sheep-Polymorph disarm (5s GLOWING + WEAKNESS IV + SLOWNESS III + Frailty III + sheep bleat)
     * - Fast mob / Boss / alternate roll: 7.5-block spatial recall warp away from turret onto safe surface!
     */
    private void triggerArcaneAnomaly(ServerLevel level, LivingEntity trapped, @Nullable BaseTurretEntity owner) {
        boolean isBoss = trapped.getMaxHealth() >= 80.0F;
        boolean doPolymorph = !isBoss && level.getRandom().nextBoolean();
        if (doPolymorph) {
            trapped.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
            trapped.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 3));
            trapped.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
            if (ModContent.FRAILTY != null) {
                trapped.addEffect(new MobEffectInstance(ModContent.FRAILTY, 100, 2));
            }
            if (trapped instanceof Mob mob) {
                mob.setTarget(null);
            }
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, trapped.getX(), trapped.getY() + 1.0, trapped.getZ(), 10, 0.45, 0.45, 0.45, 0.04);
            level.sendParticles(ParticleTypes.WITCH, trapped.getX(), trapped.getY() + 0.9, trapped.getZ(), 14, 0.5, 0.5, 0.5, 0.08);
            if (!TurretConfig.muteTurretSounds()) {
                level.playSound(null, trapped.blockPosition(), SoundEvents.SHEEP_AMBIENT, SoundSource.HOSTILE, 1.2F, 1.25F);
            }
        } else {
            Vec3 away = owner != null
                    ? trapped.position().subtract(owner.position()).multiply(1.0, 0.0, 1.0)
                    : new Vec3(level.getRandom().nextDouble() - 0.5, 0.0, level.getRandom().nextDouble() - 0.5);
            if (away.lengthSqr() < 1.0E-4) {
                away = new Vec3(1.0, 0.0, 0.0);
            }
            away = away.normalize();
            double dist = isBoss ? 4.5 : 7.5;
            double nx = trapped.getX() + away.x * dist;
            double nz = trapped.getZ() + away.z * dist;
            int surfaceY = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (int) Math.floor(nx), (int) Math.floor(nz));
            double ny = Math.abs(surfaceY - trapped.getY()) <= 5.0 ? surfaceY : trapped.getY();
            level.sendParticles(ParticleTypes.PORTAL, trapped.getX(), trapped.getY() + 0.9, trapped.getZ(), 20, 0.4, 0.6, 0.4, 0.15);
            trapped.teleportTo(nx, ny, nz);
            trapped.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
            level.sendParticles(ParticleTypes.PORTAL, nx, ny + 0.9, nz, 20, 0.4, 0.6, 0.4, 0.15);
            if (!TurretConfig.muteTurretSounds()) {
                level.playSound(null, trapped.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 1.0F, 1.15F);
            }
        }
    }

    @Nullable
    private LivingEntity resolveTrapped(ServerLevel level) {
        if (trappedUuid == null) return null;
        Entity e = level.getEntity(trappedUuid);
        return e instanceof LivingEntity living ? living : null;
    }

    @Nullable
    private BaseTurretEntity resolveOwner(ServerLevel level) {
        if (ownerTurretUuid == null) return null;
        Entity e = level.getEntity(ownerTurretUuid);
        return e instanceof BaseTurretEntity turret ? turret : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AMETHYST_BLOCK_RESONATE;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.LARGE_AMETHYST_BUD_BREAK;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("entity.silence_turrets.amethyst_cage");
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Hostile", isHostileCage());
        tag.putFloat("TickDamage", tickDamage);
        tag.putDouble("LifestealBonus", lifestealBonus);
        tag.putInt("PulsesDone", pulsesDone);
        if (trappedUuid != null) {
            tag.putString("TrappedUuid", trappedUuid.toString());
        }
        if (ownerTurretUuid != null) {
            tag.putString("OwnerTurretUuid", ownerTurretUuid.toString());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_HOSTILE, tag.contains("Hostile") ? tag.getBoolean("Hostile") : false);
        this.tickDamage = tag.contains("TickDamage") ? tag.getFloat("TickDamage") : 2.0F;
        this.lifestealBonus = tag.contains("LifestealBonus") ? tag.getDouble("LifestealBonus") : 0.0;
        this.pulsesDone = tag.contains("PulsesDone") ? tag.getInt("PulsesDone") : 0;
        String tRaw = tag.contains("TrappedUuid") ? tag.getString("TrappedUuid") : "";
        this.trappedUuid = !tRaw.isEmpty() ? parseUuid(tRaw) : null;
        String oRaw = tag.contains("OwnerTurretUuid") ? tag.getString("OwnerTurretUuid") : "";
        this.ownerTurretUuid = !oRaw.isEmpty() ? parseUuid(oRaw) : null;
    }

    @Nullable
    private static UUID parseUuid(String raw) {
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
