package com.silenceturrets.util;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.player.Player;

/**
 * Throttled, semantically color-coded tactical actionbar notification bus.
 * Prevents identical actionbar messages from spamming within a short window while keeping
 * feedback crisp and consistent across workstations, tools, and turrets.
 */
public final class TacticalNotice {
    private static final int LRU_CAPACITY = 6;
    private static final long HOLD_WINDOW_TICKS = 8L;

    public enum Kind {
        HINT(0x5CE0E8, "▸ "),
        DONE(0xFFD166, "✔ "),
        WARN(0xFFB84D, "▲ "),
        DENY(0xFF5C6A, "✖ "),
        PROGRESS(0xB288F8, "◈ "),
        TACTICAL(0xE6ECFF, "◆ ");

        final int rgb;
        final String glyph;

        Kind(int rgb, String glyph) {
            this.rgb = rgb;
            this.glyph = glyph;
        }
    }

    private record Entry(String rendered, long tick) {
    }

    private static final Map<UUID, LinkedHashMap<String, Entry>> RECENT = new ConcurrentHashMap<>();

    private TacticalNotice() {
    }

    public static void send(Player player, Kind kind, Component message) {
        if (player == null || player.level().isClientSide()) {
            return;
        }
        long gameTime = player.level().getGameTime();
        String key = extractKey(message);
        String rendered = message.getString();
        LinkedHashMap<String, Entry> history = RECENT.computeIfAbsent(player.getUUID(), id -> new LinkedHashMap<>(8, 0.75F, true));
        synchronized (history) {
            Entry prev = history.get(key);
            if (prev != null && prev.rendered().equals(rendered) && (gameTime - prev.tick()) < HOLD_WINDOW_TICKS) {
                return;
            }
            history.put(key, new Entry(rendered, gameTime));
            if (history.size() > LRU_CAPACITY) {
                Iterator<String> it = history.keySet().iterator();
                if (it.hasNext()) {
                    it.next();
                    it.remove();
                }
            }
        }
        MutableComponent formatted = Component.literal(kind.glyph)
                .withStyle(style -> style.withColor(kind.rgb))
                .append(message.copy().withStyle(style -> style.withColor(kind.rgb)));
        player.displayClientMessage(formatted, true);
    }

    public static void clear(UUID playerId) {
        RECENT.remove(playerId);
    }

    private static String extractKey(Component component) {
        if (component.getContents() instanceof TranslatableContents tc) {
            return tc.getKey();
        }
        for (Component sibling : component.getSiblings()) {
            if (sibling.getContents() instanceof TranslatableContents tc) {
                return tc.getKey();
            }
        }
        return component.getString();
    }
}
