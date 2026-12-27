package com.silenceturrets.supply;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.registry.ModContent;
import java.util.*;
import com.silenceturrets.client.WorkstationTerminalScreen;
import com.silenceturrets.client.ui.TacticalButton;
import com.silenceturrets.network.OpenTerminalPayload;
import com.silenceturrets.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import static com.silenceturrets.supply.SupplyShop.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.FileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@Mod(value = SilenceTurrets.MOD_ID, dist = Dist.CLIENT)
public final class SupplySmoke {
    private volatile boolean done;
    private boolean started, tested;
    private int clicks, ticks;
    private volatile boolean skipped, configOpened;
    private int configFrames;
    private BlockPos pos;
    private final String world = "turrets-p6-" + UUID.randomUUID();

    public SupplySmoke() {
        NeoForge.EVENT_BUS.addListener(this::client);
        NeoForge.EVENT_BUS.addListener(this::server);
    }

    private void client(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (done) { mc.stop(); return; }
        if (mc.gui.screen() instanceof WorkstationTerminalScreen screen && clicks < 6) {
            int coins = mc.player.getInventory().countItem(ModContent.COIN.get());
            if (clicks == 3 && coins != 40 || clicks == 4 && coins != 48) return;
            String label = switch (clicks) {
                case 0 -> Component.translatable("supply.silence_turrets.open").getString();
                case 1 -> "×8";
                case 2 -> Component.translatable("supply.silence_turrets.buy", 24).getString();
                case 3 -> Component.translatable("supply.silence_turrets.sell", 8).getString();
                case 4 -> Component.translatable("supply.silence_turrets.ten", 40).getString();
                default -> Component.translatable("supply.silence_turrets.skip").getString();
            };
            for (var child : screen.children()) {
                if (child instanceof TacticalButton button && button.getMessage().getString().equals(label)) {
                    button.onPress(null);
                    if (++clicks == 6) skipped = true;
                    break;
                }
            }
        }
        if (skipped && Services.PLATFORM.isModLoaded("fzzy_config")) {
            if (mc.gui.screen() instanceof WorkstationTerminalScreen screen && clicks == 6) {
                for (var child : screen.children()) {
                    if (child instanceof TacticalButton b && b.getMessage().equals(Component.translatable("gui.silence_turrets.preferences"))) {
                        clicks++;
                        b.onPress(null);
                        break;
                    }
                }
            }
            if (mc.gui.screen()!=null && mc.gui.screen().getClass().getName().startsWith("me.fzzyhmstrs.") && ++configFrames==10) {
                System.out.println("P6 PASS Fzzy screen " + mc.gui.screen().getClass().getName());
                configOpened = true;
                // The config screen pauses the integrated server, so resume before checking the balance.
                mc.gui.setScreen(null);
            }
        }
        if (started || !(mc.gui.screen() instanceof TitleScreen)) return;
        started = true;
        if (Boolean.getBoolean("turrets.testFlightConfig")) {
            var prefs = com.silenceturrets.client.ClientOptions.flight;
            check(prefs != null && prefs.sensitivityX() == -2.5f && prefs.holdMs() == 450
                    && !com.silenceturrets.config.TurretConfig.enableGuiAnimations(), "Fzzy preferences");
            System.out.println("P6 PASS Fzzy flight and display settings");
        }
        try {
            {
                String folder = FileUtil.findAvailableName(mc.getLevelSource().getBaseDir(), world, "");
                var settings = new LevelSettings(world, GameType.CREATIVE, LevelSettings.DifficultySettings.DEFAULT,
                        true, WorldDataConfiguration.DEFAULT);
                mc.createWorldOpenFlows().createFreshLevel(folder, settings, new WorldOptions(20261008L, true, false),
                        WorldPresets::createNormalWorldDimensions, mc.gui.screen());
            }
        } catch (Exception ex) { throw new IllegalStateException(ex); }
    }

    private static void check(boolean condition, String what) {
        if (!condition) throw new AssertionError("P6 " + what);
    }

    private void server(ServerTickEvent.Post e) {
        var server = e.getServer();
        if (done || !world.equals(server.getWorldData().getLevelName())) return;
        var players = server.getPlayerList().getPlayers();
        if (players.size() != 1 || players.getFirst().tickCount < 60) return;
        ServerPlayer p = players.getFirst();
        ServerLevel level = server.overworld();
        if (tested) {
            check(++ticks < 300, "terminal timeout");
            if (skipped && ticks > 20 && (!Services.PLATFORM.isModLoaded("fzzy_config") || configOpened)) {
                check(p.getInventory().countItem(ModContent.COIN.get()) == 8, "client charged once");
                System.out.println("P6 PASS terminal batch buy and sell, network ten draws and skip");
                done = true;
            }
            return;
        }
        tested = true;
        var original = SupplyPool.current();
        check(original.size() == (Services.PLATFORM.isModLoaded("unbound") ? 4 : 3), "catalog " + original.keySet());
        pos = p.blockPosition().offset(2, 0, 0);
        check(process(new Request(pos.above(12), 0, OPEN, 0), p) == null, "distance");
        level.setBlockAndUpdate(pos, ModContent.TACTICAL_TERMINAL_BLOCK.get().defaultBlockState());
        var inv = p.getInventory();
        var coin = ModContent.COIN.get();
        inv.clearContent();
        var page = process(new Request(pos, 0, OPEN, 0), p);
        check(page.pages() == original.size(), "pages");
        page = act(p, page, TEN, 0);
        check(page.status().equals("funds") && page.misses()==0, "funds");
        for (int i = 1; i < 36; i++) inv.setItem(i, new ItemStack(Items.STONE,64));
        inv.setItem(0, new ItemStack(coin,64));
        page = act(p, page, TEN, 0);
        check(page.status().equals("full") && inv.countItem(coin)==64, "full");
        inv.clearContent();
        inv.setItem(0, new ItemStack(coin,64));
        for (int invalid : new int[] {-1, 0, 65, Integer.MAX_VALUE}) {
            page = process(new Request(pos, page.token(), BUY, 0, invalid), p);
            check(page.status().equals("changed") && inv.countItem(coin)==64, "bad quantity");
        }
        page = process(new Request(pos, page.token(), TEN, 0, 2), p);
        check(page.status().equals("changed") && page.misses()==0, "draw multiplier");
        page = process(new Request(pos, page.token(), BUY, 0, 64), p);
        check(page.status().equals("funds") && inv.countItem(coin)==64, "batch funds");
        inv.setItem(1, new ItemStack(coin,64));
        inv.setItem(2, new ItemStack(ModContent.REPAIR_SUPPLIES.get(), 63));
        for (int i=3; i<36; i++) inv.setItem(i, new ItemStack(Items.STONE,64));
        page = process(new Request(pos, page.token(), BUY, 0, 31), p);
        check(page.status().equals("full") && inv.countItem(coin)==128
                && inv.countItem(ModContent.REPAIR_SUPPLIES.get())==63, "partial fit rollback");
        inv.setItem(1, new ItemStack(coin,16));
        page = process(new Request(pos, page.token(), BUY, 0, 8), p);
        check(page.status().equals("bought") && inv.countItem(coin)==64
                && inv.countItem(ModContent.REPAIR_SUPPLIES.get())==79, "free small stack first");
        inv.setItem(1, new ItemStack(coin,64));
        inv.setItem(2, new ItemStack(ModContent.REPAIR_SUPPLIES.get(),63));
        var batch = new Request(pos, page.token(), BUY, 0, 64);
        page = process(batch, p);
        check(page.status().equals("bought") && inv.countItem(coin)==0
                && inv.countItem(ModContent.REPAIR_SUPPLIES.get())==191, "multi-stack buy");
        check(process(batch,p)==null, "batch replay");
        inv.clearContent();
        var material = ModContent.PILE_OF_MATERIALS.get();
        inv.setItem(0, new ItemStack(material,10));
        inv.setItem(1, new ItemStack(material,6));
        var custom = new ItemStack(material,5);
        custom.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("keep"));
        inv.setItem(2, custom);
        page = process(new Request(pos, page.token(), RECYCLE, 1, 17), p);
        check(page.status().equals("missing") && inv.countItem(material)==21 && inv.countItem(coin)==0, "plain only");
        page = process(new Request(pos, page.token(), RECYCLE, 1, 16), p);
        check(page.status().equals("sold") && inv.countItem(material)==5 && inv.getItem(2)==custom
                && inv.countItem(coin)==16 && page.misses()==0, "multi-stack recycle");
        inv.clearContent();
        for (int i=0; i<32; i++) inv.setItem(i, new ItemStack(ModContent.ENERGY_SHIELD.get()));
        page = process(new Request(pos, page.token(), RECYCLE, 4, 32), p);
        check(page.status().equals("sold") && inv.countItem(coin)==96 && inv.countItem(ModContent.ENERGY_SHIELD.get())==0,
                "multi-stack coin payout");
        for (int i=0; i<36; i++) check(inv.getItem(i).getCount()<=inv.getItem(i).getMaxStackSize(), "oversized stack");
        System.out.println("P6 PASS bulk rollback, split stacks, custom components, replay, quantity limits");
        inv.clearContent();
        inv.setItem(0, new ItemStack(coin,64));
        var prior = page;
        page = act(p, page, BUY, 0);
        check(inv.countItem(coin)==62 && inv.countItem(ModContent.REPAIR_SUPPLIES.get())==2, "buy");
        check(act(p, prior, BUY, 0)==null && inv.countItem(coin)==62, "replay");
        page = act(p, page, BUY, 1);
        page = act(p, page, RECYCLE, 1);
        check(inv.countItem(coin)==60 && inv.countItem(ModContent.PILE_OF_MATERIALS.get())==0, "recycle");
        page = act(p, page, RECYCLE, 1);
        check(page.status().equals("missing"), "empty sale");
        check(!SupplyPool.fair(page.pool().get(), Map.of(SilenceTurrets.id("pile_of_materials"), 3)), "arbitrage");
        System.out.println("P6 PASS pools="+page.pages()+" buy, recycle, replay, full, funds, pricing");

        var test = new SupplyPool("test", 1, 3, List.of(
                new SupplyPool.Entry(SilenceTurrets.id("repair_supplies"), 1, 100000, 0, 0, 0),
                new SupplyPool.Entry(SilenceTurrets.id("power_chip_1"), 1, 1, 2, 0, 0)), "");
        var pools = new LinkedHashMap<>(original);
        pools.put(pools.keySet().iterator().next(), test);
        SupplyPool.catalog = pools;
        page = act(p, page, SINGLE, 0);
        check(page.status().equals("changed") && inv.countItem(coin)==60, "reload");
        for (int i = 0; i < 12 && page.misses()!=2; i++) page = act(p, page, SINGLE, 0);
        check(page.misses()==2, "near guarantee");
        page = act(p, page, NEXT, 0);
        check(page.misses()==0, "other pool");
        page = act(p, page, PREV, 0);
        check(page.misses()==2, "preserved");
        page = act(p, page, TEN, 0);
        int misses = 2;
        check(page.rewards().size()==10, "ten");
        for (int roll : page.rewards()) {
            if (misses==2) check(roll==1, "forced gold");
            misses = roll==1 ? 0 : misses+1;
        }
        check(misses==page.misses(), "mid-ten reset");
        SupplyPool.catalog = original;
        System.out.println("P6 PASS reload, independent pity and ten-draw sequence "+page.rewards());
        inv.clearContent();
        inv.setItem(0, new ItemStack(coin,64));
        OpenTerminalPayload.send(p, OpenTerminalPayload.TAB_SHOP, pos);
    }

    private Page act(ServerPlayer p, Page page, int action, int index) {
        return process(new Request(pos, page.token(), action, index), p);
    }
}
