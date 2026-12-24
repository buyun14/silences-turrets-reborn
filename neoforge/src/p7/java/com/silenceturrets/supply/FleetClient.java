package com.silenceturrets.supply;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.client.drone.ClientDronePilotManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = SilenceTurrets.MOD_ID, dist = Dist.CLIENT)
public final class FleetClient {
    private boolean started, joined, rendered, restored;
    private int frames;

    public FleetClient() { NeoForge.EVENT_BUS.addListener(this::client); }

    private void client(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.player != null) joined = true;
        if (joined && mc.player == null) { mc.stop(); return; }
        var d = ClientDronePilotManager.cameraTarget();
        if (d != null && mc.getCameraEntity() == d && d.level() != mc.level) {
            if (mc.level.dimension() != Level.NETHER || d.level().dimension() != Level.OVERWORLD)
                throw new AssertionError("P7 wrong scene");
            mc.options.keyUp.setDown(++frames <= 24);
            if (!rendered && frames > 30 && mc.levelExtractor.countRenderedSections() > 0) {
                rendered = true;
                System.out.println("P7 PASS remote sections");
            }
        } else if (rendered && !restored && mc.player != null && mc.getCameraEntity() == mc.player) {
            restored = true;
            System.out.println("P7 PASS restored frames=" + frames);
        }
        if (started || !(mc.gui.screen() instanceof TitleScreen title)) return;
        started = true;
        String address = "127.0.0.1:" + Integer.getInteger("turrets.p7.port");
        ConnectScreen.startConnecting(title, mc, ServerAddress.parseString(address),
                new ServerData("P7", address, ServerData.Type.OTHER), false, null);
    }
}
