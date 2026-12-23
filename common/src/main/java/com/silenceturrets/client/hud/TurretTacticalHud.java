package com.silenceturrets.client.hud;

import com.silenceturrets.api.TurretStatsSnapshot;
import com.silenceturrets.block.ArmoryLogisticsBlock;
import com.silenceturrets.block.CatalystFieldManager;
import com.silenceturrets.block.DefenseRaidBeaconBlock;
import com.silenceturrets.block.ProjectileCatalystBlock;
import com.silenceturrets.block.TacticalTerminalBlock;
import com.silenceturrets.block.TeslaTowerBlock;
import com.silenceturrets.client.drone.ClientDronePilotManager;
import com.silenceturrets.client.ui.TurretUiPrimitives;
import com.silenceturrets.client.ui.TurretUiTheme;
import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.drone.DroneDefinition;
import com.silenceturrets.drone.DroneLoadoutData;
import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.turret.data.TurretDefinition;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Lightweight crosshair tactical HUD overlay (shared 1:1 by NeoForge and Fabric).
 * Displays a compact dark-slate tactical identification card when aiming at any turret
 * (including live HP, DPS/Range, mode/priority, 4 real miniature module icons, and active buff pills),
 * or a slim tactical readout when aiming at workstations or elemental catalyst pillars.
 */
public final class TurretTacticalHud {
    private static int lastEntityId = -1;
    private static long lastAimedMs = 0L;
    private static long firstAimedMs = 0L;

    private TurretTacticalHud() {
    }

    public static void render(GuiGraphics graphics, float partialTick) {
        if (!TurretConfig.enableTacticalHud()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null) {
            return;
        }
        if (ClientDronePilotManager.isPiloting()) {
            DroneFpvHud.render(graphics, partialTick);
            return;
        }

        HitResult hit = mc.hitResult;
        long now = Util.getMillis();

        // 1. Turret entity crosshair readout
        BaseTurretEntity target = null;
        if (hit instanceof EntityHitResult ehr && ehr.getEntity() instanceof BaseTurretEntity turret && turret.isAlive()) {
            target = turret;
            if (turret.getId() != lastEntityId) {
                lastEntityId = turret.getId();
                firstAimedMs = now;
            }
            lastAimedMs = now;
        } else if (lastEntityId >= 0 && (now - lastAimedMs) < 160L) {
            Entity cached = mc.level.getEntity(lastEntityId);
            if (cached instanceof BaseTurretEntity turret && turret.isAlive()) {
                target = turret;
            }
        }

        if (target != null) {
            float alpha = 1.0F;
            if (TurretConfig.enableGuiAnimations()) {
                if (now - lastAimedMs > 16L) {
                    alpha = 1.0F - Mth.clamp((now - lastAimedMs) / 160.0F, 0.0F, 1.0F);
                } else {
                    alpha = TurretUiTheme.easeOutCubic(Mth.clamp((now - firstAimedMs) / 140.0F, 0.0F, 1.0F));
                }
            }
            if (alpha > 0.04F) {
                renderTurretCard(graphics, mc, target, alpha);
            }
            return;
        }

        // 1b. Companion Drone entity crosshair readout
        if (hit instanceof EntityHitResult ehr && ehr.getEntity() instanceof CompanionDroneEntity drone && drone.isAlive()) {
            renderDroneCard(graphics, mc, drone);
            return;
        }

        // 2. Tactical block crosshair strip (Workstations / Elemental Catalysts / Raid Beacon / Tesla)
        if (hit instanceof BlockHitResult bhr && hit.getType() == HitResult.Type.BLOCK) {
            BlockState state = mc.level.getBlockState(bhr.getBlockPos());
            Block block = state.getBlock();
            renderBlockCardIfRelevant(graphics, mc, bhr.getBlockPos(), state, block);
        }
    }

    private static int topAnchorY(Minecraft mc) {
        boolean bossActive = mc.gui.getBossOverlay().shouldPlayMusic()
                || mc.gui.getBossOverlay().shouldDarkenScreen()
                || mc.gui.getBossOverlay().shouldCreateWorldFog();
        return bossActive ? 34 : 8;
    }

    private static void renderTurretCard(GuiGraphics g, Minecraft mc, BaseTurretEntity turret, float alpha) {
        Font font = mc.font;
        TurretDefinition def = turret.getDefinition();
        TurretStatsSnapshot stats = turret.getStats();
        int accent = def.hostile()
                ? TurretUiTheme.ACCENT_RED
                : TurretUiTheme.factionAccent(def.faction(), turret.isInfernoCryo());

        int w = 220;
        int h = def.hostile() ? 42 : 56;
        int x = (mc.getWindow().getGuiScaledWidth() - w) / 2;
        int y = topAnchorY(mc);

        TurretUiPrimitives.drawPanel(g, x, y, w, h, accent, alpha);

        // Title + Tier bar + Faction tag
        Component name = turret.getDisplayName();
        String clippedName = font.plainSubstrByWidth(name.getString(), 118);
        g.drawString(font, clippedName, x + 7, y + 5, TurretUiTheme.withAlpha(TurretUiTheme.TEXT_PRIMARY, alpha), false);

        TurretUiPrimitives.drawTierBar(g, x + w - 34, y + 7, def.tier(), TurretUiTheme.withAlpha(accent, alpha));
        Component factionTag = def.hostile()
                ? Component.translatable("hud.silence_turrets.hostile")
                : Component.translatable("tooltip.silence_turrets.faction." + def.faction().getSerializedName());
        int ftw = font.width(factionTag);
        g.drawString(font, factionTag, x + w - 38 - ftw, y + 5, TurretUiTheme.withAlpha(accent, alpha), false);

        // Segmented HP bar + live readout
        float hpRatio = turret.getMaxHealth() > 0.0F ? turret.getHealth() / turret.getMaxHealth() : 0.0F;
        int hpColor = TurretUiTheme.withAlpha(TurretUiTheme.healthColor(hpRatio), alpha);
        TurretUiPrimitives.drawSegmentedGauge(g, x + 7, y + 16, 122, 4, 24, hpRatio, hpColor,
                TurretUiTheme.withAlpha(0x36425C, 0.45F * alpha));
        String hpStr = String.format("%.0f/%.0f HP", turret.getHealth(), turret.getMaxHealth());
        g.drawString(font, hpStr, x + 133, y + 14, hpColor, false);

        // Combat summary line (Mode / Priority / DPS / Range)
        String combatLine;
        if (turret.isInfernoTower()) {
            String modeStr = Component.translatable(turret.isInfernoMultiMode()
                    ? "gui.silence_turrets.inferno.multi"
                    : "gui.silence_turrets.inferno.single").getString();
            combatLine = String.format("%s · %d%% · R%.0fm",
                    modeStr, Math.round(turret.getInfernoHeat() * 100.0F), stats.range());
        } else if (def.trainingDummy()) {
            combatLine = Component.translatable("hud.silence_turrets.dummy_hint", turret.getArmorValue()).getString();
        } else {
            combatLine = String.format("%s · %s · %.1f DPS · R%.0fm",
                    turret.getTargetMode().displayName().getString(),
                    turret.getTargetPriority().displayName().getString(),
                    stats.estimatedDps(),
                    stats.range());
        }
        g.drawString(font, font.plainSubstrByWidth(combatLine, w - 14), x + 7, y + 24,
                TurretUiTheme.withAlpha(TurretUiTheme.TEXT_SECONDARY, alpha), false);

        if (def.hostile()) {
            return;
        }

        // Bottom row: 4 miniature real installed item icons (left) + active buff pills / quick hint (right)
        java.util.List<ItemStack> slots = turret.getDisplaySlotItems();
        int sx = x + 7;
        int sy = y + 35;
        for (int i = 0; i < BaseTurretEntity.INVENTORY_SIZE; i++) {
            ItemStack st = i < slots.size() ? slots.get(i) : ItemStack.EMPTY;
            int bx = sx + i * 19;
            g.fill(bx, sy, bx + 17, sy + 17, TurretUiTheme.scaleAlpha(TurretUiTheme.BG_SLOT, alpha));
            TurretUiPrimitives.drawOutline(g, bx, sy, 17, 17,
                    TurretUiTheme.withAlpha(st.isEmpty() ? TurretUiTheme.BORDER_SUBTLE : accent, 0.75F * alpha));
            if (!st.isEmpty()) {
                g.renderItem(st, bx + 1, sy + 1);
            }
        }

        // Right side of bottom row: active buff tags or quick hint
        int pillX = x + 88;
        int pillY = y + 36;
        int maxX = x + w - 6;
        int beforeX = pillX;
        int lootCount = turret.getBufferedLootCount();
        if (lootCount > 0) {
            Component lootLabel = Component.translatable("hud.silence_turrets.loot_badge", lootCount);
            int est = font.width(lootLabel) + 6;
            if (pillX + est <= maxX) {
                pillX += TurretUiPrimitives.drawBadge(g, font, pillX, pillY, lootLabel, TurretUiTheme.ACCENT_GOLD, false) + 2;
            }
        }
        pillX = drawHudPill(g, font, pillX, pillY, maxX, turret.isRedstoneSuppressed(), "gui.silence_turrets.badge.rs", TurretUiTheme.ACCENT_RED);
        pillX = drawHudPill(g, font, pillX, pillY, maxX, turret.hasRadarOverclock(), "gui.silence_turrets.badge.oc", TurretUiTheme.ACCENT_GOLD);
        pillX = drawHudPill(g, font, pillX, pillY, maxX, turret.hasAlchemistBrew(), "gui.silence_turrets.badge.brew", TurretUiTheme.ACCENT_VIOLET);
        pillX = drawHudPill(g, font, pillX, pillY, maxX, turret.hasRadarAura(), "gui.silence_turrets.badge.rad", TurretUiTheme.ACCENT_CYAN);
        pillX = drawHudPill(g, font, pillX, pillY, maxX, turret.hasHighGroundBonus(), "gui.silence_turrets.badge.hi", TurretUiTheme.ACCENT_GREEN);
        pillX = drawHudPill(g, font, pillX, pillY, maxX, turret.isInfernoCryo(), "gui.silence_turrets.badge.cryo", TurretUiTheme.ACCENT_CRYO);

        if (pillX == beforeX) {
            Component hint = Component.translatable("hud.silence_turrets.quick_hint");
            g.drawString(font, font.plainSubstrByWidth(hint.getString(), maxX - pillX),
                    pillX, y + 40, TurretUiTheme.withAlpha(TurretUiTheme.TEXT_MUTED, alpha), false);
        }
    }

    private static void renderDroneCard(GuiGraphics g, Minecraft mc, CompanionDroneEntity drone) {
        Font font = mc.font;
        DroneDefinition def = drone.getDefinition();
        int accent = def.accentRgb();
        int w = 216;
        int h = 54;
        int x = (mc.getWindow().getGuiScaledWidth() - w) / 2;
        int y = topAnchorY(mc);

        TurretUiPrimitives.drawPanel(g, x, y, w, h, accent, 0.96F);

        // Name + Role tag
        String clippedName = font.plainSubstrByWidth(drone.getDisplayName().getString(), 132);
        g.drawString(font, clippedName, x + 7, y + 5, TurretUiTheme.TEXT_PRIMARY, false);
        Component roleTag = Component.translatable(def.role().translationKey());
        int rtw = font.width(roleTag);
        g.drawString(font, roleTag, x + w - 7 - rtw, y + 5, accent, false);

        // HP bar + readout
        float hpRatio = drone.getMaxHealth() > 0.0F ? drone.getHealth() / drone.getMaxHealth() : 0.0F;
        int hpColor = TurretUiTheme.healthColor(hpRatio);
        TurretUiPrimitives.drawSegmentedGauge(g, x + 7, y + 16, 122, 4, 24, hpRatio, hpColor,
                TurretUiTheme.withAlpha(0x36425C, 0.45F));
        String hpStr = String.format("%.0f/%.0f HP", drone.getHealth(), drone.getMaxHealth());
        g.drawString(font, hpStr, x + 133, y + 14, hpColor, false);

        // Tactical Order + Range (+ optional Cargo badge)
        String statusLine = String.format("%s · R%.0fm",
                drone.getOrder().displayName().getString(), def.range());
        g.drawString(font, font.plainSubstrByWidth(statusLine, w - 14), x + 7, y + 24, TurretUiTheme.TEXT_SECONDARY, false);
        int cargoUsed = drone.getSyncedCargoUsed();
        if (cargoUsed > 0) {
            Component cargoBadge = Component.translatable("hud.silence_turrets.drone_cargo_badge",
                    cargoUsed, DroneLoadoutData.MAX_CARGO_SLOTS);
            int cbw = font.width(cargoBadge) + 6;
            TurretUiPrimitives.drawBadge(g, font, x + w - 7 - cbw, y + 22, cargoBadge, TurretUiTheme.ACCENT_GOLD, false);
        }

        // Bottom row: 2 miniature chip slots + quick control hint
        ItemStack[] chips = drone.getDisplayChipItems();
        int sx = x + 7;
        int sy = y + 34;
        for (int i = 0; i < DroneLoadoutData.MAX_CHIPS; i++) {
            int bx = sx + i * 19;
            g.fill(bx, sy, bx + 17, sy + 17, TurretUiTheme.BG_SLOT);
            TurretUiPrimitives.drawOutline(g, bx, sy, 17, 17,
                    chips[i].isEmpty() ? TurretUiTheme.BORDER_SUBTLE : accent);
            if (!chips[i].isEmpty()) {
                g.renderItem(chips[i], bx + 1, sy + 1);
            }
        }
        Component hint = Component.translatable("hud.silence_turrets.drone_hint");
        g.drawString(font, font.plainSubstrByWidth(hint.getString(), w - 56),
                x + 50, y + 39, TurretUiTheme.TEXT_MUTED, false);
    }

    private static int drawHudPill(GuiGraphics g, Font font, int bx, int by, int maxX,
                                   boolean active, String key, int color) {
        if (!active) {
            return bx;
        }
        Component label = Component.translatable(key);
        int est = font.width(label) + 6;
        if (bx + est > maxX) {
            return bx;
        }
        return bx + TurretUiPrimitives.drawBadge(g, font, bx, by, label, color, false) + 2;
    }

    private static void renderBlockCardIfRelevant(GuiGraphics g, Minecraft mc,
                                                  net.minecraft.core.BlockPos pos, BlockState state, Block block) {
        Component subtitle = null;
        int accent = TurretUiTheme.ACCENT_CYAN;

        if (block instanceof TacticalTerminalBlock) {
            subtitle = Component.translatable("hud.silence_turrets.tactical_terminal_hint");
            accent = TurretUiTheme.ACCENT_CYAN;
        } else if (block instanceof ArmoryLogisticsBlock) {
            subtitle = Component.translatable("hud.silence_turrets.armory_logistics_hint");
            accent = TurretUiTheme.ACCENT_GOLD;
        } else if (block instanceof ProjectileCatalystBlock catalyst) {
            java.util.List<net.minecraft.core.BlockPos> partners = mc.level != null
                    ? CatalystFieldManager.getLinkedPartners(mc.level, pos, catalyst.kind())
                    : java.util.Collections.emptyList();
            if (!partners.isEmpty()) {
                subtitle = Component.translatable("hud.silence_turrets.catalyst_curtain", partners.size());
            } else {
                subtitle = Component.translatable("hud.silence_turrets.catalyst_dome",
                        String.format("%.1f", CatalystFieldManager.DOME_RADIUS));
            }
            accent = switch (catalyst.kind()) {
                case BLAZE -> TurretUiTheme.ACCENT_ORANGE;
                case SOUL -> TurretUiTheme.ACCENT_CYAN;
                case VOLT -> TurretUiTheme.ACCENT_VIOLET;
                case FROST -> TurretUiTheme.ACCENT_CRYO;
            };
        } else if (block instanceof DefenseRaidBeaconBlock) {
            subtitle = Component.translatable("hud.silence_turrets.raid_beacon_hint");
            accent = TurretUiTheme.ACCENT_RED;
        } else if (block instanceof TeslaTowerBlock) {
            subtitle = Component.translatable("hud.silence_turrets.tesla_hint");
            accent = TurretUiTheme.ACCENT_VIOLET;
        }

        if (subtitle == null) {
            return;
        }
        Font font = mc.font;
        Component title = block.getName();
        int w = Math.max(150, Math.min(250, Math.max(font.width(title), font.width(subtitle)) + 16));
        int h = 28;
        int x = (mc.getWindow().getGuiScaledWidth() - w) / 2;
        int y = topAnchorY(mc);

        TurretUiPrimitives.drawPanel(g, x, y, w, h, accent, 0.94F);
        g.drawString(font, title, x + 7, y + 5, TurretUiTheme.TEXT_PRIMARY, false);
        g.drawString(font, font.plainSubstrByWidth(subtitle.getString(), w - 14), x + 7, y + 16, accent, false);
    }
}
