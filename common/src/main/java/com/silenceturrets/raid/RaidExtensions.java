package com.silenceturrets.raid;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import java.util.UUID;
import java.util.List;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.function.Consumer;
import com.mojang.logging.LogUtils;

/** Register once during mod initialization. All callbacks run on the server thread. */
public final class RaidExtensions {
    private RaidExtensions() {}
    public record Wave(ServerLevel level, BlockPos beacon, int tier, int number, int total) {}
    public enum Exit { CAPTURED, DEAD, MISSING, TIMEOUT }
    public interface Provider {
        default List<ResourceLocation> reinforcements(Wave wave) { return List.of(); }
        default void removed(Wave wave, UUID mob, Exit reason) {}
        default void cleared(Wave wave) {}
    }
    private static final ConcurrentSkipListMap<ResourceLocation, Provider> PROVIDERS = new ConcurrentSkipListMap<>();

    public static void register(ResourceLocation id, Provider provider) {
        if (PROVIDERS.putIfAbsent(id, provider) != null)
            throw new IllegalArgumentException("Duplicate raid provider " + id);
    }

    /** Call after successful containment, before the next raid tick. */
    public static boolean captured(ServerLevel level, UUID mob) {
        return DefenseRaidManager.get(level).captured(level, mob);
    }

    static void dispatch(Consumer<Provider> callback) {
        PROVIDERS.forEach((id, provider) -> {
            try { callback.accept(provider); }
            catch (RuntimeException ex) { LogUtils.getLogger().error("Raid extension {} failed", id, ex); }
        });
    }
}
