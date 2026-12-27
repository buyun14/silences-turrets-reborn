package com.silenceturrets.client.drone;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

/**
 * Shared keybindings for Drone FPV piloting registered on both NeoForge and Fabric.
 */
public final class DronePilotKeyMappings {
    public static final KeyMapping KEY_PILOT_TOGGLE = new KeyMapping(
            "key.silence_turrets.drone_pilot",
            InputConstants.KEY_V,
            KeyMapping.Category.GAMEPLAY
    );
    public static final KeyMapping KEY_CHANNEL_NEXT = new KeyMapping(
            "key.silence_turrets.drone_channel_next",
            InputConstants.KEY_C,
            KeyMapping.Category.GAMEPLAY
    );
    public static final KeyMapping KEY_LASER_DESIGNATE = new KeyMapping(
            "key.silence_turrets.drone_designate",
            InputConstants.KEY_G,
            KeyMapping.Category.GAMEPLAY
    );
    public static final KeyMapping KEY_DISCONNECT_FOLLOW = new KeyMapping(
            "key.silence_turrets.drone_recall_exit",
            InputConstants.KEY_X,
            KeyMapping.Category.GAMEPLAY
    );
    public static final KeyMapping KEY_SPECIAL_ACTION = new KeyMapping(
            "key.silence_turrets.drone_special",
            InputConstants.KEY_R,
            KeyMapping.Category.GAMEPLAY
    );

    public static final KeyMapping KEY_MODE = new KeyMapping(
            "key.silence_turrets.flight_mode", InputConstants.KEY_B, KeyMapping.Category.GAMEPLAY);

    public static final KeyMapping KEY_FLEET = new KeyMapping(
            "key.silence_turrets.fleet", InputConstants.KEY_J, KeyMapping.Category.GAMEPLAY);

    public static final KeyMapping[] ALL = {
            KEY_FLEET,
            KEY_MODE,
            KEY_PILOT_TOGGLE,
            KEY_CHANNEL_NEXT,
            KEY_LASER_DESIGNATE,
            KEY_DISCONNECT_FOLLOW,
            KEY_SPECIAL_ACTION
    };

    private DronePilotKeyMappings() {
    }
}
