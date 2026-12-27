package com.silenceturrets.client.drone;

import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.drone.item.DroneControllerItem;
import com.silenceturrets.network.DronePilotControlPayload;
import com.silenceturrets.network.DronePilotInputPayload;
import com.silenceturrets.network.DronePilotStatePayload;
import com.silenceturrets.network.DroneSonarPulsePayload;
import com.silenceturrets.platform.Services;
import java.util.List;
import com.silenceturrets.drone.Flight;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * Client-side controller managing native camera attachment (zero offscreen FBO cost),
 * 144Hz mouse aim forwarding, input isolation, keybinds, and HUD telemetry state.
 */
public final class ClientDronePilotManager {
    public static FlightPrediction prediction;
    public static FlightControls controls;
    private static boolean active = false;
    private static int droneEntityId = -1;
    private static float pilotYaw = 0.0F;
    private static float pilotPitch = 0.0F;
    @Nullable
    private static ClientInput savedInput = null;
    private static long uplinkStartMs = 0L;
    private static long channelSwitchMs = 0L;
    @Nullable
    private static CompanionDroneEntity cameraDrone;
    private static boolean suppressSecondary;
    private static boolean suppressPrimary;
    private static long closedSession;
    private static boolean wasSecondaryDown = false;
    private static DronePilotStatePayload telemetry = DronePilotStatePayload.inactive(DronePilotStatePayload.NOTICE_NONE);
    private static List<DroneSonarPulsePayload.SonarPing> activeSonarPings = List.of();
    private static long sonarStartMs = 0L;
    private static long sonarExpireMs = 0L;

    private ClientDronePilotManager() {
    }

    public static boolean isPiloting() {
        return active;
    }

    public static boolean isPilotingEntity(@Nullable Entity entity) {
        return active && entity != null && entity == cameraDrone;
    }

    public static int pilotedEntityId() {
        return droneEntityId;
    }

    public static DronePilotStatePayload telemetry() {
        return telemetry;
    }

    public static long uplinkStartMs() {
        return uplinkStartMs;
    }

    public static long channelSwitchMs() {
        return channelSwitchMs;
    }

    public static float pilotYaw() {
        return pilotYaw;
    }

    public static float pilotPitch() {
        return pilotPitch;
    }

    public static List<DroneSonarPulsePayload.SonarPing> activeSonarPings() {
        return activeSonarPings;
    }

    public static long sonarStartMs() {
        return sonarStartMs;
    }

    public static long sonarExpireMs() {
        return sonarExpireMs;
    }

    public static void applySonarPulse(DroneSonarPulsePayload payload) {
        if (!active) {
            return;
        }
        long now = Util.getMillis();
        sonarStartMs = now;
        sonarExpireMs = now + Math.max(20, payload.durationTicks()) * 50L;
        activeSonarPings = payload.pings();
    }

    private static RemoteScene scene;

    public static List<DroneSonarPulsePayload.SonarPing> contacts() {
        return scene == null ? List.of() : scene.contacts();
    }

    public static CompanionDroneEntity cameraTarget() { return cameraDrone; }

    public static void remote(com.silenceturrets.network.RemoteScenePayload packet) {
        var mc = Minecraft.getInstance();
        long id = packet.state().flight().session();
        if (mc.level == null || mc.player == null || id == closedSession) return;
        if (scene == null || scene.session != id) {
            if (scene != null) scene.close(mc);
            scene = new RemoteScene(mc, packet);
        }
        if (scene.origin != mc.level || !scene.camera.getUUID().equals(packet.drone())
                || !scene.level.dimension().identifier().equals(packet.dimension())) {
            restoreLocalControl(mc);
            return;
        }
        scene.apply(packet);
        applyServerState(packet.state());
    }

    public static void applyServerState(DronePilotStatePayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (payload.active() && payload.flight().session() == closedSession) return;
        telemetry = payload;

        if (!payload.active()) {
            restoreLocalControl(mc);
            return;
        }

        if (mc.player == null || mc.level == null) {
            return;
        }

        if (scene != null && scene.session != payload.flight().session()) {
            scene.close(mc);
            scene = null;
        }
        Entity target = scene != null ? scene.camera : mc.level.getEntity(payload.droneEntityId());
        if (!(target instanceof CompanionDroneEntity drone) || !drone.isAlive()) {
            if (active) restoreLocalControl(mc);
            return;
        }
        if (cameraDrone != drone || prediction == null || prediction.session() != payload.flight().session()) {
            prediction = new FlightPrediction(drone, payload.flight());
            controls = new FlightControls(drone.getDefinition().id().getPath(), payload.flight().pose());
            if (cameraDrone != null) {
                cameraDrone.clearLocalPilotView();
                channelSwitchMs = Util.getMillis();
                activeSonarPings = List.of();
                sonarExpireMs = 0L;
            } else {
                uplinkStartMs = Util.getMillis();
                channelSwitchMs = 0L;
            }
            active = true;
            cameraDrone = drone;
            droneEntityId = drone.getId();
            pilotYaw = controls.pose.yaw();
            pilotPitch = controls.pose.pitch();
            // A held connect button is neither a secondary click nor a held weapon input.
            suppressSecondary = mc.options.keyUse.isDown();
            suppressPrimary = mc.options.keyAttack.isDown();
            wasSecondaryDown = false;
            updateCameraView(mc);
            if (!(mc.player.input instanceof DronePilotNullInput)) {
                savedInput = mc.player.input;
                mc.player.input = new DronePilotNullInput();
            }
            if (mc.getCameraEntity() != target) {
                mc.setCameraEntity(target);
            }
        } else {
            prediction.confirm(payload.flight());
            if (payload.flight().loss() >= 2) controls.pose = payload.flight().pose();
        }
    }

    private static void clearCameraView() {
        if (prediction != null) closedSession = prediction.session();
        prediction = null;
        controls = null;
        if (cameraDrone != null) {
            cameraDrone.clearLocalPilotView();
            cameraDrone = null;
        }
        suppressSecondary = false;
        activeSonarPings = List.of();
        sonarExpireMs = 0L;
    }

    public static void restoreLocalControl(Minecraft mc) {
        if (scene != null) {
            scene.close(mc);
            scene = null;
        }
        if (!active) return;
        clearCameraView();
        active = false;
        droneEntityId = -1;
        wasSecondaryDown = false;
        if (mc.player != null) {
            if (savedInput != null) {
                mc.player.input = savedInput;
                savedInput = null;
            } else if (mc.player.input instanceof DronePilotNullInput) {
                mc.player.input = new net.minecraft.client.player.KeyboardInput(mc.options);
            }
            if (mc.getCameraEntity() != mc.player) {
                mc.setCameraEntity(mc.player);
            }
        }
    }

    public static void onMouseTurn(double dx, double dy) {
        if (!active) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        controls.mouse(dx, dy);
        updateCameraView(mc);
    }

    private static void updateCameraView(Minecraft mc) {
        if (cameraDrone != null) {
            pilotYaw = controls.pose.yaw();
            pilotPitch = controls.pose.pitch();
            cameraDrone.setLocalPilotView(pilotYaw, pilotPitch, mc.options.getCameraType().isFirstPerson());
        }
    }

    public static void onClientTick(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            if (scene != null) {
                scene.close(mc);
                scene = null;
            }
            clearCameraView();
            active = false;
            droneEntityId = -1;
            savedInput = null;
            wasSecondaryDown = false;
            return;
        }

        while (DronePilotKeyMappings.KEY_FLEET.consumeClick()) {
            if (!active && mc.gui.screen() == null && DroneControllerItem.hasControllerInInventory(mc.player))
                DroneFleetScreen.open();
        }
        if (!active) {
            while (DronePilotKeyMappings.KEY_MODE.consumeClick()) {}
            // Drain stray drone-only key presses while not piloting
            while (DronePilotKeyMappings.KEY_CHANNEL_NEXT.consumeClick()) {
            }
            while (DronePilotKeyMappings.KEY_LASER_DESIGNATE.consumeClick()) {
            }
            while (DronePilotKeyMappings.KEY_DISCONNECT_FOLLOW.consumeClick()) {
            }
            while (DronePilotKeyMappings.KEY_SPECIAL_ACTION.consumeClick()) {
            }
            if (mc.gui.screen() == null && DronePilotKeyMappings.KEY_PILOT_TOGGLE.consumeClick()) {
                if (DroneControllerItem.hasControllerInInventory(mc.player)) {
                    Services.PLATFORM.sendToServer(new DronePilotControlPayload(DronePilotControlPayload.ACTION_CONNECT, 0));
                }
            }
            return;
        }

        // Safely disengage if player opens any screen (Esc / Inventory / Chat)
        if (mc.gui.screen() != null) {
            Services.PLATFORM.sendToServer(new DronePilotControlPayload(DronePilotControlPayload.ACTION_DISCONNECT_HOLD, prediction.session()));
            restoreLocalControl(mc);
            return;
        }

        if (scene != null && scene.expired(mc)) {
            Services.PLATFORM.sendToServer(new DronePilotControlPayload(DronePilotControlPayload.ACTION_DISCONNECT_HOLD, prediction.session()));
            restoreLocalControl(mc);
            return;
        }
        Entity drone = scene != null ? scene.camera : mc.level.getEntity(droneEntityId);
        if (drone == null || drone != cameraDrone || !drone.isAlive()) {
            restoreLocalControl(mc);
            return;
        }

        // Keep camera attached and head rotation crisp
        if (mc.getCameraEntity() != drone) {
            mc.setCameraEntity(drone);
        }
        updateCameraView(mc);

        // Discrete piloting hotkeys
        if (DronePilotKeyMappings.KEY_PILOT_TOGGLE.consumeClick()) {
            int action = mc.options.keyShift.isDown()
                    ? DronePilotControlPayload.ACTION_DISCONNECT_FOLLOW
                    : DronePilotControlPayload.ACTION_DISCONNECT_HOLD;
            Services.PLATFORM.sendToServer(new DronePilotControlPayload(action, prediction.session()));
            return;
        }
        if (DronePilotKeyMappings.KEY_DISCONNECT_FOLLOW.consumeClick()) {
            Services.PLATFORM.sendToServer(new DronePilotControlPayload(DronePilotControlPayload.ACTION_DISCONNECT_FOLLOW, prediction.session()));
            return;
        }
        if (DronePilotKeyMappings.KEY_CHANNEL_NEXT.consumeClick()) {
            Services.PLATFORM.sendToServer(new DronePilotControlPayload(DronePilotControlPayload.ACTION_CYCLE_CHANNEL, prediction.session()));
        }
        if (DronePilotKeyMappings.KEY_LASER_DESIGNATE.consumeClick()) {
            Services.PLATFORM.sendToServer(new DronePilotControlPayload(DronePilotControlPayload.ACTION_DESIGNATE_TARGET, prediction.session()));
        }
        if (DronePilotKeyMappings.KEY_SPECIAL_ACTION.consumeClick()) {
            Services.PLATFORM.sendToServer(new DronePilotControlPayload(DronePilotControlPayload.ACTION_SPECIAL, prediction.session()));
        }

        // Raw movement & weapon inputs (player.input is replaced by DronePilotNullInput)
        byte forward = (byte) ((mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0));
        byte strafe = (byte) ((mc.options.keyRight.isDown() ? 1 : 0) - (mc.options.keyLeft.isDown() ? 1 : 0));
        byte vertical = (byte) ((mc.options.keyJump.isDown() ? 1 : 0) - (mc.options.keyShift.isDown() ? 1 : 0));
        boolean wasWheel = controls.wheel;
        controls.tick(mc, strafe);
        updateCameraView(mc);
        if (controls.resetThrottle) forward = 0;
        if (controls.wheel || wasWheel) {
            forward = strafe = vertical = 0;
            suppressSecondary = true;
            suppressPrimary = true;
        }
        if (!mc.options.keyAttack.isDown()) suppressPrimary = false;
        boolean primaryDown = mc.options.keyAttack.isDown() && !suppressPrimary;
        boolean useDown = mc.options.keyUse.isDown();
        if (!useDown) suppressSecondary = false;
        boolean secondaryDown = useDown && !suppressSecondary;
        boolean boostDown = mc.options.keySprint.isDown();

        if (secondaryDown && !wasSecondaryDown) {
            Services.PLATFORM.sendToServer(new DronePilotControlPayload(DronePilotControlPayload.ACTION_SECONDARY_CLICK, prediction.session()));
        }
        wasSecondaryDown = secondaryDown;

        byte flags = 0;
        if (primaryDown) flags |= DronePilotInputPayload.FLAG_PRIMARY;
        if (secondaryDown) flags |= DronePilotInputPayload.FLAG_SECONDARY_HOLD;
        if (boostDown) flags |= DronePilotInputPayload.FLAG_BOOST;

        if (controls.hover) flags |= DronePilotInputPayload.HOVER;
        if (controls.recovering) flags |= DronePilotInputPayload.RECOVERING;
        var input = new Flight.Input(controls.mode, controls.pose, forward, strafe, vertical,
                boostDown, controls.hover, controls.recovering);
        int sequence = prediction.predict(input);
        Services.PLATFORM.sendToServer(new DronePilotInputPayload(
                droneEntityId, forward, strafe, vertical, pilotYaw, pilotPitch, flags,
                prediction.session(), sequence, (byte) controls.mode.ordinal(), controls.pose.roll(), 0));
    }
}
