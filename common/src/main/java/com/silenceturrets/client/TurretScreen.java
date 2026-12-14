package com.silenceturrets.client;

import com.silenceturrets.api.TurretStatsSnapshot;
import com.silenceturrets.menu.TurretMenu;
import com.silenceturrets.network.TurretActionPayload;
import com.silenceturrets.platform.Services;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Unified modern Turret Screen for MC 26.3 displaying live computed stats + mode/priority toggles.
 */
public class TurretScreen extends AbstractContainerScreen<TurretMenu> {
    private Button modeButton;
    private Button priorityButton;

    public TurretScreen(TurretMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 176, 178);
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        int x = this.leftPos;
        int y = this.topPos;

        this.modeButton = this.addRenderableWidget(Button.builder(modeLabel(), btn -> sendAction(TurretActionPayload.ACTION_CYCLE_TARGET_MODE))
                .bounds(x + 8, y + 60, 76, 18)
                .build());

        this.priorityButton = this.addRenderableWidget(Button.builder(priorityLabel(), btn -> sendAction(TurretActionPayload.ACTION_CYCLE_PRIORITY))
                .bounds(x + 90, y + 60, 78, 18)
                .build());

        this.addRenderableWidget(Button.builder(Component.translatable("gui.silence_turrets.disassemble"), btn -> {
            sendAction(TurretActionPayload.ACTION_DISASSEMBLE);
            this.onClose();
        }).bounds(x + 140, y + 33, 28, 18).build());
    }

    private void sendAction(int actionId) {
        BaseTurretEntity turret = this.menu.getTurret();
        if (turret != null) {
            Services.PLATFORM.sendToServer(new TurretActionPayload(turret.getId(), actionId));
        }
    }

    private Component modeLabel() {
        BaseTurretEntity turret = this.menu.getTurret();
        return turret != null ? turret.getTargetMode().displayName() : Component.literal("-");
    }

    private Component priorityLabel() {
        BaseTurretEntity turret = this.menu.getTurret();
        return turret != null ? turret.getTargetPriority().displayName() : Component.literal("-");
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (modeButton != null) {
            modeButton.setMessage(modeLabel());
        }
        if (priorityButton != null) {
            priorityButton.setMessage(priorityLabel());
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        int x = this.leftPos;
        int y = this.topPos;

        // Clean dark-metal tactical panel (zero missing texture risk)
        graphics.fill(x, y, x + this.imageWidth, y + this.imageHeight, 0xFF23262E);
        graphics.fill(x + 2, y + 2, x + this.imageWidth - 2, y + this.imageHeight - 2, 0xFF323744);

        // Draw 3 module slot frames (Counter / Chip / Armor)
        drawSlotFrame(graphics, x + 43, y + 33);
        drawSlotFrame(graphics, x + 79, y + 33);
        drawSlotFrame(graphics, x + 115, y + 33);

        // Draw player inventory slot grid
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotFrame(graphics, x + 7 + col * 18, y + 95 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlotFrame(graphics, x + 7 + col * 18, y + 153);
        }
    }

    private void drawSlotFrame(GuiGraphicsExtractor graphics, int sx, int sy) {
        graphics.fill(sx, sy, sx + 18, sy + 18, 0xFF1A1D24);
        graphics.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF474E5E);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFFFFFFFF, false);
        graphics.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0xFFCCCCCC, false);

        graphics.text(this.font, Component.translatable("gui.silence_turrets.slot.counter"), 40, 22, 0xFFB0C4DE, false);
        graphics.text(this.font, Component.translatable("gui.silence_turrets.slot.chip"), 78, 22, 0xFFB0C4DE, false);
        graphics.text(this.font, Component.translatable("gui.silence_turrets.slot.armor"), 114, 22, 0xFFB0C4DE, false);

        BaseTurretEntity turret = this.menu.getTurret();
        if (turret != null) {
            TurretStatsSnapshot s = turret.getStats();
            String summary = String.format("HP:%.0f/%.0f  DMG:%.1f  RNG:%.0f  ARM:%.0f%%",
                    turret.getHealth(), turret.getMaxHealth(), s.damage(), s.range(), s.protectionPercent() * 100.0);
            graphics.text(this.font, summary, 8, 82, 0xFF8BE9FD, false);
        }
    }
}
