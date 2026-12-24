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
        if (mc.gui.screen() instanceof WorkstationTerminalScreen screen && clicks < 3) {
            String key = switch (clicks) { case 0 -> "open"; case 1 -> "ten"; default -> "skip"; };
            String label = Component.translatable("supply.silence_turrets." + key, 40).getString();
            for (var child : screen.children()) {
                if (child instanceof TacticalButton button && button.getMessage().getString().equals(label)) {
                    button.onPress(null);
                    if (++clicks == 3) skipped = true;
                    break;
                }
            }
        }
        if (skipped && Services.PLATFORM.isModLoaded("fzzy_config")) {
            if (mc.gui.screen() instanceof WorkstationTerminalScreen screen && clicks == 3) {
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
                check(p.getInventory().countItem(ModContent.COIN.get()) == 24, "client charged once");
                System.out.println("P6 PASS terminal, network ten draws and skip");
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
