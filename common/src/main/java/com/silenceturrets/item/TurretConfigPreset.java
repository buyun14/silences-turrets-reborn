package com.silenceturrets.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.silenceturrets.api.TargetMode;
import com.silenceturrets.api.TargetPriority;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.jetbrains.annotations.Nullable;

/**
 * Compact tactical configuration preset shared by GUI copy/paste clipboard,
 * network packets, and the Turret Gloves DataComponent.
 */
public record TurretConfigPreset(
        int targetMode,
        int targetPriority,
        boolean infernoMulti,
        boolean eagleAlwaysAlert
) {
    public static final Codec<TurretConfigPreset> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("target_mode", TargetMode.HOSTILE_ONLY.id()).forGetter(TurretConfigPreset::targetMode),
            Codec.INT.optionalFieldOf("target_priority", TargetPriority.CLOSEST.id()).forGetter(TurretConfigPreset::targetPriority),
            Codec.BOOL.optionalFieldOf("inferno_multi", false).forGetter(TurretConfigPreset::infernoMulti),
            Codec.BOOL.optionalFieldOf("eagle_always_alert", false).forGetter(TurretConfigPreset::eagleAlwaysAlert)
    ).apply(instance, TurretConfigPreset::new));

    public static final StreamCodec<ByteBuf, TurretConfigPreset> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TurretConfigPreset::targetMode,
            ByteBufCodecs.VAR_INT, TurretConfigPreset::targetPriority,
            ByteBufCodecs.BOOL, TurretConfigPreset::infernoMulti,
            ByteBufCodecs.BOOL, TurretConfigPreset::eagleAlwaysAlert,
            TurretConfigPreset::new
    );

    public static TurretConfigPreset fromTurret(BaseTurretEntity turret) {
        return new TurretConfigPreset(
                turret.getTargetMode().id(),
                turret.getTargetPriority().id(),
                turret.isInfernoMultiMode(),
                turret.isEagleAlwaysAlert()
        );
    }

    public TargetMode modeEnum() {
        return TargetMode.byId(targetMode);
    }

    public TargetPriority priorityEnum() {
        return TargetPriority.byId(targetPriority);
    }

    public void applyTo(BaseTurretEntity turret) {
        turret.setTargetMode(modeEnum());
        turret.setTargetPriority(priorityEnum());
        if (turret.isInfernoTower()) {
            turret.setInfernoMultiMode(infernoMulti);
        }
        if (turret.isEagleArtillery()) {
            turret.setEagleAlwaysAlert(eagleAlwaysAlert);
        }
    }

    public String encode() {
        return targetMode + ":" + targetPriority + ":" + (infernoMulti ? 1 : 0) + ":" + (eagleAlwaysAlert ? 1 : 0);
    }

    @Nullable
    public static TurretConfigPreset decode(String encoded) {
        if (encoded == null || encoded.isBlank()) {
            return null;
        }
        String[] parts = encoded.split(":");
        if (parts.length < 2) {
            return null;
        }
        try {
            int m = Integer.parseInt(parts[0].trim());
            int p = Integer.parseInt(parts[1].trim());
            boolean inf = parts.length >= 3 && "1".equals(parts[2].trim());
            boolean eag = parts.length >= 4 && "1".equals(parts[3].trim());
            return new TurretConfigPreset(m, p, inf, eag);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
