package com.silenceturrets.progression;

/**
 * Client-side synchronized cache of the server's global TurretTechSavedData.
 * Allows TurretScreen, TurretTacticalHud, and TurretRangeOverlay to render 100% live,
 * server-accurate turret stats including global tech bonuses.
 */
public final class ClientTechCache {
    private static volatile TurretTechSavedData cached = TurretTechSavedData.DEFAULT_CLIENT;
    private static volatile int clientRevision = 0;

    private ClientTechCache() {
    }

    public static void update(long killCount, int damageBonusPercent, int speedBonusPercent,
                              int healthLevels, int healHundredths, int rangeBonus,
                              boolean lootSiphonUnlocked) {
        int nextRev = clientRevision + 1;
        clientRevision = nextRev;
        cached = TurretTechSavedData.fromClientSync(
                killCount, damageBonusPercent, speedBonusPercent,
                healthLevels, healHundredths, rangeBonus, lootSiphonUnlocked, nextRev
        );
    }

    public static void reset() {
        clientRevision++;
        cached = TurretTechSavedData.DEFAULT_CLIENT;
    }

    public static TurretTechSavedData snapshot() {
        return cached;
    }

    public static int revision() {
        return clientRevision;
    }
}
