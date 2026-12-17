package com.silenceturrets.api;

import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.progression.TurretTechSavedData;
import com.silenceturrets.turret.data.TurretDefinition;

/**
 * Mutable accumulator used during reactive stat recalculation when a turret's slots or tech change.
 * Faithfully preserves the original Silence's Turrets additive/multiplicative damage & speed formulas.
 */
public final class TurretStatsBuilder {
    public double additiveDamage = 0.0;
    public double multDamage = 1.0;
    public double additiveSpeed = 0.0;
    public double multSpeed = 1.0;
    public double bonusRange = 0.0;
    public double bonusMaxHealth = 0.0;
    public double bonusHealPerSecond = 0.0;
    public double protectionPercent = 0.0;
    public int bonusKnockback = 0;
    public int pierce = 0;
    public float spreadDegrees = 0.0F;
    public int burstShots = 1;
    public boolean multishot = false;
    public double spikeDamage = 0.0;
    public int slimeKnockback = 0;
    public double lifesteal = 0.0;
    public double explosiveRatio = 0.0;
    public int fireSeconds = 0;
    public int dryIceLevel = 0;
    public int frailtyPercent = 0;
    public boolean energyShield = false;
    public int killMultiplier = 0;
    public double techDropMultiplier = 1.0;
    public double largeFireworksBonus = 0.0;
    public double paralysisBonus = 0.0;
    public int lightningChainCount = 0;
    public double acidRampBonus = 0.0;
    public double acidCapBonus = 0.0;
    public int plagueLevel = 0;
    public int drivingCore3Count = 0;
    public boolean cryoInferno = false;
    public boolean arcanePrism = false;
    public boolean thermalCore = false;
    public boolean swarmHive = false;
    public boolean lootSiphon = false;

    public TurretStatsSnapshot build(TurretDefinition def, TurretTechSavedData tech) {
        // Hostile turrets and training dummies MUST NEVER inherit player global tech progression or friendly config scaling!
        boolean applyFriendlyTech = !def.hostile() && !def.trainingDummy();
        double techDamageMult = applyFriendlyTech ? tech.damageMultiplier() : 1.0;
        double techSpeedMult = applyFriendlyTech ? tech.attackSpeedMultiplier() : 1.0;
        double techHealthBonus = applyFriendlyTech ? tech.healthBonus() : 0.0;
        double techHealPerSec = applyFriendlyTech ? tech.healPerSecond() : 0.0;
        double techRangeBonus = applyFriendlyTech ? tech.rangeBonus() : 0.0;

        double cfgDamageMult = def.hostile() ? 1.0 : TurretConfig.globalDamageMultiplier();
        double cfgSpeedMult = def.hostile() ? 1.0 : TurretConfig.globalAttackSpeedMultiplier();
        double cfgHealthMult = def.hostile() ? 1.0 : TurretConfig.globalHealthMultiplier();

        double finalDamage = Math.max(0.1, def.baseDamage() * techDamageMult * cfgDamageMult
                * Math.max(0.1, 1.0 + additiveDamage) * multDamage);
        double finalMaxDamage = Math.max(finalDamage, def.maxDamage() * techDamageMult * cfgDamageMult)
                * Math.max(0.1, 1.0 + additiveDamage) * multDamage;

        // Exact diminishing-slowdown speed formula from Dj1Procedure
        double rawSpeed = techSpeedMult + additiveSpeed;
        if (rawSpeed < 1.0) {
            rawSpeed = 1.0 / Math.max(0.25, 2.0 - rawSpeed);
        }
        double effectiveSpeedMult = Math.max(0.1, rawSpeed * multSpeed * cfgSpeedMult);
        int effectiveCooldown = Math.max(3, (int) Math.round(def.baseCooldownTicks() / effectiveSpeedMult));

        double effectiveRange = Math.max(2.0, def.baseRange() + techRangeBonus + bonusRange);
        double effectiveMaxHp = Math.max(4.0, (def.baseHealth() + techHealthBonus + bonusMaxHealth) * cfgHealthMult);
        double effectiveHealPerSec = applyFriendlyTech ? Math.max(0.0, techHealPerSec + bonusHealPerSecond) : 0.0;
        double clampedProtection = Math.min(0.80, Math.max(0.0, protectionPercent));

        return new TurretStatsSnapshot(
                finalDamage,
                finalMaxDamage,
                effectiveCooldown,
                effectiveRange,
                effectiveMaxHp,
                effectiveHealPerSec,
                clampedProtection,
                Math.max(0, bonusKnockback),
                Math.max(0, pierce),
                Math.max(0.0F, spreadDegrees),
                Math.min(4, Math.max(1, burstShots)),
                multishot,
                Math.max(0.0, spikeDamage * techDamageMult),
                Math.max(0, slimeKnockback),
                Math.max(0.0, lifesteal),
                Math.max(0.0, explosiveRatio),
                Math.max(0, fireSeconds),
                Math.max(0, dryIceLevel),
                Math.max(0, frailtyPercent),
                energyShield,
                Math.max(0, killMultiplier),
                Math.max(1.0, techDropMultiplier),
                Math.max(0.0, largeFireworksBonus),
                Math.max(0.0, paralysisBonus),
                Math.max(0, lightningChainCount),
                Math.max(0.0, acidRampBonus),
                Math.max(0.0, acidCapBonus),
                Math.max(0, plagueLevel),
                Math.max(0, drivingCore3Count),
                cryoInferno,
                arcanePrism,
                thermalCore,
                swarmHive,
                applyFriendlyTech && lootSiphon
        );
    }
}
