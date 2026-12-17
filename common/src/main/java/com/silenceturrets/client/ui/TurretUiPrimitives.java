package com.silenceturrets.client.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Reusable procedural vector drawing primitives for the tactical UI language:
 * corner brackets, framed surfaces, segmented gauges, tier bars, and interactive pill badges.
 */
public final class TurretUiPrimitives {
    private TurretUiPrimitives() {
    }

    /**
     * Draws a dark tactical window frame with top accent hairline and 4 L-shaped corner brackets.
     */
    public static void drawPanel(GuiGraphicsExtractor g, int x, int y, int w, int h, int accent, float alpha) {
        int outer = TurretUiTheme.scaleAlpha(TurretUiTheme.BG_VOID, alpha);
        int body = TurretUiTheme.scaleAlpha(TurretUiTheme.BG_PANEL, alpha);
        int border = TurretUiTheme.scaleAlpha(TurretUiTheme.BORDER_SUBTLE, alpha);
        int hi = TurretUiTheme.withAlpha(accent, 0.65F * alpha);

        // Soft drop shadow
        g.fill(x + 2, y + 2, x + w + 2, y + h + 2, TurretUiTheme.withAlpha(0x000000, 0.35F * alpha));
        // Outer & inner panel
        g.fill(x, y, x + w, y + h, outer);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, body);
        // Subtle inner perimeter
        drawOutline(g, x + 1, y + 1, w - 2, h - 2, border);
        // Accent top edge glow
        g.fill(x + 8, y + 1, x + w - 8, y + 2, hi);
        // Tactical corner brackets
        drawCorners(g, x, y, w, h, 5, TurretUiTheme.withAlpha(accent, 0.90F * alpha));
    }

    public static void drawInsetCard(GuiGraphicsExtractor g, int x, int y, int w, int h, int borderColor) {
        g.fill(x, y, x + w, y + h, TurretUiTheme.BG_SURFACE);
        drawOutline(g, x, y, w, h, borderColor);
    }

    public static void drawOutline(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y + 1, x + 1, y + h - 1, color);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    public static void drawCorners(GuiGraphicsExtractor g, int x, int y, int w, int h, int len, int color) {
        // Top-left
        g.fill(x, y, x + len, y + 1, color);
        g.fill(x, y, x + 1, y + len, color);
        // Top-right
        g.fill(x + w - len, y, x + w, y + 1, color);
        g.fill(x + w - 1, y, x + w, y + len, color);
        // Bottom-left
        g.fill(x, y + h - 1, x + len, y + h, color);
        g.fill(x, y + h - len, x + 1, y + h, color);
        // Bottom-right
        g.fill(x + w - len, y + h - 1, x + w, y + h, color);
        g.fill(x + w - 1, y + h - len, x + w, y + h, color);
    }

    public static void drawDivider(GuiGraphicsExtractor g, int x, int y, int w) {
        g.fill(x, y, x + w, y + 1, TurretUiTheme.BORDER_SUBTLE);
    }

    public static void drawSlot(GuiGraphicsExtractor g, int sx, int sy, int accent, boolean highlighted) {
        g.fill(sx, sy, sx + 18, sy + 18, TurretUiTheme.BG_SLOT);
        g.fill(sx + 1, sy + 1, sx + 17, sy + 17, TurretUiTheme.BG_SLOT_INNER);
        int topEdge = highlighted ? TurretUiTheme.withAlpha(accent, 0.85F) : TurretUiTheme.BORDER_SUBTLE;
        drawOutline(g, sx, sy, 18, 18, topEdge);
        // Top-left accent pip
        g.fill(sx + 1, sy + 1, sx + 4, sy + 2, TurretUiTheme.withAlpha(accent, highlighted ? 0.9F : 0.45F));
    }

    /**
     * Segmented tactical meter (inspired by precision cockpit instrumentation).
     */
    public static void drawSegmentedGauge(GuiGraphicsExtractor g, int x, int y, int w, int h,
                                          int segments, float ratio, int fillColor, int emptyColor) {
        int segs = Math.max(2, segments);
        float clamped = Math.clamp(ratio, 0.0F, 1.0F);
        int filled = clamped <= 0.001F ? 0 : Math.max(1, Math.round(clamped * segs));
        float step = (w + 1.0F) / segs;
        for (int i = 0; i < segs; i++) {
            int sx0 = x + Math.round(i * step);
            int sx1 = Math.min(x + w, x + Math.round((i + 1) * step) - 1);
            if (sx1 <= sx0) {
                sx1 = sx0 + 1;
            }
            boolean lit = i < filled;
            int col = lit ? fillColor : emptyColor;
            if (lit && i == filled - 1 && clamped > 0.01F) {
                col = TurretUiTheme.lerpColor(fillColor, 0xFFFFFFFF, 0.25F);
            }
            g.fill(sx0, y, sx1, y + h, col);
        }
    }

    /**
     * Four-segment unified Tier indicator bar (T1..T4).
     */
    public static void drawTierBar(GuiGraphicsExtractor g, int x, int y, int tier, int accent) {
        int clamped = Math.clamp(tier, 1, 4);
        for (int i = 0; i < 4; i++) {
            int bx = x + i * 7;
            int color = i < clamped ? accent : TurretUiTheme.withAlpha(TurretUiTheme.BORDER_SUBTLE, 0.45F);
            g.fill(bx, y, bx + 5, y + 3, color);
        }
    }

    /**
     * Draws a compact pill badge and returns its total pixel width.
     */
    public static int drawBadge(GuiGraphicsExtractor g, Font font, int x, int y, Component text, int accent, boolean hovered) {
        int tw = font.width(text);
        int w = tw + 6;
        int h = 11;
        int bg = TurretUiTheme.withAlpha(TurretUiTheme.darken(accent, 0.30F), hovered ? 0.95F : 0.78F);
        int border = TurretUiTheme.withAlpha(accent, hovered ? 1.0F : 0.75F);
        g.fill(x, y, x + w, y + h, bg);
        drawOutline(g, x, y, w, h, border);
        g.text(font, text, x + 3, y + 2, hovered ? 0xFFFFFFFF : accent, false);
        return w;
    }

    /**
     * Renders a crisp vector tactical button surface.
     */
    public static void drawTacticalButton(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h,
                                          Component label, int accent, boolean hovered, boolean active, boolean danger) {
        int baseAccent = danger ? TurretUiTheme.ACCENT_RED : accent;
        int bg;
        int border;
        int textColor;
        if (!active) {
            bg = 0xAA10141F;
            border = 0x44505D78;
            textColor = TurretUiTheme.TEXT_MUTED;
        } else if (hovered) {
            bg = TurretUiTheme.withAlpha(TurretUiTheme.darken(baseAccent, 0.36F), 0.95F);
            border = TurretUiTheme.withAlpha(baseAccent, 0.95F);
            textColor = 0xFFFFFFFF;
        } else {
            bg = TurretUiTheme.BG_SURFACE_ALT;
            border = TurretUiTheme.withAlpha(baseAccent, 0.55F);
            textColor = danger ? TurretUiTheme.ACCENT_RED : TurretUiTheme.TEXT_PRIMARY;
        }
        g.fill(x, y, x + w, y + h, bg);
        drawOutline(g, x, y, w, h, border);
        if (active) {
            g.fill(x + 1, y + 1, x + 3, y + h - 1, TurretUiTheme.withAlpha(baseAccent, hovered ? 1.0F : 0.65F));
        }
        String str = font.plainSubstrByWidth(label.getString(), Math.max(8, w - 6));
        int tw = font.width(str);
        g.text(font, str, x + (w - tw) / 2, y + (h - 8) / 2 + 1, textColor, false);
    }
}
