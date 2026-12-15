package com.silenceturrets.turret.entity;

import net.minecraft.nbt.CompoundTag;

import com.silenceturrets.registry.ModContent;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Visible spinning decoy rotor drone launched by the Biological Jamming Device (JammerEntity).
 * Flies toward hostile mobs, brakes into hover near enemies, and pulses Slowness III + Weakness II +
 * Wither I while forcing nearby mobs to switch aggro (setTarget) onto this armored decoy drone!
 */
public class JammerDroneEntity extends PathfinderMob {
    private Vec3 flightVelocity = Vec3.ZERO;
    private boolean hovering = false;
    private int lifeTicks = 0;
    private int maxLifeTicks = 90;

    public JammerDroneEntity(EntityType<? extends JammerDroneEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    public static void launch(ServerLevel level, BaseTurretEntity launcher, LivingEntity target, double range) {
        if (ModContent.JAMMER_DRONE_ENTITY == null) {
            return;
        }
        Vec3 start = launcher.position().add(0.0, 0.75, 0.0);
        Vec3 dir = target.getBoundingBox().getCenter().subtract(start);
        double len = dir.length();
        Vec3 unit = len > 1.0E-4 ? dir.scale(1.0 / len) : Vec3.ZERO;

        JammerDroneEntity drone = new JammerDroneEntity(ModContent.JAMMER_DRONE_ENTITY.get(), level);
        drone.setPos(start.x + unit.x * 0.65, start.y + unit.y * 0.4, start.z + unit.z * 0.65);
        double speed = 0.30 * net.minecraft.util.Mth.clamp(range / 15.0, 0.85, 1.4);
        drone.flightVelocity = unit.scale(speed);
        drone.maxLifeTicks = 90;
        level.addFreshEntity(drone);
    }

    @Override
    public void tick() {
        super.tick();
        this.setNoGravity(true);

        if (this.level().isClientSide()) {
            if (this.tickCount % 3 == 0) {
                this.level().addParticle(ParticleTypes.WITCH, this.getX(), this.getY() + 0.3, this.getZ(), 0.0, 0.02, 0.0);
            }
            return;
        }

        if (!(this.level() instanceof ServerLevel serverLevel) || !this.isAlive()) {
            return;
        }

        lifeTicks++;
        if (lifeTicks > maxLifeTicks) {
            serverLevel.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.3, this.getZ(), 6, 0.2, 0.2, 0.2, 0.03);
            this.discard();
            return;
        }

        if (!hovering) {
            this.setDeltaMovement(flightVelocity);
            this.move(net.minecraft.world.entity.MoverType.SELF, flightVelocity);
            if (lifeTicks % 4 == 0 || lifeTicks >= 16) {
                AABB detect = this.getBoundingBox().inflate(2.2);
                List<Mob> enemies = serverLevel.getEntitiesOfClass(Mob.class, detect, this::isJamTarget);
                if (!enemies.isEmpty() || lifeTicks >= 24) {
                    hovering = true;
                    flightVelocity = Vec3.ZERO;
                    this.setDeltaMovement(Vec3.ZERO);
                }
            }
        } else {
            this.setDeltaMovement(Vec3.ZERO);
            if (lifeTicks % 10 == 0) {
                pulseJamAura(serverLevel);
            }
        }
    }

    private void pulseJamAura(ServerLevel serverLevel) {
        AABB box = this.getBoundingBox().inflate(2.5);
        for (Mob mob : serverLevel.getEntitiesOfClass(Mob.class, box, this::isJamTarget)) {
            mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 2)); // Slowness III
            mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 25, 1)); // Weakness II
            mob.addEffect(new MobEffectInstance(MobEffects.WITHER, 25, 0));   // Wither I
            mob.setTarget(this); // Force aggro taunt onto this decoy drone!
        }
        serverLevel.sendParticles(ParticleTypes.WITCH, this.getX(), this.getY() + 0.35, this.getZ(), 8, 1.2, 0.4, 1.2, 0.02);
    }

    private boolean isJamTarget(Mob mob) {
        if (!mob.isAlive() || mob == this) {
            return false;
        }
        if (mob instanceof BaseTurretEntity t) {
            return t.getDefinition().hostile();
        }
        return mob instanceof Enemy;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(this.level() instanceof ServerLevel level)) {
            return super.hurt(source, amount);
        }
        if (source.is(DamageTypes.FALL) || source.is(DamageTypes.DROWN) || source.is(DamageTypes.IN_WALL)
                || source.is(DamageTypes.CACTUS) || source.is(DamageTypes.IN_FIRE) || source.is(DamageTypes.ON_FIRE)
                || source.is(DamageTypes.WITHER) || source.is(DamageTypes.MAGIC) || source.is(DamageTypes.DRAGON_BREATH)) {
            return false;
        }
        Entity attacker = source.getEntity();
        if (attacker instanceof Player || (attacker instanceof BaseTurretEntity t && !t.getDefinition().hostile())) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }
}
