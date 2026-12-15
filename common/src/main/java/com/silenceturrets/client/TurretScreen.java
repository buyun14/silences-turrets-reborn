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
 * Unified modern 4-slot Turret Screen for MC 26.3 displaying live computed stats
 * (HP / DMG / Fire Rate / Range / Armor) + mode/priority toggles + flexible chip stacking.
 */
public class TurretScreen extends AbstractContainerScreen<TurretMenu> {
    private Button modeButton;
    private Button priorityButton;
    private Button infernoModeButton;

    public TurretScreen(TurretMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 176, 178);
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        int x = this.leftPos;
        int y = this.topPos;

        BaseTurretEntity turret = this.menu.getTurret();
        boolean isInferno = turret != null && turret.isInfernoTower();

        if (isInferno) {
            this.modeButton = this.addRenderableWidget(Button.builder(modeLabel(), btn -> sendAction(TurretActionPayload.ACTION_CYCLE_TARGET_MODE))
                    .bounds(x + 8, y + 60, 50, 18)
                    .build());
            this.priorityButton = this.addRenderableWidget(Button.builder(priorityLabel(), btn -> sendAction(TurretActionPayload.ACTION_CYCLE_PRIORITY))
                    .bounds(x + 61, y + 60, 52, 18)
                    .build());
            this.infernoModeButton = this.addRenderableWidget(Button.builder(infernoModeLabel(), btn -> sendAction(TurretActionPayload.ACTION_TOGGLE_INFERNO_MODE))
                    .bounds(x + 116, y + 60, 52, 18)
                    .build());
        } else {
            this.modeButton = this.addRenderableWidget(Button.builder(modeLabel(), btn -> sendAction(TurretActionPayload.ACTION_CYCLE_TARGET_MODE))
                    .bounds(x + 8, y + 60, 76, 18)
                    .build());
            this.priorityButton = this.addRenderableWidget(Button.builder(priorityLabel(), btn -> sendAction(TurretActionPayload.ACTION_CYCLE_PRIORITY))
                    .bounds(x + 90, y + 60, 78, 18)
                    .build());
            this.infernoModeButton = null;
        }

        this.addRenderableWidget(Button.builder(Component.translatable("gui.silence_turrets.disassemble"), btn -> {
            sendAction(TurretActionPayload.ACTION_DISASSEMBLE);
            this.onClose();
        }).bounds(x + 142, y + 33, 26, 18).build());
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

    private Component infernoModeLabel() {
        BaseTurretEntity turret = this.menu.getTurret();
        if (turret == null) {
            return Component.literal("-");
        }
        return Component.translatable(turret.isInfernoMultiMode()
                ? "gui.silence_turrets.inferno.multi"
                : "gui.silence_turrets.inferno.single");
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
        if (infernoModeButton != null) {
            infernoModeButton.setMessage(infernoModeLabel());
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        int x = this.leftPos;
        int y = this.topPos;

        // Clean dark-metal tactical panel
        graphics.fill(x, y, x + this.imageWidth, y + this.imageHeight, 0xFF23262E);
        graphics.fill(x + 2, y + 2, x + this.imageWidth - 2, y + this.imageHeight - 2, 0xFF323744);

        // Draw 4 module slot frames (Counter / Chip 1 / Chip 2 / Armor or Chip 3)
        drawSlotFrame(graphics, x + 23, y + 33);
        drawSlotFrame(graphics, x + 53, y + 33);
        drawSlotFrame(graphics, x + 83, y + 33);
        drawSlotFrame(graphics, x + 113, y + 33);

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

        graphics.text(this.font, Component.translatable("gui.silence_turrets.slot.counter"), 21, 22, 0xFFB0C4DE, false);
        graphics.text(this.font, Component.translatable("gui.silence_turrets.slot.chip1"), 50, 22, 0xFFB0C4DE, false);
        graphics.text(this.font, Component.translatable("gui.silence_turrets.slot.chip2"), 80, 22, 0xFFB0C4DE, false);
        graphics.text(this.font, Component.translatable("gui.silence_turrets.slot.flex"), 110, 22, 0xFFF1FA8C, false);

        BaseTurretEntity turret = this.menu.getTurret();
        if (turret != null) {
            // Live tactical buff badges in upper-right header
            StringBuilder badges = new StringBuilder();
            if (turret.isRedstoneSuppressed()) badges.append("[RS] ");
            if (turret.hasRadarOverclock()) badges.append("[OC!] ");
            if (turret.hasAlchemistBrew()) badges.append("[BREW] ");
            if (turret.hasRadarAura()) badges.append("[RAD] ");
            if (turret.hasHighGroundBonus()) badges.append("[HI]");
            if (!badges.isEmpty()) {
                int color = turret.isRedstoneSuppressed() ? 0xFFFF5555
                        : (turret.hasRadarOverclock() ? 0xFFFFE066 : 0xFF50FA7B);
                String text = badges.toString().trim();
                int bw = this.font.width(text);
                graphics.text(this.font, text, Math.max(92, this.imageWidth - bw - 6), this.titleLabelY, color, false);
            }

            TurretStatsSnapshot s = turret.getStats();
            if (turret.isInfernoTower()) {
                String tag = turret.isInfernoCryo() ? "CRYO" : "LAVA";
                int beams = turret.isInfernoMultiMode()
                        ? (2 + turret.getDefinition().tier() + (s.multishot() ? 2 : 0))
                        : (s.multishot() ? 2 : 1);
                String summary = String.format("[%s] HP:%.0f/%.0f DPS:%.0f-%.0f x%d R:%.0f",
                        tag, turret.getHealth(), turret.getMaxHealth(), s.damage(), s.maxDamage(), beams, s.range());
                graphics.text(this.font, summary, 8, 82, turret.isInfernoCryo() ? 0xFF7BE8FF : 0xFFFFB86C, false);
            } else {
                double fireRate = 20.0 / Math.max(1, s.cooldownTicks());
                String summary = String.format("HP:%.0f/%.0f D:%.1f %.1f/s R:%.0f A:%.0f%%",
                        turret.getHealth(), turret.getMaxHealth(), s.damage(), fireRate, s.range(), s.protectionPercent() * 100.0);
                graphics.text(this.font, summary, 8, 82, 0xFF8BE9FD, false);
            }
        }
    }
}
