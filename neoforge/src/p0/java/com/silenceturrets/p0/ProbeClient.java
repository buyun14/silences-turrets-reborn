package com.silenceturrets.p0;

import com.silenceturrets.SilenceTurrets;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.util.FileUtil;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = SilenceTurrets.MOD_ID, dist = Dist.CLIENT)
public final class ProbeClient {
    private static final int W = 96, H = 54;
    private static final int[] COLORS = {0xff160e18, 0xffad4944, 0xffffdb77, 0xff626477};
    private final int[] pixels = new int[W * H];
    private boolean requested, closed, moved, turned;
    private int ticks, frames, renders, sequence, firstHash, restored;
    private RemoteProbe.Frame frame;
    private final int observerPort = Integer.getInteger("turrets.p0.observer", 0);

    public ProbeClient(IEventBus bus) {
        bus.addListener(this::layers);
        bus.addListener(this::register);
        NeoForge.EVENT_BUS.addListener(this::tick);
    }

    private void layers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(SilenceTurrets.id("p0_view"), (g, dt) -> draw(g));
    }

    private void register(RegisterClientPayloadHandlersEvent event) {
        event.register(RemoteProbe.Frame.TYPE, (f, ctx) -> ctx.enqueueWork(() -> receive(f)));
    }

    private void receive(RemoteProbe.Frame f) {
        if (observerPort > 0) throw new IllegalStateException("P0 private frame leaked to observer");
        if (!requested || closed || (frame != null && frame.session() != f.session())) return;
        if (f.ack() == -1) {
            frame = null;
            Arrays.fill(pixels, 0);
            closed = true;
            return;
        }
        frame = f;
        project(f);
        int hash = Arrays.hashCode(pixels);
        if (++frames == 1) firstHash = hash;
        moved |= f.z() > 6 && hash != firstHash;
        turned |= f.yaw() == 90 && f.x() < 7 && hash != firstHash;
        if (frames % 10 == 1) System.out.printf("P0 frame=%d ack=%d x=%.2f z=%.2f yaw=%.0f hash=%x%n",
                frames, f.ack(), f.x(), f.z(), f.yaw(), hash);
    }

    private void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (observerPort > 0) {
            if (!requested && mc.gui.screen() instanceof TitleScreen title) {
                requested = true;
                String address = "127.0.0.1:" + observerPort;
                ConnectScreen.startConnecting(title, mc, ServerAddress.parseString(address),
                        new ServerData("P0 observer", address, ServerData.Type.OTHER), false, null);
            }
            if (mc.player != null && ++ticks == 20) {
                ClientPacketDistributor.sendToServer(new RemoteProbe.Control(0, -1, 0, 0));
                System.out.println("P0 observer ready");
            }
            if (ticks > 20 && mc.player == null) {
                System.out.println("P0 observer disconnected, no private frames, ticks=" + ticks);
                mc.stop();
            }
            return;
        }
        if (!requested && mc.gui.screen() instanceof TitleScreen) {
            requested = true;
            try {
                var folder = FileUtil.findAvailableName(mc.getLevelSource().getBaseDir(), RemoteProbe.WORLD, "");
                var settings = new LevelSettings(RemoteProbe.WORLD, GameType.CREATIVE,
                        LevelSettings.DifficultySettings.DEFAULT, true, WorldDataConfiguration.DEFAULT);
                mc.createWorldOpenFlows().createFreshLevel(folder, settings,
                        new WorldOptions(20261008L, true, false), WorldPresets::createNormalWorldDimensions, mc.gui.screen());
            } catch (Exception ex) {
                throw new IllegalStateException(ex);
            }
        }
        if (mc.player == null || mc.level == null || !requested) return;
        if (++ticks > 2400) throw new IllegalStateException("P0 timeout");
        if (frame == null && !closed) return;
        if (mc.level.dimension() != Level.OVERWORLD || mc.getCameraEntity() != mc.player)
            throw new IllegalStateException("P0 body camera lost");
        if (closed) {
            if (++restored != 8) return;
            if (!moved || !turned || renders < 2 || sequence < 100)
                throw new IllegalStateException("P0 incomplete movement, projection or close");
            System.out.println("P0 PASS frames=" + frames + " renders=" + renders + " body=overworld");
            mc.stop();
            return;
        }
        if (sequence >= 140) return;
        int n = ++sequence;
        int forward = (n >= 12 && n < 50) || (n >= 77 && n < 115) ? 1 : 0;
        ClientPacketDistributor.sendToServer(new RemoteProbe.Control(frame.session(),
                n == 140 ? Integer.MAX_VALUE : n, forward, n >= 65 ? 90 : 0));
    }

    // Fixed test volume. Project the latest server snapshot without switching Minecraft.level.
    private void project(RemoteProbe.Frame f) {
        double a = Math.toRadians(f.yaw()), s = Math.sin(a), c = Math.cos(a);
        for (int v = 0; v < H; v++) for (int u = 0; u < W; u++) {
            double right = (u + .5 - W / 2) / (W / 2);
            double up = (H / 2 - v - .5) / (W / 2);
            int color = COLORS[0];
            for (double d = .05; d < 24; d += .08) {
                int x = (int)Math.floor(f.x() + d * (-s - c * right));
                int y = (int)Math.floor(f.y() + d * up);
                int z = (int)Math.floor(f.z() + d * (c - s * right));
                if (x < 0 || x >= 16 || y < 0 || y >= 8 || z < 0 || z >= 16) break;
                int id = f.blocks()[x + z * 16 + y * 256] & 255;
                if (id == 0) continue;
                int base = COLORS[id];
                int shade = id == 2 ? 255 : (int)(240 - d * 6) - ((x + y + z) & 1) * 25;
                color = 0xff000000 | (((base & 0xff00ff) * shade >>> 8) & 0xff00ff)
                        | (((base & 0xff00) * shade >>> 8) & 0xff00);
                break;
            }
            pixels[v * W + u] = color;
        }
    }

    private void draw(GuiGraphicsExtractor g) {
        if (frame == null) return;
        renders++;
        var mc = Minecraft.getInstance();
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        for (int y = 0; y < H; y++) for (int x = 0; x < W;) {
            int start = x, color = pixels[y * W + x++];
            while (x < W && pixels[y * W + x] == color) x++;
            g.fill(start * w / W, y * h / H, x * w / W, (y + 1) * h / H, color);
        }
        g.text(mc.font, "P0  NETHER  /  ACK " + frame.ack(), 6, 6, 0xffffffff, true);
    }
}
