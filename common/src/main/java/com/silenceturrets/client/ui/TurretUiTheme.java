package com.silenceturrets.client.ui;

import com.silenceturrets.api.TurretFaction;
import net.minecraft.util.Mth;

/**
 * Unified dark-slate tactical color tokens and color math utilities shared by
 * TurretScreen, TurretTacticalHud, and WorkstationTerminalScreen.
 */
public final class TurretUiTheme {
    // Deep night-slate backgrounds
    public static final int BG_VOID = 0xEE0A0E18;
    public static final int BG_PANEL = 0xF5111725;
    public static final int BG_SURFACE = 0xFF182032;
    public static final int BG_SURFACE_ALT = 0xFF1E283D;
    public static final int BG_SLOT = 0xFF0C111C;
    public static final int BG_SLOT_INNER = 0xFF212B40;

    // Borders & hairlines
    public static final int BORDER_SUBTLE = 0x597085B0;
    public static final int BORDER_MID = 0x99889EC9;
    public static final int BORDER_BRIGHT = 0xCCE2ECFF;

    // Three-tier cool-slate typography
    public static final int TEXT_PRIMARY = 0xFFE8EEFF;
    public static final int TEXT_SECONDARY = 0xFF93A1C6;
    public static final int TEXT_MUTED = 0xFF5D6A8F;

    // Semantic accents
    public static final int ACCENT_CYAN = 0xFF4EE2EC;
    public static final int ACCENT_VIOLET = 0xFFB288F8;
    public static final int ACCENT_GREEN = 0xFF63E67A;
    public static final int ACCENT_ORANGE = 0xFFFF8B3D;
    public static final int ACCENT_GOLD = 0xFFFFD166;
    public static final int ACCENT_CRYO = 0xFF64E9FF;
    public static final int ACCENT_RED = 0xFFFF5C6A;

    private TurretUiTheme() {
    }

    public static int factionAccent(TurretFaction faction, boolean cryoOverride) {
        if (cryoOverride) {
            return ACCENT_CRYO;
        }
        return switch (faction) {
            case DRIVING -> ACCENT_CYAN;
            case ELECTRIC -> ACCENT_VIOLET;
            case ACID -> ACCENT_GREEN;
            case NETHER -> ACCENT_ORANGE;
            case SUPPORT -> ACCENT_GOLD;
        };
    }

    public static int tierAccent(int tier) {
        return switch (Math.clamp(tier, 1, 4)) {
            case 1 -> 0xFF7FA6C9;
            case 2 -> ACCENT_CYAN;
            case 3 -> ACCENT_VIOLET;
            default -> ACCENT_GOLD;
        };
    }

    public static int healthColor(float ratio) {
        if (ratio > 0.55F) {
            return ACCENT_GREEN;
        }
        if (ratio > 0.28F) {
            return ACCENT_GOLD;
        }
        return ACCENT_RED;
    }

    public static int withAlpha(int argb, float alpha) {
        int a = Math.clamp(Math.round(alpha * 255.0F), 0, 255);
        return (a << 24) | (argb & 0x00FFFFFF);
    }

    public static int scaleAlpha(int argb, float factor) {
        int baseA = (argb >>> 24) & 0xFF;
        int a = Math.clamp(Math.round(baseA * factor), 0, 255);
        return (a << 24) | (argb & 0x00FFFFFF);
    }

    public static int lerpColor(int a, int b, float t) {
        float c = Math.clamp(t, 0.0F, 1.0F);
        int aa = (a >>> 24) & 0xFF, ar = (a >>> 16) & 0xFF, ag = (a >>> 8) & 0xFF, ab = a & 0xFF;
        int ba = (b >>> 24) & 0xFF, br = (b >>> 16) & 0xFF, bg = (b >>> 8) & 0xFF, bb = b & 0xFF;
        int oa = Math.round(aa + (ba - aa) * c);
        int or = Math.round(ar + (br - ar) * c);
        int og = Math.round(ag + (bg - ag) * c);
        int ob = Math.round(ab + (bb - ab) * c);
        return (oa << 24) | (or << 16) | (og << 8) | ob;
    }

    public static int darken(int argb, float factor) {
        int a = (argb >>> 24) & 0xFF;
        int r = Math.clamp(Math.round(((argb >>> 16) & 0xFF) * factor), 0, 255);
        int g = Math.clamp(Math.round(((argb >>> 8) & 0xFF) * factor), 0, 255);
        int b = Math.clamp(Math.round((argb & 0xFF) * factor), 0, 255);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static float easeOutCubic(float t) {
        float c = Math.clamp(t, 0.0F, 1.0F);
        float inv = 1.0F - c;
        return 1.0F - inv * inv * inv;
    }
}
