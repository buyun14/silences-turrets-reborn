package com.silenceturrets.turret.combat;

import com.silenceturrets.api.TurretAttackBehavior;
import com.silenceturrets.api.TurretStatsSnapshot;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.data.TurretDefinition;
import com.silenceturrets.turret.data.TurretDefinitions;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import com.silenceturrets.turret.entity.TurretProjectileEntity;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Strategy registry implementing all 5 MVP turret combat & support archetypes.
 */
public final class TurretAttackBehaviors {
    private static final Map<Identifier, TurretAttackBehavior> BEHAVIORS = new HashMap<>();

    static {
        register(TurretDefinitions.BEHAVIOR_BALLISTIC, TurretAttackBehaviors::ballisticAttack);
        register(TurretDefinitions.BEHAVIOR_HELLRAISER, TurretAttackBehaviors::hellraiserBeamAttack);
        register(TurretDefinitions.BEHAVIOR_PLASMA_RAIL, TurretAttackBehaviors::plasmaRailAttack);
        register(TurretDefinitions.BEHAVIOR_ACID_SPRAY, TurretAttackBehaviors::acidSprayAttack);
        register(TurretDefinitions.BEHAVIOR_HEALING_PYLON, TurretAttackBehaviors::healingPylonPulse);
    }

    private TurretAttackBehaviors() {
    }

    public static void register(Identifier id, TurretAttackBehavior behavior) {
        BEHAVIORS.put(id, behavior);
    }

    public static TurretAttackBehavior get(Identifier id) {
        return BEHAVIORS.getOrDefault(id, TurretAttackBehaviors::ballisticAttack);
    }

    private static boolean ballisticAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) {
            return false;
        }
        fireVolley(level, turret, target, stats, 0, 0);
        level.playSound(null, turret.blockPosition(), SoundEvents.CROSSBOW_SHOOT, SoundSource.BLOCKS, 0.7F, 1.0F);
        return true;
    }

    private static boolean acidSprayAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) {
            return false;
        }
        fireVolley(level, turret, target, stats, 4, 0);
        level.sendParticles(ParticleTypes.SNEEZE, turret.getX(), turret.getEyeY(), turret.getZ(), 4, 0.2, 0.2, 0.2, 0.05);
        level.playSound(null, turret.blockPosition(), SoundEvents.LLAMA_SPIT, SoundSource.BLOCKS, 0.7F, 1.2F);
        return true;
    }

    /**
     * Hellraiser ramp-up beam (faithful to Die1JZongProcedure):
     * Each hit adds +5 Hatred stacks; damage scales up to maxDamage with Wither I + taunt + lifesteal.
     */
    private static boolean hellraiserBeamAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) {
            return false;
        }
        int existingHatred = 0;
        if (ModContent.HATRED != null) {
            MobEffectInstance current = target.getEffect(ModContent.HATRED);
            if (current != null) {
                existingHatred = current.getAmplifier();
            }
        }
        double rampedDamage = Math.min(stats.maxDamage(), stats.damage() + (existingHatred / 2.0));
        boolean hit = target.hurtServer(level, level.damageSources().inFire(), (float) rampedDamage);
        if (hit) {
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 0));
            if (ModContent.HATRED != null) {
                target.addEffect(new MobEffectInstance(ModContent.HATRED, 200, Math.min(100, existingHatred + 5)));
            }
            if (target instanceof Mob mob) {
                mob.setTarget(turret);
            }
            if (stats.lifesteal() > 0.0) {
                turret.heal((float) stats.lifesteal());
            }
            turret.notifyTargetHit(level, target, rampedDamage);
            if (!target.isAlive()) {
                turret.onTurretKill(level, target);
            }
        }
        spawnBeamParticles(level, turret.getEyePosition(), target.getBoundingBox().getCenter(), ParticleTypes.FLAME, 12);
        level.playSound(null, turret.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.BLOCKS, 0.6F, 1.3F);
        return true;
    }

    /**
     * Plasma Rail Turret: instant piercing energy rail with Paralysis & electric sparks.
     */
    private static boolean plasmaRailAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) {
            return false;
        }
        Vec3 from = turret.getEyePosition();
        Vec3 to = target.getBoundingBox().getCenter();
        Vec3 dir = to.subtract(from).normalize();
        double beamLength = Math.min(stats.range(), from.distanceTo(to) + 3.0);

        AABB searchBox = new AABB(from, from.add(dir.scale(beamLength))).inflate(1.2);
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, searchBox);
        int hits = 0;
        int maxHits = 2 + stats.pierce();
        for (LivingEntity entity : candidates) {
            if (hits >= maxHits) {
                break;
            }
            if (entity instanceof BaseTurretEntity || entity instanceof Player || !entity.isAlive()) {
                continue;
            }
            if (entity.getBoundingBox().inflate(0.6).clip(from, from.add(dir.scale(beamLength))).isPresent()) {
                if (entity.hurtServer(level, level.damageSources().magic(), (float) stats.damage())) {
                    if (ModContent.PARALYSIS != null) {
                        entity.addEffect(new MobEffectInstance(ModContent.PARALYSIS, 20, 0));
                    }
                    turret.notifyTargetHit(level, entity, stats.damage());
                    if (!entity.isAlive()) {
                        turret.onTurretKill(level, entity);
                    }
                    hits++;
                }
            }
        }
        spawnBeamParticles(level, from, from.add(dir.scale(beamLength)), ParticleTypes.ELECTRIC_SPARK, 20);
        level.playSound(null, turret.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.BLOCKS, 0.6F, 1.8F);
        return true;
    }

    /**
     * Healing Pylon (faithful to HealTower*genxinKProcedure):
     * Transfers its own high HP pool multiplied by definition multiplier to heal nearby damaged turrets,
     * and broadcasts Dry Ice / Frailty aura to nearby hostiles.
     */
    private static boolean healingPylonPulse(ServerLevel level, BaseTurretEntity turret, LivingEntity ignoredTarget, TurretStatsSnapshot stats) {
        TurretDefinition def = turret.getDefinition();
        double availableSelfHp = Math.max(0.0, turret.getHealth() - 2.0);
        double transferCost = Math.min(def.healTransferBase(), availableSelfHp);
        double healBudget = transferCost * def.healTransferMultiplier();

        AABB area = turret.getBoundingBox().inflate(stats.range());
        double spentHeal = 0.0;
        if (healBudget > 0.0) {
            for (BaseTurretEntity ally : level.getEntitiesOfClass(BaseTurretEntity.class, area)) {
                if (ally == turret || !ally.isAlive() || ally.getDefinition().supportPylon()) {
                    continue;
                }
                float missing = ally.getMaxHealth() - ally.getHealth();
                if (missing > 0.25F && healBudget > 0.0) {
                    float applied = (float) Math.min(missing, healBudget);
                    ally.heal(applied);
                    healBudget -= applied;
                    spentHeal += applied;
                    level.sendParticles(ParticleTypes.HEART, ally.getX(), ally.getY() + 1.0, ally.getZ(), 2, 0.2, 0.2, 0.2, 0.02);
                }
            }
            if (spentHeal > 0.0) {
                float selfCost = (float) (spentHeal / Math.max(1.0, def.healTransferMultiplier()));
                turret.setHealth(Math.max(1.0F, turret.getHealth() - selfCost));
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, turret.getX(), turret.getY() + 1.2, turret.getZ(), 4, 0.3, 0.3, 0.3, 0.05);
            }
        }

        // Aura debuffs from pylon's equipped modules
        if (stats.dryIceLevel() > 0 || stats.frailtyPercent() > 0) {
            for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, area)) {
                if (mob instanceof BaseTurretEntity || mob instanceof Player || !mob.isAlive()) {
                    continue;
                }
                if (stats.dryIceLevel() > 0) {
                    mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, Math.min(3, stats.dryIceLevel() - 1)));
                }
                if (stats.frailtyPercent() > 0 && ModContent.FRAILTY != null) {
                    mob.addEffect(new MobEffectInstance(ModContent.FRAILTY, 60, stats.frailtyPercent() - 1));
                }
            }
        }
        return true;
    }

    private static void fireVolley(ServerLevel level, BaseTurretEntity turret, LivingEntity target,
                                   TurretStatsSnapshot stats, int acidStacks, int paralysisTicks) {
        Vec3 origin = turret.getEyePosition();
        Vec3 aim = target.getBoundingBox().getCenter().subtract(origin);
        float speed = turret.getDefinition().projectileSpeed();
        if (stats.pierce() > 0) {
            speed = Math.max(speed, 3.6F);
        }

        spawnSingleProjectile(level, turret, origin, aim, speed, stats, acidStacks, paralysisTicks);

        if (stats.multishot()) {
            // Exact +-0.27 perpendicular horizontal fan from JNPgenxinK02Procedure
            Vec3 leftAim = new Vec3(aim.x + 0.27 * aim.z, aim.y, aim.z - 0.27 * aim.x);
            Vec3 rightAim = new Vec3(aim.x - 0.27 * aim.z, aim.y, aim.z + 0.27 * aim.x);
            spawnSingleProjectile(level, turret, origin, leftAim, speed, stats, acidStacks, paralysisTicks);
            spawnSingleProjectile(level, turret, origin, rightAim, speed, stats, acidStacks, paralysisTicks);
        }
    }

    private static void spawnSingleProjectile(ServerLevel level, BaseTurretEntity turret, Vec3 origin, Vec3 direction,
                                              float speed, TurretStatsSnapshot stats, int acidStacks, int paralysisTicks) {
        TurretProjectileEntity proj = TurretProjectileEntity.create(level, turret, origin.x, origin.y, origin.z)
                .configure(
                        (float) stats.damage(),
                        stats.knockback(),
                        stats.pierce(),
                        (float) stats.explosiveRatio(),
                        stats.fireSeconds(),
                        stats.dryIceLevel(),
                        stats.frailtyPercent(),
                        acidStacks,
                        paralysisTicks,
                        stats.lifesteal()
                );
        proj.shoot(direction.x, direction.y, direction.z, speed, stats.spreadDegrees());
        level.addFreshEntity(proj);
    }

    private static void spawnBeamParticles(ServerLevel level, Vec3 from, Vec3 to,
                                           net.minecraft.core.particles.ParticleOptions particle, int steps) {
        for (int i = 1; i <= steps; i++) {
            double t = i / (double) steps;
            Vec3 pos = from.lerp(to, t);
            level.sendParticles(particle, pos.x, pos.y, pos.z, 1, 0.02, 0.02, 0.02, 0.0);
        }
    }
}
