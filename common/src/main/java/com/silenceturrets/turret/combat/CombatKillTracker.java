package com.silenceturrets.turret.combat;

import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.progression.TurretTechSavedData;
import com.silenceturrets.turret.ai.TurretTargeting;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import com.silenceturrets.turret.entity.ClockworkGuardEntity;
import com.silenceturrets.turret.entity.FieldOrbEntity;
import com.silenceturrets.turret.entity.RollingLogEntity;
import com.silenceturrets.turret.entity.SpikePileEntity;
import com.silenceturrets.turret.entity.TurretProjectileEntity;
import com.silenceturrets.turret.entity.TurretSubmarineEntity;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import org.jetbrains.annotations.Nullable;

/**
 * Unified, exactly-once combat kill & assist tracker ensuring reliable global kill counting
 * across ALL combat sources:
 * - Direct kills by any friendly turret (including Eagle Artillery, Inferno, Plasma Rail, etc.)
 * - Delayed kills & assists (fire, fall knockback, Acid Etching, Soul Burning, Plague, Sticky Bomb,
 *   or player finishing off a turret-weakened enemy within 10 seconds!)
 * - Player direct kills of hostile mobs & hostile turrets
 * - Companion Drones, Clockwork Guards, Tactical Traps, Tesla Towers, Field Orbs, and Submarines
 * - Counter Lv.1 (+1 bonus) and Super Counter Lv.2 (+2 bonus) apply on BOTH direct kills and assists!
 */
public final class CombatKillTracker {
    private static final long ASSIST_WINDOW_TICKS = 200L; // 10 seconds
    private static final int MAX_DEDUP_IDS = 256;

    private static final Map<LivingEntity, CreditRecord> CREDITS =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final LinkedHashSet<UUID> RECENTLY_COUNTED = new LinkedHashSet<>();

    private CombatKillTracker() {
    }

    private static final class CreditRecord {
        final Map<UUID, TurretAssist> turrets = new HashMap<>();
        long allyLastTick = -1L;
        long playerLastTick = -1L;
    }

    private static final class TurretAssist {
        double damage;
        long lastTick;

        TurretAssist(double damage, long lastTick) {
            this.damage = damage;
            this.lastTick = lastTick;
        }
    }

    private static boolean isEligibleCombatVictim(@Nullable LivingEntity victim) {
        if (victim == null || TurretTargeting.isProtectedAlly(victim)) {
            return false;
        }
        if (victim instanceof BaseTurretEntity bt) {
            return bt.getDefinition().hostile();
        }
        return victim instanceof Enemy;
    }

    public static void recordTurretHit(ServerLevel level, @Nullable BaseTurretEntity turret,
                                       LivingEntity victim, double damage) {
        if (turret == null || turret.getDefinition().hostile() || !isEligibleCombatVictim(victim)) {
            return;
        }
        long now = level.getGameTime();
        double safeDmg = Math.max(0.1, damage);
        synchronized (CREDITS) {
            CreditRecord rec = CREDITS.computeIfAbsent(victim, k -> new CreditRecord());
            TurretAssist assist = rec.turrets.get(turret.getUUID());
            if (assist == null) {
                rec.turrets.put(turret.getUUID(), new TurretAssist(safeDmg, now));
            } else {
                assist.damage += safeDmg;
                assist.lastTick = now;
            }
        }
    }

    public static void recordAllyHit(ServerLevel level, LivingEntity victim) {
        if (!isEligibleCombatVictim(victim)) {
            return;
        }
        long now = level.getGameTime();
        synchronized (CREDITS) {
            CREDITS.computeIfAbsent(victim, k -> new CreditRecord()).allyLastTick = now;
        }
    }

    public static void recordPlayerHit(ServerLevel level, LivingEntity victim) {
        if (!isEligibleCombatVictim(victim)) {
            return;
        }
        long now = level.getGameTime();
        synchronized (CREDITS) {
            CREDITS.computeIfAbsent(victim, k -> new CreditRecord()).playerLastTick = now;
        }
    }

    /**
     * Authoritative idempotent kill credit handler invoked from NeoForge LivingDeathEvent,
     * Fabric ServerLivingEntityEvents.AFTER_DEATH, and direct turret kill callbacks.
     * Guaranteed to credit each enemy death AT MOST ONCE.
     */
    public static void onEntityDeath(ServerLevel level, LivingEntity victim,
                                     @Nullable DamageSource source,
                                     @Nullable BaseTurretEntity directTurret) {
        if (!isEligibleCombatVictim(victim)) {
            return;
        }
        if (!markCountedOnce(victim.getUUID())) {
            return;
        }

        long now = level.getGameTime();
        CreditRecord record;
        synchronized (CREDITS) {
            record = CREDITS.remove(victim);
        }

        // Resolve direct killer turret (if any) from explicit parameter or DamageSource
        BaseTurretEntity killerTurret = (directTurret != null && !directTurret.getDefinition().hostile())
                ? directTurret : null;
        boolean playerInvolved = false;
        boolean allyInvolved = false;

        if (source != null) {
            Entity attacker = source.getEntity();
            Entity direct = source.getDirectEntity();
            if (killerTurret == null) {
                killerTurret = extractFriendlyTurret(attacker);
            }
            if (killerTurret == null) {
                killerTurret = extractFriendlyTurret(direct);
            }
            if (attacker instanceof Player || direct instanceof Player) {
                playerInvolved = true;
            }
            if (isFriendlyAllyEntity(attacker) || isFriendlyAllyEntity(direct)) {
                allyInvolved = true;
            }
        }
        LivingEntity vanillaCredit = victim.getKillCredit();
        if (vanillaCredit instanceof Player) {
            playerInvolved = true;
        } else if (killerTurret == null && vanillaCredit instanceof BaseTurretEntity bt && !bt.getDefinition().hostile()) {
            killerTurret = bt;
        } else if (isFriendlyAllyEntity(vanillaCredit)) {
            allyInvolved = true;
        }

        // Gather all active assisting friendly turrets within the 10-second assist window
        BaseTurretEntity primaryTurret = killerTurret;
        double bestAssistDamage = -1.0;
        int bestCounterBonus = killerTurret != null ? Math.max(0, killerTurret.getStats().killMultiplier()) : 0;

        if (record != null) {
            if (record.playerLastTick >= 0L && (now - record.playerLastTick) <= ASSIST_WINDOW_TICKS) {
                playerInvolved = true;
            }
            if (record.allyLastTick >= 0L && (now - record.allyLastTick) <= ASSIST_WINDOW_TICKS) {
                allyInvolved = true;
            }
            for (Map.Entry<UUID, TurretAssist> entry : record.turrets.entrySet()) {
                TurretAssist ta = entry.getValue();
                if ((now - ta.lastTick) > ASSIST_WINDOW_TICKS) {
                    continue;
                }
                Entity e = level.getEntity(entry.getKey());
                if (e instanceof BaseTurretEntity turret && turret.isAlive() && !turret.getDefinition().hostile()) {
                    bestCounterBonus = Math.max(bestCounterBonus, Math.max(0, turret.getStats().killMultiplier()));
                    if (killerTurret == null && ta.damage > bestAssistDamage) {
                        bestAssistDamage = ta.damage;
                        primaryTurret = turret;
                    }
                }
            }
        }

        // Skip unrelated natural deaths (e.g. distant mobs burning in sunlight with zero involvement)
        if (primaryTurret == null && !playerInvolved && !allyInvolved) {
            return;
        }

        // Base +1 kill guaranteed for every valid kill/assist, plus highest Counter chip bonus (+1/+2/...)!
        long totalKills = 1L + bestCounterBonus;
        TurretTechSavedData.get(level).addKills(totalKills);

        // Award shard drops, Soul drops & Mob Loot Siphon to the primary killing/assisting turret
        if (primaryTurret != null && primaryTurret.isAlive()) {
            primaryTurret.grantKillRewards(level, victim);
        }
    }

    @Nullable
    private static BaseTurretEntity extractFriendlyTurret(@Nullable Entity e) {
        if (e instanceof BaseTurretEntity bt && !bt.getDefinition().hostile()) {
            return bt;
        }
        if (e instanceof Projectile proj && proj.getOwner() instanceof BaseTurretEntity bt && !bt.getDefinition().hostile()) {
            return bt;
        }
        return null;
    }

    private static boolean isFriendlyAllyEntity(@Nullable Entity e) {
        return e instanceof CompanionDroneEntity
                || e instanceof ClockworkGuardEntity
                || e instanceof TurretSubmarineEntity
                || e instanceof FieldOrbEntity
                || e instanceof SpikePileEntity
                || e instanceof RollingLogEntity
                || (e instanceof TurretProjectileEntity tp && !tp.isShooterHostile());
    }

    private static boolean markCountedOnce(UUID id) {
        synchronized (RECENTLY_COUNTED) {
            if (!RECENTLY_COUNTED.add(id)) {
                return false;
            }
            if (RECENTLY_COUNTED.size() > MAX_DEDUP_IDS) {
                Iterator<UUID> it = RECENTLY_COUNTED.iterator();
                if (it.hasNext()) {
                    it.next();
                    it.remove();
                }
            }
            return true;
        }
    }
}
