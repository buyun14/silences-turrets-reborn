package com.silenceturrets;

import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SilenceTurrets {
    public static final String MOD_ID = "silence_turrets";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private SilenceTurrets() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static void init() {
        LOGGER.info("Initializing {} (common module)", MOD_ID);
    }
}
