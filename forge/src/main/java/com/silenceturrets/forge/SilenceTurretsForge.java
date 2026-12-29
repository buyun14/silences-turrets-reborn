package com.silenceturrets.forge;

import com.silenceturrets.drone.station.StationBlock;
import com.silenceturrets.drone.station.StationNetwork;
import com.silenceturrets.network.RemoteScenePayload;
import com.silenceturrets.supply.SupplyShop;
import com.silenceturrets.drone.DroneFleet;
import com.silenceturrets.forge.client.SilenceTurretsForgeClient;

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
import com.silenceturrets.item.TurretModuleItem;
import com.silenceturrets.item.TurretPlacerItem;
import com.silenceturrets.item.TurretSubmarinePlacerItem;
import com.silenceturrets.item.TurretToolItem;
import com.silenceturrets.menu.TurretMenu;
import com.silenceturrets.forge.config.ForgeTurretConfig;
import com.silenceturrets.network.OpenTerminalPayload;
import com.silenceturrets.network.SyncTechPayload;
import com.silenceturrets.network.*;
import com.silenceturrets.drone.*;
import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.drone.item.*;
import com.silenceturrets.turret.combat.CombatKillTracker;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import com.silenceturrets.network.WorkstationActionPayload;
import com.silenceturrets.progression.TurretTechSavedData;
import net.minecraftforge.event.entity.player.PlayerEvent;
import com.silenceturrets.platform.Services;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.raid.DefenseRaidManager;
import com.silenceturrets.raid.LaserDesignatorTracker;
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
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.api.distmarker.Dist;

@Mod(SilenceTurrets.MOD_ID)
public final class SilenceTurretsForge {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, SilenceTurrets.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, SilenceTurrets.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, SilenceTurrets.MOD_ID);
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, SilenceTurrets.MOD_ID);
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, SilenceTurrets.MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, SilenceTurrets.MOD_ID);
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, SilenceTurrets.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SilenceTurrets.MOD_ID);

    public static final SimpleChannel NETWORK = NetworkRegistry.newSimpleChannel(
            SilenceTurrets.id("main"), () -> "2", "2"::equals, "2"::equals);

    public SilenceTurretsForge() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        SilenceTurrets.init();
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.level.BlockEvent.BreakEvent e) -> {
            if (e.getLevel() instanceof ServerLevel world
                    && !StationBlock.canBreak(world, e.getPos(), e.getState(), e.getPlayer())) e.setCanceled(true);
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.ServerTickEvent event) -> {
            if (event.phase == net.minecraftforge.event.TickEvent.Phase.END) StationNetwork.tick(event.getServer());
        });
        registerContent();

        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, ForgeTurretConfig.SPEC);

        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        ENTITIES.register(modBus);
        MOB_EFFECTS.register(modBus);
        MENUS.register(modBus);
        SOUND_EVENTS.register(modBus);
        CREATIVE_TABS.register(modBus);

        modBus.addListener(this::onRegisterAttributes);
        modBus.addListener(this::onConfigLoad);
        modBus.addListener(this::onConfigReload);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.server.ServerStoppedEvent event) -> com.silenceturrets.drone.CompanionDroneManager.clearServer());
        MinecraftForge.EVENT_BUS.addListener(this::onRegisterCommands);
        MinecraftForge.EVENT_BUS.addListener(this::onAddReloadListeners);
        NETWORK.messageBuilder(DronePilotControlPayload.class, 4, net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER)
                .encoder(DronePilotControlPayload::encode).decoder(DronePilotControlPayload::decode)
                .consumerMainThread((msg, ctx) -> DronePilotControlPayload.handleServer(msg, ctx.get().getSender())).add();
        NETWORK.messageBuilder(SupplyShop.Request.class, 10, net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER)
                .encoder(SupplyShop.Request::encode).decoder(SupplyShop.Request::decode)
                .consumerMainThread((msg, ctx) -> SupplyShop.handle(msg, ctx.get().getSender())).add();
        NETWORK.messageBuilder(DroneFleet.Request.class, 8, net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER)
                .encoder(DroneFleet.Request::encode).decoder(DroneFleet.Request::decode)
                .consumerMainThread((msg, ctx) -> DroneFleet.handle(msg, ctx.get().getSender())).add();
        NETWORK.messageBuilder(DronePilotInputPayload.class, 5, net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER)
                .encoder(DronePilotInputPayload::encode).decoder(DronePilotInputPayload::decode)
                .consumerMainThread((msg, ctx) -> DronePilotInputPayload.handleServer(msg, ctx.get().getSender())).add();
        NETWORK.messageBuilder(DronePilotStatePayload.class, 6, net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DronePilotStatePayload::encode).decoder(DronePilotStatePayload::decode)
                .consumerMainThread((msg, ctx) -> DronePilotStatePayload.handleClient(msg)).add();

        NETWORK.messageBuilder(RemoteScenePayload.class, 12, net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT)
                .encoder(RemoteScenePayload::encode).decoder(RemoteScenePayload::decode)
                .consumerMainThread((msg, ctx) -> RemoteScenePayload.handleClient(msg)).add();
        NETWORK.messageBuilder(SupplyShop.Page.class, 11, net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SupplyShop.Page::encode).decoder(SupplyShop.Page::decode)
                .consumerMainThread((msg, ctx) -> com.silenceturrets.client.WorkstationTerminalScreen.receiveSupply(msg)).add();
        NETWORK.messageBuilder(DroneFleet.Page.class, 9, net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DroneFleet.Page::encode).decoder(DroneFleet.Page::decode)
                .consumerMainThread((msg, ctx) -> com.silenceturrets.client.drone.DroneFleetScreen.receive(msg)).add();
        NETWORK.messageBuilder(DroneSonarPulsePayload.class, 7, net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DroneSonarPulsePayload::encode).decoder(DroneSonarPulsePayload::decode)
                .consumerMainThread((msg, ctx) -> DroneSonarPulsePayload.handleClient(msg)).add();
        NETWORK.messageBuilder(TurretActionPayload.class, 0)
                .encoder(TurretActionPayload::encode)
                .decoder(TurretActionPayload::decode)
                .consumerMainThread((msg, ctx) -> {
                    ctx.get().enqueueWork(() -> TurretActionPayload.handleServer(msg, ctx.get().getSender()));
                    ctx.get().setPacketHandled(true);
                })
                .add();
        NETWORK.messageBuilder(WorkstationActionPayload.class, 1)
                .encoder(WorkstationActionPayload::encode)
                .decoder(WorkstationActionPayload::decode)
                .consumerMainThread((msg, ctx) -> {
                    ctx.get().enqueueWork(() -> WorkstationActionPayload.handleServer(msg, ctx.get().getSender()));
                    ctx.get().setPacketHandled(true);
                })
                .add();
        NETWORK.messageBuilder(SyncTechPayload.class, 2)
                .encoder(SyncTechPayload::encode)
                .decoder(SyncTechPayload::decode)
                .consumerMainThread((msg, ctx) -> {
                    ctx.get().enqueueWork(() -> SyncTechPayload.handleClient(msg));
                    ctx.get().setPacketHandled(true);
                })
                .add();
        NETWORK.messageBuilder(OpenTerminalPayload.class, 3)
                .encoder(OpenTerminalPayload::encode)
                .decoder(OpenTerminalPayload::decode)
                .consumerMainThread((msg, ctx) -> {
                    ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> SilenceTurretsForgeClient.openTerminal(msg.initialTab(), msg.blockPos())));
                    ctx.get().setPacketHandled(true);
                })
                .add();
        MinecraftForge.EVENT_BUS.addListener((LivingDamageEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                com.silenceturrets.drone.station.Retaliation.hit((ServerLevel) player.level(),
                        player.getUUID(), event.getSource(), event.getAmount());
                DronePilotManager.onPlayerDamaged(player, event.getAmount());
            }
        });
        MinecraftForge.EVENT_BUS.addListener((LivingDeathEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) DronePilotManager.onPlayerLeaveOrDeath(player);
            if (event.getEntity().level() instanceof ServerLevel level)
                CombatKillTracker.onEntityDeath(level, event.getEntity(), event.getSource(), null);
        });
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) CompanionDroneManager.onPlayerLeave(player);
        });
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                DronePilotManager.onPlayerLeaveOrDeath(player);
                ServerLevel source = player.getServer().getLevel(event.getFrom());
                if (source != null) com.silenceturrets.drone.DroneTransit.departing(source, player);
            }
        });
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerLoggedIn);
        MinecraftForge.EVENT_BUS.addListener(this::onLevelTickPost);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> SilenceTurretsForgeClient.register(modBus));
    }

    private void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            TurretTechSavedData.syncToPlayer(serverPlayer);
        }
    }

    private void registerContent() {
        RegistryObject<StationBlock> station = BLOCKS.register("drone_station", () -> new EnergyStationBlock(BlockBehaviour.Properties.of().strength(4, 8)
                .sound(SoundType.METAL).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
        ModContent.DRONE_STATION = station;
        EnergyStationBlock.type = BLOCK_ENTITIES.register("drone_station", () ->
                BlockEntityType.Builder.of(EnergyStationBlock.Port::new, station.get()).build(null));
        ITEMS.register("drone_station", () -> new BlockItem(station.get(), new Item.Properties()));
        ModContent.DIMENSION_RELAY = ITEMS.register("dimension_relay", () -> new Item(new Item.Properties()));

        // Blocks
        RegistryObject<TurretBaseBlock> turretBase = BLOCKS.register("turret_base", () -> new TurretBaseBlock(BlockBehaviour.Properties.of().strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion()));
        RegistryObject<TacticalTerminalBlock> tacticalTerminal = BLOCKS.register("tactical_terminal", () -> new TacticalTerminalBlock(BlockBehaviour.Properties.of().strength(3.5F, 6.0F).sound(SoundType.METAL).lightLevel(s -> 9)));
        RegistryObject<ArmoryLogisticsBlock> armoryLogistics = BLOCKS.register("armory_logistics_bench", () -> new ArmoryLogisticsBlock(BlockBehaviour.Properties.of().strength(3.5F, 6.0F).sound(SoundType.METAL).lightLevel(s -> 7)));
        RegistryObject<TeslaTowerBlock> teslaTower = BLOCKS.register("tesla_electric_tower", () -> new TeslaTowerBlock(BlockBehaviour.Properties.of().strength(4.0F, 6.0F).sound(SoundType.COPPER).noOcclusion().lightLevel(s -> 8)));
        RegistryObject<TrapCopperBulbBlock> trapBulb = BLOCKS.register("trap_copper_bulb", () -> new TrapCopperBulbBlock(BlockBehaviour.Properties.of().strength(3.0F, 6.0F).sound(SoundType.COPPER).lightLevel(s -> s.getValue(TrapCopperBulbBlock.LIT) ? 15 : 0)));
        RegistryObject<ProjectileCatalystBlock> blazeCatalyst = BLOCKS.register("blaze_catalyst", () -> new ProjectileCatalystBlock(ProjectileCatalystBlock.Kind.BLAZE, BlockBehaviour.Properties.of().strength(2.5F, 5.0F).sound(SoundType.WOOD).noOcclusion().lightLevel(s -> 14)));
        RegistryObject<ProjectileCatalystBlock> soulCatalyst = BLOCKS.register("soul_catalyst", () -> new ProjectileCatalystBlock(ProjectileCatalystBlock.Kind.SOUL, BlockBehaviour.Properties.of().strength(3.0F, 6.0F).sound(SoundType.STONE).noOcclusion().lightLevel(s -> 12)));
        RegistryObject<ProjectileCatalystBlock> voltCatalyst = BLOCKS.register("volt_catalyst", () -> new ProjectileCatalystBlock(ProjectileCatalystBlock.Kind.VOLT, BlockBehaviour.Properties.of().strength(3.0F, 6.0F).sound(SoundType.COPPER).noOcclusion().lightLevel(s -> 13)));
        RegistryObject<ProjectileCatalystBlock> frostCatalyst = BLOCKS.register("frost_catalyst", () -> new ProjectileCatalystBlock(ProjectileCatalystBlock.Kind.FROST, BlockBehaviour.Properties.of().strength(2.5F, 5.0F).sound(SoundType.AMETHYST).noOcclusion().lightLevel(s -> 11)));
        RegistryObject<TacticalTrapBlock> landmine = BLOCKS.register("tactical_landmine", () -> new TacticalTrapBlock(TacticalTrapBlock.Kind.LANDMINE, BlockBehaviour.Properties.of().strength(1.5F, 4.0F).sound(SoundType.METAL).noOcclusion().lightLevel(s -> s.getValue(TacticalTrapBlock.ARMED) ? 6 : 0)));
        RegistryObject<TacticalTrapBlock> springPad = BLOCKS.register("spring_trap_pad", () -> new TacticalTrapBlock(TacticalTrapBlock.Kind.SPRING_PAD, BlockBehaviour.Properties.of().strength(2.0F, 5.0F).sound(SoundType.METAL).noOcclusion()));
        RegistryObject<DefenseRaidBeaconBlock> raidBeacon = BLOCKS.register("defense_raid_beacon", () -> new DefenseRaidBeaconBlock(BlockBehaviour.Properties.of().strength(3.5F, 12.0F).sound(SoundType.AMETHYST).lightLevel(s -> 13)));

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
        ITEMS.register("blaze_catalyst", () -> new CatalystBlockItem(blazeCatalyst.get(), new Item.Properties()));
        ITEMS.register("soul_catalyst", () -> new CatalystBlockItem(soulCatalyst.get(), new Item.Properties()));
        ITEMS.register("volt_catalyst", () -> new CatalystBlockItem(voltCatalyst.get(), new Item.Properties()));
        ITEMS.register("frost_catalyst", () -> new CatalystBlockItem(frostCatalyst.get(), new Item.Properties()));
        ITEMS.register("tactical_landmine", () -> new TacticalTrapBlockItem(landmine.get(), new Item.Properties()));
        ITEMS.register("spring_trap_pad", () -> new TacticalTrapBlockItem(springPad.get(), new Item.Properties()));
        ITEMS.register("defense_raid_beacon", () -> new DefenseRaidBeaconBlockItem(raidBeacon.get(), new Item.Properties()));

        // Block Entities
        RegistryObject<BlockEntityType<TurretBaseBlockEntity>> baseBe = BLOCK_ENTITIES.register(
                "turret_base", () -> BlockEntityType.Builder.of(TurretBaseBlockEntity::new, turretBase.get()).build(null));
        RegistryObject<BlockEntityType<TeslaTowerBlockEntity>> teslaBe = BLOCK_ENTITIES.register(
                "tesla_electric_tower", () -> BlockEntityType.Builder.of(TeslaTowerBlockEntity::new, teslaTower.get()).build(null));
        RegistryObject<BlockEntityType<TrapCopperBulbBlockEntity>> trapBe = BLOCK_ENTITIES.register(
                "trap_copper_bulb", () -> BlockEntityType.Builder.of(TrapCopperBulbBlockEntity::new, trapBulb.get()).build(null));
        RegistryObject<BlockEntityType<ArmoryLogisticsBlockEntity>> armoryBe = BLOCK_ENTITIES.register(
                "armory_logistics_bench", () -> BlockEntityType.Builder.of(ArmoryLogisticsBlockEntity::new, armoryLogistics.get()).build(null));
        RegistryObject<BlockEntityType<CatalystFieldBlockEntity>> catalystFieldBe = BLOCK_ENTITIES.register(
                "catalyst_field", () -> BlockEntityType.Builder.of(CatalystFieldBlockEntity::new,
                        blazeCatalyst.get(), soulCatalyst.get(), voltCatalyst.get(), frostCatalyst.get()).build(null));
        ModContent.ARMORY_LOGISTICS_BE = armoryBe;
        ModContent.CATALYST_FIELD_BE = catalystFieldBe;
        ModContent.TURRET_BASE_BE = baseBe;
        ModContent.TESLA_TOWER_BE = teslaBe;
        ModContent.TRAP_COPPER_BULB_BE = trapBe;

        // Entities (3 unified classes replacing 143 MCreator entities!)
        RegistryObject<EntityType<BaseTurretEntity>> turretEntity = ENTITIES.register("turret", () ->
                EntityType.Builder.of(BaseTurretEntity::new, MobCategory.MISC)
                        .sized(0.85F, 1.15F)
                        .clientTrackingRange(64)
                        .updateInterval(2)
                        .build("turret"));
        RegistryObject<EntityType<TurretProjectileEntity>> projEntity = ENTITIES.register("turret_projectile", () ->
                EntityType.Builder.of(TurretProjectileEntity::new, MobCategory.MISC)
                        .sized(0.35F, 0.35F)
                        .clientTrackingRange(64)
                        .updateInterval(1)
                        .build("turret_projectile"));
        RegistryObject<EntityType<FieldOrbEntity>> orbEntity = ENTITIES.register("field_orb", () ->
                EntityType.Builder.of(FieldOrbEntity::new, MobCategory.MISC)
                        .sized(0.8F, 0.8F)
                        .clientTrackingRange(64)
                        .updateInterval(2)
                        .build("field_orb"));
        RegistryObject<EntityType<TurretSubmarineEntity>> subEntity = ENTITIES.register("submarine", () ->
                EntityType.Builder.of(TurretSubmarineEntity::new, MobCategory.MISC)
                        .sized(0.95F, 0.75F)
                        .clientTrackingRange(64)
                        .updateInterval(2)
                        .build("submarine"));
        RegistryObject<EntityType<AmethystCageEntity>> cageEntity = ENTITIES.register("amethyst_cage", () ->
                EntityType.Builder.of(AmethystCageEntity::new, MobCategory.MISC)
                        .sized(0.95F, 1.65F)
                        .clientTrackingRange(64)
                        .updateInterval(2)
                        .build("amethyst_cage"));
        RegistryObject<EntityType<JammerDroneEntity>> jammerEntity = ENTITIES.register("jammer_drone", () ->
                EntityType.Builder.of(JammerDroneEntity::new, MobCategory.MISC)
                        .sized(0.5F, 0.5F)
                        .clientTrackingRange(64)
                        .updateInterval(2)
                        .build("jammer_drone"));
        RegistryObject<EntityType<HijackedSoulEntity>> soulEntity = ENTITIES.register("hijacked_soul", () ->
                EntityType.Builder.of(HijackedSoulEntity::new, MobCategory.MISC)
                        .sized(0.55F, 0.75F)
                        .clientTrackingRange(64)
                        .updateInterval(2)
                        .build("hijacked_soul"));
        RegistryObject<EntityType<ClockworkGuardEntity>> guardEntity = ENTITIES.register("clockwork_guard", () ->
                EntityType.Builder.of(ClockworkGuardEntity::new, MobCategory.MISC)
                        .sized(0.65F, 1.15F)
                        .clientTrackingRange(64)
                        .updateInterval(2)
                        .build("clockwork_guard"));
        RegistryObject<EntityType<SpikePileEntity>> spikeEntity = ENTITIES.register("spike_pile", () ->
                EntityType.Builder.of(SpikePileEntity::new, MobCategory.MISC)
                        .sized(0.75F, 0.35F)
                        .clientTrackingRange(64)
                        .updateInterval(4)
                        .build("spike_pile"));
        RegistryObject<EntityType<RollingLogEntity>> logEntity = ENTITIES.register("rolling_log", () ->
                EntityType.Builder.of(RollingLogEntity::new, MobCategory.MISC)
                        .sized(1.6F, 0.85F)
                        .clientTrackingRange(64)
                        .updateInterval(1)
                        .build("rolling_log"));
        ModContent.TURRET_ENTITY = turretEntity;
        ModContent.TURRET_PROJECTILE = projEntity;
        ModContent.FIELD_ORB_ENTITY = orbEntity;
        ModContent.SUBMARINE_ENTITY = subEntity;
        ModContent.AMETHYST_CAGE_ENTITY = cageEntity;
        ModContent.JAMMER_DRONE_ENTITY = jammerEntity;
        ModContent.COMPANION_DRONE_ENTITY = ENTITIES.register("companion_drone", () ->
                EntityType.Builder.of(CompanionDroneEntity::new, MobCategory.MISC)
                        .sized(0.76F, 0.64F).clientTrackingRange(144).updateInterval(1).build("companion_drone"));
        for (DroneDefinition def : DroneDefinitions.all()) {
            ModContent.DRONE_ITEMS.put(def.id(), ITEMS.register(def.id().getPath(),
                    () -> new CompanionDroneItem(def, new Item.Properties())));
        }
        ModContent.DRONE_CONTROLLER = ITEMS.register("drone_controller", () -> new DroneControllerItem(new Item.Properties()));
        ModContent.HIJACKED_SOUL_ENTITY = soulEntity;
        ModContent.CLOCKWORK_GUARD_ENTITY = guardEntity;
        ModContent.SPIKE_PILE_ENTITY = spikeEntity;
        ModContent.ROLLING_LOG_ENTITY = logEntity;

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
            RegistryObject<Item> placer = ITEMS.register(def.id().getPath() + "_placer", () -> new TurretPlacerItem(def, new Item.Properties()));
            ModContent.TURRET_PLACERS.put(def.id(), placer);
        }

        // All 11 Cores
        ModContent.DRIVING_CORE_1 = ITEMS.register("driving_core_1", () -> new Item(new Item.Properties()));
        ModContent.DRIVING_CORE_2 = ITEMS.register("driving_core_2", () -> new Item(new Item.Properties()));
        ModContent.DRIVING_CORE_3 = ITEMS.register("driving_core_3", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.drivingCore3Count += 1, false, new Item.Properties()));
        ModContent.DRIVING_CORE_4 = ITEMS.register("driving_core_4", () -> new Item(new Item.Properties()));
        ModContent.ACID_CORE_1 = ITEMS.register("acid_core_1", () -> new Item(new Item.Properties()));
        ModContent.ACID_CORE_2 = ITEMS.register("acid_core_2", () -> new Item(new Item.Properties()));
        ModContent.ACID_CORE_3 = ITEMS.register("acid_core_3", () -> new Item(new Item.Properties()));
        ModContent.NETHER_CORE_1 = ITEMS.register("nether_core_1", () -> new Item(new Item.Properties()));
        ModContent.NETHER_CORE_2 = ITEMS.register("nether_core_2", () -> new Item(new Item.Properties()));
        ModContent.NETHER_CORE_3 = ITEMS.register("nether_core_3", () -> new Item(new Item.Properties()));
        ModContent.NETHER_CORE_4 = ITEMS.register("nether_core_4", () -> new Item(new Item.Properties()));

        // Economy & Crafting Materials
        ModContent.COIN = ITEMS.register("coin", () -> new Item(new Item.Properties()));
        ModContent.REPAIR_SUPPLIES = ITEMS.register("repair_supplies", () -> new Item(new Item.Properties()));
        ModContent.SOUL = ITEMS.register("soul", () -> new Item(new Item.Properties()));
        ModContent.PILE_OF_MATERIALS = ITEMS.register("pile_of_materials", () -> new Item(new Item.Properties()));
        ModContent.PRECISION_COMPONENTS_1 = ITEMS.register("precision_components_1", () -> new Item(new Item.Properties()));
        ModContent.PRECISION_COMPONENTS_2 = ITEMS.register("precision_components_2", () -> new Item(new Item.Properties()));
        ModContent.REINFORCEMENT_MATERIALS_1 = ITEMS.register("reinforcement_materials_1", () -> new Item(new Item.Properties()));
        ModContent.NETHER_WART_SAUCE = ITEMS.register("nether_wart_sauce", () -> new Item(new Item.Properties()));

        // Counters & Chips (22 modules)
        ModContent.COUNTER_1 = ITEMS.register("counter_1", () -> new TurretModuleItem(ITurretModule.SlotKind.COUNTER, b -> b.killMultiplier += 1, false, new Item.Properties()));
        ModContent.COUNTER_2 = ITEMS.register("counter_2", () -> new TurretModuleItem(ITurretModule.SlotKind.COUNTER, b -> {
            b.killMultiplier += 2;
            b.techDropMultiplier = Math.max(b.techDropMultiplier, 1.5);
        }, false, new Item.Properties()));
        ModContent.POWER_CHIP_1 = ITEMS.register("power_chip_1", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.additiveDamage += 0.25, false, new Item.Properties()));
        ModContent.POWER_CHIP_2 = ITEMS.register("power_chip_2", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.additiveDamage += 0.40, false, new Item.Properties()));
        ModContent.QUICK_LOADING_1 = ITEMS.register("quick_loading_1", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.additiveSpeed += 0.20, false, new Item.Properties()));
        ModContent.SPEED_FORCE_1 = ITEMS.register("speed_force_1", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.multSpeed *= 1.40, false, new Item.Properties()));
        ModContent.FURY_CHIP_1 = ITEMS.register("fury_chip_1", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.additiveDamage += 0.20;
            b.additiveSpeed += 0.20;
            b.bonusKnockback += 1;
        }, false, new Item.Properties()));
        ModContent.TACTICAL_CHIP_1 = ITEMS.register("tactical_chip_1", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.bonusKnockback += 2, false, new Item.Properties()));
        ModContent.MULTISHOT_1 = ITEMS.register("multishot_1", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.multishot = true;
            b.additiveDamage -= 0.30;
        }, false, new Item.Properties()));
        ModContent.BURSTS_1 = ITEMS.register("bursts_1", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.burstShots += 1;
            b.additiveSpeed -= 0.40;
        }, false, new Item.Properties()));
        ModContent.STRAFING_1 = ITEMS.register("strafing_1", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.additiveSpeed += 1.00;
            b.spreadDegrees += 12.0F;
        }, false, new Item.Properties()));
        ModContent.RUBBER_BAND_1 = ITEMS.register("rubber_band_1", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.multDamage *= 1.85;
            b.multSpeed *= 0.70;
            b.bonusKnockback += 1;
        }, false, new Item.Properties()));
        ModContent.DRY_ICE_1 = ITEMS.register("dry_ice_1", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.dryIceLevel = Math.max(b.dryIceLevel, 2), false, new Item.Properties()));
        ModContent.EXPLOSIVES_1 = ITEMS.register("explosives_1", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.explosiveRatio += 0.25, false, new Item.Properties()));
        ModContent.ENERGY_SHIELD = ITEMS.register("energy_shield", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.energyShield = true, true, new Item.Properties()));
        ModContent.PIERCING_1 = ITEMS.register("piercing_1", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.additiveDamage += 0.15;
            b.pierce += 2;
        }, false, new Item.Properties()));
        ModContent.LIGHTNING_CHAIN_1 = ITEMS.register("lightning_chain_1", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.lightningChainCount += 1, false, new Item.Properties()));
        ModContent.OVERLOAD_1 = ITEMS.register("overload_1", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.paralysisBonus += 1.0, false, new Item.Properties()));
        ModContent.STRONG_ACIDITY_1 = ITEMS.register("strong_acidity_1", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.acidRampBonus += 0.08;
            b.acidCapBonus += 0.40;
        }, false, new Item.Properties()));
        ModContent.PLAGUE_CHIP_1 = ITEMS.register("plague_chip_1", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.plagueLevel += 1;
            b.additiveDamage -= 0.15;
        }, false, new Item.Properties()));
        ModContent.SOUL_CONTAINER_1 = ITEMS.register("soul_container_1", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> b.lifesteal += 2.0, false, new Item.Properties()));
        ModContent.BLOOD_MAGIC_1 = ITEMS.register("blood_magic_1", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.additiveDamage += 0.15;
            b.lifesteal += 2.5;
        }, false, new Item.Properties()));
        ModContent.LARGE_FIREWORKS_1 = ITEMS.register("large_fireworks_1", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP,
                b -> b.largeFireworksBonus += 2.0, false, new Item.Properties()));
        ModContent.LARGE_FIREWORKS_2 = ITEMS.register("large_fireworks_2", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP,
                b -> b.largeFireworksBonus += 3.2, false, new Item.Properties()));
        ModContent.CRYO_PRISM = ITEMS.register("cryo_prism", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.cryoInferno = true;
            b.dryIceLevel = Math.max(b.dryIceLevel, 2);
            b.additiveDamage += 0.15;
        }, false, new Item.Properties()));
        ModContent.ARCANE_PRISM = ITEMS.register("arcane_prism", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.arcanePrism = true;
            b.additiveDamage += 0.12;
            b.additiveSpeed += 0.15;
        }, false, new Item.Properties()));
        ModContent.THERMAL_CORE = ITEMS.register("thermal_core", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.thermalCore = true;
            b.additiveDamage += 0.15;
            b.fireSeconds += 4;
        }, false, new Item.Properties()));
        ModContent.SWARM_HIVE_CHIP = ITEMS.register("swarm_hive_chip", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.swarmHive = true;
            b.additiveSpeed += 0.10;
            b.bonusRange += 1.5;
        }, false, new Item.Properties()));

        ModContent.SCAVENGER_CHIP = ITEMS.register("scavenger_chip", () -> new TurretModuleItem(ITurretModule.SlotKind.CHIP, b -> {
            b.lootSiphon = true;
            b.techDropMultiplier *= 1.15;
        }, false, new Item.Properties()));

        // Turret Armors
        ModContent.BRONZE_ARMOR_1 = ITEMS.register("bronze_armor_1", () -> new TurretArmorItem(0.20, false, b -> {}, new Item.Properties()));
        ModContent.IRON_ARMOR_1 = ITEMS.register("iron_armor_1", () -> new TurretArmorItem(0.32, false, b -> {}, new Item.Properties()));
        ModContent.DIAMOND_ARMOR_1 = ITEMS.register("diamond_armor_1", () -> new TurretArmorItem(0.48, false, b -> {}, new Item.Properties()));
        ModContent.THORN_ARMOR_1 = ITEMS.register("thorn_armor_1", () -> new TurretArmorItem(0.40, true, b -> b.spikeDamage += 4.0, new Item.Properties()));
        ModContent.SLIME_ARMOR_1 = ITEMS.register("slime_armor_1", () -> new TurretArmorItem(0.40, true, b -> b.slimeKnockback += 2, new Item.Properties()));
        ModContent.NETHERITE_ARMOR_1 = ITEMS.register("netherite_armor_1", () -> new TurretArmorItem(0.56, true, b -> {
            b.additiveDamage += 0.20;
            b.additiveSpeed += 0.20;
        }, new Item.Properties()));

        // Tools & Vehicles
        ModContent.GLOVES = ITEMS.register("gloves", () -> new TurretToolItem(TurretToolItem.Kind.GLOVES, new Item.Properties()));
        ModContent.WELDING_TORCH = ITEMS.register("welding_torch", () -> new TurretToolItem(TurretToolItem.Kind.WELDING_TORCH, new Item.Properties()));
        ModContent.HAMMER = ITEMS.register("hammer", () -> new TurretToolItem(TurretToolItem.Kind.HAMMER, new Item.Properties()));
        ModContent.TARGET_DESIGNATOR = ITEMS.register("target_designator", () -> new TargetDesignatorItem(new Item.Properties()));
        ModContent.SUBMARINE_PLACER = ITEMS.register("submarine_placer", () -> new TurretSubmarinePlacerItem(new Item.Properties()));

        // Global Tech Upgrades & Shards
        ModContent.TECH_DAMAGE_1 = ITEMS.register("tech_damage", () -> new TechUpgradeItem(TechUpgradeItem.Stat.DAMAGE, new Item.Properties()));
        ModContent.TECH_SPEED_1 = ITEMS.register("tech_speed", () -> new TechUpgradeItem(TechUpgradeItem.Stat.SPEED, new Item.Properties()));
        ModContent.TECH_HEALTH_1 = ITEMS.register("tech_health", () -> new TechUpgradeItem(TechUpgradeItem.Stat.HEALTH, new Item.Properties()));
        ModContent.TECH_HEAL_1 = ITEMS.register("tech_heal", () -> new TechUpgradeItem(TechUpgradeItem.Stat.HEAL, new Item.Properties()));
        ModContent.TECH_RANGE_1 = ITEMS.register("tech_range", () -> new TechUpgradeItem(TechUpgradeItem.Stat.RANGE, new Item.Properties()));

        ModContent.TECH_DAMAGE_SHARD = ITEMS.register("tech_damage_shard", () -> new Item(new Item.Properties()));
        ModContent.TECH_SPEED_SHARD = ITEMS.register("tech_speed_shard", () -> new Item(new Item.Properties()));
        ModContent.TECH_HEALTH_SHARD = ITEMS.register("tech_health_shard", () -> new Item(new Item.Properties()));
        ModContent.TECH_HEAL_SHARD = ITEMS.register("tech_heal_shard", () -> new Item(new Item.Properties()));
        ModContent.TECH_RANGE_SHARD = ITEMS.register("tech_range_shard", () -> new Item(new Item.Properties()));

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
        event.put(ModContent.COMPANION_DRONE_ENTITY.get(), CompanionDroneEntity.createAttributes().build());
        event.put(ModContent.JAMMER_DRONE_ENTITY.get(), JammerDroneEntity.createAttributes().build());
        event.put(ModContent.CLOCKWORK_GUARD_ENTITY.get(), ClockworkGuardEntity.createAttributes().build());
    }


    private void onRegisterCommands(RegisterCommandsEvent event) {
        TurretCommands.register(event.getDispatcher());
    }

    private void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new TurretDefinitionReloadListener());
        event.addListener(new com.silenceturrets.supply.SupplyPool.Loader());
    }

    private void onLevelTickPost(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel serverLevel) {
            TurretTechSavedData.tickServerSync(serverLevel);
        }
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel sl)) {
            return;
        }
        TempZeroGravity.tickLevel(sl);
        LaserDesignatorTracker.tickLevel(sl);
        DefenseRaidManager.tickLevel(sl);
        DronePilotManager.tickLevel(sl);
        CompanionDroneManager.tickLevel(sl);
    }

    private void onConfigLoad(ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() == ForgeTurretConfig.SPEC) {
            ForgeTurretConfig.bake();
        }
    }

    private void onConfigReload(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() == ForgeTurretConfig.SPEC) {
            ForgeTurretConfig.bake();
        }
    }
}
