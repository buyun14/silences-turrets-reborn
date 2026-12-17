package com.silenceturrets.client;

import com.silenceturrets.api.TurretStatsSnapshot;
import com.silenceturrets.client.ui.ClientTacticalState;
import com.silenceturrets.client.ui.TacticalButton;
import com.silenceturrets.client.ui.TurretUiPrimitives;
import com.silenceturrets.client.ui.TurretUiTheme;
import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.item.TurretConfigPreset;
import com.silenceturrets.menu.TurretMenu;
import com.silenceturrets.network.TurretActionPayload;
import com.silenceturrets.platform.Services;
import com.silenceturrets.progression.ClientTechCache;
import com.silenceturrets.progression.TurretTechSavedData;
import com.silenceturrets.turret.data.TurretDefinition;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Dual-column Tactical Turret Console (256x212) featuring:
 * - Live 3D mouse-tracking turret viewport with tier bar, segmented HP gauge, and Inferno heat / Eagle status
 * - Structured live stats with segmented meters & detailed hover breakdowns (Base + Tech + Modules + Auras)
 * - Hoverable tactical buff pill badges
 * - 3D Range Ring pin toggle, tactical preset copy/paste (and Shift-write to Turret Gloves)
 * - Two-click safe disassemble confirmation (or Shift-click instant lossless pack)
 * - 250ms double-click batch transfer for identical items
 */
public class TurretScreen extends AbstractContainerScreen<TurretMenu> {
    private static final long DOUBLE_CLICK_MS = 250L;
    private static final long CONFIRM_TIMEOUT_MS = 3200L;

    private record HoverZone(int x, int y, int w, int h, List<Component> tooltip) {
        boolean contains(int mx, int my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private TacticalButton modeButton;
    private TacticalButton priorityButton;
    private TacticalButton specialButton;
    private TacticalButton rangePinButton;
    private TacticalButton copyButton;
    private TacticalButton pasteButton;
    private TacticalButton disassembleButton;
    private TacticalButton collectLootButton;

    private final List<HoverZone> hoverZones = new ArrayList<>();
    private long openedAtMs;
    private long disassembleArmedAtMs = 0L;

    // 250ms double-click batch transfer state
    @Nullable
    private Slot lastQuickSlot;
    private ItemStack lastQuickStack = ItemStack.EMPTY;
    private long lastQuickAtMs = 0L;

    public TurretScreen(TurretMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 256, 212);
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 47;
        this.inventoryLabelY = 120;
    }

    @Override
    protected void init() {
        super.init();
        this.openedAtMs = Util.getMillis();
        // Leave breathing room on the right for JEI/EMI overlays on compact windows
        if (this.width < this.imageWidth + 168 && this.leftPos > 14) {
            this.leftPos = Math.max(8, this.leftPos - Math.min(28, (this.imageWidth + 168 - this.width) / 2));
        }

        int x = this.leftPos;
        int y = this.topPos;
        BaseTurretEntity turret = this.menu.getTurret();
        boolean isInferno = turret != null && turret.isInfernoTower();
        boolean isEagle = turret != null && turret.isEagleArtillery();
        boolean hasSpecial = isInferno || isEagle;

        // Disassemble button (top-right next to module slots)
        this.disassembleButton = this.addRenderableWidget(new TacticalButton(
                x + 212, y + 33, 36, 18,
                disassembleLabel(),
                () -> isDisassembleArmed() ? TurretUiTheme.ACCENT_RED : currentAccent(),
                this::isDisassembleArmed,
                this::onDisassembleClicked
        ));

        // Turret Loot Buffer quick-collect button (aligned neatly on right sidebar beside inventory)
        this.collectLootButton = this.addRenderableWidget(new TacticalButton(
                x + 212, y + 129, 36, 20,
                collectLootLabel(),
                () -> bufferedLootCount() > 0 ? TurretUiTheme.ACCENT_GOLD : TurretUiTheme.TEXT_MUTED,
                () -> false,
                () -> sendAction(TurretActionPayload.ACTION_COLLECT_LOOT)
        ));
        this.collectLootButton.active = bufferedLootCount() > 0;

        // Full-width tactical control bar at y + 105 (width 240: x+8..x+248)
        int cy = y + 105;
        if (hasSpecial) {
            this.modeButton = this.addRenderableWidget(new TacticalButton(
                    x + 8, cy, 52, 14, modeLabel(), this::currentAccent, () -> false,
                    () -> sendAction(TurretActionPayload.ACTION_CYCLE_TARGET_MODE)
            ));
            this.priorityButton = this.addRenderableWidget(new TacticalButton(
                    x + 62, cy, 52, 14, priorityLabel(), this::currentAccent, () -> false,
                    () -> sendAction(TurretActionPayload.ACTION_CYCLE_PRIORITY)
            ));
            this.specialButton = this.addRenderableWidget(new TacticalButton(
                    x + 116, cy, 52, 14, specialModeLabel(), this::currentAccent, () -> false,
                    () -> sendAction(isInferno
                            ? TurretActionPayload.ACTION_TOGGLE_INFERNO_MODE
                            : TurretActionPayload.ACTION_TOGGLE_EAGLE_ALERT)
            ));
        } else {
            this.modeButton = this.addRenderableWidget(new TacticalButton(
                    x + 8, cy, 78, 14, modeLabel(), this::currentAccent, () -> false,
                    () -> sendAction(TurretActionPayload.ACTION_CYCLE_TARGET_MODE)
            ));
            this.priorityButton = this.addRenderableWidget(new TacticalButton(
                    x + 88, cy, 80, 14, priorityLabel(), this::currentAccent, () -> false,
                    () -> sendAction(TurretActionPayload.ACTION_CYCLE_PRIORITY)
            ));
            this.specialButton = null;
        }

        // Range Ring Pin toggle + Preset Copy / Paste
        this.rangePinButton = this.addRenderableWidget(new TacticalButton(
                x + 172, cy, 24, 14,
                Component.literal("◎"),
                () -> isRangePinned() ? TurretUiTheme.ACCENT_CYAN : TurretUiTheme.TEXT_SECONDARY,
                () -> false,
                this::onToggleRangePin
        ));
        this.copyButton = this.addRenderableWidget(new TacticalButton(
                x + 198, cy, 24, 14,
                Component.translatable("gui.silence_turrets.btn.copy"),
                () -> TurretUiTheme.ACCENT_GOLD,
                () -> false,
                this::onCopyConfig
        ));
        this.pasteButton = this.addRenderableWidget(new TacticalButton(
                x + 224, cy, 24, 14,
                Component.translatable("gui.silence_turrets.btn.paste"),
                () -> ClientTacticalState.copiedPreset() != null ? TurretUiTheme.ACCENT_GREEN : TurretUiTheme.TEXT_MUTED,
                () -> false,
                this::onPasteConfig
        ));
        this.pasteButton.active = ClientTacticalState.copiedPreset() != null;
    }

    private int currentAccent() {
        BaseTurretEntity turret = this.menu.getTurret();
        if (turret == null) {
            return TurretUiTheme.ACCENT_CYAN;
        }
        return TurretUiTheme.factionAccent(turret.getDefinition().faction(), turret.isInfernoCryo());
    }

    private boolean isRangePinned() {
        BaseTurretEntity turret = this.menu.getTurret();
        return turret != null && ClientTacticalState.isRangePinned(turret.getId());
    }

    private boolean isDisassembleArmed() {
        return disassembleArmedAtMs > 0L && (Util.getMillis() - disassembleArmedAtMs) <= CONFIRM_TIMEOUT_MS;
    }

    private void onDisassembleClicked() {
        if (Minecraft.getInstance().hasShiftDown() || isDisassembleArmed()) {
            sendAction(TurretActionPayload.ACTION_DISASSEMBLE);
            this.onClose();
        } else {
            this.disassembleArmedAtMs = Util.getMillis();
        }
    }

    private void onToggleRangePin() {
        BaseTurretEntity turret = this.menu.getTurret();
        if (turret != null) {
            ClientTacticalState.toggleRangePin(turret.getId());
        }
    }

    private void onCopyConfig() {
        BaseTurretEntity turret = this.menu.getTurret();
        if (turret == null) {
            return;
        }
        TurretConfigPreset preset = TurretConfigPreset.fromTurret(turret);
        ClientTacticalState.setCopiedPreset(preset);
        if (this.pasteButton != null) {
            this.pasteButton.active = true;
        }
        if (Minecraft.getInstance().hasShiftDown()) {
            sendAction(TurretActionPayload.ACTION_WRITE_GLOVES_PRESET, preset.encode());
        } else if (this.minecraft != null && this.minecraft.player != null) {
            this.minecraft.player.sendOverlayMessage(
                    Component.translatable("message.silence_turrets.config_copied").withStyle(ChatFormatting.AQUA));
        }
    }

    private void onPasteConfig() {
        TurretConfigPreset preset = ClientTacticalState.copiedPreset();
        if (preset != null) {
            sendAction(TurretActionPayload.ACTION_APPLY_CONFIG, preset.encode());
        }
    }

    private void sendAction(int actionId) {
        sendAction(actionId, "");
    }

    private void sendAction(int actionId, String data) {
        BaseTurretEntity turret = this.menu.getTurret();
        if (turret != null) {
            Services.PLATFORM.sendToServer(new TurretActionPayload(turret.getId(), actionId, data));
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

    private Component specialModeLabel() {
        BaseTurretEntity turret = this.menu.getTurret();
        if (turret == null) {
            return Component.literal("-");
        }
        if (turret.isInfernoTower()) {
            return Component.translatable(turret.isInfernoMultiMode()
                    ? "gui.silence_turrets.inferno.multi"
                    : "gui.silence_turrets.inferno.single");
        }
        if (turret.isEagleArtillery()) {
            return Component.translatable(turret.isEagleAlwaysAlert()
                    ? "gui.silence_turrets.eagle.always"
                    : "gui.silence_turrets.eagle.threat");
        }
        return Component.literal("-");
    }

    private int bufferedLootCount() {
        BaseTurretEntity turret = this.menu.getTurret();
        return turret != null ? turret.getBufferedLootCount() : 0;
    }

    private Component collectLootLabel() {
        int count = bufferedLootCount();
        return count > 0
                ? Component.translatable("gui.silence_turrets.btn.loot_count", count)
                : Component.translatable("gui.silence_turrets.btn.loot");
    }

    private Component disassembleLabel() {
        return Component.translatable(isDisassembleArmed()
                ? "gui.silence_turrets.disassemble_confirm"
                : "gui.silence_turrets.disassemble");
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (modeButton != null) modeButton.setMessage(modeLabel());
        if (priorityButton != null) priorityButton.setMessage(priorityLabel());
        if (specialButton != null) specialButton.setMessage(specialModeLabel());
        if (disassembleButton != null) disassembleButton.setMessage(disassembleLabel());
        if (collectLootButton != null) {
            collectLootButton.setMessage(collectLootLabel());
            collectLootButton.active = bufferedLootCount() > 0;
        }
        if (pasteButton != null) pasteButton.active = ClientTacticalState.copiedPreset() != null;
    }

    @Override
    protected void slotClicked(@Nullable SlotWidget slotWidget, int slotId, int mouseButton, ContainerInput input) {
        Slot slot = slotWidget != null ? slotWidget.slot() : null;
        if (slot != null && input == ContainerInput.QUICK_MOVE) {
            long now = Util.getMillis();
            boolean isDouble = slot == lastQuickSlot
                    && (now - lastQuickAtMs) <= DOUBLE_CLICK_MS
                    && !lastQuickStack.isEmpty();
            ItemStack sample = isDouble ? lastQuickStack : slot.getItem().copy();
            super.slotClicked(slotWidget, slotId, mouseButton, input);
            if (!isDouble) {
                lastQuickSlot = slot;
                lastQuickStack = sample;
                lastQuickAtMs = now;
            } else {
                lastQuickSlot = null;
                lastQuickStack = ItemStack.EMPTY;
                for (Slot other : this.menu.slots) {
                    if (other != slot
                            && other.container == slot.container
                            && other.isActive()
                            && other.hasItem()
                            && ItemStack.isSameItemSameComponents(other.getItem(), sample)) {
                        SlotWidget otherWidget = findSlotWidget(other);
                        if (otherWidget != null) {
                            super.slotClicked(otherWidget, other.index, mouseButton, ContainerInput.QUICK_MOVE);
                        }
                    }
                }
            }
            return;
        }
        super.slotClicked(slotWidget, slotId, mouseButton, input);
    }

    @Nullable
    private SlotWidget findSlotWidget(Slot target) {
        for (net.minecraft.client.gui.components.events.GuiEventListener child : this.children()) {
            if (child instanceof SlotWidget widget && widget.slot() == target) {
                return widget;
            }
        }
        return null;
    }

    private float openAlpha() {
        if (!TurretConfig.enableGuiAnimations()) {
            return 1.0F;
        }
        float elapsed = (Util.getMillis() - openedAtMs) / 170.0F;
        return 0.25F + 0.75F * TurretUiTheme.easeOutCubic(elapsed);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        this.hoverZones.clear();

        int x = this.leftPos;
        int y = this.topPos;
        int accent = currentAccent();
        float alpha = openAlpha();

        // Main tactical frame
        TurretUiPrimitives.drawPanel(graphics, x, y, this.imageWidth, this.imageHeight, accent, alpha);
        TurretUiPrimitives.drawDivider(graphics, x + 8, y + 19, this.imageWidth - 16);
        TurretUiPrimitives.drawDivider(graphics, x + 8, y + 123, this.imageWidth - 16);

        BaseTurretEntity turret = this.menu.getTurret();
        // Left 3D viewport card
        boolean lowHp = turret != null && turret.getMaxHealth() > 0 && (turret.getHealth() / turret.getMaxHealth()) < 0.35F;
        int vpBorder = lowHp
                ? TurretUiTheme.withAlpha(TurretUiTheme.ACCENT_RED, 0.55F + 0.40F * Mth.sin(Util.getMillis() * 0.008F))
                : TurretUiTheme.BORDER_SUBTLE;
        TurretUiPrimitives.drawInsetCard(graphics, x + 8, y + 22, 84, 79, vpBorder);
        // Subtle viewport reticle lines
        graphics.fill(x + 12, y + 58, x + 88, y + 59, 0x1E7085B0);
        graphics.fill(x + 50, y + 26, x + 51, y + 84, 0x1E7085B0);
        TurretUiPrimitives.drawCorners(graphics, x + 10, y + 24, 80, 62, 4, TurretUiTheme.withAlpha(accent, 0.6F));

        if (turret != null) {
            // Tier bar in top-left of viewport
            TurretUiPrimitives.drawTierBar(graphics, x + 13, y + 27, turret.getDefinition().tier(), accent);

            // Live 3D mouse-tracking turret render
            int entityScale = 30;
            float yOffset = 0.10F;
            if (turret.isEagleArtillery()) {
                entityScale = 16;
                yOffset = 0.05F;
            } else if (turret.getDefinition().id().getPath().contains("black_hole")) {
                entityScale = 23;
            }
            EntityPortraitWidget.extractEntityInInventoryFollowsMouse(
                    graphics,
                    x + 10, y + 24, x + 90, y + 85,
                    entityScale, yOffset,
                    turret
            );

            // Segmented HP gauge at bottom of viewport card
            float hpRatio = turret.getMaxHealth() > 0.0F ? turret.getHealth() / turret.getMaxHealth() : 0.0F;
            int hpColor = TurretUiTheme.healthColor(hpRatio);
            TurretUiPrimitives.drawSegmentedGauge(graphics, x + 12, y + 88, 76, 4, 18, hpRatio, hpColor, 0x4436425C);
            String hpText = String.format("%.0f/%.0f", turret.getHealth(), turret.getMaxHealth());
            graphics.text(this.font, hpText, x + 12, y + 93, hpColor, false);

            // Secondary context gauge (Inferno heat / Eagle phase / Candy boost)
            if (turret.isInfernoTower()) {
                float heat = turret.getInfernoHeat();
                int heatColor = turret.isInfernoCryo()
                        ? TurretUiTheme.lerpColor(0xFF3AA8FF, 0xFFDDFBFF, heat)
                        : TurretUiTheme.lerpColor(TurretUiTheme.ACCENT_ORANGE, 0xFFFFF2A6, heat);
                TurretUiPrimitives.drawSegmentedGauge(graphics, x + 54, y + 94, 34, 4, 10, heat, heatColor, 0x4436425C);
                registerZone(x + 10, y + 86, 80, 14, List.of(
                        Component.translatable("tooltip.silence_turrets.gui.hp_line",
                                String.format("%.1f", turret.getHealth()), String.format("%.1f", turret.getMaxHealth()))
                                .withStyle(ChatFormatting.GREEN),
                        Component.translatable("tooltip.silence_turrets.gui.inferno_heat",
                                Math.round(heat * 100.0F))
                                .withStyle(turret.isInfernoCryo() ? ChatFormatting.AQUA : ChatFormatting.GOLD)
                ));
            } else if (turret.isEagleArtillery()) {
                Component phase = eaglePhaseLabel(turret.getSpecialState());
                int pw = this.font.width(phase);
                graphics.text(this.font, phase, x + 88 - pw, y + 93, accent, false);
            } else if (turret.getCandySugarBoost() > 0.001) {
                String boost = String.format("+%.0f%%", turret.getCandySugarBoost() * 100.0);
                int bw = this.font.width(boost);
                graphics.text(this.font, boost, x + 88 - bw, y + 93, TurretUiTheme.ACCENT_GOLD, false);
            }
        }

        // Right 4 module slots
        int[] slotXs = {103, 131, 159, 187};
        for (int i = 0; i < 4; i++) {
            int sx = x + slotXs[i];
            int sy = y + 33;
            boolean hasItem = i < this.menu.slots.size() && this.menu.slots.get(i).hasItem();
            int slotAccent = (i == 3) ? TurretUiTheme.ACCENT_GOLD : accent;
            TurretUiPrimitives.drawSlot(graphics, sx, sy, slotAccent, hasItem);
        }

        // Right live stats inset card
        TurretUiPrimitives.drawInsetCard(graphics, x + 98, y + 54, 150, 47, TurretUiTheme.BORDER_SUBTLE);
        if (turret != null) {
            drawStatsCard(graphics, turret, x + 98, y + 54, accent, mouseX, mouseY);
        }

        // Player inventory grid (3x9 + hotbar, centered at x + 46)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                TurretUiPrimitives.drawSlot(graphics, x + 46 + col * 18, y + 129 + row * 18, TurretUiTheme.BORDER_MID, false);
            }
        }
        for (int col = 0; col < 9; col++) {
            TurretUiPrimitives.drawSlot(graphics, x + 46 + col * 18, y + 187, accent, false);
        }
    }

    private void drawStatsCard(GuiGraphicsExtractor graphics, BaseTurretEntity turret,
                               int cx, int cy, int accent, int mouseX, int mouseY) {
        TurretDefinition def = turret.getDefinition();
        TurretStatsSnapshot s = turret.getStats();
        TurretTechSavedData tech = ClientTechCache.snapshot();

        // Row 1: Damage & Estimated DPS
        int r1y = cy + 3;
        String dmgLabel;
        float dmgRatio;
        if (turret.isInfernoTower()) {
            int beams = turret.isInfernoMultiMode()
                    ? (2 + def.tier() + (s.multishot() ? 2 : 0))
                    : (s.multishot() ? 2 : 1);
            dmgLabel = String.format("DPS %.0f-%.0f ×%d", s.damage(), s.maxDamage(), beams);
            dmgRatio = (float) Math.clamp(s.maxDamage() / 120.0, 0.08, 1.0);
        } else if (def.supportPylon() && def.healTransferBase() > 0.0) {
            dmgLabel = String.format("HEAL %.0f ×%.1f", def.healTransferBase(), def.healTransferMultiplier());
            dmgRatio = (float) Math.clamp(def.healTransferBase() / 80.0, 0.15, 1.0);
        } else {
            dmgLabel = String.format("DMG %.1f (%.1f/s)", s.damage(), s.estimatedDps());
            dmgRatio = (float) Math.clamp(s.estimatedDps() / 85.0, 0.05, 1.0);
        }
        graphics.text(this.font, dmgLabel, cx + 4, r1y, TurretUiTheme.TEXT_PRIMARY, false);
        TurretUiPrimitives.drawSegmentedGauge(graphics, cx + 104, r1y + 2, 42, 4, 10, dmgRatio, accent, 0x4436425C);
        registerZone(cx + 2, r1y - 1, 146, 10, buildDamageBreakdown(def, s, tech));

        // Row 2: Fire rate & Range
        int r2y = cy + 14;
        double rate = 20.0 / Math.max(1, s.cooldownTicks());
        String spdRange = String.format("SPD %.1f/s · R %.0fm", rate, s.range());
        float rangeRatio = (float) Math.clamp(s.range() / 48.0, 0.05, 1.0);
        graphics.text(this.font, spdRange, cx + 4, r2y, TurretUiTheme.ACCENT_CYAN, false);
        TurretUiPrimitives.drawSegmentedGauge(graphics, cx + 104, r2y + 2, 42, 4, 10, rangeRatio, TurretUiTheme.ACCENT_CYAN, 0x4436425C);
        registerZone(cx + 2, r2y - 1, 146, 10, buildSpeedRangeBreakdown(def, s, tech));

        // Row 3: Protection & Regen
        int r3y = cy + 25;
        String defLine = String.format("ARM %.0f%% · +%.1f/s", s.protectionPercent() * 100.0, s.healPerSecond());
        float armRatio = (float) Math.clamp(s.protectionPercent() / 0.85, 0.0, 1.0);
        graphics.text(this.font, defLine, cx + 4, r3y, TurretUiTheme.ACCENT_GOLD, false);
        TurretUiPrimitives.drawSegmentedGauge(graphics, cx + 104, r3y + 2, 42, 4, 10, armRatio, TurretUiTheme.ACCENT_GOLD, 0x4436425C);
        registerZone(cx + 2, r3y - 1, 146, 10, buildDefenseBreakdown(def, s, tech));

        // Row 4: Interactive Tactical Buff Pills
        int bx = cx + 4;
        int by = cy + 35;
        int maxX = cx + 146;
        bx = drawInteractiveBuff(graphics, bx, by, maxX, mouseX, mouseY, turret.isRedstoneSuppressed(),
                "gui.silence_turrets.badge.rs", "tooltip.silence_turrets.badge.rs", TurretUiTheme.ACCENT_RED);
        bx = drawInteractiveBuff(graphics, bx, by, maxX, mouseX, mouseY, turret.hasRadarOverclock(),
                "gui.silence_turrets.badge.oc", "tooltip.silence_turrets.badge.oc", TurretUiTheme.ACCENT_GOLD);
        bx = drawInteractiveBuff(graphics, bx, by, maxX, mouseX, mouseY, turret.hasAlchemistBrew(),
                "gui.silence_turrets.badge.brew", "tooltip.silence_turrets.badge.brew", TurretUiTheme.ACCENT_VIOLET);
        bx = drawInteractiveBuff(graphics, bx, by, maxX, mouseX, mouseY, turret.hasRadarAura(),
                "gui.silence_turrets.badge.rad", "tooltip.silence_turrets.badge.rad", TurretUiTheme.ACCENT_CYAN);
        bx = drawInteractiveBuff(graphics, bx, by, maxX, mouseX, mouseY, turret.hasHighGroundBonus(),
                "gui.silence_turrets.badge.hi", "tooltip.silence_turrets.badge.hi", TurretUiTheme.ACCENT_GREEN);
        drawInteractiveBuff(graphics, bx, by, maxX, mouseX, mouseY, turret.isInfernoCryo(),
                "gui.silence_turrets.badge.cryo", "tooltip.silence_turrets.badge.cryo", TurretUiTheme.ACCENT_CRYO);
    }

    private int drawInteractiveBuff(GuiGraphicsExtractor g, int bx, int by, int maxX,
                                    int mouseX, int mouseY, boolean active,
                                    String labelKey, String tipKey, int color) {
        if (!active) {
            return bx;
        }
        Component label = Component.translatable(labelKey);
        int estW = this.font.width(label) + 6;
        if (bx + estW > maxX) {
            return bx;
        }
        boolean hov = mouseX >= bx && mouseX < bx + estW && mouseY >= by && mouseY < by + 11;
        int drawn = TurretUiPrimitives.drawBadge(g, this.font, bx, by, label, color, hov);
        registerZone(bx, by, drawn, 11, List.of(
                label.copy().withColor(color),
                Component.translatable(tipKey).withStyle(ChatFormatting.GRAY)
        ));
        return bx + drawn + 2;
    }

    private List<Component> buildDamageBreakdown(TurretDefinition def, TurretStatsSnapshot s, TurretTechSavedData tech) {
        List<Component> lines = new ArrayList<>();
        boolean friendly = !def.hostile() && !def.trainingDummy();
        lines.add(Component.translatable("tooltip.silence_turrets.gui.breakdown_damage").withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("tooltip.silence_turrets.gui.base_val", String.format("%.1f", def.baseDamage())).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.silence_turrets.gui.tech_val", "+" + (friendly ? tech.damageBonusPercent() : 0) + "%").withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("tooltip.silence_turrets.gui.final_dps", String.format("%.1f", s.estimatedDps())).withStyle(ChatFormatting.GREEN));
        return lines;
    }

    private List<Component> buildSpeedRangeBreakdown(TurretDefinition def, TurretStatsSnapshot s, TurretTechSavedData tech) {
        List<Component> lines = new ArrayList<>();
        boolean friendly = !def.hostile() && !def.trainingDummy();
        lines.add(Component.translatable("tooltip.silence_turrets.gui.breakdown_speed_range").withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("tooltip.silence_turrets.gui.tech_speed_val", "+" + (friendly ? tech.speedBonusPercent() : 0) + "%").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.silence_turrets.gui.base_range_val", String.format("%.0f", def.baseRange()), friendly ? tech.rangeBonus() : 0).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.silence_turrets.gui.final_range_val", String.format("%.1f", s.range())).withStyle(ChatFormatting.GREEN));
        return lines;
    }

    private List<Component> buildDefenseBreakdown(TurretDefinition def, TurretStatsSnapshot s, TurretTechSavedData tech) {
        List<Component> lines = new ArrayList<>();
        boolean friendly = !def.hostile() && !def.trainingDummy();
        lines.add(Component.translatable("tooltip.silence_turrets.gui.breakdown_defense").withStyle(ChatFormatting.YELLOW));
        lines.add(Component.translatable("tooltip.silence_turrets.gui.tech_hp_val",
                String.format("+%.0f", friendly ? tech.healthBonus() : 0.0),
                String.format("+%.2f/s", friendly ? tech.healPerSecond() : 0.0)).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.silence_turrets.gui.armor_val",
                String.format("%.0f%%", s.protectionPercent() * 100.0)).withStyle(ChatFormatting.GREEN));
        if (s.energyShield()) {
            lines.add(Component.translatable("tooltip.silence_turrets.gui.shield_active").withStyle(ChatFormatting.AQUA));
        }
        return lines;
    }

    private void registerZone(int x, int y, int w, int h, List<Component> tooltip) {
        this.hoverZones.add(new HoverZone(x, y, w, h, tooltip));
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        int accent = currentAccent();
        graphics.text(this.font, this.title, this.titleLabelX, this.titleLabelY, TurretUiTheme.TEXT_PRIMARY, false);

        BaseTurretEntity turret = this.menu.getTurret();
        if (turret != null) {
            TurretDefinition def = turret.getDefinition();
            Component tag = Component.translatable("tooltip.silence_turrets.faction." + def.faction().getSerializedName())
                    .append(Component.literal(" · T" + def.tier()));
            int tw = this.font.width(tag);
            graphics.text(this.font, tag, this.imageWidth - tw - 8, this.titleLabelY, accent, false);
        }

        // Module slot labels
        graphics.text(this.font, Component.translatable("gui.silence_turrets.slot.counter"), 102, 23, TurretUiTheme.TEXT_SECONDARY, false);
        graphics.text(this.font, Component.translatable("gui.silence_turrets.slot.chip1"), 130, 23, TurretUiTheme.TEXT_SECONDARY, false);
        graphics.text(this.font, Component.translatable("gui.silence_turrets.slot.chip2"), 158, 23, TurretUiTheme.TEXT_SECONDARY, false);
        graphics.text(this.font, Component.translatable("gui.silence_turrets.slot.flex"), 186, 23, TurretUiTheme.ACCENT_GOLD, false);
    }

    private void extractHoverTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (!this.menu.getCarried().isEmpty()) {
            return;
        }
        // Empty module slot hints
        SlotWidget hovered = this.getHoveredSlot();
        if (hovered != null && hovered.slot() != null && !hovered.slot().hasItem()
                && hovered.slot().index < BaseTurretEntity.INVENTORY_SIZE) {
            String key = switch (hovered.slot().index) {
                case BaseTurretEntity.SLOT_COUNTER -> "tooltip.silence_turrets.slot_hint.counter";
                case BaseTurretEntity.SLOT_ARMOR_OR_MODULE -> "tooltip.silence_turrets.slot_hint.flex";
                default -> "tooltip.silence_turrets.slot_hint.chip";
            };
            graphics.setTooltipForNextFrame(this.font,
                    List.of(Component.translatable(key).withStyle(ChatFormatting.AQUA)),
                    Optional.empty(), mouseX, mouseY);
            return;
        }
        // Button contextual tooltips
        if (disassembleButton != null && disassembleButton.isHovered()) {
            graphics.setTooltipForNextFrame(this.font, List.of(
                    Component.translatable("tooltip.silence_turrets.btn.disassemble.1").withStyle(ChatFormatting.GOLD),
                    Component.translatable("tooltip.silence_turrets.btn.disassemble.2").withStyle(ChatFormatting.GRAY)
            ), Optional.empty(), mouseX, mouseY);
            return;
        }
        if (rangePinButton != null && rangePinButton.isHovered()) {
            graphics.setTooltipForNextFrame(this.font, List.of(
                    Component.translatable(isRangePinned()
                            ? "tooltip.silence_turrets.btn.range_unpin"
                            : "tooltip.silence_turrets.btn.range_pin").withStyle(ChatFormatting.AQUA)
            ), Optional.empty(), mouseX, mouseY);
            return;
        }
        if (copyButton != null && copyButton.isHovered()) {
            graphics.setTooltipForNextFrame(this.font, List.of(
                    Component.translatable("tooltip.silence_turrets.btn.copy.1").withStyle(ChatFormatting.GOLD),
                    Component.translatable("tooltip.silence_turrets.btn.copy.2").withStyle(ChatFormatting.GRAY)
            ), Optional.empty(), mouseX, mouseY);
            return;
        }
        if (pasteButton != null && pasteButton.isHovered()) {
            TurretConfigPreset preset = ClientTacticalState.copiedPreset();
            List<Component> tip = preset != null
                    ? List.of(
                    Component.translatable("tooltip.silence_turrets.btn.paste.ready").withStyle(ChatFormatting.GREEN),
                    Component.literal("▸ ").append(preset.modeEnum().displayName())
                            .append(" · ").append(preset.priorityEnum().displayName()).withStyle(ChatFormatting.AQUA))
                    : List.of(Component.translatable("tooltip.silence_turrets.btn.paste.empty").withStyle(ChatFormatting.GRAY));
            graphics.setTooltipForNextFrame(this.font, tip, Optional.empty(), mouseX, mouseY);
            return;
        }
        // Stat breakdown & buff pill tooltips
        for (HoverZone zone : this.hoverZones) {
            if (zone.contains(mouseX, mouseY)) {
                graphics.setTooltipForNextFrame(this.font, zone.tooltip(), Optional.empty(), mouseX, mouseY);
                return;
            }
        }
    }

    private static Component eaglePhaseLabel(int state) {
        return switch (state) {
            case BaseTurretEntity.EAGLE_STATE_AWAKENING -> Component.translatable("gui.silence_turrets.eagle.phase.awakening");
            case BaseTurretEntity.EAGLE_STATE_LOCKING -> Component.translatable("gui.silence_turrets.eagle.phase.locking");
            case BaseTurretEntity.EAGLE_STATE_FIRING -> Component.translatable("gui.silence_turrets.eagle.phase.firing");
            default -> Component.translatable("gui.silence_turrets.eagle.phase.dormant");
        };
    }
}
