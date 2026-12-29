package com.silenceturrets.fabric;

import com.silenceturrets.drone.station.StationBlock;
import com.silenceturrets.drone.station.StationNetwork;
import com.silenceturrets.network.RemoteScenePayload;
import com.silenceturrets.supply.SupplyShop;
import com.silenceturrets.drone.DroneFleet;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.api.ITurretModule;
import com.silenceturrets.block.ArmoryLogisticsBlock;
import com.silenceturrets.block.DefenseRaidBeaconBlock;
import com.silenceturrets.block.ProjectileCatalystBlock;
import com.silenceturrets.block.TacticalTerminalBlock;
import com.silenceturrets.block.TacticalTrapBlock;
import com.silenceturrets.block.TeslaTowerBlock;
import com.silenceturrets.block.TrapCopperBulbBlock;
import com.silenceturrets.block.TurretBaseBlock;
import com.silenceturrets.block.entity.ArmoryLogisticsBlockEntity;
import com.silenceturrets.block.entity.CatalystFieldBlockEntity;
import com.silenceturrets.block.entity.TeslaTowerBlockEntity;
import com.silenceturrets.block.entity.TrapCopperBulbBlockEntity;
import com.silenceturrets.block.entity.TurretBaseBlockEntity;
import com.silenceturrets.command.TurretCommands;
import com.silenceturrets.drone.CompanionDroneManager;
import com.silenceturrets.drone.DroneDefinition;
import com.silenceturrets.drone.DroneDefinitions;
import com.silenceturrets.drone.DroneLoadoutData;
import com.silenceturrets.drone.DronePilotManager;
import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.drone.item.CompanionDroneItem;
import com.silenceturrets.drone.item.DroneControllerItem;
import com.silenceturrets.effect.AcidEtchingMobEffect;
import com.silenceturrets.effect.FrailtyMobEffect;
import com.silenceturrets.effect.HatredMobEffect;
import com.silenceturrets.effect.HypothermiaMobEffect;
import com.silenceturrets.effect.IncinerationMobEffect;
import com.silenceturrets.effect.ParalysisMobEffect;
import com.silenceturrets.effect.ParasitismMobEffect;
import com.silenceturrets.effect.PlagueMobEffect;
import com.silenceturrets.effect.SoulBurningMobEffect;
import com.silenceturrets.effect.StickyBombMobEffect;
import com.silenceturrets.item.CatalystBlockItem;
import com.silenceturrets.item.DefenseRaidBeaconBlockItem;
import com.silenceturrets.item.TacticalTrapBlockItem;
import com.silenceturrets.item.TargetDesignatorItem;
import com.silenceturrets.item.TechUpgradeItem;
import com.silenceturrets.item.TurretArmorItem;
import com.silenceturrets.item.TurretConfigPreset;
import com.silenceturrets.item.TurretLoadoutData;
import com.silenceturrets.item.TurretModuleItem;
import com.silenceturrets.item.TurretPlacerItem;
import com.silenceturrets.item.TurretSubmarinePlacerItem;
import com.silenceturrets.item.TurretToolItem;
import com.silenceturrets.menu.TurretMenu;
import com.silenceturrets.network.DronePilotControlPayload;
import com.silenceturrets.network.DronePilotInputPayload;
import com.silenceturrets.network.DronePilotStatePayload;
import com.silenceturrets.network.DroneSonarPulsePayload;
import com.silenceturrets.network.OpenTerminalPayload;
import com.silenceturrets.network.SyncTechPayload;
import com.silenceturrets.network.TurretActionPayload;
import com.silenceturrets.network.WorkstationActionPayload;
import com.silenceturrets.platform.Services;
import com.silenceturrets.progression.TurretTechSavedData;
import com.silenceturrets.raid.DefenseRaidManager;
import com.silenceturrets.raid.LaserDesignatorTracker;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.combat.CombatKillTracker;
import com.silenceturrets.turret.combat.TempZeroGravity;
import com.silenceturrets.turret.data.TurretDefinition;
import com.silenceturrets.turret.data.TurretDefinitionReloadListener;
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
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Fabric entrypoint wiring 100% of :common gameplay into Fabric API registries, networking,
 * commands, datapack reloads, world ticks, attributes and config.
 */
public final class SilenceTurretsFabric implements ModInitializer {
    private static final List<Item> ALL_ITEMS = new ArrayList<>();

    @Override
    public void onInitialize() {
        SilenceTurrets.init();
        registerContent();
        registerNetworking();
        registerCommands();
        registerReloadListener();
        registerPoolListener();
        registerWorldTick();
        registerAttributes();
        FabricTurretConfig.load();
    }

    // ---------------------------------------------------------------- helpers

    private static <T extends Block> T block(String name, Function<BlockBehaviour.Properties, T> factory,
                                            Function<BlockBehaviour.Properties, BlockBehaviour.Properties> props) {
        T block = factory.apply(props.apply(BlockBehaviour.Properties.of()));
        Registry.register(BuiltInRegistries.BLOCK, SilenceTurrets.id(name), block);
        return block;
    }

    private static Item item(String name, Function<Item.Properties, Item> factory) {
        Item item = factory.apply(new Item.Properties());
        Registry.register(BuiltInRegistries.ITEM, SilenceTurrets.id(name), item);
        ALL_ITEMS.add(item);
        return item;
    }

    private static Item simpleBlockItem(String name, Block block) {
        return item(name, p -> new BlockItem(block, p));
    }

    private static <T extends MobEffect> Holder<MobEffect> effect(String name, T effect) {
        return Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, SilenceTurrets.id(name), effect);
    }

    private static <T extends net.minecraft.world.entity.Entity> EntityType<T> entity(
            String name, EntityType.EntityFactory<T> factory, float width, float height,
            int trackingRange, int updateInterval) {
        EntityType<T> type = EntityType.Builder.of(factory, MobCategory.MISC)
                .sized(width, height)
                .clientTrackingRange(trackingRange)
                .updateInterval(updateInterval)
                .build(name);
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, SilenceTurrets.id(name), type);
    }

    private static Supplier<Item> supplier(Item item) {
        return () -> item;
    }

    // ---------------------------------------------------------------- content

    private void registerContent() {
        StationBlock station = block("drone_station", StationBlock::new, p -> p.strength(4, 8)
                .sound(SoundType.METAL).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));
        ModContent.DRONE_STATION = () -> station;
        simpleBlockItem("drone_station", station);
        ModContent.DIMENSION_RELAY = supplier(item("dimension_relay", Item::new));

        // Blocks (12)
        TurretBaseBlock turretBase = block("turret_base", TurretBaseBlock::new,
                p -> p.strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion());
        TacticalTerminalBlock tacticalTerminal = block("tactical_terminal", TacticalTerminalBlock::new,
                p -> p.strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().lightLevel(s -> 9));
        ArmoryLogisticsBlock armoryLogistics = block("armory_logistics_bench", ArmoryLogisticsBlock::new,
                p -> p.strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().lightLevel(s -> 7));
        TeslaTowerBlock teslaTower = block("tesla_electric_tower", TeslaTowerBlock::new,
                p -> p.strength(4.0F, 6.0F).sound(SoundType.COPPER).noOcclusion().lightLevel(s -> 8));
        TrapCopperBulbBlock trapBulb = block("trap_copper_bulb", TrapCopperBulbBlock::new,
                p -> p.strength(3.0F, 6.0F).sound(SoundType.COPPER)
                        .lightLevel(s -> s.getValue(TrapCopperBulbBlock.LIT) ? 15 : 0));
        ProjectileCatalystBlock blazeCatalyst = block("blaze_catalyst",
                p -> new ProjectileCatalystBlock(ProjectileCatalystBlock.Kind.BLAZE, p),
                p -> p.strength(2.5F, 5.0F).sound(SoundType.WOOD).noOcclusion().lightLevel(s -> 14));
        ProjectileCatalystBlock soulCatalyst = block("soul_catalyst",
                p -> new ProjectileCatalystBlock(ProjectileCatalystBlock.Kind.SOUL, p),
                p -> p.strength(3.0F, 6.0F).sound(SoundType.STONE).noOcclusion().lightLevel(s -> 12));
        ProjectileCatalystBlock voltCatalyst = block("volt_catalyst",
                p -> new ProjectileCatalystBlock(ProjectileCatalystBlock.Kind.VOLT, p),
                p -> p.strength(3.0F, 6.0F).sound(SoundType.COPPER).noOcclusion().lightLevel(s -> 13));
        ProjectileCatalystBlock frostCatalyst = block("frost_catalyst",
                p -> new ProjectileCatalystBlock(ProjectileCatalystBlock.Kind.FROST, p),
                p -> p.strength(2.5F, 5.0F).sound(SoundType.AMETHYST).noOcclusion().lightLevel(s -> 11));
        TacticalTrapBlock landmine = block("tactical_landmine",
                p -> new TacticalTrapBlock(TacticalTrapBlock.Kind.LANDMINE, p),
                p -> p.strength(1.5F, 4.0F).sound(SoundType.METAL).noOcclusion()
                        .lightLevel(s -> s.getValue(TacticalTrapBlock.ARMED) ? 6 : 0));
        TacticalTrapBlock springPad = block("spring_trap_pad",
                p -> new TacticalTrapBlock(TacticalTrapBlock.Kind.SPRING_PAD, p),
                p -> p.strength(2.0F, 5.0F).sound(SoundType.METAL).noOcclusion());
        DefenseRaidBeaconBlock raidBeacon = block("defense_raid_beacon", DefenseRaidBeaconBlock::new,
                p -> p.strength(3.5F, 12.0F).sound(SoundType.AMETHYST).lightLevel(s -> 13));

        ModContent.TURRET_BASE_BLOCK = () -> turretBase;
        ModContent.TACTICAL_TERMINAL_BLOCK = () -> tacticalTerminal;
        ModContent.ARMORY_LOGISTICS_BLOCK = () -> armoryLogistics;
        ModContent.TESLA_TOWER_BLOCK = () -> teslaTower;
        ModContent.TRAP_COPPER_BULB_BLOCK = () -> trapBulb;
        ModContent.BLAZE_CATALYST_BLOCK = () -> blazeCatalyst;
        ModContent.SOUL_CATALYST_BLOCK = () -> soulCatalyst;
        ModContent.VOLT_CATALYST_BLOCK = () -> voltCatalyst;
        ModContent.FROST_CATALYST_BLOCK = () -> frostCatalyst;
        ModContent.TACTICAL_LANDMINE_BLOCK = () -> landmine;
        ModContent.SPRING_TRAP_PAD_BLOCK = () -> springPad;
        ModContent.DEFENSE_RAID_BEACON_BLOCK = () -> raidBeacon;

        // Block Items
        simpleBlockItem("turret_base", turretBase);
        simpleBlockItem("tactical_terminal", tacticalTerminal);
        simpleBlockItem("armory_logistics_bench", armoryLogistics);
        simpleBlockItem("tesla_electric_tower", teslaTower);
        simpleBlockItem("trap_copper_bulb", trapBulb);
        item("blaze_catalyst", p -> new CatalystBlockItem(blazeCatalyst, p));
        item("soul_catalyst", p -> new CatalystBlockItem(soulCatalyst, p));
        item("volt_catalyst", p -> new CatalystBlockItem(voltCatalyst, p));
        item("frost_catalyst", p -> new CatalystBlockItem(frostCatalyst, p));
        item("tactical_landmine", p -> new TacticalTrapBlockItem(landmine, p));
        item("spring_trap_pad", p -> new TacticalTrapBlockItem(springPad, p));
        item("defense_raid_beacon", p -> new DefenseRaidBeaconBlockItem(raidBeacon, p));

        // Block Entities (5)
        BlockEntityType<TurretBaseBlockEntity> baseBe = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                SilenceTurrets.id("turret_base"), BlockEntityType.Builder.of(TurretBaseBlockEntity::new, turretBase).build(null));
        BlockEntityType<TeslaTowerBlockEntity> teslaBe = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                SilenceTurrets.id("tesla_electric_tower"), BlockEntityType.Builder.of(TeslaTowerBlockEntity::new, teslaTower).build(null));
        BlockEntityType<TrapCopperBulbBlockEntity> trapBe = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                SilenceTurrets.id("trap_copper_bulb"), BlockEntityType.Builder.of(TrapCopperBulbBlockEntity::new, trapBulb).build(null));
        BlockEntityType<ArmoryLogisticsBlockEntity> armoryBe = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                SilenceTurrets.id("armory_logistics_bench"), FabricBlockEntityTypeBuilder.create(ArmoryLogisticsBlockEntity::new, armoryLogistics).build());
        BlockEntityType<CatalystFieldBlockEntity> catalystBe = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                SilenceTurrets.id("catalyst_field"), FabricBlockEntityTypeBuilder.create(CatalystFieldBlockEntity::new,
                        blazeCatalyst, soulCatalyst, voltCatalyst, frostCatalyst).build());
        ModContent.TURRET_BASE_BE = () -> baseBe;
        ModContent.ARMORY_LOGISTICS_BE = () -> armoryBe;
        ModContent.CATALYST_FIELD_BE = () -> catalystBe;
        ModContent.TESLA_TOWER_BE = () -> teslaBe;
        ModContent.TRAP_COPPER_BULB_BE = () -> trapBe;

        // Entities (10)
        EntityType<BaseTurretEntity> turretEntity = entity("turret", BaseTurretEntity::new, 0.85F, 1.15F, 64, 2);
        EntityType<TurretProjectileEntity> projEntity = entity("turret_projectile", TurretProjectileEntity::new, 0.35F, 0.35F, 64, 1);
        EntityType<FieldOrbEntity> orbEntity = entity("field_orb", FieldOrbEntity::new, 0.8F, 0.8F, 64, 2);
        EntityType<TurretSubmarineEntity> subEntity = entity("submarine", TurretSubmarineEntity::new, 0.95F, 0.75F, 64, 2);
        EntityType<AmethystCageEntity> cageEntity = entity("amethyst_cage", AmethystCageEntity::new, 0.95F, 1.65F, 64, 2);
        EntityType<JammerDroneEntity> jammerEntity = entity("jammer_drone", JammerDroneEntity::new, 0.5F, 0.5F, 64, 2);
        EntityType<HijackedSoulEntity> soulEntity = entity("hijacked_soul", HijackedSoulEntity::new, 0.55F, 0.75F, 64, 2);
        EntityType<ClockworkGuardEntity> guardEntity = entity("clockwork_guard", ClockworkGuardEntity::new, 0.65F, 1.15F, 64, 2);
        EntityType<SpikePileEntity> spikeEntity = entity("spike_pile", SpikePileEntity::new, 0.75F, 0.35F, 64, 4);
        EntityType<RollingLogEntity> logEntity = entity("rolling_log", RollingLogEntity::new, 1.6F, 0.85F, 64, 1);
        EntityType<CompanionDroneEntity> companionDroneEntity = entity("companion_drone", CompanionDroneEntity::new, 0.76F, 0.64F, 144, 1);
        ModContent.TURRET_ENTITY = () -> turretEntity;
        ModContent.TURRET_PROJECTILE = () -> projEntity;
        ModContent.FIELD_ORB_ENTITY = () -> orbEntity;
        ModContent.SUBMARINE_ENTITY = () -> subEntity;
        ModContent.AMETHYST_CAGE_ENTITY = () -> cageEntity;
        ModContent.JAMMER_DRONE_ENTITY = () -> jammerEntity;
        ModContent.HIJACKED_SOUL_ENTITY = () -> soulEntity;
        ModContent.CLOCKWORK_GUARD_ENTITY = () -> guardEntity;
        ModContent.SPIKE_PILE_ENTITY = () -> spikeEntity;
        ModContent.ROLLING_LOG_ENTITY = () -> logEntity;
        ModContent.COMPANION_DRONE_ENTITY = () -> companionDroneEntity;

        // Mob Effects (10)
        ModContent.PARALYSIS = effect("paralysis", new ParalysisMobEffect());
        ModContent.ACID_ETCHING = effect("acid_etching", new AcidEtchingMobEffect());
        ModContent.HATRED = effect("hatred", new HatredMobEffect());
        ModContent.FRAILTY = effect("frailty", new FrailtyMobEffect());
        ModContent.STICKY_BOMB = effect("sticky_bomb", new StickyBombMobEffect());
        ModContent.SOUL_BURNING = effect("soul_burning", new SoulBurningMobEffect());
        ModContent.PLAGUE = effect("plague", new PlagueMobEffect());
        ModContent.HYPOTHERMIA = effect("hypothermia", new HypothermiaMobEffect());
        ModContent.INCINERATION = effect("incineration", new IncinerationMobEffect());
        ModContent.PARASITISM = effect("parasitism", new ParasitismMobEffect());

        // Menu & Custom Sounds
        MenuType<TurretMenu> turretMenu = Services.PLATFORM.createExtendedMenuType(TurretMenu::new);
        Registry.register(BuiltInRegistries.MENU, SilenceTurrets.id("turret_menu"), turretMenu);
        ModContent.TURRET_MENU = () -> turretMenu;

        SoundEvent plasmaRail = SoundEvent.createVariableRangeEvent(SilenceTurrets.id("plasma_rail"));
        Registry.register(BuiltInRegistries.SOUND_EVENT, SilenceTurrets.id("plasma_rail"), plasmaRail);
        ModContent.SOUND_PLASMA_RAIL = () -> plasmaRail;
        SoundEvent acidSplash = SoundEvent.createVariableRangeEvent(SilenceTurrets.id("acid_splash"));
        Registry.register(BuiltInRegistries.SOUND_EVENT, SilenceTurrets.id("acid_splash"), acidSplash);
        ModContent.SOUND_ACID_SPLASH = () -> acidSplash;

        // All turret placers auto-registered from TurretDefinitions
        for (TurretDefinition def : TurretDefinitions.all()) {
            Item placer = item(def.id().getPath() + "_placer", props -> new TurretPlacerItem(def, props));
            ModContent.TURRET_PLACERS.put(def.id(), supplier(placer));
        }

        // All 8 Phase 1 Portable Companion Drones auto-registered from DroneDefinitions
        for (DroneDefinition def : DroneDefinitions.all()) {
            Item droneItem = item(def.id().getPath(), props -> new CompanionDroneItem(def, props));
            ModContent.DRONE_ITEMS.put(def.id(), supplier(droneItem));
        }

        // All 11 Cores
        ModContent.DRIVING_CORE_1 = supplier(item("driving_core_1", Item::new));
        ModContent.DRIVING_CORE_2 = supplier(item("driving_core_2", Item::new));
        ModContent.DRIVING_CORE_3 = supplier(item("driving_core_3",
                p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.drivingCore3Count += 1, false, p)));
        ModContent.DRIVING_CORE_4 = supplier(item("driving_core_4", Item::new));
        ModContent.ACID_CORE_1 = supplier(item("acid_core_1", Item::new));
        ModContent.ACID_CORE_2 = supplier(item("acid_core_2", Item::new));
        ModContent.ACID_CORE_3 = supplier(item("acid_core_3", Item::new));
        ModContent.NETHER_CORE_1 = supplier(item("nether_core_1", Item::new));
        ModContent.NETHER_CORE_2 = supplier(item("nether_core_2", Item::new));
        ModContent.NETHER_CORE_3 = supplier(item("nether_core_3", Item::new));
        ModContent.NETHER_CORE_4 = supplier(item("nether_core_4", Item::new));

        // Economy & Crafting Materials
        ModContent.COIN = supplier(item("coin", Item::new));
        ModContent.REPAIR_SUPPLIES = supplier(item("repair_supplies", Item::new));
        ModContent.SOUL = supplier(item("soul", Item::new));
        ModContent.PILE_OF_MATERIALS = supplier(item("pile_of_materials", Item::new));
        ModContent.PRECISION_COMPONENTS_1 = supplier(item("precision_components_1", Item::new));
        ModContent.PRECISION_COMPONENTS_2 = supplier(item("precision_components_2", Item::new));
        ModContent.REINFORCEMENT_MATERIALS_1 = supplier(item("reinforcement_materials_1", Item::new));
        ModContent.NETHER_WART_SAUCE = supplier(item("nether_wart_sauce", Item::new));

        // Counters & Chips (29 modules)
        ModContent.COUNTER_1 = supplier(item("counter_1", p -> new TurretModuleItem(ITurretModule.SlotKind.COUNTER, b -> b.killMultiplier += 1, false, p)));
        ModContent.COUNTER_2 = supplier(item("counter_2", p -> new TurretModuleItem(ITurretModule.SlotKind.COUNTER, b -> {
            b.killMultiplier += 2;
            b.techDropMultiplier = Math.max(b.techDropMultiplier, 1.5);
        }, false, p)));
        ModContent.POWER_CHIP_1 = supplier(item("power_chip_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.additiveDamage += 0.25, false, p)));
        ModContent.POWER_CHIP_2 = supplier(item("power_chip_2", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.additiveDamage += 0.40, false, p)));
        ModContent.QUICK_LOADING_1 = supplier(item("quick_loading_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.additiveSpeed += 0.20, false, p)));
        ModContent.SPEED_FORCE_1 = supplier(item("speed_force_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.multSpeed *= 1.40, false, p)));
        ModContent.FURY_CHIP_1 = supplier(item("fury_chip_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.additiveDamage += 0.20;
            b.additiveSpeed += 0.20;
            b.bonusKnockback += 1;
        }, false, p)));
        ModContent.TACTICAL_CHIP_1 = supplier(item("tactical_chip_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.bonusKnockback += 2, false, p)));
        ModContent.MULTISHOT_1 = supplier(item("multishot_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.multishot = true;
            b.additiveDamage -= 0.30;
        }, false, p)));
        ModContent.BURSTS_1 = supplier(item("bursts_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.burstShots += 1;
            b.additiveSpeed -= 0.40;
        }, false, p)));
        ModContent.STRAFING_1 = supplier(item("strafing_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.additiveSpeed += 1.00;
            b.spreadDegrees += 12.0F;
        }, false, p)));
        ModContent.RUBBER_BAND_1 = supplier(item("rubber_band_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.multDamage *= 1.85;
            b.multSpeed *= 0.70;
            b.bonusKnockback += 1;
        }, false, p)));
        ModContent.DRY_ICE_1 = supplier(item("dry_ice_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.dryIceLevel = Math.max(b.dryIceLevel, 2), false, p)));
        ModContent.EXPLOSIVES_1 = supplier(item("explosives_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.explosiveRatio += 0.25, false, p)));
        ModContent.ENERGY_SHIELD = supplier(item("energy_shield", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.energyShield = true, true, p)));
        ModContent.PIERCING_1 = supplier(item("piercing_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.additiveDamage += 0.15;
            b.pierce += 2;
        }, false, p)));
        ModContent.LIGHTNING_CHAIN_1 = supplier(item("lightning_chain_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.lightningChainCount += 1, false, p)));
        ModContent.OVERLOAD_1 = supplier(item("overload_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.paralysisBonus += 1.0, false, p)));
        ModContent.STRONG_ACIDITY_1 = supplier(item("strong_acidity_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.acidRampBonus += 0.08;
            b.acidCapBonus += 0.40;
        }, false, p)));
        ModContent.PLAGUE_CHIP_1 = supplier(item("plague_chip_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.plagueLevel += 1;
            b.additiveDamage -= 0.15;
        }, false, p)));
        ModContent.SOUL_CONTAINER_1 = supplier(item("soul_container_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.lifesteal += 2.0, false, p)));
        ModContent.BLOOD_MAGIC_1 = supplier(item("blood_magic_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.additiveDamage += 0.15;
            b.lifesteal += 2.5;
        }, false, p)));
        ModContent.LARGE_FIREWORKS_1 = supplier(item("large_fireworks_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.largeFireworksBonus += 2.0, false, p)));
        ModContent.LARGE_FIREWORKS_2 = supplier(item("large_fireworks_2", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.largeFireworksBonus += 3.2, false, p)));
        ModContent.CRYO_PRISM = supplier(item("cryo_prism", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.cryoInferno = true;
            b.dryIceLevel = Math.max(b.dryIceLevel, 2);
            b.additiveDamage += 0.15;
        }, false, p)));
        ModContent.ARCANE_PRISM = supplier(item("arcane_prism", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.arcanePrism = true;
            b.additiveDamage += 0.12;
            b.additiveSpeed += 0.15;
        }, false, p)));
        ModContent.THERMAL_CORE = supplier(item("thermal_core", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.thermalCore = true;
            b.additiveDamage += 0.15;
            b.fireSeconds += 4;
        }, false, p)));
        ModContent.SCAVENGER_CHIP = supplier(item("scavenger_chip", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.lootSiphon = true;
            b.techDropMultiplier *= 1.15;
        }, false, p)));
        ModContent.SWARM_HIVE_CHIP = supplier(item("swarm_hive_chip", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.swarmHive = true;
            b.additiveSpeed += 0.10;
            b.bonusRange += 1.5;
        }, false, p)));

        // Turret Armors (6)
        ModContent.BRONZE_ARMOR_1 = supplier(item("bronze_armor_1", p -> new TurretArmorItem(0.20, false, b -> {}, p)));
        ModContent.IRON_ARMOR_1 = supplier(item("iron_armor_1", p -> new TurretArmorItem(0.32, false, b -> {}, p)));
        ModContent.DIAMOND_ARMOR_1 = supplier(item("diamond_armor_1", p -> new TurretArmorItem(0.48, false, b -> {}, p)));
        ModContent.THORN_ARMOR_1 = supplier(item("thorn_armor_1", p -> new TurretArmorItem(0.40, true, b -> b.spikeDamage += 4.0, p)));
        ModContent.SLIME_ARMOR_1 = supplier(item("slime_armor_1", p -> new TurretArmorItem(0.40, true, b -> b.slimeKnockback += 2, p)));
        ModContent.NETHERITE_ARMOR_1 = supplier(item("netherite_armor_1", p -> new TurretArmorItem(0.56, true, b -> {
            b.additiveDamage += 0.20;
            b.additiveSpeed += 0.20;
        }, p)));

        // Tools & Vehicles
        ModContent.GLOVES = supplier(item("gloves", p -> new TurretToolItem(TurretToolItem.Kind.GLOVES, p)));
        ModContent.WELDING_TORCH = supplier(item("welding_torch", p -> new TurretToolItem(TurretToolItem.Kind.WELDING_TORCH, p)));
        ModContent.HAMMER = supplier(item("hammer", p -> new TurretToolItem(TurretToolItem.Kind.HAMMER, p)));
        ModContent.TARGET_DESIGNATOR = supplier(item("target_designator", TargetDesignatorItem::new));
        ModContent.SUBMARINE_PLACER = supplier(item("submarine_placer", TurretSubmarinePlacerItem::new));
        ModContent.DRONE_CONTROLLER = supplier(item("drone_controller", DroneControllerItem::new));

        // Global Tech Upgrades & Shards
        ModContent.TECH_DAMAGE_1 = supplier(item("tech_damage", p -> new TechUpgradeItem(TechUpgradeItem.Stat.DAMAGE, p)));
        ModContent.TECH_SPEED_1 = supplier(item("tech_speed", p -> new TechUpgradeItem(TechUpgradeItem.Stat.SPEED, p)));
        ModContent.TECH_HEALTH_1 = supplier(item("tech_health", p -> new TechUpgradeItem(TechUpgradeItem.Stat.HEALTH, p)));
        ModContent.TECH_HEAL_1 = supplier(item("tech_heal", p -> new TechUpgradeItem(TechUpgradeItem.Stat.HEAL, p)));
        ModContent.TECH_RANGE_1 = supplier(item("tech_range", p -> new TechUpgradeItem(TechUpgradeItem.Stat.RANGE, p)));

        ModContent.TECH_DAMAGE_SHARD = supplier(item("tech_damage_shard", Item::new));
        ModContent.TECH_SPEED_SHARD = supplier(item("tech_speed_shard", Item::new));
        ModContent.TECH_HEALTH_SHARD = supplier(item("tech_health_shard", Item::new));
        ModContent.TECH_HEAL_SHARD = supplier(item("tech_heal_shard", Item::new));
        ModContent.TECH_RANGE_SHARD = supplier(item("tech_range_shard", Item::new));

        // Data Components
        DataComponentType<TurretLoadoutData> loadoutType = Registry.register(
                BuiltInRegistries.DATA_COMPONENT_TYPE,
                SilenceTurrets.id("turret_loadout"),
                DataComponentType.<TurretLoadoutData>builder()
                        .persistent(TurretLoadoutData.CODEC)
                        .networkSynchronized(TurretLoadoutData.STREAM_CODEC)
                        .build()
        );
        ModContent.DATA_TURRET_LOADOUT = () -> loadoutType;

        DataComponentType<TurretConfigPreset> presetType = Registry.register(
                BuiltInRegistries.DATA_COMPONENT_TYPE,
                SilenceTurrets.id("turret_preset"),
                DataComponentType.<TurretConfigPreset>builder()
                        .persistent(TurretConfigPreset.CODEC)
                        .networkSynchronized(TurretConfigPreset.STREAM_CODEC)
                        .build()
        );
        ModContent.DATA_TURRET_PRESET = () -> presetType;

        DataComponentType<DroneLoadoutData> droneLoadoutType = Registry.register(
                BuiltInRegistries.DATA_COMPONENT_TYPE,
                SilenceTurrets.id("drone_loadout"),
                DataComponentType.<DroneLoadoutData>builder()
                        .persistent(DroneLoadoutData.CODEC)
                        .networkSynchronized(DroneLoadoutData.STREAM_CODEC)
                        .build()
        );
        ModContent.DATA_DRONE_LOADOUT = () -> droneLoadoutType;

        // Creative Tab
        CreativeModeTab tab = FabricItemGroup.builder()
                .title(Component.translatable("itemGroup.silence_turrets.main"))
                .icon(() -> new ItemStack(ModContent.getPlacerFor(TurretDefinitions.CANNON_LV1)))
                .displayItems((params, output) -> ALL_ITEMS.forEach(output::accept))
                .build();
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, SilenceTurrets.id("main"), tab);
    }

    // ---------------------------------------------------------------- wiring

    private void registerNetworking() {
        PayloadTypeRegistry.playC2S().register(TurretActionPayload.TYPE, TurretActionPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(WorkstationActionPayload.TYPE, WorkstationActionPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(DronePilotControlPayload.TYPE, DronePilotControlPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(SupplyShop.Request.TYPE, SupplyShop.Request.STREAM);
        PayloadTypeRegistry.playC2S().register(DroneFleet.Request.TYPE, DroneFleet.Request.STREAM);
        PayloadTypeRegistry.playC2S().register(DronePilotInputPayload.TYPE, DronePilotInputPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(SyncTechPayload.TYPE, SyncTechPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(OpenTerminalPayload.TYPE, OpenTerminalPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(DronePilotStatePayload.TYPE, DronePilotStatePayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(RemoteScenePayload.TYPE, RemoteScenePayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(SupplyShop.Page.TYPE, SupplyShop.Page.STREAM);
        PayloadTypeRegistry.playS2C().register(DroneFleet.Page.TYPE, DroneFleet.Page.STREAM);
        PayloadTypeRegistry.playS2C().register(DroneSonarPulsePayload.TYPE, DroneSonarPulsePayload.STREAM_CODEC);

        ServerPlayNetworking.registerGlobalReceiver(TurretActionPayload.TYPE, (payload, context) ->
                context.server().execute(() -> TurretActionPayload.handleServer(payload, context.player())));
        ServerPlayNetworking.registerGlobalReceiver(WorkstationActionPayload.TYPE, (payload, context) ->
                context.server().execute(() -> WorkstationActionPayload.handleServer(payload, context.player())));
        ServerPlayNetworking.registerGlobalReceiver(DronePilotControlPayload.TYPE, (payload, context) ->
                context.server().execute(() -> DronePilotControlPayload.handleServer(payload, context.player())));
        ServerPlayNetworking.registerGlobalReceiver(SupplyShop.Request.TYPE, (payload, context) ->
                context.server().execute(() -> SupplyShop.handle(payload, context.player())));
        ServerPlayNetworking.registerGlobalReceiver(DroneFleet.Request.TYPE, (payload, context) ->
                context.server().execute(() -> DroneFleet.handle(payload, context.player())));
        ServerPlayNetworking.registerGlobalReceiver(DronePilotInputPayload.TYPE, (payload, context) ->
                context.server().execute(() -> DronePilotInputPayload.handleServer(payload, context.player())));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                TurretTechSavedData.syncToPlayer(handler.player));
        ServerTickEvents.END_SERVER_TICK.register(StationNetwork::tick);
        net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.register(
                (world, player, pos, state, be) -> StationBlock.canBreak(world, pos, state, player));
        net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register(
                (player, source, target) -> {
                    DronePilotManager.onPlayerLeaveOrDeath(player);
                    com.silenceturrets.drone.DroneTransit.departing(source, player);
                });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                CompanionDroneManager.onPlayerLeave(handler.player));
    }

    private void registerCommands() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                TurretCommands.register(dispatcher));
    }

    private void registerReloadListener() {
        TurretDefinitionReloadListener delegate = new TurretDefinitionReloadListener();
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new IdentifiableResourceReloadListener() {
            @Override
            public ResourceLocation getFabricId() {
                return SilenceTurrets.id("turret_definitions");
            }

            @Override
            public CompletableFuture<Void> reload(PreparableReloadListener.PreparationBarrier barrier,
                                                  ResourceManager manager, ProfilerFiller prepProfiler,
                                                  ProfilerFiller reloadProfiler, Executor background,
                                                  Executor game) {
                return delegate.reload(barrier, manager, prepProfiler, reloadProfiler, background, game);
            }
        });
    }

    private void registerPoolListener() {
        com.silenceturrets.supply.SupplyPool.Loader delegate = new com.silenceturrets.supply.SupplyPool.Loader();
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new IdentifiableResourceReloadListener() {
            @Override
            public ResourceLocation getFabricId() {
                return SilenceTurrets.id("supply_pools");
            }

            @Override
            public CompletableFuture<Void> reload(PreparableReloadListener.PreparationBarrier barrier,
                                                  ResourceManager manager, ProfilerFiller prepProfiler,
                                                  ProfilerFiller reloadProfiler, Executor background,
                                                  Executor game) {
                return delegate.reload(barrier, manager, prepProfiler, reloadProfiler, background, game);
            }
        });
    }

    private void registerWorldTick() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> com.silenceturrets.drone.CompanionDroneManager.clearServer());
        ServerTickEvents.END_WORLD_TICK.register(serverLevel -> {
            TempZeroGravity.tickLevel(serverLevel);
            LaserDesignatorTracker.tickLevel(serverLevel);
            DefenseRaidManager.tickLevel(serverLevel);
            DronePilotManager.tickLevel(serverLevel);
            CompanionDroneManager.tickLevel(serverLevel);
            TurretTechSavedData.tickServerSync(serverLevel);
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamageTaken, damageTaken, blocked) -> {
            if (entity instanceof ServerPlayer serverPlayer && damageTaken > 0.0F) {
                com.silenceturrets.drone.station.Retaliation.hit((ServerLevel) serverPlayer.level(),
                        serverPlayer.getUUID(), source, damageTaken);
                DronePilotManager.onPlayerDamaged(serverPlayer, damageTaken);
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (entity instanceof ServerPlayer serverPlayer) {
                DronePilotManager.onPlayerLeaveOrDeath(serverPlayer);
            }
            if (entity.level() instanceof ServerLevel serverLevel) {
                CombatKillTracker.onEntityDeath(serverLevel, entity, damageSource, null);
            }
        });
    }

    private void registerAttributes() {
        FabricDefaultAttributeRegistry.register(ModContent.TURRET_ENTITY.get(), BaseTurretEntity.createAttributes().build());
        FabricDefaultAttributeRegistry.register(ModContent.SUBMARINE_ENTITY.get(), TurretSubmarineEntity.createAttributes().build());
        FabricDefaultAttributeRegistry.register(ModContent.AMETHYST_CAGE_ENTITY.get(), AmethystCageEntity.createAttributes().build());
        FabricDefaultAttributeRegistry.register(ModContent.JAMMER_DRONE_ENTITY.get(), JammerDroneEntity.createAttributes().build());
        FabricDefaultAttributeRegistry.register(ModContent.CLOCKWORK_GUARD_ENTITY.get(), ClockworkGuardEntity.createAttributes().build());
        FabricDefaultAttributeRegistry.register(ModContent.COMPANION_DRONE_ENTITY.get(), CompanionDroneEntity.createAttributes().build());
    }

}
