package com.silenceturrets.turret.entity;

import net.minecraft.nbt.CompoundTag;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.api.ITurretArmor;
import com.silenceturrets.api.ITurretModule;
import com.silenceturrets.api.TargetMode;
import com.silenceturrets.drone.station.Retaliation;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import com.silenceturrets.api.TargetPriority;
import com.silenceturrets.api.TurretAttackBehavior;
import com.silenceturrets.api.TurretStatsBuilder;
import com.silenceturrets.api.TurretStatsSnapshot;
import com.silenceturrets.block.entity.ArmoryLogisticsBlockEntity;
import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.platform.Services;
import com.silenceturrets.progression.TurretTechSavedData;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.ai.TurretTargeting;
import com.silenceturrets.turret.combat.ElementalReactionHandler;
import com.silenceturrets.turret.combat.TurretAttackBehaviors;
import com.silenceturrets.turret.data.TurretDefinition;
import com.silenceturrets.turret.data.TurretDefinitions;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Unified data-driven turret entity replacing 54 duplicate MCreator PathfinderMob/TamableAnimal classes.
 *
 * 3-slot inventory (Slot 0: Counter, Slot 1: Chip/Module, Slot 2: Turret Armor) with instant
 * reactive stat recalculation, native raycast targeting, proper passive regen, and lossless death drops.
 */
public class BaseTurretEntity extends MechanicalMob {
    public static final int SLOT_COUNTER = 0;
    public static final int SLOT_MODULE_1 = 1;
    public static final int SLOT_MODULE_2 = 2;
    public static final int SLOT_ARMOR_OR_MODULE = 3;
    public static final int INVENTORY_SIZE = 4;

    private static final EntityDataAccessor<String> DATA_DEFINITION_ID =
            SynchedEntityData.defineId(BaseTurretEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_TARGET_MODE =
            SynchedEntityData.defineId(BaseTurretEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TARGET_PRIORITY =
            SynchedEntityData.defineId(BaseTurretEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_INFERNO_MULTI_MODE =
            SynchedEntityData.defineId(BaseTurretEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_INFERNO_CRYO =
            SynchedEntityData.defineId(BaseTurretEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_INFERNO_HEAT =
            SynchedEntityData.defineId(BaseTurretEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<String> DATA_INFERNO_TARGETS =
            SynchedEntityData.defineId(BaseTurretEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_BUFF_FLAGS =
            SynchedEntityData.defineId(BaseTurretEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SPECIAL_STATE =
            SynchedEntityData.defineId(BaseTurretEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_EAGLE_ALWAYS_ALERT =
            SynchedEntityData.defineId(BaseTurretEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> DATA_EAGLE_LOCK_POS =
            SynchedEntityData.defineId(BaseTurretEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_EAGLE_RECOIL_TICK =
            SynchedEntityData.defineId(BaseTurretEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_SLOT_SUMMARY =
            SynchedEntityData.defineId(BaseTurretEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> DATA_SUGAR_BOOST =
            SynchedEntityData.defineId(BaseTurretEntity.class, EntityDataSerializers.FLOAT);
    public static final int LOOT_BUFFER_SIZE = 9;
    private static final EntityDataAccessor<Integer> DATA_LOOT_COUNT =
            SynchedEntityData.defineId(BaseTurretEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> DATA_MAGNET_ITEM =
            SynchedEntityData.defineId(BaseTurretEntity.class, EntityDataSerializers.ITEM_STACK);

    public static final int EAGLE_STATE_DORMANT = 0;
    public static final int EAGLE_STATE_AWAKENING = 1;
    public static final int EAGLE_STATE_LOCKING = 2;
    public static final int EAGLE_STATE_FIRING = 3;

    public static final int BUFF_ALCHEMIST_BREW = 1;
    public static final int BUFF_RADAR_AURA = 2;
    public static final int BUFF_RADAR_OVERCLOCK = 4;
    public static final int BUFF_HIGH_GROUND = 8;
    public static final int BUFF_REDSTONE_HOLD = 16;

    private final SimpleContainer inventory = new SimpleContainer(INVENTORY_SIZE) {
        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            BaseTurretEntity.this.statsDirty = true;
            BaseTurretEntity.this.syncSlotSummary();
        }
    };

    private final SimpleContainer lootBuffer = new SimpleContainer(LOOT_BUFFER_SIZE) {
        @Override
        public void setChanged() {
            super.setChanged();
            BaseTurretEntity.this.syncLootCount();
        }
    };
    private final List<PendingLootCapture> pendingLootCaptures = new ArrayList<>();
    private ItemStack magnetHeldItem = ItemStack.EMPTY;
    private int magnetDigestTicks = 0;
    private float magnetShrapnelDamage = 0.0F;

    private static final class PendingLootCapture {
        final Vec3 pos;
        int ticksLeft;

        PendingLootCapture(Vec3 pos, int ticksLeft) {
            this.pos = pos;
            this.ticksLeft = ticksLeft;
        }
    }

    private TurretDefinition cachedDefinition = TurretDefinitions.CANNON_LV1;
    private TurretStatsSnapshot cachedStats;
    private int lastTechRevision = -1;
    private int lastConfigRevision = -1;
    private int lastDefGeneration = -1;
    private boolean statsDirty = true;

    private @Nullable UUID defenderOwner;

    public void bindDefender(UUID player) {
        if (defenderOwner == null) defenderOwner = player;
    }

    private int attackCooldown = 0;
    private int burstRemaining = 0;
    private int burstDelayTicks = 0;
    private int standbyTicks = 0;
    private int passiveRegenTicks = 0;
    private int queuedLaunchSounds = 0;
    private int attackCycle = 0;
    private double spinUpHeat = 0.0;
    private double candySugarBoost = 0.0; // Up to +0.55 attack speed from feeding Sugar / Honey Bottles!
    private int lastAttackTick = -200;
    private final List<DelayedAction> delayedActions = new ArrayList<>();
    private int dummyLastHitTick = -200;

    private static final class DelayedAction {
        int ticksLeft;
        final Runnable action;

        DelayedAction(int ticksLeft, Runnable action) {
            this.ticksLeft = ticksLeft;
            this.action = action;
        }
    }
    private double dummyWindowDamage = 0.0;
    private int dummyWindowStartTick = 0;
    private int infernoPrimaryTargetId = -1;
    private int infernoLosGraceTicks = 0;
    private int infernoDamageTickCounter = 0;
    private float infernoHeatInternal = 0.0F;
    private float lastSyncedInfernoHeat = -1.0F;
    private String lastSyncedInfernoTargets = "";
    private final List<Integer> infernoMultiTargetIds = new ArrayList<>();
    private int alchemistBuffTicks = 0;
    private int radarAuraTicks = 0;
    private int radarOverclockTicks = 0;
    private int radarCallCooldown = 0;
    private boolean highGroundActive = false;
    private boolean redstoneSuppressed = false;
    private int lastSyncedBuffFlags = 0;
    private int sparkyChargeTick = 0;
    private int eaglePhaseTicks = 0;
    private int eagleCooldownTicks = 0;
    private int eaglePrimaryTargetId = -1;
    @Nullable
    private Vec3 eagleLockedPos = null;
    private int eagleShellsRemaining = 0;
    private int eagleShellTimer = 0;
    private int eagleShellIndex = 0;
    @Nullable
    private BlockPos barracksRallyPos;
    @Nullable
    private LivingEntity lockedTarget;
    @Nullable
    private BlockPos basePos;

    public BaseTurretEntity(EntityType<? extends BaseTurretEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.cachedStats = new TurretStatsBuilder().build(cachedDefinition, TurretTechSavedData.DEFAULT_CLIENT);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_DEFINITION_ID, TurretDefinitions.CANNON_LV1.id().toString());
        builder.define(DATA_TARGET_MODE, TargetMode.HOSTILE_ONLY.id());
        builder.define(DATA_TARGET_PRIORITY, TargetPriority.CLOSEST.id());
        builder.define(DATA_INFERNO_MULTI_MODE, false);
        builder.define(DATA_INFERNO_CRYO, false);
        builder.define(DATA_INFERNO_HEAT, 0.0F);
        builder.define(DATA_INFERNO_TARGETS, "");
        builder.define(DATA_BUFF_FLAGS, 0);
        builder.define(DATA_SPECIAL_STATE, 0);
        builder.define(DATA_EAGLE_ALWAYS_ALERT, false);
        builder.define(DATA_EAGLE_LOCK_POS, "");
        builder.define(DATA_EAGLE_RECOIL_TICK, -100);
        builder.define(DATA_SLOT_SUMMARY, ",,,");
        builder.define(DATA_SUGAR_BOOST, 0.0F);
        builder.define(DATA_LOOT_COUNT, 0);
        builder.define(DATA_MAGNET_ITEM, ItemStack.EMPTY);
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        if (isEagleArtillery()) {
            return EntityDimensions.fixed(2.25F, 2.25F);
        }
        return super.getDefaultDimensions(pose);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_DEFINITION_ID.equals(key)) {
            this.statsDirty = true;
            this.refreshDimensions();
        } else if (DATA_BUFF_FLAGS.equals(key) || DATA_SLOT_SUMMARY.equals(key) || DATA_SUGAR_BOOST.equals(key)) {
            this.statsDirty = true;
        }
    }

    public void setDefinition(TurretDefinition def) {
        this.cachedDefinition = def;
        this.entityData.set(DATA_DEFINITION_ID, def.id().toString());
        this.statsDirty = true;
        applyBaseAttributes(def);
        this.refreshDimensions();
    }

    public TurretDefinition getDefinition() {
        ResourceLocation syncedId = ResourceLocation.tryParse(this.entityData.get(DATA_DEFINITION_ID));
        int gen = TurretDefinitions.reloadGeneration();
        if (syncedId != null && (!syncedId.equals(cachedDefinition.id()) || gen != lastDefGeneration)) {
            cachedDefinition = TurretDefinitions.getOrDefault(syncedId);
            lastDefGeneration = gen;
            statsDirty = true;
            applyBaseAttributes(cachedDefinition);
        }
        return cachedDefinition;
    }

    private void applyBaseAttributes(TurretDefinition def) {
        AttributeInstance armor = this.getAttribute(Attributes.ARMOR);
        if (armor != null) {
            armor.setBaseValue(def.baseArmor());
        }
    }

    public void setBasePos(@Nullable BlockPos pos) {
        this.basePos = pos != null ? pos.immutable() : null;
    }

    public BlockPos getEffectiveBasePos() {
        return this.basePos != null ? this.basePos : this.blockPosition();
    }

    public void queueTripleLaunchSound() {
        this.queuedLaunchSounds = Math.max(this.queuedLaunchSounds, 2);
    }

    public void scheduleDelayedAction(int delayTicks, Runnable action) {
        if (delayTicks <= 0) {
            action.run();
        } else {
            this.delayedActions.add(new DelayedAction(delayTicks, action));
        }
    }

    public int nextAttackCycle() {
        return this.attackCycle++;
    }

    public double getSpinUpHeat() {
        return this.spinUpHeat;
    }

    public void advanceSpinUp(double delta) {
        this.spinUpHeat = Mth.clamp(this.spinUpHeat + delta, 0.0, 1.0);
        this.lastAttackTick = this.tickCount;
    }

    public boolean isShakingLowHealth() {
        return !getDefinition().trainingDummy()
                && this.getMaxHealth() > 0.0F
                && (this.getHealth() / this.getMaxHealth()) < 0.25F;
    }

    public SimpleContainer getTurretInventory() {
        return inventory;
    }

    public TargetMode getTargetMode() {
        return TargetMode.byId(this.entityData.get(DATA_TARGET_MODE));
    }

    public void setTargetMode(TargetMode mode) {
        this.entityData.set(DATA_TARGET_MODE, mode.id());
        if (mode == TargetMode.CEASE_FIRE) {
            this.lockedTarget = null;
            resetInfernoLock();
        }
    }

    public boolean isInfernoTower() {
        return TurretDefinitions.BEHAVIOR_HELLRAISER.equals(getDefinition().attackBehaviorId());
    }

    public boolean isEagleArtillery() {
        return TurretDefinitions.BEHAVIOR_EAGLE_ARTILLERY.equals(getDefinition().attackBehaviorId());
    }

    public boolean isEagleAlwaysAlert() {
        return this.entityData.get(DATA_EAGLE_ALWAYS_ALERT);
    }

    public void setEagleAlwaysAlert(boolean alwaysAlert) {
        this.entityData.set(DATA_EAGLE_ALWAYS_ALERT, alwaysAlert);
    }

    public String getEagleLockPosCsv() {
        return this.entityData.get(DATA_EAGLE_LOCK_POS);
    }

    public boolean hasActiveEagleReticle() {
        return isEagleArtillery() && !getEagleLockPosCsv().isEmpty();
    }

    public int getEagleRecoilTick() {
        return this.entityData.get(DATA_EAGLE_RECOIL_TICK);
    }

    private void syncEagleLockPos(@Nullable Vec3 pos) {
        String encoded = pos == null ? ""
                : String.format(java.util.Locale.ROOT, "%.2f,%.2f,%.2f", pos.x, pos.y, pos.z);
        if (!encoded.equals(this.entityData.get(DATA_EAGLE_LOCK_POS))) {
            this.entityData.set(DATA_EAGLE_LOCK_POS, encoded);
        }
    }

    public boolean isInfernoMultiMode() {
        return this.entityData.get(DATA_INFERNO_MULTI_MODE);
    }

    public void setInfernoMultiMode(boolean multi) {
        boolean changed = this.entityData.get(DATA_INFERNO_MULTI_MODE) != multi;
        this.entityData.set(DATA_INFERNO_MULTI_MODE, multi);
        if (changed) {
            resetInfernoLock();
        }
    }

    public void toggleInfernoMultiMode(@Nullable ServerPlayer actor) {
        if (!isInfernoTower()) {
            return;
        }
        boolean next = !isInfernoMultiMode();
        setInfernoMultiMode(next);
        if (actor != null) {
            actor.displayClientMessage(Component.translatable(next
                    ? "message.silence_turrets.inferno_mode_multi"
                    : "message.silence_turrets.inferno_mode_single"), true);
            if (!TurretConfig.muteTurretSounds() && this.level() instanceof ServerLevel sl) {
                sl.playSound(null, this.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(),
                        SoundSource.BLOCKS, 0.7F, next ? 1.35F : 0.85F);
            }
        }
    }

    public boolean isInfernoCryo() {
        return this.entityData.get(DATA_INFERNO_CRYO);
    }

    public float getInfernoHeat() {
        return this.entityData.get(DATA_INFERNO_HEAT);
    }

    public String getInfernoTargetsCsv() {
        return this.entityData.get(DATA_INFERNO_TARGETS);
    }

    public boolean hasActiveInfernoBeams() {
        return isInfernoTower() && !getInfernoTargetsCsv().isEmpty();
    }

    public double getInfernoEyeHeight() {
        int tier = getDefinition().tier();
        return tier <= 2 ? 1.3125 : (tier == 3 ? 1.375 : 1.40625);
    }

    private void resetInfernoLock() {
        this.infernoPrimaryTargetId = -1;
        this.infernoLosGraceTicks = 0;
        this.infernoDamageTickCounter = 0;
        this.infernoHeatInternal = 0.0F;
        this.infernoMultiTargetIds.clear();
        syncInfernoHeat(0.0F);
        syncInfernoTargets("");
    }

    private void syncInfernoHeat(float heat) {
        float clamped = Mth.clamp(heat, 0.0F, 1.0F);
        if (Math.abs(clamped - lastSyncedInfernoHeat) >= 0.03F
                || (clamped == 0.0F && lastSyncedInfernoHeat != 0.0F)
                || (clamped >= 0.99F && lastSyncedInfernoHeat < 0.99F)) {
            lastSyncedInfernoHeat = clamped;
            this.entityData.set(DATA_INFERNO_HEAT, clamped);
        }
    }

    private void syncInfernoTargets(String csv) {
        if (!csv.equals(lastSyncedInfernoTargets)) {
            lastSyncedInfernoTargets = csv;
            this.entityData.set(DATA_INFERNO_TARGETS, csv);
        }
    }

    public void applyAlchemistBrew(int ticks) {
        if (getDefinition().hostile() || getDefinition().trainingDummy()) {
            return;
        }
        boolean wasActive = this.alchemistBuffTicks > 0;
        this.alchemistBuffTicks = Math.max(this.alchemistBuffTicks, ticks);
        if (!wasActive) {
            this.statsDirty = true;
        }
    }

    public void applyRadarAura(int ticks) {
        if (getDefinition().hostile() || getDefinition().trainingDummy()) {
            return;
        }
        boolean wasActive = this.radarAuraTicks > 0;
        this.radarAuraTicks = Math.max(this.radarAuraTicks, ticks);
        if (!wasActive) {
            this.statsDirty = true;
        }
    }

    public void applyRadarOverclock(int ticks) {
        if (getDefinition().hostile() || getDefinition().trainingDummy()) {
            return;
        }
        boolean wasActive = this.radarOverclockTicks > 0;
        this.radarOverclockTicks = Math.max(this.radarOverclockTicks, ticks);
        if (!wasActive) {
            this.statsDirty = true;
        }
    }

    public int getBuffFlags() {
        return this.entityData.get(DATA_BUFF_FLAGS);
    }

    public boolean hasAlchemistBrew() {
        return (getBuffFlags() & BUFF_ALCHEMIST_BREW) != 0;
    }

    public boolean hasRadarAura() {
        return (getBuffFlags() & BUFF_RADAR_AURA) != 0;
    }

    public boolean hasRadarOverclock() {
        return (getBuffFlags() & BUFF_RADAR_OVERCLOCK) != 0;
    }

    public boolean hasHighGroundBonus() {
        return (getBuffFlags() & BUFF_HIGH_GROUND) != 0;
    }

    public boolean isRedstoneSuppressed() {
        return (getBuffFlags() & BUFF_REDSTONE_HOLD) != 0;
    }

    public int getSpecialState() {
        return this.entityData.get(DATA_SPECIAL_STATE);
    }

    public void setSpecialState(int value) {
        if (this.entityData.get(DATA_SPECIAL_STATE) != value) {
            this.entityData.set(DATA_SPECIAL_STATE, value);
        }
    }

    public BlockPos getBarracksRallyPos() {
        if (this.barracksRallyPos != null) {
            return this.barracksRallyPos;
        }
        return this.blockPosition().offset(0, 0, 3);
    }

    public void setBarracksRallyPos(BlockPos pos) {
        this.barracksRallyPos = pos.immutable();
    }

    public int getComparatorSignal() {
        if (isInfernoTower()) {
            return Mth.clamp(Math.round(getInfernoHeat() * 15.0F), 0, 15);
        }
        if (TurretDefinitions.BEHAVIOR_SPARKY_CANNON.equals(getDefinition().attackBehaviorId())) {
            return Mth.clamp(getSpecialState() * 5, 0, 15);
        }
        if (TurretDefinitions.BEHAVIOR_EAGLE_ARTILLERY.equals(getDefinition().attackBehaviorId())) {
            return Mth.clamp(getSpecialState() * 5, 0, 15);
        }
        if (TurretDefinitions.BEHAVIOR_TACTICAL_RADAR.equals(getDefinition().attackBehaviorId())) {
            return radarCallCooldown <= 0 ? 15 : Math.max(1, 15 - (radarCallCooldown * 14) / 500);
        }
        float ratio = this.getMaxHealth() > 0.0F ? (this.getHealth() / this.getMaxHealth()) : 0.0F;
        return Mth.clamp(Math.round(ratio * 15.0F), 1, 15);
    }

    private void syncBuffFlags() {
        int flags = 0;
        if (alchemistBuffTicks > 0) flags |= BUFF_ALCHEMIST_BREW;
        if (radarAuraTicks > 0) flags |= BUFF_RADAR_AURA;
        if (radarOverclockTicks > 0) flags |= BUFF_RADAR_OVERCLOCK;
        if (highGroundActive) flags |= BUFF_HIGH_GROUND;
        if (redstoneSuppressed) flags |= BUFF_REDSTONE_HOLD;
        if (flags != lastSyncedBuffFlags) {
            lastSyncedBuffFlags = flags;
            this.entityData.set(DATA_BUFF_FLAGS, flags);
        }
    }

    private boolean computeHighGroundStatus(ServerLevel level) {
        if (getDefinition().supportPylon() || getDefinition().trainingDummy()) {
            return false;
        }
        // 1. Direct combat elevation check (>= 4 blocks above active target)
        LivingEntity active = this.lockedTarget;
        if (active == null && infernoPrimaryTargetId >= 0) {
            Entity e = level.getEntity(infernoPrimaryTargetId);
            if (e instanceof LivingEntity living && living.isAlive()) {
                active = living;
            }
        }
        if (active != null && active.isAlive()) {
            return (this.getY() - active.getY()) >= 4.0;
        }
        // 2. Idle watchtower perch check: open air drop >= 4 blocks on at least 2 cardinal edges
        BlockPos base = getEffectiveBasePos();
        int openDrops = 0;
        int[][] dirs = {{2, 0}, {-2, 0}, {0, 2}, {0, -2}};
        for (int[] d : dirs) {
            boolean clear = true;
            for (int dy = 0; dy <= 3; dy++) {
                if (!level.getBlockState(base.offset(d[0], -dy, d[1])).isAir()) {
                    clear = false;
                    break;
                }
            }
            if (clear) {
                openDrops++;
            }
        }
        return openDrops >= 2;
    }

    public TargetPriority getTargetPriority() {
        return TargetPriority.byId(this.entityData.get(DATA_TARGET_PRIORITY));
    }

    public void setTargetPriority(TargetPriority priority) {
        this.entityData.set(DATA_TARGET_PRIORITY, priority.id());
    }

    public double getCandySugarBoost() {
        return this.level().isClientSide ? this.entityData.get(DATA_SUGAR_BOOST) : this.candySugarBoost;
    }

    public void setCandySugarBoost(double boost) {
        this.candySugarBoost = Mth.clamp(boost, 0.0, 0.55);
        if (!this.level().isClientSide) {
            this.entityData.set(DATA_SUGAR_BOOST, (float) this.candySugarBoost);
        }
        this.statsDirty = true;
    }

    public void toggleEagleAlwaysAlert(@Nullable ServerPlayer player) {
        if (!isEagleArtillery()) {
            return;
        }
        boolean next = !isEagleAlwaysAlert();
        setEagleAlwaysAlert(next);
        if (player != null) {
            com.silenceturrets.util.TacticalNotice.send(player, com.silenceturrets.util.TacticalNotice.Kind.TACTICAL,
                    Component.translatable(next
                            ? "message.silence_turrets.eagle_mode_always"
                            : "message.silence_turrets.eagle_mode_threat"));
        }
        if (!TurretConfig.muteTurretSounds() && this.level() instanceof ServerLevel sl) {
            sl.playSound(null, this.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(),
                    SoundSource.BLOCKS, 0.75F, next ? 1.35F : 0.9F);
        }
    }

    private void syncSlotSummary() {
        if (this.level() == null || this.level().isClientSide) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < INVENTORY_SIZE; i++) {
            if (i > 0) sb.append(',');
            ItemStack s = inventory.getItem(i);
            if (!s.isEmpty()) {
                sb.append(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()));
            }
        }
        String encoded = sb.toString();
        if (!encoded.equals(this.entityData.get(DATA_SLOT_SUMMARY))) {
            this.entityData.set(DATA_SLOT_SUMMARY, encoded);
        }
    }

    /**
     * Returns 4 displayable ItemStacks representing installed modules/armor on BOTH server and client
     * (even when TurretMenu is closed), enabling TurretTacticalHud icons and accurate client stats.
     */
    public ItemStack[] getDisplaySlotItems() {
        ItemStack[] out = new ItemStack[INVENTORY_SIZE];
        boolean hasContainerItem = false;
        for (int i = 0; i < INVENTORY_SIZE; i++) {
            ItemStack s = inventory.getItem(i);
            out[i] = s;
            if (!s.isEmpty()) {
                hasContainerItem = true;
            }
        }
        if (!this.level().isClientSide || hasContainerItem) {
            return out;
        }
        String csv = this.entityData.get(DATA_SLOT_SUMMARY);
        if (csv != null && !csv.isEmpty()) {
            String[] parts = csv.split(",", -1);
            for (int i = 0; i < Math.min(INVENTORY_SIZE, parts.length); i++) {
                String idStr = parts[i].trim();
                if (!idStr.isEmpty()) {
                    ResourceLocation id = ResourceLocation.tryParse(idStr);
                    if (id != null) {
                        Item resolved = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id);
                        if (resolved != null && resolved != net.minecraft.world.item.Items.AIR) {
                            out[i] = new ItemStack(resolved);
                        }
                    }
                }
            }
        }
        return out;
    }

    public TurretStatsSnapshot getStats() {
        if (this.level() instanceof ServerLevel serverLevel) {
            TurretTechSavedData tech = TurretTechSavedData.get(serverLevel);
            if (statsDirty || tech.revision() != lastTechRevision || TurretConfig.revision() != lastConfigRevision) {
                recalculateStats(tech);
            }
        } else {
            TurretTechSavedData clientTech = com.silenceturrets.progression.ClientTechCache.snapshot();
            if (statsDirty || clientTech.revision() != lastTechRevision || TurretConfig.revision() != lastConfigRevision) {
                recalculateStats(clientTech);
            }
        }
        return cachedStats;
    }

    private void recalculateStats(TurretTechSavedData tech) {
        TurretDefinition def = getDefinition();
        TurretStatsBuilder builder = new TurretStatsBuilder();

        ItemStack[] slots = getDisplaySlotItems();
        for (int slot = 0; slot < INVENTORY_SIZE; slot++) {
            ItemStack stack = slots[slot];
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            if (stack.getItem() instanceof ITurretModule module) {
                module.applyModifiers(stack, builder);
            } else if (stack.getItem() instanceof ITurretArmor armor) {
                armor.applyModifiers(stack, builder);
            }
        }

        boolean friendlyTurret = !def.hostile() && !def.trainingDummy();
        double effectiveSugar = friendlyTurret ? getCandySugarBoost() : 0.0;
        if (effectiveSugar > 0.0) {
            builder.additiveSpeed += effectiveSugar;
        }
        boolean client = this.level().isClientSide;
        if (friendlyTurret && (client ? hasAlchemistBrew() : alchemistBuffTicks > 0)) {
            builder.additiveDamage += 0.25;
            builder.additiveSpeed += 0.20;
            builder.bonusRange += 2.0;
            builder.frailtyPercent = Math.max(builder.frailtyPercent, 15);
        }
        if (friendlyTurret && (client ? hasRadarAura() : radarAuraTicks > 0)) {
            builder.bonusRange += 3.0;
            builder.additiveSpeed += 0.10;
        }
        if (friendlyTurret && (client ? hasRadarOverclock() : radarOverclockTicks > 0)) {
            builder.additiveSpeed += 0.45;
            builder.additiveDamage += 0.15;
        }
        if (friendlyTurret && (client ? hasHighGroundBonus() : highGroundActive)) {
            builder.additiveDamage += 0.12;
            builder.bonusRange += def.baseRange() * 0.15;
        }
        this.cachedStats = builder.build(def, tech);
        this.lastTechRevision = tech.revision();
        this.lastConfigRevision = TurretConfig.revision();
        this.statsDirty = false;

        if (!this.level().isClientSide) {
            boolean cryoActive = (isInfernoTower() || isEagleArtillery())
                    && (cachedStats.cryoInferno() || cachedStats.dryIceLevel() > 0);
            if (this.entityData.get(DATA_INFERNO_CRYO) != cryoActive) {
                this.entityData.set(DATA_INFERNO_CRYO, cryoActive);
            }
        }

        AttributeInstance maxHp = this.getAttribute(Attributes.MAX_HEALTH);
        if (maxHp != null && Math.abs(maxHp.getBaseValue() - cachedStats.maxHealth()) > 0.01) {
            double oldMax = maxHp.getBaseValue();
            maxHp.setBaseValue(cachedStats.maxHealth());
            if (this.getHealth() > cachedStats.maxHealth()) {
                this.setHealth((float) cachedStats.maxHealth());
            } else if (cachedStats.maxHealth() > oldMax && this.tickCount > 1) {
                this.heal((float) (cachedStats.maxHealth() - oldMax));
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        this.setDeltaMovement(0.0, Math.min(0.0, this.getDeltaMovement().y), 0.0);

        if (!(this.level() instanceof ServerLevel serverLevel) || !this.isAlive()) {
            if (this.level().isClientSide && this.isAlive()) {
                if (isInfernoTower()) {
                    tickClientInfernoParticles();
                }
                if (isEagleArtillery()) {
                    tickClientEagleParticles();
                }
                if (hasAlchemistBrew() && this.tickCount % 6 == 0) {
                    this.level().addParticle(ParticleTypes.WITCH,
                            this.getX() + (this.random.nextDouble() - 0.5) * 0.7,
                            this.getY() + 0.6 + this.random.nextDouble() * 0.6,
                            this.getZ() + (this.random.nextDouble() - 0.5) * 0.7,
                            0.0, 0.04, 0.0);
                }
                if (hasRadarOverclock() && this.tickCount % 4 == 0) {
                    this.level().addParticle(ParticleTypes.ELECTRIC_SPARK,
                            this.getX() + (this.random.nextDouble() - 0.5) * 0.8,
                            this.getY() + 0.7 + this.random.nextDouble() * 0.6,
                            this.getZ() + (this.random.nextDouble() - 0.5) * 0.8,
                            0.0, 0.05, 0.0);
                }
            }
            return;
        }

        // Tick temporary aura/overclock timers & update stats cleanly only on expiry
        if (alchemistBuffTicks > 0 && --alchemistBuffTicks == 0) {
            statsDirty = true;
        }
        if (radarAuraTicks > 0 && --radarAuraTicks == 0) {
            statsDirty = true;
        }
        if (radarOverclockTicks > 0 && --radarOverclockTicks == 0) {
            statsDirty = true;
        }
        if (radarCallCooldown > 0) {
            radarCallCooldown--;
        }

        TurretDefinition def = getDefinition();

        // Redstone pedestal control & Tactical Radar Call-to-Arms Overclock (checked every 10t)
        if (this.tickCount % 10 == 0 && !def.hostile() && !def.trainingDummy()) {
            BlockPos bp = getEffectiveBasePos();
            boolean powered = serverLevel.hasNeighborSignal(bp);
            if (TurretDefinitions.BEHAVIOR_TACTICAL_RADAR.equals(def.attackBehaviorId())) {
                redstoneSuppressed = false;
                if (powered && radarCallCooldown <= 0) {
                    radarCallCooldown = 500; // 25s cooldown
                    AABB ocArea = this.getBoundingBox().inflate(12.0);
                    for (BaseTurretEntity ally : serverLevel.getEntitiesOfClass(BaseTurretEntity.class, ocArea)) {
                        if (ally != this && ally.isAlive() && !ally.getDefinition().hostile() && !ally.getDefinition().trainingDummy()) {
                            ally.applyRadarOverclock(160); // 8s +45% SPD, +15% DMG!
                        }
                    }
                    serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 1.35, this.getZ(),
                            28, 2.2, 0.5, 2.2, 0.14);
                    serverLevel.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.4, this.getZ(),
                            14, 1.5, 0.4, 1.5, 0.08);
                    if (!TurretConfig.muteTurretSounds()) {
                        serverLevel.playSound(null, bp, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.9F, 1.35F);
                    }
                }
            } else {
                if (powered != redstoneSuppressed) {
                    redstoneSuppressed = powered;
                    if (redstoneSuppressed) {
                        this.lockedTarget = null;
                        resetInfernoLock();
                    }
                }
            }
        }

        // High-Ground Elevation Bonus check every 20t
        if (this.tickCount % 20 == 0) {
            boolean nextHigh = computeHighGroundStatus(serverLevel);
            if (nextHigh != highGroundActive) {
                highGroundActive = nextHigh;
                statsDirty = true;
            }
        }
        syncBuffFlags();

        TurretStatsSnapshot stats = getStats();

        // Tick lightweight per-turret delayed actions (zero global queue, auto-cleared on death/unload)
        if (!delayedActions.isEmpty()) {
            Iterator<DelayedAction> it = delayedActions.iterator();
            List<Runnable> ready = null;
            while (it.hasNext()) {
                DelayedAction da = it.next();
                if (--da.ticksLeft <= 0) {
                    if (ready == null) {
                        ready = new ArrayList<>(2);
                    }
                    ready.add(da.action);
                    it.remove();
                }
            }
            if (ready != null) {
                for (Runnable r : ready) {
                    if (this.isAlive() && !this.isRemoved()) {
                        r.run();
                    }
                }
            }
        }

        // Smoothly cool down spin-up heat (e.g. Rapid Electro Lv2) after 2s out of combat
        if (spinUpHeat > 0.0 && (this.tickCount - lastAttackTick) > 40) {
            spinUpHeat = Math.max(0.0, spinUpHeat - 0.02);
        }

        // Zero-allocation staggered launch sound playback (iconic triple whoosh for Firework Launcher)
        if (queuedLaunchSounds > 0) {
            queuedLaunchSounds--;
            if (!TurretConfig.muteTurretSounds()) {
                serverLevel.playSound(null, this.blockPosition(), net.minecraft.sounds.SoundEvents.FIREWORK_ROCKET_LAUNCH,
                        net.minecraft.sounds.SoundSource.BLOCKS, 0.9F, 1.0F + queuedLaunchSounds * 0.08F);
            }
        }

        // Training dummy: auto-reset HP after 3s out of combat and never fires
        if (def.trainingDummy()) {
            if (this.tickCount - dummyLastHitTick >= 60 && this.getHealth() < this.getMaxHealth()) {
                this.setHealth(this.getMaxHealth());
                this.dummyWindowDamage = 0.0;
            }
            return;
        }

        // Passive regeneration every 20 ticks (strictly friendly turrets only — hostile turrets NEVER regen from global tech!)
        if (!def.hostile()) {
            double bhCoreHeal = (def.id().getPath().contains("black_hole") && stats.drivingCore3Count() > 0)
                    ? stats.drivingCore3Count() * 0.5 : 0.0;
            double passiveHeal = stats.healPerSecond() + (def.supportPylon() && def.tier() >= 4 ? 2.0 : 0.0) + bhCoreHeal;
            if (TurretConfig.enablePassiveOutOfCombatRegen() && passiveHeal > 0.0 && this.getHealth() < this.getMaxHealth()) {
                passiveRegenTicks++;
                if (passiveRegenTicks >= 20) {
                    passiveRegenTicks = 0;
                    this.heal((float) passiveHeal);
                }
            }
            tickLootLogistics(serverLevel);
            if (!magnetHeldItem.isEmpty()) {
                tickMagnetDigest(serverLevel, stats);
            }
        }

        // Tick module & armor periodic hooks
        for (int slot = 0; slot < INVENTORY_SIZE; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.getItem() instanceof ITurretModule module) {
                module.onTurretTick(serverLevel, this, stack);
            } else if (stack.getItem() instanceof ITurretArmor armor) {
                armor.onTurretTick(serverLevel, this, stack);
            }
        }

        // Redstone Hold-Fire cleanly suspends combat for powered pedestals
        if (redstoneSuppressed) {
            return;
        }

        // Dedicated continuous CoC Inferno / Cryo Inferno Tower beam state machine
        if (isInfernoTower()) {
            tickInfernoTower(serverLevel, def, stats);
            return;
        }

        // Dedicated 4-phase CoC Eagle Artillery 3x3 Monument state machine (DORMANT -> AWAKENING -> LOCKING -> FIRING)
        if (isEagleArtillery()) {
            tickEagleArtillery(serverLevel, def, stats);
            return;
        }

        // Dedicated CR Sparky Cannon 3-stage visible coil charge state machine (0 -> 1 -> 2 -> 3 -> NUKE!)
        if (TurretDefinitions.BEHAVIOR_SPARKY_CANNON.equals(def.attackBehaviorId())) {
            int stage = getSpecialState();
            int ticksPerStage = Math.max(12, stats.cooldownTicks() / 3);
            if (stage < 3) {
                sparkyChargeTick++;
                if (sparkyChargeTick >= ticksPerStage) {
                    sparkyChargeTick = 0;
                    int next = stage + 1;
                    setSpecialState(next);
                    serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 0.95, this.getZ(),
                            6 + next * 4, 0.45, 0.35, 0.45, 0.08);
                    if (!TurretConfig.muteTurretSounds()) {
                        serverLevel.playSound(null, this.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                                SoundSource.BLOCKS, 0.55F, 0.75F + next * 0.35F);
                    }
                }
                return;
            }
            // Fully charged (Stage 3): wait for valid target, then unleash devastating super-blast & reset charge!
            if (standbyTicks > 0) {
                standbyTicks--;
                return;
            }
            if (!TurretTargeting.isValidTarget(this, lockedTarget, stats.range())) {
                lockedTarget = TurretTargeting.findBestTarget(this, stats.range());
            }
            if (lockedTarget == null) {
                standbyTicks = 6;
                return;
            }
            lookAtTarget(lockedTarget);
            TurretAttackBehavior sparkyBehavior = TurretAttackBehaviors.get(def.attackBehaviorId());
            if (sparkyBehavior.perform(serverLevel, this, lockedTarget, stats)) {
                setSpecialState(0);
                sparkyChargeTick = 0;
            }
            return;
        }

        // Handle queued burst shots
        if (burstRemaining > 0) {
            if (burstDelayTicks > 0) {
                burstDelayTicks--;
            } else if (lockedTarget != null && TurretTargeting.isValidTarget(this, lockedTarget, stats.range())) {
                TurretAttackBehavior behavior = TurretAttackBehaviors.get(def.attackBehaviorId());
                behavior.perform(serverLevel, this, lockedTarget, stats);
                burstRemaining--;
                burstDelayTicks = 3;
            } else {
                burstRemaining = 0;
            }
        }

        if (attackCooldown > 0) {
            attackCooldown--;
            return;
        }

        // Support pylons pulse without needing a hostile target
        if (def.supportPylon()) {
            TurretAttackBehavior behavior = TurretAttackBehaviors.get(def.attackBehaviorId());
            if (behavior.perform(serverLevel, this, null, stats)) {
                attackCooldown = stats.cooldownTicks();
            }
            return;
        }

        if (!def.hostile() && getTargetMode() != TargetMode.CEASE_FIRE
                && Retaliation.fire(serverLevel, defenderOwner, this, stats.range(), stats.damage())) {
            attackCooldown = stats.cooldownTicks();
            return;
        }

        // Smart standby throttling when no enemies are nearby
        if (standbyTicks > 0) {
            standbyTicks--;
            return;
        }

        boolean amethystNeedsUncaged = TurretDefinitions.BEHAVIOR_AMETHYST_CANNON.equals(def.attackBehaviorId())
                && ModContent.PARASITISM != null
                && lockedTarget != null
                && lockedTarget.hasEffect(ModContent.PARASITISM);
        if (!TurretTargeting.isValidTarget(this, lockedTarget, stats.range()) || amethystNeedsUncaged) {
            lockedTarget = TurretTargeting.findBestTarget(this, stats.range());
        }

        if (lockedTarget == null) {
            standbyTicks = 10;
            return;
        }

        // Aim turret head smoothly toward target
        lookAtTarget(lockedTarget);

        TurretAttackBehavior behavior = TurretAttackBehaviors.get(def.attackBehaviorId());
        if (behavior.perform(serverLevel, this, lockedTarget, stats)) {
            int cd = stats.cooldownTicks();
            if (spinUpHeat > 0.0 && def.id().getPath().equals("rapid_electro_turret_level2")) {
                cd = Math.max(4, (int) Math.round(cd / (1.0 + spinUpHeat)));
            }
            attackCooldown = cd;
            if (stats.burstShots() > 1) {
                burstRemaining = stats.burstShots() - 1;
                burstDelayTicks = 3;
            }
        }
    }

    private void tickInfernoTower(ServerLevel level, TurretDefinition def, TurretStatsSnapshot stats) {
        if (!def.hostile() && getTargetMode() == TargetMode.CEASE_FIRE) {
            resetInfernoLock();
            return;
        }
        int tier = def.tier();
        boolean multi = isInfernoMultiMode();
        boolean cryo = isInfernoCryo();

        if (!multi) {
            // === SINGLE-TARGET MODE (Classic CoC Strict Reset + 3-Stage Exponential Heat) ===
            LivingEntity primary = null;
            if (infernoPrimaryTargetId >= 0) {
                Entity e = level.getEntity(infernoPrimaryTargetId);
                if (e instanceof LivingEntity living && living.isAlive() && !living.isRemoved()
                        && this.distanceToSqr(living) <= stats.range() * stats.range()) {
                    if (TurretTargeting.isValidTarget(this, living, stats.range())) {
                        primary = living;
                        infernoLosGraceTicks = 0;
                    } else if (!living.isSpectator() && infernoLosGraceTicks < 8) {
                        // Brief 0.4s LOS grace window before strict CoC reset
                        primary = living;
                        infernoLosGraceTicks++;
                    }
                }
            }

            if (primary == null) {
                // Strict CoC reset whenever target dies, leaves range, or breaks LOS!
                if (infernoPrimaryTargetId != -1 || infernoHeatInternal > 0.0F) {
                    resetInfernoLock();
                }
                if (standbyTicks > 0) {
                    standbyTicks--;
                    return;
                }
                LivingEntity next = TurretTargeting.findBestTarget(this, stats.range());
                if (next == null) {
                    standbyTicks = 5;
                    return;
                }
                primary = next;
                infernoPrimaryTargetId = next.getId();
                infernoLosGraceTicks = 0;
                infernoHeatInternal = 0.0F;
                infernoDamageTickCounter = 0;
            }

            // Tier-accelerated exponential ramp (1.0 / 1.20 / 1.25 / 1.35) + attack speed scaling
            double tierRamp = switch (tier) {
                case 1 -> 1.00;
                case 2 -> 1.20;
                case 3 -> 1.25;
                default -> 1.35;
            };
            double speedFactor = net.minecraft.util.Mth.clamp(4.0 / Math.max(1, stats.cooldownTicks()), 0.75, 2.2);
            infernoHeatInternal = Math.min(1.0F, infernoHeatInternal + (float) ((tierRamp * speedFactor) / 70.0));
            syncInfernoHeat(infernoHeatInternal);

            // Optional Multishot chip splits 1 secondary beam at 40% damage
            LivingEntity secondary = null;
            if (stats.multishot()) {
                for (LivingEntity cand : TurretTargeting.findBestTargets(this, stats.range(), 2)) {
                    if (cand.getId() != primary.getId()) {
                        secondary = cand;
                        break;
                    }
                }
            }

            String csv = secondary != null
                    ? (primary.getId() + "," + secondary.getId())
                    : Integer.toString(primary.getId());
            syncInfernoTargets(csv);

            // Continuous 4-tick (5 Hz) i-frame-bypassing burn / freeze pulse
            if (++infernoDamageTickCounter >= 4) {
                infernoDamageTickCounter = 0;
                int stage = infernoHeatInternal >= 0.99F ? 3 : (infernoHeatInternal >= 0.43F ? 2 : 1);
                double stageMult;
                if (stage == 1) {
                    stageMult = 1.0;
                } else if (stage == 2) {
                    double frac = (infernoHeatInternal - 0.43) / 0.56;
                    stageMult = 2.2 + frac * 2.3;
                } else {
                    stageMult = switch (tier) {
                        case 1 -> 9.5;
                        case 2 -> 10.5;
                        case 3 -> 11.5;
                        default -> 12.5;
                    };
                }
                double pulseDmg = stats.damage() * stageMult * 0.20;
                applyInfernoPulse(level, primary, pulseDmg, stage, tier, cryo, stats, true);
                if (secondary != null && secondary.isAlive()) {
                    applyInfernoPulse(level, secondary, pulseDmg * 0.40, Math.min(2, stage), tier, cryo, stats, false);
                }
                if (!primary.isAlive()) {
                    resetInfernoLock();
                }
            }

            playInfernoHum(level, cryo, infernoHeatInternal);
        } else {
            // === MULTI-TARGET MODE (3 / 4 / 5 / 6 Synchronized Beams; +2 with Multishot!) ===
            int maxBeams = 2 + tier + (stats.multishot() ? 2 : 0);
            List<LivingEntity> locked = new ArrayList<>(maxBeams);

            // Keep previously locked valid targets first so beams stay sticky and smooth
            for (int id : infernoMultiTargetIds) {
                if (locked.size() >= maxBeams) {
                    break;
                }
                Entity e = level.getEntity(id);
                if (e instanceof LivingEntity living && TurretTargeting.isValidTarget(this, living, stats.range())) {
                    locked.add(living);
                }
            }

            if (locked.size() < maxBeams && (standbyTicks <= 0 || !locked.isEmpty())) {
                for (LivingEntity cand : TurretTargeting.findBestTargets(this, stats.range(), maxBeams)) {
                    if (locked.size() >= maxBeams) {
                        break;
                    }
                    boolean exists = false;
                    for (LivingEntity cur : locked) {
                        if (cur.getId() == cand.getId()) {
                            exists = true;
                            break;
                        }
                    }
                    if (!exists) {
                        locked.add(cand);
                    }
                }
            }

            if (locked.isEmpty()) {
                if (!infernoMultiTargetIds.isEmpty() || infernoHeatInternal > 0.0F) {
                    resetInfernoLock();
                }
                if (standbyTicks > 0) {
                    standbyTicks--;
                } else {
                    standbyTicks = 5;
                }
                return;
            }
            standbyTicks = 0;

            infernoMultiTargetIds.clear();
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < locked.size(); i++) {
                int id = locked.get(i).getId();
                infernoMultiTargetIds.add(id);
                if (i > 0) {
                    sb.append(',');
                }
                sb.append(id);
            }
            infernoHeatInternal = 0.55F;
            syncInfernoHeat(infernoHeatInternal);
            syncInfernoTargets(sb.toString());

            // 5-tick (4 Hz) synchronized swarm melt / freeze pulse across all locked targets
            if (++infernoDamageTickCounter >= 5) {
                infernoDamageTickCounter = 0;
                double speedScale = net.minecraft.util.Mth.clamp(4.0 / Math.max(1, stats.cooldownTicks()), 0.75, 2.0);
                double pulseDmg = stats.damage() * 0.38 * speedScale;
                for (LivingEntity target : locked) {
                    if (target.isAlive()) {
                        applyInfernoPulse(level, target, pulseDmg, 2, tier, cryo, stats, false);
                    }
                }
            }

            playInfernoHum(level, cryo, 0.55F);
        }
    }

    private void applyInfernoPulse(ServerLevel level, LivingEntity target, double damage, int stage, int tier,
                                   boolean cryo, TurretStatsSnapshot stats, boolean allowStage3Explosion) {
        if (!target.isAlive() || damage <= 0.0) {
            return;
        }
        target.invulnerableTime = 0;
        boolean hit;
        if (cryo) {
            hit = target.hurt(new DamageSource(level.damageSources().freeze().typeHolder(), this), (float) damage);
            if (!hit && target.isAlive()) {
                target.invulnerableTime = 0;
                // Fallback for freeze-immune mobs (e.g. Strays) so Cryo Inferno still burns through with frost-magic
                hit = target.hurt(level.damageSources().indirectMagic(this, this), (float) (damage * 0.75));
            }
        } else {
            hit = target.hurt(level.damageSources().indirectMagic(this, this), (float) damage);
        }
        if (target.isAlive()) {
            target.invulnerableTime = 0;
        }

        if (hit) {
            notifyTargetHit(level, target, damage);
            ElementalReactionHandler.tryReact(level, this, target, damage,
                    cryo ? ElementalReactionHandler.Element.CRYO : ElementalReactionHandler.Element.FIRE);
            // Built-in Lv2+ continuous siphon lifesteal + module lifesteal
            double builtInHeal = tier <= 1 ? 0.0 : (tier == 2 ? 0.25 : (tier == 3 ? 0.40 : 0.60));
            double totalHeal = builtInHeal + stats.lifesteal() * 0.25;
            if (totalHeal > 0.0 && this.getHealth() < this.getMaxHealth()) {
                this.heal((float) totalHeal);
            }
        }

        if (target.isAlive()) {
            if (cryo) {
                target.clearFire();
                int freezeCap = target.getTicksRequiredToFreeze() + 140;
                target.setTicksFrozen(Math.min(freezeCap, target.getTicksFrozen() + (stage == 3 ? 34 : 22)));
                int slowAmp = stage == 1 ? 0 : (stage == 2 ? 1 : 3);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, slowAmp, false, true));
                if (stage >= 2 && ModContent.HYPOTHERMIA != null) {
                    target.addEffect(new MobEffectInstance(ModContent.HYPOTHERMIA, 80,
                            stage == 3 ? (1 + tier / 2) : 0, false, true));
                }
            } else {
                target.setRemainingFireTicks(Math.max(target.getRemainingFireTicks(), 60));
                if (stage >= 2) {
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, false, true));
                    // Classic CoC healing suppression: strip active regeneration on burning targets!
                    if (target.hasEffect(MobEffects.REGENERATION)) {
                        target.removeEffect(MobEffects.REGENERATION);
                    }
                }
                if (stage >= 3 && ModContent.INCINERATION != null) {
                    target.addEffect(new MobEffectInstance(ModContent.INCINERATION, 60, 0, false, true));
                }
            }
            if (stats.frailtyPercent() > 0 && ModContent.FRAILTY != null) {
                target.addEffect(new MobEffectInstance(ModContent.FRAILTY, 60, Math.max(0, stats.frailtyPercent() / 20), false, true));
            }
        } else {
            onTurretKill(level, target);
            // Lv3 / Lv4 Stage III Kill Detonation: Core Meltdown (Molten) or Glacial Shatter (Cryo)!
            if (allowStage3Explosion && tier >= 3 && stage >= 3) {
                triggerInfernoStage3Blast(level, target.getBoundingBox().getCenter(), tier, cryo, stats);
            }
        }
    }

    private void triggerInfernoStage3Blast(ServerLevel level, Vec3 center, int tier, boolean cryo, TurretStatsSnapshot stats) {
        double radius = 2.6;
        double blastDmg = stats.damage() * (tier >= 4 ? 3.2 : 2.2);
        AABB box = new AABB(center, center).inflate(radius);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && e != this && TurretTargeting.isValidTarget(this, e, stats.range() + 4.0))) {
            victim.invulnerableTime = 0;
            DamageSource src = cryo
                    ? new DamageSource(level.damageSources().freeze().typeHolder(), this)
                    : level.damageSources().indirectMagic(this, this);
            boolean hit = victim.hurt(src, (float) blastDmg);
            if (!hit && cryo && victim.isAlive()) {
                victim.invulnerableTime = 0;
                hit = victim.hurt(level.damageSources().indirectMagic(this, this), (float) (blastDmg * 0.75));
            }
            if (hit) {
                notifyTargetHit(level, victim, blastDmg);
            }
            if (victim.isAlive()) {
                victim.invulnerableTime = 0;
                if (cryo) {
                    victim.setTicksFrozen(Math.min(victim.getTicksRequiredToFreeze() + 140, victim.getTicksFrozen() + 60));
                    victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2, false, true));
                    if (ModContent.HYPOTHERMIA != null) {
                        victim.addEffect(new MobEffectInstance(ModContent.HYPOTHERMIA, 100, 1, false, true));
                    }
                } else {
                    victim.setRemainingFireTicks(Math.max(victim.getRemainingFireTicks(), 100));
                }
            } else {
                onTurretKill(level, victim);
            }
        }
        if (cryo) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, center.x, center.y, center.z, 24, 0.85, 0.65, 0.85, 0.08);
            level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z, 1, 0.0, 0.0, 0.0, 0.0);
            if (!TurretConfig.muteTurretSounds()) {
                level.playSound(null, BlockPos.containing(center), SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1.0F, 0.75F);
            }
        } else {
            level.sendParticles(ParticleTypes.LAVA, center.x, center.y, center.z, 16, 0.75, 0.55, 0.75, 0.08);
            level.sendParticles(ParticleTypes.FLAME, center.x, center.y, center.z, 18, 0.85, 0.65, 0.85, 0.08);
            level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z, 1, 0.0, 0.0, 0.0, 0.0);
            if (!TurretConfig.muteTurretSounds()) {
                level.playSound(null, BlockPos.containing(center), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 0.85F, 1.15F);
            }
        }
    }

    private void playInfernoHum(ServerLevel level, boolean cryo, float heat) {
        if (TurretConfig.muteTurretSounds() || this.tickCount % 12 != 0) {
            return;
        }
        if (cryo) {
            level.playSound(null, this.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.BLOCKS, 0.35F + heat * 0.35F, 0.85F + heat * 0.85F);
        } else {
            level.playSound(null, this.blockPosition(), SoundEvents.BLAZE_BURN,
                    SoundSource.BLOCKS, 0.25F + heat * 0.35F, 0.75F + heat * 0.95F);
        }
    }

    private void tickEagleArtillery(ServerLevel level, TurretDefinition def, TurretStatsSnapshot stats) {
        if (!def.hostile() && getTargetMode() == TargetMode.CEASE_FIRE) {
            setSpecialState(EAGLE_STATE_DORMANT);
            syncEagleLockPos(null);
            eagleShellsRemaining = 0;
            return;
        }

        int state = getSpecialState();
        boolean lv2 = def.tier() >= 5;
        boolean cryo = isInfernoCryo();

        // Active staggered orbital barrage firing phase
        if (state == EAGLE_STATE_FIRING) {
            if (eagleShellsRemaining > 0) {
                if (eagleShellTimer > 0) {
                    eagleShellTimer--;
                    return;
                }
                // Update landing point gently if original target moved
                Vec3 dst = eagleLockedPos != null ? eagleLockedPos : this.position().add(12.0, 0.0, 0.0);
                if (eaglePrimaryTargetId >= 0 && level.getEntity(eaglePrimaryTargetId) instanceof LivingEntity living && living.isAlive()) {
                    dst = living.position();
                    eagleLockedPos = dst;
                    syncEagleLockPos(dst);
                }
                double spread = eagleShellIndex == 0 ? 0.0 : 1.1;
                double ang = eagleShellIndex * 2.1;
                Vec3 jittered = dst.add(Math.cos(ang) * spread, 0.0, Math.sin(ang) * spread);

                Vec3 launchOrigin = this.position().add(0.0, 2.25, 0.0);
                double shockRadius = (lv2 ? 5.8 : 5.2) + (stats.explosiveRatio() > 0.0 ? 1.3 : 0.0);
                TurretProjectileEntity shell = TurretProjectileEntity.create(level, this, launchOrigin.x, launchOrigin.y, launchOrigin.z)
                        .setStyle(com.silenceturrets.turret.combat.ProjectileStyle.EAGLE_SHELL)
                        .configure((float) stats.damage(), 2 + stats.knockback(), 0, (float) stats.explosiveRatio(),
                                cryo ? 0 : Math.max(3, stats.fireSeconds()),
                                cryo ? Math.max(2, stats.dryIceLevel()) : stats.dryIceLevel(),
                                stats.frailtyPercent(), 0, 0, stats.lifesteal())
                        .setEagleArc(launchOrigin, jittered, shockRadius, cryo);
                level.addFreshEntity(shell);

                this.entityData.set(DATA_EAGLE_RECOIL_TICK, this.tickCount);
                level.sendParticles(cryo ? ParticleTypes.SNOWFLAKE : ParticleTypes.FLAME,
                        launchOrigin.x, launchOrigin.y, launchOrigin.z, 18, 0.5, 0.3, 0.5, 0.14);
                level.sendParticles(ParticleTypes.CLOUD,
                        launchOrigin.x, launchOrigin.y - 0.2, launchOrigin.z, 10, 0.7, 0.15, 0.7, 0.08);
                if (!TurretConfig.muteTurretSounds()) {
                    level.playSound(null, this.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH,
                            SoundSource.BLOCKS, 1.25F, 0.65F + eagleShellIndex * 0.08F);
                    level.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(),
                            SoundSource.BLOCKS, 0.55F, 1.35F);
                }

                eagleShellsRemaining--;
                eagleShellIndex++;
                eagleShellTimer = lv2 ? 8 : 9;
                if (eagleShellsRemaining <= 0) {
                    eagleCooldownTicks = Math.max(50, stats.cooldownTicks());
                    eaglePhaseTicks = 0;
                    syncEagleLockPos(null);
                    setSpecialState(EAGLE_STATE_AWAKENING); // Keep wings spread while cooling down between volleys!
                }
            }
            return;
        }

        // Locking phase (1.6s dramatic 3D reticle + sky-lock beam + rising charge pitch!)
        if (state == EAGLE_STATE_LOCKING) {
            eaglePhaseTicks++;
            if (eaglePrimaryTargetId >= 0 && level.getEntity(eaglePrimaryTargetId) instanceof LivingEntity living && living.isAlive()) {
                eagleLockedPos = living.position();
                syncEagleLockPos(eagleLockedPos);
            }
            int lockDuration = lv2 ? 26 : 32;
            if (eaglePhaseTicks % 8 == 0 && !TurretConfig.muteTurretSounds()) {
                level.playSound(null, this.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                        SoundSource.BLOCKS, 0.75F, 0.9F + (eaglePhaseTicks / (float) lockDuration) * 0.9F);
            }
            if (eaglePhaseTicks >= lockDuration) {
                eaglePhaseTicks = 0;
                eagleShellsRemaining = (lv2 ? 4 : 3) + (stats.multishot() ? 1 : 0);
                eagleShellTimer = 0;
                eagleShellIndex = 0;
                setSpecialState(EAGLE_STATE_FIRING);
            }
            return;
        }

        // Cooldown between volleys while awakened
        if (eagleCooldownTicks > 0) {
            eagleCooldownTicks--;
            return;
        }

        // Scan threats within 48/54 blocks every 10 ticks
        if (this.tickCount % 10 != 0 && state == EAGLE_STATE_DORMANT) {
            return;
        }
        if (this.getTargetMode() == TargetMode.CEASE_FIRE) {
            if (state != EAGLE_STATE_DORMANT) {
                setSpecialState(EAGLE_STATE_DORMANT);
                syncEagleLockPos(null);
                eaglePhaseTicks = 0;
            }
            return;
        }
        double range = stats.range();
        AABB scan = this.getBoundingBox().inflate(range);
        List<LivingEntity> hostiles = level.getEntitiesOfClass(LivingEntity.class, scan,
                e -> TurretTargeting.canFriendlyProjectileDamage(this, e)
                        && !(e instanceof BaseTurretEntity bt && bt.getDefinition().trainingDummy())
                        && this.distanceToSqr(e) <= range * range);
        boolean threatOk = isEagleAlwaysAlert()
                ? !hostiles.isEmpty()
                : (hostiles.size() >= 4 || hostiles.stream().anyMatch(e -> e.getMaxHealth() >= 60.0F));

        if (!threatOk) {
            if (state != EAGLE_STATE_DORMANT) {
                setSpecialState(EAGLE_STATE_DORMANT);
                syncEagleLockPos(null);
                eaglePhaseTicks = 0;
            }
            return;
        }

        // CoC Cluster Density Targeting: pick valid target outside 8-block dead-zone with highest 4.5-block neighborhood MaxHP!
        LivingEntity bestCluster = findBestEagleClusterTarget(hostiles);
        if (bestCluster == null) {
            return;
        }

        if (state == EAGLE_STATE_DORMANT) {
            setSpecialState(EAGLE_STATE_AWAKENING);
            eaglePhaseTicks = 0;
            level.sendParticles(cryo ? ParticleTypes.SNOWFLAKE : ParticleTypes.FLAME,
                    this.getX(), this.getY() + 1.5, this.getZ(), 24, 1.3, 0.6, 1.3, 0.08);
            if (!TurretConfig.muteTurretSounds()) {
                level.playSound(null, this.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.BLOCKS, 0.75F, 1.8F);
                level.playSound(null, this.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.35F);
            }
            return;
        }

        // AWAKENING hold (1.2s wings unfold before first lock)
        eaglePhaseTicks++;
        if (eaglePhaseTicks >= 24) {
            eaglePhaseTicks = 0;
            eaglePrimaryTargetId = bestCluster.getId();
            eagleLockedPos = bestCluster.position();
            syncEagleLockPos(eagleLockedPos);
            setSpecialState(EAGLE_STATE_LOCKING);
            if (!TurretConfig.muteTurretSounds()) {
                level.playSound(null, BlockPos.containing(eagleLockedPos), SoundEvents.BEACON_POWER_SELECT,
                        SoundSource.BLOCKS, 1.1F, 1.45F);
            }
        }
    }

    @Nullable
    private LivingEntity findBestEagleClusterTarget(List<LivingEntity> hostiles) {
        LivingEntity best = null;
        double bestScore = -1.0;
        for (LivingEntity cand : hostiles) {
            if (this.distanceToSqr(cand) < 64.0) {
                continue; // Classic 8-block inner dead-zone!
            }
            // Laser-designated target receives overwhelming priority for orbital bombardment!
            if (com.silenceturrets.raid.LaserDesignatorTracker.isDesignated(cand)) {
                return cand;
            }
            double score = 0.0;
            for (LivingEntity other : hostiles) {
                if (other.distanceToSqr(cand) <= 20.25) { // 4.5-block cluster radius
                    double w = other.getMaxHealth() >= 60.0F ? 1.8 : 1.0;
                    score += other.getMaxHealth() * w;
                }
            }
            if (score > bestScore) {
                bestScore = score;
                best = cand;
            }
        }
        return best;
    }

    private void tickClientEagleParticles() {
        int state = getSpecialState();
        boolean cryo = isInfernoCryo();
        boolean lv2 = getDefinition().tier() >= 5;
        // Ambient corner brazier embers on the 3x3 plinth
        if (this.tickCount % 6 == 0) {
            double ox = (this.random.nextBoolean() ? 1.0 : -1.0) * 1.15;
            double oz = (this.random.nextBoolean() ? 1.0 : -1.0) * 1.15;
            this.level().addParticle(
                    cryo ? ParticleTypes.SNOWFLAKE : (lv2 ? ParticleTypes.WITCH : ParticleTypes.FLAME),
                    this.getX() + ox, this.getY() + 0.55, this.getZ() + oz,
                    0.0, 0.03, 0.0);
        }
        // Converging barrel reactor charge sparks while locking / firing
        if (state >= EAGLE_STATE_LOCKING && this.tickCount % 2 == 0) {
            double ang = this.random.nextDouble() * Math.PI * 2.0;
            double r = 0.75;
            this.level().addParticle(
                    cryo ? ParticleTypes.SNOWFLAKE : (lv2 ? ParticleTypes.WITCH : ParticleTypes.ELECTRIC_SPARK),
                    this.getX() + Math.cos(ang) * r, this.getY() + 2.05, this.getZ() + Math.sin(ang) * r,
                    -Math.cos(ang) * 0.08, 0.06, -Math.sin(ang) * 0.08);
        }
    }

    private void tickClientInfernoParticles() {
        boolean cryo = isInfernoCryo();
        float heat = getInfernoHeat();
        double eyeY = this.getY() + getInfernoEyeHeight();

        // Ambient ember / snowflake around the hovering spire eye
        int eyeInterval = heat > 0.1F ? 3 : 10;
        if (this.tickCount % eyeInterval == 0) {
            double ox = (this.random.nextDouble() - 0.5) * 0.32;
            double oz = (this.random.nextDouble() - 0.5) * 0.32;
            this.level().addParticle(
                    cryo ? ParticleTypes.SNOWFLAKE : (heat >= 0.85F ? ParticleTypes.LAVA : ParticleTypes.FLAME),
                    this.getX() + ox, eyeY + (this.random.nextDouble() - 0.5) * 0.18, this.getZ() + oz,
                    0.0, cryo ? 0.015 : 0.03, 0.0
            );
        }

        // Impact sparks / frost bursts at every locked beam endpoint (zero server traffic!)
        String csv = getInfernoTargetsCsv();
        if (csv.isEmpty() || this.tickCount % 2 != 0) {
            return;
        }
        String[] parts = csv.split(",");
        for (String part : parts) {
            try {
                int id = Integer.parseInt(part.trim());
                Entity target = this.level() instanceof ServerLevel sl ? sl.getEntity(id) : null;
                if (target != null && target.isAlive()) {
                    Vec3 hitPos = target.getBoundingBox().getCenter();
                    double jx = (this.random.nextDouble() - 0.5) * 0.45;
                    double jy = (this.random.nextDouble() - 0.5) * 0.45;
                    double jz = (this.random.nextDouble() - 0.5) * 0.45;
                    this.level().addParticle(
                            cryo ? ParticleTypes.SNOWFLAKE : (heat >= 0.85F ? ParticleTypes.LAVA : ParticleTypes.FLAME),
                            hitPos.x + jx, hitPos.y + jy, hitPos.z + jz,
                            (this.random.nextDouble() - 0.5) * 0.06,
                            0.04 + this.random.nextDouble() * 0.05,
                            (this.random.nextDouble() - 0.5) * 0.06
                    );
                }
            } catch (NumberFormatException ignored) {
            }
        }
    }

    private void lookAtTarget(LivingEntity target) {
        Vec3 from = this.getEyePosition();
        Vec3 to = target.getBoundingBox().getCenter();
        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double dz = to.z - from.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        float pitch = (float) (-(Mth.atan2(dy, horiz) * (180.0 / Math.PI)));
        this.setYRot(yaw);
        this.setYHeadRot(yaw);
        this.yBodyRot = yaw;
        this.setXRot(Mth.clamp(pitch, -80.0F, 80.0F));
    }

    private static boolean acceptsAttack(TurretDefinition def, DamageSource source) {
        if (!isCombatHit(source) || source.is(DamageTypes.WITHER_SKULL)) {
            return false;
        }
        if (def.trainingDummy()) {
            return true;
        }
        Entity attacker = source.getEntity();
        if (attacker instanceof MechanicalMob) {
            return isHostile(attacker) != def.hostile() || TurretConfig.allowFriendlyFire();
        }
        return def.hostile() ? attacker instanceof Player : attacker instanceof Enemy;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(this.level() instanceof ServerLevel level)) return super.hurt(source, amount);
        if (source.is(DamageTypes.GENERIC_KILL)) {
            return super.hurt(source, amount);
        }
        TurretDefinition def = getDefinition();
        if (!acceptsAttack(def, source) && (def.hostile() || def.trainingDummy()
                || !Retaliation.canDamageMachine(level, defenderOwner, source))) {
            return false;
        }
        Entity attacker = source.getEntity();
        if (def.faction() == com.silenceturrets.api.TurretFaction.ELECTRIC && source.is(DamageTypes.LIGHTNING_BOLT)) {
            return false;
        }

        // Training dummy: unkillable true post-armor damage & rolling DPS readout
        if (def.trainingDummy()) {
            this.setHealth(this.getMaxHealth());
            float beforeHp = this.getHealth();
            float safeAmount = Math.min(amount, beforeHp - 1.0F);
            boolean dummyResult = super.hurt(source, safeAmount);
            if (dummyResult) {
                float postArmorHit = Math.max(0.0F, beforeHp - this.getHealth());
                if (amount > safeAmount && safeAmount > 0.0F) {
                    postArmorHit *= (amount / safeAmount);
                }
                this.setHealth(this.getMaxHealth());
                if (this.tickCount - dummyLastHitTick > 100) {
                    this.dummyWindowDamage = 0.0;
                    this.dummyWindowStartTick = this.tickCount;
                }
                this.dummyWindowDamage += postArmorHit;
                this.dummyLastHitTick = this.tickCount;
                double elapsedSec = Math.max(1.0, (this.tickCount - this.dummyWindowStartTick) / 20.0);
                double dps = this.dummyWindowDamage / elapsedSec;
                int armorVal = this.getArmorValue();
                Component readout = Component.literal(String.format(
                        "[Test Robot | Armor: %d] Hit: %.2f | DPS: %.1f | Total: %.1f",
                        armorVal, postArmorHit, dps, this.dummyWindowDamage));
                for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(24.0))) {
                    player.displayClientMessage(readout, true);
                }
            }
            return dummyResult;
        }

        TurretStatsSnapshot stats = getStats();

        // Energy Shield absorption (any equipped shield in slots 1..3 absorbs full hit via durability)
        if (stats.energyShield() && amount > 0.0F) {
            int cost = Math.max(1, Mth.ceil(amount));
            for (int slot = SLOT_MODULE_1; slot <= SLOT_ARMOR_OR_MODULE; slot++) {
                ItemStack moduleStack = inventory.getItem(slot);
                if (ModContent.ENERGY_SHIELD != null && moduleStack.is(ModContent.ENERGY_SHIELD.get())
                        && moduleStack.isDamageableItem()
                        && (moduleStack.getMaxDamage() - moduleStack.getDamageValue()) > cost) {
                    moduleStack.setDamageValue(moduleStack.getDamageValue() + cost);
                    return false;
                }
            }
        }

        // Native armor protection mitigation (replaces MCreator enchanted-helmet hack!)
        float mitigated = (float) (amount * (1.0 - stats.protectionPercent()));
        float beforeHit = getHealth();
        boolean result = super.hurt(source, mitigated);
        if (result && !def.hostile()) Retaliation.hit(level, defenderOwner, source, beforeHit - getHealth());

        // Authentic CR Sparky counterplay: heavy blast/zap shocks reset 2 charge stages!
        if (result && TurretDefinitions.BEHAVIOR_SPARKY_CANNON.equals(def.attackBehaviorId())
                && (source.is(DamageTypes.LIGHTNING_BOLT) || source.is(DamageTypes.EXPLOSION) || amount >= 8.0F)) {
            int curStage = getSpecialState();
            if (curStage > 0) {
                setSpecialState(Math.max(0, curStage - 2));
                sparkyChargeTick = 0;
                level.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 1.0, this.getZ(), 10, 0.4, 0.3, 0.4, 0.05);
            }
        }

        if (result && attacker instanceof LivingEntity livingAttacker && !(attacker instanceof Player)) {
            if (stats.spikeDamage() > 0.0) {
                if (livingAttacker.hurt(level.damageSources().thorns(this), (float) stats.spikeDamage())) {
                    notifyTargetHit(level, livingAttacker, stats.spikeDamage());
                }
                if (!livingAttacker.isAlive()) {
                    onTurretKill(level, livingAttacker);
                }
            }
            if (stats.slimeKnockback() > 0) {
                Vec3 pushDir = livingAttacker.position().subtract(this.position()).multiply(1.0, 0.0, 1.0).normalize();
                livingAttacker.push(pushDir.x * stats.slimeKnockback() * 0.55, 0.35, pushDir.z * stats.slimeKnockback() * 0.55);
            }
            ItemStack armorStack = inventory.getItem(SLOT_ARMOR_OR_MODULE);
            if (armorStack.getItem() instanceof ITurretArmor armor) {
                armor.onTurretDamaged(level, this, armorStack, source, attacker, mitigated);
            }
        }
        return result;
    }

    public void notifyTargetHit(ServerLevel level, LivingEntity target, double damage) {
        com.silenceturrets.turret.combat.CombatKillTracker.recordTurretHit(level, this, target, damage);
        for (int slot = 0; slot < INVENTORY_SIZE; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.getItem() instanceof ITurretModule module) {
                module.onTargetHit(level, this, target, stack, damage);
            }
        }
    }

    public void onTurretKill(ServerLevel level, LivingEntity victim) {
        if (getDefinition().hostile()) {
            return;
        }
        com.silenceturrets.turret.combat.CombatKillTracker.onEntityDeath(level, victim, null, this);
    }

    public void grantKillRewards(ServerLevel level, LivingEntity victim) {
        if (getDefinition().hostile()) {
            return;
        }
        TurretStatsSnapshot stats = getStats();
        TurretTechSavedData tech = TurretTechSavedData.get(level);
        // Configurable base reward chance (default 20%, 30% with Super Counter) stored in Turret Loot Buffer / Logistics!
        double dropChance = TurretConfig.techShardDropChance() * stats.techDropMultiplier();
        if (this.random.nextDouble() < dropChance) {
            Item shard = pickRandomTechShard();
            if (shard != null) {
                storeLoot(level, new ItemStack(shard), true);
            }
        }
        // Sustainable survival Soul drop from Nether turrets or Soul Burning kills
        boolean soulEligible = getDefinition().faction() == com.silenceturrets.api.TurretFaction.NETHER
                || (ModContent.SOUL_BURNING != null && victim.hasEffect(ModContent.SOUL_BURNING))
                || level.dimension() == Level.NETHER;
        if (soulEligible && ModContent.SOUL != null && this.random.nextDouble() < TurretConfig.soulDropChance()) {
            storeLoot(level, new ItemStack(ModContent.SOUL.get()), true);
        }
        // Mob Loot Siphon: unlocked via Scavenger Chip or Global Tech Tree "Loot Siphon Network"
        if ((stats.lootSiphon() || tech.lootSiphonUnlocked()) && pendingLootCaptures.size() < 16) {
            pendingLootCaptures.add(new PendingLootCapture(victim.position(), 4));
        }
    }

    public int getBufferedLootCount() {
        return this.entityData.get(DATA_LOOT_COUNT);
    }

    private void syncLootCount() {
        if (this.level().isClientSide) {
            return;
        }
        int total = 0;
        for (int i = 0; i < LOOT_BUFFER_SIZE; i++) {
            ItemStack s = lootBuffer.getItem(i);
            if (!s.isEmpty()) {
                total += s.getCount();
            }
        }
        if (this.entityData.get(DATA_LOOT_COUNT) != total) {
            this.entityData.set(DATA_LOOT_COUNT, total);
        }
    }

    /**
     * Routes a loot stack through the 3-tier automated turret logistics pipeline:
     * 1. Adjacent container directly beneath the turret or its pedestal (chest/barrel/hopper).
     * 2. Nearest Armory & Logistics Bench within range.
     * 3. Turret's built-in 9-slot Loot Buffer.
     * Overflow is dropped only when {@code dropOverflow} is true (tech shards/souls); mob loot stays on ground.
     */
    public boolean storeLoot(ServerLevel level, ItemStack stack, boolean dropOverflow) {
        if (stack.isEmpty()) {
            return false;
        }
        int initial = stack.getCount();
        tryPushToBelowContainer(level, stack);
        if (!stack.isEmpty()) {
            ArmoryLogisticsBlockEntity.tryRouteNearbyLoot(level, this.position(), stack);
        }
        if (!stack.isEmpty()) {
            insertIntoLootBuffer(stack);
        }
        boolean storedAny = stack.getCount() < initial;
        if (storedAny) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    this.getX(), this.getY() + 0.95, this.getZ(),
                    2, 0.22, 0.15, 0.22, 0.02);
        }
        if (!stack.isEmpty() && dropOverflow) {
            this.spawnAtLocation(stack.copy(), 0.6F);
            stack.setCount(0);
        }
        return storedAny;
    }

    private void insertIntoLootBuffer(ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        boolean changed = false;
        for (int i = 0; i < LOOT_BUFFER_SIZE && !stack.isEmpty(); i++) {
            ItemStack slot = lootBuffer.getItem(i);
            if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, stack)) {
                int space = slot.getMaxStackSize() - slot.getCount();
                if (space > 0) {
                    int add = Math.min(space, stack.getCount());
                    slot.grow(add);
                    stack.shrink(add);
                    changed = true;
                }
            }
        }
        for (int i = 0; i < LOOT_BUFFER_SIZE && !stack.isEmpty(); i++) {
            if (lootBuffer.getItem(i).isEmpty()) {
                int move = Math.min(stack.getCount(), stack.getMaxStackSize());
                lootBuffer.setItem(i, stack.split(move));
                changed = true;
            }
        }
        if (changed) {
            syncLootCount();
        }
    }

    private void tryPushToBelowContainer(ServerLevel level, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        BlockPos base = getEffectiveBasePos();
        // Check directly below pedestal first (most common: chest/hopper under TurretBaseBlock), then directly below entity
        BlockPos[] candidates = new BlockPos[] { base.below(), this.blockPosition().below() };
        for (BlockPos cPos : candidates) {
            if (cPos.equals(base)) {
                continue;
            }
            if (level.getBlockEntity(cPos) instanceof Container container) {
                insertIntoContainer(container, stack, Direction.UP);
                if (stack.isEmpty()) {
                    return;
                }
            }
        }
    }

    private static void insertIntoContainer(Container container, ItemStack stack, Direction fromSide) {
        if (stack.isEmpty()) {
            return;
        }
        int[] slots;
        if (container instanceof WorldlyContainer wc) {
            slots = wc.getSlotsForFace(fromSide);
        } else {
            int size = container.getContainerSize();
            slots = new int[size];
            for (int i = 0; i < size; i++) slots[i] = i;
        }
        boolean changed = false;
        for (int idx : slots) {
            if (stack.isEmpty()) break;
            if (!canInsertInto(container, idx, stack, fromSide)) continue;
            ItemStack existing = container.getItem(idx);
            if (!existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, stack)) {
                int space = Math.min(existing.getMaxStackSize(), container.getMaxStackSize()) - existing.getCount();
                if (space > 0) {
                    int add = Math.min(space, stack.getCount());
                    existing.grow(add);
                    stack.shrink(add);
                    changed = true;
                }
            }
        }
        for (int idx : slots) {
            if (stack.isEmpty()) break;
            if (!canInsertInto(container, idx, stack, fromSide)) continue;
            if (container.getItem(idx).isEmpty()) {
                int move = Math.min(stack.getCount(), Math.min(stack.getMaxStackSize(), container.getMaxStackSize()));
                container.setItem(idx, stack.split(move));
                changed = true;
            }
        }
        if (changed) {
            container.setChanged();
        }
    }

    private static boolean canInsertInto(Container container, int slot, ItemStack stack, Direction fromSide) {
        if (!container.canPlaceItem(slot, stack)) {
            return false;
        }
        if (container instanceof WorldlyContainer wc) {
            return wc.canPlaceItemThroughFace(slot, stack, fromSide);
        }
        return true;
    }

    private void tickLootLogistics(ServerLevel level) {
        // 1. Siphon freshly dropped mob loot from recent kill positions
        if (!pendingLootCaptures.isEmpty()) {
            Iterator<PendingLootCapture> it = pendingLootCaptures.iterator();
            while (it.hasNext()) {
                PendingLootCapture cap = it.next();
                AABB box = new AABB(cap.pos, cap.pos).inflate(2.4);
                List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, box,
                        ie -> ie.isAlive() && !ie.getItem().isEmpty() && ie.getAge() <= 8);
                for (ItemEntity itemEntity : drops) {
                    ItemStack stack = itemEntity.getItem();
                    int before = stack.getCount();
                    storeLoot(level, stack, false);
                    if (stack.getCount() < before) {
                        Vec3 from = itemEntity.position().add(0.0, 0.25, 0.0);
                        Vec3 to = this.position().add(0.0, 0.9, 0.0);
                        for (int s = 1; s <= 5; s++) {
                            Vec3 pt = from.lerp(to, s / 5.0);
                            level.sendParticles(ParticleTypes.END_ROD, pt.x, pt.y, pt.z, 1, 0.03, 0.03, 0.03, 0.0);
                        }
                        if (stack.isEmpty()) {
                            itemEntity.discard();
                        } else {
                            itemEntity.setItem(stack);
                        }
                    }
                }
                cap.ticksLeft--;
                if (cap.ticksLeft <= 0) {
                    it.remove();
                }
            }
        }

        // 2. Periodically auto-export buffered loot into below container or nearby Armory Logistics Bench
        if (this.tickCount % 20 == 0 && getBufferedLootCount() > 0) {
            boolean movedAny = false;
            for (int i = 0; i < LOOT_BUFFER_SIZE; i++) {
                ItemStack s = lootBuffer.getItem(i);
                if (s.isEmpty()) continue;
                int before = s.getCount();
                tryPushToBelowContainer(level, s);
                if (!s.isEmpty()) {
                    ArmoryLogisticsBlockEntity.tryRouteNearbyLoot(level, this.position(), s);
                }
                if (s.getCount() != before) {
                    if (s.isEmpty()) {
                        lootBuffer.setItem(i, ItemStack.EMPTY);
                    }
                    movedAny = true;
                }
            }
            if (movedAny) {
                syncLootCount();
            }
        }
    }

    public int drainLootBuffer(ToIntFunction<ItemStack> consumer) {
        int moved = 0;
        for (int i = 0; i < LOOT_BUFFER_SIZE; i++) {
            ItemStack s = lootBuffer.getItem(i);
            if (s.isEmpty()) continue;
            int taken = consumer.applyAsInt(s);
            if (taken > 0) {
                moved += taken;
                if (s.isEmpty()) {
                    lootBuffer.setItem(i, ItemStack.EMPTY);
                }
            }
        }
        if (moved > 0) {
            syncLootCount();
        }
        return moved;
    }

    public int collectAllLootToPlayer(ServerPlayer player) {
        int moved = drainLootBuffer(stack -> {
            int before = stack.getCount();
            if (player.getInventory().add(stack)) {
                stack.setCount(0);
            }
            return before - stack.getCount();
        });
        if (moved > 0 && player.level() instanceof ServerLevel sl) {
            sl.playSound(null, this.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7F, 1.3F);
        }
        return moved;
    }

    public ItemStack getMagnetHeldItem() {
        return this.level().isClientSide ? this.entityData.get(DATA_MAGNET_ITEM) : this.magnetHeldItem;
    }

    /**
     * Captures a freshly stripped piece of enemy equipment for the Magnetic Disarmer's iconic
     * 2-second hovering electromagnetic charge -> shrapnel burst -> battle-worn storage pipeline.
     */
    public void captureMagnetEquipment(ServerLevel level, ItemStack stripped, float shrapnelDmg) {
        if (stripped == null || stripped.isEmpty()) {
            return;
        }
        if (this.magnetHeldItem.isEmpty()) {
            this.magnetHeldItem = stripped.copy();
            this.magnetDigestTicks = 40; // 2.0 seconds dramatic hover & charge!
            this.magnetShrapnelDamage = Math.max(4.0F, shrapnelDmg);
            this.entityData.set(DATA_MAGNET_ITEM, this.magnetHeldItem.copy());
        } else {
            // Already hovering an item (e.g. multishot): immediately store extra battle-worn gear!
            storeStrippedEquipment(level, stripped.copy());
        }
    }

    private void tickMagnetDigest(ServerLevel level, TurretStatsSnapshot stats) {
        if (this.magnetHeldItem.isEmpty()) {
            return;
        }
        if (this.tickCount % 4 == 0) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    this.getX(), this.getY() + 1.48, this.getZ(),
                    3, 0.24, 0.14, 0.24, 0.04);
        }
        this.magnetDigestTicks--;
        if (this.magnetDigestTicks > 0) {
            return;
        }

        ItemStack finished = this.magnetHeldItem.copy();
        float shrapnelDmg = this.magnetShrapnelDamage;
        this.magnetHeldItem = ItemStack.EMPTY;
        this.magnetShrapnelDamage = 0.0F;
        this.entityData.set(DATA_MAGNET_ITEM, ItemStack.EMPTY);

        // 1. Trigger electromagnetic shrapnel shockwave aimed at nearest hostile within range (or around turret)
        Vec3 hoverPos = this.position().add(0.0, 1.48, 0.0);
        AABB searchArea = this.getBoundingBox().inflate(Math.max(5.0, stats.range()));
        LivingEntity focus = level.getEntitiesOfClass(LivingEntity.class, searchArea,
                        e -> e.isAlive() && (e instanceof Enemy || (e instanceof BaseTurretEntity bt && bt.getDefinition().hostile())))
                .stream()
                .min(java.util.Comparator.comparingDouble(this::distanceToSqr))
                .orElse(null);
        Vec3 blastCenter = focus != null ? focus.getBoundingBox().getCenter() : hoverPos;
        if (focus != null) {
            for (int step = 1; step <= 8; step++) {
                Vec3 pt = hoverPos.lerp(blastCenter, step / 8.0);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pt.x, pt.y, pt.z, 2, 0.05, 0.05, 0.05, 0.02);
            }
        }
        level.sendParticles(ParticleTypes.CRIT, blastCenter.x, blastCenter.y, blastCenter.z, 14, 0.75, 0.45, 0.75, 0.12);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, blastCenter.x, blastCenter.y, blastCenter.z, 18, 0.9, 0.5, 0.9, 0.14);
        if (!TurretConfig.muteTurretSounds()) {
            level.playSound(null, BlockPos.containing(blastCenter), SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.45F, 1.65F);
        }
        AABB blastArea = new AABB(blastCenter, blastCenter).inflate(3.8);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, blastArea,
                e -> e.isAlive() && (e instanceof Enemy || (e instanceof BaseTurretEntity bt && bt.getDefinition().hostile())))) {
            if (victim.position().distanceToSqr(blastCenter) > 3.8 * 3.8) {
                continue;
            }
            victim.invulnerableTime = 0;
            if (victim.hurt(new DamageSource(level.damageSources().lightningBolt().typeHolder(), this), shrapnelDmg)) {
                notifyTargetHit(level, victim, shrapnelDmg);
                if (ModContent.PARALYSIS != null) {
                    victim.addEffect(new MobEffectInstance(ModContent.PARALYSIS, 25, 0));
                }
                ElementalReactionHandler.tryReact(level, this, victim, shrapnelDmg, ElementalReactionHandler.Element.ELECTRIC);
                if (!victim.isAlive()) {
                    onTurretKill(level, victim);
                }
            }
        }

        // 2. Store battle-worn stripped equipment (or vaporized nuggets when disabled in config)
        storeStrippedEquipment(level, finished);
    }

    private void storeStrippedEquipment(ServerLevel level, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        if (TurretConfig.magneticDisarmerStoreEquipment()) {
            if (stack.isDamageableItem() && stack.getMaxDamage() > 4) {
                int minWear = Math.round(stack.getMaxDamage() * (0.40F + this.random.nextFloat() * 0.35F));
                int nextDmg = Math.min(stack.getMaxDamage() - 1, Math.max(stack.getDamageValue(), minWear));
                stack.setDamageValue(nextDmg);
            }
            storeLoot(level, stack, true);
        } else {
            String path = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            Item nugget = path.contains("gold") ? Items.GOLD_NUGGET : Items.IRON_NUGGET;
            storeLoot(level, new ItemStack(nugget, 1 + this.random.nextInt(2)), true);
        }
    }

    @Nullable
    private Item pickRandomTechShard() {
        return switch (this.random.nextInt(5)) {
            case 0 -> ModContent.TECH_DAMAGE_SHARD != null ? ModContent.TECH_DAMAGE_SHARD.get() : null;
            case 1 -> ModContent.TECH_SPEED_SHARD != null ? ModContent.TECH_SPEED_SHARD.get() : null;
            case 2 -> ModContent.TECH_HEALTH_SHARD != null ? ModContent.TECH_HEALTH_SHARD.get() : null;
            case 3 -> ModContent.TECH_HEAL_SHARD != null ? ModContent.TECH_HEAL_SHARD.get() : null;
            default -> ModContent.TECH_RANGE_SHARD != null ? ModContent.TECH_RANGE_SHARD.get() : null;
        };
    }

    /**
     * Disassembles turret cleanly, preserving remaining HP as placer durability + all 3 slots.
     */
    public void disassemble(ServerLevel level, boolean destroyed) {
        Item placerItem = ModContent.getPlacerFor(getDefinition());
        ItemStack placer = new ItemStack(placerItem);
        if (placer.isDamageableItem()) {
            if (destroyed) {
                placer.setDamageValue(placer.getMaxDamage() - 1);
            } else {
                float missingRatio = 1.0F - Mth.clamp(this.getHealth() / Math.max(1.0F, this.getMaxHealth()), 0.0F, 1.0F);
                placer.setDamageValue(Math.min(placer.getMaxDamage() - 1, Math.round(placer.getMaxDamage() * missingRatio)));
            }
        }

        if (!destroyed && ModContent.DATA_TURRET_LOADOUT != null) {
            com.silenceturrets.item.TurretLoadoutData loadout = com.silenceturrets.item.TurretLoadoutData.capture(this);
            if (loadout.hasAnyData()) {
                placer.set(ModContent.DATA_TURRET_LOADOUT.get(), loadout);
            }
            for (int slot = 0; slot < INVENTORY_SIZE; slot++) {
                inventory.removeItemNoUpdate(slot);
            }
            this.spawnAtLocation(placer, 0.5F);
        } else {
            this.spawnAtLocation(placer, 0.5F);
            for (int slot = 0; slot < INVENTORY_SIZE; slot++) {
                ItemStack stack = inventory.removeItemNoUpdate(slot);
                if (!stack.isEmpty()) {
                    this.spawnAtLocation(stack, 0.5F);
                }
            }
        }

        if (!magnetHeldItem.isEmpty()) {
            this.spawnAtLocation(magnetHeldItem.copy(), 0.5F);
            magnetHeldItem = ItemStack.EMPTY;
            this.entityData.set(DATA_MAGNET_ITEM, ItemStack.EMPTY);
        }
        // Always drop any remaining buffered loot cleanly so items are never lost on pack/destruction
        for (int i = 0; i < LOOT_BUFFER_SIZE; i++) {
            ItemStack loot = lootBuffer.removeItemNoUpdate(i);
            if (!loot.isEmpty()) {
                this.spawnAtLocation(loot, 0.5F);
            }
        }
        syncLootCount();

        // Discard first so TurretBaseBlock removal hooks do not re-enter
        this.discard();
        // Remove linked base block(s) strictly belonging to this turret (3x3 for Eagle Artillery, 1x1 otherwise)
        BlockPos linkedBase = getEffectiveBasePos();
        if (ModContent.TURRET_BASE_BLOCK != null) {
            if (isEagleArtillery()) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos cell = linkedBase.offset(dx, 0, dz);
                        if (level.getBlockState(cell).is(ModContent.TURRET_BASE_BLOCK.get())) {
                            if (cell.equals(linkedBase)
                                    || (level.getBlockEntity(cell) instanceof com.silenceturrets.block.entity.TurretBaseBlockEntity be
                                    && this.getUUID().equals(be.getMountedTurretUuid()))) {
                                level.removeBlock(cell, false);
                            }
                        }
                    }
                }
            } else if (level.getBlockState(linkedBase).is(ModContent.TURRET_BASE_BLOCK.get())) {
                level.removeBlock(linkedBase, false);
            }
        }
    }

    @Override
    public void die(DamageSource source) {
        if (this.level() instanceof ServerLevel serverLevel && !this.isRemoved()) {
            if (getDefinition().hostile()) {
                dropHostileSalvage(serverLevel);
                this.discard();
                return;
            }
            // Fixes original DCP2siProcedure bugs: ALL armor & module slots always drop cleanly!
            disassemble(serverLevel, true);
            return;
        }
        super.die(source);
    }

    private void dropHostileSalvage(ServerLevel level) {
        if (ModContent.COIN != null) {
            this.spawnAtLocation(new ItemStack(ModContent.COIN.get(), 1 + this.random.nextInt(2)));
        }
        if (ModContent.PRECISION_COMPONENTS_1 != null) {
            this.spawnAtLocation(new ItemStack(ModContent.PRECISION_COMPONENTS_1.get()));
        }
        if (ModContent.DRIVING_CORE_2 != null && this.random.nextDouble() < 0.25) {
            this.spawnAtLocation(new ItemStack(ModContent.DRIVING_CORE_2.get()));
        }
        if (this.random.nextDouble() < 0.35 && ModContent.POWER_CHIP_1 != null) {
            Item[] chips = new Item[] {
                    ModContent.POWER_CHIP_1.get(), ModContent.QUICK_LOADING_1.get(),
                    ModContent.FURY_CHIP_1.get(), ModContent.PIERCING_1.get(), ModContent.OVERLOAD_1.get()
            };
            this.spawnAtLocation(new ItemStack(chips[this.random.nextInt(chips.length)]));
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (getDefinition().hostile() && !player.isCreative()) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() == (ModContent.GLOVES != null ? ModContent.GLOVES.get() : null)
                || held.getItem() == (ModContent.WELDING_TORCH != null ? ModContent.WELDING_TORCH.get() : null)
                || held.getItem() == (ModContent.HAMMER != null ? ModContent.HAMMER.get() : null)) {
            return InteractionResult.PASS;
        }
        if (getDefinition().trainingDummy()) {
            if (player instanceof ServerPlayer sp) {
                if (player.isShiftKeyDown()) {
                    // Drop any equipped test armor pieces cleanly before packing
                    for (EquipmentSlot eq : new EquipmentSlot[] {
                            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                        ItemStack worn = this.getItemBySlot(eq);
                        if (!worn.isEmpty()) {
                            this.spawnAtLocation(worn.copy());
                            this.setItemSlot(eq, ItemStack.EMPTY);
                        }
                    }
                    disassemble(sp.serverLevel(), false);
                } else {
                    EquipmentSlot armorSlot = this.getEquipmentSlotForItem(held);
                    if (!held.isEmpty() && armorSlot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
                        ItemStack previous = this.getItemBySlot(armorSlot).copy();
                        this.setItemSlot(armorSlot, held.copyWithCount(1));
                        if (!player.getAbilities().instabuild) {
                            held.shrink(1);
                        }
                        if (!previous.isEmpty() && !player.getInventory().add(previous)) {
                            this.spawnAtLocation(previous);
                        }
                        sp.displayClientMessage(Component.literal("[Test Robot] Equipped armor (Armor: " + this.getArmorValue() + ")"), true);
                    } else {
                        this.setHealth(this.getMaxHealth());
                        this.dummyWindowDamage = 0.0;
                        sp.displayClientMessage(Component.literal("[Test Robot | Armor: " + this.getArmorValue() + "] DPS reset. Right-click with armor to equip, Shift+Right-Click to pack."), true);
                    }
                }
            }
            return InteractionResult.SUCCESS;
        }
        // Authentic Healing Pylon interaction: right-click with a damaged turret/submarine placer to repair it using pylon HP!
        if (getDefinition().supportPylon() && !held.isEmpty() && held.isDamageableItem() && held.getDamageValue() > 0
                && (held.getItem() instanceof com.silenceturrets.item.TurretPlacerItem
                        || held.getItem() instanceof com.silenceturrets.item.TurretSubmarinePlacerItem)) {
            if (player instanceof ServerPlayer sp) {
                float available = Math.max(0.0F, this.getHealth() - 1.0F);
                int repair = Math.min(held.getDamageValue(), Math.round(available * 2.0F));
                if (repair > 0) {
                    held.setDamageValue(held.getDamageValue() - repair);
                    this.setHealth(Math.max(1.0F, this.getHealth() - repair * 0.5F));
                    sp.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.HEART,
                            this.getX(), this.getY() + 1.0, this.getZ(), 5, 0.3, 0.3, 0.3, 0.03);
                    return InteractionResult.SUCCESS;
                }
            }
            return InteractionResult.SUCCESS;
        }
        // Authentic Candy Turret feeding: right-click with Honey Bottle (+3.45% speed, +6 HP) or Sugar (+0.65% speed, +1.5 HP)
        if (TurretDefinitions.BEHAVIOR_CANDY.equals(getDefinition().attackBehaviorId()) && !held.isEmpty()
                && (held.is(net.minecraft.world.item.Items.HONEY_BOTTLE) || held.is(net.minecraft.world.item.Items.SUGAR))) {
            boolean isHoney = held.is(net.minecraft.world.item.Items.HONEY_BOTTLE);
            if (player instanceof ServerPlayer sp) {
                boolean healed = this.getHealth() < this.getMaxHealth();
                boolean boosted = this.candySugarBoost < 0.55;
                if (healed || boosted) {
                    if (healed) {
                        this.heal(isHoney ? 6.0F : 1.5F);
                    }
                    if (boosted) {
                        setCandySugarBoost(this.candySugarBoost + (isHoney ? 0.06 : 0.02));
                    }
                    if (!player.getAbilities().instabuild) {
                        held.shrink(1);
                        if (isHoney) {
                            ItemStack bottle = new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE);
                            if (!player.getInventory().add(bottle)) {
                                this.spawnAtLocation(bottle);
                            }
                        }
                    }
                    sp.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,
                            this.getX(), this.getY() + 0.9, this.getZ(), 6, 0.3, 0.3, 0.3, 0.04);
                    com.silenceturrets.util.TacticalNotice.send(sp, com.silenceturrets.util.TacticalNotice.Kind.DONE,
                            Component.translatable("message.silence_turrets.candy_sugar_boost",
                                    Math.round(this.candySugarBoost * 100.0)));
                }
            }
            return InteractionResult.SUCCESS;
        }
        // Quick-toggle Inferno Tower Single-Target <-> Multi-Target via Shift + Empty-Hand Right-Click!
        if (isInfernoTower() && player.isShiftKeyDown() && held.isEmpty()) {
            if (player instanceof ServerPlayer sp) {
                toggleInfernoMultiMode(sp);
            }
            return InteractionResult.SUCCESS;
        }
        // Quick-toggle Eagle Artillery Threat-Wake <-> Always-Alert via Shift + Empty-Hand Right-Click!
        if (isEagleArtillery() && player.isShiftKeyDown() && held.isEmpty()) {
            if (player instanceof ServerPlayer sp) {
                toggleEagleAlwaysAlert(sp);
            }
            return InteractionResult.SUCCESS;
        }
        // Quick-set Clockwork Barracks Rally Point 5 blocks in player's look direction via Shift + Empty-Hand Right-Click!
        if (TurretDefinitions.BEHAVIOR_CLOCKWORK_BARRACKS.equals(getDefinition().attackBehaviorId())
                && player.isShiftKeyDown() && held.isEmpty()) {
            if (player instanceof ServerPlayer sp) {
                Vec3 look = player.getLookAngle().multiply(1.0, 0.0, 1.0);
                if (look.lengthSqr() < 1.0E-4) look = new Vec3(0.0, 0.0, 1.0);
                else look = look.normalize();
                BlockPos rally = BlockPos.containing(this.getX() + look.x * 5.0, this.getY(), this.getZ() + look.z * 5.0);
                setBarracksRallyPos(rally);
                for (ClockworkGuardEntity g : sp.serverLevel().getEntitiesOfClass(ClockworkGuardEntity.class, this.getBoundingBox().inflate(20.0))) {
                    if (this.getUUID().equals(g.getOwnerTurretUuid())) {
                        g.setRallyPos(rally);
                    }
                }
                sp.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER, rally.getX() + 0.5, rally.getY() + 0.8, rally.getZ() + 0.5,
                        10, 0.4, 0.4, 0.4, 0.04);
                sp.displayClientMessage(Component.translatable("message.silence_turrets.barracks_rally_set",
                        rally.getX(), rally.getY(), rally.getZ()), true);
            }
            return InteractionResult.SUCCESS;
        }
        // Quick-collect buffered turret loot on Shift + Empty-Hand Right-Click (for non-special-toggle turrets)
        if (!isInfernoTower() && !isEagleArtillery()
                && !TurretDefinitions.BEHAVIOR_CLOCKWORK_BARRACKS.equals(getDefinition().attackBehaviorId())
                && player.isShiftKeyDown() && held.isEmpty() && getBufferedLootCount() > 0) {
            if (player instanceof ServerPlayer sp) {
                int collected = collectAllLootToPlayer(sp);
                if (collected > 0) {
                    com.silenceturrets.util.TacticalNotice.send(sp, com.silenceturrets.util.TacticalNotice.Kind.DONE,
                            Component.translatable("message.silence_turrets.loot_collected", collected));
                }
            }
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            Services.PLATFORM.openTurretMenu(serverPlayer, this);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
        // Stationary anchored turret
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
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (defenderOwner != null) tag.putUUID("DefenderOwner", defenderOwner);
        tag.putString("TurretDefinition", getDefinition().id().toString());
        tag.putInt("TargetMode", getTargetMode().id());
        tag.putInt("TargetPriority", getTargetPriority().id());
        tag.putBoolean("InfernoMultiMode", isInfernoMultiMode());
        tag.putBoolean("EagleAlwaysAlert", isEagleAlwaysAlert());
        tag.putDouble("CandySugarBoost", this.candySugarBoost);
        if (this.barracksRallyPos != null) {
            tag.putLong("BarracksRallyPos", this.barracksRallyPos.asLong());
        }
        if (this.basePos != null) {
            tag.putLong("BasePos", this.basePos.asLong());
        }
        NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
        for (int i = 0; i < INVENTORY_SIZE; i++) {
            items.set(i, inventory.getItem(i));
        }
        ContainerHelper.saveAllItems(tag, items, this.registryAccess());
        NonNullList<ItemStack> lootItems = NonNullList.withSize(LOOT_BUFFER_SIZE, ItemStack.EMPTY);
        for (int i = 0; i < LOOT_BUFFER_SIZE; i++) {
            lootItems.set(i, lootBuffer.getItem(i));
        }
        CompoundTag lootTag = new CompoundTag();
        ContainerHelper.saveAllItems(lootTag, lootItems, this.registryAccess());
        tag.put("LootBuffer", lootTag);
        if (!magnetHeldItem.isEmpty()) {
            NonNullList<ItemStack> magList = NonNullList.withSize(1, magnetHeldItem);
            CompoundTag magTag = new CompoundTag();
            ContainerHelper.saveAllItems(magTag, magList, this.registryAccess());
            tag.put("MagnetHeld", magTag);
            tag.putInt("MagnetDigestTicks", magnetDigestTicks);
            tag.putFloat("MagnetShrapnelDmg", magnetShrapnelDamage);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        defenderOwner = tag.hasUUID("DefenderOwner") ? tag.getUUID("DefenderOwner") : null;
        String defStr = tag.contains("TurretDefinition") ? tag.getString("TurretDefinition") : TurretDefinitions.CANNON_LV1.id().toString();
        ResourceLocation parsed = ResourceLocation.tryParse(defStr);
        if (parsed != null) {
            setDefinition(TurretDefinitions.getOrDefault(parsed));
        }
        setTargetMode(TargetMode.byId(tag.contains("TargetMode") ? tag.getInt("TargetMode") : TargetMode.HOSTILE_ONLY.id()));
        setTargetPriority(TargetPriority.byId(tag.contains("TargetPriority") ? tag.getInt("TargetPriority") : TargetPriority.CLOSEST.id()));
        setInfernoMultiMode(tag.contains("InfernoMultiMode") ? tag.getBoolean("InfernoMultiMode") : false);
        setEagleAlwaysAlert(tag.contains("EagleAlwaysAlert") ? tag.getBoolean("EagleAlwaysAlert") : false);
        this.candySugarBoost = tag.contains("CandySugarBoost") ? tag.getDouble("CandySugarBoost") : 0.0;
        long savedRally = tag.contains("BarracksRallyPos") ? tag.getLong("BarracksRallyPos") : Long.MIN_VALUE;
        this.barracksRallyPos = savedRally != Long.MIN_VALUE ? BlockPos.of(savedRally) : null;
        long savedBase = tag.contains("BasePos") ? tag.getLong("BasePos") : Long.MIN_VALUE;
        this.basePos = savedBase != Long.MIN_VALUE ? BlockPos.of(savedBase) : null;
        NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, this.registryAccess());
        // Backwards-compatible migration: move armor stored in legacy slot 2 into slot 3
        if (items.get(SLOT_ARMOR_OR_MODULE).isEmpty() && items.get(SLOT_MODULE_2).getItem() instanceof ITurretArmor) {
            items.set(SLOT_ARMOR_OR_MODULE, items.get(SLOT_MODULE_2));
            items.set(SLOT_MODULE_2, ItemStack.EMPTY);
        }
        for (int i = 0; i < INVENTORY_SIZE; i++) {
            inventory.setItem(i, items.get(i));
        }
        NonNullList<ItemStack> lootItems = NonNullList.withSize(LOOT_BUFFER_SIZE, ItemStack.EMPTY);
        if (tag.contains("LootBuffer", CompoundTag.TAG_COMPOUND)) {
            ContainerHelper.loadAllItems(tag.getCompound("LootBuffer"), lootItems, this.registryAccess());
        }
        for (int i = 0; i < LOOT_BUFFER_SIZE; i++) {
            lootBuffer.setItem(i, lootItems.get(i));
        }
        NonNullList<ItemStack> magList = NonNullList.withSize(1, ItemStack.EMPTY);
        if (tag.contains("MagnetHeld", CompoundTag.TAG_COMPOUND)) {
            ContainerHelper.loadAllItems(tag.getCompound("MagnetHeld"), magList, this.registryAccess());
        }
        this.magnetHeldItem = magList.get(0);
        this.magnetDigestTicks = tag.contains("MagnetDigestTicks") ? tag.getInt("MagnetDigestTicks") : 0;
        this.magnetShrapnelDamage = tag.contains("MagnetShrapnelDmg") ? tag.getFloat("MagnetShrapnelDmg") : 6.0F;
        this.entityData.set(DATA_MAGNET_ITEM, this.magnetHeldItem.copy());
        this.statsDirty = true;
        syncLootCount();
        this.syncSlotSummary();
    }
}
