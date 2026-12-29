package com.silenceturrets.neoforge;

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
import com.silenceturrets.neoforge.client.SilenceTurretsNeoForgeClient;
import com.silenceturrets.neoforge.config.NeoForgeTurretConfig;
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
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(SilenceTurrets.MOD_ID)
public final class SilenceTurretsNeoForge {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SilenceTurrets.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SilenceTurrets.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, SilenceTurrets.MOD_ID);
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, SilenceTurrets.MOD_ID);
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, SilenceTurrets.MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, SilenceTurrets.MOD_ID);
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, SilenceTurrets.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SilenceTurrets.MOD_ID);
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, SilenceTurrets.MOD_ID);

    public SilenceTurretsNeoForge(IEventBus modBus, ModContainer modContainer) {
        SilenceTurrets.init();
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.BlockEvent.BreakEvent e) -> {
            if (e.getLevel() instanceof ServerLevel world
                    && !StationBlock.canBreak(world, e.getPos(), e.getState(), e.getPlayer())) e.setCanceled(true);
        });
        modBus.addListener(StationEnergy::register);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post e) ->
                StationNetwork.tick(e.getServer()));
        registerContent();

        modContainer.registerConfig(ModConfig.Type.SERVER, NeoForgeTurretConfig.SPEC);

        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        ENTITIES.register(modBus);
        MOB_EFFECTS.register(modBus);
        MENUS.register(modBus);
        SOUND_EVENTS.register(modBus);
        CREATIVE_TABS.register(modBus);
        DATA_COMPONENTS.register(modBus);

        modBus.addListener(this::onRegisterAttributes);
        modBus.addListener(this::onRegisterPayloads);
        modBus.addListener(this::onConfigLoad);
        modBus.addListener(this::onConfigReload);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent event) -> com.silenceturrets.drone.CompanionDroneManager.clearServer());
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(this::onAddReloadListeners);
        NeoForge.EVENT_BUS.addListener(this::onLevelTickPost);
        NeoForge.EVENT_BUS.addListener(this::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(this::onPlayerLoggedOut);
        NeoForge.EVENT_BUS.addListener(this::onPlayerChangedDimension);
        NeoForge.EVENT_BUS.addListener(this::onLivingDamagePost);
        NeoForge.EVENT_BUS.addListener(this::onLivingDeath);
    }

    private void registerContent() {
        var station = BLOCKS.registerBlock("drone_station", StationBlock::new, BlockBehaviour.Properties.of().strength(4, 8)
                .sound(SoundType.METAL).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));
        ModContent.DRONE_STATION = station;
        ITEMS.register("drone_station", () -> new BlockItem(station.get(), new Item.Properties()));
        ModContent.DIMENSION_RELAY = ITEMS.register("dimension_relay", () -> new Item(new Item.Properties()));

        // Blocks
        DeferredBlock<TurretBaseBlock> turretBase = BLOCKS.registerBlock("turret_base", TurretBaseBlock::new,
                BlockBehaviour.Properties.of().strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion());
        DeferredBlock<TacticalTerminalBlock> tacticalTerminal = BLOCKS.registerBlock("tactical_terminal", TacticalTerminalBlock::new,
                BlockBehaviour.Properties.of().strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().lightLevel(s -> 9));
        DeferredBlock<ArmoryLogisticsBlock> armoryLogistics = BLOCKS.registerBlock("armory_logistics_bench", ArmoryLogisticsBlock::new,
                BlockBehaviour.Properties.of().strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().lightLevel(s -> 7));
        DeferredBlock<TeslaTowerBlock> teslaTower = BLOCKS.registerBlock("tesla_electric_tower", TeslaTowerBlock::new,
                BlockBehaviour.Properties.of().strength(4.0F, 6.0F).sound(SoundType.COPPER).noOcclusion().lightLevel(s -> 8));
        DeferredBlock<TrapCopperBulbBlock> trapBulb = BLOCKS.registerBlock("trap_copper_bulb", TrapCopperBulbBlock::new,
                BlockBehaviour.Properties.of().strength(3.0F, 6.0F).sound(SoundType.COPPER).lightLevel(s -> s.getValue(TrapCopperBulbBlock.LIT) ? 15 : 0));
        DeferredBlock<ProjectileCatalystBlock> blazeCatalyst = BLOCKS.registerBlock("blaze_catalyst",
                p -> new ProjectileCatalystBlock(ProjectileCatalystBlock.Kind.BLAZE, p),
                BlockBehaviour.Properties.of().strength(2.5F, 5.0F).sound(SoundType.WOOD).noOcclusion().lightLevel(s -> 14));
        DeferredBlock<ProjectileCatalystBlock> soulCatalyst = BLOCKS.registerBlock("soul_catalyst",
                p -> new ProjectileCatalystBlock(ProjectileCatalystBlock.Kind.SOUL, p),
                BlockBehaviour.Properties.of().strength(3.0F, 6.0F).sound(SoundType.STONE).noOcclusion().lightLevel(s -> 12));
        DeferredBlock<ProjectileCatalystBlock> voltCatalyst = BLOCKS.registerBlock("volt_catalyst",
                p -> new ProjectileCatalystBlock(ProjectileCatalystBlock.Kind.VOLT, p),
                BlockBehaviour.Properties.of().strength(3.0F, 6.0F).sound(SoundType.COPPER).noOcclusion().lightLevel(s -> 13));
        DeferredBlock<ProjectileCatalystBlock> frostCatalyst = BLOCKS.registerBlock("frost_catalyst",
                p -> new ProjectileCatalystBlock(ProjectileCatalystBlock.Kind.FROST, p),
                BlockBehaviour.Properties.of().strength(2.5F, 5.0F).sound(SoundType.AMETHYST).noOcclusion().lightLevel(s -> 11));
        DeferredBlock<TacticalTrapBlock> landmine = BLOCKS.registerBlock("tactical_landmine",
                p -> new TacticalTrapBlock(TacticalTrapBlock.Kind.LANDMINE, p),
                BlockBehaviour.Properties.of().strength(1.5F, 4.0F).sound(SoundType.METAL).noOcclusion().lightLevel(s -> s.getValue(TacticalTrapBlock.ARMED) ? 6 : 0));
        DeferredBlock<TacticalTrapBlock> springPad = BLOCKS.registerBlock("spring_trap_pad",
                p -> new TacticalTrapBlock(TacticalTrapBlock.Kind.SPRING_PAD, p),
                BlockBehaviour.Properties.of().strength(2.0F, 5.0F).sound(SoundType.METAL).noOcclusion());
        DeferredBlock<DefenseRaidBeaconBlock> raidBeacon = BLOCKS.registerBlock("defense_raid_beacon",
                DefenseRaidBeaconBlock::new,
                BlockBehaviour.Properties.of().strength(3.5F, 12.0F).sound(SoundType.AMETHYST).lightLevel(s -> 13));

        ModContent.TURRET_BASE_BLOCK = turretBase;
        ModContent.TACTICAL_TERMINAL_BLOCK = tacticalTerminal;
        ModContent.ARMORY_LOGISTICS_BLOCK = armoryLogistics;
        ModContent.TESLA_TOWER_BLOCK = teslaTower;
        ModContent.TRAP_COPPER_BULB_BLOCK = trapBulb;
        ModContent.BLAZE_CATALYST_BLOCK = () -> blazeCatalyst.get();
        ModContent.SOUL_CATALYST_BLOCK = () -> soulCatalyst.get();
        ModContent.VOLT_CATALYST_BLOCK = () -> voltCatalyst.get();
        ModContent.FROST_CATALYST_BLOCK = () -> frostCatalyst.get();
        ModContent.TACTICAL_LANDMINE_BLOCK = landmine;
        ModContent.SPRING_TRAP_PAD_BLOCK = springPad;
        ModContent.DEFENSE_RAID_BEACON_BLOCK = raidBeacon;

        ITEMS.register("turret_base", () -> new BlockItem(turretBase.get(), new Item.Properties()));
        ITEMS.register("tactical_terminal", () -> new BlockItem(tacticalTerminal.get(), new Item.Properties()));
        ITEMS.register("armory_logistics_bench", () -> new BlockItem(armoryLogistics.get(), new Item.Properties()));
        ITEMS.register("tesla_electric_tower", () -> new BlockItem(teslaTower.get(), new Item.Properties()));
        ITEMS.register("trap_copper_bulb", () -> new BlockItem(trapBulb.get(), new Item.Properties()));
        ITEMS.registerItem("blaze_catalyst", p -> new CatalystBlockItem(blazeCatalyst.get(), p));
        ITEMS.registerItem("soul_catalyst", p -> new CatalystBlockItem(soulCatalyst.get(), p));
        ITEMS.registerItem("volt_catalyst", p -> new CatalystBlockItem(voltCatalyst.get(), p));
        ITEMS.registerItem("frost_catalyst", p -> new CatalystBlockItem(frostCatalyst.get(), p));
        ITEMS.registerItem("tactical_landmine", p -> new TacticalTrapBlockItem(landmine.get(), p));
        ITEMS.registerItem("spring_trap_pad", p -> new TacticalTrapBlockItem(springPad.get(), p));
        ITEMS.registerItem("defense_raid_beacon", p -> new DefenseRaidBeaconBlockItem(raidBeacon.get(), p));

        // Block Entities
        DeferredHolder<BlockEntityType<?>, BlockEntityType<TurretBaseBlockEntity>> baseBe = BLOCK_ENTITIES.register(
                "turret_base", () -> BlockEntityType.Builder.of(TurretBaseBlockEntity::new, turretBase.get()).build(null));
        DeferredHolder<BlockEntityType<?>, BlockEntityType<TeslaTowerBlockEntity>> teslaBe = BLOCK_ENTITIES.register(
                "tesla_electric_tower", () -> BlockEntityType.Builder.of(TeslaTowerBlockEntity::new, teslaTower.get()).build(null));
        DeferredHolder<BlockEntityType<?>, BlockEntityType<TrapCopperBulbBlockEntity>> trapBe = BLOCK_ENTITIES.register(
                "trap_copper_bulb", () -> BlockEntityType.Builder.of(TrapCopperBulbBlockEntity::new, trapBulb.get()).build(null));
        DeferredHolder<BlockEntityType<?>, BlockEntityType<ArmoryLogisticsBlockEntity>> armoryBe = BLOCK_ENTITIES.register(
                "armory_logistics_bench", () -> BlockEntityType.Builder.of(ArmoryLogisticsBlockEntity::new, armoryLogistics.get()).build(null));
        DeferredHolder<BlockEntityType<?>, BlockEntityType<CatalystFieldBlockEntity>> catalystBe = BLOCK_ENTITIES.register(
                "catalyst_field", () -> BlockEntityType.Builder.of(CatalystFieldBlockEntity::new,
                        blazeCatalyst.get(), soulCatalyst.get(), voltCatalyst.get(), frostCatalyst.get()).build(null));
        ModContent.TURRET_BASE_BE = baseBe;
        ModContent.ARMORY_LOGISTICS_BE = armoryBe;
        ModContent.CATALYST_FIELD_BE = catalystBe;
        ModContent.TESLA_TOWER_BE = teslaBe;
        ModContent.TRAP_COPPER_BULB_BE = trapBe;

        // Entities (3 unified classes replacing 143 MCreator entities!)
        DeferredHolder<EntityType<?>, EntityType<BaseTurretEntity>> turretEntity = ENTITIES.register("turret", () ->
                EntityType.Builder.of(BaseTurretEntity::new, MobCategory.MISC)
                        .sized(0.85F, 1.15F)
                        .clientTrackingRange(64)
                        .updateInterval(2)
                        .build("turret"));
        DeferredHolder<EntityType<?>, EntityType<TurretProjectileEntity>> projEntity = ENTITIES.register("turret_projectile", () ->
                EntityType.Builder.of(TurretProjectileEntity::new, MobCategory.MISC)
                        .sized(0.35F, 0.35F)
                        .clientTrackingRange(64)
                        .updateInterval(1)
                        .build("turret_projectile"));
        DeferredHolder<EntityType<?>, EntityType<FieldOrbEntity>> orbEntity = ENTITIES.register("field_orb", () ->
                EntityType.Builder.of(FieldOrbEntity::new, MobCategory.MISC)
                        .sized(0.8F, 0.8F)
                        .clientTrackingRange(64)
                        .updateInterval(2)
                        .build("field_orb"));
        DeferredHolder<EntityType<?>, EntityType<TurretSubmarineEntity>> subEntity = ENTITIES.register("submarine", () ->
                EntityType.Builder.of(TurretSubmarineEntity::new, MobCategory.MISC)
                        .sized(0.95F, 0.75F)
                        .clientTrackingRange(64)
                        .updateInterval(2)
                        .build("submarine"));
        DeferredHolder<EntityType<?>, EntityType<AmethystCageEntity>> cageEntity = ENTITIES.register("amethyst_cage", () ->
                EntityType.Builder.of(AmethystCageEntity::new, MobCategory.MISC)
                        .sized(0.95F, 1.65F)
                        .clientTrackingRange(64)
                        .updateInterval(2)
                        .build("amethyst_cage"));
        DeferredHolder<EntityType<?>, EntityType<JammerDroneEntity>> jammerEntity = ENTITIES.register("jammer_drone", () ->
                EntityType.Builder.of(JammerDroneEntity::new, MobCategory.MISC)
                        .sized(0.5F, 0.5F)
                        .clientTrackingRange(64)
                        .updateInterval(2)
                        .build("jammer_drone"));
        DeferredHolder<EntityType<?>, EntityType<HijackedSoulEntity>> soulEntity = ENTITIES.register("hijacked_soul", () ->
                EntityType.Builder.of(HijackedSoulEntity::new, MobCategory.MISC)
                        .sized(0.55F, 0.75F)
                        .clientTrackingRange(64)
                        .updateInterval(2)
                        .build("hijacked_soul"));
        DeferredHolder<EntityType<?>, EntityType<ClockworkGuardEntity>> guardEntity = ENTITIES.register("clockwork_guard", () ->
                EntityType.Builder.of(ClockworkGuardEntity::new, MobCategory.MISC)
                        .sized(0.65F, 1.15F)
                        .clientTrackingRange(64)
                        .updateInterval(2)
                        .build("clockwork_guard"));
        DeferredHolder<EntityType<?>, EntityType<SpikePileEntity>> spikeEntity = ENTITIES.register("spike_pile", () ->
                EntityType.Builder.of(SpikePileEntity::new, MobCategory.MISC)
                        .sized(0.75F, 0.35F)
                        .clientTrackingRange(64)
                        .updateInterval(4)
                        .build("spike_pile"));
        DeferredHolder<EntityType<?>, EntityType<RollingLogEntity>> logEntity = ENTITIES.register("rolling_log", () ->
                EntityType.Builder.of(RollingLogEntity::new, MobCategory.MISC)
                        .sized(1.6F, 0.85F)
                        .clientTrackingRange(64)
                        .updateInterval(1)
                        .build("rolling_log"));
        DeferredHolder<EntityType<?>, EntityType<CompanionDroneEntity>> companionDroneEntity = ENTITIES.register("companion_drone", () ->
                EntityType.Builder.of(CompanionDroneEntity::new, MobCategory.MISC)
                        .sized(0.76F, 0.64F)
                        .clientTrackingRange(144)
                        .updateInterval(1)
                        .build("companion_drone"));
        ModContent.TURRET_ENTITY = turretEntity;
        ModContent.TURRET_PROJECTILE = projEntity;
        ModContent.FIELD_ORB_ENTITY = orbEntity;
        ModContent.SUBMARINE_ENTITY = subEntity;
        ModContent.AMETHYST_CAGE_ENTITY = cageEntity;
        ModContent.JAMMER_DRONE_ENTITY = jammerEntity;
        ModContent.HIJACKED_SOUL_ENTITY = soulEntity;
        ModContent.CLOCKWORK_GUARD_ENTITY = guardEntity;
        ModContent.SPIKE_PILE_ENTITY = spikeEntity;
        ModContent.ROLLING_LOG_ENTITY = logEntity;
        ModContent.COMPANION_DRONE_ENTITY = companionDroneEntity;

        // Mob Effects (9 refactored effects)
        ModContent.PARALYSIS = MOB_EFFECTS.register("paralysis", ParalysisMobEffect::new);
        ModContent.ACID_ETCHING = MOB_EFFECTS.register("acid_etching", AcidEtchingMobEffect::new);
        ModContent.HATRED = MOB_EFFECTS.register("hatred", HatredMobEffect::new);
        ModContent.FRAILTY = MOB_EFFECTS.register("frailty", FrailtyMobEffect::new);
        ModContent.STICKY_BOMB = MOB_EFFECTS.register("sticky_bomb", StickyBombMobEffect::new);
        ModContent.SOUL_BURNING = MOB_EFFECTS.register("soul_burning", SoulBurningMobEffect::new);
        ModContent.PLAGUE = MOB_EFFECTS.register("plague", PlagueMobEffect::new);
        ModContent.HYPOTHERMIA = MOB_EFFECTS.register("hypothermia", HypothermiaMobEffect::new);
        ModContent.INCINERATION = MOB_EFFECTS.register("incineration", IncinerationMobEffect::new);
        ModContent.PARASITISM = MOB_EFFECTS.register("parasitism", ParasitismMobEffect::new);

        // Menu & Custom Sounds
        ModContent.TURRET_MENU = MENUS.register("turret_menu", () -> Services.PLATFORM.createExtendedMenuType(TurretMenu::new));
        ModContent.SOUND_PLASMA_RAIL = SOUND_EVENTS.register("plasma_rail",
                () -> SoundEvent.createVariableRangeEvent(SilenceTurrets.id("plasma_rail")));
        ModContent.SOUND_ACID_SPLASH = SOUND_EVENTS.register("acid_splash",
                () -> SoundEvent.createVariableRangeEvent(SilenceTurrets.id("acid_splash")));

        // All 51 Turret Placers auto-registered from TurretDefinitions!
        for (TurretDefinition def : TurretDefinitions.all()) {
            DeferredItem<Item> placer = ITEMS.registerItem(def.id().getPath() + "_placer",
                    props -> new TurretPlacerItem(def, props));
            ModContent.TURRET_PLACERS.put(def.id(), placer);
        }

        // All 8 Phase 1 Portable Companion Drones auto-registered from DroneDefinitions!
        for (DroneDefinition def : DroneDefinitions.all()) {
            DeferredItem<Item> droneItem = ITEMS.registerItem(def.id().getPath(),
                    props -> new CompanionDroneItem(def, props));
            ModContent.DRONE_ITEMS.put(def.id(), droneItem);
        }

        // All 11 Cores
        ModContent.DRIVING_CORE_1 = ITEMS.registerItem("driving_core_1", Item::new);
        ModContent.DRIVING_CORE_2 = ITEMS.registerItem("driving_core_2", Item::new);
        ModContent.DRIVING_CORE_3 = ITEMS.registerItem("driving_core_3",
                p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.drivingCore3Count += 1, false, p));
        ModContent.DRIVING_CORE_4 = ITEMS.registerItem("driving_core_4", Item::new);
        ModContent.ACID_CORE_1 = ITEMS.registerItem("acid_core_1", Item::new);
        ModContent.ACID_CORE_2 = ITEMS.registerItem("acid_core_2", Item::new);
        ModContent.ACID_CORE_3 = ITEMS.registerItem("acid_core_3", Item::new);
        ModContent.NETHER_CORE_1 = ITEMS.registerItem("nether_core_1", Item::new);
        ModContent.NETHER_CORE_2 = ITEMS.registerItem("nether_core_2", Item::new);
        ModContent.NETHER_CORE_3 = ITEMS.registerItem("nether_core_3", Item::new);
        ModContent.NETHER_CORE_4 = ITEMS.registerItem("nether_core_4", Item::new);

        // Economy & Crafting Materials
        ModContent.COIN = ITEMS.registerItem("coin", Item::new);
        ModContent.REPAIR_SUPPLIES = ITEMS.registerItem("repair_supplies", Item::new);
        ModContent.SOUL = ITEMS.registerItem("soul", Item::new);
        ModContent.PILE_OF_MATERIALS = ITEMS.registerItem("pile_of_materials", Item::new);
        ModContent.PRECISION_COMPONENTS_1 = ITEMS.registerItem("precision_components_1", Item::new);
        ModContent.PRECISION_COMPONENTS_2 = ITEMS.registerItem("precision_components_2", Item::new);
        ModContent.REINFORCEMENT_MATERIALS_1 = ITEMS.registerItem("reinforcement_materials_1", Item::new);
        ModContent.NETHER_WART_SAUCE = ITEMS.registerItem("nether_wart_sauce", Item::new);

        // Counters & Chips (22 modules)
        ModContent.COUNTER_1 = ITEMS.registerItem("counter_1", p -> new TurretModuleItem(ITurretModule.SlotKind.COUNTER, b -> b.killMultiplier += 1, false, p));
        ModContent.COUNTER_2 = ITEMS.registerItem("counter_2", p -> new TurretModuleItem(ITurretModule.SlotKind.COUNTER, b -> {
            b.killMultiplier += 2;
            b.techDropMultiplier = Math.max(b.techDropMultiplier, 1.5);
        }, false, p));
        ModContent.POWER_CHIP_1 = ITEMS.registerItem("power_chip_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.additiveDamage += 0.25, false, p));
        ModContent.POWER_CHIP_2 = ITEMS.registerItem("power_chip_2", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.additiveDamage += 0.40, false, p));
        ModContent.QUICK_LOADING_1 = ITEMS.registerItem("quick_loading_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.additiveSpeed += 0.20, false, p));
        ModContent.SPEED_FORCE_1 = ITEMS.registerItem("speed_force_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.multSpeed *= 1.40, false, p));
        ModContent.FURY_CHIP_1 = ITEMS.registerItem("fury_chip_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.additiveDamage += 0.20;
            b.additiveSpeed += 0.20;
            b.bonusKnockback += 1;
        }, false, p));
        ModContent.TACTICAL_CHIP_1 = ITEMS.registerItem("tactical_chip_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.bonusKnockback += 2, false, p));
        ModContent.MULTISHOT_1 = ITEMS.registerItem("multishot_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.multishot = true;
            b.additiveDamage -= 0.30;
        }, false, p));
        ModContent.BURSTS_1 = ITEMS.registerItem("bursts_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.burstShots += 1;
            b.additiveSpeed -= 0.40;
        }, false, p));
        ModContent.STRAFING_1 = ITEMS.registerItem("strafing_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.additiveSpeed += 1.00;
            b.spreadDegrees += 12.0F;
        }, false, p));
        ModContent.RUBBER_BAND_1 = ITEMS.registerItem("rubber_band_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.multDamage *= 1.85;
            b.multSpeed *= 0.70;
            b.bonusKnockback += 1;
        }, false, p));
        ModContent.DRY_ICE_1 = ITEMS.registerItem("dry_ice_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.dryIceLevel = Math.max(b.dryIceLevel, 2), false, p));
        ModContent.EXPLOSIVES_1 = ITEMS.registerItem("explosives_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.explosiveRatio += 0.25, false, p));
        ModContent.ENERGY_SHIELD = ITEMS.registerItem("energy_shield", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.energyShield = true, true, p));
        ModContent.PIERCING_1 = ITEMS.registerItem("piercing_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.additiveDamage += 0.15;
            b.pierce += 2;
        }, false, p));
        ModContent.LIGHTNING_CHAIN_1 = ITEMS.registerItem("lightning_chain_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.lightningChainCount += 1, false, p));
        ModContent.OVERLOAD_1 = ITEMS.registerItem("overload_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.paralysisBonus += 1.0, false, p));
        ModContent.STRONG_ACIDITY_1 = ITEMS.registerItem("strong_acidity_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.acidRampBonus += 0.08;
            b.acidCapBonus += 0.40;
        }, false, p));
        ModContent.PLAGUE_CHIP_1 = ITEMS.registerItem("plague_chip_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.plagueLevel += 1;
            b.additiveDamage -= 0.15;
        }, false, p));
        ModContent.SOUL_CONTAINER_1 = ITEMS.registerItem("soul_container_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.lifesteal += 2.0, false, p));
        ModContent.BLOOD_MAGIC_1 = ITEMS.registerItem("blood_magic_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.additiveDamage += 0.15;
            b.lifesteal += 2.5;
        }, false, p));
        ModContent.LARGE_FIREWORKS_1 = ITEMS.registerItem("large_fireworks_1", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP,
                b -> b.largeFireworksBonus += 2.0, false, p));
        ModContent.LARGE_FIREWORKS_2 = ITEMS.registerItem("large_fireworks_2", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP,
                b -> b.largeFireworksBonus += 3.2, false, p));
        ModContent.CRYO_PRISM = ITEMS.registerItem("cryo_prism", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.cryoInferno = true;
            b.dryIceLevel = Math.max(b.dryIceLevel, 2);
            b.additiveDamage += 0.15;
        }, false, p));
        ModContent.ARCANE_PRISM = ITEMS.registerItem("arcane_prism", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.arcanePrism = true;
            b.additiveDamage += 0.12;
            b.additiveSpeed += 0.15;
        }, false, p));
        ModContent.THERMAL_CORE = ITEMS.registerItem("thermal_core", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.thermalCore = true;
            b.additiveDamage += 0.15;
            b.fireSeconds += 4;
        }, false, p));
        ModContent.SCAVENGER_CHIP = ITEMS.registerItem("scavenger_chip", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.lootSiphon = true;
            b.techDropMultiplier *= 1.15;
        }, false, p));
        ModContent.SWARM_HIVE_CHIP = ITEMS.registerItem("swarm_hive_chip", p -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.swarmHive = true;
            b.additiveSpeed += 0.10;
            b.bonusRange += 1.5;
        }, false, p));

        // Turret Armors
        ModContent.BRONZE_ARMOR_1 = ITEMS.registerItem("bronze_armor_1", p -> new TurretArmorItem(0.20, false, b -> {}, p));
        ModContent.IRON_ARMOR_1 = ITEMS.registerItem("iron_armor_1", p -> new TurretArmorItem(0.32, false, b -> {}, p));
        ModContent.DIAMOND_ARMOR_1 = ITEMS.registerItem("diamond_armor_1", p -> new TurretArmorItem(0.48, false, b -> {}, p));
        ModContent.THORN_ARMOR_1 = ITEMS.registerItem("thorn_armor_1", p -> new TurretArmorItem(0.40, true, b -> b.spikeDamage += 4.0, p));
        ModContent.SLIME_ARMOR_1 = ITEMS.registerItem("slime_armor_1", p -> new TurretArmorItem(0.40, true, b -> b.slimeKnockback += 2, p));
        ModContent.NETHERITE_ARMOR_1 = ITEMS.registerItem("netherite_armor_1", p -> new TurretArmorItem(0.56, true, b -> {
            b.additiveDamage += 0.20;
            b.additiveSpeed += 0.20;
        }, p));

        // Tools & Vehicles
        ModContent.GLOVES = ITEMS.registerItem("gloves", p -> new TurretToolItem(TurretToolItem.Kind.GLOVES, p));
        ModContent.WELDING_TORCH = ITEMS.registerItem("welding_torch", p -> new TurretToolItem(TurretToolItem.Kind.WELDING_TORCH, p));
        ModContent.HAMMER = ITEMS.registerItem("hammer", p -> new TurretToolItem(TurretToolItem.Kind.HAMMER, p));
        ModContent.TARGET_DESIGNATOR = ITEMS.registerItem("target_designator", TargetDesignatorItem::new);
        ModContent.SUBMARINE_PLACER = ITEMS.registerItem("submarine_placer", TurretSubmarinePlacerItem::new);
        ModContent.DRONE_CONTROLLER = ITEMS.registerItem("drone_controller", DroneControllerItem::new);

        // Global Tech Upgrades & Shards
        ModContent.TECH_DAMAGE_1 = ITEMS.registerItem("tech_damage", p -> new TechUpgradeItem(TechUpgradeItem.Stat.DAMAGE, p));
        ModContent.TECH_SPEED_1 = ITEMS.registerItem("tech_speed", p -> new TechUpgradeItem(TechUpgradeItem.Stat.SPEED, p));
        ModContent.TECH_HEALTH_1 = ITEMS.registerItem("tech_health", p -> new TechUpgradeItem(TechUpgradeItem.Stat.HEALTH, p));
        ModContent.TECH_HEAL_1 = ITEMS.registerItem("tech_heal", p -> new TechUpgradeItem(TechUpgradeItem.Stat.HEAL, p));
        ModContent.TECH_RANGE_1 = ITEMS.registerItem("tech_range", p -> new TechUpgradeItem(TechUpgradeItem.Stat.RANGE, p));

        ModContent.TECH_DAMAGE_SHARD = ITEMS.registerItem("tech_damage_shard", Item::new);
        ModContent.TECH_SPEED_SHARD = ITEMS.registerItem("tech_speed_shard", Item::new);
        ModContent.TECH_HEALTH_SHARD = ITEMS.registerItem("tech_health_shard", Item::new);
        ModContent.TECH_HEAL_SHARD = ITEMS.registerItem("tech_heal_shard", Item::new);
        ModContent.TECH_RANGE_SHARD = ITEMS.registerItem("tech_range_shard", Item::new);

        // Data Components
        DeferredHolder<DataComponentType<?>, DataComponentType<TurretLoadoutData>> loadoutHolder =
                DATA_COMPONENTS.register("turret_loadout", () -> DataComponentType.<TurretLoadoutData>builder()
                        .persistent(TurretLoadoutData.CODEC)
                        .networkSynchronized(TurretLoadoutData.STREAM_CODEC)
                        .build());
        ModContent.DATA_TURRET_LOADOUT = loadoutHolder;

        DeferredHolder<DataComponentType<?>, DataComponentType<TurretConfigPreset>> presetHolder =
                DATA_COMPONENTS.register("turret_preset", () -> DataComponentType.<TurretConfigPreset>builder()
                        .persistent(TurretConfigPreset.CODEC)
                        .networkSynchronized(TurretConfigPreset.STREAM_CODEC)
                        .build());
        ModContent.DATA_TURRET_PRESET = presetHolder;
        DeferredHolder<DataComponentType<?>, DataComponentType<DroneLoadoutData>> droneHolder =
                DATA_COMPONENTS.register("drone_loadout", () -> DataComponentType.<DroneLoadoutData>builder()
                        .persistent(DroneLoadoutData.CODEC)
                        .networkSynchronized(DroneLoadoutData.STREAM_CODEC)
                        .build());
        ModContent.DATA_DRONE_LOADOUT = droneHolder;


        // Creative Tab
        CREATIVE_TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.silence_turrets.main"))
                .icon(() -> new ItemStack(ModContent.getPlacerFor(TurretDefinitions.CANNON_LV1)))
                .displayItems((params, output) -> ITEMS.getEntries().forEach(holder -> output.accept(holder.get())))
                .build());
    }

    private void onRegisterAttributes(EntityAttributeCreationEvent event) {
        event.put(ModContent.TURRET_ENTITY.get(), BaseTurretEntity.createAttributes().build());
        event.put(ModContent.SUBMARINE_ENTITY.get(), TurretSubmarineEntity.createAttributes().build());
        event.put(ModContent.AMETHYST_CAGE_ENTITY.get(), AmethystCageEntity.createAttributes().build());
        event.put(ModContent.JAMMER_DRONE_ENTITY.get(), JammerDroneEntity.createAttributes().build());
        event.put(ModContent.CLOCKWORK_GUARD_ENTITY.get(), ClockworkGuardEntity.createAttributes().build());
        event.put(ModContent.COMPANION_DRONE_ENTITY.get(), CompanionDroneEntity.createAttributes().build());
    }

    private void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("2");
        registrar.playToServer(TurretActionPayload.TYPE, TurretActionPayload.STREAM_CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer serverPlayer) {
                ctx.enqueueWork(() -> TurretActionPayload.handleServer(payload, serverPlayer));
            }
        });
        registrar.playToServer(WorkstationActionPayload.TYPE, WorkstationActionPayload.STREAM_CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer serverPlayer) {
                ctx.enqueueWork(() -> WorkstationActionPayload.handleServer(payload, serverPlayer));
            }
        });
        registrar.playToClient(SyncTechPayload.TYPE, SyncTechPayload.STREAM_CODEC, (payload, ctx) ->
                ctx.enqueueWork(() -> SyncTechPayload.handleClient(payload)));
        registrar.playToClient(OpenTerminalPayload.TYPE, OpenTerminalPayload.STREAM_CODEC, (payload, ctx) ->
                ctx.enqueueWork(() -> SilenceTurretsNeoForgeClient.openTerminal(payload.initialTab(), payload.blockPos())));
        registrar.playToServer(DronePilotControlPayload.TYPE, DronePilotControlPayload.STREAM_CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer serverPlayer) {
                ctx.enqueueWork(() -> DronePilotControlPayload.handleServer(payload, serverPlayer));
            }
        });
        registrar.playToServer(SupplyShop.Request.TYPE, SupplyShop.Request.STREAM, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer serverPlayer) {
                ctx.enqueueWork(() -> SupplyShop.handle(payload, serverPlayer));
            }
        });
        registrar.playToServer(DroneFleet.Request.TYPE, DroneFleet.Request.STREAM, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer serverPlayer) {
                ctx.enqueueWork(() -> DroneFleet.handle(payload, serverPlayer));
            }
        });
        registrar.playToServer(DronePilotInputPayload.TYPE, DronePilotInputPayload.STREAM_CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer serverPlayer) {
                ctx.enqueueWork(() -> DronePilotInputPayload.handleServer(payload, serverPlayer));
            }
        });
        registrar.playToClient(DronePilotStatePayload.TYPE, DronePilotStatePayload.STREAM_CODEC, (payload, ctx) -> ctx.enqueueWork(() -> DronePilotStatePayload.handleClient(payload)));
        registrar.playToClient(RemoteScenePayload.TYPE, RemoteScenePayload.STREAM_CODEC, (payload, ctx) -> ctx.enqueueWork(() -> RemoteScenePayload.handleClient(payload)));
        registrar.playToClient(SupplyShop.Page.TYPE, SupplyShop.Page.STREAM, (payload, ctx) -> ctx.enqueueWork(() -> com.silenceturrets.client.WorkstationTerminalScreen.receiveSupply(payload)));
        registrar.playToClient(DroneFleet.Page.TYPE, DroneFleet.Page.STREAM, (payload, ctx) -> ctx.enqueueWork(() -> com.silenceturrets.client.drone.DroneFleetScreen.receive(payload)));
        registrar.playToClient(DroneSonarPulsePayload.TYPE, DroneSonarPulsePayload.STREAM_CODEC, (payload, ctx) -> ctx.enqueueWork(() -> DroneSonarPulsePayload.handleClient(payload)));
    }

    private void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            TurretTechSavedData.syncToPlayer(serverPlayer);
        }
    }

    private void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            CompanionDroneManager.onPlayerLeave(serverPlayer);
        }
    }

    private void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            if (event.getEntity() instanceof ServerPlayer player) {
                DronePilotManager.onPlayerLeaveOrDeath(player);
                ServerLevel source = player.getServer().getLevel(event.getFrom());
                if (source != null) com.silenceturrets.drone.DroneTransit.departing(source, player);
            }
        }
    }

    private void onLivingDamagePost(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            com.silenceturrets.drone.station.Retaliation.hit((ServerLevel) serverPlayer.level(),
                    serverPlayer.getUUID(), event.getSource(), event.getNewDamage());
            DronePilotManager.onPlayerDamaged(serverPlayer, event.getNewDamage());
        }
    }

    private void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            DronePilotManager.onPlayerLeaveOrDeath(serverPlayer);
        }
        if (event.getEntity().level() instanceof ServerLevel serverLevel) {
            CombatKillTracker.onEntityDeath(serverLevel, event.getEntity(), event.getSource(), null);
        }
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        TurretCommands.register(event.getDispatcher());
    }

    private void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new TurretDefinitionReloadListener());
        event.addListener(new com.silenceturrets.supply.SupplyPool.Loader());
    }

    private void onLevelTickPost(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            TempZeroGravity.tickLevel(serverLevel);
            com.silenceturrets.raid.LaserDesignatorTracker.tickLevel(serverLevel);
            com.silenceturrets.raid.DefenseRaidManager.tickLevel(serverLevel);
            DronePilotManager.tickLevel(serverLevel);
            CompanionDroneManager.tickLevel(serverLevel);
            TurretTechSavedData.tickServerSync(serverLevel);
        }
    }

    private void onConfigLoad(ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() == NeoForgeTurretConfig.SPEC) {
            NeoForgeTurretConfig.bake();
        }
    }

    private void onConfigReload(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() == NeoForgeTurretConfig.SPEC) {
            NeoForgeTurretConfig.bake();
        }
    }
}
