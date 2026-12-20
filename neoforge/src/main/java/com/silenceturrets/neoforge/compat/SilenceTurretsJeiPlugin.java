package com.silenceturrets.neoforge.compat;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.data.TurretDefinitions;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Optional JEI 26.3 integration documenting all 6 workstations, Elemental Catalyst Pillars,
 * Support Aura Towers, Inferno / Cryo Inferno mechanics, Redstone pedestals, and Elemental Reactions.
 */
@JeiPlugin
public final class SilenceTurretsJeiPlugin implements IModPlugin {
    private static final Identifier UID = SilenceTurrets.id("jei_plugin");

    @Override
    public Identifier getPluginUid() {
        return UID;
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (ModContent.TACTICAL_TERMINAL_BLOCK != null) {
            registration.addIngredientInfo(ModContent.TACTICAL_TERMINAL_BLOCK.get(),
                    Component.translatable("jei.silence_turrets.tactical_terminal"));
        }
        if (ModContent.ARMORY_LOGISTICS_BLOCK != null) {
            registration.addIngredientInfo(ModContent.ARMORY_LOGISTICS_BLOCK.get(),
                    Component.translatable("jei.silence_turrets.armory_logistics_bench"));
        }
        if (ModContent.SCAVENGER_CHIP != null) {
            registration.addIngredientInfo(ModContent.SCAVENGER_CHIP.get(),
                    Component.translatable("jei.silence_turrets.scavenger_chip"));
        }
        if (ModContent.TURRET_BASE_BLOCK != null) {
            registration.addIngredientInfo(ModContent.TURRET_BASE_BLOCK.get(),
                    Component.translatable("jei.silence_turrets.turret_base"));
        }
        if (ModContent.BLAZE_CATALYST_BLOCK != null) {
            registration.addIngredientInfo(ModContent.BLAZE_CATALYST_BLOCK.get(),
                    Component.translatable("jei.silence_turrets.catalyst_pillars"));
        }
        if (ModContent.SOUL_CATALYST_BLOCK != null) {
            registration.addIngredientInfo(ModContent.SOUL_CATALYST_BLOCK.get(),
                    Component.translatable("jei.silence_turrets.catalyst_pillars"));
        }
        if (ModContent.VOLT_CATALYST_BLOCK != null) {
            registration.addIngredientInfo(ModContent.VOLT_CATALYST_BLOCK.get(),
                    Component.translatable("jei.silence_turrets.catalyst_pillars"));
        }
        if (ModContent.FROST_CATALYST_BLOCK != null) {
            registration.addIngredientInfo(ModContent.FROST_CATALYST_BLOCK.get(),
                    Component.translatable("jei.silence_turrets.catalyst_pillars"));
        }
        if (ModContent.CRYO_PRISM != null) {
            registration.addIngredientInfo(ModContent.CRYO_PRISM.get(),
                    Component.translatable("jei.silence_turrets.cryo_inferno"));
        }
        for (var def : new com.silenceturrets.turret.data.TurretDefinition[] {
                TurretDefinitions.HELLRAISER_LV1, TurretDefinitions.HELLRAISER_LV2,
                TurretDefinitions.HELLRAISER_LV3, TurretDefinitions.HELLRAISER_LV4
        }) {
            var placer = ModContent.TURRET_PLACERS.get(def.id());
            if (placer != null) {
                registration.addIngredientInfo(placer.get(), Component.translatable("jei.silence_turrets.cryo_inferno"));
            }
        }
        var alch = ModContent.TURRET_PLACERS.get(TurretDefinitions.ALCHEMIST_BREW_TOWER.id());
        if (alch != null) {
            registration.addIngredientInfo(alch.get(), Component.translatable("jei.silence_turrets.alchemist_brew"));
        }
        var radar = ModContent.TURRET_PLACERS.get(TurretDefinitions.TACTICAL_RADAR_TOWER.id());
        if (radar != null) {
            registration.addIngredientInfo(radar.get(), Component.translatable("jei.silence_turrets.tactical_radar"));
        }
        var magnet = ModContent.TURRET_PLACERS.get(TurretDefinitions.MAGNETIC_DISARMER.id());
        if (magnet != null) {
            registration.addIngredientInfo(magnet.get(), Component.translatable("jei.silence_turrets.magnetic_disarmer"));
        }
        for (var sup : ModContent.DRONE_ITEMS.values()) {
            registration.addIngredientInfo(sup.get(), Component.translatable("jei.silence_turrets.companion_drones"));
        }
    }
}
