package com.silenceturrets.registry;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.block.CoreUpgradeTableBlock;
import com.silenceturrets.block.MaintenanceStationBlock;
import com.silenceturrets.block.TurretBaseBlock;
import com.silenceturrets.block.entity.TurretBaseBlockEntity;
import com.silenceturrets.menu.TurretMenu;
import com.silenceturrets.turret.data.TurretDefinition;
import com.silenceturrets.turret.data.TurretDefinitions;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import com.silenceturrets.turret.entity.TurretProjectileEntity;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Loader-independent registry handle table populated by NeoForge or Fabric during mod init.
 */
public final class ModContent {
    private ModContent() {
    }

    // Entities
    public static Supplier<EntityType<BaseTurretEntity>> TURRET_ENTITY;
    public static Supplier<EntityType<TurretProjectileEntity>> TURRET_PROJECTILE;

    // Blocks & BlockEntities
    public static Supplier<TurretBaseBlock> TURRET_BASE_BLOCK;
    public static Supplier<CoreUpgradeTableBlock> CORE_UPGRADE_TABLE_BLOCK;
    public static Supplier<MaintenanceStationBlock> MAINTENANCE_STATION_BLOCK;
    public static Supplier<BlockEntityType<TurretBaseBlockEntity>> TURRET_BASE_BE;

    // Menus
    public static Supplier<MenuType<TurretMenu>> TURRET_MENU;

    // Mob Effects
    public static Holder<MobEffect> PARALYSIS;
    public static Holder<MobEffect> ACID_ETCHING;
    public static Holder<MobEffect> HATRED;
    public static Holder<MobEffect> FRAILTY;

    // Turret Placers (mapped by TurretDefinition ID)
    public static final Map<Identifier, Supplier<Item>> TURRET_PLACERS = new LinkedHashMap<>();

    // Cores
    public static Supplier<Item> DRIVING_CORE_1;
    public static Supplier<Item> DRIVING_CORE_2;
    public static Supplier<Item> ACID_CORE_1;
    public static Supplier<Item> NETHER_CORE_1;

    // Modules (Counters + Chips)
    public static Supplier<Item> COUNTER_1;
    public static Supplier<Item> COUNTER_2;
    public static Supplier<Item> POWER_CHIP_1;
    public static Supplier<Item> QUICK_LOADING_1;
    public static Supplier<Item> MULTISHOT_1;
    public static Supplier<Item> BURSTS_1;
    public static Supplier<Item> RUBBER_BAND_1;
    public static Supplier<Item> DRY_ICE_1;
    public static Supplier<Item> EXPLOSIVES_1;
    public static Supplier<Item> ENERGY_SHIELD;

    // Turret Armors
    public static Supplier<Item> BRONZE_ARMOR_1;
    public static Supplier<Item> IRON_ARMOR_1;
    public static Supplier<Item> DIAMOND_ARMOR_1;
    public static Supplier<Item> THORN_ARMOR_1;
    public static Supplier<Item> SLIME_ARMOR_1;
    public static Supplier<Item> NETHERITE_ARMOR_1;

    // Tools
    public static Supplier<Item> GLOVES;
    public static Supplier<Item> WELDING_TORCH;
    public static Supplier<Item> HAMMER;

    // Global Tech Upgrades & Shards
    public static Supplier<Item> TECH_DAMAGE_1;
    public static Supplier<Item> TECH_SPEED_1;
    public static Supplier<Item> TECH_HEALTH_1;
    public static Supplier<Item> TECH_HEAL_1;
    public static Supplier<Item> TECH_RANGE_1;

    public static Supplier<Item> TECH_DAMAGE_SHARD;
    public static Supplier<Item> TECH_SPEED_SHARD;
    public static Supplier<Item> TECH_HEALTH_SHARD;
    public static Supplier<Item> TECH_HEAL_SHARD;
    public static Supplier<Item> TECH_RANGE_SHARD;

    public static Item getPlacerFor(TurretDefinition def) {
        Supplier<Item> supplier = TURRET_PLACERS.get(def.id());
        if (supplier != null) {
            return supplier.get();
        }
        Supplier<Item> fallback = TURRET_PLACERS.get(TurretDefinitions.CANNON_LV1.id());
        if (fallback == null) {
            throw new IllegalStateException("Turret placers not registered for " + SilenceTurrets.MOD_ID);
        }
        return fallback.get();
    }
}
