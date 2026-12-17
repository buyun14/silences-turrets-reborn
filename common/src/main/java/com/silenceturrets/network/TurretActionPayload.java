package com.silenceturrets.network;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.item.TurretConfigPreset;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import com.silenceturrets.util.TacticalNotice;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

/**
 * Unified C2S turret GUI action packet supporting mode/priority toggles, safe lossless disassembly,
 * Inferno/Eagle mode toggles, config preset paste, and writing tactical presets to Turret Gloves.
 */
public record TurretActionPayload(int entityId, int actionId, String data) implements CustomPacketPayload {
    public static final int ACTION_CYCLE_TARGET_MODE = 0;
    public static final int ACTION_CYCLE_PRIORITY = 1;
    public static final int ACTION_DISASSEMBLE = 2;
    public static final int ACTION_TOGGLE_INFERNO_MODE = 3;
    public static final int ACTION_TOGGLE_EAGLE_ALERT = 4;
    public static final int ACTION_APPLY_CONFIG = 5;
    public static final int ACTION_WRITE_GLOVES_PRESET = 6;
    public static final int ACTION_COLLECT_LOOT = 7;

    public static final Type<TurretActionPayload> TYPE = new Type<>(SilenceTurrets.id("turret_action"));

    public static final StreamCodec<ByteBuf, TurretActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TurretActionPayload::entityId,
            ByteBufCodecs.VAR_INT, TurretActionPayload::actionId,
            ByteBufCodecs.STRING_UTF8, TurretActionPayload::data,
            TurretActionPayload::new
    );

    public TurretActionPayload(int entityId, int actionId) {
        this(entityId, actionId, "");
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleServer(TurretActionPayload payload, ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        Entity entity = serverLevel.getEntity(payload.entityId());
        if (!(entity instanceof BaseTurretEntity turret) || turret.distanceToSqr(player) > 64.0) {
            return;
        }
        switch (payload.actionId()) {
            case ACTION_CYCLE_TARGET_MODE -> turret.setTargetMode(turret.getTargetMode().next());
            case ACTION_CYCLE_PRIORITY -> turret.setTargetPriority(turret.getTargetPriority().next());
            case ACTION_DISASSEMBLE -> turret.disassemble(serverLevel, false);
            case ACTION_TOGGLE_INFERNO_MODE -> turret.toggleInfernoMultiMode(player);
            case ACTION_TOGGLE_EAGLE_ALERT -> turret.toggleEagleAlwaysAlert(player);
            case ACTION_APPLY_CONFIG -> {
                TurretConfigPreset preset = TurretConfigPreset.decode(payload.data());
                if (preset != null) {
                    preset.applyTo(turret);
                    TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                            Component.translatable("message.silence_turrets.config_applied"));
                    serverLevel.playSound(null, turret.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(),
                            SoundSource.PLAYERS, 0.7F, 1.35F);
                }
            }
            case ACTION_WRITE_GLOVES_PRESET -> {
                if (ModContent.GLOVES == null || ModContent.DATA_TURRET_PRESET == null) {
                    return;
                }
                ItemStack gloves = findGloves(player);
                if (gloves.isEmpty()) {
                    TacticalNotice.send(player, TacticalNotice.Kind.WARN,
                            Component.translatable("message.silence_turrets.gloves_not_found"));
                    return;
                }
                gloves.set(ModContent.DATA_TURRET_PRESET.get(), TurretConfigPreset.fromTurret(turret));
                TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                        Component.translatable("message.silence_turrets.gloves_preset_saved"));
                serverLevel.playSound(null, turret.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                        SoundSource.PLAYERS, 0.7F, 1.4F);
            }
            case ACTION_COLLECT_LOOT -> {
                int collected = turret.collectAllLootToPlayer(player);
                if (collected > 0) {
                    TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                            Component.translatable("message.silence_turrets.loot_collected", collected));
                } else {
                    TacticalNotice.send(player, TacticalNotice.Kind.HINT,
                            Component.translatable("message.silence_turrets.loot_empty"));
                }
            }
            default -> {
            }
        }
    }

    private static ItemStack findGloves(ServerPlayer player) {
        if (player.getMainHandItem().is(ModContent.GLOVES.get())) {
            return player.getMainHandItem();
        }
        if (player.getOffhandItem().is(ModContent.GLOVES.get())) {
            return player.getOffhandItem();
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(ModContent.GLOVES.get())) {
                return s;
            }
        }
        return ItemStack.EMPTY;
    }
}
