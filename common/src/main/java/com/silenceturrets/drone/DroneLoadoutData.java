package com.silenceturrets.drone;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * Lossless DataComponent storing a Companion Drone's up to 2 installed Turret Chips,
 * its tactical order, and (Phase 2) its up to 12-slot onboard cargo bay so deploying
 * or recalling never loses chips, cargo, or configuration!
 */
public record DroneLoadoutData(List<ItemStack> chips, int orderId, List<ItemStack> cargo) {
    public static final int MAX_CHIPS = 2;
    public static final int MAX_CARGO_SLOTS = 12;

    public static final DroneLoadoutData EMPTY =
            new DroneLoadoutData(List.of(), DroneOrder.FOLLOW_GUARD.id(), List.of());

    public static final Codec<DroneLoadoutData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            ItemStack.OPTIONAL_CODEC.listOf().optionalFieldOf("chips", List.of()).forGetter(DroneLoadoutData::chips),
            Codec.INT.optionalFieldOf("order", DroneOrder.FOLLOW_GUARD.id()).forGetter(DroneLoadoutData::orderId),
            ItemStack.OPTIONAL_CODEC.listOf().optionalFieldOf("cargo", List.of()).forGetter(DroneLoadoutData::cargo)
    ).apply(inst, DroneLoadoutData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, DroneLoadoutData> STREAM_CODEC = StreamCodec.composite(
            ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list(MAX_CHIPS)), DroneLoadoutData::chips,
            ByteBufCodecs.VAR_INT, DroneLoadoutData::orderId,
            ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list(MAX_CARGO_SLOTS)), DroneLoadoutData::cargo,
            DroneLoadoutData::new
    );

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
