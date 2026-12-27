package com.silenceturrets.client.drone;

import com.silenceturrets.client.ui.TacticalButton;
import com.silenceturrets.client.ui.TurretUiPrimitives;
import com.silenceturrets.drone.DroneFleet;
import com.silenceturrets.drone.DroneOrder;
import com.silenceturrets.platform.Services;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import static com.silenceturrets.client.ui.TurretUiTheme.*;
import static com.silenceturrets.drone.DroneFleet.msg;

public final class DroneFleetScreen extends Screen {
    private static final int W = 306, H = 196, SIZE = 3;
    private final DroneFleet.Page page;
    private int first;
    private int selecting;

    private DroneFleetScreen(DroneFleet.Page page, int first) {
        super(msg("title", page.rows().size(), com.silenceturrets.drone.CompanionDroneManager.DEFAULT_MAX_PODS_PER_PLAYER));
        this.page = page;
        this.first = first >= page.rows().size() ? 0 : first;
    }

    public static void open() {
        Services.PLATFORM.sendToServer(new DroneFleet.Request(0, DroneFleet.OPEN));
    }

    public static void receive(DroneFleet.Page page) {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return;
        int offset = mc.screen instanceof DroneFleetScreen old ? old.first : 0;
        mc.setScreen(new DroneFleetScreen(page, offset));
    }

    private void request(int action) {
        Services.PLATFORM.sendToServer(new DroneFleet.Request(page.token(), action));
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override protected void init() {
        int x = (width-W)/2, y = (height-H)/2;
        if (page.rows().size() > SIZE)
            addRenderableWidget(new TacticalButton(x+198, y+5, 38, 14, Component.literal(">>"), ACCENT_CYAN, () -> {
                selecting = 0;
                first = first + SIZE >= page.rows().size() ? 0 : first + SIZE;
                rebuildWidgets();
            }));
        addRenderableWidget(new TacticalButton(x+240, y+5, 58, 14, msg("reload"), ACCENT_CYAN, DroneFleetScreen::open));
        for (int i = first; i < Math.min(first+SIZE, page.rows().size()); i++) {
            int number = i + 1;
            int top = y+22+(i-first)*39;
            var row = page.rows().get(i);
            if (selecting == number) {
                for (var order : DroneOrder.values()) {
                    var choice = addRenderableWidget(new TacticalButton(x+8+order.id()*97, top+18, 94, 17,
                            order.displayName(), ACCENT_CYAN, () -> Services.PLATFORM.sendToServer(
                                    new DroneFleet.Request(page.token(), number, order.id()))));
                    choice.active = order.id() != row.order();
                }
            }
            addRenderableWidget(new TacticalButton(x+240, top+2, 58, 16,
                    selecting == number ? Component.literal("×") : msg("order"), ACCENT_CYAN, () -> {
                selecting = selecting == number ? 0 : number;
                rebuildWidgets();
            })).active = row.status().isEmpty();
            if (selecting == number) continue;
            var button = addRenderableWidget(new TacticalButton(x+240, top+20, 58, 16,
                    msg("recall"), ACCENT_GREEN, () -> request(number)));
            String status = page.rows().get(i).status();
            button.active = status.isEmpty() || status.equals("loading");
        }
        addRenderableWidget(new TacticalButton(x+8, y+166, 142, 20, msg("all"), ACCENT_CYAN,
                () -> request(DroneFleet.ALL))).active = !page.rows().isEmpty();
        addRenderableWidget(new TacticalButton(x+156, y+166, 142, 20, msg("recover"), ACCENT_ORANGE,
                () -> request(DroneFleet.RECOVER)));
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        int x = (width-W)/2, y = (height-H)/2;
        TurretUiPrimitives.drawPanel(g, x, y, W, H, ACCENT_CYAN, 1f);
        g.drawString(font, title, x+10, y+8, ACCENT_CYAN, false);
        if (page.rows().isEmpty()) g.drawString(font, msg("empty"), x+10, y+72, TEXT_PRIMARY, false);
        for (int i = first; i < Math.min(first+SIZE, page.rows().size()); i++) {
            var row = page.rows().get(i);
            int top = y+22+(i-first)*39;
            TurretUiPrimitives.drawDivider(g, x+8, top, W-16);
            g.drawString(font, font.plainSubstrByWidth(row.label(i+1).getString(), 226), x+10, top+7,
                    row.status().isEmpty() ? TEXT_PRIMARY : ACCENT_ORANGE, false);
            if (selecting == i+1) continue;
            g.drawString(font, font.plainSubstrByWidth(row.location(), 226), x+10, top+21, ACCENT_CYAN, false);
        }
        TurretUiPrimitives.drawDivider(g, x+8, y+140, W-16);
        g.drawString(font, font.plainSubstrByWidth(msg(page.result(), page.count()).getString(), W-20),
                x+10, y+149, ACCENT_GOLD, false);
        super.render(g, mx, my, partial);
    }
}
