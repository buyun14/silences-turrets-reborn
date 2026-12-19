package com.silenceturrets.turret.entity;

import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.registry.ModContent;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * Kingdom Rush-inspired miniature armored Clockwork Knight deployed by Clockwork Barracks.
 * Physically blocks, taunts, and melee-duels hostile mobs around its assigned rally point!
 */
public class ClockworkGuardEntity extends PathfinderMob {
    @Nullable
    private UUID ownerTurretUuid;
    @Nullable
    private BlockPos rallyPos;
    private float slashDamage = 5.5F;
    private double armorProt = 0.0;
    private double lifesteal = 0.0;
    private int attackCooldown = 0;

    public ClockworkGuardEntity(EntityType<? extends ClockworkGuardEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 28.0)
                .add(Attributes.ARMOR, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.34)
                .add(Attributes.ATTACK_DAMAGE, 5.5)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.65)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    public static ClockworkGuardEntity spawnFor(ServerLevel level, BaseTurretEntity barracks, BlockPos rally,
                                                double maxHp, double damage, double prot, double lifesteal) {
        ClockworkGuardEntity guard = new ClockworkGuardEntity(ModContent.CLOCKWORK_GUARD_ENTITY.get(), level);
        guard.ownerTurretUuid = barracks.getUUID();
        guard.rallyPos = rally.immutable();
        guard.slashDamage = (float) Math.max(2.0, damage);
        guard.armorProt = Math.clamp(prot, 0.0, 0.75);
        guard.lifesteal = Math.max(0.0, lifesteal);
        var hpAttr = guard.getAttribute(Attributes.MAX_HEALTH);
        if (hpAttr != null) {
            hpAttr.setBaseValue(Math.max(16.0, maxHp));
            guard.setHealth((float) Math.max(16.0, maxHp));
        }
        guard.setPos(rally.getX() + 0.5, rally.getY() + 0.1, rally.getZ() + 0.5);
        level.addFreshEntity(guard);
        level.sendParticles(ParticleTypes.CLOUD, guard.getX(), guard.getY() + 0.6, guard.getZ(), 8, 0.3, 0.3, 0.3, 0.04);
        return guard;
    }

    @Nullable
    public UUID getOwnerTurretUuid() {
        return ownerTurretUuid;
    }

    public void setRallyPos(BlockPos pos) {
        this.rallyPos = pos.immutable();
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel serverLevel) || !this.isAlive()) {
            return;
        }
        if (attackCooldown > 0) {
            attackCooldown--;
        }

        // Verify owning barracks still exists every 20t
        BaseTurretEntity barracks = null;
        if (ownerTurretUuid != null && serverLevel.getEntity(ownerTurretUuid) instanceof BaseTurretEntity t && t.isAlive()) {
            barracks = t;
        } else if (this.tickCount > 20 && this.tickCount % 20 == 0) {
            serverLevel.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.5, this.getZ(), 6, 0.25, 0.25, 0.25, 0.03);
            this.discard();
            return;
        }

        BlockPos anchor = rallyPos != null ? rallyPos : (barracks != null ? barracks.blockPosition() : this.blockPosition());
        if (this.distanceToSqr(anchor.getX() + 0.5, anchor.getY(), anchor.getZ() + 0.5) > 196.0) {
            this.teleportTo(anchor.getX() + 0.5, anchor.getY() + 0.1, anchor.getZ() + 0.5);
            this.getNavigation().stop();
        }

        // Find nearest hostile mob within 8 blocks of rally point
        AABB guardZone = new AABB(anchor).inflate(8.0);
        List<LivingEntity> hostiles = serverLevel.getEntitiesOfClass(LivingEntity.class, guardZone,
                e -> e.isAlive() && e instanceof Enemy && !(e instanceof BaseTurretEntity));

        LivingEntity nearest = null;
        double bestDist = Double.MAX_VALUE;
        for (LivingEntity cand : hostiles) {
            double d = this.distanceToSqr(cand);
            if (d < bestDist) {
                bestDist = d;
                nearest = cand;
            }
        }

        if (nearest != null) {
            // Physically taunt the enemy so it stops and engages our Clockwork Guard!
            if (nearest instanceof Mob mob && mob.getTarget() != this && bestDist < 36.0) {
                mob.setTarget(this);
            }
            this.getLookControl().setLookAt(nearest, 30.0F, 30.0F);
            if (bestDist > 2.8) {
                if (this.tickCount % 5 == 0) {
                    this.getNavigation().moveTo(nearest, 1.15);
                }
            } else {
                this.getNavigation().stop();
                if (attackCooldown <= 0) {
                    attackCooldown = 18;
                    nearest.setInvulnerableTime(0);
                    boolean hit = nearest.hurtServer(serverLevel, serverLevel.damageSources().mobAttack(this), slashDamage);
                    if (hit) {
                        com.silenceturrets.turret.combat.CombatKillTracker.recordAllyHit(serverLevel, nearest);
                    }
                    if (nearest.isAlive()) {
                        nearest.setInvulnerableTime(0);
                    }
                    if (hit) {
                        if (lifesteal > 0.0 && this.getHealth() < this.getMaxHealth()) {
                            this.heal((float) (lifesteal * 0.5));
                        }
                        serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK,
                                nearest.getX(), nearest.getY() + nearest.getBbHeight() * 0.5, nearest.getZ(),
                                1, 0.1, 0.1, 0.1, 0.0);
                        if (!TurretConfig.muteTurretSounds()) {
                            serverLevel.playSound(null, this.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP,
                                    SoundSource.BLOCKS, 0.55F, 1.25F);
                        }
                        if (!nearest.isAlive() && barracks != null) {
                            barracks.onTurretKill(serverLevel, nearest);
                        }
                    }
                }
            }
        } else {
            // Out of combat: patrol back to rally point & passively self-repair
            double dHome = this.distanceToSqr(anchor.getX() + 0.5, anchor.getY(), anchor.getZ() + 0.5);
            if (dHome > 2.5 && this.tickCount % 10 == 0) {
                this.getNavigation().moveTo(anchor.getX() + 0.5, anchor.getY(), anchor.getZ() + 0.5, 1.0);
            }
            if (this.tickCount % 20 == 0 && this.getHealth() < this.getMaxHealth()) {
                this.heal(1.5F);
            }
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        if (attacker instanceof Player || attacker instanceof BaseTurretEntity || attacker instanceof ClockworkGuardEntity) {
            return false;
        }
        if (source.is(DamageTypes.FALL) || source.is(DamageTypes.DROWN) || source.is(DamageTypes.IN_WALL)) {
            return false;
        }
        float mitigated = (float) (amount * (1.0 - armorProt));
        return super.hurtServer(level, source, mitigated);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (ownerTurretUuid != null) {
            output.putString("OwnerTurret", ownerTurretUuid.toString());
        }
        if (rallyPos != null) {
            output.putLong("RallyPos", rallyPos.asLong());
        }
        output.putFloat("SlashDamage", slashDamage);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        String raw = input.getStringOr("OwnerTurret", "");
        if (!raw.isEmpty()) {
            try {
                ownerTurretUuid = UUID.fromString(raw);
            } catch (IllegalArgumentException ignored) {
            }
        }
        long rp = input.getLongOr("RallyPos", Long.MIN_VALUE);
        rallyPos = rp != Long.MIN_VALUE ? BlockPos.of(rp) : null;
        slashDamage = input.getFloatOr("SlashDamage", 5.5F);
    }
}
