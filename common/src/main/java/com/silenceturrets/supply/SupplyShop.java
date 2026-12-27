package com.silenceturrets.supply;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.platform.Services;
import com.silenceturrets.registry.ModContent;
import io.netty.buffer.ByteBuf;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.nbt.CompoundTag;

/** Player progress is global to the save. Quotes are per connection and consumed once. */
public final class SupplyShop extends SavedData {
    private static final String NAME = "silence_turrets_supply_pity_v1";
    private static SupplyShop load(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        var saved = new HashMap<String,Integer>();
        for (String key : tag.getAllKeys()) saved.put(key, tag.getInt(key));
        return new SupplyShop(saved);
    }

    @Override public CompoundTag save(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        progress.forEach(tag::putInt);
        return tag;
    }

    private final Map<String,Integer> progress;
    private final Map<ServerPlayer,Quote> quotes = new WeakHashMap<>();
    private record Quote(GlobalPos at, ResourceLocation id, SupplyPool pool, long token) {}
    private SupplyShop(Map<String,Integer> saved) { progress = new HashMap<>(saved); }

    public static final int OPEN = 0, PREV = 1, NEXT = 2, SINGLE = 3, TEN = 4, BUY = 5, RECYCLE = 6;

    public static final int MAX_BATCH = 64;

    public record Request(BlockPos pos, long token, int action, int index, int quantity) implements CustomPacketPayload {
        public Request(BlockPos pos, long token, int action, int index) {
            this(pos, token, action, index, 1);
        }

        public static final Type<Request> TYPE = new Type<>(SilenceTurrets.id("supply_request"));
        public static final StreamCodec<ByteBuf,Request> STREAM = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Request::pos, ByteBufCodecs.VAR_LONG, Request::token,
                ByteBufCodecs.VAR_INT, Request::action, ByteBufCodecs.VAR_INT, Request::index,
                ByteBufCodecs.VAR_INT, Request::quantity, Request::new);
        @Override public Type<Request> type() { return TYPE; }
    }

    public record Page(BlockPos pos, long token, Optional<SupplyPool> pool, int misses, int number,
                       int pages, String status, List<Integer> rewards) implements CustomPacketPayload {
        public static final Type<Page> TYPE = new Type<>(SilenceTurrets.id("supply_page"));
        private static final Codec<Page> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockPos.CODEC.fieldOf("pos").forGetter(Page::pos), Codec.LONG.fieldOf("token").forGetter(Page::token),
                SupplyPool.CODEC.optionalFieldOf("pool").forGetter(Page::pool),
                Codec.INT.fieldOf("misses").forGetter(Page::misses), Codec.INT.fieldOf("number").forGetter(Page::number),
                Codec.INT.fieldOf("pages").forGetter(Page::pages), Codec.STRING.fieldOf("status").forGetter(Page::status),
                Codec.intRange(0,5).listOf(0,10).fieldOf("rewards").forGetter(Page::rewards)
        ).apply(i, Page::new));
        public static final StreamCodec<ByteBuf,Page> STREAM = ByteBufCodecs.fromCodec(CODEC);
        @Override public Type<Page> type() { return TYPE; }
    }

    public static void handle(Request request, ServerPlayer player) {
        var page = process(request, player);
        if (page != null) Services.PLATFORM.sendToPlayer(player, page);
    }

    static Page process(Request request, ServerPlayer player) {
        var level = player.level();
        var pos = request.pos;
        if (!player.isAlive() || player.isSpectator() || !pos.closerToCenterThan(player.position(), 9)
                || !level.hasChunkAt(pos)) return null;
        var block = level.getBlockState(pos);
        if (!block.is(ModContent.TACTICAL_TERMINAL_BLOCK.get()) && !block.is(ModContent.ARMORY_LOGISTICS_BLOCK.get()))
            return null;
        SupplyShop shop = level.getServer().overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(() -> new SupplyShop(Map.of()), SupplyShop::load, null), NAME);
        return shop.execute(player, request, GlobalPos.of(level.dimension(), pos));
    }

    private Page execute(ServerPlayer player, Request r, GlobalPos at) {
        var catalog = SupplyPool.current();
        var ids = List.copyOf(catalog.keySet());
        var previous = quotes.get(player);
        if (r.action != OPEN && (previous == null || previous.token != r.token || !previous.at.equals(at))) return null;
        quotes.remove(player);
        if (ids.isEmpty()) return new Page(r.pos, 0, Optional.empty(), 0, 0, 0, "empty", List.of());
        int page = 0;
        String status = "";
        var rewards = new ArrayList<Integer>();
        if (r.action != OPEN) {
            if (catalog.get(previous.id) != previous.pool) status = "changed";
            else {
                page = ids.indexOf(previous.id);
                if (r.action == NEXT || r.action == PREV)
                    page = Math.floorMod(page + (r.action == NEXT ? 1 : -1), ids.size());
                else status = trade(player, previous, r, rewards);
            }
        }
        var id = ids.get(page);
        var pool = catalog.get(id);
        long token = UUID.randomUUID().getLeastSignificantBits();
        quotes.put(player, new Quote(at, id, pool, token));
        return new Page(r.pos, token, Optional.of(pool), misses(player, id, pool), page+1, ids.size(), status, rewards);
    }

    private int misses(ServerPlayer player, ResourceLocation id, SupplyPool pool) {
        return net.minecraft.util.Mth.clamp(progress.getOrDefault(player.getUUID() + "/" + id, 0), 0, pool.pity()-1);
    }

    private String trade(ServerPlayer player, Quote quote, Request r, List<Integer> results) {
        var pool = quote.pool;
        var coin = new ItemStack(ModContent.COIN.get());
        var input = coin;
        ItemStack output = ItemStack.EMPTY;
        int draws = r.action == SINGLE ? 1 : r.action == TEN ? 10 : 0;
        if (r.quantity < 1 || r.quantity > MAX_BATCH || draws > 0 && r.quantity != 1) return "changed";
        int cost = draws * pool.price();
        if (draws == 0) {
            if (r.index < 0 || r.index >= pool.entries().size()) return "changed";
            var entry = pool.entries().get(r.index);
            if (r.action == BUY && entry.buy() > 0) {
                output = entry.stack();
                cost = entry.buy() * r.quantity;
            } else if (r.action == RECYCLE && entry.recycle() > 0) {
                input = entry.stack().copyWithCount(1);
                output = coin.copyWithCount(entry.recycle());
                cost = r.quantity;
            } else return "changed";
        }

        // Stage all mutations in a private copy. Never roll before ensuring space for every possible result.
        var inv = player.getInventory();
        var slots = new ItemStack[36];
        var inputs = new ArrayList<ItemStack>();
        int free = 0;
        for (int i = 0; i < slots.length; i++) {
            var stack = slots[i] = inv.getItem(i).copy();
            if (stack.isEmpty()) free++;
            else if (ItemStack.isSameItemSameComponents(stack, input)) inputs.add(stack);
        }
        // Free as many slots as possible for the payout, without changing draw order.
        if (draws == 0) inputs.sort(Comparator.comparingInt(ItemStack::getCount));
        for (var stack : inputs) {
            if (cost == 0) break;
            int used = Math.min(cost, stack.getCount());
            stack.shrink(used);
            cost -= used;
            if (stack.isEmpty()) free++;
        }
        if (cost != 0) return r.action == RECYCLE ? "missing" : "funds";
        if (free < draws) return "full";
        int misses = misses(player, quote.id, pool);
        // Work with legal stack sizes even for unstackable gear and multi-stack payouts.
        if (draws == 0) {
            int remaining = output.getCount() * r.quantity;
            while (remaining > 0) {
                int count = Math.min(remaining, output.getMaxStackSize());
                if (!insert(slots, output.copyWithCount(count))) return "full";
                remaining -= count;
            }
        }
        for (int i = 0; i < draws; i++) {
            int roll = pool.roll(player.level().getRandom(), misses);
            var entry = pool.entries().get(roll);
            misses = entry.rarity() == 2 ? 0 : misses + 1;
            if (!insert(slots, entry.stack())) throw new IllegalStateException("Reserved reward slot unavailable");
            results.add(roll);
        }
        for (int i = 0; i < slots.length; i++)
            if (!ItemStack.matches(slots[i], inv.getItem(i))) inv.setItem(i, slots[i]);
        inv.setChanged();
        if (draws > 0) {
            progress.put(player.getUUID() + "/" + quote.id, misses);
            setDirty();
        }
        SilenceTurrets.LOGGER.info("Supply trade {} player={} pool={} action={} index={} quantity={} results={} misses={}",
                quote.token, player.getUUID(), quote.id, r.action, r.index, r.quantity, results, misses);
        return r.action == RECYCLE ? "sold" : r.action == BUY ? "bought" : "received";
    }

    private static boolean insert(ItemStack[] slots, ItemStack output) {
        for (var stack : slots) {
            if (!ItemStack.isSameItemSameComponents(stack, output)) continue;
            int moved = Math.min(output.getCount(), Math.max(0, stack.getMaxStackSize() - stack.getCount()));
            stack.grow(moved);
            output.shrink(moved);
            if (output.isEmpty()) return true;
        }
        for (int i = 0; i < slots.length; i++) {
            if (slots[i].isEmpty()) {
                slots[i] = output;
                return true;
            }
        }
        return false;
    }
}
