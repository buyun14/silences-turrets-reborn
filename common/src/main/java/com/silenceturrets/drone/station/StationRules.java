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
                           int satelliteLimit, int orbitRadius, int orbitAltitude, int shipCriticalPercent,
                           int shipWarningTicks, int escortRange, int torpedoRadius, int focusTicks,
                           int scoutRadius, int scoutInterval, int retaliationTicks, int retaliationCap, boolean machinePvp,
                           int repairRadius, int repairInterval, int repairPoints, int freePercent, int reserve,
                           boolean rescue, SpaceCombat space) {
    public record SpaceCombat(int assault, int prism, int cryo, int swarm, int intercept, int edgePercent) {
        int reach() { return Math.max(Math.max(assault, prism), Math.max(cryo, swarm)); }
    }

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
                            + "Repair radius in blocks (0 disables), interval in ticks, hull points per unit, free damage threshold in percent. Reserve per item per inventory. Auto rescue requires original parts.\n"
                            + "Retaliation duration in ticks (0 disables), damage cap per hit. machinePvp enables hostile player damage to owned machines.\n"
                            + "Ship critical hull in percent. Escort, torpedo and scout distances in blocks (0 disables). Warning, focus and scout intervals in ticks.\n"
                            + "Unbound space: ranges and intercept radius in blocks (0 disables). escortRange and torpedoRadius remain master switches. Edge damage in percent.\n"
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
        try { value = net.minecraft.util.Mth.clamp(Integer.parseInt(raw.trim()), min, max); }
        catch (NumberFormatException ex) { SilenceTurrets.LOGGER.warn("Invalid station rule {}", key); }
        p.setProperty(key, Integer.toString(value));
        return value;
    }

    static StationRules read(Properties p) {
        p.putIfAbsent("autoRescue", "true");
        p.putIfAbsent("machinePvp", "false");
        return new StationRules(number(p,"capacity",200000,1,1000000000), number(p,"range",96,1,1024),
                number(p,"idleCost",1,0,100000), number(p,"perDroneCost",4,0,100000),
                number(p,"perChunkCost",10,0,100000), number(p,"relayCost",8,0,100000),
                number(p,"ownerChunks",6,0,1024), number(p,"serverChunks",64,0,4096),
                number(p,"offlineMinutes",30,-1,525600), number(p,"redstoneEnergy",4000,0,1000000000),
                number(p,"coalEnergy",8000,0,1000000000), number(p,"shardEnergy",24000,0,1000000000),
                number(p,"sceneRadius",2,1,4), number(p,"sceneInterval",2,1,20), number(p,"sceneRefresh",100,20,1200),
                number(p,"sceneKiBPerSecond",512,64,8192),
                number(p,"satelliteLimit",3,0,64), number(p,"orbitRadius",256,0,2048),
                number(p,"orbitAltitude",256,0,4096), number(p,"shipCriticalPercent",25,0,100),
                number(p,"shipWarningTicks",60,0,1200), number(p,"escortRange",48,0,128),
                number(p,"torpedoRadius",12,0,48), number(p,"focusTicks",140,0,1200),
                number(p,"scoutRadius",32,0,96), number(p,"scoutInterval",100,20,1200),
                number(p,"retaliationTicks",200,0,1200), number(p,"retaliationCap",4,1,100),
                Boolean.parseBoolean(p.getProperty("machinePvp").trim()),
                number(p,"repairRadius",16,0,64), number(p,"repairInterval",60,1,12000),
                number(p,"repairPoints",12,1,100000), number(p,"freeDamagePercent",5,0,100),
                number(p,"repairReserve",0,0,999), Boolean.parseBoolean(p.getProperty("autoRescue").trim()),
                new SpaceCombat(number(p,"spaceAssaultRange",128,0,256), number(p,"spacePrismRange",160,0,256),
                        number(p,"spaceCryoRange",96,0,256), number(p,"spaceSwarmRange",112,0,256),
                        number(p,"spaceTorpedoRadius",24,0,64), number(p,"spaceEdgeDamagePercent",60,0,100)));
    }

    boolean awake(long lastSeen, long now, boolean online) {
        return online || offlineMinutes < 0 || (offlineMinutes > 0 && now - lastSeen < offlineMinutes * 60000L);
    }
}
