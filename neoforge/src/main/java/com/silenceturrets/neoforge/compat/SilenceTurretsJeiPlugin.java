package com.silenceturrets.neoforge.compat;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.registry.ModContent;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Optional JEI 26.3 integration documenting all 6 workstations, core upgrades, and turret tools.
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
        if (ModContent.CORE_UPGRADE_TABLE_BLOCK != null) {
            registration.addIngredientInfo(ModContent.CORE_UPGRADE_TABLE_BLOCK.get(),
                    Component.literal("Right-click with Driving/Acid/Nether Core + ingots & turret kills to upgrade tiers (Lv1 -> Lv4). Right-click empty-handed to view global tech status."));
        }
        if (ModContent.MAINTENANCE_STATION_BLOCK != null) {
            registration.addIngredientInfo(ModContent.MAINTENANCE_STATION_BLOCK.get(),
                    Component.literal("Right-click while holding a damaged Turret Placer to repair it using Iron (Driving/Electric/Support), Copper (Acid), or Gold (Nether) ingots."));
        }
        if (ModContent.VENDING_MACHINE_BLOCK != null) {
            registration.addIngredientInfo(ModContent.VENDING_MACHINE_BLOCK.get(),
                    Component.literal("Deposit Diamonds (6 Coins), Gold (2 Coins), or spare Chips (1 Coin). Spend 4 Coins to dispense a random turret module."));
        }
        if (ModContent.VARIETY_STORE_BLOCK != null) {
            registration.addIngredientInfo(ModContent.VARIETY_STORE_BLOCK.get(),
                    Component.literal("Spend 4x Nether Wart Sauce to purchase Nether & Soul specialty turret modules."));
        }
        if (ModContent.RESEARCH_TABLE_BLOCK != null) {
            registration.addIngredientInfo(ModContent.RESEARCH_TABLE_BLOCK.get(),
                    Component.literal("Salvage spare chips into Precision Components, or spend Flint / Precision Components / Soul / Pile of Materials + turret kills to research Tech Shards."));
        }
        if (ModContent.LABORATORY_BLOCK != null) {
            registration.addIngredientInfo(ModContent.LABORATORY_BLOCK.get(),
                    Component.literal("Hold Iron/Diamond Turret Armor in main hand and Catalyst (2x Diamond, 8x Slimeball, or 1x Netherite Ingot) in offhand to synthesize specialized armor."));
        }
    }
}
