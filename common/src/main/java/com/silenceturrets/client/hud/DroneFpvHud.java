package com.silenceturrets.client.hud;

import com.silenceturrets.client.drone.ClientDronePilotManager;
import com.silenceturrets.client.ui.TurretUiPrimitives;
import com.silenceturrets.client.ui.TurretUiTheme;
import com.silenceturrets.drone.DroneDefinition;
import com.silenceturrets.drone.DronePilotManager;
import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.network.DronePilotStatePayload;
import com.silenceturrets.network.DroneSonarPulsePayload;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Tactical FPV video-link HUD overlay rendered with zero extra world passes:
 * viewfinder brackets, signal strength & weak-signal static,
 * dynamic rangefinder crosshair, body-under-attack crimson alert, and telemetry strips.
 */
public final class DroneFpvHud {
    private DroneFpvHud() {
    }

    public static void render(GuiGraphics g, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        Entity entity = ClientDronePilotManager.cameraTarget();
        if (!(entity instanceof CompanionDroneEntity drone) || !drone.isAlive()) {
            return;
        }

        DronePilotStatePayload state = ClientDronePilotManager.telemetry();
        DroneDefinition def = drone.getDefinition();
        Font font = mc.font;
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        long now = Util.getMillis();

        int accent = 0xFF000000 | def.accentRgb();
        var controls = ClientDronePilotManager.controls;
        if (controls != null) {
            for (int i = 0; i < 4; i++) {
                if (!controls.wheel && i != controls.mode.ordinal()) continue;
                String label = Component.translatable("flight.silence_turrets." + i).getString();
                if (i == 3 && controls.mode.ordinal() == 3 && !controls.wheel)
                    label += "  " + Math.round(state.flight().throttle() * 50) + "%";
                int x = w / 2 + (controls.wheel ? (i == 1 ? 58 : i == 3 ? -58 : 0) : 0);
                int y = controls.wheel ? h / 2 + (i == 0 ? -40 : i == 2 ? 40 : 0) : h - 54;
                int half = font.width(label) / 2;
                boolean selected = controls.wheel && controls.selected() == i;
                g.fill(x - half - 5, y - 4, x + half + 5, y + 12, selected ? accent : 0xBB101827);
                g.drawString(font, label, x - half, y, selected ? 0xFF101827 : 0xFFFFFFFF, false);
            }
        }
        boolean shipHit = state.noticeCode() == DronePilotStatePayload.NOTICE_SHIP_HIT;
        boolean bodyDanger = state.bodyDangerTicks() > 0 || shipHit;
        boolean signalWeak = state.signalRatio() > 0.82F || state.outOfRangeTicks() > 0;

        // 1b. Explorer AR Sonar / Radar Markers
        renderSonarPings(g, mc, font, w, h, now);

        // 2. Weak signal edge interference blocks
        if (signalWeak) {
            float intensity = Mth.clamp((state.signalRatio() - 0.80F) / 0.25F, 0.2F, 1.0F);
            int seed = (int) (now / 65L);
            for (int i = 0; i < 16; i++) {
                int hash = (seed * 73856093) ^ (i * 19349663);
                int bx = (i % 2 == 0) ? (Math.abs(hash) % Math.max(16, w / 5)) : (w - (Math.abs(hash) % Math.max(16, w / 5)) - 22);
                int by = Math.abs(hash >> 5) % Math.max(1, h);
                int bw = 14 + (Math.abs(hash >> 9) % 28);
                int alpha = Math.round(intensity * (18 + (Math.abs(hash >> 12) % 34)));
                g.fill(bx, by, bx + bw, by + 2, (alpha << 24) | 0x9AD8FF);
            }
        }

        // 3. Channel-switch brief static flash
        long sinceSwitch = now - ClientDronePilotManager.channelSwitchMs();
        if (sinceSwitch >= 0L && sinceSwitch < 220L) {
            float f = 1.0F - sinceSwitch / 220.0F;
            int a = Math.round(f * 65.0F);
            g.fill(0, 0, w, h, (a << 24) | 0x102030);
            int barY = (int) ((now % 220L) / 220.0 * h);
            g.fill(0, barY, w, barY + 6, (Math.round(f * 110.0F) << 24) | 0x4EE2EC);
        }

        // 4. Outer electronic viewfinder L-brackets
        int margin = 16;
        int bracketCol = TurretUiTheme.withAlpha(bodyDanger ? TurretUiTheme.ACCENT_RED : accent, 0.78F);
        TurretUiPrimitives.drawCorners(g, margin, margin, w - margin * 2, h - margin * 2, 18, bracketCol);

        // 5. Flashing crimson perimeter when pilot's physical body is attacked
        if (bodyDanger) {
            float pulse = 0.45F + 0.45F * Mth.sin(now * 0.018F);
            int edgeCol = TurretUiTheme.withAlpha(TurretUiTheme.ACCENT_RED, pulse);
            g.fill(0, 0, w, 4, edgeCol);
            g.fill(0, h - 4, w, h, edgeCol);
            g.fill(0, 4, 4, h - 4, edgeCol);
            g.fill(w - 4, 4, w, h - 4, edgeCol);
        }

        // 6. Top telemetry bar
        int topW = Math.min(w - 40, 340);
        int topH = 26;
        int topX = (w - topW) / 2;
        int topY = 10;
        TurretUiPrimitives.drawPanel(g, topX, topY, topW, topH, bodyDanger ? TurretUiTheme.ACCENT_RED : accent, 0.86F);

        String title = font.plainSubstrByWidth(drone.getDisplayName().getString(), 112);
        g.drawString(font, title, topX + 8, topY + 5, TurretUiTheme.TEXT_PRIMARY, false);

        // Channel pill indicator
        String chText = String.format("CH-%d/%d", state.channelIndex() + 1, Math.max(1, state.channelCount()));
        int chW = font.width(chText) + 8;
        int chX = topX + 8 + font.width(title) + 6;
        g.fill(chX, topY + 4, chX + chW, topY + 14, TurretUiTheme.withAlpha(accent, 0.25F));
        TurretUiPrimitives.drawOutline(g, chX, topY + 4, chW, 10, TurretUiTheme.withAlpha(accent, 0.75F));
        g.drawString(font, chText, chX + 4, topY + 5, accent, false);

        // Distance, altitude & 5-bar signal strength on the right
        double dist = Math.sqrt(drone.distanceToSqr(mc.player));
        int maxR = Math.round(Math.max(1.0F, state.maxSignalRange()));
        String telemetryLine = drone.level() != mc.level ? String.format("Y%.0f · %s", drone.getY(), drone.level().dimension().location().getPath()) : String.format("ALT Y%.0f · %.0f/%dm", drone.getY(), dist, maxR);
        int lineColor = signalWeak ? TurretUiTheme.ACCENT_RED : TurretUiTheme.TEXT_SECONDARY;
        g.drawString(font, telemetryLine, topX + 8, topY + 15, lineColor, false);

        int sigBarsX = topX + topW - 34;
        int sigBarsY = topY + 14;
        int filledBars = state.outOfRangeTicks() > 0 ? 0
                : Mth.clamp(5 - (int) Math.floor(state.signalRatio() * 4.2F), 1, 5);
        int barCol = signalWeak ? TurretUiTheme.ACCENT_RED : (state.signalRatio() > 0.65F ? TurretUiTheme.ACCENT_GOLD : TurretUiTheme.ACCENT_GREEN);
        for (int b = 0; b < 5; b++) {
            int bh = 4 + b * 2;
            int bx = sigBarsX + b * 5;
            int by = sigBarsY + (10 - bh);
            g.fill(bx, by, bx + 3, by + bh, b < filledBars ? barCol : 0x553A4860);
        }
        if (state.nightVision()) {
            Component nvTag = Component.translatable("hud.silence_turrets.fpv.nv_on");
            g.drawString(font, nvTag, sigBarsX - font.width(nvTag) - 6, topY + 5, TurretUiTheme.ACCENT_GREEN, false);
        }

        // 7. Center dynamic reticle + live rangefinder
        int cx = w / 2;
        int cy = h / 2;
        int rCol = TurretUiTheme.withAlpha(accent, 0.90F);
        int gap = 7;
        int arm = 8;
        g.fill(cx - gap - arm, cy, cx - gap, cy + 1, rCol);
        g.fill(cx + gap + 1, cy, cx + gap + 1 + arm, cy + 1, rCol);
        g.fill(cx, cy - gap - arm, cx + 1, cy - gap, rCol);
        g.fill(cx, cy + gap + 1, cx + 1, cy + gap + 1 + arm, rCol);
        g.fill(cx, cy, cx + 1, cy + 1, TurretUiTheme.TEXT_PRIMARY);

        // Live optical rangefinder distance readout under reticle
        Vec3 eye = ClientDronePilotManager.prediction.position().add(0.0, 0.34, 0.0);
        Vec3 look = Vec3.directionFromRotation(ClientDronePilotManager.pilotPitch(), ClientDronePilotManager.pilotYaw());
        BlockHitResult bhr = drone.level().clip(new ClipContext(eye, eye.add(look.scale(64.0)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, drone));
        if (bhr.getType() == HitResult.Type.BLOCK) {
            double rng = eye.distanceTo(bhr.getLocation());
            String rngStr = String.format("%.1fm", rng);
            g.drawString(font, rngStr, cx - font.width(rngStr) / 2, cy + gap + 12,
                    TurretUiTheme.withAlpha(TurretUiTheme.TEXT_PRIMARY, 0.80F), false);
        }

        // 7b. Remote mining laser progress gauge (Scavenger drone)
        if (state.miningProgress() > 0.01F) {
            int mw = 106;
            int mx = cx - mw / 2;
            int my = cy + gap + 24;
            int pct = Math.round(Mth.clamp(state.miningProgress(), 0.0F, 1.0F) * 100.0F);
            Component mineLabel = Component.translatable("hud.silence_turrets.fpv.mining_label",
                    pct, state.miningTier() >= 3 ? "T3" : "T2");
            g.fill(mx - 4, my - 2, mx + mw + 4, my + 16, TurretUiTheme.withAlpha(0x0A0E18, 0.78F));
            TurretUiPrimitives.drawOutline(g, mx - 4, my - 2, mw + 8, 18, TurretUiTheme.withAlpha(accent, 0.75F));
            g.drawString(font, mineLabel, cx - font.width(mineLabel) / 2, my, accent, false);
            TurretUiPrimitives.drawSegmentedGauge(g, mx, my + 10, mw, 4, 16, state.miningProgress(), accent, 0x442E3B52);
        }

        // 7c. Scavenger onboard cargo bay side panel
        String defPath = def.id().getPath();
        if (state.cargoMaxSlots() > 0) {
            int cw = 108;
            int ch = 40;
            int cxPanel = w - margin - cw - 6;
            int cyPanel = h / 2 - ch / 2;
            boolean cargoFull = state.cargoUsedSlots() >= state.cargoMaxSlots();
            int cargoAccent = cargoFull ? TurretUiTheme.ACCENT_GOLD : accent;
            TurretUiPrimitives.drawPanel(g, cxPanel, cyPanel, cw, ch, cargoAccent, 0.84F);
            Component cargoTitle = Component.translatable("hud.silence_turrets.fpv.cargo_title",
                    state.cargoUsedSlots(), state.cargoMaxSlots());
            g.drawString(font, cargoTitle, cxPanel + 7, cyPanel + 5, TurretUiTheme.TEXT_PRIMARY, false);
            String tierBadge = state.miningTier() >= 3 ? "T3" : "T2";
            g.drawString(font, tierBadge, cxPanel + cw - 7 - font.width(tierBadge), cyPanel + 5, cargoAccent, false);
            float fillRatio = state.cargoUsedSlots() / (float) Math.max(1, state.cargoMaxSlots());
            TurretUiPrimitives.drawSegmentedGauge(g, cxPanel + 7, cyPanel + 17, cw - 14, 5, 12,
                    fillRatio, cargoAccent, 0x442E3B52);
            Component subLine = cargoFull
                    ? Component.translatable("hud.silence_turrets.fpv.cargo_full")
                    : Component.literal(state.cargoItemCount() + " items");
            g.drawString(font, subLine, cxPanel + 7, cyPanel + 26,
                    cargoFull ? TurretUiTheme.ACCENT_GOLD : TurretUiTheme.TEXT_SECONDARY, false);
        }

        // 8. Connection handshake, signal warning, or body-under-attack banner
        long sinceConnect = now - ClientDronePilotManager.uplinkStartMs();
        if (bodyDanger) {
            Component alert = Component.translatable(shipHit && state.bodyDangerTicks() == 0
                    ? "station.silence_turrets.ship_hit" : "hud.silence_turrets.fpv.body_attack");
            drawCenterBanner(g, font, w, topY + topH + 8, alert, TurretUiTheme.ACCENT_RED);
        } else if (state.outOfRangeTicks() > 0) {
            float secsLeft = Math.max(0.0F, (DronePilotManager.OUT_OF_RANGE_DISCONNECT_TICKS - state.outOfRangeTicks()) / 20.0F);
            Component alert = Component.translatable("hud.silence_turrets.fpv.out_of_range", String.format("%.1f", secsLeft));
            drawCenterBanner(g, font, w, topY + topH + 8, alert, TurretUiTheme.ACCENT_RED);
        } else if (signalWeak) {
            Component alert = Component.translatable("hud.silence_turrets.fpv.signal_weak");
            drawCenterBanner(g, font, w, topY + topH + 8, alert, TurretUiTheme.ACCENT_GOLD);
        } else if (sinceConnect >= 0L && sinceConnect < 1100L) {
            Component alert = Component.translatable("hud.silence_turrets.fpv.uplink", state.channelIndex() + 1);
            drawCenterBanner(g, font, w, topY + topH + 8, alert, accent);
        }

        // 9. Bottom status strip (drone HP + secondary cooldown + compact controls)
        int botW = Math.min(w - 40, 390);
        int botH = 26;
        int botX = (w - botW) / 2;
        int botY = h - botH - 12;
        TurretUiPrimitives.drawPanel(g, botX, botY, botW, botH, accent, 0.84F);

        float hpRatio = drone.getMaxHealth() > 0.0F ? drone.getHealth() / drone.getMaxHealth() : 0.0F;
        int hpCol = TurretUiTheme.healthColor(hpRatio);
        TurretUiPrimitives.drawSegmentedGauge(g, botX + 8, botY + 6, 110, 4, 20, hpRatio, hpCol, 0x442E3B52);
        String hpText = String.format("%.0f/%.0f", drone.getHealth(), drone.getMaxHealth());
        g.drawString(font, hpText, botX + 123, botY + 4, hpCol, false);

        // Secondary / Special ability readiness meter
        boolean isExplorer = "explorer_utility_drone".equals(defPath);
        float readyRatio = isExplorer
                ? 1.0F - Mth.clamp(state.specialCooldownRatio(), 0.0F, 1.0F)
                : 1.0F - Mth.clamp(state.secondaryCooldownRatio(), 0.0F, 1.0F);
        int secCol = readyRatio >= 0.99F ? accent : TurretUiTheme.TEXT_MUTED;
        TurretUiPrimitives.drawSegmentedGauge(g, botX + botW - 118, botY + 6, 62, 4, 12, readyRatio, secCol, 0x442E3B52);
        Component rmbTag = isExplorer
                ? Component.translatable(readyRatio >= 0.99F ? "hud.silence_turrets.fpv.sonar_rdy" : "hud.silence_turrets.fpv.sonar_cd")
                : Component.literal(readyRatio >= 0.99F ? "RMB RDY" : "RMB CD");
        g.drawString(font, rmbTag, botX + botW - 52, botY + 4, secCol, false);

        String keysKey = switch (defPath) {
            case "explorer_utility_drone" -> "hud.silence_turrets.fpv.keys.explorer";
            case "scavenger_aura_drone" -> "hud.silence_turrets.fpv.keys.scavenger";
            default -> "hud.silence_turrets.fpv.keys";
        };
        Component keys = Component.translatable(keysKey);
        String clippedKeys = font.plainSubstrByWidth(keys.getString(), botW - 16);
        g.drawString(font, clippedKeys, botX + (botW - font.width(clippedKeys)) / 2, botY + 15, TurretUiTheme.TEXT_SECONDARY, false);
    }

    private static void renderSonarPings(GuiGraphics g, Minecraft mc, Font font, int w, int h, long now) {
        List<DroneSonarPulsePayload.SonarPing> pings = ClientDronePilotManager.activeSonarPings();
        long expireMs = ClientDronePilotManager.sonarExpireMs();
        drawContacts(g, mc, font, w, h, ClientDronePilotManager.contacts(), 1f);
        if (pings.isEmpty() || now >= expireMs) {
            return;
        }
        float fade = Mth.clamp((expireMs - now) / 1200.0F, 0.0F, 1.0F);
        drawContacts(g, mc, font, w, h, pings, fade);
    }

    private static void drawContacts(GuiGraphics g, Minecraft mc, Font font, int w, int h,
                                      List<DroneSonarPulsePayload.SonarPing> pings, float fade) {
        Vec3 camPos = mc.gameRenderer.getMainCamera().getPosition();
        Vec3 camFwd = Vec3.directionFromRotation(ClientDronePilotManager.pilotPitch(), ClientDronePilotManager.pilotYaw());
        int margin = 18;
        for (DroneSonarPulsePayload.SonarPing ping : pings) {
            Vec3 worldPos = new Vec3(ping.x(), ping.y(), ping.z());
            Vec3 rel = worldPos.subtract(camPos);
            double dist = rel.length();
            if (dist < 0.8 || rel.normalize().dot(camFwd) <= 0.15) {
                continue;
            }
            var eye = rel.toVector3f().rotate(new org.joml.Quaternionf(mc.gameRenderer.getMainCamera().rotation()).conjugate());
            if (eye.z >= 0) continue;
            var projected = mc.gameRenderer.getProjectionMatrix(mc.options.fov().get()).transformProject(eye);
            Vec3 ndc = new Vec3(projected.x, projected.y, projected.z);
            if (!Double.isFinite(ndc.x) || !Double.isFinite(ndc.y)) {
                continue;
            }
            int sx = Math.round((float) ((ndc.x * 0.5 + 0.5) * w));
            int sy = Math.round((float) ((0.5 - ndc.y * 0.5) * h));
            if (sx < margin || sx > w - margin || sy < margin || sy > h - margin) {
                continue;
            }
            int baseColor = switch (ping.kind()) {
                case DroneSonarPulsePayload.KIND_HOSTILE -> 0xFFFF4D5E;
                case DroneSonarPulsePayload.KIND_ORE_RARE -> 0xFF42F5FF;
                case DroneSonarPulsePayload.KIND_ORE_COMMON -> 0xFFFFC94A;
                default -> 0xFFC084FC;
            };
            int col = TurretUiTheme.withAlpha(baseColor, 0.88F * fade);
            TurretUiPrimitives.drawCorners(g, sx - 5, sy - 5, 11, 11, 3, col);
            g.fill(sx, sy, sx + 1, sy + 1, col);
            String distStr = String.format("%.0fm", dist);
            if (dist <= 18.0 && ping.label() != null && !ping.label().isEmpty()) {
                String shortLbl = font.plainSubstrByWidth(ping.label(), 54);
                g.drawString(font, shortLbl, sx - font.width(shortLbl) / 2, sy - 14, col, false);
            }
            g.drawString(font, distStr, sx - font.width(distStr) / 2, sy + 7, col, false);
        }
    }

    private static void drawCenterBanner(GuiGraphics g, Font font, int screenW, int y, Component text, int color) {
        int bw = font.width(text) + 16;
        int bx = (screenW - bw) / 2;
        g.fill(bx, y, bx + bw, y + 14, TurretUiTheme.withAlpha(0x0A0E18, 0.85F));
        TurretUiPrimitives.drawOutline(g, bx, y, bw, 14, TurretUiTheme.withAlpha(color, 0.9F));
        g.drawString(font, text, bx + 8, y + 3, color, false);
    }
}
