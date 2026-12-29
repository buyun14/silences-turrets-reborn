package com.silenceturrets.drone;

import com.silenceturrets.config.TurretConfig;
import com.silenceturrets.drone.station.ShipGuard;
import com.silenceturrets.drone.entity.CompanionDroneEntity;
import com.silenceturrets.drone.item.DroneControllerItem;
import com.silenceturrets.network.DronePilotControlPayload;
import com.silenceturrets.network.DronePilotInputPayload;
import com.silenceturrets.network.DronePilotStatePayload;
import com.silenceturrets.platform.Services;
import com.silenceturrets.progression.TurretTechSavedData;
import com.silenceturrets.util.TacticalNotice;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * Server-side coordinator for Player-Controllable FPV Drone sessions.
 * Keeps the player's physical body anchored safely in place while routing camera,
 * flight input, weapon fire, laser designation, signal range telemetry, and danger alerts.
 */
public final class DronePilotManager {
    public static final int OUT_OF_RANGE_DISCONNECT_TICKS = 60; // 3 seconds
    public static final int BODY_DANGER_ALERT_TICKS = 60;       // 3 seconds

    private static final Map<UUID, PilotSession> SESSIONS_BY_PLAYER = new ConcurrentHashMap<>();
    private static final Map<UUID, UUID> OWNER_BY_DRONE = new ConcurrentHashMap<>();
    private static final Map<UUID, UUID> OWNER_BY_POD = new ConcurrentHashMap<>();
    private static final Map<UUID, UUID> LAST_POD_BY_PLAYER = new ConcurrentHashMap<>();

    private DronePilotManager() {
    }

    public static final class PilotSession {
        public final UUID playerUuid;
        public final ServerLevel target;
        public final ServerLevel origin;
        public final RemoteFeed feed;
        public UUID droneUuid;
        public UUID podUuid;
        public int channelIndex;
        public int channelCount;
        public final long token = java.util.concurrent.ThreadLocalRandom.current().nextLong();
        public int sequence, ack, step, loss;
        public float roll, throttle = 1, tickMs = 50;
        public Flight.Mode mode = Flight.Mode.SPORT;
        public boolean hover, recovering;
        private long receivedNs = System.nanoTime(), previousStepNs;
        public int forward, strafe, vertical;

        public Flight.Input beginStep() {
            long now = System.nanoTime();
            if (previousStepNs != 0) {
                float elapsed = net.minecraft.util.Mth.clamp((now - previousStepNs) / 1_000_000f, 25f, 250f);
                tickMs += (elapsed - tickMs) * 0.15f;
            }
            previousStepNs = now;
            step++;
            ack = sequence;
            loss = Flight.lossStage((now - receivedNs) / 1_000_000);
            if (loss > 0) {
                primaryHeld = secondaryHeld = sprintBoost = false;
                forward = strafe = vertical = 0;
            }
            if (loss >= 2) {
                pitch *= 0.65f;
                roll *= 0.65f;
            }
            return new Flight.Input(mode, new Flight.Pose(yaw, pitch, roll), forward, strafe, vertical,
                    sprintBoost, hover || loss >= 2, recovering || loss == 1);
        }
        public float yaw;
        public float pitch;
        public boolean primaryHeld;
        public boolean secondaryHeld;
        public boolean sprintBoost;
        public boolean nightVisionEnabled;
        public int outOfRangeTicks;
        public int bodyDangerTicks;
        public final ShipGuard.Watch ship;
        public int syncTicker;

        PilotSession(ServerPlayer player, CompanionDroneEntity drone, int channelIndex, int channelCount) {
            ship = new ShipGuard.Watch(player);
            this.playerUuid = player.getUUID();
            target = (ServerLevel) drone.level();
            origin = (ServerLevel) player.level();
            feed = RemoteFeed.required(player, drone) && RemoteFeed.linked(player, drone) ? new RemoteFeed() : null;
            this.droneUuid = drone.getUUID();
            this.podUuid = drone.getPodId() != null ? drone.getPodId() : drone.getUUID();
            this.channelIndex = channelIndex;
            this.channelCount = channelCount;
            this.yaw = drone.getYRot();
            this.pitch = Mth.clamp(drone.getXRot(), -85.0F, 85.0F);
        }
    }

    public static boolean isDronePiloted(UUID droneUuid) {
        return OWNER_BY_DRONE.containsKey(droneUuid);
    }

    public static boolean isPodPiloted(@Nullable UUID podUuid) {
        return podUuid != null && OWNER_BY_POD.containsKey(podUuid);
    }

    public static boolean isPlayerPiloting(UUID playerUuid) {
        return SESSIONS_BY_PLAYER.containsKey(playerUuid);
    }

    @Nullable
    public static PilotSession getSessionForDrone(UUID droneUuid) {
        UUID ownerUuid = OWNER_BY_DRONE.get(droneUuid);
        return ownerUuid == null ? null : SESSIONS_BY_PLAYER.get(ownerUuid);
    }

    @Nullable
    public static PilotSession getSessionForPlayer(UUID playerUuid) {
        return SESSIONS_BY_PLAYER.get(playerUuid);
    }

    @Nullable
    public static UUID getPilotedDroneUuidForPod(UUID podUuid) {
        UUID ownerUuid = OWNER_BY_POD.get(podUuid);
        if (ownerUuid == null) {
            return null;
        }
        PilotSession s = SESSIONS_BY_PLAYER.get(ownerUuid);
        return s != null && podUuid.equals(s.podUuid) ? s.droneUuid : null;
    }

    public static boolean connectOrCycle(ServerPlayer player, boolean cycleNext) {
        if (!(player.level() instanceof ServerLevel level)) {
            return false;
        }
        if (!DroneControllerItem.hasControllerInInventory(player)) {
            TacticalNotice.send(player, TacticalNotice.Kind.DENY,
                    Component.translatable("message.silence_turrets.drone_pilot_no_controller"));
            return false;
        }
        List<CompanionDroneEntity> leads = RemoteFeed.channels(level, player);
        if (leads.isEmpty()) {
            TacticalNotice.send(player, TacticalNotice.Kind.HINT,
                    Component.translatable("message.silence_turrets.drone_none_active"));
            return false;
        }

        PilotSession existing = SESSIONS_BY_PLAYER.get(player.getUUID());
        int targetIndex = 0;
        if (existing != null && cycleNext) {
            int cur = indexOfPod(leads, existing.podUuid);
            targetIndex = cur >= 0 ? (cur + 1) % leads.size() : 0;
        } else {
            UUID lastPod = LAST_POD_BY_PLAYER.get(player.getUUID());
            int remembered = lastPod != null ? indexOfPod(leads, lastPod) : -1;
            targetIndex = remembered >= 0 ? remembered : 0;
            if (existing != null && cycleNext) {
                targetIndex = (targetIndex + 1) % leads.size();
            }
        }

        CompanionDroneEntity target = leads.get(targetIndex);
        return bindSession(level, player, target, targetIndex, leads.size(), DronePilotStatePayload.NOTICE_CONNECTED);
    }

    public static void switchChannel(ServerPlayer player, int delta) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        PilotSession session = SESSIONS_BY_PLAYER.get(player.getUUID());
        if (session == null) {
            connectOrCycle(player, false);
            return;
        }
        List<CompanionDroneEntity> leads = RemoteFeed.channels(level, player);
        if (leads.isEmpty()) {
            disconnect(player, true, DronePilotStatePayload.NOTICE_NONE);
            return;
        }
        if (leads.size() == 1) {
            return;
        }
        int cur = indexOfPod(leads, session.podUuid);
        int next = Math.floorMod((cur < 0 ? 0 : cur) + delta, leads.size());
        CompanionDroneEntity target = leads.get(next);
        bindSession(level, player, target, next, leads.size(), DronePilotStatePayload.NOTICE_CONNECTED);
    }

    private static boolean bindSession(ServerLevel level, ServerPlayer player, CompanionDroneEntity drone,
                                    int channelIndex, int channelCount, int noticeCode) {
        UUID playerUuid = player.getUUID();
        PilotSession prev = SESSIONS_BY_PLAYER.get(playerUuid);
        PilotSession session = new PilotSession(player, drone, channelIndex, channelCount);
        if (!session.ship.update(player) || prev != null && !prev.ship.update(player)) {
            if (prev != null) disconnect(player, true, DronePilotStatePayload.NOTICE_HELM);
            else TacticalNotice.send(player, TacticalNotice.Kind.WARN, Component.translatable("station.silence_turrets.helm"));
            return false;
        }
        if (prev != null) {
            Entity prevEntity = prev.target.getEntity(prev.droneUuid);
            if (prevEntity instanceof CompanionDroneEntity prevDrone) {
                prevDrone.clearMiningProgress(prev.target);
            }
            OWNER_BY_DRONE.remove(prev.droneUuid);
            OWNER_BY_POD.remove(prev.podUuid);
        }
        SESSIONS_BY_PLAYER.put(playerUuid, session);
        OWNER_BY_DRONE.put(session.droneUuid, playerUuid);
        OWNER_BY_POD.put(session.podUuid, playerUuid);
        LAST_POD_BY_PLAYER.put(playerUuid, session.podUuid);

        if (!TurretConfig.muteTurretSounds()) {
            level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.4F, 1.65F);
        }
        TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                Component.translatable("message.silence_turrets.drone_pilot_connected",
                        drone.getDisplayName(), channelIndex + 1, channelCount));
        sendTelemetry(level, player, drone, session, noticeCode);
        return true;
    }

    public static void disconnect(ServerPlayer player, boolean parkHoldPosition, int noticeCode) {
        PilotSession session = SESSIONS_BY_PLAYER.remove(player.getUUID());
        if (session == null) {
            return;
        }
        OWNER_BY_DRONE.remove(session.droneUuid);
        OWNER_BY_POD.remove(session.podUuid);

        {
            ServerLevel level = session.target;
            if (session.feed != null && noticeCode != DronePilotStatePayload.NOTICE_RETURNING) {
                parkHoldPosition = true;
                if (noticeCode == DronePilotStatePayload.NOTICE_SIGNAL_LOST) noticeCode = DronePilotStatePayload.NOTICE_PARKED;
            }
            DroneOrder targetOrder = parkHoldPosition ? DroneOrder.HOLD_POSITION : DroneOrder.FOLLOW_GUARD;
            List<CompanionDroneEntity> members = CompanionDroneManager.findPodEntities(level, player.getUUID(), session.podUuid);
            if (members.isEmpty()) {
                Entity e = RemoteFeed.resolve(player, session);
                if (e instanceof CompanionDroneEntity drone && drone.isAlive()) {
                    drone.clearMiningProgress(level);
                    drone.setOrder(targetOrder);
                }
            } else {
                for (CompanionDroneEntity m : members) {
                    if (m.isAlive()) {
                        m.clearMiningProgress(level);
                        m.setOrder(targetOrder);
                    }
                }
            }
            if (!TurretConfig.muteTurretSounds()) {
                session.origin.playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.35F, 1.35F);
            }
        }

        Services.PLATFORM.sendToPlayer(player, DronePilotStatePayload.inactive(noticeCode));
        switch (noticeCode) {
            case DronePilotStatePayload.NOTICE_PARKED -> TacticalNotice.send(player, TacticalNotice.Kind.HINT,
                    Component.translatable("message.silence_turrets.drone_pilot_parked"));
            case DronePilotStatePayload.NOTICE_RETURNING -> TacticalNotice.send(player, TacticalNotice.Kind.HINT,
                    Component.translatable("message.silence_turrets.drone_pilot_returning"));
            case DronePilotStatePayload.NOTICE_SIGNAL_LOST -> TacticalNotice.send(player, TacticalNotice.Kind.WARN,
                    Component.translatable("message.silence_turrets.drone_pilot_signal_lost"));
            case DronePilotStatePayload.NOTICE_HELM -> TacticalNotice.send(player, TacticalNotice.Kind.WARN,
                    Component.translatable("station.silence_turrets.helm"));
            case DronePilotStatePayload.NOTICE_BODY_DANGER -> TacticalNotice.send(player, TacticalNotice.Kind.WARN,
                    Component.translatable("message.silence_turrets.drone_pilot_body_danger"));
            default -> {
            }
        }
    }

    public static void handleControl(ServerPlayer player, DronePilotControlPayload payload) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (payload.action() != DronePilotControlPayload.ACTION_CONNECT) {
            PilotSession current = SESSIONS_BY_PLAYER.get(player.getUUID());
            if (current == null || current.token != payload.session() || RemoteFeed.resolve(player, current) == null
                    || Flight.lossStage((System.nanoTime() - current.receivedNs) / 1_000_000) == 3) return;
        }
        switch (payload.action()) {
            case DronePilotControlPayload.ACTION_CONNECT -> connectOrCycle(player, false);
            case DronePilotControlPayload.ACTION_DISCONNECT_HOLD ->
                    disconnect(player, true, DronePilotStatePayload.NOTICE_PARKED);
            case DronePilotControlPayload.ACTION_DISCONNECT_FOLLOW ->
                    disconnect(player, false, DronePilotStatePayload.NOTICE_RETURNING);
            case DronePilotControlPayload.ACTION_CYCLE_CHANNEL -> switchChannel(player, 1);
            case DronePilotControlPayload.ACTION_TOGGLE_NIGHT_VISION -> {
                PilotSession s = SESSIONS_BY_PLAYER.get(player.getUUID());
                if (s == null) return;
                Entity e = RemoteFeed.resolve(player, s);
                if (e instanceof CompanionDroneEntity drone && drone.isAlive()) {
                    toggleNightVision(player, drone, s);
                    sendTelemetry(level, player, drone, s, DronePilotStatePayload.NOTICE_NONE);
                }
            }
            case DronePilotControlPayload.ACTION_DESIGNATE_TARGET -> {
                PilotSession s = SESSIONS_BY_PLAYER.get(player.getUUID());
                if (s == null) return;
                Entity e = RemoteFeed.resolve(player, s);
                if (e instanceof CompanionDroneEntity drone && drone.isAlive()) {
                    drone.executePilotedDesignate(s.target, player, s);
                }
            }
            case DronePilotControlPayload.ACTION_SECONDARY_CLICK -> {
                PilotSession s = SESSIONS_BY_PLAYER.get(player.getUUID());
                if (s == null) return;
                Entity e = RemoteFeed.resolve(player, s);
                if (e instanceof CompanionDroneEntity drone && drone.isAlive()) {
                    drone.executePilotedSecondary(s.target, player, s);
                    sendTelemetry(level, player, drone, s, DronePilotStatePayload.NOTICE_NONE);
                }
            }
            case DronePilotControlPayload.ACTION_SPECIAL -> {
                PilotSession s = SESSIONS_BY_PLAYER.get(player.getUUID());
                if (s == null) return;
                Entity e = RemoteFeed.resolve(player, s);
                if (e instanceof CompanionDroneEntity drone && drone.isAlive()) {
                    drone.executePilotedSpecial(s.target, player, s);
                    sendTelemetry(level, player, drone, s, DronePilotStatePayload.NOTICE_NONE);
                }
            }
            default -> {
            }
        }
    }

    public static void toggleNightVision(ServerPlayer player, CompanionDroneEntity drone, PilotSession session) {
        DronePilotProfile profile = DronePilotProfile.forDefinition(drone.getDefinition());
        if (!profile.supportsNightVision()) {
            return;
        }
        session.nightVisionEnabled = !session.nightVisionEnabled;
        if (!session.nightVisionEnabled) {
            TacticalNotice.send(player, TacticalNotice.Kind.HINT,
                    Component.translatable("message.silence_turrets.drone_pilot_nv_off"));
        } else {
            TacticalNotice.send(player, TacticalNotice.Kind.DONE,
                    Component.translatable("message.silence_turrets.drone_pilot_nv_on"));
        }
    }

    public static void handleInput(ServerPlayer player, DronePilotInputPayload payload) {
        PilotSession session = SESSIONS_BY_PLAYER.get(player.getUUID());
        if (session == null || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        Entity entity = RemoteFeed.resolve(player, session);
        if (!(entity instanceof CompanionDroneEntity drone) || drone.getId() != payload.droneEntityId() || !drone.isAlive()) {
            return;
        }
        if (payload.session() != session.token || payload.sequence() <= session.sequence
                || payload.mode() < 0 || payload.mode() >= Flight.Mode.values().length
                || !Float.isFinite(payload.yaw()) || !Float.isFinite(payload.pitch()) || !Float.isFinite(payload.roll())) return;
        // Decode time excludes main-thread queueing. A late packet cannot resurrect an expired link.
        if (Flight.lossStage((payload.receivedNs() - session.receivedNs) / 1_000_000) == 3) {
            disconnect(player, false, DronePilotStatePayload.NOTICE_SIGNAL_LOST);
            return;
        }
        session.receivedNs = payload.receivedNs();
        session.sequence = payload.sequence();
        session.mode = Flight.Mode.values()[payload.mode()];
        session.roll = Mth.wrapDegrees(payload.roll());
        session.recovering = (payload.flags() & DronePilotInputPayload.RECOVERING) != 0;
        session.hover = (payload.flags() & DronePilotInputPayload.HOVER) != 0;
        session.forward = Mth.clamp(payload.forward(), -1, 1);
        session.strafe = Mth.clamp(payload.strafe(), -1, 1);
        session.vertical = Mth.clamp(payload.vertical(), -1, 1);
        session.yaw = Mth.wrapDegrees(payload.yaw());
        session.pitch = Mth.clamp(payload.pitch(), -90f, 90f);
        session.primaryHeld = payload.primaryFire();
        session.secondaryHeld = payload.secondaryHold();
        session.sprintBoost = payload.boost();
    }

    public static void onPlayerDamaged(ServerPlayer player, float damageAmount) {
        if (damageAmount <= 0.0F) {
            return;
        }
        PilotSession session = SESSIONS_BY_PLAYER.get(player.getUUID());
        if (session == null) {
            return;
        }
        session.bodyDangerTicks = BODY_DANGER_ALERT_TICKS;
        if (player.level() instanceof ServerLevel level && !TurretConfig.muteTurretSounds()) {
            level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(),
                    SoundSource.PLAYERS, 0.8F, 0.6F);
        }
        if (!player.isAlive() || player.getHealth() <= player.getMaxHealth() * 0.25F) {
            disconnect(player, true, DronePilotStatePayload.NOTICE_BODY_DANGER);
            return;
        }
        if (player.level() instanceof ServerLevel level) {
            Entity e = RemoteFeed.resolve(player, session);
            if (e instanceof CompanionDroneEntity drone && drone.isAlive()) {
                sendTelemetry(level, player, drone, session, DronePilotStatePayload.NOTICE_NONE);
            }
        }
    }

    public static void onDroneRecalledOrRemoved(UUID droneUuid, @Nullable ServerPlayer owner, int noticeCode) {
        UUID ownerUuid = OWNER_BY_DRONE.remove(droneUuid);
        if (ownerUuid == null) {
            return;
        }
        PilotSession session = SESSIONS_BY_PLAYER.remove(ownerUuid);
        if (session != null) {
            OWNER_BY_POD.remove(session.podUuid);
            if (owner != null) {
                Services.PLATFORM.sendToPlayer(owner, DronePilotStatePayload.inactive(noticeCode));
            }
        }
    }

    public static void onPlayerLeaveOrDeath(ServerPlayer player) {
        PilotSession session = SESSIONS_BY_PLAYER.remove(player.getUUID());
        if (session == null) {
            return;
        }
        OWNER_BY_DRONE.remove(session.droneUuid);
        OWNER_BY_POD.remove(session.podUuid);
        Services.PLATFORM.sendToPlayer(player, DronePilotStatePayload.inactive(DronePilotStatePayload.NOTICE_NONE));
    }

    public static void tickLevel(ServerLevel level) {
        if (SESSIONS_BY_PLAYER.isEmpty()) {
            return;
        }
        var playerList = level.getServer().getPlayerList();
        for (PilotSession session : new ArrayList<>(SESSIONS_BY_PLAYER.values())) {
            ServerPlayer owner = playerList.getPlayer(session.playerUuid);
            if (owner == null || !owner.isAlive()) {
                if (owner != null) {
                    onPlayerLeaveOrDeath(owner);
                } else {
                    SESSIONS_BY_PLAYER.remove(session.playerUuid);
                    OWNER_BY_DRONE.remove(session.droneUuid);
                    OWNER_BY_POD.remove(session.podUuid);
                }
                continue;
            }
            if (owner.level() != level) {
                continue;
            }
            if (!session.ship.update(owner)) {
                disconnect(owner, true, DronePilotStatePayload.NOTICE_HELM);
                continue;
            }
            Entity entity = RemoteFeed.resolve(owner, session);
            if (!(entity instanceof CompanionDroneEntity drone) || !drone.isAlive()) {
                disconnect(owner, true, session.feed != null ? DronePilotStatePayload.NOTICE_PARKED
                        : DronePilotStatePayload.NOTICE_DRONE_DAMAGED);
                continue;
            }

            if (Flight.lossStage((System.nanoTime() - session.receivedNs) / 1_000_000) == 3) {
                disconnect(owner, false, DronePilotStatePayload.NOTICE_SIGNAL_LOST);
                continue;
            }
            if (session.bodyDangerTicks > 0) {
                session.bodyDangerTicks--;
            }

            // Signal radius monitoring & auto-return
            DronePilotProfile profile = DronePilotProfile.forDefinition(drone.getDefinition());
            double maxRange = profile.effectiveSignalRange(TurretTechSavedData.get(level));
            double dist = Math.sqrt(drone.distanceToSqr(owner));
            if (session.feed == null && dist > maxRange) {
                session.outOfRangeTicks++;
                if (session.outOfRangeTicks >= OUT_OF_RANGE_DISCONNECT_TICKS) {
                    disconnect(owner, false, DronePilotStatePayload.NOTICE_SIGNAL_LOST);
                    continue;
                }
            } else if (session.outOfRangeTicks > 0) {
                session.outOfRangeTicks = Math.max(0, session.outOfRangeTicks - 2);
            }

            session.syncTicker++;
            boolean fastSync = session.outOfRangeTicks > 0 || session.bodyDangerTicks > 0 || drone.getMiningProgress() > 0.0F;
            if (session.syncTicker >= (fastSync ? 2 : 4)) {
                session.syncTicker = 0;
                int chCount = Math.max(1, RemoteFeed.channels(level, owner).size());
                session.channelCount = chCount;
                session.channelIndex = Math.min(session.channelIndex, chCount - 1);
            }
            sendTelemetry(level, owner, drone, session, DronePilotStatePayload.NOTICE_NONE);
        }
    }

    private static void sendTelemetry(ServerLevel level, ServerPlayer player, CompanionDroneEntity drone,
                                      PilotSession session, int noticeCode) {
        DronePilotProfile profile = DronePilotProfile.forDefinition(drone.getDefinition());
        double maxRange = profile.effectiveSignalRange(TurretTechSavedData.get(level));
        double dist = Math.sqrt(drone.distanceToSqr(player));
        float signalRatio = (float) Math.max(0.0, dist / Math.max(1.0, maxRange));
        var payload = new DronePilotStatePayload(
                true,
                drone.getId(),
                session.channelIndex,
                Math.max(1, session.channelCount),
                session.feed == null ? signalRatio : 0,
                (float) maxRange,
                session.outOfRangeTicks,
                session.bodyDangerTicks,
                session.nightVisionEnabled,
                drone.getSecondaryCooldownRatio(),
                session.ship.warning(player) ? DronePilotStatePayload.NOTICE_SHIP_HIT : noticeCode,
                drone.getCargoUsedSlots(),
                drone.getCargoCapacity(),
                drone.getCargoTotalItems(),
                drone.getMiningProgress(),
                drone.getEffectiveMiningTier(session.target),
                drone.getSpecialCooldownRatio(),
                new com.silenceturrets.network.FlightSnapshot(session.token, session.step, session.ack,
                        drone.position(), drone.getDeltaMovement(), session.throttle, session.tickMs, session.loss,
                        new Flight.Pose(session.yaw, session.pitch, session.roll), session.mode.ordinal(),
                        session.recovering, profile.maxSpeed(), profile.accel())
        );
        if (session.feed == null) Services.PLATFORM.sendToPlayer(player, payload);
        else session.feed.send(player, drone, session.target, payload);
    }

    private static int indexOfPod(List<CompanionDroneEntity> leads, UUID podId) {
        for (int i = 0; i < leads.size(); i++) {
            UUID id = leads.get(i).getPodId();
            if (podId.equals(id) || podId.equals(leads.get(i).getUUID())) {
                return i;
            }
        }
        return -1;
    }
}
