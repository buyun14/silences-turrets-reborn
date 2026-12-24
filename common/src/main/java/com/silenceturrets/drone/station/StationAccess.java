package com.silenceturrets.drone.station;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;

/** Grants add across enabled sources. Only explicit individual denials override a grant. */
public final class StationAccess {
    public enum Right { SIGNAL, VIEW, PILOT, SUPPLY, MANAGE }
    public static final String[] GROUPS = { "vanilla", "unbound", "mek" };
    private StationAccess() {}

    static int bit(Right right) { return 1 << right.ordinal(); }

    static boolean allows(MinecraftServer server, UUID owner, UUID user, Map<String,Integer> grants, Right right) {
        if (owner.equals(user)) return true;
        int bit = bit(right);
        if ((grants.getOrDefault("!" + user, 0) & bit) != 0) return false;
        if ((grants.getOrDefault(user.toString(), 0) & bit) != 0) return true;
        for (String key : GROUPS) {
            if ((grants.getOrDefault(key, 0) & bit) == 0) continue;
            if (key.equals("vanilla")) {
                var a = server.getPlayerList().getPlayer(owner);
                var b = server.getPlayerList().getPlayer(user);
                if (a != null && b != null && a.getTeam() != null && a.getTeam() == b.getTeam()) return true;
            } else if (OptionalTeams.same(key, server, owner, user)) return true;
        }
        return false;
    }

    static boolean friendly(MinecraftServer server, UUID owner, UUID user) {
        return OptionalTeams.same("unbound", server, owner, user)
                || OptionalTeams.same("mek", server, owner, user)
                || OptionalTeams.same("mek", server, user, owner);
    }

    private static final class OptionalTeams {
        private static final Method UNBOUND = find("me.moltea.unbound.team.Teams", "same",
                MinecraftServer.class, UUID.class, UUID.class);
        private static final Method TRUST = find("mekanism.common.lib.security.SecurityUtils", "isTrusted",
                type("mekanism.api.security.SecurityMode"), UUID.class, UUID.class);

        private static Class<?> type(String name) {
            try { return Class.forName(name, false, StationAccess.class.getClassLoader()); }
            catch (ClassNotFoundException | LinkageError unavailable) { return null; }
        }

        private static Method find(String name, String method, Class<?>... params) {
            Class<?> type = type(name);
            if (type == null || params[0] == null) return null;
            try { return type.getMethod(method, params); }
            catch (ReflectiveOperationException | LinkageError unavailable) { return null; }
        }

        static boolean same(String source, MinecraftServer server, UUID owner, UUID user) {
            try {
                if (source.equals("unbound"))
                    return UNBOUND != null && Boolean.TRUE.equals(UNBOUND.invoke(null, server, owner, user));
                if (TRUST == null) return false;
                Object api = Class.forName("mekanism.api.security.ISecurityUtils").getField("INSTANCE").get(null);
                Object mode = TRUST.getParameterTypes()[0].getField("TRUSTED").get(null);
                return Boolean.TRUE.equals(TRUST.invoke(api, mode, owner, user));
            } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
                return false;
            }
        }
    }
}
