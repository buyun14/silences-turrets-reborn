package com.silenceturrets.drone.station;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

public final class SignalStation {
    static final Codec<SignalStation> CODEC = RecordCodecBuilder.create(i -> i.group(
            GlobalPos.CODEC.fieldOf("at").forGetter(n -> n.at),
            UUIDUtil.CODEC.fieldOf("owner").forGetter(n -> n.owner),
            Codec.INT.fieldOf("energy").forGetter(n -> n.energy),
            Codec.BOOL.fieldOf("module").forGetter(n -> n.module),
            GlobalPos.CODEC.optionalFieldOf("peer").forGetter(n -> Optional.ofNullable(n.peer)),
            Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("rights").forGetter(n -> Map.copyOf(n.rights)),
            Codec.LONG.fieldOf("lastOnline").forGetter(n -> n.lastOnline),
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("stock", ItemStack.EMPTY).forGetter(n -> n.stock.getItem(0).copy())
    ).apply(i, SignalStation::new));

    final SimpleContainer stock = new SimpleContainer(1) {
        @Override public void setChanged() {
            super.setChanged();
            dirty.run();
        }
    };
    public final GlobalPos at;
    public final UUID owner;
    final Map<String,Integer> rights;
    GlobalPos peer;
    boolean module, running, linked, limited;
    long lastOnline;
    int energy, cost, drones, chunks;
    private Runnable dirty = () -> {};

    SignalStation(GlobalPos at, UUID owner, int energy, boolean module, Optional<GlobalPos> peer,
                  Map<String,Integer> rights, long lastOnline, ItemStack saved) {
        stock.setItem(0, saved);
        this.at = at;
        this.owner = owner;
        this.energy = Math.max(0, energy);
        this.module = module;
        this.peer = peer.orElse(null);
        this.rights = new HashMap<>(rights);
        this.lastOnline = lastOnline;
    }

    void attach(Runnable mark) { dirty = mark; }
    public int energy() { return energy; }
    public void energy(int value) {
        energy = Math.max(0, value);
        dirty.run();
    }

    public boolean allows(MinecraftServer server, UUID player, StationAccess.Right right) {
        return StationAccess.allows(server, owner, player, rights, right);
    }

    void grant(String source, StationAccess.Right right, String action) {
        int mask = StationAccess.bit(right);
        change(source, mask, action.equals("allow"));
        change("!" + source, mask, action.equals("deny"));
        dirty.run();
    }

    private void change(String key, int bit, boolean add) {
        int old = rights.getOrDefault(key, 0);
        int next = add ? old | bit : old & ~bit;
        if (next == 0) rights.remove(key);
        else rights.put(key, next);
    }
}
