package com.silenceturrets.network;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.progression.ClientTechCache;
import com.silenceturrets.progression.TurretTechSavedData;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C synchronization packet carrying global TurretTechSavedData state to clients.
 */
public record SyncTechPayload(
        long killCount,
        int damageBonusPercent,
        int speedBonusPercent,
        int healthLevels,
        int healHundredths,
        int rangeBonus,
        boolean lootSiphonUnlocked
) implements CustomPacketPayload {
    public static final Type<SyncTechPayload> TYPE = new Type<>(SilenceTurrets.id("sync_tech"));

    public static final StreamCodec<ByteBuf, SyncTechPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                ByteBufCodecs.VAR_LONG.encode(buf, payload.killCount());
                ByteBufCodecs.VAR_INT.encode(buf, payload.damageBonusPercent());
                ByteBufCodecs.VAR_INT.encode(buf, payload.speedBonusPercent());
                ByteBufCodecs.VAR_INT.encode(buf, payload.healthLevels());
                ByteBufCodecs.VAR_INT.encode(buf, payload.healHundredths());
                ByteBufCodecs.VAR_INT.encode(buf, payload.rangeBonus());
                ByteBufCodecs.BOOL.encode(buf, payload.lootSiphonUnlocked());
            },
            buf -> new SyncTechPayload(
                    ByteBufCodecs.VAR_LONG.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf)
            )
    );

    public static SyncTechPayload from(TurretTechSavedData data) {
        return new SyncTechPayload(
                data.killCount(),
                data.damageBonusPercent(),
                data.speedBonusPercent(),
                data.healthLevels(),
                data.healHundredths(),
                data.rangeBonus(),
                data.lootSiphonUnlocked()
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleClient(SyncTechPayload payload) {
        ClientTechCache.update(
                payload.killCount(),
                payload.damageBonusPercent(),
                payload.speedBonusPercent(),
                payload.healthLevels(),
                payload.healHundredths(),
                payload.rangeBonus(),
                payload.lootSiphonUnlocked()
        );
    }
}
