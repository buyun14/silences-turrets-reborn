package com.silenceturrets.effect;

import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * Authentic Sticky Bomb effect (NianbongMobEffect / NianBong1 / Nianbong2):
 * - Unlimited bomb stacking: each attached bomb adds +2.4*mult fixed damage (nian) & +0.8% current HP (nian2) + Weakness I (60t)
 * - Short 15-tick fuse; once fixedPool >= 60.0, fuse refuses further extension so multi-turrets force-detonate cleanly!
 * - Detonation bypasses i-frames: 70% fixed + currentHP% direct blast on host, plus 30% fixed across 1.25-block splash!
 */
public class StickyBombMobEffect extends MobEffect {
    private static final Map<UUID, BombPool> BOMB_POOLS = new ConcurrentHashMap<>();

    private static final class BombPool {
        double fixedPool = 0.0;
        double pctPool = 0.0;
        int count = 0;
        @Nullable
        UUID shooterUuid;
    }

    public StickyBombMobEffect() {
        super(MobEffectCategory.HARMFUL, 0xFFFF6E27);
    }

    public static void attachBomb(LivingEntity target, @Nullable BaseTurretEntity shooter, double addFixed, double addPct) {
        if (ModContent.STICKY_BOMB == null || !target.isAlive()) {
            return;
        }
        BombPool pool = BOMB_POOLS.computeIfAbsent(target.getUUID(), k -> new BombPool());
        pool.fixedPool += addFixed;
        pool.pctPool = Math.min(0.65, pool.pctPool + addPct);
        pool.count++;
        if (shooter != null) {
            pool.shooterUuid = shooter.getUUID();
        }
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0));

        MobEffectInstance existing = target.getEffect(ModContent.STICKY_BOMB);
        int amp = Math.min(255, pool.count - 1);
        if (existing != null && pool.fixedPool >= 60.0) {
            // Forced detonation threshold reached: keep remaining short countdown so it cannot be infinitely stalled!
            target.addEffect(new MobEffectInstance(ModContent.STICKY_BOMB, Math.min(existing.getDuration(), 15), amp));
        } else {
            target.addEffect(new MobEffectInstance(ModContent.STICKY_BOMB, 15, amp));
        }
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration == 1;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return true;
        }
        BombPool pool = BOMB_POOLS.remove(entity.getUUID());
        double nian = pool != null ? pool.fixedPool : (2.4 * (amplifier + 1));
        double nian2 = pool != null ? pool.pctPool : (0.008 * (amplifier + 1));
        BaseTurretEntity shooter = null;
        if (pool != null && pool.shooterUuid != null && level.getEntity(pool.shooterUuid) instanceof BaseTurretEntity t) {
            shooter = t;
        }

        // Primary direct blast: 0.7 * nian + nian2 * currentHP
        float primaryDmg = (float) (0.7 * nian + nian2 * entity.getHealth());
        entity.invulnerableTime = 0;
        entity.hurt(level.damageSources().explosion(shooter, shooter), primaryDmg);
        entity.invulnerableTime = 0;
        if (shooter != null) {
            shooter.notifyTargetHit(level, entity, primaryDmg);
            if (!entity.isAlive()) {
                shooter.onTurretKill(level, entity);
            }
        }

        // Splash blast (1.25-block radius, including host -> total 1.0*nian + pct on primary!)
        float splashDmg = (float) (0.3 * nian);
        for (LivingEntity nearby : level.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(1.25))) {
            if (!nearby.isAlive() || nearby instanceof Player) {
                continue;
            }
            if (nearby instanceof BaseTurretEntity t && !t.getDefinition().hostile() && !t.getDefinition().trainingDummy()) {
                continue;
            }
            nearby.invulnerableTime = 0;
            nearby.hurt(level.damageSources().explosion(shooter, shooter), splashDmg);
            nearby.invulnerableTime = 0;
            if (shooter != null) {
                shooter.notifyTargetHit(level, nearby, splashDmg);
                if (!nearby.isAlive()) {
                    shooter.onTurretKill(level, nearby);
                }
            }
        }

        // 3-burst visual explosion choreography
        level.sendParticles(ParticleTypes.EXPLOSION, entity.getX(), entity.getY() + 0.5, entity.getZ(), 4, 0.45, 0.45, 0.45, 0.05);
        level.sendParticles(ParticleTypes.LAVA, entity.getX(), entity.getY() + 0.5, entity.getZ(), 8, 0.35, 0.35, 0.35, 0.08);
        if (!TurretConfig.muteTurretSounds()) {
            level.playSound(null, entity.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 0.85F, 1.15F);
        }
        return true;
    }

    @Override
    public void onMobRemoved(LivingEntity entity, int amplifier, Entity.RemovalReason reason) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        BOMB_POOLS.remove(entity.getUUID());
    }
}
