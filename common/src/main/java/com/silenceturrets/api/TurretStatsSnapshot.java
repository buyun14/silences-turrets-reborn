package com.silenceturrets.api;

/**
 * Immutable cached combat & defensive statistics for a turret instance.
 */
public record TurretStatsSnapshot(
        double damage,
        double maxDamage,
        int cooldownTicks,
        double range,
        double maxHealth,
        double healPerSecond,
        double protectionPercent,
        int knockback,
        int pierce,
        float spreadDegrees,
        int burstShots,
        boolean multishot,
        double spikeDamage,
        int slimeKnockback,
        double lifesteal,
        double explosiveRatio,
        int fireSeconds,
        int dryIceLevel,
        int frailtyPercent,
        boolean energyShield,
        int killMultiplier,
        double techDropMultiplier,
        double largeFireworksBonus,
        double paralysisBonus,
        int lightningChainCount,
        double acidRampBonus,
        double acidCapBonus,
        int plagueLevel,
        int drivingCore3Count,
        boolean cryoInferno,
        boolean arcanePrism,
        boolean thermalCore,
        boolean swarmHive,
        boolean lootSiphon
) {
    public double estimatedDps() {
        double shotsPerCycle = burstShots * (multishot ? 3.0 : 1.0);
        return (damage * shotsPerCycle) / (Math.max(1, cooldownTicks) / 20.0);
    }
}
