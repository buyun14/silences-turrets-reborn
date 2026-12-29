package com.silenceturrets.client;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.config.TurretConfig;
import me.fzzyhmstrs.fzzy_config.api.ConfigApiJava;
import me.fzzyhmstrs.fzzy_config.api.RegisterType;
import me.fzzyhmstrs.fzzy_config.config.Config;
import me.fzzyhmstrs.fzzy_config.validation.number.ValidatedDouble;
import me.fzzyhmstrs.fzzy_config.validation.number.ValidatedInt;

public final class FzzyPreferences extends Config implements ClientOptions.Preferences {
    public boolean tacticalHud = true;
    public boolean rangeOverlay = true;
    public boolean animations = true;
    public boolean overrideFlight = false;
    public boolean fpvLayout = false;
    @ValidatedDouble.Restrict(min = 0.05, max = 8.0)
    public double sensitivityX = 1.0;
    @ValidatedDouble.Restrict(min = 0.05, max = 8.0)
    public double sensitivityY = 1.0;
    public boolean invertX = false;
    public boolean invertY = false;
    @ValidatedInt.Restrict(min = 100, max = 1200)
    public int holdMs = 300;

    public FzzyPreferences() { super(SilenceTurrets.id("client")); }

    static void register() {
        var config = ConfigApiJava.registerAndLoadConfig(FzzyPreferences::new, RegisterType.CLIENT);
        config.onUpdateClient();
        ClientOptions.screen = config::open;
    }

    @Override public void onUpdateClient() {
        TurretConfig.localDisplay(tacticalHud, rangeOverlay, animations);
        ClientOptions.flight = overrideFlight ? this : null;
    }

    @Override public void open() { ConfigApiJava.INSTANCE.openScreen(translationKey()); }
    @Override public boolean fpvLayout() { return fpvLayout; }
    @Override public float sensitivityX() { return signed(sensitivityX, invertX); }
    @Override public float sensitivityY() { return signed(sensitivityY, invertY); }
    @Override public int holdMs() { return net.minecraft.util.Mth.clamp(holdMs, 100, 1200); }

    private static float signed(double value, boolean invert) {
        return (float)(Double.isFinite(value) ? net.minecraft.util.Mth.clamp(value, .05, 8) : 1) * (invert ? -1 : 1);
    }
}
