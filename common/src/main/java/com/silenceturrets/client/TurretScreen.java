package com.silenceturrets.client;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.api.TurretStatsSnapshot;
import com.silenceturrets.menu.TurretMenu;
import com.silenceturrets.network.TurretActionPayload;
import com.silenceturrets.platform.Services;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Unified modern 4-slot Turret Screen for MC 1.21.1 displaying live computed stats
 * (HP / DMG / Fire Rate / Range / Armor) + mode/priority toggles + flexible chip stacking.
 */
public class TurretScreen extends AbstractContainerScreen<TurretMenu> {
    private static final ResourceLocation TEXTURE = SilenceTurrets.id("textures/gui/turret.png");

    private Button modeButton;
    private Button priorityButton;
    private Button infernoModeButton;

    public TurretScreen(TurretMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 178;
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
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        // Base GUI texture (MC 1.21.1 blit)
        guiGraphics.blit(TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight);

        // Draw 4 module slot frames (Counter / Chip 1 / Chip 2 / Armor or Chip 3)
        drawSlotFrame(guiGraphics, x + 23, y + 33);
        drawSlotFrame(guiGraphics, x + 53, y + 33);
        drawSlotFrame(guiGraphics, x + 83, y + 33);
        drawSlotFrame(guiGraphics, x + 113, y + 33);

        // Draw player inventory slot grid
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotFrame(guiGraphics, x + 7 + col * 18, y + 95 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlotFrame(guiGraphics, x + 7 + col * 18, y + 153);
        }
    }

    private void drawSlotFrame(GuiGraphics guiGraphics, int sx, int sy) {
        guiGraphics.fill(sx, sy, sx + 18, sy + 18, 0xFF1A1D24);
        guiGraphics.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF474E5E);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFFFFFFFF, false);
        guiGraphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0xFFCCCCCC, false);

        guiGraphics.drawString(this.font, Component.translatable("gui.silence_turrets.slot.counter"), 21, 22, 0xFFB0C4DE, false);
        guiGraphics.drawString(this.font, Component.translatable("gui.silence_turrets.slot.chip1"), 50, 22, 0xFFB0C4DE, false);
        guiGraphics.drawString(this.font, Component.translatable("gui.silence_turrets.slot.chip2"), 80, 22, 0xFFB0C4DE, false);
        guiGraphics.drawString(this.font, Component.translatable("gui.silence_turrets.slot.flex"), 110, 22, 0xFFF1FA8C, false);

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
                guiGraphics.drawString(this.font, text, Math.max(92, this.imageWidth - bw - 6), this.titleLabelY, color, false);
            }

            TurretStatsSnapshot s = turret.getStats();
            if (turret.isInfernoTower()) {
                String tag = turret.isInfernoCryo() ? "CRYO" : "LAVA";
                int beams = turret.isInfernoMultiMode()
                        ? (2 + turret.getDefinition().tier() + (s.multishot() ? 2 : 0))
                        : (s.multishot() ? 2 : 1);
                String summary = String.format("[%s] HP:%.0f/%.0f DPS:%.0f-%.0f x%d R:%.0f",
                        tag, turret.getHealth(), turret.getMaxHealth(), s.damage(), s.maxDamage(), beams, s.range());
                guiGraphics.drawString(this.font, summary, 8, 82, turret.isInfernoCryo() ? 0xFF7BE8FF : 0xFFFFB86C, false);
            } else {
                double fireRate = 20.0 / Math.max(1, s.cooldownTicks());
                String summary = String.format("HP:%.0f/%.0f D:%.1f %.1f/s R:%.0f A:%.0f%%",
                        turret.getHealth(), turret.getMaxHealth(), s.damage(), fireRate, s.range(), s.protectionPercent() * 100.0);
                guiGraphics.drawString(this.font, summary, 8, 82, 0xFF8BE9FD, false);
            }
        }
    }
}
