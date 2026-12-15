package com.silenceturrets.turret.entity;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.api.ITurretArmor;
import com.silenceturrets.api.ITurretModule;
import com.silenceturrets.api.TargetMode;
import com.silenceturrets.api.TargetPriority;
import com.silenceturrets.api.TurretAttackBehavior;
import com.silenceturrets.api.TurretStatsBuilder;
import com.silenceturrets.api.TurretStatsSnapshot;
import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.platform.Services;
import com.silenceturrets.progression.TurretTechSavedData;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.ai.TurretTargeting;
import com.silenceturrets.turret.combat.TurretAttackBehaviors;
import com.silenceturrets.turret.data.TurretDefinition;
import com.silenceturrets.turret.data.TurretDefinitions;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Unified data-driven turret entity replacing 54 duplicate MCreator PathfinderMob/TamableAnimal classes.
 *
 * 3-slot inventory (Slot 0: Counter, Slot 1: Chip/Module, Slot 2: Turret Armor) with instant
 * reactive stat recalculation, native raycast targeting, proper passive regen, and lossless death drops.
 */
public class BaseTurretEntity extends PathfinderMob {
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

    private final SimpleContainer inventory = new SimpleContainer(INVENTORY_SIZE) {
        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            BaseTurretEntity.this.statsDirty = true;
        }
    };

    private TurretDefinition cachedDefinition = TurretDefinitions.CANNON_LV1;
    private TurretStatsSnapshot cachedStats;
    private int lastTechRevision = -1;
    private int lastConfigRevision = -1;
    private int lastDefGeneration = -1;
    private boolean statsDirty = true;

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
    }

    public void setDefinition(TurretDefinition def) {
        this.cachedDefinition = def;
        this.entityData.set(DATA_DEFINITION_ID, def.id().toString());
        this.statsDirty = true;
        applyBaseAttributes(def);
    }

    public TurretDefinition getDefinition() {
        Identifier syncedId = Identifier.tryParse(this.entityData.get(DATA_DEFINITION_ID));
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
        }
    }

    public TargetPriority getTargetPriority() {
        return TargetPriority.byId(this.entityData.get(DATA_TARGET_PRIORITY));
    }

    public void setTargetPriority(TargetPriority priority) {
        this.entityData.set(DATA_TARGET_PRIORITY, priority.id());
    }

    public TurretStatsSnapshot getStats() {
        if (this.level() instanceof ServerLevel serverLevel) {
            TurretTechSavedData tech = TurretTechSavedData.get(serverLevel);
            if (statsDirty || tech.revision() != lastTechRevision || TurretConfig.revision() != lastConfigRevision) {
                recalculateStats(tech);
            }
        } else if (statsDirty || TurretConfig.revision() != lastConfigRevision) {
            recalculateStats(TurretTechSavedData.DEFAULT_CLIENT);
        }
        return cachedStats;
    }

    private void recalculateStats(TurretTechSavedData tech) {
        TurretDefinition def = getDefinition();
        TurretStatsBuilder builder = new TurretStatsBuilder();

        for (int slot = 0; slot < INVENTORY_SIZE; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.getItem() instanceof ITurretModule module) {
                module.applyModifiers(stack, builder);
            } else if (stack.getItem() instanceof ITurretArmor armor) {
                armor.applyModifiers(stack, builder);
            }
        }

        if (candySugarBoost > 0.0) {
            builder.additiveSpeed += candySugarBoost;
        }
        this.cachedStats = builder.build(def, tech);
        this.lastTechRevision = tech.revision();
        this.lastConfigRevision = TurretConfig.revision();
        this.statsDirty = false;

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
            return;
        }

        TurretStatsSnapshot stats = getStats();
        TurretDefinition def = getDefinition();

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

        // Passive regeneration every 20 ticks (plus Healing Pylon Lv4 2.0 HP/s & Black Hole Driving Core 3 synergy!)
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

        // Tick module & armor periodic hooks
        for (int slot = 0; slot < INVENTORY_SIZE; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.getItem() instanceof ITurretModule module) {
                module.onTurretTick(serverLevel, this, stack);
            } else if (stack.getItem() instanceof ITurretArmor armor) {
                armor.onTurretTick(serverLevel, this, stack);
            }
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

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        // Block same-side turret friendly fire, drown, fall, suffocation, cactus
        Entity attacker = source.getEntity();
        TurretDefinition def = getDefinition();
        if (attacker instanceof BaseTurretEntity otherTurret && !def.trainingDummy()) {
            if (otherTurret.getDefinition().hostile() == def.hostile() && !TurretConfig.allowFriendlyFire()) {
                return false;
            }
        }
        if (source.is(DamageTypes.FALL) || source.is(DamageTypes.DROWN) || source.is(DamageTypes.IN_WALL)
                || source.is(DamageTypes.CACTUS) || source.is(DamageTypes.IN_FIRE) || source.is(DamageTypes.ON_FIRE)
                || source.is(DamageTypes.WITHER) || source.is(DamageTypes.WITHER_SKULL)) {
            return false;
        }
        if (def.faction() == com.silenceturrets.api.TurretFaction.ELECTRIC && source.is(DamageTypes.LIGHTNING_BOLT)) {
            return false;
        }

        // Training dummy: unkillable true post-armor damage & rolling DPS readout
        if (def.trainingDummy()) {
            this.setHealth(this.getMaxHealth());
            float beforeHp = this.getHealth();
            float safeAmount = Math.min(amount, beforeHp - 1.0F);
            boolean dummyResult = super.hurtServer(level, source, safeAmount);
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
                    player.sendOverlayMessage(readout);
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
        boolean result = super.hurtServer(level, source, mitigated);

        if (result && attacker instanceof LivingEntity livingAttacker && !(attacker instanceof Player)) {
            if (stats.spikeDamage() > 0.0) {
                livingAttacker.hurtServer(level, level.damageSources().thorns(this), (float) stats.spikeDamage());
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
        TurretStatsSnapshot stats = getStats();
        TurretTechSavedData tech = TurretTechSavedData.get(level);
        if (stats.killMultiplier() > 0) {
            tech.addKills(stats.killMultiplier());
        }
        // Configurable base reward chance (default 20%, 30% with Super Counter) dropping a random small tech shard
        double dropChance = TurretConfig.techShardDropChance() * stats.techDropMultiplier();
        if (this.random.nextDouble() < dropChance) {
            Item shard = pickRandomTechShard();
            if (shard != null) {
                this.spawnAtLocation(level, new ItemStack(shard), 0.6F);
            }
        }
        // Sustainable survival Soul drop from Nether turrets or Soul Burning kills
        boolean soulEligible = getDefinition().faction() == com.silenceturrets.api.TurretFaction.NETHER
                || (ModContent.SOUL_BURNING != null && victim.hasEffect(ModContent.SOUL_BURNING))
                || level.dimension() == Level.NETHER;
        if (soulEligible && ModContent.SOUL != null && this.random.nextDouble() < TurretConfig.soulDropChance()) {
            this.spawnAtLocation(level, new ItemStack(ModContent.SOUL.get()), 0.5F);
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
        this.spawnAtLocation(level, placer, 0.5F);

        for (int slot = 0; slot < INVENTORY_SIZE; slot++) {
            ItemStack stack = inventory.removeItemNoUpdate(slot);
            if (!stack.isEmpty()) {
                this.spawnAtLocation(level, stack, 0.5F);
            }
        }

        // Discard first so TurretBaseBlock removal hooks do not re-enter
        this.discard();
        // Remove linked base block strictly at this turret's own base position
        BlockPos linkedBase = getEffectiveBasePos();
        if (ModContent.TURRET_BASE_BLOCK != null && level.getBlockState(linkedBase).is(ModContent.TURRET_BASE_BLOCK.get())) {
            level.removeBlock(linkedBase, false);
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
            this.spawnAtLocation(level, new ItemStack(ModContent.COIN.get(), 1 + this.random.nextInt(2)), 0.5F);
        }
        if (ModContent.PRECISION_COMPONENTS_1 != null) {
            this.spawnAtLocation(level, new ItemStack(ModContent.PRECISION_COMPONENTS_1.get()), 0.5F);
        }
        if (ModContent.DRIVING_CORE_2 != null && this.random.nextDouble() < 0.25) {
            this.spawnAtLocation(level, new ItemStack(ModContent.DRIVING_CORE_2.get()), 0.5F);
        }
        if (this.random.nextDouble() < 0.35 && ModContent.POWER_CHIP_1 != null) {
            Item[] chips = new Item[] {
                    ModContent.POWER_CHIP_1.get(), ModContent.QUICK_LOADING_1.get(),
                    ModContent.FURY_CHIP_1.get(), ModContent.PIERCING_1.get(), ModContent.OVERLOAD_1.get()
            };
            this.spawnAtLocation(level, new ItemStack(chips[this.random.nextInt(chips.length)]), 0.5F);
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
                            this.spawnAtLocation(sp.level(), worn.copy(), 0.5F);
                            this.setItemSlot(eq, ItemStack.EMPTY);
                        }
                    }
                    disassemble(sp.level(), false);
                } else {
                    EquipmentSlot armorSlot = this.getEquipmentSlotForItem(held);
                    if (!held.isEmpty() && armorSlot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
                        ItemStack previous = this.getItemBySlot(armorSlot).copy();
                        this.setItemSlot(armorSlot, held.copyWithCount(1));
                        if (!player.getAbilities().instabuild) {
                            held.shrink(1);
                        }
                        if (!previous.isEmpty() && !player.getInventory().add(previous)) {
                            this.spawnAtLocation(sp.level(), previous, 0.5F);
                        }
                        sp.sendOverlayMessage(Component.literal("[Test Robot] Equipped armor (Armor: " + this.getArmorValue() + ")"));
                    } else {
                        this.setHealth(this.getMaxHealth());
                        this.dummyWindowDamage = 0.0;
                        sp.sendOverlayMessage(Component.literal("[Test Robot | Armor: " + this.getArmorValue() + "] DPS reset. Right-click with armor to equip, Shift+Right-Click to pack."));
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
                    sp.level().sendParticles(net.minecraft.core.particles.ParticleTypes.HEART,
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
                        this.candySugarBoost = Math.min(0.55, this.candySugarBoost + (isHoney ? 0.06 : 0.02));
                        this.statsDirty = true;
                    }
                    if (!player.getAbilities().instabuild) {
                        held.shrink(1);
                        if (isHoney) {
                            ItemStack bottle = new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE);
                            if (!player.getInventory().add(bottle)) {
                                this.spawnAtLocation(sp.level(), bottle, 0.5F);
                            }
                        }
                    }
                    sp.level().sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,
                            this.getX(), this.getY() + 0.9, this.getZ(), 6, 0.3, 0.3, 0.3, 0.04);
                    sp.sendOverlayMessage(Component.literal(String.format(
                            "[Candy Turret] Sugar Speed Boost: +%.0f%%", this.candySugarBoost * 100.0)));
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
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putString("TurretDefinition", getDefinition().id().toString());
        output.putInt("TargetMode", getTargetMode().id());
        output.putInt("TargetPriority", getTargetPriority().id());
        if (this.basePos != null) {
            output.putLong("BasePos", this.basePos.asLong());
        }
        NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
        for (int i = 0; i < INVENTORY_SIZE; i++) {
            items.set(i, inventory.getItem(i));
        }
        ContainerHelper.saveAllItems(output, items);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        String defStr = input.getStringOr("TurretDefinition", TurretDefinitions.CANNON_LV1.id().toString());
        Identifier parsed = Identifier.tryParse(defStr);
        if (parsed != null) {
            setDefinition(TurretDefinitions.getOrDefault(parsed));
        }
        setTargetMode(TargetMode.byId(input.getIntOr("TargetMode", TargetMode.HOSTILE_ONLY.id())));
        setTargetPriority(TargetPriority.byId(input.getIntOr("TargetPriority", TargetPriority.CLOSEST.id())));
        long savedBase = input.getLongOr("BasePos", Long.MIN_VALUE);
        this.basePos = savedBase != Long.MIN_VALUE ? BlockPos.of(savedBase) : null;
        NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        // Backwards-compatible migration: move armor stored in legacy slot 2 into slot 3
        if (items.get(SLOT_ARMOR_OR_MODULE).isEmpty() && items.get(SLOT_MODULE_2).getItem() instanceof ITurretArmor) {
            items.set(SLOT_ARMOR_OR_MODULE, items.get(SLOT_MODULE_2));
            items.set(SLOT_MODULE_2, ItemStack.EMPTY);
        }
        for (int i = 0; i < INVENTORY_SIZE; i++) {
            inventory.setItem(i, items.get(i));
        }
        this.statsDirty = true;
    }
}
