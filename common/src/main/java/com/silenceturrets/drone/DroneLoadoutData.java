package com.silenceturrets.drone;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.NonNullList;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;

/**
 * Lossless NBT record storing a Companion Drone's up to 2 installed Turret Chips,
 * its tactical order, and (Phase 2) its up to 12-slot onboard cargo bay so deploying
 * or recalling never loses chips, cargo, or configuration!
 */
public record DroneLoadoutData(List<ItemStack> chips, int orderId, List<ItemStack> cargo) {
    public static final int MAX_CHIPS = 2;
    public static final int MAX_CARGO_SLOTS = 12;

    public static final DroneLoadoutData EMPTY =
            new DroneLoadoutData(List.of(), DroneOrder.FOLLOW_GUARD.id(), List.of());

    public static DroneLoadoutData read(ItemStack stack) {
        CompoundTag tag = stack.getTagElement("DroneLoadout");
        if (tag == null) return EMPTY;
        NonNullList<ItemStack> chips = NonNullList.withSize(MAX_CHIPS, ItemStack.EMPTY);
        NonNullList<ItemStack> cargo = NonNullList.withSize(MAX_CARGO_SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag.getCompound("Chips"), chips);
        ContainerHelper.loadAllItems(tag.getCompound("Cargo"), cargo);
        return new DroneLoadoutData(chips, tag.getInt("Order"), cargo);
    }

    public void write(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTagElement("DroneLoadout");
        tag.putInt("Order", orderId);
        tag.put("Chips", ContainerHelper.saveAllItems(new CompoundTag(), NonNullList.of(ItemStack.EMPTY, copyChips().toArray(ItemStack[]::new))));
        tag.put("Cargo", ContainerHelper.saveAllItems(new CompoundTag(), NonNullList.of(ItemStack.EMPTY, copyCargo().toArray(ItemStack[]::new))));
    }

    public DroneLoadoutData(List<ItemStack> chips, int orderId) {
        this(chips, orderId, List.of());
    }

    public int installedChipCount() {
        int n = 0;
        for (ItemStack s : chips) {
            if (s != null && !s.isEmpty()) n++;
        }
        return n;
    }

    public int cargoUsedSlots() {
        int n = 0;
        for (ItemStack s : cargo) {
            if (s != null && !s.isEmpty()) n++;
        }
        return n;
    }

    public int cargoTotalItems() {
        int n = 0;
        for (ItemStack s : cargo) {
            if (s != null && !s.isEmpty()) n += s.getCount();
        }
        return n;
    }

    public boolean hasAnyData() {
        return installedChipCount() > 0 || orderId != DroneOrder.FOLLOW_GUARD.id() || cargoUsedSlots() > 0;
    }

    public List<ItemStack> copyChips() {
        List<ItemStack> out = new ArrayList<>(MAX_CHIPS);
        for (int i = 0; i < MAX_CHIPS; i++) {
            ItemStack s = i < chips.size() ? chips.get(i) : ItemStack.EMPTY;
            out.add(s == null || s.isEmpty() ? ItemStack.EMPTY : s.copy());
        }
        return out;
    }

    public List<ItemStack> copyCargo() {
        List<ItemStack> out = new ArrayList<>(MAX_CARGO_SLOTS);
        for (int i = 0; i < MAX_CARGO_SLOTS; i++) {
            ItemStack s = i < cargo.size() ? cargo.get(i) : ItemStack.EMPTY;
            out.add(s == null || s.isEmpty() ? ItemStack.EMPTY : s.copy());
        }
        return out;
    }

    public DroneOrder order() {
        return DroneOrder.byId(orderId);
    }
}
