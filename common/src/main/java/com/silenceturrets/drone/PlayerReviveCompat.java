package com.silenceturrets.drone;

import com.silenceturrets.SilenceTurrets;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Zero-hard-dependency reflection bridge for the optional PlayerRevive mod
 * (team.creative.playerrevive). Allows Medic Repair Drones to detect downed/bleeding
 * players, pause their bleed-out timer while channeling, smoothly fill PlayerRevive's
 * native HUD progress bar, and trigger PlayerRevive's official revive lifecycle.
 */
public final class PlayerReviveCompat {
    private static boolean initialized = false;
    private static boolean available = false;

    private static Method isBleedingMethod;
    private static Method getBleedingMethod;
    private static Method reviveMethod;
    private static Method sendUpdatePacketMethod;

    private static Field bleedingProgressField;
    private static Field bleedingTimeLeftField;
    private static Field configField;
    private static Field reviveSubConfigField;
    private static Field requiredProgressField;

    private PlayerReviveCompat() {
    }

    private static void ensureInit() {
        if (initialized) {
            return;
        }
        initialized = true;
        try {
            Class<?> serverCls = Class.forName("team.creative.playerrevive.server.PlayerReviveServer");
            isBleedingMethod = serverCls.getMethod("isBleeding", Player.class);
            getBleedingMethod = serverCls.getMethod("getBleeding", Player.class);
            reviveMethod = serverCls.getMethod("revive", Player.class);
            sendUpdatePacketMethod = serverCls.getMethod("sendUpdatePacket", Player.class);

            try {
                Class<?> bleedingCls = Class.forName("team.creative.playerrevive.cap.Bleeding");
                bleedingProgressField = bleedingCls.getDeclaredField("progress");
                bleedingProgressField.setAccessible(true);
                bleedingTimeLeftField = bleedingCls.getDeclaredField("timeLeft");
                bleedingTimeLeftField.setAccessible(true);
            } catch (Throwable ignored) {
                bleedingProgressField = null;
                bleedingTimeLeftField = null;
            }

            try {
                Class<?> mainCls = Class.forName("team.creative.playerrevive.PlayerRevive");
                configField = mainCls.getField("CONFIG");
                Class<?> cfgCls = configField.getType();
                reviveSubConfigField = cfgCls.getField("revive");
                requiredProgressField = reviveSubConfigField.getType().getField("requiredReviveProgress");
            } catch (Throwable ignored) {
                configField = null;
            }

            available = true;
            SilenceTurrets.LOGGER.info("Detected PlayerRevive: Medic Repair Drone auto-revive integration enabled.");
        } catch (ClassNotFoundException e) {
            available = false;
        } catch (Throwable t) {
            available = false;
            SilenceTurrets.LOGGER.warn("PlayerRevive detected but failed to bind reflection hooks; disabling soft compat.", t);
        }
    }

    public static boolean isLoaded() {
        ensureInit();
        return available;
    }

    public static boolean isBleeding(Player player) {
        if (player == null || !isLoaded()) {
            return false;
        }
        try {
            Object res = isBleedingMethod.invoke(null, player);
            return Boolean.TRUE.equals(res);
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * Advances a downed player's PlayerRevive revival state from a Medic Repair Drone.
     *
     * @param target           downed player currently being revived
     * @param progressFraction normalized drone channel progress in [0.0, 1.0]
     * @param syncPacket       whether to push a ReviveUpdatePacket this tick
     * @return true if the player has now been officially revived!
     */
    public static boolean advanceDroneRevive(ServerPlayer target, float progressFraction, boolean syncPacket) {
        if (target == null || !isLoaded()) {
            return false;
        }
        try {
            if (!isBleeding(target)) {
                return false;
            }
            if (progressFraction >= 1.0F) {
                reviveMethod.invoke(null, target);
                return true;
            }

            Object bleedingObj = getBleedingMethod.invoke(null, target);
            if (bleedingObj != null) {
                // Halt bleed-out countdown while drone is actively stabilizing the patient
                if (bleedingTimeLeftField != null && bleedingTimeLeftField.getDeclaringClass().isInstance(bleedingObj)) {
                    int tl = bleedingTimeLeftField.getInt(bleedingObj);
                    if (tl < 40) {
                        bleedingTimeLeftField.setInt(bleedingObj, 40);
                    }
                }
                // Mirror progress onto PlayerRevive's own on-screen HUD bar
                if (bleedingProgressField != null && bleedingProgressField.getDeclaringClass().isInstance(bleedingObj)) {
                    double required = getRequiredProgress();
                    float targetProg = (float) Math.min(required - 0.5, required * net.minecraft.util.Mth.clamp(progressFraction, 0.0F, 0.99F));
                    float curProg = bleedingProgressField.getFloat(bleedingObj);
                    if (targetProg > curProg) {
                        bleedingProgressField.setFloat(bleedingObj, targetProg);
                    }
                }
            }
            if (syncPacket) {
                sendUpdatePacketMethod.invoke(null, target);
            }
        } catch (Throwable ignored) {
            return false;
        }
        return false;
    }

    private static double getRequiredProgress() {
        try {
            if (configField != null && reviveSubConfigField != null && requiredProgressField != null) {
                Object cfg = configField.get(null);
                if (cfg != null) {
                    Object reviveCfg = reviveSubConfigField.get(cfg);
                    if (reviveCfg != null) {
                        double val = requiredProgressField.getDouble(reviveCfg);
                        if (val > 1.0) {
                            return val;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return 100.0;
    }
}
