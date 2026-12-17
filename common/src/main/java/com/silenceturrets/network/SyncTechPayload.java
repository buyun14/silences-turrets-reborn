package com.silenceturrets.network;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.progression.TurretTechSavedData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/**
 * S2C tech progression sync. MC 1.20.1 port: plain record + manual FriendlyByteBuf codec
 * (no CustomPacketPayload).
 */
public record SyncTechPayload(long killCount, int damageBonusPercent, int speedBonusPercent,
                              int healthLevels, int healHundredths, int rangeBonus, int revision,
                              boolean lootSiphonUnlocked) {
    public static final ResourceLocation CHANNEL_ID = SilenceTurrets.id("sync_tech");

    public void encode(FriendlyByteBuf buf) {
        buf.writeLong(this.killCount);
        buf.writeVarInt(this.damageBonusPercent);
        buf.writeVarInt(this.speedBonusPercent);
        buf.writeVarInt(this.healthLevels);
        buf.writeVarInt(this.healHundredths);
        buf.writeVarInt(this.rangeBonus);
        buf.writeVarInt(this.revision);
        buf.writeBoolean(this.lootSiphonUnlocked);
    }

    public static SyncTechPayload decode(FriendlyByteBuf buf) {
        long killCount = buf.readLong();
        int damage = buf.readVarInt();
        int speed = buf.readVarInt();
        int health = buf.readVarInt();
        int heal = buf.readVarInt();
        int range = buf.readVarInt();
        int revision = buf.readVarInt();
        boolean lootSiphonUnlocked = buf.readBoolean();
        return new SyncTechPayload(killCount, damage, speed, health, heal, range, revision, lootSiphonUnlocked);
    }

    public static SyncTechPayload from(TurretTechSavedData data) {
        return new SyncTechPayload(
                data.killCount(),
                data.damageBonusPercent(),
                data.speedBonusPercent(),
                data.healthLevels(),
                data.healHundredths(),
                data.rangeBonus(),
                data.revision(),
                data.lootSiphonUnlocked());
    }

    public static void handleClient(SyncTechPayload payload) {
        com.silenceturrets.progression.ClientTechCache.update(
                payload.killCount(),
                payload.damageBonusPercent(),
                payload.speedBonusPercent(),
                payload.healthLevels(),
                payload.healHundredths(),
                payload.rangeBonus(),
                payload.lootSiphonUnlocked());
    }
}
