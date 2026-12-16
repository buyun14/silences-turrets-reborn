package com.silenceturrets.item;

import com.silenceturrets.api.TargetMode;
import com.silenceturrets.api.TargetPriority;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import org.jetbrains.annotations.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/**
 * MC 1.20.1 port: plain Java record capturing a turret's user-tunable configuration so it can be
 * stored on an ItemStack (tactical gloves) via plain NBT (no DataComponentType).
 */
public record TurretConfigPreset(int targetMode, int targetPriority, boolean infernoMulti, boolean eagleAlwaysAlert) {
    public static final String NBT_KEY = "TurretPreset";

    public static TurretConfigPreset fromTurret(BaseTurretEntity turret) {
        return new TurretConfigPreset(
                turret.getTargetMode().id(),
                turret.getTargetPriority().id(),
                turret.isInfernoMultiMode(),
                turret.isEagleAlwaysAlert());
    }

    public TargetMode modeEnum() {
        return TargetMode.byId(this.targetMode);
    }

    public TargetPriority priorityEnum() {
        return TargetPriority.byId(this.targetPriority);
    }

    public void applyTo(BaseTurretEntity turret) {
        turret.setTargetMode(modeEnum());
        turret.setTargetPriority(priorityEnum());
        turret.setInfernoMultiMode(this.infernoMulti);
        turret.setEagleAlwaysAlert(this.eagleAlwaysAlert);
    }

    public String encode() {
        return this.targetMode + "," + this.targetPriority + "," + (this.infernoMulti ? "1" : "0") + "," + (this.eagleAlwaysAlert ? "1" : "0");
    }

    public static TurretConfigPreset decode(String data) {
        if (data == null || data.isEmpty()) {
            return new TurretConfigPreset(TargetMode.HOSTILE_ONLY.id(), TargetPriority.CLOSEST.id(), false, false);
        }
        String[] parts = data.split(",");
        int mode = parts.length > 0 ? parseIntSafe(parts[0], TargetMode.HOSTILE_ONLY.id()) : TargetMode.HOSTILE_ONLY.id();
        int prio = parts.length > 1 ? parseIntSafe(parts[1], TargetPriority.CLOSEST.id()) : TargetPriority.CLOSEST.id();
        boolean multi = parts.length > 2 && "1".equals(parts[2].trim());
        boolean eagle = parts.length > 3 && "1".equals(parts[3].trim());
        return new TurretConfigPreset(mode, prio, multi, eagle);
    }

    private static int parseIntSafe(String raw, int fallback) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    public void writeToStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        CompoundTag tag = stack.getOrCreateTag();
        CompoundTag preset = new CompoundTag();
        preset.putInt("TargetMode", this.targetMode);
        preset.putInt("TargetPriority", this.targetPriority);
        preset.putBoolean("InfernoMulti", this.infernoMulti);
        preset.putBoolean("EagleAlwaysAlert", this.eagleAlwaysAlert);
        tag.put(NBT_KEY, preset);
    }

    @Nullable
    public static TurretConfigPreset readFromStack(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTag()) {
            return null;
        }
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(NBT_KEY)) {
            return null;
        }
        CompoundTag preset = tag.getCompound(NBT_KEY);
        return new TurretConfigPreset(
                preset.getInt("TargetMode"),
                preset.getInt("TargetPriority"),
                preset.getBoolean("InfernoMulti"),
                preset.getBoolean("EagleAlwaysAlert"));
    }

    public static void clearFromStack(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTag()) {
            return;
        }
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            tag.remove(NBT_KEY);
        }
    }
}
