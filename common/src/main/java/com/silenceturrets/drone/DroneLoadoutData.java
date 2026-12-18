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
 * Lossless DataComponent storing a Companion Drone's up to 2 installed Turret Chips
 * and its tactical order so deploying/recalling never loses chips or configuration!
 */
public record DroneLoadoutData(List<ItemStack> chips, int orderId) {
    public static final int MAX_CHIPS = 2;

    public static final DroneLoadoutData EMPTY = new DroneLoadoutData(List.of(), DroneOrder.FOLLOW_GUARD.id());

    public static final Codec<DroneLoadoutData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            ItemStack.OPTIONAL_CODEC.listOf().optionalFieldOf("chips", List.of()).forGetter(DroneLoadoutData::chips),
            Codec.INT.optionalFieldOf("order", DroneOrder.FOLLOW_GUARD.id()).forGetter(DroneLoadoutData::orderId)
    ).apply(inst, DroneLoadoutData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, DroneLoadoutData> STREAM_CODEC = StreamCodec.composite(
            ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list(MAX_CHIPS)), DroneLoadoutData::chips,
            ByteBufCodecs.VAR_INT, DroneLoadoutData::orderId,
            DroneLoadoutData::new
    );

    public int installedChipCount() {
        int n = 0;
        for (ItemStack s : chips) {
            if (s != null && !s.isEmpty()) n++;
        }
        return n;
    }

    public boolean hasAnyData() {
        return installedChipCount() > 0 || orderId != DroneOrder.FOLLOW_GUARD.id();
    }

    public List<ItemStack> copyChips() {
        List<ItemStack> out = new ArrayList<>(MAX_CHIPS);
        for (int i = 0; i < MAX_CHIPS; i++) {
            ItemStack s = i < chips.size() ? chips.get(i) : ItemStack.EMPTY;
            out.add(s == null || s.isEmpty() ? ItemStack.EMPTY : s.copy());
        }
        return out;
    }

    public DroneOrder order() {
        return DroneOrder.byId(orderId);
    }
}
