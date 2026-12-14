package com.silenceturrets.platform;

import com.silenceturrets.SilenceTurrets;
import java.util.ServiceLoader;

public final class Services {
    public static final PlatformServices PLATFORM = load(PlatformServices.class);

    private Services() {
    }

    private static <T> T load(Class<T> serviceClass) {
        T loaded = ServiceLoader.load(serviceClass)
                .findFirst()
                .orElseThrow(() -> new NullPointerException("Failed to load service for " + serviceClass.getName()));
        SilenceTurrets.LOGGER.debug("Loaded {} for service {}", loaded, serviceClass.getName());
        return loaded;
    }
}
