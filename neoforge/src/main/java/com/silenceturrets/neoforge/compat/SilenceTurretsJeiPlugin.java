package com.silenceturrets.neoforge.compat;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.data.TurretDefinitions;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.constants.VanillaTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;

/**
 * Optional JEI 26.3 integration documenting all 6 workstations, Elemental Catalyst Pillars,
 * Support Aura Towers, Inferno / Cryo Inferno mechanics, Redstone pedestals, and Elemental Reactions.
 */
@JeiPlugin
public final class SilenceTurretsJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID = SilenceTurrets.id("jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (ModContent.CORE_UPGRADE_TABLE_BLOCK != null) {
            registration.addIngredientInfo(new ItemStack(ModContent.CORE_UPGRADE_TABLE_BLOCK.get()), VanillaTypes.ITEM_STACK,
                    Component.translatable("jei.silence_turrets.core_upgrade_table"));
        }
        if (ModContent.MAINTENANCE_STATION_BLOCK != null) {
            registration.addIngredientInfo(new ItemStack(ModContent.MAINTENANCE_STATION_BLOCK.get()), VanillaTypes.ITEM_STACK,
                    Component.translatable("jei.silence_turrets.maintenance_station"));
        }
        if (ModContent.VENDING_MACHINE_BLOCK != null) {
            registration.addIngredientInfo(new ItemStack(ModContent.VENDING_MACHINE_BLOCK.get()), VanillaTypes.ITEM_STACK,
                    Component.translatable("jei.silence_turrets.vending_machine"));
        }
        if (ModContent.VARIETY_STORE_BLOCK != null) {
            registration.addIngredientInfo(new ItemStack(ModContent.VARIETY_STORE_BLOCK.get()), VanillaTypes.ITEM_STACK,
                    Component.translatable("jei.silence_turrets.variety_store"));
        }
        if (ModContent.RESEARCH_TABLE_BLOCK != null) {
            registration.addIngredientInfo(new ItemStack(ModContent.RESEARCH_TABLE_BLOCK.get()), VanillaTypes.ITEM_STACK,
                    Component.translatable("jei.silence_turrets.research_table"));
        }
        if (ModContent.LABORATORY_BLOCK != null) {
            registration.addIngredientInfo(new ItemStack(ModContent.LABORATORY_BLOCK.get()), VanillaTypes.ITEM_STACK,
                    Component.translatable("jei.silence_turrets.laboratory"));
        }
        if (ModContent.TURRET_BASE_BLOCK != null) {
            registration.addIngredientInfo(new ItemStack(ModContent.TURRET_BASE_BLOCK.get()), VanillaTypes.ITEM_STACK,
                    Component.translatable("jei.silence_turrets.turret_base"));
        }
        if (ModContent.BLAZE_CATALYST_BLOCK != null) {
            registration.addIngredientInfo(new ItemStack(ModContent.BLAZE_CATALYST_BLOCK.get()), VanillaTypes.ITEM_STACK,
                    Component.translatable("jei.silence_turrets.catalyst_pillars"));
        }
        if (ModContent.SOUL_CATALYST_BLOCK != null) {
            registration.addIngredientInfo(new ItemStack(ModContent.SOUL_CATALYST_BLOCK.get()), VanillaTypes.ITEM_STACK,
                    Component.translatable("jei.silence_turrets.catalyst_pillars"));
        }
        if (ModContent.VOLT_CATALYST_BLOCK != null) {
            registration.addIngredientInfo(new ItemStack(ModContent.VOLT_CATALYST_BLOCK.get()), VanillaTypes.ITEM_STACK,
                    Component.translatable("jei.silence_turrets.catalyst_pillars"));
        }
        if (ModContent.FROST_CATALYST_BLOCK != null) {
            registration.addIngredientInfo(new ItemStack(ModContent.FROST_CATALYST_BLOCK.get()), VanillaTypes.ITEM_STACK,
                    Component.translatable("jei.silence_turrets.catalyst_pillars"));
        }
        if (ModContent.CRYO_PRISM != null) {
            registration.addIngredientInfo(new ItemStack(ModContent.CRYO_PRISM.get()), VanillaTypes.ITEM_STACK,
                    Component.translatable("jei.silence_turrets.cryo_inferno"));
        }
        for (var def : new com.silenceturrets.turret.data.TurretDefinition[] {
                TurretDefinitions.HELLRAISER_LV1, TurretDefinitions.HELLRAISER_LV2,
                TurretDefinitions.HELLRAISER_LV3, TurretDefinitions.HELLRAISER_LV4
        }) {
            var placer = ModContent.TURRET_PLACERS.get(def.id());
            if (placer != null) {
                registration.addIngredientInfo(new ItemStack(placer.get()), VanillaTypes.ITEM_STACK, Component.translatable("jei.silence_turrets.cryo_inferno"));
            }
        }
        var alch = ModContent.TURRET_PLACERS.get(TurretDefinitions.ALCHEMIST_BREW_TOWER.id());
        if (alch != null) {
            registration.addIngredientInfo(new ItemStack(alch.get()), VanillaTypes.ITEM_STACK, Component.translatable("jei.silence_turrets.alchemist_brew"));
        }
        var radar = ModContent.TURRET_PLACERS.get(TurretDefinitions.TACTICAL_RADAR_TOWER.id());
        if (radar != null) {
            registration.addIngredientInfo(new ItemStack(radar.get()), VanillaTypes.ITEM_STACK, Component.translatable("jei.silence_turrets.tactical_radar"));
        }
    }
}
