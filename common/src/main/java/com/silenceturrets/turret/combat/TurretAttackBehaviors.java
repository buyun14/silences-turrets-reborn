package com.silenceturrets.turret.combat;

import com.silenceturrets.api.TurretAttackBehavior;
import com.silenceturrets.api.TurretStatsSnapshot;
import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.data.TurretDefinition;
import com.silenceturrets.turret.data.TurretDefinitions;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import com.silenceturrets.turret.entity.ClockworkGuardEntity;
import com.silenceturrets.turret.entity.FieldOrbEntity;
import com.silenceturrets.turret.entity.RollingLogEntity;
import com.silenceturrets.turret.entity.SpikePileEntity;
import com.silenceturrets.turret.entity.TurretProjectileEntity;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Strategy registry implementing all 22 distinct Silence's Turrets combat & support archetypes,
 * pairing each turret with its authentic 3D projectile model, client-side trail, custom sound,
 * and faithful faction mechanics while keeping server overhead minimal.
 */
public final class TurretAttackBehaviors {
    private static final Map<ResourceLocation, TurretAttackBehavior> BEHAVIORS = new HashMap<>();

    static {
        register(TurretDefinitions.BEHAVIOR_BALLISTIC, TurretAttackBehaviors::ballisticAttack);
        register(TurretDefinitions.BEHAVIOR_CANNON, TurretAttackBehaviors::cannonAttack);
        register(TurretDefinitions.BEHAVIOR_CROSSBOW, TurretAttackBehaviors::crossbowAttack);
        register(TurretDefinitions.BEHAVIOR_SUPER_CROSSBOW, TurretAttackBehaviors::superCrossbowAttack);
        register(TurretDefinitions.BEHAVIOR_HEAVY_CROSSBOW, TurretAttackBehaviors::heavyCrossbowAttack);
        register(TurretDefinitions.BEHAVIOR_ICE_CANNON, TurretAttackBehaviors::iceCannonAttack);
        register(TurretDefinitions.BEHAVIOR_HURRICANE, TurretAttackBehaviors::hurricaneAttack);
        register(TurretDefinitions.BEHAVIOR_DART_BURST, TurretAttackBehaviors::dartBurstAttack);
        register(TurretDefinitions.BEHAVIOR_GIANT_DART, TurretAttackBehaviors::giantDartAttack);
        register(TurretDefinitions.BEHAVIOR_SENTRY_GUN, TurretAttackBehaviors::sentryGunAttack);
        register(TurretDefinitions.BEHAVIOR_CANDY, TurretAttackBehaviors::candyAttack);
        register(TurretDefinitions.BEHAVIOR_FIREWORK_AOE, TurretAttackBehaviors::fireworkAoeAttack);
        register(TurretDefinitions.BEHAVIOR_JAMMER, TurretAttackBehaviors::jammerPulse);
        register(TurretDefinitions.BEHAVIOR_RAPID_ELECTRO, TurretAttackBehaviors::rapidElectroAttack);
        register(TurretDefinitions.BEHAVIOR_BALL_LIGHTNING, TurretAttackBehaviors::ballLightningAttack);
        register(TurretDefinitions.BEHAVIOR_PLASMA_TURRET, TurretAttackBehaviors::plasmaTurretAttack);
        register(TurretDefinitions.BEHAVIOR_PLASMA_RAIL, TurretAttackBehaviors::plasmaRailAttack);
        register(TurretDefinitions.BEHAVIOR_BLACK_HOLE, TurretAttackBehaviors::blackHoleAttack);
        register(TurretDefinitions.BEHAVIOR_ACID_SPRAY, TurretAttackBehaviors::acidSprayAttack);
        register(TurretDefinitions.BEHAVIOR_ACID_EATER, TurretAttackBehaviors::acidEaterAttack);
        register(TurretDefinitions.BEHAVIOR_ACID_CROSSBOW, TurretAttackBehaviors::acidCrossbowAttack);
        register(TurretDefinitions.BEHAVIOR_ACID_MORTAR, TurretAttackBehaviors::acidMortarAttack);
        register(TurretDefinitions.BEHAVIOR_HELLRAISER, TurretAttackBehaviors::hellraiserBeamAttack);
        register(TurretDefinitions.BEHAVIOR_SOUL_BALLISTA, TurretAttackBehaviors::soulBallistaAttack);
        register(TurretDefinitions.BEHAVIOR_STICKY_BOMB, TurretAttackBehaviors::stickyBombAttack);
        register(TurretDefinitions.BEHAVIOR_AMETHYST_CANNON, TurretAttackBehaviors::amethystCannonAttack);
        register(TurretDefinitions.BEHAVIOR_TYRANT_DUAL, TurretAttackBehaviors::tyrantDualAttack);
        register(TurretDefinitions.BEHAVIOR_CLOUD_CANNON, TurretAttackBehaviors::cloudCannonAttack);
        register(TurretDefinitions.BEHAVIOR_HEALING_PYLON, TurretAttackBehaviors::healingPylonPulse);
        register(TurretDefinitions.BEHAVIOR_ALCHEMIST_BREW, TurretAttackBehaviors::alchemistBrewPulse);
        register(TurretDefinitions.BEHAVIOR_TACTICAL_RADAR, TurretAttackBehaviors::tacticalRadarPulse);
        register(TurretDefinitions.BEHAVIOR_CLOCKWORK_BARRACKS, TurretAttackBehaviors::clockworkBarracksPulse);
        register(TurretDefinitions.BEHAVIOR_SPIKE_FACTORY, TurretAttackBehaviors::spikeFactoryPulse);
        register(TurretDefinitions.BEHAVIOR_EAGLE_ARTILLERY, TurretAttackBehaviors::eagleArtilleryPulse);
        register(TurretDefinitions.BEHAVIOR_SCATTERSHOT, TurretAttackBehaviors::scattershotAttack);
        register(TurretDefinitions.BEHAVIOR_AIR_SWEEPER, TurretAttackBehaviors::airSweeperAttack);
        register(TurretDefinitions.BEHAVIOR_SPARKY_CANNON, TurretAttackBehaviors::sparkyCannonAttack);
        register(TurretDefinitions.BEHAVIOR_LOG_LAUNCHER, TurretAttackBehaviors::logLauncherAttack);
        register(TurretDefinitions.BEHAVIOR_GLAIVE_RICOCHET, TurretAttackBehaviors::glaiveRicochetAttack);
        register(TurretDefinitions.BEHAVIOR_MAGNETIC_DISARMER, TurretAttackBehaviors::magneticDisarmerPulse);
    }

    private TurretAttackBehaviors() {
    }

    public static void register(ResourceLocation id, TurretAttackBehavior behavior) {
        BEHAVIORS.put(id, behavior);
    }

    public static TurretAttackBehavior get(ResourceLocation id) {
        return BEHAVIORS.getOrDefault(id, TurretAttackBehaviors::ballisticAttack);
    }

    private static boolean ballisticAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        String path = turret.getDefinition().id().getPath();
        boolean isCannon = path.contains("cannon");
        boolean isSentry = path.contains("sentry");

        ProjectileStyle style = isCannon ? ProjectileStyle.CANNONBALL : ProjectileStyle.BOLT;
        fireVolley(level, turret, target, stats, style, 0, 0, 0.0F, 0, 0, 0, 0, p -> {});

        if (isCannon) {
            level.sendParticles(ParticleTypes.SMOKE, turret.getX(), turret.getEyeY(), turret.getZ(), 4, 0.15, 0.15, 0.15, 0.04);
            playTurretSound(level, turret.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), 0.35F, 1.55F);
        } else if (isSentry) {
            playTurretSound(level, turret.blockPosition(), SoundEvents.DISPENSER_LAUNCH, 0.45F, 1.85F);
        } else {
            playTurretSound(level, turret.blockPosition(), SoundEvents.CROSSBOW_SHOOT, 0.7F, 1.05F);
        }
        return true;
    }

    private static boolean cannonAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        TurretDefinition def = turret.getDefinition();
        float speed = stats.pierce() > 0 ? 4.0F : def.projectileSpeed();
        int life = Math.max(8, (int) Math.ceil(stats.range() / speed) + 4);
        Vec3 origin = turret.position().add(0.0, 0.45, 0.0);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(origin);

        fireZeroGVolley(level, turret, origin, aim, speed, stats, ProjectileStyle.CANNONBALL, 1, life, p -> {});

        // Lv3 & Lv4 signature: 70% chance to fire 2 wide-spread (16°) close-range shotgun follow-up shells at +3t/+6t (35% dmg)
        if (def.tier() >= 3 && level.getRandom().nextDouble() < 0.7) {
            float subDmg = (float) (stats.damage() * 0.35);
            for (int delay : new int[] { 3, 6 }) {
                turret.scheduleDelayedAction(delay, () -> {
                    Vec3 subOrigin = turret.position().add(0.0, 0.45, 0.0);
                    Vec3 subAim = target.isAlive() ? target.getBoundingBox().getCenter().subtract(subOrigin) : aim;
                    TurretProjectileEntity sub = TurretProjectileEntity.create(level, turret, subOrigin.x, subOrigin.y, subOrigin.z)
                            .setStyle(ProjectileStyle.CANNONBALL)
                            .configure(subDmg, 1 + stats.knockback(), stats.pierce(), (float) stats.explosiveRatio(),
                                    stats.fireSeconds(), stats.dryIceLevel(), stats.frailtyPercent(), 0, 0, stats.lifesteal())
                            .setMaxLifeTicks(life);
                    sub.setNoGravity(true);
                    sub.shoot(subAim.x, subAim.y, subAim.z, speed, 16.0F + stats.spreadDegrees());
                    level.addFreshEntity(sub);
                });
            }
        }

        if (!def.hostile() && stats.largeFireworksBonus() > 0.0) {
            spawnLargeFireworksBonus(level, turret, target, origin, aim, stats);
        }
        level.sendParticles(ParticleTypes.SMOKE, origin.x, origin.y, origin.z, 5, 0.15, 0.15, 0.15, 0.04);
        playTurretSound(level, turret.blockPosition(), SoundEvents.DISPENSER_LAUNCH, 0.9F, 0.2F);
        return true;
    }

    private static boolean crossbowAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        TurretDefinition def = turret.getDefinition();
        float speed = stats.pierce() > 0 ? 4.0F : def.projectileSpeed();
        int life = Math.max(8, (int) Math.ceil(stats.range() / speed) + 4);
        Vec3 origin = turret.position().add(0.0, 0.35, 0.0);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(origin);

        fireZeroGVolley(level, turret, origin, aim, speed, stats, ProjectileStyle.BOLT, 0, life, p -> {});
        playTurretSound(level, turret.blockPosition(), SoundEvents.ARROW_SHOOT, 0.85F, 1.05F);

        // Lv3 & Lv4 signature: 2-shot burst (t=0, t+2) within 30t cycle!
        if (def.tier() >= 3) {
            turret.scheduleDelayedAction(2, () -> {
                Vec3 o2 = turret.position().add(0.0, 0.35, 0.0);
                Vec3 a2 = target.isAlive() ? target.getBoundingBox().getCenter().subtract(o2) : aim;
                fireZeroGVolley(level, turret, o2, a2, speed, stats, ProjectileStyle.BOLT, 0, life, p -> {});
                playTurretSound(level, turret.blockPosition(), SoundEvents.ARROW_SHOOT, 0.75F, 1.12F);
            });
        }

        if (!def.hostile() && stats.largeFireworksBonus() > 0.0) {
            spawnLargeFireworksBonus(level, turret, target, origin, aim, stats);
        }
        return true;
    }

    private static boolean superCrossbowAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        float speed = 3.0F;
        int life = Math.max(10, (int) Math.ceil(stats.range() / speed) + 4);
        Vec3 origin = turret.position().add(0.0, 0.35, 0.0);
        Vec3 initialAim = target.getBoundingBox().getCenter().subtract(origin);

        // Authentic 5-bolt seamless gatling stream (t+0, +2, +4, +6, +8) -> 35 base DPS + KB 1, throttled audio!
        for (int i = 0; i < 5; i++) {
            int delay = i * 2;
            turret.scheduleDelayedAction(delay, () -> {
                Vec3 o = turret.position().add(0.0, 0.35, 0.0);
                Vec3 a = target.isAlive() ? target.getBoundingBox().getCenter().subtract(o) : initialAim;
                fireZeroGVolley(level, turret, o, a, speed, stats, ProjectileStyle.BOLT, 1, life, p -> {});
            });
        }
        if (!turret.getDefinition().hostile() && stats.largeFireworksBonus() > 0.0) {
            spawnLargeFireworksBonus(level, turret, target, origin, initialAim, stats);
        }
        playTurretSound(level, turret.blockPosition(), SoundEvents.ARROW_SHOOT, 0.32F, 1.35F);
        return true;
    }

    private static boolean heavyCrossbowAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        float speed = stats.pierce() > 0 ? 4.0F : 2.2F;
        int life = Math.max(10, (int) Math.ceil(stats.range() / speed) + 4);
        Vec3 origin = turret.position().add(0.0, 0.74, 0.0);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(origin);

        // Authentic Heavy Crossbow: high single-shot 35 dmg, base pierce 0 (scales with chip), heavy KB 2, zero-gravity!
        fireZeroGVolley(level, turret, origin, aim, speed, stats, ProjectileStyle.HEAVY_BOLT, 2, life, p -> {});
        if (!turret.getDefinition().hostile() && stats.largeFireworksBonus() > 0.0) {
            spawnLargeFireworksBonus(level, turret, target, origin, aim, stats);
        }
        level.sendParticles(ParticleTypes.CRIT, origin.x, origin.y, origin.z, 6, 0.2, 0.2, 0.2, 0.08);
        playTurretSound(level, turret.blockPosition(), SoundEvents.CROSSBOW_SHOOT, 1.0F, 0.55F);
        return true;
    }

    private static void fireZeroGVolley(ServerLevel level, BaseTurretEntity turret, Vec3 origin, Vec3 aim,
                                        float speed, TurretStatsSnapshot stats, ProjectileStyle style,
                                        int extraKnockback, int lifeTicks, Consumer<TurretProjectileEntity> customizer) {
        Vec3[] dirs = stats.multishot()
                ? new Vec3[] {
                        aim,
                        new Vec3(aim.x + 0.27 * aim.z, aim.y, aim.z - 0.27 * aim.x),
                        new Vec3(aim.x - 0.27 * aim.z, aim.y, aim.z + 0.27 * aim.x)
                }
                : new Vec3[] { aim };
        for (Vec3 d : dirs) {
            spawnSingleProjectile(level, turret, origin, d, speed, stats, style,
                    0, 0, (float) stats.explosiveRatio(), stats.dryIceLevel(), stats.frailtyPercent(),
                    0, extraKnockback, p -> {
                        p.setNoGravity(true);
                        p.setMaxLifeTicks(lifeTicks);
                        customizer.accept(p);
                    });
        }
    }

    /**
     * Authentic Ice Cannon Lv1 / Lv2 / Lv3 signature behavior (BXJNPgenxinK02 + BXJNP2genxinK02 + BXJNPFFFF):
     * - Zero-gravity ice projectile: steady heavy 1.2 speed normally, surging to 4.0 high-velocity rail slug with Piercing chip!
     * - Lv1: direct impact + 2.5-block i-frame-bypassing FREEZE splash + progressive Slowness I -> II + extinguish fire
     * - Lv2/Lv3: dual-zone frost detonation (1.5-block heavy core + directional AoE knockback, 2.5-block outer chill ring + 10s Hypothermia)
     * - Supports Multishot ±0.27 fan, Large Fireworks bonus salvo, and authentic crisp powder-snow firing sound
     */
    private static boolean iceCannonAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        int tier = turret.getDefinition().tier();
        boolean heavy = tier >= 2;
        ProjectileStyle style = heavy ? ProjectileStyle.ICE_SHARD : ProjectileStyle.ICE_BALL;

        Vec3 origin = turret.position().add(0.0, heavy ? 0.65 : 0.45, 0.0);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(origin);
        float speed = stats.pierce() > 0 ? 4.0F : 1.2F;
        int lifeTicks = Math.max(8, (int) Math.ceil(stats.range() / speed) + 4);
        double damageMult = stats.damage() / Math.max(1.0, turret.getDefinition().baseDamage());

        Vec3[] dirs = stats.multishot()
                ? new Vec3[] {
                        aim,
                        new Vec3(aim.x + 0.27 * aim.z, aim.y, aim.z - 0.27 * aim.x),
                        new Vec3(aim.x - 0.27 * aim.z, aim.y, aim.z + 0.27 * aim.x)
                }
                : new Vec3[] { aim };

        boolean steamMode = stats.thermalCore();
        for (Vec3 dir : dirs) {
            TurretProjectileEntity iceProj = TurretProjectileEntity.create(level, turret, origin.x, origin.y, origin.z)
                    .setStyle(steamMode ? ProjectileStyle.CANNONBALL : style)
                    .configure(
                            (float) stats.damage(),
                            stats.knockback(),
                            stats.pierce(),
                            (float) stats.explosiveRatio(),
                            steamMode ? Math.max(4, stats.fireSeconds()) : 0,
                            steamMode ? 0 : stats.dryIceLevel(),
                            stats.frailtyPercent(),
                            0,
                            0,
                            stats.lifesteal()
                    )
                    .setIceFrostBurst(heavy ? 2 : 1, damageMult)
                    .setThermalSteam(steamMode)
                    .setArcanePrism(stats.arcanePrism())
                    .setMaxLifeTicks(lifeTicks);
            iceProj.shoot(dir.x, dir.y, dir.z, speed, stats.spreadDegrees());
            level.addFreshEntity(iceProj);
        }

        if (!turret.getDefinition().hostile() && stats.largeFireworksBonus() > 0.0) {
            spawnLargeFireworksBonus(level, turret, target, origin, aim, stats);
        }

        level.sendParticles(steamMode ? ParticleTypes.CLOUD : ParticleTypes.SNOWFLAKE, origin.x, origin.y, origin.z, 8, 0.25, 0.25, 0.25, 0.06);
        playTurretSound(level, turret.blockPosition(), steamMode ? SoundEvents.LAVA_EXTINGUISH : SoundEvents.POWDER_SNOW_BREAK, 1.0F, heavy ? 1.55F : 1.85F);
        return true;
    }

    /**
     * Authentic Hurricane Ballista Lv1 / Lv2 (HurricanegenxinK + HurricaneA1FFFF + HurricaneA1JZ):
     * - Slow zero-gravity wind arrow (1.0 / 1.2) with 3-step homing updates (t=5, 10, 15)
     * - Quadratic flight-time damage multiplier up to 4.0x (Lv1: 3..12, Lv2: 4.5..18)
     * - Temporary zero-gravity wind knockback launch (7t Lv1 / 10t Lv2) creating self-synergizing knock-farther -> hit-harder loop!
     */
    private static boolean hurricaneAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        TurretDefinition def = turret.getDefinition();
        int floatTicks = def.tier() >= 3 ? 10 : 7;
        float speed = def.projectileSpeed();
        int life = Math.max(12, (int) Math.ceil(stats.range() * 1.2) + 4);
        Vec3 origin = turret.position().add(0.0, 0.35, 0.0);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(origin);

        // Main homing wind bolt
        TurretProjectileEntity main = TurretProjectileEntity.create(level, turret, origin.x, origin.y, origin.z)
                .setStyle(ProjectileStyle.HURRICANE_BOLT)
                .configure((float) stats.damage(), stats.knockback(), stats.pierce(), (float) stats.explosiveRatio(),
                        stats.fireSeconds(), stats.dryIceLevel(), stats.frailtyPercent(), 0, 0, stats.lifesteal())
                .setHurricaneWind(floatTicks)
                .setHoming(5, 5, 3, 0.85, 0.0, target)
                .setMaxLifeTicks(life);
        main.shoot(aim.x, aim.y, aim.z, speed, stats.spreadDegrees());
        level.addFreshEntity(main);

        // Multishot side arrows (non-homing HurricaneA3 faithful, still get quadratic distance damage & wind launch)
        if (stats.multishot()) {
            Vec3[] wings = new Vec3[] {
                    new Vec3(aim.x + 0.27 * aim.z, aim.y, aim.z - 0.27 * aim.x),
                    new Vec3(aim.x - 0.27 * aim.z, aim.y, aim.z + 0.27 * aim.x)
            };
            for (Vec3 w : wings) {
                TurretProjectileEntity wing = TurretProjectileEntity.create(level, turret, origin.x, origin.y, origin.z)
                        .setStyle(ProjectileStyle.HURRICANE_BOLT)
                        .configure((float) stats.damage(), stats.knockback(), 0, (float) stats.explosiveRatio(),
                                stats.fireSeconds(), stats.dryIceLevel(), stats.frailtyPercent(), 0, 0, stats.lifesteal())
                        .setHurricaneWind(floatTicks)
                        .setMaxLifeTicks(life);
                wing.shoot(w.x, w.y, w.z, speed, stats.spreadDegrees());
                level.addFreshEntity(wing);
            }
        }

        // Phase 3 Swarm Hive Chip synergy: +2 agile homing wind micro-swarm darts!
        if (stats.swarmHive()) {
            float swarmDmg = (float) (stats.damage() * 0.55);
            for (int s = 0; s < 2; s++) {
                double side = (s == 0) ? 0.35 : -0.35;
                Vec3 sAim = new Vec3(aim.x + side * aim.z, aim.y + 0.35, aim.z - side * aim.x);
                TurretProjectileEntity micro = TurretProjectileEntity.create(level, turret, origin.x, origin.y + 0.2, origin.z)
                        .setStyle(ProjectileStyle.HURRICANE_BOLT)
                        .configure(swarmDmg, stats.knockback(), 0, (float) stats.explosiveRatio(),
                                stats.fireSeconds(), stats.dryIceLevel(), stats.frailtyPercent(), 0, 0, stats.lifesteal())
                        .setHurricaneWind(Math.max(4, floatTicks - 2))
                        .setHoming(2, 3, 5, 1.15, 10.0, target)
                        .setMaxLifeTicks(life);
                micro.shoot(sAim.x, sAim.y, sAim.z, speed * 1.1F, 8.0F);
                level.addFreshEntity(micro);
            }
        }

        if (!def.hostile() && stats.largeFireworksBonus() > 0.0) {
            spawnLargeFireworksBonus(level, turret, target, origin, aim, stats);
        }
        level.sendParticles(ParticleTypes.CLOUD, origin.x, origin.y, origin.z, 5, 0.2, 0.2, 0.2, 0.06);
        playTurretSound(level, turret.blockPosition(), SoundEvents.BREEZE_SHOOT, 0.75F, 1.2F);
        return true;
    }

    private static boolean dartBurstAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        boolean acidDart = turret.getDefinition().tier() >= 2;
        float speed = stats.pierce() > 0 ? 4.0F : (acidDart ? 2.2F : 1.1F);
        float spread = (acidDart ? 10.0F : 14.0F) + stats.spreadDegrees();
        int zeroGTicks = acidDart ? 6 : 10;
        int life = Math.max(8, (int) Math.ceil(stats.range() / speed) + 5);
        int acidStacks = acidDart ? 2 : 0;
        Vec3 initialAim = target.getBoundingBox().getCenter().subtract(turret.getEyePosition());

        // Authentic rapid staggered 5-dart burst (7 homing swarm darts with Swarm Hive Chip!)
        int burstCount = stats.swarmHive() ? 7 : 5;
        for (int i = 0; i < burstCount; i++) {
            turret.scheduleDelayedAction(i, () -> {
                Vec3 origin = turret.position().add(0.0, 0.45, 0.0);
                Vec3 aim = target.isAlive() ? target.getBoundingBox().getCenter().subtract(origin) : initialAim;
                Vec3[] dirs = stats.multishot()
                        ? new Vec3[] {
                                aim,
                                new Vec3(aim.x + 0.27 * aim.z, aim.y, aim.z - 0.27 * aim.x),
                                new Vec3(aim.x - 0.27 * aim.z, aim.y, aim.z + 0.27 * aim.x)
                        }
                        : new Vec3[] { aim };
                for (Vec3 d : dirs) {
                    TurretProjectileEntity dart = TurretProjectileEntity.create(level, turret, origin.x, origin.y, origin.z)
                            .setStyle(acidDart ? ProjectileStyle.ACID_DART : ProjectileStyle.DART)
                            .configure((float) stats.damage(), stats.knockback(), stats.pierce(), (float) stats.explosiveRatio(),
                                    stats.fireSeconds(), stats.dryIceLevel(), stats.frailtyPercent(), 0, 0, stats.lifesteal())
                            .setNoGravityUntilTick(zeroGTicks)
                            .setArcanePrism(stats.arcanePrism())
                            .setMaxLifeTicks(life);
                    if (stats.swarmHive()) {
                        dart.setHoming(2, 4, 4, Math.max(1.2, speed * 0.9), 8.0, target);
                    }
                    if (acidDart) {
                        dart.setAcidProfile(1, 40, 0.05 + stats.acidRampBonus(), stats.acidCapBonus(), false, -1, -1, stats.plagueLevel());
                    } else if (stats.plagueLevel() > 0) {
                        dart.setPlagueLevel(stats.plagueLevel());
                    }
                    dart.shoot(d.x, d.y, d.z, speed, spread);
                    level.addFreshEntity(dart);
                }
            });
        }
        if (!turret.getDefinition().hostile() && stats.largeFireworksBonus() > 0.0) {
            spawnLargeFireworksBonus(level, turret, target, turret.getEyePosition(), initialAim, stats);
        }
        playTurretSound(level, turret.blockPosition(), SoundEvents.ARROW_SHOOT, 0.7F, 1.45F);
        return true;
    }

    /**
     * Authentic Giant Dart Launcher Lv1 & Lv2:
     * - Lv1: launches horizontal Hover-Saw disc that stops on contact and slices all nearby enemies 6x (every 10t) + Slowness II
     * - Lv2: Dual-weapon electric launcher firing 18t rapid electro bolts (3.6 lightning + Boss-scaled Paralysis + Weakness),
     *   plus every 3rd shot launches an emissive Electric Hover-Saw slicing 7x (1.5 lightning + Paralysis + Weakness)!
     */
    private static boolean giantDartAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        boolean electric = turret.getDefinition().tier() >= 3;
        Vec3 origin = turret.position().add(0.0, 0.6, 0.0);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(origin);

        if (!electric) {
            int cuts = Math.max(6, (int) Math.round(6.0 * stats.range() / 16.0));
            TurretProjectileEntity saw = TurretProjectileEntity.create(level, turret, origin.x, origin.y, origin.z)
                    .setStyle(ProjectileStyle.GIANT_DART_1)
                    .configure((float) stats.damage(), stats.knockback(), 0, (float) stats.explosiveRatio(),
                            stats.fireSeconds(), stats.dryIceLevel(), stats.frailtyPercent(), 0, 0, stats.lifesteal())
                    .setHoverSaw(1, cuts)
                    .setMaxLifeTicks(26);
            saw.shoot(aim.x, aim.y, aim.z, 1.2F, stats.spreadDegrees());
            level.addFreshEntity(saw);
            if (!turret.getDefinition().hostile() && stats.largeFireworksBonus() > 0.0) {
                spawnLargeFireworksBonus(level, turret, target, origin, aim, stats);
            }
            playTurretSound(level, turret.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.75F, 1.15F);
            return true;
        }

        // Lv2 Primary Weapon: rapid electric bolt every 18t
        float boltSpeed = stats.pierce() > 0 ? 4.0F : 2.0F;
        int boltLife = Math.max(8, (int) Math.ceil(stats.range() / boltSpeed) + 3);
        int paraTicks = (int) Math.max(0.0, stats.damage() * 3.5 - target.getMaxHealth() / 15.0);
        fireZeroGVolley(level, turret, origin, aim, boltSpeed, stats, ProjectileStyle.ELECTRO_BOLT, 0, boltLife, p -> {
            p.setDamageKind(TurretProjectileEntity.DamageKind.LIGHTNING);
        });
        if (paraTicks > 0 && ModContent.PARALYSIS != null) {
            target.addEffect(new MobEffectInstance(ModContent.PARALYSIS, paraTicks, 5));
        }
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 15, 0));
        SoundEvent electroSfx = ModContent.SOUND_PLASMA_RAIL != null
                ? ModContent.SOUND_PLASMA_RAIL.get() : SoundEvents.TRIDENT_THUNDER.value();
        playTurretSound(level, turret.blockPosition(), electroSfx, 0.45F, 1.55F);

        // Lv2 Secondary Weapon (every 3rd cycle): Emissive Electric Hover-Saw!
        if (turret.nextAttackCycle() % 3 == 2) {
            double dmgMult = stats.damage() / Math.max(1.0, turret.getDefinition().baseDamage());
            float sawDmg = (float) (1.5 * dmgMult);
            Vec3 highOrigin = turret.position().add(0.0, 1.35, 0.0);
            Vec3 sawAim = target.getBoundingBox().getCenter().subtract(highOrigin);
            TurretProjectileEntity eSaw = TurretProjectileEntity.create(level, turret, highOrigin.x, highOrigin.y, highOrigin.z)
                    .setStyle(ProjectileStyle.GIANT_DART_2)
                    .configure(sawDmg, 0, 0, 0.0F, stats.fireSeconds(), stats.dryIceLevel(), stats.frailtyPercent(), 0, 0, stats.lifesteal())
                    .setHoverSaw(2, 7)
                    .setMaxLifeTicks(28);
            eSaw.shoot(sawAim.x, sawAim.y, sawAim.z, 1.4F, 0.0F);
            level.addFreshEntity(eSaw);
            playTurretSound(level, turret.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.7F, 1.4F);
        }
        return true;
    }

    /**
     * Authentic Sentry Gun Lv1 / Lv2 & Hostile Modified Sentry Gun (BLEntity / BL2Entity / BL3Entity):
     * - 30t high-explosive shells detonating on entity OR block impact (zero block destruction)
     * - Lv1: 3.0 direct + 2.0 blast (2.0-block radius)
     * - Lv2: 4.0 direct + 3.0 blast with dynamic radius expanding from 2.5 -> 5.5 blocks (5..11 diameter) as damage multiplier scales!
     * - Modified (Hostile): timed proximity airburst (dist / 1.5) completely negated by raising a shield!
     */
    private static boolean sentryGunAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        TurretDefinition def = turret.getDefinition();
        boolean hostile = def.hostile();
        boolean lv2 = !hostile && def.tier() >= 3;

        Vec3 origin = turret.position().add(0.0, 0.45, 0.0);
        Vec3 targetCenter = target.getBoundingBox().getCenter();
        Vec3 aim = targetCenter.subtract(origin);
        double dist = aim.length();

        float speed = hostile ? 1.5F : (stats.pierce() > 0 ? 4.0F : 1.0F);
        int life = Math.max(10, (int) Math.ceil(stats.range() / speed) + 4);
        double dmgMult = stats.damage() / Math.max(1.0, def.baseDamage());

        float directDmg = hostile ? 1.0F : (float) stats.damage();
        float blastDmg = hostile ? (float) stats.damage() : (float) ((lv2 ? 3.0 : 2.0) * dmgMult);
        double blastRadius = hostile ? 2.25 : (lv2 ? 2.5 + Math.clamp(2.0 * (dmgMult - 1.0), 0.0, 3.0) : 2.0);
        int airburstTick = hostile ? Math.max(3, (int) Math.round(dist / 1.5)) : -1;

        Vec3[] dirs = (!hostile && stats.multishot())
                ? new Vec3[] {
                        aim,
                        new Vec3(aim.x + 0.27 * aim.z, aim.y, aim.z - 0.27 * aim.x),
                        new Vec3(aim.x - 0.27 * aim.z, aim.y, aim.z + 0.27 * aim.x)
                }
                : new Vec3[] { aim };

        for (Vec3 d : dirs) {
            TurretProjectileEntity shell = TurretProjectileEntity.create(level, turret, origin.x, origin.y, origin.z)
                    .setStyle(ProjectileStyle.SENTRY_SHELL)
                    .configure(directDmg, 1 + stats.knockback(), stats.pierce(), 0.0F,
                            stats.fireSeconds(), stats.dryIceLevel(), stats.frailtyPercent(), 0, 0, stats.lifesteal())
                    .setSentryExplosive(blastRadius, blastDmg, airburstTick, hostile)
                    .setMaxLifeTicks(life);
            shell.shoot(d.x, d.y, d.z, speed, stats.spreadDegrees());
            level.addFreshEntity(shell);
        }

        if (!hostile && stats.largeFireworksBonus() > 0.0) {
            spawnLargeFireworksBonus(level, turret, target, origin, aim, stats);
        }
        level.sendParticles(ParticleTypes.SMOKE, origin.x, origin.y, origin.z, 4, 0.15, 0.15, 0.15, 0.04);
        playTurretSound(level, turret.blockPosition(), SoundEvents.DISPENSER_LAUNCH, 0.9F, 0.25F);
        return true;
    }

    /**
     * Authentic Candy Turret Lv1 / Lv2 3-stage attack cycle (CandygenxinK04Procedure):
     * - Stage 0: CANDY_1 heavy single shot (9/13 TRIDENT damage, KB 1)
     * - Stage 1: CANDY_2 heavy knockback shot (9/13 TRIDENT damage, KB 2)
     * - Stage 2: 7-pellet 18° candy shotgun burst (2.0/3.5 per pellet, i-frame bypass, 10t zero-g then drop!)
     */
    private static boolean candyAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        TurretDefinition def = turret.getDefinition();
        int stage = turret.nextAttackCycle() % 3;
        Vec3 origin = turret.position().add(0.0, 0.45, 0.0);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(origin);
        double dmgMult = stats.damage() / Math.max(1.0, def.baseDamage());

        if (stage == 0 || stage == 1) {
            ProjectileStyle style = (stage == 0) ? ProjectileStyle.CANDY_1 : ProjectileStyle.CANDY_2;
            int kb = (stage == 0 ? 1 : 2) + stats.knockback();
            float speed = stats.pierce() > 0 ? 4.0F : 1.5F;
            int life = Math.max(10, (int) Math.ceil(stats.range() / speed) + 4);
            fireZeroGVolley(level, turret, origin, aim, speed, stats, style, kb, life,
                    p -> p.setDamageKind(TurretProjectileEntity.DamageKind.TRIDENT));
        } else {
            // Stage 2: 7-pellet candy shotgun burst!
            float pelletDmg = (float) ((def.tier() >= 3 ? 3.5 : 2.0) * dmgMult);
            float pelletSpeed = (float) (1.0 * Math.clamp(stats.range() / 17.0, 0.85, 1.4));
            for (int i = 0; i < 7; i++) {
                TurretProjectileEntity pellet = TurretProjectileEntity.create(level, turret, origin.x, origin.y, origin.z)
                        .setStyle(ProjectileStyle.CANDY_PELLET)
                        .configure(pelletDmg, stats.knockback(), stats.pierce(), (float) (stats.explosiveRatio() * 0.5),
                                stats.fireSeconds(), stats.dryIceLevel(), stats.frailtyPercent(), 0, 0, stats.lifesteal())
                        .setDamageKind(TurretProjectileEntity.DamageKind.TRIDENT)
                        .setNoGravityUntilTick(10)
                        .setMaxLifeTicks(22);
                pellet.shoot(aim.x, aim.y, aim.z, pelletSpeed, 18.0F + stats.spreadDegrees());
                level.addFreshEntity(pellet);
            }
        }

        if (!def.hostile() && stats.largeFireworksBonus() > 0.0) {
            spawnLargeFireworksBonus(level, turret, target, origin, aim, stats);
        }
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, origin.x, origin.y, origin.z, 5, 0.25, 0.25, 0.25, 0.06);
        playTurretSound(level, turret.blockPosition(), SoundEvents.DISPENSER_LAUNCH, 0.8F, stage == 2 ? 1.35F : 0.45F);
        return true;
    }

    /**
     * Authentic Firework Launcher signature behavior (Firework1genxinK02 + FireworkAfeiFFFF + LargeFireworks02):
     * - Triple fan salvo (center + ±0.27 lateral wing rockets) with iconic t+0/t+1/t+2 launch whoosh
     * - Zero-gravity fan-out followed by delayed homing curve at tick 24 (every 4 ticks for friendly,
     *   single lock-on turn for hostile modified launcher so players can dodge!)
     * - Zero-destruction explosion + 1.75-block i-frame-bypassing AOE on entity OR block impact
     * - Explosives chip mastery (1 + 1.5x) & Large Fireworks Lv1/Lv2 immediate agile homing bonus salvo
     */
    private static boolean fireworkAoeAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        boolean hostile = turret.getDefinition().hostile();
        ProjectileStyle style = hostile ? ProjectileStyle.FIREWORK_HOSTILE : ProjectileStyle.FIREWORK;

        Vec3 origin = turret.position().add(0.0, 0.75, 0.0);
        Vec3 targetAim = new Vec3(target.getX(), target.getY() + target.getBbHeight() * 0.7, target.getZ());
        Vec3 aim = targetAim.subtract(origin);

        // Faithful explosives chip mastery: 1 + 1.5 * explosives
        float rocketDmg = (float) (stats.damage() * (1.0 + 1.5 * stats.explosiveRatio()));
        double rangeScale = Math.clamp(stats.range() / 18.0, 0.85, 1.30);
        float centerSpeed = (float) (0.68 * rangeScale);
        float wingSpeed = (float) (0.78 * rangeScale);
        double targetDist = origin.distanceTo(targetAim);
        int homingStart = hostile
                ? (int) Math.clamp(Math.round(targetDist * 1.0), 14, 22)
                : (int) Math.clamp(Math.round(targetDist * 0.9), 10, 20);
        int homingInterval = hostile ? 4 : 3;
        int maxHomingUpdates = hostile ? 1 : -1;
        double retargetRadius = hostile ? 0.0 : 10.0;
        int lifeTicks = hostile ? 52 : 64;

        // 1. Center rocket + left/right ±0.27 fan rockets
        Vec3[] dirs = stats.multishot()
                ? new Vec3[] {
                        aim,
                        new Vec3(aim.x + 0.27 * aim.z, aim.y, aim.z - 0.27 * aim.x),
                        new Vec3(aim.x - 0.27 * aim.z, aim.y, aim.z + 0.27 * aim.x),
                        new Vec3(aim.x + 0.48 * aim.z, aim.y, aim.z - 0.48 * aim.x),
                        new Vec3(aim.x - 0.48 * aim.z, aim.y, aim.z + 0.48 * aim.x)
                }
                : new Vec3[] {
                        aim,
                        new Vec3(aim.x + 0.27 * aim.z, aim.y, aim.z - 0.27 * aim.x),
                        new Vec3(aim.x - 0.27 * aim.z, aim.y, aim.z + 0.27 * aim.x)
                };

        for (int i = 0; i < dirs.length; i++) {
            float spd = (i == 0) ? centerSpeed : wingSpeed;
            TurretProjectileEntity rocket = TurretProjectileEntity.create(level, turret, origin.x, origin.y, origin.z)
                    .setStyle(style)
                    .configure(
                            rocketDmg,
                            1 + stats.knockback(),
                            stats.pierce(),
                            0.0F,
                            stats.fireSeconds(),
                            stats.dryIceLevel(),
                            stats.frailtyPercent(),
                            0,
                            0,
                            stats.lifesteal()
                    )
                    .setFireworkBurst(1.75)
                    .setNapalmZone(stats.thermalCore() && !hostile)
                    .setArcanePrism(stats.arcanePrism())
                    .setHoming(homingStart, homingInterval, maxHomingUpdates, 0.85, retargetRadius, target)
                    .setMaxLifeTicks(lifeTicks);
            rocket.shoot(dirs[i].x, dirs[i].y, dirs[i].z, spd, stats.spreadDegrees());
            level.addFreshEntity(rocket);
        }

        // 2. Large Fireworks Lv1 / Lv2 signature bonus salvo (2 rockets for 1 module, 4 rockets when 2+ stacked!)
        if (!hostile && stats.largeFireworksBonus() > 0.0) {
            spawnLargeFireworksBonus(level, turret, target, origin, aim, stats);
        }

        level.sendParticles(ParticleTypes.FIREWORK, origin.x, origin.y, origin.z, 6, 0.25, 0.2, 0.25, 0.08);
        playTurretSound(level, turret.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.95F, 1.0F);
        turret.queueTripleLaunchSound();
        return true;
    }

    private static void spawnLargeFireworksBonus(ServerLevel level, BaseTurretEntity turret, LivingEntity target,
                                                 Vec3 origin, Vec3 aim, TurretStatsSnapshot stats) {
        boolean dualSalvo = stats.largeFireworksBonus() > 3.2;
        int largeCount = dualSalvo ? 4 : 2;
        double perRocketFactor = dualSalvo ? (stats.largeFireworksBonus() / 2.0) : stats.largeFireworksBonus();
        double techMult = com.silenceturrets.progression.TurretTechSavedData.get(level).damageMultiplier()
                * TurretConfig.globalDamageMultiplier();
        float largeDmg = (float) (perRocketFactor * techMult * Math.max(1.0, stats.damage() / 6.0));
        for (int j = 0; j < largeCount; j++) {
            float randSpeed = 0.55F + level.getRandom().nextFloat() * 0.35F;
            TurretProjectileEntity large = TurretProjectileEntity.create(level, turret, origin.x, origin.y + 0.1, origin.z)
                    .setStyle(ProjectileStyle.LARGE_FIREWORK)
                    .configure(
                            largeDmg,
                            1 + stats.knockback(),
                            0,
                            0.0F,
                            stats.fireSeconds(),
                            stats.dryIceLevel(),
                            stats.frailtyPercent(),
                            0,
                            0,
                            stats.lifesteal()
                    )
                    .setFireworkBurst(2.0)
                    .setHoming(4, 4, -1, 0.95, 12.0, target)
                    .setMaxLifeTicks(48);
            large.shoot(aim.x, aim.y, aim.z, randSpeed, 12.0F);
            level.addFreshEntity(large);
        }
    }

    private static boolean jammerPulse(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        com.silenceturrets.turret.entity.JammerDroneEntity.launch(level, turret, target, stats.range());
        level.sendParticles(ParticleTypes.WITCH, turret.getX(), turret.getEyeY(), turret.getZ(), 6, 0.2, 0.2, 0.2, 0.04);
        playTurretSound(level, turret.blockPosition(), SoundEvents.BEACON_ACTIVATE, 0.6F, 1.65F);
        return true;
    }

    /**
     * Authentic Rapid Electro Turret Lv1 / Lv2 (SJPEntity / SJP2Entity):
     * - Zero-gravity high-speed lightning bolts (2.0F, 4.0F with Piercing) bypassing i-frames
     * - Dynamic Boss-resistant Paralysis + Weakness I + Lightning Chain support
     * - Lv2 signature: continuous firing ramps spinUpHeat (+0.12/shot up to 1.0), accelerating fire rate 16t -> 8t!
     */
    private static boolean rapidElectroAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        boolean lv2 = turret.getDefinition().tier() >= 3;
        if (lv2) {
            turret.advanceSpinUp(0.12);
        }
        float speed = stats.pierce() > 0 ? 4.0F : 2.0F;
        int life = Math.max(8, (int) Math.ceil(stats.range() / speed) + 3);
        Vec3 origin = turret.position().add(0.0, 0.55, 0.0);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(origin);

        fireZeroGVolley(level, turret, origin, aim, speed, stats, ProjectileStyle.ELECTRO_BOLT, 0, life,
                p -> p.setElectricProfile(stats.paralysisBonus(), stats.lightningChainCount(), 15.0, 10, 0));

        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, origin.x, origin.y, origin.z, 5, 0.2, 0.2, 0.2, 0.06);
        SoundEvent sfx = ModContent.SOUND_PLASMA_RAIL != null ? ModContent.SOUND_PLASMA_RAIL.get() : SoundEvents.TRIDENT_THUNDER.value();
        playTurretSound(level, turret.blockPosition(), sfx, 0.42F, lv2 ? (float) (1.55 + turret.getSpinUpHeat() * 0.25) : 1.65F);
        return true;
    }

    /**
     * Authentic Plasma Turret (DCP5Entity):
     * - 80t heavy AOE electric mortar-cannon firing zero-gravity Plasma Orbs (1.6F, 4.0F with Piercing)
     * - Full 12.0 lightning AOE across 5x5 radius (2.5 blocks) on entity OR block impact + Weakness II / I + Paralysis!
     */
    private static boolean plasmaTurretAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        float speed = stats.pierce() > 0 ? 4.0F : 1.6F;
        int life = Math.max(10, (int) Math.ceil(stats.range() / speed) + 4);
        Vec3 origin = turret.position().add(0.0, 0.65, 0.0);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(origin);

        fireZeroGVolley(level, turret, origin, aim, speed, stats, ProjectileStyle.PLASMA_ORB, 1, life,
                p -> p.setPlasmaBlast(2.5, stats.paralysisBonus(), stats.lightningChainCount()));

        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, origin.x, origin.y, origin.z, 8, 0.25, 0.25, 0.25, 0.08);
        SoundEvent sfx = ModContent.SOUND_PLASMA_RAIL != null ? ModContent.SOUND_PLASMA_RAIL.get() : SoundEvents.TRIDENT_THUNDER.value();
        playTurretSound(level, turret.blockPosition(), sfx, 0.72F, 1.0F);
        return true;
    }

    private static boolean ballLightningAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        Vec3 origin = turret.position().add(0.0, 0.55, 0.0);
        Vec3 dir = target.getBoundingBox().getCenter().subtract(origin);
        FieldOrbEntity.spawn(level, turret, FieldOrbEntity.KIND_BALL_LIGHTNING, origin, dir,
                (float) stats.damage(), 2.0, 148, stats.paralysisBonus());
        SoundEvent sfx = ModContent.SOUND_PLASMA_RAIL != null ? ModContent.SOUND_PLASMA_RAIL.get() : SoundEvents.LIGHTNING_BOLT_THUNDER;
        playTurretSound(level, turret.blockPosition(), sfx, 0.55F, 1.25F);
        return true;
    }

    private static boolean blackHoleAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        Vec3 origin = turret.position().add(0.0, 0.65, 0.0);
        Vec3 dir = target.getBoundingBox().getCenter().subtract(origin);
        // Authentic Driving Core Lv3 synergy: +33% damage & +70t lifetime per slotted core!
        int cores = stats.drivingCore3Count();
        float dmg = (float) (stats.damage() * (1.0 + 0.33 * cores));
        int life = 190 + cores * 70;
        FieldOrbEntity.spawn(level, turret, FieldOrbEntity.KIND_BLACK_HOLE, origin, dir, dmg, 3.0, life, 0.0);
        playTurretSound(level, turret.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, 0.7F, 0.6F);
        return true;
    }

    /**
     * Authentic Acid Eater Lv1 / Lv2 / Lv3 (SuanEntity / Suan2Entity / Suan3Entity):
     * - Fires a slow (0.45) zero-gravity acid fog orb that bursts on entity OR block impact across 2.5-block radius
     * - Tier progression: Lv1 amp=8 + Slow I; Lv2 amp=11 + Slow I + Weak I; Lv3 amp=15 + Slow II + Weak I
     * - Unlocks 3.0x+ Acid Etching corrosion cap (acidCapBonus = 1.0 + Strong Acidity)
     */
    private static boolean acidEaterAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        int tier = turret.getDefinition().tier();
        int acidAmp = tier >= 3 ? 15 : (tier == 2 ? 11 : 8);
        int slowAmp = tier >= 3 ? 1 : 0;
        int weakAmp = tier >= 2 ? 0 : -1;
        float speed = 0.45F;
        int life = Math.max(20, (int) Math.ceil(stats.range() / 0.42));
        Vec3 origin = turret.position().add(0.0, 0.55, 0.0);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(origin);

        fireZeroGVolley(level, turret, origin, aim, speed, stats, ProjectileStyle.ACID_GLOB, 0, life, p -> {
            p.setMortarSplash(2.5, false);
            p.setAcidProfile(acidAmp, 50, 0.10 + stats.acidRampBonus(), 1.0 + stats.acidCapBonus(), false, slowAmp, weakAmp, stats.plagueLevel());
        });
        level.sendParticles(ParticleTypes.SNEEZE, origin.x, origin.y, origin.z, 6, 0.25, 0.25, 0.25, 0.05);
        SoundEvent acidSound = ModContent.SOUND_ACID_SPLASH != null ? ModContent.SOUND_ACID_SPLASH.get() : SoundEvents.LLAMA_SPIT;
        playTurretSound(level, turret.blockPosition(), acidSound, 0.85F, 1.05F);
        return true;
    }

    /**
     * Authentic Acid Crossbow Lv1 / Lv2 (AcidArrow1Entity / AcidArrow2Entity):
     * - Zero-gravity acid fog bolt (2.0F, 4.0F with Piercing)
     * - Direct 1.5 / 3.0 + Acid Etching amp=10/15 (100t) + Slowness II (100t) + Weakness I (100t)
     * - Repeated hits on already-etched targets ramp corrosion multiplier by +0.20 (+ Strong Acidity)!
     */
    private static boolean acidCrossbowAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        int tier = turret.getDefinition().tier();
        int acidAmp = tier >= 2 ? 15 : 10;
        float speed = stats.pierce() > 0 ? 4.0F : 2.0F;
        int life = Math.max(8, (int) Math.ceil(stats.range() / speed) + 4);
        Vec3 origin = turret.position().add(0.0, 0.45, 0.0);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(origin);

        fireZeroGVolley(level, turret, origin, aim, speed, stats, ProjectileStyle.ACID_BOLT, 0, life, p -> {
            p.setAcidProfile(acidAmp, 100, 0.20 + stats.acidRampBonus(), stats.acidCapBonus(), true, 1, 0, stats.plagueLevel());
        });
        level.sendParticles(ParticleTypes.SNEEZE, origin.x, origin.y, origin.z, 4, 0.2, 0.2, 0.2, 0.04);
        playTurretSound(level, turret.blockPosition(), SoundEvents.ARROW_SHOOT, 0.8F, 1.15F);
        return true;
    }

    private static boolean acidSprayAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        return acidEaterAttack(level, turret, target, stats);
    }

    /**
     * Authentic high-loft parabolic Acid Mortar Lv1 / Lv2 (AcidMortar1Entity / AcidMortar2Entity):
     * - Steep 66°-78° mortar arc clearing mid-range walls, landing in 5.0 / 6.0-block AOE crater
     * - NO built-in hypothermia (only chills if Dry Ice chip equipped!)
     * - Deals i-frame-bypassing 2.0 splash + Acid Etching amp=11/15 (cap 3.0x+) + Slow I/II + Weak I!
     */
    private static boolean acidMortarAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        Vec3 origin = turret.position().add(0.0, 0.9, 0.0);
        Vec3 targetPos = target.getBoundingBox().getCenter();
        Vec3 delta = targetPos.subtract(origin);
        double horizDist = Math.sqrt(delta.x * delta.x + delta.z * delta.z);

        // True steep parabolic mortar trajectory (approx 66°-76° elevation, matching gravity 0.05/t^2)
        double loftY = Math.max(12.0, horizDist * 1.45);
        Vec3 lobDir = new Vec3(delta.x, delta.y + loftY, delta.z);
        double totalVecLen = lobDir.length();
        // Solve approximate launch speed for parabolic flight time ~36-50 ticks
        float speed = (float) Math.clamp(0.95 + horizDist * 0.042 + Math.max(0.0, delta.y * 0.03), 1.05, 2.05);
        if (totalVecLen < 1.0E-4) return false;

        int tier = turret.getDefinition().tier();
        double splashRadius = tier >= 3 ? 6.0 : 5.0;
        int acidAmp = tier >= 3 ? 15 : 11;
        int slowAmp = tier >= 3 ? 1 : 0;

        Vec3[] dirs = stats.multishot()
                ? new Vec3[] {
                        lobDir,
                        new Vec3(lobDir.x + 0.18 * lobDir.z, lobDir.y, lobDir.z - 0.18 * lobDir.x),
                        new Vec3(lobDir.x - 0.18 * lobDir.z, lobDir.y, lobDir.z + 0.18 * lobDir.x)
                }
                : new Vec3[] { lobDir };

        for (Vec3 d : dirs) {
            spawnSingleProjectile(level, turret, origin, d, speed, stats, ProjectileStyle.ACID_MORTAR,
                    0, 0, 0.0F, stats.dryIceLevel(), stats.frailtyPercent(), 0, 0,
                    p -> {
                        p.setMortarSplash(splashRadius, false);
                        p.setAcidProfile(acidAmp, 50, 0.10 + stats.acidRampBonus(), 1.0 + stats.acidCapBonus(),
                                false, slowAmp, 0, stats.plagueLevel());
                    });
        }
        level.sendParticles(ParticleTypes.SNEEZE, origin.x, origin.y, origin.z, 8, 0.25, 0.25, 0.25, 0.06);
        SoundEvent acidSound = ModContent.SOUND_ACID_SPLASH != null ? ModContent.SOUND_ACID_SPLASH.get() : SoundEvents.SPLASH_POTION_BREAK;
        playTurretSound(level, turret.blockPosition(), acidSound, 0.9F, 0.75F);
        return true;
    }

    /**
     * Authentic Hellraiser Lv1..4 (DieEntity / Die2..4Entity):
     * - Fires zero-gravity homing 3D magic orb (HELL_ORB) every 40t
     * - Deals armor- & fire-immunity-bypassing MAGIC damage ramping via shared target HATRED (+5/+7/+9/+9 per hit)
     * - Applies WEAKNESS I (100t), forces aggro taunt, and built-in self-heal (0 / 0.75 / 1.0 / 1.0 HP per hit)!
     */
    private static boolean hellraiserBeamAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        int tier = turret.getDefinition().tier();
        int hatredStep = switch (tier) {
            case 1 -> 5;
            case 2 -> 7;
            default -> 9;
        };
        double selfHeal = tier == 1 ? 0.0 : (tier == 2 ? 0.75 : 1.0);
        Vec3 origin = turret.position().add(0.0, 0.7, 0.0);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(origin);
        double homingSpeed = 0.7 * Math.clamp(stats.range() / 16.0, 0.9, 1.4);
        int life = 8 + (int) Math.ceil(stats.range() / 0.7);

        TurretProjectileEntity orb = TurretProjectileEntity.create(level, turret, origin.x, origin.y, origin.z)
                .setStyle(ProjectileStyle.HELL_ORB)
                .configure((float) stats.damage(), stats.knockback(), 0, (float) stats.explosiveRatio(),
                        stats.fireSeconds(), stats.dryIceLevel(), stats.frailtyPercent(), 0, 0, stats.lifesteal())
                .setHellraiserOrb(hatredStep, stats.maxDamage(), selfHeal)
                .setHoming(1, 6, -1, homingSpeed, 8.0, target)
                .setMaxLifeTicks(life);
        orb.shoot(aim.x, aim.y, aim.z, 0.7F, stats.spreadDegrees());
        level.addFreshEntity(orb);

        level.sendParticles(ParticleTypes.FLAME, origin.x, origin.y, origin.z, 5, 0.2, 0.2, 0.2, 0.04);
        playTurretSound(level, turret.blockPosition(), SoundEvents.BLAZE_SHOOT, 0.65F, 1.15F);
        return true;
    }

    /**
     * Authentic Soul Ballista Lv1 / Lv2 (SoulNu1Entity / SoulNu2Entity):
     * - Zero-gravity Soul Bolt dealing 1.0*mult direct hit + stacking SOUL_BURNING (Lv1: +6 cap 36, Lv2: +8 cap 64) + Slowness I/II (120t)
     * - Victims dying with SOUL_BURNING summon floating Hijacked Souls that fire 10% victim MaxHP magic bolts!
     */
    private static boolean soulBallistaAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        boolean lv2 = turret.getDefinition().tier() >= 3;
        double dmgMult = stats.damage() / Math.max(1.0, turret.getDefinition().baseDamage());
        boolean swarmSplit = stats.swarmHive();
        int addStacks = (int) Math.max(1, Math.round((lv2 ? 8 : 6) * dmgMult * (swarmSplit ? 1.5 : 1.0)));
        int capStacks = (int) Math.max(addStacks, Math.round((lv2 ? 64 : 36) * dmgMult * (swarmSplit ? 1.5 : 1.0)));
        float speed = stats.pierce() > 0 ? 4.0F : 2.0F;
        int life = Math.max(10, (int) Math.ceil(stats.range() / speed) + 4);
        Vec3 origin = turret.position().add(0.0, 0.55, 0.0);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(origin);

        fireZeroGVolley(level, turret, origin, aim, speed, stats, ProjectileStyle.SOUL_BOLT, 1, life,
                p -> p.setSoulBurning(addStacks, capStacks, lv2 ? 1 : 0).setSwarmSoulSplit(swarmSplit));

        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, origin.x, origin.y, origin.z, 5, 0.2, 0.2, 0.2, 0.04);
        playTurretSound(level, turret.blockPosition(), SoundEvents.BLAZE_SHOOT, 0.7F, 1.35F);
        return true;
    }

    /**
     * Authentic Sticky Bomb Battery (NianEntity):
     * - 60t cycle launching a 5-bomb homing swarm (t+0..t+4, 20° spread, 5t homing)
     * - Each bomb attaches +2.4*mult fixed damage + 0.8% current HP + Weakness I (60t) to the target's 15t fuse pool!
     */
    private static boolean stickyBombAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        double dmgMult = stats.damage() / Math.max(1.0, turret.getDefinition().baseDamage());
        double fixedPerBomb = 2.4 * dmgMult;
        double homingSpeed = 0.7 * Math.clamp(stats.range() / 22.0, 0.85, 1.3);
        Vec3 initialAim = target.getBoundingBox().getCenter().subtract(turret.position().add(0.0, 0.6, 0.0));

        for (int i = 0; i < 5; i++) {
            final boolean primaryBomb = (i == 0);
            turret.scheduleDelayedAction(i, () -> {
                Vec3 origin = turret.position().add(0.0, 0.6, 0.0);
                Vec3 aim = target.isAlive() ? target.getBoundingBox().getCenter().subtract(origin) : initialAim;
                TurretProjectileEntity bomb = TurretProjectileEntity.create(level, turret, origin.x, origin.y, origin.z)
                        .setStyle(ProjectileStyle.STICKY_BOMB)
                        .configure(0.0F, 0, 0, 0.0F, stats.fireSeconds(), stats.dryIceLevel(), stats.frailtyPercent(),
                                0, 0, primaryBomb ? stats.lifesteal() : 0.0)
                        .setStickyBombPayload(fixedPerBomb, 0.008)
                        .setHoming(5, 5, -1, homingSpeed, 8.0, target)
                        .setMaxLifeTicks(46);
                bomb.shoot(aim.x, aim.y, aim.z, 0.5F, 20.0F + stats.spreadDegrees());
                level.addFreshEntity(bomb);
            });
        }
        level.sendParticles(ParticleTypes.LAVA, turret.getX(), turret.getEyeY(), turret.getZ(), 5, 0.2, 0.2, 0.2, 0.04);
        playTurretSound(level, turret.blockPosition(), SoundEvents.SLIME_SQUISH, 0.75F, 0.85F);
        return true;
    }

    /**
     * Authentic Amethyst Cannon behavior (ZiJjnpgenxinK02 + ZiJjnpAFFFF + ZiJjnpAJZ):
     * Fires a high-agility homing amethyst crystal bolt (steers every 5 ticks) that encapsulates
     * the struck target in a 3D Spooky Amethyst crystal cage (taunting, siphoning HP back to the turret,
     * and triggering a 4x shatter detonation when smashed below 50% HP!).
     */
    private static boolean amethystCannonAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        boolean hostile = turret.getDefinition().hostile();
        Vec3 origin = turret.position().add(0.0, 0.65, 0.0);
        Vec3 targetCenter = target.getBoundingBox().getCenter();
        Vec3 aim = targetCenter.subtract(origin);
        double rangeScale = Math.clamp(stats.range() / 16.0, 0.9, 1.35);
        float speed = (float) (1.45 * rangeScale);

        TurretProjectileEntity bolt = TurretProjectileEntity.create(level, turret, origin.x, origin.y, origin.z)
                .setStyle(ProjectileStyle.AMETHYST_SHARD)
                .configure(
                        1.0F,
                        1 + stats.knockback(),
                        0,
                        0.0F,
                        stats.fireSeconds(),
                        stats.dryIceLevel(),
                        stats.frailtyPercent(),
                        0,
                        0,
                        stats.lifesteal()
                )
                .setAmethystCage(hostile, (float) stats.damage())
                .setArcanePrism(stats.arcanePrism() && !hostile)
                .setHoming(5, 5, -1, 1.45, hostile ? 0.0 : 8.0, target)
                .setMaxLifeTicks(45);
        bolt.shoot(aim.x, aim.y, aim.z, speed, stats.spreadDegrees());
        level.addFreshEntity(bolt);

        if (stats.multishot()) {
            Vec3 left = new Vec3(aim.x * 0.96 - aim.z * 0.25, aim.y, aim.x * 0.25 + aim.z * 0.96);
            Vec3 right = new Vec3(aim.x * 0.96 + aim.z * 0.25, aim.y, -aim.x * 0.25 + aim.z * 0.96);
            for (Vec3 wing : new Vec3[] { left, right }) {
                TurretProjectileEntity extra = TurretProjectileEntity.create(level, turret, origin.x, origin.y, origin.z)
                        .setStyle(ProjectileStyle.AMETHYST_SHARD)
                        .configure(1.0F, 1, 0, 0.0F, stats.fireSeconds(), stats.dryIceLevel(), stats.frailtyPercent(), 0, 0, stats.lifesteal())
                        .setAmethystCage(hostile, (float) stats.damage())
                        .setArcanePrism(stats.arcanePrism() && !hostile)
                        .setHoming(5, 5, -1, 1.45, hostile ? 0.0 : 12.0, null)
                        .setMaxLifeTicks(45);
                extra.shoot(wing.x, wing.y, wing.z, speed, stats.spreadDegrees());
                level.addFreshEntity(extra);
            }
        }

        level.sendParticles(ParticleTypes.WITCH, origin.x, origin.y, origin.z, 5, 0.2, 0.2, 0.2, 0.04);
        playTurretSound(level, turret.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, hostile ? 0.8F : 1.15F);
        return true;
    }

    /**
     * Authentic Tyrant Cannon Lv1 / Lv2 dual-mode (BJjnp1Entity / BJjnp2Entity):
     * - Priority 2.5-block melee scan: Frenzy Bite (12/15 dmg, self-heal 5 + Regen II 60t, devour 30% victim MaxHP on kill!)
     * - Ranged mode: zero-gravity Tyrant Shell (9.0 dmg, KB 1) with built-in +2.0 ranged lifesteal!
     */
    private static boolean tyrantDualAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;

        // Priority scan within 2.5 blocks for close-range frenzy bite
        LivingEntity meleeTarget = level.getEntitiesOfClass(LivingEntity.class, turret.getBoundingBox().inflate(2.5))
                .stream()
                .filter(e -> e.isAlive() && e != turret && com.silenceturrets.turret.ai.TurretTargeting.isValidTarget(turret, e, 3.0))
                .min(java.util.Comparator.comparingDouble(turret::distanceToSqr))
                .orElse(null);

        if (meleeTarget != null) {
            double meleeDmg = Math.max(stats.maxDamage(), stats.damage());
            turret.heal((float) (5.0 + stats.lifesteal()));
            turret.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 1, true, false));
            meleeTarget.invulnerableTime = 0;
            if (meleeTarget.hurt(level.damageSources().mobAttack(turret), (float) meleeDmg)) {
                Vec3 push = meleeTarget.position().subtract(turret.position()).multiply(1.0, 0.0, 1.0);
                if (push.lengthSqr() > 1.0E-4) {
                    push = push.normalize();
                    meleeTarget.push(push.x * 0.55, 0.2, push.z * 0.55);
                    meleeTarget.hurtMarked = true;
                }
                level.sendParticles(ParticleTypes.CRIMSON_SPORE, meleeTarget.getX(), meleeTarget.getY() + 0.8,
                        meleeTarget.getZ(), 15, 0.35, 0.35, 0.35, 0.06);
                turret.notifyTargetHit(level, meleeTarget, meleeDmg);
                if (!meleeTarget.isAlive()) {
                    // Authentic Devour Execute: heal 30% of victim's Max HP!
                    turret.heal(meleeTarget.getMaxHealth() * 0.30F);
                    turret.onTurretKill(level, meleeTarget);
                }
            }
            meleeTarget.invulnerableTime = 0;
            playTurretSound(level, turret.blockPosition(), SoundEvents.RAVAGER_ATTACK, 0.85F, 1.05F);
            return true;
        }

        float speed = stats.pierce() > 0 ? 4.0F : 1.5F;
        int life = Math.max(10, (int) Math.ceil(stats.range() / speed) + 4);
        Vec3 origin = turret.position().add(0.0, 0.55, 0.0);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(origin);
        double rangedLifesteal = 2.0 + stats.lifesteal();
        Vec3[] dirs = stats.multishot()
                ? new Vec3[] {
                        aim,
                        new Vec3(aim.x + 0.27 * aim.z, aim.y, aim.z - 0.27 * aim.x),
                        new Vec3(aim.x - 0.27 * aim.z, aim.y, aim.z + 0.27 * aim.x)
                }
                : new Vec3[] { aim };
        for (Vec3 d : dirs) {
            TurretProjectileEntity shell = TurretProjectileEntity.create(level, turret, origin.x, origin.y, origin.z)
                    .setStyle(ProjectileStyle.TYRANT_SHELL)
                    .configure((float) stats.damage(), 1 + stats.knockback(), stats.pierce(), (float) stats.explosiveRatio(),
                            stats.fireSeconds(), stats.dryIceLevel(), stats.frailtyPercent(), 0, 0, rangedLifesteal)
                    .setMaxLifeTicks(life);
            shell.setNoGravity(true);
            if (stats.lifesteal() > 0.0) {
                shell.setDamageKind(TurretProjectileEntity.DamageKind.MAGIC);
            }
            shell.shoot(d.x, d.y, d.z, speed, stats.spreadDegrees());
            level.addFreshEntity(shell);
        }
        playTurretSound(level, turret.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), 0.45F, 1.25F);
        return true;
    }

    /**
     * Authentic Cloud Cannon (CloudJNPEntity):
     * - Fires zero-gravity homing Cloud Orb (2.0F initial, homing every 6t at 0.7)
     * - Deals 7.5 magic hit + 3.5-block magic cloud burst (2.25 splash + AoE LEVITATION 100t + differential cloud knock-up)!
     */
    private static boolean cloudCannonAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        Vec3 origin = turret.position().add(0.0, 0.65, 0.0);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(origin);
        double homingSpeed = 0.7 * Math.clamp(stats.range() / 16.0, 0.9, 1.4);
        int life = 8 + (int) Math.ceil(stats.range() / 0.7);

        TurretProjectileEntity cloud = TurretProjectileEntity.create(level, turret, origin.x, origin.y, origin.z)
                .setStyle(ProjectileStyle.CLOUD_ORB)
                .configure((float) stats.damage(), 1 + stats.knockback(), 0, (float) stats.explosiveRatio(),
                        stats.fireSeconds(), stats.dryIceLevel(), stats.frailtyPercent(), 0, 0, stats.lifesteal())
                .setDamageKind(TurretProjectileEntity.DamageKind.MAGIC)
                .setCloudLift(true)
                .setHoming(6, 6, -1, homingSpeed, 8.0, target)
                .setMaxLifeTicks(life);
        cloud.shoot(aim.x, aim.y, aim.z, 2.0F, stats.spreadDegrees());
        level.addFreshEntity(cloud);

        level.sendParticles(ParticleTypes.CLOUD, origin.x, origin.y, origin.z, 6, 0.25, 0.25, 0.25, 0.06);
        playTurretSound(level, turret.blockPosition(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 0.7F, 1.2F);
        return true;
    }

    /**
     * Authentic Plasma Rail Turret Lv1 / Lv2 (DCP2Entity / DCP3Entity):
     * - Respects solid block occlusion (Level.clip) so rail beams never shoot through walls!
     * - Deals i-frame-bypassing lightning damage with heavy KB 2, Boss-scaled Paralysis, Weakness II (50t), & Lightning Chain
     * - Lv2 (30t rapid railgun): spawns a stationary residual Ball Lightning orb right at the primary hit!
     */
    private static boolean plasmaRailAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        boolean lv2 = turret.getDefinition().tier() >= 4;
        Vec3 from = turret.getEyePosition();
        Vec3 to = target.getBoundingBox().getCenter();
        Vec3 dir = to.subtract(from).normalize();
        double beamLength = Math.min(stats.range(), from.distanceTo(to) + 4.0);
        Vec3 end = from.add(dir.scale(beamLength));

        // Block occlusion check: truncate beam at solid blocks (fixes wall-clipping bug!)
        net.minecraft.world.phys.HitResult blockHit = level.clip(new net.minecraft.world.level.ClipContext(
                from, end,
                net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE,
                turret));
        if (blockHit.getType() != net.minecraft.world.phys.HitResult.Type.MISS) {
            end = blockHit.getLocation();
            beamLength = from.distanceTo(end);
        }

        AABB searchBox = new AABB(from, end).inflate(1.2);
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, searchBox).stream()
                .sorted(java.util.Comparator.comparingDouble(turret::distanceToSqr))
                .toList();
        int hits = 0;
        int maxHits = 1 + stats.pierce();
        Vec3 firstHitPos = null;
        for (LivingEntity entity : candidates) {
            if (hits >= maxHits) break;
            if (!com.silenceturrets.turret.ai.TurretTargeting.canFriendlyProjectileDamage(turret, entity)) {
                continue;
            }
            if (entity.getBoundingBox().inflate(0.65).clip(from, end).isPresent()) {
                double dist = from.distanceTo(entity.getBoundingBox().getCenter());
                double falloff = Math.max(0.6, 1.0 - 0.15 * Math.floor(dist / 10.0));
                float dmg = (float) (stats.damage() * falloff);
                entity.invulnerableTime = 0;
                if (entity.hurt(new DamageSource(level.damageSources().lightningBolt().typeHolder(), turret), dmg)) {
                    int paraTicks = (int) Math.round((dmg * 2.5 - entity.getMaxHealth() / 8.0) * (1.0 + stats.paralysisBonus()));
                    if (paraTicks > 0 && ModContent.PARALYSIS != null) {
                        entity.addEffect(new MobEffectInstance(ModContent.PARALYSIS, paraTicks, 5));
                    }
                    int weakTicks = (int) Math.round(50.0 * (1.0 + 2.0 * stats.paralysisBonus()));
                    entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, weakTicks, 1));
                    Vec3 kb = new Vec3(dir.x, 0.0, dir.z);
                    if (kb.lengthSqr() > 1.0E-4) {
                        kb = kb.normalize();
                        entity.push(kb.x * (0.75 + stats.knockback() * 0.25), 0.22, kb.z * (0.75 + stats.knockback() * 0.25));
                        entity.hurtMarked = true;
                    }
                    level.sendParticles(ParticleTypes.SONIC_BOOM, entity.getX(), entity.getY() + entity.getBbHeight() * 0.5, entity.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
                    turret.notifyTargetHit(level, entity, dmg);
                    if (!entity.isAlive()) turret.onTurretKill(level, entity);
                    if (firstHitPos == null) {
                        firstHitPos = entity.getBoundingBox().getCenter();
                    }
                    hits++;
                }
                entity.invulnerableTime = 0;
            }
        }

        // Lv2 signature (DCP3aJZProcedure): spawn a stationary residual Ball Lightning orb at primary impact!
        if (lv2 && firstHitPos != null) {
            double dmgMult = stats.damage() / Math.max(1.0, turret.getDefinition().baseDamage());
            FieldOrbEntity.spawn(level, turret, FieldOrbEntity.KIND_STATIONARY_LIGHTNING,
                    firstHitPos, Vec3.ZERO, (float) (3.0 * dmgMult), 2.0, 70, stats.paralysisBonus());
        }

        // Dense high-energy dual-layer plasma beam (END_ROD core + ELECTRIC_SPARK shell)
        int steps = Math.max(14, Math.min(48, (int) (beamLength * 2.2)));
        spawnBeamParticles(level, from, end, ParticleTypes.END_ROD, steps);
        spawnBeamParticles(level, from, end, ParticleTypes.ELECTRIC_SPARK, Math.max(10, steps / 2));

        SoundEvent railSound = ModContent.SOUND_PLASMA_RAIL != null
                ? ModContent.SOUND_PLASMA_RAIL.get()
                : SoundEvents.LIGHTNING_BOLT_IMPACT;
        playTurretSound(level, turret.blockPosition(), railSound, 0.9F, lv2 ? 0.9F : 1.05F);
        return true;
    }

    private static boolean healingPylonPulse(ServerLevel level, BaseTurretEntity turret, LivingEntity ignoredTarget, TurretStatsSnapshot stats) {
        TurretDefinition def = turret.getDefinition();
        double availableSelfHp = Math.max(0.0, turret.getHealth() - 2.0);
        double transferCost = Math.min(def.healTransferBase(), availableSelfHp);
        double healBudget = transferCost * def.healTransferMultiplier();

        AABB area = turret.getBoundingBox().inflate(stats.range());
        double spentHeal = 0.0;
        Vec3 pylonCore = turret.position().add(0.0, 0.9, 0.0);

        for (BaseTurretEntity ally : level.getEntitiesOfClass(BaseTurretEntity.class, area)) {
            if (ally == turret || !ally.isAlive() || ally.getDefinition().hostile() || ally.getDefinition().trainingDummy()) {
                continue;
            }
            // Lv4 Healing Pylon can also heal Lv1-Lv3 Healing Pylons (authentic HealTower4genxinKProcedure)
            if (ally.getDefinition().supportPylon() && !(def.tier() >= 4 && ally.getDefinition().tier() < 4)) {
                continue;
            }
            if (stats.energyShield()) {
                ally.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 60, 0, true, false));
            }
            if (stats.knockback() > 0 && def.tier() >= 2) {
                ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 0, true, false));
            }
            float missing = ally.getMaxHealth() - ally.getHealth();
            if (missing > 0.25F && healBudget > 0.0) {
                float applied = (float) Math.min(missing, healBudget);
                ally.heal(applied);
                healBudget -= applied;
                spentHeal += applied;
                spawnBeamParticles(level, pylonCore, ally.position().add(0.0, 0.7, 0.0), ParticleTypes.HAPPY_VILLAGER, 6);
                level.sendParticles(ParticleTypes.HEART, ally.getX(), ally.getY() + 1.0, ally.getZ(), 2, 0.2, 0.2, 0.2, 0.02);
            }
        }

        // Also heal friendly Defense Submarines within range!
        if (healBudget > 0.0) {
            for (com.silenceturrets.turret.entity.TurretSubmarineEntity sub :
                    level.getEntitiesOfClass(com.silenceturrets.turret.entity.TurretSubmarineEntity.class, area)) {
                if (!sub.isAlive()) continue;
                float missing = sub.getMaxHealth() - sub.getHealth();
                if (missing > 0.25F && healBudget > 0.0) {
                    float applied = (float) Math.min(missing, healBudget);
                    sub.heal(applied);
                    healBudget -= applied;
                    spentHeal += applied;
                    spawnBeamParticles(level, pylonCore, sub.position().add(0.0, 0.5, 0.0), ParticleTypes.HAPPY_VILLAGER, 6);
                    level.sendParticles(ParticleTypes.HEART, sub.getX(), sub.getY() + 0.8, sub.getZ(), 2, 0.2, 0.2, 0.2, 0.02);
                }
            }
        }

        if (spentHeal > 0.0) {
            float selfCost = (float) (spentHeal / Math.max(1.0, def.healTransferMultiplier()));
            turret.setHealth(Math.max(1.0F, turret.getHealth() - selfCost));
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, turret.getX(), turret.getY() + 1.2, turret.getZ(), 4, 0.3, 0.3, 0.3, 0.05);
        }

        // Lv3/Lv4 offensive & debuff module auras (Dry Ice, Frailty, Blood Magic life drain)
        boolean drainedOne = false;
        if (stats.dryIceLevel() > 0 || stats.frailtyPercent() > 0 || (def.tier() >= 3 && stats.lifesteal() > 0.0)) {
            double techMult = com.silenceturrets.progression.TurretTechSavedData.get(level).damageMultiplier()
                    * TurretConfig.globalDamageMultiplier();
            for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, area)) {
                if (mob instanceof Enemy && !(mob instanceof BaseTurretEntity) && mob.isAlive()) {
                    if (stats.dryIceLevel() > 0) {
                        mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, Math.min(3, stats.dryIceLevel())));
                    }
                    if (stats.frailtyPercent() > 0 && ModContent.FRAILTY != null) {
                        mob.addEffect(new MobEffectInstance(ModContent.FRAILTY, 80, stats.frailtyPercent() - 1));
                    }
                    if (!drainedOne && def.tier() >= 3 && stats.lifesteal() > 0.0) {
                        drainedOne = true;
                        float drainDmg = (float) (2.4 * techMult);
                        mob.invulnerableTime = 0;
                        if (mob.hurt(new DamageSource(level.damageSources().magic().typeHolder(), turret), drainDmg)) {
                            turret.notifyTargetHit(level, mob, drainDmg);
                            turret.heal(drainDmg);
                            spawnBeamParticles(level, mob.getBoundingBox().getCenter(), pylonCore, ParticleTypes.CRIMSON_SPORE, 8);
                            if (!mob.isAlive()) {
                                turret.onTurretKill(level, mob);
                            }
                        }
                    }
                }
            }
        }
        return true;
    }

    /**
     * BTD6-inspired Alchemist Brew Tower:
     * - Splashes Berserker Brew onto up to 3 nearest friendly offensive turrets (+25% DMG, +20% SPD, +2 Range, Frailty dip for 7.5s)
     * - Periodically lobs an Unstable Concoction flask at the highest-HP enemy within range (+4 blocks) that detonates for 12% MaxHP!
     */
    private static boolean alchemistBrewPulse(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        double buffRange = stats.range();
        AABB area = turret.getBoundingBox().inflate(buffRange);
        Vec3 origin = turret.position().add(0.0, 1.05, 0.0);

        int maxTargets = stats.multishot() ? 4 : 3;
        List<BaseTurretEntity> allies = level.getEntitiesOfClass(BaseTurretEntity.class, area,
                        ally -> ally != turret && ally.isAlive()
                                && !ally.getDefinition().hostile()
                                && !ally.getDefinition().trainingDummy()
                                && !ally.getDefinition().supportPylon())
                .stream()
                .sorted(java.util.Comparator.<BaseTurretEntity>comparingInt(a -> a.hasAlchemistBrew() ? 1 : 0)
                        .thenComparingDouble(turret::distanceToSqr))
                .limit(maxTargets)
                .toList();

        boolean buffedAny = false;
        for (BaseTurretEntity ally : allies) {
            ally.applyAlchemistBrew(150);
            buffedAny = true;
            Vec3 dst = ally.position().add(0.0, 0.85, 0.0);
            for (int step = 1; step <= 8; step++) {
                double frac = step / 8.0;
                Vec3 pt = origin.lerp(dst, frac).add(0.0, Math.sin(frac * Math.PI) * 0.9, 0.0);
                level.sendParticles(ParticleTypes.WITCH, pt.x, pt.y, pt.z, 1, 0.04, 0.04, 0.04, 0.0);
            }
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, dst.x, dst.y + 0.3, dst.z, 5, 0.3, 0.3, 0.3, 0.04);
        }
        if (buffedAny) {
            playTurretSound(level, turret.blockPosition(), SoundEvents.SPLASH_POTION_BREAK, 0.55F, 1.25F);
        }

        // Secondary offensive skill: toss Unstable Concoction flask at the tankiest enemy within range + 4
        int cycle = turret.nextAttackCycle();
        if (cycle % 2 == 0) {
            AABB enemyArea = turret.getBoundingBox().inflate(buffRange + 4.0);
            LivingEntity tank = level.getEntitiesOfClass(LivingEntity.class, enemyArea,
                            e -> e.isAlive() && e instanceof Enemy && !(e instanceof BaseTurretEntity))
                    .stream()
                    .max(java.util.Comparator.comparingDouble(LivingEntity::getHealth))
                    .orElse(null);
            if (tank != null) {
                Vec3 aim = tank.getBoundingBox().getCenter().subtract(origin).add(0.0, 0.35, 0.0);
                spawnSingleProjectile(level, turret, origin, aim, 1.15F, stats, ProjectileStyle.ALCHEMY_FLASK,
                        0, 0, 0.0F, stats.dryIceLevel(), Math.max(2, stats.frailtyPercent()), 0, 0,
                        p -> p.setAlchemyConcoction(true).setDamageKind(TurretProjectileEntity.DamageKind.MAGIC));
                playTurretSound(level, turret.blockPosition(), SoundEvents.SPLASH_POTION_THROW, 0.65F, 0.95F);
            }
        }
        return true;
    }

    /**
     * BTD6 Monkey Village / Radar Scanner inspired Tactical Radar Tower:
     * - Grants constant +3 Range & +10% Attack Speed aura to all friendly turrets within range
     * - Strips Invisibility & applies Glowing outline to hostile mobs within range + 4 blocks
     * - Redstone signal on its pedestal triggers Call-to-Arms Overclock (+45% SPD, +15% DMG for 8s)!
     */
    private static boolean tacticalRadarPulse(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        double auraRange = stats.range();
        AABB area = turret.getBoundingBox().inflate(auraRange);
        for (BaseTurretEntity ally : level.getEntitiesOfClass(BaseTurretEntity.class, area)) {
            if (ally == turret || !ally.isAlive() || ally.getDefinition().hostile() || ally.getDefinition().trainingDummy()) {
                continue;
            }
            ally.applyRadarAura(50);
        }

        // Camo / Stealth Reveal scan
        AABB scanArea = turret.getBoundingBox().inflate(auraRange + 4.0);
        boolean revealed = false;
        for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, scanArea)) {
            if (mob instanceof Enemy && !(mob instanceof BaseTurretEntity) && mob.isAlive()) {
                if (mob.hasEffect(MobEffects.INVISIBILITY)) {
                    mob.removeEffect(MobEffects.INVISIBILITY);
                }
                mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 65, 0, true, false));
                revealed = true;
            }
        }
        if (revealed && turret.tickCount % 60 < 30) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, turret.getX(), turret.getY() + 1.35, turret.getZ(),
                    4, 0.35, 0.15, 0.35, 0.03);
        }
        return true;
    }

    /**
     * Kingdom Rush Clockwork Barracks: maintains 2 (3 with Multishot) armored Clockwork Knights patrolling rallyPos.
     */
    private static boolean clockworkBarracksPulse(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        int maxGuards = stats.multishot() ? 3 : 2;
        int alive = 0;
        for (ClockworkGuardEntity g : level.getEntitiesOfClass(ClockworkGuardEntity.class, turret.getBoundingBox().inflate(20.0))) {
            if (g.isAlive() && turret.getUUID().equals(g.getOwnerTurretUuid())) {
                alive++;
            }
        }
        if (alive < maxGuards) {
            BlockPos rally = turret.getBarracksRallyPos();
            double guardHp = Math.max(24.0, stats.maxHealth() * 0.65);
            ClockworkGuardEntity.spawnFor(level, turret, rally, guardHp, stats.damage(), stats.protectionPercent(), stats.lifesteal());
            playTurretSound(level, turret.blockPosition(), SoundEvents.ANVIL_USE, 0.45F, 1.35F);
        }
        return true;
    }

    /**
     * BTD6 Spike Factory: continuously tosses persistent Spike Piles onto nearby walkable blocks (6 max, 8 w/ Multishot).
     * Inherits Explosive / Frost / Acid variants from slotted modules!
     */
    private static boolean spikeFactoryPulse(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        int maxPiles = stats.multishot() ? 8 : 6;
        int existing = 0;
        for (SpikePileEntity p : level.getEntitiesOfClass(SpikePileEntity.class, turret.getBoundingBox().inflate(10.0))) {
            if (p.isAlive() && turret.getUUID().equals(p.getOwnerTurretUuid())) {
                existing++;
            }
        }
        if (existing >= maxPiles) {
            return true;
        }
        double radius = Math.min(8.0, stats.range());
        Vec3 dropPos = null;
        for (int attempt = 0; attempt < 8; attempt++) {
            double ang = level.getRandom().nextDouble() * Math.PI * 2.0;
            double dist = 1.6 + level.getRandom().nextDouble() * (radius - 1.6);
            BlockPos cand = BlockPos.containing(turret.getX() + Math.cos(ang) * dist, turret.getY() + 1.0, turret.getZ() + Math.sin(ang) * dist);
            for (int dy = 0; dy <= 3; dy++) {
                BlockPos feet = cand.below(dy);
                BlockPos floor = feet.below();
                if (level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                        && !level.getBlockState(floor).getCollisionShape(level, floor).isEmpty()) {
                    dropPos = new Vec3(feet.getX() + 0.5, feet.getY() + 0.02, feet.getZ() + 0.5);
                    break;
                }
            }
            if (dropPos != null) break;
        }
        if (dropPos == null) {
            return false;
        }
        int variant = SpikePileEntity.VARIANT_STEEL;
        if (stats.explosiveRatio() > 0.0) variant = SpikePileEntity.VARIANT_EXPLOSIVE;
        else if (stats.dryIceLevel() > 0 || stats.cryoInferno()) variant = SpikePileEntity.VARIANT_FROST;
        else if (stats.acidRampBonus() > 0.0 || stats.plagueLevel() > 0) variant = SpikePileEntity.VARIANT_ACID;

        int charges = 10 + stats.pierce() * 2;
        SpikePileEntity.spawn(level, turret, dropPos, (float) stats.damage(), charges, variant);
        spawnBeamParticles(level, turret.position().add(0.0, 1.1, 0.0), dropPos.add(0.0, 0.2, 0.0), ParticleTypes.CRIT, 5);
        playTurretSound(level, turret.blockPosition(), SoundEvents.DISPENSER_DISPENSE, 0.55F, 1.35F);
        return true;
    }

    /**
     * CoC Eagle Artillery:
     * - Dormant until >= 4 hostiles or a heavy Boss (MaxHP >= 60) enters 48 blocks
     * - Ignores 8-block inner dead-zone, fires 3 high-altitude sky-plunge orbital shells bypassing walls!
     */
    private static boolean eagleArtilleryPulse(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        double range = stats.range();
        AABB scan = turret.getBoundingBox().inflate(range);
        List<LivingEntity> hostiles = level.getEntitiesOfClass(LivingEntity.class, scan,
                e -> e.isAlive() && e instanceof Enemy && !(e instanceof BaseTurretEntity)
                        && turret.distanceToSqr(e) <= range * range);
        boolean threatThreshold = hostiles.size() >= 4 || hostiles.stream().anyMatch(e -> e.getMaxHealth() >= 60.0F);
        if (!threatThreshold) {
            turret.setSpecialState(0);
            return false;
        }
        // Select highest-HP valid target outside the classic 8-block inner dead-zone
        LivingEntity primary = hostiles.stream()
                .filter(e -> turret.distanceToSqr(e) >= 64.0)
                .max(java.util.Comparator.comparingDouble(LivingEntity::getMaxHealth))
                .orElse(null);
        if (primary == null) {
            return false;
        }
        boolean wasDormant = turret.getSpecialState() == 0;
        turret.setSpecialState(1);
        if (wasDormant) {
            playTurretSound(level, turret.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, 0.65F, 1.75F);
            playTurretSound(level, turret.blockPosition(), SoundEvents.BEACON_ACTIVATE, 0.85F, 1.4F);
        }

        Vec3 lockPos = primary.position();
        // Paint dramatic vertical lock-on sky beam over target!
        for (int y = 0; y <= 14; y += 2) {
            level.sendParticles(ParticleTypes.FLAME, lockPos.x, lockPos.y + y, lockPos.z, 2, 0.2, 0.1, 0.2, 0.01);
        }
        // Launch 3 staggered sky-ascent orbital shells (t+0, t+8, t+16)
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            turret.scheduleDelayedAction(i * 8, () -> {
                Vec3 origin = turret.position().add(0.0, 1.55, 0.0);
                Vec3 dst = primary.isAlive() ? primary.position() : lockPos;
                Vec3 jittered = dst.add((idx - 1) * 0.8, 0.0, (idx == 1 ? 0.6 : -0.4));
                TurretProjectileEntity shell = TurretProjectileEntity.create(level, turret, origin.x, origin.y, origin.z)
                        .setStyle(ProjectileStyle.EAGLE_SHELL)
                        .configure((float) stats.damage(), 2, 0, 0.0F, stats.fireSeconds(), stats.dryIceLevel(),
                                stats.frailtyPercent(), 0, 0, stats.lifesteal())
                        .setEagleOrbital(jittered);
                shell.shoot(0.0, 1.0, 0.0, 1.85F, 2.0F);
                level.addFreshEntity(shell);
                level.sendParticles(ParticleTypes.FLAME, origin.x, origin.y, origin.z, 10, 0.3, 0.2, 0.3, 0.08);
                playTurretSound(level, turret.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.0F, 0.72F + idx * 0.08F);
            });
        }
        return true;
    }

    /**
     * CoC Scattershot: hurls heavy molten boulder that shatters into a 55° forward cone of 5 shrapnel stones!
     */
    private static boolean scattershotAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        Vec3 origin = turret.position().add(0.0, 1.05, 0.0);
        Vec3 delta = target.getBoundingBox().getCenter().subtract(origin);
        double horizDist = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        Vec3 lobAim = new Vec3(delta.x, delta.y + horizDist * 0.22, delta.z);
        int shrapnel = stats.multishot() ? 7 : 5;

        TurretProjectileEntity boulder = TurretProjectileEntity.create(level, turret, origin.x, origin.y, origin.z)
                .setStyle(ProjectileStyle.MOLTEN_BOULDER)
                .configure((float) stats.damage(), 2 + stats.knockback(), 0, (float) stats.explosiveRatio(),
                        Math.max(4, stats.fireSeconds()), stats.dryIceLevel(), stats.frailtyPercent(), 0, 0, stats.lifesteal())
                .setScattershotCone(shrapnel)
                .setMaxLifeTicks(90);
        boulder.shoot(lobAim.x, lobAim.y, lobAim.z, 1.35F, stats.spreadDegrees());
        level.addFreshEntity(boulder);

        level.sendParticles(ParticleTypes.LAVA, origin.x, origin.y, origin.z, 6, 0.25, 0.25, 0.25, 0.05);
        playTurretSound(level, turret.blockPosition(), SoundEvents.FIRECHARGE_USE, 0.85F, 0.75F);
        return true;
    }

    /**
     * CoC Air Sweeper: blasts a huge 50° 3D gust wave shoving flying & approaching mobs far backward!
     */
    private static boolean airSweeperAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        Vec3 origin = turret.position().add(0.0, 0.9, 0.0);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(origin);
        Vec3 fwd = aim.lengthSqr() > 1.0E-4 ? aim.normalize() : new Vec3(0.0, 0.0, 1.0);
        double range = stats.range();
        double pushStrength = 1.65 + stats.knockback() * 0.25;

        AABB coneBox = turret.getBoundingBox().inflate(range);
        for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, coneBox)) {
            if (!mob.isAlive() || !(mob instanceof Enemy) || mob instanceof BaseTurretEntity) {
                continue;
            }
            Vec3 toMob = mob.getBoundingBox().getCenter().subtract(origin);
            double dist = toMob.length();
            if (dist < 0.2 || dist > range) continue;
            double dot = toMob.scale(1.0 / dist).dot(fwd);
            if (dot < 0.62) continue; // ~52° half-cone
            TempZeroGravity.apply(level, mob, 10);
            mob.push(fwd.x * pushStrength, Math.max(0.32, fwd.y * 0.5 + 0.28), fwd.z * pushStrength);
            mob.hurtMarked = true;
            if (stats.damage() > 0.0) {
                mob.invulnerableTime = 0;
                if (mob.hurt(new DamageSource(level.damageSources().magic().typeHolder(), turret), (float) stats.damage())) {
                    turret.notifyTargetHit(level, mob, stats.damage());
                    if (!mob.isAlive()) {
                        turret.onTurretKill(level, mob);
                    }
                }
            } else {
                CombatKillTracker.recordTurretHit(level, turret, mob, 1.0);
            }
            if (stats.dryIceLevel() > 0) {
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, Math.min(3, stats.dryIceLevel() - 1)));
            }
        }
        // Render expanding 3D gust wave rings along cone!
        for (int step = 2; step <= (int) Math.min(12, range); step += 2) {
            Vec3 pt = origin.add(fwd.scale(step));
            level.sendParticles(ParticleTypes.GUST, pt.x, pt.y, pt.z, 2, step * 0.14, 0.35, step * 0.14, 0.02);
        }
        playTurretSound(level, turret.blockPosition(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 0.95F, 0.85F);
        return true;
    }

    /**
     * CR Sparky Cannon: fires colossal Stage-3 charged plasma-electro nuke orb (4.5-block blast!).
     */
    private static boolean sparkyCannonAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        Vec3 origin = turret.position().add(0.0, 0.95, 0.0);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(origin);
        TurretProjectileEntity blast = TurretProjectileEntity.create(level, turret, origin.x, origin.y, origin.z)
                .setStyle(ProjectileStyle.SPARKY_BLAST)
                .configure((float) stats.damage(), 2 + stats.knockback(), 0, 0.0F, stats.fireSeconds(),
                        stats.dryIceLevel(), stats.frailtyPercent(), 0, 70, stats.lifesteal())
                .setDamageKind(TurretProjectileEntity.DamageKind.LIGHTNING)
                .setSparkyBlast(4.5)
                .setMaxLifeTicks(60);
        blast.shoot(aim.x, aim.y, aim.z, 0.95F, stats.spreadDegrees());
        level.addFreshEntity(blast);

        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, origin.x, origin.y, origin.z, 24, 0.5, 0.5, 0.5, 0.18);
        playTurretSound(level, turret.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), 0.9F, 0.7F);
        return true;
    }

    /**
     * CR Log Launcher: launches a spinning 3D spiked timber log rolling 12.5 blocks across terrain!
     */
    private static boolean logLauncherAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        Vec3 origin = turret.position().add(0.0, 0.1, 0.0);
        Vec3 dir = target.position().subtract(origin);
        RollingLogEntity.spawn(level, turret, origin.add(dir.multiply(1.0, 0.0, 1.0).normalize().scale(0.9)),
                dir, (float) stats.damage(), stats.knockback());
        level.sendParticles(ParticleTypes.CLOUD, turret.getX(), turret.getY() + 0.5, turret.getZ(), 6, 0.3, 0.2, 0.3, 0.05);
        playTurretSound(level, turret.blockPosition(), SoundEvents.PISTON_EXTEND, 0.85F, 0.8F);
        return true;
    }

    /**
     * BTD6 Glaive Ricochet Tower: throws spinning 3D glaive disc physically bouncing up to 6-10 targets!
     */
    private static boolean glaiveRicochetAttack(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        if (target == null) return false;
        Vec3 origin = turret.position().add(0.0, 0.85, 0.0);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(origin);
        int bounces = 6 + stats.pierce() * 2 + (stats.multishot() ? 2 : 0);

        TurretProjectileEntity disc = TurretProjectileEntity.create(level, turret, origin.x, origin.y, origin.z)
                .setStyle(ProjectileStyle.GLAIVE_DISC)
                .configure((float) stats.damage(), stats.knockback(), 0, (float) stats.explosiveRatio(),
                        stats.fireSeconds(), stats.dryIceLevel(), stats.frailtyPercent(), 0, 0, stats.lifesteal())
                .setRicochetBounces(bounces)
                .setMaxLifeTicks(80);
        disc.setNoGravity(true);
        disc.shoot(aim.x, aim.y, aim.z, 1.85F, stats.spreadDegrees());
        level.addFreshEntity(disc);

        playTurretSound(level, turret.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.75F, 1.55F);
        return true;
    }

    /**
     * PvZ Magnet-shroom inspired Magnetic Disarmer:
     * - Actually rips metallic/magnetic gear (iron/chainmail/gold/copper/netherite armor & weapons, shields, crossbows)
     *   off enemy mobs (priority: Offhand Shield -> Mainhand Weapon -> Helmet -> Chest -> Legs -> Boots).
     * - Equipping Overload Chip or Arcane Prism upgrades it to Full-Spectrum Disarm (also strips bows, diamond, tridents)!
     * - Stripped items hover spinning above the magnet coils for 2.0s before detonating an electromagnetic shrapnel
     *   shockwave and routing (battle-worn) into the Turret Loot Buffer / 32m Armory Logistics Bench!
     * - Against all-metal Hostile Modified Turrets: deals x1.5 armor-piercing electromagnetic damage + 2s Paralysis!
     */
    private static final EquipmentSlot[] DISARM_PRIORITY = {
            EquipmentSlot.OFFHAND,
            EquipmentSlot.MAINHAND,
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };

    private static boolean magneticDisarmerPulse(ServerLevel level, BaseTurretEntity turret, LivingEntity target, TurretStatsSnapshot stats) {
        double range = stats.range();
        int maxTargets = stats.multishot() ? 6 : 4;
        boolean fullDisarm = stats.paralysisBonus() > 0.0 || stats.arcanePrism();
        Vec3 origin = turret.position().add(0.0, 1.05, 0.0);
        List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, turret.getBoundingBox().inflate(range),
                        e -> e.isAlive() && (e instanceof Enemy || (e instanceof BaseTurretEntity bt && bt.getDefinition().hostile())))
                .stream()
                .sorted(java.util.Comparator.<LivingEntity>comparingInt(e -> findDisarmSlot(e, fullDisarm) != null ? 0 : 1)
                        .thenComparing(java.util.Comparator.comparingInt(LivingEntity::getArmorValue).reversed())
                        .thenComparingDouble(turret::distanceToSqr))
                .limit(maxTargets)
                .toList();
        if (victims.isEmpty()) {
            return false;
        }
        int maxStrips = stats.multishot() ? 2 : 1;
        int strippedThisPulse = 0;
        for (LivingEntity mob : victims) {
            boolean isHostileTurret = mob instanceof BaseTurretEntity bt && bt.getDefinition().hostile();
            float baseDmg = (float) (stats.damage() + mob.getArmorValue() * 0.65);
            float dmg = isHostileTurret ? baseDmg * 1.5F : baseDmg;

            // Attempt real equipment disarming on eligible non-boss enemy mobs
            if (strippedThisPulse < maxStrips && !isHostileTurret) {
                EquipmentSlot stripSlot = findDisarmSlot(mob, fullDisarm);
                if (stripSlot != null) {
                    ItemStack stolen = mob.getItemBySlot(stripSlot).copy();
                    if (!stolen.isEmpty()) {
                        mob.setItemSlot(stripSlot, ItemStack.EMPTY);
                        if (mob instanceof Mob actualMob) {
                            actualMob.setDropChance(stripSlot, 0.0F);
                        }
                        strippedThisPulse++;
                        float shrapnelDmg = (float) Math.max(6.0, stats.damage() * 1.45 + mob.getArmorValue() * 0.5);
                        routeStrippedGear(level, turret, stolen, shrapnelDmg);
                        // Vivid purple-cyan electromagnetic yank stream from victim -> hovering magnet tip
                        Vec3 mobCenter = mob.getBoundingBox().getCenter();
                        Vec3 hoverPos = turret.position().add(0.0, 1.48, 0.0);
                        spawnBeamParticles(level, mobCenter, hoverPos, ParticleTypes.END_ROD, 10);
                        spawnBeamParticles(level, mobCenter, hoverPos, ParticleTypes.ELECTRIC_SPARK, 10);
                        playTurretSound(level, turret.blockPosition(), SoundEvents.IRON_GOLEM_HURT, 0.7F, 1.45F);
                    }
                }
            }

            mob.invulnerableTime = 0;
            if (mob.hurt(new DamageSource(level.damageSources().lightningBolt().typeHolder(), turret), dmg)) {
                turret.notifyTargetHit(level, mob, dmg);
                if (ModContent.FRAILTY != null) {
                    mob.addEffect(new MobEffectInstance(ModContent.FRAILTY, 160, 3)); // +40% vuln!
                }
                mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1));
                if (isHostileTurret && ModContent.PARALYSIS != null) {
                    mob.addEffect(new MobEffectInstance(ModContent.PARALYSIS, 40, 0));
                }
                if (!isHostileTurret) {
                    Vec3 pull = origin.subtract(mob.position()).multiply(1.0, 0.0, 1.0);
                    if (pull.lengthSqr() > 1.0E-4) {
                        pull = pull.normalize().scale(0.32);
                        mob.push(pull.x, 0.12, pull.z);
                        mob.hurtMarked = true;
                    }
                }
                ElementalReactionHandler.tryReact(level, turret, mob, dmg, ElementalReactionHandler.Element.ELECTRIC);
                spawnBeamParticles(level, origin, mob.getBoundingBox().getCenter(), ParticleTypes.ELECTRIC_SPARK, 6);
                if (!mob.isAlive()) {
                    turret.onTurretKill(level, mob);
                }
            }
            if (mob.isAlive()) {
                mob.invulnerableTime = 0;
            }
        }
        playTurretSound(level, turret.blockPosition(), SoundEvents.BEACON_DEACTIVATE, 0.65F, 1.65F);
        return true;
    }

    /**
     * Routes a freshly stripped gear piece into the turret's magnet capture pipeline when that entity-side
     * hook is present on this branch; otherwise falls back to a safe in-world drop / vaporize.
     */
    private static void routeStrippedGear(ServerLevel level, BaseTurretEntity turret, ItemStack stolen, float shrapnelDmg) {
        try {
            java.lang.reflect.Method capture = turret.getClass().getMethod(
                    "captureMagnetEquipment", ServerLevel.class, ItemStack.class, float.class);
            capture.invoke(turret, level, stolen, shrapnelDmg);
            return;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Hook not available on this branch -> use the standalone fallback below.
        }
        Vec3 hover = turret.position().add(0.0, 1.48, 0.0);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, hover.x, hover.y, hover.z, 12, 0.25, 0.25, 0.25, 0.08);
        if (TurretConfig.magneticDisarmerStoreEquipment()) {
            level.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(level, hover.x, hover.y, hover.z, stolen));
        }
    }

    @Nullable
    private static EquipmentSlot findDisarmSlot(LivingEntity mob, boolean fullDisarm) {
        if (mob instanceof Player || mob instanceof BaseTurretEntity || mob.getMaxHealth() >= 150.0F) {
            return null;
        }
        String entityPath = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getPath();
        if (entityPath.contains("boss") || entityPath.equals("wither") || entityPath.equals("ender_dragon")
                || entityPath.equals("warden") || entityPath.equals("elder_guardian")) {
            return null;
        }
        for (EquipmentSlot slot : DISARM_PRIORITY) {
            ItemStack stack = mob.getItemBySlot(slot);
            if (!stack.isEmpty() && isDisarmableGear(stack, slot, fullDisarm)) {
                return slot;
            }
        }
        return null;
    }

    private static boolean isDisarmableGear(ItemStack stack, EquipmentSlot slot, boolean fullDisarm) {
        if (stack.isEmpty()) {
            return false;
        }
        boolean isArmorSlot = slot.isArmor();
        String path = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().toLowerCase(java.util.Locale.ROOT);
        boolean isWeaponOrTool = stack.isDamageableItem()
                || stack.is(Items.SHIELD)
                || stack.is(Items.CROSSBOW)
                || stack.is(Items.BOW)
                || stack.is(Items.TRIDENT)
                || stack.is(Items.MACE)
                || path.contains("sword") || path.contains("axe") || path.contains("spear")
                || path.contains("bow") || path.contains("shield") || path.contains("hammer")
                || path.contains("pickaxe") || path.contains("shovel") || path.contains("hoe");

        // Never steal random non-gear junk (e.g. zombies holding dirt/rotten flesh/eggs)
        if (!isArmorSlot && !isWeaponOrTool) {
            return false;
        }
        if (fullDisarm) {
            return true;
        }
        // Default mode: Metallic / Ferromagnetic gear + shields + crossbows (iron mechanism)
        if (stack.is(Items.SHIELD) || stack.is(Items.CROSSBOW) || stack.is(Items.MACE)
                || stack.is(Items.SHEARS) || stack.is(Items.FLINT_AND_STEEL)) {
            return true;
        }
        if (path.contains("leather") || path.contains("wooden") || path.startsWith("wood_")
                || path.startsWith("stone_") || path.contains("diamond") || path.contains("turtle")
                || path.equals("bow") || path.equals("trident")) {
            return false;
        }
        return path.contains("iron")
                || path.contains("chainmail")
                || path.contains("gold")
                || path.contains("copper")
                || path.contains("netherite")
                || path.contains("steel")
                || path.contains("bronze")
                || path.contains("brass")
                || path.contains("silver")
                || path.contains("tin")
                || path.contains("cobalt")
                || path.contains("alloy")
                || path.contains("titanium")
                || path.contains("tungsten")
                || path.contains("nickel")
                || path.contains("lead")
                || path.contains("aluminum")
                || path.contains("magnet")
                || path.contains("crossbow")
                || path.contains("shield");
    }

    private static void fireVolley(ServerLevel level, BaseTurretEntity turret, LivingEntity target,
                                   TurretStatsSnapshot stats, ProjectileStyle style,
                                   int acidStacks, int paralysisTicks, float extraExplosive,
                                   int extraDryIce, int extraFrailty, int extraPierce, int extraKnockback,
                                   Consumer<TurretProjectileEntity> customizer) {
        Vec3 origin = turret.getEyePosition();
        Vec3 aim = target.getBoundingBox().getCenter().subtract(origin);
        float speed = turret.getDefinition().projectileSpeed();
        float explosive = Math.max(extraExplosive, (float) stats.explosiveRatio());
        int dryIce = Math.max(extraDryIce, stats.dryIceLevel());
        int frailty = Math.max(extraFrailty, stats.frailtyPercent());

        spawnSingleProjectile(level, turret, origin, aim, speed, stats, style,
                acidStacks, paralysisTicks, explosive, dryIce, frailty, extraPierce, extraKnockback, customizer);
        if (stats.multishot()) {
            Vec3 leftAim = new Vec3(aim.x * 0.985 - aim.z * 0.17, aim.y, aim.x * 0.17 + aim.z * 0.985);
            Vec3 rightAim = new Vec3(aim.x * 0.985 + aim.z * 0.17, aim.y, -aim.x * 0.17 + aim.z * 0.985);
            spawnSingleProjectile(level, turret, origin, leftAim, speed, stats, style,
                    acidStacks, paralysisTicks, explosive, dryIce, frailty, extraPierce, extraKnockback, customizer);
            spawnSingleProjectile(level, turret, origin, rightAim, speed, stats, style,
                    acidStacks, paralysisTicks, explosive, dryIce, frailty, extraPierce, extraKnockback, customizer);
        }
    }

    private static void spawnSingleProjectile(ServerLevel level, BaseTurretEntity turret, Vec3 origin, Vec3 direction,
                                              float speed, TurretStatsSnapshot stats, ProjectileStyle style,
                                              int acidStacks, int paralysisTicks, float explosive,
                                              int dryIce, int frailty, int extraPierce, int extraKnockback,
                                              Consumer<TurretProjectileEntity> customizer) {
        TurretProjectileEntity proj = TurretProjectileEntity.create(level, turret, origin.x, origin.y, origin.z)
                .setStyle(style)
                .configure(
                        (float) stats.damage(),
                        stats.knockback() + extraKnockback,
                        stats.pierce() + extraPierce,
                        explosive,
                        stats.fireSeconds(),
                        dryIce,
                        frailty,
                        acidStacks,
                        paralysisTicks,
                        stats.lifesteal()
                )
                .setPlagueLevel(stats.plagueLevel())
                .setArcanePrism(stats.arcanePrism());
        customizer.accept(proj);
        proj.shoot(direction.x, direction.y, direction.z, speed, stats.spreadDegrees());
        level.addFreshEntity(proj);
    }

    private static void playTurretSound(ServerLevel level, BlockPos pos, SoundEvent sound, float volume, float pitch) {
        if (!TurretConfig.muteTurretSounds()) {
            level.playSound(null, pos, sound, SoundSource.BLOCKS, volume, pitch);
        }
    }

    private static void spawnBeamParticles(ServerLevel level, Vec3 from, Vec3 to, ParticleOptions particle, int steps) {
        for (int i = 1; i <= steps; i++) {
            double t = i / (double) steps;
            Vec3 pos = from.lerp(to, t);
            level.sendParticles(particle, pos.x, pos.y, pos.z, 1, 0.02, 0.02, 0.02, 0.0);
        }
    }
}
