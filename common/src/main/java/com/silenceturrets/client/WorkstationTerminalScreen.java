package com.silenceturrets.client;

import com.silenceturrets.supply.SupplyShop;
import net.minecraft.client.gui.components.Tooltip;
import com.silenceturrets.api.ITurretModule;
import com.silenceturrets.api.TurretFaction;
import com.silenceturrets.client.ui.TacticalButton;
import com.silenceturrets.client.ui.TurretUiPrimitives;
import com.silenceturrets.client.ui.TurretUiTheme;
import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.drone.item.CompanionDroneItem;
import com.silenceturrets.item.TurretPlacerItem;
import com.silenceturrets.item.TurretSubmarinePlacerItem;
import com.silenceturrets.network.OpenTerminalPayload;
import com.silenceturrets.network.WorkstationActionPayload;
import com.silenceturrets.platform.Services;
import com.silenceturrets.progression.ClientTechCache;
import com.silenceturrets.progression.TurretTechSavedData;
import com.silenceturrets.registry.ModContent;
import com.silenceturrets.supply.SupplyShop;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Declarative Unified Tactical Workstation & Global Tech Terminal (324x218).
 * Consolidates Global Tech Tree Dashboard + Synergy Quick-Reference + all 6 Workstations
 * into one cohesive dark-slate interface with real-time inventory/kill validation.
 */
public class WorkstationTerminalScreen extends Screen {
    private static final int PANEL_W = 324;
    private static final int PANEL_H = 218;

    private final BlockPos workstationPos;
    private int activeTab;
    private int leftPos;
    private int topPos;
    private long openedAtMs;

    private record DamagedEntry(int invSlot, ItemStack stack, TurretFaction faction) {
    }

    public WorkstationTerminalScreen(int initialTab, BlockPos workstationPos) {
        super(Component.translatable("gui.silence_turrets.terminal.title"));
        this.activeTab = Mth.clamp(initialTab, OpenTerminalPayload.TAB_TECH, OpenTerminalPayload.TAB_MAINTENANCE);
        this.workstationPos = workstationPos;
    }

    @Override
    protected void init() {
        super.init();
        this.openedAtMs = Util.getMillis();
        this.leftPos = (this.width - PANEL_W) / 2;
        this.topPos = (this.height - PANEL_H) / 2;
        rebuildTabWidgets();
    }

    private boolean supplies;
    private SupplyShop.Page page;
    private long revealStart;
    private boolean showRewards;
    private int tradeQuantity = 1;

    public static void receiveSupply(SupplyShop.Page update) {
        if (Minecraft.getInstance().screen instanceof WorkstationTerminalScreen s
                && s.supplies && s.workstationPos.equals(update.pos())) {
            if (s.page == null || s.page.number() != update.number() || !update.rewards().isEmpty()
                    || update.status().equals("changed")) s.tradeQuantity = 1;
            s.page = update;
            s.revealStart = Util.getMillis();
            s.showRewards = !update.rewards().isEmpty();
            s.rebuildTabWidgets();
        }
    }

    private void request(int action, int index) {
        int quantity = action == SupplyShop.BUY || action == SupplyShop.RECYCLE ? tradeQuantity : 1;
        Services.PLATFORM.sendToServer(new SupplyShop.Request(workstationPos, page == null ? 0 : page.token(), action, index, quantity));
    }

    private static Component supply(String key, Object... args) {
        return Component.translatable("supply.silence_turrets." + key, args);
    }

    private void switchTab(int tab) {
        supplies = false;
        page = null;
        this.activeTab = tab;
        rebuildTabWidgets();
    }

    private void rebuildTabWidgets() {
        this.clearWidgets();
        int x = this.leftPos;
        int y = this.topPos;

        if (ClientOptions.screen != null) {
            addRenderableWidget(new TacticalButton(x+170, y+4, 53, 14,
                    Component.translatable("gui.silence_turrets.preferences"), TurretUiTheme.ACCENT_CYAN, ClientOptions.screen));
        }
        // Top 6-tab navigation bar
        String[] tabKeys = {
                "gui.silence_turrets.terminal.tab.tech",
                "gui.silence_turrets.terminal.tab.core",
                "gui.silence_turrets.terminal.tab.research",
                "gui.silence_turrets.terminal.tab.lab",
                "gui.silence_turrets.terminal.tab.shop",
                "gui.silence_turrets.terminal.tab.maint"
        };
        int tabW = 50;
        for (int i = 0; i < tabKeys.length; i++) {
            final int tabIdx = i;
            this.addRenderableWidget(new TacticalButton(
                    x + 8 + i * (tabW + 2), y + 22, tabW, 15,
                    Component.translatable(tabKeys[i]),
                    () -> activeTab == tabIdx ? tabAccent(tabIdx) : TurretUiTheme.TEXT_MUTED,
                    () -> false,
                    () -> switchTab(tabIdx)
            ));
        }

        // Content action buttons per active tab
        switch (activeTab) {
            case OpenTerminalPayload.TAB_TECH -> buildTechWidgets(x, y);
            case OpenTerminalPayload.TAB_CORE -> buildCoreWidgets(x, y);
            case OpenTerminalPayload.TAB_RESEARCH -> buildResearchWidgets(x, y);
            case OpenTerminalPayload.TAB_LABORATORY -> buildLabWidgets(x, y);
            case OpenTerminalPayload.TAB_SHOP -> buildShopWidgets(x, y);
            case OpenTerminalPayload.TAB_MAINTENANCE -> buildMaintenanceWidgets(x, y);
            default -> {
            }
        }
    }

    private void buildTechWidgets(int x, int y) {
        TurretTechSavedData tech = ClientTechCache.snapshot();
        this.addRenderableWidget(new TacticalButton(
                x + 198, y + 186, 112, 16,
                Component.translatable(tech.lootSiphonUnlocked()
                        ? "gui.silence_turrets.terminal.btn.siphon_on"
                        : "gui.silence_turrets.terminal.btn.siphon_unlock"),
                () -> ClientTechCache.snapshot().lootSiphonUnlocked()
                        ? TurretUiTheme.ACCENT_GREEN
                        : (canUnlockSiphon() ? TurretUiTheme.ACCENT_CYAN : TurretUiTheme.TEXT_MUTED),
                () -> false,
                () -> {
                    sendWorkstationAction(WorkstationActionPayload.CAT_RESEARCH, 5);
                    rebuildTabWidgets();
                }
        ));
    }

    private void buildCoreWidgets(int x, int y) {
        List<WorkstationActionPayload.CoreRule> rules = WorkstationActionPayload.coreRules();
        for (int i = 0; i < rules.size(); i++) {
            final int idx = i;
            int col = i % 2;
            int row = i / 2;
            int cx = x + 10 + col * 154;
            int cy = y + 46 + row * 41;
            this.addRenderableWidget(new TacticalButton(
                    cx + 106, cy + 16, 40, 15,
                    Component.translatable("gui.silence_turrets.terminal.btn.upgrade"),
                    () -> canCraftCore(rules.get(idx)) ? TurretUiTheme.ACCENT_GREEN : TurretUiTheme.TEXT_MUTED,
                    () -> false,
                    () -> sendWorkstationAction(WorkstationActionPayload.CAT_CORE_UPGRADE, idx)
            ));
        }
    }

    private void buildResearchWidgets(int x, int y) {
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            int col = i % 2;
            int row = i / 2;
            int cx = x + 10 + col * 154;
            int cy = y + 46 + row * 56;
            this.addRenderableWidget(new TacticalButton(
                    cx + 98, cy + 30, 48, 15,
                    Component.translatable("gui.silence_turrets.terminal.btn.research"),
                    () -> canResearch(idx) ? TurretUiTheme.ACCENT_CYAN : TurretUiTheme.TEXT_MUTED,
                    () -> false,
                    () -> sendWorkstationAction(WorkstationActionPayload.CAT_RESEARCH, idx)
            ));
        }
        // Salvage chip button at bottom
        this.addRenderableWidget(new TacticalButton(
                x + 216, y + 174, 94, 18,
                Component.translatable("gui.silence_turrets.terminal.btn.salvage"),
                () -> hasAnyChip() ? TurretUiTheme.ACCENT_GOLD : TurretUiTheme.TEXT_MUTED,
                () -> false,
                () -> sendWorkstationAction(WorkstationActionPayload.CAT_RESEARCH, 4)
        ));
    }

    private void buildLabWidgets(int x, int y) {
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            int cy = y + 46 + i * 40;
            this.addRenderableWidget(new TacticalButton(
                    x + 242, cy + 10, 66, 16,
                    Component.translatable("gui.silence_turrets.terminal.btn.synthesize"),
                    () -> canSynthesize(idx) ? TurretUiTheme.ACCENT_VIOLET : TurretUiTheme.TEXT_MUTED,
                    () -> false,
                    () -> sendWorkstationAction(WorkstationActionPayload.CAT_LABORATORY, idx)
            ));
        }
    }

    private void buildShopWidgets(int x, int y) {
        if (supplies) {
            buildSupplyWidgets(x, y);
            return;
        }
        addRenderableWidget(new TacticalButton(x + 72, y + 204, 180, 13, supply("open"), TurretUiTheme.ACCENT_GOLD, () -> {
            supplies = true;
            page = null;
            rebuildTabWidgets();
            request(SupplyShop.OPEN, 0);
        }));
        // 3 coin exchanges (top)
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            int cx = x + 10 + i * 102;
            this.addRenderableWidget(new TacticalButton(
                    cx + 12, y + 86, 74, 15,
                    Component.translatable("gui.silence_turrets.terminal.btn.exchange"),
                    () -> canShop(idx) ? TurretUiTheme.ACCENT_GOLD : TurretUiTheme.TEXT_MUTED,
                    () -> false,
                    () -> sendWorkstationAction(WorkstationActionPayload.CAT_SHOP, idx)
            ));
        }
        // Vending Roll (bottom-left) & Variety Store (bottom-right)
        this.addRenderableWidget(new TacticalButton(
                x + 18, y + 176, 134, 18,
                Component.translatable("gui.silence_turrets.terminal.btn.roll_chip"),
                () -> canShop(3) ? TurretUiTheme.ACCENT_CYAN : TurretUiTheme.TEXT_MUTED,
                () -> false,
                () -> sendWorkstationAction(WorkstationActionPayload.CAT_SHOP, 3)
        ));
        this.addRenderableWidget(new TacticalButton(
                x + 172, y + 176, 134, 18,
                Component.translatable("gui.silence_turrets.terminal.btn.buy_nether"),
                () -> canShop(4) ? TurretUiTheme.ACCENT_ORANGE : TurretUiTheme.TEXT_MUTED,
                () -> false,
                () -> sendWorkstationAction(WorkstationActionPayload.CAT_SHOP, 4)
        ));
    }

    private void quantityButton(int x, int y, String label, int quantity) {
        int value = net.minecraft.util.Mth.clamp(quantity, 1, SupplyShop.MAX_BATCH);
        addRenderableWidget(new TacticalButton(x, y, 29, 15, Component.literal(label), TurretUiTheme.ACCENT_CYAN, () -> {
            tradeQuantity = value;
            rebuildTabWidgets();
        })).active = value != tradeQuantity;
    }

    private void buildSupplyWidgets(int x, int y) {
        int gold = TurretUiTheme.ACCENT_GOLD;
        int cyan = TurretUiTheme.ACCENT_CYAN;
        addRenderableWidget(new TacticalButton(x+9, y+44, 47, 15, supply("back"), cyan,
                () -> switchTab(OpenTerminalPayload.TAB_SHOP)));
        if (page == null || page.pool().isEmpty()) return;
        var pool = page.pool().get();
        addRenderableWidget(new TacticalButton(x+61, y+44, 18, 15, Component.literal("<"), gold, () -> request(SupplyShop.PREV, 0)));
        addRenderableWidget(new TacticalButton(x+296, y+44, 18, 15, Component.literal(">"), gold, () -> request(SupplyShop.NEXT, 0)));
        for (int i = 0; i < pool.entries().size(); i++) {
            int row = i;
            var entry = pool.entries().get(i);
            if (entry.buy() > 0) {
                int total = entry.buy() * tradeQuantity;
                addRenderableWidget(new TacticalButton(x+188, y+63+i*17, 63, 15,
                        supply("buy", total), gold, () -> request(SupplyShop.BUY, row)))
                        .setTooltip(Tooltip.create(supply("buy_preview", entry.stack().getHoverName(),
                                entry.count(), tradeQuantity, entry.count()*tradeQuantity, total)));
            }
            if (entry.recycle() > 0) {
                int total = entry.recycle() * tradeQuantity;
                addRenderableWidget(new TacticalButton(x+253, y+63+i*17, 61, 15,
                        supply("sell", total), cyan, () -> request(SupplyShop.RECYCLE, row)))
                        .setTooltip(Tooltip.create(supply("sell_preview", entry.stack().getHoverName(), tradeQuantity, total)));
            }
        }
        addRenderableWidget(new TacticalButton(x+9, y+197, 94, 16, supply("one", pool.price()), gold,
                () -> request(SupplyShop.SINGLE, 0)));
        addRenderableWidget(new TacticalButton(x+106, y+197, 102, 16, supply("ten", pool.price()*10), gold,
                () -> request(SupplyShop.TEN, 0)));
        if (showRewards) {
            addRenderableWidget(new TacticalButton(x+212, y+197, 48, 16, supply("skip"), cyan, () -> revealStart = 0));
            addRenderableWidget(new TacticalButton(x+263, y+197, 51, 16, supply("trade"), gold, () -> {
                showRewards = false;
                rebuildTabWidgets();
            }));
        } else {
            int top = y + 180;
            quantityButton(x+68, top, "-10", tradeQuantity-10);
            quantityButton(x+99, top, "-1", tradeQuantity-1);
            quantityButton(x+130, top, "+1", tradeQuantity+1);
            quantityButton(x+161, top, "+10", tradeQuantity+10);
            int left = x + 192;
            for (int value : new int[] {1, 8, 16, SupplyShop.MAX_BATCH}) {
                quantityButton(left, top, "×" + value, value);
                left += 31;
            }
        }
    }

    private void buildMaintenanceWidgets(int x, int y) {
        List<DamagedEntry> damaged = scanDamagedPlacers();
        this.addRenderableWidget(new TacticalButton(
                x + 224, y + 44, 88, 16,
                Component.translatable("gui.silence_turrets.terminal.btn.repair_all"),
                () -> !damaged.isEmpty() ? TurretUiTheme.ACCENT_GREEN : TurretUiTheme.TEXT_MUTED,
                () -> false,
                () -> {
                    sendWorkstationAction(WorkstationActionPayload.CAT_MAINTENANCE, -1);
                    rebuildTabWidgets();
                }
        ));
        int show = Math.min(3, damaged.size());
        for (int i = 0; i < show; i++) {
            DamagedEntry e = damaged.get(i);
            int cy = y + 66 + i * 34;
            this.addRenderableWidget(new TacticalButton(
                    x + 246, cy + 7, 62, 16,
                    Component.translatable("gui.silence_turrets.terminal.btn.repair"),
                    () -> hasRepairIngot(e) ? TurretUiTheme.ACCENT_GREEN : TurretUiTheme.TEXT_MUTED,
                    () -> false,
                    () -> {
                        sendWorkstationAction(WorkstationActionPayload.CAT_MAINTENANCE, e.invSlot());
                        rebuildTabWidgets();
                    }
            ));
        }
        // Bottom Logistics Hub action bar (32-block turret loot harvest + vault drain)
        this.addRenderableWidget(new TacticalButton(
                x + 12, y + 184, 146, 18,
                Component.translatable("gui.silence_turrets.terminal.btn.harvest_turrets"),
                () -> TurretUiTheme.ACCENT_CYAN,
                () -> false,
                () -> sendWorkstationAction(WorkstationActionPayload.CAT_LOGISTICS, 0)
        ));
        this.addRenderableWidget(new TacticalButton(
                x + 166, y + 184, 146, 18,
                Component.translatable("gui.silence_turrets.terminal.btn.drain_vault"),
                () -> TurretUiTheme.ACCENT_GOLD,
                () -> false,
                () -> sendWorkstationAction(WorkstationActionPayload.CAT_LOGISTICS, 1)
        ));
    }

    private void sendWorkstationAction(int cat, int index) {
        Services.PLATFORM.sendWorkstationAction(new WorkstationActionPayload(this.workstationPos, cat, index));
    }

    private int tabAccent(int tab) {
        return switch (tab) {
            case OpenTerminalPayload.TAB_TECH -> TurretUiTheme.ACCENT_CYAN;
            case OpenTerminalPayload.TAB_CORE -> TurretUiTheme.ACCENT_GREEN;
            case OpenTerminalPayload.TAB_RESEARCH -> TurretUiTheme.ACCENT_CYAN;
            case OpenTerminalPayload.TAB_LABORATORY -> TurretUiTheme.ACCENT_VIOLET;
            case OpenTerminalPayload.TAB_SHOP -> TurretUiTheme.ACCENT_GOLD;
            default -> TurretUiTheme.ACCENT_ORANGE;
        };
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        int x = this.leftPos;
        int y = this.topPos;
        int accent = tabAccent(activeTab);
        float alpha = TurretConfig.enableGuiAnimations()
                ? 0.25F + 0.75F * TurretUiTheme.easeOutCubic((Util.getMillis() - openedAtMs) / 160.0F)
                : 1.0F;

        TurretUiPrimitives.drawPanel(graphics, x, y, PANEL_W, PANEL_H, accent, alpha);
        TurretUiPrimitives.drawDivider(graphics, x + 8, y + 19, PANEL_W - 16);
        TurretUiPrimitives.drawDivider(graphics, x + 8, y + 40, PANEL_W - 16);

        // Header title & global kill count pill
        graphics.drawString(this.font, this.title, x + 10, y + 7, TurretUiTheme.TEXT_PRIMARY, false);
        TurretTechSavedData tech = ClientTechCache.snapshot();
        Component killPill = Component.translatable("gui.silence_turrets.terminal.kills", tech.killCount());
        if (ClientOptions.screen != null && font.width(killPill) > 82) killPill = Component.literal(Long.toString(tech.killCount()));
        int kw = this.font.width(killPill) + 8;
        TurretUiPrimitives.drawBadge(graphics, this.font, x + PANEL_W - kw - 8, y + 5, killPill, TurretUiTheme.ACCENT_GOLD, false);

        // Render tab contents
        switch (activeTab) {
            case OpenTerminalPayload.TAB_TECH -> renderTechTab(graphics, x, y, tech);
            case OpenTerminalPayload.TAB_CORE -> renderCoreTab(graphics, x, y, tech);
            case OpenTerminalPayload.TAB_RESEARCH -> renderResearchTab(graphics, x, y, tech);
            case OpenTerminalPayload.TAB_LABORATORY -> renderLabTab(graphics, x, y);
            case OpenTerminalPayload.TAB_SHOP -> renderShopTab(graphics, x, y);
            case OpenTerminalPayload.TAB_MAINTENANCE -> renderMaintenanceTab(graphics, x, y);
            default -> {
            }
        }
            super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void renderTechTab(GuiGraphics g, int x, int y, TurretTechSavedData tech) {
        // Left card: 5 Global Tech Meters (20 segments each)
        TurretUiPrimitives.drawInsetCard(g, x + 10, y + 46, 178, 162, TurretUiTheme.BORDER_SUBTLE);
        g.drawString(this.font, Component.translatable("gui.silence_turrets.terminal.tech.header"), x + 16, y + 52, TurretUiTheme.ACCENT_CYAN, false);

        drawTechRow(g, x + 16, y + 68, "gui.silence_turrets.terminal.tech.dmg",
                "+" + tech.damageBonusPercent() + "% / +" + TurretConfig.maxTechDamageBonusPercent() + "%",
                tech.damageBonusPercent() / (float) Math.max(1, TurretConfig.maxTechDamageBonusPercent()),
                TurretUiTheme.ACCENT_ORANGE);
        drawTechRow(g, x + 16, y + 95, "gui.silence_turrets.terminal.tech.spd",
                "+" + tech.speedBonusPercent() + "% / +" + TurretConfig.maxTechSpeedBonusPercent() + "%",
                tech.speedBonusPercent() / (float) Math.max(1, TurretConfig.maxTechSpeedBonusPercent()),
                TurretUiTheme.ACCENT_CYAN);
        drawTechRow(g, x + 16, y + 122, "gui.silence_turrets.terminal.tech.hp",
                String.format("+%.0f / +%.0f", tech.healthBonus(), TurretConfig.maxTechHealthLevels() * 4.0),
                tech.healthLevels() / (float) Math.max(1, TurretConfig.maxTechHealthLevels()),
                TurretUiTheme.ACCENT_GREEN);
        drawTechRow(g, x + 16, y + 149, "gui.silence_turrets.terminal.tech.heal",
                String.format("%.2f / %.2f/s", tech.healPerSecond(), TurretConfig.maxTechHealHundredths() / 100.0),
                tech.healHundredths() / (float) Math.max(1, TurretConfig.maxTechHealHundredths()),
                TurretUiTheme.ACCENT_GOLD);
        drawTechRow(g, x + 16, y + 176, "gui.silence_turrets.terminal.tech.range",
                "+" + tech.rangeBonus() + "m / +" + TurretConfig.maxTechRangeBonus() + "m",
                tech.rangeBonus() / (float) Math.max(1, TurretConfig.maxTechRangeBonus()),
                TurretUiTheme.ACCENT_VIOLET);

        // Right card: Elemental Reactions & Catalyst Pillars Quick Reference (unbound howto-style)
        TurretUiPrimitives.drawInsetCard(g, x + 194, y + 46, 120, 162, TurretUiTheme.BORDER_SUBTLE);
        g.drawString(this.font, Component.translatable("gui.silence_turrets.terminal.guide.header"), x + 200, y + 52, TurretUiTheme.ACCENT_GOLD, false);
        int gy = y + 66;
        String[] guideKeys = {
                "gui.silence_turrets.terminal.guide.r1",
                "gui.silence_turrets.terminal.guide.r2",
                "gui.silence_turrets.terminal.guide.r3",
                "gui.silence_turrets.terminal.guide.r4",
                "gui.silence_turrets.terminal.guide.c1",
                "gui.silence_turrets.terminal.guide.c2",
                "gui.silence_turrets.terminal.guide.tip"
        };
        int[] guideCols = {
                TurretUiTheme.ACCENT_ORANGE, TurretUiTheme.ACCENT_CRYO,
                TurretUiTheme.ACCENT_VIOLET, TurretUiTheme.ACCENT_GREEN,
                TurretUiTheme.TEXT_SECONDARY, TurretUiTheme.TEXT_SECONDARY, TurretUiTheme.ACCENT_GOLD
        };
        for (int i = 0; i < guideKeys.length; i++) {
            String txt = this.font.plainSubstrByWidth(Component.translatable(guideKeys[i]).getString(), 110);
            g.drawString(this.font, txt, x + 200, gy + i * 19, guideCols[i], false);
        }
    }

    private void drawTechRow(GuiGraphics g, int x, int y, String key, String value, float ratio, int color) {
        g.drawString(this.font, Component.translatable(key), x, y, TurretUiTheme.TEXT_PRIMARY, false);
        int vw = this.font.width(value);
        g.drawString(this.font, value, x + 164 - vw, y, color, false);
        TurretUiPrimitives.drawSegmentedGauge(g, x, y + 11, 164, 6, 20, ratio, color, 0x4436425C);
    }

    private void renderCoreTab(GuiGraphics g, int x, int y, TurretTechSavedData tech) {
        List<WorkstationActionPayload.CoreRule> rules = WorkstationActionPayload.coreRules();
        for (int i = 0; i < rules.size(); i++) {
            WorkstationActionPayload.CoreRule r = rules.get(i);
            int col = i % 2;
            int row = i / 2;
            int cx = x + 10 + col * 154;
            int cy = y + 46 + row * 41;
            boolean ok = canCraftCore(r);
            TurretUiPrimitives.drawInsetCard(g, cx, cy, 150, 36,
                    ok ? TurretUiTheme.withAlpha(TurretUiTheme.ACCENT_GREEN, 0.7F) : TurretUiTheme.BORDER_SUBTLE);

            ItemStack inStack = new ItemStack(r.input().get());
            ItemStack outStack = new ItemStack(r.output().get());
            ItemStack matStack = new ItemStack(r.material());
            g.renderItem(inStack, cx + 4, cy + 4);
            g.drawString(this.font, "→", cx + 22, cy + 8, TurretUiTheme.TEXT_MUTED, false);
            g.renderItem(outStack, cx + 30, cy + 4);

            int haveCore = countPlayerItem(r.input().get());
            int haveMat = countPlayerItem(r.material());
            g.drawString(this.font, this.font.plainSubstrByWidth(outStack.getHoverName().getString(), 94),
                    cx + 50, cy + 5, TurretUiTheme.TEXT_PRIMARY, false);

            String costLine = String.format("%s:%d/%d · ⚔%d",
                    this.font.plainSubstrByWidth(matStack.getHoverName().getString(), 28),
                    haveMat, r.materialCount(), r.killsRequired());
            boolean matOk = isCreative() || (haveCore >= 1 && haveMat >= r.materialCount() && tech.killCount() >= r.killsRequired());
            g.drawString(this.font, costLine, cx + 6, cy + 23,
                    matOk ? TurretUiTheme.ACCENT_GREEN : TurretUiTheme.TEXT_SECONDARY, false);
        }
    }

    private void renderResearchTab(GuiGraphics g, int x, int y, TurretTechSavedData tech) {
        Item[] mats = {Items.FLINT, ModContent.PRECISION_COMPONENTS_2.get(), ModContent.SOUL.get(), ModContent.PILE_OF_MATERIALS.get()};
        int[] matCosts = {4, 1, 1, 3};
        int[] killCosts = {8, 8, 10, 8};
        Item[] outputs = {
                ModContent.TECH_DAMAGE_SHARD.get(),
                ModContent.TECH_SPEED_SHARD.get(),
                ModContent.TECH_HEAL_SHARD.get(),
                ModContent.TECH_HEALTH_SHARD.get()
        };
        for (int i = 0; i < 4; i++) {
            int col = i % 2;
            int row = i / 2;
            int cx = x + 10 + col * 154;
            int cy = y + 46 + row * 56;
            boolean ok = canResearch(i);
            TurretUiPrimitives.drawInsetCard(g, cx, cy, 150, 50,
                    ok ? TurretUiTheme.withAlpha(TurretUiTheme.ACCENT_CYAN, 0.7F) : TurretUiTheme.BORDER_SUBTLE);
            ItemStack out = new ItemStack(outputs[i], 4);
            ItemStack mat = new ItemStack(mats[i]);
            g.renderItem(out, cx + 6, cy + 6);
            g.drawString(this.font, this.font.plainSubstrByWidth("4× " + out.getHoverName().getString(), 118),
                    cx + 26, cy + 8, TurretUiTheme.TEXT_PRIMARY, false);
            int have = countPlayerItem(mats[i]);
            g.drawString(this.font, mat.getHoverName().getString() + " " + have + "/" + matCosts[i],
                    cx + 8, cy + 26, have >= matCosts[i] || isCreative() ? TurretUiTheme.ACCENT_GREEN : TurretUiTheme.ACCENT_RED, false);
            g.drawString(this.font, "⚔ " + tech.killCount() + "/" + killCosts[i],
                    cx + 8, cy + 37, tech.killCount() >= killCosts[i] || isCreative() ? TurretUiTheme.ACCENT_GOLD : TurretUiTheme.ACCENT_RED, false);
        }

        // Bottom Salvage bar
        TurretUiPrimitives.drawInsetCard(g, x + 10, y + 162, 304, 42, TurretUiTheme.BORDER_SUBTLE);
        g.renderItem(new ItemStack(ModContent.PRECISION_COMPONENTS_1.get()), x + 18, y + 174);
        g.drawString(this.font, Component.translatable("gui.silence_turrets.terminal.salvage_title"), x + 40, y + 170, TurretUiTheme.ACCENT_GOLD, false);
        g.drawString(this.font, Component.translatable("gui.silence_turrets.terminal.salvage_desc"), x + 40, y + 183, TurretUiTheme.TEXT_SECONDARY, false);
    }

    private void renderLabTab(GuiGraphics g, int x, int y) {
        Item[] base = {
                ModContent.IRON_ARMOR_1.get(),
                ModContent.IRON_ARMOR_1.get(),
                ModContent.DIAMOND_ARMOR_1.get(),
                ModContent.PRECISION_COMPONENTS_1.get()
        };
        Item[] cat = {Items.DIAMOND, Items.SLIME_BALL, Items.NETHERITE_INGOT, Items.HOPPER};
        int[] catNeed = {2, 8, 1, 1};
        Item[] out = {
                ModContent.THORN_ARMOR_1.get(),
                ModContent.SLIME_ARMOR_1.get(),
                ModContent.NETHERITE_ARMOR_1.get(),
                ModContent.SCAVENGER_CHIP.get()
        };

        for (int i = 0; i < 4; i++) {
            int cy = y + 46 + i * 40;
            boolean ok = canSynthesize(i);
            TurretUiPrimitives.drawInsetCard(g, x + 10, cy, 304, 36,
                    ok ? TurretUiTheme.withAlpha(TurretUiTheme.ACCENT_VIOLET, 0.75F) : TurretUiTheme.BORDER_SUBTLE);
            g.renderItem(new ItemStack(base[i]), x + 18, cy + 10);
            g.drawString(this.font, "+", x + 38, cy + 14, TurretUiTheme.TEXT_MUTED, false);
            g.renderItem(new ItemStack(cat[i], catNeed[i]), x + 48, cy + 10);
            g.drawString(this.font, "→", x + 68, cy + 14, TurretUiTheme.ACCENT_VIOLET, false);
            ItemStack res = new ItemStack(out[i]);
            g.renderItem(res, x + 80, cy + 10);

            g.drawString(this.font, res.getHoverName(), x + 104, cy + 7, TurretUiTheme.TEXT_PRIMARY, false);
            int hBase = countPlayerItem(base[i]);
            int hCat = countPlayerItem(cat[i]);
            String req = String.format("%s %d/1  ·  %s %d/%d",
                    new ItemStack(base[i]).getHoverName().getString(), hBase,
                    new ItemStack(cat[i]).getHoverName().getString(), hCat, catNeed[i]);
            g.drawString(this.font, this.font.plainSubstrByWidth(req, 134), x + 104, cy + 20,
                    ok ? TurretUiTheme.ACCENT_GREEN : TurretUiTheme.TEXT_SECONDARY, false);
        }
    }

    private void renderSupply(GuiGraphics g, int x, int y) {
        int white = TurretUiTheme.TEXT_PRIMARY;
        int gold = TurretUiTheme.ACCENT_GOLD;
        int cyan = TurretUiTheme.ACCENT_CYAN;
        if (page == null || page.pool().isEmpty()) {
            g.drawString(font, supply(page == null ? "loading" : "empty"), x+85, y+48, white, false);
            return;
        }
        var pool = page.pool().get();
        String name = page.number() + "/" + page.pages() + "  " + Component.translatable(pool.title()).getString();
        g.drawString(font, font.plainSubstrByWidth(name, 136), x+85, y+48, gold, false);
        g.drawString(font, supply("coins", countPlayerItem(ModContent.COIN.get())), x+223, y+48, white, false);
        boolean forced = page.misses() >= pool.pity()-1;
        for (int i=0; i<pool.entries().size(); i++) {
            var entry = pool.entries().get(i);
            var stack = entry.stack();
            int yy = y+62+i*17;
            int color = entry.rarity()==2 ? gold : entry.rarity()==1 ? cyan : white;
            int weight = forced && entry.rarity()!=2 ? 0 : entry.weight();
            String odds = entry.weight()==0 ? "—" : String.format(java.util.Locale.ROOT, "%.2f%%", 100.0*weight/pool.total(forced));
            g.renderItem(stack, x+10, yy);
            g.drawString(font, font.plainSubstrByWidth(stack.getHoverName().getString(), 87), x+29, yy+4, color, false);
            g.drawString(font, "×"+entry.count(), x+117, yy+4, color, false);
            g.drawString(font, odds, x+185-font.width(odds), yy+4, color, false);
        }
        TurretUiPrimitives.drawDivider(g, x+9, y+165, PANEL_W-18);
        g.drawString(font, supply("pity", pool.pity()-page.misses()), x+10, y+169, gold, false);
        if (!page.status().isEmpty()) g.drawString(font, supply(page.status()), x+158, y+169, cyan, false);
        if (!showRewards) {
            g.drawString(font, supply("quantity", tradeQuantity), x+10, y+183, cyan, false);
            g.drawString(font, supply("hint"), x+214, y+201, TurretUiTheme.TEXT_SECONDARY, false);
        } else {
            long shown = !TurretConfig.enableGuiAnimations() || revealStart == 0 ? 10 : 1+(Util.getMillis()-revealStart)/120;
            for (int i=0; i<Math.min(shown, page.rewards().size()); i++) {
                var e = pool.entries().get(page.rewards().get(i));
                int left = x+10+30*i;
                g.renderItem(e.stack(), left, y+179);
                if (e.count()>1) g.drawString(font, "×"+e.count(), left+16, y+184, white, false);
                if (e.rarity()==2) g.fill(left, y+195, left+16, y+196, gold);
            }
        }
    }

    private void renderShopTab(GuiGraphics g, int x, int y) {
        if (supplies) {
            renderSupply(g, x, y);
            return;
        }
        Item[] icons = {Items.DIAMOND, Items.GOLD_INGOT, ModContent.POWER_CHIP_1.get()};
        String[] labels = {
                "gui.silence_turrets.terminal.shop.diamond",
                "gui.silence_turrets.terminal.shop.gold",
                "gui.silence_turrets.terminal.shop.chip"
        };
        for (int i = 0; i < 3; i++) {
            int cx = x + 10 + i * 102;
            TurretUiPrimitives.drawInsetCard(g, cx, y + 48, 98, 58,
                    canShop(i) ? TurretUiTheme.withAlpha(TurretUiTheme.ACCENT_GOLD, 0.7F) : TurretUiTheme.BORDER_SUBTLE);
            g.renderItem(new ItemStack(icons[i]), cx + 10, y + 56);
            g.drawString(this.font, "→", cx + 30, y + 60, TurretUiTheme.TEXT_MUTED, false);
            g.renderItem(new ItemStack(ModContent.COIN.get()), cx + 40, y + 56);
            g.drawString(this.font, Component.translatable(labels[i]), cx + 8, y + 74, TurretUiTheme.TEXT_PRIMARY, false);
        }

        // Bottom two gacha/specialty cards
        int coins = countPlayerItem(ModContent.COIN.get());
        TurretUiPrimitives.drawInsetCard(g, x + 10, y + 114, 150, 90,
                canShop(3) ? TurretUiTheme.withAlpha(TurretUiTheme.ACCENT_CYAN, 0.75F) : TurretUiTheme.BORDER_SUBTLE);
        g.renderItem(new ItemStack(ModContent.COIN.get(), 4), x + 18, y + 122);
        g.drawString(this.font, Component.translatable("gui.silence_turrets.terminal.shop.vending_title"), x + 40, y + 123, TurretUiTheme.ACCENT_CYAN, false);
        g.drawString(this.font, Component.translatable("gui.silence_turrets.terminal.shop.vending_desc"), x + 18, y + 144, TurretUiTheme.TEXT_SECONDARY, false);
        g.drawString(this.font, Component.translatable("gui.silence_turrets.terminal.have_count", coins, 4),
                x + 18, y + 158, coins >= 4 || isCreative() ? TurretUiTheme.ACCENT_GREEN : TurretUiTheme.ACCENT_RED, false);

        int sauce = countPlayerItem(ModContent.NETHER_WART_SAUCE.get());
        TurretUiPrimitives.drawInsetCard(g, x + 164, y + 114, 150, 90,
                canShop(4) ? TurretUiTheme.withAlpha(TurretUiTheme.ACCENT_ORANGE, 0.75F) : TurretUiTheme.BORDER_SUBTLE);
        g.renderItem(new ItemStack(ModContent.NETHER_WART_SAUCE.get(), 4), x + 172, y + 122);
        g.drawString(this.font, Component.translatable("gui.silence_turrets.terminal.shop.variety_title"), x + 194, y + 123, TurretUiTheme.ACCENT_ORANGE, false);
        g.drawString(this.font, Component.translatable("gui.silence_turrets.terminal.shop.variety_desc"), x + 172, y + 144, TurretUiTheme.TEXT_SECONDARY, false);
        g.drawString(this.font, Component.translatable("gui.silence_turrets.terminal.have_count", sauce, 4),
                x + 172, y + 158, sauce >= 4 || isCreative() ? TurretUiTheme.ACCENT_GREEN : TurretUiTheme.ACCENT_RED, false);
    }

    private void renderMaintenanceTab(GuiGraphics g, int x, int y) {
        List<DamagedEntry> damaged = scanDamagedPlacers();
        g.drawString(this.font, Component.translatable("gui.silence_turrets.terminal.maint.header", damaged.size()),
                x + 12, y + 48, TurretUiTheme.ACCENT_ORANGE, false);

        if (damaged.isEmpty()) {
            TurretUiPrimitives.drawInsetCard(g, x + 10, y + 66, 304, 110, TurretUiTheme.BORDER_SUBTLE);
            Component empty = Component.translatable("gui.silence_turrets.terminal.maint.empty");
            int ew = this.font.width(empty);
            g.drawString(this.font, empty, x + (PANEL_W - ew) / 2, y + 116, TurretUiTheme.TEXT_SECONDARY, false);
            return;
        }
        int show = Math.min(3, damaged.size());
        for (int i = 0; i < show; i++) {
            DamagedEntry e = damaged.get(i);
            int cy = y + 66 + i * 34;
            int accent = TurretUiTheme.factionAccent(e.faction(), false);
            TurretUiPrimitives.drawInsetCard(g, x + 10, cy, 304, 30, TurretUiTheme.BORDER_SUBTLE);
            g.renderItem(e.stack(), x + 16, cy + 7);
            g.drawString(this.font, this.font.plainSubstrByWidth(e.stack().getHoverName().getString(), 120),
                    x + 36, cy + 5, TurretUiTheme.TEXT_PRIMARY, false);
            float ratio = 1.0F - (e.stack().getDamageValue() / (float) Math.max(1, e.stack().getMaxDamage()));
            TurretUiPrimitives.drawSegmentedGauge(g, x + 36, cy + 18, 110, 5, 18, ratio, TurretUiTheme.healthColor(ratio), 0x4436425C);
            Item ingot = repairMaterial(e);
            int have = countPlayerItem(ingot);
            g.renderItem(new ItemStack(ingot), x + 160, cy + 7);
            g.drawString(this.font, "×" + have, x + 178, cy + 11,
                    have > 0 || isCreative() ? accent : TurretUiTheme.ACCENT_RED, false);
        }
    }

    private List<DamagedEntry> scanDamagedPlacers() {
        List<DamagedEntry> list = new ArrayList<>();
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return list;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (!s.isDamaged()) {
                continue;
            }
            if (s.getItem() instanceof TurretPlacerItem p) {
                list.add(new DamagedEntry(i, s, p.getDefinition().faction()));
            } else if (s.getItem() instanceof TurretSubmarinePlacerItem || s.getItem() instanceof CompanionDroneItem) {
                list.add(new DamagedEntry(i, s, TurretFaction.DRIVING));
            }
        }
        return list;
    }

    private boolean isCreative() {
        Player p = Minecraft.getInstance().player;
        return p != null && p.getAbilities().instabuild;
    }

    private int countPlayerItem(Item item) {
        Player p = Minecraft.getInstance().player;
        if (p == null) return 0;
        int total = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(item)) total += s.getCount();
        }
        return total;
    }

    private boolean hasAnyChip() {
        if (isCreative()) return true;
        Player p = Minecraft.getInstance().player;
        if (p == null) return false;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.getItem() instanceof ITurretModule m && m.slotKind() == ITurretModule.SlotKind.CHIP) {
                return true;
            }
        }
        return false;
    }

    private boolean canCraftCore(WorkstationActionPayload.CoreRule r) {
        if (isCreative()) return true;
        return countPlayerItem(r.input().get()) >= 1
                && countPlayerItem(r.material()) >= r.materialCount()
                && ClientTechCache.snapshot().killCount() >= r.killsRequired();
    }

    private boolean canResearch(int idx) {
        if (isCreative()) return true;
        TurretTechSavedData tech = ClientTechCache.snapshot();
        return switch (idx) {
            case 0 -> countPlayerItem(Items.FLINT) >= 4 && tech.killCount() >= 8;
            case 1 -> countPlayerItem(ModContent.PRECISION_COMPONENTS_2.get()) >= 1 && tech.killCount() >= 8;
            case 2 -> countPlayerItem(ModContent.SOUL.get()) >= 1 && tech.killCount() >= 10;
            case 3 -> countPlayerItem(ModContent.PILE_OF_MATERIALS.get()) >= 3 && tech.killCount() >= 8;
            default -> false;
        };
    }

    private boolean canUnlockSiphon() {
        TurretTechSavedData tech = ClientTechCache.snapshot();
        if (tech.lootSiphonUnlocked()) return false;
        if (isCreative()) return true;
        return tech.killCount() >= 40
                && countPlayerItem(Items.ENDER_PEARL) >= 1
                && countPlayerItem(Items.HOPPER) >= 1;
    }

    private boolean canSynthesize(int idx) {
        if (isCreative()) return true;
        return switch (idx) {
            case 0 -> countPlayerItem(ModContent.IRON_ARMOR_1.get()) >= 1 && countPlayerItem(Items.DIAMOND) >= 2;
            case 1 -> countPlayerItem(ModContent.IRON_ARMOR_1.get()) >= 1 && countPlayerItem(Items.SLIME_BALL) >= 8;
            case 2 -> countPlayerItem(ModContent.DIAMOND_ARMOR_1.get()) >= 1 && countPlayerItem(Items.NETHERITE_INGOT) >= 1;
            case 3 -> countPlayerItem(ModContent.PRECISION_COMPONENTS_1.get()) >= 1 && countPlayerItem(Items.HOPPER) >= 1;
            default -> false;
        };
    }

    private boolean canShop(int idx) {
        if (isCreative()) return true;
        return switch (idx) {
            case 0 -> countPlayerItem(Items.DIAMOND) >= 1;
            case 1 -> countPlayerItem(Items.GOLD_INGOT) >= 1;
            case 2 -> hasAnyChip();
            case 3 -> countPlayerItem(ModContent.COIN.get()) >= 4;
            case 4 -> countPlayerItem(ModContent.NETHER_WART_SAUCE.get()) >= 4;
            default -> false;
        };
    }

    private Item repairMaterial(DamagedEntry entry) {
        if (entry.stack().getItem() instanceof CompanionDroneItem && countPlayerItem(ModContent.REPAIR_SUPPLIES.get()) > 0)
            return ModContent.REPAIR_SUPPLIES.get();
        return entry.faction().repairIngot();
    }

    private boolean hasRepairIngot(DamagedEntry entry) {
        return isCreative() || countPlayerItem(repairMaterial(entry)) >= 1;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
