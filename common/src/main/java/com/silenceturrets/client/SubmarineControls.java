package com.silenceturrets.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.silenceturrets.client.drone.ClientDronePilotManager;
import com.silenceturrets.turret.entity.TurretSubmarineEntity;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public final class SubmarineControls {
    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.silence_turrets.sub_" + name, code, KeyMapping.Category.GAMEPLAY);
    }

    public static final KeyMapping DIVE = key("dive", InputConstants.KEY_LALT);
    public static final KeyMapping[] ALL = {DIVE};

    public static void onClientTick(Minecraft mc) {
        while (DIVE.consumeClick()) {
            // Diving follows held input, never replay buffered key presses.
        }
        if (mc.player == null || !(mc.player.getVehicle() instanceof TurretSubmarineEntity boat)) return;
        boolean active = mc.gui.screen() == null && !ClientDronePilotManager.isPiloting() && !mc.player.isSpectator();
        boat.setHelm(active && mc.options.keyJump.isDown(), active && DIVE.isDown(),
                active && mc.options.keySprint.isDown());
    }
}
