package com.silenceturrets.client.drone;

import com.silenceturrets.drone.Flight;
import com.silenceturrets.drone.Flight.Mode;
import com.silenceturrets.drone.Flight.Pose;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.Util;

/** Local preferences and input ownership, scoped to one pilot session. */
public final class FlightControls {
    private static final Path FILE = Minecraft.getInstance().gameDirectory.toPath()
            .resolve("config/silence-turrets-flight.properties");
    private static final Properties prefs = new Properties();
    private static boolean loaded;
    private final String key;
    private final boolean fpv;
    private final float holdMs;
    private final float sensitivityX, sensitivityY;
    public Mode mode;
    public Pose pose;
    public boolean wheel, recovering, hover, resetThrottle;
    private long modeSince = -1, spaceSince = -1;
    private double mouseX, mouseY;
    private boolean heldHover, leveling;

    FlightControls(String model, Pose initial) {
        if (!loaded) {
            loaded = true;
            if (Files.exists(FILE)) {
                try (var in = Files.newInputStream(FILE)) { prefs.load(in); }
                catch (IOException | IllegalArgumentException e) { warn(e); }
            }
            prefs.putIfAbsent("fpvLayout", "false");
            prefs.putIfAbsent("sensitivityX", "1.0");
            prefs.putIfAbsent("sensitivityY", "1.0");
            prefs.putIfAbsent("invertX", "false");
            prefs.putIfAbsent("invertY", "false");
            prefs.putIfAbsent("holdMs", "300");
            if (!Files.exists(FILE)) save();
        }
        key = Minecraft.getInstance().player.getUUID() + "." + model;
        Mode fallback = switch (model) {
            case "scavenger_aura_drone", "medic_repair_drone" -> Mode.PRECISION;
            case "explorer_utility_drone" -> Mode.ASSIST;
            default -> Mode.SPORT;
        };
        mode = fallback;
        try { mode = Mode.valueOf(prefs.getProperty(key, prefs.getProperty("default." + model, fallback.name()))); }
        catch (IllegalArgumentException e) { warn(e); }
        var override = com.silenceturrets.client.ClientOptions.flight;
        holdMs = override != null ? override.holdMs() : net.minecraft.util.Mth.clamp(number("holdMs", 300), 100f, 1200f);
        fpv = override != null ? override.fpvLayout() : Boolean.parseBoolean(prefs.getProperty("fpvLayout"));
        sensitivityX = override != null ? override.sensitivityX() : sensitivity("X");
        sensitivityY = override != null ? override.sensitivityY() : sensitivity("Y");
        pose = initial;
    }

    private static void warn(Exception e) {
        System.getLogger("turrets.flight").log(System.Logger.Level.WARNING, "Flight preferences", e);
    }

    private static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            try (var out = Files.newOutputStream(FILE)) {
                prefs.store(out, "fpvLayout swaps yaw and roll. default.<model> = SPORT, PRECISION, ASSIST or ACRO");
            }
        } catch (IOException e) { warn(e); }
    }

    private static float number(String name, float fallback) {
        try {
            float value = Float.parseFloat(prefs.getProperty(name));
            return Float.isFinite(value) ? value : fallback;
        } catch (NumberFormatException e) { return fallback; }
    }

    private static float sensitivity(String axis) {
        return net.minecraft.util.Mth.clamp(number("sensitivity" + axis, 1), 0.05f, 8f)
                * (Boolean.parseBoolean(prefs.getProperty("invert" + axis)) ? -1 : 1);
    }

    void mouse(double dx, double dy) {
        if (wheel) {
            mouseX = net.minecraft.util.Mth.clamp(mouseX + dx, -160, 160);
            mouseY = net.minecraft.util.Mth.clamp(mouseY + dy, -160, 160);
            return;
        }
        if (recovering || leveling || spaceSince >= 0) return;
        float x = (float) dx * 0.15f * sensitivityX, y = (float) dy * 0.15f * sensitivityY;
        if (mode == Mode.ACRO) pose = pose.turn(fpv ? 0 : x, y, fpv ? x : 0);
        else pose = new Pose(Mth.wrapDegrees(pose.yaw() + x), Mth.clamp(pose.pitch() + y, -85f, 85f), pose.roll());
    }

    public int selected() {
        if (Math.hypot(mouseX, mouseY) < 12) return -1;
        return Math.abs(mouseX) > Math.abs(mouseY) ? (mouseX > 0 ? 1 : 3) : (mouseY > 0 ? 2 : 0);
    }

    void tick(Minecraft mc, int right) {
        long now = Util.getMillis();
        float threshold = holdMs;
        var button = DronePilotKeyMappings.KEY_MODE;
        while (button.consumeClick()) if (modeSince < 0) modeSince = now;
        if (modeSince >= 0 && button.isDown()) {
            wheel = now - modeSince >= threshold;
        } else if (modeSince >= 0) {
            int choice = wheel ? selected() : (mode.ordinal() + 1) % Mode.values().length;
            if (choice >= 0 && choice != mode.ordinal()) {
                recovering = mode == Mode.ACRO || recovering;
                leveling = false;
                mode = Mode.values()[choice];
                prefs.setProperty(key, mode.name());
                save();
            }
            wheel = false;
            mouseX = mouseY = 0;
            modeSince = -1;
        }
        boolean space = mode == Mode.ACRO && mc.options.keyJump.isDown();
        if (mode == Mode.ACRO && !space && mc.options.keyJump.consumeClick()) leveling = true;
        while (mc.options.keyJump.consumeClick()) {}
        if (space && spaceSince < 0) {
            spaceSince = now;
            leveling = true;
        }
        if (!space) spaceSince = -1;
        hover = space && now - spaceSince >= threshold;
        if (space || leveling || recovering) {
            pose = pose.level();
            if (pose.pitch() == 0 && pose.roll() == 0) leveling = recovering = false;
        } else if (mode == Mode.ACRO) {
            if (!wheel && !heldHover) pose = pose.turn(fpv ? right * 7 : 0, 0, fpv ? 0 : right * 12);
        } else {
            float bank = mode == Mode.ASSIST ? right * 24f : 0;
            pose = new Pose(pose.yaw(), pose.pitch(), Mth.lerp(0.25f, pose.roll(), bank));
        }
        resetThrottle = heldHover && !hover;
        heldHover = hover;
    }
}
