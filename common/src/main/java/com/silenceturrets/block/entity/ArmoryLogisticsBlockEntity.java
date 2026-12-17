package com.silenceturrets.block.entity;

import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Armory & Logistics Bench BlockEntity:
 * - 27-slot WorldlyContainer vault natively compatible with hoppers, pipes, and storage buses from any face.
 * - Registers into a lightweight per-dimension spatial index so friendly turrets within 32 blocks can
 *   auto-route tech shards, souls, and siphoned mob drops directly into this bench with zero chunk scanning.
 */
public class ArmoryLogisticsBlockEntity extends BlockEntity implements WorldlyContainer {
    public static final int VAULT_SIZE = 27;
    public static final double LOGISTICS_RADIUS = 32.0;
    private static final double LOGISTICS_RADIUS_SQR = LOGISTICS_RADIUS * LOGISTICS_RADIUS;
    private static final int[] ALL_SLOTS;

    static {
        ALL_SLOTS = new int[VAULT_SIZE];
        for (int i = 0; i < VAULT_SIZE; i++) {
            ALL_SLOTS[i] = i;
        }
    }

    private static final Map<ResourceKey<Level>, Set<BlockPos>> ACTIVE_BENCHES = new ConcurrentHashMap<>();

    private final NonNullList<ItemStack> items = NonNullList.withSize(VAULT_SIZE, ItemStack.EMPTY);

    public ArmoryLogisticsBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.ARMORY_LOGISTICS_BE.get(), pos, state);
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (!level.isClientSide()) {
            registerBench(level, this.worldPosition);
        }
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        if (this.level != null && !this.level.isClientSide()) {
            registerBench(this.level, this.worldPosition);
        }
    }

    @Override
    public void setRemoved() {
        if (this.level != null && !this.level.isClientSide()) {
            unregisterBench(this.level, this.worldPosition);
        }
        super.setRemoved();
    }

    private static void registerBench(Level level, BlockPos pos) {
        ACTIVE_BENCHES.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet()).add(pos.immutable());
    }

    private static void unregisterBench(Level level, BlockPos pos) {
        Set<BlockPos> set = ACTIVE_BENCHES.get(level.dimension());
        if (set != null) {
            set.remove(pos);
        }
    }

    /**
     * Attempts to route a loot stack from a turret into the nearest Armory & Logistics Bench within 32 blocks.
     * Mutates {@code stack} count in place; returns true if at least 1 item was stored.
     */
    public static boolean tryRouteNearbyLoot(ServerLevel level, Vec3 origin, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Set<BlockPos> candidates = ACTIVE_BENCHES.getOrDefault(level.dimension(), Collections.emptySet());
        if (candidates.isEmpty()) {
            return false;
        }
        BlockPos bestPos = null;
        ArmoryLogisticsBlockEntity bestBe = null;
        double bestDistSqr = LOGISTICS_RADIUS_SQR;
        for (BlockPos pos : candidates) {
            double distSqr = pos.distToCenterSqr(origin);
            if (distSqr > bestDistSqr) {
                continue;
            }
            if (!level.isLoaded(pos)) {
                continue;
            }
            if (level.getBlockEntity(pos) instanceof ArmoryLogisticsBlockEntity be && !be.isRemoved() && be.canAcceptAny(stack)) {
                bestDistSqr = distSqr;
                bestPos = pos;
                bestBe = be;
            }
        }
        if (bestBe == null || bestPos == null) {
            return false;
        }
        int before = stack.getCount();
        bestBe.insertStack(stack);
        if (stack.getCount() < before) {
            // Subtle logistics arrival sparkle on top of the bench
            level.sendParticles(ParticleTypes.END_ROD,
                    bestPos.getX() + 0.5, bestPos.getY() + 1.05, bestPos.getZ() + 0.5,
                    2, 0.22, 0.08, 0.22, 0.01);
            return true;
        }
        return false;
    }

    /**
     * Collects buffered loot from every friendly turret within 32 blocks of {@code center}.
     * If {@code targetBench} is present, routes into the bench first (overflowing into player if given);
     * otherwise transfers directly to {@code player}.
     */
    public static int harvestNearbyTurrets(ServerLevel level, BlockPos center,
                                           @Nullable ArmoryLogisticsBlockEntity targetBench,
                                           @Nullable ServerPlayer player) {
        AABB area = new AABB(center).inflate(LOGISTICS_RADIUS);
        int collectedItems = 0;
        for (BaseTurretEntity turret : level.getEntitiesOfClass(BaseTurretEntity.class, area,
                t -> t.isAlive() && !t.getDefinition().hostile() && !t.getDefinition().trainingDummy() && t.getBufferedLootCount() > 0)) {
            collectedItems += turret.drainLootBuffer(stack -> {
                int initial = stack.getCount();
                if (targetBench != null) {
                    targetBench.insertStack(stack);
                }
                if (!stack.isEmpty() && player != null) {
                    if (player.getInventory().add(stack)) {
                        stack.setCount(0);
                    }
                }
                return initial - stack.getCount();
            });
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    turret.getX(), turret.getY() + 1.1, turret.getZ(),
                    4, 0.25, 0.2, 0.25, 0.02);
        }
        if (collectedItems > 0 && player != null) {
            level.playSound(null, center, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7F, 1.35F);
        }
        return collectedItems;
    }

    public int drainAllToPlayer(ServerLevel level, ServerPlayer player) {
        int moved = 0;
        for (int i = 0; i < VAULT_SIZE; i++) {
            ItemStack s = items.get(i);
            if (s.isEmpty()) {
                continue;
            }
            int count = s.getCount();
            ItemStack copy = s.copy();
            if (player.getInventory().add(copy)) {
                items.set(i, ItemStack.EMPTY);
                moved += count;
            } else {
                int remainder = copy.getCount();
                if (remainder < count) {
                    items.set(i, copy);
                    moved += (count - remainder);
                }
            }
        }
        if (moved > 0) {
            setChanged();
            level.playSound(null, this.worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.65F, 1.25F);
        }
        return moved;
    }

    public int totalStoredCount() {
        int total = 0;
        for (ItemStack s : items) {
            if (!s.isEmpty()) {
                total += s.getCount();
            }
        }
        return total;
    }

    public boolean canAcceptAny(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        for (ItemStack slot : items) {
            if (slot.isEmpty()) {
                return true;
            }
            if (ItemStack.isSameItemSameComponents(slot, stack) && slot.getCount() < slot.getMaxStackSize()) {
                return true;
            }
        }
        return false;
    }

    public void insertStack(ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        boolean changed = false;
        // 1. Merge into matching partial stacks
        for (int i = 0; i < VAULT_SIZE && !stack.isEmpty(); i++) {
            ItemStack slot = items.get(i);
            if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, stack)) {
                int space = Math.min(slot.getMaxStackSize(), getMaxStackSize()) - slot.getCount();
                if (space > 0) {
                    int add = Math.min(space, stack.getCount());
                    slot.grow(add);
                    stack.shrink(add);
                    changed = true;
                }
            }
        }
        // 2. Fill empty slots
        for (int i = 0; i < VAULT_SIZE && !stack.isEmpty(); i++) {
            if (items.get(i).isEmpty()) {
                int move = Math.min(stack.getCount(), stack.getMaxStackSize());
                items.set(i, stack.split(move));
                changed = true;
            }
        }
        if (changed) {
            setChanged();
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (this.level != null && !this.level.isClientSide()) {
            Containers.dropContents(this.level, pos, this);
        }
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, this.items);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        ContainerHelper.loadAllItems(input, this.items);
    }

    // --- WorldlyContainer ---
    @Override
    public int[] getSlotsForFace(Direction side) {
        return ALL_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int index, ItemStack stack, @Nullable Direction direction) {
        return true;
    }

    @Override
    public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
        return true;
    }

    @Override
    public int getContainerSize() {
        return VAULT_SIZE;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack s : items) {
            if (!s.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot >= 0 && slot < VAULT_SIZE ? items.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack removed = ContainerHelper.removeItem(items, slot, amount);
        if (!removed.isEmpty()) {
            setChanged();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= VAULT_SIZE) {
            return;
        }
        items.set(slot, stack);
        stack.limitSize(getMaxStackSize(stack));
        setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return this.level != null && this.level.getBlockEntity(this.worldPosition) == this
                && player.distanceToSqr(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5) <= 64.0;
    }

    @Override
    public void clearContent() {
        items.clear();
        setChanged();
    }
}
