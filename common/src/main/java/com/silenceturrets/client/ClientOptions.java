package com.silenceturrets.client;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.platform.Services;

/** Keep the optional library out of all eagerly loaded class signatures. */
public final class ClientOptions {
    private ClientOptions() {}
    public interface Preferences {
        boolean fpvLayout();
        float sensitivityX();
        float sensitivityY();
        int holdMs();
        void open();
    }
    public static Preferences flight;
    public static Runnable screen;

    public static void init() {
        if (!Services.PLATFORM.isModLoaded("fzzy_config")) return;
        try {
            FzzyPreferences.register();
        } catch (LinkageError | RuntimeException failure) {
            SilenceTurrets.LOGGER.warn("Fzzy Config unavailable, using standard preferences", failure);
        }
    }
}
