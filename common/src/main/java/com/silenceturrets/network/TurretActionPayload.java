package com.silenceturrets.network;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.item.TurretConfigPreset;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import com.silenceturrets.util.TacticalNotice;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

/**
 * Unified C2S turret GUI action packet (replaces 30+ individual Xp*ButtonMessage packets!).
 * MC 1.20.1 port: plain record + manual FriendlyByteBuf encode/decode (no CustomPacketPayload).
 */
public record TurretActionPayload(int entityId, int actionId, String data) {
    public static final int ACTION_CYCLE_TARGET_MODE = 0;
    public static final int ACTION_CYCLE_PRIORITY = 1;
    public static final int ACTION_DISASSEMBLE = 2;
    public static final int ACTION_TOGGLE_INFERNO_MODE = 3;
    public static final int ACTION_TOGGLE_EAGLE_ALERT = 4;
    public static final int ACTION_APPLY_CONFIG = 5;
    public static final int ACTION_WRITE_GLOVES_PRESET = 6;
    public static final int ACTION_COLLECT_LOOT = 7;

    public static final ResourceLocation CHANNEL_ID = SilenceTurrets.id("turret_action");

    public TurretActionPayload(int entityId, int actionId) {
        this(entityId, actionId, "");
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.entityId);
        buf.writeVarInt(this.actionId);
        buf.writeUtf(this.data);
    }

    public static TurretActionPayload decode(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        int actionId = buf.readVarInt();
        String data = buf.readUtf(256);
        return new TurretActionPayload(entityId, actionId, data);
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
            case ACTION_TOGGLE_EAGLE_ALERT -> turret.setEagleAlwaysAlert(!turret.isEagleAlwaysAlert());
            case ACTION_APPLY_CONFIG -> TurretConfigPreset.decode(payload.data()).applyTo(turret);
            case ACTION_WRITE_GLOVES_PRESET -> {
                ItemStack gloves = findGloves(player);
                if (gloves != null) {
                    TurretConfigPreset.fromTurret(turret).writeToStack(gloves);
                }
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
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (key != null && key.getPath().contains("glove")) {
                return stack;
            }
        }
        return null;
    }
}
