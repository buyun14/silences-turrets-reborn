package com.silenceturrets.drone.station;

import com.silenceturrets.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class FleetServerStations {
    public static SignalStation station(ServerLevel level, BlockPos pos, ServerPlayer owner, boolean boot) {
        var net = StationNetwork.get(level.getServer());
        if (boot) {
            var block = ModContent.DRONE_STATION.get();
            var state = block.defaultBlockState();
            level.setBlockAndUpdate(pos, state);
            block.setPlacedBy(level, pos, state, owner, new ItemStack(block));
            block.useItemOn(new ItemStack(Items.COAL), state, level, pos, owner, InteractionHand.MAIN_HAND, null);
            block.useItemOn(new ItemStack(ModContent.DIMENSION_RELAY.get()), state, level, pos, owner, InteractionHand.MAIN_HAND, null);
            net.at(level,pos).stock.setItem(0, new ItemStack(ModContent.REPAIR_SUPPLIES.get(), 7));
            net.option(owner.getUUID(), StationNetwork.CONVERT, true);
        }
        var node = net.at(level, pos);
        if (node == null || !node.module || node.stock.getItem(0).getCount()!=7
                || !node.stock.getItem(0).is(ModContent.REPAIR_SUPPLIES.get())
                || !net.enabled(owner.getUUID(), StationNetwork.CONVERT)) throw new AssertionError("P7 station state");
        return node;
    }

    public static String pair(ServerLevel level, ServerPlayer pilot, SignalStation node) {
        return StationNetwork.get(level.getServer()).pair(level.getServer(),pilot.getUUID(),node);
    }

    public static void verify(ServerLevel level, BlockPos pos, ServerPlayer pilot, ServerPlayer guest) {
        var server = level.getServer();
        var net = StationNetwork.get(server);
        net.schedule(server,System.currentTimeMillis());
        var at = GlobalPos.of(level.dimension(), pos);
        var n = net.at(level,pos);
        if (!n.linked || net.suppliers(server,pilot.getUUID(),at).size()!=2
                || !net.suppliers(server,guest.getUUID(),at).isEmpty()) throw new AssertionError("P7 route");
        String id = guest.getUUID().toString();
        n.grant(id, StationAccess.Right.SIGNAL, "allow");
        if (!net.suppliers(server,guest.getUUID(),at).isEmpty()) throw new AssertionError("P7 signal leaked supply");
        n.grant(id, StationAccess.Right.SUPPLY, "allow");
        if (net.suppliers(server,guest.getUUID(),at).size()!=1) throw new AssertionError("P7 supply grant");
        n.grant(id, StationAccess.Right.SUPPLY, "deny");
        if (!net.suppliers(server,guest.getUUID(),at).isEmpty()) throw new AssertionError("P7 supply deny");
        n.grant(id, StationAccess.Right.SIGNAL, "clear");
        n.grant(id, StationAccess.Right.SUPPLY, "clear");
    }
}
