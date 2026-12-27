package com.silenceturrets.drone.entity;

import com.silenceturrets.api.ITurretModule;
import com.silenceturrets.api.TurretStatsBuilder;
import com.silenceturrets.block.entity.ArmoryLogisticsBlockEntity;
import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.drone.CompanionDroneManager;
import com.silenceturrets.drone.DroneDefinition;
import com.silenceturrets.drone.DroneFormation;
import com.silenceturrets.drone.DroneTransit;
import com.silenceturrets.drone.station.StationNetwork;
import com.silenceturrets.drone.station.FieldRepair;
import com.silenceturrets.drone.station.Retaliation;
import com.silenceturrets.drone.DroneDefinitions;
import com.silenceturrets.drone.DroneLoadoutData;
import com.silenceturrets.drone.DroneOrder;
import com.silenceturrets.drone.DronePilotManager;
import com.silenceturrets.drone.Flight;
import com.silenceturrets.drone.DronePilotProfile;
import com.silenceturrets.drone.PlayerReviveCompat;
import com.silenceturrets.item.TurretToolItem;
import com.silenceturrets.network.DroneSonarPulsePayload;
import com.silenceturrets.platform.Services;
import com.silenceturrets.progression.TurretTechSavedData;
import com.silenceturrets.raid.LaserDesignatorTracker;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.combat.CombatKillTracker;
import com.silenceturrets.turret.combat.ElementalReactionHandler;
import com.silenceturrets.turret.combat.ProjectileStyle;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import com.silenceturrets.turret.entity.TurretProjectileEntity;
import com.silenceturrets.util.TacticalNotice;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import com.silenceturrets.turret.entity.MechanicalMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Unified data-driven Portable Companion Drone entity powering all 8 Phase 1 archetypes:
 * - Offense: Assault Hummingbird (kinetic), Prism Laser Drone (ramping beam), Cryo Mist Drone (frost cone)
 * - Swarm:   Micro Swarm Pod (3 synchronized orbiting mini-drones)
 * - Defense: Medic Repair Drone (heals owner & friendly turrets), Aegis Interceptor Drone (CIWS projectile shootdown)
 * - Utility: Explorer Utility Drone (Water Breathing / Night Vision / Haste II), Scavenger Aura Drone (9m item/XP magnet)
 */
public class CompanionDroneEntity extends MechanicalMob {
    private static final EntityDataAccessor<String> DATA_DEF_ID =
            SynchedEntityData.defineId(CompanionDroneEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ORDER =
            SynchedEntityData.defineId(CompanionDroneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_CHIP_SUMMARY =
            SynchedEntityData.defineId(CompanionDroneEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> DATA_BANK =
            SynchedEntityData.defineId(CompanionDroneEntity.class, EntityDataSerializers.FLOAT);
    public float flightBank() { return entityData.get(DATA_BANK); }

    // Short-lived, relative vectors retain precision far from the world origin.
    // Vanilla tracking delivers a single event even for a 160-block escort shot.
    public enum Shot { NONE, STRIKE, INTERCEPT, MIST, MISS, MARK }
    private static final Shot[] SHOTS = Shot.values();
    private static final EntityDataAccessor<org.joml.Vector3fc> DATA_SHOT_VECTOR =
            SynchedEntityData.defineId(CompanionDroneEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> DATA_SHOT =
            SynchedEntityData.defineId(CompanionDroneEntity.class, EntityDataSerializers.INT);
    private int shotStart = -100;
    private Vec3 shotOrigin = Vec3.ZERO;

    public void showShot(Shot kind, Vec3 end) {
        Vec3 delta = end.subtract(position().add(0, .24, 0));
        entityData.set(DATA_SHOT_VECTOR, new org.joml.Vector3f((float)delta.x, (float)delta.y, (float)delta.z));
        entityData.set(DATA_SHOT, kind.ordinal(), true);
    }

    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key == DATA_SHOT && entityData.get(DATA_SHOT) != 0) {
            shotStart = tickCount;
            shotOrigin = position();
        }
    }

    public Shot shot() {
        return tickCount - shotStart < 7 ? SHOTS[entityData.get(DATA_SHOT)] : Shot.NONE;
    }

    public float shotAge(float partial) { return tickCount - shotStart + partial; }
    public Vec3 shotOrigin() { return shotOrigin; }
    public Vec3 shotVector() {
        var delta = entityData.get(DATA_SHOT_VECTOR);
        return new Vec3(delta.x(), delta.y(), delta.z());
    }

    private static final EntityDataAccessor<Integer> DATA_BEAM_TARGET_ID =
            SynchedEntityData.defineId(CompanionDroneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BEAM_COLOR =
            SynchedEntityData.defineId(CompanionDroneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_CRYO_VARIANT =
            SynchedEntityData.defineId(CompanionDroneEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_CARGO_USED =
            SynchedEntityData.defineId(CompanionDroneEntity.class, EntityDataSerializers.INT);

    private final SimpleContainer chipInventory = new SimpleContainer(DroneLoadoutData.MAX_CHIPS) {
        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            CompanionDroneEntity.this.chipsDirty = true;
            CompanionDroneEntity.this.syncChipSummary();
        }
    };

    private final SimpleContainer cargoInventory = new SimpleContainer(DroneLoadoutData.MAX_CARGO_SLOTS) {
        @Override
        public void setChanged() {
            super.setChanged();
            CompanionDroneEntity.this.syncCargoSummary();
        }
    };

    private DroneDefinition cachedDef = DroneDefinitions.ASSAULT_HUMMINGBIRD;
    @Nullable
    private UUID ownerUuid;
    @Nullable
    private UUID podId;
    private int swarmIndex = 0;
    private long transitGeneration;
    private boolean checkTransit;
    private int transitStart = -1, lastLease = -1;

    public boolean renewTransitLease(int now) {
        if (transitStart < 0) transitStart = now;
        if (now - transitStart >= 200 || (lastLease >= 0 && now - lastLease < 20)) return false;
        lastLease = now;
        return true;
    }

    public long transitGeneration() { return transitGeneration; }
    public void transitGeneration(long value) { transitGeneration = value; }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) {
        // Only the pod coordinator can change dimensions, never an individual wingman.
        return podId == null && super.canUsePortal(ignorePassenger);
    }
    @Nullable
    private Vec3 holdAnchor;
    private final DroneEvasion evasion = new DroneEvasion();

    private boolean chipsDirty = true;
    private boolean recalling = false;
    private TurretStatsBuilder cachedChipMods = new TurretStatsBuilder();
    private int actionCooldown = 0;
    private int beamPersistTicks = 0;
    private int laserLockTargetId = -1;
    private int laserLockTicks = 0;
    private int outOfCombatTicks = 0;
    private int lastFieldHit = -100;

    public boolean needsFieldRepair() {
        return isAlive() && tickCount - lastFieldHit <= 80 && getHealth() < getMaxHealth();
    }
    private int shieldPulseTicks = 0;
    private int orphanedTicks = 0;
    private int secondaryCooldown = 0;
    private int secondaryMaxCooldown = 40;
    private int passiveSupportTick = 0;
    private int sonarCooldown = 0;
    private int sonarMaxCooldown = 120;
    @Nullable
    private BlockPos miningPos = null;
    private float miningProgress = 0.0F;
    private int miningWarnCooldown = 0;

    // Smart world-space lazy tether, aim-brake & anti-stuck obstacle navigation state
    private double anchorAzimuthRad = Double.NaN;
    private double swarmPhaseRad = 0.0;
    @Nullable
    private Vec3 lastOwnerPos = null;
    @Nullable
    private Vec3 lastSelfPos = null;
    private int stuckTicks = 0;
    private int phaseSlipTicks = 0;

    // Optional PlayerRevive medic rescue state
    @Nullable
    private UUID revivingPlayerUuid = null;
    private int reviveChannelTicks = 0;
    private int reviveCooldownTicks = 0;

    public CompanionDroneEntity(EntityType<? extends CompanionDroneEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.noPhysics = false;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.85)
                .add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_DEF_ID, DroneDefinitions.ASSAULT_HUMMINGBIRD.id().toString());
        builder.define(DATA_ORDER, DroneOrder.FOLLOW_GUARD.id());
        builder.define(DATA_CHIP_SUMMARY, ",");
        builder.define(DATA_BANK, Float.NaN);
        builder.define(DATA_SHOT_VECTOR, new org.joml.Vector3f());
        builder.define(DATA_SHOT, 0);
        builder.define(DATA_BEAM_TARGET_ID, -1);
        builder.define(DATA_BEAM_COLOR, 0xFF8C2E);
        builder.define(DATA_CRYO_VARIANT, false);
        builder.define(DATA_CARGO_USED, 0);
    }

    public void configure(DroneDefinition def, UUID ownerUuid, UUID podId, int swarmIndex,
                          @Nullable DroneLoadoutData loadout, float healthRatio) {
        this.cachedDef = def;
        this.ownerUuid = ownerUuid;
        this.podId = podId;
        this.swarmIndex = swarmIndex;
        this.entityData.set(DATA_DEF_ID, def.id().toString());
        if (loadout != null) {
            setOrder(loadout.order());
            List<ItemStack> chips = loadout.copyChips();
            for (int i = 0; i < DroneLoadoutData.MAX_CHIPS; i++) {
                chipInventory.setItem(i, chips.get(i));
            }
            List<ItemStack> cargo = loadout.copyCargo();
            for (int i = 0; i < DroneLoadoutData.MAX_CARGO_SLOTS; i++) {
                cargoInventory.setItem(i, cargo.get(i));
            }
        }
        AttributeInstance maxHp = this.getAttribute(Attributes.MAX_HEALTH);
        if (maxHp != null) {
            maxHp.setBaseValue(def.maxHealth());
            this.setHealth(Math.max(2.0F, (float) (def.maxHealth() * Math.clamp(healthRatio, 0.1F, 1.0F))));
        }
        this.chipsDirty = true;
        syncChipSummary();
        syncCargoSummary();
        CompanionDroneManager.registerDrone(ownerUuid, podId, this.getUUID());
    }

    public void setRemoteDefinition(String definition) {
        if (level().isClientSide()) entityData.set(DATA_DEF_ID, definition);
    }

    public DroneDefinition getDefinition() {
        Identifier parsed = Identifier.tryParse(this.entityData.get(DATA_DEF_ID));
        if (parsed != null && !parsed.equals(cachedDef.id())) {
            cachedDef = DroneDefinitions.getOrDefault(parsed);
        }
        return cachedDef;
    }

    @Nullable
    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    @Nullable
    public UUID getPodId() {
        return podId;
    }

    public int getSwarmIndex() {
        return swarmIndex;
    }

    public float getSecondaryCooldownRatio() {
        if (secondaryCooldown <= 0 || secondaryMaxCooldown <= 0) {
            return 0.0F;
        }
        return Math.clamp(secondaryCooldown / (float) secondaryMaxCooldown, 0.0F, 1.0F);
    }

    public float getSpecialCooldownRatio() {
        if (sonarCooldown <= 0 || sonarMaxCooldown <= 0) {
            return 0.0F;
        }
        return Math.clamp(sonarCooldown / (float) sonarMaxCooldown, 0.0F, 1.0F);
    }

    public float getMiningProgress() {
        return Math.clamp(miningProgress, 0.0F, 1.0F);
    }

    public SimpleContainer repairCargo() { return cargoInventory; }

    public int getCargoCapacity() {
        return DronePilotProfile.forDefinition(getDefinition()).cargoSlots();
    }

    public int getCargoUsedSlots() {
        int used = 0;
        int cap = Math.min(DroneLoadoutData.MAX_CARGO_SLOTS, Math.max(getCargoCapacity(), DroneLoadoutData.MAX_CARGO_SLOTS));
        for (int i = 0; i < cap; i++) {
            if (!cargoInventory.getItem(i).isEmpty()) {
                used++;
            }
        }
        return used;
    }

    public int getCargoTotalItems() {
        int total = 0;
        for (int i = 0; i < DroneLoadoutData.MAX_CARGO_SLOTS; i++) {
            ItemStack s = cargoInventory.getItem(i);
            if (!s.isEmpty()) {
                total += s.getCount();
            }
        }
        return total;
    }

    public int getSyncedCargoUsed() {
        return this.entityData.get(DATA_CARGO_USED);
    }

    public int getEffectiveMiningTier(ServerLevel level) {
        int baseTier = DronePilotProfile.forDefinition(getDefinition()).miningTier();
        if (baseTier <= 0) {
            return 0;
        }
        TurretTechSavedData tech = TurretTechSavedData.get(level);
        if (tech.damageBonusPercent() >= 25 || cachedChipMods.pierce > 0 || cachedChipMods.lootSiphon
                || cachedChipMods.drivingCore3Count > 0 || cachedChipMods.additiveDamage >= 0.39) {
            return Math.max(baseTier, 3);
        }
        return baseTier;
    }

    private void syncCargoSummary() {
        if (this.level().isClientSide()) {
            return;
        }
        this.entityData.set(DATA_CARGO_USED, getCargoUsedSlots());
    }

    public DroneOrder getOrder() {
        return DroneOrder.byId(this.entityData.get(DATA_ORDER));
    }

    public void setOrder(DroneOrder order) {
        if (level() instanceof ServerLevel server && getOrder() == DroneOrder.HOLD_POSITION
                && order != DroneOrder.HOLD_POSITION) StationNetwork.get(server.getServer()).forget(getUUID());
        evasion.reset();
        this.entityData.set(DATA_ORDER, order.id());
        if (order == DroneOrder.HOLD_POSITION) {
            this.holdAnchor = this.position();
        } else {
            this.holdAnchor = null;
        }
    }

    public int getBeamTargetId() {
        return this.entityData.get(DATA_BEAM_TARGET_ID);
    }

    public int getBeamColor() {
        return this.entityData.get(DATA_BEAM_COLOR) & 0xFFFFFF;
    }

    public float beamCharge() {
        return (entityData.get(DATA_BEAM_COLOR) >>> 24) / 80f;
    }

    public boolean isCryoVariant() {
        return this.entityData.get(DATA_CRYO_VARIANT);
    }

    public void markRecalling() {
        this.recalling = true;
    }

    public ItemStack[] getDisplayChipItems() {
        ItemStack[] out = new ItemStack[] { ItemStack.EMPTY, ItemStack.EMPTY };
        if (!this.level().isClientSide()) {
            for (int i = 0; i < DroneLoadoutData.MAX_CHIPS; i++) {
                out[i] = chipInventory.getItem(i);
            }
            return out;
        }
        String raw = this.entityData.get(DATA_CHIP_SUMMARY);
        if (raw != null && !raw.isEmpty()) {
            String[] parts = raw.split(",", -1);
            for (int i = 0; i < Math.min(DroneLoadoutData.MAX_CHIPS, parts.length); i++) {
                String token = parts[i].trim();
                if (!token.isEmpty()) {
                    Identifier id = Identifier.tryParse(token);
                    if (id != null && BuiltInRegistries.ITEM.containsKey(id)) {
                        out[i] = new ItemStack(BuiltInRegistries.ITEM.getValue(id));
                    }
                }
            }
        }
        return out;
    }

    private void syncChipSummary() {
        if (this.level().isClientSide()) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < DroneLoadoutData.MAX_CHIPS; i++) {
            if (i > 0) sb.append(',');
            ItemStack s = chipInventory.getItem(i);
            if (!s.isEmpty()) {
                sb.append(BuiltInRegistries.ITEM.getKey(s.getItem()));
            }
        }
        this.entityData.set(DATA_CHIP_SUMMARY, sb.toString());
    }

    public DroneLoadoutData captureLoadout() {
        NonNullList<ItemStack> chips = NonNullList.withSize(DroneLoadoutData.MAX_CHIPS, ItemStack.EMPTY);
        for (int i = 0; i < DroneLoadoutData.MAX_CHIPS; i++) {
            chips.set(i, chipInventory.getItem(i).copy());
        }
        NonNullList<ItemStack> cargo = NonNullList.withSize(DroneLoadoutData.MAX_CARGO_SLOTS, ItemStack.EMPTY);
        for (int i = 0; i < DroneLoadoutData.MAX_CARGO_SLOTS; i++) {
            cargo.set(i, cargoInventory.getItem(i).copy());
        }
        return new DroneLoadoutData(chips, getOrder().id(), cargo);
    }

    private void refreshChipModifiers() {
        TurretStatsBuilder builder = new TurretStatsBuilder();
        for (int i = 0; i < DroneLoadoutData.MAX_CHIPS; i++) {
            ItemStack s = chipInventory.getItem(i);
            if (!s.isEmpty() && s.getItem() instanceof ITurretModule mod) {
                mod.applyModifiers(s, builder);
            }
        }
        this.cachedChipMods = builder;
        this.chipsDirty = false;
        if (!this.level().isClientSide()) {
            boolean cryo = builder.cryoInferno || builder.dryIceLevel > 0;
            if (this.entityData.get(DATA_CRYO_VARIANT) != cryo) {
                this.entityData.set(DATA_CRYO_VARIANT, cryo);
            }
        }
    }

    // Only populated on the local camera entity. Network interpolation still drives the model.
    private boolean localPilotView;
    private boolean hidePilotParticles;
    private float localYaw;
    private float localPitch;

    public void setLocalPilotView(float yaw, float pitch, boolean firstPerson) {
        localPilotView = true;
        localYaw = yaw;
        localPitch = pitch;
        hidePilotParticles = firstPerson;
    }

    public void clearLocalPilotView() {
        localPilotView = false;
        hidePilotParticles = false;
    }

    @Override
    public float getViewYRot(float partialTick) {
        return localPilotView ? localYaw : super.getViewYRot(partialTick);
    }

    @Override
    public float getViewXRot(float partialTick) {
        return localPilotView ? localPitch : super.getViewXRot(partialTick);
    }

    @Override
    public void tick() {
        super.tick();
        this.setNoGravity(true);

        if (this.level().isClientSide()) {
            if (!hidePilotParticles) tickClientParticles();
            if (shot() == Shot.MIST && tickCount - shotStart == 1) emitMist();
            return;
        }
        if (!(this.level() instanceof ServerLevel serverLevel) || !this.isAlive()) {
            return;
        }
        if (chipsDirty) {
            refreshChipModifiers();
        }
        if (tickCount - shotStart >= 7 && entityData.get(DATA_SHOT) != 0) entityData.set(DATA_SHOT, 0);
        if (beamPersistTicks > 0) {
            beamPersistTicks--;
            if (beamPersistTicks == 0 && this.entityData.get(DATA_BEAM_TARGET_ID) != -1) {
                this.entityData.set(DATA_BEAM_TARGET_ID, -1);
            }
        }

        if (checkTransit) {
            checkTransit = false;
            if (DroneTransit.obsolete(serverLevel, this)) {
                markRecalling();
                discard();
                return;
            }
        }
        if (ownerUuid != null && podId != null) {
            CompanionDroneManager.registerDrone(ownerUuid, podId, getUUID());
            com.silenceturrets.drone.DroneFleet.track(serverLevel, this);
        }
        // A foreign owner pauses AI until the whole pod can move at level tick end.
        ServerPlayer owner = ownerUuid != null ? serverLevel.getServer().getPlayerList().getPlayer(ownerUuid) : null;
        if (owner != null && owner.isAlive() && getDefinition() == DroneDefinitions.MEDIC_REPAIR_DRONE
                && !DronePilotManager.isPodPiloted(podId))
            FieldRepair.tick(serverLevel, this, owner);
        if (getOrder() == DroneOrder.HOLD_POSITION && !DronePilotManager.isPodPiloted(podId)) {
            var net = StationNetwork.get(serverLevel.getServer());
            if (tickCount <= 2 || tickCount % 20 == 0 || orphanedTicks == 0 && (owner == null || owner.level() != serverLevel))
                net.observe(serverLevel, this);
            if (net.serving(this) && (owner == null || owner.level() != serverLevel || distanceToSqr(owner) >= 1024)) {
                if (holdAnchor == null) holdAnchor = position();
                if (!evade(serverLevel, holdAnchor)) {
                    if (position().distanceToSqr(holdAnchor) > .01) steerSmoothlyToward(holdAnchor, .14, .45, false);
                    else setDeltaMovement(Vec3.ZERO);
                }
                if (actionCooldown > 0) actionCooldown--;
                else {
                    var tech = TurretTechSavedData.get(serverLevel);
                    tickArchetypeBehavior(serverLevel, null, getDefinition(), tech);
                    actionCooldown = Math.max(3, (int)Math.round(getDefinition().cooldownTicks()
                            / Math.max(.4, tech.attackSpeedMultiplier())));
                }
                return;
            }
        }
        if (owner != null && DronePilotManager.isPodPiloted(podId)) {
            var link = DronePilotManager.getSessionForPlayer(ownerUuid);
            if (link == null || link.target != serverLevel || com.silenceturrets.drone.RemoteFeed.resolve(owner, link) == null) {
                setDeltaMovement(Vec3.ZERO);
                return;
            }
            if (link.feed != null && tickCount % 5 == 0 && !getUUID().equals(link.droneUuid))
                StationNetwork.get(serverLevel.getServer()).observe(serverLevel, this);
        } else if (owner == null || owner.level() != serverLevel || !owner.isAlive()) {
            orphanedTicks++;
            this.setDeltaMovement(Vec3.ZERO);
            if (owner != null && owner.isAlive() && owner.level() != serverLevel
                    && getOrder() != DroneOrder.HOLD_POSITION && orphanedTicks <= 40) {
                CompanionDroneManager.requestTransfer(serverLevel, owner.getUUID());
            }
            if (orphanedTicks > 100 && owner == null) {
                // Keep hovering quietly if owner is offline in loaded chunk; no crash
                this.setDeltaMovement(Vec3.ZERO);
            }
            return;
        }
        orphanedTicks = 0;
        transitStart = lastLease = -1;

        // 1. Out-of-combat smooth self-recharge (+1.5 HP/s after 4s idle)
        outOfCombatTicks++;
        if (outOfCombatTicks > 80 && this.tickCount % 20 == 0 && this.getHealth() < this.getMaxHealth()) {
            this.heal(1.5F);
        }
        if (reviveCooldownTicks > 0) {
            reviveCooldownTicks--;
        }
        if (secondaryCooldown > 0) {
            secondaryCooldown--;
        }
        if (sonarCooldown > 0) {
            sonarCooldown--;
        }
        if (miningWarnCooldown > 0) {
            miningWarnCooldown--;
        }

        DroneDefinition def = getDefinition();
        TurretTechSavedData tech = TurretTechSavedData.get(serverLevel);
        double speedScale = Math.max(0.4, 1.0 + (tech.attackSpeedMultiplier() - 1.0) * 0.6 + cachedChipMods.additiveSpeed)
                * cachedChipMods.multSpeed;

        // 1b. Manual FPV piloting mode (lead drone or swarm wingman formation)
        DronePilotManager.PilotSession pilotSession = DronePilotManager.getSessionForDrone(this.getUUID());
        if (pilotSession == null && !Float.isNaN(flightBank())) entityData.set(DATA_BANK, Float.NaN);
        if (pilotSession != null) {
            tickPilotedFlight(serverLevel, def, pilotSession);
            // Keep passive utility auras (Aegis CIWS / Scavenger vacuum) active around the drone!
            passiveSupportTick++;
            String defPath = def.id().getPath();
            if ("aegis_interceptor_drone".equals(defPath) && passiveSupportTick >= 6) {
                passiveSupportTick = 0;
                double aegisRange = def.range() + cachedChipMods.bonusRange + tech.rangeBonus() * 0.25;
                runAegisInterceptorAt(serverLevel, owner, this.position(), aegisRange);
            } else if ("scavenger_aura_drone".equals(defPath) && passiveSupportTick >= 8) {
                passiveSupportTick = 0;
                double scavRange = def.range() + cachedChipMods.bonusRange + tech.rangeBonus() * 0.25;
                runScavengerVacuumAt(serverLevel, owner, this.position(), scavRange);
            }
            // Auto-unload Scavenger cargo when flying back close to owner
            if ("scavenger_aura_drone".equals(defPath) && this.tickCount % 20 == 0
                    && getCargoUsedSlots() > 0 && owner.level() == serverLevel && this.distanceToSqr(owner) <= 7.5 * 7.5) {
                int unloaded = unloadCargo(serverLevel, owner, true);
                if (unloaded > 0) {
                    TacticalNotice.send(owner, TacticalNotice.Kind.DONE,
                            Component.translatable("message.silence_turrets.drone_cargo_unloaded", unloaded));
                    if (!TurretConfig.muteTurretSounds()) {
                        serverLevel.playSound(null, owner.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                                SoundSource.PLAYERS, 0.5F, 1.4F);
                    }
                }
            }
            if (actionCooldown > 0) {
                actionCooldown--;
            }
            if ("scavenger_aura_drone".equals(defPath)) {
                if (pilotSession.primaryHeld) {
                    boolean mining = tickPilotedMining(serverLevel, owner, pilotSession, speedScale);
                    if (!mining && actionCooldown <= 0) {
                        clearMiningProgress(serverLevel);
                        int effCd = Math.max(3, (int) Math.round(def.cooldownTicks() / speedScale));
                        int usedCd = executePilotedPrimary(serverLevel, owner, def, tech, pilotSession, effCd);
                        if (usedCd > 0) {
                            actionCooldown = usedCd;
                        }
                    }
                } else {
                    clearMiningProgress(serverLevel);
                }
            } else if (actionCooldown <= 0 && pilotSession.primaryHeld) {
                int effCd = Math.max(3, (int) Math.round(def.cooldownTicks() / speedScale));
                int usedCd = executePilotedPrimary(serverLevel, owner, def, tech, pilotSession, effCd);
                if (usedCd > 0) {
                    actionCooldown = usedCd;
                }
            }
            return;
        }
        clearMiningProgress(serverLevel);
        // Autonomous Scavenger drones deliver buffered cargo back to owner or nearby Armory Bench
        if ("scavenger_aura_drone".equals(def.id().getPath()) && this.tickCount % 20 == 0 && getCargoUsedSlots() > 0) {
            boolean nearOwner = this.distanceToSqr(owner) <= 7.0 * 7.0;
            unloadCargo(serverLevel, owner, nearOwner);
        }
        if (podId != null && DronePilotManager.isPodPiloted(podId)) {
            UUID leadUuid = DronePilotManager.getPilotedDroneUuidForPod(podId);
            if (leadUuid != null && serverLevel.getEntity(leadUuid) instanceof CompanionDroneEntity lead && lead.isAlive()) {
                tickSwarmWingmanFlight(lead);
                return;
            }
        }

        // 2. Medic Repair Drone optional PlayerRevive emergency auto-rescue (runs every tick for smooth progress!)
        ServerPlayer activeRescuePatient = null;
        if ("medic_repair_drone".equals(def.id().getPath()) && PlayerReviveCompat.isLoaded()) {
            activeRescuePatient = tickMedicPlayerRevive(serverLevel, owner, def, tech, speedScale);
        } else {
            revivingPlayerUuid = null;
            reviveChannelTicks = 0;
        }

        // 3. Smooth world-space lazy-tether flight controller (with aim hover-lock & rescue swoop!)
        tickFlightControl(serverLevel, owner, activeRescuePatient);

        // 4. Execute role-specific combat / defense / utility AI
        if (activeRescuePatient != null) {
            return;
        }
        if (actionCooldown > 0) {
            actionCooldown--;
            return;
        }
        int effectiveCd = Math.max(3, (int) Math.round(def.cooldownTicks() / speedScale));

        boolean acted = tickArchetypeBehavior(serverLevel, owner, def, tech);
        if (acted) {
            actionCooldown = effectiveCd;
        }
    }

    private void emitMist() {
        Vec3 direction = shotVector();
        Vec3 forward = direction.normalize();
        Vec3 side = forward.cross(Math.abs(forward.y) > .94 ? new Vec3(1,0,0) : new Vec3(0,1,0)).normalize();
        Vec3 up = side.cross(forward);
        for (int i = 0; i < 15; i++) {
            double fraction = (i + 1) / 16.0;
            double angle = i * 2.4 + tickCount;
            Vec3 drift = side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
            Vec3 point = shotOrigin.add(0,.24,0).add(direction.scale(fraction))
                    .add(drift.scale(fraction * direction.length() * .19));
            Vec3 velocity = forward.scale(.12).add(drift.scale(.035));
            level().addParticle(i % 5 == 0 ? ParticleTypes.CLOUD : ParticleTypes.SNOWFLAKE,
                    point.x, point.y, point.z, velocity.x, velocity.y, velocity.z);
        }
    }

    private void tickClientParticles() {
        if (this.tickCount % 5 != 0) {
            return;
        }
        String path = getDefinition().id().getPath();
        if (path.equals("cryo_mist_drone") || (path.equals("prism_laser_drone") && isCryoVariant())) {
            this.level().addParticle(ParticleTypes.SNOWFLAKE,
                    this.getX() + (this.random.nextDouble() - 0.5) * 0.3,
                    this.getY() + 0.15,
                    this.getZ() + (this.random.nextDouble() - 0.5) * 0.3,
                    0.0, -0.02, 0.0);
        } else if (path.equals("explorer_utility_drone")) {
            this.level().addParticle(ParticleTypes.END_ROD,
                    this.getX() + (this.random.nextDouble() - 0.5) * 0.25,
                    this.getY() + 0.2,
                    this.getZ() + (this.random.nextDouble() - 0.5) * 0.25,
                    0.0, 0.01, 0.0);
        } else if (path.equals("medic_repair_drone")) {
            this.level().addParticle(ParticleTypes.HAPPY_VILLAGER,
                    this.getX() + (this.random.nextDouble() - 0.5) * 0.3,
                    this.getY() + 0.25,
                    this.getZ() + (this.random.nextDouble() - 0.5) * 0.3,
                    0.0, 0.02, 0.0);
        }
    }

    /**
     * World-space lazy-tether flight controller with 4-layer anti-stuck navigation:
     * 1. NEVER snaps to owner.yBodyRot when turning your head/body — turning to look at your drone leaves it right in front of you!
     * 2. Crosshair Gaze Hover-Lock: looking directly at the drone (or approaching with Shift / Chip / Wrench) gently brakes it at eye level!
     * 3. Safe-Air Target Projection + Doorway/Ceiling Evasion + Temporary Phase-Slip: if blocked by terrain/trees/doorframes for >0.9s,
     *    glides smoothly through the obstacle back into clear air near the owner instead of getting pinned.
     * 4. Tight 22m Safe-Air Warp Leash (well inside simulation distance) so drones never get abandoned in unloaded chunks!
     */
    private void tickFlightControl(ServerLevel level, ServerPlayer owner, @Nullable ServerPlayer rescuePatient) {
        DroneDefinition def = getDefinition();
        DroneOrder order = getOrder();
        if (DroneFormation.escort(level, owner, this)) {
            lastOwnerPos = owner.position();
            lastSelfPos = position();
            stuckTicks = phaseSlipTicks = 0;
            return;
        }

        // Measure owner's actual world-space horizontal travel (NOT head/body yaw!)
        Vec3 ownerPos = owner.position();
        Vec3 ownerMove = lastOwnerPos != null ? ownerPos.subtract(lastOwnerPos) : Vec3.ZERO;
        lastOwnerPos = ownerPos;
        double ownerHorizSpeed = Math.hypot(ownerMove.x, ownerMove.z);

        // Initialize world-space azimuth once on first tick behind owner's initial facing
        if (Double.isNaN(anchorAzimuthRad)) {
            int podSlot = ownerUuid != null && podId != null
                    ? CompanionDroneManager.getPodSlotIndex(ownerUuid, podId)
                    : 0;
            int totalPods = ownerUuid != null ? Math.max(1, CompanionDroneManager.countActivePods(ownerUuid)) : 1;
            double spread = totalPods == 1 ? 0.55 : ((podSlot - (totalPods - 1) * 0.5) * 1.15);
            anchorAzimuthRad = Math.toRadians(owner.yBodyRot + 180.0) + spread;
        }

        // Manage active phase-slip timer (restores solid collision as soon as drone is back in open air!)
        if (phaseSlipTicks > 0) {
            phaseSlipTicks--;
            this.noPhysics = true;
            if (this.tickCount % 3 == 0) {
                level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 0.25, this.getZ(),
                        1, 0.12, 0.12, 0.12, 0.01);
            }
            if (phaseSlipTicks == 0 && !isInSolidBlock(level, this.position())) {
                this.noPhysics = false;
            } else if (phaseSlipTicks == 0) {
                // Keep slipping a tiny bit longer until fully clear of blocks
                phaseSlipTicks = 6;
            }
        } else {
            this.noPhysics = false;
        }

        // Priority A: Medic Drone swooping directly above a downed PlayerRevive patient!
        if (rescuePatient != null) {
            if (this.distanceToSqr(rescuePatient) > 18.0 * 18.0) {
                warpSafelyNear(level, rescuePatient, def);
                return;
            }
            double bob = Math.sin(this.tickCount * 0.16) * 0.08;
            Vec3 desired = rescuePatient.position().add(0.0, 1.65 + bob, 0.0);
            steerWithObstacleAvoidance(level, rescuePatient, desired, 0.20, 0.68, true);
            faceTarget(rescuePatient.position());
            return;
        }

        // Rescue, manual flight and ship formation keep exclusive control of movement.
        if (order == DroneOrder.HOLD_POSITION && holdAnchor == null) holdAnchor = position();
        if (order == DroneOrder.HOLD_POSITION && evade(level, holdAnchor)) return;

        // Priority B: Crosshair Gaze Hover-Lock — makes aiming to install chips or recall effortless!
        if (tickCount - lastFieldHit > 15 && isOwnerFocusingDrone(owner)) {
            stuckTicks = 0;
            double bob = Math.sin((this.tickCount + swarmIndex * 7) * 0.09) * 0.05;
            double targetY = Math.clamp(this.getY(), owner.getY() + 1.15, owner.getY() + 2.15);
            // Gently lower high drones closer to comfortable eye-level while keeping horizontal X/Z rock-steady!
            double desiredY = Mth.lerp(0.08, targetY, owner.getY() + 1.50) + bob;
            Vec3 brakeVel = new Vec3(
                    this.getDeltaMovement().x * 0.55,
                    Math.clamp((desiredY - this.getY()) * 0.16, -0.14, 0.14),
                    this.getDeltaMovement().z * 0.55
            );
            this.setDeltaMovement(brakeVel);
            this.move(MoverType.SELF, brakeVel);
            faceTarget(owner.getEyePosition());
            lastSelfPos = this.position();
            return;
        }

        // Priority C: Hold Position order
        if (order == DroneOrder.HOLD_POSITION && holdAnchor != null) {
            stuckTicks = 0;
            double bob = Math.sin((this.tickCount + swarmIndex * 11) * 0.10) * 0.10;
            steerSmoothlyToward(holdAnchor.add(0.0, bob, 0.0), 0.14, 0.45, false);
            lastSelfPos = this.position();
            return;
        }

        // Priority D: Tight 22m safe-air warp leash (well inside simulation distance so drones NEVER unload & vanish!)
        double distToOwnerSqr = this.position().distanceToSqr(ownerPos);
        if (distToOwnerSqr > 22.0 * 22.0 || (stuckTicks >= 45 && distToOwnerSqr > 11.0 * 11.0)) {
            warpSafelyNear(level, owner, def);
            return;
        }

        int podSlot = ownerUuid != null && podId != null
                ? CompanionDroneManager.getPodSlotIndex(ownerUuid, podId)
                : 0;
        int totalPods = ownerUuid != null ? Math.max(1, CompanionDroneManager.countActivePods(ownerUuid)) : 1;
        double podSpread = totalPods == 1 ? 0.52 : ((podSlot - (totalPods - 1) * 0.5) * 1.15);

        // Only update world-space formation azimuth when the owner is actually moving across the world!
        if (ownerHorizSpeed > 0.065) {
            double behindTravelRad = Math.atan2(-ownerMove.z, -ownerMove.x) + podSpread;
            double diff = wrapRadians(behindTravelRad - anchorAzimuthRad);
            anchorAzimuthRad = wrapRadians(anchorAzimuthRad + diff * 0.08);
        }

        // Swarm micro-drones orbit slowly & gracefully around the owner
        if (def.swarmCount() > 1) {
            swarmPhaseRad = wrapRadians(swarmPhaseRad + 0.028);
        }

        double horizDist = Math.hypot(this.getX() - owner.getX(), this.getZ() - owner.getZ());
        double idealR = def.orbitRadius();
        double minComfort = Math.max(2.0, idealR - 0.85);
        double maxComfort = idealR + 1.45;
        double bob = Math.sin((this.tickCount + podSlot * 13 + swarmIndex * 7) * 0.095) * 0.13;

        Vec3 desired;
        boolean ownerIdle = ownerHorizSpeed < 0.04;
        if (ownerIdle && def.swarmCount() <= 1 && horizDist >= minComfort && horizDist <= maxComfort
                && Math.abs(this.getY() - (owner.getY() + def.orbitHeight())) < 1.8
                && !isInSolidBlock(level, this.position())) {
            // Comfort deadzone: stay calmly hovering in current world spot with subtle organic drift!
            double curAngle = Math.atan2(this.getZ() - owner.getZ(), this.getX() - owner.getX());
            anchorAzimuthRad = curAngle;
            desired = new Vec3(this.getX(), owner.getY() + def.orbitHeight() + bob, this.getZ());
        } else {
            double angle = anchorAzimuthRad + (def.swarmCount() > 1
                    ? swarmPhaseRad + (swarmIndex * (Math.PI * 2.0 / def.swarmCount()))
                    : 0.0);
            Vec3 candidate = new Vec3(
                    owner.getX() + Math.cos(angle) * idealR,
                    owner.getY() + def.orbitHeight() + bob,
                    owner.getZ() + Math.sin(angle) * idealR
            );
            // Project desired point into clear air so the drone never rams into walls/ceilings/doorframes!
            desired = findClearHoverSpot(level, owner, candidate, angle, def.orbitHeight() + bob);
        }

        // Soft drone-to-drone repulsion so multiple pods spread cleanly instead of stacking
        Vec3 repulsion = Vec3.ZERO;
        List<CompanionDroneEntity> neighbors = level.getEntitiesOfClass(
                CompanionDroneEntity.class, this.getBoundingBox().inflate(1.35), other -> other != this && other.isAlive());
        for (CompanionDroneEntity other : neighbors) {
            Vec3 away = this.position().subtract(other.position());
            double d = away.length();
            if (d > 0.01 && d < 1.35) {
                repulsion = repulsion.add(away.scale((1.35 - d) * 0.12 / d));
            }
        }
        desired = desired.add(repulsion);

        if (evade(level, desired)) return;
        double dist = desired.distanceTo(this.position());
        double gain = dist > 9.0 ? 0.24 : (ownerIdle ? 0.08 : 0.14);
        double maxSpeed = dist > 9.0 ? 1.15 : (ownerIdle ? 0.28 : 0.58);
        steerWithObstacleAvoidance(level, owner, desired, gain, maxSpeed, false);
    }

    /**
     * Public safe warp callable both from the drone's own flight controller and from
     * CompanionDroneManager's server-level watchdog (prevents drones from EVER being lost on /tp or fast travel!).
     */
    public void warpSafelyNear(ServerLevel level, ServerPlayer targetPlayer, DroneDefinition def) {
        double angle = Double.isNaN(anchorAzimuthRad)
                ? Math.toRadians(targetPlayer.yBodyRot + 180.0)
                : anchorAzimuthRad;
        Vec3 raw = new Vec3(
                targetPlayer.getX() + Math.cos(angle) * Math.min(2.4, def.orbitRadius()),
                targetPlayer.getY() + Math.min(1.85, def.orbitHeight()),
                targetPlayer.getZ() + Math.sin(angle) * Math.min(2.4, def.orbitRadius())
        );
        Vec3 safe = findClearHoverSpot(level, targetPlayer, raw, angle, 1.55);
        this.noPhysics = false;
        this.stuckTicks = 0;
        this.phaseSlipTicks = 0;
        this.setPos(safe.x, safe.y, safe.z);
        this.setDeltaMovement(Vec3.ZERO);
        this.lastSelfPos = safe;
        level.sendParticles(ParticleTypes.END_ROD, safe.x, safe.y + 0.3, safe.z, 8, 0.22, 0.22, 0.22, 0.03);
    }

    private Vec3 findClearHoverSpot(ServerLevel level, ServerPlayer anchor, Vec3 primary, double baseAngle, double desiredHeight) {
        if (!isInSolidBlock(level, primary)) {
            return primary;
        }
        // Try closer / doorway-friendly heights & angles around anchor
        double[] radii = { 1.65, 2.2, 1.15 };
        double[] heights = { Math.min(1.55, desiredHeight), 1.35, 2.15, 0.85 };
        double[] angleOffsets = { 0.0, 0.75, -0.75, 1.6, -1.6, Math.PI };
        for (double h : heights) {
            for (double r : radii) {
                for (double ao : angleOffsets) {
                    Vec3 pt = new Vec3(
                            anchor.getX() + Math.cos(baseAngle + ao) * r,
                            anchor.getY() + h,
                            anchor.getZ() + Math.sin(baseAngle + ao) * r
                    );
                    if (!isInSolidBlock(level, pt)) {
                        return pt;
                    }
                }
            }
        }
        // Guaranteed safe fallback: right around player's chest/head space (where player stands!)
        return anchor.position().add(0.0, 1.35, 0.0);
    }

    private boolean isInSolidBlock(ServerLevel level, Vec3 pos) {
        AABB testBox = this.getDimensions(this.getPose()).makeBoundingBox(pos);
        return !level.noCollision(this, testBox.deflate(0.06));
    }

    private void steerWithObstacleAvoidance(ServerLevel level, ServerPlayer anchor, Vec3 desired,
                                            double gain, double maxSpeed, boolean keepFacing) {
        Vec3 before = this.position();
        double distToGoal = desired.distanceTo(before);
        double movedLastTick = lastSelfPos != null ? before.distanceTo(lastSelfPos) : 1.0;

        boolean blocked = this.horizontalCollision || this.verticalCollision || isInSolidBlock(level, before);
        if (distToGoal > 2.0 && (blocked || movedLastTick < 0.045)) {
            stuckTicks++;
        } else if (distToGoal <= 1.8 && !blocked) {
            stuckTicks = Math.max(0, stuckTicks - 3);
        } else {
            stuckTicks = Math.max(0, stuckTicks - 1);
        }

        // Engage temporary phase-slip if stuck on terrain/trees/doorways for ~0.9s!
        if (stuckTicks >= 18 && phaseSlipTicks <= 0) {
            phaseSlipTicks = 28;
            this.noPhysics = true;
        }

        Vec3 targetGoal = desired;
        if (!this.noPhysics && blocked && distToGoal > 1.8) {
            // Smart doorway/tree evasion: if ceiling above is open, climb over; if under ceiling/doorway, duck to owner's eye corridor!
            Vec3 above = before.add(0.0, 1.05, 0.0);
            if (!isInSolidBlock(level, above) && !this.verticalCollision) {
                targetGoal = desired.add(0.0, 1.25, 0.0);
            } else {
                // Duck smoothly toward owner's doorway height (owner.y + 1.2)
                targetGoal = new Vec3(anchor.getX(), anchor.getY() + 1.2, anchor.getZ());
            }
        }

        steerSmoothlyToward(targetGoal, this.noPhysics ? Math.max(0.20, gain) : gain,
                this.noPhysics ? Math.max(0.62, maxSpeed) : maxSpeed, keepFacing);
        lastSelfPos = this.position();
    }

    private boolean evade(ServerLevel level, Vec3 anchor) {
        Vec3 goal = evasion.steer(level, this, anchor, TurretConfig.droneEvasionRadius());
        if (goal == null) return false;
        stuckTicks = 0;
        Vec3 velocity = getDeltaMovement().scale(.32).add(goal.subtract(position()).scale(.34));
        if (velocity.lengthSqr() > .65 * .65) velocity = velocity.normalize().scale(.65);
        setDeltaMovement(velocity);
        move(MoverType.SELF, velocity);
        lastSelfPos = position();
        return true;
    }

    private boolean isOwnerFocusingDrone(ServerPlayer owner) {
        double distSqr = this.distanceToSqr(owner);
        if (distSqr > 7.5 * 7.5) {
            return false;
        }
        Vec3 eye = owner.getEyePosition();
        Vec3 toDrone = this.getBoundingBox().getCenter().subtract(eye);
        double len = toDrone.length();
        if (len < 0.01) {
            return true;
        }
        double lookDot = owner.getLookAngle().normalize().dot(toDrone.scale(1.0 / len));
        ItemStack main = owner.getMainHandItem();
        return distSqr <= 5.2 * 5.2 && lookDot > 0.60 && (owner.isShiftKeyDown() && main.isEmpty()
                || main.getItem() instanceof ITurretModule || main.getItem() instanceof TurretToolItem
                || getDefinition() == DroneDefinitions.MEDIC_REPAIR_DRONE && FieldRepair.accepts(main));
    }

    private void steerSmoothlyToward(Vec3 desired, double gain, double maxSpeed, boolean keepFacing) {
        Vec3 toDesired = desired.subtract(this.position());
        Vec3 nextVel = this.getDeltaMovement().scale(0.76).add(toDesired.scale(gain));
        if (nextVel.lengthSqr() > maxSpeed * maxSpeed) {
            nextVel = nextVel.normalize().scale(maxSpeed);
        }
        if (!this.noPhysics && this.horizontalCollision && !this.verticalCollision) {
            nextVel = nextVel.add(0.0, 0.10, 0.0);
        }
        this.setDeltaMovement(nextVel);
        this.move(MoverType.SELF, nextVel);

        if (!keepFacing && nextVel.horizontalDistanceSqr() > 0.004) {
            float yaw = (float) (Mth.atan2(nextVel.z, nextVel.x) * (180.0 / Math.PI)) - 90.0F;
            this.setYRot(yaw);
            this.yBodyRot = yaw;
            this.yHeadRot = yaw;
        }
    }

    private static double wrapRadians(double rad) {
        while (rad > Math.PI) rad -= Math.PI * 2.0;
        while (rad < -Math.PI) rad += Math.PI * 2.0;
        return rad;
    }

    /**
     * Optional PlayerRevive integration for Medic Repair Drone:
     * Detects downed owner (highest priority) or nearby downed allied players, swoops overhead,
     * locks a 3D emerald defibrillation beam, mirrors live progress to PlayerRevive's HUD,
     * and performs an official PlayerRevive revival!
     */
    @Nullable
    private ServerPlayer tickMedicPlayerRevive(ServerLevel level, ServerPlayer owner, DroneDefinition def,
                                               TurretTechSavedData tech, double speedScale) {
        if (reviveCooldownTicks > 0) {
            revivingPlayerUuid = null;
            reviveChannelTicks = 0;
            return null;
        }
        double rescueRange = def.range() + 4.0 + cachedChipMods.bonusRange + tech.rangeBonus() * 0.25;
        ServerPlayer patient = null;
        if (owner.isAlive() && PlayerReviveCompat.isBleeding(owner)) {
            patient = owner;
        } else {
            AABB scan = this.getBoundingBox().inflate(rescueRange);
            patient = level.getEntitiesOfClass(ServerPlayer.class, scan,
                            p -> p.isAlive() && !p.isSpectator()
                                    && (owner.getTeam() == null || owner.isAlliedTo(p))
                                    && PlayerReviveCompat.isBleeding(p))
                    .stream()
                    .min(Comparator.comparingDouble(p -> p.distanceToSqr(this)))
                    .orElse(null);
        }

        if (patient == null) {
            revivingPlayerUuid = null;
            reviveChannelTicks = 0;
            return null;
        }

        if (!patient.getUUID().equals(revivingPlayerUuid)) {
            revivingPlayerUuid = patient.getUUID();
            reviveChannelTicks = 0;
            TacticalNotice.send(patient, TacticalNotice.Kind.HINT,
                    Component.translatable("message.silence_turrets.drone_reviving", getDisplayName()));
        }

        // Wait until within 4.5 blocks to begin active defibrillation channel
        if (this.distanceToSqr(patient) > 4.5 * 4.5) {
            setBeamVisual(patient.getId(), 0x50FFAA, 6);
            return patient;
        }

        int requiredTicks = Math.max(45, (int) Math.round(100.0 / Math.min(2.2, speedScale)));
        reviveChannelTicks++;
        float fraction = Math.min(1.0F, reviveChannelTicks / (float) requiredTicks);

        setBeamVisual(patient.getId(), 0x50FFAA, 8);
        if (this.tickCount % 4 == 0) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    patient.getX(), patient.getY() + 0.65, patient.getZ(),
                    3, 0.35, 0.25, 0.35, 0.03);
            level.sendParticles(ParticleTypes.END_ROD,
                    patient.getX(), patient.getY() + 0.55, patient.getZ(),
                    2, 0.25, 0.35, 0.25, 0.02);
        }
        if (this.tickCount % 18 == 0 && !TurretConfig.muteTurretSounds()) {
            level.playSound(null, patient.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 0.65F, 1.15F + fraction * 0.65F);
        }
        if (cachedChipMods.energyShield && this.tickCount % 20 == 0) {
            patient.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 30, 0, true, false));
        }

        boolean revived = PlayerReviveCompat.advanceDroneRevive(patient, fraction, this.tickCount % 4 == 0);
        if (revived) {
            patient.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 1, true, false));
            patient.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 140,
                    cachedChipMods.energyShield ? 1 : 0, true, false));
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                    patient.getX(), patient.getY() + 1.0, patient.getZ(),
                    24, 0.5, 0.6, 0.5, 0.22);
            level.sendParticles(ParticleTypes.HEART,
                    patient.getX(), patient.getY() + 1.4, patient.getZ(),
                    8, 0.4, 0.3, 0.4, 0.04);
            if (!TurretConfig.muteTurretSounds()) {
                level.playSound(null, patient.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                        SoundSource.PLAYERS, 0.8F, 1.35F);
            }
            TacticalNotice.send(patient, TacticalNotice.Kind.DONE,
                    Component.translatable("message.silence_turrets.drone_revived_player", getDisplayName()));
            if (patient != owner) {
                TacticalNotice.send(owner, TacticalNotice.Kind.DONE,
                        Component.translatable("message.silence_turrets.drone_revived_ally",
                                getDisplayName(), patient.getDisplayName()));
            }
            revivingPlayerUuid = null;
            reviveChannelTicks = 0;
            reviveCooldownTicks = 120; // 6s defibrillator capacitor recharge
            return null;
        }
        return patient;
    }

    private boolean tickArchetypeBehavior(ServerLevel level, @Nullable ServerPlayer owner, DroneDefinition def, TurretTechSavedData tech) {
        String path = def.id().getPath();
        boolean combatAllowed = getOrder() != DroneOrder.PASSIVE_FOLLOW;
        double range = def.range() + cachedChipMods.bonusRange + tech.rangeBonus() * 0.25;
        double dmgScale = Math.max(0.3, 1.0 + (tech.damageMultiplier() - 1.0) * 0.6 + cachedChipMods.additiveDamage)
                * cachedChipMods.multDamage;
        float effDmg = (float) Math.max(0.5, def.baseDamage() * dmgScale);

        if (combatAllowed && (def.role() == com.silenceturrets.drone.DroneRole.OFFENSE
                || def.role() == com.silenceturrets.drone.DroneRole.SWARM)
                && Retaliation.fire(level, ownerUuid, this, range, effDmg)) return true;
        if (owner != null && owner.isPassenger() && getOrder() == DroneOrder.FOLLOW_GUARD
                && DroneFormation.ship(owner) != null) {
            var net = StationNetwork.get(level.getServer());
            if (net.guard().defend(level, owner, this, effDmg, net.rules())) return true;
        }
        return switch (path) {
            case "assault_hummingbird" -> combatAllowed && runAssaultHummingbird(level, owner, range, effDmg);
            case "prism_laser_drone" -> combatAllowed && runPrismLaser(level, owner, range, effDmg);
            case "cryo_mist_drone" -> runCryoMist(level, owner, range, effDmg, combatAllowed);
            case "micro_swarm_pod" -> combatAllowed && runMicroSwarm(level, owner, range, effDmg);
            case "medic_repair_drone" -> runMedicRepair(level, owner, range, def.baseDamage());
            case "aegis_interceptor_drone" -> {
                if (owner != null) yield runAegisInterceptor(level, owner, range);
                runAegisInterceptorAt(level, null, position(), range);
                yield true;
            }
            case "explorer_utility_drone" -> owner != null && runExplorerUtility(level, owner);
            case "scavenger_aura_drone" -> {
                if (owner != null) yield runScavengerAura(level, owner, range);
                runScavengerVacuumAt(level, null, position(), range);
                yield true;
            }
            default -> false;
        };
    }

    @Nullable
    private LivingEntity findPriorityEnemy(ServerLevel level, ServerPlayer owner, double range, int splitIndex) {
        AABB box = this.getBoundingBox().inflate(range);
        List<LivingEntity> hostiles = level.getEntitiesOfClass(LivingEntity.class, box, this::isValidEnemy);
        if (hostiles.isEmpty()) {
            return null;
        }
        // 1. Respect owner's Laser Target Designator priority!
        for (LivingEntity h : hostiles) {
            if (LaserDesignatorTracker.isDesignated(h)) {
                evasion.tracking(h, tickCount);
                return h;
            }
        }
        hostiles.sort(Comparator.comparingDouble(e -> e.distanceToSqr(owner == null ? this : owner)));
        var target = hostiles.get(splitIndex % hostiles.size());
        evasion.tracking(target, tickCount);
        return target;
    }

    boolean isValidEnemy(LivingEntity e) {
        if (!e.isAlive() || com.silenceturrets.turret.ai.TurretTargeting.isProtectedAlly(e)) {
            return false;
        }
        if (e instanceof BaseTurretEntity bt) {
            return bt.getDefinition().hostile();
        }
        return e instanceof Enemy;
    }

    private void faceTarget(Vec3 targetPos) {
        Vec3 delta = targetPos.subtract(this.position());
        float yaw = (float) (Mth.atan2(delta.z, delta.x) * (180.0 / Math.PI)) - 90.0F;
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
    }

    // 1. Assault Hummingbird: rapid kinetic rounds with full chip synergy!
    private boolean runAssaultHummingbird(ServerLevel level, ServerPlayer owner, double range, float dmg) {
        LivingEntity target = findPriorityEnemy(level, owner, range, 0);
        if (target == null) return false;
        Vec3 muzzle = this.position().add(0.0, 0.25, 0.0);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(muzzle);
        faceTarget(target.position());

        int count = cachedChipMods.multishot ? 3 : 1;
        for (int i = 0; i < count; i++) {
            double spread = count == 1 ? 0.0 : (i - 1) * 0.11;
            Vec3 dir = aim.normalize();
            Vec3 side = new Vec3(-dir.z, 0.0, dir.x).scale(spread);
            Vec3 shotDir = dir.add(side);
            TurretProjectileEntity proj = TurretProjectileEntity.create(level, this, muzzle.x, muzzle.y, muzzle.z)
                    .setStyle(cachedChipMods.lightningChainCount > 0 ? ProjectileStyle.ELECTRO_BOLT : ProjectileStyle.BOLT)
                    .configure(dmg, cachedChipMods.bonusKnockback, cachedChipMods.pierce,
                            (float) cachedChipMods.explosiveRatio, cachedChipMods.fireSeconds,
                            cachedChipMods.dryIceLevel, cachedChipMods.frailtyPercent, 0,
                            0, cachedChipMods.lifesteal)
                    .setMaxLifeTicks(42);
            if (cachedChipMods.lightningChainCount > 0) {
                proj.setElectricProfile(cachedChipMods.paralysisBonus, cachedChipMods.lightningChainCount, 15.0, 10, 0);
            }
            proj.shoot(shotDir.x, shotDir.y, shotDir.z, 2.1F, cachedChipMods.spreadDegrees);
            level.addFreshEntity(proj);
        }
        if (!TurretConfig.muteTurretSounds()) {
            level.playSound(null, this.blockPosition(), SoundEvents.CROSSBOW_SHOOT, SoundSource.NEUTRAL, 0.45F, 1.65F);
        }
        return true;
    }

    // 2. Prism Laser Drone: continuous ramping thermal/cryo beam with 3D beam render!
    private boolean runPrismLaser(ServerLevel level, ServerPlayer owner, double range, float baseDmg) {
        LivingEntity target = findPriorityEnemy(level, owner, range, 0);
        if (target == null) {
            laserLockTargetId = -1;
            laserLockTicks = 0;
            return false;
        }
        if (target.getId() == laserLockTargetId) {
            laserLockTicks = Math.min(80, laserLockTicks + 8);
        } else {
            laserLockTargetId = target.getId();
            laserLockTicks = 0;
        }
        float rampMult = 1.0F + (laserLockTicks / 80.0F) * 1.55F; // up to 2.55x sustained beam!
        float finalDmg = baseDmg * rampMult;
        boolean cryo = isCryoVariant();
        faceTarget(target.position());

        target.setInvulnerableTime(0);
        if (target.hurtServer(level, cryo ? new DamageSource(level.damageSources().freeze().typeHolder(), this) : level.damageSources().inFire(), finalDmg)) {
            com.silenceturrets.turret.combat.CombatKillTracker.recordAllyHit(level, target);
            if (cryo) {
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 1));
                target.setTicksFrozen(Math.min(target.getTicksRequiredToFreeze() + 40, target.getTicksFrozen() + 30));
            } else {
                target.igniteForSeconds(3.0F);
            }
            if (owner != null && cachedChipMods.lifesteal > 0.0) {
                owner.heal((float) (cachedChipMods.lifesteal * 0.45));
            }
            ElementalReactionHandler.tryReact(level, null, target, finalDmg,
                    cryo ? ElementalReactionHandler.Element.CRYO : ElementalReactionHandler.Element.FIRE);
        }
        setBeamVisual(target.getId(), cryo ? 0x52E6FF : 0xFF8C2E, 14);
        level.sendParticles(cryo ? ParticleTypes.SNOWFLAKE : ParticleTypes.FLAME,
                target.getX(), target.getY() + target.getBbHeight() * 0.55, target.getZ(),
                4, 0.2, 0.2, 0.2, 0.03);
        if (!TurretConfig.muteTurretSounds() && this.tickCount % 16 == 0) {
            level.playSound(null, this.blockPosition(), SoundEvents.BEACON_AMBIENT, SoundSource.NEUTRAL, 0.35F, cryo ? 1.85F : 1.45F);
        }
        return true;
    }

    // 3. Cryo Mist Drone: 3D freezing cone spray + extinguishes fire on owner!
    private boolean runCryoMist(ServerLevel level, ServerPlayer owner, double range, float dmg, boolean combatAllowed) {
        if (owner != null && owner.isOnFire()) {
            owner.clearFire();
            level.sendParticles(ParticleTypes.SNOWFLAKE, owner.getX(), owner.getY() + 1.0, owner.getZ(),
                    10, 0.4, 0.5, 0.4, 0.04);
        }
        if (!combatAllowed) return false;
        LivingEntity primary = findPriorityEnemy(level, owner, range, 0);
        if (primary == null) return false;
        Vec3 origin = this.position().add(0.0, 0.25, 0.0);
        Vec3 forward = primary.getBoundingBox().getCenter().subtract(origin).normalize();
        faceTarget(primary.position());

        // Cone mist visual particles
        showShot(Shot.MIST, origin.add(forward.scale(Math.min(range, 8.5))));

        // Hit all hostiles inside 35-degree cone
        AABB box = this.getBoundingBox().inflate(range);
        for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, box, this::isValidEnemy)) {
            Vec3 toMob = mob.getBoundingBox().getCenter().subtract(origin);
            double d = toMob.length();
            if (d > range || d < 0.01) continue;
            if (toMob.scale(1.0 / d).dot(forward) < 0.78) continue;
            mob.setInvulnerableTime(0);
            if (mob.hurtServer(level, new DamageSource(level.damageSources().freeze().typeHolder(), this), dmg)) {
                com.silenceturrets.turret.combat.CombatKillTracker.recordAllyHit(level, mob);
                mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 70, 1));
                if (ModContent.HYPOTHERMIA != null) {
                    mob.addEffect(new MobEffectInstance(ModContent.HYPOTHERMIA, 80, 0));
                }
                if (ModContent.FRAILTY != null) {
                    mob.addEffect(new MobEffectInstance(ModContent.FRAILTY, 80, 1));
                }
                ElementalReactionHandler.tryReact(level, null, mob, dmg, ElementalReactionHandler.Element.CRYO);
            }
        }
        if (!TurretConfig.muteTurretSounds()) {
            level.playSound(null, this.blockPosition(), SoundEvents.POWDER_SNOW.placeSound().orElseThrow().value(), SoundSource.NEUTRAL, 0.55F, 1.55F);
        }
        return true;
    }

    // 4. Micro Swarm Pod: 3 synchronized orbiting wasps splitting or focusing fire!
    private boolean runMicroSwarm(ServerLevel level, ServerPlayer owner, double range, float dmg) {
        LivingEntity target = findPriorityEnemy(level, owner, range, swarmIndex);
        if (target == null) return false;
        Vec3 muzzle = this.position().add(0.0, 0.22, 0.0);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(muzzle);
        faceTarget(target.position());

        TurretProjectileEntity bolt = TurretProjectileEntity.create(level, this, muzzle.x, muzzle.y, muzzle.z)
                .setStyle(cachedChipMods.lightningChainCount > 0 ? ProjectileStyle.ELECTRO_BOLT : ProjectileStyle.DART)
                .configure(dmg, 0, cachedChipMods.pierce, (float) cachedChipMods.explosiveRatio,
                        cachedChipMods.fireSeconds, cachedChipMods.dryIceLevel, cachedChipMods.frailtyPercent,
                        0, 0, cachedChipMods.lifesteal)
                .setMaxLifeTicks(40);
        if (cachedChipMods.lightningChainCount > 0) {
            bolt.setElectricProfile(cachedChipMods.paralysisBonus, cachedChipMods.lightningChainCount, 15.0, 10, 0);
        }
        bolt.shoot(aim.x, aim.y, aim.z, 1.95F, 2.5F);
        level.addFreshEntity(bolt);
        if (!TurretConfig.muteTurretSounds() && swarmIndex == 0) {
            level.playSound(null, this.blockPosition(), SoundEvents.BEE_STING, SoundSource.NEUTRAL, 0.45F, 1.75F);
        }
        return true;
    }

    // 5. Medic Repair Drone: heals owner (emergency burst <35% HP) + heals friendly turrets!
    private boolean runMedicRepair(ServerLevel level, ServerPlayer owner, double range, double baseHeal) {
        float healAmt = (float) Math.max(1.5, baseHeal * (1.0 + cachedChipMods.additiveDamage * 0.5));
        if (owner != null && cachedChipMods.energyShield) {
            shieldPulseTicks++;
            if (shieldPulseTicks >= 6) {
                shieldPulseTicks = 0;
                owner.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 0, true, false));
            }
        }
        // Priority 1: Emergency burst if owner < 35% HP
        if (owner != null && owner.getHealth() < owner.getMaxHealth() * 0.35F) {
            owner.heal(healAmt * 2.2F);
            owner.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 1, true, false));
            setBeamVisual(owner.getId(), 0x45F096, 18);
            level.sendParticles(ParticleTypes.HEART, owner.getX(), owner.getY() + 1.4, owner.getZ(), 5, 0.3, 0.3, 0.3, 0.03);
            if (!TurretConfig.muteTurretSounds()) {
                level.playSound(null, owner.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.6F, 1.4F);
            }
            return true;
        }
        // Priority 2: Heal owner if missing HP
        if (owner != null && owner.getHealth() < owner.getMaxHealth() - 0.4F) {
            owner.heal(healAmt);
            setBeamVisual(owner.getId(), 0x45F096, 16);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, owner.getX(), owner.getY() + 1.2, owner.getZ(), 4, 0.3, 0.3, 0.3, 0.03);
            return true;
        }
        // Priority 3: Heal wounded friendly turrets within range!
        AABB area = this.getBoundingBox().inflate(range);
        BaseTurretEntity wounded = level.getEntitiesOfClass(BaseTurretEntity.class, area,
                        t -> t.isAlive() && !t.getDefinition().hostile() && !t.getDefinition().trainingDummy()
                                && t.getHealth() < t.getMaxHealth() - 0.5F)
                .stream()
                .min(Comparator.comparingDouble(LivingEntity::getHealth))
                .orElse(null);
        if (wounded != null) {
            wounded.heal(healAmt * 1.6F);
            setBeamVisual(wounded.getId(), 0x45F096, 16);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, wounded.getX(), wounded.getY() + 1.0, wounded.getZ(), 4, 0.25, 0.25, 0.25, 0.03);
            return true;
        }
        return false;
    }

    // 6. Aegis Interceptor Drone: Active CIWS laser intercepting hostile projectiles!
    private boolean runAegisInterceptor(ServerLevel level, ServerPlayer owner, double range) {
        shieldPulseTicks++;
        if (shieldPulseTicks >= 24) { // ~6s periodic protection pulse
            shieldPulseTicks = 0;
            owner.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 80, 0, true, false));
            if (cachedChipMods.energyShield) {
                owner.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 120, 0, true, false));
            }
        }
        AABB scan = owner.getBoundingBox().inflate(range);
        List<Projectile> threats = level.getEntitiesOfClass(Projectile.class, scan, proj -> {
            if (!proj.isAlive()) return false;
            Entity shooter = proj.getOwner();
            if (shooter == owner) return false;
            if (proj instanceof TurretProjectileEntity tp) {
                return tp.isShooterHostile();
            }
            if (proj instanceof AbstractArrow arrow) {
                return !arrow.onGround() && !(shooter instanceof Player);
            }
            return proj instanceof AbstractHurtingProjectile || proj instanceof ShulkerBullet;
        });
        if (threats.isEmpty()) {
            return false;
        }
        Projectile threat = threats.stream().min(Comparator.comparingDouble(p -> p.distanceToSqr(owner))).orElse(null);
        if (threat == null) return false;

        Vec3 to = threat.position();
        faceTarget(to);
        showShot(Shot.INTERCEPT, to);
        level.sendParticles(ParticleTypes.CRIT, to.x, to.y, to.z, 8, 0.2, 0.2, 0.2, 0.08);
        threat.discard();
        if (!TurretConfig.muteTurretSounds()) {
            level.playSound(null, BlockPos.containing(to), SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, 0.55F, 1.75F);
        }
        return true;
    }

    // 7. Explorer Utility Drone: Context-adaptive Water Breathing / Night Vision / Haste II!
    private boolean runExplorerUtility(ServerLevel level, ServerPlayer owner) {
        boolean applied = false;
        if (owner.isUnderWater() || owner.isInWater()) {
            owner.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 100, 0, true, false));
            owner.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 100, 0, true, false));
            applied = true;
        }
        if (level.getMaxLocalRawBrightness(owner.blockPosition()) <= 7) {
            owner.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false));
            applied = true;
        }
        ItemStack main = owner.getMainHandItem();
        if (!main.isEmpty()) {
            String path = BuiltInRegistries.ITEM.getKey(main.getItem()).getPath();
            if (path.contains("pickaxe") || path.contains("shovel") || path.contains("axe") || path.contains("hoe")) {
                owner.addEffect(new MobEffectInstance(MobEffects.HASTE, 60, 1, true, false));
                applied = true;
            }
        }
        return applied;
    }

    // 8. Scavenger Aura Drone: 9m ItemEntity + ExperienceOrb vacuum + Speed I aura!
    private boolean runScavengerAura(ServerLevel level, ServerPlayer owner, double range) {
        if (this.tickCount % 40 == 0) {
            owner.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 0, true, false));
        }
        AABB box = owner.getBoundingBox().inflate(range);
        boolean pulled = false;
        for (ItemEntity itemEntity : level.getEntitiesOfClass(ItemEntity.class, box,
                ie -> ie.isAlive() && !ie.getItem().isEmpty() && !ie.hasPickUpDelay())) {
            ItemStack stack = itemEntity.getItem();
            int before = stack.getCount();
            if (owner.getInventory().add(stack)) {
                stack.setCount(0);
            } else if (!stack.isEmpty()) {
                ArmoryLogisticsBlockEntity.tryRouteNearbyLoot(level, owner.position(), stack);
            }
            if (stack.getCount() < before) {
                pulled = true;
                Vec3 from = itemEntity.position().add(0.0, 0.25, 0.0);
                Vec3 to = this.position().add(0.0, 0.25, 0.0);
                for (int s = 1; s <= 4; s++) {
                    Vec3 p = from.lerp(to, s / 4.0);
                    level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
                }
                if (stack.isEmpty()) {
                    itemEntity.discard();
                } else {
                    itemEntity.setItem(stack);
                }
            }
        }
        for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, box, Entity::isAlive)) {
            Vec3 pull = owner.position().add(0.0, 0.8, 0.0).subtract(orb.position());
            if (pull.lengthSqr() > 0.25) {
                orb.setDeltaMovement(pull.normalize().scale(0.55));
                pulled = true;
            }
        }
        return pulled;
    }

    // =========================================================================
    // Manual FPV Piloting: Flight, Wingman Formation, Primary/Secondary/Designate
    // =========================================================================

    private void tickPilotedFlight(ServerLevel level, DroneDefinition def, DronePilotManager.PilotSession session) {
        DronePilotProfile profile = DronePilotProfile.forDefinition(def);
        this.noPhysics = false;
        this.stuckTicks = 0;
        this.phaseSlipTicks = 0;

        Flight.Input input = session.beginStep();
        entityData.set(DATA_BANK, session.roll);
        float yaw = session.yaw;
        float pitch = session.pitch;
        this.setYRot(yaw);
        this.yRotO = yaw;
        this.yBodyRot = yaw;
        this.yBodyRotO = yaw;
        this.yHeadRot = yaw;
        this.yHeadRotO = yaw;
        this.setXRot(pitch);
        this.xRotO = pitch;

        Flight.Motion motion = Flight.step(new Flight.Motion(getDeltaMovement(), session.throttle),
                input, profile.maxSpeed(), profile.accel(), isInWater() && !profile.underwaterBoost());
        session.throttle = motion.throttle();
        Vec3 vel = motion.velocity();
        this.setDeltaMovement(vel);
        var before = chunkPosition();
        this.move(MoverType.SELF, vel);
        // A drone leaving the ticking area may not get another entity tick until the ticket moves.
        if (session.feed != null && (tickCount % 5 == 0 || !before.equals(chunkPosition())))
            StationNetwork.get(level.getServer()).observe(level, this);
        this.holdAnchor = this.position();
        lastSelfPos = this.position();
    }

    private void tickSwarmWingmanFlight(CompanionDroneEntity lead) {
        this.noPhysics = false;
        double yawRad = Math.toRadians(lead.getYRot());
        Vec3 back = new Vec3(Math.sin(yawRad), 0.0, -Math.cos(yawRad));
        Vec3 right = new Vec3(-Math.cos(yawRad), 0.0, -Math.sin(yawRad));
        double sideSign = (swarmIndex % 2 == 1) ? -1.0 : 1.0;
        double rankOffset = swarmIndex <= 2 ? 1.0 : 1.65;
        Vec3 desired = lead.position()
                .add(back.scale(0.95 * rankOffset))
                .add(right.scale(sideSign * 1.35))
                .add(0.0, 0.25 + Math.sin((this.tickCount + swarmIndex * 9) * 0.14) * 0.08, 0.0);
        if (this.distanceToSqr(lead) > 18.0 * 18.0) {
            this.setPos(desired.x, desired.y, desired.z);
            this.setDeltaMovement(Vec3.ZERO);
        } else {
            steerSmoothlyToward(desired, 0.22, 0.72, true);
        }
        float yaw = lead.getYRot();
        float pitch = lead.getXRot();
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
        this.setXRot(pitch);
    }

    private Vec3 getPilotEyePos() {
        return this.position().add(0.0, 0.34, 0.0);
    }

    private static Vec3 getPilotLookVec(float yaw, float pitch) {
        return Vec3.directionFromRotation(pitch, yaw).normalize();
    }

    private Vec3 getPilotAimPoint(ServerLevel level, DronePilotManager.PilotSession session, double maxDist) {
        Vec3 eye = getPilotEyePos();
        Vec3 look = getPilotLookVec(session.yaw, session.pitch);
        Vec3 end = eye.add(look.scale(maxDist));
        BlockHitResult blockHit = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, this));
        Vec3 effectiveEnd = blockHit.getType() == HitResult.Type.MISS ? end : blockHit.getLocation();

        AABB search = new AABB(eye, effectiveEnd).inflate(1.2);
        LivingEntity bestEntity = null;
        Vec3 bestHit = effectiveEnd;
        double bestDistSq = eye.distanceToSqr(effectiveEnd);
        for (LivingEntity cand : level.getEntitiesOfClass(LivingEntity.class, search,
                e -> e != this && e.isAlive() && isValidEnemy(e))) {
            Optional<Vec3> hit = cand.getBoundingBox().inflate(0.45).clip(eye, effectiveEnd);
            if (hit.isPresent()) {
                double d2 = eye.distanceToSqr(hit.get());
                if (d2 < bestDistSq) {
                    bestDistSq = d2;
                    bestHit = hit.get();
                    bestEntity = cand;
                }
            }
        }
        return bestEntity != null ? bestEntity.getBoundingBox().getCenter() : bestHit;
    }

    @Nullable
    private LivingEntity raycastPilotEntity(ServerLevel level, DronePilotManager.PilotSession session,
                                            double maxDist, Predicate<LivingEntity> filter) {
        Vec3 eye = getPilotEyePos();
        Vec3 look = getPilotLookVec(session.yaw, session.pitch);
        Vec3 end = eye.add(look.scale(maxDist));
        BlockHitResult blockHit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 effectiveEnd = blockHit.getType() == HitResult.Type.MISS ? end : blockHit.getLocation();

        AABB search = new AABB(eye, effectiveEnd).inflate(1.4);
        LivingEntity best = null;
        double bestDistSq = eye.distanceToSqr(effectiveEnd);
        for (LivingEntity cand : level.getEntitiesOfClass(LivingEntity.class, search, filter)) {
            if (cand == this || !cand.isAlive()) {
                continue;
            }
            Optional<Vec3> hit = cand.getBoundingBox().inflate(0.55).clip(eye, effectiveEnd);
            if (hit.isPresent()) {
                double d2 = eye.distanceToSqr(hit.get());
                if (d2 < bestDistSq) {
                    bestDistSq = d2;
                    best = cand;
                }
            }
        }
        return best;
    }

    private int executePilotedPrimary(ServerLevel level, ServerPlayer owner, DroneDefinition def,
                                      TurretTechSavedData tech, DronePilotManager.PilotSession session, int baseCooldown) {
        String path = def.id().getPath();
        double range = def.range() + cachedChipMods.bonusRange + tech.rangeBonus() * 0.25;
        double dmgScale = Math.max(0.3, 1.0 + (tech.damageMultiplier() - 1.0) * 0.6 + cachedChipMods.additiveDamage)
                * cachedChipMods.multDamage;
        float effDmg = (float) Math.max(0.5, def.baseDamage() * dmgScale);
        Vec3 eye = getPilotEyePos();
        Vec3 look = getPilotLookVec(session.yaw, session.pitch);

        switch (path) {
            case "assault_hummingbird" -> {
                fireKineticShot(level, eye, look, effDmg, 0.0F, false);
                if (!TurretConfig.muteTurretSounds()) {
                    level.playSound(null, this.blockPosition(), SoundEvents.CROSSBOW_SHOOT, SoundSource.NEUTRAL, 0.45F, 1.65F);
                }
                return baseCooldown;
            }
            case "prism_laser_drone" -> {
                firePrismLaserManual(level, owner, session, range + 4.0, effDmg, 1.0F);
                return baseCooldown;
            }
            case "cryo_mist_drone" -> {
                fireCryoConeManual(level, eye, look, range, effDmg);
                return baseCooldown;
            }
            case "micro_swarm_pod" -> {
                Vec3 aimPoint = getPilotAimPoint(level, session, range + 6.0);
                fireSwarmBoltAt(level, aimPoint, effDmg, 2.0F);
                for (CompanionDroneEntity sibling : getPodSiblings(level)) {
                    if (sibling != this && sibling.isAlive()) {
                        sibling.fireSwarmBoltAt(level, aimPoint, effDmg, 2.4F);
                    }
                }
                if (!TurretConfig.muteTurretSounds()) {
                    level.playSound(null, this.blockPosition(), SoundEvents.BEE_STING, SoundSource.NEUTRAL, 0.45F, 1.75F);
                }
                return baseCooldown;
            }
            case "medic_repair_drone" -> {
                LivingEntity ally = raycastPilotEntity(level, session, range + 3.0, e -> {
                    if (e == owner) return true;
                    if (e instanceof BaseTurretEntity bt) {
                        return !bt.getDefinition().hostile() && !bt.getDefinition().trainingDummy()
                                && bt.getHealth() < bt.getMaxHealth() - 0.1F;
                    }
                    if (e instanceof Player p) {
                        return (owner.getTeam() == null || owner.isAlliedTo(p))
                                && (p.getHealth() < p.getMaxHealth() - 0.1F || PlayerReviveCompat.isBleeding(p));
                    }
                    return false;
                });
                if (ally != null) {
                    float healAmt = (float) Math.max(2.0, def.baseDamage() * 1.45 * (1.0 + cachedChipMods.additiveDamage * 0.5));
                    if (ally instanceof ServerPlayer sp && PlayerReviveCompat.isLoaded() && PlayerReviveCompat.isBleeding(sp)) {
                        PlayerReviveCompat.advanceDroneRevive(sp, 0.18F, true);
                    }
                    ally.heal(healAmt);
                    setBeamVisual(ally.getId(), 0x45F096, 14);
                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                            ally.getX(), ally.getY() + ally.getBbHeight() * 0.65, ally.getZ(),
                            4, 0.25, 0.25, 0.25, 0.03);
                    if (!TurretConfig.muteTurretSounds()) {
                        level.playSound(null, this.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.4F, 1.55F);
                    }
                    return Math.max(10, baseCooldown);
                }
                fireDefensePulse(level, eye, look);
                return 16;
            }
            default -> {
                // Weak self-defense spark pulse for Aegis / Explorer / Scavenger
                fireDefensePulse(level, eye, look);
                return 16;
            }
        }
    }

    private void fireKineticShot(ServerLevel level, Vec3 eye, Vec3 look, float dmg, float extraSpread, boolean forceSingle) {
        Vec3 muzzle = eye.add(look.scale(0.55));
        int count = (!forceSingle && cachedChipMods.multishot) ? 3 : 1;
        for (int i = 0; i < count; i++) {
            double spread = count == 1 ? 0.0 : (i - 1) * 0.09;
            Vec3 side = new Vec3(-look.z, 0.0, look.x);
            if (side.lengthSqr() > 0.001) {
                side = side.normalize().scale(spread);
            }
            Vec3 shotDir = look.add(side).normalize();
            TurretProjectileEntity proj = TurretProjectileEntity.create(level, this, muzzle.x, muzzle.y, muzzle.z)
                    .setStyle(cachedChipMods.lightningChainCount > 0 ? ProjectileStyle.ELECTRO_BOLT : ProjectileStyle.BOLT)
                    .configure(dmg, cachedChipMods.bonusKnockback, cachedChipMods.pierce,
                            (float) cachedChipMods.explosiveRatio, cachedChipMods.fireSeconds,
                            cachedChipMods.dryIceLevel, cachedChipMods.frailtyPercent, 0,
                            0, cachedChipMods.lifesteal)
                    .setMaxLifeTicks(46);
            if (cachedChipMods.lightningChainCount > 0) {
                proj.setElectricProfile(cachedChipMods.paralysisBonus, cachedChipMods.lightningChainCount, 15.0, 10, 0);
            }
            proj.shoot(shotDir.x, shotDir.y, shotDir.z, 2.25F, Math.max(0.5F, cachedChipMods.spreadDegrees + extraSpread));
            level.addFreshEntity(proj);
        }
    }

    private void fireSwarmBoltAt(ServerLevel level, Vec3 aimPoint, float dmg, float inaccuracy) {
        Vec3 muzzle = getPilotEyePos();
        Vec3 dir = aimPoint.subtract(muzzle);
        if (dir.lengthSqr() < 0.01) {
            dir = getPilotLookVec(this.getYRot(), this.getXRot());
        }
        TurretProjectileEntity bolt = TurretProjectileEntity.create(level, this, muzzle.x, muzzle.y, muzzle.z)
                .setStyle(cachedChipMods.lightningChainCount > 0 ? ProjectileStyle.ELECTRO_BOLT : ProjectileStyle.DART)
                .configure(dmg, 0, cachedChipMods.pierce, (float) cachedChipMods.explosiveRatio,
                        cachedChipMods.fireSeconds, cachedChipMods.dryIceLevel, cachedChipMods.frailtyPercent,
                        0, 0, cachedChipMods.lifesteal)
                .setMaxLifeTicks(44);
        if (cachedChipMods.lightningChainCount > 0) {
            bolt.setElectricProfile(cachedChipMods.paralysisBonus, cachedChipMods.lightningChainCount, 15.0, 10, 0);
        }
        bolt.shoot(dir.x, dir.y, dir.z, 2.15F, inaccuracy);
        level.addFreshEntity(bolt);
    }

    private void fireDefensePulse(ServerLevel level, Vec3 eye, Vec3 look) {
        Vec3 muzzle = eye.add(look.scale(0.55));
        TurretProjectileEntity pulse = TurretProjectileEntity.create(level, this, muzzle.x, muzzle.y, muzzle.z)
                .setStyle(ProjectileStyle.ELECTRO_BOLT)
                .configure(1.8F, 1, 0, 0.0F, 0, 0, 0, 0, 0, 0.0)
                .setMaxLifeTicks(28);
        pulse.shoot(look.x, look.y, look.z, 1.85F, 1.5F);
        level.addFreshEntity(pulse);
        if (!TurretConfig.muteTurretSounds()) {
            level.playSound(null, this.blockPosition(), SoundEvents.AMETHYST_BLOCK.hitSound().orElseThrow().value(), SoundSource.NEUTRAL, 0.35F, 1.85F);
        }
    }

    private void firePrismLaserManual(ServerLevel level, ServerPlayer owner, DronePilotManager.PilotSession session,
                                      double maxDist, float baseDmg, float burstMult) {
        boolean cryo = isCryoVariant();
        Vec3 eye = getPilotEyePos();
        Vec3 look = getPilotLookVec(session.yaw, session.pitch);
        LivingEntity target = raycastPilotEntity(level, session, maxDist, this::isValidEnemy);
        if (target == null) {
            laserLockTargetId = -1;
            laserLockTicks = 0;
            Vec3 end = eye.add(look.scale(Math.min(18.0, maxDist)));
            BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            Vec3 stop = hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
            entityData.set(DATA_BEAM_TARGET_ID, -1);
            showShot(Shot.MISS, stop);
            return;
        }
        if (target.getId() == laserLockTargetId) {
            laserLockTicks = Math.min(80, laserLockTicks + 8);
        } else {
            laserLockTargetId = target.getId();
            laserLockTicks = 0;
        }
        float rampMult = (1.0F + (laserLockTicks / 80.0F) * 1.55F) * burstMult;
        float finalDmg = baseDmg * rampMult;
        target.setInvulnerableTime(0);
        if (target.hurtServer(level, cryo ? new DamageSource(level.damageSources().freeze().typeHolder(), this) : level.damageSources().inFire(), finalDmg)) {
            CombatKillTracker.recordAllyHit(level, target);
            if (cryo) {
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 1));
                target.setTicksFrozen(Math.min(target.getTicksRequiredToFreeze() + 40, target.getTicksFrozen() + 30));
            } else {
                target.igniteForSeconds(3.0F);
            }
            if (cachedChipMods.lifesteal > 0.0) {
                owner.heal((float) (cachedChipMods.lifesteal * 0.45));
            }
            ElementalReactionHandler.tryReact(level, null, target, finalDmg,
                    cryo ? ElementalReactionHandler.Element.CRYO : ElementalReactionHandler.Element.FIRE);
        }
        setBeamVisual(target.getId(), cryo ? 0x52E6FF : 0xFF8C2E, 12);
        level.sendParticles(cryo ? ParticleTypes.SNOWFLAKE : ParticleTypes.FLAME,
                target.getX(), target.getY() + target.getBbHeight() * 0.55, target.getZ(),
                burstMult > 1.2F ? 10 : 4, 0.22, 0.22, 0.22, 0.04);
        if (!TurretConfig.muteTurretSounds() && (burstMult > 1.2F || this.tickCount % 12 == 0)) {
            level.playSound(null, this.blockPosition(), SoundEvents.BEACON_AMBIENT, SoundSource.NEUTRAL, 0.35F, cryo ? 1.85F : 1.45F);
        }
    }

    private void fireCryoConeManual(ServerLevel level, Vec3 origin, Vec3 forward, double range, float dmg) {
        showShot(Shot.MIST, origin.add(forward.scale(Math.min(range, 8.5))));
        AABB box = this.getBoundingBox().inflate(range);
        for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, box, this::isValidEnemy)) {
            Vec3 toMob = mob.getBoundingBox().getCenter().subtract(origin);
            double d = toMob.length();
            if (d > range || d < 0.01) continue;
            if (toMob.scale(1.0 / d).dot(forward) < 0.78) continue;
            mob.setInvulnerableTime(0);
            if (mob.hurtServer(level, new DamageSource(level.damageSources().freeze().typeHolder(), this), dmg)) {
                CombatKillTracker.recordAllyHit(level, mob);
                mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 70, 1));
                if (ModContent.HYPOTHERMIA != null) {
                    mob.addEffect(new MobEffectInstance(ModContent.HYPOTHERMIA, 80, 0));
                }
                if (ModContent.FRAILTY != null) {
                    mob.addEffect(new MobEffectInstance(ModContent.FRAILTY, 80, 1));
                }
                ElementalReactionHandler.tryReact(level, null, mob, dmg, ElementalReactionHandler.Element.CRYO);
            }
        }
        if (!TurretConfig.muteTurretSounds()) {
            level.playSound(null, this.blockPosition(), SoundEvents.POWDER_SNOW.placeSound().orElseThrow().value(), SoundSource.NEUTRAL, 0.55F, 1.55F);
        }
    }

    public void executePilotedSecondary(ServerLevel level, ServerPlayer owner, DronePilotManager.PilotSession session) {
        Vec3 eye = getPilotEyePos();
        Vec3 look = getPilotLookVec(session.yaw, session.pitch);

        // Step A: Context-sensitive remote block interaction within 5.5m (all 8 drones!)
        BlockHitResult blockHit = level.clip(new ClipContext(eye, eye.add(look.scale(5.5)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, this));
        if (blockHit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = blockHit.getBlockPos();
            BlockState state = level.getBlockState(pos);
            Block block = state.getBlock();
            if (block instanceof LeverBlock || block instanceof ButtonBlock || block instanceof DoorBlock
                    || block instanceof TrapDoorBlock || block instanceof FenceGateBlock
                    || block instanceof BellBlock || block instanceof NoteBlock) {
                state.useWithoutItem(level, owner, blockHit);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                        pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        8, 0.25, 0.25, 0.25, 0.04);
                return;
            }
        }

        // Step B: Archetype tactical secondary skill
        DroneDefinition def = getDefinition();
        DronePilotProfile profile = DronePilotProfile.forDefinition(def);
        if (secondaryCooldown > 0) {
            return;
        }
        TurretTechSavedData tech = TurretTechSavedData.get(level);
        double range = def.range() + cachedChipMods.bonusRange + tech.rangeBonus() * 0.25;
        double dmgScale = Math.max(0.3, 1.0 + (tech.damageMultiplier() - 1.0) * 0.6 + cachedChipMods.additiveDamage)
                * cachedChipMods.multDamage;
        float effDmg = (float) Math.max(0.5, def.baseDamage() * dmgScale);

        String path = def.id().getPath();
        switch (path) {
            case "assault_hummingbird" -> {
                for (int i = 0; i < 3; i++) {
                    fireKineticShot(level, eye, look, effDmg * 1.15F, 1.5F, true);
                }
                if (!TurretConfig.muteTurretSounds()) {
                    level.playSound(null, this.blockPosition(), SoundEvents.CROSSBOW_SHOOT, SoundSource.NEUTRAL, 0.7F, 1.25F);
                }
            }
            case "prism_laser_drone" -> {
                firePrismLaserManual(level, owner, session, range + 6.0, effDmg, 1.75F);
            }
            case "cryo_mist_drone" -> {
                AABB area = this.getBoundingBox().inflate(5.5);
                for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, area, this::isValidEnemy)) {
                    Vec3 away = mob.position().subtract(this.position());
                    if (away.lengthSqr() > 0.01) {
                        Vec3 push = away.normalize().scale(0.85);
                        mob.push(push.x, 0.35, push.z);
                    }
                    mob.hurtServer(level, new DamageSource(level.damageSources().freeze().typeHolder(), this), effDmg * 1.35F);
                    mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 90, 2));
                }
                level.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 0.3, this.getZ(),
                        28, 1.6, 0.6, 1.6, 0.08);
                if (!TurretConfig.muteTurretSounds()) {
                    level.playSound(null, this.blockPosition(), SoundEvents.GLASS.breakSound().orElseThrow().value(), SoundSource.NEUTRAL, 0.65F, 1.55F);
                }
            }
            case "micro_swarm_pod" -> {
                Vec3 aimPoint = getPilotAimPoint(level, session, range + 8.0);
                for (CompanionDroneEntity m : getPodSiblings(level)) {
                    if (m.isAlive()) {
                        m.fireSwarmBoltAt(level, aimPoint, effDmg * 1.1F, 1.5F);
                        m.fireSwarmBoltAt(level, aimPoint, effDmg * 1.1F, 3.0F);
                    }
                }
                if (!TurretConfig.muteTurretSounds()) {
                    level.playSound(null, this.blockPosition(), SoundEvents.BEE_STING, SoundSource.NEUTRAL, 0.7F, 1.4F);
                }
            }
            case "medic_repair_drone" -> {
                AABB area = this.getBoundingBox().inflate(7.0);
                float healAmt = (float) Math.max(4.0, def.baseDamage() * 2.2);
                for (LivingEntity ally : level.getEntitiesOfClass(LivingEntity.class, area,
                        e -> e.isAlive() && ((e instanceof Player p && (owner.getTeam() == null || owner.isAlliedTo(p)))
                                || (e instanceof BaseTurretEntity bt && !bt.getDefinition().hostile() && !bt.getDefinition().trainingDummy())))) {
                    ally.heal(healAmt);
                    level.sendParticles(ParticleTypes.HEART, ally.getX(), ally.getY() + ally.getBbHeight() * 0.7, ally.getZ(),
                            4, 0.3, 0.3, 0.3, 0.03);
                }
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + 0.35, this.getZ(),
                        24, 2.0, 0.6, 2.0, 0.05);
                if (!TurretConfig.muteTurretSounds()) {
                    level.playSound(null, this.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.45F, 1.65F);
                }
            }
            case "aegis_interceptor_drone" -> {
                AABB scan = this.getBoundingBox().inflate(10.0);
                int cleared = 0;
                for (Projectile proj : level.getEntitiesOfClass(Projectile.class, scan, p -> isHostileProjectile(p, owner))) {
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, proj.getX(), proj.getY(), proj.getZ(),
                            6, 0.15, 0.15, 0.15, 0.06);
                    proj.discard();
                    cleared++;
                }
                for (Player ally : level.getEntitiesOfClass(Player.class, scan,
                        p -> p.isAlive() && (owner.getTeam() == null || owner.isAlliedTo(p)))) {
                    ally.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 80, 0, true, false));
                }
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 0.3, this.getZ(),
                        26, 2.2, 0.9, 2.2, 0.08);
                if (!TurretConfig.muteTurretSounds()) {
                    level.playSound(null, this.blockPosition(), SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS,
                            0.7F, cleared > 0 ? 1.85F : 1.35F);
                }
            }
            case "explorer_utility_drone" -> {
                DronePilotManager.toggleNightVision(owner, this, session);
            }
            case "scavenger_aura_drone" -> {
                runScavengerVacuumAt(level, owner, this.position(), 12.0);
                level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 0.3, this.getZ(),
                        18, 1.8, 0.6, 1.8, 0.06);
                if (!TurretConfig.muteTurretSounds()) {
                    level.playSound(null, this.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.65F, 1.45F);
                }
            }
            default -> {
            }
        }
        secondaryMaxCooldown = Math.max(10, profile.secondaryCooldownTicks());
        secondaryCooldown = secondaryMaxCooldown;
    }

    public void executePilotedDesignate(ServerLevel level, ServerPlayer owner, DronePilotManager.PilotSession session) {
        Vec3 eye = getPilotEyePos();
        LivingEntity target = raycastPilotEntity(level, session, 48.0, e -> {
            if (!e.isAlive() || e instanceof Player) return false;
            if (e instanceof BaseTurretEntity bt) {
                return bt.getDefinition().hostile() || bt.getDefinition().trainingDummy();
            }
            return e instanceof Enemy;
        });
        if (target == null) {
            TacticalNotice.send(owner, TacticalNotice.Kind.HINT,
                    Component.translatable("message.silence_turrets.designator_no_target"));
            return;
        }
        LaserDesignatorTracker.designate(level, target, 140);
        Vec3 end = target.getBoundingBox().getCenter();
        showShot(Shot.MARK, end);
        TacticalNotice.send(owner, TacticalNotice.Kind.DONE,
                Component.translatable("message.silence_turrets.designator_locked", target.getDisplayName()));
        if (!TurretConfig.muteTurretSounds()) {
            level.playSound(null, this.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.65F, 1.6F);
        }
    }

    private boolean isHostileProjectile(Projectile proj, ServerPlayer owner) {
        if (!proj.isAlive()) return false;
        Entity shooter = proj.getOwner();
        if (shooter == owner || shooter == this) return false;
        if (proj instanceof TurretProjectileEntity tp) {
            return tp.isShooterHostile();
        }
        if (proj instanceof AbstractArrow arrow) {
            return !arrow.onGround() && !(shooter instanceof Player);
        }
        return proj instanceof AbstractHurtingProjectile || proj instanceof ShulkerBullet;
    }

    private void runAegisInterceptorAt(ServerLevel level, ServerPlayer owner, Vec3 center, double range) {
        AABB scan = new AABB(center, center).inflate(range);
        Projectile threat = level.getEntitiesOfClass(Projectile.class, scan, p -> isHostileProjectile(p, owner))
                .stream()
                .min(Comparator.comparingDouble(p -> p.distanceToSqr(center)))
                .orElse(null);
        if (threat == null) {
            return;
        }
        Vec3 to = threat.position();
        showShot(Shot.INTERCEPT, to);
        level.sendParticles(ParticleTypes.CRIT, to.x, to.y, to.z, 8, 0.2, 0.2, 0.2, 0.08);
        threat.discard();
        if (!TurretConfig.muteTurretSounds()) {
            level.playSound(null, BlockPos.containing(to), SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, 0.55F, 1.75F);
        }
    }

    public boolean addToCargo(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        int cap = Math.min(DroneLoadoutData.MAX_CARGO_SLOTS, getCargoCapacity());
        if (cap <= 0) {
            return false;
        }
        int before = stack.getCount();
        // Pass 1: merge into existing matching stacks
        for (int i = 0; i < cap && !stack.isEmpty(); i++) {
            ItemStack slot = cargoInventory.getItem(i);
            if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, stack)) {
                int space = slot.getMaxStackSize() - slot.getCount();
                if (space > 0) {
                    int move = Math.min(space, stack.getCount());
                    slot.grow(move);
                    stack.shrink(move);
                    cargoInventory.setChanged();
                }
            }
        }
        // Pass 2: fill empty cargo slots
        for (int i = 0; i < cap && !stack.isEmpty(); i++) {
            if (cargoInventory.getItem(i).isEmpty()) {
                int move = Math.min(stack.getMaxStackSize(), stack.getCount());
                cargoInventory.setItem(i, stack.split(move));
            }
        }
        return stack.getCount() < before;
    }

    public int unloadCargo(ServerLevel level, @Nullable ServerPlayer owner, boolean preferPlayerFirst) {
        int unloaded = 0;
        for (int i = 0; i < DroneLoadoutData.MAX_CARGO_SLOTS; i++) {
            ItemStack slot = cargoInventory.getItem(i);
            if (slot.isEmpty()) {
                continue;
            }
            int before = slot.getCount();
            if (preferPlayerFirst && owner != null && owner.level() == level && owner.isAlive()) {
                if (owner.getInventory().add(slot)) {
                    slot.setCount(0);
                } else if (!slot.isEmpty()) {
                    ArmoryLogisticsBlockEntity.tryRouteNearbyLoot(level, owner.position(), slot);
                }
            } else {
                ArmoryLogisticsBlockEntity.tryRouteNearbyLoot(level, this.position(), slot);
                if (!slot.isEmpty() && owner != null && owner.level() == level && owner.isAlive() && this.distanceToSqr(owner) <= 10.0 * 10.0) {
                    if (owner.getInventory().add(slot)) {
                        slot.setCount(0);
                    }
                }
            }
            int moved = before - slot.getCount();
            if (moved > 0) {
                unloaded += moved;
                cargoInventory.setItem(i, slot.isEmpty() ? ItemStack.EMPTY : slot);
            }
        }
        if (unloaded > 0) {
            syncCargoSummary();
        }
        return unloaded;
    }

    public void clearMiningProgress(ServerLevel level) {
        if (miningPos != null) {
            level.destroyBlockProgress(this.getId(), miningPos, -1);
            miningPos = null;
        }
        miningProgress = 0.0F;
    }

    private boolean tickPilotedMining(ServerLevel level, ServerPlayer owner,
                                      DronePilotManager.PilotSession session, double speedScale) {
        int tier = getEffectiveMiningTier(level);
        if (tier <= 0) {
            return false;
        }
        Vec3 eye = getPilotEyePos();
        Vec3 look = getPilotLookVec(session.yaw, session.pitch);
        double reach = 7.0;
        Vec3 end = eye.add(look.scale(reach));
        BlockHitResult blockHit = level.clip(new ClipContext(eye, end,
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, this));
        if (blockHit.getType() != HitResult.Type.BLOCK) {
            return false;
        }
        double blockDistSq = eye.distanceToSqr(blockHit.getLocation());
        LivingEntity closerEnemy = raycastPilotEntity(level, session, Math.sqrt(blockDistSq), this::isValidEnemy);
        if (closerEnemy != null) {
            return false;
        }

        BlockPos pos = blockHit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return false;
        }
        float destroySpeed = state.getDestroySpeed(level, pos);
        if (destroySpeed < 0.0F) {
            return true; // Unbreakable (e.g., bedrock) — consume primary without firing self-defense pulse
        }
        if (tier < 3 && state.is(BlockTags.INCORRECT_FOR_IRON_TOOL)) {
            clearMiningProgress(level);
            if (miningWarnCooldown <= 0) {
                miningWarnCooldown = 40;
                TacticalNotice.send(owner, TacticalNotice.Kind.WARN,
                        Component.translatable("message.silence_turrets.drone_mining_tier_low"));
            }
            return true;
        }

        if (miningPos == null || !miningPos.equals(pos)) {
            if (miningPos != null) {
                level.destroyBlockProgress(this.getId(), miningPos, -1);
            }
            miningPos = pos.immutable();
            miningProgress = 0.0F;
        }

        if (destroySpeed == 0.0F) {
            miningProgress = 1.0F;
        } else {
            float effectiveSpeed = 5.5F * (float) Math.clamp(speedScale, 0.75, 1.65);
            miningProgress += effectiveSpeed / Math.max(8.0F, destroySpeed * 32.0F);
        }

        if (this.tickCount % 2 == 0) {
            Vec3 hitPos = blockHit.getLocation();
            int steps = Math.min(14, Math.max(4, (int) (eye.distanceTo(hitPos) * 2.0)));
            for (int i = 1; i <= steps; i++) {
                Vec3 p = eye.lerp(hitPos, i / (double) steps);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.x, p.y, p.z, 1, 0.01, 0.01, 0.01, 0.0);
            }
        }
        if (this.tickCount % 6 == 0 && !TurretConfig.muteTurretSounds()) {
            state.getSounds(level).hitSound().ifPresent(sound -> level.playSound(null, pos, sound.value(), SoundSource.BLOCKS, 0.45F, 1.15F));
        }

        int stage = Math.clamp((int) (miningProgress * 10.0F), 0, 9);
        level.destroyBlockProgress(this.getId(), pos, stage);

        if (miningProgress >= 1.0F) {
            ItemStack virtualTool = createVirtualMiningTool(state, tier);
            List<ItemStack> drops = Block.getDrops(state, level, pos, level.getBlockEntity(pos), owner, virtualTool);
            state.spawnAfterBreak(level, pos, virtualTool, true, owner);
            if (!TurretConfig.muteTurretSounds()) {
                state.getSounds(level).breakSound().ifPresent(sound -> level.playSound(null, pos, sound.value(), SoundSource.BLOCKS, 0.7F, 1.0F));
            }
            level.destroyBlock(pos, false, owner);
            boolean directAllow = owner.level() == level && (this.distanceToSqr(owner) <= 16.0 * 16.0 || cachedChipMods.lootSiphon);
            for (ItemStack drop : drops) {
                if (drop.isEmpty()) continue;
                addToCargo(drop);
                if (!drop.isEmpty() && directAllow) {
                    if (owner.getInventory().add(drop)) {
                        drop.setCount(0);
                    } else if (!drop.isEmpty()) {
                        ArmoryLogisticsBlockEntity.tryRouteNearbyLoot(level, this.position(), drop);
                    }
                }
                if (!drop.isEmpty()) {
                    Block.popResource(level, pos, drop);
                }
            }
            clearMiningProgress(level);
        }
        return true;
    }

    private static ItemStack createVirtualMiningTool(BlockState state, int tier) {
        if (state.is(BlockTags.MINEABLE_WITH_AXE)) {
            return new ItemStack(tier >= 3 ? Items.DIAMOND_AXE : Items.IRON_AXE);
        }
        if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
            return new ItemStack(tier >= 3 ? Items.DIAMOND_SHOVEL : Items.IRON_SHOVEL);
        }
        return new ItemStack(tier >= 3 ? Items.DIAMOND_PICKAXE : Items.IRON_PICKAXE);
    }

    public void executePilotedSpecial(ServerLevel level, ServerPlayer owner, DronePilotManager.PilotSession session) {
        String path = getDefinition().id().getPath();
        if ("explorer_utility_drone".equals(path)) {
            if (sonarCooldown > 0) {
                return;
            }
            sonarMaxCooldown = 120;
            sonarCooldown = 120;
            TurretTechSavedData tech = TurretTechSavedData.get(level);
            double mobRadius = Math.min(32.0, 24.0 + tech.rangeBonus() * 0.5);
            List<DroneSonarPulsePayload.SonarPing> pings = new ArrayList<>();

            // 1. Hostile mobs / hostile turrets (closest 20)
            List<LivingEntity> hostiles = level.getEntitiesOfClass(LivingEntity.class,
                    this.getBoundingBox().inflate(mobRadius), this::isValidEnemy);
            hostiles.sort(Comparator.comparingDouble(e -> e.distanceToSqr(this)));
            for (int i = 0; i < Math.min(20, hostiles.size()); i++) {
                LivingEntity h = hostiles.get(i);
                pings.add(new DroneSonarPulsePayload.SonarPing(
                        h.getX(), h.getY() + h.getBbHeight() * 0.5, h.getZ(),
                        DroneSonarPulsePayload.KIND_HOSTILE, h.getName().getString()));
            }

            // 2. Ores (deduplicated per 3x3x3 vein cluster) and POIs within 14m cube
            BlockPos center = this.blockPosition();
            int blockRad = 14;
            Set<Long> seenCells = new HashSet<>();
            List<DroneSonarPulsePayload.SonarPing> rareOres = new ArrayList<>();
            List<DroneSonarPulsePayload.SonarPing> commonOres = new ArrayList<>();
            List<DroneSonarPulsePayload.SonarPing> pois = new ArrayList<>();
            BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();
            for (int dx = -blockRad; dx <= blockRad; dx++) {
                for (int dy = -blockRad; dy <= blockRad; dy++) {
                    for (int dz = -blockRad; dz <= blockRad; dz++) {
                        mpos.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                        if (!level.isLoaded(mpos)) continue;
                        BlockState st = level.getBlockState(mpos);
                        if (st.isAir()) continue;
                        byte kind = classifySonarBlock(st);
                        if (kind < 0) continue;
                        long cellKey = packCellKey(Math.floorDiv(mpos.getX(), 3), Math.floorDiv(mpos.getY(), 3),
                                Math.floorDiv(mpos.getZ(), 3), kind);
                        if (!seenCells.add(cellKey)) continue;
                        DroneSonarPulsePayload.SonarPing ping = new DroneSonarPulsePayload.SonarPing(
                                mpos.getX() + 0.5, mpos.getY() + 0.5, mpos.getZ() + 0.5,
                                kind, shortBlockLabel(st));
                        if (kind == DroneSonarPulsePayload.KIND_ORE_RARE) {
                            rareOres.add(ping);
                        } else if (kind == DroneSonarPulsePayload.KIND_ORE_COMMON) {
                            commonOres.add(ping);
                        } else if (kind == DroneSonarPulsePayload.KIND_POI) {
                            pois.add(ping);
                        }
                    }
                }
            }
            Comparator<DroneSonarPulsePayload.SonarPing> byDist = Comparator.comparingDouble(
                    p -> this.distanceToSqr(p.x(), p.y(), p.z()));
            rareOres.sort(byDist);
            commonOres.sort(byDist);
            pois.sort(byDist);
            for (int i = 0; i < Math.min(14, rareOres.size()); i++) pings.add(rareOres.get(i));
            for (int i = 0; i < Math.min(10, commonOres.size()); i++) pings.add(commonOres.get(i));
            for (int i = 0; i < Math.min(12, pois.size()); i++) pings.add(pois.get(i));

            // Expanding ring particles + sonar audio cue
            for (int i = 0; i < 24; i++) {
                double ang = (Math.PI * 2.0 * i) / 24.0;
                level.sendParticles(ParticleTypes.END_ROD,
                        this.getX() + Math.cos(ang) * 1.4, this.getY() + 0.3, this.getZ() + Math.sin(ang) * 1.4,
                        1, Math.cos(ang) * 0.28, 0.0, Math.sin(ang) * 0.28, 0.18);
            }
            if (!TurretConfig.muteTurretSounds()) {
                level.playSound(null, this.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7F, 1.45F);
                level.playSound(null, this.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.5F, 1.8F);
            }
            Services.PLATFORM.sendToPlayer(owner, new DroneSonarPulsePayload(120, pings));
            TacticalNotice.send(owner, TacticalNotice.Kind.DONE,
                    Component.translatable("message.silence_turrets.drone_sonar_scan", pings.size()));
            return;
        }
        if ("scavenger_aura_drone".equals(path)) {
            if (getCargoUsedSlots() <= 0) {
                TacticalNotice.send(owner, TacticalNotice.Kind.HINT,
                        Component.translatable("message.silence_turrets.drone_cargo_empty"));
                return;
            }
            int unloaded = unloadCargo(level, owner, this.distanceToSqr(owner) <= 10.0 * 10.0);
            if (unloaded > 0) {
                TacticalNotice.send(owner, TacticalNotice.Kind.DONE,
                        Component.translatable("message.silence_turrets.drone_cargo_unloaded", unloaded));
                if (!TurretConfig.muteTurretSounds()) {
                    level.playSound(null, this.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                            SoundSource.PLAYERS, 0.65F, 1.35F);
                }
            } else {
                TacticalNotice.send(owner, TacticalNotice.Kind.WARN,
                        Component.translatable("message.silence_turrets.drone_cargo_unload_far"));
            }
        }
    }

    private static byte classifySonarBlock(BlockState st) {
        Block b = st.getBlock();
        if (b == Blocks.DIAMOND_ORE || b == Blocks.DEEPSLATE_DIAMOND_ORE
                || b == Blocks.EMERALD_ORE || b == Blocks.DEEPSLATE_EMERALD_ORE
                || b == Blocks.ANCIENT_DEBRIS
                || b == Blocks.GOLD_ORE || b == Blocks.DEEPSLATE_GOLD_ORE || b == Blocks.NETHER_GOLD_ORE) {
            return DroneSonarPulsePayload.KIND_ORE_RARE;
        }
        if (b == Blocks.IRON_ORE || b == Blocks.DEEPSLATE_IRON_ORE
                || b == Blocks.REDSTONE_ORE || b == Blocks.DEEPSLATE_REDSTONE_ORE
                || b == Blocks.LAPIS_ORE || b == Blocks.DEEPSLATE_LAPIS_ORE
                || b == Blocks.COPPER_ORE || b == Blocks.DEEPSLATE_COPPER_ORE
                || b == Blocks.COAL_ORE || b == Blocks.DEEPSLATE_COAL_ORE
                || b == Blocks.NETHER_QUARTZ_ORE) {
            return DroneSonarPulsePayload.KIND_ORE_COMMON;
        }
        if (b == Blocks.SPAWNER || b == Blocks.TRIAL_SPAWNER
                || b instanceof ChestBlock || b instanceof BarrelBlock || b instanceof ShulkerBoxBlock) {
            return DroneSonarPulsePayload.KIND_POI;
        }
        return -1;
    }

    private static long packCellKey(int cx, int cy, int cz, byte kind) {
        return (((long) cx & 0xFFFFFL) << 42)
                | (((long) cy & 0xFFFFL) << 26)
                | (((long) cz & 0xFFFFFL) << 6)
                | (kind & 0x3FL);
    }

    private static String shortBlockLabel(BlockState st) {
        return st.getBlock().getName().getString();
    }

    private void runScavengerVacuumAt(ServerLevel level, ServerPlayer owner, Vec3 center, double range) {
        AABB box = new AABB(center, center).inflate(range);
        boolean hasCargo = getCargoCapacity() > 0;
        boolean directOverflow = owner != null && (this.distanceToSqr(owner) <= 16.0 * 16.0 || cachedChipMods.lootSiphon);
        for (ItemEntity itemEntity : level.getEntitiesOfClass(ItemEntity.class, box,
                ie -> ie.isAlive() && !ie.getItem().isEmpty() && !ie.hasPickUpDelay())) {
            ItemStack stack = itemEntity.getItem();
            int before = stack.getCount();
            if (hasCargo) {
                addToCargo(stack);
            }
            if (owner != null && owner.level() == level && !stack.isEmpty() && (!hasCargo || directOverflow)) {
                if (owner.getInventory().add(stack)) {
                    stack.setCount(0);
                } else if (!stack.isEmpty()) {
                    ArmoryLogisticsBlockEntity.tryRouteNearbyLoot(level, this.position(), stack);
                }
            }
            if (stack.getCount() < before) {
                Vec3 from = itemEntity.position().add(0.0, 0.25, 0.0);
                Vec3 to = this.position().add(0.0, 0.25, 0.0);
                for (int s = 1; s <= 4; s++) {
                    Vec3 p = from.lerp(to, s / 4.0);
                    level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
                }
                if (stack.isEmpty()) {
                    itemEntity.discard();
                } else {
                    itemEntity.setItem(stack);
                }
            }
        }
        for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, box, Entity::isAlive)) {
            Vec3 pull = this.position().add(0.0, 0.25, 0.0).subtract(orb.position());
            if (pull.lengthSqr() > 0.25) {
                orb.setDeltaMovement(pull.normalize().scale(0.6));
            }
        }
    }

    private void setBeamVisual(int targetId, int rgb, int durationTicks) {
        this.entityData.set(DATA_BEAM_TARGET_ID, targetId);
        int charge = getDefinition() == DroneDefinitions.PRISM_LASER_DRONE ? laserLockTicks : 0;
        this.entityData.set(DATA_BEAM_COLOR, (charge << 24) | (rgb & 0xFFFFFF));
        this.beamPersistTicks = durationTicks;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (ownerUuid != null && !ownerUuid.equals(player.getUUID())) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        // Tactical orders require an explicit terminal selection. Let off-hand use through.
        if (held.isEmpty() && !player.isShiftKeyDown()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer sp && this.level() instanceof ServerLevel serverLevel) {
            if (getDefinition() == DroneDefinitions.MEDIC_REPAIR_DRONE && FieldRepair.accepts(held)) {
                if (player.isShiftKeyDown()) unloadCargo(serverLevel, sp, true);
                else addToCargo(held);
                sp.sendSystemMessage(Component.translatable("station.silence_turrets.cargo", getCargoUsedSlots(), getCargoCapacity()));
                return InteractionResult.SUCCESS;
            }
            // 1. Shift + Empty Hand => Lossless Recall!
            if (player.isShiftKeyDown() && held.isEmpty()) {
                CompanionDroneManager.recallPod(serverLevel, this, sp, false);
                TacticalNotice.send(sp, TacticalNotice.Kind.DONE,
                        Component.translatable("message.silence_turrets.drone_recalled", getDisplayName()));
                return InteractionResult.SUCCESS;
            }
            // 2. Holding a Turret Chip => Install directly into Slot 0/1!
            if (held.getItem() instanceof ITurretModule mod && mod.slotKind() == ITurretModule.SlotKind.CHIP) {
                int targetSlot = chipInventory.getItem(0).isEmpty() ? 0 : (chipInventory.getItem(1).isEmpty() ? 1 : 0);
                ItemStack prev = chipInventory.getItem(targetSlot).copy();
                ItemStack toInstall = held.copyWithCount(1);
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                }
                // Mirror chips across all members of a Swarm Pod so all 3 micro-drones share the loadout!
                for (CompanionDroneEntity m : getPodSiblings(serverLevel)) {
                    m.chipInventory.setItem(targetSlot, toInstall.copy());
                    m.chipsDirty = true;
                    m.syncChipSummary();
                }
                if (!prev.isEmpty() && !sp.getInventory().add(prev)) {
                    sp.spawnAtLocation(serverLevel, prev, 0.3F);
                }
                TacticalNotice.send(sp, TacticalNotice.Kind.DONE,
                        Component.translatable("message.silence_turrets.drone_chip_installed", toInstall.getHoverName(), targetSlot + 1));
                serverLevel.playSound(null, this.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.7F, 1.4F);
                return InteractionResult.SUCCESS;
            }
            // 3. Holding Turret Wrench => Pop out installed chips cleanly!
            if (held.getItem() instanceof TurretToolItem) {
                int popped = 0;
                for (int i = 0; i < DroneLoadoutData.MAX_CHIPS; i++) {
                    ItemStack chip = chipInventory.getItem(i).copy();
                    if (!chip.isEmpty()) {
                        if (!sp.getInventory().add(chip)) {
                            sp.spawnAtLocation(serverLevel, chip, 0.3F);
                        }
                        popped++;
                    }
                }
                for (CompanionDroneEntity m : getPodSiblings(serverLevel)) {
                    for (int i = 0; i < DroneLoadoutData.MAX_CHIPS; i++) {
                        m.chipInventory.setItem(i, ItemStack.EMPTY);
                    }
                    m.chipsDirty = true;
                    m.syncChipSummary();
                }
                if (popped > 0) {
                    TacticalNotice.send(sp, TacticalNotice.Kind.DONE,
                            Component.translatable("message.silence_turrets.drone_chips_removed", popped));
                    serverLevel.playSound(null, this.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7F, 1.25F);
                } else {
                    TacticalNotice.send(sp, TacticalNotice.Kind.HINT,
                            Component.translatable("message.silence_turrets.drone_no_chips"));
                }
                return InteractionResult.SUCCESS;
            }

        }
        return InteractionResult.SUCCESS;
    }

    private List<CompanionDroneEntity> getPodSiblings(ServerLevel level) {
        if (ownerUuid != null && podId != null) {
            List<CompanionDroneEntity> list = CompanionDroneManager.findPodEntities(level, ownerUuid, podId);
            if (!list.isEmpty()) {
                return list;
            }
        }
        return List.of(this);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypes.GENERIC_KILL)) {
            return super.hurtServer(level, source, amount);
        }
        if (Retaliation.canDamageMachine(level, ownerUuid, source)) {
            float before = getHealth();
            boolean accepted = super.hurtServer(level, source, amount);
            if (accepted && before > getHealth()) {
                outOfCombatTicks = 0;
                lastFieldHit = tickCount;
                if (source.getEntity() != null) evasion.hit(source.getEntity().position(), tickCount);
                Retaliation.hit(level, ownerUuid, source, before - getHealth());
                if (!isAlive() && !isRemoved() && !recalling)
                    CompanionDroneManager.recallPod(level, this, level.getServer().getPlayerList().getPlayer(ownerUuid), true);
            }
            return accepted;
        }
        if (!isHostileHit(source)) {
            return false;
        }
        this.outOfCombatTicks = 0;
        lastFieldHit = tickCount;
        evasion.hit(source.getEntity().position(), tickCount);
        // Light-burden zero-loss protection: instead of dying permanently, pack as damaged item!
        if (this.getHealth() - amount <= 0.0F && !recalling) {
            ServerPlayer owner = ownerUuid != null ? level.getServer().getPlayerList().getPlayer(ownerUuid) : null;
            if (owner != null) {
                TacticalNotice.send(owner, TacticalNotice.Kind.WARN,
                        Component.translatable("message.silence_turrets.drone_damaged_recalled", getDisplayName()));
            }
            CompanionDroneManager.recallPod(level, this, owner, true);
            return false;
        }
        return super.hurtServer(level, source, amount);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (this.level() instanceof ServerLevel serverLevel) {
            if (reason.shouldDestroy() && getOrder() == DroneOrder.HOLD_POSITION)
                StationNetwork.get(serverLevel.getServer()).forget(getUUID());
            clearMiningProgress(serverLevel);
        }
        if (!this.level().isClientSide() && ownerUuid != null && podId != null) {
            CompanionDroneManager.unregisterDrone(ownerUuid, podId, this.getUUID());
        }
        super.remove(reason);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(getDefinition().translationKey());
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putString("DroneDef", getDefinition().id().toString());
        output.putInt("DroneOrder", getOrder().id());
        output.putInt("SwarmIndex", swarmIndex);
        output.putLong("TransitGeneration", transitGeneration);
        output.putInt("ActionCooldown", actionCooldown);
        output.putInt("SecondaryCooldown", secondaryCooldown);
        output.putInt("ReviveCooldown", reviveCooldownTicks);
        output.putInt("SonarCooldown", sonarCooldown);
        output.putInt("OutOfCombatTicks", outOfCombatTicks);
        if (ownerUuid != null) {
            output.putString("OwnerUuid", ownerUuid.toString());
        }
        if (podId != null) {
            output.putString("PodId", podId.toString());
        }
        NonNullList<ItemStack> chips = NonNullList.withSize(DroneLoadoutData.MAX_CHIPS, ItemStack.EMPTY);
        for (int i = 0; i < DroneLoadoutData.MAX_CHIPS; i++) {
            chips.set(i, chipInventory.getItem(i));
        }
        ContainerHelper.saveAllItems(output.child("DroneChips"), chips, false);
        NonNullList<ItemStack> cargo = NonNullList.withSize(DroneLoadoutData.MAX_CARGO_SLOTS, ItemStack.EMPTY);
        for (int i = 0; i < DroneLoadoutData.MAX_CARGO_SLOTS; i++) {
            cargo.set(i, cargoInventory.getItem(i));
        }
        ContainerHelper.saveAllItems(output.child("DroneCargo"), cargo, false);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        Identifier parsed = Identifier.tryParse(input.getStringOr("DroneDef", DroneDefinitions.ASSAULT_HUMMINGBIRD.id().toString()));
        if (parsed != null) {
            this.cachedDef = DroneDefinitions.getOrDefault(parsed);
            this.entityData.set(DATA_DEF_ID, cachedDef.id().toString());
        }
        setOrder(DroneOrder.byId(input.getIntOr("DroneOrder", DroneOrder.FOLLOW_GUARD.id())));
        this.swarmIndex = input.getIntOr("SwarmIndex", 0);
        transitGeneration = input.getLongOr("TransitGeneration", 0L);
        checkTransit = true;
        actionCooldown = input.getIntOr("ActionCooldown", 0);
        secondaryCooldown = input.getIntOr("SecondaryCooldown", 0);
        reviveCooldownTicks = input.getIntOr("ReviveCooldown", 0);
        sonarCooldown = input.getIntOr("SonarCooldown", 0);
        outOfCombatTicks = input.getIntOr("OutOfCombatTicks", 0);
        String oStr = input.getStringOr("OwnerUuid", "");
        this.ownerUuid = !oStr.isEmpty() ? UUID.fromString(oStr) : null;
        String pStr = input.getStringOr("PodId", "");
        this.podId = !pStr.isEmpty() ? UUID.fromString(pStr) : null;
        NonNullList<ItemStack> chips = NonNullList.withSize(DroneLoadoutData.MAX_CHIPS, ItemStack.EMPTY);
        input.child("DroneChips").ifPresent(sub -> ContainerHelper.loadAllItems(sub, chips));
        for (int i = 0; i < DroneLoadoutData.MAX_CHIPS; i++) {
            chipInventory.setItem(i, chips.get(i));
        }
        NonNullList<ItemStack> cargo = NonNullList.withSize(DroneLoadoutData.MAX_CARGO_SLOTS, ItemStack.EMPTY);
        input.child("DroneCargo").ifPresent(sub -> ContainerHelper.loadAllItems(sub, cargo));
        for (int i = 0; i < DroneLoadoutData.MAX_CARGO_SLOTS; i++) {
            cargoInventory.setItem(i, cargo.get(i));
        }
        this.chipsDirty = true;
        syncChipSummary();
        syncCargoSummary();
    }
}
