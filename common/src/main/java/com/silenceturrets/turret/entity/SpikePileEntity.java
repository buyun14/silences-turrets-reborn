package com.silenceturrets.turret.entity;

import net.minecraft.nbt.CompoundTag;

import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.effect.AcidEtchingMobEffect;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.combat.ElementalReactionHandler;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * BTD6 Spike Factory ground caltrop cluster!
 * Persists up to 45s ("Perma-Spike" safety net), shreds enemies stepping over it,
 * and inherits Explosive / Frost / Acid chip variants from its parent Spike Factory!
 */
public class SpikePileEntity extends Entity {
    public static final int VARIANT_STEEL = 0;
    public static final int VARIANT_EXPLOSIVE = 1;
    public static final int VARIANT_FROST = 2;
    public static final int VARIANT_ACID = 3;

    private static final EntityDataAccessor<Integer> DATA_CHARGES =
            SynchedEntityData.defineId(SpikePileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(SpikePileEntity.class, EntityDataSerializers.INT);

    @Nullable
    private UUID ownerTurretUuid;
    private float damagePerHit = 3.5F;
    private int maxLifeTicks = 900; // 45s persistence
    private int triggersDone = 0;

    public SpikePileEntity(EntityType<? extends SpikePileEntity> type, Level level) {
        super(type, level);
        this.noPhysics = false;
    }

    public static SpikePileEntity spawn(ServerLevel level, BaseTurretEntity owner, Vec3 pos,
                                        float damagePerHit, int charges, int variant) {
        SpikePileEntity pile = new SpikePileEntity(ModContent.SPIKE_PILE_ENTITY.get(), level);
        pile.ownerTurretUuid = owner.getUUID();
        pile.damagePerHit = Math.max(1.0F, damagePerHit);
        pile.entityData.set(DATA_CHARGES, Math.max(1, charges));
        pile.entityData.set(DATA_VARIANT, variant);
        pile.setPos(pos.x, pos.y, pos.z);
        level.addFreshEntity(pile);
        return pile;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_CHARGES, 10);
        builder.define(DATA_VARIANT, VARIANT_STEEL);
    }

    public int getCharges() {
        return this.entityData.get(DATA_CHARGES);
    }

    public int getVariant() {
        return this.entityData.get(DATA_VARIANT);
    }

    @Nullable
    public UUID getOwnerTurretUuid() {
        return ownerTurretUuid;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (this.tickCount > maxLifeTicks || getCharges() <= 0) {
            this.discard();
            return;
        }
        if (this.tickCount % 3 != 0) {
            return;
        }

        AABB hitBox = this.getBoundingBox().inflate(0.55, 0.35, 0.55);
        List<LivingEntity> victims = serverLevel.getEntitiesOfClass(LivingEntity.class, hitBox,
                e -> e.isAlive() && e instanceof Enemy && !(e instanceof BaseTurretEntity) && !(e instanceof Player));
        if (victims.isEmpty()) {
            return;
        }

        BaseTurretEntity owner = (ownerTurretUuid != null && serverLevel.getEntity(ownerTurretUuid) instanceof BaseTurretEntity t) ? t : null;
        int charges = getCharges();
        int variant = getVariant();

        for (LivingEntity mob : victims) {
            if (charges <= 0) {
                break;
            }
            mob.invulnerableTime = 0;
            DamageSource src = switch (variant) {
                case VARIANT_FROST -> serverLevel.damageSources().freeze();
                case VARIANT_ACID -> serverLevel.damageSources().magic();
                default -> serverLevel.damageSources().thorns(owner != null ? owner : this);
            };
            boolean hit = mob.hurt(src, damagePerHit);
            if (!hit && variant == VARIANT_FROST && mob.isAlive()) {
                mob.invulnerableTime = 0;
                hit = mob.hurt(serverLevel.damageSources().magic(), damagePerHit * 0.75F);
            }
            if (hit) {
                if (owner != null) {
                    owner.notifyTargetHit(serverLevel, mob, damagePerHit);
                } else {
                    com.silenceturrets.turret.combat.CombatKillTracker.recordAllyHit(serverLevel, mob);
                }
            }
            if (mob.isAlive()) {
                mob.invulnerableTime = 0;
            }
            charges--;
            triggersDone++;

            if (variant == VARIANT_FROST && mob.isAlive()) {
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 1));
                mob.setTicksFrozen(Math.min(mob.getTicksRequiredToFreeze() + 100, mob.getTicksFrozen() + 35));
                if (ModContent.HYPOTHERMIA != null) {
                    mob.addEffect(new MobEffectInstance(ModContent.HYPOTHERMIA, 100, 0));
                }
                ElementalReactionHandler.tryReact(serverLevel, owner, mob, damagePerHit, ElementalReactionHandler.Element.CRYO);
            } else if (variant == VARIANT_ACID && mob.isAlive()) {
                if (ModContent.ACID_ETCHING != null) {
                    AcidEtchingMobEffect.applyAcid(mob, 100, 4, 0.04, 0.2);
                }
                ElementalReactionHandler.tryReact(serverLevel, owner, mob, damagePerHit, ElementalReactionHandler.Element.ACID);
            } else if (variant == VARIANT_EXPLOSIVE && (triggersDone % 3 == 0 || charges == 0)) {
                detonateMine(serverLevel, owner);
            }

            if (!mob.isAlive() && owner != null) {
                owner.onTurretKill(serverLevel, mob);
            }
        }

        this.entityData.set(DATA_CHARGES, charges);
        serverLevel.sendParticles(
                variant == VARIANT_FROST ? ParticleTypes.SNOWFLAKE
                        : (variant == VARIANT_ACID ? ParticleTypes.SNEEZE : ParticleTypes.CRIT),
                this.getX(), this.getY() + 0.15, this.getZ(), 4, 0.35, 0.1, 0.35, 0.05);
        if (!TurretConfig.muteTurretSounds()) {
            serverLevel.playSound(null, this.blockPosition(), SoundEvents.IRON_GOLEM_HURT, SoundSource.BLOCKS, 0.3F, 1.85F);
        }
        if (charges <= 0) {
            this.discard();
        }
    }

    private void detonateMine(ServerLevel level, @Nullable BaseTurretEntity owner) {
        float blastDmg = damagePerHit * 2.2F;
        for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(2.3))) {
            if (mob.isAlive() && mob instanceof Enemy && !(mob instanceof BaseTurretEntity)) {
                mob.invulnerableTime = 0;
                mob.hurt(level.damageSources().explosion(this, owner != null ? owner : this), blastDmg);
                if (owner != null) {
                    owner.notifyTargetHit(level, mob, blastDmg);
                } else {
                    com.silenceturrets.turret.combat.CombatKillTracker.recordAllyHit(level, mob);
                }
                if (!mob.isAlive() && owner != null) {
                    owner.onTurretKill(level, mob);
                }
            }
        }
        level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 0.25, this.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 0.2, this.getZ(), 10, 0.6, 0.2, 0.6, 0.06);
        if (!TurretConfig.muteTurretSounds()) {
            level.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 0.55F, 1.35F);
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
        this.entityData.set(DATA_CHARGES, tag.contains("Charges") ? tag.getInt("Charges") : 10);
        this.entityData.set(DATA_VARIANT, tag.contains("Variant") ? tag.getInt("Variant") : VARIANT_STEEL);
        this.damagePerHit = tag.contains("Damage") ? tag.getFloat("Damage") : 3.5F;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Charges", getCharges());
        tag.putInt("Variant", getVariant());
        tag.putFloat("Damage", damagePerHit);
    }
}
