package com.silenceturrets.drone.station;

import com.silenceturrets.SilenceTurrets;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Properties;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

public record StationRules(int capacity, int range, int idle, int drone, int chunk, int relay,
                           int perOwner, int global, int offlineMinutes, int redstone, int coal, int shard,
                           int sceneRadius, int sceneInterval, int sceneRefresh, int sceneKiB,
                           int satelliteLimit, int orbitRadius, int orbitAltitude) {
    static StationRules load(MinecraftServer server) {
        var file = server.getWorldPath(LevelResource.ROOT).resolve("serverconfig/silence_turrets-stations.properties");
        var props = new Properties();
        try {
            if (Files.exists(file)) {
                try (var in = Files.newBufferedReader(file)) { props.load(in); }
            }
            var rules = read(props);
            if (!Files.exists(file)) {
                Files.createDirectories(file.getParent());
                try (var out = Files.newBufferedWriter(file)) {
                    props.store(out, "Drone station. Restart after changes. Energy in FE, rates per second, range in blocks.\n"
                            + "Satellite limit per owner. Orbit radius and altitude in blocks. Set limit or radius to 0 to disable.\n"
                            + "Scene radius in chunks, interval and refresh in ticks, throughput per pilot.\n"
                            + "Chunk limits count distinct requested centers (0 disables loading). Offline minutes: -1 unlimited, 0 disabled.");
                }
            }
            return rules;
        } catch (IOException | IllegalArgumentException error) {
            SilenceTurrets.LOGGER.error("Cannot load station rules {}", file, error);
            return read(new Properties());
        }
    }

    private static int number(Properties p, String key, int fallback, int min, int max) {
        String raw = p.getProperty(key, Integer.toString(fallback));
        int value = fallback;
        try { value = Math.clamp(Integer.parseInt(raw.trim()), min, max); }
        catch (NumberFormatException ex) { SilenceTurrets.LOGGER.warn("Invalid station rule {}", key); }
        p.setProperty(key, Integer.toString(value));
        return value;
    }

    static StationRules read(Properties p) {
        return new StationRules(number(p,"capacity",200000,1,1000000000), number(p,"range",96,1,1024),
                number(p,"idleCost",1,0,100000), number(p,"perDroneCost",4,0,100000),
                number(p,"perChunkCost",10,0,100000), number(p,"relayCost",8,0,100000),
                number(p,"ownerChunks",6,0,1024), number(p,"serverChunks",64,0,4096),
                number(p,"offlineMinutes",30,-1,525600), number(p,"redstoneEnergy",4000,0,1000000000),
                number(p,"coalEnergy",8000,0,1000000000), number(p,"shardEnergy",24000,0,1000000000),
                number(p,"sceneRadius",2,1,4), number(p,"sceneInterval",2,1,20), number(p,"sceneRefresh",100,20,1200),
                number(p,"sceneKiBPerSecond",512,64,8192),
                number(p,"satelliteLimit",3,0,64), number(p,"orbitRadius",256,0,2048),
                number(p,"orbitAltitude",256,0,4096));
    }

    boolean awake(long lastSeen, long now, boolean online) {
        return online || offlineMinutes < 0 || (offlineMinutes > 0 && now - lastSeen < offlineMinutes * 60000L);
    }
}
