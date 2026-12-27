package com.silenceturrets.drone.station;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;

/** Per-server, transient rules of engagement. Never widen the projectile or splash ally filters. */
public final class Retaliation {
    private record Threat(ServerPlayer owner, ServerPlayer attacker, ServerLevel level, long until) {}
    private final Map<UUID, Threat> threats = new HashMap<>();

    private static boolean allowed(ServerLevel level, ServerPlayer owner, ServerPlayer attacker) {
        if (owner == null || attacker == null || owner == attacker || owner.level() != level || attacker.level() != level
                || !owner.isAlive() || !attacker.isAlive() || owner.isSpectator() || attacker.isSpectator()
                || owner.isCreative() || attacker.isCreative() || !level.isPvpAllowed()
                || !owner.canHarmPlayer(attacker) || !attacker.canHarmPlayer(owner) || owner.isAlliedTo(attacker)) return false;
        var server = level.getServer();
        return server.getPlayerList().getPlayer(owner.getUUID()) == owner
                && server.getPlayerList().getPlayer(attacker.getUUID()) == attacker
                && !StationAccess.friendly(server, owner.getUUID(), attacker.getUUID());
    }

    private static ServerPlayer direct(DamageSource source) {
        if (!(source.getEntity() instanceof ServerPlayer attacker)) return null;
        if (source.getDirectEntity() == attacker && (source.is(DamageTypes.PLAYER_ATTACK)
                || source.is(DamageTypes.MACE_SMASH))) return attacker;
        if (source.getDirectEntity() instanceof Projectile shot && shot.getOwner() == attacker
                && (source.is(DamageTypes.ARROW) || source.is(DamageTypes.TRIDENT))) return attacker;
        return null;
    }

    public static boolean canDamageMachine(ServerLevel level, UUID owner, DamageSource source) {
        if (owner == null || !(source.getEntity() instanceof ServerPlayer)) return false;
        var server = level.getServer();
        var rules = StationNetwork.get(server).rules();
        return rules.machinePvp() && rules.retaliationTicks() > 0
                && allowed(level, server.getPlayerList().getPlayer(owner), direct(source));
    }

    // Called only after health damage was accepted by the game.
    public static void hit(ServerLevel level, UUID owner, DamageSource source, float damage) {
        if (owner == null || !(damage > 0)) return;
        var attacker = direct(source);
        if (attacker == null) return;
        var server = level.getServer();
        var player = server.getPlayerList().getPlayer(owner);
        if (!allowed(level, player, attacker)) return;
        var network = StationNetwork.get(server);
        int ticks = network.rules().retaliationTicks();
        if (ticks > 0) network.retaliation().threats.put(owner,
                new Threat(player, attacker, level, (long)server.getTickCount() + ticks));
    }

    private static boolean valid(MinecraftServer server, Threat threat) {
        return server.getTickCount() < threat.until && allowed(threat.level, threat.owner, threat.attacker);
    }

    void expire(MinecraftServer server) {
        threats.values().removeIf(t -> !valid(server, t));
    }

    public static boolean fire(ServerLevel level, UUID owner, Entity defender, double range, double damage) {
        if (owner == null || damage <= 0 || range <= 0 || defender.level() != level) return false;
        var server = level.getServer();
        var network = StationNetwork.get(server);
        var threats = network.retaliation().threats;
        var threat = threats.get(owner);
        if (threat == null || threat.level != level) return false;
        if (!valid(server, threat)) {
            threats.remove(owner);
            return false;
        }
        var target = threat.attacker;
        if (defender.distanceToSqr(target) > range * range || target.isInvisibleTo(threat.owner)) return false;
        var from = defender.getEyePosition();
        var to = target.getEyePosition();
        if (level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, defender))
                .getType() != HitResult.Type.MISS) return false;
        // Indirect attribution prevents defensive fire from registering as another initiating hit.
        float amount = (float)Math.min(damage, network.rules().retaliationCap());
        if (!target.hurtServer(level, level.damageSources().indirectMagic(defender, threat.owner), amount)) return false;
        for (int i = 1; i <= 8; i++) {
            var point = from.lerp(to, i / 8.0);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, point.x, point.y, point.z, 1, 0, 0, 0, 0);
        }
        return true;
    }
}
