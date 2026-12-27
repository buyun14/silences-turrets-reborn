package com.silenceturrets.supply;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.api.ITurretModule;
import com.silenceturrets.platform.Services;
import com.silenceturrets.registry.ModContent;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.*;

public record SupplyPool(String title, int price, int pity, List<Entry> entries, String requires) {
    public record Entry(ResourceLocation item, int count, int weight, int rarity, int buy, int recycle) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("item").forGetter(Entry::item),
                Codec.intRange(1,64).optionalFieldOf("count",1).forGetter(Entry::count),
                Codec.intRange(0,100000).fieldOf("weight").forGetter(Entry::weight),
                Codec.intRange(0,2).fieldOf("rarity").forGetter(Entry::rarity),
                Codec.intRange(0,9999).optionalFieldOf("buy",0).forGetter(Entry::buy),
                Codec.intRange(0,64).optionalFieldOf("recycle",0).forGetter(Entry::recycle)
        ).apply(i, Entry::new));

        public ItemStack stack() { return new ItemStack(BuiltInRegistries.ITEM.get(item), count); }
    }

    public static final Codec<SupplyPool> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("title").forGetter(SupplyPool::title),
            Codec.intRange(1,999).fieldOf("price").forGetter(SupplyPool::price),
            Codec.intRange(1,10000).fieldOf("pity").forGetter(SupplyPool::pity),
            Entry.CODEC.listOf().fieldOf("entries").forGetter(SupplyPool::entries),
            Codec.STRING.optionalFieldOf("requires","").forGetter(SupplyPool::requires)
    ).apply(i, SupplyPool::new));

    public int total(boolean guaranteed) {
        int sum = 0;
        for (var entry : entries) if (!guaranteed || entry.rarity == 2) sum += entry.weight;
        return sum;
    }

    int roll(RandomSource random, int misses) {
        boolean guaranteed = misses >= pity - 1;
        int ticket = random.nextInt(total(guaranteed));
        for (int i = 0; i < entries.size(); i++) {
            var entry = entries.get(i);
            if ((!guaranteed || entry.rarity == 2) && (ticket -= entry.weight) < 0) return i;
        }
        throw new IllegalStateException("Invalid supply weights");
    }

    private boolean valid() {
        if (title.isEmpty() || title.length()>128 || requires.length()>64 || entries.isEmpty() || entries.size()>6) return false;
        Set<ResourceLocation> seen = new HashSet<>();
        for (var e : entries) {
            var stack = e.stack();
            if (!seen.add(e.item) || stack.isEmpty() || stack.getMaxStackSize() < e.count
                    || stack.is(ModContent.COIN.get()) || stack.is(Items.DIAMOND) || stack.is(Items.GOLD_INGOT)
                    || e.weight == 0 && e.buy == 0 && e.recycle == 0) return false;
        }
        return total(true) > 0;
    }

    // A cheaper copy in another pool must not turn into a profitable buy/sell loop.
    static boolean fair(SupplyPool pool, Map<ResourceLocation,Integer> resale) {
        for (var e : pool.entries) {
            int value = resale.getOrDefault(e.item, 0) * e.count;
            if (e.buy > 0 && e.buy <= value || e.weight > 0 && pool.price <= value) return false;
        }
        return true;
    }

    private static volatile Map<ResourceLocation,SupplyPool> pending;
    static Map<ResourceLocation,SupplyPool> catalog = Map.of();

    // Item components aren't bound during server resource reload on all loaders.
    // Resolve stacks only on the server thread, once the new data is active.
    static Map<ResourceLocation,SupplyPool> current() {
        var loaded = pending;
        if (loaded != null) {
            Loader.resolve(loaded);
            pending = null;
        }
        return catalog;
    }

    public static final class Loader extends SimpleJsonResourceReloadListener {
        public Loader() { super(new com.google.gson.Gson(), "supply_pools"); }

        @Override
        protected void apply(Map<ResourceLocation,JsonElement> loaded, ResourceManager manager, ProfilerFiller profiler) {
            var parsed = new HashMap<ResourceLocation,SupplyPool>();
            loaded.forEach((id, json) -> {
                var result = CODEC.parse(JsonOps.INSTANCE, json);
                result.error().ifPresent(e -> SilenceTurrets.LOGGER.warn("Invalid supply pool {}: {}", id, e.message()));
                result.result().ifPresent(pool -> parsed.put(id, pool));
            });
            pending = Map.copyOf(parsed);
        }

        private static void resolve(Map<ResourceLocation,SupplyPool> loaded) {
            var next = new TreeMap<ResourceLocation,SupplyPool>();
            var resale = new HashMap<ResourceLocation,Integer>();
            loaded.forEach((id,pool) -> {
                if (!pool.requires.isEmpty() && !Services.PLATFORM.isModLoaded(pool.requires)) return;
                if (!pool.valid()) {
                    SilenceTurrets.LOGGER.warn("Skipped invalid supply pool {}", id);
                    return;
                }
                next.put(id, pool);
                for (var entry : pool.entries) {
                    int floor = entry.stack().getItem() instanceof ITurretModule m
                            && m.slotKind() == ITurretModule.SlotKind.CHIP ? 1 : 0;
                    resale.merge(entry.item, Math.max(floor, entry.recycle), Math::max);
                }
            });
            next.entrySet().removeIf(e -> {
                if (fair(e.getValue(), resale)) return false;
                SilenceTurrets.LOGGER.warn("Skipped unbalanced supply pool {}", e.getKey());
                return true;
            });
            catalog = Collections.unmodifiableMap(next);
            SilenceTurrets.LOGGER.info("Supply pools loaded {}", next.keySet());
        }
    }
}
