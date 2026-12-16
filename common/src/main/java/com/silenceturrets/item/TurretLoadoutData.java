package com.silenceturrets.item;

import com.silenceturrets.api.TargetMode;
import com.silenceturrets.api.TargetPriority;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import org.jetbrains.annotations.Nullable;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;

/**
 * MC 1.20.1 port: full turret loadout snapshot (installed modules + tuning + sugar boost) persisted
 * on an ItemStack through plain NBT (no DataComponentType).
 */
public record TurretLoadoutData(NonNullList<ItemStack> modules, int targetMode, int targetPriority,
                                boolean infernoMulti, boolean eagleAlwaysAlert, float sugarBoost) {
    public static final String NBT_KEY = "TurretLoadout";

    public static TurretLoadoutData capture(BaseTurretEntity turret) {
        NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);
        Container container = turret.getTurretInventory();
        if (container != null) {
            int size = Math.min(container.getContainerSize(), items.size());
            for (int i = 0; i < size; i++) {
                items.set(i, container.getItem(i).copy());
            }
        }
        return new TurretLoadoutData(
                items,
                turret.getTargetMode().id(),
                turret.getTargetPriority().id(),
                turret.isInfernoMultiMode(),
                turret.isEagleAlwaysAlert(),
                (float) turret.getCandySugarBoost());
    }

    public boolean hasAnyData() {
        return installedModuleCount() > 0 || this.sugarBoost > 0.0F || this.infernoMulti || this.eagleAlwaysAlert;
    }

    public int installedModuleCount() {
        int count = 0;
        for (ItemStack stack : this.modules) {
            if (!stack.isEmpty()) {
                count++;
            }
        }
        return count;
    }

    public NonNullList<ItemStack> copyInstalledModules() {
        NonNullList<ItemStack> copy = NonNullList.withSize(this.modules.size(), ItemStack.EMPTY);
        for (int i = 0; i < this.modules.size(); i++) {
            ItemStack stack = this.modules.get(i);
            copy.set(i, stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
        }
        return copy;
    }

    public void restoreTo(BaseTurretEntity turret) {
        Container container = turret.getTurretInventory();
        if (container != null) {
            int size = Math.min(container.getContainerSize(), this.modules.size());
            for (int i = 0; i < size; i++) {
                ItemStack stack = this.modules.get(i);
                container.setItem(i, stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
            }
            container.setChanged();
        }
        turret.setTargetMode(TargetMode.byId(this.targetMode));
        turret.setTargetPriority(TargetPriority.byId(this.targetPriority));
        turret.setInfernoMultiMode(this.infernoMulti);
        turret.setEagleAlwaysAlert(this.eagleAlwaysAlert);
        turret.setCandySugarBoost(this.sugarBoost);
    }

    public void writeToStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        CompoundTag tag = stack.getOrCreateTag();
        CompoundTag loadout = new CompoundTag();
        ContainerHelper.saveAllItems(loadout, this.modules);
        loadout.putInt("TargetMode", this.targetMode);
        loadout.putInt("TargetPriority", this.targetPriority);
        loadout.putBoolean("InfernoMulti", this.infernoMulti);
        loadout.putBoolean("EagleAlwaysAlert", this.eagleAlwaysAlert);
        loadout.putFloat("SugarBoost", this.sugarBoost);
        tag.put(NBT_KEY, loadout);
    }

    @Nullable
    public static TurretLoadoutData readFromStack(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTag()) {
            return null;
        }
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(NBT_KEY)) {
            return null;
        }
        CompoundTag loadout = tag.getCompound(NBT_KEY);
        NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(loadout, items);
        return new TurretLoadoutData(
                items,
                loadout.getInt("TargetMode"),
                loadout.getInt("TargetPriority"),
                loadout.getBoolean("InfernoMulti"),
                loadout.getBoolean("EagleAlwaysAlert"),
                loadout.getFloat("SugarBoost"));
    }

}
