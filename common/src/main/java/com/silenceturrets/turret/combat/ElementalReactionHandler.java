package com.silenceturrets.turret.combat;

import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.effect.AcidEtchingMobEffect;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Cross-faction Elemental Reaction engine rewarding deliberate multi-turret & catalyst compositions:
 * 1. Thermal Shock (Fire <-> Cryo): +35% instant steam magic burst + knockback puff
 * 2. Shatter (Heavy Kinetic -> Frozen/Hypothermia): +45% crystalline shatter burst
 * 3. Electro-Corrosion (Electric <-> Acid): 3-target corrosive lightning arc refreshing Acid Etching
 * 4. Soul Collapse (Void/Black Hole -> Soul Burning): +3% current HP true-magic implosion
 */
public final class ElementalReactionHandler {
    public enum Element {
        KINETIC_HEAVY,
        FIRE,
        CRYO,
        ELECTRIC,
        ACID,
        SOUL,
        VOID
    }

    private static final long REACTION_ICD_TICKS = 15L;
    private static final Map<LivingEntity, Long> LAST_REACTION_TICK =
            Collections.synchronizedMap(new WeakHashMap<>());

    private ElementalReactionHandler() {
    }

    public static void tryReact(ServerLevel level, @Nullable BaseTurretEntity sourceTurret,
                                LivingEntity target, double baseDamage, Element incoming) {
        if (!target.isAlive() || baseDamage <= 0.1) {
            return;
        }
        long now = level.getGameTime();
        Long last = LAST_REACTION_TICK.get(target);
        if (last != null && (now - last) < REACTION_ICD_TICKS) {
            return;
        }

        boolean hasCryo = target.getTicksFrozen() > 25
                || (ModContent.HYPOTHERMIA != null && target.hasEffect(ModContent.HYPOTHERMIA.get()));
        boolean hasFire = target.isOnFire()
                || (ModContent.INCINERATION != null && target.hasEffect(ModContent.INCINERATION.get()));
        boolean hasAcid = ModContent.ACID_ETCHING != null && target.hasEffect(ModContent.ACID_ETCHING.get());
        boolean hasPara = ModContent.PARALYSIS != null && target.hasEffect(ModContent.PARALYSIS.get());
        boolean hasSoul = ModContent.SOUL_BURNING != null && target.hasEffect(ModContent.SOUL_BURNING.get());

        Vec3 center = target.getBoundingBox().getCenter();

        // 1. THERMAL SHOCK: Fire <-> Cryo
        if ((incoming == Element.FIRE && hasCryo) || (incoming == Element.CRYO && hasFire)) {
            LAST_REACTION_TICK.put(target, now);
            float bonus = (float) net.minecraft.util.Mth.clamp(baseDamage * 0.35, 3.5, 24.0);
            dealReactionDamage(level, sourceTurret, target, bonus);
            level.sendParticles(ParticleTypes.CLOUD, center.x, center.y, center.z, 10, 0.55, 0.45, 0.55, 0.08);
            level.sendParticles(incoming == Element.FIRE ? ParticleTypes.LAVA : ParticleTypes.SNOWFLAKE,
                    center.x, center.y, center.z, 6, 0.4, 0.4, 0.4, 0.05);
            if (!TurretConfig.muteTurretSounds()) {
                level.playSound(null, target.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.65F, 1.35F);
            }
            return;
        }

        // 2. SHATTER: Heavy Kinetic -> Frozen / Hypothermia
        if (incoming == Element.KINETIC_HEAVY && hasCryo) {
            LAST_REACTION_TICK.put(target, now);
            float bonus = (float) net.minecraft.util.Mth.clamp(baseDamage * 0.45, 4.0, 30.0);
            dealReactionDamage(level, sourceTurret, target, bonus);
            level.sendParticles(ParticleTypes.SNOWFLAKE, center.x, center.y, center.z, 14, 0.6, 0.5, 0.6, 0.12);
            level.sendParticles(ParticleTypes.CRIT, center.x, center.y, center.z, 8, 0.45, 0.45, 0.45, 0.15);
            if (!TurretConfig.muteTurretSounds()) {
                level.playSound(null, target.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.8F, 1.25F);
            }
            return;
        }

        // 3. ELECTRO-CORROSION: Electric <-> Acid
        if ((incoming == Element.ELECTRIC && hasAcid) || (incoming == Element.ACID && hasPara)) {
            LAST_REACTION_TICK.put(target, now);
            float arcDmg = (float) net.minecraft.util.Mth.clamp(baseDamage * 0.50, 3.0, 20.0);
            AABB search = new AABB(center, center).inflate(4.5);
            int jumped = 0;
            for (LivingEntity nearby : level.getEntitiesOfClass(LivingEntity.class, search)) {
                if (jumped >= 3) {
                    break;
                }
                if (nearby == target || !nearby.isAlive() || nearby instanceof Player || nearby instanceof BaseTurretEntity) {
                    continue;
                }
                if (!(nearby instanceof Enemy)) {
                    continue;
                }
                jumped++;
                dealReactionDamage(level, sourceTurret, nearby, arcDmg);
                if (nearby.isAlive() && ModContent.ACID_ETCHING != null) {
                    AcidEtchingMobEffect.applyAcid(nearby, 80, 4, 0.0, 0.0);
                }
                Vec3 dst = nearby.getBoundingBox().getCenter();
                for (int s = 1; s <= 4; s++) {
                    Vec3 p = center.lerp(dst, s / 4.0);
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.01);
                    level.sendParticles(ParticleTypes.SNEEZE, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.01);
                }
            }
            if (jumped == 0) {
                dealReactionDamage(level, sourceTurret, target, arcDmg);
            }
            if (!TurretConfig.muteTurretSounds()) {
                level.playSound(null, target.blockPosition(), SoundEvents.TRIDENT_THUNDER, SoundSource.BLOCKS, 0.35F, 1.65F);
            }
            return;
        }

        // 4. SOUL COLLAPSE: Void (Black Hole) -> Soul Burning
        if (incoming == Element.VOID && hasSoul) {
            LAST_REACTION_TICK.put(target, now);
            float bonus = (float) net.minecraft.util.Mth.clamp(target.getHealth() * 0.03 + 2.5, 3.0, 18.0);
            dealReactionDamage(level, sourceTurret, target, bonus);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, center.x, center.y, center.z, 12, 0.5, 0.5, 0.5, 0.06);
            if (!TurretConfig.muteTurretSounds()) {
                level.playSound(null, target.blockPosition(), SoundEvents.SOUL_ESCAPE, SoundSource.BLOCKS, 0.75F, 0.85F);
            }
        }
    }

    private static void dealReactionDamage(ServerLevel level, @Nullable BaseTurretEntity sourceTurret,
                                           LivingEntity victim, float amount) {
        if (!victim.isAlive() || amount <= 0.0F) {
            return;
        }
        victim.invulnerableTime = 0;
        var src = sourceTurret != null
                ? level.damageSources().indirectMagic(sourceTurret, sourceTurret)
                : level.damageSources().magic();
        victim.hurt(src, amount);
        if (sourceTurret != null) {
            CombatKillTracker.recordTurretHit(level, sourceTurret, victim, amount);
        } else {
            CombatKillTracker.recordAllyHit(level, victim);
        }
        if (victim.isAlive()) {
            victim.invulnerableTime = 0;
        } else if (sourceTurret != null) {
            sourceTurret.onTurretKill(level, victim);
        }
    }
}
