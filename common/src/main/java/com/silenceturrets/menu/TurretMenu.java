package com.silenceturrets.menu;

import com.silenceturrets.api.ITurretArmor;
import com.silenceturrets.api.ITurretModule;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Single unified container menu for ALL turrets (replaces 20+ duplicate Xp*Menu classes!).
 * Slot 0: Counter | Slot 1: Chip/Module | Slot 2: Turret Armor
 */
public class TurretMenu extends AbstractContainerMenu {
    private final Container turretContainer;
    @Nullable
    private final BaseTurretEntity turret;

    public TurretMenu(int containerId, Inventory playerInv, RegistryFriendlyByteBuf buf) {
        this(containerId, playerInv, resolveTurret(playerInv, buf.readVarInt()));
    }

    public TurretMenu(int containerId, Inventory playerInv, @Nullable BaseTurretEntity turret) {
        super(ModContent.TURRET_MENU.get(), containerId);
        this.turret = turret;
        this.turretContainer = turret != null ? turret.getTurretInventory() : new SimpleContainer(BaseTurretEntity.INVENTORY_SIZE);

        // Slot 0: Counter
        this.addSlot(new Slot(turretContainer, BaseTurretEntity.SLOT_COUNTER, 44, 34) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof ITurretModule m && m.slotKind() == ITurretModule.SlotKind.COUNTER;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // Slot 1: Chip / Prop
        this.addSlot(new Slot(turretContainer, BaseTurretEntity.SLOT_MODULE, 80, 34) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof ITurretModule m && m.slotKind() == ITurretModule.SlotKind.CHIP;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // Slot 2: Turret Armor
        this.addSlot(new Slot(turretContainer, BaseTurretEntity.SLOT_ARMOR, 116, 34) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof ITurretArmor;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // Player inventory (3x9)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 96 + row * 18));
            }
        }
        // Hotbar (1x9)
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col, 8 + col * 18, 154));
        }
    }

    @Nullable
    private static BaseTurretEntity resolveTurret(Inventory playerInv, int entityId) {
        Entity e = playerInv.player.level().getEntity(entityId);
        return e instanceof BaseTurretEntity t ? t : null;
    }

    @Nullable
    public BaseTurretEntity getTurret() {
        return turret;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index < BaseTurretEntity.INVENTORY_SIZE) {
                if (!this.moveItemStackTo(stack, BaseTurretEntity.INVENTORY_SIZE, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (!this.moveItemStackTo(stack, 0, BaseTurretEntity.INVENTORY_SIZE, false)) {
                    return ItemStack.EMPTY;
                }
            }
            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        return turret != null && turret.isAlive() && turret.distanceToSqr(player) <= 64.0;
    }
}
