package com.silenceturrets.drone.station;

import com.silenceturrets.SilenceTurrets;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import me.moltea.unbound.team.Teams;
import mekanism.api.security.SecurityMode;
import mekanism.common.lib.frequency.FrequencyTypes;
import mekanism.common.lib.security.SecurityFrequency;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@Mod(SilenceTurrets.MOD_ID)
public final class StationSmokeCompat {
    private boolean ran;
    public StationSmokeCompat() { NeoForge.EVENT_BUS.addListener(this::test); }

    private void test(ServerTickEvent.Post event) {
        var server = event.getServer();
        if (ran || !server.getWorldData().getLevelName().startsWith("turrets-p2-")) return;
        var players = server.getPlayerList().getPlayers();
        if (players.size() != 1 || players.getFirst().tickCount < 40) return;
        ran = true;
        var p = players.getFirst();
        var owner = p.getUUID();
        var teams = Teams.get(server);
        teams.create(p, "StationTest", 0, 0);
        if (!teams.fake(p, "RelayMate")) throw new AssertionError("P2 team setup");
        UUID guest = UUID.nameUUIDFromBytes("mate:RelayMate".getBytes(StandardCharsets.UTF_8));
        var security = FrequencyTypes.SECURITY.getController().getPublicLookup();
        var frequency = new SecurityFrequency(owner, SecurityMode.PUBLIC);
        security.addFrequency(frequency);
        frequency.addTrusted(guest, "RelayMate");
        var grants = new java.util.HashMap<String,Integer>();
        var signal = StationAccess.Right.SIGNAL;
        var pilot = StationAccess.Right.PILOT;
        grants.put("unbound", StationAccess.bit(signal));
        grants.put("mek", StationAccess.bit(pilot));
        if (!StationAccess.allows(server, owner, guest, grants, signal)
                || !StationAccess.allows(server, owner, guest, grants, pilot))
            throw new AssertionError("P2 merged permissions");
        grants.put("!" + guest, StationAccess.bit(pilot));
        if (StationAccess.allows(server, owner, guest, grants, pilot)) throw new AssertionError("P2 deny");
        grants.remove("!" + guest);
        if (!StationAccess.friendly(server, owner, guest)) throw new AssertionError("P4b combined protection");
        frequency.removeTrusted(0);
        if (StationAccess.allows(server, owner, guest, grants, pilot)
                || !StationAccess.allows(server, owner, guest, grants, signal))
            throw new AssertionError("P2 independent revocation");
        if (!StationAccess.friendly(server, owner, guest)) throw new AssertionError("P4b Unbound protection");
        teams.kick(p, guest);
        if (StationAccess.friendly(server, owner, guest)) throw new AssertionError("P4b stale team protection");
        frequency.addTrusted(guest, "RelayMate");
        if (!StationAccess.friendly(server, owner, guest) || !StationAccess.friendly(server, guest, owner))
            throw new AssertionError("P4b Mekanism protection");
        frequency.removeTrusted(0);
        System.out.println("P4b PASS Unbound and Mekanism protection");
        if (StationAccess.allows(server, owner, guest, grants, signal)) throw new AssertionError("P2 leave");
        System.out.println("P2 PASS Unbound and Mekanism grants, deny, remove trust, leave team");
    }
}
