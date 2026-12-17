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
 * Single unified 4-slot container menu for ALL turrets (matching original XpFireworkguiMenu freedom!):
 * - Slot 0: Counter
 * - Slot 1: Chip / Module #1
 * - Slot 2: Chip / Module #2 (supports stacking identical chips!)
 * - Slot 3: Turret Armor OR 3rd Chip / Module (faithful flexible build slot!)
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
        this.addSlot(new Slot(turretContainer, BaseTurretEntity.SLOT_COUNTER, 104, 34, Slot.Section.INPUT) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof ITurretModule m && m.slotKind() == ITurretModule.SlotKind.COUNTER;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // Slot 1: Chip / Module #1
        this.addSlot(new Slot(turretContainer, BaseTurretEntity.SLOT_MODULE_1, 132, 34, Slot.Section.INPUT) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof ITurretModule m && m.slotKind() == ITurretModule.SlotKind.CHIP;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // Slot 2: Chip / Module #2 (identical chip stacking allowed!)
        this.addSlot(new Slot(turretContainer, BaseTurretEntity.SLOT_MODULE_2, 160, 34, Slot.Section.INPUT) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof ITurretModule m && m.slotKind() == ITurretModule.SlotKind.CHIP;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // Slot 3: Armor OR 3rd Chip / Module (faithful flexible build slot!)
        this.addSlot(new Slot(turretContainer, BaseTurretEntity.SLOT_ARMOR_OR_MODULE, 188, 34, Slot.Section.INPUT) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof ITurretArmor
                        || (stack.getItem() instanceof ITurretModule m && m.slotKind() == ITurretModule.SlotKind.CHIP);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // Player inventory (3x9, horizontally centered inside 256px wide tactical console)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, 47 + col * 18, 130 + row * 18, Slot.Section.INVENTORY));
            }
        }
        // Hotbar (1x9)
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col, 47 + col * 18, 188, Slot.Section.HOTBAR));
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
                // Prioritize armor directly into slot 3, counters into slot 0, chips into slots 1..3
                if (stack.getItem() instanceof ITurretArmor) {
                    if (!this.moveItemStackTo(stack, BaseTurretEntity.SLOT_ARMOR_OR_MODULE, BaseTurretEntity.INVENTORY_SIZE, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (!this.moveItemStackTo(stack, 0, BaseTurretEntity.INVENTORY_SIZE, false)) {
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
