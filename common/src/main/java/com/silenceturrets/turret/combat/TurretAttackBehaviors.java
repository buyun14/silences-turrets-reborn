package com.silenceturrets.turret.combat;

import com.silenceturrets.api.TurretAttackBehavior;
import com.silenceturrets.api.TurretStatsSnapshot;
import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.data.TurretDefinition;
import com.silenceturrets.turret.data.TurretDefinitions;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import com.silenceturrets.turret.entity.FieldOrbEntity;
import com.silenceturrets.turret.entity.TurretProjectileEntity;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Strategy registry implementing all 17 Silence's Turrets combat & support archetypes.
 */
public final class TurretAttackBehaviors {
    private static final Map<Identifier, TurretAttackBehavior> BEHAVIORS = new HashMap<>();

    static {
        register(TurretDefinitions.BEHAVIOR_BALLISTIC, TurretAttackBehaviors::ballisticAttack);
        register(TurretDefinitions.BEHAVIOR_ICE_CANNON, TurretAttackBehaviors::iceCannonAttack);
        register(TurretDefinitions.BEHAVIOR_HURRICANE, TurretAttackBehaviors::hurricaneAttack);
        register(TurretDefinitions.BEHAVIOR_DART_BURST, TurretAttackBehaviors::dartBurstAttack);
        register(TurretDefinitions.BEHAVIOR_FIREWORK_AOE, TurretAttackBehaviors::fireworkAoeAttack);
        register(TurretDefinitions.BEHAVIOR_JAMMER, TurretAttackBehaviors::jammerPulse);
        register(TurretDefinitions.BEHAVIOR_RAPID_ELECTRO, TurretAttackBehaviors::rapidElectroAttack);
        register(TurretDefinitions.BEHAVIOR_BALL_LIGHTNING, TurretAttackBehaviors::ballLightningAttack);
        register(TurretDefinitions.BEHAVIOR_PLASMA_RAIL, TurretAttackBehaviors::plasmaRailAttack);
        register(TurretDefinitions.BEHAVIOR_BLACK_HOLE, TurretAttackBehaviors::blackHoleAttack);
        register(TurretDefinitions.BEHAVIOR_ACID_SPRAY, TurretAttackBehaviors::acidSprayAttack);
        register(TurretDefinitions.BEHAVIOR_ACID_MORTAR, TurretAttackBehaviors::acidMortarAttack);
        register(TurretDefinitions.BEHAVIOR_HELLRAISER, TurretAttackBehaviors::hellraiserBeamAttack);
        register(TurretDefinitions.BEHAVIOR_SOUL_BALLISTA, TurretAttackBehaviors::soulBallistaAttack);
        register(TurretDefinitions.BEHAVIOR_STICKY_BOMB, TurretAttackBehaviors::stickyBombAttack);
        register(TurretDefinitions.BEHAVIOR_TYRANT_DUAL, TurretAttackBehaviors::tyrantDualAttack);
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
        if (target == null) return false;
        fireVolley(level, turret, target, stats, 0, 0, 0.0F, 0, 0);
        playTurretSound(level, turret.blockPosition(), SoundEvents.CROSSBOW_SHOOT, 0.7F, 1.0F);
        return true;
    }

    private static boolean iceCannonAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        fireVolley(level, turret, target, stats, 0, 0, 0.0F, Math.max(2, stats.dryIceLevel()), Math.max(15, stats.frailtyPercent()));
        if (ModContent.HYPOTHERMIA != null) {
            target.addEffect(new MobEffectInstance(ModContent.HYPOTHERMIA, 80, Math.max(0, turret.getDefinition().tier() - 1)));
        }
        level.sendParticles(ParticleTypes.SNOWFLAKE, turret.getX(), turret.getEyeY(), turret.getZ(), 5, 0.25, 0.25, 0.25, 0.05);
        playTurretSound(level, turret.blockPosition(), SoundEvents.SNOW_GOLEM_SHOOT, 0.8F, 0.8F);
        return true;
    }

    private static boolean hurricaneAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        fireVolley(level, turret, target, stats, 0, 0, 0.0F, stats.dryIceLevel(), Math.max(20, stats.frailtyPercent()));
        Vec3 push = target.position().subtract(turret.position()).multiply(1.0, 0.0, 1.0).normalize();
        target.push(push.x * 0.65, 0.25, push.z * 0.65);
        playTurretSound(level, turret.blockPosition(), SoundEvents.BREEZE_SHOOT, 0.7F, 1.2F);
        return true;
    }

    private static boolean dartBurstAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        Vec3 origin = turret.getEyePosition();
        Vec3 aim = target.getBoundingBox().getCenter().subtract(origin);
        float speed = turret.getDefinition().projectileSpeed();
        for (int i = -2; i <= 2; i++) {
            double angle = i * 0.14;
            Vec3 fanned = new Vec3(aim.x + angle * aim.z, aim.y, aim.z - angle * aim.x);
            spawnSingleProjectile(level, turret, origin, fanned, speed, stats, 0, 0, 0.0F, stats.dryIceLevel(), stats.frailtyPercent());
        }
        playTurretSound(level, turret.blockPosition(), SoundEvents.ARROW_SHOOT, 0.7F, 1.4F);
        return true;
    }

    private static boolean fireworkAoeAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        fireVolley(level, turret, target, stats, 0, 0, (float) Math.max(0.65, stats.explosiveRatio()), stats.dryIceLevel(), stats.frailtyPercent());
        level.sendParticles(ParticleTypes.FIREWORK, turret.getX(), turret.getEyeY(), turret.getZ(), 5, 0.2, 0.2, 0.2, 0.08);
        playTurretSound(level, turret.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.7F, 1.1F);
        return true;
    }

    private static boolean jammerPulse(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        AABB area = target.getBoundingBox().inflate(4.5);
        for (LivingEntity enemy : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (enemy instanceof Enemy && !(enemy instanceof BaseTurretEntity) && !(enemy instanceof Player)) {
                enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 1));
                enemy.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1));
                enemy.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0));
            }
        }
        spawnBeamParticles(level, turret.getEyePosition(), target.getBoundingBox().getCenter(), ParticleTypes.WITCH, 10);
        playTurretSound(level, turret.blockPosition(), SoundEvents.BEACON_AMBIENT, 0.7F, 1.6F);
        return true;
    }

    private static boolean rapidElectroAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        fireVolley(level, turret, target, stats, 0, 12, 0.0F, stats.dryIceLevel(), stats.frailtyPercent());
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, turret.getX(), turret.getEyeY(), turret.getZ(), 4, 0.2, 0.2, 0.2, 0.06);
        playTurretSound(level, turret.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), 0.3F, 1.9F);
        return true;
    }

    private static boolean ballLightningAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        Vec3 origin = turret.getEyePosition();
        Vec3 dir = target.getBoundingBox().getCenter().subtract(origin);
        FieldOrbEntity.spawn(level, turret, FieldOrbEntity.KIND_BALL_LIGHTNING, origin, dir, (float) stats.damage(), 3.8, 80);
        playTurretSound(level, turret.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, 0.35F, 1.8F);
        return true;
    }

    private static boolean blackHoleAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        Vec3 origin = turret.getEyePosition();
        Vec3 dir = target.getBoundingBox().getCenter().subtract(origin);
        FieldOrbEntity.spawn(level, turret, FieldOrbEntity.KIND_BLACK_HOLE, origin, dir, (float) stats.damage(), 5.0, 100);
        playTurretSound(level, turret.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, 0.7F, 0.6F);
        return true;
    }

    private static boolean acidSprayAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        int stacks = 3 + turret.getDefinition().tier() * 2;
        fireVolley(level, turret, target, stats, stacks, 0, 0.0F, stats.dryIceLevel(), stats.frailtyPercent());
        level.sendParticles(ParticleTypes.SNEEZE, turret.getX(), turret.getEyeY(), turret.getZ(), 4, 0.2, 0.2, 0.2, 0.05);
        playTurretSound(level, turret.blockPosition(), SoundEvents.LLAMA_SPIT, 0.7F, 1.2F);
        return true;
    }

    private static boolean acidMortarAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        double splashRadius = 4.0 + turret.getDefinition().tier();
        AABB blast = target.getBoundingBox().inflate(splashRadius);
        int stacks = 5 + turret.getDefinition().tier() * 2;
        for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, blast)) {
            if (!(mob instanceof BaseTurretEntity) && !(mob instanceof Player) && mob.isAlive()) {
                mob.hurtServer(level, level.damageSources().magic(), (float) stats.damage());
                if (ModContent.ACID_ETCHING != null) {
                    MobEffectInstance existing = mob.getEffect(ModContent.ACID_ETCHING);
                    int next = existing != null ? Math.min(40, existing.getAmplifier() + stacks) : (stacks - 1);
                    mob.addEffect(new MobEffectInstance(ModContent.ACID_ETCHING, 140, next));
                }
                if (ModContent.HYPOTHERMIA != null) {
                    mob.addEffect(new MobEffectInstance(ModContent.HYPOTHERMIA, 80, 0));
                }
                if (!mob.isAlive()) {
                    turret.onTurretKill(level, mob);
                }
            }
        }
        level.sendParticles(ParticleTypes.SNEEZE, target.getX(), target.getY() + 0.5, target.getZ(), 18, splashRadius * 0.4, 0.5, splashRadius * 0.4, 0.08);
        playTurretSound(level, target.blockPosition(), SoundEvents.SPLASH_POTION_BREAK, 0.9F, 0.7F);
        return true;
    }

    private static boolean hellraiserBeamAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        int existingHatred = 0;
        if (ModContent.HATRED != null) {
            MobEffectInstance current = target.getEffect(ModContent.HATRED);
            if (current != null) existingHatred = current.getAmplifier();
        }
        double rampedDamage = Math.min(stats.maxDamage(), stats.damage() + (existingHatred / 2.0));
        boolean hit = target.hurtServer(level, level.damageSources().inFire(), (float) rampedDamage);
        if (hit) {
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 0));
            if (ModContent.HATRED != null) {
                target.addEffect(new MobEffectInstance(ModContent.HATRED, 200, Math.min(100, existingHatred + 5)));
            }
            if (target instanceof Mob mob) mob.setTarget(turret);
            if (stats.lifesteal() > 0.0) turret.heal((float) stats.lifesteal());
            turret.notifyTargetHit(level, target, rampedDamage);
            if (!target.isAlive()) turret.onTurretKill(level, target);
        }
        spawnBeamParticles(level, turret.getEyePosition(), target.getBoundingBox().getCenter(), ParticleTypes.FLAME, 12);
        playTurretSound(level, turret.blockPosition(), SoundEvents.BLAZE_SHOOT, 0.6F, 1.3F);
        return true;
    }

    private static boolean soulBallistaAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        fireVolley(level, turret, target, stats, 0, 0, 0.0F, stats.dryIceLevel(), stats.frailtyPercent());
        if (ModContent.SOUL_BURNING != null) {
            target.addEffect(new MobEffectInstance(ModContent.SOUL_BURNING, 140, turret.getDefinition().tier() * 2));
        }
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, turret.getX(), turret.getEyeY(), turret.getZ(), 5, 0.2, 0.2, 0.2, 0.04);
        playTurretSound(level, turret.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), 0.8F, 1.2F);
        return true;
    }

    private static boolean stickyBombAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        fireVolley(level, turret, target, stats, 0, 0, 0.0F, stats.dryIceLevel(), stats.frailtyPercent());
        if (ModContent.STICKY_BOMB != null) {
            MobEffectInstance current = target.getEffect(ModContent.STICKY_BOMB);
            int nextAmp = current != null ? Math.min(8, current.getAmplifier() + 1) : 1;
            target.addEffect(new MobEffectInstance(ModContent.STICKY_BOMB, 50, nextAmp));
        }
        playTurretSound(level, turret.blockPosition(), SoundEvents.SLIME_SQUISH, 0.7F, 0.9F);
        return true;
    }

    /**
     * Tyrant Cannon dual-mode: close-range melee bite with 5 HP lifesteal, or heavy ranged cannon shot.
     */
    private static boolean tyrantDualAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        if (turret.distanceToSqr(target) <= 20.25) { // <= 4.5 blocks: melee chomp + lifesteal
            double meleeDmg = Math.max(stats.maxDamage(), stats.damage());
            if (target.hurtServer(level, level.damageSources().mobAttack(turret), (float) meleeDmg)) {
                turret.heal((float) (5.0 + stats.lifesteal()));
                level.sendParticles(ParticleTypes.CRIMSON_SPORE, target.getX(), target.getY() + 0.8, target.getZ(), 8, 0.3, 0.3, 0.3, 0.05);
                if (!target.isAlive()) turret.onTurretKill(level, target);
            }
            playTurretSound(level, turret.blockPosition(), SoundEvents.RAVAGER_ATTACK, 0.8F, 1.1F);
            return true;
        }
        return ballisticAttack(level, turret, target, stats);
    }

    private static boolean plasmaRailAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        Vec3 from = turret.getEyePosition();
        Vec3 to = target.getBoundingBox().getCenter();
        Vec3 dir = to.subtract(from).normalize();
        double beamLength = Math.min(stats.range(), from.distanceTo(to) + 3.0);

        AABB searchBox = new AABB(from, from.add(dir.scale(beamLength))).inflate(1.2);
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, searchBox);
        int hits = 0;
        int maxHits = 2 + stats.pierce();
        for (LivingEntity entity : candidates) {
            if (hits >= maxHits) break;
            if (entity instanceof BaseTurretEntity || entity instanceof Player || !entity.isAlive()) continue;
            if (entity.getBoundingBox().inflate(0.6).clip(from, from.add(dir.scale(beamLength))).isPresent()) {
                if (entity.hurtServer(level, level.damageSources().magic(), (float) stats.damage())) {
                    if (ModContent.PARALYSIS != null) {
                        entity.addEffect(new MobEffectInstance(ModContent.PARALYSIS, 20, 0));
                    }
                    turret.notifyTargetHit(level, entity, stats.damage());
                    if (!entity.isAlive()) turret.onTurretKill(level, entity);
                    hits++;
                }
            }
        }
        spawnBeamParticles(level, from, from.add(dir.scale(beamLength)), ParticleTypes.ELECTRIC_SPARK, 20);
        playTurretSound(level, turret.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, 0.6F, 1.8F);
        return true;
    }

    private static boolean healingPylonPulse(ServerLevel level, BaseTurretEntity turret, LivingEntity ignoredTarget, TurretStatsSnapshot stats) {
        TurretDefinition def = turret.getDefinition();
        double availableSelfHp = Math.max(0.0, turret.getHealth() - 2.0);
        double transferCost = Math.min(def.healTransferBase(), availableSelfHp);
        double healBudget = transferCost * def.healTransferMultiplier();

        AABB area = turret.getBoundingBox().inflate(stats.range());
        double spentHeal = 0.0;
        if (healBudget > 0.0) {
            for (BaseTurretEntity ally : level.getEntitiesOfClass(BaseTurretEntity.class, area)) {
                if (ally == turret || !ally.isAlive() || ally.getDefinition().supportPylon()
                        || ally.getDefinition().hostile() || ally.getDefinition().trainingDummy()) continue;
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
        // Lv4 Pylon self-regeneration
        if (def.tier() >= 4 && turret.getHealth() < turret.getMaxHealth()) {
            turret.heal(2.0F);
        }

        if (stats.dryIceLevel() > 0 || stats.frailtyPercent() > 0) {
            for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, area)) {
                if (mob instanceof BaseTurretEntity || mob instanceof Player || !mob.isAlive()) continue;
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
                                   TurretStatsSnapshot stats, int acidStacks, int paralysisTicks,
                                   float minExplosive, int dryIce, int frailty) {
        Vec3 origin = turret.getEyePosition();
        Vec3 aim = target.getBoundingBox().getCenter().subtract(origin);
        float speed = turret.getDefinition().projectileSpeed();
        if (stats.pierce() > 0) speed = Math.max(speed, 3.6F);
        float explosive = Math.max(minExplosive, (float) stats.explosiveRatio());

        spawnSingleProjectile(level, turret, origin, aim, speed, stats, acidStacks, paralysisTicks, explosive, dryIce, frailty);

        if (stats.multishot()) {
            Vec3 leftAim = new Vec3(aim.x + 0.27 * aim.z, aim.y, aim.z - 0.27 * aim.x);
            Vec3 rightAim = new Vec3(aim.x - 0.27 * aim.z, aim.y, aim.z + 0.27 * aim.x);
            spawnSingleProjectile(level, turret, origin, leftAim, speed, stats, acidStacks, paralysisTicks, explosive, dryIce, frailty);
            spawnSingleProjectile(level, turret, origin, rightAim, speed, stats, acidStacks, paralysisTicks, explosive, dryIce, frailty);
        }
    }

    private static void spawnSingleProjectile(ServerLevel level, BaseTurretEntity turret, Vec3 origin, Vec3 direction,
                                              float speed, TurretStatsSnapshot stats, int acidStacks, int paralysisTicks,
                                              float explosive, int dryIce, int frailty) {
        TurretProjectileEntity proj = TurretProjectileEntity.create(level, turret, origin.x, origin.y, origin.z)
                .configure(
                        (float) stats.damage(),
                        stats.knockback(),
                        stats.pierce(),
                        explosive,
                        stats.fireSeconds(),
                        dryIce,
                        frailty,
                        acidStacks,
                        paralysisTicks,
                        stats.lifesteal()
                );
        proj.shoot(direction.x, direction.y, direction.z, speed, stats.spreadDegrees());
        level.addFreshEntity(proj);
    }

    private static void playTurretSound(ServerLevel level, BlockPos pos, SoundEvent sound, float volume, float pitch) {
        if (!TurretConfig.muteTurretSounds()) {
            level.playSound(null, pos, sound, SoundSource.BLOCKS, volume, pitch);
        }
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
