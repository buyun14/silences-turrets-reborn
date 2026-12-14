package com.silenceturrets.api;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Core turret factions determining repair materials, upgrade trees, and visual styling.
 */
public enum TurretFaction implements StringRepresentable {
    DRIVING("driving", Items.IRON_INGOT, 25),
    ELECTRIC("electric", Items.IRON_INGOT, 25),
    ACID("acid", Items.COPPER_INGOT, 10),
    NETHER("nether", Items.GOLD_INGOT, 40),
    SUPPORT("support", Items.IRON_INGOT, 25);

    public static final Codec<TurretFaction> CODEC = StringRepresentable.fromEnum(TurretFaction::values);

    private final String serializedName;
    private final Item repairIngot;
    private final int repairValue;

    TurretFaction(String serializedName, Item repairIngot, int repairValue) {
        this.serializedName = serializedName;
        this.repairIngot = repairIngot;
        this.repairValue = repairValue;
    }

    public Item repairIngot() {
        return repairIngot;
    }

    public int repairValue() {
        return repairValue;
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }
}
