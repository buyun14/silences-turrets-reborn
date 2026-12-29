package com.silenceturrets.raid;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.data.TurretDefinition;
import com.silenceturrets.turret.data.TurretDefinitions;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Phase 4 SavedData-backed Defense Raid Manager:
 * Powers the Defense Raid Beacon block with 5-10 progressive crater-free tower defense waves:
 * 1. Swift Swarm -> 2. Armored Vanguard -> 3. Aerial Assault -> 4. Hostile Artillery Siege -> 5. Siege Boss!
 * Includes live ServerBossEvent progress bar, anti-stall straggler rescue, and rich economy/chip rewards.
 */
public final class DefenseRaidManager extends SavedData {
    public static final Codec<DefenseRaidManager> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("active", false).forGetter(d -> d.active),
            BlockPos.CODEC.optionalFieldOf("beacon_pos", BlockPos.ZERO).forGetter(d -> d.beaconPos),
            Codec.INT.optionalFieldOf("tier", 1).forGetter(d -> d.tier),
            Codec.INT.optionalFieldOf("current_wave", 0).forGetter(d -> d.currentWave),
            Codec.INT.optionalFieldOf("total_waves", 5).forGetter(d -> d.totalWaves),
            Codec.INT.optionalFieldOf("cooldown_ticks", 0).forGetter(d -> d.cooldownTicks),
            Codec.INT.optionalFieldOf("wave_elapsed_ticks", 0).forGetter(d -> d.waveElapsedTicks)
    ).apply(instance, DefenseRaidManager::new));

    public static final SavedData.Factory<DefenseRaidManager> FACTORY = new SavedData.Factory<>(
            DefenseRaidManager::new,
            DefenseRaidManager::load,
            null
    );

    private boolean active;
    private BlockPos beaconPos;
    private int tier;
    private int currentWave;
    private int totalWaves;
    private int cooldownTicks;
    private int waveElapsedTicks;

    // Runtime-only tracking (cleanly re-synced or resolved on load)
    private final Set<UUID> aliveMobs = new HashSet<>();
    private int waveInitialCount = 1;
    @Nullable
    private ServerBossEvent bossBar;

    public DefenseRaidManager() {
        this(false, BlockPos.ZERO, 1, 0, 5, 0, 0);
    }

    private DefenseRaidManager(boolean active, BlockPos beaconPos, int tier, int currentWave,
                               int totalWaves, int cooldownTicks, int waveElapsedTicks) {
        this.active = active;
        this.beaconPos = beaconPos;
        this.tier = net.minecraft.util.Mth.clamp(tier, 1, 4);
        this.currentWave = Math.max(0, currentWave);
        this.totalWaves = Math.max(1, totalWaves);
        this.cooldownTicks = Math.max(0, cooldownTicks);
        this.waveElapsedTicks = Math.max(0, waveElapsedTicks);
    }

    public static DefenseRaidManager load(CompoundTag tag, HolderLookup.Provider registries) {
        return new DefenseRaidManager(
                tag.getBoolean("active"),
                BlockPos.of(tag.getLong("beacon_pos")),
                tag.getInt("tier"),
                tag.getInt("current_wave"),
                tag.getInt("total_waves"),
                tag.getInt("cooldown_ticks"),
                tag.getInt("wave_elapsed_ticks")
        );
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean("active", this.active);
        tag.putLong("beacon_pos", this.beaconPos.asLong());
        tag.putInt("tier", this.tier);
        tag.putInt("current_wave", this.currentWave);
        tag.putInt("total_waves", this.totalWaves);
        tag.putInt("cooldown_ticks", this.cooldownTicks);
        tag.putInt("wave_elapsed_ticks", this.waveElapsedTicks);
        return tag;
    }

    public static DefenseRaidManager get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "silence_turrets_defense_raid");
    }

    public boolean isActive() {
        return active;
    }

    public int getTier() {
        return tier;
    }

    public int getCurrentWave() {
        return currentWave;
    }

    public int getTotalWaves() {
        return totalWaves;
    }

    public int getAliveCount() {
        return aliveMobs.size();
    }

    public boolean startRaid(ServerLevel level, BlockPos pos, int raidTier, @Nullable Player starter) {
        if (this.active) {
            return false;
        }
        this.active = true;
        this.beaconPos = pos.immutable();
        this.tier = net.minecraft.util.Mth.clamp(raidTier, 1, 4);
        this.currentWave = 0;
        this.totalWaves = switch (this.tier) {
            case 1 -> 5;
            case 2 -> 5;
            case 3 -> 8;
            default -> 10;
        };
        this.cooldownTicks = 80; // 4s preparation countdown before Wave 1
        this.waveElapsedTicks = 0;
        this.aliveMobs.clear();
        this.waveInitialCount = 1;
        this.setDirty();

        ensureBossBar();
        updateBossBarPlayers(level);
        updateBossBarDisplay();

        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 36, 0.8, 2.5, 0.8, 0.12);
        if (!TurretConfig.muteTurretSounds()) {
            level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.5F, 0.85F);
            level.playSound(null, pos, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 0.7F, 1.15F);
        }
        broadcastNearby(level, Component.translatable("message.silence_turrets.raid_started", this.tier, this.totalWaves)
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        return true;
    }

    public void stopRaid(ServerLevel level, boolean announceCancel) {
        if (!this.active) {
            return;
        }
        for (UUID id : aliveMobs) {
            Entity e = level.getEntity(id);
            if (e != null && e.isAlive()) {
                e.discard();
            }
        }
        aliveMobs.clear();
        this.active = false;
        this.currentWave = 0;
        this.cooldownTicks = 0;
        this.waveElapsedTicks = 0;
        this.setDirty();
        if (bossBar != null) {
            bossBar.removeAllPlayers();
            bossBar = null;
        }
        if (announceCancel) {
            broadcastNearby(level, Component.translatable("message.silence_turrets.raid_cancelled").withStyle(ChatFormatting.YELLOW));
        }
    }

    public static void tickLevel(ServerLevel level) {
        DefenseRaidManager mgr = get(level);
        if (!mgr.active) {
            return;
        }
        mgr.tick(level);
    }

    private void tick(ServerLevel level) {
        // Verify beacon block still stands
        if (level.getGameTime() % 20L == 0L && ModContent.DEFENSE_RAID_BEACON_BLOCK != null
                && !level.getBlockState(beaconPos).is(ModContent.DEFENSE_RAID_BEACON_BLOCK.get())) {
            stopRaid(level, true);
            return;
        }

        ensureBossBar();
        if (level.getGameTime() % 10L == 0L) {
            updateBossBarPlayers(level);
        }

        // Between-wave countdown
        if (cooldownTicks > 0) {
            cooldownTicks--;
            if (cooldownTicks % 20 == 0) {
                updateBossBarDisplay();
                level.sendParticles(ParticleTypes.END_ROD, beaconPos.getX() + 0.5, beaconPos.getY() + 1.2, beaconPos.getZ() + 0.5,
                        6, 0.3, 1.2, 0.3, 0.04);
            }
            if (cooldownTicks == 0) {
                currentWave++;
                spawnWave(level, currentWave);
                setDirty();
            }
            return;
        }

        // Active wave monitoring
        waveElapsedTicks++;
        if (level.getGameTime() % 10L == 0L) {
            pruneAndGuideMobs(level);
            updateBossBarDisplay();
            if (aliveMobs.isEmpty()) {
                onWaveCleared(level);
            }
        }
    }

    private void pruneAndGuideMobs(ServerLevel level) {
        Iterator<UUID> it = aliveMobs.iterator();
        while (it.hasNext()) {
            UUID id = it.next();
            Entity e = level.getEntity(id);
            if (!(e instanceof LivingEntity living) || !living.isAlive() || living.isRemoved()) {
                it.remove();
                var exit = e instanceof LivingEntity dead && dead.isDeadOrDying()
                        ? RaidExtensions.Exit.DEAD : RaidExtensions.Exit.MISSING;
                RaidExtensions.dispatch(p -> p.removed(waveContext(level), id, exit));
                continue;
            }
            // Anti-stall: force raid mobs to advance toward the Defense Beacon!
            if (living instanceof Mob mob && !(mob instanceof BaseTurretEntity)) {
                if (mob.getTarget() == null || !mob.getTarget().isAlive()) {
                    mob.getNavigation().moveTo(beaconPos.getX() + 0.5, beaconPos.getY() + 1.0, beaconPos.getZ() + 0.5, 1.15);
                }
                // Rescue stragglers stuck far away after 70 seconds
                if (waveElapsedTicks > 1400 && mob.blockPosition().distSqr(beaconPos) > 22.0 * 22.0) {
                    Vec3 rescue = pickSafeRingPos(level, 13.0, 16.0);
                    mob.teleportTo(rescue.x, rescue.y, rescue.z);
                    level.sendParticles(ParticleTypes.PORTAL, rescue.x, rescue.y + 1.0, rescue.z, 12, 0.3, 0.5, 0.3, 0.08);
                }
            }
            // Hard safety timeout (120s) so a lost/glitched mob can never deadlock the trial
            if (waveElapsedTicks > 2400) {
                living.discard();
                it.remove();
                RaidExtensions.dispatch(p -> p.removed(waveContext(level), id, RaidExtensions.Exit.TIMEOUT));
            }
        }
    }

    private RaidExtensions.Wave waveContext(ServerLevel level) {
        return new RaidExtensions.Wave(level, beaconPos, tier, currentWave, totalWaves);
    }

    boolean captured(ServerLevel level, UUID mob) {
        if (!active || !aliveMobs.remove(mob)) return false;
        RaidExtensions.dispatch(p -> p.removed(waveContext(level), mob, RaidExtensions.Exit.CAPTURED));
        return true;
    }

    private void onWaveCleared(ServerLevel level) {
        RaidExtensions.dispatch(p -> p.cleared(waveContext(level)));
        // Per-wave coin reward
        int waveCoins = 3 + tier * 2 + currentWave;
        dropAtBeacon(level, new ItemStack(ModContent.COIN.get(), waveCoins));

        if (currentWave >= totalWaves) {
            // VICTORY!!
            grantVictoryRewards(level);
            broadcastNearby(level, Component.translatable("message.silence_turrets.raid_victory", tier, totalWaves)
                    .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
            if (!TurretConfig.muteTurretSounds()) {
                level.playSound(null, beaconPos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 1.2F, 1.0F);
                level.playSound(null, beaconPos, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.BLOCKS, 1.2F, 1.0F);
            }
            level.sendParticles(ParticleTypes.FIREWORK, beaconPos.getX() + 0.5, beaconPos.getY() + 2.0, beaconPos.getZ() + 0.5,
                    48, 1.2, 1.6, 1.2, 0.25);
            stopRaid(level, false);
            return;
        }

        cooldownTicks = 140; // 7s tactical breather
        waveElapsedTicks = 0;
        setDirty();
        updateBossBarDisplay();
        broadcastNearby(level, Component.translatable("message.silence_turrets.raid_wave_cleared", currentWave, totalWaves)
                .withStyle(ChatFormatting.AQUA));
        if (!TurretConfig.muteTurretSounds()) {
            level.playSound(null, beaconPos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.9F, 1.2F);
        }
    }

    private void grantVictoryRewards(ServerLevel level) {
        // 1. Coin jackpot
        dropAtBeacon(level, new ItemStack(ModContent.COIN.get(), 16 * tier + totalWaves * 2));

        // 2. Tech upgrade shards across all 5 stats
        List<Item> shards = List.of(
                ModContent.TECH_DAMAGE_SHARD.get(),
                ModContent.TECH_SPEED_SHARD.get(),
                ModContent.TECH_HEALTH_SHARD.get(),
                ModContent.TECH_HEAL_SHARD.get(),
                ModContent.TECH_RANGE_SHARD.get()
        );
        for (Item shard : shards) {
            dropAtBeacon(level, new ItemStack(shard, 1 + tier));
        }

        // 3. Tier-scaled core refund/bonus
        Item bonusCore = switch (tier) {
            case 1 -> ModContent.DRIVING_CORE_2.get();
            case 2 -> ModContent.DRIVING_CORE_3.get();
            case 3 -> ModContent.NETHER_CORE_3.get();
            default -> ModContent.DRIVING_CORE_4.get();
        };
        dropAtBeacon(level, new ItemStack(bonusCore, 1));

        // 4. Phase 3 signature transformation chip reward on Tier 2+!
        if (tier >= 2) {
            List<Item> chips = List.of(
                    ModContent.CRYO_PRISM.get(),
                    ModContent.ARCANE_PRISM.get(),
                    ModContent.THERMAL_CORE.get(),
                    ModContent.SWARM_HIVE_CHIP.get()
            );
            int chipCount = tier >= 4 ? 2 : 1;
            for (int i = 0; i < chipCount; i++) {
                Item rewardChip = chips.get(level.getRandom().nextInt(chips.size()));
                dropAtBeacon(level, new ItemStack(rewardChip, 1));
            }
        }
    }

    private void dropAtBeacon(ServerLevel level, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        ItemEntity item = new ItemEntity(level,
                beaconPos.getX() + 0.5, beaconPos.getY() + 1.25, beaconPos.getZ() + 0.5, stack);
        double angle = level.getRandom().nextDouble() * Math.PI * 2.0;
        item.setDeltaMovement(Math.cos(angle) * 0.16, 0.36, Math.sin(angle) * 0.16);
        level.addFreshEntity(item);
    }

    private void spawnWave(ServerLevel level, int wave) {
        aliveMobs.clear();
        waveElapsedTicks = 0;
        int archetype = ((wave - 1) % 5) + 1;
        int baseCount = 5 + tier * 2 + wave;
        double hpMult = 1.0 + (tier - 1) * 0.45 + (wave - 1) * 0.12;

        String waveKey = switch (archetype) {
            case 1 -> "message.silence_turrets.raid_wave_swarm";
            case 2 -> "message.silence_turrets.raid_wave_armored";
            case 3 -> "message.silence_turrets.raid_wave_aerial";
            case 4 -> "message.silence_turrets.raid_wave_artillery";
            default -> "message.silence_turrets.raid_wave_boss";
        };
        broadcastNearby(level, Component.translatable(waveKey, wave, totalWaves).withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        if (!TurretConfig.muteTurretSounds()) {
            level.playSound(null, beaconPos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.3F, 0.75F);
        }

        switch (archetype) {
            case 1 -> {
                // Swift Swarm Wave
                for (int i = 0; i < baseCount; i++) {
                    String typeId = (i % 3 == 0) ? "pillager" : (i % 3 == 1 ? "cave_spider" : "zombie");
                    Mob mob = spawnRaidMob(level, typeId, pickSafeRingPos(level, 16.0, 22.0), hpMult, false);
                    if (mob != null) {
                        mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1200, 0));
                    }
                }
            }
            case 2 -> {
                // Armored Vanguard Wave (great showcase for Magnetic Disarmer & Inferno Tower!)
                int count = Math.max(4, baseCount - 2);
                for (int i = 0; i < count; i++) {
                    String typeId = (i % 3 == 0) ? "vindicator" : (i % 3 == 1 ? "wither_skeleton" : "zombie");
                    Mob mob = spawnRaidMob(level, typeId, pickSafeRingPos(level, 16.0, 22.0), hpMult * 1.25, true);
                    if (mob != null && tier >= 3) {
                        mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
                    }
                }
                if (tier >= 2) {
                    spawnRaidMob(level, "ravager", pickSafeRingPos(level, 18.0, 23.0), hpMult * 1.1, false);
                }
            }
            case 3 -> {
                // Aerial Assault Wave (great showcase for Air Sweeper & Swarm Hive!)
                int flyers = Math.max(5, baseCount - 1);
                for (int i = 0; i < flyers; i++) {
                    String typeId = (i % 2 == 0) ? "phantom" : "blaze";
                    Vec3 ground = pickSafeRingPos(level, 15.0, 21.0);
                    spawnRaidMob(level, typeId, ground.add(0.0, 7.5 + level.getRandom().nextDouble() * 4.0, 0.0), hpMult, false);
                }
            }
            case 4 -> {
                // Hostile Artillery Siege Wave (great showcase for Eagle Artillery counter-battery!)
                int turretCount = Math.min(4, 1 + tier);
                for (int i = 0; i < turretCount; i++) {
                    TurretDefinition hostileDef = switch ((i + tier) % 3) {
                        case 0 -> TurretDefinitions.MODIFIED_SENTRY_GUN;
                        case 1 -> TurretDefinitions.MODIFIED_FIREWORK_LAUNCHER;
                        default -> TurretDefinitions.MODIFIED_AMETHYST_CANNON;
                    };
                    spawnHostileSiegeTurret(level, hostileDef, pickSafeRingPos(level, 18.0, 24.0));
                }
                for (int i = 0; i < Math.max(4, baseCount / 2); i++) {
                    spawnRaidMob(level, "skeleton", pickSafeRingPos(level, 16.0, 22.0), hpMult, true);
                }
            }
            default -> {
                // Wave 5 / 10: Siege Boss Wave!
                String bossTypeId = (wave >= 10 || tier >= 4) ? "ravager"
                        : (tier >= 3 ? "wither_skeleton" : "vindicator");
                Mob boss = spawnRaidMob(level, bossTypeId, pickSafeRingPos(level, 18.0, 23.0), hpMult * 2.8, true);
                if (boss != null) {
                    boss.setCustomName(Component.translatable("entity.silence_turrets.siege_boss", tier, wave)
                            .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
                    boss.setCustomNameVisible(true);
                    boss.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
                    boss.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
                    boss.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 2400, Math.min(2, tier - 1)));
                    boss.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 2400, 0));
                }
                for (int i = 0; i < Math.max(4, baseCount / 2); i++) {
                    String guardId = (i % 2 == 0) ? "pillager" : "blaze";
                    spawnRaidMob(level, guardId, pickSafeRingPos(level, 16.0, 22.0), hpMult * 1.1, true);
                }
            }
        }

        RaidExtensions.dispatch(provider -> {
            for (ResourceLocation id : provider.reinforcements(waveContext(level))) {
                if (BuiltInRegistries.ENTITY_TYPE.containsKey(id))
                    spawnRaidMob(level, id.toString(), pickSafeRingPos(level, 16.0, 22.0), hpMult, false);
            }
        });
        waveInitialCount = Math.max(1, aliveMobs.size());
        updateBossBarDisplay();
    }

    @Nullable
    private Mob spawnRaidMob(ServerLevel level, String vanillaEntityPath, Vec3 pos, double hpMult, boolean armored) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.withDefaultNamespace(vanillaEntityPath));
        if (type == null) {
            return null;
        }
        Entity created = type.create(level);
        if (!(created instanceof Mob mob)) {
            return null;
        }
        mob.setPos(pos.x, pos.y, pos.z);
        mob.setPersistenceRequired();
        AttributeInstance maxHp = mob.getAttribute(Attributes.MAX_HEALTH);
        if (maxHp != null) {
            double scaled = Math.min(360.0, maxHp.getBaseValue() * hpMult);
            maxHp.setBaseValue(scaled);
            mob.setHealth((float) scaled);
        }
        if (armored) {
            mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            mob.setDropChance(EquipmentSlot.HEAD, 0.0F);
            mob.setDropChance(EquipmentSlot.CHEST, 0.0F);
        }
        mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 2400, 0));
        if (!level.addFreshEntity(mob)) return null;
        aliveMobs.add(mob.getUUID());
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.x, pos.y + 0.8, pos.z, 10, 0.35, 0.5, 0.35, 0.04);
        return mob;
    }

    private void spawnHostileSiegeTurret(ServerLevel level, TurretDefinition def, Vec3 pos) {
        if (ModContent.TURRET_ENTITY == null) {
            return;
        }
        BaseTurretEntity turret = new BaseTurretEntity(ModContent.TURRET_ENTITY.get(), level);
        turret.setDefinition(def);
        turret.setPos(pos.x, pos.y, pos.z);
        turret.addEffect(new MobEffectInstance(MobEffects.GLOWING, 2400, 0));
        level.addFreshEntity(turret);
        aliveMobs.add(turret.getUUID());
        level.sendParticles(ParticleTypes.LAVA, pos.x, pos.y + 0.8, pos.z, 12, 0.4, 0.4, 0.4, 0.06);
    }

    private Vec3 pickSafeRingPos(ServerLevel level, double minR, double maxR) {
        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = level.getRandom().nextDouble() * Math.PI * 2.0;
            double dist = minR + level.getRandom().nextDouble() * (maxR - minR);
            int x = beaconPos.getX() + (int) Math.round(Math.cos(angle) * dist);
            int z = beaconPos.getZ() + (int) Math.round(Math.sin(angle) * dist);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (Math.abs(y - beaconPos.getY()) <= 12) {
                return new Vec3(x + 0.5, y + 0.1, z + 0.5);
            }
        }
        return new Vec3(beaconPos.getX() + minR, beaconPos.getY() + 1.0, beaconPos.getZ());
    }

    private void ensureBossBar() {
        if (bossBar == null) {
            bossBar = new ServerBossEvent(
                    Component.translatable("bossbar.silence_turrets.raid_title", tier, Math.max(1, currentWave), totalWaves, aliveMobs.size()),
                    BossEvent.BossBarColor.RED,
                    BossEvent.BossBarOverlay.NOTCHED_10
            );
        }
    }

    private void updateBossBarPlayers(ServerLevel level) {
        if (bossBar == null) {
            return;
        }
        Set<ServerPlayer> wanted = new HashSet<>();
        for (ServerPlayer player : level.players()) {
            if (player.blockPosition().distSqr(beaconPos) <= 68.0 * 68.0) {
                wanted.add(player);
            }
        }
        for (ServerPlayer existing : List.copyOf(bossBar.getPlayers())) {
            if (!wanted.contains(existing)) {
                bossBar.removePlayer(existing);
            }
        }
        for (ServerPlayer p : wanted) {
            bossBar.addPlayer(p);
        }
    }

    private void updateBossBarDisplay() {
        if (bossBar == null) {
            return;
        }
        if (cooldownTicks > 0) {
            int sec = Math.max(1, (int) Math.ceil(cooldownTicks / 20.0));
            bossBar.setColor(BossEvent.BossBarColor.BLUE);
            bossBar.setName(Component.translatable("bossbar.silence_turrets.raid_countdown", tier, currentWave + 1, totalWaves, sec));
            bossBar.setProgress(net.minecraft.util.Mth.clamp(1.0F - cooldownTicks / 140.0F, 0.0F, 1.0F));
        } else {
            bossBar.setColor(BossEvent.BossBarColor.RED);
            bossBar.setName(Component.translatable("bossbar.silence_turrets.raid_title", tier, currentWave, totalWaves, aliveMobs.size()));
            bossBar.setProgress(net.minecraft.util.Mth.clamp(aliveMobs.size() / (float) Math.max(1, waveInitialCount), 0.0F, 1.0F));
        }
    }

    private void broadcastNearby(ServerLevel level, Component msg) {
        for (ServerPlayer player : level.players()) {
            if (player.blockPosition().distSqr(beaconPos) <= 68.0 * 68.0) {
                player.sendSystemMessage(msg);
            }
        }
    }
}
