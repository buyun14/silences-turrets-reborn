package com.silenceturrets.registry;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.block.ArmoryLogisticsBlock;
import com.silenceturrets.block.DefenseRaidBeaconBlock;
import com.silenceturrets.block.TacticalTerminalBlock;
import com.silenceturrets.block.TeslaTowerBlock;
import com.silenceturrets.block.TacticalTrapBlock;
import com.silenceturrets.block.TrapCopperBulbBlock;
import com.silenceturrets.block.TurretBaseBlock;
import com.silenceturrets.block.entity.ArmoryLogisticsBlockEntity;
import com.silenceturrets.block.entity.CatalystFieldBlockEntity;
import com.silenceturrets.block.entity.TeslaTowerBlockEntity;
import com.silenceturrets.block.entity.TrapCopperBulbBlockEntity;
import com.silenceturrets.block.entity.TurretBaseBlockEntity;
import com.silenceturrets.drone.DroneDefinition;
import com.silenceturrets.drone.DroneDefinitions;
import com.silenceturrets.drone.DroneLoadoutData;
import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.item.TurretConfigPreset;
import com.silenceturrets.item.TurretLoadoutData;
import com.silenceturrets.menu.TurretMenu;
import net.minecraft.core.component.DataComponentType;
import com.silenceturrets.turret.data.TurretDefinition;
import com.silenceturrets.turret.data.TurretDefinitions;
import com.silenceturrets.turret.entity.AmethystCageEntity;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import com.silenceturrets.turret.entity.ClockworkGuardEntity;
import com.silenceturrets.turret.entity.FieldOrbEntity;
import com.silenceturrets.turret.entity.HijackedSoulEntity;
import com.silenceturrets.turret.entity.JammerDroneEntity;
import com.silenceturrets.turret.entity.RollingLogEntity;
import com.silenceturrets.turret.entity.SpikePileEntity;
import com.silenceturrets.turret.entity.TurretProjectileEntity;
import com.silenceturrets.turret.entity.TurretSubmarineEntity;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Loader-independent registry handle table populated by NeoForge or Fabric during mod init.
 */
public final class ModContent {
    private ModContent() {
    }

    // Entities (4 unified entities replacing 143 original classes!)
    public static Supplier<EntityType<BaseTurretEntity>> TURRET_ENTITY;
    public static Supplier<EntityType<TurretProjectileEntity>> TURRET_PROJECTILE;
    public static Supplier<EntityType<FieldOrbEntity>> FIELD_ORB_ENTITY;
    public static Supplier<EntityType<TurretSubmarineEntity>> SUBMARINE_ENTITY;
    public static Supplier<EntityType<AmethystCageEntity>> AMETHYST_CAGE_ENTITY;
    public static Supplier<EntityType<JammerDroneEntity>> JAMMER_DRONE_ENTITY;
    public static Supplier<EntityType<HijackedSoulEntity>> HIJACKED_SOUL_ENTITY;
    public static Supplier<EntityType<ClockworkGuardEntity>> CLOCKWORK_GUARD_ENTITY;
    public static Supplier<EntityType<SpikePileEntity>> SPIKE_PILE_ENTITY;
    public static Supplier<EntityType<RollingLogEntity>> ROLLING_LOG_ENTITY;
    public static Supplier<EntityType<CompanionDroneEntity>> COMPANION_DRONE_ENTITY;

    // Blocks & BlockEntities
    public static Supplier<TurretBaseBlock> TURRET_BASE_BLOCK;
    public static Supplier<TacticalTerminalBlock> TACTICAL_TERMINAL_BLOCK;
    public static Supplier<ArmoryLogisticsBlock> ARMORY_LOGISTICS_BLOCK;
    public static Supplier<com.silenceturrets.drone.station.StationBlock> DRONE_STATION;
    public static Supplier<net.minecraft.server.level.TicketType> DRONE_TICKET;
    public static Supplier<Item> DIMENSION_RELAY;
    public static Supplier<Item> REPAIR_SUPPLIES;
    public static Supplier<TeslaTowerBlock> TESLA_TOWER_BLOCK;
    public static Supplier<TrapCopperBulbBlock> TRAP_COPPER_BULB_BLOCK;
    public static Supplier<Block> BLAZE_CATALYST_BLOCK;
    public static Supplier<Block> SOUL_CATALYST_BLOCK;
    public static Supplier<Block> VOLT_CATALYST_BLOCK;
    public static Supplier<Block> FROST_CATALYST_BLOCK;
    public static Supplier<TacticalTrapBlock> TACTICAL_LANDMINE_BLOCK;
    public static Supplier<TacticalTrapBlock> SPRING_TRAP_PAD_BLOCK;
    public static Supplier<DefenseRaidBeaconBlock> DEFENSE_RAID_BEACON_BLOCK;

    public static Supplier<BlockEntityType<TurretBaseBlockEntity>> TURRET_BASE_BE;
    public static Supplier<BlockEntityType<ArmoryLogisticsBlockEntity>> ARMORY_LOGISTICS_BE;
    public static Supplier<BlockEntityType<CatalystFieldBlockEntity>> CATALYST_FIELD_BE;
    public static Supplier<BlockEntityType<TeslaTowerBlockEntity>> TESLA_TOWER_BE;
    public static Supplier<BlockEntityType<TrapCopperBulbBlockEntity>> TRAP_COPPER_BULB_BE;

    // Menus
    public static Supplier<MenuType<TurretMenu>> TURRET_MENU;

    // Data Components (Lossless Loadout + Gloves Config Preset)
    public static Supplier<DataComponentType<TurretLoadoutData>> DATA_TURRET_LOADOUT;
    public static Supplier<DataComponentType<TurretConfigPreset>> DATA_TURRET_PRESET;
    public static Supplier<DataComponentType<DroneLoadoutData>> DATA_DRONE_LOADOUT;

    // Custom Sounds (ported from original mod)
    public static Supplier<SoundEvent> SOUND_PLASMA_RAIL;
    public static Supplier<SoundEvent> SOUND_ACID_SPLASH;

    // Mob Effects (9 refactored effects)
    public static Holder<MobEffect> PARALYSIS;
    public static Holder<MobEffect> ACID_ETCHING;
    public static Holder<MobEffect> HATRED;
    public static Holder<MobEffect> FRAILTY;
    public static Holder<MobEffect> STICKY_BOMB;
    public static Holder<MobEffect> SOUL_BURNING;
    public static Holder<MobEffect> PLAGUE;
    public static Holder<MobEffect> HYPOTHERMIA;
    public static Holder<MobEffect> INCINERATION;
    public static Holder<MobEffect> PARASITISM;

    // Turret Placers (mapped by TurretDefinition ID)
    public static final Map<Identifier, Supplier<Item>> TURRET_PLACERS = new LinkedHashMap<>();
    // Portable Companion Drones (mapped by DroneDefinition ID)
    public static final Map<Identifier, Supplier<Item>> DRONE_ITEMS = new LinkedHashMap<>();

    // All 11 Cores
    public static Supplier<Item> DRIVING_CORE_1;
    public static Supplier<Item> DRIVING_CORE_2;
    public static Supplier<Item> DRIVING_CORE_3;
    public static Supplier<Item> DRIVING_CORE_4;
    public static Supplier<Item> ACID_CORE_1;
    public static Supplier<Item> ACID_CORE_2;
    public static Supplier<Item> ACID_CORE_3;
    public static Supplier<Item> NETHER_CORE_1;
    public static Supplier<Item> NETHER_CORE_2;
    public static Supplier<Item> NETHER_CORE_3;
    public static Supplier<Item> NETHER_CORE_4;

    // Economy & Crafting Materials
    public static Supplier<Item> COIN;
    public static Supplier<Item> SOUL;
    public static Supplier<Item> PILE_OF_MATERIALS;
    public static Supplier<Item> PRECISION_COMPONENTS_1;
    public static Supplier<Item> PRECISION_COMPONENTS_2;
    public static Supplier<Item> REINFORCEMENT_MATERIALS_1;
    public static Supplier<Item> NETHER_WART_SAUCE;

    // Modules (Counters + Chips)
    public static Supplier<Item> COUNTER_1;
    public static Supplier<Item> COUNTER_2;
    public static Supplier<Item> POWER_CHIP_1;
    public static Supplier<Item> POWER_CHIP_2;
    public static Supplier<Item> QUICK_LOADING_1;
    public static Supplier<Item> SPEED_FORCE_1;
    public static Supplier<Item> FURY_CHIP_1;
    public static Supplier<Item> TACTICAL_CHIP_1;
    public static Supplier<Item> MULTISHOT_1;
    public static Supplier<Item> BURSTS_1;
    public static Supplier<Item> STRAFING_1;
    public static Supplier<Item> RUBBER_BAND_1;
    public static Supplier<Item> DRY_ICE_1;
    public static Supplier<Item> EXPLOSIVES_1;
    public static Supplier<Item> ENERGY_SHIELD;
    public static Supplier<Item> PIERCING_1;
    public static Supplier<Item> LIGHTNING_CHAIN_1;
    public static Supplier<Item> OVERLOAD_1;
    public static Supplier<Item> STRONG_ACIDITY_1;
    public static Supplier<Item> PLAGUE_CHIP_1;
    public static Supplier<Item> SOUL_CONTAINER_1;
    public static Supplier<Item> BLOOD_MAGIC_1;
    public static Supplier<Item> LARGE_FIREWORKS_1;
    public static Supplier<Item> SCAVENGER_CHIP;
    public static Supplier<Item> LARGE_FIREWORKS_2;
    public static Supplier<Item> CRYO_PRISM;
    public static Supplier<Item> ARCANE_PRISM;
    public static Supplier<Item> THERMAL_CORE;
    public static Supplier<Item> SWARM_HIVE_CHIP;

    // Turret Armors
    public static Supplier<Item> BRONZE_ARMOR_1;
    public static Supplier<Item> IRON_ARMOR_1;
    public static Supplier<Item> DIAMOND_ARMOR_1;
    public static Supplier<Item> THORN_ARMOR_1;
    public static Supplier<Item> SLIME_ARMOR_1;
    public static Supplier<Item> NETHERITE_ARMOR_1;

    // Tools & Vehicles
    public static Supplier<Item> GLOVES;
    public static Supplier<Item> WELDING_TORCH;
    public static Supplier<Item> HAMMER;
    public static Supplier<Item> TARGET_DESIGNATOR;
    public static Supplier<Item> SUBMARINE_PLACER;
    public static Supplier<Item> DRONE_CONTROLLER;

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

    public static Item getDroneItemFor(DroneDefinition def) {
        Supplier<Item> supplier = DRONE_ITEMS.get(def.id());
        if (supplier != null) {
            return supplier.get();
        }
        Supplier<Item> fallback = DRONE_ITEMS.get(DroneDefinitions.ASSAULT_HUMMINGBIRD.id());
        if (fallback == null) {
            throw new IllegalStateException("Companion drone items not registered for " + SilenceTurrets.MOD_ID);
        }
        return fallback.get();
    }
}
