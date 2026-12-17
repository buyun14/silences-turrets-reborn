package com.silenceturrets.progression;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.config.TurretConfig;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Replaces MCreator's decimal-packed GameRules (100180, 100160, 2000, 200000, 2400)
 * and MapVariables.killnumber with a clean MC 26.3 Codec-backed SavedData.
 */
public final class TurretTechSavedData extends SavedData {
    public static final int DEFAULT_MAX_DAMAGE_BONUS = 80;       // 100% -> 180%
    public static final int DEFAULT_MAX_SPEED_BONUS = 60;        // 100% -> 160%
    public static final int DEFAULT_MAX_HEALTH_LEVELS = 20;      // 0 -> 20 (+80 HP)
    public static final int DEFAULT_MAX_HEAL_HUNDREDTHS = 200;   // 0.00 -> 2.00 HP/s
    public static final int DEFAULT_MAX_RANGE_BONUS = 24;        // +0 -> +24 blocks

    public static final Codec<TurretTechSavedData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.LONG.optionalFieldOf("kill_count", 0L).forGetter(d -> d.killCount),
            Codec.INT.optionalFieldOf("damage_bonus_percent", 0).forGetter(d -> d.damageBonusPercent),
            Codec.INT.optionalFieldOf("speed_bonus_percent", 0).forGetter(d -> d.speedBonusPercent),
            Codec.INT.optionalFieldOf("health_levels", 0).forGetter(d -> d.healthLevels),
            Codec.INT.optionalFieldOf("heal_hundredths", 0).forGetter(d -> d.healHundredths),
            Codec.INT.optionalFieldOf("range_bonus", 0).forGetter(d -> d.rangeBonus),
            Codec.BOOL.optionalFieldOf("loot_siphon_unlocked", false).forGetter(d -> d.lootSiphonUnlocked)
    ).apply(instance, TurretTechSavedData::new));

    public static final SavedData.Factory<TurretTechSavedData> FACTORY = new SavedData.Factory<>(
            TurretTechSavedData::new,
            TurretTechSavedData::load,
            null
    );

    public static final TurretTechSavedData DEFAULT_CLIENT = new TurretTechSavedData();

    private long killCount;
    private int damageBonusPercent;
    private int speedBonusPercent;
    private int healthLevels;
    private int healHundredths;
    private int rangeBonus;
    private boolean lootSiphonUnlocked;
    private int revision;
    private int lastSyncedRevision = -1;

    public TurretTechSavedData() {
        this(0L, 0, 0, 0, 0, 0, false);
    }

    private TurretTechSavedData(long killCount, int damageBonusPercent, int speedBonusPercent,
                                int healthLevels, int healHundredths, int rangeBonus,
                                boolean lootSiphonUnlocked) {
        this.killCount = Math.max(0L, killCount);
        this.damageBonusPercent = Math.max(0, damageBonusPercent);
        this.speedBonusPercent = Math.max(0, speedBonusPercent);
        this.healthLevels = Math.max(0, healthLevels);
        this.healHundredths = Math.max(0, healHundredths);
        this.rangeBonus = Math.max(0, rangeBonus);
        this.lootSiphonUnlocked = lootSiphonUnlocked;
    }

    public static TurretTechSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        return new TurretTechSavedData(
                tag.getLong("kill_count"),
                tag.getInt("damage_bonus_percent"),
                tag.getInt("speed_bonus_percent"),
                tag.getInt("health_levels"),
                tag.getInt("heal_hundredths"),
                tag.getInt("range_bonus"),
                tag.getBoolean("loot_siphon_unlocked")
        );
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("kill_count", this.killCount);
        tag.putInt("damage_bonus_percent", this.damageBonusPercent);
        tag.putInt("speed_bonus_percent", this.speedBonusPercent);
        tag.putInt("health_levels", this.healthLevels);
        tag.putInt("heal_hundredths", this.healHundredths);
        tag.putInt("range_bonus", this.rangeBonus);
        tag.putBoolean("loot_siphon_unlocked", this.lootSiphonUnlocked);
        return tag;
    }

    public static TurretTechSavedData fromClientSync(long killCount, int damageBonusPercent, int speedBonusPercent,
                                                     int healthLevels, int healHundredths, int rangeBonus,
                                                     boolean lootSiphonUnlocked, int revision) {
        TurretTechSavedData data = new TurretTechSavedData(
                killCount, damageBonusPercent, speedBonusPercent,
                healthLevels, healHundredths, rangeBonus, lootSiphonUnlocked
        );
        data.revision = revision;
        return data;
    }

    public static void tickServerSync(ServerLevel level) {
        if (level.dimension() != Level.OVERWORLD) {
            return;
        }
        TurretTechSavedData data = get(level);
        if (data.revision != data.lastSyncedRevision) {
            data.lastSyncedRevision = data.revision;
            com.silenceturrets.platform.Services.PLATFORM.sendToAllPlayers(
                    level.getServer(),
                    com.silenceturrets.network.SyncTechPayload.from(data)
            );
        }
    }

    public static void syncToPlayer(net.minecraft.server.level.ServerPlayer player) {
        if (player.level() instanceof ServerLevel serverLevel) {
            TurretTechSavedData data = get(serverLevel);
            com.silenceturrets.platform.Services.PLATFORM.sendToPlayer(
                    player,
                    com.silenceturrets.network.SyncTechPayload.from(data)
            );
        }
    }

    public static TurretTechSavedData get(ServerLevel level) {
        MinecraftServer server = level.getServer();
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        ServerLevel storageLevel = overworld != null ? overworld : level;
        return storageLevel.getDataStorage().computeIfAbsent(FACTORY, "silence_turrets_tech_progression");
    }

    public long killCount() {
        return killCount;
    }

    public int damageBonusPercent() {
        return damageBonusPercent;
    }

    public int speedBonusPercent() {
        return speedBonusPercent;
    }

    public int healthLevels() {
        return healthLevels;
    }

    public int healHundredths() {
        return healHundredths;
    }

    public int rangeBonus() {
        return rangeBonus;
    }

    public boolean lootSiphonUnlocked() {
        return lootSiphonUnlocked;
    }

    public boolean unlockLootSiphon() {
        if (this.lootSiphonUnlocked) {
            return false;
        }
        this.lootSiphonUnlocked = true;
        markChanged();
        return true;
    }

    public int revision() {
        return revision;
    }

    public double damageMultiplier() {
        return (100 + damageBonusPercent) / 100.0;
    }

    public double attackSpeedMultiplier() {
        return (100 + speedBonusPercent) / 100.0;
    }

    public double healthBonus() {
        return healthLevels * 4.0;
    }

    public double healPerSecond() {
        return healHundredths / 100.0;
    }

    public void addKills(long amount) {
        if (amount > 0) {
            this.killCount += amount;
            markChanged();
        }
    }

    public boolean consumeKills(long amount) {
        if (amount <= 0) {
            return true;
        }
        if (this.killCount < amount) {
            return false;
        }
        this.killCount -= amount;
        markChanged();
        return true;
    }

    public boolean upgradeDamage(int deltaPercent) {
        int next = Math.min(TurretConfig.maxTechDamageBonusPercent(), this.damageBonusPercent + deltaPercent);
        if (next <= this.damageBonusPercent) {
            return false;
        }
        this.damageBonusPercent = next;
        markChanged();
        return true;
    }

    public boolean upgradeSpeed(int deltaPercent) {
        int next = Math.min(TurretConfig.maxTechSpeedBonusPercent(), this.speedBonusPercent + deltaPercent);
        if (next <= this.speedBonusPercent) {
            return false;
        }
        this.speedBonusPercent = next;
        markChanged();
        return true;
    }

    public boolean upgradeHealth(int deltaLevels) {
        int next = Math.min(TurretConfig.maxTechHealthLevels(), this.healthLevels + deltaLevels);
        if (next <= this.healthLevels) {
            return false;
        }
        this.healthLevels = next;
        markChanged();
        return true;
    }

    public boolean upgradeHeal(int deltaHundredths) {
        int next = Math.min(TurretConfig.maxTechHealHundredths(), this.healHundredths + deltaHundredths);
        if (next <= this.healHundredths) {
            return false;
        }
        this.healHundredths = next;
        markChanged();
        return true;
    }

    public boolean upgradeRange(int deltaBlocks) {
        int next = Math.min(TurretConfig.maxTechRangeBonus(), this.rangeBonus + deltaBlocks);
        if (next <= this.rangeBonus) {
            return false;
        }
        this.rangeBonus = next;
        markChanged();
        return true;
    }

    private void markChanged() {
        this.revision++;
        setDirty();
    }
}
